package com.example.backend.repository;

import com.example.backend.entity.OrderHasItem;
import com.example.backend.entity.OrderHasItemId;
import com.example.backend.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;

public interface OrderHasItemRepository extends JpaRepository<OrderHasItem, OrderHasItemId> {
    @EntityGraph(attributePaths = "item")
    List<OrderHasItem> findByOrder_IdOrder(Integer idOrder);

    @Query("""
            select ohi.item
            from OrderHasItem ohi
            group by ohi.item
            order by sum(ohi.quantity) desc
            """)
    List<Item> findTopSellingItems();
}
