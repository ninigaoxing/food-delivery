package com.campus.eats.exception;

import com.campus.eats.common.Result;
import com.campus.eats.constant.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("业务异常：HTTP 200 + 枚举对应的 code/message")
    void bizExceptionMapsToErrorCode() {
        ResponseEntity<Result<Void>> response =
                handler.handleBiz(new BizException(ErrorCode.CART_CROSS_SHOP));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.CART_CROSS_SHOP.getCode());
        assertThat(response.getBody().getMessage()).isEqualTo(ErrorCode.CART_CROSS_SHOP.getMessage());
        assertThat(response.getBody().getData()).isNull();
    }

    @Test
    @DisplayName("业务异常支持自定义文案，但保留枚举码")
    void bizExceptionKeepsCodeWithCustomMessage() {
        ResponseEntity<Result<Void>> response = handler.handleBiz(
                new BizException(ErrorCode.UNAUTHORIZED, "账号或密码错误"));

        assertThat(response.getBody().getCode()).isEqualTo(20001);
        assertThat(response.getBody().getMessage()).isEqualTo("账号或密码错误");
    }

    @Test
    @DisplayName("未预期异常：HTTP 500 + 50000，不泄漏堆栈")
    void unexpectedExceptionMapsToSystemError() {
        ResponseEntity<Result<Void>> response =
                handler.handleUnexpected(new IllegalStateException("boom"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.SYSTEM_ERROR.getCode());
        assertThat(response.getBody().getMessage()).isEqualTo(ErrorCode.SYSTEM_ERROR.getMessage());
    }

    @Test
    @DisplayName("所有业务异常码都能映射回同一枚举项")
    void allErrorCodesRoundTrip() {
        for (ErrorCode code : ErrorCode.values()) {
            ResponseEntity<Result<Void>> response = handler.handleBiz(new BizException(code));
            assertThat(response.getBody().getCode()).isEqualTo(code.getCode());
            assertThat(response.getBody().getMessage()).isEqualTo(code.getMessage());
        }
    }
}
