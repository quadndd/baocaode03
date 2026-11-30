package network;

import service.KhoHang;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Máy chủ TCP đa luồng nhận và xử lý phiếu nhập, xuất, tồn từ nhiều khách hàng cùng lúc.
 */
public class MayChuKho {
    public static final int CONG_MAC_DINH = 8888;
    private final int congKetNoi;
    private final KhoHang khoHang;
    private final ExecutorService boDemLuong;
    private ServerSocket serverSocket;
    private final AtomicBoolean dangChay = new AtomicBoolean(false);
    private final AtomicInteger demSoKhach = new AtomicInteger(0);

    public MayChuKho(int congKetNoi) {
        this.congKetNoi = congKetNoi;
        this.khoHang = new KhoHang();
        this.boDemLuong = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r);
            t.setName("Luong-Xu-Ly-Khach-" + demSoKhach.incrementAndGet());
            return t;
        });
    }

    public KhoHang layKhoHang() {
        return khoHang;
    }

    /**
     * Bắt đầu lắng nghe kết nối từ các máy khách qua Socket TCP.
     */
    public void batDauMayChu() {
        try {
            serverSocket = new ServerSocket(congKetNoi);
            dangChay.set(true);

            // Bật luồng nền kiểm tra cảnh báo tồn định kỳ (mỗi 10 giây)
            khoHang.batDauKiemTraTonDinhKy(10);

            System.out.println("=============================================================");
            System.out.println(">>> MÁY CHỦ QUẢN LÝ KHO HÀNG (Đ03) ĐÃ SẴN SÀNG TRÊN CỔNG: " + congKetNoi);
            System.out.println(">>> Chế độ: Đa luồng TCP Socket (Multi-threaded TCP Server)");
            System.out.println(">>> Luồng nền ScheduledExecutorService đang giám sát tồn tối thiểu...");
            System.out.println("=============================================================");

            while (dangChay.get()) {
                try {
                    Socket socketKhach = serverSocket.accept();
                    BoXuLyKhachHang boXuLy = new BoXuLyKhachHang(socketKhach, khoHang, demSoKhach.get());
                    boDemLuong.execute(boXuLy);
                } catch (IOException e) {
                    if (!dangChay.get()) {
                        System.out.println("[MÁY CHỦ] Đã dừng lắng nghe kết nối.");
                        break;
                    }
                    System.err.println("[MÁY CHỦ] Lỗi chấp nhận kết nối: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("[LỖI KHỞI ĐỘNG] Không thể mở cổng " + congKetNoi + ": " + e.getMessage());
        } finally {
            dungMayChu();
        }
    }

    /**
     * Dừng an toàn máy chủ và giải phóng toàn bộ tài nguyên.
     */
    public void dungMayChu() {
        dangChay.set(false);
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            // Đóng socket
        }

        khoHang.dungKiemTraTonDinhKy();
        boDemLuong.shutdown();
        System.out.println("[MÁY CHỦ] Đã tắt toàn bộ hệ thống máy chủ.");
    }

    public static void main(String[] args) {
        int cong = CONG_MAC_DINH;
        if (args.length > 0) {
            try {
                cong = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Cổng không hợp lệ, sử dụng cổng mặc định: " + CONG_MAC_DINH);
            }
        }

        MayChuKho mayChu = new MayChuKho(cong);

        // Đăng ký Hook tắt an toàn khi người dùng nhấn Ctrl+C
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nĐang tiến hành tắt máy chủ an toàn...");
            mayChu.dungMayChu();
        }));

        mayChu.batDauMayChu();
    }
}
