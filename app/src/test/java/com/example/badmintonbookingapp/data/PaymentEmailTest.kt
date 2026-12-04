package com.example.badmintonbookingapp.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Kiểm thử gửi email khi chủ sân bấm "Duyệt CK" (không gửi mail thật: thay transport bằng hàm giả). */
class PaymentEmailTest {

    private val sent = Collections.synchronizedList(mutableListOf<Pair<String, EmailContent>>())
    private lateinit var latch: CountDownLatch

    private fun expectMails(n: Int) {
        latch = CountDownLatch(n)
        BadmiEmailService.transport = { to, content ->
            sent += to to content
            latch.countDown()
            true
        }
    }

    @Before
    fun setUp() {
        expectMails(0)
        BadmiData.resetDataToSeed()
    }

    @After
    fun tearDown() {
        BadmiEmailService.transport = { _, _ -> true }
    }

    private fun bookByTransfer(): String {
        val court = BadmiData.sampleCourts.first()
        BadmiData.prepareBookingDraft(
            court = court,
            courtNumber = "Sân 03",
            dateLabel = "Thứ Hai, 07/01/2030",
            dateKey = "2030-01-07",
            selectedSlots = listOf("18:00 - 19:00", "19:00 - 20:00"),
            rawAmount = court.peakPricePerHour * 2
        )
        val bk = BadmiData.confirmDraftBooking("Chuyển khoản VietQR 24/7")
        assertEquals("Chờ xác nhận CK", bk.paymentStatus)
        return bk.id
    }

    @Test
    fun duyetCk_guiMailChoChuSanVaKhach() {
        val bookingId = bookByTransfer()
        assertTrue(sent.isEmpty()) // đặt sân chưa duyệt thì chưa gửi mail

        assertTrue(BadmiData.login("admin@badmispot.vn", "123456").isSuccess)
        expectMails(2)
        assertTrue(BadmiData.confirmBookingPayment(bookingId))
        assertTrue("chưa gửi đủ 2 mail", latch.await(5, TimeUnit.SECONDS))

        val bk = BadmiData.getBookingById(bookingId)!!
        val managerEmail = BadmiEmailService.configuredManagerEmail.ifBlank { "admin@badmispot.vn" }
        val toManager = sent.single { it.first == managerEmail && it.second.subject.contains("đã được thanh toán") }.second
        assertTrue(toManager.subject.contains(bk.bookingCode))

        val toCustomer = sent.single { it.first == "minh.badmi@gmail.com" }.second
        assertTrue(toCustomer.subject.startsWith("[BadmiSpot] Thanh toán thành công"))
        // Khách nhận số sân, số giờ, ngày.
        assertTrue(toCustomer.html.contains("Sân 03"))
        assertTrue(toCustomer.html.contains("2 giờ"))
        assertTrue(toCustomer.html.contains("07/01/2030"))
        assertTrue(toCustomer.html.contains(BadmiEmailService.formatVnd(bk.totalPrice)))
    }

    @Test
    fun duyetLaiDonDaThanhToan_khongGuiMailLan2() {
        val bookingId = bookByTransfer()
        assertTrue(BadmiData.login("admin@badmispot.vn", "123456").isSuccess)
        expectMails(2)
        assertTrue(BadmiData.confirmBookingPayment(bookingId))
        assertTrue(latch.await(5, TimeUnit.SECONDS))

        sent.clear()
        expectMails(1)
        assertTrue(BadmiData.confirmBookingPayment(bookingId))
        assertFalse(latch.await(500, TimeUnit.MILLISECONDS))
        assertTrue(sent.isEmpty())
    }

    @Test
    fun send_boQuaEmailSaiDinhDang() {
        expectMails(1)
        val mail = EmailContent("s", "h")
        assertFalse(BadmiEmailService.send("", mail))
        assertFalse(BadmiEmailService.send("khong-phai-email", mail))
        assertTrue(sent.isEmpty())
        assertTrue(BadmiEmailService.send("khach@gmail.com", mail))
        assertEquals("khach@gmail.com", sent.single().first)
    }

    @Test
    fun formatVnd_dungDinhDangViet() {
        assertEquals("0 đ", BadmiEmailService.formatVnd(0))
        assertEquals("150.000 đ", BadmiEmailService.formatVnd(150000))
        assertEquals("1.250.000 đ", BadmiEmailService.formatVnd(1250000))
    }
}
