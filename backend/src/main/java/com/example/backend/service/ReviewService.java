package com.example.backend.service;

import com.example.backend.dto.CreateReviewRequest;
import com.example.backend.dto.ItemReviewResponse;
import com.example.backend.entity.Client;
import com.example.backend.entity.Item;
import com.example.backend.entity.ItemReview;
import com.example.backend.entity.ItemReviewId;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ItemReviewMapper;
import com.example.backend.repository.ClientRepository;
import com.example.backend.repository.ItemRepository;
import com.example.backend.repository.ItemReviewRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ItemReviewRepository itemReviewRepository;
    private final ClientRepository clientRepository;
    private final ItemRepository itemRepository;
    private final ItemReviewMapper itemReviewMapper;

    public ReviewService(ItemReviewRepository itemReviewRepository,
                         ClientRepository clientRepository,
                         ItemRepository itemRepository,
                         ItemReviewMapper itemReviewMapper) {
        this.itemReviewRepository = itemReviewRepository;
        this.clientRepository = clientRepository;
        this.itemRepository = itemRepository;
        this.itemReviewMapper = itemReviewMapper;
    }

    public List<ItemReviewResponse> getForItem(Integer itemId) {
        if (!itemRepository.existsById(itemId)) {
            throw new ResourceNotFoundException("Item", itemId);
        }
        return itemReviewMapper.toResponseList(itemReviewRepository.findByItem_IdItem(itemId));
    }

    public List<ItemReviewResponse> getByClient(Integer clientId) {
        return itemReviewMapper.toResponseList(itemReviewRepository.findByClient_IdClient(clientId));
    }

    @Transactional
    public ItemReviewResponse create(Integer clientId, CreateReviewRequest request) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client", clientId));
        Item item = itemRepository.findById(request.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item", request.getItemId()));

        ItemReviewId id = new ItemReviewId(clientId, request.getItemId());
        if (itemReviewRepository.existsById(id)) {
            throw new ConflictException("Review already exists");
        }

        ItemReview review = new ItemReview();
        review.setId(id);
        review.setClient(client);
        review.setItem(item);
        review.setReview(request.getReview());
        review.setDescription(request.getDescription());

        try {
            return itemReviewMapper.toResponse(itemReviewRepository.saveAndFlush(review));
        } catch (DataIntegrityViolationException ex) {
            // dva istovremena zahtjeva za istu recenziju
            throw new ConflictException("Review already exists");
        }
    }

    @Transactional
    public ItemReviewResponse update(Integer clientId, CreateReviewRequest request) {
        ItemReview review = itemReviewRepository.findById(new ItemReviewId(clientId, request.getItemId()))
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));

        review.setReview(request.getReview());
        review.setDescription(request.getDescription());
        return itemReviewMapper.toResponse(itemReviewRepository.save(review));
    }
}