@echo off
chcp 65001 >nul
echo ==============================================================================
echo [PetClinic] 启动后端服务 (Spring Boot 3 + JDK 17)
echo 服务端口: 8080 ^| 接口文档: http://localhost:8080/api/v1
echo ==============================================================================
echo.

cd /d "%~dp0..\petclinic-server"

:: 检查本地 Maven 与 Java
where mvn >nul 2>nul
if %ERRORLEVEL% equ 0 (
    mvn spring-boot:run
) else (
    echo 未在 PATH 中找到全局 mvn 命令，尝试使用本地 Maven 路径...
    if exist "D:\Dev\data\Maven\apache-maven-3.9.16\bin\mvn.cmd" (
        "D:\Dev\data\Maven\apache-maven-3.9.16\bin\mvn.cmd" spring-boot:run
    ) else (
        echo [错误] 请配置 Maven 环境变量后重试。
        pause
    )
)
pause
