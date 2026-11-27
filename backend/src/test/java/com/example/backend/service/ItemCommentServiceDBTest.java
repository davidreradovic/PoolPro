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


@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ItemCommentService.class, ActiveUserResolver.class, ItemCommentMapperImpl.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:itemcommenttest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class ItemCommentServiceDbTest {

    @Autowired ItemCommentService itemCommentService;
    @Autowired TestData data;

    @Test
    void create_succeeds() {
        Integer user = data.newClient("anna");
        Integer item = data.newItem(5, "10.00");

        ItemCommentResponse comment = itemCommentService.create(request(item, null, "Nice"), user);

        assertEquals(item, comment.getItemId());
        assertEquals("anna", comment.getUsername());
    }

    @Test
    void create_unknownItem_throwsNotFound() {
        Integer user = data.newClient("anna");

        assertThrows(ResourceNotFoundException.class,
                () -> itemCommentService.create(request(99999, null, "Hi"), user));
    }

    @Test
    void create_byInactiveUser_throwsForbidden() {
        Integer user = data.newClient("anna");
        Integer item = data.newItem(5, "10.00");
        data.deactivateUser(user);

        assertThrows(ForbiddenException.class,
                () -> itemCommentService.create(request(item, null, "Hi"), user));
    }

    @Test
    void create_replyToCommentOfAnotherItem_throwsBadRequest() {
        Integer user = data.newClient("anna");
        Integer first = data.newItem(5, "10.00");
        Integer second = data.newItem(5, "10.00");
        Integer parent = itemCommentService.create(request(first, null, "On first"), user).getIdItemComment();

        assertThrows(BadRequestException.class,
                () -> itemCommentService.create(request(second, parent, "Reply"), user));
    }

    @Test
    void getComments_returnsOnlyThatItemsComments() {
        Integer user = data.newClient("anna");
        Integer first = data.newItem(5, "10.00");
        Integer second = data.newItem(5, "10.00");
        itemCommentService.create(request(first, null, "A"), user);
        itemCommentService.create(request(second, null, "B"), user);

        assertEquals(1, itemCommentService.getComments(first).size());
    }

    @Test
    void getComments_unknownItem_throwsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> itemCommentService.getComments(99999));
    }

    private CreateItemCommentRequest request(Integer itemId, Integer replyId, String content) {
        CreateItemCommentRequest r = new CreateItemCommentRequest();
        r.setItemId(itemId);
        r.setReplyId(replyId);
        r.setContent(content);
        return r;
    }
}