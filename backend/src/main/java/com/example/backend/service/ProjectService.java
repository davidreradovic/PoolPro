package com.example.backend.service;

import com.example.backend.dto.CreateComplaintRequest;
import com.example.backend.dto.CreateProjectRequest;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.ProjectComplaintResponse;
import com.example.backend.dto.ProjectResponse;
import com.example.backend.dto.ProjectTaskResponse;
import com.example.backend.dto.PublicProjectResponse;
import com.example.backend.entity.Client;
import com.example.backend.entity.Photo;
import com.example.backend.entity.Project;
import com.example.backend.entity.ProjectComplaint;
import com.example.backend.entity.Supervisor;
import com.example.backend.entity.User;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ProjectComplaintMapper;
import com.example.backend.mapper.ProjectMapper;
import com.example.backend.mapper.ProjectTaskMapper;
import com.example.backend.mapper.PublicProjectMapper;
import com.example.backend.mapper.TaskPhotoMapper;
import com.example.backend.repository.ClientRepository;
import com.example.backend.repository.PhotoRepository;
import com.example.backend.repository.ProjectComplaintRepository;
import com.example.backend.repository.ProjectRepository;
import com.example.backend.repository.SupervisorRepository;
import com.example.backend.repository.TaskRepository;
import com.example.backend.security.AuthenticatedUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private static final List<String> SORTABLE_FIELDS = List.of("idProject", "title", "status", "createdAt");

    // završeni projekti prvi, pa najnoviji
    private static final Comparator<Project> SHOWCASE_ORDER = Comparator
            .comparing((Project project) -> project.getStatus() == Project.ProjectStatus.done).reversed()
            .thenComparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));

    private final ProjectRepository projectRepository;
    private final ClientRepository clientRepository;
    private final SupervisorRepository supervisorRepository;
    private final TaskRepository taskRepository;
    private final PhotoRepository photoRepository;
    private final ProjectComplaintRepository projectComplaintRepository;
    private final ProjectAccessPolicy accessPolicy;
    private final MessageService messageService;
    private final ProjectMapper projectMapper;
    private final PublicProjectMapper publicProjectMapper;
    private final ProjectTaskMapper projectTaskMapper;
    private final ProjectComplaintMapper projectComplaintMapper;
    private final TaskPhotoMapper taskPhotoMapper;

    public ProjectService(ProjectRepository projectRepository,
                          ClientRepository clientRepository,
                          SupervisorRepository supervisorRepository,
                          TaskRepository taskRepository,
                          PhotoRepository photoRepository,
                          ProjectComplaintRepository projectComplaintRepository,
                          ProjectAccessPolicy accessPolicy,
                          MessageService messageService,
                          ProjectMapper projectMapper,
                          PublicProjectMapper publicProjectMapper,
                          ProjectTaskMapper projectTaskMapper,
                          ProjectComplaintMapper projectComplaintMapper,
                          TaskPhotoMapper taskPhotoMapper) {
        this.projectRepository = projectRepository;
        this.clientRepository = clientRepository;
        this.supervisorRepository = supervisorRepository;
        this.taskRepository = taskRepository;
        this.photoRepository = photoRepository;
        this.projectComplaintRepository = projectComplaintRepository;
        this.accessPolicy = accessPolicy;
        this.messageService = messageService;
        this.projectMapper = projectMapper;
        this.publicProjectMapper = publicProjectMapper;
        this.projectTaskMapper = projectTaskMapper;
        this.projectComplaintMapper = projectComplaintMapper;
        this.taskPhotoMapper = taskPhotoMapper;
    }

    // ---------- čitanje ----------

    public PageResponse<ProjectResponse> getAll(Project.ProjectStatus status, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);
        Page<Project> page = status == null
                ? projectRepository.findAll(pageable)
                : projectRepository.findByStatus(status, pageable);
        return PageResponse.of(page, projectMapper.toResponseList(page.getContent()));
    }

    public PageResponse<ProjectResponse> getByClient(Integer clientId, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);
        if (!clientRepository.existsById(clientId)) {
            throw new ResourceNotFoundException("Client", clientId);
        }
        Page<Project> page = projectRepository.findByClient_IdClient(clientId, pageable);
        return PageResponse.of(page, projectMapper.toResponseList(page.getContent()));
    }

    public ProjectResponse getProject(Integer id, AuthenticatedUser actor) {
        return projectMapper.toResponse(findAccessibleProject(id, actor));
    }

    public List<ProjectTaskResponse> getProjectTasks(Integer id, AuthenticatedUser actor) {
        findAccessibleProject(id, actor);
        return projectTaskMapper.toResponseList(taskRepository.findByProject_IdProject(id));
    }

    public List<PublicProjectResponse> getPublicShowcase() {
        List<Project> projects = projectRepository.findByPublicProjectTrue().stream()
                .sorted(SHOWCASE_ORDER)
                .toList();
        if (projects.isEmpty()) {
            return List.of();
        }

        List<Integer> ids = projects.stream().map(Project::getIdProject).toList();
        Map<Integer, List<Photo>> photosByProject = photoRepository.findByTask_Project_IdProjectIn(ids).stream()
                .collect(Collectors.groupingBy(photo -> photo.getTask().getProject().getIdProject()));

        return projects.stream().map(project -> {
            PublicProjectResponse response = publicProjectMapper.toResponse(project);
            response.setPhotos(taskPhotoMapper.toResponseList(
                    photosByProject.getOrDefault(project.getIdProject(), List.of())));
            return response;
        }).toList();
    }

    // ---------- izmjene (supervizor) ----------

    @Transactional
    public ProjectResponse create(Integer supervisorUserId, CreateProjectRequest request) {
        Client client = clientRepository.findById(request.getIdClient())
                .orElseThrow(() -> new ResourceNotFoundException("Client", request.getIdClient()));
        Supervisor supervisor = supervisorRepository.findByUser_IdUser(supervisorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Supervisor", supervisorUserId));

        Project project = new Project();
        project.setClient(client);
        project.setSupervisor(supervisor);
        project.setTitle(request.getTitle());
        project.setDescription(request.getDescription());
        if (request.getPublicProject() != null) {
            project.setPublicProject(request.getPublicProject());
        }

        return projectMapper.toResponse(projectRepository.save(project));
    }

    @Transactional
    public ProjectResponse updateStatus(Integer id, Project.ProjectStatus status) {
        Project project = findProject(id);
        project.setStatus(status);
        return projectMapper.toResponse(projectRepository.save(project));
    }

    @Transactional
    public ProjectResponse updateVisibility(Integer id, boolean publicProject) {
        Project project = findProject(id);
        project.setPublicProject(publicProject);
        return projectMapper.toResponse(projectRepository.save(project));
    }

    @Transactional
    public void delete(Integer id) {
        Project project = findProject(id);
        try {
            projectRepository.delete(project);
            projectRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException(
                    "Project cannot be deleted because it has tasks, comments, complaints or reviews");
        }
    }

    // ---------- prigovori ----------

    @Transactional
    public ProjectComplaintResponse createComplaint(Integer projectId, CreateComplaintRequest request,
                                                    AuthenticatedUser actor) {
        Project project = findProject(projectId);
        if (!accessPolicy.isOwner(actor, project)) {
            throw new ResourceNotFoundException("Project", projectId);
        }

        ProjectComplaint complaint = new ProjectComplaint();
        complaint.setProject(project);
        complaint.setComment(request.getComment());
        ProjectComplaint saved = projectComplaintRepository.save(complaint);

        notifySupervisors(project, saved);
        return projectComplaintMapper.toResponse(saved);
    }

    public List<ProjectComplaintResponse> getComplaints(Integer projectId, AuthenticatedUser actor) {
        Project project = findProject(projectId);
        if (!accessPolicy.isSupervisor(actor) && !accessPolicy.isOwner(actor, project)) {
            throw new ResourceNotFoundException("Project", projectId);
        }
        return projectComplaintMapper.toResponseList(projectComplaintRepository.findByProject_IdProject(projectId));
    }

    private void notifySupervisors(Project project, ProjectComplaint complaint) {
        User clientUser = project.getClient() == null ? null : project.getClient().getUser();
        if (clientUser == null) {
            return;
        }

        String projectTitle = project.getTitle() == null ? "" : project.getTitle().replace("\"", "'");
        String content = "[[PROJECT_COMPLAINT id_project_complaint=\""
                + complaint.getIdProjectComplaint()
                + "\" project_id=\""
                + project.getIdProject()
                + "\" project_title=\""
                + projectTitle
                + "\"]]\n"
                + complaint.getComment();

        messageService.sendToAllSupervisors(clientUser, content);
    }

    // ---------- pomoćne metode ----------

    private Project findProject(Integer id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id));
    }

    /** Nedostupan projekat izgleda kao da ne postoji (404). */
    private Project findAccessibleProject(Integer id, AuthenticatedUser actor) {
        Project project = findProject(id);
        if (!accessPolicy.canView(actor, project)) {
            throw new ResourceNotFoundException("Project", id);
        }
        return project;
    }
}