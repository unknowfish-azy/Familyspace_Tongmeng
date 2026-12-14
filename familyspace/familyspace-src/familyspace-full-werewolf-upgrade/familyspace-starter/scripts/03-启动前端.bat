@echo off
chcp 65001 >nul
cd /d %~dp0..\frontend
echo 当前目录：%cd%
echo 正在启动前端 Vite...
echo 如第一次运行，请耐心等待 npm install 完成。
echo.
if not exist node_modules (
  npm install
)
npm run dev
pause
