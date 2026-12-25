@echo off
setlocal EnableExtensions
title Build Crow Client Mod (.jar)
echo =========================================
echo   Crow Client Mod - Minecraft 1.21.4
echo =========================================
echo.
where java >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Java 21 is required to build the .jar file.
    echo Download Temurin 21 from https://adoptium.net
    pause
    exit /b 1
)

call :ensure_gradle
if errorlevel 1 exit /b 1

echo.
echo Building crowclient-mod-1.0.0.jar for Minecraft 1.21.4...
call "%GRADLE_CMD%" build
if errorlevel 1 (
    echo.
    echo [ERROR] Build failed. Check the message above.
    pause
    exit /b 1
)
echo.
echo Done! Your .jar is ready at:
echo   build\libs\crowclient-mod-1.0.0.jar
echo Drop it into your Crow Client mods folder alongside Fabric API.
pause
exit /b 0

:ensure_gradle
where gradle >nul 2>nul
if not errorlevel 1 (
    set "GRADLE_CMD=gradle"
    exit /b 0
)
if exist "%~dp0gradlew.bat" (
    set "GRADLE_CMD=%~dp0gradlew.bat"
    exit /b 0
)
set "GRADLE_VER=8.12.1"
set "LOCAL_DIR=%~dp0.gradle-local"
set "LOCAL_BIN=%LOCAL_DIR%\gradle-%GRADLE_VER%\bin\gradle.bat"
if exist "%LOCAL_BIN%" (
    set "GRADLE_CMD=%LOCAL_BIN%"
    exit /b 0
)
echo Gradle was not found in PATH. Downloading portable Gradle %GRADLE_VER% once...
mkdir "%LOCAL_DIR%" >nul 2>nul
powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VER%-bin.zip' -OutFile '%LOCAL_DIR%\gradle.zip'; Expand-Archive -Path '%LOCAL_DIR%\gradle.zip' -DestinationPath '%LOCAL_DIR%' -Force; Remove-Item '%LOCAL_DIR%\gradle.zip' -Force"
if not exist "%LOCAL_BIN%" (
    echo [ERROR] Could not download Gradle automatically. Check your internet connection or install Gradle manually.
    pause
    exit /b 1
)
set "GRADLE_CMD=%LOCAL_BIN%"
exit /b 0
