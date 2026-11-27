package com.example.backend.mapper;

import com.example.backend.dto.MessageResponse;
import com.example.backend.entity.Message;
import com.example.backend.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(config = CentralMapperConfig.class)
public interface MessageMapper {

    @Mapping(source = "sender.idUser", target = "senderId")
    @Mapping(source = "sender", target = "senderName", qualifiedByName = "fullName")
    @Mapping(source = "receiver.idUser", target = "receiverId")
    @Mapping(source = "receiver", target = "receiverName", qualifiedByName = "fullName")
    MessageResponse toResponse(Message message);

    List<MessageResponse> toResponseList(List<Message> messages);

    @Named("fullName")
    default String fullName(User user) {
        return user == null ? null : user.getFirstName() + " " + user.getLastName();
    }
}