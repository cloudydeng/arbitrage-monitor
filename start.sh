#!/bin/bash

# 套利监控系统启动脚本

set -e

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 脚本目录
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
cd "$SCRIPT_DIR"

# 打印彩色消息函数
print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# 检查Java版本
check_java() {
    if ! command -v java &> /dev/null; then
        print_error "Java未安装，请先安装Java 21+"
        exit 1
    fi
    
    JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2)
    print_info "Java版本: $JAVA_VERSION"
    
    # 检查是否为Java 21+
    if [[ "$JAVA_VERSION" < "21" ]]; then
        print_warning "建议使用Java 21或更高版本"
    fi
}

# 检查Maven
check_maven() {
    if ! command -v mvn &> /dev/null; then
        print_error "Maven未安装，请先安装Maven"
        exit 1
    fi
    
    MAVEN_VERSION=$(mvn -v | head -n 1 | cut -d' ' -f3)
    print_info "Maven版本: $MAVEN_VERSION"
}

# 检查Docker
check_docker() {
    if command -v docker &> /dev/null; then
        DOCKER_VERSION=$(docker --version | cut -d' ' -f3 | tr -d ',')
        print_info "Docker版本: $DOCKER_VERSION"
        DOCKER_AVAILABLE=true
    else
        print_warning "Docker未安装，无法使用容器化部署"
        DOCKER_AVAILABLE=false
    fi
}

# 检查依赖服务
check_dependencies() {
    print_info "检查依赖服务..."
    
    # 检查MySQL
    if command -v mysqladmin &> /dev/null; then
        if mysqladmin ping -h localhost --silent; then
            print_success "MySQL服务运行正常"
        else
            print_warning "MySQL服务未运行"
        fi
    fi
    
    # 检查Redis
    if command -v redis-cli &> /dev/null; then
        if redis-cli ping &> /dev/null; then
            print_success "Redis服务运行正常"
        else
            print_warning "Redis服务未运行"
        fi
    fi
}

# 启动应用
start_application() {
    print_info "启动套利监控系统..."
    
    if [ -f "target/arbitrage-monitor-*.jar" ]; then
        # 使用打包好的jar文件
        JAR_FILE=$(ls target/arbitrage-monitor-*.jar | head -n 1)
        print_info "使用JAR文件: $JAR_FILE"
        
        # 设置JVM参数
        JAVA_OPTS="-Xms512m -Xmx2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200"
        JAVA_OPTS="$JAVA_OPTS -Dspring.profiles.active=$PROFILE"
        
        if [ "$DEBUG" = "true" ]; then
            JAVA_OPTS="$JAVA_OPTS -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"
            print_info "启用调试模式，端口: 5005"
        fi
        
        # 启动应用
        print_info "启动命令: java $JAVA_OPTS -jar $JAR_FILE"
        java $JAVA_OPTS -jar "$JAR_FILE" &
        APP_PID=$!
        
        print_success "应用已启动，PID: $APP_PID"
        
        # 保存PID到文件
        echo $APP_PID > app.pid
        
        # 等待应用启动
        sleep 10
        
        # 检查应用是否启动成功
        if curl -s http://localhost:8080/actuator/health > /dev/null; then
            print_success "应用启动成功!"
            print_info "API文档: http://localhost:8080/swagger-ui.html"
            print_info "监控端点: http://localhost:8080/actuator"
            print_info "日志文件: logs/arbitrage-monitor.log"
        else
            print_error "应用启动失败，请检查日志"
            exit 1
        fi
        
    else
        print_error "找不到JAR文件，请先执行构建"
        exit 1
    fi
}

# 构建应用
build_application() {
    print_info "构建应用..."
    
    if [ "$CLEAN_BUILD" = "true" ]; then
        print_info "执行清理构建..."
        mvn clean package -DskipTests
    else
        print_info "跳过清理，直接构建..."
        mvn package -DskipTests
    fi
    
    if [ $? -eq 0 ]; then
        print_success "构建成功"
    else
        print_error "构建失败"
        exit 1
    fi
}

# 使用Docker启动
start_with_docker() {
    if [ "$DOCKER_AVAILABLE" = "false" ]; then
        print_error "Docker不可用，无法使用容器化部署"
        exit 1
    fi
    
    print_info "使用Docker Compose启动..."
    
    if [ "$REBUILD" = "true" ]; then
        print_info "重新构建Docker镜像..."
        docker-compose down
        docker-compose build --no-cache
    fi
    
    docker-compose up -d
    
    # 等待服务启动
    print_info "等待服务启动..."
    sleep 30
    
    # 检查应用状态
    if docker-compose ps | grep -q "Up"; then
        print_success "Docker服务启动成功!"
        print_info "应用地址: http://localhost:8080"
        print_info "Grafana: http://localhost:3000 (admin/admin123)"
        print_info "Prometheus: http://localhost:9090"
        
        # 显示容器状态
        docker-compose ps
    else
        print_error "Docker服务启动失败"
        docker-compose logs arbitrage-monitor
        exit 1
    fi
}

# 停止应用
stop_application() {
    print_info "停止应用..."
    
    if [ -f "app.pid" ]; then
        APP_PID=$(cat app.pid)
        if kill -0 $APP_PID 2>/dev/null; then
            kill $APP_PID
            print_success "应用已停止 (PID: $APP_PID)"
            rm app.pid
        else
            print_warning "应用进程不存在 (PID: $APP_PID)"
            rm app.pid
        fi
    else
        print_warning "未找到应用PID文件"
        
        # 尝试通过端口查找进程
        PORT_PID=$(lsof -ti:8080)
        if [ -n "$PORT_PID" ]; then
            print_info "发现占用8080端口的进程: $PORT_PID"
            kill $PORT_PID
            print_success "已停止进程: $PORT_PID"
        fi
    fi
}

# 停止Docker服务
stop_docker() {
    print_info "停止Docker服务..."
    docker-compose down
    print_success "Docker服务已停止"
}

# 查看日志
show_logs() {
    if [ -f "logs/arbitrage-monitor.log" ]; then
        print_info "显示应用日志..."
        tail -100f logs/arbitrage-monitor.log
    else
        print_error "日志文件不存在"
        exit 1
    fi
}

# 查看Docker日志
show_docker_logs() {
    print_info "显示Docker日志..."
    docker-compose logs -f arbitrage-monitor
}

# 查看应用状态
show_status() {
    print_info "应用状态检查..."
    
    if [ -f "app.pid" ]; then
        APP_PID=$(cat app.pid)
        if kill -0 $APP_PID 2>/dev/null; then
            print_success "应用正在运行 (PID: $APP_PID)"
            
            # 检查健康端点
            if curl -s http://localhost:8080/actuator/health | grep -q "\"status\":\"UP\""; then
                print_success "应用健康状态: UP"
            else
                print_warning "应用健康状态: DOWN"
            fi
        else
            print_error "应用已停止 (PID: $APP_PID)"
        fi
    else
        print_warning "应用未运行"
    fi
    
    # 显示端口占用情况
    print_info "端口占用情况:"
    if lsof -ti:8080 > /dev/null 2>&1; then
        print_success "端口8080已被占用"
    else
        print_warning "端口8080未被占用"
    fi
}

# 显示帮助信息
show_help() {
    echo "套利监控系统管理脚本"
    echo ""
    echo "使用方法: $0 [命令] [选项]"
    echo ""
    echo "命令:"
    echo "  start       启动应用"
    echo "  stop        停止应用"
    echo "  restart     重启应用"
    echo "  status      查看应用状态"
    echo "  logs        查看应用日志"
    echo "  build       构建应用"
    echo "  docker-start 使用Docker启动"
    echo "  docker-stop 停止Docker服务"
    echo "  docker-logs 查看Docker日志"
    echo "  check       检查系统依赖"
    echo "  help        显示帮助信息"
    echo ""
    echo "选项:"
    echo "  -p, --profile <profile>   指定Spring Profile (dev/test/prod)"
    echo "  -d, --debug               启用调试模式"
    echo "  -c, --clean               清理构建"
    echo "  -r, --rebuild             重新构建Docker镜像"
    echo ""
    echo "示例:"
    echo "  $0 start --profile dev"
    echo "  $0 docker-start --rebuild"
    echo "  $0 stop"
    echo "  $0 logs"
}

# 解析命令行参数
COMMAND=""
PROFILE="dev"
DEBUG="false"
CLEAN_BUILD="false"
REBUILD="false"

while [[ $# -gt 0 ]]; do
    case $1 in
        start|stop|restart|status|logs|build|docker-start|docker-stop|docker-logs|check|help)
            COMMAND="$1"
            shift
            ;;
        -p|--profile)
            PROFILE="$2"
            shift 2
            ;;
        -d|--debug)
            DEBUG="true"
            shift
            ;;
        -c|--clean)
            CLEAN_BUILD="true"
            shift
            ;;
        -r|--rebuild)
            REBUILD="true"
            shift
            ;;
        *)
            print_error "未知参数: $1"
            show_help
            exit 1
            ;;
    esac
done

# 如果没有指定命令，显示帮助
if [ -z "$COMMAND" ]; then
    show_help
    exit 0
fi

# 执行命令
case $COMMAND in
    start)
        check_java
        check_maven
        check_dependencies
        stop_application
        start_application
        ;;
    stop)
        stop_application
        ;;
    restart)
        stop_application
        sleep 2
        start_application
        ;;
    status)
        show_status
        ;;
    logs)
        show_logs
        ;;
    build)
        check_maven
        build_application
        ;;
    docker-start)
        check_docker
        start_with_docker
        ;;
    docker-stop)
        stop_docker
        ;;
    docker-logs)
        show_docker_logs
        ;;
    check)
        check_java
        check_maven
        check_docker
        check_dependencies
        ;;
    help)
        show_help
        ;;
    *)
        print_error "未知命令: $COMMAND"
        show_help
        exit 1
        ;;
esac