@echo off
chcp 65001 >nul
cd /d %~dp0..\frontend
if not exist package.json (
  echo 没有找到 package.json，请确认脚本仍在项目 scripts 目录下。
  pause
  exit /b 1
)
echo 正在安装 Vue 前端依赖...
npm install
echo.
echo Vue 前端初始化完成。以后启动前端运行：npm run dev
pause
