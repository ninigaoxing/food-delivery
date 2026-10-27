package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 购物车条目（契约 §2.4 CartItem）。 */
@Getter
@Setter
@Entity
@Table(name = "cart_item")
@SQLRestriction("deleted = 0")
public class CartItem extends BaseEntity {

    private Long cartId;

    private Long dishId;

    private Integer quantity;

    @Transient
    private String dishName;

    @Transient
    private String imageUrl;

    @Transient
    private Long priceFen;

    @Transient
    private String specText;

    @Transient
    private Boolean available;
}
