@echo off
chcp 65001 > nul
title Client Quản lý kho hàng (Đ03)
echo ==============================================================
echo     KHỞI CHẠY KHÁCH HÀNG KẾT NỐI MÁY CHỦ TCP KHO HÀNG
echo ==============================================================
echo.

if not exist "bin\network\KhachHangKho.class" (
    echo Chưa tìm thấy thư mục bin, tiến hành biên dịch trước...
    call BienDich.bat
)

java -Dfile.encoding=UTF-8 -cp bin network.KhachHangKho localhost 8888

pause
