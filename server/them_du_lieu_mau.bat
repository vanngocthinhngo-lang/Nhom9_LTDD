@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo Thêm dữ liệu MẪU cho thang1@gmail.com và thang@gmail.com.
echo Nên dừng server trước khi chạy. Chạy lại không nhân đôi dữ liệu mẫu.
where py >nul 2>nul
if %errorlevel% equ 0 (
    py -3 them_du_lieu_mau.py
) else (
    python them_du_lieu_mau.py
)
if errorlevel 1 (
    echo Thêm dữ liệu thất bại. Xem thông báo phía trên.
) else (
    echo Hoàn tất. Bây giờ mở run_server.bat để chạy server.
)
pause
