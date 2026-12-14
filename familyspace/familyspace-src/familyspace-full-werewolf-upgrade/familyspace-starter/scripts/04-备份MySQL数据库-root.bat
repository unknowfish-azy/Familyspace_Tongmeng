@echo off
chcp 65001 >nul
set "mysql_bin=C:\Program Files\MySQL\MySQL Server 8.0\bin"
set "backup_dir=D:\familyspace-data\backup"
set "db_name=familyspace"
set "db_user=root"
set "db_pwd=password"

if not exist "%backup_dir%" mkdir "%backup_dir%"

set "time_str=%date:~0,4%_%date:~5,2%_%date:~8,2%_%time:~0,2%_%time:~3,2%_%time:~6,2%"
set "time_str=%time_str: =0%"

if exist "%mysql_bin%\mysqldump.exe" (
  "%mysql_bin%\mysqldump.exe" -u%db_user% -p%db_pwd% --databases %db_name% --default-character-set=utf8mb4 > "%backup_dir%\familyspace_mysql_%time_str%.sql"
) else (
  mysqldump -u%db_user% -p%db_pwd% --databases %db_name% --default-character-set=utf8mb4 > "%backup_dir%\familyspace_mysql_%time_str%.sql"
)

echo.
echo MySQL 数据库备份完成：
echo %backup_dir%\familyspace_mysql_%time_str%.sql
echo.
pause
