package com.xiaozhi.web.module.user.controller;

import com.xiaozhi.common.result.Result;
import com.xiaozhi.web.common.CurrentUserHolder;
import com.xiaozhi.web.module.user.dto.LoginDTO;
import com.xiaozhi.web.module.user.dto.RegisterDTO;
import com.xiaozhi.web.module.user.service.UserService;
import com.xiaozhi.web.module.user.vo.LoginVO;
import com.xiaozhi.web.module.user.vo.UserVO;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 用户 Controller
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource
    private UserService userService;

    /**
     * 用户注册
     * POST /api/user/register
     */
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto) {
        UserVO userVO = userService.register(dto);
        return Result.success("注册成功", userVO);
    }

    /**
     * 用户登录
     * POST /api/user/login
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        LoginVO loginVO = userService.login(dto);
        return Result.success("登录成功", loginVO);
    }

    /**
     * 获取当前登录用户信息
     * GET /api/user/info
     */
    @GetMapping("/info")
    public Result<UserVO> getCurrentUser() {
        Long userId = CurrentUserHolder.getUserId();
        UserVO userVO = userService.getCurrentUser(userId);
        return Result.success(userVO);
    }
}
