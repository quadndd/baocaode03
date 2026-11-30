package model;

/**
 * Đại diện cho một dòng trong báo cáo Nhập - Xuất - Tồn theo tháng.
 */
public class DongBaoCao {
    private final String maSku;
    private final String tenHang;
    private final int tongNhap;
    private final int tongXuat;
    private final int tonHienTai;
    private final double giaTriTonHienTai;

    public DongBaoCao(String maSku, String tenHang, int tongNhap, int tongXuat, int tonHienTai, double giaTriTonHienTai) {
        this.maSku = maSku;
        this.tenHang = tenHang;
        this.tongNhap = tongNhap;
        this.tongXuat = tongXuat;
        this.tonHienTai = tonHienTai;
        this.giaTriTonHienTai = giaTriTonHienTai;
    }

    public String layMaSku() {
        return maSku;
    }

    public String layTenHang() {
        return tenHang;
    }

    public int layTongNhap() {
        return tongNhap;
    }

    public int layTongXuat() {
        return tongXuat;
    }

    public int layTonHienTai() {
        return tonHienTai;
    }

    public double layGiaTriTonHienTai() {
        return giaTriTonHienTai;
    }

    @Override
    public String toString() {
        return String.format("| %-8s | %-20s | Nhập: %5d | Xuất: %5d | Tồn: %5d | Giá trị: %,12.0f VNĐ |",
                maSku, tenHang, tongNhap, tongXuat, tonHienTai, giaTriTonHienTai);
    }
}
