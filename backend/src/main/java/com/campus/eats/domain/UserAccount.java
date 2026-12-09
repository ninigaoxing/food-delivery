package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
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

    /** 登录账号（种子数据使用手机号）。 */
    private String username;

    @Getter(AccessLevel.NONE)
    private String passwordHash;

    private String nickname;

    private String avatarUrl;

    private String phone;

    @Transient
    private Boolean loggedIn;

    /** BCrypt 摘要只用于服务端校验，任何接口都不得返回。 */
    @JsonIgnore
    public String getPasswordHash() {
        return passwordHash;
    }
}
