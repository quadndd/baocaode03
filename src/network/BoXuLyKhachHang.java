package network;

import exception.XuatQuaTonException;
import model.DongBaoCao;
import model.LoHang;
import model.MatHang;
import model.PhieuNhap;
import model.PhieuXuat;
import service.KhoHang;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Xử lý phiên làm việc với từng Client kết nối đến Máy chủ kho qua TCP Socket.
 * Hỗ trợ các lệnh: NHAP, XUAT, TON, TIM, BAOCAO, TROGIUP, THOAT.
 */
public class BoXuLyKhachHang implements Runnable {
    private final Socket ketNoiSocket;
    private final KhoHang khoHang;
    private final String tenKhach;

    public BoXuLyKhachHang(Socket socket, KhoHang khoHang, int maKhach) {
        this.ketNoiSocket = socket;
        this.khoHang = khoHang;
        this.tenKhach = "Khach-" + maKhach + " (" + socket.getRemoteSocketAddress() + ")";
    }

    @Override
    public void run() {
        System.out.println("[KẾT NỐI MỚI] " + tenKhach + " đã kết nối vào máy chủ.");
        try (
            BufferedReader boDoc = new BufferedReader(
                    new InputStreamReader(ketNoiSocket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter boGhi = new PrintWriter(
                    new OutputStreamWriter(ketNoiSocket.getOutputStream(), StandardCharsets.UTF_8), true)
        ) {
            // Gửi thông điệp chào mừng
            boGhi.println("=== CHÀO MỪNG ĐẾN HỆ THỐNG QUẢN LÝ KHO HÀNG (Đ03) ===");
            boGhi.println("Các lệnh hỗ trợ: NHAP, XUAT, TON, TIM, BAOCAO, TROGIUP, THOAT");
            boGhi.println("Nhập TROGIUP để xem chi tiết cú pháp.");
            boGhi.println("---END---");

            String dongYeuCau;
            while ((dongYeuCau = boDoc.readLine()) != null) {
                dongYeuCau = dongYeuCau.trim();
                if (dongYeuCau.isEmpty()) {
                    continue;
                }

                System.out.println("[" + tenKhach + "] Lệnh nhận được: " + dongYeuCau);

                if (dongYeuCau.equalsIgnoreCase("THOAT") || dongYeuCau.equalsIgnoreCase("QUIT")) {
                    boGhi.println("Tạm biệt! Đã ngắt kết nối.");
                    boGhi.println("---END---");
                    break;
                }

                String phanHoi = xuLyYeuCau(dongYeuCau);
                boGhi.println(phanHoi);
                boGhi.println("---END---"); // Ký hiệu báo kết thúc phản hồi cho Client
            }
        } catch (IOException e) {
            System.err.println("[" + tenKhach + "] Lỗi đường truyền: " + e.getMessage());
        } finally {
            dongKetNoi();
            System.out.println("[NGẮT KẾT NỐI] " + tenKhach + " đã rời khỏi máy chủ.");
        }
    }

    /**
     * Phân tích và điều hướng xử lý các lệnh từ người dùng.
     */
    public String xuLyYeuCau(String dongYeuCau) {
        String[] cacPhan = dongYeuCau.split("\\s+");
        String lenh = cacPhan[0].toUpperCase();

        try {
            switch (lenh) {
                case "NHAP":
                    return xuLyLenhNhap(cacPhan);
                case "XUAT":
                    return xuLyLenhXuat(cacPhan);
                case "TON":
                    return xuLyLenhTon(cacPhan);
                case "TIM":
                    return xuLyLenhTim(cacPhan, dongYeuCau);
                case "BAOCAO":
                    return xuLyLenhBaoCao(cacPhan);
                case "TROGIUP":
                case "HELP":
                    return layHuongDanSuDung();
                default:
                    return "LỖI: Lệnh không hợp lệ! Nhập 'TROGIUP' để xem danh sách lệnh.";
            }
        } catch (XuatQuaTonException e) {
            return "[NGOẠI LỆ XUẤT QUÁ TỒN] " + e.getMessage();
        } catch (IllegalArgumentException e) {
            return "LỖI THAM SỐ: " + e.getMessage();
        } catch (Exception e) {
            return "LỖI HỆ THỐNG: " + e.getMessage();
        }
    }

    /**
     * Cú pháp: NHAP <sku> <soLuong> <donGia> [ghiChu]
     * Ví dụ: NHAP SKU001 10 360000 Nhap bo sung
     */
    public String xuLyLenhNhap(String[] thamSo) {
        if (thamSo.length < 4) {
            return "LỖI CÚ PHÁP: Cần 'NHAP <sku> <soLuong> <donGia> [ghiChu]'";
        }

        String maSku = thamSo[1].toUpperCase();
        int soLuong;
        double donGia;

        try {
            soLuong = Integer.parseInt(thamSo[2]);
            donGia = Double.parseDouble(thamSo[3]);
        } catch (NumberFormatException e) {
            return "LỖI: Số lượng và đơn giá phải là số hợp lệ!";
        }

        StringBuilder ghiChu = new StringBuilder();
        for (int i = 4; i < thamSo.length; i++) {
            ghiChu.append(thamSo[i]).append(" ");
        }
        String chuoiGhiChu = ghiChu.toString().trim();
        if (chuoiGhiChu.isEmpty()) {
            chuoiGhiChu = "Nhập qua mạng TCP";
        }

        PhieuNhap phieuNhap = khoHang.nhapKho(maSku, soLuong, donGia, chuoiGhiChu);
        MatHang mh = khoHang.timMatHangTheoSku(maSku);

        return String.format("THÀNH CÔNG [NHẬP KHO]:\n" +
                        "  + Mã phiếu: %s\n" +
                        "  + Mặt hàng: [%s] %s\n" +
                        "  + Số lượng nhập: %d\n" +
                        "  + Đơn giá nhập: %,.0f VNĐ\n" +
                        "  + Tổng tiền lô: %,.0f VNĐ\n" +
                        "  + Tồn hiện tại: %d\n" +
                        "  + Tổng giá trị tồn FIFO hiện tại: %,.0f VNĐ",
                phieuNhap.layMaPhieu(), mh.layMaSku(), mh.layTenHang(),
                soLuong, donGia, phieuNhap.layGiaTriGiaoDich(),
                mh.laySoLuongTon(), mh.tinhGiaTriTonFifo());
    }

    /**
     * Cú pháp: XUAT <sku> <soLuong> [ghiChu]
     * Ví dụ: XUAT SKU001 5 Xuat ban cho khach
     */
    public String xuLyLenhXuat(String[] thamSo) throws XuatQuaTonException {
        if (thamSo.length < 3) {
            return "LỖI CÚ PHÁP: Cần 'XUAT <sku> <soLuong> [ghiChu]'";
        }

        String maSku = thamSo[1].toUpperCase();
        int soLuong;

        try {
            soLuong = Integer.parseInt(thamSo[2]);
        } catch (NumberFormatException e) {
            return "LỖI: Số lượng xuất phải là số nguyên!";
        }

        StringBuilder ghiChu = new StringBuilder();
        for (int i = 3; i < thamSo.length; i++) {
            ghiChu.append(thamSo[i]).append(" ");
        }
        String chuoiGhiChu = ghiChu.toString().trim();
        if (chuoiGhiChu.isEmpty()) {
            chuoiGhiChu = "Xuất qua mạng TCP";
        }

        PhieuXuat phieuXuat = khoHang.xuatKho(maSku, soLuong, chuoiGhiChu);
        MatHang mh = khoHang.timMatHangTheoSku(maSku);

        return String.format("THÀNH CÔNG [XUẤT KHO]:\n" +
                        "  + Mã phiếu: %s\n" +
                        "  + Mặt hàng: [%s] %s\n" +
                        "  + Số lượng xuất: %d\n" +
                        "  + Giá vốn xuất (FIFO): %,.0f VNĐ\n" +
                        "  + Tồn còn lại: %d\n" +
                        "  + Giá trị tồn FIFO còn lại: %,.0f VNĐ",
                phieuXuat.layMaPhieu(), mh.layMaSku(), mh.layTenHang(),
                soLuong, phieuXuat.layGiaVonXuat(),
                mh.laySoLuongTon(), mh.tinhGiaTriTonFifo());
    }

    /**
     * Cú pháp: TON hoặc TON <sku>
     */
    public String xuLyLenhTon(String[] thamSo) {
        if (thamSo.length >= 2 && !thamSo[1].equalsIgnoreCase("ALL")) {
            String maSku = thamSo[1].toUpperCase();
            MatHang mh = khoHang.timMatHangTheoSku(maSku);
            if (mh == null) {
                return "LỖI: Không tìm thấy mặt hàng với SKU: " + maSku;
            }

            StringBuilder sb = new StringBuilder();
            sb.append("=== THÔNG TIN CHI TIẾT TỒN KHO & ĐỊNH GIÁ FIFO ===\n");
            sb.append(String.format("Mã SKU         : %s\n", mh.layMaSku()));
            sb.append(String.format("Tên mặt hàng   : %s\n", mh.layTenHang()));
            sb.append(String.format("Đơn vị tính    : %s\n", mh.layDonViTinh()));
            sb.append(String.format("Số lượng tồn   : %d\n", mh.laySoLuongTon()));
            sb.append(String.format("Mức tối thiểu  : %d\n", mh.layMucTonToiThieu()));
            sb.append(String.format("Tổng giá trị   : %,.0f VNĐ\n", mh.tinhGiaTriTonFifo()));
            sb.append("Các lô hàng nhập hiện còn trong Deque (theo thứ tự FIFO):\n");

            List<LoHang> dsLo = mh.layDanhSachLoHang();
            if (dsLo.isEmpty()) {
                sb.append("  (Hiện không còn lô hàng nào trong kho)\n");
            } else {
                for (int i = 0; i < dsLo.size(); i++) {
                    sb.append("  [").append(i + 1).append("] ").append(dsLo.get(i).toString()).append("\n");
                }
            }
            return sb.toString();
        } else {
            // Xem tồn toàn bộ kho
            List<MatHang> ds = khoHang.layTatCaMatHang();
            StringBuilder sb = new StringBuilder();
            sb.append("=== BẢNG TỔNG QUAN TỒN KHO HIỆN TẠI ===\n");
            sb.append(String.format("| %-8s | %-22s | %-5s | %-8s | %-12s | %-16s |\n",
                    "MÃ SKU", "TÊN MẶT HÀNG", "ĐVT", "SỐ TỒN", "MỨC TỐI THIỂU", "GIÁ TRỊ FIFO (VNĐ)"));
            sb.append("--------------------------------------------------------------------------------------\n");

            for (MatHang mh : ds) {
                String canhBao = mh.kiemTraDuoiMucToiThieu() ? " (! CẢNH BÁO)" : "";
                sb.append(String.format("| %-8s | %-22s | %-5s | %8d | %13d | %,16.0f |%s\n",
                        mh.layMaSku(), mh.layTenHang(), mh.layDonViTinh(),
                        mh.laySoLuongTon(), mh.layMucTonToiThieu(), mh.tinhGiaTriTonFifo(), canhBao));
            }

            sb.append("--------------------------------------------------------------------------------------\n");
            sb.append(String.format("Tổng số mặt hàng: %d | Tổng số lượng tồn: %d | Tổng giá trị kho: %,.0f VNĐ\n",
                    ds.size(), khoHang.tinhTongSoLuongTon(), khoHang.tinhTongGiaTriKhoHang()));
            return sb.toString();
        }
    }

    /**
     * Cú pháp: TIM <từ khoá>
     */
    public String xuLyLenhTim(String[] thamSo, String dongGoc) {
        if (thamSo.length < 2) {
            return "LỖI CÚ PHÁP: Cần 'TIM <từ khoá>'";
        }
        String tuKhoa = dongGoc.substring(dongGoc.indexOf(' ') + 1).trim();
        List<MatHang> ketQua = khoHang.timKiemTheoTen(tuKhoa);

        if (ketQua.isEmpty()) {
            return "Không tìm thấy mặt hàng nào có tên chứa từ khoá: '" + tuKhoa + "'";
        }

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Tìm thấy %d mặt hàng phù hợp với từ khoá '%s':\n", ketQua.size(), tuKhoa));
        for (MatHang mh : ketQua) {
            sb.append("  + ").append(mh.toString()).append("\n");
        }
        return sb.toString();
    }

    /**
     * Cú pháp: BAOCAO <thang> <nam>
     */
    public String xuLyLenhBaoCao(String[] thamSo) {
        if (thamSo.length < 3) {
            return "LỖI CÚ PHÁP: Cần 'BAOCAO <thang> <nam>' (Ví dụ: BAOCAO 11 2026)";
        }

        int thang, nam;
        try {
            thang = Integer.parseInt(thamSo[1]);
            nam = Integer.parseInt(thamSo[2]);
        } catch (NumberFormatException e) {
            return "LỖI: Tháng và năm phải là số nguyên!";
        }

        if (thang < 1 || thang > 12) {
            return "LỖI: Tháng phải nằm trong khoảng từ 1 đến 12!";
        }

        List<DongBaoCao> dsBaoCao = khoHang.layBaoCaoNhapXuatTon(thang, nam);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("=== BÁO CÁO NHẬP - XUẤT - TỒN THÁNG %02d/%d ===\n", thang, nam));
        sb.append(String.format("| %-8s | %-22s | %-10s | %-10s | %-8s | %-16s |\n",
                "MÃ SKU", "TÊN MẶT HÀNG", "TỔNG NHẬP", "TỔNG XUẤT", "TỒN KHO", "GIÁ TRỊ TỒN (VNĐ)"));
        sb.append("------------------------------------------------------------------------------------------\n");

        int tongNhapTatCa = 0;
        int tongXuatTatCa = 0;
        int tongTonTatCa = 0;
        double tongGiaTriTatCa = 0.0;

        for (DongBaoCao r : dsBaoCao) {
            sb.append(String.format("| %-8s | %-22s | %10d | %10d | %8d | %,16.0f |\n",
                    r.layMaSku(), r.layTenHang(), r.layTongNhap(), r.layTongXuat(), r.layTonHienTai(), r.layGiaTriTonHienTai()));
            tongNhapTatCa += r.layTongNhap();
            tongXuatTatCa += r.layTongXuat();
            tongTonTatCa += r.layTonHienTai();
            tongGiaTriTatCa += r.layGiaTriTonHienTai();
        }

        sb.append("------------------------------------------------------------------------------------------\n");
        sb.append(String.format("TỔNG CỘNG: Nhập = %d | Xuất = %d | Tồn = %d | Tổng giá trị kho = %,.0f VNĐ\n",
                tongNhapTatCa, tongXuatTatCa, tongTonTatCa, tongGiaTriTatCa));
        return sb.toString();
    }

    /**
     * Hướng dẫn sử dụng các lệnh của hệ thống.
     */
    public String layHuongDanSuDung() {
        return "=== DANH SÁCH CÁC LỆNH HỖ TRỢ ===\n" +
                "  1. NHAP <sku> <soLuong> <donGia> [ghiChu]\n" +
                "     Ví dụ: NHAP SKU001 20 350000 Nhap lo moi\n" +
                "  2. XUAT <sku> <soLuong> [ghiChu]\n" +
                "     Ví dụ: XUAT SKU001 10 Xuat cho dai ly\n" +
                "  3. TON [sku]\n" +
                "     Ví dụ: TON (xem tất cả) hoặc TON SKU001 (xem chi tiết FIFO)\n" +
                "  4. TIM <từ khoá>\n" +
                "     Ví dụ: TIM bàn phím\n" +
                "  5. BAOCAO <thang> <nam>\n" +
                "     Ví dụ: BAOCAO 11 2026\n" +
                "  6. TROGIUP: Xem trợ giúp cú pháp\n" +
                "  7. THOAT / QUIT: Ngắt kết nối khỏi máy chủ";
    }

    /**
     * Đóng an toàn kết nối Socket.
     */
    public void dongKetNoi() {
        try {
            if (ketNoiSocket != null && !ketNoiSocket.isClosed()) {
                ketNoiSocket.close();
            }
        } catch (IOException e) {
            // Đã ngắt
        }
    }
}
