package com.example.badmintonbookingapp.data

import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.CourtSortOption
import com.example.badmintonbookingapp.model.PaymentPurpose
import com.example.badmintonbookingapp.model.SlotLockType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Bộ kiểm thử hành trình khách hàng đầu-cuối (Customer End-to-End QA):
 * Bao phủ từ Khách vãng lai -> Đăng ký -> OTP -> Khảo sát trình độ -> Tìm kiếm/Bản đồ ->
 * Đặt sân (thuê dụng cụ, voucher, cọc 30%, đổi lịch, hủy hoàn tiền) ->
 * Ghép trận (tạo kèo, tham gia, phòng chờ chat chữ & ảnh, bình chọn, đánh giá 1 lần) ->
 * Hồ sơ, đổi mật khẩu, quên mật khẩu OTP, đăng xuất cô lập & Cổng Chủ sân.
 */
class CustomerEndToEndFlowTest {

    private val futureWeekdayKey = "2030-03-11" // Thứ Hai
    private val futureWeekendKey = "2030-03-16" // Thứ Bảy

    @Before
    fun setUp() {
        BadmiData.resetDataToSeed()
    }

    @Test
    fun journey01_guestRegisterOtpOnboardingAndReLogin() = runBlocking {
        // 1. Đăng xuất về chế độ Khách
        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)
        assertEquals("guest", BadmiData.sampleUser.id)
        assertTrue(BadmiData.getUpcomingBookings().isEmpty())

        // 2. Đăng ký validation lỗi đầu vào phải bị từ chối
        assertTrue(BadmiRepository.registerWithGmail("A", "bad-email", "0912", "123").isFailure)

        // 3. Đăng ký thành công -> sinh OTP 6 số -> xác thực sai bị chặn -> xác thực đúng
        val regRes = BadmiData.registerWithGmail("Lê Hoàng Nam", "nam.customer@gmail.com", "0912345679", "secret123")
        assertTrue(regRes.isSuccess)
        val otp = BadmiData.currentEmailOtp
        assertEquals(6, otp.length)
        assertTrue(BadmiData.verifyEmailOtp("000000").isFailure)
        assertEquals(true, BadmiData.verifyEmailOtp(otp).getOrNull())
        assertTrue(BadmiData.sampleUser.isEmailVerified)

        // 4. Hoàn tất khảo sát trình độ
        BadmiData.completeOnboarding("Trung bình khá (C)")
        assertTrue(BadmiData.isLoggedIn)
        assertEquals("Trung bình khá (C)", BadmiData.sampleUser.skillLevel)

        // 5. Đăng xuất và đăng nhập lại bằng đúng Gmail + mật khẩu mới tạo
        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)
        val relogin = BadmiData.loginWithGmail("nam.customer@gmail.com", "secret123")
        assertTrue(relogin.isSuccess)
        assertEquals("Lê Hoàng Nam", relogin.getOrThrow().name)
    }

    @Test
    fun journey02_forgotPasswordOtpAndChangePasswordFlow() = runBlocking {
        // 1. Quên mật khẩu lấy mã OTP 6 số trong app -> đặt lại mật khẩu
        assertTrue(BadmiData.requestPasswordResetOtp("khongtontai@gmail.com").isFailure)
        val otpRes = BadmiData.requestPasswordResetOtp("minh.badmi@gmail.com")
        assertTrue(otpRes.isSuccess)
        val resetOtp = otpRes.getOrThrow()

        assertTrue(BadmiData.confirmPasswordResetWithOtp("111111", "newpass99").isFailure)
        assertTrue(BadmiData.confirmPasswordResetWithOtp(resetOtp, "newpass99").isSuccess)

        // 2. Mật khẩu cũ không vào được, mật khẩu mới đăng nhập thành công
        assertTrue(BadmiData.loginWithGmail("minh.badmi@gmail.com", "123456").isFailure)
        assertTrue(BadmiData.loginWithGmail("minh.badmi@gmail.com", "newpass99").isSuccess)

        // 3. Đổi mật khẩu tiếp trong Cài đặt
        assertTrue(BadmiData.changePassword("wrongpass", "abc1234").isFailure)
        assertTrue(BadmiData.changePassword("newpass99", "finalpass1").isSuccess)

        BadmiData.logout()
        assertTrue(BadmiData.loginWithGmail("minh.badmi@gmail.com", "finalpass1").isSuccess)
    }

    @Test
    fun journey03_bookingWithAddonsVoucherSyncRescheduleAndCancel() = runBlocking {
        assertTrue(BadmiData.loginWithGmail("minh.badmi@gmail.com", "123456").isSuccess)
        val court = BadmiData.sampleCourts.first()

        // 1. Lọc sân đối tác & gửi đánh giá sân
        val filtered = BadmiRepository.searchCourts(
            CourtFilterCriteria(district = court.district, sortBy = CourtSortOption.RATING)
        )
        assertTrue(filtered.any { it.id == court.id })

        val beforeRevCount = court.reviewCount
        BadmiData.addCourtReview(court.id, 5.0, "Thảm đẹp, ánh sáng chuẩn giải.")
        assertEquals(beforeRevCount + 1, BadmiData.getCourtById(court.id)?.reviewCount)

        // 2. Chọn 2 khung giờ liên tiếp + dịch vụ tại quầy + đổi voucher đồng bộ isSelected
        val slots = BadmiRepository.getTimeSlotsForCourt(court, "Sân 01", futureWeekdayKey)
            .filter { it.time == "18:00 - 19:00" || it.time == "19:00 - 20:00" }
        val raw = slots.sumOf { it.price }
        BadmiData.prepareBookingDraft(court, "Sân 01", "Thứ Hai, 11/03/2030", futureWeekdayKey, slots.map { it.time }, raw)

        val firstService = BadmiData.getServicesForCourt(court.id).first()
        BadmiData.updateBookingDraftServiceQuantity(firstService.id, 2)
        assertEquals(firstService.price * 2, BadmiData.currentBookingDraft.addOnAmount)

        // Claim promo code & kiểm tra voucher đồng bộ
        val promo = BadmiRepository.claimPromoCode("TANTHU30K").getOrThrow()
        BadmiData.applyVoucherToDraft(promo)
        assertEquals("TANTHU30K", BadmiData.currentBookingDraft.voucherCode)
        assertTrue(BadmiData.sampleVouchers.first { it.code == "TANTHU30K" }.isSelected)

        // Bỏ chọn voucher -> giảm giá về 0 và không voucher nào bị ghim isSelected
        BadmiData.applyVoucherToDraft(null)
        assertNull(BadmiData.currentBookingDraft.voucherCode)
        assertEquals(0, BadmiData.currentBookingDraft.discountAmount)
        assertTrue(BadmiData.sampleVouchers.none { it.isSelected })

        // Áp lại voucher để kiểm tra hoàn lượt khi hủy lịch
        BadmiData.applyVoucherToDraft(promo)
        val usesBeforeBook = BadmiData.sampleVouchers.first { it.code == "TANTHU30K" }.remainingUses

        // 3. Chốt đặt sân (cọc 30%)
        val created = BadmiData.confirmDraftBookingAtomic("Chuyển khoản VietQR 24/7", PaymentPurpose.DEPOSIT_30).getOrThrow()
        assertEquals("Chờ duyệt cọc 30%", created.paymentStatus)
        assertEquals(usesBeforeBook - 1, BadmiData.sampleVouchers.first { it.code == "TANTHU30K" }.remainingUses)

        // 4. Đổi lịch sang cuối tuần cùng sân -> giá cập nhật theo phụ phí cuối tuần, slot cũ nhả trống
        val resched = BadmiData.rescheduleBooking(
            bookingId = created.id,
            newCourtNumber = "Sân 02",
            newDateLabel = "Thứ Bảy, 16/03/2030",
            newDateKey = futureWeekendKey,
            newSelectedSlots = listOf("18:00 - 19:00", "19:00 - 20:00"),
        )
        assertTrue(resched.isSuccess)
        val updated = resched.getOrThrow()
        assertEquals("Sân 02", updated.courtNumber)
        assertFalse(BadmiRepository.isSlotBooked(court.id, "Sân 01", futureWeekdayKey, "18:00 - 19:00"))
        assertTrue(BadmiRepository.isSlotBooked(court.id, "Sân 02", futureWeekendKey, "18:00 - 19:00"))

        // 5. Hủy lịch từ trước >= 4h -> hoàn tiền 100% + trả lại lượt voucher + giải phóng sân
        assertEquals(CancelPolicy.FULL_REFUND, BadmiRepository.getCancelPolicy(updated.id, nowMillis = 0L))
        assertTrue(BadmiRepository.cancelBooking(updated.id, "Đổi kế hoạch công tác", byManager = false, nowMillis = 0L))
        assertFalse(BadmiRepository.isSlotBooked(court.id, "Sân 02", futureWeekendKey, "18:00 - 19:00"))
        assertEquals(usesBeforeBook, BadmiData.sampleVouchers.first { it.code == "TANTHU30K" }.remainingUses)
    }

    @Test
    fun journey04_matchmakingChatImagePollAndSingleRatingGuard() = runBlocking {
        assertTrue(BadmiData.loginWithGmail("minh.badmi@gmail.com", "123456").isSuccess)
        val court = BadmiData.sampleCourts.first()

        // 1. Tạo kèo mới -> host tự vào phòng & có lời chào tự động
        val createdMatch = BadmiRepository.createMatch(
            title = "Đôi nam giao lưu tối thứ 3",
            courtName = court.name,
            address = court.address,
            date = "Thứ Ba, 12/03/2030",
            time = "20:00 - 22:00",
            format = "Đánh đôi",
            skillLevel = "Trung bình+",
            maxPlayers = 4,
            feePerPlayer = 55000,
            courtId = court.id,
            dateKey = "2030-03-12",
        )
        assertTrue(BadmiData.canAccessMatchRoom(createdMatch.id))
        assertTrue(BadmiData.getMessagesForMatch(createdMatch.id).isNotEmpty())

        // 2. Chat chữ + chat ảnh + reaction + bình chọn
        val imgMsg = BadmiRepository.sendMatchImageMessage(createdMatch.id, "/tmp/court_photo.jpg", "Mặt sân mới")
        assertNotNull(imgMsg)
        assertEquals("/tmp/court_photo.jpg", imgMsg?.imageUri)
        assertTrue(BadmiRepository.toggleMessageReaction(createdMatch.id, imgMsg!!.id, "LIKE"))
        assertTrue(BadmiRepository.createMatchPoll(createdMatch.id, "Chơi cầu gì?", listOf("Yonex AS30", "Victor Gold")))
        assertTrue(BadmiRepository.voteMatchPoll(createdMatch.id, "opt_0"))

        // 3. Đánh giá kèo đấu: chỉ cho phép đánh giá 1 lần trên mỗi user, không cộng điểm trùng
        val pointsBefore = BadmiData.sampleUser.loyaltyPoints
        val matchesBefore = BadmiData.sampleUser.matchesPlayed
        assertTrue(BadmiData.rateMatch(createdMatch.id, 5.0, "Đồng đội đánh rất nhiệt tình", listOf("Đúng giờ")))
        assertEquals(pointsBefore + 15, BadmiData.sampleUser.loyaltyPoints)
        assertEquals(matchesBefore + 1, BadmiData.sampleUser.matchesPlayed)

        // Lần 2 phải bị từ chối và không cộng thêm điểm
        assertFalse(BadmiData.rateMatch(createdMatch.id, 5.0, "Spam điểm"))
        assertEquals(pointsBefore + 15, BadmiData.sampleUser.loyaltyPoints)
        assertEquals(matchesBefore + 1, BadmiData.sampleUser.matchesPlayed)
    }

    @Test
    fun journey05_profileVouchersNotificationsAndLogoutIsolation() = runBlocking {
        assertTrue(BadmiData.loginWithGmail("minh.badmi@gmail.com", "123456").isSuccess)
        val nonFavCourtId = BadmiData.sampleCourts.first { !it.isFavorite }.id
        assertTrue(BadmiData.toggleFavorite(nonFavCourtId))
        assertFalse(BadmiData.toggleFavorite(nonFavCourtId))
        assertTrue(BadmiData.toggleFavorite(nonFavCourtId))

        // Đổi điểm thưởng nếu đủ 200đ -> cập nhật điểm & thông báo user-scoped
        BadmiData.updateUserProfile(nickname = "Minh Pro", stringTensionKg = 11.0, heightCm = 176)
        assertEquals("Minh Pro", BadmiData.sampleUser.nickname)
        assertEquals(11.0, BadmiData.sampleUser.stringTensionKg, 0.01)

        if (BadmiData.sampleUser.loyaltyPoints >= BadmiRepository.LOYALTY_REDEEM_POINTS_COST) {
            val ptsBefore = BadmiData.sampleUser.loyaltyPoints
            assertTrue(BadmiData.redeemLoyaltyVoucher().isSuccess)
            assertEquals(ptsBefore - BadmiRepository.LOYALTY_REDEEM_POINTS_COST, BadmiData.sampleUser.loyaltyPoints)
        }

        BadmiRepository.addNotification("Nhắc nhở sân", "Bạn có lịch tối nay", "Lịch đặt", BadmiData.sampleUser.id)
        assertTrue(BadmiData.getUnreadNotificationCount() > 0)
        BadmiData.markAllNotificationsAsRead()
        assertEquals(0, BadmiData.getUnreadNotificationCount())

        // Đăng xuất phải dọn sạch voucher đang chọn, yêu thích và trạng thái tham gia
        BadmiData.selectVoucher(BadmiData.sampleVouchers.first().code)
        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)
        assertTrue(BadmiData.sampleVouchers.none { it.isSelected })
        assertTrue(BadmiData.sampleCourts.none { it.isFavorite })
        assertTrue(BadmiData.sampleMatches.none { it.isUserJoined })

        // Chủ sân khóa giờ & check-in QR vẫn hoạt động tách biệt
        assertTrue(BadmiData.authenticatePartnerPortal("bt1@badmispot.vn", "bt1234").isSuccess)
        val locked = BadmiData.lockSlotByManager(
            courtId = "court_1",
            courtNumber = "Sân 01",
            dateKey = futureWeekdayKey,
            timeSlot = "07:00 - 08:00",
            lockType = SlotLockType.WALK_IN,
            note = "Khách vãng lai quầy",
        )
        assertTrue(locked.isSuccess)
        assertTrue(BadmiRepository.isSlotBooked("court_1", "Sân 01", futureWeekdayKey, "07:00 - 08:00"))
    }

    @Test
    fun journey06_matchCountdownUsesDateKeyEvenWhenStartEpochStaleAndJoinAtomicWorks() = runBlocking {
        assertTrue(BadmiData.loginWithGmail("minh.badmi@gmail.com", "123456").isSuccess)
        val staleMatch = BadmiData.sampleMatches.first().copy(
            dateKey = futureWeekdayKey,
            time = "07:00 - 09:00",
            startEpochMillis = 1000L, // mô phỏng epoch cũ đã qua
        )
        val remaining = BadmiRepository.getRemainingSecondsForMatch(staleMatch)
        assertTrue("Đồng hồ đếm ngược phải dương khi dateKey ở tương lai", remaining > 0)

        // Tham gia kèo match_2 qua joinMatchAtomic với tài khoản cục bộ
        val joinRes = BadmiData.joinMatchAtomic("match_2")
        assertTrue(joinRes.isSuccess)
        assertTrue(BadmiRepository.getMatchById("match_2")?.isJoinedBy(BadmiData.sampleUser.id) == true)
    }
}
