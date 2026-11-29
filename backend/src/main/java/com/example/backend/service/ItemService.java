package com.example.backend.service;

import com.example.backend.dto.CreateItemRequest;
import com.example.backend.dto.ItemResponse;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.UpdateItemRequest;
import com.example.backend.entity.Item;
import com.example.backend.entity.ItemPhoto;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ItemMapper;
import com.example.backend.repository.ItemPhotoRepository;
import com.example.backend.repository.ItemRepository;
import com.example.backend.repository.OrderHasItemRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ItemService {

    // Samo ova polja smiju u sort parametar (whitelist)
    private static final List<String> SORTABLE_FIELDS =
            List.of("idItem", "title", "quantity", "unitPrice", "category");
    private static final int FEATURED_LIMIT = 6;

    private final ItemRepository itemRepository;
    private final ItemPhotoRepository itemPhotoRepository;
    private final OrderHasItemRepository orderHasItemRepository;
    private final ItemMapper itemMapper;

    public ItemService(ItemRepository itemRepository,
                       ItemPhotoRepository itemPhotoRepository,
                       OrderHasItemRepository orderHasItemRepository,
                       ItemMapper itemMapper) {
        this.itemRepository = itemRepository;
        this.itemPhotoRepository = itemPhotoRepository;
        this.orderHasItemRepository = orderHasItemRepository;
        this.itemMapper = itemMapper;
    }

    public PageResponse<ItemResponse> getAll(Pageable pageable) {
        return getAll(null, null, false, pageable);
    }

    /**
     * Lista artikala sa pretragom (naziv/kategorija), filterom kategorije i opcionalno samo artikli na stanju.
     * Sortiranje dolazi iz pageable (npr. sort=unitPrice,asc).
     */
    public PageResponse<ItemResponse> getAll(String q, String category, boolean inStockOnly, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);

        // idItem kao dodatni kriterij, da redoslijed artikala sa istom cijenom ne "skače" između stranica
        Sort sort = pageable.getSort().getOrderFor("idItem") == null
                ? pageable.getSort().and(Sort.by("idItem"))
                : pageable.getSort();
        Pageable stable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        String categoryFilter = category == null ? "" : category.trim();
        Page<Item> page = itemRepository.search(toLikePattern(q), categoryFilter, inStockOnly, stable);
        return PageResponse.of(page, toResponses(page.getContent()));
    }

    public List<String> getCategories() {
        return itemRepository.findDistinctCategories();
    }

    public List<ItemResponse> getFeatured() {
        List<Item> topSelling = orderHasItemRepository.findTopSellingItems();
        List<Item> items = topSelling.isEmpty()
                ? itemRepository.findAll(PageRequest.of(0, FEATURED_LIMIT, Sort.by("idItem"))).getContent()
                : topSelling.stream().limit(FEATURED_LIMIT).toList();
        return toResponses(items);
    }

    public ItemResponse getById(Integer id) {
        return toResponses(List.of(findOrThrow(id))).get(0);
    }

    @Transactional
    public ItemResponse create(CreateItemRequest request) {
        Item saved = itemRepository.save(itemMapper.toEntity(request));
        return toResponses(List.of(saved)).get(0);
    }

    @Transactional
    public ItemResponse update(Integer id, UpdateItemRequest request) {
        Item item = findOrThrow(id);
        itemMapper.update(request, item);
        return toResponses(List.of(itemRepository.save(item))).get(0);
    }

    @Transactional
    public void delete(Integer id) {
        Item item = findOrThrow(id);
        itemPhotoRepository.deleteByItem_IdItem(id);
        try {
            itemRepository.delete(item);
            itemRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            // transakcija se vraća, pa se ni slike ne brišu
            throw new ConflictException(
                    "Item cannot be deleted because it is used in orders, carts, comments or reviews");
        }
    }

    // ---------- pomoćne metode ----------

    private Item findOrThrow(Integer id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item", id));
    }

    /* private void validateSort(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new BadRequestException("Cannot sort by '" + order.getProperty()
                        + "'. Allowed fields: " + String.join(", ", SORTABLE_FIELDS));
            }
        }
    }
     */

    private static final int MAX_SEARCH_LENGTH = 100;

    private static String toLikePattern(String q) {
        if (q == null || q.isBlank()) {
            return "%";
        }
        String trimmed = q.trim();
        if (trimmed.length() > MAX_SEARCH_LENGTH) {
            trimmed = trimmed.substring(0, MAX_SEARCH_LENGTH);
        }
        String escaped = trimmed.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }

    /** Mapira listu artikala uz jedan upit za slike (bez N+1). */
    private List<ItemResponse> toResponses(List<Item> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = items.stream().map(Item::getIdItem).toList();

        Map<Integer, String> firstImage = new HashMap<>();
        for (ItemPhoto photo : itemPhotoRepository.findByItem_IdItemInOrderByIdItemPhotoAsc(ids)) {
            firstImage.putIfAbsent(photo.getItem().getIdItem(), photo.getImg());
        }

        return items.stream()
                .map(item -> itemMapper.toResponse(item, firstImage.get(item.getIdItem())))
                .toList();
    }
}