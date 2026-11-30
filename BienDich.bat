@echo off
chcp 65001 > nul
title Biên dịch Dự án Quản lý kho hàng nhỏ (Đ03)
echo ==============================================================
echo     ĐANG TIẾN HÀNH BIÊN DỊCH TOÀN BỘ MÃ NGUỒN JAVA...
echo ==============================================================

if not exist "bin" mkdir "bin"

javac -encoding UTF-8 -d bin -sourcepath src src/model/*.java src/exception/*.java src/service/*.java src/network/*.java src/test/*.java

if %ERRORLEVEL% EQU 0 (
    echo [THÀNH CÔNG] Đã biên dịch xong toàn bộ các class vào thư mục bin!
) else (
    echo [LỖI] Quá trình biên dịch thất bại!
)

echo.
pause
