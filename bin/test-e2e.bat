@echo off
chcp 65001 >nul
echo ========================================================
echo   🐾 小萌宠门诊 (MediPaw Clinic) · 自动化全端真机测试
echo ========================================================
cd /d "%~dp0\.."
node scripts\test_real_e2e.js
pause
