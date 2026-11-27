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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TaskPhotoService.class, TaskAccessPolicy.class, ProjectAccessPolicy.class,
        ImageStorageService.class, TaskPhotoMapperImpl.class, ImageUrlResolver.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:taskphototest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "poolpro.upload-dir=target/test-uploads"
})
class TaskPhotoServiceDbTest {

    @Autowired TaskPhotoService taskPhotoService;
    @Autowired TestData data;

    private Integer supervisor;
    private Integer client;
    private Integer assigned;
    private Integer colleague;
    private Integer task;

    @BeforeEach
    void setUp() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));

        supervisor = data.newSupervisor("boss");
        client = data.newClient("anna");
        Integer project = data.newProject(client, supervisor, "Pool");
        assigned = data.newEmployee("ema");
        colleague = data.newEmployee("ivan");
        task = data.newTask(project, assigned);
        data.newTask(project, colleague);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void upload_byProjectClient_succeeds() throws IOException {
        TaskPhotoResponse photo = taskPhotoService.upload(task, png(), actor(client, "CLIENT"));

        assertEquals(task, photo.getTaskId());
        assertNotNull(photo.getImgUrl());
    }

    @Test
    void upload_byAssignedEmployee_succeeds() throws IOException {
        assertNotNull(taskPhotoService.upload(task, png(), actor(assigned, "EMPLOYEE")));
    }

    @Test
    void upload_byOtherClient_throwsNotFound() {
        Integer marko = data.newClient("marko");

        assertThrows(ResourceNotFoundException.class,
                () -> taskPhotoService.upload(task, png(), actor(marko, "CLIENT")));
    }

    @Test
    void upload_byColleagueOnSameProject_throwsForbidden() {
        assertThrows(ForbiddenException.class,
                () -> taskPhotoService.upload(task, png(), actor(colleague, "EMPLOYEE")));
    }

    @Test
    void getPhotos_byOutsider_throwsNotFound() {
        Integer marko = data.newClient("marko");

        assertThrows(ResourceNotFoundException.class,
                () -> taskPhotoService.getPhotos(task, actor(marko, "CLIENT")));
    }

    @Test
    void getPhotos_byOwner_returnsUploadedPhotos() throws IOException {
        taskPhotoService.upload(task, png(), actor(supervisor, "SUPERVISOR"));

        assertEquals(1, taskPhotoService.getPhotos(task, actor(client, "CLIENT")).size());
    }

    @Test
    void addByPath_externalUrl_throwsBadRequest() {
        TaskPhotoRequest request = new TaskPhotoRequest();
        request.setImg("https://evil.example/x.png");

        assertThrows(BadRequestException.class,
                () -> taskPhotoService.addByPath(task, request, actor(supervisor, "SUPERVISOR")));
    }

    private AuthenticatedUser actor(Integer id, String role) {
        return new AuthenticatedUser(id, "test", role);
    }

    private MockMultipartFile png() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "png", out);
        return new MockMultipartFile("file", "photo.png", "image/png", out.toByteArray());
    }
}
