package com.example.badmintonbookingapp.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.badmintonbookingapp.data.BadmiRepository
import com.example.badmintonbookingapp.model.BookingItem

/**
 * BroadcastReceiver kích hoạt trước giờ ra sân 1 tiếng:
 * Hiển thị thông báo đẩy trên điện thoại (Android Notification) & thêm vào mục thông báo của app.
 */
class BookingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val bookingId = intent.getStringExtra(BookingReminderScheduler.EXTRA_BOOKING_ID).orEmpty()
        val bookingCode = intent.getStringExtra(BookingReminderScheduler.EXTRA_BOOKING_CODE).orEmpty()
        if (bookingId.isBlank() || bookingCode.isBlank()) return

        // Bỏ qua nếu đơn đã bị hủy trong kho dữ liệu đang mở
        val existingInMemory = BadmiRepository.bookingsState.find { it.id == bookingId }
        if (existingInMemory?.status == "Đã hủy") return

        val booking = existingInMemory ?: BookingItem(
            id = bookingId,
            userId = "",
            customerName = intent.getStringExtra(BookingReminderScheduler.EXTRA_CUSTOMER_NAME).orEmpty(),
            customerPhone = intent.getStringExtra(BookingReminderScheduler.EXTRA_CUSTOMER_PHONE).orEmpty(),
            bookingCode = bookingCode,
            courtId = "",
            courtName = intent.getStringExtra(BookingReminderScheduler.EXTRA_COURT_NAME).orEmpty(),
            courtNumber = intent.getStringExtra(BookingReminderScheduler.EXTRA_COURT_NUMBER).orEmpty(),
            address = intent.getStringExtra(BookingReminderScheduler.EXTRA_ADDRESS).orEmpty(),
            date = intent.getStringExtra(BookingReminderScheduler.EXTRA_DATE).orEmpty(),
            dateKey = intent.getStringExtra(BookingReminderScheduler.EXTRA_DATE_KEY).orEmpty(),
            timeSlot = intent.getStringExtra(BookingReminderScheduler.EXTRA_TIME_SLOT).orEmpty(),
            durationHours = intent.getIntExtra(BookingReminderScheduler.EXTRA_DURATION_HOURS, 1),
            totalPrice = intent.getIntExtra(BookingReminderScheduler.EXTRA_TOTAL_PRICE, 0),
            paidAmount = intent.getIntExtra(BookingReminderScheduler.EXTRA_PAID_AMOUNT, 0),
            status = "Sắp tới",
            paymentMethod = intent.getStringExtra(BookingReminderScheduler.EXTRA_PAYMENT_METHOD).orEmpty(),
            paymentStatus = intent.getStringExtra(BookingReminderScheduler.EXTRA_PAYMENT_STATUS).orEmpty(),
            qrCode = intent.getStringExtra(BookingReminderScheduler.EXTRA_QR_CODE).orEmpty(),
            extrasSummary = intent.getStringExtra(BookingReminderScheduler.EXTRA_EXTRAS_SUMMARY).orEmpty(),
        )

        // Hiện thông báo nhắc giờ trên điện thoại & lưu thông báo trong app
        if (BadmiRepository.appSettingsState.value.notificationsEnabled) {
            BadmiShareAndNotifyHelper.showOneHourReminderNotification(context, booking)
            BadmiRepository.addNotification(
                title = "Sắp tới giờ ra sân sau 1 tiếng (${booking.bookingCode})",
                message = "${booking.courtName} • ${booking.courtNumber} lúc ${booking.timeSlot}. Nhớ mang mã QR ${booking.qrCode} để check-in.",
                category = "Nhắc hẹn",
                targetUserId = booking.userId,
            )
        }
    }
}
