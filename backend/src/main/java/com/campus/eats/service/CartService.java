package com.campus.eats.service;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.Cart;
import com.campus.eats.domain.CartItem;
import com.campus.eats.domain.Dish;
import com.campus.eats.domain.Shop;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.CartItemRepository;
import com.campus.eats.repository.CartRepository;
import com.campus.eats.repository.DishRepository;
import com.campus.eats.repository.ShopRepository;
import com.campus.eats.support.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** 购物车（契约 §2.4）：单商家维度，跨商家加购返回 30003。 */
@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final DishRepository dishRepository;
    private final ShopRepository shopRepository;
    private final CurrentUser currentUser;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository,
                       DishRepository dishRepository, ShopRepository shopRepository, CurrentUser currentUser) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.dishRepository = dishRepository;
        this.shopRepository = shopRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public Cart current() {
        Cart cart = cartRepository.findByUserId(currentUser.id()).orElseGet(this::emptyCart);
        return detail(cart);
    }

    @Transactional
    public Cart addItem(long dishId, int quantity) {
        Dish dish = dishRepository.findById(dishId)
                .orElseThrow(() -> BizException.of(ErrorCode.PARAM_INVALID, "菜品不存在"));
        if (Boolean.TRUE.equals(dish.getSoldOut())) {
            throw BizException.of(ErrorCode.DISH_SOLD_OUT, "该菜品已售罄");
        }
        Cart cart = cartRepository.findByUserId(currentUser.id()).orElseGet(this::newCart);
        if (cart.getShopId() != null && cart.getShopId() != 0L && !cart.getShopId().equals(dish.getShopId())) {
            throw BizException.of(ErrorCode.CART_CROSS_SHOP, "购物车中有其他商家的商品");
        }
        List<CartItem> items = cart.getId() == null ? List.of()
                : cartItemRepository.findByCartIdOrderByIdAsc(cart.getId());
        CartItem existing = items.stream().filter(item -> item.getDishId().equals(dishId)).findFirst().orElse(null);
        int nextQuantity = (existing == null ? 0 : existing.getQuantity()) + Math.max(quantity, 1);
        if (nextQuantity > dish.getStock()) {
            throw BizException.of(ErrorCode.STOCK_NOT_ENOUGH, "库存不足");
        }
        cart.setShopId(dish.getShopId());
        Cart saved = cartRepository.save(cart);
        if (existing == null) {
            CartItem item = new CartItem();
            item.setCartId(saved.getId());
            item.setDishId(dishId);
            item.setQuantity(nextQuantity);
            cartItemRepository.save(item);
        } else {
            existing.setQuantity(nextQuantity);
            cartItemRepository.save(existing);
        }
        return detail(saved);
    }

    @Transactional
    public Cart updateItem(long dishId, int quantity) {
        Cart cart = cartRepository.findByUserId(currentUser.id()).orElseGet(this::emptyCart);
        if (cart.getId() == null) {
            return detail(cart);
        }
        CartItem item = cartItemRepository.findByCartIdAndDishId(cart.getId(), dishId).orElse(null);
        if (item == null) {
            return detail(cart);
        }
        if (quantity <= 0) {
            cartItemRepository.delete(item);
        } else {
            Dish dish = dishRepository.findById(dishId).orElse(null);
            if (dish != null && quantity > dish.getStock()) {
                throw BizException.of(ErrorCode.STOCK_NOT_ENOUGH, "库存不足");
            }
            item.setQuantity(quantity);
            cartItemRepository.save(item);
        }
        syncShopId(cart);
        return detail(cartRepository.save(cart));
    }

    @Transactional
    public Cart removeItem(long dishId) {
        Cart cart = cartRepository.findByUserId(currentUser.id()).orElseGet(this::emptyCart);
        if (cart.getId() != null) {
            cartItemRepository.findByCartIdAndDishId(cart.getId(), dishId).ifPresent(cartItemRepository::delete);
            syncShopId(cart);
            cart = cartRepository.save(cart);
        }
        return detail(cart);
    }

    @Transactional
    public Cart clear() {
        Cart cart = cartRepository.findByUserId(currentUser.id()).orElseGet(this::emptyCart);
        if (cart.getId() != null) {
            cartItemRepository.deleteByCartId(cart.getId());
            cart.setShopId(0L);
            cart = cartRepository.save(cart);
        }
        return detail(cart);
    }

    private void syncShopId(Cart cart) {
        if (cart.getId() == null) {
            return;
        }
        if (cartItemRepository.findByCartIdOrderByIdAsc(cart.getId()).isEmpty()) {
            cart.setShopId(0L);
        }
    }

    /** 组装前端所需视图：商家信息、明细可用性与金额合计。 */
    private Cart detail(Cart cart) {
        List<CartItem> raw = cart.getId() == null ? List.of()
                : cartItemRepository.findByCartIdOrderByIdAsc(cart.getId());
        List<CartItem> items = new ArrayList<>();
        long goodsAmountFen = 0;
        int totalQuantity = 0;
        for (CartItem item : raw) {
            Dish dish = dishRepository.findById(item.getDishId()).orElse(null);
            item.setDishName(dish == null ? "已下架菜品" : dish.getName());
            item.setImageUrl(dish == null ? "" : dish.getImageUrl());
            item.setPriceFen(dish == null ? 0L : dish.getPriceFen());
            item.setSpecText(dish == null ? "" : dish.getDescription());
            item.setAvailable(dish != null && !Boolean.TRUE.equals(dish.getSoldOut()));
            goodsAmountFen += item.getPriceFen() * item.getQuantity();
            totalQuantity += item.getQuantity();
            items.add(item);
        }
        Shop shop = cart.getShopId() == null || cart.getShopId() == 0L ? null
                : shopRepository.findById(cart.getShopId()).orElse(null);
        cart.setShopName(shop == null ? "" : shop.getName());
        cart.setMinOrderAmountFen(shop == null ? 0L : shop.getMinOrderAmountFen());
        cart.setDeliveryFeeFen(shop == null ? 0L : shop.getDeliveryFeeFen());
        cart.setItems(items);
        cart.setGoodsAmountFen(goodsAmountFen);
        cart.setTotalQuantity(totalQuantity);
        if (cart.getShopId() == null) {
            cart.setShopId(0L);
        }
        return cart;
    }

    private Cart newCart() {
        Cart cart = new Cart();
        cart.setUserId(currentUser.id());
        cart.setShopId(0L);
        return cart;
    }

    private Cart emptyCart() {
        Cart cart = newCart();
        cart.setShopName("");
        cart.setMinOrderAmountFen(0L);
        cart.setDeliveryFeeFen(0L);
        cart.setGoodsAmountFen(0L);
        cart.setTotalQuantity(0);
        return cart;
    }
}
