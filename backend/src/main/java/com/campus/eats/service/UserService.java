package com.campus.eats.service;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.Order;
import com.campus.eats.domain.UserAccount;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.CouponRepository;
import com.campus.eats.repository.OrderRepository;
import com.campus.eats.repository.UserAccountRepository;
import com.campus.eats.support.CurrentUser;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 用户信息与数据概览（契约 §2.8）。 */
@Service
public class UserService {

    private final UserAccountRepository userAccountRepository;
    private final OrderRepository orderRepository;
    private final CouponRepository couponRepository;
    private final CurrentUser currentUser;

    public UserService(UserAccountRepository userAccountRepository, OrderRepository orderRepository,
                       CouponRepository couponRepository, CurrentUser currentUser) {
        this.userAccountRepository = userAccountRepository;
        this.orderRepository = orderRepository;
        this.couponRepository = couponRepository;
        this.currentUser = currentUser;
    }

    public UserAccount profile() {
        UserAccount user = userAccountRepository.findById(currentUser.id())
                .orElseThrow(() -> BizException.of(ErrorCode.UNAUTHORIZED, "用户不存在"));
        user.setLoggedIn(true);
        return user;
    }

    public Map<String, Long> overview() {
        List<Order> orders = orderRepository.findByUserIdOrderByIdDesc(currentUser.id());
        long totalAmountFen = orders.stream()
                .filter(order -> "COMPLETED".equals(order.getStatus()))
                .mapToLong(order -> order.getPayAmountFen() == null ? 0L : order.getPayAmountFen())
                .sum();
        long couponCount = couponRepository.findByUserIdOrderByThresholdFenAsc(currentUser.id()).size();
        Map<String, Long> overview = new LinkedHashMap<>();
        overview.put("orderCount", (long) orders.size());
        overview.put("totalAmountFen", totalAmountFen);
        overview.put("couponCount", couponCount);
        return overview;
    }
}
