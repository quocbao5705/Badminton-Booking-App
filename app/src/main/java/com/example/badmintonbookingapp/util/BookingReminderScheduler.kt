package com.example.badmintonbookingapp.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.badmintonbookingapp.data.BadmiDateUtils
import com.example.badmintonbookingapp.model.BookingItem

/**
 * Lên lịch & hủy thông báo nhắc hẹn trước 1 tiếng (60 phút) trước giờ ra sân.
 * Khi đến giờ nhắc, [BookingReminderReceiver] sẽ hiển thị thông báo trên điện thoại qua app.
 */
object BookingReminderScheduler {
    const val REMINDER_LEAD_TIME_MS = 60L * 60L * 1000L // 1 tiếng = 60 phút

    const val EXTRA_BOOKING_ID = "extra_booking_id"
    const val EXTRA_BOOKING_CODE = "extra_booking_code"
    const val EXTRA_COURT_NAME = "extra_court_name"
    const val EXTRA_COURT_NUMBER = "extra_court_number"
    const val EXTRA_ADDRESS = "extra_address"
    const val EXTRA_DATE = "extra_date"
    const val EXTRA_DATE_KEY = "extra_date_key"
    const val EXTRA_TIME_SLOT = "extra_time_slot"
    const val EXTRA_DURATION_HOURS = "extra_duration_hours"
    const val EXTRA_TOTAL_PRICE = "extra_total_price"
    const val EXTRA_PAID_AMOUNT = "extra_paid_amount"
    const val EXTRA_PAYMENT_METHOD = "extra_payment_method"
    const val EXTRA_PAYMENT_STATUS = "extra_payment_status"
    const val EXTRA_QR_CODE = "extra_qr_code"
    const val EXTRA_CUSTOMER_NAME = "extra_customer_name"
    const val EXTRA_CUSTOMER_PHONE = "extra_customer_phone"
    const val EXTRA_EXTRAS_SUMMARY = "extra_extras_summary"
    const val EXTRA_RECIPIENT_EMAIL = "extra_recipient_email"

    /**
     * Tính thời điểm bắn nhắc hẹn (trước giờ bắt đầu đúng 1 tiếng).
     * Trả về null nếu lịch đã qua hoặc chỉ còn dưới 1 tiếng nữa là bắt đầu.
     */
    fun computeReminderTriggerAtMillis(
        dateKey: String,
        timeSlot: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long? {
        val startMillis = BadmiDateUtils.bookingStartMillis(dateKey, timeSlot) ?: return null
        val triggerAt = startMillis - REMINDER_LEAD_TIME_MS
        return if (triggerAt > nowMillis) triggerAt else null
    }

    /**
     * Đặt lịch nhắc hẹn trước 1 tiếng cho đơn đặt sân.
     * Trả về timestamp thời điểm nhắc nếu đặt thành công, hoặc null nếu lịch dưới 1 tiếng/không hợp lệ.
     */
    fun scheduleOneHourReminder(
        context: Context,
        booking: BookingItem,
        recipientEmail: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long? {
        if (booking.status == "Đã hủy") return null
        val triggerAt = computeReminderTriggerAtMillis(booking.dateKey, booking.timeSlot, nowMillis)
            ?: return null

        return runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
            val pendingIntent = buildPendingIntent(context, booking, recipientEmail, PendingIntent.FLAG_UPDATE_CURRENT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
            triggerAt
        }.getOrNull()
    }

    /** Hủy lịch nhắc hẹn khi khách hủy sân hoặc đổi sang giờ mới. */
    fun cancelReminder(context: Context, bookingId: String) {
        if (bookingId.isBlank()) return
        runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, BookingReminderReceiver::class.java).apply {
                action = "com.example.badmintonbookingapp.ACTION_BOOKING_REMINDER_$bookingId"
            }
            val flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            val existing = PendingIntent.getBroadcast(context, bookingId.hashCode(), intent, flags)
            if (existing != null) {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        booking: BookingItem,
        recipientEmail: String,
        extraFlag: Int,
    ): PendingIntent {
        val intent = Intent(context, BookingReminderReceiver::class.java).apply {
            action = "com.example.badmintonbookingapp.ACTION_BOOKING_REMINDER_${booking.id}"
            putExtra(EXTRA_BOOKING_ID, booking.id)
            putExtra(EXTRA_BOOKING_CODE, booking.bookingCode)
            putExtra(EXTRA_COURT_NAME, booking.courtName)
            putExtra(EXTRA_COURT_NUMBER, booking.courtNumber)
            putExtra(EXTRA_ADDRESS, booking.address)
            putExtra(EXTRA_DATE, booking.date)
            putExtra(EXTRA_DATE_KEY, booking.dateKey)
            putExtra(EXTRA_TIME_SLOT, booking.timeSlot)
            putExtra(EXTRA_DURATION_HOURS, booking.durationHours)
            putExtra(EXTRA_TOTAL_PRICE, booking.totalPrice)
            putExtra(EXTRA_PAID_AMOUNT, booking.paidAmount)
            putExtra(EXTRA_PAYMENT_METHOD, booking.paymentMethod)
            putExtra(EXTRA_PAYMENT_STATUS, booking.paymentStatus)
            putExtra(EXTRA_QR_CODE, booking.qrCode)
            putExtra(EXTRA_CUSTOMER_NAME, booking.customerName)
            putExtra(EXTRA_CUSTOMER_PHONE, booking.customerPhone)
            putExtra(EXTRA_EXTRAS_SUMMARY, booking.extrasSummary)
            putExtra(EXTRA_RECIPIENT_EMAIL, recipientEmail.trim())
        }
        return PendingIntent.getBroadcast(
            context,
            booking.id.hashCode(),
            intent,
            extraFlag or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
