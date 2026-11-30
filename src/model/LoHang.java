package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Đại diện cho một lô hàng nhập kho, dùng cho thuật toán định giá tồn kho FIFO.
 */
public class LoHang {
    private final String maLo;
    private final int soLuongBanDau;
    private int soLuongConLai;
    private final double donGiaNhap;
    private final LocalDateTime thoiGianNhap;

    public LoHang(String maLo, int soLuong, double donGiaNhap, LocalDateTime thoiGianNhap) {
        this.maLo = maLo;
        this.soLuongBanDau = soLuong;
        this.soLuongConLai = soLuong;
        this.donGiaNhap = donGiaNhap;
        this.thoiGianNhap = thoiGianNhap;
    }

    public String layMaLo() {
        return maLo;
    }

    public int laySoLuongBanDau() {
        return soLuongBanDau;
    }

    public int laySoLuongConLai() {
        return soLuongConLai;
    }

    public double layDonGiaNhap() {
        return donGiaNhap;
    }

    public LocalDateTime layThoiGianNhap() {
        return thoiGianNhap;
    }

    public void giamSoLuong(int soLuongGiam) {
        if (soLuongGiam > this.soLuongConLai) {
            throw new IllegalArgumentException("Số lượng giảm vượt quá số lượng còn lại trong lô!");
        }
        this.soLuongConLai -= soLuongGiam;
    }

    public double tinhGiaTriConLai() {
        return this.soLuongConLai * this.donGiaNhap;
    }

    @Override
    public String toString() {
        DateTimeFormatter dinhDang = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        return String.format("[Lô %s | Còn: %d/%d | Giá nhập: %,.0f VNĐ | Ngày: %s]",
                maLo, soLuongConLai, soLuongBanDau, donGiaNhap, thoiGianNhap.format(dinhDang));
    }
}
