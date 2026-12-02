# BadmiSpot - Ứng dụng Đặt Sân Cầu Lông, Ghép Trận & Cửa Hàng Thể Thao 🏸

Ứng dụng di động Android hoàn chỉnh giúp người chơi tìm kiếm & đặt sân cầu lông theo khung giờ thực tế, ghép kèo giao lưu cộng đồng, mua sắm dụng cụ thể thao và hỗ trợ Chủ sân soát vé Check-in mã QR. Dự án được xây dựng bằng **Kotlin**, **Jetpack Compose (Material 3)**, kiến trúc **MVVM** và lưu trữ bền vững **SQLite (Offline-First)**.

---

## 📱 Tổng quan kỹ thuật

- **Nền tảng:** Android (Min SDK 24 – Android 7.0+)
- **Ngôn ngữ & UI:** Kotlin 2.2, Jetpack Compose Material 3, Navigation Compose
- **Kiến trúc phần mềm:** Single-Activity + **MVVM** (`Compose Screens` → `BadmiViewModel` → `BadmiRepository` → `BadmiFirebaseService` + `BadmiDatabaseHelper` Offline Cache)
- **Cơ sở dữ liệu đám mây đa người dùng:** **Firebase Authentication** (Google Sign-In / Gmail + Xác thực Email + Quên mật khẩu thật) & **Cloud Firestore** (Realtime Listeners + Atomic Transactions chống đặt trùng giờ và quá số người ghép kèo), kết hợp **SQLite Offline Cache** khi mất mạng
- **Định vị GPS thật:** `FusedLocationProviderClient` + `android.location.Location.distanceBetween()` tính khoảng cách thực tế làm tròn 1 chữ số thập phân (VD: `1.2 km`), tự fallback an toàn về trung tâm TP.HCM (`10.7769, 106.7009`) khi chưa cấp quyền GPS
- **Điểm nhấn thuật toán:** Tự hiện thực bộ mã hóa **QR Code chuẩn ISO/IEC 18004** (trường hữu hạn Reed-Solomon `GF(256)`) và chuỗi thanh toán **EMVCo Napas VietQR (`CRC-16/CCITT-FALSE`)** thuần Kotlin, quét được bằng ứng dụng ngân hàng thật mà không phụ thuộc thư viện ngoài
- **Giao diện:** Hỗ trợ đầy đủ **Light Mode & Dark Mode**, hệ thống màu thương hiệu BadmiSpot Emerald & Mint (`#0F6B4D`, `#2EC486`)
- **Hướng dẫn kết nối Firebase Cloud:** Xem chi tiết 4 bước trong tệp [`FIREBASE_SETUP.md`](./FIREBASE_SETUP.md)

---

## 🔑 Tài khoản mẫu dùng để Demo & Kiểm thử

Ứng dụng hỗ trợ **đa tài khoản & phân quyền vai trò** lưu trực tiếp trong bảng `users` (có thể đăng ký thêm tài khoản mới hoặc chuyển nhanh trong màn *Đăng nhập* / *Cài đặt*):

| Vai trò | Tài khoản (SĐT / Email) | Mật khẩu | Quyền hạn nổi bật |
| :--- | :--- | :--- | :--- |
| **Người chơi (Player)** | `0908 190 228` hoặc `minh.badmi@gmail.com` | `123456` | Đặt sân, thuê thêm vợt/cầu, áp mã giảm giá, ghép trận & chat, mua sắm BadmiStore, tích điểm thưởng |
| **Chủ sân / Lễ tân (Manager)** | `0909 888 999` hoặc `admin@badmispot.vn` | `123456` | Mở **Quầy Quản lý Cụm Sân**: Soát vé Check-in bằng mã `BMSP-xxxx` / `QR`, xem thống kê doanh thu, điều phối lịch đặt & xuất kho đơn hàng |

- **Mã khuyến mãi (Promo Codes) có thể nhập thêm:** `TANTHU30K` (giảm 30K), `CLB40K` (giảm 40K đặt sân), cùng các mã có sẵn `BADMI20K`, `GIOVANG50`, `FREESHIPSP`.

---

## ✨ Các phân hệ chức năng hoàn chỉnh (33 màn hình)

### 1. Đặt sân thông minh & Thanh toán VietQR (`Core Booking`)
- **Tìm kiếm, Lọc nâng cao & Bản đồ (`SearchFilterScreen`, `SearchResultsScreen`, `CourtMapScreen`):** Lọc theo Quận/Khu vực, bán kính (km), mức giá, loại mặt sân (Thảm BWF, PVC, Sàn gỗ), tiện ích đi kèm; bản đồ tương tác hỗ trợ cả nền sáng/tối và mở Google Maps chỉ đường.
- **Chọn sân & Khung giờ thực tế (`CourtBookingSlotScreen`):** Tự động khóa các khung giờ đã qua trong ngày, chặn đặt trùng slot (`booked_slots`), tính giá linh hoạt theo **Ưu đãi sáng / Giờ vàng / Phụ thu cuối tuần (+15K)**.
- **Dịch vụ thuê thêm & Hóa đơn (`BookingSummaryScreen`):** Tùy chọn thuê vợt Carbon, mua ống cầu giao lưu, nước điện giải tại sân, ghi chú cho lễ tân và áp mã giảm giá theo phạm vi (`BOOKING`).
- **Thanh toán đa kênh (`PaymentMethodScreen`, `PaymentQrScreen`):** Sinh mã **VietQR Napas CRC-16** có đếm ngược giữ chỗ hoặc chọn **Thanh toán tại quầy lễ tân** (`Chờ thu tại sân`), tự động cộng điểm tích lũy và giải phóng slot nếu hủy lịch.

### 2. Quầy Lễ tân & Quản lý Cụm sân (`Manager Portal`)
- **Soát vé Check-in QR (`ManagerDashboardScreen`):** Nhập hoặc chọn mã vé `BMSP-xxxx` / `BADMI-QR-xxxx` để xác thực trạng thái vé, chống check-in trùng hoặc vé đã hủy, cập nhật trạng thái thu tiền & thời điểm nhận sân.
- **Thống kê vận hành & Xử lý đơn hàng:** Tổng hợp doanh thu đặt sân + doanh thu cửa hàng theo thời gian thực, duyệt chuyển trạng thái giao hàng BadmiStore (`Đang chuẩn bị hàng` → `Đang giao hàng` → `Đã giao hàng`).

### 3. Ghép trận cộng đồng & Phòng chờ (`Matchmaking`)
- **Danh sách & Bộ lọc kèo đấu (`MatchListScreen`, `CreateMatchScreen`):** Lọc theo thể thức (Đánh đơn, Đánh đôi, Đôi nam nữ), trình độ, trạng thái còn chỗ / đã tham gia.
- **Kiểm soát quyền Phòng chờ (`MatchDetailScreen`, `MatchWaitingRoomScreen`, `MatchRatingScreen`):** Chỉ thành viên đã tham gia hoặc Chủ kèo mới được mở khóa Phòng chờ chat thời gian thực & gửi đánh giá sau trận; Chủ kèo có quyền chốt danh sách sớm.

### 4. Cửa hàng dụng cụ thể thao (`BadmiStore`)
- **Sản phẩm & Giỏ hàng đa phân loại (`ShopScreen`, `ProductDetailScreen`, `CartScreen`):** Hỗ trợ chọn kích cỡ giày / thông số vợt độc lập trong giỏ hàng, chọn/nhập mã Freeship ngay tại giỏ, thanh toán qua **VietQR** hoặc **COD (Thanh toán khi nhận hàng)** và hủy đơn khi đang chuẩn bị hàng (`OrderHistoryScreen`).

### 5. Xác thực Đa tài khoản, OTP SMS & Cá nhân hóa
- Đăng ký kiểm tra trùng số điện thoại, sinh mã **OTP 4 số động** qua thẻ SMS mô phỏng (`OtpScreen`), khảo sát trình độ đầu vào (`SkillAssessmentScreen`), quản lý hồ sơ, sân yêu thích, thông báo và khôi phục dữ liệu gốc SQLite 1 chạm (`SettingsScreen`).

---

## 🗂️ Cấu trúc thư mục mã nguồn (Kiến trúc MVVM)

```text
app/src/main/java/com/example/badmintonbookingapp/
├── data/
│   ├── BadmiDatabaseHelper.kt          # CSDL SQLite v2 (13 bảng chuẩn hóa & seed dữ liệu)
│   ├── BadmiRepository.kt              # Tầng Repository xử lý toàn bộ nghiệp vụ & đồng bộ SQLite
│   ├── BadmiData.kt                    # Facade kết nối nhanh tầng dữ liệu
│   └── BadmiSeedData.kt                # Dữ liệu khởi tạo (Sân, Sản phẩm, Kèo đấu, Tài khoản)
├── model/
│   └── BadmiModels.kt                  # Toàn bộ Data Models & trạng thái nghiệp vụ
├── ui/
│   ├── viewmodel/
│   │   └── BadmiViewModel.kt           # Lifecycle-aware MVVM ViewModel
│   ├── components/
│   │   ├── BadmiComponents.kt          # Design System Components & BadmiResImage
│   │   └── BadmiQrEncoder.kt           # Bộ mã hóa QR ISO/IEC 18004 & EMVCo VietQR CRC-16
│   ├── navigation/
│   │   └── BadmiNavGraph.kt            # Điều hướng 33 màn hình & FigmaScreensExplorer
│   ├── screens/
│   │   ├── AuthAndOnboardingScreens.kt # Welcome, Login, Register, Dynamic SMS OTP, Skill
│   │   ├── HomeScreen.kt               # Trang chủ, Offline Banner, Sân nổi bật
│   │   ├── SearchAndMapScreens.kt      # Lọc nâng cao, Kết quả tìm kiếm, Bản đồ, Chi tiết sân
│   │   ├── CourtBookingSlotScreen.kt   # Chọn ngày/sân/giờ, Dịch vụ thuê thêm, Xác nhận đơn
│   │   ├── PaymentAndSuccessScreens.kt # VietQR, MoMo, VNPay, COD, Thanh toán tại quầy
│   │   ├── BookingsScreens.kt          # Quản lý lịch hẹn, Vé điện tử QR, Đặt lại sân, Hủy lịch
│   │   ├── MatchScreens.kt             # Ghép trận, Tạo kèo, Phòng chờ Chat, Đánh giá trận
│   │   ├── ShopScreens.kt              # BadmiStore, Chi tiết SP, Giỏ hàng đa size, Đơn hàng
│   │   ├── ManagerDashboardScreen.kt   # Quầy Lễ tân Check-in QR, Doanh thu & Điều phối đơn
│   │   ├── ProfileScreens.kt           # Hồ sơ, Điểm thưởng, Voucher, Thông báo, Cài đặt
│   │   └── EmptyAndSystemScreens.kt    # Trạng thái rỗng, Kiểm tra kết nối mạng & Design System
│   └── theme/
│       ├── Color.kt                    # Bảng màu ngữ nghĩa hỗ trợ Light & Dark Mode
│       ├── Theme.kt                    # Cấu hình Material 3 Theme
│       └── Type.kt                     # Hệ thống Typography
├── util/
│   └── BadmiNetworkMonitor.kt          # Theo dõi trạng thái mạng thời gian thực (ConnectivityManager)
└── MainActivity.kt                     # Điểm khởi chạy ứng dụng kết nối ViewModelProvider
```

---

## 🧪 Kiểm thử & Hướng dẫn chạy dự án

1. **Chạy ứng dụng trên Android Studio:**
   - Mở thư mục dự án trong Android Studio (JDK 17+).
   - Nhấn **Sync Project with Gradle Files** rồi bấm **Run (`Shift + F10`)** trên máy ảo hoặc thiết bị thật.

2. **Chạy bộ Kiểm thử tự động (Unit Tests & Instrumented Tests):**
   ```bash
   # Chạy kiểm thử nghiệp vụ Repository, ViewModel & bộ mã hóa VietQR/QR
   ./gradlew testDebugUnitTest

   # Chạy kiểm thử tích hợp SQLite & Giao diện Compose trên máy ảo/thiết bị
   ./gradlew connectedDebugAndroidTest
   ```

3. **Dọn dẹp Git trước khi nộp bài (nếu trên repo cũ còn lưu `.idea`):**
   ```bash
   git rm -r --cached .idea
   git branch -d master
   ```

---

## 👥 Thành viên thực hiện nhóm

| STT | Họ và tên | MSSV | Vai trò & Phân hệ phụ trách |
| :-: | :--- | :--- | :--- |
| 1 | *(Điền tên thành viên 1)* | *(MSSV)* | Nhóm trưởng • Kiến trúc MVVM, SQLite & Luồng Đặt sân / VietQR |
| 2 | *(Điền tên thành viên 2)* | *(MSSV)* | Phân hệ Ghép trận cộng đồng, Phòng chờ Chat & Bản đồ sân |
| 3 | *(Điền tên thành viên 3)* | *(MSSV)* | Phân hệ Cửa hàng BadmiStore, Giỏ hàng, Voucher & Kiểm thử |
| 4 | *(Điền tên thành viên 4)* | *(MSSV)* | Phân hệ Xác thực OTP, Hồ sơ, Quầy Quản lý Sân & Báo cáo Figma |
