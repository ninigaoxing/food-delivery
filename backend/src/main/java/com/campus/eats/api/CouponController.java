package com.campus.eats.api;

import com.campus.eats.common.Result;
import com.campus.eats.domain.Coupon;
import com.campus.eats.service.CouponService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 优惠券接口（契约 §2.5）。 */
@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping("/available")
    public Result<List<Coupon>> available(@RequestParam(required = false) Long shopId,
                                          @RequestParam(required = false, defaultValue = "0") long amountFen) {
        return Result.ok(couponService.available(amountFen));
    }

    @PostMapping("/{couponId}/claim")
    public Result<Map<String, Boolean>> claim(@PathVariable long couponId) {
        return Result.ok(couponService.claim(couponId));
    }
}
