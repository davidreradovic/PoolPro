package com.example.backend.repository;

import com.example.backend.entity.ItemReview;
import com.example.backend.entity.ItemReviewId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface ItemReviewRepository extends JpaRepository<ItemReview, ItemReviewId> {
    @EntityGraph(attributePaths = {"client", "client.user", "item"})
    List<ItemReview> findByItem_IdItem(Integer itemId);

    @EntityGraph(attributePaths = {"client", "client.user", "item"})
    List<ItemReview> findByClient_IdClient(Integer clientId);
}