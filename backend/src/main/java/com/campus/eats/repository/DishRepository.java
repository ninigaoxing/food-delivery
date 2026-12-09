package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.Dish;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DishRepository extends BaseRepository<Dish> {

    List<Dish> findByShopIdOrderByIdAsc(Long shopId);

    /**
     * 原子扣库存：只有库存足够时才更新，返回受影响行数。
     * 避免「先查再减」在并发下超卖。
     */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Dish d SET d.stock = d.stock - :quantity WHERE d.id = :id AND d.stock >= :quantity")
    int deductStock(@Param("id") Long id, @Param("quantity") int quantity);
}
