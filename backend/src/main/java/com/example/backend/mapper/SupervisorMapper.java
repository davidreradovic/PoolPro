package com.example.backend.mapper;

import com.example.backend.dto.SupervisorResponse;
import com.example.backend.entity.Supervisor;
import org.mapstruct.Mapper;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = UserMapper.class)
public interface SupervisorMapper {
    SupervisorResponse toResponse(Supervisor supervisor);
    List<SupervisorResponse> toResponseList(List<Supervisor> supervisors);
}