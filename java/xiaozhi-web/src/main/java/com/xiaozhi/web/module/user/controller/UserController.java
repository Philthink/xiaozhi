package com.xiaozhi.web.module.user.controller;

import com.xiaozhi.common.result.Result;
import com.xiaozhi.web.common.CurrentUserHolder;
import com.xiaozhi.web.module.user.dto.LoginDTO;
import com.xiaozhi.web.module.user.dto.RegisterDTO;
import com.xiaozhi.web.module.user.service.UserService;
import com.xiaozhi.web.module.user.utils.RsaUtils;
import com.xiaozhi.web.module.user.vo.LoginVO;
import com.xiaozhi.web.module.user.vo.UserVO;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource
    private UserService userService;

    @Resource
    private RsaUtils rsaUtils;

    /**
     * 用户注册
     * POST /api/user/register
     * 密码使用 RSA 加密后传输
     */
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto) {
        // 解密 RSA 加密的密码
        String decryptedPassword = rsaUtils.decrypt(dto.getPassword());
        dto.setPassword(decryptedPassword);
        UserVO userVO = userService.register(dto);
        return Result.success("注册成功", userVO);
    }

    /**
     * 用户登录
     * POST /api/user/login
     * 密码使用 RSA 加密后传输
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        // 解密 RSA 加密的密码
        String decryptedPassword = rsaUtils.decrypt(dto.getPassword());
        dto.setPassword(decryptedPassword);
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
