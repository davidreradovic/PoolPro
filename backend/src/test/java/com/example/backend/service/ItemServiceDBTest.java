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

    @Test
    void getAll_sortedByUnitPrice_ascendingAndDescending() {
        itemService.create(request("Srednji", 5, "50.00", "Oprema"));
        itemService.create(request("Jeftin", 5, "10.00", "Oprema"));
        itemService.create(request("Skup", 5, "99.90", "Oprema"));

        var asc = itemService.getAll(PageRequest.of(0, 10, Sort.by("unitPrice").ascending()));
        var desc = itemService.getAll(PageRequest.of(0, 10, Sort.by("unitPrice").descending()));

        assertEquals("Jeftin", asc.content().get(0).getTitle());
        assertEquals("Skup", asc.content().get(2).getTitle());
        assertEquals("Skup", desc.content().get(0).getTitle());
        assertEquals("Jeftin", desc.content().get(2).getTitle());
    }

    @Test
    void getAll_searchMatchesTitleAndCategoryIgnoringCase() {
        itemService.create(request("Pješčani filter", 5, "200.00", "Filteri"));
        itemService.create(request("Pumpa", 5, "100.00", "Pumpe"));

        var byTitle = itemService.getAll("PUMPA", null, false, PageRequest.of(0, 10, Sort.by("title")));
        var byCategory = itemService.getAll("filteri", null, false, PageRequest.of(0, 10, Sort.by("title")));

        assertEquals(1, byTitle.totalElements());
        assertEquals("Pumpa", byTitle.content().get(0).getTitle());
        assertEquals(1, byCategory.totalElements());
        assertEquals("Pješčani filter", byCategory.content().get(0).getTitle());
    }

    @Test
    void getAll_searchTreatsPercentAndUnderscoreAsPlainCharacters() {
        itemService.create(request("Pumpa", 5, "100.00", "Oprema"));

        assertEquals(0, itemService.getAll("%", null, false, PageRequest.of(0, 10, Sort.by("title"))).totalElements());
        assertEquals(0, itemService.getAll("_umpa", null, false, PageRequest.of(0, 10, Sort.by("title"))).totalElements());
    }

    @Test
    void getAll_filtersByCategoryAndStock() {
        itemService.create(request("Pumpa", 5, "100.00", "Pumpe"));
        itemService.create(request("Filter", 0, "20.00", "Filteri"));

        var pumps = itemService.getAll(null, "Pumpe", false, PageRequest.of(0, 10, Sort.by("title")));
        var inStock = itemService.getAll(null, null, true, PageRequest.of(0, 10, Sort.by("title")));

        assertEquals(1, pumps.totalElements());
        assertEquals(1, inStock.totalElements());
        assertEquals("Pumpa", inStock.content().get(0).getTitle());
    }

    @Test
    void getCategories_returnsDistinctSortedCategories() {
        itemService.create(request("A", 1, "1.00", "Pumpe"));
        itemService.create(request("B", 1, "1.00", "Pumpe"));
        itemService.create(request("C", 1, "1.00", "Filteri"));

        assertEquals(java.util.List.of("Filteri", "Pumpe"), itemService.getCategories());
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
