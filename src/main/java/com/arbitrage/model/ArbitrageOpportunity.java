package com.arbitrage.model;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
public class ArbitrageOpportunity {
    private String id;                     // 机会ID
    private String symbol;                 // 交易对
    private String buyExchange;            // 买入交易所
    private String sellExchange;           // 卖出交易所
    private BigDecimal buyPrice;           // 买入价格
    private BigDecimal sellPrice;          // 卖出价格
    private BigDecimal spreadPercentage;   // 价差百分比
    private BigDecimal estimatedProfit;    // 预估利润
    private BigDecimal potentialProfit;    // 潜在利润率
    private BigDecimal volume;             // 可交易量
    private Integer confidenceLevel;       // 置信级别 1-5
    private LocalDateTime detectedTime;    // 发现时间
    private BigDecimal tradeFeeBuy;        // 买入手续费率
    private BigDecimal tradeFeeSell;       // 卖出手续费率
    private BigDecimal transferFee;        // 转账费用
    private BigDecimal minProfitThreshold; // 最小利润阈值
    private Map<String, Object> metadata;  // 附加信息
    private OpportunityType type;          // 机会类型
    private OpportunityStatus status;      // 机会状态
    private LocalDateTime expiryTime;      // 过期时间
    
    public enum OpportunityType {
        SIMPLE_ARBITRAGE,     // 简单套利（买低卖高）
        TRIANGULAR_ARBITRAGE, // 三角套利
        STATISTICAL_ARBITRAGE // 统计套利
    }
    
    public enum OpportunityStatus {
        DETECTED,    // 已检测
        VALIDATED,   // 已验证
        EXECUTING,   // 执行中
        COMPLETED,   // 已完成
        EXPIRED,     // 已过期
        CANCELLED    // 已取消
    }
    
    public ArbitrageOpportunity() {
        this.id = UUID.randomUUID().toString();
        this.detectedTime = LocalDateTime.now();
        this.status = OpportunityStatus.DETECTED;
        this.expiryTime = LocalDateTime.now().plusSeconds(30); // 默认30秒过期
    }
    
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiryTime);
    }
    
    public boolean isValid() {
        return status == OpportunityStatus.DETECTED || status == OpportunityStatus.VALIDATED;
    }
    
    public BigDecimal calculateProfitPercentage() {
        if (buyPrice != null && buyPrice.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal grossProfit = sellPrice.subtract(buyPrice);
            BigDecimal profitPercentage = grossProfit.divide(buyPrice, 6, java.math.RoundingMode.HALF_UP);
            
            // 扣除手续费
            if (tradeFeeBuy != null && tradeFeeSell != null) {
                BigDecimal totalFee = tradeFeeBuy.add(tradeFeeSell);
                profitPercentage = profitPercentage.subtract(totalFee);
            }
            
            return profitPercentage;
        }
        return BigDecimal.ZERO;
    }
}