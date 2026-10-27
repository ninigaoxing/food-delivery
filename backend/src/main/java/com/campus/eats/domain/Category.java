package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 分类（契约 §2.1）。 */
@Getter
@Setter
@Entity
@Table(name = "category")
@SQLRestriction("deleted = 0")
public class Category extends BaseEntity {

    private String name;

    private String icon;
}
