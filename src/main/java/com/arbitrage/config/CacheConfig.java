package com.arbitrage.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Cache;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class CacheConfig {
    
    /**
     * 行情数据缓存
     * 最大1000条，1秒过期
     */
    @Bean
    public Cache<String, Object> marketDataCache() {
        return Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(1, TimeUnit.SECONDS)
            .recordStats()
            .build();
    }
    
    /**
     * 订单簿缓存
     * 最大500条，2秒过期
     */
    @Bean
    public Cache<String, Object> orderBookCache() {
        return Caffeine.newBuilder()
            .maximumSize(500)
            .expireAfterWrite(2, TimeUnit.SECONDS)
            .recordStats()
            .build();
    }
    
    /**
     * 套利机会缓存
     * 最大200条，30秒过期
     */
    @Bean
    public Cache<String, Object> arbitrageCache() {
        return Caffeine.newBuilder()
            .maximumSize(200)
            .expireAfterWrite(30, TimeUnit.SECONDS)
            .recordStats()
            .build();
    }
    
    /**
     * API响应缓存
     * 最大1000条，5秒过期
     */
    @Bean
    public Cache<String, Object> apiResponseCache() {
        return Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(5, TimeUnit.SECONDS)
            .recordStats()
            .build();
    }
}