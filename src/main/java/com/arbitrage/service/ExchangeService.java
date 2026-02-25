package com.arbitrage.service;

import com.arbitrage.client.ExchangeClient;
import com.arbitrage.config.ExchangeConfig;
import com.arbitrage.model.MarketData;
import com.arbitrage.model.OrderBook;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ExchangeService {
    
    private final Map<String, ExchangeClient> exchangeClients;
    private final ExchangeConfig exchangeConfig;
    private final Map<String, Map<String, MarketData>> marketDataCache = new ConcurrentHashMap<>();
    private final Map<String, Long> lastUpdateTimes = new ConcurrentHashMap<>();
    
    @Autowired
    public ExchangeService(Map<String, ExchangeClient> exchangeClients, 
                          ExchangeConfig exchangeConfig) {
        this.exchangeClients = exchangeClients;
        this.exchangeConfig = exchangeConfig;
        initializeExchanges();
    }
    
    /**
     * 初始化所有交易所客户端
     */
    private void initializeExchanges() {
        log.info("开始初始化交易所客户端...");
        
        int successCount = 0;
        for (Map.Entry<String, ExchangeClient> entry : exchangeClients.entrySet()) {
            String exchangeName = entry.getKey();
            ExchangeClient client = entry.getValue();
            
            try {
                boolean initialized = client.initialize();
                if (initialized) {
                    successCount++;
                    log.info("交易所 {} 初始化成功", exchangeName);
                } else {
                    log.warn("交易所 {} 初始化失败", exchangeName);
                }
            } catch (Exception e) {
                log.error("初始化交易所 {} 时发生错误", exchangeName, e);
            }
        }
        
        log.info("交易所初始化完成，成功: {}/{}", successCount, exchangeClients.size());
    }
    
    /**
     * 获取所有已启用的交易所列表
     */
    public List<String> getEnabledExchanges() {
        return exchangeClients.keySet().stream()
                .sorted()
                .collect(Collectors.toList());
    }
    
    /**
     * 获取交易所客户端
     */
    public ExchangeClient getExchangeClient(String exchange) {
        return exchangeClients.get(exchange);
    }
    
    /**
     * 测试所有交易所连接
     */
    public Map<String, Boolean> testAllConnections() {
        Map<String, Boolean> results = new HashMap<>();
        
        for (Map.Entry<String, ExchangeClient> entry : exchangeClients.entrySet()) {
            String exchangeName = entry.getKey();
            ExchangeClient client = entry.getValue();
            
            try {
                boolean connected = client.testConnection();
                results.put(exchangeName, connected);
                
                if (!connected) {
                    log.warn("交易所 {} 连接测试失败", exchangeName);
                }
            } catch (Exception e) {
                log.error("测试交易所 {} 连接时发生错误", exchangeName, e);
                results.put(exchangeName, false);
            }
        }
        
        return results;
    }
    
    /**
     * 获取指定交易对在所有交易所的行情数据
     */
    public Map<String, MarketData> getMarketDataForSymbol(String symbol) {
        Map<String, MarketData> result = new HashMap<>();
        
        for (Map.Entry<String, ExchangeClient> entry : exchangeClients.entrySet()) {
            String exchangeName = entry.getKey();
            ExchangeClient client = entry.getValue();
            
            try {
                MarketData marketData = client.getTicker(symbol);
                if (marketData != null) {
                    result.put(exchangeName, marketData);
                    
                    // 更新缓存
                    marketDataCache.computeIfAbsent(exchangeName, k -> new HashMap<>())
                                 .put(symbol, marketData);
                    lastUpdateTimes.put(getCacheKey(exchangeName, symbol), System.currentTimeMillis());
                }
            } catch (Exception e) {
                log.error("获取 {} {} 行情数据失败", exchangeName, symbol, e);
            }
        }
        
        return result;
    }
    
    /**
     * 批量获取交易对行情数据
     */
    public Map<String, Map<String, MarketData>> getMarketDataForSymbols(List<String> symbols) {
        Map<String, Map<String, MarketData>> result = new HashMap<>();
        
        for (String symbol : symbols) {
            Map<String, MarketData> exchangeData = getMarketDataForSymbol(symbol);
            if (!exchangeData.isEmpty()) {
                result.put(symbol, exchangeData);
            }
        }
        
        return result;
    }
    
    /**
     * 获取订单簿数据
     */
    public OrderBook getOrderBook(String exchange, String symbol, int depth) {
        ExchangeClient client = exchangeClients.get(exchange);
        if (client == null) {
            log.warn("找不到交易所客户端: {}", exchange);
            return null;
        }
        
        try {
            return client.getOrderBook(symbol, depth);
        } catch (Exception e) {
            log.error("获取 {} {} 订单簿失败", exchange, symbol, e);
            return null;
        }
    }
    
    /**
     * 获取账户余额
     */
    public BigDecimal getBalance(String exchange, String currency) {
        ExchangeClient client = exchangeClients.get(exchange);
        if (client == null) {
            return BigDecimal.ZERO;
        }
        
        try {
            return client.getBalance(currency);
        } catch (Exception e) {
            log.error("获取 {} {} 余额失败", exchange, currency, e);
            return BigDecimal.ZERO;
        }
    }
    
    /**
     * 获取所有交易所的账户余额
     */
    public Map<String, Map<String, BigDecimal>> getAllBalances() {
        Map<String, Map<String, BigDecimal>> result = new HashMap<>();
        
        for (Map.Entry<String, ExchangeClient> entry : exchangeClients.entrySet()) {
            String exchangeName = entry.getKey();
            ExchangeClient client = entry.getValue();
            
            try {
                // 查询主要币种余额
                Map<String, BigDecimal> balances = new HashMap<>();
                List<String> currencies = Arrays.asList("USDT", "BTC", "ETH");
                
                for (String currency : currencies) {
                    BigDecimal balance = client.getBalance(currency);
                    if (balance.compareTo(BigDecimal.ZERO) > 0) {
                        balances.put(currency, balance);
                    }
                }
                
                if (!balances.isEmpty()) {
                    result.put(exchangeName, balances);
                }
            } catch (Exception e) {
                log.error("获取 {} 余额失败", exchangeName, e);
            }
        }
        
        return result;
    }
    
    /**
     * 从缓存获取行情数据
     */
    public MarketData getCachedMarketData(String exchange, String symbol) {
        String cacheKey = getCacheKey(exchange, symbol);
        Long lastUpdate = lastUpdateTimes.get(cacheKey);
        
        // 检查缓存是否过期（超过5秒）
        if (lastUpdate != null && System.currentTimeMillis() - lastUpdate < 5000) {
            Map<String, MarketData> exchangeData = marketDataCache.get(exchange);
            if (exchangeData != null) {
                return exchangeData.get(symbol);
            }
        }
        
        return null;
    }
    
    /**
     * 获取交易所状态统计
     */
    public Map<String, Object> getExchangeStats() {
        Map<String, Object> stats = new HashMap<>();
        Map<String, Boolean> connections = testAllConnections();
        
        int totalExchanges = exchangeClients.size();
        long connectedCount = connections.values().stream().filter(Boolean::booleanValue).count();
        
        stats.put("totalExchanges", totalExchanges);
        stats.put("connectedExchanges", connectedCount);
        stats.put("connectionStatus", connections);
        stats.put("cacheSize", marketDataCache.size());
        stats.put("lastUpdate", new Date());
        
        return stats;
    }
    
    /**
     * 清理过期缓存
     */
    public void cleanupCache() {
        long now = System.currentTimeMillis();
        List<String> expiredKeys = new ArrayList<>();
        
        for (Map.Entry<String, Long> entry : lastUpdateTimes.entrySet()) {
            if (now - entry.getValue() > 60000) { // 超过1分钟
                expiredKeys.add(entry.getKey());
            }
        }
        
        for (String key : expiredKeys) {
            lastUpdateTimes.remove(key);
            String[] parts = key.split(":");
            if (parts.length == 2) {
                Map<String, MarketData> exchangeData = marketDataCache.get(parts[0]);
                if (exchangeData != null) {
                    exchangeData.remove(parts[1]);
                }
            }
        }
        
        log.debug("清理了 {} 个过期缓存项", expiredKeys.size());
    }
    
    private String getCacheKey(String exchange, String symbol) {
        return exchange + ":" + symbol;
    }
}