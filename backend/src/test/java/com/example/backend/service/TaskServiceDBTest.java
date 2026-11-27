package com.example.backend.service;
import com.example.backend.dto.*;
import com.example.backend.entity.*;
import com.example.backend.exception.*;
import com.example.backend.mapper.*;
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
import org.junit.jupiter.api.BeforeEach;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TaskService.class, TaskAccessPolicy.class, ProjectAccessPolicy.class,
        TaskMapperImpl.class, ProjectMapperImpl.class, EmployeeMapperImpl.class,
        SupervisorMapperImpl.class, ClientMapperImpl.class, UserMapperImpl.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:tasktest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class TaskServiceDbTest {

    @Autowired TaskService taskService;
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
    void create_withEmployee_createsTask() {
        Integer employee = data.newEmployee("ema");

        TaskResponse task = taskService.create(createRequest(project, employee, "Dig"));

        assertEquals("Dig", task.getTitle());
        assertEquals(employee, task.getEmployee().getIdEmployee());
    }

    @Test
    void create_withUnknownProject_throwsNotFound() {
        assertThrows(ResourceNotFoundException.class,
                () -> taskService.create(createRequest(99999, null, "Dig")));
    }

    @Test
    void create_withInactiveEmployee_throwsBadRequest() {
        Integer employee = data.newEmployee("ema");
        data.deactivateUser(employee);

        assertThrows(BadRequestException.class,
                () -> taskService.create(createRequest(project, employee, "Dig")));
    }

    @Test
    void getTask_visibilityFollowsProjectAccess() {
        Integer employee = data.newEmployee("ema");
        Integer outsider = data.newEmployee("ivan");
        Integer otherClient = data.newClient("marko");
        Integer task = data.newTask(project, employee);

        assertEquals(task, taskService.getTask(task, actor(employee, "EMPLOYEE")).getIdTask());
        assertEquals(task, taskService.getTask(task, actor(client, "CLIENT")).getIdTask());
        assertEquals(task, taskService.getTask(task, actor(supervisor, "SUPERVISOR")).getIdTask());
        assertThrows(ResourceNotFoundException.class,
                () -> taskService.getTask(task, actor(outsider, "EMPLOYEE")));
        assertThrows(ResourceNotFoundException.class,
                () -> taskService.getTask(task, actor(otherClient, "CLIENT")));
    }

    @Test
    void updateStatus_byAssignedEmployee_succeeds() {
        Integer employee = data.newEmployee("ema");
        Integer task = data.newTask(project, employee);

        TaskResponse response = taskService.updateStatus(task, Task.TaskStatus.done, actor(employee, "EMPLOYEE"));

        assertEquals(Task.TaskStatus.done, response.getStatus());
    }

    @Test
    void updateStatus_byColleagueOnSameProject_throwsForbidden() {
        Integer assigned = data.newEmployee("ema");
        Integer colleague = data.newEmployee("ivan");
        Integer task = data.newTask(project, assigned);
        data.newTask(project, colleague);

        assertThrows(ForbiddenException.class,
                () -> taskService.updateStatus(task, Task.TaskStatus.done, actor(colleague, "EMPLOYEE")));
    }

    @Test
    void updateStatus_byEmployeeOutsideProject_throwsNotFound() {
        Integer assigned = data.newEmployee("ema");
        Integer outsider = data.newEmployee("ivan");
        Integer task = data.newTask(project, assigned);

        assertThrows(ResourceNotFoundException.class,
                () -> taskService.updateStatus(task, Task.TaskStatus.done, actor(outsider, "EMPLOYEE")));
    }

    @Test
    void updateStatus_employeeCannotCancel_supervisorCan() {
        Integer employee = data.newEmployee("ema");
        Integer task = data.newTask(project, employee);

        assertThrows(ForbiddenException.class,
                () -> taskService.updateStatus(task, Task.TaskStatus.cancelled, actor(employee, "EMPLOYEE")));
        assertEquals(Task.TaskStatus.cancelled,
                taskService.updateStatus(task, Task.TaskStatus.cancelled, actor(supervisor, "SUPERVISOR")).getStatus());
    }

    @Test
    void assign_setsEmployeeAndStartsTask() {
        Integer employee = data.newEmployee("ema");
        Integer task = data.newTask(project, null);

        TaskResponse response = taskService.assign(task, employee);

        assertEquals(employee, response.getEmployee().getIdEmployee());
        assertEquals(Task.TaskStatus.in_progress, response.getStatus());
    }

    @Test
    void assign_finishedTask_throwsConflict() {
        Integer employee = data.newEmployee("ema");
        Integer task = data.newTask(project, employee);
        taskService.updateStatus(task, Task.TaskStatus.done, actor(supervisor, "SUPERVISOR"));

        assertThrows(ConflictException.class, () -> taskService.assign(task, employee));
        assertThrows(ConflictException.class, () -> taskService.unassign(task));
    }

    @Test
    void unassign_clearsEmployeeAndResetsStatus() {
        Integer employee = data.newEmployee("ema");
        Integer task = data.newTask(project, employee);
        taskService.updateStatus(task, Task.TaskStatus.in_progress, actor(supervisor, "SUPERVISOR"));

        TaskResponse response = taskService.unassign(task);

        assertNull(response.getEmployee());
        assertEquals(Task.TaskStatus.todo, response.getStatus());
    }

    @Test
    void getByEmployee_returnsOnlyTheirTasks() {
        Integer ema = data.newEmployee("ema");
        Integer ivan = data.newEmployee("ivan");
        data.newTask(project, ema);
        data.newTask(project, ivan);

        PageResponse<TaskResponse> page = taskService.getByEmployee(ema, PageRequest.of(0, 10));

        assertEquals(1, page.totalElements());
    }

    @Test
    void getAll_unknownSortField_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> taskService.getAll(null, PageRequest.of(0, 10, Sort.by("project"))));
    }

    @Test
    void delete_removesTask() {
        Integer task = data.newTask(project, null);

        taskService.delete(task);

        assertThrows(ResourceNotFoundException.class,
                () -> taskService.getTask(task, actor(supervisor, "SUPERVISOR")));
    }

    private AuthenticatedUser actor(Integer id, String role) {
        return new AuthenticatedUser(id, "test", role);
    }

    private CreateTaskRequest createRequest(Integer projectId, Integer employeeId, String title) {
        CreateTaskRequest r = new CreateTaskRequest();
        r.setIdProject(projectId);
        r.setIdEmployee(employeeId);
        r.setTitle(title);
        return r;
    }
}
