package com.xiaozhi.common.result;

import com.xiaozhi.common.constant.ApiConstant;
import com.xiaozhi.common.exception.ErrorCode;
import lombok.Data;

/**
 * 统一API响应结果
 * 所有接口返回值都使用此类包装
 */
@Data
public class Result<T> {

    /** 状态码 */
    private int code;

    /** 提示信息 */
    private String message;

    /** 返回数据 */
    private T data;

    /** 时间戳 */
    private long timestamp;

    private Result() {
        this.timestamp = System.currentTimeMillis();
    }

    // ========== 成功响应 ==========

    public static <T> Result<T> success() {
        Result<T> result = new Result<>();
        result.code = ApiConstant.CODE_SUCCESS;
        result.message = ApiConstant.MSG_SUCCESS;
        return result;
    }

    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.code = ApiConstant.CODE_SUCCESS;
        result.message = ApiConstant.MSG_SUCCESS;
        result.data = data;
        return result;
    }

    public static <T> Result<T> success(String message, T data) {
        Result<T> result = new Result<>();
        result.code = ApiConstant.CODE_SUCCESS;
        result.message = message;
        result.data = data;
        return result;
    }

    public static Result<Void> success(String message) {
        Result<Void> result = new Result<>();
        result.code = ApiConstant.CODE_SUCCESS;
        result.message = message;
        return result;
    }

    // ========== 失败响应 ==========

    public static <T> Result<T> error(int code, String message) {
        Result<T> result = new Result<>();
        result.code = code;
        result.message = message;
        return result;
    }

    public static <T> Result<T> error(String message) {
        Result<T> result = new Result<>();
        result.code = ApiConstant.CODE_ERROR;
        result.message = message;
        return result;
    }

    public static <T> Result<T> error(ErrorCode errorCode) {
        Result<T> result = new Result<>();
        result.code = errorCode.getCode();
        result.message = errorCode.getMessage();
        return result;
    }

    // ========== 便捷判断 ==========

    public boolean isSuccess() {
        return this.code == ApiConstant.CODE_SUCCESS;
    }
}
