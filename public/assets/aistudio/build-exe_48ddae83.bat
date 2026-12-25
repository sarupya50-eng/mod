@echo off
cd /d "%~dp0"
if not exist package.json (
  echo.
  echo ERROR: package.json was not found next to this file.
  echo You probably ran this from inside the zip/WinRAR.
  echo Extract the whole folder first, then run build-exe.bat again.
  echo.
  pause
  exit /b 1
)
call npm install
if errorlevel 1 goto fail
call npm run dist
if errorlevel 1 goto fail
echo.
echo Done. Your .exe files are in the "dist" folder.
start "" "%~dp0dist"
pause
exit /b 0
:fail
echo.
echo Build failed. Read the error above, then try again.
pause
exit /b 1
