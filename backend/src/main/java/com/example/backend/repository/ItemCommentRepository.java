package com.example.backend.repository;

import com.example.backend.entity.ItemComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface ItemCommentRepository extends JpaRepository<ItemComment, Integer> {
    @EntityGraph(attributePaths = {"user", "reply"})
    List<ItemComment> findByItem_IdItem(Integer itemId);
}