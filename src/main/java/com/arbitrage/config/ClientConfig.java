package com.arbitrage.config;

import com.arbitrage.client.BinanceClient;
import com.arbitrage.client.ExchangeClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
@Slf4j
public class ClientConfig {
    
    @Autowired
    private ExchangeConfig exchangeConfig;
    
    @Bean
    public Map<String, ExchangeClient> exchangeClients() {
        Map<String, ExchangeClient> clients = new HashMap<>();
        
        // 配置Binance客户端
        if (exchangeConfig.getBinance() != null && exchangeConfig.getBinance().isEnabled()) {
            try {
                BinanceClient binanceClient = new BinanceClient(exchangeConfig);
                clients.put("binance", binanceClient);
                log.info("Binance客户端配置成功");
            } catch (Exception e) {
                log.error("配置Binance客户端失败", e);
            }
        } else {
            log.warn("Binance客户端未启用");
        }
        
        // TODO: 添加其他交易所客户端
        // OKX, Huobi等
        
        log.info("共配置了 {} 个交易所客户端", clients.size());
        return clients;
    }
}