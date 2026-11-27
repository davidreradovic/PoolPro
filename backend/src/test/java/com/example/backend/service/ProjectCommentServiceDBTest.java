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
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ProjectCommentService.class, ProjectAccessPolicy.class, ActiveUserResolver.class,
        ProjectCommentMapperImpl.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:projectcommenttest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class ProjectCommentServiceDbTest {

    @Autowired ProjectCommentService projectCommentService;
    @Autowired TestData data;

    private Integer supervisor;
    private Integer client;
    private Integer project;

    @BeforeEach
    void setUp() {
        supervisor = data.newSupervisor("boss");
        client = data.newClient("anna");
        project = data.newProject(client, supervisor, "Pool");
    }

    @Test
    void create_byOwnerClient_succeeds() {
        ProjectCommentResponse comment =
                projectCommentService.create(request(project, null, "Hello"), actor(client, "CLIENT"));

        assertEquals(project, comment.getProjectId());
        assertEquals("anna", comment.getUsername());
    }

    @Test
    void create_bySupervisor_succeeds() {
        assertNotNull(projectCommentService.create(request(project, null, "Hi"), actor(supervisor, "SUPERVISOR")));
    }

    @Test
    void create_byOtherClient_throwsNotFound() {
        Integer marko = data.newClient("marko");

        assertThrows(ResourceNotFoundException.class,
                () -> projectCommentService.create(request(project, null, "Hi"), actor(marko, "CLIENT")));
    }

    @Test
    void create_replyToCommentOfAnotherProject_throwsBadRequest() {
        Integer otherProject = data.newProject(client, supervisor, "Garden");
        Integer parent = projectCommentService
                .create(request(otherProject, null, "Other"), actor(client, "CLIENT")).getIdProjectComment();

        assertThrows(BadRequestException.class,
                () -> projectCommentService.create(request(project, parent, "Reply"), actor(client, "CLIENT")));
    }

    @Test
    void getComments_byOutsider_throwsNotFound() {
        Integer marko = data.newClient("marko");

        assertThrows(ResourceNotFoundException.class,
                () -> projectCommentService.getComments(project, actor(marko, "CLIENT")));
    }

    @Test
    void getComments_byOwner_returnsComments() {
        projectCommentService.create(request(project, null, "Hello"), actor(client, "CLIENT"));

        assertEquals(1, projectCommentService.getComments(project, actor(client, "CLIENT")).size());
    }

    private AuthenticatedUser actor(Integer id, String role) {
        return new AuthenticatedUser(id, "test", role);
    }

    private CreateProjectCommentRequest request(Integer projectId, Integer replyId, String content) {
        CreateProjectCommentRequest r = new CreateProjectCommentRequest();
        r.setProjectId(projectId);
        r.setReplyId(replyId);
        r.setContent(content);
        return r;
    }
}
