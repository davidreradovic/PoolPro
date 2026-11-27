package com.example.backend.service;

import com.example.backend.entity.Client;
import com.example.backend.entity.Employee;
import com.example.backend.entity.Item;
import com.example.backend.entity.Project;
import com.example.backend.entity.Supervisor;
import com.example.backend.entity.Task;
import com.example.backend.entity.User;
import com.example.backend.repository.ClientRepository;
import com.example.backend.repository.EmployeeRepository;
import com.example.backend.repository.ItemRepository;
import com.example.backend.repository.ProjectRepository;
import com.example.backend.repository.SupervisorRepository;
import com.example.backend.repository.TaskRepository;
import com.example.backend.repository.UserRepository;
import org.springframework.boot.test.context.TestComponent;

import java.math.BigDecimal;

@TestComponent
public class TestData {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final SupervisorRepository supervisorRepository;
    private final EmployeeRepository employeeRepository;
    private final ItemRepository itemRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    public TestData(UserRepository userRepository, ClientRepository clientRepository,
                    SupervisorRepository supervisorRepository, EmployeeRepository employeeRepository,
                    ItemRepository itemRepository, ProjectRepository projectRepository,
                    TaskRepository taskRepository) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.supervisorRepository = supervisorRepository;
        this.employeeRepository = employeeRepository;
        this.itemRepository = itemRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    public Integer newClient(String username) {
        Client client = new Client();
        client.setUser(saveUser(username));
        return clientRepository.save(client).getIdClient();
    }

    public Integer newSupervisor(String username) {
        Supervisor supervisor = new Supervisor();
        supervisor.setUser(saveUser(username));
        return supervisorRepository.save(supervisor).getIdSupervisor();
    }

    public Integer newEmployee(String username) {
        Employee employee = new Employee();
        employee.setUser(saveUser(username));
        employee.setDescription("Test employee");
        return employeeRepository.save(employee).getIdEmployee();
    }

    public Integer newItem(int quantity, String price) {
        Item item = new Item();
        item.setTitle("Pumpa");
        item.setQuantity(quantity);
        item.setUnitPrice(new BigDecimal(price));
        item.setCategory("Oprema");
        return itemRepository.save(item).getIdItem();
    }

    public Integer newProject(Integer clientId, Integer supervisorId, String title) {
        Project project = new Project();
        project.setClient(clientRepository.findById(clientId).orElseThrow());
        project.setSupervisor(supervisorRepository.findById(supervisorId).orElseThrow());
        project.setTitle(title);
        return projectRepository.save(project).getIdProject();
    }

    /** employeeId može biti null (task bez zaposlenog). */
    public Integer newTask(Integer projectId, Integer employeeId) {
        Task task = new Task();
        task.setProject(projectRepository.findById(projectId).orElseThrow());
        task.setEmployee(employeeId == null ? null : employeeRepository.findById(employeeId).orElseThrow());
        task.setTitle("Task");
        return taskRepository.save(task).getIdTask();
    }

    public void deactivateUser(Integer userId) {
        userRepository.findById(userId).orElseThrow().setStatus(User.UserStatus.inactive);
    }

    private User saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setFirstName("Test");
        user.setLastName("User");
        user.setEmail(username + "@test.com");
        user.setPhone("065123456");
        user.setPasswordHash("x");
        user.setStatus(User.UserStatus.active);
        return userRepository.save(user);
    }
}