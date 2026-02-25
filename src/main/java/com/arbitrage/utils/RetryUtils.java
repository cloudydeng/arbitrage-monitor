package com.arbitrage.utils;

import com.arbitrage.config.RetryConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.Callable;
import java.util.function.Predicate;

/**
 * 重试工具类
 */
@Component
@Slf4j
public class RetryUtils {
    
    private final RetryConfig retryConfig;
    
    public RetryUtils(RetryConfig retryConfig) {
        this.retryConfig = retryConfig;
    }
    
    /**
     * 执行带重试的操作
     * @param operation 要执行的操作
     * @param operationName 操作名称（用于日志）
     * @param <T> 返回值类型
     * @return 操作结果
     */
    public <T> T executeWithRetry(Callable<T> operation, String operationName) {
        return executeWithRetry(operation, operationName, null);
    }
    
    /**
     * 执行带重试的操作，带有成功条件判断
     * @param operation 要执行的操作
     * @param operationName 操作名称（用于日志）
     * @param successCondition 成功条件（null表示不检查）
     * @param <T> 返回值类型
     * @return 操作结果
     */
    public <T> T executeWithRetry(Callable<T> operation, String operationName, 
                                  Predicate<T> successCondition) {
        int attempt = 0;
        Exception lastException = null;
        
        while (attempt <= retryConfig.getMaxAttempts()) {
            try {
                T result = operation.call();
                
                // 如果设置了成功条件，检查结果
                if (successCondition != null && !successCondition.test(result)) {
                    log.warn("操作 {} 返回了不符合条件的结果，尝试重试 (第{}次)", 
                            operationName, attempt + 1);
                    attempt++;
                    continue;
                }
                
                return result;
                
            } catch (Exception e) {
                lastException = e;
                attempt++;
                
                if (attempt > retryConfig.getMaxAttempts()) {
                    log.error("操作 {} 重试次数用尽: {}次", 
                            operationName, retryConfig.getMaxAttempts(), e);
                    break;
                }
                
                long delay = retryConfig.calculateDelay(attempt);
                log.warn("操作 {} 失败，正在重试 (第{}次，延迟{}ms): {}", 
                        operationName, attempt, delay, e.getMessage());
                
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("操作被中断", ie);
                }
            }
        }
        
        throw new RuntimeException("操作 " + operationName + " 失败，重试次数用尽", lastException);
    }
    
    /**
     * 执行不带返回值的带重试操作
     * @param operation 要执行的操作
     * @param operationName 操作名称（用于日志）
     */
    public void executeWithRetry(Runnable operation, String operationName) {
        executeWithRetry(() -> {
            operation.run();
            return null;
        }, operationName);
    }
    
    /**
     * 执行带条件的带重试操作
     * @param operation 要执行的操作
     * @param operationName 操作名称（用于日志）
     * @param shouldRetry 是否应该重试的判定函数
     * @param <T> 返回值类型
     * @return 操作结果
     */
    public <T> T executeWithConditionalRetry(Callable<T> operation, String operationName,
                                             Predicate<Exception> shouldRetry) {
        int attempt = 0;
        Exception lastException = null;
        
        while (attempt <= retryConfig.getMaxAttempts()) {
            try {
                return operation.call();
            } catch (Exception e) {
                lastException = e;
                attempt++;
                
                if (attempt > retryConfig.getMaxAttempts() || !shouldRetry.test(e)) {
                    log.error("操作 {} 失败，不再重试: {}", operationName, e.getMessage());
                    break;
                }
                
                long delay = retryConfig.calculateDelay(attempt);
                log.warn("操作 {} 失败，正在重试 (第{}次，延迟{}ms): {}", 
                        operationName, attempt, delay, e.getMessage());
                
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("操作被中断", ie);
                }
            }
        }
        
        throw new RuntimeException("操作 " + operationName + " 失败", lastException);
    }
}