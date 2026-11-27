package com.example.backend.service;

import com.example.backend.dto.TaskPhotoRequest;
import com.example.backend.dto.TaskPhotoResponse;
import com.example.backend.entity.Photo;
import com.example.backend.entity.Task;
import com.example.backend.exception.BadRequestException;
import com.example.backend.mapper.TaskPhotoMapper;
import com.example.backend.repository.PhotoRepository;
import com.example.backend.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TaskPhotoService {

    private final PhotoRepository photoRepository;
    private final TaskAccessPolicy taskAccessPolicy;
    private final ImageStorageService imageStorageService;
    private final TaskPhotoMapper taskPhotoMapper;

    public TaskPhotoService(PhotoRepository photoRepository,
                            TaskAccessPolicy taskAccessPolicy,
                            ImageStorageService imageStorageService,
                            TaskPhotoMapper taskPhotoMapper) {
        this.photoRepository = photoRepository;
        this.taskAccessPolicy = taskAccessPolicy;
        this.imageStorageService = imageStorageService;
        this.taskPhotoMapper = taskPhotoMapper;
    }

    public List<TaskPhotoResponse> getPhotos(Integer taskId, AuthenticatedUser actor) {
        Task task = taskAccessPolicy.requireViewable(taskId, actor);
        return taskPhotoMapper.toResponseList(photoRepository.findByTask_IdTask(task.getIdTask()));
    }

    @Transactional
    public TaskPhotoResponse addByPath(Integer taskId, TaskPhotoRequest request, AuthenticatedUser actor) {
        Task task = taskAccessPolicy.requireAttachable(taskId, actor);
        if (!ImageStorageService.isUploadedPath(request.getImg())) {
            throw new BadRequestException("Image path must point to an uploaded file");
        }
        return save(task, request.getImg());
    }

    @Transactional
    public TaskPhotoResponse upload(Integer taskId, MultipartFile file, AuthenticatedUser actor) {
        // provjera prava ide prije snimanja fajla na disk
        Task task = taskAccessPolicy.requireAttachable(taskId, actor);
        String imagePath = imageStorageService.store(file, "task_" + taskId);
        return save(task, imagePath);
    }

    private TaskPhotoResponse save(Task task, String imagePath) {
        Photo photo = new Photo();
        photo.setTask(task);
        photo.setImg(imagePath);
        return taskPhotoMapper.toResponse(photoRepository.save(photo));
    }
}