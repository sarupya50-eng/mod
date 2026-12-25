@echo off
setlocal EnableExtensions
title Build Crow Client Mod for 1.21 - Latest
echo =================================================
echo   Crow Client Mod - Multi-Version Builder
echo =================================================
echo.
where java >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Java 21 is required. Install Temurin 21 from https://adoptium.net
    pause
    exit /b 1
)

call :ensure_gradle
if errorlevel 1 exit /b 1

echo.
echo Pick target Minecraft version:
echo   1) 1.21.5 (latest)
echo   2) 1.21.4 (default)
echo   3) 1.21.1
echo   4) 1.21
set /p CHOICE="Enter 1-4: "
if "%CHOICE%"=="1" (
    call "%GRADLE_CMD%" build -Pminecraft_version=1.21.5 -Pyarn_mappings=1.21.5+build.1 -Pfabric_version=0.119.5+1.21.5
) else if "%CHOICE%"=="3" (
    call "%GRADLE_CMD%" build -Pminecraft_version=1.21.1 -Pyarn_mappings=1.21.1+build.3 -Pfabric_version=0.115.6+1.21.1
) else if "%CHOICE%"=="4" (
    call "%GRADLE_CMD%" build -Pminecraft_version=1.21 -Pyarn_mappings=1.21+build.9 -Pfabric_version=0.102.0+1.21
) else (
    call "%GRADLE_CMD%" build -Pminecraft_version=1.21.4 -Pyarn_mappings=1.21.4+build.8 -Pfabric_version=0.119.2+1.21.4
)
if errorlevel 1 (
    echo.
    echo [ERROR] Build failed. Check the message above.
    pause
    exit /b 1
)
echo.
echo Output JAR is inside build\libs\crowclient-mod-1.0.0.jar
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
