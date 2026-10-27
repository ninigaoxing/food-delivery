package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.CartItem;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends BaseRepository<CartItem> {

    List<CartItem> findByCartIdOrderByIdAsc(Long cartId);

    Optional<CartItem> findByCartIdAndDishId(Long cartId, Long dishId);

    void deleteByCartId(Long cartId);
}
