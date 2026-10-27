package com.campus.eats.api;

import com.campus.eats.api.dto.OrderLineRequest;
import com.campus.eats.api.dto.OrderPreviewView;
import com.campus.eats.api.dto.OrderSubmitRequest;
import com.campus.eats.api.dto.OrderView;
import com.campus.eats.common.PageResult;
import com.campus.eats.common.Result;
import com.campus.eats.service.OrderService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 订单接口（契约 §2.7）。 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/preview")
    public Result<OrderPreviewView> preview(@RequestBody PreviewBody body) {
        return Result.ok(orderService.preview(body.shopId(), body.addressId(), body.couponId(), body.items()));
    }

    @PostMapping
    public Result<Map<String, Object>> submit(@RequestBody OrderSubmitRequest request) {
        return Result.ok(orderService.submit(request));
    }

    @PostMapping("/{orderNo}/pay")
    public Result<Map<String, String>> pay(@PathVariable String orderNo,
                                           @RequestBody(required = false) PayBody body) {
        return Result.ok(orderService.pay(orderNo, body == null ? null : body.mock()));
    }

    @GetMapping
    public Result<PageResult<OrderView>> list(
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(required = false, defaultValue = "1") int pageNum,
            @RequestParam(required = false, defaultValue = "10") int pageSize) {
        return Result.page(orderService.list(status, pageNum, pageSize));
    }

    @GetMapping("/{orderNo}")
    public Result<OrderView> detail(@PathVariable String orderNo) {
        return Result.ok(orderService.detail(orderNo));
    }

    @PostMapping("/{orderNo}/cancel")
    public Result<OrderView> cancel(@PathVariable String orderNo) {
        return Result.ok(orderService.cancel(orderNo));
    }

    @PostMapping("/{orderNo}/confirm")
    public Result<OrderView> confirm(@PathVariable String orderNo) {
        return Result.ok(orderService.confirm(orderNo));
    }

    @DeleteMapping("/{orderNo}")
    public Result<Map<String, Boolean>> delete(@PathVariable String orderNo) {
        return Result.ok(orderService.delete(orderNo));
    }

    /** 预结算入参。 */
    public record PreviewBody(Long shopId, Long addressId, Long couponId, List<OrderLineRequest> items) {
    }

    /** 支付入参：mock 支持 failed / processing 三态演示。 */
    public record PayBody(String mock) {
    }
}
