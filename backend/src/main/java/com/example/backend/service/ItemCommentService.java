package com.example.backend.service;

import com.example.backend.dto.CreateItemCommentRequest;
import com.example.backend.dto.ItemCommentResponse;
import com.example.backend.entity.Item;
import com.example.backend.entity.ItemComment;
import com.example.backend.entity.User;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ItemCommentMapper;
import com.example.backend.repository.ItemCommentRepository;
import com.example.backend.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ItemCommentService {

    private final ItemCommentRepository itemCommentRepository;
    private final ItemRepository itemRepository;
    private final ActiveUserResolver activeUserResolver;
    private final ItemCommentMapper itemCommentMapper;

    public ItemCommentService(ItemCommentRepository itemCommentRepository,
                              ItemRepository itemRepository,
                              ActiveUserResolver activeUserResolver,
                              ItemCommentMapper itemCommentMapper) {
        this.itemCommentRepository = itemCommentRepository;
        this.itemRepository = itemRepository;
        this.activeUserResolver = activeUserResolver;
        this.itemCommentMapper = itemCommentMapper;
    }

    public List<ItemCommentResponse> getComments(Integer itemId) {
        if (!itemRepository.existsById(itemId)) {
            throw new ResourceNotFoundException("Item", itemId);
        }
        return itemCommentMapper.toResponseList(itemCommentRepository.findByItem_IdItem(itemId));
    }

    @Transactional
    public ItemCommentResponse create(CreateItemCommentRequest request, Integer actorId) {
        User user = activeUserResolver.require(actorId);
        Item item = itemRepository.findById(request.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item", request.getItemId()));

        ItemComment reply = null;
        if (request.getReplyId() != null) {
            reply = itemCommentRepository.findById(request.getReplyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Comment", request.getReplyId()));
            if (!reply.getItem().getIdItem().equals(item.getIdItem())) {
                throw new BadRequestException("Reply must belong to the same item");
            }
        }

        ItemComment comment = new ItemComment();
        comment.setItem(item);
        comment.setUser(user);
        comment.setContent(request.getContent());
        comment.setReply(reply);

        return itemCommentMapper.toResponse(itemCommentRepository.save(comment));
    }
}