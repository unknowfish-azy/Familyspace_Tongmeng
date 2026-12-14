@echo off
chcp 65001 >nul
echo 正在启动 MySQL80 服务...
net start MySQL80
echo.
echo 如果提示服务名无效，请确认你的 MySQL 服务名是不是 MySQL80。
echo 可在 Windows 服务列表中查看，或执行：sc query type= service ^| findstr /I mysql
echo.
pause
