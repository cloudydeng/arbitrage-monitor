package com.arbitrage.controller;

import com.arbitrage.client.ExchangeClient;
import com.arbitrage.model.TradeOrder;
import com.arbitrage.service.ExchangeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/trade")
@Tag(name = "交易管理", description = "交易订单管理API")
@Slf4j
public class TradeController {
    
    private final ExchangeService exchangeService;
    
    @Autowired
    public TradeController(ExchangeService exchangeService) {
        this.exchangeService = exchangeService;
    }
    
    @PostMapping("/order")
    @Operation(summary = "下单", description = "在指定交易所下单")
    public ResponseEntity<Map<String, Object>> placeOrder(
            @Parameter(description = "交易所名称", required = true)
            @RequestParam String exchange,
            
            @Parameter(description = "交易对符号", required = true)
            @RequestParam String symbol,
            
            @Parameter(description = "买卖方向: BUY/SELL", required = true)
            @RequestParam String side,
            
            @Parameter(description = "订单类型: LIMIT/MARKET", required = true)
            @RequestParam String type,
            
            @Parameter(description = "价格（限价单必填）")
            @RequestParam(required = false) BigDecimal price,
            
            @Parameter(description = "数量", required = true)
            @RequestParam BigDecimal quantity,
            
            @Parameter(description = "客户端订单ID（可选）")
            @RequestParam(required = false) String clientOrderId) {
        
        try {
            ExchangeClient client = exchangeService.getExchangeClient(exchange);
            if (client == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("不支持的交易所: " + exchange));
            }
            
            // 验证参数
            if (!"BUY".equalsIgnoreCase(side) && !"SELL".equalsIgnoreCase(side)) {
                return ResponseEntity.badRequest().body(createErrorResponse("买卖方向必须为 BUY 或 SELL"));
            }
            
            if (!"LIMIT".equalsIgnoreCase(type) && !"MARKET".equalsIgnoreCase(type)) {
                return ResponseEntity.badRequest().body(createErrorResponse("订单类型必须为 LIMIT 或 MARKET"));
            }
            
            if ("LIMIT".equalsIgnoreCase(type) && price == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("限价单必须指定价格"));
            }
            
            if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
                return ResponseEntity.badRequest().body(createErrorResponse("数量必须大于0"));
            }
            
            // 执行下单
            TradeOrder order = client.placeOrder(
                symbol.toUpperCase(),
                side.toUpperCase(),
                type.toUpperCase(),
                price,
                quantity,
                clientOrderId
            );
            
            log.info("下单成功: 交易所={}, 交易对={}, 方向={}, 订单ID={}", 
                exchange, symbol, side, order.getOrderId());
            
            Map<String, Object> response = createSuccessResponse("下单成功");
            response.put("data", order);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("下单失败: 交易所={}, 交易对={}, 方向={}", exchange, symbol, side, e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "下单失败: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/order/{exchange}/{symbol}/{orderId}")
    @Operation(summary = "查询订单", description = "查询指定订单的状态")
    public ResponseEntity<Map<String, Object>> getOrder(
            @Parameter(description = "交易所名称", required = true)
            @PathVariable String exchange,
            
            @Parameter(description = "交易对符号", required = true)
            @PathVariable String symbol,
            
            @Parameter(description = "订单ID", required = true)
            @PathVariable String orderId) {
        
        try {
            ExchangeClient client = exchangeService.getExchangeClient(exchange);
            if (client == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("不支持的交易所: " + exchange));
            }
            
            TradeOrder order = client.getOrder(symbol.toUpperCase(), orderId);
            if (order == null) {
                return ResponseEntity.ok(createSuccessResponse("订单不存在"));
            }
            
            Map<String, Object> response = createSuccessResponse("查询成功");
            response.put("data", order);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("查询订单失败: 交易所={}, 交易对={}, 订单ID={}", exchange, symbol, orderId, e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "查询订单失败: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @DeleteMapping("/order/{exchange}/{symbol}/{orderId}")
    @Operation(summary = "取消订单", description = "取消指定订单")
    public ResponseEntity<Map<String, Object>> cancelOrder(
            @Parameter(description = "交易所名称", required = true)
            @PathVariable String exchange,
            
            @Parameter(description = "交易对符号", required = true)
            @PathVariable String symbol,
            
            @Parameter(description = "订单ID", required = true)
            @PathVariable String orderId) {
        
        try {
            ExchangeClient client = exchangeService.getExchangeClient(exchange);
            if (client == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("不支持的交易所: " + exchange));
            }
            
            boolean success = client.cancelOrder(symbol.toUpperCase(), orderId);
            
            Map<String, Object> response;
            if (success) {
                response = createSuccessResponse("订单取消成功");
                log.info("订单取消成功: 交易所={}, 交易对={}, 订单ID={}", exchange, symbol, orderId);
            } else {
                response = createErrorResponse("订单取消失败");
                log.warn("订单取消失败: 交易所={}, 交易对={}, 订单ID={}", exchange, symbol, orderId);
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("取消订单失败: 交易所={}, 交易对={}, 订单ID={}", exchange, symbol, orderId, e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "取消订单失败: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/balance/{exchange}/{currency}")
    @Operation(summary = "查询余额", description = "查询指定交易所的币种余额")
    public ResponseEntity<Map<String, Object>> getBalance(
            @Parameter(description = "交易所名称", required = true)
            @PathVariable String exchange,
            
            @Parameter(description = "币种", required = true)
            @PathVariable String currency) {
        
        try {
            BigDecimal balance = exchangeService.getBalance(exchange, currency.toUpperCase());
            
            Map<String, Object> response = createSuccessResponse("查询成功");
            response.put("exchange", exchange);
            response.put("currency", currency.toUpperCase());
            response.put("balance", balance);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("查询余额失败: 交易所={}, 币种={}", exchange, currency, e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "查询余额失败: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/balances")
    @Operation(summary = "查询所有余额", description = "查询所有交易所的主要币种余额")
    public ResponseEntity<Map<String, Object>> getAllBalances() {
        try {
            Map<String, Map<String, BigDecimal>> balances = exchangeService.getAllBalances();
            
            Map<String, Object> response = createSuccessResponse("查询成功");
            response.put("data", balances);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("查询所有余额失败", e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "查询所有余额失败: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/test/{exchange}")
    @Operation(summary = "测试交易所连接", description = "测试指定交易所的连接状态")
    public ResponseEntity<Map<String, Object>> testExchangeConnection(
            @Parameter(description = "交易所名称", required = true)
            @PathVariable String exchange) {
        
        try {
            ExchangeClient client = exchangeService.getExchangeClient(exchange);
            if (client == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("不支持的交易所: " + exchange));
            }
            
            boolean connected = client.testConnection();
            
            Map<String, Object> response = createSuccessResponse("连接测试完成");
            response.put("exchange", exchange);
            response.put("connected", connected);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("测试交易所连接失败: {}", exchange, e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "测试连接失败: " + e.getMessage());
            response.put("exchange", exchange);
            response.put("connected", false);
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    private Map<String, Object> createSuccessResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
    
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
}