package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 订单商品快照（契约 §2.7 OrderItem）。 */
@Getter
@Setter
@Entity
@Table(name = "order_item")
@SQLRestriction("deleted = 0")
public class OrderItem extends BaseEntity {

    private Long orderId;

    private Long dishId;

    private String dishName;

    private String imageUrl;

    private Long priceFen;

    private Integer quantity;

    private String specText;
}
