@echo off
setlocal EnableDelayedExpansion
title YantuJi Dev Stack - Stop
set "DRY=0"
if /I "%~1"=="--dry-run" set "DRY=1"
echo Stopping frontend (5173) and backend (8081) ...
if "%DRY%"=="1" echo [dry-run] No process will be killed.
echo.
for %%P in (5173 8081) do (
  for /f "tokens=5" %%A in ('netstat -ano ^| findstr /C:":%%P " ^| findstr /C:"LISTENING"') do (
    if "%DRY%"=="1" (
      echo   [dry-run] port %%P -^> PID %%A
    ) else (
      echo   port %%P -^> PID %%A
      taskkill /PID %%A /F >nul 2>&1
    )
  )
)
echo.
echo MySQL (3306) is left running on purpose.
echo Done.
if "%DRY%"=="1" goto :eof
if /I "%~1"=="--no-pause" goto :eof
pause
