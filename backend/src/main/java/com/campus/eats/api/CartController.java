package com.campus.eats.api;

import com.campus.eats.common.Result;
import com.campus.eats.domain.Cart;
import com.campus.eats.service.CartService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 购物车接口（契约 §2.4）。 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public Result<Cart> current() {
        return Result.ok(cartService.current());
    }

    @PostMapping("/items")
    public Result<Cart> addItem(@RequestBody CartItemBody body) {
        return Result.ok(cartService.addItem(body.dishId(), body.quantity()));
    }

    @PutMapping("/items/{dishId}")
    public Result<Cart> updateItem(@PathVariable long dishId, @RequestBody QuantityBody body) {
        return Result.ok(cartService.updateItem(dishId, body.quantity()));
    }

    @DeleteMapping("/items/{dishId}")
    public Result<Cart> removeItem(@PathVariable long dishId) {
        return Result.ok(cartService.removeItem(dishId));
    }

    @DeleteMapping
    public Result<Cart> clear() {
        return Result.ok(cartService.clear());
    }

    /** 加购入参。 */
    public record CartItemBody(long dishId, int quantity) {
    }

    /** 改数量入参，0 表示移除。 */
    public record QuantityBody(int quantity) {
    }
}
