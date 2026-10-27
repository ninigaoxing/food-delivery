package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.OrderItem;

import java.util.List;

public interface OrderItemRepository extends BaseRepository<OrderItem> {

    List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);
}
