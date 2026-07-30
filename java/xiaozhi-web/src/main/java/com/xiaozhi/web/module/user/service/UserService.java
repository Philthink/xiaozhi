package com.xiaozhi.web.module.user.service;

import com.xiaozhi.web.module.user.dto.LoginDTO;
import com.xiaozhi.web.module.user.dto.RegisterDTO;
import com.xiaozhi.web.module.user.vo.LoginVO;
import com.xiaozhi.web.module.user.vo.UserVO;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 用户注册
     */
    UserVO register(RegisterDTO dto);

    /**
     * 用户登录，返回JWT Token
     */
    LoginVO login(LoginDTO dto);

    /**
     * 获取当前用户信息
     */
    UserVO getCurrentUser(Long userId);

    /**
     * 根据ID获取用户
     */
    UserVO getUserById(Long userId);
}
