package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 菜品（契约 §2.2）。 */
@Getter
@Setter
@Entity
@Table(name = "dish")
@SQLRestriction("deleted = 0")
public class Dish extends BaseEntity {

    private Long shopId;

    private String groupName;

    private String name;

    private String description;

    private String imageUrl;

    private Long priceFen;

    private Long originalPriceFen;

    private Integer monthlySales;

    private Integer praiseRate;

    private Boolean soldOut;

    private Integer stock;
}
