package com.example.backend.service;

import com.example.backend.dto.AddToCartRequest;
import com.example.backend.dto.CartResponse;
import com.example.backend.entity.Client;
import com.example.backend.entity.Item;
import com.example.backend.entity.User;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.CartItemMapperImpl;
import com.example.backend.mapper.CartMapperImpl;
import com.example.backend.repository.ClientRepository;
import com.example.backend.repository.ItemRepository;
import com.example.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({CartService.class, CartMapperImpl.class, CartItemMapperImpl.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:carttest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class CartServiceDbTest {

    @Autowired CartService cartService;
    @Autowired UserRepository userRepository;
    @Autowired ClientRepository clientRepository;
    @Autowired ItemRepository itemRepository;

    @Test
    void addItem_createsCartWithTotal() {
        Integer client = newClient("ana");
        Integer item = newItem(10, "25.50");

        CartResponse cart = cartService.addItem(client, request(item, 2));

        assertEquals(client, cart.getClientId());
        assertEquals(1, cart.getItems().size());
        assertEquals(0, new BigDecimal("51.00").compareTo(cart.getTotal()));
    }

    @Test
    void addItem_sameItemTwice_sumsQuantity() {
        Integer client = newClient("ana");
        Integer item = newItem(10, "25.50");

        cartService.addItem(client, request(item, 2));
        CartResponse cart = cartService.addItem(client, request(item, 3));

        assertEquals(1, cart.getItems().size());
        assertEquals(5, cart.getItems().get(0).getQuantity());
    }

    @Test
    void addItem_moreThanStock_throwsConflict() {
        Integer client = newClient("ana");
        Integer item = newItem(3, "10.00");

        assertThrows(ConflictException.class, () -> cartService.addItem(client, request(item, 4)));
    }

    @Test
    void getCart_withoutCart_returnsEmptyResponse() {
        Integer client = newClient("ana");

        CartResponse cart = cartService.getCart(client);

        assertTrue(cart.getItems().isEmpty());
        assertEquals(0, BigDecimal.ZERO.compareTo(cart.getTotal()));
    }

    @Test
    void carts_ofDifferentClients_areIndependent() {
        Integer anna = newClient("ana");
        Integer marko = newClient("marko");
        Integer item = newItem(10, "5.00");

        cartService.addItem(anna, request(item, 1));

        assertEquals(1, cartService.getCart(anna).getItems().size());
        assertTrue(cartService.getCart(marko).getItems().isEmpty());
    }

    @Test
    void removeItem_notInCart_throwsNotFound() {
        Integer client = newClient("ana");
        Integer item = newItem(10, "5.00");
        cartService.addItem(client, request(item, 1));

        assertThrows(ResourceNotFoundException.class, () -> cartService.removeItem(client, 99999));
    }

    // ---------- pomoćne metode ----------

    private Integer newClient(String username) {
        User user = new User();
        user.setUsername(username);
        user.setFirstName("Test");
        user.setLastName("User");
        user.setEmail(username + "@test.com");
        user.setPhone("065123456");
        user.setPasswordHash("x");
        user.setStatus(User.UserStatus.active);
        user = userRepository.save(user);

        Client client = new Client();
        client.setUser(user);
        return clientRepository.save(client).getIdClient();
    }

    private Integer newItem(int quantity, String price) {
        Item item = new Item();
        item.setTitle("Pumpa");
        item.setQuantity(quantity);
        item.setUnitPrice(new BigDecimal(price));
        item.setCategory("Oprema");
        return itemRepository.save(item).getIdItem();
    }

    private AddToCartRequest request(Integer itemId, int quantity) {
        AddToCartRequest r = new AddToCartRequest();
        r.setItemId(itemId);
        r.setQuantity(quantity);
        return r;
    }
}