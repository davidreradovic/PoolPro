package com.example.backend.service;

import com.example.backend.dto.CreateTaskCommentRequest;
import com.example.backend.dto.TaskCommentResponse;
import com.example.backend.entity.Task;
import com.example.backend.entity.TaskComment;
import com.example.backend.entity.User;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ForbiddenException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.TaskCommentMapper;
import com.example.backend.repository.TaskCommentRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TaskCommentService {

    private final TaskCommentRepository taskCommentRepository;
    private final UserRepository userRepository;
    private final TaskAccessPolicy taskAccessPolicy;
    private final TaskCommentMapper taskCommentMapper;

    public TaskCommentService(TaskCommentRepository taskCommentRepository,
                              UserRepository userRepository,
                              TaskAccessPolicy taskAccessPolicy,
                              TaskCommentMapper taskCommentMapper) {
        this.taskCommentRepository = taskCommentRepository;
        this.userRepository = userRepository;
        this.taskAccessPolicy = taskAccessPolicy;
        this.taskCommentMapper = taskCommentMapper;
    }

    public List<TaskCommentResponse> getComments(Integer taskId, AuthenticatedUser actor) {
        taskAccessPolicy.requireViewable(taskId, actor);
        return taskCommentMapper.toResponseList(taskCommentRepository.findByTask_IdTask(taskId));
    }

    @Transactional
    public TaskCommentResponse create(CreateTaskCommentRequest request, AuthenticatedUser actor) {
        Task task = taskAccessPolicy.requireViewable(request.getTaskId(), actor);

        User user = userRepository.findById(actor.id())
                .orElseThrow(() -> new ResourceNotFoundException("User", actor.id()));
        if (user.getStatus() != User.UserStatus.active) {
            throw new ForbiddenException("Account is not active");
        }

        TaskComment reply = null;
        if (request.getReplyId() != null) {
            reply = taskCommentRepository.findById(request.getReplyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Comment", request.getReplyId()));
            if (!reply.getTask().getIdTask().equals(task.getIdTask())) {
                throw new BadRequestException("Reply must belong to the same task");
            }
        }

        TaskComment comment = new TaskComment();
        comment.setTask(task);
        comment.setUser(user);
        comment.setContent(request.getContent());
        comment.setReply(reply);

        return taskCommentMapper.toResponse(taskCommentRepository.save(comment));
    }
}