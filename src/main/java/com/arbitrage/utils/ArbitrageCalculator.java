package com.arbitrage.utils;

import com.arbitrage.model.ArbitrageOpportunity;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * 套利计算工具类
 */
@UtilityClass
public class ArbitrageCalculator {
    
    /**
     * 计算套利净利润
     * @param buyPrice 买入价格
     * @param sellPrice 卖出价格
     * @param feeRate 手续费率（例如0.001表示0.1%）
     * @param quantity 交易数量
     * @return 净利润（扣除手续费）
     */
    public BigDecimal calculateNetProfit(BigDecimal buyPrice, BigDecimal sellPrice, 
                                        BigDecimal feeRate, BigDecimal quantity) {
        if (buyPrice == null || sellPrice == null || feeRate == null || quantity == null) {
            return BigDecimal.ZERO;
        }
        
        // 买入成本 = 买入价格 * 数量 * (1 + 手续费率)
        BigDecimal buyCost = buyPrice.multiply(quantity)
            .multiply(BigDecimal.ONE.add(feeRate));
        
        // 卖出收入 = 卖出价格 * 数量 * (1 - 手续费率)
        BigDecimal sellIncome = sellPrice.multiply(quantity)
            .multiply(BigDecimal.ONE.subtract(feeRate));
        
        // 净利润 = 卖出收入 - 买入成本
        return sellIncome.subtract(buyCost);
    }
    
    /**
     * 计算套利利润率（百分比）
     */
    public BigDecimal calculateProfitPercentage(BigDecimal buyPrice, BigDecimal sellPrice, 
                                               BigDecimal feeRate) {
        if (buyPrice == null || sellPrice == null || feeRate == null || 
            buyPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        
        // 买入成本比率（考虑手续费）
        BigDecimal buyCostRatio = BigDecimal.ONE.add(feeRate);
        
        // 卖出收入比率（考虑手续费）
        BigDecimal sellIncomeRatio = BigDecimal.ONE.subtract(feeRate);
        
        // 实际卖出/买入价格比率
        BigDecimal priceRatio = sellPrice.divide(buyPrice, 8, RoundingMode.HALF_UP);
        
        // 净收益率 = (卖出收入/买入成本) - 1
        BigDecimal netReturnRatio = priceRatio.multiply(sellIncomeRatio)
            .divide(buyCostRatio, 8, RoundingMode.HALF_UP)
            .subtract(BigDecimal.ONE);
        
        return netReturnRatio;
    }
    
    /**
     * 计算价格差异百分比
     */
    public BigDecimal calculatePriceDifference(BigDecimal price1, BigDecimal price2) {
        if (price1 == null || price2 == null || price2.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        
        return price1.subtract(price2)
            .abs()
            .divide(price2, 6, RoundingMode.HALF_UP);
    }
    
    /**
     * 计算买卖价差
     */
    public BigDecimal calculateSpread(BigDecimal bidPrice, BigDecimal askPrice) {
        if (bidPrice == null || askPrice == null || bidPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        
        return askPrice.subtract(bidPrice)
            .divide(bidPrice, 6, RoundingMode.HALF_UP);
    }
    
    /**
     * 计算套利机会ID
     */
    public String generateOpportunityId(String symbol, String buyExchange, 
                                       String sellExchange, BigDecimal buyPrice, 
                                       BigDecimal sellPrice) {
        String key = String.format("%s-%s-%s-%s-%s", 
            symbol, buyExchange, sellExchange, 
            buyPrice.setScale(2, RoundingMode.HALF_UP),
            sellPrice.setScale(2, RoundingMode.HALF_UP));
        
        // 使用UUID的前8位作为唯一标识
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        return StringUtils.substring(key, 0, Math.min(key.length(), 20)) + "-" + uuid;
    }
    
    /**
     * 验证套利机会是否有效
     */
    public boolean validateOpportunity(ArbitrageOpportunity opportunity, BigDecimal minProfitRate) {
        if (opportunity == null) {
            return false;
        }
        
        // 检查必填字段
        if (StringUtils.isBlank(opportunity.getSymbol()) ||
            StringUtils.isBlank(opportunity.getBuyExchange()) ||
            StringUtils.isBlank(opportunity.getSellExchange()) ||
            opportunity.getBuyPrice() == null ||
            opportunity.getSellPrice() == null ||
            opportunity.getBuyPrice().compareTo(BigDecimal.ZERO) <= 0 ||
            opportunity.getSellPrice().compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        
        // 检查买入卖出价格有效性
        if (opportunity.getSellPrice().compareTo(opportunity.getBuyPrice()) <= 0) {
            return false;
        }
        
        // 检查是否同一交易所
        if (opportunity.getBuyExchange().equals(opportunity.getSellExchange())) {
            return false;
        }
        
        // 检查利润率是否达到阈值
        if (minProfitRate != null) {
            BigDecimal profitRate = calculateProfitPercentage(
                opportunity.getBuyPrice(),
                opportunity.getSellPrice(),
                opportunity.getTradeFeeBuy() != null ? opportunity.getTradeFeeBuy() : BigDecimal.valueOf(0.001)
            );
            
            if (profitRate.compareTo(minProfitRate) < 0) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * 计算可交易量
     */
    public BigDecimal calculateAvailableVolume(BigDecimal buyVolume, BigDecimal sellVolume, 
                                              BigDecimal price, BigDecimal balance) {
        if (buyVolume == null || sellVolume == null || price == null || balance == null) {
            return BigDecimal.ZERO;
        }
        
        // 取两个交易所的最小可交易量
        BigDecimal minMarketVolume = buyVolume.min(sellVolume);
        
        // 根据资金限制计算可交易量
        BigDecimal balanceBasedVolume = balance.divide(price, 8, RoundingMode.DOWN);
        
        // 返回更小的那个
        return minMarketVolume.min(balanceBasedVolume);
    }
}