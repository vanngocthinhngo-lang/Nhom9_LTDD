@echo off
chcp 65001 >nul
cd /d "%~dp0"
where py >nul 2>nul
if %errorlevel% equ 0 (
    py -3 server.py
) else (
    python server.py
)
echo.
echo Nếu báo thiếu Python, hãy cài Python 3.10 trở lên và chọn Add Python to PATH.
pause
