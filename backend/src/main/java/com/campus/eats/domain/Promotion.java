package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 首页活动 Banner（契约 §2.3）。 */
@Getter
@Setter
@Entity
@Table(name = "promotion")
@SQLRestriction("deleted = 0")
public class Promotion extends BaseEntity {

    private String title;

    private String subtitle;

    private String tagText;

    private String buttonText;

    private Boolean claimed;

    private String endTime;
}
