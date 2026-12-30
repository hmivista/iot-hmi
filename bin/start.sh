#!/usr/bin/env sh
# iot-hmi 启动脚本
# 用法：sh bin/start.sh [profile]   默认 dev，生产环境传 prod

set -e
cd "$(dirname "$0")/.."

APP_DIR="iot-admin/target"
APP_FILE=$(ls -1 "$APP_DIR"/iot-admin*.jar 2>/dev/null | head -n 1 || true)

if [ -z "$APP_FILE" ]; then
    echo "[ERROR] 未找到构建产物，请先执行：mvn -DskipTests clean package"
    exit 1
fi

PROFILE="${1:-dev}"
JAVA_OPTS="${JAVA_OPTS:--Xms256m -Xmx1024m -XX:MetaspaceSize=128m -XX:MaxMetaspaceSize=512m}"

echo "[INFO] 启动 iot-hmi，profile=${PROFILE}，配置：${JAVA_OPTS}"
exec java $JAVA_OPTS -jar "$APP_FILE" --spring.profiles.active="$PROFILE"
