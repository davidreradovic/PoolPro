package com.example.backend.mapper;

import com.example.backend.dto.CartItemResponse;
import com.example.backend.entity.CartHasItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface CartItemMapper {

    @Mapping(source = "item.idItem",   target = "idItem")
    @Mapping(source = "item.title",    target = "title")
    @Mapping(source = "item.category", target = "category")
    @Mapping(source = "price",         target = "unitPrice")
    @Mapping(target = "subtotal",
            expression = "java(cartHasItem.getPrice().multiply(java.math.BigDecimal.valueOf(cartHasItem.getQuantity())))")
    CartItemResponse toResponse(CartHasItem cartHasItem);
    List<CartItemResponse> toResponseList(List<CartHasItem> items);
}