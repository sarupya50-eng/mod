@echo off
title Crow Client Discord Bot
echo =========================================
echo   Crow Client Discord Manager Bot
echo =========================================
if not exist ".env" (
    copy ".env.example" ".env" >nul
    echo Created .env from .env.example!
    echo Open .env in Notepad, paste your DISCORD_TOKEN and CLIENT_ID, then run this again.
    pause
    exit /b 1
)
if not exist "node_modules" (
    echo Installing dependencies...
    call npm install
)
echo Registering slash commands...
call npm run deploy
echo Starting bot...
call npm start
pause
