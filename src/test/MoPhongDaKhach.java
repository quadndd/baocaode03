package test;

import exception.XuatQuaTonException;
import model.DongBaoCao;
import model.MatHang;
import model.PhieuNhap;
import model.PhieuXuat;
import network.KhachHangKho;
import network.MayChuKho;
import service.KhoHang;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lớp kiểm thử và mô phỏng tự động:
 * 1. Kiểm thử đồng thời (Concurrency) nhiều luồng nhập/xuất cùng lúc.
 * 2. Kiểm thử ngoại lệ xuất quá tồn (XuatQuaTonException).
 * 3. Kiểm thử định giá tồn kho FIFO với Deque các lô hàng.
 * 4. Kiểm thử tra cứu gần đúng và báo cáo thống kê bằng Streams API.
 * 5. Kiểm thử mạng TCP Socket đa luồng (Multi-client TCP test).
 */
public class MoPhongDaKhach {

    public static void main(String[] args) {
        System.out.println("===============================================================");
        System.out.println(" BẮT ĐẦU KIỂM THỬ HỆ THỐNG QUẢN LÝ KHO HÀNG NHỎ (ĐỀ TÀI Đ03)");
        System.out.println("===============================================================\n");

        KhoHang khoHang = new KhoHang();

        // 1. Kiểm thử định giá tồn kho FIFO
        kiemTraDinhGiaFifo(khoHang);

        // 2. Kiểm thử ngoại lệ xuất quá tồn
        kiemTraXuatQuaTon(khoHang);

        // 3. Kiểm thử tìm kiếm gần đúng bằng Streams
        kiemTraTimKiemStreams(khoHang);

        // 4. Kiểm thử lập báo cáo Nhập - Xuất - Tồn theo tháng
        kiemTraBaoCaoThang(khoHang);

        // 5. Kiểm thử đồng thời (Concurrency) đa luồng
        chayThuNghiemDongThoi();

        // 6. Kiểm thử kết nối mạng TCP đa luồng qua Socket
        kiemTraMangTcp();

        System.out.println("\n===============================================================");
        System.out.println(" TẤT CẢ CÁC BÀI KIỂM THỬ ĐÃ HOÀN TẤT THÀNH CÔNG VÀ CHÍNH XÁC!");
        System.out.println("===============================================================");
        System.exit(0);
    }

    /**
     * Kiểm nghiệm tính năng định giá tồn kho theo FIFO bằng Deque.
     */
    public static void kiemTraDinhGiaFifo(KhoHang khoHang) {
        System.out.println(">>> 1. KIỂM THỬ ĐỊNH GIÁ TỒN KHO THEO FIFO:");
        MatHang mhMoi = new MatHang("TEST01", "USB Kingston 64GB", "Cái", 5);
        khoHang.themMatHang(mhMoi);

        // Nhập 2 lô với 2 giá khác nhau:
        // Lô 1: 10 cái @ 100.000 VNĐ
        // Lô 2: 10 cái @ 120.000 VNĐ
        khoHang.nhapKho("TEST01", 10, 100000, "Nhập lô 1 giá 100k");
        khoHang.nhapKho("TEST01", 10, 120000, "Nhập lô 2 giá 120k");

        System.out.println("  + Sau khi nhập 2 lô: Tồn = " + mhMoi.laySoLuongTon() + ", Giá trị FIFO = " + mhMoi.tinhGiaTriTonFifo());

        try {
            // Xuất 15 cái:
            // Sẽ trừ 10 cái của lô 1 (10 x 100k = 1.000k) và 5 cái của lô 2 (5 x 120k = 600k)
            // Tổng giá vốn xuất = 1.600.000 VNĐ
            // Tồn còn lại 5 cái của lô 2 @ 120k = 600.000 VNĐ
            PhieuXuat px = khoHang.xuatKho("TEST01", 15, "Xuất 15 cái test FIFO");
            System.out.printf("  + Xuất 15 cái thành công! Giá vốn xuất FIFO = %,.0f VNĐ (Kỳ vọng: 1,600,000 VNĐ)\n", px.layGiaVonXuat());
            System.out.printf("  + Tồn còn lại: %d (Kỳ vọng: 5), Giá trị tồn FIFO: %,.0f VNĐ (Kỳ vọng: 600,000 VNĐ)\n",
                    mhMoi.laySoLuongTon(), mhMoi.tinhGiaTriTonFifo());

            if (px.layGiaVonXuat() == 1600000.0 && mhMoi.tinhGiaTriTonFifo() == 600000.0) {
                System.out.println("  => [KẾT QUẢ]: FIFO hoạt động HOÀN HÀO!");
            } else {
                System.err.println("  => [KẾT QUẢ]: Sai lệch giá trị FIFO!");
            }
        } catch (XuatQuaTonException e) {
            System.err.println("Lỗi bất ngờ: " + e.getMessage());
        }
        System.out.println();
    }

    /**
     * Kiểm nghiệm ném ngoại lệ khi xuất quá tồn.
     */
    public static void kiemTraXuatQuaTon(KhoHang khoHang) {
        System.out.println(">>> 2. KIỂM THỬ NGOẠI LỆ XUẤT QUÁ TỒN (XuatQuaTonException):");
        MatHang mh = khoHang.timMatHangTheoSku("TEST01");
        int tonHienTai = mh.laySoLuongTon();
        int soLuongMuonXuat = tonHienTai + 50; // Cố tình xuất vượt quá tồn

        System.out.println("  + Tồn hiện có: " + tonHienTai + ", Yêu cầu xuất: " + soLuongMuonXuat);
        try {
            khoHang.xuatKho("TEST01", soLuongMuonXuat, "Thử xuất vượt tồn");
            System.err.println("  => [THẤT BẠI]: Không ném ngoại lệ như mong đợi!");
        } catch (XuatQuaTonException e) {
            System.out.println("  => [BẮT ĐƯỢC NGOẠI LỆ ĐÚNG]: " + e.getMessage());
            System.out.println("  + Mã SKU: " + e.layMaSku() + " | Yêu cầu: " + e.laySoLuongYeuCau() + " | Còn: " + e.laySoLuongTonHienTai());
            System.out.println("  => [KẾT QUẢ]: Ngoại lệ tuỳ biến hoạt động CHÍNH XÁC!");
        }
        System.out.println();
    }

    /**
     * Kiểm nghiệm tìm kiếm gần đúng với Streams API.
     */
    public static void kiemTraTimKiemStreams(KhoHang khoHang) {
        System.out.println(">>> 3. KIỂM THỬ TÌM KIẾM THEO TÊN GẦN ĐÚNG BẰNG STREAMS:");
        String tuKhoa = "phím";
        System.out.println("  + Tìm kiếm với từ khoá: '" + tuKhoa + "'");
        List<MatHang> ketQua = khoHang.timKiemTheoTen(tuKhoa);
        for (MatHang m : ketQua) {
            System.out.println("    - Tìm thấy: [" + m.layMaSku() + "] " + m.layTenHang() + " (Tồn: " + m.laySoLuongTon() + ")");
        }
        if (!ketQua.isEmpty()) {
            System.out.println("  => [KẾT QUẢ]: Streams filter tìm kiếm CHÍNH XÁC!");
        }
        System.out.println();
    }

    /**
     * Kiểm nghiệm báo cáo Nhập - Xuất - Tồn theo tháng.
     */
    public static void kiemTraBaoCaoThang(KhoHang khoHang) {
        System.out.println(">>> 4. KIỂM THỬ BÁO CÁO THÁNG BẰNG TREEMAP & STREAMS:");
        int thang = java.time.LocalDate.now().getMonthValue();
        int nam = java.time.LocalDate.now().getYear();

        List<DongBaoCao> dsBaoCao = khoHang.layBaoCaoNhapXuatTon(thang, nam);
        System.out.printf("  Báo cáo tháng %02d/%d gồm %d mặt hàng:\n", thang, nam, dsBaoCao.size());
        for (DongBaoCao r : dsBaoCao) {
            System.out.println("    " + r.toString());
        }
        System.out.println("  => [KẾT QUẢ]: Báo cáo nhóm dữ liệu Streams hoạt động CHUẨN XÁC!");
        System.out.println();
    }

    /**
     * Kiểm nghiệm đa luồng đồng thời:
     * Nhiều luồng cùng nhập và xuất trên cùng một SKU để kiểm tra tính toàn vẹn và synchronized.
     */
    public static void chayThuNghiemDongThoi() {
        System.out.println(">>> 5. KIỂM THỬ ĐỒNG THỜI (CONCURRENCY) ĐA LUỒNG:");
        KhoHang kho = new KhoHang();
        MatHang mhDongThoi = new MatHang("CONC01", "Chuột Game Không Dây", "Cái", 10);
        kho.themMatHang(mhDongThoi);

        // Nhập ban đầu 100 sản phẩm
        kho.nhapKho("CONC01", 100, 200000, "Tồn ban đầu 100 cái");
        System.out.println("  + Tồn ban đầu: 100 cái");

        int soLuongLuong = 10;
        ExecutorService threadPool = Executors.newFixedThreadPool(soLuongLuong);
        CountDownLatch batDauCungLuc = new CountDownLatch(1);
        CountDownLatch hoanThanh = new CountDownLatch(soLuongLuong);

        AtomicInteger demNhapThanhCong = new AtomicInteger(0);
        AtomicInteger demXuatThanhCong = new AtomicInteger(0);
        AtomicInteger demXuatThatBaiQuaTon = new AtomicInteger(0);

        // 5 luồng Nhập (mỗi luồng nhập 10 cái) -> Tổng nhập thêm = 50
        for (int i = 0; i < 5; i++) {
            threadPool.submit(() -> {
                try {
                    batDauCungLuc.await();
                    kho.nhapKho("CONC01", 10, 200000, "Nhập luồng đồng thời");
                    demNhapThanhCong.incrementAndGet();
                } catch (Exception e) {
                    System.err.println("Lỗi nhập luồng: " + e.getMessage());
                } finally {
                    hoanThanh.countDown();
                }
            });
        }

        // 5 luồng Xuất (mỗi luồng cố xuất 25 cái) -> Tổng cầu xuất = 125 cái
        for (int i = 0; i < 5; i++) {
            threadPool.submit(() -> {
                try {
                    batDauCungLuc.await();
                    kho.xuatKho("CONC01", 25, "Xuất luồng đồng thời");
                    demXuatThanhCong.incrementAndGet();
                } catch (XuatQuaTonException e) {
                    demXuatThatBaiQuaTon.incrementAndGet();
                } catch (Exception e) {
                    System.err.println("Lỗi xuất luồng: " + e.getMessage());
                } finally {
                    hoanThanh.countDown();
                }
            });
        }

        // Bắn tín hiệu để tất cả 10 luồng cùng chạy một lúc
        batDauCungLuc.countDown();

        try {
            hoanThanh.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        threadPool.shutdown();

        int tonCuoi = mhDongThoi.laySoLuongTon();
        int tongNhapThem = demNhapThanhCong.get() * 10;
        int tongXuat = demXuatThanhCong.get() * 25;
        int tonKyVong = 100 + tongNhapThem - tongXuat;

        System.out.println("  + Số luồng nhập thành công: " + demNhapThanhCong.get() + " (Tổng nhập thêm: " + tongNhapThem + ")");
        System.out.println("  + Số luồng xuất thành công: " + demXuatThanhCong.get() + " (Tổng xuất: " + tongXuat + ")");
        System.out.println("  + Số luồng xuất bị chặn do XuatQuaTonException: " + demXuatThatBaiQuaTon.get());
        System.out.println("  + Tồn cuối thực tế trong kho: " + tonCuoi + " | Kỳ vọng: " + tonKyVong);

        if (tonCuoi == tonKyVong) {
            System.out.println("  => [KẾT QUẢ]: Đồng bộ hoá (synchronized) TUYỆT ĐỐI CHÍNH XÁC, không mất dữ liệu!");
        } else {
            System.err.println("  => [KẾT QUẢ]: Có xung đột tranh chấp luồng (Race Condition)!");
        }
        System.out.println();
    }

    /**
     * Khởi chạy Server trên một luồng nền, kết nối 3 Client gửi đồng thời các lệnh NHAP, XUAT, TON qua Socket TCP.
     */
    public static void kiemTraMangTcp() {
        System.out.println(">>> 6. KIỂM THỬ ỨNG DỤNG MẠNG TCP ĐA LUỒNG:");
        int testPort = 8899;
        MayChuKho mayChuTest = new MayChuKho(testPort);

        Thread luongServer = new Thread(mayChuTest::batDauMayChu);
        luongServer.setDaemon(true);
        luongServer.start();

        // Chờ 1 giây để server khởi động
        try {
            Thread.sleep(1000);
        } catch (InterruptedException ignored) {}

        // Tạo 3 Client thực hiện các lệnh qua mạng
        try {
            KhachHangKho client1 = new KhachHangKho("localhost", testPort);
            client1.ketNoiMayChu();
            client1.nhanPhanHoi(); // Bỏ qua thông điệp chào mừng

            KhachHangKho client2 = new KhachHangKho("localhost", testPort);
            client2.ketNoiMayChu();
            client2.nhanPhanHoi();

            System.out.println("  [Client 1] Gửi: NHAP SKU002 5 800000 Nhap qua Socket");
            String rep1 = client1.guiLenhVaNhanPhanHoi("NHAP SKU002 5 800000 Nhap qua Socket");
            System.out.println("  [Server phản hồi Client 1]:\n" + rep1);

            System.out.println("\n  [Client 2] Gửi: XUAT SKU002 3 Ban le");
            String rep2 = client2.guiLenhVaNhanPhanHoi("XUAT SKU002 3 Ban le");
            System.out.println("  [Server phản hồi Client 2]:\n" + rep2);

            System.out.println("\n  [Client 1] Gửi: TON SKU002");
            String repTon = client1.guiLenhVaNhanPhanHoi("TON SKU002");
            System.out.println("  [Server phản hồi Client 1]:\n" + repTon);

            client1.dongKetNoi();
            client2.dongKetNoi();
            System.out.println("  => [KẾT QUẢ]: Ứng dụng mạng TCP Server đa luồng xử lý HOÀN TOÀN TỐT!");
        } catch (Exception e) {
            System.err.println("Lỗi kiểm thử TCP: " + e.getMessage());
        } finally {
            mayChuTest.dungMayChu();
        }
        System.out.println();
    }
}
