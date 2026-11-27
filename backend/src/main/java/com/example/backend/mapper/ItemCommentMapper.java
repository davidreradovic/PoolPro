package com.example.backend.mapper;

import com.example.backend.dto.ItemCommentResponse;
import com.example.backend.entity.ItemComment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface ItemCommentMapper {

    @Mapping(source = "item.idItem", target = "itemId")
    @Mapping(source = "user.idUser", target = "userId")
    @Mapping(source = "user.username", target = "username")
    @Mapping(source = "reply.idItemComment", target = "replyId")
    ItemCommentResponse toResponse(ItemComment itemComment);

    List<ItemCommentResponse> toResponseList(List<ItemComment> itemComments);
}