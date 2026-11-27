package com.example.backend.mapper;

import com.example.backend.dto.CartResponse;
import com.example.backend.entity.CartHasItem;
import com.example.backend.entity.Cart;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;
import java.math.BigDecimal;

@Mapper(config = CentralMapperConfig.class, uses = CartItemMapper.class)
public interface CartMapper {
    @Mapping(source = "cart.idCart", target = "idCart")
    @Mapping(source = "cart.client.idClient", target = "clientId")
    @Mapping(source = "items", target = "items")
    @Mapping(source = "total", target = "total")
    CartResponse toResponse(Cart cart, List<CartHasItem> items, BigDecimal total);
}
