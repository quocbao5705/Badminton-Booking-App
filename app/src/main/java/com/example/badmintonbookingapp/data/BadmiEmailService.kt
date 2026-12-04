package com.example.badmintonbookingapp.data

import com.example.badmintonbookingapp.BuildConfig
import com.example.badmintonbookingapp.model.BookingItem
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Một email cần gửi: tiêu đề + nội dung HTML. */
data class EmailContent(val subject: String, val html: String)

/**
 * Gửi email thông báo thanh toán qua EmailJS (https://www.emailjs.com).
 * Khóa EmailJS và email chủ sân đọc từ local.properties (không đưa lên git):
 *   emailjs.serviceId / emailjs.templateId / emailjs.publicKey / emailjs.privateKey
 *   badmi.managerEmail  (email chủ sân nhận thông báo)
 * Template EmailJS dùng 3 biến: {{to_email}}, {{subject}}, {{{message_html}}}.
 */
object BadmiEmailService {

    private const val EMAILJS_URL = "https://api.emailjs.com/api/v1.0/email/send"

    val isConfigured: Boolean
        get() = BuildConfig.EMAILJS_SERVICE_ID.isNotBlank() &&
            BuildConfig.EMAILJS_TEMPLATE_ID.isNotBlank() &&
            BuildConfig.EMAILJS_PUBLIC_KEY.isNotBlank()

    /** Email chủ sân cấu hình sẵn; để trống thì dùng email tài khoản quản lý đang duyệt. */
    val configuredManagerEmail: String get() = BuildConfig.MANAGER_EMAIL

    /**
     * Cách gửi thật sự. Mặc định gọi EmailJS; kiểm thử thay bằng hàm giả để không gửi mail thật.
     * Luôn được gọi trên luồng nền (Dispatchers.IO).
     */
    @Volatile
    var transport: (to: String, content: EmailContent) -> Boolean = ::sendViaEmailJs

    fun isValidEmail(email: String?): Boolean =
        !email.isNullOrBlank() && Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())

    fun formatVnd(amount: Int): String =
        amount.toString().reversed().chunked(3).joinToString(".").reversed() + " đ"

    private fun esc(s: String?): String = (s ?: "")
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun detailsTable(b: BookingItem): String {
        val rows = listOfNotNull(
            "Mã đặt sân" to b.bookingCode,
            "Cụm sân" to b.courtName,
            "Số sân" to b.courtNumber,
            "Địa chỉ" to b.address,
            "Ngày đặt" to b.date,
            "Khung giờ" to b.timeSlot,
            "Số giờ" to "${b.durationHours} giờ",
            b.extrasSummary.takeIf { it.isNotBlank() }?.let { "Dịch vụ thêm" to it },
            if (b.discountAmount > 0) "Giảm giá" to "-${formatVnd(b.discountAmount)}" else null,
            "Tổng tiền" to formatVnd(b.totalPrice),
            "Đã thanh toán" to formatVnd(b.paidAmount),
            if (b.remainingAtCounter > 0) "Còn thu tại quầy" to formatVnd(b.remainingAtCounter) else null,
            "Hình thức" to b.paymentMethod,
        ).filter { it.second.isNotBlank() }
        val tr = rows.joinToString("") { (k, v) ->
            "<tr><td style=\"padding:4px 12px 4px 0;color:#555\">${esc(k)}</td>" +
                "<td style=\"padding:4px 0\"><b>${esc(v)}</b></td></tr>"
        }
        return "<table style=\"border-collapse:collapse;margin:12px 0\">$tr</table>"
    }

    private fun wrap(title: String, inner: String): String =
        "<div style=\"font-family:Arial,sans-serif;font-size:14px;color:#1F2937\">" +
            "<h2 style=\"color:#0F6B4F;margin:0 0 12px\">${esc(title)}</h2>$inner" +
            "<p style=\"color:#888;font-size:12px;margin-top:20px\">Email tự động từ hệ thống BadmiSpot.</p></div>"

    /** Chủ sân: đơn đã được thanh toán (sau khi bấm "Duyệt CK"). */
    fun managerPaidEmail(b: BookingItem): EmailContent = EmailContent(
        subject = "[BadmiSpot] Đơn ${b.bookingCode} đã được thanh toán ${formatVnd(b.paidAmount)}",
        html = wrap(
            "Đơn đặt sân đã được thanh toán",
            "<p>Đơn của khách <b>${esc(b.customerName)}</b> (${esc(b.customerPhone)}) đã được xác nhận thanh toán " +
                "(<b>${esc(b.paymentStatus)}</b>).</p>" + detailsTable(b)
        )
    )

    /** Khách: thanh toán thành công + số sân, số giờ, ngày. */
    fun customerPaidEmail(b: BookingItem): EmailContent = EmailContent(
        subject = "[BadmiSpot] Thanh toán thành công - ${b.courtNumber}, ${b.date}, ${b.timeSlot}",
        html = wrap(
            "Thanh toán thành công ✅",
            "<p>Chào ${esc(b.customerName)}, chủ sân đã xác nhận bạn thanh toán thành công " +
                "<b>${formatVnd(b.paidAmount)}</b>. Thông tin sân đã đặt:</p>" + detailsTable(b) +
                "<p>Khi đến sân, vui lòng đưa mã <b>${esc(b.bookingCode)}</b> hoặc mã QR trong mục " +
                "<b>Lịch hẹn</b> cho lễ tân để check-in.</p>"
        )
    )

    /** Gửi một email; trả về false (không ném lỗi) nếu chưa cấu hình, sai địa chỉ hoặc lỗi mạng. */
    fun send(to: String, content: EmailContent): Boolean {
        if (!isValidEmail(to)) return false
        return try {
            transport(to.trim(), content)
        } catch (e: Exception) {
            System.err.println("BadmiEmailService: gửi mail tới $to lỗi: ${e.message}")
            false
        }
    }

    private fun sendViaEmailJs(to: String, content: EmailContent): Boolean {
        if (!isConfigured) return false
        val body = JSONObject().apply {
            put("service_id", BuildConfig.EMAILJS_SERVICE_ID)
            put("template_id", BuildConfig.EMAILJS_TEMPLATE_ID)
            put("user_id", BuildConfig.EMAILJS_PUBLIC_KEY)
            if (BuildConfig.EMAILJS_PRIVATE_KEY.isNotBlank()) put("accessToken", BuildConfig.EMAILJS_PRIVATE_KEY)
            put("template_params", JSONObject().apply {
                put("to_email", to)
                put("subject", content.subject)
                put("message_html", content.html)
            })
        }.toString()
        val conn = URL(EMAILJS_URL).openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }
                System.err.println("BadmiEmailService: EmailJS $code → $to: $err")
            }
            code in 200..299
        } finally {
            conn.disconnect()
        }
    }
}
