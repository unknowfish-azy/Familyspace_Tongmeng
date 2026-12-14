#!/usr/bin/env bash
set -e

SRC=/opt/familyspace-src/familyspace-full-werewolf-upgrade/familyspace-starter
BACKEND=$SRC/backend
FRONTEND=$SRC/frontend

echo "[1/6] 检查后端目录：$BACKEND"
test -f "$BACKEND/pom.xml"

echo "[2/6] 打包后端"
cd "$BACKEND"
mvn clean package -DskipTests
cp target/familyspace-backend-0.0.1-SNAPSHOT.jar /opt/familyspace/backend/familyspace-backend.jar
systemctl restart familyspace
sleep 10
curl http://127.0.0.1:8080/actuator/health

echo "[3/6] 检查前端目录：$FRONTEND"
test -f "$FRONTEND/package.json"

echo "[4/6] 打包前端"
cd "$FRONTEND"
npm config set registry https://registry.npmmirror.com
npm config set audit false
npm config set fund false
npm install --registry=https://registry.npmmirror.com --no-audit --no-fund
npm run build

echo "[5/6] 部署前端"
rm -rf /opt/familyspace/frontend/dist
mkdir -p /opt/familyspace/frontend
cp -r dist /opt/familyspace/frontend/

echo "[6/6] 重启 Nginx"
nginx -t
systemctl restart nginx
curl -I http://127.0.0.1

echo "小梦 AI 完整嵌入版更新完成。"
