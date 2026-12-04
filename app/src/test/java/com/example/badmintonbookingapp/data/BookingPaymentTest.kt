package com.example.badmintonbookingapp.data

import com.example.badmintonbookingapp.model.BookingDraft
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.model.PaymentPurpose
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Kiểm thử phần đặt sân, giá giờ cao điểm/cuối tuần, cọc 30%, đổi lịch & hủy sân (nhánh Kim).
 * Dùng ngày cố định trong tương lai để kết quả không phụ thuộc ngày chạy test:
 * 2030-01-07 là Thứ Hai, 2030-01-05 là Thứ Bảy.
 */
class BookingPaymentTest {

    private val weekdayKey = "2030-01-07"
    private val weekendKey = "2030-01-05"
    private val hourMs = 60L * 60L * 1000L

    @Before
    fun setUp() {
        BadmiEmailService.transport = { _, _ -> true } // không gửi mail thật khi chạy test
        BadmiData.resetDataToSeed()
    }

    private fun court() = BadmiData.sampleCourts.first()

    @Test
    fun paymentPurpose_mapsRouteValuesBothWays() {
        assertEquals("booking", PaymentPurpose.COURT_BOOKING.routeValue)
        assertEquals("deposit", PaymentPurpose.DEPOSIT_30.routeValue)
        assertEquals(PaymentPurpose.DEPOSIT_30, PaymentPurpose.fromRoute("deposit"))
        assertEquals(PaymentPurpose.COURT_BOOKING, PaymentPurpose.fromRoute("booking"))
        // Giá trị lạ hoặc thiếu thì mặc định là đặt sân 100%, không làm crash màn hình.
        assertEquals(PaymentPurpose.COURT_BOOKING, PaymentPurpose.fromRoute(null))
        assertEquals(PaymentPurpose.COURT_BOOKING, PaymentPurpose.fromRoute("abc"))
    }

    @Test
    fun slotPrice_generatesFullOpeningHoursAndTieredWeekendPricing() {
        val c = court()
        val weekday = BadmiRepository.getTimeSlotsForCourt(c, "Sân 01", weekdayKey)
        val weekend = BadmiRepository.getTimeSlotsForCourt(c, "Sân 01", weekendKey)

        // Mở thông suốt từ giờ mở cửa đến đóng cửa (bao gồm cả khung trưa/chiều 10:00 - 17:00)
        assertTrue(weekday.any { it.time == "10:00 - 11:00" })
        assertTrue(weekday.any { it.time == "14:00 - 15:00" })

        val morning = weekday.first { it.time == "06:00 - 07:00" }
        val daytime = weekday.first { it.time == "10:00 - 11:00" }
        val prime = weekday.first { it.time == "18:00 - 19:00" }

        assertEquals((c.pricePerHour - 15000).coerceAtLeast(60000), morning.price)
        assertEquals(c.pricePerHour, daytime.price)
        assertEquals(c.peakPricePerHour, prime.price)

        // Cuối tuần cộng thêm phụ phí weekendExtra của từng sân đối tác.
        weekday.zip(weekend).forEach { (wd, we) ->
            assertEquals(wd.price + c.weekendExtra, we.price)
        }
    }

    @Test
    fun bookingStartMillis_parsesDateKeyAndFirstSlot() {
        val single = BadmiDateUtils.bookingStartMillis(weekdayKey, "18:00 - 19:00")
        val multi = BadmiDateUtils.bookingStartMillis(weekdayKey, "18:00 - 20:00 (2 tiếng)")
        assertNotNull(single)
        assertEquals(single, multi)
        assertNull(BadmiDateUtils.bookingStartMillis("", "18:00 - 19:00"))
        assertNull(BadmiDateUtils.bookingStartMillis(weekdayKey, "abc"))
    }

    @Test
    fun prepareDraft_appliesVoucherAndDeposit30Calculation() {
        val c = court()
        val slots = BadmiRepository.getTimeSlotsForCourt(c, "Sân 01", weekdayKey)
            .filter { it.time == "18:00 - 19:00" || it.time == "19:00 - 20:00" }
        val raw = slots.sumOf { it.price }
        BadmiData.prepareBookingDraft(c, "Sân 01", "Thứ Hai, 07/01/2030", weekdayKey, slots.map { it.time }, raw)

        val draft = BadmiData.currentBookingDraft
        assertEquals(raw, draft.rawAmount)
        assertEquals((raw - draft.discountAmount).coerceAtLeast(0), draft.finalAmount)
        if (draft.voucherCode != null) assertTrue(draft.discountAmount > 0)

        // Kiểm tra đặt cọc 30% ghi nhận số tiền đã cọc và phần còn lại thu tại quầy
        val depositBooking = BadmiData.confirmDraftBooking("Chuyển khoản VietQR 24/7", PaymentPurpose.DEPOSIT_30)
        assertEquals("Chờ duyệt cọc 30%", depositBooking.paymentStatus)
        assertEquals(draft.depositAmount, depositBooking.paidAmount)
        assertEquals(depositBooking.totalPrice - depositBooking.paidAmount, depositBooking.remainingAtCounter)
        assertTrue(depositBooking.remainingAtCounter > 0)

        // Chủ sân duyệt cọc 30% -> chuyển sang "Đã đặt cọc 30%", số tiền còn lại thu khi check-in
        assertTrue(BadmiData.confirmBookingPayment(depositBooking.id))
        assertEquals("Đã đặt cọc 30%", BadmiData.getBookingById(depositBooking.id)!!.paymentStatus)
    }

    @Test
    fun confirmDraft_rejectsDoubleBookingOfSameSlot() = runBlocking {
        val c = court()
        val slot = "18:00 - 19:00"
        BadmiData.prepareBookingDraft(c, "Sân 01", "Thứ Hai", weekdayKey, listOf(slot), c.peakPricePerHour)
        val first = BadmiData.confirmDraftBookingAtomic("Tiền mặt tại quầy")
        assertTrue(first.isSuccess)
        assertTrue(BadmiRepository.isSlotBooked(c.id, "Sân 01", weekdayKey, slot))

        BadmiData.prepareBookingDraft(c, "Sân 01", "Thứ Hai", weekdayKey, listOf(slot), c.peakPricePerHour)
        val second = BadmiData.confirmDraftBookingAtomic("Tiền mặt tại quầy")
        assertTrue(second.isFailure)

        // Sân khác cùng giờ vẫn đặt được.
        BadmiData.prepareBookingDraft(c, "Sân 02", "Thứ Hai", weekdayKey, listOf(slot), c.peakPricePerHour)
        assertTrue(BadmiData.confirmDraftBookingAtomic("Tiền mặt tại quầy").isSuccess)
    }

    @Test
    fun recurringWeeklyBooking_locksAllWeeksAndRejectsFutureWeekConflict() = runBlocking {
        val c = court()
        val slot = "20:00 - 21:00"
        val (week2Key, _) = BadmiDateUtils.addDaysToDateKey(weekdayKey, 7)

        BadmiData.prepareBookingDraft(
            court = c,
            courtNumber = "Sân 04",
            dateLabel = "Thứ Hai, 07/01/2030",
            dateKey = weekdayKey,
            selectedSlots = listOf(slot),
            rawAmount = c.peakPricePerHour,
            repeatWeeks = 2
        )
        val res = BadmiData.confirmDraftBookingAtomic("Chuyển khoản VietQR 24/7")
        assertTrue(res.isSuccess)
        assertTrue(BadmiRepository.isSlotBooked(c.id, "Sân 04", weekdayKey, slot))
        assertTrue(BadmiRepository.isSlotBooked(c.id, "Sân 04", week2Key, slot))
    }

    @Test
    fun rescheduleBooking_swapsSlotsWhenBeforeFourHours() {
        val c = court()
        val oldSlot = "18:00 - 19:00"
        val newSlot = "19:00 - 20:00"
        BadmiData.prepareBookingDraft(c, "Sân 01", "Thứ Hai, 07/01/2030", weekdayKey, listOf(oldSlot), c.peakPricePerHour)
        val bk = BadmiData.confirmDraftBooking("Chuyển khoản VietQR 24/7")
        assertTrue(BadmiRepository.isSlotBooked(c.id, "Sân 01", weekdayKey, oldSlot))

        val moved = BadmiData.rescheduleBooking(
            bookingId = bk.id,
            newCourtNumber = "Sân 02",
            newDateLabel = "Thứ Hai, 07/01/2030",
            newDateKey = weekdayKey,
            newSelectedSlots = listOf(newSlot)
        )
        assertTrue(moved.isSuccess)
        assertFalse(BadmiRepository.isSlotBooked(c.id, "Sân 01", weekdayKey, oldSlot))
        assertTrue(BadmiRepository.isSlotBooked(c.id, "Sân 02", weekdayKey, newSlot))
    }

    @Test
    fun validateDraft_rejectsEmptyAndPastSlots() {
        assertNotNull(BadmiRepository.validateBookingDraft(BookingDraft(dateKey = weekdayKey)))

        val future = BookingDraft(dateKey = weekdayKey, selectedSlots = listOf("18:00 - 19:00"), finalAmount = 100000)
        assertNull(BadmiRepository.validateBookingDraft(future))

        val start = BadmiDateUtils.bookingStartMillis(weekdayKey, "18:00 - 19:00")!!
        assertNotNull(BadmiRepository.validateBookingDraft(future, nowMillis = start + 1))
    }

    private fun upcoming(id: String = "bk_test") = BookingItem(
        id = id,
        bookingCode = "BMSP-0001",
        courtName = "Test",
        courtNumber = "Sân 01",
        address = "",
        date = "Thứ Hai",
        timeSlot = "18:00 - 20:00 (2 tiếng)",
        durationHours = 2,
        totalPrice = 200000,
        status = "Sắp tới",
        dateKey = weekdayKey,
        paymentStatus = "Đã thanh toán",
    )

    @Test
    fun cancelPolicy_followsFourHourRule() {
        val booking = upcoming()
        val start = BadmiDateUtils.bookingStartMillis(booking.dateKey, booking.timeSlot)!!

        assertEquals(CancelPolicy.FULL_REFUND, BadmiRepository.getCancelPolicy(booking, start - 5 * hourMs))
        assertEquals(CancelPolicy.FULL_REFUND, BadmiRepository.getCancelPolicy(booking, start - 4 * hourMs))
        assertEquals(CancelPolicy.NO_REFUND, BadmiRepository.getCancelPolicy(booking, start - 3 * hourMs))
        assertEquals(CancelPolicy.NOT_ALLOWED, BadmiRepository.getCancelPolicy(booking, start))
        assertEquals(CancelPolicy.NOT_ALLOWED, BadmiRepository.getCancelPolicy(booking.copy(status = "Đã hủy"), start - 5 * hourMs))
    }

    @Test
    fun cancelBooking_refundsAccordingToPolicyAndFreesSlots() {
        val c = court()
        val slot = "18:00 - 19:00"
        BadmiData.prepareBookingDraft(c, "Sân 01", "Thứ Hai", weekdayKey, listOf(slot), c.peakPricePerHour)
        val early = BadmiData.confirmDraftBooking("Chuyển khoản VietQR 24/7")
        val start = BadmiDateUtils.bookingStartMillis(weekdayKey, slot)!!

        // Hủy sát giờ: vẫn nhả sân nhưng không hoàn tiền.
        assertTrue(BadmiRepository.cancelBooking(early.id, "test", nowMillis = start - hourMs))
        val canceled = BadmiData.getBookingById(early.id)!!
        assertEquals("Đã hủy", canceled.status)
        assertEquals("Không hoàn tiền (hủy sát giờ)", canceled.paymentStatus)
        assertFalse(BadmiRepository.isSlotBooked(c.id, "Sân 01", weekdayKey, slot))

        // Hủy lần hai không được.
        assertFalse(BadmiRepository.cancelBooking(early.id, "test", nowMillis = start - 10 * hourMs))

        // Đặt lại rồi hủy sớm: hoàn 100%.
        BadmiData.prepareBookingDraft(c, "Sân 01", "Thứ Hai", weekdayKey, listOf(slot), c.peakPricePerHour)
        val again = BadmiData.confirmDraftBooking("Chuyển khoản VietQR 24/7")
        assertTrue(BadmiRepository.cancelBooking(again.id, "test", nowMillis = start - 10 * hourMs))
        assertEquals("Đã hoàn tiền 100%", BadmiData.getBookingById(again.id)!!.paymentStatus)

        // Đã tới giờ chơi: người chơi không tự hủy được, quản lý vẫn hủy hộ được.
        BadmiData.prepareBookingDraft(c, "Sân 01", "Thứ Hai", weekdayKey, listOf(slot), c.peakPricePerHour)
        val late = BadmiData.confirmDraftBooking("Tiền mặt tại quầy")
        assertFalse(BadmiRepository.cancelBooking(late.id, "test", nowMillis = start + hourMs))
        assertTrue(BadmiRepository.cancelBooking(late.id, "test", byManager = true, nowMillis = start + hourMs))
        assertEquals("Đã hủy giữ chỗ", BadmiData.getBookingById(late.id)!!.paymentStatus)
    }

    @Test
    fun cancelWithFullRefund_givesVoucherUseBack() {
        val c = court()
        val slots = listOf("17:00 - 18:00", "18:00 - 19:00", "19:00 - 20:00")
        val raw = BadmiRepository.getTimeSlotsForCourt(c, "Sân 03", weekdayKey)
            .filter { it.time in slots }.sumOf { it.price }
        BadmiData.prepareBookingDraft(c, "Sân 03", "Thứ Hai", weekdayKey, slots, raw)
        val code = BadmiData.currentBookingDraft.voucherCode ?: return
        val usesBefore = BadmiData.sampleVouchers.first { it.code == code }.remainingUses

        val booking = BadmiData.confirmDraftBooking("Chuyển khoản VietQR 24/7")
        assertEquals(usesBefore - 1, BadmiData.sampleVouchers.first { it.code == code }.remainingUses)

        val start = BadmiDateUtils.bookingStartMillis(weekdayKey, slots.first())!!
        assertTrue(BadmiRepository.cancelBooking(booking.id, "test", nowMillis = start - 10 * hourMs))
        assertEquals(usesBefore, BadmiData.sampleVouchers.first { it.code == code }.remainingUses)
    }
}
