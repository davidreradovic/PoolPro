package com.example.backend.service;

import com.example.backend.dto.*;
import com.example.backend.entity.*;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.OrderComplaintMapper;
import com.example.backend.mapper.OrderItemMapper;
import com.example.backend.mapper.OrderMapper;
import com.example.backend.repository.*;
import com.example.backend.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.backend.service.MessageService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final List<String> SORTABLE_FIELDS =
            List.of("idOrder", "totalPrice", "status", "createdAt", "address");

    private static final Map<Order.OrderStatus, Set<Order.OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            Order.OrderStatus.pending, Set.of(
                    Order.OrderStatus.in_progress, Order.OrderStatus.completed, Order.OrderStatus.cancelled),
            Order.OrderStatus.in_progress, Set.of(
                    Order.OrderStatus.completed, Order.OrderStatus.cancelled),
            Order.OrderStatus.completed, Set.of(),
            Order.OrderStatus.cancelled, Set.of()
    );

    private final OrderRepository orderRepository;
    private final OrderHasItemRepository orderHasItemRepository;
    private final OrderComplaintRepository orderComplaintRepository;
    private final CartRepository cartRepository;
    private final CartHasItemRepository cartHasItemRepository;
    private final ClientRepository clientRepository;
    private final ItemRepository itemRepository;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderComplaintMapper orderComplaintMapper;
    private final MessageService messageService;

    public OrderService(OrderRepository orderRepository,
                        OrderHasItemRepository orderHasItemRepository,
                        OrderComplaintRepository orderComplaintRepository,
                        CartRepository cartRepository,
                        CartHasItemRepository cartHasItemRepository,
                        ClientRepository clientRepository,
                        ItemRepository itemRepository,
                        OrderMapper orderMapper,
                        OrderItemMapper orderItemMapper,
                        OrderComplaintMapper orderComplaintMapper,
                        MessageService messageService) {
        this.orderRepository = orderRepository;
        this.orderHasItemRepository = orderHasItemRepository;
        this.orderComplaintRepository = orderComplaintRepository;
        this.cartRepository = cartRepository;
        this.cartHasItemRepository = cartHasItemRepository;
        this.clientRepository = clientRepository;
        this.itemRepository = itemRepository;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.orderComplaintMapper = orderComplaintMapper;
        this.messageService=messageService;
    }

    // ---------- čitanje ----------

    public PageResponse<OrderResponse> getAll(Order.OrderStatus status, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);
        Page<Order> page = status == null
                ? orderRepository.findAll(pageable)
                : orderRepository.findByStatus(status, pageable);
        return PageResponse.of(page, orderMapper.toResponseList(page.getContent()));
    }

    public PageResponse<OrderResponse> getByClient(Integer clientId, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);
        Page<Order> page = orderRepository.findByClient_IdClient(clientId, pageable);
        return PageResponse.of(page, orderMapper.toResponseList(page.getContent()));
    }

    public OrderResponse getOrder(Integer orderId, AuthenticatedUser actor) {
        Order order = findAccessibleOrder(orderId, actor);
        OrderResponse response = orderMapper.toResponse(order);
        response.setItems(orderItemMapper.toResponseList(orderHasItemRepository.findByOrder_IdOrder(orderId)));
        return response;
    }

    public List<OrderComplaintResponse> getComplaints(Integer orderId, AuthenticatedUser actor) {
        findAccessibleOrder(orderId, actor);
        return orderComplaintMapper.toResponseList(orderComplaintRepository.findByOrder_IdOrder(orderId));
    }

    // ---------- checkout ----------

    @Transactional
    public OrderResponse checkout(Integer clientId, CheckoutRequest request) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client", clientId));

        Cart cart = cartRepository.findByClientIdForUpdate(clientId)
                .orElseThrow(() -> new BadRequestException("Cart is empty"));
        List<CartHasItem> cartItems = cartHasItemRepository.findByCart_IdCart(cart.getIdCart());
        if (cartItems.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        for (CartHasItem cartItem : cartItems) {
            Item item = cartItem.getItem();
            if (item.getQuantity() == null || item.getQuantity() < cartItem.getQuantity()) {
                throw new ConflictException("Not enough stock for item: " + item.getTitle());
            }
        }

        BigDecimal total = cartItems.stream()
                .map(ci -> ci.getItem().getUnitPrice().multiply(BigDecimal.valueOf(ci.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order();
        order.setClient(client);
        order.setAddress(request.getAddress());
        order.setStatus(Order.OrderStatus.pending);
        order.setTotalPrice(total);
        Order saved = orderRepository.save(order);

        List<OrderHasItem> orderItems = cartItems.stream().map(ci -> {
            OrderHasItem orderItem = new OrderHasItem();
            orderItem.setId(new OrderHasItemId(saved.getIdOrder(), ci.getItem().getIdItem()));
            orderItem.setOrder(saved);
            orderItem.setItem(ci.getItem());
            orderItem.setQuantity(ci.getQuantity());
            orderItem.setPrice(ci.getItem().getUnitPrice());
            return orderItem;
        }).toList();

        orderHasItemRepository.saveAll(orderItems);
        cartHasItemRepository.deleteAll(cartItems);

        OrderResponse response = orderMapper.toResponse(saved);
        response.setItems(orderItemMapper.toResponseList(orderItems));
        response.setMessage("Order created successfully");
        return response;
    }

    // ---------- status i zaliha ----------

    @Transactional
    public OrderResponse updateStatus(Integer orderId, Order.OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        Order.OrderStatus previous = order.getStatus();

        if (previous != newStatus) {
            if (!ALLOWED_TRANSITIONS.get(previous).contains(newStatus)) {
                throw new ConflictException("Order status cannot change from " + previous + " to " + newStatus);
            }

            if (previous == Order.OrderStatus.pending
                    && (newStatus == Order.OrderStatus.in_progress || newStatus == Order.OrderStatus.completed)) {
                deductStock(orderId);
            } else if (previous == Order.OrderStatus.in_progress && newStatus == Order.OrderStatus.cancelled) {
                restoreStock(orderId);
            }

            order.setStatus(newStatus);
            order = orderRepository.save(order);
        }

        OrderResponse response = orderMapper.toResponse(order);
        response.setMessage("Order status updated");
        return response;
    }

    private void deductStock(Integer orderId) {
        List<OrderHasItem> orderItems = orderHasItemRepository.findByOrder_IdOrder(orderId);
        Map<Integer, Item> lockedItems = lockItems(orderItems);

        for (OrderHasItem orderItem : orderItems) {
            Item item = lockedItems.get(orderItem.getItem().getIdItem());
            int current = item.getQuantity() == null ? 0 : item.getQuantity();
            if (current < orderItem.getQuantity()) {
                throw new ConflictException("Not enough stock for item: " + item.getTitle());
            }
        }

        for (OrderHasItem orderItem : orderItems) {
            Item item = lockedItems.get(orderItem.getItem().getIdItem());
            item.setQuantity(item.getQuantity() - orderItem.getQuantity());
        }
    }

    private void restoreStock(Integer orderId) {
        List<OrderHasItem> orderItems = orderHasItemRepository.findByOrder_IdOrder(orderId);
        Map<Integer, Item> lockedItems = lockItems(orderItems);

        for (OrderHasItem orderItem : orderItems) {
            Item item = lockedItems.get(orderItem.getItem().getIdItem());
            int current = item.getQuantity() == null ? 0 : item.getQuantity();
            item.setQuantity(current + orderItem.getQuantity());
        }
    }

    private Map<Integer, Item> lockItems(List<OrderHasItem> orderItems) {
        List<Integer> ids = orderItems.stream().map(oi -> oi.getItem().getIdItem()).toList();
        return itemRepository.findAllByIdForUpdate(ids).stream()
                .collect(Collectors.toMap(Item::getIdItem, Function.identity()));
    }

    // ---------- prigovori ----------

    @Transactional
    public OrderComplaintResponse createComplaint(Integer orderId, CreateComplaintRequest request,
                                                  AuthenticatedUser actor) {
        Order order = findAccessibleOrder(orderId, actor);

        OrderComplaint complaint = new OrderComplaint();
        complaint.setOrder(order);
        complaint.setComment(request.getComment());
        OrderComplaint saved = orderComplaintRepository.save(complaint);

        notifySupervisors(order, saved);
        return orderComplaintMapper.toResponse(saved);
    }

    private void notifySupervisors(Order order, OrderComplaint complaint) {
        User clientUser = order.getClient().getUser();
        if (clientUser == null) {
            return;
        }

        String content = "[[ORDER_COMPLAINT id_order_complaint=\""
                + complaint.getIdOrderComplaint()
                + "\" order_id=\""
                + order.getIdOrder()
                + "\"]]\n"
                + complaint.getComment();

        messageService.sendToAllSupervisors(clientUser, content);
    }

    // ---------- pristup (IDOR zaštita) ----------

    /** Supervizor vidi sve; klijent samo svoje. Tuđa narudžba izgleda kao da ne postoji (404). */
    private Order findAccessibleOrder(Integer orderId, AuthenticatedUser actor) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        boolean supervisor = "SUPERVISOR".equals(actor.role());
        if (!supervisor && !order.getClient().getIdClient().equals(actor.id())) {
            throw new ResourceNotFoundException("Order", orderId);
        }
        return order;
    }
}