package com.arbitrage.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "exchange")
public class ExchangeConfig {
    private BinanceConfig binance;
    private OkxConfig okx;
    private HuobiConfig huobi;
    
    @Data
    public static class BinanceConfig {
        private boolean enabled;
        private String apiKey;
        private String apiSecret;
        private boolean testnet;
        private String baseUrl;
        private String testnetUrl;
        private String websocketUrl;
    }
    
    @Data
    public static class OkxConfig {
        private boolean enabled;
        private String apiKey;
        private String apiSecret;
        private String passphrase;
        private String baseUrl;
        private String websocketUrl;
    }
    
    @Data
    public static class HuobiConfig {
        private boolean enabled;
        private String accessKey;
        private String secretKey;
        private String baseUrl;
        private String websocketUrl;
    }
}