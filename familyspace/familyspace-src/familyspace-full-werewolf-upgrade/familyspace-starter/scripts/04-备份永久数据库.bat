@echo off
chcp 65001 >nul
set DATA_DIR=D:\familyspace-data
set DB_DIR=%DATA_DIR%\db
set UPLOAD_DIR=%DATA_DIR%\uploads
set BACKUP_DIR=%DATA_DIR%\backup

if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"

set NOW=%date:~0,4%%date:~5,2%%date:~8,2%_%time:~0,2%%time:~3,2%%time:~6,2%
set NOW=%NOW: =0%

if exist "%DB_DIR%" xcopy "%DB_DIR%" "%BACKUP_DIR%\db_%NOW%\" /E /I /Y
if exist "%UPLOAD_DIR%" xcopy "%UPLOAD_DIR%" "%BACKUP_DIR%\uploads_%NOW%\" /E /I /Y

echo 已备份到：%BACKUP_DIR%
echo   db_%NOW%
echo   uploads_%NOW%
pause
