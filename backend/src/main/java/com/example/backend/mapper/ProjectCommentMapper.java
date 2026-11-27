package com.example.backend.mapper;

import com.example.backend.dto.ProjectCommentResponse;
import com.example.backend.entity.ProjectComment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface ProjectCommentMapper {

    @Mapping(source = "project.idProject", target = "projectId")
    @Mapping(source = "user.idUser", target = "userId")
    @Mapping(source = "user.username", target = "username")
    @Mapping(source = "reply.idProjectComment", target = "replyId")
    @Mapping(target = "timestamp", ignore = true)
    ProjectCommentResponse toResponse(ProjectComment projectComment);

    List<ProjectCommentResponse> toResponseList(List<ProjectComment> projectComments);
}