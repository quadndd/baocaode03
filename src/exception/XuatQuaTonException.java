package exception;

/**
 * Ngoại lệ tuỳ biến ném ra khi số lượng hàng yêu cầu xuất vượt quá số lượng tồn hiện có trong kho.
 */
public class XuatQuaTonException extends Exception {
    private final String maSku;
    private final int soLuongYeuCau;
    private final int soLuongTonHienTai;

    public XuatQuaTonException(String maSku, int soLuongYeuCau, int soLuongTonHienTai) {
        super(String.format("Lỗi xuất quá tồn kho đối với SKU [%s]: Yêu cầu xuất %d nhưng trong kho chỉ còn %d!",
                maSku, soLuongYeuCau, soLuongTonHienTai));
        this.maSku = maSku;
        this.soLuongYeuCau = soLuongYeuCau;
        this.soLuongTonHienTai = soLuongTonHienTai;
    }

    public String layMaSku() {
        return maSku;
    }

    public int laySoLuongYeuCau() {
        return soLuongYeuCau;
    }

    public int laySoLuongTonHienTai() {
        return soLuongTonHienTai;
    }
}
