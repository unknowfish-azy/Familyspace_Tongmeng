@echo off
chcp 65001 >nul
echo 正在检查 MySQL familyspace 数据库...
mysql -uroot -ppassword -e "SHOW DATABASES LIKE 'familyspace'; USE familyspace; SHOW TABLES;"
echo.
echo 如果上面能显示 familyspace 和表列表，说明数据库连接正常。
echo 如果提示 mysql 不是内部命令，请把 MySQL bin 目录加入 PATH，或使用完整路径执行 mysql.exe。
echo.
pause
