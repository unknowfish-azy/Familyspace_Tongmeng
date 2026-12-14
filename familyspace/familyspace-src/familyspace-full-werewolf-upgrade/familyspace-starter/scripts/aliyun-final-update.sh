#!/usr/bin/env bash
set -e
ZIP=${1:-/opt/familyspace-email-admin-ai-crossdevice-final.zip}
SRC=/opt/familyspace-src
BACKEND=/opt/familyspace/backend
FRONTEND=/opt/familyspace/frontend
mkdir -p "$SRC" "$BACKEND" "$FRONTEND" /opt/familyspace-data/uploads /opt/familyspace-data/backup /opt/familyspace-data/logs
rm -rf "$SRC"
mkdir -p "$SRC"
unzip -o "$ZIP" -d "$SRC"
BACKEND_DIR=$(dirname "$(find "$SRC" -name pom.xml | head -n 1)")
FRONTEND_DIR=$(dirname "$(find "$SRC" -name package.json | head -n 1)")
cd "$BACKEND_DIR"
mvn clean package -DskipTests
cp target/familyspace-backend-0.0.1-SNAPSHOT.jar "$BACKEND/familyspace-backend.jar"
systemctl restart familyspace || true
cd "$FRONTEND_DIR"
rm -rf node_modules package-lock.json
npm config set registry https://registry.npmmirror.com
npm config set audit false
npm config set fund false
npm install --registry=https://registry.npmmirror.com --no-audit --no-fund
npm run build
rm -rf "$FRONTEND/dist"
cp -r dist "$FRONTEND/"
nginx -t
systemctl restart nginx
curl http://127.0.0.1:8080/actuator/health || true
