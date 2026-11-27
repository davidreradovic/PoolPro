package com.example.backend.mapper;

import com.example.backend.dto.TaskCommentResponse;
import com.example.backend.entity.TaskComment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface TaskCommentMapper {

    @Mapping(source = "task.idTask", target = "taskId")
    @Mapping(source = "user.idUser", target = "userId")
    @Mapping(source = "user.username", target = "username")
    @Mapping(source = "reply.idTaskComment", target = "replyId")
    TaskCommentResponse toResponse(TaskComment taskComment);

    List<TaskCommentResponse> toResponseList(List<TaskComment> taskComments);
}