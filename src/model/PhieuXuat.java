package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Phiếu xuất kho hàng hoá.
 */
public class PhieuXuat extends PhieuKho {
    private final double giaVonXuat;

    public PhieuXuat(String maPhieu, String maSku, int soLuong, double giaVonXuat, LocalDateTime thoiGianGiaoDich, String ghiChu) {
        super(maPhieu, maSku, soLuong, thoiGianGiaoDich, LoaiGiaoDich.XUAT, ghiChu);
        this.giaVonXuat = giaVonXuat;
    }

    public double layGiaVonXuat() {
        return giaVonXuat;
    }

    @Override
    public double layGiaTriGiaoDich() {
        return giaVonXuat;
    }

    @Override
    public String toString() {
        DateTimeFormatter dinhDang = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        return String.format("[XUẤT | Mã: %s | SKU: %-8s | SL: %4d | Giá vốn: %,.0f VNĐ | %s | %s]",
                maPhieu, maSku, soLuong, giaVonXuat, thoiGianGiaoDich.format(dinhDang), ghiChu);
    }
}
