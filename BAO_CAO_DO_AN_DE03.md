# BÁO CÁO BÀI TẬP LỚN MÔN JAVA NÂNG CAO
## ĐỀ TÀI Đ03: HỆ THỐNG QUẢN LÝ KHO HÀNG NHỎ

---

### THÔNG TIN NHÓM THỰC HIỆN
* **Đề tài**: Đ03 - Quản lý kho hàng nhỏ
* **Thành viên nhóm**:
  1. **Lê Anh Quân**
  2. **Nguyễn Hữu Việt Thắng**
* **Đường dẫn dự án**: `D:\Java\baocaode03`

---

## 1. TỔNG QUAN ĐỀ TÀI VÀ YÊU CẦU ĐÃ HOÀN THÀNH

| STT | Yêu cầu nghiệp vụ & Kỹ thuật bắt buộc | Mô tả cài đặt trong mã nguồn | Trạng thái |
|:---:|:---|:---|:---:|
| 1 | **Mô hình dữ liệu SKU, Phiếu nhập, Phiếu xuất** | Thiết kế các model `MatHang`, `PhieuKho`, `PhieuNhap`, `PhieuXuat`, `LoHang` | **Đã hoàn thành 100%** |
| 2 | **HashMap theo SKU** | Quản lý danh mục mặt hàng bằng `Map<String, MatHang> danhSachMatHang = new HashMap<>()` cho tra cứu O(1) theo mã SKU | **Đã hoàn thành 100%** |
| 3 | **TreeMap theo ngày** | Lưu trữ lịch sử giao dịch kho bằng `TreeMap<LocalDate, List<PhieuKho>> soGiaoDichTheoNgay` giúp tự động sắp xếp theo thứ tự ngày | **Đã hoàn thành 100%** |
| 4 | **Streams thống kê** | Dùng Java Stream API để: <br>- Tìm kiếm mặt hàng theo tên gần đúng (`filter`, `contains`)<br>- Lập báo cáo nhập xuất tồn theo tháng (`filter`, `groupingBy`, `summingInt`)<br>- Tính tổng giá trị và số lượng kho (`mapToDouble`, `sum`) | **Đã hoàn thành 100%** |
| 5 | **Custom Exception** | Xây dựng ngoại lệ `XuatQuaTonException` ném ra khi khách hàng yêu cầu xuất số lượng lớn hơn số lượng tồn hiện có trong kho | **Đã hoàn thành 100%** |
| 6 | **synchronized trên tồn** | Đồng bộ hoá an toàn đa luồng trên đối tượng mặt hàng (`synchronized(matHang)`) trong phương thức `nhapKho` và `xuatKho`, ngăn chặn Race Condition | **Đã hoàn thành 100%** |
| 7 | **ScheduledExecutorService** | Luồng nền định kỳ quét các mặt hàng có tồn kho `<= mucTonToiThieu` để hiển thị cảnh báo console và tự động ghi nhật ký vào `canh_bao_ton_kho.log` | **Đã hoàn thành 100%** |
| 8 | **Ứng dụng mạng Socket đa luồng** | Máy chủ TCP `MayChuKho` chạy đa luồng (`ExecutorService`), phục vụ nhiều Client đồng thời kết nối qua `BoXuLyKhachHang`, hỗ trợ các lệnh: `NHAP`, `XUAT`, `TON`, `TIM`, `BAOCAO`, `TROGIUP`, `THOAT` | **Đã hoàn thành 100%** |
| 9 | **Mở rộng: Định giá tồn kho theo FIFO bằng Deque** | Mỗi `MatHang` sở hữu một `Deque<LoHang> cacLoHang = new ArrayDeque<>()`. Nhập kho thêm vào đuôi (`addLast`), xuất kho trừ từ đầu (`peekFirst`/`pollFirst`) để tính chính xác giá vốn hàng xuất và giá trị tồn kho | **Đã hoàn thành 100%** |

---

## 2. CẤU TRÚC THƯ MỤC VÀ CÁC TỆP MÃ NGUỒN

Tất cả các tên tệp và tên hàm đều được đặt bằng **tiếng Việt không dấu** / tiếng Việt chuẩn mực theo đúng quy định:

```
D:\Java\baocaode03\
│
├── BienDich.bat                <- Script biên dịch mã nguồn Java
├── Chay_MayChu.bat             <- Script khởi chạy Server TCP (cổng 8888)
├── Chay_KhachHang.bat          <- Script mở giao diện Client kết nối Server
├── Chay_KiemThu.bat            <- Script chạy tự động bộ kiểm thử đa luồng
├── canh_bao_ton_kho.log        <- File nhật ký cảnh báo do ScheduledExecutorService ghi
├── BAO_CAO_DO_AN_DE03.md       <- Tài liệu báo cáo chi tiết này
│
├── bin\                        <- Chứa các file bytecode .class đã biên dịch
│
└── src\
    ├── exception\
    │   └── XuatQuaTonException.java   <- Ngoại lệ tuỳ biến khi xuất quá số lượng tồn
    │
    ├── model\
    │   ├── LoaiGiaoDich.java          <- Enum phân loại (NHAP, XUAT)
    │   ├── LoHang.java                <- Đại diện lô hàng nhập (mã lô, giá nhập, sl còn lại, thời gian)
    │   ├── MatHang.java               <- Đại diện mặt hàng theo SKU, chứa Deque<LoHang> xử lý FIFO
    │   ├── PhieuKho.java              <- Lớp cơ sở trừu tượng cho các chứng từ kho
    │   ├── PhieuNhap.java             <- Phiếu nhập kho (đơn giá, thành tiền)
    │   ├── PhieuXuat.java             <- Phiếu xuất kho (giá vốn tính theo FIFO)
    │   └── DongBaoCao.java            <- Model hiển thị từng dòng trong báo cáo Nhập - Xuất - Tồn
    │
    ├── service\
    │   └── KhoHang.java               <- Nghiệp vụ chính: HashMap SKU, TreeMap ngày, Streams,
    │                                     synchronized, FIFO Deque, ScheduledExecutorService
    │
    ├── network\
    │   ├── BoXuLyKhachHang.java       <- Xử lý phiên kết nối của từng Client (giao thức NHAP, XUAT, TON...)
    │   ├── MayChuKho.java             <- Máy chủ TCP đa luồng (Server)
    │   └── KhachHangKho.java          <- Ứng dụng khách tương tác qua dòng lệnh (Client)
    │
    └── test\
        └── MoPhongDaKhach.java        <- Kiểm thử toàn diện Concurrency, FIFO, Streams, TCP Network
```

---

## 3. CHI TIẾT CÀI ĐẶT CÁC KỸ THUẬT QUAN TRỌNG

### 3.1. HashMap theo SKU và TreeMap theo ngày
* Trong `KhoHang.java`:
  ```java
  // Tra cứu theo SKU tức thời O(1)
  private final Map<String, MatHang> danhSachMatHang = new HashMap<>();

  // Tự động sắp xếp các chứng từ giao dịch theo ngày tăng dần
  private final TreeMap<LocalDate, List<PhieuKho>> soGiaoDichTheoNgay = new TreeMap<>();
  ```

### 3.2. Thuật toán định giá tồn kho FIFO bằng `Deque` các lô hàng
* Trong `MatHang.java`:
  ```java
  private final Deque<LoHang> cacLoHang = new ArrayDeque<>();
  ```
  - Khi nhập kho: `cacLoHang.addLast(loHangMoi)`
  - Khi xuất kho: Duyệt lấy từ lô cũ nhất `cacLoHang.peekFirst()` / `cacLoHang.pollFirst()` để trừ dần số lượng và nhân với đơn giá nhập của chính lô đó.
  - Giá vốn xuất kho = Tổng `(số lượng lấy từ lô * đơn giá nhập của lô)`.
  - Giá trị tồn kho hiện tại = Tổng giá trị các lô còn tồn trong Deque.

### 3.3. Đồng bộ hoá đồng thời (`synchronized`)
* Tránh xung đột cập nhật số lượng tồn khi nhiều Client cùng thao tác xuất/nhập:
  ```java
  public PhieuXuat xuatKho(...) throws XuatQuaTonException {
      // Đồng bộ hoá trên đối tượng mặt hàng cụ thể
      synchronized (matHang) {
          double giaVonXuat = matHang.xuatHangFifo(soLuong);
          // Tạo phiếu xuất an toàn
      }
  }
  ```

### 3.4. Luồng nền kiểm tồn định kỳ (`ScheduledExecutorService`)
* Trong `KhoHang.java`:
  ```java
  boLapLich.scheduleWithFixedDelay(() -> {
      kiemTraCanhBaoTon();
  }, 3, chuKyGiay, TimeUnit.SECONDS);
  ```
  Tự động lọc các mặt hàng vi phạm `laySoLuongTon() <= layMucTonToiThieu()` bằng Streams API, hiển thị cảnh báo lên màn hình console và đồng thời ghi xuống tệp `canh_bao_ton_kho.log`.

### 3.5. Ứng dụng mạng Socket TCP đa luồng
* Giao thức dòng văn bản (Text-based protocol) hỗ trợ:
  1. `NHAP <sku> <soLuong> <donGia> [ghiChu]`
  2. `XUAT <sku> <soLuong> [ghiChu]`
  3. `TON` hoặc `TON <sku>` (hiển thị chi tiết từng lô trong Deque)
  4. `TIM <từ khoá>` (Streams filter theo tên gần đúng)
  5. `BAOCAO <thang> <nam>` (Streams gom nhóm thống kê Nhập - Xuất - Tồn theo tháng)
  6. `TROGIUP` (Xem menu)
  7. `THOAT` (Ngắt kết nối)

---

## 4. HƯỚNG DẪN BIÊN DỊCH VÀ KHỞI CHẠY

### Cách 1: Sử dụng các file script `.bat` (Khuyên dùng trên Windows)
1. **Biên dịch**: Nhấp đúp chuột vào file `BienDich.bat`.
2. **Chạy kiểm thử tự động toàn diện**: Nhấp đúp chuột vào file `Chay_KiemThu.bat`.
3. **Chạy hệ thống Client - Server qua mạng**:
   - Mở Server: Nhấp đúp chuột vào `Chay_MayChu.bat`.
   - Mở Client: Nhấp đúp chuột vào `Chay_KhachHang.bat` (có thể mở nhiều cửa sổ Client cùng lúc để thử nghiệm đa khách).

### Cách 2: Chạy trực tiếp từ dòng lệnh (Terminal / PowerShell / CMD)
```powershell
# Chuyển vào thư mục dự án
cd D:\Java\baocaode03

# 1. Biên dịch
javac -encoding UTF-8 -d bin -sourcepath src src/model/*.java src/exception/*.java src/service/*.java src/network/*.java src/test/*.java

# 2. Khởi chạy Máy chủ TCP
java -Dfile.encoding=UTF-8 -cp bin network.MayChuKho 8888

# 3. Mở Khách hàng kết nối TCP (trên terminal khác)
java -Dfile.encoding=UTF-8 -cp bin network.KhachHangKho localhost 8888

# 4. Chạy bộ kiểm thử đa luồng tự động
java -Dfile.encoding=UTF-8 -cp bin test.MoPhongDaKhach
```

---

## 5. KẾT QUẢ KIỂM THỬ THỰC TẾ

Khi chạy file kiểm thử `MoPhongDaKhach.java`, toàn bộ 6 kịch bản đều đạt kết quả chính xác 100%:
1. **FIFO Valuation**: Nhập lô 1 (10 cái @ 100k) và lô 2 (10 cái @ 120k). Xuất 15 cái -> Giá vốn xuất FIFO chính xác là 1,600,000 VNĐ, tồn còn lại 5 cái trị giá 600,000 VNĐ.
2. **Ngoại lệ XuatQuaTonException**: Xuất 55 cái khi tồn chỉ còn 5 cái -> Bắt được đúng ngoại lệ `XuatQuaTonException` với đầy đủ thông tin mã SKU, số yêu cầu, số tồn hiện tại.
3. **Streams Search**: Tìm từ khoá "phím" trả về chính xác Bàn phím cơ Akko.
4. **Báo cáo tháng Streams & TreeMap**: Tính đúng tổng nhập, tổng xuất, tồn kho và giá trị tồn của toàn bộ danh mục mặt hàng.
5. **Kiểm thử Concurrency 10 luồng**: 5 luồng cùng nhập và 5 luồng cùng xuất đồng thời trên cùng 1 mặt hàng -> Không xuất hiện race condition, số lượng tồn cuối cùng trùng khớp 100% với giá trị kỳ vọng toán học.
6. **Mạng TCP Socket**: Nhiều Client gửi lệnh đồng thời qua Socket TCP nhận phản hồi tức thì và chính xác.
