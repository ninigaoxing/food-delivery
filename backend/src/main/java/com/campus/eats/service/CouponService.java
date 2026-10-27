package com.campus.eats.service;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.Coupon;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.CouponRepository;
import com.campus.eats.support.CurrentUser;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** 优惠券（契约 §2.5）。 */
@Service
public class CouponService {

    private final CouponRepository couponRepository;
    private final CurrentUser currentUser;

    public CouponService(CouponRepository couponRepository, CurrentUser currentUser) {
        this.couponRepository = couponRepository;
        this.currentUser = currentUser;
    }

    /** 可用券列表：按实付金额计算是否可用与距门槛差额。 */
    public List<Coupon> available(long amountFen) {
        List<Coupon> coupons = couponRepository.findByUserIdOrderByThresholdFenAsc(currentUser.id());
        for (Coupon coupon : coupons) {
            long threshold = coupon.getThresholdFen() == null ? 0L : coupon.getThresholdFen();
            coupon.setAvailable(amountFen >= threshold);
            coupon.setGapFen(Math.max(0L, threshold - amountFen));
        }
        return coupons;
    }

    public Map<String, Boolean> claim(long couponId) {
        couponRepository.findById(couponId)
                .orElseThrow(() -> BizException.of(ErrorCode.PARAM_INVALID, "优惠券不存在"));
        return Map.of("claimed", true);
    }
}
