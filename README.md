# Hệ Thống Quản Lý Kho Hàng Nhỏ (Đề tài Đ03)

## 1. Giới thiệu chung

Dự án **Quản lý kho hàng nhỏ (Đề tài Đ03)** là ứng dụng Java thuần (Core Java) hoạt động theo mô hình **Client–Server qua TCP Socket đa luồng**, hỗ trợ nhiều máy khách kết nối đồng thời để thực hiện các nghiệp vụ nhập, xuất, tra cứu tồn kho và lập báo cáo.

### Tính năng chính
- **Quản lý danh mục & giao dịch kho (`KhoHang`)**:
  - Lưu trữ mặt hàng theo mã SKU bằng `HashMap` giúp tra cứu nhanh $O(1)$.
  - Lưu trữ lịch sử phiếu nhập/xuất theo ngày bằng `TreeMap` (tự động sắp xếp theo thời gian).
- **Định giá tồn kho theo phương pháp FIFO**:
  - Mỗi mặt hàng quản lý các lô hàng bằng `Deque` (`LoHang`), tự động xuất kho theo thứ tự nhập trước – xuất trước và tính giá vốn xuất chính xác.
- **Kiểm soát ngoại lệ & an toàn đa luồng**:
  - Ném ngoại lệ `XuatQuaTonException` khi số lượng xuất vượt quá tồn kho thực tế.
  - Đồng bộ hóa (`synchronized`) khi nhiều luồng/client thao tác đồng thời trên cùng mặt hàng.
- **Giám sát tồn tối thiểu tự động**:
  - Luồng nền `ScheduledExecutorService` kiểm tra định kỳ mỗi **10 giây** các mặt hàng dưới mức tồn tối thiểu và ghi nhật ký vào file `canh_bao_ton_kho.log`.
- **Tra cứu & báo cáo bằng Java Streams API**:
  - Tìm kiếm mặt hàng theo tên gần đúng.
  - Tổng hợp báo cáo Nhập – Xuất – Tồn theo tháng/năm.
- **Mạng TCP Socket đa luồng**:
  - `MayChuKho` lắng nghe kết nối trên cổng mặc định `8888` và xử lý từng client trên luồng riêng (`BoXuLyKhachHang`).
  - `KhachHangKho` cung cấp giao diện dòng lệnh (CLI) gửi yêu cầu và nhận phản hồi theo thời gian thực.

### Cấu trúc thư mục
```text
baocaode03/
├── src/
│   ├── exception/
│   │   └── XuatQuaTonException.java   # Ngoại lệ khi xuất quá số lượng tồn
│   ├── model/
│   │   ├── DongBaoCao.java            # Dòng dữ liệu báo cáo Nhập - Xuất - Tồn
│   │   ├── LoaiGiaoDich.java          # Phân loại giao dịch (Nhập / Xuất)
│   │   ├── LoHang.java                # Thông tin từng lô hàng (số lượng, đơn giá)
│   │   ├── MatHang.java               # Thông tin mặt hàng & Deque lô hàng FIFO
│   │   ├── PhieuKho.java              # Lớp cơ sở của phiếu giao dịch
│   │   ├── PhieuNhap.java             # Phiếu nhập kho
│   │   └── PhieuXuat.java             # Phiếu xuất kho
│   ├── network/
│   │   ├── BoXuLyKhachHang.java       # Luồng xử lý lệnh cho từng Client
│   │   ├── KhachHangKho.java          # Ứng dụng Client kết nối TCP
│   │   └── MayChuKho.java             # Máy chủ TCP đa luồng (cổng 8888)
│   ├── service/
│   │   └── KhoHang.java               # Nghiệp vụ kho, dữ liệu mẫu & luồng cảnh báo
│   └── test/
│       └── MoPhongDaKhach.java        # Bộ kiểm thử tự động & mô phỏng đa luồng
├── bin/                               # Thư mục chứa file .class sau khi biên dịch
├── BienDich.bat                       # Script biên dịch toàn bộ mã nguồn (Windows)
├── Chay_MayChu.bat                    # Script khởi chạy Máy chủ TCP (Windows)
├── Chay_KhachHang.bat                 # Script khởi chạy Client (Windows)
└── Chay_KiemThu.bat                   # Script chạy bộ kiểm thử tự động (Windows)
```

---

## 2. Cần cài đặt gì để chạy được?

Dự án chỉ sử dụng thư viện chuẩn của Java (**Java SE**), **không cần** cài đặt Maven, Gradle, cơ sở dữ liệu hay thư viện bên thứ ba. Bạn chỉ cần chuẩn bị:

1. **Java Development Kit (JDK)**:
   - Phiên bản **JDK 8 trở lên** (khuyến nghị **JDK 17 LTS** hoặc **JDK 21 LTS**).
   - Cần bộ **JDK** đầy đủ (có cả trình biên dịch `javac` và máy ảo `java`), không chỉ JRE.
   - Đã cấu hình biến môi trường `PATH` trỏ đến thư mục `bin` của JDK để có thể gọi `javac` và `java` trong Terminal/CMD.

Kiểm tra nhanh môi trường đã sẵn sàng chưa bằng lệnh:
```bash
java -version
javac -version
```
*(Nếu cả hai lệnh đều hiển thị phiên bản JDK hợp lệ là có thể biên dịch và chạy dự án.)*

---

## 3. Các lệnh để biên dịch và chạy

### Cách 1: Chạy nhanh bằng script `.bat` (trên Windows)
Bạn có thể nhấp đúp hoặc chạy trực tiếp các file `.bat` ở thư mục gốc của dự án:

1. **Biên dịch mã nguồn**:
   ```cmd
   BienDich.bat
   ```
2. **Chạy bộ kiểm thử tự động & mô phỏng đa luồng**:
   ```cmd
   Chay_KiemThu.bat
   ```
3. **Chạy chế độ Client – Server**:
   - Mở cửa sổ thứ nhất để bật **Máy chủ** (cổng `8888`):
     ```cmd
     Chay_MayChu.bat
     ```
   - Mở thêm một hoặc nhiều cửa sổ khác để chạy **Khách hàng** (kết nối `localhost:8888`):
     ```cmd
     Chay_KhachHang.bat
     ```

---

### Cách 2: Chạy thủ công bằng lệnh `javac` và `java`

Mở Terminal (PowerShell, CMD hoặc Bash) tại thư mục gốc `baocaode03`:

#### Bước 1: Biên dịch toàn bộ mã nguồn vào thư mục `bin`
- Trên **Windows (PowerShell / CMD)**:
  ```cmd
  if not exist bin mkdir bin
  javac -encoding UTF-8 -d bin -sourcepath src src/model/*.java src/exception/*.java src/service/*.java src/network/*.java src/test/*.java
  ```
- Trên **Linux / macOS**:
  ```bash
  mkdir -p bin
  javac -encoding UTF-8 -d bin -sourcepath src src/model/*.java src/exception/*.java src/service/*.java src/network/*.java src/test/*.java
  ```

#### Bước 2: Chạy chương trình

- **Chạy bộ kiểm thử tổng thể** (FIFO, ngoại lệ xuất quá tồn, Streams, báo cáo tháng, đa luồng, TCP Socket):
  ```bash
  java -Dfile.encoding=UTF-8 -cp bin test.MoPhongDaKhach
  ```

- **Chạy Máy chủ TCP (`MayChuKho`)** *(mở ở Terminal 1)*:
  ```bash
  java -Dfile.encoding=UTF-8 -cp bin network.MayChuKho 8888
  ```
  *(Có thể thay `8888` bằng số cổng khác hoặc bỏ trống để dùng cổng mặc định `8888`.)*

- **Chạy Máy khách TCP (`KhachHangKho`)** *(mở ở Terminal 2, hoặc nhiều Terminal để mô phỏng nhiều client)*:
  ```bash
  java -Dfile.encoding=UTF-8 -cp bin network.KhachHangKho localhost 8888
  ```
  *(Nếu kết nối tới máy chủ khác trong mạng LAN, thay `localhost` bằng địa chỉ IP của máy chủ.)*

> **Lưu ý hiển thị tiếng Việt trên Windows CMD/PowerShell**: Nếu terminal bị lỗi font tiếng Việt khi chạy thủ công, hãy chạy lệnh `chcp 65001` trước khi chạy các lệnh `java`.

---

## 4. Các lệnh hỗ trợ trong Client (`KhachHangKho`)

Sau khi kết nối thành công tới `MayChuKho`, hệ thống có sẵn dữ liệu mẫu (`SKU001` đến `SKU005`) và hỗ trợ các lệnh sau:

| Lệnh | Cú pháp | Ví dụ | Chức năng |
| :--- | :--- | :--- | :--- |
| **Nhập kho** | `NHAP <sku> <soLuong> <donGia> [ghiChu]` | `NHAP SKU001 20 350000 Nhap lo moi` | Nhập thêm lô hàng mới vào kho |
| **Xuất kho** | `XUAT <sku> <soLuong> [ghiChu]` | `XUAT SKU001 5 Xuat ban le` | Xuất kho theo thứ tự FIFO |
| **Xem tồn kho** | `TON [sku]` | `TON` hoặc `TON SKU001` | Xem toàn bộ kho hoặc chi tiết các lô FIFO của 1 SKU |
| **Tìm kiếm** | `TIM <tuKhoa>` | `TIM bàn phím` | Tìm mặt hàng theo tên gần đúng |
| **Báo cáo tháng** | `BAOCAO <thang> <nam>` | `BAOCAO 12 2026` | Xem báo cáo Nhập – Xuất – Tồn theo tháng/năm |
| **Trợ giúp** | `TROGIUP` *(hoặc `HELP`)* | `TROGIUP` | Hiển thị danh sách và cú pháp lệnh |
| **Thoát** | `THOAT` *(hoặc `QUIT`)* | `THOAT` | Ngắt kết nối và đóng Client |
