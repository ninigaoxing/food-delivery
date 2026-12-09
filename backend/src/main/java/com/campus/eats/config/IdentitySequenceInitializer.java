package com.campus.eats.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 播种数据使用固定主键（保证 MERGE 幂等），而 H2 的 IDENTITY 不会因显式插入而前移。
 *
 * <p>启动时把各表的自增起点校正为 {@code MAX(id) + 1}，避免运行期新增数据与种子主键、
 * 或与上次运行已生成的主键冲突（表现为订单提交报 500）。</p>
 */
@Component
@Profile("!mysql")
public class IdentitySequenceInitializer implements ApplicationRunner {

    private static final List<String> TABLES = List.of(
            "category", "shop", "dish", "promotion", "flash_sale", "coupon", "users",
            "address", "cart", "cart_item", "orders", "order_item", "order_timeline");

    private final JdbcTemplate jdbcTemplate;

    public IdentitySequenceInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String table : TABLES) {
            Long nextId = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) + 1 FROM " + table, Long.class);
            if (nextId != null) {
                jdbcTemplate.execute("ALTER TABLE " + table + " ALTER COLUMN id RESTART WITH " + nextId);
            }
        }
    }
}
