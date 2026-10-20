package com.campus.eats.common;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * 业务仓储基类：统一主键类型、分页（{@code Pageable}/{@code Page}）与动态条件
 * （{@code Specification}）能力。软删除条件由各实体的 {@code @SQLRestriction} 自动附加。
 *
 * @param <T> 实体类型
 */
@NoRepositoryBean
public interface BaseRepository<T extends BaseEntity> extends JpaRepository<T, Long>, JpaSpecificationExecutor<T> {
}
