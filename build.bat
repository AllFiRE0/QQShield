@echo off
rem QQShield build launcher. Put next to build.ps1 in the project folder.
rem Usage: build.bat            - just build
rem        build.bat -Deploy "C:\server\plugins"   - build and copy jar to plugins
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" %*
set RC=%ERRORLEVEL%
echo.
pause
exit /b %RC%