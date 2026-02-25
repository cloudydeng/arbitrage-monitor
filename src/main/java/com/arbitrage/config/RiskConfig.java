package com.arbitrage.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "risk")
public class RiskConfig {
    private int orderRateLimit;      // 每秒最大下单数
    private int cancelRateLimit;     // 每秒最大撤单数
    private int maxOpenOrders;       // 最大挂单数
    private double priceDeviation;   // 价格偏离度限制
}