package com.campus.eats.domain;

import com.campus.eats.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

/** 订单时间轴节点（契约 §2.7 TimelineNode）：current 由订单状态在读取时推导。 */
@Getter
@Setter
@Entity
@Table(name = "order_timeline")
@SQLRestriction("deleted = 0")
public class OrderTimeline extends BaseEntity {

    private Long orderId;

    private String nodeStatus;

    private String title;

    private String nodeTime;

    private Integer sortNo;
}
