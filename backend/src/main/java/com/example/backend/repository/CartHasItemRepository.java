package com.example.backend.repository;

import com.example.backend.entity.CartHasItem;
import com.example.backend.entity.CartHasItemId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface CartHasItemRepository extends JpaRepository<CartHasItem, CartHasItemId> {
    List<CartHasItem> findByCart_IdCart(Integer idCart);

}

