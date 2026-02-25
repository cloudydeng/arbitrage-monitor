package com.arbitrage.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RetryConfig {
    
    /**
     * API请求最大重试次数
     */
    @Value("${arbitrage.retry.max-attempts:3}")
    private int maxAttempts;
    
    /**
     * 重试基础延迟（毫秒）
     */
    @Value("${arbitrage.retry.base-delay-ms:1000}")
    private long baseDelayMs;
    
    /**
     * 最大延迟（毫秒）
     */
    @Value("${arbitrage.retry.max-delay-ms:10000}")
    private long maxDelayMs;
    
    /**
     * 是否启用指数退避
     */
    @Value("${arbitrage.retry.backoff.enabled:true}")
    private boolean backoffEnabled;
    
    /**
     * 指数退避乘数
     */
    @Value("${arbitrage.retry.backoff.multiplier:2}")
    private double backoffMultiplier;
    
    public int getMaxAttempts() {
        return maxAttempts;
    }
    
    public long getBaseDelayMs() {
        return baseDelayMs;
    }
    
    public long getMaxDelayMs() {
        return maxDelayMs;
    }
    
    public boolean isBackoffEnabled() {
        return backoffEnabled;
    }
    
    public double getBackoffMultiplier() {
        return backoffMultiplier;
    }
    
    /**
     * 计算重试延迟
     * @param attempt 当前尝试次数（从0开始）
     * @return 延迟毫秒数
     */
    public long calculateDelay(int attempt) {
        if (!backoffEnabled || attempt <= 0) {
            return baseDelayMs;
        }
        
        long delay = (long) (baseDelayMs * Math.pow(backoffMultiplier, attempt - 1));
        return Math.min(delay, maxDelayMs);
    }
}