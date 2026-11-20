@echo off
chcp 65001 >nul
echo ==============================================================================
echo [PetClinic] 宠物门诊全流程平台 - 一键启动全部服务组件
echo 1. 后端 API 服务: Spring Boot 3 (端口 8080)
echo 2. PC 医护管理端: Vue 3 + Element Plus (端口 3000)
echo 3. 移动端 H5 宠主端: uni-app (端口 5173)
echo ==============================================================================
echo.

start "PetClinic-Server [Port:8080]" cmd /c "%~dp0start-server.bat"
timeout /t 5 >nul

start "PetClinic-Admin [Port:3000]" cmd /c "%~dp0start-admin.bat"
timeout /t 2 >nul

start "PetClinic-H5 [Port:5173]" cmd /c "%~dp0start-h5.bat"

echo.
echo [√] 所有端已触发启动，可在对应弹出窗口查看日志。
echo PC 管理端: http://localhost:3000
echo 候诊大屏: http://localhost:3000/screen
echo 移动端 H5: http://localhost:5173
echo 后端 API: http://localhost:8080/api/v1
echo.
pause
