package com.example.backend.mapper;

import com.example.backend.dto.ProjectTaskResponse;
import com.example.backend.entity.Employee;
import com.example.backend.entity.Task;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(config = CentralMapperConfig.class)
public interface ProjectTaskMapper {

    @Mapping(source = "employee", target = "employee", qualifiedByName = "assignedEmployeeName")
    ProjectTaskResponse toResponse(Task task);

    List<ProjectTaskResponse> toResponseList(List<Task> tasks);

    @Named("assignedEmployeeName")
    default String assignedEmployeeName(Employee employee) {
        if (employee == null || employee.getUser() == null) {
            return "Not assigned";
        }
        return employee.getUser().getFirstName() + " " + employee.getUser().getLastName();
    }
}