package com.example.backend.mapper;

import com.example.backend.dto.ItemReviewResponse;
import com.example.backend.entity.ItemReview;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface ItemReviewMapper {

    @Mapping(source = "client.idClient", target = "clientId")
    @Mapping(source = "client.user.username", target = "clientUsername")
    @Mapping(source = "item.idItem", target = "itemId")
    @Mapping(source = "item.title", target = "itemTitle")
    @Mapping(source = "review", target = "review")
    @Mapping(source = "description", target = "description")
    ItemReviewResponse toResponse(ItemReview itemReview);

    List<ItemReviewResponse> toResponseList(List<ItemReview> itemReviews);
}