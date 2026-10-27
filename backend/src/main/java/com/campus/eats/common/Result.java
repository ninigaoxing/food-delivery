package com.campus.eats.common;

import com.campus.eats.constant.ErrorCode;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

/**
 * 统一响应体（契约 §1.1）：{@code { code, message, data }}，{@code code = 0} 表示成功。
 *
 * @param <T> 业务数据类型
 */
public final class Result<T> {

    public static final int SUCCESS_CODE = 0;
    public static final String SUCCESS_MESSAGE = "ok";

    private final int code;
    private final String message;
    private final T data;

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    @JsonIgnore
    public boolean isSuccess() {
        return code == SUCCESS_CODE;
    }

    /** 成功并携带数据。 */
    public static <T> Result<T> of(T data) {
        return new Result<>(SUCCESS_CODE, SUCCESS_MESSAGE, data);
    }

    /** 成功并携带数据（{@link #of(Object)} 的语义化别名）。 */
    public static <T> Result<T> ok(T data) {
        return of(data);
    }

    /** 成功且无业务数据。 */
    public static Result<Void> ok() {
        return new Result<>(SUCCESS_CODE, SUCCESS_MESSAGE, null);
    }

    /** 失败并携带错误码与可展示文案。 */
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }

    /** 失败并复用错误码枚举。 */
    public static <T> Result<T> fail(ErrorCode errorCode) {
        return new Result<>(errorCode.getCode(), errorCode.getMessage(), null);
    }

    /** 分页成功响应：{@code data.list / data.total / data.pageNum / data.pageSize}。 */
    public static <T> Result<PageResult<T>> page(List<T> list, long total, int pageNum, int pageSize) {
        return of(new PageResult<>(list, total, pageNum, pageSize));
    }

    /** 基于已算好的分页结果包装成功响应。 */
    public static <T> Result<PageResult<T>> page(PageResult<T> pageResult) {
        return of(pageResult);
    }
}
