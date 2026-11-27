package com.example.backend.mapper;

import com.example.backend.dto.TaskPhotoResponse;
import com.example.backend.entity.Photo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = ImageUrlResolver.class)
public interface TaskPhotoMapper {

    @Mapping(source = "task.idTask", target = "taskId")
    @Mapping(source = "task.title", target = "taskTitle")
    @Mapping(source = "img", target = "imgUrl", qualifiedByName = "publicImageUrl")
    TaskPhotoResponse toResponse(Photo photo);

    List<TaskPhotoResponse> toResponseList(List<Photo> photos);
}