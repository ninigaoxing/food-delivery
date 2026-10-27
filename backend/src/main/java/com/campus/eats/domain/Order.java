package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/**
 * 订单主表（契约 §2.7）。
 *
 * <p>下单时把收货地址与骑手信息快照落库，避免后续地址被修改影响历史订单；
 * 返回给前端的视图由 {@code OrderView} 组装。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "orders")
@SQLRestriction("deleted = 0")
public class Order extends BaseEntity {

    private String orderNo;

    private Long userId;

    private Long shopId;

    private String shopName;

    private String logoUrl;

    private String status;

    private Long goodsAmountFen;

    private Long deliveryFeeFen;

    private Long discountFen;

    private Long payAmountFen;

    private String payMethod;

    private String orderTime;

    private String expectDeliveryTime;

    private String remark;

    private String receiver;

    private String phone;

    private String campus;

    private String building;

    private String detail;

    private String addressTag;

    private String riderName;

    private String riderPhone;

    private String riderAvatar;
}
