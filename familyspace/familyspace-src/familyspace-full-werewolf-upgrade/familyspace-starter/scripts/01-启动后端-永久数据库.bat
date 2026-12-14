@echo off
chcp 65001 >nul
cd /d %~dp0\..\backend
set "JAVA_HOME=C:\Program Files (x86)\JAVA\jdk17"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist "D:\familyspace-data\db" mkdir "D:\familyspace-data\db"
if not exist "D:\familyspace-data\uploads" mkdir "D:\familyspace-data\uploads"
if not exist "D:\familyspace-data\backup" mkdir "D:\familyspace-data\backup"

echo 后端使用永久数据库目录：D:\familyspace-data\db
echo 上传文件永久保存目录：D:\familyspace-data\uploads
echo.
mvn clean spring-boot:run
pause
