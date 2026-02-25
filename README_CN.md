# 套利监控系统 - Arbitrage Monitor

这是一个基于 Spring Boot 的多交易所加密货币套利监控系统，支持实时检测套利机会。

## 快速开始

### 环境要求

- Java 21+
- Maven 3.6+
- MySQL 8.0+ (可选，开发环境可用H2)
- Redis 7.0+ (可选)

### 1. 克隆和构建项目

```bash
# 克隆项目
git clone <your-repo-url>
cd arbitrage-monitor

# 构建项目
chmod +x start.sh
./start.sh build
```

### 2. 配置环境变量

创建环境变量配置文件：

```bash
# 复制示例配置文件
cp .env.example .env

# 编辑配置文件
vim .env
```

配置文件内容示例：
```env
# Binance API配置（使用测试网络）
BINANCE_TESTNET_API_KEY=your_testnet_api_key
BINANCE_TESTNET_API_SECRET=your_testnet_api_secret

# MySQL配置（可选）
MYSQL_HOST=localhost
MYSQL_PORT=3306
MYSQL_DATABASE=arbitrage_monitor
MYSQL_USER=root
MYSQL_PASSWORD=root

# Redis配置（可选）
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=
```

### 3. 启动应用

#### 方式1：直接运行（推荐开发环境）
```bash
# 启动应用
./start.sh start

# 或者带参数启动
./start.sh start --profile dev --debug

# 查看日志
./start.sh logs
```

#### 方式2：Docker运行
```bash
# 使用Docker Compose启动（需要安装Docker和Docker Compose）
./start.sh docker-start

# 重新构建并启动
./start.sh docker-start --rebuild

# 查看Docker日志
./start.sh docker-logs
```

### 4. 访问应用

应用启动后，可以通过以下地址访问：

- 应用主页: http://localhost:8080
- API文档: http://localhost:8080/swagger-ui.html
- 健康检查: http://localhost:8080/actuator/health
- 监控指标: http://localhost:8080/actuator/prometheus

### 5. 测试API

#### 获取套利机会
```bash
curl -X GET "http://localhost:8080/api/v1/arbitrage/opportunities"
```

#### 手动触发套利检测
```bash
curl -X POST "http://localhost:8080/api/v1/arbitrage/detect"
```

#### 获取监控统计
```bash
curl -X GET "http://localhost:8080/api/v1/arbitrage/stats"
```

#### 测试交易所连接
```bash
curl -X GET "http://localhost:8080/api/v1/trade/test/binance"
```

#### 查询余额
```bash
curl -X GET "http://localhost:8080/api/v1/trade/balance/binance/USDT"
```

## 项目结构

```
arbitrage-monitor/
├── src/main/java/com/arbitrage/
│   ├── ArbitrageMonitorApplication.java     # 应用启动类
│   ├── config/                             # 配置类
│   │   ├── ExchangeConfig.java             # 交易所配置
│   │   ├── ArbitrageConfig.java            # 套利配置
│   │   ├── RiskConfig.java                 # 风控配置
│   │   ├── WebConfig.java                  # Web配置
│   │   ├── ClientConfig.java               # 客户端配置
│   │   └── HttpLoggingInterceptor.java    # HTTP日志拦截器
│   ├── client/                             # 交易所客户端
│   │   ├── ExchangeClient.java             # 交易所客户端接口
│   │   └── BinanceClient.java              # Binance客户端实现
│   ├── model/                             # 数据模型
│   │   ├── MarketData.java                # 市场数据模型
│   │   ├── ArbitrageOpportunity.java      # 套利机会模型
│   │   ├── OrderBook.java                 # 订单簿模型
│   │   └── TradeOrder.java                # 交易订单模型
│   ├── service/                           # 服务层
│   │   ├── ArbitrageDetectorService.java  # 套利检测服务
│   │   └── ExchangeService.java           # 交易所服务
│   ├── controller/                       # 控制器层
│   │   ├── ArbitrageController.java       # 套利API控制器
│   │   └── TradeController.java           # 交易API控制器
│   ├── scheduler/                        # 定时任务
│   │   └── CleanupScheduler.java         # 清理调度器
│   └── utils/                            # 工具类
├── src/main/resources/
│   ├── application.yml                   # 主配置文件
│   ├── application-dev.yml              # 开发环境配置
│   └── application-prod.yml             # 生产环境配置
├── pom.xml                              # Maven配置
├── start.sh                            # 启动脚本
├── docker-compose.yml                  # Docker Compose配置
├── Dockerfile                          # Docker构建文件
└── README.md                           # 项目说明文档
```

## 核心功能

### 1. 多交易所支持
- ✅ Binance（主网/测试网）
- 🔄 OKX（开发中）
- 🔄 Huobi（开发中）
- 🔄 Gate.io（开发中）
- 🔄 Bybit（开发中）

### 2. 套利检测策略
- ✅ 简单套利（买低卖高）
- 🔄 三角套利（开发中）
- 🔄 统计套利（开发中）
- 🔄 跨期套利（开发中）

### 3. 实时监控
- ✅ 实时行情数据采集
- ✅ 订单簿深度监控
- ✅ 套利机会自动检测
- ✅ 机会过期自动清理

### 4. API接口
- ✅ 套利机会查询
- ✅ 手动触发检测
- ✅ 交易所连接测试
- ✅ 账户余额查询
- ✅ 下单/撤单接口

### 5. 风控系统
- ✅ 利润阈值控制
- 🔄 交易频率限制
- 🔄 最大持仓限制
- 🔄 价格偏离保护

## 配置说明

### 交易所配置
在 `application.yml` 或环境变量中配置：

```yaml
exchange:
  binance:
    enabled: true
    api-key: ${BINANCE_API_KEY}
    api-secret: ${BINANCE_API_SECRET}
    testnet: false  # 设为true使用测试网络
```

### 套利策略配置
```yaml
arbitrage:
  strategies:
    simple-arbitrage:
      enabled: true
      min-profit-rate: 0.0015  # 最小利润率0.15%
      max-spread: 0.0020      # 最大价差0.20%
      check-interval: 1000    # 检查间隔1秒
      max-opportunities: 10   # 最大保留机会数
```

### 监控配置
```yaml
arbitrage:
  monitor:
    symbols: ["BTCUSDT", "ETHUSDT", "BNBUSDT"]
    exchanges: ["binance"]
    depth-level: 5           # 订单簿深度
    update-interval: 1000    # 数据更新间隔1秒
```

## 开发指南

### 添加新的交易所
1. 在 `com.arbitrage.client` 包下实现 `ExchangeClient` 接口
2. 在 `ExchangeConfig` 中添加配置项
3. 在 `ClientConfig` 中注册新的客户端
4. 在配置文件中启用交易所

### 添加新的套利策略
1. 创建新的策略类实现 `ArbitrageStrategy` 接口
2. 在 `ArbitrageDetectorService` 中集成新策略
3. 在配置文件中配置策略参数
4. 更新API接口以支持新策略

### 性能优化
- 使用缓存减少API调用频率
- 异步处理检测任务
- 批量获取市场数据
- 使用连接池管理HTTP连接

## 部署指南

### 生产环境配置
创建 `application-prod.yml`：

```yaml
server:
  port: 8080
  
spring:
  datasource:
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:arbitrage_monitor}
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:root}
    
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}
    password: ${REDIS_PASSWORD:}
    
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    
logging:
  level:
    com.arbitrage: INFO
    org.springframework: WARN
  file:
    name: /var/log/arbitrage-monitor/app.log
```

### Docker部署
```bash
# 构建镜像
docker build -t arbitrage-monitor:latest .

# 运行容器
docker run -d \
  --name arbitrage-monitor \
  -p 8080:8080 \
  -e BINANCE_API_KEY=your_api_key \
  -e BINANCE_API_SECRET=your_api_secret \
  -v /path/to/config:/config \
  arbitrage-monitor:latest
```

### Kubernetes部署
```bash
# 创建命名空间
kubectl create namespace arbitrage

# 部署应用
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/secret.yaml
```

## 监控和告警

### Prometheus监控
应用已集成 Prometheus 监控，指标包括：
- HTTP请求统计
- JVM内存使用情况
- 线程池状态
- 套利机会数量
- API调用频率

访问：http://localhost:8080/actuator/prometheus

### 健康检查
```bash
# 健康检查端点
curl http://localhost:8080/actuator/health

# 详细信息
curl http://localhost:8080/actuator/health/details
```

### 日志监控
日志文件位置：
- 开发环境: `logs/arbitrage-monitor-dev.log`
- 生产环境: `/var/log/arbitrage-monitor/app.log`

## 故障排除

### 常见问题

1. **API连接失败**
   - 检查网络连接
   - 验证API密钥权限
   - 检查防火墙设置

2. **数据库连接失败**
   - 检查MySQL服务状态
   - 验证数据库配置
   - 检查权限设置

3. **Redis连接失败**
   - 检查Redis服务状态
   - 验证Redis配置
   - 检查内存使用情况

4. **套利机会检测失败**
   - 检查交易所连接状态
   - 验证监控配置
   - 查看应用日志

### 日志级别
- `DEBUG`: 详细调试信息
- `INFO`: 常规运行信息
- `WARN`: 警告信息
- `ERROR`: 错误信息

### 性能调优
- 调整 `arbitrage.thread-pool-size` 控制并发线程数
- 调整 `arbitrage.check-interval` 控制检测频率
- 调整 `spring.redis.lettuce.pool.max-active` 控制Redis连接数

## 安全建议

1. **API密钥安全**
   - 使用环境变量存储密钥
   - 定期轮换密钥
   - 限制API权限

2. **网络安全**
   - 使用HTTPS协议
   - 配置防火墙规则
   - 启用API速率限制

3. **数据安全**
   - 定期备份数据库
   - 加密敏感数据
   - 实施访问控制

## 贡献指南

1. Fork项目
2. 创建功能分支
3. 提交代码变更
4. 创建Pull Request

## 许可证

MIT License

## 支持

如有问题，请通过以下方式联系：
- 创建GitHub Issue
- 发送邮件至 support@example.com