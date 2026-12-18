@echo off
setlocal
set PSModulePath=
cd /d "%~dp0"
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\detener-mysql.ps1"
if errorlevel 1 (
    pause
    exit /b 1
)

