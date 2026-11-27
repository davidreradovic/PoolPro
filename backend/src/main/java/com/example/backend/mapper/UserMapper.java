package com.example.backend.mapper;

import com.example.backend.dto.UserResponse;
import com.example.backend.dto.UserSummaryResponse;
import com.example.backend.entity.User;
import org.mapstruct.Mapper;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
    UserSummaryResponse toSummary(User user);
    List<UserResponse> toResponseList(List<User> users);
}