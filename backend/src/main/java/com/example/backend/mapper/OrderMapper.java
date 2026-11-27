package com.example.backend.mapper;

import com.example.backend.dto.OrderResponse;
import com.example.backend.entity.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class)
public interface OrderMapper {

    @Mapping(source = "client.idClient", target = "clientId")
    @Mapping(source = "client.user.username", target = "clientUsername")
    @Mapping(source = "client.user.firstName", target = "clientFirstName")
    @Mapping(source = "client.user.lastName", target = "clientLastName")
    // Ako telefon (phone) postoji u User ili Client entitetu, putanja se prilagođava (npr. client.user.phone ili client.phone)
    @Mapping(source = "client.user.phone", target = "clientPhone")
    @Mapping(target = "message", ignore = true) // Poruka se postavlja ručno u servisu po potrebi
    @Mapping(target = "items", ignore = true)   // Stavke se obično mapiraju i popunjavaju u servisu uz OrderHasItem listu
    OrderResponse toResponse(Order order);

    List<OrderResponse> toResponseList(List<Order> orders);
}