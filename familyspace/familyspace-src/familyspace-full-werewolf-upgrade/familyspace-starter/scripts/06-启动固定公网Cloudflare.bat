@echo off
chcp 65001 >nul
echo 正在启动固定公网 Cloudflare Tunnel...
echo 固定域名示例：https://app.你的域名.com
echo.
cloudflared tunnel run familyspace
pause
