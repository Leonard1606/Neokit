@echo off
title NeoKit Launcher
cd /d "%~dp0"

where java >nul 2>nul
if %errorlevel%==0 (
    java -jar target\minecraft-launcher-1.0.0.jar
    exit /b
)

if defined JAVA_HOME (
    "%JAVA_HOME%\bin\javaw.exe" -jar target\minecraft-launcher-1.0.0-shaded.jar
    exit /b
)

echo.
echo ============================================
echo   Java not found!
echo.
echo   Please install Java 25 or newer:
echo   https://www.java.com/en/download/
echo.
echo   After installing, run this script again.
echo ============================================
echo.
pause
