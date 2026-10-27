package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.Cart;

import java.util.Optional;

public interface CartRepository extends BaseRepository<Cart> {

    Optional<Cart> findByUserId(Long userId);
}
