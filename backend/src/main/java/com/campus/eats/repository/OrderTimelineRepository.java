package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.OrderTimeline;

import java.util.List;
import java.util.Optional;

public interface OrderTimelineRepository extends BaseRepository<OrderTimeline> {

    List<OrderTimeline> findByOrderIdOrderBySortNoAsc(Long orderId);

    Optional<OrderTimeline> findByOrderIdAndNodeStatus(Long orderId, String nodeStatus);
}
