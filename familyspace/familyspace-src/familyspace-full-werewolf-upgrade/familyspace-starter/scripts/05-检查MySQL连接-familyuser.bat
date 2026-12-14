@echo off
chcp 65001 >nul
echo 正在检查 MySQL familyspace 数据库 familyuser 账号...
mysql -ufamilyuser -pFamilySpace@123456 -e "SHOW DATABASES LIKE 'familyspace'; USE familyspace; SHOW TABLES;"
echo 如果上面能显示 familyspace 和表列表，说明数据库连接正常。
pause
