package com.campus.eats.order;

import com.jayway.jsonpath.JsonPath;
import com.campus.eats.service.OrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 订单状态机测试：下单 → 支付 → 取消/完成 的合法与非法流转。
 *
 * <p>用真实 HTTP + H2（security.enabled=false，当前用户固定为 1）。每个用例开始前通过
 * JdbcTemplate 插入指定状态订单，结束后清理本用例创建的订单，避免影响其他测试的种子数据断言。</p>
 *
 * <p>状态机约定（与 {@code OrderService}、前端 {@code utils/order.ts} 一致）：
 * PENDING_PAY → PENDING_ACCEPT → ACCEPTED → DELIVERING → COMPLETED；
 * 仅 PENDING_PAY / PENDING_ACCEPT 可取消；仅 DELIVERING 可确认收货。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class OrderStateMachineTest {

    private static final String SUBMIT_BODY = """
            {"shopId":1,"addressId":1,"items":[{"dishId":101,"quantity":1}],"payMethod":"微信支付"}
            """;

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final List<String> createdOrderNos = new ArrayList<>();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OrderService orderService;

    @AfterEach
    void cleanUp() {
        for (String orderNo : createdOrderNos) {
            Long id = jdbcTemplate.queryForObject(
                    "SELECT id FROM orders WHERE order_no = ?", Long.class, orderNo);
            if (id != null) {
                jdbcTemplate.update("DELETE FROM order_item WHERE order_id = ?", id);
                jdbcTemplate.update("DELETE FROM order_timeline WHERE order_id = ?", id);
                jdbcTemplate.update("DELETE FROM orders WHERE id = ?", id);
            }
        }
        createdOrderNos.clear();
        // 库存被各用例修改，统一恢复种子值，避免测试间相互影响
        jdbcTemplate.update("UPDATE dish SET stock = 50, sold_out = 0 WHERE id = 101");
    }

    // ---------- 合法流转 ----------

    @Test
    void submitCreatesPendingPayOrder() throws Exception {
        String orderNo = submitOrder();

        assertThat(statusOf(orderNo)).isEqualTo("PENDING_PAY");
    }

    @Test
    void payPendingPayOrderMovesToPendingAccept() throws Exception {
        String orderNo = submitOrder();

        HttpResponse<String> response = post("/api/orders/" + orderNo + "/pay", "{}");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();
        assertThat((String) JsonPath.read(response.body(), "$.data.status")).isEqualTo("SUCCESS");
        assertThat(statusOf(orderNo)).isEqualTo("PENDING_ACCEPT");
    }

    @Test
    void cancelPendingPayOrderCancels() throws Exception {
        String orderNo = submitOrder();

        HttpResponse<String> response = post("/api/orders/" + orderNo + "/cancel", null);
        assertThat(codeOf(response.body())).isZero();
        assertThat((String) JsonPath.read(response.body(), "$.data.status")).isEqualTo("CANCELED");
        assertThat(statusOf(orderNo)).isEqualTo("CANCELED");
    }

    @Test
    void cancelPendingAcceptOrderCancels() throws Exception {
        String orderNo = submitOrder();
        assertThat(codeOf(post("/api/orders/" + orderNo + "/pay", "{}").body())).isZero();

        HttpResponse<String> response = post("/api/orders/" + orderNo + "/cancel", null);
        assertThat(codeOf(response.body())).isZero();
        assertThat(statusOf(orderNo)).isEqualTo("CANCELED");
    }

    @Test
    void confirmDeliveringOrderCompletes() throws Exception {
        String orderNo = insertOrder("DELIVERING");

        HttpResponse<String> response = post("/api/orders/" + orderNo + "/confirm", null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();
        assertThat((String) JsonPath.read(response.body(), "$.data.status")).isEqualTo("COMPLETED");
        assertThat(statusOf(orderNo)).isEqualTo("COMPLETED");
    }

    // ---------- 非法流转 ----------

    @Test
    void payPendingAcceptOrderRejected() throws Exception {
        String orderNo = insertOrder("PENDING_ACCEPT");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/pay", "{}").body())).isEqualTo(40002);
        assertThat(statusOf(orderNo)).isEqualTo("PENDING_ACCEPT");
    }

    @Test
    void payCompletedOrderRejected() throws Exception {
        String orderNo = insertOrder("COMPLETED");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/pay", "{}").body())).isEqualTo(40002);
    }

    @Test
    void payCanceledOrderRejected() throws Exception {
        String orderNo = insertOrder("CANCELED");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/pay", "{}").body())).isEqualTo(40002);
    }

    @Test
    void cancelAcceptedOrderRejected() throws Exception {
        String orderNo = insertOrder("ACCEPTED");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/cancel", null).body())).isEqualTo(40002);
        assertThat(statusOf(orderNo)).isEqualTo("ACCEPTED");
    }

    @Test
    void cancelDeliveringOrderRejected() throws Exception {
        String orderNo = insertOrder("DELIVERING");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/cancel", null).body())).isEqualTo(40002);
        assertThat(statusOf(orderNo)).isEqualTo("DELIVERING");
    }

    @Test
    void cancelCompletedOrderRejected() throws Exception {
        String orderNo = insertOrder("COMPLETED");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/cancel", null).body())).isEqualTo(40002);
    }

    @Test
    void confirmPendingPayOrderRejected() throws Exception {
        String orderNo = submitOrder();

        assertThat(codeOf(post("/api/orders/" + orderNo + "/confirm", null).body())).isEqualTo(40002);
        assertThat(statusOf(orderNo)).isEqualTo("PENDING_PAY");
    }

    @Test
    void confirmAcceptedOrderRejected() throws Exception {
        String orderNo = insertOrder("ACCEPTED");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/confirm", null).body())).isEqualTo(40002);
    }

    @Test
    void confirmCompletedOrderRejected() throws Exception {
        String orderNo = insertOrder("COMPLETED");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/confirm", null).body())).isEqualTo(40002);
    }

    @Test
    void confirmCanceledOrderRejected() throws Exception {
        String orderNo = insertOrder("CANCELED");

        assertThat(codeOf(post("/api/orders/" + orderNo + "/confirm", null).body())).isEqualTo(40002);
    }

    // ---------- 库存与超时 ----------

    @Test
    void submitDeductsDishStock() throws Exception {
        assertThat(stockOf(101)).isEqualTo(50);

        submitOrder();

        assertThat(stockOf(101)).isEqualTo(49);
    }

    @Test
    void submitRejectsWhenStockNotEnough() throws Exception {
        jdbcTemplate.update("UPDATE dish SET stock = 0, sold_out = 0 WHERE id = 101");

        HttpResponse<String> response = post("/api/orders", SUBMIT_BODY);

        assertThat(codeOf(response.body())).isEqualTo(30006);
        assertThat(stockOf(101)).isZero();
    }

    @Test
    void timeoutCancelsStalePendingPayAndRestoresStock() throws Exception {
        String orderNo = submitOrder();
        assertThat(stockOf(101)).isEqualTo(49);
        jdbcTemplate.update("UPDATE orders SET order_time = ? WHERE order_no = ?",
                LocalDateTime.now().minusHours(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                orderNo);

        int canceled = orderService.cancelTimeoutOrders(15);

        assertThat(canceled).isGreaterThanOrEqualTo(1);
        assertThat(statusOf(orderNo)).isEqualTo("CANCELED");
        assertThat(stockOf(101)).isEqualTo(50);
        Integer cancelNodes = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM order_timeline WHERE order_id = "
                        + "(SELECT id FROM orders WHERE order_no = ?) AND node_status = 'CANCELED'",
                Integer.class, orderNo);
        assertThat(cancelNodes).isEqualTo(1);

        // 重复扫描必须幂等：不能再取消一次，也不能重复回补库存
        assertThat(orderService.cancelTimeoutOrders(15)).isZero();
        assertThat(stockOf(101)).isEqualTo(50);
        Integer nodesAfterSecondScan = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM order_timeline WHERE order_id = "
                        + "(SELECT id FROM orders WHERE order_no = ?) AND node_status = 'CANCELED'",
                Integer.class, orderNo);
        assertThat(nodesAfterSecondScan).isEqualTo(1);
    }

    @Test
    void concurrentSubmitDoesNotOversell() throws Exception {
        jdbcTemplate.update("UPDATE dish SET stock = 1, sold_out = 0 WHERE id = 101");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<HttpResponse<String>>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return post("/api/orders", SUBMIT_BODY);
                }));
            }
            start.countDown();

            List<Integer> codes = new ArrayList<>();
            for (Future<HttpResponse<String>> future : futures) {
                HttpResponse<String> response = future.get(15, TimeUnit.SECONDS);
                int code = codeOf(response.body());
                codes.add(code);
                if (code == 0) {
                    createdOrderNos.add(JsonPath.read(response.body(), "$.data.orderNo"));
                }
            }

            assertThat(codes).containsExactlyInAnyOrder(0, 30006);
            assertThat(stockOf(101)).isZero();
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void concurrentCancelRestoresStockOnlyOnce() throws Exception {
        String orderNo = submitOrder();
        assertThat(stockOf(101)).isEqualTo(49);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<HttpResponse<String>>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return post("/api/orders/" + orderNo + "/cancel", null);
                }));
            }
            start.countDown();

            List<Integer> codes = new ArrayList<>();
            for (Future<HttpResponse<String>> future : futures) {
                codes.add(codeOf(future.get(15, TimeUnit.SECONDS).body()));
            }

            assertThat(codes).containsExactlyInAnyOrder(0, 40002);
            assertThat(stockOf(101)).isEqualTo(50);
            assertThat(statusOf(orderNo)).isEqualTo("CANCELED");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void timeoutDoesNotCancelFreshOrder() throws Exception {
        String orderNo = submitOrder();

        int canceled = orderService.cancelTimeoutOrders(15);

        assertThat(canceled).isZero();
        assertThat(statusOf(orderNo)).isEqualTo("PENDING_PAY");
    }

    // ---------- 辅助方法 ----------

    private int stockOf(long dishId) {
        Integer stock = jdbcTemplate.queryForObject(
                "SELECT stock FROM dish WHERE id = ?", Integer.class, dishId);
        return stock == null ? 0 : stock;
    }

    private String submitOrder() throws Exception {
        HttpResponse<String> response = post("/api/orders", SUBMIT_BODY);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();
        String orderNo = JsonPath.read(response.body(), "$.data.orderNo");
        createdOrderNos.add(orderNo);
        return orderNo;
    }

    /** 直接插入指定状态的订单，绕开用户端没有的接单/配送接口。 */
    private String insertOrder(String status) {
        String orderNo = "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        jdbcTemplate.update("""
                        INSERT INTO orders (order_no, user_id, shop_id, shop_name, logo_url, status,
                            goods_amount_fen, delivery_fee_fen, discount_fen, pay_amount_fen, pay_method,
                            order_time, expect_delivery_time, remark, receiver, phone, campus, building,
                            detail, address_tag, deleted)
                        VALUES (?, 1, 1, '测试商家', '', ?, 2800, 300, 0, 3100, '微信支付',
                            '2026-12-09 10:00:00', '2026-12-09 10:30:00', '', '测试用户', '13800138000',
                            'XX大学', '测试楼', '101', '宿舍', 0)
                        """,
                orderNo, status);
        createdOrderNos.add(orderNo);
        return orderNo;
    }

    private String statusOf(String orderNo) throws Exception {
        HttpResponse<String> response = get("/api/orders/" + orderNo);
        assertThat(response.statusCode()).isEqualTo(200);
        return JsonPath.read(response.body(), "$.data.status");
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json");
        if (body == null) {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private int codeOf(String body) {
        return ((Number) JsonPath.read(body, "$.code")).intValue();
    }
}
