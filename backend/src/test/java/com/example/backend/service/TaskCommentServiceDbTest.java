package com.example.backend.service;

import com.example.backend.dto.*;
import com.example.backend.exception.*;
import com.example.backend.mapper.*;
import com.example.backend.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;


@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TaskCommentService.class, TaskAccessPolicy.class, ProjectAccessPolicy.class,
        TaskCommentMapperImpl.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:taskcommenttest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class TaskCommentServiceDbTest {

    @Autowired TaskCommentService taskCommentService;
    @Autowired TestData data;

    private Integer client;
    private Integer project;
    private Integer task;

    @BeforeEach
    void setUp() {
        Integer supervisor = data.newSupervisor("boss");
        client = data.newClient("anna");
        project = data.newProject(client, supervisor, "Pool");
        task = data.newTask(project, null);
    }

    @Test
    void create_byProjectClient_succeeds() {
        TaskCommentResponse comment = taskCommentService.create(request(task, null, "Hello"), actor(client, "CLIENT"));

        assertEquals(task, comment.getTaskId());
        assertEquals("anna", comment.getUsername());
    }

    @Test
    void create_byOtherClient_throwsNotFound() {
        Integer marko = data.newClient("marko");

        assertThrows(ResourceNotFoundException.class,
                () -> taskCommentService.create(request(task, null, "Hi"), actor(marko, "CLIENT")));
    }

    @Test
    void create_byInactiveUser_throwsForbidden() {
        data.deactivateUser(client);

        assertThrows(ForbiddenException.class,
                () -> taskCommentService.create(request(task, null, "Hi"), actor(client, "CLIENT")));
    }

    @Test
    void create_replyOnSameTask_setsReplyId() {
        Integer parent = taskCommentService.create(request(task, null, "Question"), actor(client, "CLIENT"))
                .getIdTaskComment();

        TaskCommentResponse reply = taskCommentService.create(request(task, parent, "Answer"), actor(client, "CLIENT"));

        assertEquals(parent, reply.getReplyId());
    }

    @Test
    void create_replyToCommentOfAnotherTask_throwsBadRequest() {
        Integer otherTask = data.newTask(project, null);
        Integer parent = taskCommentService.create(request(otherTask, null, "Other"), actor(client, "CLIENT"))
                .getIdTaskComment();

        assertThrows(BadRequestException.class,
                () -> taskCommentService.create(request(task, parent, "Reply"), actor(client, "CLIENT")));
    }

    @Test
    void getComments_byOutsider_throwsNotFound() {
        Integer marko = data.newClient("marko");

        assertThrows(ResourceNotFoundException.class,
                () -> taskCommentService.getComments(task, actor(marko, "CLIENT")));
    }

    private AuthenticatedUser actor(Integer id, String role) {
        return new AuthenticatedUser(id, "test", role);
    }

    private CreateTaskCommentRequest request(Integer taskId, Integer replyId, String content) {
        CreateTaskCommentRequest r = new CreateTaskCommentRequest();
        r.setTaskId(taskId);
        r.setReplyId(replyId);
        r.setContent(content);
        return r;
    }
}
