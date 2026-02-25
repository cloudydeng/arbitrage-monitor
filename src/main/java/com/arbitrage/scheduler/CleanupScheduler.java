package com.arbitrage.scheduler;

import com.arbitrage.service.ExchangeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class CleanupScheduler {
    
    private final ExchangeService exchangeService;
    
    @Autowired
    public CleanupScheduler(ExchangeService exchangeService) {
        this.exchangeService = exchangeService;
    }
    
    /**
     * 定期清理过期缓存
     * 每5分钟执行一次
     */
    @Scheduled(fixedRate = 5 * 60 * 1000) // 5分钟
    public void cleanupCache() {
        try {
            exchangeService.cleanupCache();
        } catch (Exception e) {
            log.error("清理缓存时发生错误", e);
        }
    }
}