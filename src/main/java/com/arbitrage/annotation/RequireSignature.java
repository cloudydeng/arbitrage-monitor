package com.arbitrage.annotation;

import java.lang.annotation.*;

/**
 * 标记需要API签名的接口
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireSignature {
    
    /**
     * 签名类型
     */
    SignatureType type() default SignatureType.HMAC_SHA256;
    
    /**
     * 超时时间（秒）
     */
    int timeout() default 300;
    
    /**
     * 是否需要时间戳
     */
    boolean requireTimestamp() default true;
    
    /**
     * 是否需要nonce
     */
    boolean requireNonce() default true;
    
    enum SignatureType {
        HMAC_SHA256,
        HMAC_SHA512,
        RSA
    }
}