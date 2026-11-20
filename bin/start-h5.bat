@echo off
chcp 65001 >nul
echo ==============================================================================
echo [PetClinic] 启动移动端 H5 宠物主端 (uni-app)
echo 访问地址: http://localhost:5173
echo ==============================================================================
echo.

cd /d "%~dp0..\petclinic-h5"

if not exist "node_modules\" (
    echo 正在安装前端依赖包 (npm install)...
    npm.cmd install
)

echo 启动 uni-app H5 开发服务器 (端口 5173)...
npm.cmd run dev:h5
pause
