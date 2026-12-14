@echo off
chcp 65001 >nul
echo 正在启动临时公网测试地址 trycloudflare.com...
echo 注意：这是临时随机地址，不是固定域名。
echo.
cloudflared tunnel --url http://localhost:5173
pause
