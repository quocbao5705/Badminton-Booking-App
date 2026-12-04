package com.example.badmintonbookingapp.util

import com.example.badmintonbookingapp.data.BadmiDateUtils
import com.example.badmintonbookingapp.model.BookingItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingEmailAndReminderTest {

    private val sampleBooking = BookingItem(
        id = "bk_email_1",
        userId = "user_1",
        customerName = "Nguyễn Trọng Kim",
        customerPhone = "0941695049",
        bookingCode = "BMSP-7369",
        courtId = "court_4",
        courtName = "CLB Cầu Lông Thảo Điền",
        courtNumber = "Sân 02",
        address = "45 Xuân Thủy, Thảo Điền, TP. Thủ Đức",
        date = "Ngày mai, 04/12/2030",
        dateKey = "2030-12-04",
        timeSlot = "06:00 - 07:00 (1 tiếng)",
        durationHours = 1,
        totalPrice = 120000,
        paidAmount = 120000,
        status = "Sắp tới",
        paymentMethod = "Chuyển khoản VietQR 24/7",
        paymentStatus = "Đã thanh toán",
        qrCode = "QR-BMSP-7369",
    )

    @Test
    fun emailValidation_acceptsValidAndRejectsMalformed() {
        assertTrue(BadmiEmailService.isValidEmail("khachhang@gmail.com"))
        assertTrue(BadmiEmailService.isValidEmail("  kim.nguyen@badmispot.vn  "))
        assertFalse(BadmiEmailService.isValidEmail(""))
        assertFalse(BadmiEmailService.isValidEmail("khongco-at.com"))
        assertFalse(BadmiEmailService.isValidEmail("ten@khongcodot"))
        assertFalse(BadmiEmailService.isValidEmail("co khoang trang@gmail.com"))
    }

    @Test
    fun buildBookingConfirmationParams_containsRequiredEmailFields() {
        val params = BadmiEmailService.buildBookingConfirmationParams(
            booking = sampleBooking,
            recipientEmail = "kim@gmail.com",
            transferContent = "BMSP2403 NGUYEN TRONG KIM",
        )
        assertEquals("kim@gmail.com", params["to_email"])
        assertEquals("BMSP-7369", params["booking_code"])
        assertEquals("BMSP2403 NGUYEN TRONG KIM", params["transfer_content"])
        assertEquals("CLB Cầu Lông Thảo Điền", params["court_name"])
        assertEquals("Sân 02", params["court_number"])
        assertEquals("1 giờ", params["duration_hours"])
        assertTrue(params["subject"].orEmpty().contains("BMSP-7369"))
        assertTrue(params["subject"].orEmpty().contains("120.000"))
        assertEquals("Đơn đặt sân đã được thanh toán", params["heading"])
        assertTrue(params["intro"].orEmpty().contains("đã chuyển khoản thanh toán 120.000 đ cho lịch đặt sân dưới đây."))
        assertTrue(params["reconcile_note"].orEmpty().contains("Đối soát trong app ngân hàng theo nội dung CK BMSP2403 NGUYEN TRONG KIM."))
        assertEquals("Email tự động từ ứng dụng BadmiSpot.", params["footer_note"])
        assertTrue(params["html_message"].orEmpty().contains("Đơn đặt sân đã được thanh toán"))
        assertTrue(params["html_message"].orEmpty().contains("BMSP-7369"))
        assertTrue(params["html_message"].orEmpty().contains("CLB Cầu Lông Thảo Điền"))

        val json = BadmiEmailService.buildEmailJsRequestJson(
            serviceId = "service_demo",
            templateId = "template_confirm",
            publicKey = "pub_key_demo",
            templateParams = params,
        )
        assertTrue(json.contains("\"service_id\":\"service_demo\""))
        assertTrue(json.contains("\"template_id\":\"template_confirm\""))
        assertTrue(json.contains("\"user_id\":\"pub_key_demo\""))
        assertTrue(json.contains("\"booking_code\":\"BMSP-7369\""))
    }

    @Test
    fun buildBookingReminderParams_formatsOneHourReminderSubjectAndBody() {
        val params = BadmiEmailService.buildBookingReminderParams(
            booking = sampleBooking,
            recipientEmail = "kim@gmail.com",
        )
        assertEquals("kim@gmail.com", params["to_email"])
        assertTrue(params["subject"].orEmpty().contains("1 tiếng"))
        assertTrue(params["subject"].orEmpty().contains("BMSP-7369"))
        assertTrue(params["message"].orEmpty().contains("CLB Cầu Lông Thảo Điền"))
        assertTrue(params["message"].orEmpty().contains("QR-BMSP-7369"))
    }

    @Test
    fun computeReminderTriggerAtMillis_triggersExactlyOneHourBeforeStart() {
        val startMs = BadmiDateUtils.bookingStartMillis("2030-12-04", "06:00 - 07:00 (1 tiếng)")
        assertNotNull(startMs)

        // Còn hơn 1 tiếng -> trả về đúng mốc startMs - 1h
        val twoHoursBefore = startMs!! - 2L * 60L * 60L * 1000L
        val triggerAt = BookingReminderScheduler.computeReminderTriggerAtMillis(
            dateKey = "2030-12-04",
            timeSlot = "06:00 - 07:00 (1 tiếng)",
            nowMillis = twoHoursBefore,
        )
        assertEquals(startMs - BookingReminderScheduler.REMINDER_LEAD_TIME_MS, triggerAt)

        // Còn đúng 30 phút (dưới 1 tiếng) -> không lên lịch nhắc 1h nữa
        val thirtyMinsBefore = startMs - 30L * 60L * 1000L
        assertNull(
            BookingReminderScheduler.computeReminderTriggerAtMillis(
                dateKey = "2030-12-04",
                timeSlot = "06:00 - 07:00 (1 tiếng)",
                nowMillis = thirtyMinsBefore,
            )
        )

        // Đã qua giờ chơi -> null
        assertNull(
            BookingReminderScheduler.computeReminderTriggerAtMillis(
                dateKey = "2030-12-04",
                timeSlot = "06:00 - 07:00 (1 tiếng)",
                nowMillis = startMs + 10_000L,
            )
        )
    }
}
