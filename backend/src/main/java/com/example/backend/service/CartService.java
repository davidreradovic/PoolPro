package com.example.backend.service;

import com.example.backend.dto.AddToCartRequest;
import com.example.backend.dto.CartResponse;
import com.example.backend.entity.Cart;
import com.example.backend.entity.CartHasItem;
import com.example.backend.entity.CartHasItemId;
import com.example.backend.entity.Client;
import com.example.backend.entity.Item;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.CartMapper;
import com.example.backend.repository.CartHasItemRepository;
import com.example.backend.repository.CartRepository;
import com.example.backend.repository.ClientRepository;
import com.example.backend.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository cartRepository;
    private final CartHasItemRepository cartHasItemRepository;
    private final ItemRepository itemRepository;
    private final ClientRepository clientRepository;
    private final CartMapper cartMapper;

    public CartService(CartRepository cartRepository,
                       CartHasItemRepository cartHasItemRepository,
                       ItemRepository itemRepository,
                       ClientRepository clientRepository,
                       CartMapper cartMapper) {
        this.cartRepository = cartRepository;
        this.cartHasItemRepository = cartHasItemRepository;
        this.itemRepository = itemRepository;
        this.clientRepository = clientRepository;
        this.cartMapper = cartMapper;
    }

    public CartResponse getCart(Integer clientId) {
        return cartRepository.findByClient_IdClient(clientId)
                .map(this::toResponse)
                .orElseGet(() -> emptyResponse(clientId));
    }

    @Transactional
    public CartResponse addItem(Integer clientId, AddToCartRequest request) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client", clientId));
        Item item = itemRepository.findById(request.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item", request.getItemId()));

        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            throw new ConflictException("Item is out of stock");
        }

        Cart cart = cartRepository.findByClient_IdClient(clientId)
                .orElseGet(() -> {
                    Cart created = new Cart();
                    created.setClient(client);
                    return cartRepository.save(created);
                });

        CartHasItemId id = new CartHasItemId();
        id.setIdCart(cart.getIdCart());
        id.setIdItem(item.getIdItem());

        CartHasItem cartItem = cartHasItemRepository.findById(id).orElse(null);
        int existingQuantity = cartItem == null ? 0 : cartItem.getQuantity();
        int requestedQuantity = existingQuantity + request.getQuantity();

        if (requestedQuantity > item.getQuantity()) {
            throw new ConflictException("Only " + item.getQuantity() + " items available");
        }

        if (cartItem == null) {
            cartItem = new CartHasItem();
            cartItem.setId(id);
            cartItem.setCart(cart);
            cartItem.setItem(item);
            cartItem.setQuantity(request.getQuantity());
            cartItem.setPrice(item.getUnitPrice());
        } else {
            cartItem.setQuantity(requestedQuantity);
            cartItem.setPrice(item.getUnitPrice());
        }

        cartHasItemRepository.save(cartItem);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse updateQuantity(Integer clientId, AddToCartRequest request) {
        Cart cart = findCartOrThrow(clientId);
        CartHasItem cartItem = findCartItemOrThrow(cart, request.getItemId());
        Item item = itemRepository.findById(request.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item", request.getItemId()));

        if (request.getQuantity() > item.getQuantity()) {
            throw new ConflictException("Only " + item.getQuantity() + " items available");
        }

        cartItem.setQuantity(request.getQuantity());
        cartItem.setPrice(item.getUnitPrice());
        cartHasItemRepository.save(cartItem);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse removeItem(Integer clientId, Integer itemId) {
        Cart cart = findCartOrThrow(clientId);
        cartHasItemRepository.delete(findCartItemOrThrow(cart, itemId));
        return toResponse(cart);
    }

    @Transactional
    public void clear(Integer clientId) {
        cartRepository.findByClient_IdClient(clientId).ifPresent(cart ->
                cartHasItemRepository.deleteAll(cartHasItemRepository.findByCart_IdCart(cart.getIdCart())));
    }

    // ---------- pomoćne metode ----------

    private Cart findCartOrThrow(Integer clientId) {
        return cartRepository.findByClient_IdClient(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));
    }

    private CartHasItem findCartItemOrThrow(Cart cart, Integer itemId) {
        CartHasItemId id = new CartHasItemId();
        id.setIdCart(cart.getIdCart());
        id.setIdItem(itemId);
        return cartHasItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found in cart"));
    }

    private CartResponse toResponse(Cart cart) {
        List<CartHasItem> items = cartHasItemRepository.findByCart_IdCart(cart.getIdCart());
        BigDecimal total = items.stream()
                .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return cartMapper.toResponse(cart, items, total);
    }

    private CartResponse emptyResponse(Integer clientId) {
        CartResponse response = new CartResponse();
        response.setClientId(clientId);
        response.setItems(List.of());
        response.setTotal(BigDecimal.ZERO);
        return response;
    }
}