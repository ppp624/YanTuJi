@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
echo == YantuJi verification (one command) ==

pushd "%~dp0yantuji-backend"
call mvnw.cmd -o -B -q test
set "RC=%ERRORLEVEL%"
popd
if not "%RC%"=="0" goto failed
echo [1/3] backend tests    PASS

pushd "%~dp0yantuji-frontend"
call npm run build
set "RC=%ERRORLEVEL%"
popd
if not "%RC%"=="0" goto failed
echo [2/3] frontend build   PASS

node "%~dp0scripts\verify.mjs"
if errorlevel 1 goto failed
echo [3/3] repo self-check   PASS
echo.
echo ALL CHECKS PASSED
exit /b 0

:failed
echo.
echo CHECK FAILED - see the output above
exit /b 1
