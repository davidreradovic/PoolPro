package com.example.backend.mapper;

import com.example.backend.dto.ClientResponse;
import com.example.backend.entity.Client;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface ClientMapper {
    @Mapping(source = "user.firstName", target = "firstName")
    @Mapping(source = "user.lastName",  target = "lastName")
    @Mapping(source = "user.username",  target = "username")
    @Mapping(source = "user.email",     target = "email")
    ClientResponse toResponse(Client client);
    List<ClientResponse> toResponseList(List<Client> clients);
}