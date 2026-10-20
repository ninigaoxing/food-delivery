package com.campus.eats.exception;

import com.campus.eats.common.Result;
import com.campus.eats.constant.ErrorCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理：把四类异常统一收敛为 {@link Result}，避免异常堆栈泄漏给前端。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常：HTTP 200 + 业务码，前端按 code 分支处理。 */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Void>> handleBiz(BizException ex) {
        log.debug("业务异常 code={} message={}", ex.getCode(), ex.getMessage());
        return ResponseEntity.ok(Result.fail(ex.getCode(), ex.getMessage()));
    }

    /** 请求体字段校验失败（@Validated + @RequestBody）。 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(this::formatFieldError)
                .orElse(ErrorCode.PARAM_INVALID.getMessage());
        log.debug("参数校验失败: {}", message);
        return ResponseEntity.ok(Result.fail(ErrorCode.PARAM_INVALID.getCode(), message));
    }

    /** 方法参数校验失败（@Validated 作用在类上，路径/查询参数）。 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraint(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .findFirst()
                .map(ConstraintViolation::getMessage)
                .orElse(ErrorCode.PARAM_INVALID.getMessage());
        return ResponseEntity.ok(Result.fail(ErrorCode.PARAM_INVALID.getCode(), message));
    }

    /** 缺少必填查询参数。 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Result<Void>> handleMissingParam(MissingServletRequestParameterException ex) {
        return ResponseEntity.ok(Result.fail(ErrorCode.PARAM_INVALID.getCode(),
                "缺少必填参数：" + ex.getParameterName()));
    }

    /** 参数类型不匹配（如 id 传了非数字）。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.ok(Result.fail(ErrorCode.PARAM_INVALID.getCode(),
                "参数格式不正确：" + ex.getName()));
    }

    /** 请求体无法解析。 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.ok(Result.fail(ErrorCode.PARAM_INVALID.getCode(), "请求体格式不正确"));
    }

    /**
     * 静态资源/路径不存在。
     *
     * <p>规范 8.1 提到的坑：{@code /h2-console} 不带斜杠时会被 DispatcherServlet 当成静态资源
     * 交给本处理器，若返回 50000 会误导排查。这里显式返回 404 + 明确文案。</p>
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<Void>> handleNoResource(NoResourceFoundException ex) {
        log.debug("路径不存在: {}", ex.getResourcePath());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Result.fail(ErrorCode.SYSTEM_ERROR.getCode(), "接口不存在：" + ex.getResourcePath()));
    }

    /** 兜底：未预期异常统一 50000，堆栈只进日志。 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnexpected(Exception ex) {
        log.error("未预期异常", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(ErrorCode.SYSTEM_ERROR));
    }

    private String formatFieldError(FieldError error) {
        String defaultMessage = error.getDefaultMessage();
        if (defaultMessage == null || defaultMessage.isBlank()) {
            return "参数不合法：" + error.getField();
        }
        return defaultMessage;
    }
}
