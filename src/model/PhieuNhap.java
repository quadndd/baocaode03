package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Phiếu nhập kho hàng hoá.
 */
public class PhieuNhap extends PhieuKho {
    private final double donGiaNhap;

    public PhieuNhap(String maPhieu, String maSku, int soLuong, double donGiaNhap, LocalDateTime thoiGianGiaoDich, String ghiChu) {
        super(maPhieu, maSku, soLuong, thoiGianGiaoDich, LoaiGiaoDich.NHAP, ghiChu);
        this.donGiaNhap = donGiaNhap;
    }

    public double layDonGiaNhap() {
        return donGiaNhap;
    }

    @Override
    public double layGiaTriGiaoDich() {
        return soLuong * donGiaNhap;
    }

    @Override
    public String toString() {
        DateTimeFormatter dinhDang = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        return String.format("[NHẬP | Mã: %s | SKU: %-8s | SL: %4d | Đơn giá: %,.0f | Tổng: %,.0f VNĐ | %s | %s]",
                maPhieu, maSku, soLuong, donGiaNhap, layGiaTriGiaoDich(), thoiGianGiaoDich.format(dinhDang), ghiChu);
    }
}
