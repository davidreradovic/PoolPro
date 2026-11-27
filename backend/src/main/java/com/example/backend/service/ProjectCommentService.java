package com.example.backend.service;

import com.example.backend.dto.CreateProjectCommentRequest;
import com.example.backend.dto.ProjectCommentResponse;
import com.example.backend.entity.Project;
import com.example.backend.entity.ProjectComment;
import com.example.backend.entity.User;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ProjectCommentMapper;
import com.example.backend.repository.ProjectCommentRepository;
import com.example.backend.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProjectCommentService {

    private final ProjectCommentRepository projectCommentRepository;
    private final ProjectAccessPolicy projectAccessPolicy;
    private final ActiveUserResolver activeUserResolver;
    private final ProjectCommentMapper projectCommentMapper;

    public ProjectCommentService(ProjectCommentRepository projectCommentRepository,
                                 ProjectAccessPolicy projectAccessPolicy,
                                 ActiveUserResolver activeUserResolver,
                                 ProjectCommentMapper projectCommentMapper) {
        this.projectCommentRepository = projectCommentRepository;
        this.projectAccessPolicy = projectAccessPolicy;
        this.activeUserResolver = activeUserResolver;
        this.projectCommentMapper = projectCommentMapper;
    }

    public List<ProjectCommentResponse> getComments(Integer projectId, AuthenticatedUser actor) {
        projectAccessPolicy.requireViewable(projectId, actor);
        return projectCommentMapper.toResponseList(projectCommentRepository.findByProject_IdProject(projectId));
    }

    @Transactional
    public ProjectCommentResponse create(CreateProjectCommentRequest request, AuthenticatedUser actor) {
        Project project = projectAccessPolicy.requireViewable(request.getProjectId(), actor);
        User user = activeUserResolver.require(actor.id());

        ProjectComment reply = null;
        if (request.getReplyId() != null) {
            reply = projectCommentRepository.findById(request.getReplyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Comment", request.getReplyId()));
            if (!reply.getProject().getIdProject().equals(project.getIdProject())) {
                throw new BadRequestException("Reply must belong to the same project");
            }
        }

        ProjectComment comment = new ProjectComment();
        comment.setProject(project);
        comment.setUser(user);
        comment.setContent(request.getContent());
        comment.setReply(reply);

        return projectCommentMapper.toResponse(projectCommentRepository.save(comment));
    }
}