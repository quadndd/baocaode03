package network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Ứng dụng khách kết nối tới Máy chủ Kho qua Socket TCP.
 * Cung cấp giao diện dòng lệnh nhập phiếu nhập, xuất, tra tồn, tìm kiếm, báo cáo.
 */
public class KhachHangKho {
    private final String diaChiMayChu;
    private final int congMayChu;
    private Socket socket;
    private BufferedReader boDoc;
    private PrintWriter boGhi;

    public KhachHangKho(String diaChiMayChu, int congMayChu) {
        this.diaChiMayChu = diaChiMayChu;
        this.congMayChu = congMayChu;
    }

    /**
     * Mở kết nối TCP tới máy chủ.
     */
    public boolean ketNoiMayChu() {
        try {
            socket = new Socket(diaChiMayChu, congMayChu);
            boDoc = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            boGhi = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            return true;
        } catch (IOException e) {
            System.err.println("Không thể kết nối đến máy chủ [" + diaChiMayChu + ":" + congMayChu + "]: " + e.getMessage());
            return false;
        }
    }

    /**
     * Đọc chuỗi phản hồi từ máy chủ (kết thúc bằng dòng ---END---).
     */
    public String nhanPhanHoi() throws IOException {
        StringBuilder sb = new StringBuilder();
        String dong;
        while ((dong = boDoc.readLine()) != null) {
            if (dong.equals("---END---")) {
                break;
            }
            sb.append(dong).append("\n");
        }
        return sb.toString().trim();
    }

    /**
     * Gửi một câu lệnh lên máy chủ và in kết quả trả về.
     */
    public String guiLenhVaNhanPhanHoi(String lenh) {
        if (boGhi == null || boDoc == null || socket.isClosed()) {
            return "LỖI: Chưa kết nối hoặc kết nối đã bị đóng!";
        }

        boGhi.println(lenh);
        try {
            return nhanPhanHoi();
        } catch (IOException e) {
            return "LỖI KHI NHẬN PHẢN HỒI: " + e.getMessage();
        }
    }

    /**
     * Khởi chạy vòng lặp tương tác dòng lệnh của Client.
     */
    public void chayTrinhKhach() {
        if (!ketNoiMayChu()) {
            System.out.println("Vui lòng đảm bảo Máy chủ đã được khởi động trước khi mở Client!");
            return;
        }

        try (Scanner banPhim = new Scanner(System.in, StandardCharsets.UTF_8.name())) {
            // Đọc thông điệp chào mừng ban đầu
            System.out.println(nhanPhanHoi());
            System.out.println();

            while (true) {
                System.out.print("[KHO-CLIENT] Nhập lệnh > ");
                if (!banPhim.hasNextLine()) {
                    break;
                }
                String dongNhap = banPhim.nextLine().trim();
                if (dongNhap.isEmpty()) {
                    continue;
                }

                String ketQua = guiLenhVaNhanPhanHoi(dongNhap);
                System.out.println(ketQua);
                System.out.println();

                if (dongNhap.equalsIgnoreCase("THOAT") || dongNhap.equalsIgnoreCase("QUIT")) {
                    break;
                }
            }
        } catch (Exception e) {
            System.err.println("Lỗi trong quá trình thao tác: " + e.getMessage());
        } finally {
            dongKetNoi();
            System.out.println("Đã kết thúc phiên làm việc của Client.");
        }
    }

    /**
     * Đóng an toàn kết nối socket.
     */
    public void dongKetNoi() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            // Đã đóng
        }
    }

    public static void main(String[] args) {
        String diaChi = "localhost";
        int cong = MayChuKho.CONG_MAC_DINH;

        if (args.length >= 1) {
            diaChi = args[0];
        }
        if (args.length >= 2) {
            try {
                cong = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("Cổng không hợp lệ, dùng cổng mặc định: " + cong);
            }
        }

        KhachHangKho khach = new KhachHangKho(diaChi, cong);
        khach.chayTrinhKhach();
    }
}
