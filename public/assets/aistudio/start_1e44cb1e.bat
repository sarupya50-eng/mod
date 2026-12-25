@echo off
cd /d "%~dp0"
if not exist package.json (
  echo ERROR: extract the whole folder first, then run this again.
  pause
  exit /b 1
)
call npm install
call npm start
