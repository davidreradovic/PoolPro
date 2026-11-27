package com.example.backend.service;

import com.example.backend.dto.*;
import com.example.backend.entity.*;
import com.example.backend.exception.*;
import com.example.backend.mapper.*;
import com.example.backend.repository.*;
import com.example.backend.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.List;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ProjectService.class, ProjectAccessPolicy.class, MessageService.class, RoleService.class,
        ProjectMapperImpl.class, SupervisorMapperImpl.class, ClientMapperImpl.class, UserMapperImpl.class,
        PublicProjectMapperImpl.class, ProjectTaskMapperImpl.class, ProjectComplaintMapperImpl.class,
        TaskPhotoMapperImpl.class, ImageUrlResolver.class,
        MessageMapperImpl.class, ContactMapperImpl.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:projecttest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class ProjectServiceDbTest {

    @Autowired ProjectService projectService;
    @Autowired TestData data;

    @Test
    void create_setsClientAndSupervisor() {
        Integer client = data.newClient("anna");
        Integer supervisor = data.newSupervisor("boss");

        ProjectResponse project = projectService.create(supervisor, createRequest(client, "Pool"));

        assertEquals("Pool", project.getTitle());
        assertEquals(client, project.getClient().getIdClient());
        assertEquals(supervisor, project.getSupervisor().getIdSupervisor());
    }

    @Test
    void create_withUnknownClient_throwsNotFound() {
        Integer supervisor = data.newSupervisor("boss");

        assertThrows(ResourceNotFoundException.class,
                () -> projectService.create(supervisor, createRequest(99999, "Pool")));
    }

    @Test
    void getProject_asOwner_returnsProject() {
        Integer client = data.newClient("anna");
        Integer project = data.newProject(client, data.newSupervisor("boss"), "Pool");

        assertEquals(project, projectService.getProject(project, actor(client, "CLIENT")).getIdProject());
    }

    @Test
    void getProject_asOtherClient_throwsNotFound() {
        Integer project = data.newProject(data.newClient("anna"), data.newSupervisor("boss"), "Pool");
        Integer marko = data.newClient("marko");

        assertThrows(ResourceNotFoundException.class,
                () -> projectService.getProject(project, actor(marko, "CLIENT")));
    }

    @Test
    void getProject_asSupervisor_returnsAnyProject() {
        Integer supervisor = data.newSupervisor("boss");
        Integer project = data.newProject(data.newClient("anna"), supervisor, "Pool");

        assertEquals(project, projectService.getProject(project, actor(supervisor, "SUPERVISOR")).getIdProject());
    }

    @Test
    void getProject_employeeOnlyWithAssignedTask() {
        Integer project = data.newProject(data.newClient("anna"), data.newSupervisor("boss"), "Pool");
        Integer assigned = data.newEmployee("ema");
        Integer other = data.newEmployee("ivan");
        data.newTask(project, assigned);

        assertEquals(project, projectService.getProject(project, actor(assigned, "EMPLOYEE")).getIdProject());
        assertThrows(ResourceNotFoundException.class,
                () -> projectService.getProject(project, actor(other, "EMPLOYEE")));
    }

    @Test
    void getProjectTasks_showsNotAssignedWhenNoEmployee() {
        Integer supervisor = data.newSupervisor("boss");
        Integer project = data.newProject(data.newClient("anna"), supervisor, "Pool");
        data.newTask(project, null);

        List<ProjectTaskResponse> tasks = projectService.getProjectTasks(project, actor(supervisor, "SUPERVISOR"));

        assertEquals("Not assigned", tasks.get(0).getEmployee());
    }

    @Test
    void getByClient_returnsOnlyThatClientsProjects() {
        Integer supervisor = data.newSupervisor("boss");
        Integer anna = data.newClient("anna");
        Integer marko = data.newClient("marko");
        data.newProject(anna, supervisor, "Anna pool");
        data.newProject(marko, supervisor, "Marko pool");

        PageResponse<ProjectResponse> page = projectService.getByClient(anna, PageRequest.of(0, 10));

        assertEquals(1, page.totalElements());
        assertEquals("Anna pool", page.content().get(0).getTitle());
    }

    @Test
    void getAll_unknownSortField_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> projectService.getAll(null, PageRequest.of(0, 10, Sort.by("client"))));
    }

    @Test
    void createComplaint_byOtherClient_throwsNotFound() {
        Integer project = data.newProject(data.newClient("anna"), data.newSupervisor("boss"), "Pool");
        Integer marko = data.newClient("marko");
        CreateComplaintRequest request = new CreateComplaintRequest();
        request.setComment("Leaks");

        assertThrows(ResourceNotFoundException.class,
                () -> projectService.createComplaint(project, request, actor(marko, "CLIENT")));
    }

    @Test
    void getComplaints_byOtherClient_throwsNotFound() {
        Integer client = data.newClient("anna");
        Integer project = data.newProject(client, data.newSupervisor("boss"), "Pool");
        Integer marko = data.newClient("marko");
        CreateComplaintRequest request = new CreateComplaintRequest();
        request.setComment("Leaks");
        projectService.createComplaint(project, request, actor(client, "CLIENT"));

        assertThrows(ResourceNotFoundException.class,
                () -> projectService.getComplaints(project, actor(marko, "CLIENT")));
    }

    @Test
    void delete_projectWithTasks_throwsConflict() {
        Integer project = data.newProject(data.newClient("anna"), data.newSupervisor("boss"), "Pool");
        data.newTask(project, null);

        assertThrows(ConflictException.class, () -> projectService.delete(project));
    }

    @Test
    void getPublicShowcase_returnsOnlyPublicProjects() {
        Integer supervisor = data.newSupervisor("boss");
        Integer client = data.newClient("anna");
        Integer publicProject = data.newProject(client, supervisor, "Public");
        data.newProject(client, supervisor, "Private");
        projectService.updateVisibility(publicProject, true);

        List<PublicProjectResponse> showcase = projectService.getPublicShowcase();

        assertEquals(1, showcase.size());
        assertEquals("Public", showcase.get(0).getTitle());
    }

    private AuthenticatedUser actor(Integer id, String role) {
        return new AuthenticatedUser(id, "test", role);
    }

    private CreateProjectRequest createRequest(Integer clientId, String title) {
        CreateProjectRequest r = new CreateProjectRequest();
        r.setIdClient(clientId);
        r.setTitle(title);
        return r;
    }
}
