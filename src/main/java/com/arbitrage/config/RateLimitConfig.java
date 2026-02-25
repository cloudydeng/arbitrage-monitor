package com.arbitrage.config;

import com.google.common.util.concurrent.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class RateLimitConfig {
    
    /**
     * 全局请求速率限制（每秒请求数）
     */
    @Value("${arbitrage.rate-limit.global:100}")
    private double globalRateLimit;
    
    /**
     * 每个交易所的API调用限制
     */
    @Value("${arbitrage.rate-limit.exchange:20}")
    private double exchangeRateLimit;
    
    /**
     * 套利检测请求限制
     */
    @Value("${arbitrage.rate-limit.detection:10}")
    private double detectionRateLimit;
    
    /**
     * 交易执行请求限制
     */
    @Value("${arbitrage.rate-limit.trade:5}")
    private double tradeRateLimit;
    
    /**
     * 全局速率限制器
     */
    @Bean
    public RateLimiter globalRateLimiter() {
        return RateLimiter.create(globalRateLimit);
    }
    
    /**
     * 交易所API速率限制器
     */
    @Bean
    public ConcurrentHashMap<String, RateLimiter> exchangeRateLimiters() {
        ConcurrentHashMap<String, RateLimiter> map = new ConcurrentHashMap<>();
        // 初始化主要交易所的速率限制器
        map.put("binance", RateLimiter.create(exchangeRateLimit));
        map.put("okx", RateLimiter.create(exchangeRateLimit));
        map.put("huobi", RateLimiter.create(exchangeRateLimit));
        map.put("gate", RateLimiter.create(exchangeRateLimit));
        map.put("bybit", RateLimiter.create(exchangeRateLimit));
        return map;
    }
    
    /**
     * 获取或创建交易所速率限制器
     */
    public RateLimiter getExchangeRateLimiter(String exchange, 
                                             ConcurrentHashMap<String, RateLimiter> limiters) {
        return limiters.computeIfAbsent(exchange.toLowerCase(), 
            k -> RateLimiter.create(exchangeRateLimit));
    }
    
    /**
     * 套利检测速率限制器
     */
    @Bean
    public RateLimiter detectionRateLimiter() {
        return RateLimiter.create(detectionRateLimit);
    }
    
    /**
     * 交易执行速率限制器
     */
    @Bean
    public RateLimiter tradeRateLimiter() {
        return RateLimiter.create(tradeRateLimit);
    }
    
    public double getGlobalRateLimit() {
        return globalRateLimit;
    }
    
    public double getExchangeRateLimit() {
        return exchangeRateLimit;
    }
    
    public double getDetectionRateLimit() {
        return detectionRateLimit;
    }
    
    public double getTradeRateLimit() {
        return tradeRateLimit;
    }
}