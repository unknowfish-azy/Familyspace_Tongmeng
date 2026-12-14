@echo off
chcp 65001 >nul
echo FamilySpace 默认管理员账号：
echo.
echo 登录类型：邮箱
echo 账号：admin@familyspace.local
echo 密码：Admin123456
echo 玩家ID：000001
echo.
echo 注意：首次启动后端时会自动写入 D:\familyspace-data\db 的数据库。
echo 正式上线前请修改 backend\src\main\resources\application.yml 里的 app.admin.password。
pause
