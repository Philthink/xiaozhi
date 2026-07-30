package com.xiaozhi.web.module.correction.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 用户确认/忽略纠错建议的请求
 */
@Data
public class ConfirmCorrectionDTO {

    /** 纠错记录ID */
    @NotNull(message = "纠错ID不能为空")
    private Long correctionId;

    /** 用户决定: 1-接受 2-忽略 */
    @NotNull(message = "用户决定不能为空")
    private Integer decision;
}
