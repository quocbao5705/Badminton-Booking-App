package com.example.badmintonbookingapp.util

import android.content.Context
import com.example.badmintonbookingapp.BuildConfig
import com.example.badmintonbookingapp.model.BookingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Locale

data class EmailJsConfig(
    val serviceId: String = "",
    val templateId: String = "",
    val reminderTemplateId: String = "",
    val publicKey: String = "",
    val accessToken: String = "",
) {
    val isConfigured: Boolean
        get() = serviceId.isNotBlank() && templateId.isNotBlank() && publicKey.isNotBlank()

    val effectiveReminderTemplateId: String
        get() = reminderTemplateId.ifBlank { templateId }
}

/**
 * Dịch vụ gửi email tự động qua EmailJS REST API:
 * 1. Xác nhận đặt sân / thanh toán thành công ngay khi khách chốt đơn.
 * 2. Nhắc lịch ra sân trước 1 tiếng (được gọi bởi BookingReminderReceiver).
 */
object BadmiEmailService {
    private const val EMAILJS_ENDPOINT = "https://api.emailjs.com/api/v1.0/email/send"
    private const val PREFS_NAME = "badmispot_emailjs_prefs"
    private const val KEY_SERVICE_ID = "service_id"
    private const val KEY_TEMPLATE_ID = "template_id"
    private const val KEY_REMINDER_TEMPLATE_ID = "reminder_template_id"
    private const val KEY_PUBLIC_KEY = "public_key"
    private const val KEY_ACCESS_TOKEN = "access_token"

    fun loadConfig(context: Context): EmailJsConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return EmailJsConfig(
            serviceId = prefs.getString(KEY_SERVICE_ID, "")?.trim().orEmpty().ifBlank { BuildConfig.EMAILJS_SERVICE_ID },
            templateId = prefs.getString(KEY_TEMPLATE_ID, "")?.trim().orEmpty().ifBlank { BuildConfig.EMAILJS_TEMPLATE_ID },
            reminderTemplateId = prefs.getString(KEY_REMINDER_TEMPLATE_ID, "")?.trim().orEmpty().ifBlank { BuildConfig.EMAILJS_REMINDER_TEMPLATE_ID },
            publicKey = prefs.getString(KEY_PUBLIC_KEY, "")?.trim().orEmpty().ifBlank { BuildConfig.EMAILJS_PUBLIC_KEY },
            accessToken = prefs.getString(KEY_ACCESS_TOKEN, "")?.trim().orEmpty().ifBlank { BuildConfig.EMAILJS_ACCESS_TOKEN },
        )
    }

    fun saveConfig(context: Context, config: EmailJsConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SERVICE_ID, config.serviceId.trim())
            .putString(KEY_TEMPLATE_ID, config.templateId.trim())
            .putString(KEY_REMINDER_TEMPLATE_ID, config.reminderTemplateId.trim())
            .putString(KEY_PUBLIC_KEY, config.publicKey.trim())
            .putString(KEY_ACCESS_TOKEN, config.accessToken.trim())
            .apply()
    }

    fun isConfigured(context: Context): Boolean = loadConfig(context).isConfigured

    fun isValidEmail(email: String): Boolean {
        val clean = email.trim()
        val at = clean.indexOf('@')
        val dot = clean.lastIndexOf('.')
        return clean.isNotBlank() && at > 0 && dot > at + 1 && dot < clean.length - 1 && !clean.contains(' ')
    }

    fun formatVnd(amount: Int): String {
        val nf = NumberFormat.getInstance(Locale("vi", "VN"))
        return "${nf.format(amount)} đ"
    }

    fun buildBookingConfirmationParams(
        booking: BookingItem,
        recipientEmail: String,
        transferContent: String = "",
    ): Map<String, String> {
        val cleanEmail = recipientEmail.trim()
        val totalStr = formatVnd(booking.totalPrice)
        val paidStr = formatVnd(booking.paidAmount)
        val remainingStr = formatVnd(booking.remainingAtCounter)
        val refText = transferContent.trim().ifBlank {
            "${booking.bookingCode.replace("-", "")} ${booking.customerName.uppercase(Locale.ROOT)}"
        }
        val isPaidOnline = booking.paidAmount > 0
        val subject = if (isPaidOnline) {
            "[BadmiSpot] Đơn ${booking.bookingCode} đã được thanh toán $paidStr"
        } else {
            "[BadmiSpot] Xác nhận đặt sân ${booking.bookingCode} (${booking.courtName})"
        }
        val heading = if (isPaidOnline) {
            "Đơn đặt sân đã được thanh toán"
        } else {
            "Xác nhận giữ sân thành công"
        }
        val intro = if (isPaidOnline) {
            "Khách ${booking.customerName} (${booking.customerPhone}) đã chuyển khoản thanh toán $paidStr cho lịch đặt sân dưới đây."
        } else {
            "Khách ${booking.customerName} (${booking.customerPhone}) đã đặt giữ sân thành công (thanh toán $totalStr tại quầy khi nhận sân)."
        }
        val reconcileNote = if (isPaidOnline) {
            "Đối soát trong app ngân hàng theo nội dung CK $refText."
        } else {
            "Vui lòng đưa mã QR ${booking.qrCode} tại quầy lễ tân khi nhận sân."
        }
        val footerNote = "Email tự động từ ứng dụng BadmiSpot."

        val summaryText = buildString {
            appendLine(heading)
            appendLine()
            appendLine(intro)
            appendLine()
            appendLine("Mã đặt sân: ${booking.bookingCode}")
            appendLine("Nội dung CK: $refText")
            appendLine("Cụm sân: ${booking.courtName}")
            appendLine("Số sân: ${booking.courtNumber}")
            appendLine("Địa chỉ: ${booking.address}")
            appendLine("Ngày đặt: ${booking.date}")
            appendLine("Khung giờ: ${booking.timeSlot}")
            appendLine("Số giờ: ${booking.durationHours} giờ")
            appendLine("Phương thức: ${booking.paymentMethod}")
            appendLine("Tổng tiền: $totalStr")
            if (booking.remainingAtCounter > 0 && booking.paidAmount > 0) {
                appendLine("Đã thanh toán/cọc: $paidStr • Còn lại tại sân: $remainingStr")
            }
            if (booking.extrasSummary.isNotBlank()) {
                appendLine("Thuê dụng cụ tại quầy: ${booking.extrasSummary}")
            }
            appendLine()
            appendLine(reconcileNote)
            append(footerNote)
        }

        val htmlMessage = buildBookingConfirmationHtml(
            booking = booking,
            transferContent = refText,
            heading = heading,
            paidStr = paidStr,
            totalStr = totalStr,
            remainingStr = remainingStr,
            isPaidOnline = isPaidOnline,
            reconcileNote = reconcileNote,
            footerNote = footerNote,
        )

        return linkedMapOf(
            "to_email" to cleanEmail,
            "email" to cleanEmail,
            "user_email" to cleanEmail,
            "to_name" to booking.customerName,
            "subject" to subject,
            "heading" to heading,
            "intro" to intro,
            "booking_code" to booking.bookingCode,
            "transfer_content" to refText,
            "customer_name" to booking.customerName,
            "customer_phone" to booking.customerPhone,
            "court_name" to booking.courtName,
            "court_number" to booking.courtNumber,
            "address" to booking.address,
            "booking_date" to booking.date,
            "time_slot" to booking.timeSlot,
            "duration_hours" to "${booking.durationHours} giờ",
            "payment_method" to booking.paymentMethod,
            "payment_status" to booking.paymentStatus,
            "total_price" to totalStr,
            "paid_amount" to paidStr,
            "remaining_amount" to remainingStr,
            "qr_code" to booking.qrCode,
            "extras_summary" to booking.extrasSummary.ifBlank { "Không có" },
            "reconcile_note" to reconcileNote,
            "footer_note" to footerNote,
            "message" to summaryText,
            "html_message" to htmlMessage,
        )
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun buildBookingConfirmationHtml(
        booking: BookingItem,
        transferContent: String,
        heading: String,
        paidStr: String,
        totalStr: String,
        remainingStr: String,
        isPaidOnline: Boolean,
        reconcileNote: String,
        footerNote: String,
    ): String {
        val nameHtml = escapeHtml(booking.customerName)
        val phoneHtml = escapeHtml(booking.customerPhone)
        val paidHtml = escapeHtml(paidStr)
        val totalHtml = escapeHtml(totalStr)
        val refHtml = escapeHtml(transferContent)
        val introHtml = if (isPaidOnline) {
            "Khách <strong>$nameHtml</strong> ($phoneHtml) đã chuyển khoản thanh toán <strong>$paidHtml</strong> cho lịch đặt sân dưới đây."
        } else {
            "Khách <strong>$nameHtml</strong> ($phoneHtml) đã đặt giữ sân thành công (thanh toán <strong>$totalHtml</strong> tại quầy khi nhận sân)."
        }
        val rows = buildList {
            add("Mã đặt sân" to booking.bookingCode)
            add("Nội dung CK" to transferContent)
            add("Cụm sân" to booking.courtName)
            add("Số sân" to booking.courtNumber)
            add("Địa chỉ" to booking.address)
            add("Ngày đặt" to booking.date)
            add("Khung giờ" to booking.timeSlot)
            add("Số giờ" to "${booking.durationHours} giờ")
            add("Phương thức" to booking.paymentMethod)
            add("Tổng tiền" to totalStr)
            if (booking.remainingAtCounter > 0 && booking.paidAmount > 0) {
                add("Đã thanh toán" to "$paidStr (Còn $remainingStr tại sân)")
            }
            if (booking.extrasSummary.isNotBlank()) {
                add("Thuê dụng cụ" to booking.extrasSummary)
            }
        }
        val rowsHtml = rows.joinToString("\n") { (label, value) ->
            """
            <tr>
              <td style="padding:5px 16px 5px 0;color:#9CA3AF;white-space:nowrap;vertical-align:top;">${escapeHtml(label)}</td>
              <td style="padding:5px 0;font-weight:700;color:#111827;">${escapeHtml(value)}</td>
            </tr>
            """.trimIndent()
        }
        val noteHtml = if (isPaidOnline) {
            "Đối soát trong app ngân hàng theo nội dung CK <strong>$refHtml</strong>."
        } else {
            escapeHtml(reconcileNote)
        }
        return """
            <div style="font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Arial,sans-serif;max-width:560px;margin:0 auto;padding:16px 8px;line-height:1.55;">
              <h2 style="margin:0 0 12px 0;font-size:20px;font-weight:700;color:#2E9E6B;">${escapeHtml(heading)}</h2>
              <p style="margin:0 0 16px 0;font-size:14px;color:#374151;">$introHtml</p>
              <table style="width:100%;border-collapse:collapse;font-size:14px;margin-bottom:16px;">
                $rowsHtml
              </table>
              <p style="margin:0 0 12px 0;font-size:13px;color:#4B5563;">$noteHtml</p>
              <p style="margin:0;font-size:12px;color:#9CA3AF;">${escapeHtml(footerNote)}</p>
            </div>
        """.trimIndent()
    }

    fun buildBookingReminderParams(
        booking: BookingItem,
        recipientEmail: String,
    ): Map<String, String> {
        val cleanEmail = recipientEmail.trim()
        val totalStr = formatVnd(booking.totalPrice)
        val subject = "[BadmiSpot] Nhắc hẹn: Còn 1 tiếng nữa tới giờ ra sân (${booking.bookingCode})"
        val heading = "Sắp tới giờ ra sân sau 1 tiếng!"
        val intro = "Xin chào ${booking.customerName}, lịch chơi cầu lông tại ${booking.courtName} (${booking.courtNumber}) của bạn sẽ bắt đầu sau 1 tiếng nữa."
        val summaryText = buildString {
            appendLine(intro)
            appendLine("Mã đặt sân: ${booking.bookingCode}")
            appendLine("Cụm sân: ${booking.courtName} - ${booking.courtNumber}")
            appendLine("Địa chỉ: ${booking.address}")
            appendLine("Thời gian: ${booking.date} • ${booking.timeSlot}")
            appendLine("Mã QR Check-in: ${booking.qrCode}")
            append("Nhớ mang theo vợt, giày và đến sân trước 10–15 phút để check-in nhé!")
        }

        return linkedMapOf(
            "to_email" to cleanEmail,
            "email" to cleanEmail,
            "user_email" to cleanEmail,
            "to_name" to booking.customerName,
            "subject" to subject,
            "heading" to heading,
            "intro" to intro,
            "booking_code" to booking.bookingCode,
            "transfer_content" to booking.bookingCode,
            "customer_name" to booking.customerName,
            "customer_phone" to booking.customerPhone,
            "court_name" to booking.courtName,
            "court_number" to booking.courtNumber,
            "address" to booking.address,
            "booking_date" to booking.date,
            "time_slot" to booking.timeSlot,
            "duration_hours" to "${booking.durationHours} giờ",
            "payment_method" to booking.paymentMethod,
            "payment_status" to booking.paymentStatus,
            "total_price" to totalStr,
            "paid_amount" to formatVnd(booking.paidAmount),
            "remaining_amount" to formatVnd(booking.remainingAtCounter),
            "qr_code" to booking.qrCode,
            "extras_summary" to booking.extrasSummary.ifBlank { "Không có" },
            "message" to summaryText,
        )
    }

    fun buildEmailJsRequestJson(
        serviceId: String,
        templateId: String,
        publicKey: String,
        templateParams: Map<String, String>,
        accessToken: String = "",
    ): String = buildString {
        append('{')
        append("\"service_id\":\"").append(escapeJson(serviceId)).append("\",")
        append("\"template_id\":\"").append(escapeJson(templateId)).append("\",")
        append("\"user_id\":\"").append(escapeJson(publicKey)).append("\",")
        if (accessToken.isNotBlank()) {
            append("\"accessToken\":\"").append(escapeJson(accessToken)).append("\",")
        }
        append("\"template_params\":{")
        templateParams.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            append('"').append(escapeJson(k)).append("\":\"").append(escapeJson(v)).append('"')
        }
        append("}}")
    }

    private fun escapeJson(raw: String): String = buildString(raw.length + 8) {
        for (ch in raw) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    suspend fun sendBookingConfirmationEmail(
        context: Context,
        booking: BookingItem,
        recipientEmail: String,
        transferContent: String = "",
    ): Result<Unit> {
        val config = loadConfig(context)
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("Chưa cấu hình EmailJS (Service ID / Template ID / Public Key)."))
        }
        if (!isValidEmail(recipientEmail)) {
            return Result.failure(IllegalArgumentException("Email người nhận không hợp lệ: '$recipientEmail'."))
        }
        val params = buildBookingConfirmationParams(booking, recipientEmail, transferContent)
        return postToEmailJs(config, config.templateId, params)
    }

    suspend fun sendBookingReminderEmail(
        context: Context,
        booking: BookingItem,
        recipientEmail: String,
    ): Result<Unit> {
        val config = loadConfig(context)
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("Chưa cấu hình EmailJS."))
        }
        if (!isValidEmail(recipientEmail)) {
            return Result.failure(IllegalArgumentException("Email người nhận không hợp lệ."))
        }
        val params = buildBookingReminderParams(booking, recipientEmail)
        return postToEmailJs(config, config.effectiveReminderTemplateId, params)
    }

    suspend fun sendTestEmail(
        context: Context,
        recipientEmail: String,
        customerName: String,
        customerPhone: String,
    ): Result<Unit> {
        val sample = BookingItem(
            id = "test_email",
            userId = "test",
            customerName = customerName.ifBlank { "Khách BadmiSpot" },
            customerPhone = customerPhone.ifBlank { "0900000000" },
            bookingCode = "BMSP-TEST",
            courtId = "court_1",
            courtName = "CLB Cầu Lông BadmiSpot",
            courtNumber = "Sân 01",
            address = "TP. Hồ Chí Minh",
            date = "Hôm nay",
            dateKey = "",
            timeSlot = "18:00 - 19:00 (1 tiếng)",
            durationHours = 1,
            totalPrice = 120000,
            paidAmount = 120000,
            status = "Sắp tới",
            paymentMethod = "Chuyển khoản VietQR 24/7",
            paymentStatus = "Đã thanh toán",
            qrCode = "QR-BMSP-TEST",
        )
        return sendBookingConfirmationEmail(context, sample, recipientEmail, "BMSPTEST")
    }

    private suspend fun postToEmailJs(
        config: EmailJsConfig,
        templateId: String,
        templateParams: Map<String, String>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildEmailJsRequestJson(
                serviceId = config.serviceId,
                templateId = templateId,
                publicKey = config.publicKey,
                templateParams = templateParams,
                accessToken = config.accessToken,
            )
            val conn = (URL(EMAILJS_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Origin", "http://localhost")
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
                val code = conn.responseCode
                if (code !in 200..299) {
                    val errBody = runCatching {
                        conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    }.getOrDefault("")
                    throw IllegalStateException("EmailJS trả về lỗi HTTP $code: ${errBody.ifBlank { "Kiểm tra lại Service/Template/Public Key hoặc bật 'Allow EmailJS API for non-browser applications'." }}")
                }
            } finally {
                conn.disconnect()
            }
        }
    }
}
