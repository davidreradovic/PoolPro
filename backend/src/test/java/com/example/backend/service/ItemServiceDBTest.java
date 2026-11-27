package com.example.backend.service;

import com.example.backend.dto.CreateItemRequest;
import com.example.backend.dto.ItemResponse;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.UpdateItemRequest;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ImageUrlResolver;
import com.example.backend.mapper.ItemMapperImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import({ItemService.class, ItemMapperImpl.class, ImageUrlResolver.class})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:itemtest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class ItemServiceDbTest {

    @Autowired
    ItemService itemService;

    @Test
    void getById_missingItem_throwsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> itemService.getById(99999));
    }

    @Test
    void getAll_unknownSortField_throwsBadRequest() {
        var pageable = PageRequest.of(0, 10, Sort.by("passwordHash"));
        assertThrows(BadRequestException.class, () -> itemService.getAll(pageable));
    }

    @Test
    void getAll_returnsRequestedPageSortedByTitle() {
        itemService.create(request("Pumpa", 5, "100.00", "Oprema"));
        itemService.create(request("Filter", 3, "20.00", "Oprema"));

        PageResponse<ItemResponse> page = itemService.getAll(PageRequest.of(0, 1, Sort.by("title")));

        assertEquals(2, page.totalElements());
        assertEquals(1, page.content().size());
        assertEquals("Filter", page.content().get(0).getTitle());
    }

    @Test
    void update_onlyChangesProvidedFields() {
        ItemResponse created = itemService.create(request("Pumpa", 5, "100.00", "Oprema"));

        UpdateItemRequest update = new UpdateItemRequest();
        update.setTitle("Pumpa XL");
        ItemResponse updated = itemService.update(created.getIdItem(), update);

        assertEquals("Pumpa XL", updated.getTitle());
        assertEquals(5, updated.getQuantity());
        assertEquals("Oprema", updated.getCategory());
    }

    @Test
    void delete_removesItem() {
        ItemResponse created = itemService.create(request("Pumpa", 5, "100.00", "Oprema"));

        itemService.delete(created.getIdItem());

        assertThrows(ResourceNotFoundException.class, () -> itemService.getById(created.getIdItem()));
    }

    private CreateItemRequest request(String title, int quantity, String price, String category) {
        CreateItemRequest r = new CreateItemRequest();
        r.setTitle(title);
        r.setQuantity(quantity);
        r.setUnitPrice(new BigDecimal(price));
        r.setCategory(category);
        return r;
    }
}