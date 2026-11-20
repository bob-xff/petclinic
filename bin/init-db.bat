@echo off
chcp 65001 >nul
echo ==============================================================================
echo [PetClinic] 宠物门诊全流程平台 - 本地 MySQL 数据库一键初始化
echo ==============================================================================
echo.
set /p DB_HOST="请输入 MySQL 主机地址 [默认 127.0.0.1]: "
if "%DB_HOST%"=="" set DB_HOST=127.0.0.1

set /p DB_PORT="请输入 MySQL 端口号 [默认 3306]: "
if "%DB_PORT%"=="" set DB_PORT=3306

set /p DB_USER="请输入 MySQL 用户名 [默认 root]: "
if "%DB_USER%"=="" set DB_USER=root

set /p DB_PASS="请输入 MySQL 密码 [默认 123456]: "
if "%DB_PASS%"=="" set DB_PASS=123456

echo.
echo 正在尝试连接 MySQL 并导入 schema.sql ...
set SQL_FILE=%~dp0..\docs\schema.sql

mysql -h%DB_HOST% -P%DB_PORT% -u%DB_USER% -p%DB_PASS% < "%SQL_FILE%"

if %ERRORLEVEL% equ 0 (
    echo.
    echo [√] 数据库 petclinic 初始化成功！包含 20 张核心表及全部初始种子数据。
) else (
    echo.
    echo [×] 导入失败，请检查：
    echo     1. 本机 MySQL 服务是否已启动 (检查 3306 端口)
    echo     2. 用户名或密码是否正确
    echo     3. 也可在 Navicat / DataGrip 中手动打开 docs\schema.sql 执行导入
)
echo.
pause
