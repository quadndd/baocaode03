package model;

import exception.XuatQuaTonException;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Đại diện cho một mặt hàng theo mã SKU trong kho.
 * Hỗ trợ định giá tồn kho FIFO bằng Deque các lô hàng nhập.
 */
public class MatHang {
    private final String maSku;
    private final String tenHang;
    private final String donViTinh;
    private int mucTonToiThieu;

    // Cấu trúc Deque lưu trữ các lô hàng nhập để xử lý FIFO (First-In, First-Out)
    private final Deque<LoHang> cacLoHang;

    public MatHang(String maSku, String tenHang, String donViTinh, int mucTonToiThieu) {
        this.maSku = maSku;
        this.tenHang = tenHang;
        this.donViTinh = donViTinh;
        this.mucTonToiThieu = mucTonToiThieu;
        this.cacLoHang = new ArrayDeque<>();
    }

    public String layMaSku() {
        return maSku;
    }

    public String layTenHang() {
        return tenHang;
    }

    public String layDonViTinh() {
        return donViTinh;
    }

    public int layMucTonToiThieu() {
        return mucTonToiThieu;
    }

    public void capNhatMucTonToiThieu(int mucTonMoi) {
        this.mucTonToiThieu = mucTonMoi;
    }

    /**
     * Lấy tổng số lượng tồn kho hiện tại (tính tổng từ các lô hàng trong Deque).
     */
    public synchronized int laySoLuongTon() {
        return cacLoHang.stream().mapToInt(LoHang::laySoLuongConLai).sum();
    }

    /**
     * Nhập thêm một lô hàng mới vào cuối Deque (FIFO).
     */
    public synchronized void themLoHang(LoHang loHang) {
        cacLoHang.addLast(loHang);
    }

    /**
     * Xuất hàng theo phương pháp FIFO từ Deque.
     * Lấy từ lô đầu tiên (peekFirst/pollFirst).
     * @param soLuongCanXuat số lượng muốn xuất
     * @return Tổng giá vốn của số hàng vừa xuất (theo giá các lô nhập tương ứng)
     * @throws XuatQuaTonException ném ra nếu tồn kho không đủ
     */
    public synchronized double xuatHangFifo(int soLuongCanXuat) throws XuatQuaTonException {
        int tongTon = laySoLuongTon();
        if (soLuongCanXuat > tongTon) {
            throw new XuatQuaTonException(maSku, soLuongCanXuat, tongTon);
        }

        double tongGiaVonXuat = 0.0;
        int soLuongConPhaiTru = soLuongCanXuat;

        while (soLuongConPhaiTru > 0 && !cacLoHang.isEmpty()) {
            LoHang loDauTien = cacLoHang.peekFirst();
            if (loDauTien == null) {
                break;
            }

            int coTheLayTuLo = loDauTien.laySoLuongConLai();
            if (coTheLayTuLo <= soLuongConPhaiTru) {
                // Xuất hết cả lô này và loại khỏi hàng đợi
                cacLoHang.pollFirst();
                tongGiaVonXuat += coTheLayTuLo * loDauTien.layDonGiaNhap();
                soLuongConPhaiTru -= coTheLayTuLo;
            } else {
                // Chỉ lấy một phần của lô này, lô vẫn còn hàng
                loDauTien.giamSoLuong(soLuongConPhaiTru);
                tongGiaVonXuat += soLuongConPhaiTru * loDauTien.layDonGiaNhap();
                soLuongConPhaiTru = 0;
            }
        }

        return tongGiaVonXuat;
    }

    /**
     * Tính tổng giá trị tồn kho hiện tại theo phương pháp FIFO (tổng giá trị các lô còn tồn).
     */
    public synchronized double tinhGiaTriTonFifo() {
        return cacLoHang.stream().mapToDouble(LoHang::tinhGiaTriConLai).sum();
    }

    /**
     * Kiểm tra xem tồn kho hiện tại có đang thấp hơn hoặc bằng mức tối thiểu không.
     */
    public synchronized boolean kiemTraDuoiMucToiThieu() {
        return laySoLuongTon() <= mucTonToiThieu;
    }

    /**
     * Lấy danh sách các lô hàng hiện tại để hiển thị chi tiết.
     */
    public synchronized List<LoHang> layDanhSachLoHang() {
        return new ArrayList<>(cacLoHang);
    }

    @Override
    public synchronized String toString() {
        return String.format("[SKU: %-8s | Tên: %-20s | ĐVT: %-5s | Tồn: %4d | Tối thiểu: %3d | Giá trị FIFO: %,.0f VNĐ]",
                maSku, tenHang, donViTinh, laySoLuongTon(), mucTonToiThieu, tinhGiaTriTonFifo());
    }
}
