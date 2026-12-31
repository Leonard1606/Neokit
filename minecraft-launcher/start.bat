@echo off
title NeoKit Launcher
cd /d "%~dp0"

set "JAR=target\minecraft-launcher-1.0.0.jar"
if not exist "%JAR%" (
    echo [NeoKit] JAR nicht gefunden: %JAR%
    echo [NeoKit] Bitte zuerst bauen: mvn -DskipTests package
    echo.
    pause
    exit /b 1
)

where java >nul 2>nul
if %errorlevel%==0 (
    java -jar "%JAR%"
    set "EXIT_CODE=%errorlevel%"
    if not "%EXIT_CODE%"=="0" (
        echo.
        echo [NeoKit] Launcher beendet mit Fehlercode %EXIT_CODE%.
        pause
    )
    exit /b %EXIT_CODE%
)

if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
    "%JAVA_HOME%\bin\java.exe" -jar "%JAR%"
    set "EXIT_CODE=%errorlevel%"
    if not "%EXIT_CODE%"=="0" (
        echo.
        echo [NeoKit] Launcher beendet mit Fehlercode %EXIT_CODE%.
        pause
    )
    exit /b %EXIT_CODE%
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
