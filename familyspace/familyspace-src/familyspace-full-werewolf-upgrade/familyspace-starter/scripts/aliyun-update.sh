#!/usr/bin/env bash
set -e
BACKEND_DIR="/opt/familyspace-src/familyspace-full-werewolf-upgrade/familyspace-starter/backend"
FRONTEND_DIR="/opt/familyspace-src/familyspace-full-werewolf-upgrade/familyspace-starter/frontend"
mkdir -p /opt/familyspace/backend /opt/familyspace/frontend /opt/familyspace-data/backup /opt/familyspace-data/uploads /opt/familyspace-data/logs
cd "$BACKEND_DIR"
mvn clean package -DskipTests
cp target/familyspace-backend-0.0.1-SNAPSHOT.jar /opt/familyspace/backend/familyspace-backend.jar
systemctl restart familyspace
sleep 8
curl http://127.0.0.1:8080/actuator/health || true
cd "$FRONTEND_DIR"
npm config set registry https://registry.npmmirror.com
npm config set audit false
npm config set fund false
npm install --registry=https://registry.npmmirror.com --no-audit --no-fund
npm run build
rm -rf /opt/familyspace/frontend/dist
cp -r dist /opt/familyspace/frontend/
nginx -t
systemctl restart nginx
curl -I http://127.0.0.1 || true
