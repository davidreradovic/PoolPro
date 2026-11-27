package com.example.backend.mapper;

import com.example.backend.dto.OrderItemResponse;
import com.example.backend.entity.OrderHasItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface OrderItemMapper {

    @Mapping(source = "item.idItem", target = "idItem")
    @Mapping(source = "item.title", target = "title")
    @Mapping(source = "quantity", target = "quantity")
    @Mapping(source = "price", target = "price")
    @Mapping(expression = "java(orderHasItem.getPrice() != null && orderHasItem.getQuantity() != null ? orderHasItem.getPrice().multiply(new java.math.BigDecimal(orderHasItem.getQuantity())) : java.math.BigDecimal.ZERO)", target = "subtotal")
    OrderItemResponse toResponse(OrderHasItem orderHasItem);

    List<OrderItemResponse> toResponseList(List<OrderHasItem> orderHasItems);
}