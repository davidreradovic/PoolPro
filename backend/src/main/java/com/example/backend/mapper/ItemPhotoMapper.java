package com.example.backend.mapper;

import com.example.backend.dto.ItemPhotoResponse;
import com.example.backend.entity.ItemPhoto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = ImageUrlResolver.class)
public interface ItemPhotoMapper {

    @Mapping(source = "item.idItem", target = "itemId")
    @Mapping(source = "img", target = "imgUrl", qualifiedByName = "publicImageUrl")
    ItemPhotoResponse toResponse(ItemPhoto itemPhoto);

    List<ItemPhotoResponse> toResponseList(List<ItemPhoto> itemPhotos);
}