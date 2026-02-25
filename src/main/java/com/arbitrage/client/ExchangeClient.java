package com.arbitrage.client;

import com.arbitrage.model.MarketData;
import com.arbitrage.model.OrderBook;
import com.arbitrage.model.TradeOrder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 交易所客户端接口
 * 所有交易所客户端都应实现此接口
 */
public interface ExchangeClient {
    
    /**
     * 获取交易所名称
     */
    String getExchangeName();
    
    /**
     * 初始化客户端
     */
    boolean initialize();
    
    /**
     * 测试连接
     */
    boolean testConnection();
    
    /**
     * 获取账户信息
     */
    Map<String, Object> getAccountInfo();
    
    /**
     * 获取账户余额
     */
    BigDecimal getBalance(String currency);
    
    /**
     * 获取交易对行情数据
     */
    MarketData getTicker(String symbol);
    
    /**
     * 获取订单簿数据
     */
    OrderBook getOrderBook(String symbol, int depth);
    
    /**
     * 获取支持的交易对列表
     */
    List<String> getSymbols();
    
    /**
     * 下单
     */
    TradeOrder placeOrder(String symbol, String side, String type,
                         BigDecimal price, BigDecimal quantity,
                         String clientOrderId);
    
    /**
     * 查询订单状态
     */
    TradeOrder getOrder(String symbol, String orderId);
    
    /**
     * 查询订单（通过clientOrderId）
     */
    TradeOrder getOrderByClientOrderId(String symbol, String clientOrderId);
    
    /**
     * 取消订单
     */
    boolean cancelOrder(String symbol, String orderId);
    
    /**
     * 批量获取行情数据
     */
    Map<String, MarketData> getTickers(List<String> symbols);
    
    /**
     * 获取服务器时间
     */
    Long getServerTime();
    
    /**
     * 获取交易费率
     */
    BigDecimal getTradingFee(String symbol);
    
    /**
     * 获取提现费率
     */
    BigDecimal getWithdrawalFee(String currency);
}