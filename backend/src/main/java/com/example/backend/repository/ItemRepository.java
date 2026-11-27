package com.example.backend.repository;

import com.example.backend.entity.Item;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Integer> {

    List<Item> findByQuantity(Integer quantity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.idItem in :ids order by i.idItem")
    List<Item> findAllByIdForUpdate(@Param("ids") Collection<Integer> ids);
}