# 构建阶段
FROM maven:3.8.7-openjdk-21-slim AS builder

# 设置工作目录
WORKDIR /app

# 复制pom.xml文件
COPY pom.xml .

# 下载依赖（利用缓存）
RUN mvn dependency:go-offline -B

# 复制源代码
COPY src ./src

# 打包应用
RUN mvn clean package -DskipTests

# 运行时阶段
FROM openjdk:21-slim

# 设置环境变量
ENV APP_HOME=/app \
    USER=arbitrage \
    JAVA_OPTS="-Xms512m -Xmx2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -XX:+ParallelRefProcEnabled -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/app/logs/heapdump.hprof"

# 创建非root用户
RUN groupadd -r $USER && useradd -r -g $USER $USER

# 创建应用目录
RUN mkdir -p $APP_HOME && chown -R $USER:$USER $APP_HOME

# 切换到应用目录
WORKDIR $APP_HOME

# 从构建阶段复制jar包
COPY --from=builder /app/target/*.jar app.jar

# 创建日志目录
RUN mkdir -p logs && chown -R $USER:$USER logs

# 设置用户
USER $USER

# 暴露端口
EXPOSE 8080

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# 启动应用
ENTRYPOINT exec java $JAVA_OPTS -jar app.jar