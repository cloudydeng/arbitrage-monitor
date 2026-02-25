# Arbitrage Monitor

[![Java](https://img.shields.io/badge/Java-21-blue.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-green.svg)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A professional multi-exchange cryptocurrency arbitrage monitoring and automated trading system built with Spring Boot.

## 🚀 Features

### Core Features
- **Multi-Exchange Support**: Binance, OKX, Huobi, Gate.io, Bybit
- **Real-time Monitoring**: Millisecond-level market data aggregation
- **Arbitrage Detection**: 
  - Simple arbitrage (buy low, sell high)
  - Triangular arbitrage
  - Statistical arbitrage
  - Cross-period arbitrage
- **Automated Trading**: Auto order execution and risk management
- **Strategy Engine**: Configurable trading strategies and risk rules

### Monitoring & Analysis
- **Real-time Dashboard**: WebSocket-based opportunity streaming
- **Historical Analysis**: Trade records and statistical analysis
- **Risk Control**: Multi-layer risk management system
- **Performance Monitoring**: System health and performance metrics
- **Alert System**: Email, DingTalk, WeChat alerts

### Technical Features
- **High-Performance Architecture**: Reactive programming with WebFlux
- **Distributed Design**: Horizontal scalability and high availability
- **Data Persistence**: MySQL + Redis + Elasticsearch
- **Real-time Communication**: WebSocket + SSE
- **Configuration Management**: Apollo/Nacos config center
- **Containerization**: Docker + Kubernetes support

## 🏗️ System Architecture

```
┌─────────────────────────────────────────────────────┐
│                   Web Dashboard                     │
│              (Vue.js + WebSocket)                   │
└─────────────────┬───────────────────────────────────┘
                  │ HTTP/WebSocket
┌─────────────────▼───────────────────────────────────┐
│              API Gateway Layer                      │
│         (Spring Cloud Gateway)                      │
└────────┬──────────────────────┬─────────────────────┘
         │                      │
┌────────▼──────────┐   ┌──────▼────────────┐
│   Arbitrage Core  │   │  Data Collector   │
│  (Spring Boot)    │   │   (WebFlux)       │
└────────┬──────────┘   └──────┬────────────┘
         │                      │
┌────────▼──────────┐   ┌──────▼────────────┐
│  Strategy Engine  │   │ Exchange Clients  │
│  (Rule Engine)    │   │  (Binance/OKX...) │
└────────┬──────────┘   └───────────────────┘
         │
┌────────▼──────────┐
│   Risk Control    │
│     System        │
└───────────────────┘
```

## 📦 Quick Start

### Prerequisites
- Java 21+
- Maven 3.6+
- MySQL 8.0+
- Redis 7.0+
- Docker 20.10+ (optional)

### Steps

1. **Clone & Build**
```bash
git clone https://github.com/cloudydeng/arbitrage-monitor.git
cd arbitrage-monitor
chmod +x start.sh
```

2. **Configure Environment**
```bash
cp .env.example .env
# Edit .env with your exchange API keys
```

3. **Start Application**
```bash
# Method 1: Direct run
./start.sh start --profile dev

# Method 2: Docker
./start.sh docker-start

# Method 3: Production
./start.sh start --profile prod
```

4. **Access the Application**
- Application: http://localhost:8080
- API Docs: http://localhost:8080/swagger-ui.html
- Health Check: http://localhost:8080/actuator/health
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (admin/admin123)

## 📖 Documentation

For detailed documentation in Chinese, see [README_CN.md](README_CN.md).

### Configuration

**Exchange Configuration** (`application.yml`):
```yaml
exchange:
  binance:
    enabled: true
    api-key: ${BINANCE_API_KEY}
    api-secret: ${BINANCE_API_SECRET}
    testnet: false
```

**Arbitrage Strategy Configuration**:
```yaml
arbitrage:
  strategies:
    simple-arbitrage:
      enabled: true
      min-profit-rate: 0.0015  # 0.15% minimum profit
      max-spread: 0.0020      # 0.20% maximum spread
      check-interval: 1000    # Check every second
```

## 📊 API Reference

### Monitor API
- `GET /api/v1/arbitrage/opportunities` - Get current arbitrage opportunities
- `GET /api/v1/arbitrage/statistics` - Get monitoring statistics
- `GET /api/v1/arbitrage/exchanges` - Get exchange status

### Trade API
- `POST /api/v1/trade/order` - Place an order
- `DELETE /api/v1/trade/order/{orderId}` - Cancel an order
- `GET /api/v1/trade/orders` - Query orders

### Config API
- `GET /api/v1/config/strategies` - Get strategy configuration
- `PUT /api/v1/config/strategies/{id}` - Update strategy configuration

## 🐳 Deployment

### Docker Deployment
```bash
docker-compose up -d
```

### Kubernetes Deployment
```bash
kubectl apply -f k8s/
```

## 🧪 Development

### Project Structure
```
src/main/java/com/arbitrage/
├── config/          # Configuration classes
├── controller/      # REST controllers
├── service/        # Business services
├── client/         # Exchange clients
├── model/          # Data models
├── strategy/       # Trading strategies
├── scheduler/      # Scheduled tasks
├── task/           # Async tasks
├── storage/        # Data storage
└── utils/          # Utility classes
```

### Adding New Exchange
1. Implement `ExchangeClient` interface
2. Register in `ExchangeClientFactory`
3. Add configuration in config files

### Custom Strategy
1. Extend `BaseArbitrageStrategy`
2. Implement `detectOpportunities()` method
3. Enable in configuration

## 📈 Performance Metrics

| Metric | Target Value |
|--------|--------------|
| Data Latency | < 100ms |
| Arbitrage Detection | < 50ms |
| Order Placement | < 200ms |
| System Availability | 99.9% |
| TPS per Node | 10,000+ |

## 🔒 Security

### API Security
- JWT Token authentication
- API signature verification
- Request rate limiting
- IP whitelist

### Fund Security
- Encrypted exchange API key storage
- Trading limit controls
- Multi-layer risk validation
- Operation audit logs

## 🤝 Contributing

1. Fork the project
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 📞 Contact

- Email: support@arbitrage.com
- Documentation: https://docs.arbitrage.com
- Issues: [GitHub Issues](https://github.com/cloudydeng/arbitrage-monitor/issues)

---

**Warning**: Arbitrage trading involves risk. Please use with caution and test thoroughly in a test environment first.