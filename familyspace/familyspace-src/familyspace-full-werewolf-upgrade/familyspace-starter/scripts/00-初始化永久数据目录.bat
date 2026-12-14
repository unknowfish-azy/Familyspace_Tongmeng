@echo off
chcp 65001 >nul
echo 正在创建 FamilySpace 永久数据目录...
mkdir D:\familyspace-data 2>nul
mkdir D:\familyspace-data\db 2>nul
mkdir D:\familyspace-data\uploads 2>nul
mkdir D:\familyspace-data\backup 2>nul
mkdir D:\familyspace-data\logs 2>nul
echo.
echo 已完成：
echo D:\familyspace-data\db
echo D:\familyspace-data\uploads
echo D:\familyspace-data\backup
echo D:\familyspace-data\logs
echo.
pause
