@echo off
chcp 65001 >nul
echo 正在启动固定公网隧道 familyspace...
echo 需要你已经完成：cloudflared tunnel login / create / route dns / config.yml 配置。
echo 固定访问地址示例：https://app.你的域名.com
echo.
cloudflared tunnel run familyspace
pause
