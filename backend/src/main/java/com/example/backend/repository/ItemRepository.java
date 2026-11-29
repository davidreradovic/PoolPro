package com.example.backend.repository;

import com.example.backend.entity.Item;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    /**
     * Pretraga po nazivu i kategoriji + filter po kategoriji i zalihama.
     * pattern je već pripremljen LIKE izraz (npr. "%filter%"), a category prazan string znači "sve".
     * Za escape se koristi '!' da korisnik ne može ubaciti % i _ kao džokere.
     */
    @Query("""
            select i from Item i
            where (lower(i.title) like :pattern escape '!' or lower(i.category) like :pattern escape '!')
              and (:category = '' or i.category = :category)
              and (:inStockOnly = false or i.quantity > 0)
            """)
    Page<Item> search(@Param("pattern") String pattern,
                      @Param("category") String category,
                      @Param("inStockOnly") boolean inStockOnly,
                      Pageable pageable);

    @Query("select distinct i.category from Item i order by i.category")
    List<String> findDistinctCategories();
}
