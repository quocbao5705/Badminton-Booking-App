# Hướng Dẫn Kiểm Thử Toàn Diện Dự Án BadmiSpot (E2E & Unit Test)

Tài liệu này hướng dẫn kiểm tra chi tiết **toàn bộ mọi luồng, mọi màn hình, mọi phân quyền và các tình huống biên (edge cases)** của ứng dụng **BadmiSpot**.

---

## 1. Chuẩn bị & Chạy kiểm thử tự động (Unit Test + Build)

Mở **Terminal** trong Android Studio tại thư mục gốc `d:\BadmintonBookingApp` và chạy:

```powershell
# Chạy toàn bộ Unit Test + Build Debug APK
.\gradlew testDebugUnitTest assembleDebug
```

Hoặc chạy riêng file test logic chính [BadmiRepositoryTest.kt](file:///d:/BadmintonBookingApp/app/src/test/java/com/example/badmintonbookingapp/data/BadmiRepositoryTest.kt):

```powershell
.\gradlew testDebugUnitTest --tests "com.example.badmintonbookingapp.data.BadmiRepositoryTest"
```

### Các nhóm Unit Test tự động hiện có trong `BadmiRepositoryTest`
- Khởi tạo **10 cụm sân đối tác** và danh mục đồ thuê/bán kèm tại quầy.
- **Guest Browsing Mode:** Giữ nguyên `BookingDraft` khi người dùng đăng nhập từ bước xác nhận đặt sân.
- **Quên mật khẩu OTP 6 số & Đổi mật khẩu:** `requestPasswordResetOtp`, `confirmPasswordResetWithOtp`, `changePassword`.
- **Phân quyền Cổng Chủ sân & Check-in:** Chủ sân `bt1@badmispot.vn` chỉ quản lý và check-in được vé của `court_1`, bị từ chối khi check-in vé của `court_2`.
- **Flash Sale giờ trưa:** `setCourtOffPeakDiscount("court_1", 25)` giảm 25% khung `11:00–16:00` ngày thường.
- **Đặt sân Atomic & Chống trùng lịch (Double-booking):** Đặt giờ thường/giờ vàng/cuối tuần, cọc 30%, hoàn tiền 100% khi hủy trước >= 4h, giải phóng slot ngay.
- **Ghép trận Pro & Box Chat:** Chia đội cân kèo (`generateBalancedTeams`), tạo & bình chọn poll nhóm (`createMatchPoll`, `voteMatchPoll`), chặn tham gia kèo trùng giờ, đánh giá bạn chơi.

---

## 2. Bộ Tài Khoản & Dữ Liệu Test Chuẩn

### 2.1. Tài khoản Người chơi (Player)
| Vai trò | SĐT / Email | Mật khẩu | Ghi chú |
| :--- | :--- | :--- | :--- |
| Người chơi mẫu | `0908 190 228` / `minh.badmi@gmail.com` | `123456` | Nguyễn Minh (`Minh Smash`), 240 điểm thưởng |

### 2.2. Tài khoản Quản trị & 10 Chủ sân Đối tác (`MANAGER`)
| Cụm sân quản lý | Email đăng nhập | Mật khẩu | Mã sân (`managedCourtId`) |
| :--- | :--- | :--- | :--- |
| **Super Admin (Toàn bộ 10 sân)** | `admin@badmispot.vn` | `123456` | `ALL` |
| BadmiSpot Club Bình Thạnh | `bt1@badmispot.vn` | `bt1234` | `court_1` |
| CLB Cầu Lông Chu Văn An | `bt2@badmispot.vn` | `bt2345` | `court_6` |
| CLB Cầu Lông Tao Đàn Center | `q1a@badmispot.vn` | `q11234` | `court_7` |
| Đa Kao Arena (Quận 1) | `q1b@badmispot.vn` | `q12345` | `court_8` |
| Quang Trung Pro (Gò Vấp) | `gv1@badmispot.vn` | `gv1234` | `court_9` |
| Phan Văn Trị (Gò Vấp) | `gv2@badmispot.vn` | `gv2345` | `court_10` |
| Viettel H2 (Tân Bình) | `tb1@badmispot.vn` | `tb1234` | `court_2` |
| Hải Yến Q7 | `q7a@badmispot.vn` | `q71234` | `court_3` |
| BadmiArena Phú Nhuận | `pn1@badmispot.vn` | `pn1234` | `court_4` |
| Thảo Điền Club (Thủ Đức) | `td1@badmispot.vn` | `td1234` | `court_5` |

### 2.3. Mã ưu đãi (Voucher) & Vé QR mẫu
- **Voucher có sẵn:** `BADMI20K` (giảm 20.000đ từ 150K), `GIOVANG50` (giảm 50.000đ từ 200K), `SANGRE15K` (giảm 15.000đ từ 90K).
- **Mã nhập thêm (Claim Promo):** `TANTHU30K` (giảm 30.000đ từ 120K), `CLB40K` (giảm 40.000đ từ 180K).
- **Vé QR mẫu có sẵn:** `BMSP-8823` / `BADMI-QR-8823` (`court_1` - trạng thái `Sắp tới`).
- **OTP đăng ký SĐT demo:** Nhập mã hiển thị trên màn hình hoặc `1234` / `8823`.

---

## 3. Kịch Bản Kiểm Thử Chi Tiết Từng Ngóc Ngách (Manual E2E)

### Phần A: Guest Mode, Đăng nhập, Quên mật khẩu & Đổi mật khẩu
1. **Mở app lần đầu (Guest Browsing Mode):**
   - App mở thẳng vào **Trang chủ** ([HomeScreen.kt](file:///d:/BadmintonBookingApp/app/src/main/java/com/example/badmintonbookingapp/ui/screens/HomeScreen.kt)), không ép màn hình Login.
   - Kiểm tra xem tự do: Trang chủ, Bản đồ sân, Chi tiết sân, Sơ đồ chọn giờ, Danh sách kèo.
2. **Chặn đúng điểm chốt (Auth Guard + Giữ `BookingDraft`):**
   - Ở chế độ Khách, chọn 1 sân -> chọn `Sân 02` -> chọn khung giờ `18:00 - 19:00` -> sang **Xác nhận đặt sân** -> bấm **Tiến hành thanh toán**.
   - Kỳ vọng: Hiện thông báo yêu cầu đăng nhập và chuyển sang `LoginScreen`.
   - Đăng nhập bằng `0908 190 228` / `123456`.
   - Kỳ vọng: Sau khi đăng nhập thành công, app **tự quay lại thẳng màn hình Thanh toán** và **vẫn giữ nguyên `Sân 02` + `18:00 - 19:00`**.
3. **Quên mật khẩu 2 chiều (OTP 6 số + Gmail):**
   - Đăng xuất ở **Cài đặt** -> tại màn hình Đăng nhập bấm **Quên mật khẩu**.
   - Nhập `minh.badmi@gmail.com` -> bấm **Lấy mã OTP 6 số**.
   - Kỳ vọng: Hệ thống cấp mã OTP 6 số (hiển thị ngay để test), nhập sai báo lỗi, nhập đúng + mật khẩu mới >= 6 ký tự -> đổi thành công và đăng nhập được bằng mật khẩu mới.
   - Kiểm tra thêm tùy chọn **Gửi liên kết đặt lại mật khẩu qua Gmail** (với tài khoản Firebase Auth thật).
4. **Đổi mật khẩu trong Cài đặt:**
   - Vào **Hồ sơ** -> biểu tượng **Cài đặt** -> bấm **Đổi mật khẩu tài khoản** -> nhập sai mật khẩu cũ (báo lỗi) -> nhập đúng mật khẩu cũ + mật khẩu mới -> đăng xuất và đăng nhập lại bằng mật khẩu mới để xác nhận.
5. **Thẻ Khách ở tab Hồ sơ:**
   - Khi chưa đăng nhập, vào tab **Hồ sơ**: phải thấy thẻ **"Bạn đang ở chế độ Khách"** + nút **"Đăng nhập / Tạo tài khoản"**.

---

### Phần B: Trang chủ, Tìm kiếm & Bản đồ Native MapLibre 3D
1. **Trang chủ (`HomeScreen`):**
   - Khi đã đăng nhập và có vé `"Sắp tới"`, kiểm tra thẻ **Lịch sắp ra sân** hiện ở đầu trang, bấm **Vé QR** (mở thẳng vé) và **Chỉ đường** (mở Google Maps).
   - Bấm các chip lọc nhanh: `Tất cả`, `Bình Thạnh`, `Quận 1`, `Gò Vấp`, `Còn trống tối nay`, `Có thuê vợt/giày`, `Giá tốt`.
   - Kiểm tra badge `-15% giờ trưa` / `-25% giờ trưa` hiển thị trên card sân khi Chủ sân bật Flash Sale.
2. **Bản đồ Native MapLibre 3D (`CourtMapScreen`):**
   - Vào tab **Bản đồ**: kiểm tra popup xin quyền GPS tự động hiện nếu chưa cấp quyền.
   - Kiểm tra bản đồ vector 3D MapLibre tải mượt, hiển thị pin các sân đối tác và chấm xanh vị trí người dùng.
   - **Tìm địa điểm TP.HCM:** Bấm chip nhanh `Landmark 81`, `Chợ Bến Thành`, `ĐH Bách Khoa`, `Emart Gò Vấp` hoặc gõ địa điểm vào thanh tìm kiếm rồi nhấn Search -> camera bay tới khu vực đó.
   - **Tuyến đường OSRM:** Chạm vào 1 pin sân trên bản đồ hoặc trượt thẻ sân ở carousel bên dưới -> kiểm tra đường nối xanh lá vẽ theo đường phố thật và pill hiển thị `~X phút (Y km đường đi)`.
   - Chuyển **Dark Mode** ở Cài đặt -> quay lại Bản đồ kiểm tra style nền tối hoạt động bình thường.

---

### Phần C: Chi tiết sân, Sơ đồ chọn giờ, Đặt sân & Vé QR
1. **Chi tiết sân (`CourtDetailScreen`):**
   - Vuốt ngang **Gallery ảnh** ở header (nếu sân có nhiều ảnh sẽ thấy chấm chỉ báo trang).
   - Chuyển qua lại 3 tab: **Tổng quan & Giá** | **Đồ thuê** | **Đánh giá**.
   - Bấm **Gọi chủ sân**, **Chỉ đường Maps**, và **+ Viết đánh giá** -> kiểm tra đánh giá mới xuất hiện ngay.
2. **Sơ đồ sân & Khung giờ (`CourtBookingSlotScreen`):**
   - Chọn sân trên lưới **Sơ đồ sân thi đấu** 3 cột (`Sân 01`, `Sân 02`...), cảm nhận phản hồi rung nhẹ.
   - Kiểm tra khung giờ được chia rõ 3 buổi: **Buổi sáng (06:00 – 12:00)**, **Trưa / Chiều (12:00 – 17:00)**, **Tối Giờ Vàng (17:00 – 22:00)**.
   - Kiểm tra đặt lịch cố định nhiều tuần (`repeatWeeks`).
3. **Thuê đồ tại quầy & Ghi chú size/căng vợt (`BookingSummaryScreen`):**
   - Tăng số lượng **Giày**, **Vợt**, hoặc **Áo/Quần** -> kiểm tra dải chip chọn nhanh **Size giày (38–44)** / **Mức căng (9.5kg–11kg)** / **Size áo (M/L/XL)** xuất hiện ngay dưới món đồ đó.
   - Áp dụng voucher (`BADMI20K` hoặc claim `TANTHU30K`), kiểm tra số tiền giảm chính xác.
4. **Thanh toán (`PaymentMethodScreen` & `PaymentQrScreen`):**
   - Thử cả 3 chế độ: **Thanh toán đủ 100%**, **Cọc 30%** (xem phần còn lại thu tại quầy), và **Thanh toán tại quầy**.
   - Vào màn hình QR: kiểm tra đồng hồ đếm ngược giữ chỗ bắt đầu từ **`04:59`**.
   - Xác nhận đặt sân -> kiểm tra thông báo hệ thống Android (Notification) bật lên (trên Android 13+ cần cấp quyền `POST_NOTIFICATIONS`).
5. **Vé QR, Lưu ảnh & Chia sẻ (`BookingDetailQrScreen`):**
   - Mở chi tiết 1 vé `"Sắp tới"`:
     - Bấm **Lưu ảnh QR** -> kiểm tra ảnh QR được lưu vào Thư viện ảnh (`Pictures/BadmiSpot`).
     - Bấm **Chia sẻ vé** -> kiểm tra hộp thoại Share hệ thống hiện đầy đủ thông tin vé.
     - Thử **Đổi giờ chơi / Đổi số sân** (với vé còn >= 4h) và **Hủy lịch** -> kiểm tra khung giờ cũ được giải phóng ngay.

---

### Phần D: Ghép trận Pro, Biểu đồ Radar 5 trục & Box Chat
1. **Hồ sơ vận động viên & Radar 5 trục (`EditProfileScreen` & `MemberProfileBottomSheet`):**
   - Vào **Hồ sơ** -> **Chỉnh sửa hồ sơ**: kéo 5 thanh trượt kỹ năng (`1..10`), xem `BadmiSkillRadarChart` cập nhật trực tiếp theo thời gian thực.
   - Cập nhật **Theo dõi đan cước & cây vợt** (loại cước, mức căng kg, ngày đan gần nhất) -> Lưu hồ sơ.
   - Trong 1 kèo đấu, chạm vào avatar thành viên khác -> kiểm tra `BadmiSkillRadarChart` hiện đúng chỉ số và thử bấm **Kết bạn đánh cặp (Buddy)**.
2. **Quản lý kèo nâng cao (`MatchDetailScreen`):**
   - Với tư cách **Chủ kèo**:
     - Bật/tắt **Tuyển gấp** (`isUrgent`) -> kiểm tra kèo được đẩy lên đầu danh sách ở Trang chủ.
     - Bấm **Chia đội cân kèo** -> xem 2 đội A/B được chia cân bằng theo điểm 5 trục.
     - Bấm **Bảng điểm BWF** -> nhập tỷ số set (ví dụ 21–18) -> bấm **Lưu Set** -> kiểm tra kết quả set hiện ngay trên màn hình kèo.
     - Bấm **Chia tiền sân & cầu** -> nhập tiền sân + số ống cầu -> bấm **Gửi vào Chat**.
     - Bấm **Chia sẻ** ở góc trên phải -> kiểm tra Share sheet kèm link Google Maps.
   - **Duyệt vào phòng & Hàng chờ:**
     - Với kèo bật `requiresApproval`: bấm **Xin vào phòng** -> đăng nhập tài khoản Chủ kèo để **Duyệt** hoặc **Từ chối**.
     - Với kèo đã đủ người: bấm **Vào hàng chờ**.
3. **Box Chat nhóm (`MatchWaitingRoomScreen`):**
   - Gửi tin nhắn văn bản, bấm gợi ý nhanh, bấm **Gửi địa chỉ sân**.
   - Bấm icon **Ảnh** -> chọn ảnh từ thư viện máy -> kiểm tra ảnh hiển thị trong bong bóng chat.
   - Bấm icon **Poll (Bình chọn)** trên TopBar -> tạo câu hỏi bình chọn 2 lựa chọn -> các thành viên bấm bình chọn và xem tỷ lệ `%` cập nhật ngay.
   - Bấm **Thích / Hay** dưới tin nhắn để thả cảm xúc; với Chủ kèo bấm **Ghim** -> kiểm tra banner ghim hiện trên đầu khung chat.

---

### Phần E: Cổng Chủ sân Đối tác Pro (`ManagerDashboardScreen`)
1. **Đăng nhập phân quyền theo sân:**
   - Vào **Hồ sơ** -> **Cổng Chủ sân Đối tác** -> đăng nhập `bt1@badmispot.vn` / `bt1234`.
   - Kỳ vọng: Chỉ thấy dữ liệu của `BadmiSpot Club Bình Thạnh` (`court_1`).
2. **Check-in & Quét QR Camera (`CameraX` + `ML Kit Barcode`):**
   - Vào tab **Check-in**:
     - Thử nhập mã vé của sân khác (ví dụ vé đặt ở `court_2`): hệ thống phải **từ chối** với thông báo vé không thuộc cụm sân bạn quản lý.
     - Thử nhập `BMSP-8823` hoặc bấm **Quét QR Camera** -> cấp quyền Camera -> đưa camera vào mã QR vé `BADMI-QR-8823` (hiển thị trên máy khác/màn hình khác) -> tự nhận diện và check-in thành công.
   - Đăng nhập bằng `admin@badmispot.vn` / `123456` -> kiểm tra **Super Admin** có thể lọc cả 10 sân và check-in bất kỳ vé nào.
3. **Biểu đồ Doanh thu 7 ngày & Flash Sale giờ trưa:**
   - Vào tab **Đơn & Doanh thu**: kiểm tra **Biểu đồ doanh thu 7 ngày** vẽ đủ cột T2–CN.
   - Vào tab **Cấu hình sân**: bấm bật **Flash Sale giờ trưa** `-15%` hoặc `-25%` -> quay ra luồng Người chơi mở lại khung giờ của sân đó để xác nhận giá khung `11:00–16:00` ngày thường đã được giảm đúng %.

---

## 4. Checklist Kiểm Tra Nhanh Trước Khi Đóng Gói Release
- [ ] `.\gradlew testDebugUnitTest assembleDebug` thành công không lỗi.
- [ ] Không còn emoji màu mè hay ký tự `★` trong giao diện, toàn bộ dùng icon vector Material.
- [ ] Không có thanh nút dưới (`bottomBar`) nào bị đè lên thanh điều hướng hệ thống Android.
- [ ] `firestore.rules` đã deploy lên Firebase project `badmispot`.
- [ ] Test trên cả **Light Mode** và **Dark Mode** ở màn hình Bản đồ, Trang chủ, Box Chat và Hồ sơ.
