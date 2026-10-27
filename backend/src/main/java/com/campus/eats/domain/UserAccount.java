package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 用户（契约 §2.8）。表名使用 users，规避 H2 保留字 USER。 */
@Getter
@Setter
@Entity
@Table(name = "users")
@SQLRestriction("deleted = 0")
public class UserAccount extends BaseEntity {

    private String nickname;

    private String avatarUrl;

    private String phone;

    @Transient
    private Boolean loggedIn;
}
