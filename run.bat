@echo off
chcp 65001 >nul
cd /d "%~dp0"
java -jar target/campus-radar-1.0.0.jar
echo.
pause
