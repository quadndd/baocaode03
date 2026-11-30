package service;

import exception.XuatQuaTonException;
import model.*;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Lớp nghiệp vụ chính quản lý kho hàng:
 * - HashMap lưu trữ danh mục mặt hàng theo SKU.
 * - TreeMap lưu trữ lịch sử phiếu nhập/xuất theo ngày giao dịch (tự động sắp xếp thời gian).
 * - Deque trong từng mặt hàng để định giá FIFO.
 * - synchronized trên đối tượng mặt hàng và kho để đảm bảo đồng thời an toàn.
 * - ScheduledExecutorService chạy nền định kỳ quét tồn kho dưới mức tối thiểu và ghi cảnh báo.
 * - Streams API thực hiện tra cứu gần đúng, lọc, tính tổng và lập báo cáo tháng.
 */
public class KhoHang {
    // 1. HashMap theo SKU: tra cứu mặt hàng O(1)
    private final Map<String, MatHang> danhSachMatHang;

    // 2. TreeMap theo ngày: tự sắp xếp phiếu nhập/xuất theo thứ tự ngày tăng dần
    private final TreeMap<LocalDate, List<PhieuKho>> soGiaoDichTheoNgay;

    // Bộ lập lịch chạy luồng nền kiểm tra cảnh báo tồn định kỳ
    private final ScheduledExecutorService boLapLich;

    // Bộ sinh mã phiếu tự tăng
    private final AtomicInteger boDemPhieuNhap = new AtomicInteger(1000);
    private final AtomicInteger boDemPhieuXuat = new AtomicInteger(2000);
    private final AtomicInteger boDemLoHang = new AtomicInteger(5000);

    // Tệp nhật ký ghi cảnh báo tồn kho
    private static final String TEP_CANH_BAO = "canh_bao_ton_kho.log";

    public KhoHang() {
        this.danhSachMatHang = new HashMap<>();
        this.soGiaoDichTheoNgay = new TreeMap<>();
        this.boLapLich = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Luong-Kiem-Tra-Ton-Kho");
            t.setDaemon(true); // Luồng daemon không chặn tắt ứng dụng
            return t;
        });

        khoiTaoDuLieuMau();
    }

    /**
     * Khởi tạo một số mặt hàng và lô hàng mẫu để tiện kiểm thử hệ thống.
     */
    public void khoiTaoDuLieuMau() {
        MatHang mh1 = new MatHang("SKU001", "Chuột Logitech G102", "Cái", 10);
        MatHang mh2 = new MatHang("SKU002", "Bàn phím cơ Akko", "Cái", 5);
        MatHang mh3 = new MatHang("SKU003", "Màn hình Dell 24 inch", "Cái", 3);
        MatHang mh4 = new MatHang("SKU004", "Tai nghe Sony WH1000", "Cái", 4);
        MatHang mh5 = new MatHang("SKU005", "Cáp sạc Type-C Anker", "Sợi", 15);

        themMatHang(mh1);
        themMatHang(mh2);
        themMatHang(mh3);
        themMatHang(mh4);
        themMatHang(mh5);

        // Nhập lô hàng ban đầu với các mức giá khác nhau để kiểm nghiệm FIFO
        try {
            nhapKho("SKU001", 15, 350000, "Lô nhập đầu tháng", LocalDateTime.now().minusDays(5));
            nhapKho("SKU001", 10, 380000, "Lô nhập bổ sung", LocalDateTime.now().minusDays(2));

            nhapKho("SKU002", 8, 850000, "Lô phím Akko đợt 1", LocalDateTime.now().minusDays(4));
            nhapKho("SKU003", 4, 3200000, "Lô màn Dell đợt 1", LocalDateTime.now().minusDays(3));
            nhapKho("SKU004", 2, 5500000, "Lô tai nghe đợt 1 (gần mức tối thiểu)", LocalDateTime.now().minusDays(1));
            nhapKho("SKU005", 25, 120000, "Lô cáp sạc đợt 1", LocalDateTime.now().minusDays(6));
        } catch (Exception e) {
            System.err.println("Lỗi khởi tạo dữ liệu mẫu: " + e.getMessage());
        }
    }

    /**
     * Thêm mới một mặt hàng vào danh mục quản lý (HashMap theo SKU).
     */
    public synchronized boolean themMatHang(MatHang matHang) {
        if (matHang == null || matHang.layMaSku() == null) {
            return false;
        }
        if (danhSachMatHang.containsKey(matHang.layMaSku())) {
            return false;
        }
        danhSachMatHang.put(matHang.layMaSku(), matHang);
        return true;
    }

    /**
     * Tra cứu mặt hàng theo mã SKU từ HashMap.
     */
    public synchronized MatHang timMatHangTheoSku(String maSku) {
        if (maSku == null) return null;
        return danhSachMatHang.get(maSku.trim().toUpperCase());
    }

    /**
     * Tìm kiếm danh sách mặt hàng theo tên gần đúng sử dụng Java Streams API.
     */
    public List<MatHang> timKiemTheoTen(String tuKhoa) {
        if (tuKhoa == null || tuKhoa.trim().isEmpty()) {
            return layTatCaMatHang();
        }
        String tuKhoaThuong = tuKhoa.trim().toLowerCase();

        synchronized (this) {
            return danhSachMatHang.values().stream()
                    .filter(m -> m.layTenHang().toLowerCase().contains(tuKhoaThuong))
                    .collect(Collectors.toList());
        }
    }

    /**
     * Lấy toàn bộ danh sách mặt hàng hiện có.
     */
    public synchronized List<MatHang> layTatCaMatHang() {
        return new ArrayList<>(danhSachMatHang.values());
    }

    /**
     * Nhập kho một mặt hàng:
     * - Tạo lô hàng mới và đưa vào cuối Deque (FIFO).
     * - Cập nhật đồng thời an toàn bằng synchronized trên đối tượng mặt hàng.
     * - Ghi nhận phiếu nhập vào TreeMap theo ngày.
     */
    public PhieuNhap nhapKho(String maSku, int soLuong, double donGia, String ghiChu) {
        return nhapKho(maSku, soLuong, donGia, ghiChu, LocalDateTime.now());
    }

    public PhieuNhap nhapKho(String maSku, int soLuong, double donGia, String ghiChu, LocalDateTime thoiGian) {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng nhập phải lớn hơn 0!");
        }
        if (donGia < 0) {
            throw new IllegalArgumentException("Đơn giá nhập không được âm!");
        }

        MatHang matHang = timMatHangTheoSku(maSku);
        if (matHang == null) {
            throw new IllegalArgumentException("Không tìm thấy mặt hàng có mã SKU: " + maSku);
        }

        PhieuNhap phieuNhap;
        // Đồng bộ hoá trên đối tượng mặt hàng cụ thể để không chặn các SKU khác
        synchronized (matHang) {
            String maLo = "LO-" + matHang.layMaSku() + "-" + boDemLoHang.incrementAndGet();
            LoHang loHangMoi = new LoHang(maLo, soLuong, donGia, thoiGian);
            matHang.themLoHang(loHangMoi);

            String maPhieu = "PN-" + boDemPhieuNhap.incrementAndGet();
            phieuNhap = new PhieuNhap(maPhieu, matHang.layMaSku(), soLuong, donGia, thoiGian, ghiChu);
        }

        // Lưu phiếu vào TreeMap theo ngày
        luuPhieuKhoVaoTreeMap(phieuNhap);

        return phieuNhap;
    }

    /**
     * Xuất kho một mặt hàng:
     * - Xuất hàng theo thuật toán FIFO từ Deque của mặt hàng.
     * - Đồng bộ hoá an toàn bằng synchronized trên mặt hàng để tránh tranh chấp số lượng tồn.
     * - Ném ra ngoại lệ tuỳ biến XuatQuaTonException nếu số lượng yêu cầu vượt quá tồn hiện có.
     * - Ghi nhận phiếu xuất vào TreeMap theo ngày.
     */
    public PhieuXuat xuatKho(String maSku, int soLuong, String ghiChu) throws XuatQuaTonException {
        return xuatKho(maSku, soLuong, ghiChu, LocalDateTime.now());
    }

    public PhieuXuat xuatKho(String maSku, int soLuong, String ghiChu, LocalDateTime thoiGian) throws XuatQuaTonException {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng xuất phải lớn hơn 0!");
        }

        MatHang matHang = timMatHangTheoSku(maSku);
        if (matHang == null) {
            throw new IllegalArgumentException("Không tìm thấy mặt hàng có mã SKU: " + maSku);
        }

        PhieuXuat phieuXuat;
        // Đồng bộ hoá critical section trên mặt hàng để kiểm tra và trừ tồn đúng đắn
        synchronized (matHang) {
            // Hàm xuatHangFifo sẽ kiểm tra và ném XuatQuaTonException nếu tồn không đủ
            double giaVonXuat = matHang.xuatHangFifo(soLuong);

            String maPhieu = "PX-" + boDemPhieuXuat.incrementAndGet();
            phieuXuat = new PhieuXuat(maPhieu, matHang.layMaSku(), soLuong, giaVonXuat, thoiGian, ghiChu);
        }

        // Lưu phiếu vào TreeMap theo ngày
        luuPhieuKhoVaoTreeMap(phieuXuat);

        return phieuXuat;
    }

    /**
     * Lưu trữ phiếu giao dịch vào TreeMap sắp xếp theo ngày.
     */
    private synchronized void luuPhieuKhoVaoTreeMap(PhieuKho phieuKho) {
        LocalDate ngayGiaoDich = phieuKho.layNgayGiaoDich();
        soGiaoDichTheoNgay.computeIfAbsent(ngayGiaoDich, k -> new ArrayList<>()).add(phieuKho);
    }

    /**
     * Lấy toàn bộ lịch sử phiếu giao dịch theo ngày (TreeMap).
     */
    public synchronized TreeMap<LocalDate, List<PhieuKho>> laySoGiaoDichTheoNgay() {
        return new TreeMap<>(soGiaoDichTheoNgay);
    }

    /**
     * Báo cáo nhập xuất tồn theo tháng sử dụng Java Streams API.
     * @param thang Tháng cần báo cáo (1 - 12)
     * @param nam Năm cần báo cáo
     */
    public synchronized List<DongBaoCao> layBaoCaoNhapXuatTon(int thang, int nam) {
        // Lọc tất cả các phiếu giao dịch trong tháng/năm chỉ định bằng Stream
        List<PhieuKho> danhSachPhieuTrongThang = soGiaoDichTheoNgay.entrySet().stream()
                .filter(entry -> entry.getKey().getYear() == nam && entry.getKey().getMonthValue() == thang)
                .flatMap(entry -> entry.getValue().stream())
                .collect(Collectors.toList());

        // Gom nhóm tính tổng nhập theo SKU bằng Streams
        Map<String, Integer> tongNhapTheoSku = danhSachPhieuTrongThang.stream()
                .filter(p -> p.layLoaiGiaoDich() == LoaiGiaoDich.NHAP)
                .collect(Collectors.groupingBy(PhieuKho::layMaSku, Collectors.summingInt(PhieuKho::laySoLuong)));

        // Gom nhóm tính tổng xuất theo SKU bằng Streams
        Map<String, Integer> tongXuatTheoSku = danhSachPhieuTrongThang.stream()
                .filter(p -> p.layLoaiGiaoDich() == LoaiGiaoDich.XUAT)
                .collect(Collectors.groupingBy(PhieuKho::layMaSku, Collectors.summingInt(PhieuKho::laySoLuong)));

        // Tạo danh sách dòng báo cáo cho từng mặt hàng
        return danhSachMatHang.values().stream()
                .map(mh -> {
                    String sku = mh.layMaSku();
                    int nhap = tongNhapTheoSku.getOrDefault(sku, 0);
                    int xuat = tongXuatTheoSku.getOrDefault(sku, 0);
                    int ton = mh.laySoLuongTon();
                    double giaTriTon = mh.tinhGiaTriTonFifo();
                    return new DongBaoCao(sku, mh.layTenHang(), nhap, xuat, ton, giaTriTon);
                })
                .sorted(Comparator.comparing(DongBaoCao::layMaSku))
                .collect(Collectors.toList());
    }

    /**
     * Tính tổng giá trị toàn bộ kho hàng theo FIFO sử dụng Streams API.
     */
    public synchronized double tinhTongGiaTriKhoHang() {
        return danhSachMatHang.values().stream()
                .mapToDouble(MatHang::tinhGiaTriTonFifo)
                .sum();
    }

    /**
     * Tính tổng số lượng sản phẩm tồn kho sử dụng Streams API.
     */
    public synchronized int tinhTongSoLuongTon() {
        return danhSachMatHang.values().stream()
                .mapToInt(MatHang::laySoLuongTon)
                .sum();
    }

    /**
     * Khởi động luồng nền định kỳ kiểm tra tồn kho dưới mức tối thiểu và ghi cảnh báo.
     * Sử dụng ScheduledExecutorService.
     * @param chuKyGiay Chu kỳ quét (giây)
     */
    public void batDauKiemTraTonDinhKy(long chuKyGiay) {
        boLapLich.scheduleWithFixedDelay(() -> {
            try {
                kiemTraCanhBaoTon();
            } catch (Exception e) {
                System.err.println("Lỗi trong luồng kiểm tra tồn định kỳ: " + e.getMessage());
            }
        }, 3, chuKyGiay, TimeUnit.SECONDS);

        System.out.println("[HỆ THỐNG] Đã bật luồng nền kiểm tra cảnh báo tồn định kỳ mỗi " + chuKyGiay + " giây.");
    }

    /**
     * Dừng luồng nền kiểm tra tồn định kỳ.
     */
    public void dungKiemTraTonDinhKy() {
        boLapLich.shutdown();
        try {
            if (!boLapLich.awaitTermination(2, TimeUnit.SECONDS)) {
                boLapLich.shutdownNow();
            }
        } catch (InterruptedException e) {
            boLapLich.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("[HỆ THỐNG] Đã dừng luồng nền kiểm tra tồn.");
    }

    /**
     * Quét và phát hiện các mặt hàng có tồn <= mức tối thiểu, in ra màn hình và ghi vào file log.
     * Sử dụng Streams API để lọc các mặt hàng vi phạm.
     */
    public synchronized List<MatHang> kiemTraCanhBaoTon() {
        List<MatHang> dsCanhBao = danhSachMatHang.values().stream()
                .filter(MatHang::kiemTraDuoiMucToiThieu)
                .collect(Collectors.toList());

        if (!dsCanhBao.isEmpty()) {
            String thoiGian = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
            StringBuilder sb = new StringBuilder();
            sb.append("\n=======================================================\n");
            sb.append(String.format("[CẢNH BÁO TỒN KHO - %s] Phát hiện %d mặt hàng chạm/dưới mức tối thiểu:\n", thoiGian, dsCanhBao.size()));
            for (MatHang mh : dsCanhBao) {
                sb.append(String.format("  - SKU: %-8s | Tên: %-20s | Hiện còn: %3d | Ngưỡng tối thiểu: %3d\n",
                        mh.layMaSku(), mh.layTenHang(), mh.laySoLuongTon(), mh.layMucTonToiThieu()));
            }
            sb.append("=======================================================\n");

            String noiDungCanhBao = sb.toString();
            System.out.print(noiDungCanhBao);
            ghiNhatKyCanhBao(noiDungCanhBao);
        }

        return dsCanhBao;
    }

    /**
     * Ghi nội dung cảnh báo vào tệp tin canh_bao_ton_kho.log.
     */
    private synchronized void ghiNhatKyCanhBao(String noiDung) {
        try (FileWriter fw = new FileWriter(TEP_CANH_BAO, true);
             PrintWriter pw = new PrintWriter(fw)) {
            pw.println(noiDung);
        } catch (IOException e) {
            System.err.println("Không thể ghi file log cảnh báo: " + e.getMessage());
        }
    }
}
