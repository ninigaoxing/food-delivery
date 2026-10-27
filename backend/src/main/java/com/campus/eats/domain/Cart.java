package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

/** 购物车（契约 §2.4）：只持久化 shopId，明细与金额由 CartItem + Dish 实时组装。 */
@Getter
@Setter
@Entity
@Table(name = "cart")
@SQLRestriction("deleted = 0")
public class Cart extends BaseEntity {

    private Long userId;

    private Long shopId;

    @Transient
    private String shopName;

    @Transient
    private Long minOrderAmountFen;

    @Transient
    private Long deliveryFeeFen;

    @Transient
    private List<CartItem> items = new ArrayList<>();

    @Transient
    private Long goodsAmountFen;

    @Transient
    private Integer totalQuantity;
}
