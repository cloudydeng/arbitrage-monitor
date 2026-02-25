package com.arbitrage.controller;

import com.arbitrage.model.ArbitrageOpportunity;
import com.arbitrage.service.ArbitrageDetectorService;
import com.arbitrage.service.ExchangeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/arbitrage")
@Tag(name = "套利监控", description = "套利机会检测和管理API")
@Slf4j
public class ArbitrageController {
    
    private final ArbitrageDetectorService arbitrageService;
    private final ExchangeService exchangeService;
    
    @Autowired
    public ArbitrageController(ArbitrageDetectorService arbitrageService,
                              ExchangeService exchangeService) {
        this.arbitrageService = arbitrageService;
        this.exchangeService = exchangeService;
    }
    
    @GetMapping("/opportunities")
    @Operation(summary = "获取所有套利机会", description = "返回当前检测到的所有套利机会")
    public ResponseEntity<Map<String, Object>> getAllOpportunities() {
        List<ArbitrageOpportunity> opportunities = arbitrageService.getAllOpportunities();
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", opportunities);
        response.put("count", opportunities.size());
        response.put("timestamp", System.currentTimeMillis());
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/opportunities/{symbol}")
    @Operation(summary = "获取指定交易对的套利机会", description = "返回指定交易对的套利机会")
    public ResponseEntity<Map<String, Object>> getOpportunitiesBySymbol(
            @Parameter(description = "交易对符号，如 BTCUSDT", required = true)
            @PathVariable String symbol) {
        
        List<ArbitrageOpportunity> opportunities = arbitrageService.getOpportunitiesBySymbol(symbol.toUpperCase());
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("symbol", symbol.toUpperCase());
        response.put("data", opportunities);
        response.put("count", opportunities.size());
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/detect")
    @Operation(summary = "手动触发套利检测", description = "立即执行一次套利机会检测")
    public ResponseEntity<Map<String, Object>> detectOpportunities() {
        log.info("手动触发套利检测");
        
        try {
            arbitrageService.detectArbitrageOpportunities();
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "套利检测已执行");
            response.put("opportunityCount", arbitrageService.getOpportunityCount());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("手动触发套利检测失败", e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "套利检测执行失败: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @GetMapping("/stats")
    @Operation(summary = "获取监控统计", description = "返回套利监控系统的统计信息")
    public ResponseEntity<Map<String, Object>> getMonitoringStats() {
        Map<String, Object> stats = new HashMap<>();
        
        // 套利机会统计
        stats.put("opportunityCount", arbitrageService.getOpportunityCount());
        
        // 交易所状态
        Map<String, Object> exchangeStats = exchangeService.getExchangeStats();
        stats.put("exchangeStats", exchangeStats);
        
        // 系统状态
        stats.put("timestamp", System.currentTimeMillis());
        stats.put("status", "RUNNING");
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", stats);
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/health")
    @Operation(summary = "健康检查", description = "检查套利监控系统的健康状况")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        
        // 检查交易所连接
        Map<String, Boolean> connections = exchangeService.testAllConnections();
        long connectedCount = connections.values().stream().filter(Boolean::booleanValue).count();
        
        health.put("status", connectedCount > 0 ? "HEALTHY" : "UNHEALTHY");
        health.put("connectedExchanges", connectedCount);
        health.put("totalExchanges", connections.size());
        health.put("opportunityCount", arbitrageService.getOpportunityCount());
        health.put("timestamp", System.currentTimeMillis());
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", health);
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/exchanges")
    @Operation(summary = "获取交易所列表", description = "返回已配置的交易所列表")
    public ResponseEntity<Map<String, Object>> getExchanges() {
        List<String> exchanges = exchangeService.getEnabledExchanges();
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", exchanges);
        response.put("count", exchanges.size());
        
        return ResponseEntity.ok(response);
    }
}