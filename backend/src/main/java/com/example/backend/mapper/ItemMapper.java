package com.example.backend.mapper;

import com.example.backend.dto.CreateItemRequest;
import com.example.backend.dto.ItemResponse;
import com.example.backend.dto.UpdateItemRequest;
import com.example.backend.entity.Item;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(config = CentralMapperConfig.class, uses = ImageUrlResolver.class)
public interface ItemMapper {

    // img je naslovna slika koju servis nađe u item_photo tabeli
    @Mapping(source = "img", target = "img")
    @Mapping(source = "img", target = "imgUrl", qualifiedByName = "publicImageUrl")
    ItemResponse toResponse(Item item, String img);

    @Mapping(target = "idItem", ignore = true)
    Item toEntity(CreateItemRequest request);

    @Mapping(target = "idItem", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(UpdateItemRequest request, @MappingTarget Item item);


}