package com.example.backend.mapper;

import com.example.backend.dto.OrderComplaintResponse;
import com.example.backend.entity.OrderComplaint;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface OrderComplaintMapper {

    @Mapping(source = "order.idOrder", target = "orderId")
    @Mapping(source = "order.client.idClient", target = "clientUserId")
    @Mapping(source = "order.client.user.username", target = "clientUsername")
    @Mapping(expression = "java(orderComplaint.getOrder().getClient().getUser().getFirstName() + \" \" + orderComplaint.getOrder().getClient().getUser().getLastName())", target = "clientName")
    OrderComplaintResponse toResponse(OrderComplaint orderComplaint);

    List<OrderComplaintResponse> toResponseList(List<OrderComplaint> orderComplaints);
}