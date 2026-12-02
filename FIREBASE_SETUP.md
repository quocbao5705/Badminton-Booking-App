# Hướng dẫn Kết nối Firebase (Cloud Firestore + Đăng nhập Google/Gmail thật)

Ứng dụng **BadmiSpot** đã được tích hợp sẵn toàn bộ mã nguồn **Firebase Auth (Google Sign-In + Gmail/Mật khẩu + Xác thực Email + Quên mật khẩu miễn phí)** và **Cloud Firestore (Realtime Sync + Transaction chống đặt trùng giờ)**.

Tất cả các tính năng trên đều hoạt động **100% MIỄN PHÍ** trên gói **Firebase Spark Plan** (không cần thẻ Visa, không tốn phí SMS OTP).

---

## Bước 1: Tạo dự án Firebase miễn phí (2 phút)
1. Truy cập [Firebase Console](https://console.firebase.google.com/) và đăng nhập bằng tài khoản Google của nhóm.
2. Nhấn **Create a project (Tạo dự án)** → đặt tên `BadmiSpot` → bỏ chọn Google Analytics (cho nhanh) → **Create project**.
3. Chọn biểu tượng **Android** để thêm ứng dụng:
   - **Android package name:** `com.example.badmintonbookingapp` *(phải khớp chính xác 100%)*
   - **App nickname:** `BadmiSpot Android`
   - **Debug signing certificate SHA-1:** *(Bắt buộc để bấm nút "Tiếp tục với Google (Gmail)")*
     - Lấy SHA-1 bằng cách mở Terminal trong Android Studio và chạy:
       ```bash
       ./gradlew signingReport
       ```
     - Copy dòng `SHA1:` của mục `Variant: debug` dán vào Firebase Console.
4. Tải tệp **`google-services.json`** về và đặt vào đúng đường dẫn:
   ```text
   d:\BadmintonBookingApp\app\google-services.json
   ```
5. Nhấn **Sync Project with Gradle Files** trong Android Studio. *(Plugin `com.google.gms.google-services` trong `app/build.gradle.kts` sẽ tự động kích hoạt ngay khi phát hiện tệp `google-services.json`!)*.

---

## Bước 2: Bật Đăng nhập Gmail & Google (Firebase Authentication)
1. Trong menu bên trái Firebase Console → chọn **Build → Authentication → Get started**.
2. Ở tab **Sign-in method**, bật **2 phương thức**:
   - **Email/Password:** Bật *Enable* → **Save**. *(Tự động hỗ trợ đăng ký Gmail thật, gửi Email xác thực thật và gửi Email đặt lại mật khẩu thật miễn phí!)*.
   - **Google:** Bật *Enable* → chọn **Support email for project** (Gmail của bạn) → **Save**.
3. *(Tùy chọn)* Sau khi bật Google Sign-In, tải lại tệp `google-services.json` mới nhất chép đè vào `app/google-services.json` để có sẵn `default_web_client_id`.

---

## Bước 3: Khởi tạo Cloud Firestore (CSDL Đa người dùng Thời gian thực)
1. Chọn **Build → Firestore Database → Create database**.
2. Chọn Location gần Việt Nam nhất: **`asia-southeast1 (Singapore)`**.
3. Chọn **Start in test mode** (cho giai đoạn phát triển/bảo vệ) rồi vào tab **Rules** dán bộ luật bảo mật sau để người đã đăng nhập được đọc/ghi dữ liệu:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Danh sách sân, đánh giá & voucher cho phép mọi người xem
    match /courts/{courtId} {
      allow read: if true;
      allow write: if request.auth != null;
    }
    match /court_reviews/{reviewId} {
      allow read: if true;
      allow write: if request.auth != null;
    }
    match /vouchers/{voucherId} {
      allow read: if true;
      allow write: if request.auth != null;
    }
    // Khóa slot, đặt sân, ghép trận, chat, đơn hàng, hồ sơ yêu cầu đã đăng nhập Firebase
    match /{collection}/{docId} {
      allow read, write: if request.auth != null;
    }
  }
}
```

4. **Tự động nạp dữ liệu lần đầu:** Ngay lần chạy app đầu tiên sau khi nối Firebase, `BadmiFirebaseService.ensureCloudSeedIfEmpty()` sẽ tự động tạo sẵn danh sách sân TP.HCM, đánh giá, kèo mẫu và voucher lên Cloud Firestore!

---

## Bước 4: Kịch bản Demo 2 Máy Thời gian thực (Ăn điểm tuyệt đối khi bảo vệ)
1. **Máy 1 (Người chơi A):** Đăng nhập bằng Gmail thật (hoặc nút *Tiếp tục với Google*) → Cấp quyền GPS → Xem khoảng cách `km` thật tới từng sân → Chọn Sân 02 khung `18:00 - 19:00` → Đặt sân qua VietQR.
2. **Máy 2 (Người chơi B - đăng nhập bằng Gmail khác):**
   - Vào đúng Sân 02 ngày đó → Thấy khung `18:00 - 19:00` **tự động chuyển ĐỎ ("Đã đặt kín") trong 1 giây**!
   - Tham gia cùng 1 kèo đấu với Máy 1 → Vào **Phòng chờ** nhắn tin qua lại thời gian thực giữa 2 máy!
3. **Máy Quản lý (`admin@badmispot.vn`):**
   - Đăng ký hoặc đăng nhập tài khoản có email `admin@badmispot.vn` (hệ thống tự cấp quyền `MANAGER` hoặc chỉnh field `role: "MANAGER"` trong Firestore `users/{uid}`).
   - Mở **Quầy Quản lý Cụm Sân** → Nhập mã vé `BMSP-xxxx` của Máy 1 → Bấm **Duyệt CK** & **Check-in QR** → Máy 1 lập tức đổi trạng thái vé sang **"Đã hoàn thành"**!
