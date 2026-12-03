package com.example.badmintonbookingapp.data

import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.CourtSortOption
import com.example.badmintonbookingapp.model.SlotLockType
import com.example.badmintonbookingapp.ui.components.BadmiQrEncoder
import com.example.badmintonbookingapp.ui.viewmodel.BadmiViewModel
import com.example.badmintonbookingapp.util.BadmiLocationHelper
import com.example.badmintonbookingapp.util.UserLocationState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BadmiRepositoryTest {

    @Before
    fun setUp() {
        BadmiData.resetDataToSeed()
    }

    @Test
    fun testTenPartnerCourtsAndInVenueServicesPresent() {
        val user = BadmiData.sampleUser
        assertEquals("Nguyễn Minh", user.name)
        assertEquals("Minh Smash", user.nickname)
        assertEquals(10, BadmiData.sampleCourts.size)
        assertEquals(2, BadmiData.sampleCourts.count { it.district == "Bình Thạnh" })
        assertEquals(2, BadmiData.sampleCourts.count { it.district == "Quận 1" })
        assertEquals(2, BadmiData.sampleCourts.count { it.district == "Gò Vấp" })
        assertTrue(BadmiData.sampleCourts.all { it.imageRes.isNotBlank() })
        // Mỗi sân đối tác có danh mục đồ thuê / bán kèm tại quầy riêng kèm ảnh thật
        assertTrue(BadmiData.sampleCourts.all { it.services.isNotEmpty() })
        assertTrue(BadmiData.sampleCourts.flatMap { it.services }.any { it.imageRes.startsWith("img_prod_") })
    }

    @Test
    fun testDedicatedPartnerPortalAuthAndCourtScoping() {
        // Người chơi thường không thể mở khóa Cổng Chủ sân
        assertTrue(BadmiData.authenticatePartnerPortal("minh.badmi@gmail.com", "123456").isFailure)
        // Sai mật khẩu bị từ chối
        assertTrue(BadmiData.authenticatePartnerPortal("bt1@badmispot.vn", "wrongpwd").isFailure)
        assertFalse(BadmiData.isPartnerModeActive)

        // Chủ sân Bình Thạnh 1 đăng nhập đúng mật khẩu -> chỉ quản lý đúng sân court_1
        val bt1 = BadmiData.authenticatePartnerPortal("bt1@badmispot.vn", "bt1234")
        assertTrue(bt1.isSuccess)
        assertTrue(BadmiData.isPartnerModeActive)
        val managedBt1 = BadmiData.getManagedCourtsForCurrentManager()
        assertEquals(1, managedBt1.size)
        assertEquals("court_1", managedBt1.first().id)

        // Thoát chế độ chủ sân -> tắt quyền quản lý
        BadmiData.exitPartnerPortal()
        assertFalse(BadmiData.isPartnerModeActive)

        // Chủ sân Gò Vấp 1 -> chỉ quản lý đúng sân court_9
        assertTrue(BadmiData.authenticatePartnerPortal("gv1@badmispot.vn", "gv1234").isSuccess)
        val managedGv1 = BadmiData.getManagedCourtsForCurrentManager()
        assertEquals(1, managedGv1.size)
        assertEquals("court_9", managedGv1.first().id)
    }

    @Test
    fun testExtendedPlayerProfilePropagatesToMatchMembers() {
        BadmiData.updateUserProfile(
            nickname = "Minh Pro",
            avatarUri = "preset:ocean",
            heightCm = 178,
            playStyle = "Chuyên đứng lưới",
            strengths = "Bắt lưới cực nhanh",
            weaknesses = "Trái tay cuối sân còn yếu",
            racketModel = "Yonex Nanoflare 1000Z",
            bio = "Thích đánh kèo Quận 1"
        )
        val match = BadmiData.createMatch(
            title = "Kèo test hồ sơ vận động viên",
            courtName = "CLB Cầu Lông Tao Đàn Center",
            address = "55B Nguyễn Thị Minh Khai, Quận 1",
            date = "Ngày mai",
            time = "19:00 - 21:00"
        )
        val hostMember = BadmiData.getMatchMembers(match).first()
        assertEquals("Minh Pro", hostMember.nickname)
        assertEquals(178, hostMember.heightCm)
        assertEquals("Chuyên đứng lưới", hostMember.playStyle)
        assertEquals("Bắt lưới cực nhanh", hostMember.strengths)
        assertEquals("Trái tay cuối sân còn yếu", hostMember.weaknesses)
    }

    @Test
    fun testMultiUserAuthLoginRegisterAndManagerRole() {
        assertFalse(BadmiData.isLoggedIn)

        // Wrong password fails
        assertTrue(BadmiData.login("0908190228", "wrongpass").isFailure)

        // Login as Player Minh
        val playerLogin = BadmiData.login("0908 190 228", "123456")
        assertTrue(playerLogin.isSuccess)
        assertFalse(BadmiData.sampleUser.isManager)

        // Login as Partner Court Manager
        val managerLogin = BadmiData.login("admin@badmispot.vn", "123456")
        assertTrue(managerLogin.isSuccess)
        assertTrue(BadmiData.sampleUser.isManager)

        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)

        // Duplicate phone registration rejected
        val dupReg = BadmiData.startRegistration("Người Trùng", "0908190228", "secret123")
        assertTrue(dupReg.isFailure)

        val usersCountBefore = BadmiData.getAllRegisteredUsers().size
        // New user registration preserves Minh & Partner Manager accounts
        val regRes = BadmiData.startRegistration("Trần Quốc Bảo", "0912345678", "secret123")
        assertTrue(regRes.isSuccess)
        val dynamicOtp = BadmiData.currentOtpCode
        assertEquals(4, dynamicOtp.length)
        assertTrue(BadmiData.verifyOtp(dynamicOtp).isSuccess)
        BadmiData.completeOnboarding("Khá (B)")

        assertEquals("Trần Quốc Bảo", BadmiData.sampleUser.name)
        assertEquals(usersCountBefore + 1, BadmiData.getAllRegisteredUsers().size)

        // Original Minh account still intact and login-able
        assertTrue(BadmiData.login("0908 190 228", "123456").isSuccess)
        assertEquals("Nguyễn Minh", BadmiData.sampleUser.name)
    }

    @Test
    fun testPartnerCourtInVenueServiceQuantitiesAndCheckIn() {
        val viewModel = BadmiViewModel()
        val court = BadmiData.sampleCourts.first()
        val firstService = court.services.first { it.isAvailable }
        val dateKey = "2027-06-15"

        BadmiData.prepareBookingDraft(
            court = court,
            courtNumber = "Sân 03",
            dateLabel = "Thứ Ba, 15/06/2027",
            dateKey = dateKey,
            selectedSlots = listOf("17:00 - 18:00", "18:00 - 19:00"),
            rawAmount = 240000
        )
        assertEquals(220000, viewModel.bookingDraft.finalAmount) // BADMI20K (-20k)

        // Chọn số lượng 2 món dịch vụ tại quầy của sân đối tác
        viewModel.updateDraftServiceQuantity(firstService.id, 2)
        viewModel.updateDraftNote("Nhờ chuẩn bị sẵn vợt ở quầy lễ tân")
        assertEquals(firstService.price * 2, viewModel.bookingDraft.addOnAmount)
        assertEquals(220000 + firstService.price * 2, viewModel.bookingDraft.finalAmount)

        // Đặt thanh toán tại quầy lễ tân -> paidAmount = 0, remainingAtCounter = totalPrice
        val cashBooking = viewModel.confirmDraftBooking("Thanh toán tại quầy lễ tân sân")
        assertEquals("Chờ thu tại sân", cashBooking.paymentStatus)
        assertEquals(0, cashBooking.paidAmount)
        assertEquals(cashBooking.totalPrice, cashBooking.remainingAtCounter)
        assertTrue(cashBooking.extrasSummary.contains("x2"))
        assertEquals("Nhờ chuẩn bị sẵn vợt ở quầy lễ tân", cashBooking.playerNote)
        assertTrue(BadmiRepository.isSlotBooked(court.id, "Sân 03", dateKey, "17:00 - 18:00"))

        // Chủ sân quét QR Check-in -> thu đủ tiền tại quầy & hoàn tất
        val checkInRes = viewModel.checkInByCodeOrQr(cashBooking.bookingCode)
        assertTrue(checkInRes.isSuccess)
        assertEquals("Đã hoàn thành", checkInRes.getOrNull()?.status)
        assertEquals("Đã thanh toán", checkInRes.getOrNull()?.paymentStatus)
        assertEquals(0, checkInRes.getOrNull()?.remainingAtCounter)

        // Duplicate check-in rejected
        assertTrue(viewModel.checkInByCodeOrQr(cashBooking.bookingCode).isFailure)
    }

    @Test
    fun testManagerSlotMatrixLockUnlockAndCrudServices() {
        val court = BadmiData.sampleCourts.first()
        val dateKey = "2027-09-12"
        val slot = "19:00 - 20:00"

        // Chủ sân khóa giờ cho khách vãng lai gọi điện/Zalo (WALK_IN)
        val lockRes = BadmiData.lockSlotByManager(
            courtId = court.id,
            courtNumber = "Sân 02",
            dateKey = dateKey,
            timeSlot = slot,
            lockType = SlotLockType.WALK_IN,
            note = "Anh Hùng đặt qua Zalo"
        )
        assertTrue(lockRes.isSuccess)
        assertTrue(BadmiRepository.isSlotBooked(court.id, "Sân 02", dateKey, slot))

        // Người chơi trên app thấy giờ này đã bị khóa
        val slotInfo = BadmiData.getTimeSlotsForCourt(court, "Sân 02", dateKey).first { it.time == slot }
        assertFalse(slotInfo.isAvailable)
        assertEquals(SlotLockType.WALK_IN, slotInfo.lockType)

        // Chủ sân mở khóa lại khi khách vãng lai báo hủy
        assertTrue(BadmiData.unlockSlotByManager(court.id, "Sân 02", dateKey, slot))
        assertFalse(BadmiRepository.isSlotBooked(court.id, "Sân 02", dateKey, slot))

        // Chủ sân thêm món bán kèm mới tại quầy cho riêng sân này
        val addedService = BadmiData.saveCourtServiceItem(
            courtId = court.id,
            name = "Quấn cán Yonex AC102EX lẻ",
            category = "Bán tại quầy",
            price = 25000,
            unit = "cái",
            subtitle = "Quấn miễn phí tại quầy",
            imageRes = "img_prod_5"
        )
        assertNotNull(addedService)
        assertTrue(BadmiData.getServicesForCourt(court.id).any { it.id == addedService!!.id })

        // Tạm ngưng món (ẩn khỏi danh sách khách chọn) & xóa món
        assertFalse(BadmiData.toggleCourtServiceAvailability(court.id, addedService!!.id))
        assertFalse(BadmiData.getCourtById(court.id)!!.services.first { it.id == addedService.id }.isAvailable)
        assertTrue(BadmiData.getServicesForCourt(court.id).none { it.id == addedService.id })
        assertTrue(BadmiData.removeCourtServiceItem(court.id, addedService.id))
        assertTrue(BadmiData.getCourtById(court.id)!!.services.none { it.id == addedService.id })
    }

    @Test
    fun testBookingToMatchmakingMemberProfilesConflictAndKick() {
        val court = BadmiData.sampleCourts.first()
        val dateKey = "2027-10-20"
        BadmiData.prepareBookingDraft(
            court = court,
            courtNumber = "Sân 01",
            dateLabel = "Thứ Tư, 20/10/2027",
            dateKey = dateKey,
            selectedSlots = listOf("18:00 - 19:00", "19:00 - 20:00"),
            rawAmount = 240000
        )
        val bk = BadmiData.confirmDraftBooking("Chuyển khoản VietQR 24/7")

        // Tạo kèo liên kết từ vé đặt sân -> gắn nhãn Đã đặt sân xác thực
        val createdMatch = BadmiData.createMatch(
            title = "Tuyển bạn đánh đôi sân đã đặt",
            courtName = bk.courtName,
            address = bk.address,
            date = bk.date,
            time = "18:00 - 20:00",
            maxPlayers = 4,
            feePerPlayer = 60000,
            courtId = bk.courtId,
            dateKey = dateKey,
            linkedBookingId = bk.id
        )
        assertTrue(createdMatch.hasVerifiedCourtBooking)
        val hostMembers = BadmiData.getMatchMembers(createdMatch)
        assertEquals(1, hostMembers.size)
        assertTrue(hostMembers.first().isHost)

        // Người chơi khác đăng ký & tham gia kèo
        BadmiData.startRegistration("Nguyễn Hải Đăng", "0944556677", "123456")
        BadmiData.verifyOtp("1234")
        BadmiData.completeOnboarding("Trung bình")
        val player2Id = BadmiData.sampleUser.id

        assertTrue(BadmiData.joinMatch(createdMatch.id))
        val updatedMatch = BadmiData.sampleMatches.first { it.id == createdMatch.id }
        assertEquals(2, BadmiData.getMatchMembers(updatedMatch).size)

        // Chặn tham gia một kèo khác trùng ngày & trùng khung giờ (18:30 - 20:30)
        val overlappingMatch = updatedMatch.copy(
            id = "match_overlap_test",
            title = "Kèo trùng giờ",
            time = "18:30 - 20:30",
            hostId = "other_host",
            hostName = "Chủ Kèo Khác",
            participantIds = listOf("other_host"),
            participants = listOf("Chủ Kèo Khác"),
            currentPlayers = 1
        )
        BadmiRepository.matchesState.add(overlappingMatch)
        assertNotNull(BadmiData.findConflictingMatch(overlappingMatch, player2Id))
        assertFalse(BadmiData.joinMatch(overlappingMatch.id))

        // Chủ kèo (Minh) đăng nhập lại & mời thành viên rời phòng
        assertTrue(BadmiData.login("0908 190 228", "123456").isSuccess)
        assertTrue(BadmiData.kickMatchMember(createdMatch.id, player2Id))
        assertEquals(1, BadmiData.sampleMatches.first { it.id == createdMatch.id }.currentPlayers)
    }

    @Test
    fun testMatchAccessControlJoinChatAndRateUpdatesPunctuality() {
        // Unjoined match_1 cannot be rated or accessed by Minh initially
        assertFalse(BadmiData.canAccessMatchRoom("match_1"))
        assertFalse(BadmiData.rateMatch("match_1", 5.0, "Chưa tham gia"))

        val playedBefore = BadmiData.sampleUser.matchesPlayed
        // Join match_1 unlocks waiting room & rating
        assertTrue(BadmiData.joinMatch("match_1"))
        assertTrue(BadmiData.canAccessMatchRoom("match_1"))
        assertNotNull(BadmiData.sendMatchMessage("match_1", "Mình tới sân rồi nhé!"))
        assertTrue(BadmiData.rateMatch("match_1", 5.0, "Trận rất vui!", listOf("Đúng giờ", "Thân thiện")))
        assertEquals(playedBefore + 1, BadmiData.sampleUser.matchesPlayed)
    }

    @Test
    fun testPromoCodeClaimVoucherScopeAndLoyaltyRedemption() {
        assertTrue(BadmiData.claimPromoCode("INVALID999").isFailure)

        val claimed = BadmiData.claimPromoCode("tanthu30k")
        assertTrue(claimed.isSuccess)
        assertEquals(30000, claimed.getOrNull()?.discountAmount)

        val bookingDiscount = BadmiData.calculateDiscount("BADMI20K", 200000, "BOOKING")
        assertEquals(20000, bookingDiscount)

        // Minh có 240 điểm thưởng mặc định -> đổi 200 điểm lấy voucher DIEMTHUONG20K
        val ptsBefore = BadmiData.sampleUser.loyaltyPoints
        assertTrue(ptsBefore >= 200)
        val redeemed = BadmiData.redeemLoyaltyVoucher()
        assertTrue(redeemed.isSuccess)
        assertEquals("DIEMTHUONG20K", redeemed.getOrNull()?.code)
        assertEquals(ptsBefore - 200, BadmiData.sampleUser.loyaltyPoints)
    }

    @Test
    fun testCourtSearchFilterDistrictAndRentalGear() {
        val results = BadmiData.searchCourts(
            CourtFilterCriteria(
                district = "Bình Thạnh",
                maxPrice = 200000,
                hasRentalServiceOnly = true,
                sortBy = CourtSortOption.RATING
            )
        )
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { c -> c.district == "Bình Thạnh" && c.services.any { it.isAvailable } })
    }

    @Test
    fun testVietQrPayloadAndQrMatrixEncoding() {
        val payload = BadmiQrEncoder.buildVietQrPayload(
            bankBin = "970422",
            accountNumber = "1908190228",
            amount = 220000,
            description = "BMSP8823"
        )
        assertTrue(payload.startsWith("000201010212"))
        assertTrue(payload.contains("970422"))
        assertTrue(payload.contains("5406220000"))
        assertTrue(payload.contains("6304"))
        assertEquals(4, payload.substringAfterLast("6304").length)

        val matrix = BadmiQrEncoder.encode(payload)
        assertTrue(matrix.size >= 21)
        assertEquals(matrix.size, matrix[0].size)
        assertTrue(matrix[0][0])
        assertTrue(matrix[6][6])
    }

    @Test
    fun testRealGpsDistanceCalculationAndDefaultTphcmFallback() {
        val dist = BadmiLocationHelper.calculateDistanceKm(
            BadmiLocationHelper.DEFAULT_LAT,
            BadmiLocationHelper.DEFAULT_LNG,
            10.8035,
            106.7091
        )
        assertTrue(dist in 2.5..3.5)
        assertEquals("3.1 km", BadmiLocationHelper.formatDistanceKm(3.09))

        BadmiData.updateUserLocation(
            UserLocationState(
                latitude = 10.8035,
                longitude = 106.7091,
                isRealGps = true,
                statusLabel = "Đã định vị GPS"
            )
        )
        val binhThanhCourt = BadmiData.sampleCourts.first { it.id == "court_1" }
        assertEquals(0.0, binhThanhCourt.distanceKm, 0.05)
    }

    @Test
    fun testMultiUserDataIsolationAndGmailRegistration() = runBlocking {
        val regRes = BadmiData.registerWithGmail(
            fullName = "Lê Hoàng Nam",
            email = "hoangnam@gmail.com",
            phone = "0933445566",
            password = "password123"
        )
        assertTrue(regRes.isSuccess)
        val userB = regRes.getOrThrow()
        assertFalse(userB.isEmailVerified)
        val emailOtp = BadmiData.currentEmailOtp
        assertEquals(6, emailOtp.length)
        assertTrue(BadmiData.verifyEmailOtp("000000").isFailure)
        assertTrue(BadmiData.verifyEmailOtp(emailOtp).isSuccess)
        assertTrue(BadmiData.sampleUser.isEmailVerified)

        // User B must NOT see Minh's private bookings
        assertEquals(0, BadmiData.getFilteredBookings(includeAllUsers = false).size)

        // User B books a slot -> Manager can see User B's booking & confirm bank transfer
        val court = BadmiData.sampleCourts.first()
        BadmiData.prepareBookingDraft(
            court = court,
            courtNumber = "Sân 05",
            dateLabel = "Ngày mai",
            dateKey = "2027-07-20",
            selectedSlots = listOf("19:00 - 20:00"),
            rawAmount = court.peakPricePerHour
        )
        val bkRes = BadmiData.confirmDraftBookingAtomic("Chuyển khoản VietQR 24/7")
        assertTrue(bkRes.isSuccess)
        val bk = bkRes.getOrThrow()
        assertEquals(userB.id, bk.userId)
        assertEquals("Chờ xác nhận CK", bk.paymentStatus)

        // Switch to Manager -> sees all bookings, confirms bank transfer, and adds a partner court
        assertTrue(BadmiData.login("admin@badmispot.vn", "123456").isSuccess)
        assertTrue(BadmiData.getFilteredBookings(includeAllUsers = true).any { it.id == bk.id })
        assertTrue(BadmiData.confirmBookingPayment(bk.id))
        assertEquals("Đã thanh toán", BadmiData.getBookingById(bk.id)?.paymentStatus)

        val addedCourt = BadmiData.addOrUpdateCourt(
            name = "Sân Cầu Lông Quận 10 Pro",
            address = "99 Thành Thái, Quận 10, TP.HCM",
            district = "Quận 10",
            pricePerHour = 110000,
            peakPricePerHour = 135000
        )
        assertTrue(BadmiData.sampleCourts.any { it.id == addedCourt.id })
    }

    @Test
    fun testPreventJoiningMatchTwiceOrFullMatch() {
        val fullMatch = BadmiData.sampleMatches.first().copy(
            id = "test_match_full",
            currentPlayers = 4,
            maxPlayers = 4,
            participantIds = listOf("u2", "u3", "u4", "u5")
        )
        BadmiRepository.matchesState.add(fullMatch)
        assertFalse(BadmiData.joinMatch(fullMatch.id))
    }

    @Test
    fun testAuthInputValidationAndDemoOtp() {
        assertTrue(BadmiData.startRegistration("", "0912345678", "123456").isFailure)
        assertTrue(BadmiData.startRegistration("Nam", "12345", "123456").isFailure)
        assertTrue(BadmiData.startRegistration("Nam", "0912345678", "123").isFailure)

        assertTrue(BadmiData.startRegistration("Lê Nam", "0987654321", "123456").isSuccess)
        assertTrue(BadmiData.verifyOtp("1234").isSuccess)
        assertNull(BadmiData.findConflictingMatch(BadmiData.sampleMatches.first()))
    }

    @Test
    fun testGuestDraftPreservedOnLoginAndForgotPasswordOtp() {
        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)

        val court = BadmiData.sampleCourts.first()
        BadmiData.prepareBookingDraft(
            court = court,
            courtNumber = "Sân 02",
            dateLabel = "Ngày mai",
            dateKey = "2027-11-01",
            selectedSlots = listOf("18:00 - 19:00"),
            rawAmount = court.peakPricePerHour
        )
        assertEquals(court.id, BadmiData.currentBookingDraft.courtId)

        // Login preserves BookingDraft instead of wiping it
        assertTrue(BadmiData.login("0908 190 228", "123456").isSuccess)
        assertTrue(BadmiData.isLoggedIn)
        assertEquals(court.id, BadmiData.currentBookingDraft.courtId)
        assertEquals("Sân 02", BadmiData.currentBookingDraft.courtNumber)

        // Forgot Password 2-way OTP reset & Change Password
        val otpRes = BadmiData.requestPasswordResetOtp("minh.badmi@gmail.com")
        assertTrue(otpRes.isSuccess)
        val otp = otpRes.getOrNull()!!
        assertEquals(6, otp.length)
        assertTrue(BadmiData.confirmPasswordResetWithOtp("000000", "newpass1").isFailure)
        assertTrue(BadmiData.confirmPasswordResetWithOtp(otp, "newpass1").isSuccess)
        assertTrue(BadmiData.login("minh.badmi@gmail.com", "newpass1").isSuccess)

        assertTrue(BadmiData.changePassword("wrong", "newpass2").isFailure)
        assertTrue(BadmiData.changePassword("newpass1", "newpass2").isSuccess)
        assertTrue(BadmiData.login("minh.badmi@gmail.com", "newpass2").isSuccess)
    }

    @Test
    fun testPartnerCheckInCourtScopingAndOffPeakFlashSale() {
        val court2 = BadmiData.sampleCourts.first { it.id == "court_2" }
        BadmiData.prepareBookingDraft(
            court = court2,
            courtNumber = "Sân 01",
            dateLabel = "Ngày mai",
            dateKey = "2027-11-02",
            selectedSlots = listOf("19:00 - 20:00"),
            rawAmount = court2.peakPricePerHour
        )
        val bkCourt2 = BadmiData.confirmDraftBooking("Chuyển khoản VietQR 24/7")

        // Chủ sân Bình Thạnh 1 (chỉ quản lý court_1) KHÔNG thể check-in vé của court_2
        assertTrue(BadmiData.authenticatePartnerPortal("bt1@badmispot.vn", "bt1234").isSuccess)
        assertTrue(BadmiData.checkInBookingByCodeOrQr(bkCourt2.bookingCode).isFailure)

        // Off-peak Flash Sale 25% giảm trực tiếp khung 11:00–16:00
        BadmiData.setCourtOffPeakDiscount("court_1", 25)
        val c1 = BadmiData.getCourtById("court_1")!!
        assertEquals(25, c1.offPeakDiscountPercent)
        val slots = BadmiData.getTimeSlotsForCourt(c1, "Sân 01", "2027-11-03")
        val noonSlot = slots.first { it.startHour == 12 }
        assertEquals((c1.pricePerHour * 75) / 100, noonSlot.price)
    }

    @Test
    fun testMatchmakingProTeamBalancerAndGroupPoll() {
        val match = BadmiData.sampleMatches.first()
        val (teamA, teamB) = BadmiData.generateBalancedTeams(match)
        assertTrue(teamA.isNotEmpty())
        assertEquals(BadmiData.getMatchMembers(match).size, teamA.size + teamB.size)

        BadmiData.createMatchPoll(match.id, "Đánh cầu gì?", listOf("Hải Yến", "Thành Công"))
        val updated = BadmiData.sampleMatches.first { it.id == match.id }
        assertNotNull(updated.activePoll)
        val firstOptId = updated.activePoll!!.options.first().id
        BadmiData.voteMatchPoll(match.id, firstOptId)
        val voted = BadmiData.sampleMatches.first { it.id == match.id }.activePoll!!
        assertTrue(voted.options.first().voterIds.contains(BadmiData.sampleUser.id))
    }

    @Test
    fun testChatImageMessageAndGuestBookingsIsolation() {
        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)
        assertTrue(BadmiData.getFilteredBookings(status = "Sắp tới").isEmpty())

        assertTrue(BadmiData.login("0908 190 228", "123456").isSuccess)
        assertTrue(BadmiData.getFilteredBookings(status = "Sắp tới").isNotEmpty())

        val msg = BadmiData.sendMatchImageMessage("match_1", "data:image/jpeg;base64,/9j/4AAQ", "Ảnh sân mới")
        assertNotNull(msg)
        assertEquals("data:image/jpeg;base64,/9j/4AAQ", msg!!.imageUri)
        val loaded = BadmiData.getMessagesForMatch("match_1")
        assertTrue(loaded.any { it.id == msg.id && it.imageUri == "data:image/jpeg;base64,/9j/4AAQ" })
    }

    @Test
    fun testReschedulePriceRecalculationCancelUnlinksMatchAndCounterLimit() = runBlocking {
        assertTrue(BadmiData.login("0908 190 228", "123456").isSuccess)
        val court = BadmiData.sampleCourts.first()

        // Đặt 1 khung giờ sáng (rẻ hơn giờ vàng), rồi đổi sang giờ vàng -> giá cập nhật tăng lên
        BadmiData.prepareBookingDraft(
            court = court,
            courtNumber = "Sân 01",
            dateLabel = "Ngày mai",
            dateKey = "2027-12-01",
            selectedSlots = listOf("07:00 - 08:00"),
            rawAmount = court.pricePerHour - 15000
        )
        val bk1 = BadmiData.confirmDraftBookingAtomic("Thanh toán tại quầy lễ tân sân").getOrThrow()
        val rescheduled = BadmiData.rescheduleBooking(
            bk1.id,
            "Sân 01",
            "Ngày mai",
            "2027-12-01",
            listOf("18:00 - 19:00")
        ).getOrThrow()
        assertEquals(court.peakPricePerHour, rescheduled.totalPrice)

        // Tạo kèo liên kết với vé bk1 -> hủy vé bk1 phải tự gỡ cờ Đã đặt sân của kèo
        val m = BadmiData.createMatch(
            title = "Kèo test hủy sân liên kết",
            courtName = bk1.courtName,
            address = bk1.address,
            date = bk1.date,
            time = "18:00 - 19:00",
            courtId = bk1.courtId,
            dateKey = bk1.dateKey,
            linkedBookingId = bk1.id
        )
        assertTrue(m.hasVerifiedCourtBooking)
        assertTrue(BadmiData.cancelBooking(bk1.id, "Bận việc", byManager = false))
        val updatedMatch = BadmiData.sampleMatches.first { it.id == m.id }
        assertFalse(updatedMatch.hasVerifiedCourtBooking)

        // Giới hạn tối đa 2 đơn giữ chỗ Thanh toán tại quầy
        val dateKey2 = "2027-12-02"
        BadmiData.prepareBookingDraft(court, "Sân 01", "2027-12-02", dateKey2, listOf("08:00 - 09:00"), court.pricePerHour)
        assertTrue(BadmiData.confirmDraftBookingAtomic("Thanh toán tại quầy lễ tân sân").isSuccess)
        BadmiData.prepareBookingDraft(court, "Sân 02", "2027-12-02", dateKey2, listOf("09:00 - 10:00"), court.pricePerHour)
        assertTrue(BadmiData.confirmDraftBookingAtomic("Thanh toán tại quầy lễ tân sân").isSuccess)
        BadmiData.prepareBookingDraft(court, "Sân 03", "2027-12-02", dateKey2, listOf("10:00 - 11:00"), court.pricePerHour)
        assertTrue(BadmiData.confirmDraftBookingAtomic("Thanh toán tại quầy lễ tân sân").isFailure)
    }

    @Test
    fun testSearchSuggestionsAccentInsensitiveAndOutOfRegionGpsFallback() {
        // Mô phỏng GPS emulator ở California (cách TP.HCM > 12.000 km) -> searchCourts không được trả về 0 sân
        BadmiData.repository.updateUserLocation(
            UserLocationState(latitude = 37.422, longitude = -122.084, isRealGps = true, statusLabel = "California")
        )
        val all = BadmiData.searchCourts(CourtFilterCriteria())
        assertEquals(10, all.size)

        // Tìm kiếm không dấu theo quận và dụng cụ tại quầy
        val btResults = BadmiData.searchCourts(CourtFilterCriteria(query = "binh thanh"))
        assertTrue(btResults.isNotEmpty())
        assertTrue(btResults.all { it.district.equals("Bình Thạnh", ignoreCase = true) })

        val gearResults = BadmiData.searchCourts(CourtFilterCriteria(query = "vot"))
        assertTrue(gearResults.isNotEmpty())

        // Gợi ý từ khóa khi gõ chữ
        val hintsDefault = BadmiData.getSearchSuggestions("")
        assertTrue(hintsDefault.isNotEmpty())
        val hintsTyped = BadmiData.getSearchSuggestions("binh")
        assertTrue(hintsTyped.any { it.contains("Bình Thạnh", ignoreCase = true) })
    }

    @Test
    fun testVoucherClearExpiryAndWaitlistAutoPromotion() {
        assertTrue(BadmiData.login("0908 190 228", "123456").isSuccess)
        val court = BadmiData.sampleCourts.first()
        BadmiData.prepareBookingDraft(court, "Sân 01", "2027-12-03", "2027-12-03", listOf("18:00 - 19:00", "19:00 - 20:00"), 240000)
        // Bỏ chọn voucher không được tự áp lại khi đổi số lượng dụng cụ
        BadmiData.applyVoucherToDraft(null)
        val srv = court.services.first()
        BadmiData.updateBookingDraftServiceQuantity(srv.id, 1)
        assertNull(BadmiData.currentBookingDraft.voucherCode)
        assertEquals(0, BadmiData.currentBookingDraft.discountAmount)

        // Voucher hết hạn bị từ chối
        val expiredVoucher = com.example.badmintonbookingapp.model.VoucherItem(
            code = "EXPIRED10",
            title = "Hết hạn",
            discountText = "10K",
            discountAmount = 10000,
            minSpend = 50000,
            expiryDate = "01/01/2020",
            remainingUses = 2
        )
        assertFalse(expiredVoucher.isValidFor(200000, "BOOKING"))

        // Tiền cọc 30% không bao giờ vượt quá finalAmount
        val tinyDraft = com.example.badmintonbookingapp.model.BookingDraft(finalAmount = 5000)
        assertEquals(5000, tinyDraft.depositAmount)

        // Tự động đôn người trong waitlist khi có người rời phòng
        val match = BadmiData.sampleMatches.first { it.id == "match_1" } // 3/4 người
        assertTrue(BadmiData.joinMatch("match_1")) // đủ 4/4 người

        assertTrue(BadmiData.startRegistration("Khách Waitlist", "0933111222", "123456").isSuccess)
        assertTrue(BadmiData.verifyOtp(BadmiData.currentOtpCode).isSuccess)
        BadmiData.completeOnboarding("Trung bình+")
        val waitUserId = BadmiData.sampleUser.id
        assertTrue(BadmiData.requestJoinOrWaitlistMatch(match.id).isSuccess)
        assertTrue(BadmiData.sampleMatches.first { it.id == match.id }.waitlistIds.contains(waitUserId))

        // Minh rời phòng -> Khách Waitlist tự động được đôn vào
        assertTrue(BadmiData.login("0908 190 228", "123456").isSuccess)
        assertTrue(BadmiData.leaveMatch(match.id))
        val promoted = BadmiData.sampleMatches.first { it.id == match.id }
        assertTrue(promoted.isJoinedBy(waitUserId))
        assertFalse(promoted.waitlistIds.contains(waitUserId))
    }
}
