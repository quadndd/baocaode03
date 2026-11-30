@echo off
chcp 65001 > nul
title Máy chủ TCP Quản lý kho hàng (Đ03)
echo ==============================================================
echo     KHỞI CHẠY MÁY CHỦ TCP QUẢN LÝ KHO HÀNG (CỔNG 8888)
echo ==============================================================
echo.

if not exist "bin\network\MayChuKho.class" (
    echo Chưa tìm thấy thư mục bin, tiến hành biên dịch trước...
    call BienDich.bat
)

java -Dfile.encoding=UTF-8 -cp bin network.MayChuKho 8888

pause
