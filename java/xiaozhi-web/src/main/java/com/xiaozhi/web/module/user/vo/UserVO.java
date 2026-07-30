package com.xiaozhi.web.module.user.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户视图对象（脱敏）
 */
@Data
public class UserVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatar;

    private String email;

    private String phone;

    /** 角色: USER/ADMIN */
    private String role;

    /** 状态: 0禁用 1启用 */
    private Integer status;

    /** 最后登录时间 */
    private LocalDateTime lastLoginTime;

    private LocalDateTime createTime;
}
