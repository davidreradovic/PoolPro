package com.example.backend.mapper;

import com.example.backend.dto.ProjectResponse;
import com.example.backend.dto.ProjectSummaryResponse;
import com.example.backend.entity.Project;
import org.mapstruct.Mapper;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = {SupervisorMapper.class, ClientMapper.class})
public interface ProjectMapper {
    ProjectResponse toResponse(Project project);
    ProjectSummaryResponse toSummary(Project project);
    List<ProjectResponse> toResponseList(List<Project> projects);
}