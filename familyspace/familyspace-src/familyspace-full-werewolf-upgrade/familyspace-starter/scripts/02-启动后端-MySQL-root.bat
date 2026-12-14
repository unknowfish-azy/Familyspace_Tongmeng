@echo off
chcp 65001 >nul
cd /d %~dp0..\backend
set "JAVA_HOME=C:\Program Files (x86)\JAVA\jdk17"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo 当前目录：%cd%
echo 后端将连接 MySQL：127.0.0.1:3306/familyspace，账号 root，密码 password
echo.
mvn clean spring-boot:run
pause
