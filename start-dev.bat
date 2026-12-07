@echo off
setlocal EnableDelayedExpansion
title YantuJi Dev Stack Launcher
cd /d "%~dp0"

set "ROOT=%~dp0"
set "FE=%ROOT%yantuji-frontend"
set "BE=%ROOT%yantuji-backend"
set "JAR=target\yantuji-backend-0.0.1-SNAPSHOT.jar"
set "MYSQL_BIN=D:\MySQL\MySQL Server 8.0\bin"
set "MYSQL_INI=D:\MySQL\MySQL Server 8.0\my.ini"
set "MYSQL_OK=0"
set "BE_OK=0"
set "FE_OK=0"

echo ==================================================
echo   YantuJi local dev stack
echo   frontend :5173   backend :8081   mysql :3306
echo ==================================================
echo.

REM ---------- 1. MySQL (3306) ----------
call :check_port 3306
if "%PORT_OK%"=="1" goto mysql_ready
echo [1/3] Starting MySQL ...
net start MySQL80 >nul 2>&1
call :wait_port 3306 12
if "%PORT_OK%"=="1" goto mysql_ready
echo       Service start failed, trying mysqld.exe directly ...
if not exist "%MYSQL_BIN%\mysqld.exe" goto mysql_fail
start "YantuJi MySQL" /MIN /D "%MYSQL_BIN%" mysqld.exe --defaults-file="%MYSQL_INI%" --console
call :wait_port 3306 25
if "%PORT_OK%"=="1" goto mysql_ready
goto mysql_fail

:mysql_ready
set "MYSQL_OK=1"
echo [1/3] MySQL 3306 OK
goto backend

:mysql_fail
echo [1/3] MySQL NOT available - API calls will fail until it is started.
echo       Tried: net start MySQL80  and  %MYSQL_BIN%\mysqld.exe
echo       (net start needs an Administrator shell)
goto backend

REM ---------- 2. Backend (8081) ----------
:backend
echo.
call :check_port 8081
if "%PORT_OK%"=="1" goto be_ready
echo [2/3] Starting backend on 8081 ...
if not exist "%BE%\%JAR%" goto be_nojar
start "YantuJi Backend" /D "%BE%" cmd /k java -jar "%JAR%"
call :wait_port 8081 40
if "%PORT_OK%"=="1" goto be_ready
goto be_fail

:be_ready
set "BE_OK=1"
echo [2/3] Backend 8081 OK
goto frontend

:be_nojar
echo [2/3] Jar not found: %BE%\%JAR%
echo       Build first:  cd yantuji-backend ^&^& mvnw.cmd clean package -DskipTests
goto frontend

:be_fail
echo [2/3] Backend did not come up in 40s - check its window.
goto frontend

REM ---------- 3. Frontend (5173) ----------
:frontend
echo.
call :check_port 5173
if "%PORT_OK%"=="1" goto fe_ready
echo [3/3] Starting frontend (Vite) on 5173 ...
if not exist "%FE%\package.json" goto fe_fail
start "YantuJi Frontend" /D "%FE%" cmd /k npm run dev
call :wait_port 5173 30
if "%PORT_OK%"=="1" goto fe_ready
goto fe_fail

:fe_ready
set "FE_OK=1"
echo [3/3] Frontend 5173 OK
goto report

:fe_fail
echo [3/3] Frontend did not come up - check its window.
goto report

REM ---------- Report ----------
:report
echo.
echo --------------------------------------------------
echo   MySQL=%MYSQL_OK%  Backend=%BE_OK%  Frontend=%FE_OK%
echo   URL: http://127.0.0.1:5173/dashboard
echo --------------------------------------------------
echo.
if /I "%~1"=="--no-pause" goto :eof
if "%BE_OK%"=="1" if "%FE_OK%"=="1" start "" http://127.0.0.1:5173/dashboard
echo Close the "YantuJi ..." windows to stop the services.
pause
goto :eof

REM ---------- helpers ----------
:check_port
set "PORT_OK=0"
netstat -an | findstr /C:":%~1 " | findstr /C:"LISTENING" >nul 2>&1
if not errorlevel 1 set "PORT_OK=1"
exit /b 0

:wait_port
set "PORT_OK=0"
for /L %%i in (1,1,%~2) do (
  netstat -an | findstr /C:":%~1 " | findstr /C:"LISTENING" >nul 2>&1
  if not errorlevel 1 set "PORT_OK=1"
  if "!PORT_OK!"=="1" exit /b 0
  ping -n 2 127.0.0.1 >nul
)
exit /b 0
