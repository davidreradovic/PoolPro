package com.example.backend.service;
import com.example.backend.dto.*;
import com.example.backend.entity.*;
import com.example.backend.exception.*;
import com.example.backend.mapper.*;
import com.example.backend.repository.*;
import com.example.backend.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({OrderService.class, CartService.class,
        OrderMapperImpl.class, OrderItemMapperImpl.class, OrderComplaintMapperImpl.class,
        CartMapperImpl.class, CartItemMapperImpl.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:ordertest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class OrderServiceDbTest {

    @Autowired OrderService orderService;
    @Autowired CartService cartService;
    @Autowired UserRepository userRepository;
    @Autowired ClientRepository clientRepository;
    @Autowired ItemRepository itemRepository;

    @Test
    void checkout_createsOrderAndClearsCart() {
        Integer client = newClient("anna");
        Integer item = newItem(10, "25.50");
        cartService.addItem(client, cartRequest(item, 2));

        OrderResponse order = orderService.checkout(client, checkoutRequest());

        assertEquals(0, new BigDecimal("51.00").compareTo(order.getTotalPrice()));
        assertEquals(1, order.getItems().size());
        assertTrue(cartService.getCart(client).getItems().isEmpty());
    }

    @Test
    void checkout_withEmptyCart_throwsBadRequest() {
        Integer client = newClient("anna");
        assertThrows(BadRequestException.class, () -> orderService.checkout(client, checkoutRequest()));
    }

    @Test
    void getOrder_ofAnotherClient_throwsNotFound() {
        Integer anna = newClient("anna");
        Integer marko = newClient("marko");
        Integer order = createOrder(anna, newItem(10, "5.00"));

        assertThrows(ResourceNotFoundException.class,
                () -> orderService.getOrder(order, actor(marko, "CLIENT")));
    }

    @Test
    void getOrder_asSupervisor_returnsAnyOrder() {
        Integer anna = newClient("anna");
        Integer order = createOrder(anna, newItem(10, "5.00"));

        OrderResponse response = orderService.getOrder(order, actor(99999, "SUPERVISOR"));

        assertEquals(order, response.getIdOrder());
    }

    @Test
    void createComplaint_onAnotherClientsOrder_throwsNotFound() {
        Integer anna = newClient("anna");
        Integer marko = newClient("marko");
        Integer order = createOrder(anna, newItem(10, "5.00"));

        CreateComplaintRequest request = new CreateComplaintRequest();
        request.setComment("Broken");

        assertThrows(ResourceNotFoundException.class,
                () -> orderService.createComplaint(order, request, actor(marko, "CLIENT")));
    }

    @Test
    void getByClient_returnsOnlyThatClientsOrders() {
        Integer anna = newClient("anna");
        Integer marko = newClient("marko");
        Integer item = newItem(10, "5.00");
        createOrder(anna, item);
        createOrder(marko, item);

        PageResponse<OrderResponse> page = orderService.getByClient(anna, PageRequest.of(0, 10));

        assertEquals(1, page.totalElements());
        assertEquals(anna, page.content().get(0).getClientId());
    }

    @Test
    void getAll_unknownSortField_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> orderService.getAll(null, PageRequest.of(0, 10, Sort.by("client"))));
    }

    @Test
    void updateStatus_toInProgress_deductsStock() {
        Integer item = newItem(10, "5.00");
        Integer order = createOrder(newClient("anna"), item, 3);

        orderService.updateStatus(order, Order.OrderStatus.in_progress);

        assertEquals(7, itemRepository.findById(item).orElseThrow().getQuantity());
    }

    @Test
    void updateStatus_backToPending_throwsConflict() {
        Integer order = createOrder(newClient("anna"), newItem(10, "5.00"));
        orderService.updateStatus(order, Order.OrderStatus.in_progress);

        assertThrows(ConflictException.class,
                () -> orderService.updateStatus(order, Order.OrderStatus.pending));
    }

    @Test
    void updateStatus_cancelAfterInProgress_restoresStock() {
        Integer item = newItem(10, "5.00");
        Integer order = createOrder(newClient("anna"), item, 3);
        orderService.updateStatus(order, Order.OrderStatus.in_progress);

        orderService.updateStatus(order, Order.OrderStatus.cancelled);

        assertEquals(10, itemRepository.findById(item).orElseThrow().getQuantity());
    }

    // ---------- pomoćne metode (newClient i newItem kopirajte iz CartServiceDbTest) ----------

    private Integer createOrder(Integer clientId, Integer itemId) {
        return createOrder(clientId, itemId, 1);
    }

    private Integer createOrder(Integer clientId, Integer itemId, int quantity) {
        cartService.addItem(clientId, cartRequest(itemId, quantity));
        return orderService.checkout(clientId, checkoutRequest()).getIdOrder();
    }

    private AuthenticatedUser actor(Integer id, String role) {
        return new AuthenticatedUser(id, "test", role);
    }

    private AddToCartRequest cartRequest(Integer itemId, int quantity) {
        AddToCartRequest r = new AddToCartRequest();
        r.setItemId(itemId);
        r.setQuantity(quantity);
        return r;
    }

    private CheckoutRequest checkoutRequest() {
        CheckoutRequest r = new CheckoutRequest();
        r.setAddress("Test 1");
        return r;
    }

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
}
