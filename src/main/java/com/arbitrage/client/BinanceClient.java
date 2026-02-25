package com.arbitrage.client;

import com.arbitrage.config.ExchangeConfig;
import com.arbitrage.model.MarketData;
import com.arbitrage.model.OrderBook;
import com.arbitrage.model.TradeOrder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class BinanceClient implements ExchangeClient {
    
    private static final String EXCHANGE_NAME = "binance";
    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    
    private final ExchangeConfig.BinanceConfig config;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final Map<String, MarketData> marketDataCache = new ConcurrentHashMap<>();

    
    @Autowired
    public BinanceClient(ExchangeConfig exchangeConfig, OkHttpClient httpClient) {
        this.config = exchangeConfig.getBinance();
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
    }
    
    @Override
    public String getExchangeName() {
        return EXCHANGE_NAME;
    }
    
    @Override
    public boolean initialize() {
        log.info("初始化Binance客户端: testnet={}", config.isTestnet());
        return testConnection();
    }
    
    @Override
    public boolean testConnection() {
        try {
            String url = getBaseUrl() + "/api/v3/ping";
            Request request = new Request.Builder().url(url).get().build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                return response.isSuccessful();
            }
        } catch (IOException e) {
            log.error("测试Binance连接失败", e);
            return false;
        }
    }
    
    @Override
    public MarketData getTicker(String symbol) {
        String cacheKey = EXCHANGE_NAME + ":" + symbol.toUpperCase();
        
        // 从缓存获取
        MarketData cachedData = marketDataCache.get(cacheKey);
        if (cachedData != null && !isCacheExpired(cachedData)) {
            return cachedData;
        }
        
        // 带重试的API调用
        return executeWithRetry(() -> {
            String url = getBaseUrl() + "/api/v3/ticker/24hr?symbol=" + symbol.toUpperCase();
            Request request = new Request.Builder().url(url).get().build();
            
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "";
                    log.error("获取行情数据失败: {} - {}", response.code(), errorBody);
                    throw new IOException("HTTP " + response.code() + ": " + errorBody);
                }
                
                String responseBody = response.body().string();
                JsonNode data = objectMapper.readTree(responseBody);
                
                MarketData marketData = new MarketData();
                marketData.setExchange(EXCHANGE_NAME);
                marketData.setSymbol(symbol);
                marketData.setLastPrice(new BigDecimal(data.get("lastPrice").asText()));
                marketData.setBidPrice(new BigDecimal(data.get("bidPrice").asText()));
                marketData.setAskPrice(new BigDecimal(data.get("askPrice").asText()));
                marketData.setHigh(new BigDecimal(data.get("highPrice").asText()));
                marketData.setLow(new BigDecimal(data.get("lowPrice").asText()));
                marketData.setVolume(new BigDecimal(data.get("volume").asText()));
                marketData.setTimestamp(LocalDateTime.now());
                marketData.setSpread(marketData.calculateSpreadPercentage());
                
                // 更新缓存
                marketDataCache.put(cacheKey, marketData);
                return marketData;
                
            } catch (IOException e) {
                log.warn("获取Binance行情数据失败: {}", e.getMessage());
                throw e;
            }
        }, 3, 1000);
    }
    
    /**
     * 执行带重试的操作
     */
    private <T> T executeWithRetry(Callable<T> operation, int maxRetries, long baseDelayMs) {
        int retryCount = 0;
        long delayMs = baseDelayMs;
        
        while (true) {
            try {
                return operation.call();
            } catch (Exception e) {
                retryCount++;
                if (retryCount >= maxRetries) {
                    log.error("操作重试次数用尽: {}次", maxRetries, e);
                    throw new RuntimeException("操作失败，重试次数用尽", e);
                }
                
                log.warn("操作失败，正在重试 (第{}次，延迟{}ms): {}", 
                    retryCount, delayMs, e.getMessage());
                
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("操作被中断", ie);
                }
                
                // 指数退避
                delayMs = Math.min(delayMs * 2, 10000); // 最大10秒
            }
        }
    }
    
    /**
     * 检查缓存是否过期（超过1秒）
     */
    private boolean isCacheExpired(MarketData marketData) {
        if (marketData == null || marketData.getTimestamp() == null) {
            return true;
        }
        
        long cacheAge = java.time.Duration.between(marketData.getTimestamp(), LocalDateTime.now())
            .toMillis();
        return cacheAge > 1000;
    }
    
    @Override
    public OrderBook getOrderBook(String symbol, int depth) {
        int validDepth = Math.min(Math.max(depth, 5), 5000);
        String url = getBaseUrl() + "/api/v3/depth?symbol=" + symbol.toUpperCase() + "&limit=" + validDepth;
        Request request = new Request.Builder().url(url).get().build();
        
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("获取订单簿失败: {}", response.body().string());
                return null;
            }
            
            String responseBody = response.body().string();
            JsonNode data = objectMapper.readTree(responseBody);
            
            OrderBook orderBook = new OrderBook(EXCHANGE_NAME, symbol);
            orderBook.setLastUpdateId(data.get("lastUpdateId").asLong());
            
            List<OrderBook.DepthLevel> bids = new ArrayList<>();
            for (JsonNode bid : data.get("bids")) {
                BigDecimal price = new BigDecimal(bid.get(0).asText());
                BigDecimal quantity = new BigDecimal(bid.get(1).asText());
                bids.add(new OrderBook.DepthLevel(price, quantity));
            }
            orderBook.setBids(bids);
            
            List<OrderBook.DepthLevel> asks = new ArrayList<>();
            for (JsonNode ask : data.get("asks")) {
                BigDecimal price = new BigDecimal(ask.get(0).asText());
                BigDecimal quantity = new BigDecimal(ask.get(1).asText());
                asks.add(new OrderBook.DepthLevel(price, quantity));
            }
            orderBook.setAsks(asks);
            
            orderBook.calculateTotalVolumes();
            return orderBook;
            
        } catch (IOException e) {
            log.error("获取Binance订单簿失败", e);
            return null;
        }
    }
    
    @Override
    public TradeOrder placeOrder(String symbol, String side, String type,
                                BigDecimal price, BigDecimal quantity,
                                String clientOrderId) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("symbol", symbol.toUpperCase());
        params.put("side", side.toUpperCase());
        params.put("type", type.toUpperCase());
        params.put("quantity", quantity.toPlainString());
        
        if (price != null) {
            params.put("price", price.toPlainString());
        }
        
        if (clientOrderId != null && !clientOrderId.trim().isEmpty()) {
            params.put("newClientOrderId", clientOrderId);
        }
        
        params.put("timestamp", String.valueOf(System.currentTimeMillis()));
        
        String queryString = buildQueryString(params);
        String signature = createSignature(queryString);
        queryString += "&signature=" + signature;
        
        String url = getBaseUrl() + "/api/v3/order?" + queryString;
        
        RequestBody requestBody = RequestBody.create("", JSON);
        Request request = new Request.Builder()
                .url(url)
                .header("X-MBX-APIKEY", config.getApiKey())
                .post(requestBody)
                .build();
        
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = response.body().string();
            
            if (!response.isSuccessful()) {
                log.error("下单失败: {}", responseBody);
                throw new RuntimeException("下单失败: " + responseBody);
            }
            
            JsonNode orderData = objectMapper.readTree(responseBody);
            return parseOrderFromJson(orderData);
            
        } catch (IOException e) {
            log.error("调用Binance下单API失败", e);
            throw new RuntimeException("调用Binance下单API失败", e);
        }
    }
    
    private TradeOrder parseOrderFromJson(JsonNode orderData) {
        TradeOrder tradeOrder = new TradeOrder();
        tradeOrder.setOrderId(orderData.get("orderId").asText());
        tradeOrder.setClientOrderId(orderData.get("clientOrderId").asText());
        tradeOrder.setSymbol(orderData.get("symbol").asText());
        tradeOrder.setExchange(EXCHANGE_NAME);
        tradeOrder.setSide(orderData.get("side").asText());
        tradeOrder.setType(orderData.get("type").asText());
        tradeOrder.setPrice(new BigDecimal(orderData.get("price").asText()));
        tradeOrder.setQuantity(new BigDecimal(orderData.get("origQty").asText()));
        
        if (orderData.has("executedQty")) {
            tradeOrder.setExecutedQty(new BigDecimal(orderData.get("executedQty").asText()));
        }
        
        tradeOrder.setUpdateTime(LocalDateTime.now());
        return tradeOrder;
    }
    
    private String getBaseUrl() {
        return config.isTestnet() ? config.getTestnetUrl() : config.getBaseUrl();
    }
    
    private String buildQueryString(Map<String, String> params) {
        StringBuilder queryBuilder = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (queryBuilder.length() > 0) {
                queryBuilder.append("&");
            }
            queryBuilder.append(entry.getKey())
                       .append("=")
                       .append(entry.getValue());
        }
        return queryBuilder.toString();
    }
    
    private String createSignature(String queryString) {
        try {
            Mac sha256HMAC = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKey = new SecretKeySpec(
                config.getApiSecret().getBytes(StandardCharsets.UTF_8), 
                HMAC_SHA256
            );
            sha256HMAC.init(secretKey);
            byte[] hash = sha256HMAC.doFinal(queryString.getBytes(StandardCharsets.UTF_8));
            
            StringBuilder result = new StringBuilder();
            for (byte b : hash) {
                result.append(String.format("%02x", b));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("创建签名失败", e);
        }
    }
    
    // 其他方法实现...
    @Override
    public Map<String, Object> getAccountInfo() {
        // 实现账户信息获取
        return new HashMap<>();
    }
    
    @Override
    public BigDecimal getBalance(String currency) {
        // 实现余额查询
        return BigDecimal.ZERO;
    }
    
    @Override
    public List<String> getSymbols() {
        // 实现交易对列表获取
        return new ArrayList<>();
    }
    
    @Override
    public TradeOrder getOrder(String symbol, String orderId) {
        // 实现订单查询
        return null;
    }
    
    @Override
    public TradeOrder getOrderByClientOrderId(String symbol, String clientOrderId) {
        // 实现通过客户端订单ID查询
        return null;
    }
    
    @Override
    public boolean cancelOrder(String symbol, String orderId) {
        // 实现订单取消
        return false;
    }
    
    @Override
    public Map<String, MarketData> getTickers(List<String> symbols) {
        // 实现批量获取行情
        return new HashMap<>();
    }
    
    @Override
    public Long getServerTime() {
        // 实现服务器时间获取
        return System.currentTimeMillis();
    }
    
    @Override
    public BigDecimal getTradingFee(String symbol) {
        // 实现交易费率获取
        return new BigDecimal("0.001");
    }
    
    @Override
    public BigDecimal getWithdrawalFee(String currency) {
        // 实现提现费率获取
        return BigDecimal.ZERO;
    }
    
    private void ensureInitialized() {
        if (!testConnection()) {
            throw new IllegalStateException("Binance客户端未初始化或连接失败");
        }
    }
}