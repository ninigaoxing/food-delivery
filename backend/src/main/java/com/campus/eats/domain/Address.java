package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 收货地址（契约 §2.6）。 */
@Getter
@Setter
@Entity
@Table(name = "address")
@SQLRestriction("deleted = 0")
public class Address extends BaseEntity {

    private Long userId;

    private String receiver;

    private String phone;

    private String campus;

    private String building;

    private String detail;

    private String tag;

    @Column(name = "is_default")
    private Boolean isDefault;
}
