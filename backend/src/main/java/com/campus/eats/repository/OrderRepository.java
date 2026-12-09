package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.Order;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends BaseRepository<Order> {

    List<Order> findByUserIdOrderByIdDesc(Long userId);

    Optional<Order> findByOrderNoAndUserId(String orderNo, Long userId);

    boolean existsByOrderNoAndUserId(String orderNo, Long userId);

    /** 超时未支付扫描：按状态 + 下单时间（yyyy-MM-dd HH:mm:ss 字符串可直接比较）。 */
    List<Order> findByStatusAndOrderTimeBefore(String status, String orderTime);
}
