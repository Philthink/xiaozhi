package com.xiaozhi.common.exception;

import lombok.Getter;

/**
 * 业务错误码枚举
 * 格式:  HTTP状态码 + 4位业务码
 * 如: 5001001 = 500状态码 + 001业务码
 */
@Getter
public enum ErrorCode {

    // ========== 通用错误 ==========
    SYSTEM_ERROR(5001001, "系统内部错误"),
    PARAM_ERROR(4001001, "参数校验失败"),
    PARAM_MISSING(4001002, "缺少必要参数"),
    NOT_FOUND(4041001, "资源不存在"),
    METHOD_NOT_ALLOWED(4051001, "请求方法不支持"),

    // ========== 用户模块 ==========
    USER_NOT_FOUND(4042001, "用户不存在"),
    USER_PASSWORD_ERROR(4002001, "密码错误"),
    USER_DISABLED(4032001, "账号已被禁用"),
    USER_EXISTS(4002002, "用户名已存在"),
    USER_UNAUTHORIZED(4012001, "未登录或Token已过期"),
    USER_FORBIDDEN(4032002, "无操作权限"),
    USER_TOKEN_INVALID(4012002, "Token无效"),

    // ========== 文件模块 ==========
    FILE_TOO_LARGE(4003001, "文件大小超过限制(最大50MB)"),
    FILE_TYPE_INVALID(4003002, "文件类型不支持，仅支持.docx"),
    FILE_UPLOAD_FAILED(5003001, "文件上传失败"),
    FILE_NOT_FOUND(4043001, "文件不存在"),

    // ========== 纠错模块 ==========
    DOC_PARSE_FAILED(5004001, "文档解析失败"),
    DOC_NOT_FOUND(4044001, "文档不存在"),
    DOC_TASK_BUSY(4294001, "系统繁忙，当前处理中的任务已达上限"),
    DOC_TASK_NOT_READY(4004001, "文档尚未完成AI处理"),
    CORRECTION_NOT_FOUND(4044002, "纠错记录不存在"),
    AI_SERVICE_ERROR(5024001, "AI服务调用失败"),
    AI_RESPONSE_PARSE_ERROR(5004002, "AI返回结果解析失败"),

    // ========== 聊天模块 ==========
    CONVERSATION_NOT_FOUND(4045001, "会话不存在"),
    AI_CHAT_ERROR(5025001, "AI聊天服务调用失败"),

    ;

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
