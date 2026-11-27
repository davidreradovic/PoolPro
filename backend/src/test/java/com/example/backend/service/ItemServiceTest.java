package com.example.backend.service;

import com.example.backend.entity.Item;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ItemMapper;
import com.example.backend.repository.ItemPhotoRepository;
import com.example.backend.repository.ItemRepository;
import com.example.backend.repository.OrderHasItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock ItemRepository itemRepository;
    @Mock ItemPhotoRepository itemPhotoRepository;
    @Mock OrderHasItemRepository orderHasItemRepository;
    @Mock ItemMapper itemMapper;
    @InjectMocks ItemService itemService;

    @Test
    void getById_missingItem_throwsNotFound() {
        when(itemRepository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> itemService.getById(99));
    }

    @Test
    void getAll_unknownSortField_throwsBadRequest() {
        var pageable = PageRequest.of(0, 10, Sort.by("passwordHash"));
        assertThrows(BadRequestException.class, () -> itemService.getAll(pageable));
    }

    @Test
    void delete_itemUsedElsewhere_throwsConflict() {
        when(itemRepository.findById(1)).thenReturn(Optional.of(new Item()));
        doThrow(DataIntegrityViolationException.class).when(itemRepository).flush();
        assertThrows(ConflictException.class, () -> itemService.delete(1));
    }
}