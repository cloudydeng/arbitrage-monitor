package com.arbitrage.service;

import com.arbitrage.client.ExchangeClient;
import com.arbitrage.config.ArbitrageConfig;
import com.arbitrage.model.ArbitrageOpportunity;
import com.arbitrage.model.MarketData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ArbitrageDetectorService {
    
    private final ArbitrageConfig config;
    private final Map<String, ExchangeClient> exchangeClients;
    private final List<ArbitrageOpportunity> opportunities = new CopyOnWriteArrayList<>();
    private final Map<String, MarketData> marketDataCache = new ConcurrentHashMap<>();
    
    // 监控的交易对
    private final List<String> monitoredSymbols = Arrays.asList(
        "BTCUSDT", "ETHUSDT", "BNBUSDT", "SOLUSDT", "ADAUSDT"
    );
    
    @Autowired
    public ArbitrageDetectorService(ArbitrageConfig config, 
                                   Map<String, ExchangeClient> exchangeClients) {
        this.config = config;
        this.exchangeClients = exchangeClients;
    }
    
    /**
     * 定时检测套利机会
     */
    @Scheduled(fixedDelayString = "${arbitrage.strategies.simple-arbitrage.check-interval:1000}")
    public void detectArbitrageOpportunities() {
        if (!config.isEnabled()) {
            return;
        }
        
        try {
            // 1. 收集市场数据
            Map<String, Map<String, MarketData>> allMarketData = collectMarketData();
            
            // 2. 检测简单套利
            if (config.getStrategies().getSimpleArbitrage().isEnabled()) {
                detectSimpleArbitrage(allMarketData);
            }
            
            // 3. 清理过期机会
            cleanupExpiredOpportunities();
            
        } catch (Exception e) {
            log.error("检测套利机会时发生错误", e);
        }
    }
    
    /**
     * 收集所有交易所的市场数据
     */
    private Map<String, Map<String, MarketData>> collectMarketData() {
        Map<String, Map<String, MarketData>> allData = new HashMap<>();
        
        for (Map.Entry<String, ExchangeClient> entry : exchangeClients.entrySet()) {
            String exchange = entry.getKey();
            ExchangeClient client = entry.getValue();
            
            try {
                Map<String, MarketData> exchangeData = new HashMap<>();
                
                // 为每个交易对获取行情数据
                for (String symbol : monitoredSymbols) {
                    MarketData marketData = client.getTicker(symbol);
                    if (marketData != null) {
                        exchangeData.put(symbol, marketData);
                        
                        // 更新缓存
                        String cacheKey = exchange + ":" + symbol;
                        marketDataCache.put(cacheKey, marketData);
                    }
                }
                
                allData.put(exchange, exchangeData);
                
            } catch (Exception e) {
                log.error("获取 {} 市场数据失败", exchange, e);
            }
        }
        
        return allData;
    }
    
    /**
     * 检测简单套利机会（买低卖高）
     */
    private void detectSimpleArbitrage(Map<String, Map<String, MarketData>> marketData) {
        for (String symbol : monitoredSymbols) {
            try {
                // 收集该交易对在所有交易所的数据
                Map<String, MarketData> symbolData = new HashMap<>();
                for (Map.Entry<String, Map<String, MarketData>> entry : marketData.entrySet()) {
                    String exchange = entry.getKey();
                    MarketData data = entry.getValue().get(symbol);
                    if (data != null) {
                        symbolData.put(exchange, data);
                    }
                }
                
                if (symbolData.size() < 2) {
                    continue; // 至少需要两个交易所的数据
                }
                
                // 寻找最低卖价（买入）和最高买价（卖出）
                findBestArbitrageOpportunity(symbol, symbolData);
                
            } catch (Exception e) {
                log.error("检测 {} 套利机会失败", symbol, e);
            }
        }
    }
    
    /**
     * 寻找最佳套利机会
     */
    private void findBestArbitrageOpportunity(String symbol, 
                                              Map<String, MarketData> symbolData) {
        MarketData bestBuyData = null;  // 最佳买入（最低卖价）
        MarketData bestSellData = null; // 最佳卖出（最高买价）
        BigDecimal minProfitThreshold = BigDecimal.valueOf(
            config.getStrategies().getSimpleArbitrage().getMinProfitRate()
        );
        
        for (MarketData data : symbolData.values()) {
            // 寻找最低卖价（买入）
            if (bestBuyData == null || 
                data.getAskPrice().compareTo(bestBuyData.getAskPrice()) < 0) {
                bestBuyData = data;
            }
            
            // 寻找最高买价（卖出）
            if (bestSellData == null || 
                data.getBidPrice().compareTo(bestSellData.getBidPrice()) > 0) {
                bestSellData = data;
            }
        }
        
        // 检查是否找到有效的套利机会
        if (bestBuyData != null && bestSellData != null &&
            !bestBuyData.getExchange().equals(bestSellData.getExchange())) {
            
            BigDecimal buyPrice = bestBuyData.getAskPrice();
            BigDecimal sellPrice = bestSellData.getBidPrice();
            
            // 计算价差和利润率
            BigDecimal priceDifference = sellPrice.subtract(buyPrice);
            BigDecimal profitPercentage = priceDifference
                .divide(buyPrice, 6, RoundingMode.HALF_UP);
            
            // 扣除手续费
            BigDecimal feeRate = BigDecimal.valueOf(config.getTrade().getFeeRate());
            BigDecimal totalFee = feeRate.multiply(BigDecimal.valueOf(2)); // 买卖双向手续费
            BigDecimal netProfit = profitPercentage.subtract(totalFee);
            
            // 检查是否达到最小利润阈值
            if (netProfit.compareTo(minProfitThreshold) > 0) {
                createArbitrageOpportunity(symbol, bestBuyData, bestSellData, netProfit);
            }
        }
    }
    
    /**
     * 创建套利机会
     */
    private void createArbitrageOpportunity(String symbol, 
                                           MarketData buyData,
                                           MarketData sellData,
                                           BigDecimal profitPercentage) {
        ArbitrageOpportunity opportunity = new ArbitrageOpportunity();
        opportunity.setSymbol(symbol);
        opportunity.setBuyExchange(buyData.getExchange());
        opportunity.setSellExchange(sellData.getExchange());
        opportunity.setBuyPrice(buyData.getAskPrice());
        opportunity.setSellPrice(sellData.getBidPrice());
        opportunity.setSpreadPercentage(profitPercentage);
        opportunity.setPotentialProfit(profitPercentage);
        opportunity.setType(ArbitrageOpportunity.OpportunityType.SIMPLE_ARBITRAGE);
        opportunity.setStatus(ArbitrageOpportunity.OpportunityStatus.DETECTED);
        opportunity.setDetectedTime(LocalDateTime.now());
        
        // 设置手续费率
        BigDecimal feeRate = BigDecimal.valueOf(config.getTrade().getFeeRate());
        opportunity.setTradeFeeBuy(feeRate);
        opportunity.setTradeFeeSell(feeRate);
        
                    // 计算预估利润（假设交易1个单位的标的）
            BigDecimal unitValue = BigDecimal.ONE;
            // 买入成本 = 买入价格 * 数量 * (1 + 手续费率)
            BigDecimal buyCost = buyData.getAskPrice().multiply(unitValue)
                .multiply(BigDecimal.ONE.add(feeRate));
            
            // 卖出收入 = 卖出价格 * 数量 * (1 - 手续费率)
            BigDecimal sellIncome = sellData.getBidPrice().multiply(unitValue)
                .multiply(BigDecimal.ONE.subtract(feeRate));
            
            // 净利润 = 卖出收入 - 买入成本
            BigDecimal netProfit = sellIncome.subtract(buyCost);
            opportunity.setEstimatedProfit(netProfit);
        
        // 计算置信级别
        int confidenceLevel = calculateConfidenceLevel(buyData, sellData);
        opportunity.setConfidenceLevel(confidenceLevel);
        
        // 设置最小利润阈值
        opportunity.setMinProfitThreshold(BigDecimal.valueOf(
            config.getStrategies().getSimpleArbitrage().getMinProfitRate()
        ));
        
        synchronized (opportunities) {
            // 检查是否已存在类似机会
            boolean exists = opportunities.stream()
                .anyMatch(opp -> opp.getSymbol().equals(symbol) &&
                               opp.getBuyExchange().equals(buyData.getExchange()) &&
                               opp.getSellExchange().equals(sellData.getExchange()));
            
            if (!exists) {
                opportunities.add(opportunity);
                log.info("发现套利机会: {}-{} -> {}: 利润={}%, 买入价={}, 卖出价={}", 
                    buyData.getExchange(), sellData.getExchange(), symbol,
                    profitPercentage.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP),
                    buyData.getAskPrice(), sellData.getBidPrice());
            }
        }
    }
    
    /**
     * 计算置信级别
     */
    private int calculateConfidenceLevel(MarketData buyData, MarketData sellData) {
        int confidence = 3; // 基础置信级别
        
        // 基于价差：价差越大，置信度越高
        BigDecimal spread = sellData.getBidPrice().subtract(buyData.getAskPrice());
        BigDecimal spreadPercentage = spread.divide(buyData.getAskPrice(), 6, RoundingMode.HALF_UP);
        
        if (spreadPercentage.compareTo(new BigDecimal("0.01")) > 0) { // > 1%
            confidence += 1;
        } else if (spreadPercentage.compareTo(new BigDecimal("0.02")) > 0) { // > 2%
            confidence += 2;
        }
        
        // 基于成交量：成交量越大，置信度越高
        if (buyData.getVolume() != null && sellData.getVolume() != null) {
            BigDecimal minVolume = buyData.getVolume().min(sellData.getVolume());
            if (minVolume.compareTo(new BigDecimal("1000")) > 0) {
                confidence += 1;
            }
        }
        
        return Math.min(confidence, 5); // 最高为5
    }
    
    /**
     * 清理过期机会
     */
    private void cleanupExpiredOpportunities() {
        int initialSize = opportunities.size();
        
        // 使用迭代器安全地删除过期机会
        var iterator = opportunities.iterator();
        while (iterator.hasNext()) {
            ArbitrageOpportunity opportunity = iterator.next();
            if (opportunity.isExpired()) {
                iterator.remove();
            }
        }
        
        if (initialSize != opportunities.size()) {
            log.debug("清理了 {} 个过期套利机会", initialSize - opportunities.size());
        }
        
        // 限制最大机会数量
        int maxOpportunities = config.getStrategies().getSimpleArbitrage().getMaxOpportunities();
        if (opportunities.size() > maxOpportunities) {
            // 按利润率排序并保留最好的
            List<ArbitrageOpportunity> sorted = new ArrayList<>(opportunities);
            sorted.sort((a, b) -> b.getPotentialProfit().compareTo(a.getPotentialProfit()));
            
            opportunities.clear();
            opportunities.addAll(sorted.subList(0, Math.min(maxOpportunities, sorted.size())));
        }
    }
    
    /**
     * 获取所有套利机会
     */
    public List<ArbitrageOpportunity> getAllOpportunities() {
        synchronized (opportunities) {
            return new ArrayList<>(opportunities);
        }
    }
    
    /**
     * 获取指定交易对的套利机会
     */
    public List<ArbitrageOpportunity> getOpportunitiesBySymbol(String symbol) {
        synchronized (opportunities) {
            return opportunities.stream()
                .filter(opp -> opp.getSymbol().equals(symbol))
                .collect(Collectors.toList());
        }
    }
    
    /**
     * 获取机会数量
     */
    public int getOpportunityCount() {
        synchronized (opportunities) {
            return opportunities.size();
        }
    }
}