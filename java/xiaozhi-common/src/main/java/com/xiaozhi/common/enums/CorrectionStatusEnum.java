package com.xiaozhi.common.enums;

import lombok.Getter;

/**
 * 纠错状态枚举
 */
@Getter
public enum CorrectionStatusEnum {

    PENDING(0, "待提交"),
    PROCESSING(1, "AI处理中"),
    COMPLETED(2, "AI已完成"),
    FINISHED(3, "已完结"),
    ;

    private final int code;
    private final String desc;

    CorrectionStatusEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static CorrectionStatusEnum fromCode(int code) {
        for (CorrectionStatusEnum e : values()) {
            if (e.code == code) return e;
        }
        return PENDING;
    }
}
