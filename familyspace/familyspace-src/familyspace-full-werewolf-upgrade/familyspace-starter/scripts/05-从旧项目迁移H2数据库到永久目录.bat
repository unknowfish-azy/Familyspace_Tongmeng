@echo off
chcp 65001 >nul
echo 请输入旧项目 backend 目录，例如：D:\familyspace-room-name-sync-fix\familyspace-full-werewolf-upgrade\familyspace-starter\backend
set /p OLD_BACKEND=旧 backend 路径：

set OLD_DB=%OLD_BACKEND%\data
set OLD_UPLOADS=%OLD_BACKEND%\uploads
set NEW_DB=D:\familyspace-data\db
set NEW_UPLOADS=D:\familyspace-data\uploads

if not exist "%NEW_DB%" mkdir "%NEW_DB%"
if not exist "%NEW_UPLOADS%" mkdir "%NEW_UPLOADS%"

if exist "%OLD_DB%" (
  xcopy "%OLD_DB%" "%NEW_DB%\" /E /I /Y
  echo 已迁移旧数据库文件到 %NEW_DB%
) else (
  echo 未找到旧数据库目录：%OLD_DB%
)

if exist "%OLD_UPLOADS%" (
  xcopy "%OLD_UPLOADS%" "%NEW_UPLOADS%\" /E /I /Y
  echo 已迁移旧上传文件到 %NEW_UPLOADS%
) else (
  echo 未找到旧上传目录：%OLD_UPLOADS%
)

pause
