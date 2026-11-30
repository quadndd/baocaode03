package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Lớp trừu tượng đại diện cho một chứng từ kho (Phiếu nhập hoặc Phiếu xuất).
 */
public abstract class PhieuKho {
    protected final String maPhieu;
    protected final String maSku;
    protected final int soLuong;
    protected final LocalDateTime thoiGianGiaoDich;
    protected final LoaiGiaoDich loaiGiaoDich;
    protected final String ghiChu;

    public PhieuKho(String maPhieu, String maSku, int soLuong, LocalDateTime thoiGianGiaoDich, LoaiGiaoDich loaiGiaoDich, String ghiChu) {
        this.maPhieu = maPhieu;
        this.maSku = maSku;
        this.soLuong = soLuong;
        this.thoiGianGiaoDich = thoiGianGiaoDich;
        this.loaiGiaoDich = loaiGiaoDich;
        this.ghiChu = ghiChu;
    }

    public String layMaPhieu() {
        return maPhieu;
    }

    public String layMaSku() {
        return maSku;
    }

    public int laySoLuong() {
        return soLuong;
    }

    public LocalDateTime layThoiGianGiaoDich() {
        return thoiGianGiaoDich;
    }

    public LocalDate layNgayGiaoDich() {
        return thoiGianGiaoDich.toLocalDate();
    }

    public LoaiGiaoDich layLoaiGiaoDich() {
        return loaiGiaoDich;
    }

    public String layGhiChu() {
        return ghiChu;
    }

    public abstract double layGiaTriGiaoDich();
}
