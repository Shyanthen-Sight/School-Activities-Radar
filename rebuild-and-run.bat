@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo ============================================
echo   正在重新打包（确保使用最新代码）...
echo ============================================
call mvn -B -q package -DskipTests
if errorlevel 1 (
    echo [失败] 打包出错，请检查上面的错误信息。
    pause
    exit /b 1
)
echo [完成] 打包成功，正在启动...
echo.
java -jar target/campus-radar-1.0.0.jar
echo.
pause
