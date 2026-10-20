package com.campus.eats.constant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCodeTest {

    /** 契约 §1.2 与前端 src/types/error-code.ts 中的码表快照。 */
    private static final List<Integer> CONTRACT_CODES = List.of(
            0,
            10001, 10002,
            20001, 20002,
            30001, 30002, 30003, 30004, 30005, 30006,
            40001, 40002, 40003, 40004,
            50000
    );

    @Test
    @DisplayName("全部错误码与契约码表一一对应，无遗漏无多余")
    void matchesContractTable() {
        List<Integer> actual = Arrays.stream(ErrorCode.values())
                .map(ErrorCode::getCode)
                .toList();

        assertThat(actual).containsExactlyInAnyOrderElementsOf(CONTRACT_CODES);
    }

    @Test
    @DisplayName("码值唯一")
    void codesAreUnique() {
        List<Integer> codes = Arrays.stream(ErrorCode.values()).map(ErrorCode::getCode).toList();
        Set<Integer> unique = codes.stream().collect(Collectors.toSet());

        assertThat(unique).hasSameSizeAs(codes);
    }

    @Test
    @DisplayName("码值区间符合 1xxxx/2xxxx/3xxxx/4xxxx/5xxxx 分段")
    void codeSegments() {
        assertThat(ErrorCode.PARAM_INVALID.getCode()).isBetween(10000, 19999);
        assertThat(ErrorCode.UNAUTHORIZED.getCode()).isBetween(20000, 29999);
        assertThat(ErrorCode.DISH_SOLD_OUT.getCode()).isBetween(30000, 39999);
        assertThat(ErrorCode.ORDER_NOT_FOUND.getCode()).isBetween(40000, 49999);
        assertThat(ErrorCode.SYSTEM_ERROR.getCode()).isBetween(50000, 59999);
    }

    @Test
    @DisplayName("未登记码兜底为 SYSTEM_ERROR")
    void unknownCodeFallsBack() {
        assertThat(ErrorCode.fromCode(99999)).isEqualTo(ErrorCode.SYSTEM_ERROR);
        assertThat(ErrorCode.fromCode(ErrorCode.PAY_PROCESSING.getCode())).isEqualTo(ErrorCode.PAY_PROCESSING);
    }

    @Test
    @DisplayName("每个错误码都有非空可展示文案")
    void messagesArePresent() {
        for (ErrorCode code : ErrorCode.values()) {
            assertThat(code.getMessage()).isNotBlank();
        }
    }
}
