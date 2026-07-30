package com.xiaozhi.web.module.user.controller;

import com.xiaozhi.common.result.Result;
import com.xiaozhi.web.module.user.utils.RsaUtils;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 公钥获取接口
 * 前端在登录/注册前先获取 RSA 公钥，用于加密密码
 */
@RestController
public class PublicKeyController {

    @Resource
    private RsaUtils rsaUtils;

    /**
     * 获取 RSA 公钥
     * GET /api/public-key
     * 前端用此公钥加密密码后传输
     */
    @GetMapping("/api/public-key")
    public Result<Map<String, String>> getPublicKey() {
        return Result.success(Map.of("publicKey", rsaUtils.getPublicKey()));
    }
}
