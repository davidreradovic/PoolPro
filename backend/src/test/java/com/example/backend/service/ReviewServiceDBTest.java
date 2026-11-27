package com.example.backend.service;
import com.example.backend.dto.*;
import com.example.backend.exception.*;
import com.example.backend.mapper.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.math.BigDecimal;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ReviewService.class, ItemReviewMapperImpl.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:reviewtest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class ReviewServiceDbTest {

    @Autowired ReviewService reviewService;
    @Autowired TestData data;

    @Test
    void create_savesReviewForCurrentClient() {
        Integer client = data.newClient("anna");
        Integer item = data.newItem(5, "10.00");

        ItemReviewResponse review = reviewService.create(client, request(item, "4.5", "Great"));

        assertEquals(client, review.getClientId());
        assertEquals(0, new BigDecimal("4.5").compareTo(review.getReview()));
    }

    @Test
    void create_twiceForSameItem_throwsConflict() {
        Integer client = data.newClient("anna");
        Integer item = data.newItem(5, "10.00");
        reviewService.create(client, request(item, "4.0", "Good"));

        assertThrows(ConflictException.class, () -> reviewService.create(client, request(item, "5.0", "Again")));
    }

    @Test
    void create_unknownItem_throwsNotFound() {
        Integer client = data.newClient("anna");

        assertThrows(ResourceNotFoundException.class,
                () -> reviewService.create(client, request(99999, "4.0", "Hi")));
    }

    @Test
    void update_changesOwnReview() {
        Integer client = data.newClient("anna");
        Integer item = data.newItem(5, "10.00");
        reviewService.create(client, request(item, "4.0", "Good"));

        ItemReviewResponse updated = reviewService.update(client, request(item, "2.0", "Changed my mind"));

        assertEquals(0, new BigDecimal("2.0").compareTo(updated.getReview()));
        assertEquals("Changed my mind", updated.getDescription());
    }

    @Test
    void update_withoutExistingReview_throwsNotFound() {
        Integer client = data.newClient("anna");
        Integer other = data.newClient("marko");
        Integer item = data.newItem(5, "10.00");
        reviewService.create(other, request(item, "4.0", "Marko's review"));

        assertThrows(ResourceNotFoundException.class,
                () -> reviewService.update(client, request(item, "1.0", "Hijack")));
    }

    @Test
    void getByClient_returnsOnlyOwnReviews() {
        Integer anna = data.newClient("anna");
        Integer marko = data.newClient("marko");
        Integer item = data.newItem(5, "10.00");
        reviewService.create(anna, request(item, "4.0", "A"));
        reviewService.create(marko, request(item, "3.0", "M"));

        assertEquals(1, reviewService.getByClient(anna).size());
    }

    @Test
    void getForItem_returnsAllReviewsOfItem() {
        Integer anna = data.newClient("anna");
        Integer marko = data.newClient("marko");
        Integer item = data.newItem(5, "10.00");
        reviewService.create(anna, request(item, "4.0", "A"));
        reviewService.create(marko, request(item, "3.0", "M"));

        assertEquals(2, reviewService.getForItem(item).size());
    }

    @Test
    void getForItem_unknownItem_throwsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> reviewService.getForItem(99999));
    }

    private CreateReviewRequest request(Integer itemId, String review, String description) {
        CreateReviewRequest r = new CreateReviewRequest();
        r.setItemId(itemId);
        r.setReview(new BigDecimal(review));
        r.setDescription(description);
        return r;
    }
}
