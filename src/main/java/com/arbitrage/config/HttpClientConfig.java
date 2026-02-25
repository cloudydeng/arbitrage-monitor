package com.arbitrage.config;

import lombok.extern.slf4j.Slf4j;
import okhttp3.ConnectionPool;
import okhttp3.Dispatcher;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@Slf4j
public class HttpClientConfig {
    
    @Bean
    public HttpLoggingInterceptor httpLoggingInterceptor() {
        HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor(new HttpLoggingInterceptor.Logger() {
            @Override
            public void log(String message) {
                // 隐藏敏感信息
                message = maskSensitiveInfo(message);
                log.debug(message);
            }
        });
        interceptor.setLevel(HttpLoggingInterceptor.Level.BASIC);
        return interceptor;
    }
    
    @Bean
    public OkHttpClient okHttpClient(HttpLoggingInterceptor httpLoggingInterceptor) {
        // 配置Dispatcher
        Dispatcher dispatcher = new Dispatcher();
        dispatcher.setMaxRequests(100);
        dispatcher.setMaxRequestsPerHost(20);
        
        // 配置连接池
        ConnectionPool connectionPool = new ConnectionPool(20, 5, TimeUnit.MINUTES);
        
        return new OkHttpClient.Builder()
            .addInterceptor(httpLoggingInterceptor)
            .dispatcher(dispatcher)
            .connectionPool(connectionPool)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build();
    }
    
    private String maskSensitiveInfo(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }
        
        // 隐藏API密钥
        message = message.replaceAll("api[-_]?key\"?\\s*[:=]\\s*\"?[^\",}]+", "api-key\":\"***");
        message = message.replaceAll("api[-_]?secret\"?\\s*[:=]\\s*\"?[^\",}]+", "api-secret\":\"***");
        message = message.replaceAll("access[-_]?key\"?\\s*[:=]\\s*\"?[^\",}]+", "access-key\":\"***");
        message = message.replaceAll("secret[-_]?key\"?\\s*[:=]\\s*\"?[^\",}]+", "secret-key\":\"***");
        
        // 隐藏其他敏感信息
        message = message.replaceAll("password\"?\\s*[:=]\\s*\"?[^\",}]+", "password\":\"***");
        message = message.replaceAll("token\"?\\s*[:=]\\s*\"?[^\",}]+", "token\":\"***");
        
        return message;
    }
}