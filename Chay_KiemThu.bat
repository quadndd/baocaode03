@echo off
chcp 65001 > nul
title Kiểm thử và Mô phỏng hệ thống (Đ03)
echo ==============================================================
echo     CHẠY BỘ KIỂM THỬ ĐA LUỒNG VÀ MÔ PHỎNG TỔNG THỂ
echo ==============================================================
echo.

if not exist "bin\test\MoPhongDaKhach.class" (
    echo Chưa tìm thấy thư mục bin, tiến hành biên dịch trước...
    call BienDich.bat
)

java -Dfile.encoding=UTF-8 -cp bin test.MoPhongDaKhach

echo.
pause
