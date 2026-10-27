package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.Coupon;

import java.util.List;

public interface CouponRepository extends BaseRepository<Coupon> {

    List<Coupon> findByUserIdOrderByThresholdFenAsc(Long userId);
}
