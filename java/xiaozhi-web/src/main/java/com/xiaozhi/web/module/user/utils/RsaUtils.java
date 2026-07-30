package com.xiaozhi.web.module.user.utils;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * RSA 加密工具类
 * <p>
 * 用于前端登录密码加密传输：
 * 1. 后端启动时生成 RSA 密钥对
 * 2. 前端通过 /api/public-key 获取公钥
 * 3. 前端用公钥加密密码后传输
 * 4. 后端用私钥解密
 * <p>
 * 每次重启服务密钥对重新生成，旧 Token 不受影响
 */
@Slf4j
@Component
public class RsaUtils {

    /** 算法 */
    private static final String ALGORITHM = "RSA";

    /** 密钥长度 */
    private static final int KEY_SIZE = 2048;

    /** 公钥（Base64 编码） */
    @Getter
    private String publicKey;

    /** 私钥（Base64 编码） */
    private String privateKey;

    @Value("${rsa.secret:}")
    private String rsaSecret;

    /**
     * 初始化 RSA 密钥对
     * 如果配置了 rsa.secret 则使用固定密钥对（多实例部署时需一致），否则随机生成
     */
    @PostConstruct
    public void init() {
        try {
            if (!rsaSecret.isBlank()) {
                // 从配置的 Base64 密钥恢复
                String[] keys = rsaSecret.split(",");
                if (keys.length == 2) {
                    this.publicKey = keys[0];
                    this.privateKey = keys[1];
                    log.info("RSA 密钥对已从配置加载");
                    return;
                }
            }
            // 随机生成密钥对
            KeyPairGenerator generator = KeyPairGenerator.getInstance(ALGORITHM);
            generator.initialize(KEY_SIZE, new SecureRandom());
            KeyPair keyPair = generator.generateKeyPair();

            this.publicKey = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
            this.privateKey = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
            log.info("RSA 密钥对已随机生成");
        } catch (Exception e) {
            log.error("RSA 密钥对初始化失败", e);
            throw new RuntimeException("RSA 初始化失败", e);
        }
    }

    /**
     * 使用私钥解密
     *
     * @param encryptedBase64 前端 RSA 加密后的 Base64 字符串
     * @return 解密后的明文
     */
    public String decrypt(String encryptedBase64) {
        try {
            byte[] privateKeyBytes = Base64.getDecoder().decode(this.privateKey);
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
            PrivateKey privateKey = keyFactory.generatePrivate(keySpec);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, privateKey);

            byte[] encryptedBytes = Base64.getDecoder().decode(encryptedBase64);
            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);

            return new String(decryptedBytes);
        } catch (Exception e) {
            log.error("RSA 解密失败", e);
            throw new RuntimeException("密码解密失败", e);
        }
    }
}
