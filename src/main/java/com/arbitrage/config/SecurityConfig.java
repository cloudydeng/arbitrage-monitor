package com.arbitrage.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Configuration
public class SecurityConfig {
    
    /**
     * 加密密钥（从环境变量获取）
     */
    @Value("${app.security.encryption-key:default-encryption-key-for-development-only}")
    private String encryptionKey;
    
    /**
     * 加密算法
     */
    private static final String ALGORITHM = "AES";
    
    /**
     * 加密模式
     */
    private static final String TRANSFORMATION = "AES/ECB/PKCS5Padding";
    
    /**
     * 密码编码器（用于API密钥验证）
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    /**
     * API密钥加密器
     */
    @Bean
    public ApiKeyEncryptor apiKeyEncryptor() throws NoSuchAlgorithmException {
        return new ApiKeyEncryptor(encryptionKey);
    }
    
    /**
     * API密钥加密器类
     */
    public static class ApiKeyEncryptor {
        
        private final SecretKey secretKey;
        
        public ApiKeyEncryptor(String encryptionKey) {
            // 确保密钥长度为16、24或32字节（128、192或256位）
            byte[] keyBytes = encryptionKey.getBytes(StandardCharsets.UTF_8);
            byte[] adjustedKey = adjustKeyLength(keyBytes, 32); // 使用256位密钥
            this.secretKey = new SecretKeySpec(adjustedKey, ALGORITHM);
        }
        
        /**
         * 加密API密钥
         */
        public String encrypt(String plainText) {
            try {
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.ENCRYPT_MODE, secretKey);
                byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
                return Base64.getEncoder().encodeToString(encryptedBytes);
            } catch (Exception e) {
                throw new SecurityException("加密API密钥失败", e);
            }
        }
        
        /**
         * 解密API密钥
         */
        public String decrypt(String encryptedText) {
            try {
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.DECRYPT_MODE, secretKey);
                byte[] decodedBytes = Base64.getDecoder().decode(encryptedText);
                byte[] decryptedBytes = cipher.doFinal(decodedBytes);
                return new String(decryptedBytes, StandardCharsets.UTF_8);
            } catch (Exception e) {
                throw new SecurityException("解密API密钥失败", e);
            }
        }
        
        /**
         * 调整密钥长度
         */
        private byte[] adjustKeyLength(byte[] key, int length) {
            if (key.length == length) {
                return key;
            }
            
            byte[] adjustedKey = new byte[length];
            System.arraycopy(key, 0, adjustedKey, 0, Math.min(key.length, length));
            
            // 如果原始密钥较短，用0填充
            for (int i = key.length; i < length; i++) {
                adjustedKey[i] = 0;
            }
            
            return adjustedKey;
        }
    }
}