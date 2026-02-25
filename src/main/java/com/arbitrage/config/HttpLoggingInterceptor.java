package com.arbitrage.config;

import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import okio.Buffer;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class HttpLoggingInterceptor implements Interceptor {
    
    private static final Charset UTF8 = StandardCharsets.UTF_8;
    
    @NotNull
    @Override
    public Response intercept(@NotNull Chain chain) throws IOException {
        Request request = chain.request();
        
        long startTime = System.nanoTime();
        log.debug("发送请求: {} {}",
                request.method(),
                request.url());
        
        // 记录请求头（不包括敏感信息）
        if (log.isDebugEnabled()) {
            for (String name : request.headers().names()) {
                if (!name.toLowerCase().contains("key") && !name.toLowerCase().contains("secret")) {
                    log.debug("请求头 {}: {}", name, request.header(name));
                }
            }
        }
        
        // 记录请求体（如果是非敏感请求）
        if (request.body() != null && log.isDebugEnabled()) {
            Buffer buffer = new Buffer();
            request.body().writeTo(buffer);
            String requestBody = buffer.readString(UTF8);
            
            // 隐藏敏感信息
            requestBody = maskSensitiveInfo(requestBody);
            log.debug("请求体: {}", requestBody);
        }
        
        Response response;
        try {
            response = chain.proceed(request);
        } catch (Exception e) {
            log.error("请求失败: {} {} - {}", request.method(), request.url(), e.getMessage());
            throw e;
        }
        
        long endTime = System.nanoTime();
        long duration = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);
        
        log.debug("收到响应: {} {} - {} ({}ms)",
                request.method(),
                request.url(),
                response.code(),
                duration);
        
        if (log.isDebugEnabled() && response.body() != null) {
            ResponseBody responseBody = response.body();
            String responseBodyString = responseBody.string();
            
            // 重新创建响应体，因为只能读取一次
            response = response.newBuilder()
                    .body(ResponseBody.create(responseBody.contentType(), responseBodyString))
                    .build();
            
            // 隐藏敏感信息
            responseBodyString = maskSensitiveInfo(responseBodyString);
            log.debug("响应体: {}", responseBodyString);
        }
        
        return response;
    }
    
    /**
     * 隐藏敏感信息
     */
    private String maskSensitiveInfo(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        
        // 隐藏API密钥
        content = content.replaceAll("api[-_]?key\"?\\s*[:=]\\s*\"?[^\",}]+", "api-key\":\"***");
        content = content.replaceAll("api[-_]?secret\"?\\s*[:=]\\s*\"?[^\",}]+", "api-secret\":\"***");
        content = content.replaceAll("access[-_]?key\"?\\s*[:=]\\s*\"?[^\",}]+", "access-key\":\"***");
        content = content.replaceAll("secret[-_]?key\"?\\s*[:=]\\s*\"?[^\",}]+", "secret-key\":\"***");
        
        // 隐藏其他可能敏感的信息
        content = content.replaceAll("password\"?\\s*[:=]\\s*\"?[^\",}]+", "password\":\"***");
        content = content.replaceAll("token\"?\\s*[:=]\\s*\"?[^\",}]+", "token\":\"***");
        
        return content;
    }
    
    /**
     * 获取日志级别
     */
    public Level getLevel() {
        return log.isDebugEnabled() ? Level.BODY : Level.NONE;
    }
}