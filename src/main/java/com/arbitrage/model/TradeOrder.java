package com.arbitrage.model;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TradeOrder {
    private String orderId;           // 订单ID（交易所返回）
    private String clientOrderId;     // 客户端订单ID
    private String symbol;            // 交易对
    private String exchange;          // 交易所
    private String side;              // 买卖方向: BUY/SELL
    private String type;              // 订单类型: LIMIT/MARKET
    private BigDecimal price;         // 价格
    private BigDecimal quantity;      // 数量
    private BigDecimal executedQty;   // 已成交数量
    private BigDecimal executedPrice; // 成交均价
    private BigDecimal fee;           // 手续费
    private String feeCurrency;       // 手续费币种
    private OrderStatus status;       // 订单状态
    private String errorMessage;      // 错误信息
    private LocalDateTime createTime; // 创建时间
    private LocalDateTime updateTime; // 更新时间
    private LocalDateTime finishTime; // 完成时间
    private String arbitrageId;       // 关联的套利机会ID
    
    public enum OrderStatus {
        PENDING,        // 待处理
        NEW,            // 已创建
        PARTIALLY_FILLED, // 部分成交
        FILLED,         // 完全成交
        CANCELLED,      // 已取消
        REJECTED,       // 已拒绝
        EXPIRED         // 已过期
    }
    
    public TradeOrder() {
        this.createTime = LocalDateTime.now();
        this.status = OrderStatus.PENDING;
    }
    
    public boolean isCompleted() {
        return status == OrderStatus.FILLED || 
               status == OrderStatus.CANCELLED || 
               status == OrderStatus.REJECTED ||
               status == OrderStatus.EXPIRED;
    }
    
    public boolean isActive() {
        return status == OrderStatus.NEW || status == OrderStatus.PARTIALLY_FILLED;
    }
    
    public BigDecimal getRemainingQuantity() {
        if (executedQty == null) {
            return quantity;
        }
        return quantity.subtract(executedQty);
    }
    
    public BigDecimal getTotalValue() {
        if (price != null && quantity != null) {
            return price.multiply(quantity);
        }
        return BigDecimal.ZERO;
    }
    
    public BigDecimal getExecutedValue() {
        if (executedPrice != null && executedQty != null) {
            return executedPrice.multiply(executedQty);
        }
        return BigDecimal.ZERO;
    }
}