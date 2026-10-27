package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.util.List;

/**
 * 商家（契约 §2.2）。
 *
 * <p>tags / services / promotions 以逗号分隔字符串落库，读取时拆分为列表返回。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "shop")
@SQLRestriction("deleted = 0")
public class Shop extends BaseEntity {

    private String name;

    private String logoUrl;

    private Long categoryId;

    private Double rating;

    private Integer monthlySales;

    private Long minOrderAmountFen;

    private Long deliveryFeeFen;

    private Integer deliveryMinutes;

    private Integer distanceMeter;

    private String announcement;

    @JsonIgnore
    @Column(name = "tags")
    private String tagsText;

    @JsonIgnore
    @Column(name = "services")
    private String servicesText;

    @JsonIgnore
    @Column(name = "promotions")
    private String promotionsText;

    private String status;

    @Transient
    private String categoryName;

    @Transient
    private List<String> tags;

    @Transient
    private List<String> services;

    @Transient
    private List<String> promotions;
}
