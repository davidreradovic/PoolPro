package com.example.backend.mapper;

import com.example.backend.dto.LowStockItemResponse;
import com.example.backend.entity.Item;
import org.mapstruct.Mapper;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface LowStockItemMapper {

    LowStockItemResponse toResponse(Item item);

    List<LowStockItemResponse> toResponseList(List<Item> items);
}