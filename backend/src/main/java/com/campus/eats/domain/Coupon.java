package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 优惠券（契约 §2.5）：available / gapFen 依据实付金额实时计算，不落库。 */
@Getter
@Setter
@Entity
@Table(name = "coupon")
@SQLRestriction("deleted = 0")
public class Coupon extends BaseEntity {

    private Long userId;

    private String name;

    private Long thresholdFen;

    private Long discountFen;

    private String expireTime;

    @Transient
    private Boolean available;

    @Transient
    private Long gapFen;
}
