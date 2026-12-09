package com.campus.eats.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 超时未支付订单定时取消（契约 §2.7：超时未支付自动取消）。
 *
 * <p>默认每 60 秒扫描一次，取消下单超过 15 分钟的 PENDING_PAY 订单并回补库存。
 * 测试环境通过 {@code order.timeout.enabled=false} 关闭，避免后台线程干扰断言。</p>
 */
@Component
@ConditionalOnProperty(name = "order.timeout.enabled", havingValue = "true", matchIfMissing = true)
public class OrderTimeoutScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutScheduler.class);

    private final OrderService orderService;
    private final long timeoutMinutes;

    public OrderTimeoutScheduler(OrderService orderService,
                                 @Value("${order.timeout.minutes:15}") long timeoutMinutes) {
        this.orderService = orderService;
        this.timeoutMinutes = timeoutMinutes;
    }

    @Scheduled(fixedDelayString = "${order.timeout.scan-interval-ms:60000}",
            initialDelayString = "${order.timeout.initial-delay-ms:60000}")
    public void cancelTimeoutOrders() {
        int canceled = orderService.cancelTimeoutOrders(timeoutMinutes);
        if (canceled > 0) {
            log.info("超时未支付自动取消 {} 笔订单（阈值 {} 分钟）", canceled, timeoutMinutes);
        }
    }
}
