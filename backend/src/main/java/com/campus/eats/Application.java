package com.campus.eats;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 校园外卖后端启动类。
 *
 * <p>开启 JPA 审计（{@code createTime}/{@code updateTime} 自动填充）与定时任务
 * （支付三态中 PROCESSING 状态的终态推进）。</p>
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableScheduling
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
