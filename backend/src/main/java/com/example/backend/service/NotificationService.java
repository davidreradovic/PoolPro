package com.example.backend.service;

import com.example.backend.dto.NotificationResponse;
import com.example.backend.mapper.LowStockItemMapper;
import com.example.backend.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final ItemRepository itemRepository;
    private final LowStockItemMapper lowStockItemMapper;

    public NotificationService(ItemRepository itemRepository, LowStockItemMapper lowStockItemMapper) {
        this.itemRepository = itemRepository;
        this.lowStockItemMapper = lowStockItemMapper;
    }

    public NotificationResponse getSupervisorNotifications() {
        NotificationResponse response = new NotificationResponse();
        response.setLowStockItems(lowStockItemMapper.toResponseList(itemRepository.findByQuantity(0)));
        return response;
    }
}