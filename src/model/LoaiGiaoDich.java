package model;

/**
 * Loại giao dịch kho: NHAP (Phiếu nhập) hoặc XUAT (Phiếu xuất).
 */
public enum LoaiGiaoDich {
    NHAP("Nhập kho"),
    XUAT("Xuất kho");

    private final String moTa;

    LoaiGiaoDich(String moTa) {
        this.moTa = moTa;
    }

    public String layMoTa() {
        return moTa;
    }
}
