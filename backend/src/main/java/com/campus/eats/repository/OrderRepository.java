package com.campus.eats.repository;

import com.campus.eats.common.BaseRepository;
import com.campus.eats.domain.Order;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends BaseRepository<Order> {

    List<Order> findByUserIdOrderByIdDesc(Long userId);

    Optional<Order> findByOrderNoAndUserId(String orderNo, Long userId);

    boolean existsByOrderNoAndUserId(String orderNo, Long userId);

    /** 超时未支付扫描：按状态 + 下单时间（yyyy-MM-dd HH:mm:ss 字符串可直接比较）。 */
    List<Order> findByStatusAndOrderTimeBefore(String status, String orderTime);

    /**
     * 条件取消（用户取消用）：只有仍处于可取消状态才更新，返回 1 表示本次抢到取消权。
     * 并发取消时只有一个请求能成功，避免重复回补库存。
     */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = 'CANCELED' "
            + "WHERE o.id = :id AND o.status IN ('PENDING_PAY', 'PENDING_ACCEPT')")
    int cancelIfCancellable(@Param("id") Long id);

    /** 条件取消（超时任务用）：多实例/重复扫描时只有一次能成功。 */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = 'CANCELED' WHERE o.id = :id AND o.status = 'PENDING_PAY'")
    int cancelIfPendingPay(@Param("id") Long id);
}
