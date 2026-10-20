package com.campus.eats.common;

import com.campus.eats.constant.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ResultTest {

    @Test
    @DisplayName("成功响应：code=0、message=ok、data 原样透出")
    void okWithData() {
        Result<String> result = Result.ok("hello");

        assertThat(result.getCode()).isEqualTo(0);
        assertThat(result.getMessage()).isEqualTo("ok");
        assertThat(result.getData()).isEqualTo("hello");
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    @DisplayName("失败响应：code 与 message 取自错误码枚举，data 为 null")
    void failWithErrorCode() {
        Result<Void> result = Result.fail(ErrorCode.CART_CROSS_SHOP);

        assertThat(result.getCode()).isEqualTo(30003);
        assertThat(result.getMessage()).isEqualTo(ErrorCode.CART_CROSS_SHOP.getMessage());
        assertThat(result.getData()).isNull();
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    @DisplayName("分页响应：data.list / data.total / data.pageNum / data.pageSize 与契约一致")
    void page() {
        Result<PageResult<Integer>> result = Result.page(List.of(1, 2, 3), 26L, 1, 10);

        assertThat(result.getCode()).isEqualTo(0);
        PageResult<Integer> page = result.getData();
        assertThat(page).isNotNull();
        assertThat(page.getList()).containsExactly(1, 2, 3);
        assertThat(page.getTotal()).isEqualTo(26L);
        assertThat(page.getPageNum()).isEqualTo(1);
        assertThat(page.getPageSize()).isEqualTo(10);
    }

    @Test
    @DisplayName("空分页：list 为空数组而非 null")
    void emptyPage() {
        Result<PageResult<String>> result = Result.page(PageResult.empty(2, 10));

        assertThat(result.getData().getList()).isEmpty();
        assertThat(result.getData().getTotal()).isZero();
        assertThat(result.getData().getPageNum()).isEqualTo(2);
    }
}
