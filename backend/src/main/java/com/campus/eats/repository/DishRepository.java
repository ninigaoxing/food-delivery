package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.Dish;

import java.util.List;

public interface DishRepository extends BaseRepository<Dish> {

    List<Dish> findByShopIdOrderByIdAsc(Long shopId);
}
