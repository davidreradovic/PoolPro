package com.example.backend.mapper;

import com.example.backend.dto.TaskResponse;
import com.example.backend.entity.Task;
import org.mapstruct.Mapper;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = {ProjectMapper.class, EmployeeMapper.class})
public interface TaskMapper {
    TaskResponse toResponse(Task task);
    List<TaskResponse> toResponseList(List<Task> tasks);
}