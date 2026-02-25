package com.arbitrage.model;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Data
public class MarketData {
    private String exchange;          // 交易所名称
    private String symbol;            // 交易对
    private BigDecimal bidPrice;      // 买一价
    private BigDecimal askPrice;      // 卖一价
    private BigDecimal lastPrice;     // 最新成交价
    private BigDecimal volume;        // 24小时成交量
    private BigDecimal high;          // 24小时最高价
    private BigDecimal low;           // 24小时最低价
    private BigDecimal spread;        // 买卖价差
    private LocalDateTime timestamp;  // 时间戳
    
    public MarketData() {
        this.timestamp = LocalDateTime.now();
    }
    
    public MarketData(String exchange, String symbol) {
        this.exchange = exchange;
        this.symbol = symbol;
        this.timestamp = LocalDateTime.now();
    }
    
    public BigDecimal calculateSpreadPercentage() {
        if (bidPrice != null && askPrice != null && bidPrice.compareTo(BigDecimal.ZERO) > 0) {
            return askPrice.subtract(bidPrice)
                    .divide(bidPrice, 6, java.math.RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MarketData that = (MarketData) o;
        return Objects.equals(exchange, that.exchange) && 
               Objects.equals(symbol, that.symbol);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(exchange, symbol);
    }
}