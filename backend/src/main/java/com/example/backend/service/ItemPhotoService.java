package com.example.backend.service;

import com.example.backend.dto.ItemPhotoRequest;
import com.example.backend.dto.ItemPhotoResponse;
import com.example.backend.entity.Item;
import com.example.backend.entity.ItemPhoto;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ItemPhotoMapper;
import com.example.backend.repository.ItemPhotoRepository;
import com.example.backend.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.example.backend.exception.BadRequestException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ItemPhotoService {

    private static final int MAX_TITLE_LENGTH = 45;

    private final ItemPhotoRepository itemPhotoRepository;
    private final ItemRepository itemRepository;
    private final ImageStorageService imageStorageService;
    private final ItemPhotoMapper itemPhotoMapper;

    public ItemPhotoService(ItemPhotoRepository itemPhotoRepository,
                            ItemRepository itemRepository,
                            ImageStorageService imageStorageService,
                            ItemPhotoMapper itemPhotoMapper) {
        this.itemPhotoRepository = itemPhotoRepository;
        this.itemRepository = itemRepository;
        this.imageStorageService = imageStorageService;
        this.itemPhotoMapper = itemPhotoMapper;
    }

    public List<ItemPhotoResponse> getPhotos(Integer itemId) {
        return itemPhotoMapper.toResponseList(itemPhotoRepository.findByItem_IdItem(itemId));
    }

    @Transactional
    public ItemPhotoResponse addByPath(ItemPhotoRequest request) {
        if (!ImageStorageService.isUploadedPath(request.getImg())) {
            throw new BadRequestException("Image path must point to an uploaded file");
        }
        Item item = findItem(request.getItemId());
        return save(item, request.getTitle(), request.getImg());
    }

    @Transactional
    public ItemPhotoResponse upload(Integer itemId, MultipartFile file, String title, boolean replaceExisting) {
        Item item = findItem(itemId);
        String imagePath = imageStorageService.store(file, "item_" + itemId);

        if (replaceExisting) {
            itemPhotoRepository.deleteByItem_IdItem(itemId);
        }
        return save(item, normalizeTitle(title, item.getTitle()), imagePath);
    }

    private ItemPhotoResponse save(Item item, String title, String imagePath) {
        ItemPhoto photo = new ItemPhoto();
        photo.setItem(item);
        photo.setTitle(title);
        photo.setImg(imagePath);
        return itemPhotoMapper.toResponse(itemPhotoRepository.save(photo));
    }

    private Item findItem(Integer itemId) {
        return itemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item", itemId));
    }

    private String normalizeTitle(String title, String fallback) {
        String value = title == null || title.isBlank() ? fallback : title.trim();
        if (value == null || value.isBlank()) {
            value = "Item photo";
        }
        return value.length() > MAX_TITLE_LENGTH ? value.substring(0, MAX_TITLE_LENGTH) : value;
    }
}