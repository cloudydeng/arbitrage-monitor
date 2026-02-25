package com.arbitrage.model;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class OrderBook {
    private String exchange;          // 交易所名称
    private String symbol;            // 交易对
    private Long lastUpdateId;        // 最后更新ID
    private List<DepthLevel> bids;    // 买单深度
    private List<DepthLevel> asks;    // 卖单深度
    private LocalDateTime timestamp;  // 时间戳
    private BigDecimal totalBidVolume; // 买单总量
    private BigDecimal totalAskVolume; // 卖单总量
    
    @Data
    public static class DepthLevel {
        private BigDecimal price;     // 价格
        private BigDecimal quantity;  // 数量
        private BigDecimal amount;    // 金额
        
        public DepthLevel() {}
        
        public DepthLevel(BigDecimal price, BigDecimal quantity) {
            this.price = price;
            this.quantity = quantity;
            this.amount = price.multiply(quantity);
        }
    }
    
    public OrderBook() {
        this.bids = new ArrayList<>();
        this.asks = new ArrayList<>();
        this.timestamp = LocalDateTime.now();
    }
    
    public OrderBook(String exchange, String symbol) {
        this();
        this.exchange = exchange;
        this.symbol = symbol;
    }
    
    /**
     * 获取指定深度的最佳买价
     */
    public BigDecimal getBestBidPrice(int depth) {
        if (bids == null || bids.isEmpty() || depth <= 0) {
            return BigDecimal.ZERO;
        }
        int index = Math.min(depth - 1, bids.size() - 1);
        return bids.get(index).getPrice();
    }
    
    /**
     * 获取指定深度的最佳卖价
     */
    public BigDecimal getBestAskPrice(int depth) {
        if (asks == null || asks.isEmpty() || depth <= 0) {
            return BigDecimal.ZERO;
        }
        int index = Math.min(depth - 1, asks.size() - 1);
        return asks.get(index).getPrice();
    }
    
    /**
     * 计算累计买卖量
     */
    public void calculateTotalVolumes() {
        this.totalBidVolume = bids.stream()
                .map(DepthLevel::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        this.totalAskVolume = asks.stream()
                .map(DepthLevel::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    
    /**
     * 获取前N档买单
     */
    public List<DepthLevel> getTopBids(int n) {
        return bids.stream()
                .limit(Math.min(n, bids.size()))
                .collect(Collectors.toList());
    }
    
    /**
     * 获取前N档卖单
     */
    public List<DepthLevel> getTopAsks(int n) {
        return asks.stream()
                .limit(Math.min(n, asks.size()))
                .collect(Collectors.toList());
    }
    
    /**
     * 计算买卖价差
     */
    public BigDecimal calculateSpread() {
        BigDecimal bestBid = getBestBidPrice(1);
        BigDecimal bestAsk = getBestAskPrice(1);
        
        if (bestBid.compareTo(BigDecimal.ZERO) > 0 && bestAsk.compareTo(BigDecimal.ZERO) > 0) {
            return bestAsk.subtract(bestBid);
        }
        return BigDecimal.ZERO;
    }
    
    /**
     * 计算买卖价差百分比
     */
    public BigDecimal calculateSpreadPercentage() {
        BigDecimal spread = calculateSpread();
        BigDecimal bestBid = getBestBidPrice(1);
        
        if (spread.compareTo(BigDecimal.ZERO) > 0 && bestBid.compareTo(BigDecimal.ZERO) > 0) {
            return spread.divide(bestBid, 6, java.math.RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }
}