package com.example.backend.mapper;

import com.example.backend.dto.ContactResponse;
import com.example.backend.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class)
public interface ContactMapper {

    // role određuje servis (upit u repozitorije), pa je predaje kao parametar
    @Mapping(source = "role", target = "role")
    ContactResponse toResponse(User user, String role);
}