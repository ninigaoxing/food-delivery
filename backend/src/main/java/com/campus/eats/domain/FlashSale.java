package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 限时优惠（契约 §2.3）。 */
@Getter
@Setter
@Entity
@Table(name = "flash_sale")
@SQLRestriction("deleted = 0")
public class FlashSale extends BaseEntity {

    private Long shopId;

    private String shopName;

    private String dishName;

    private String imageUrl;

    private Long priceFen;

    private Long originalPriceFen;

    private String endTime;
}
