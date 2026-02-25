package com.arbitrage.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "arbitrage")
public class ArbitrageConfig {
    private boolean enabled;
    private int threadPoolSize;
    private int cacheTtl;
    private Strategies strategies;
    private MonitorConfig monitor;
    private TradeConfig trade;
    
    @Data
    public static class Strategies {
        private SimpleArbitrage simpleArbitrage;
        private TriangularArbitrage triangularArbitrage;
    }
    
    @Data
    public static class SimpleArbitrage {
        private boolean enabled;
        private double minProfitRate;
        private double maxSpread;
        private int checkInterval;
        private int maxOpportunities;
    }
    
    @Data
    public static class TriangularArbitrage {
        private boolean enabled;
        private double minProfitRate;
        private List<String> symbols;
        private int checkInterval;
    }
    
    @Data
    public static class MonitorConfig {
        private List<String> symbols;
        private List<String> exchanges;
        private int depthLevel;
        private int updateInterval;
    }
    
    @Data
    public static class TradeConfig {
        private boolean autoExecute;
        private double maxOrderAmount;
        private double maxDailyVolume;
        private double feeRate;
    }
}