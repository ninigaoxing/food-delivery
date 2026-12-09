package com.campus.eats.ai;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.exception.BizException;
import com.campus.eats.support.CurrentUser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiRateLimiterTest {

    @Test
    void blocksRequestsAfterLimit() {
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn(1L);
        AiRateLimiter limiter = new AiRateLimiter(2, currentUser);

        limiter.check();
        limiter.check();

        assertThatThrownBy(limiter::check)
                .isInstanceOf(BizException.class)
                .extracting(ex -> ((BizException) ex).getCode())
                .isEqualTo(ErrorCode.SYSTEM_ERROR.getCode());
    }

    @Test
    void zeroLimitDisablesRateLimiting() {
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn(1L);
        AiRateLimiter limiter = new AiRateLimiter(0, currentUser);

        for (int i = 0; i < 100; i++) {
            limiter.check();
        }
    }
}
