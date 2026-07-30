package com.xiaozhi.common.constant;

/**
 * API通用常量
 */
public interface ApiConstant {

    /** 成功编码 */
    int CODE_SUCCESS = 200;

    /** 失败编码 */
    int CODE_ERROR = 500;

    /** 参数错误 */
    int CODE_PARAM_ERROR = 400;

    /** 未授权 */
    int CODE_UNAUTHORIZED = 401;

    /** 无权限 */
    int CODE_FORBIDDEN = 403;

    /** 资源不存在 */
    int CODE_NOT_FOUND = 404;

    /** 服务不可用 */
    int CODE_SERVICE_UNAVAILABLE = 503;

    /** 成功消息 */
    String MSG_SUCCESS = "操作成功";

    /** 失败消息 */
    String MSG_ERROR = "操作失败";
}
