@echo off
chcp 65001 >nul
echo ==============================================================================
echo [PetClinic] 启动 PC 医护及运营管理前端 (Vue 3 + Element Plus)
echo 访问地址: http://localhost:3000 ^| 大屏端点: http://localhost:3000/screen
echo ==============================================================================
echo.

cd /d "%~dp0..\petclinic-admin"

if not exist "node_modules\" (
    echo 正在安装前端依赖包 (npm install)...
    npm.cmd install
)

echo 启动 Vite 研发开发服务器 (端口 3000)...
npm.cmd run dev
pause
