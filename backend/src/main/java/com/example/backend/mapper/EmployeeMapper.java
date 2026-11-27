package com.example.backend.mapper;

import com.example.backend.dto.EmployeeResponse;
import com.example.backend.dto.EmployeeSummaryResponse;
import com.example.backend.entity.Employee;
import org.mapstruct.Mapper;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = UserMapper.class)
public interface EmployeeMapper {
    EmployeeResponse toResponse(Employee employee);          // user -> UserResponse
    EmployeeSummaryResponse toSummary(Employee employee);    // user -> UserSummaryResponse
    List<EmployeeResponse> toResponseList(List<Employee> employees);
}