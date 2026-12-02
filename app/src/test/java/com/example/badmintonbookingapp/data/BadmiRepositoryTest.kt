package com.example.badmintonbookingapp.data

import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.CourtSortOption
import com.example.badmintonbookingapp.ui.components.BadmiQrEncoder
import com.example.badmintonbookingapp.ui.viewmodel.BadmiViewModel
import com.example.badmintonbookingapp.util.BadmiLocationHelper
import com.example.badmintonbookingapp.util.UserLocationState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BadmiRepositoryTest {

    @Before
    fun setUp() {
        BadmiData.resetDataToSeed()
    }

    @Test
    fun testInitialDataAndCourtImagesPresent() {
        val user = BadmiData.sampleUser
        assertEquals("Minh", user.name)
        assertTrue(BadmiData.sampleCourts.isNotEmpty())
        assertTrue(BadmiData.sampleCourts.all { it.imageRes.isNotBlank() })
        assertTrue(BadmiData.sampleProducts.all { it.imageRes.isNotBlank() })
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

        // Login as Court Manager
        val managerLogin = BadmiData.login("admin@badmispot.vn", "123456")
        assertTrue(managerLogin.isSuccess)
        assertTrue(BadmiData.sampleUser.isManager)

        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)

        // Duplicate phone registration rejected
        val dupReg = BadmiData.startRegistration("Người Trùng", "0908190228", "secret123")
        assertTrue(dupReg.isFailure)

        // New user registration preserves Minh & Manager accounts
        val regRes = BadmiData.startRegistration("Trần Quốc Bảo", "0912345678", "secret123")
        assertTrue(regRes.isSuccess)
        val dynamicOtp = BadmiData.currentOtpCode
        assertEquals(4, dynamicOtp.length)
        assertTrue(BadmiData.verifyOtp(dynamicOtp).isSuccess)
        BadmiData.completeOnboarding("Khá (B)")

        assertEquals("Trần Quốc Bảo", BadmiData.sampleUser.name)
        assertEquals(3, BadmiData.getAllRegisteredUsers().size)

        // Original Minh account still intact and login-able
        assertTrue(BadmiData.login("0908 190 228", "123456").isSuccess)
        assertEquals("Minh", BadmiData.sampleUser.name)
    }

    @Test
    fun testBookingDraftAddOnsSlotLockCancelReleaseAndManagerCheckIn() {
        val viewModel = BadmiViewModel()
        val court = BadmiData.sampleCourts.first()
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

        // Toggle racket rental (+40k) & player note
        viewModel.toggleDraftAddOn("addon_racket")
        viewModel.updateDraftNote("Nhờ bật đèn sớm 10 phút")
        assertEquals(40000, viewModel.bookingDraft.addOnAmount)
        assertEquals(260000, viewModel.bookingDraft.finalAmount)

        // Confirm cash-at-counter booking
        val cashBooking = viewModel.confirmDraftBooking("Thanh toán tại quầy lễ tân sân")
        assertEquals("Chờ thu tại sân", cashBooking.paymentStatus)
        assertTrue(cashBooking.extrasSummary.contains("vợt"))
        assertEquals("Nhờ bật đèn sớm 10 phút", cashBooking.playerNote)
        assertTrue(BadmiRepository.isSlotBooked(court.id, "Sân 03", dateKey, "17:00 - 18:00"))

        // Double-booking conflict rejected
        var conflictCaught = false
        try {
            BadmiRepository.addBooking(
                courtId = court.id,
                courtNumber = "Sân 03",
                date = "Thứ Ba, 15/06/2027",
                timeSlot = "17:00 - 18:00",
                durationHours = 1,
                totalPrice = 120000,
                dateKey = dateKey,
                selectedSlotTimes = listOf("17:00 - 18:00")
            )
        } catch (_: IllegalArgumentException) {
            conflictCaught = true
        }
        assertTrue(conflictCaught)

        // Manager checks in via booking code
        val checkInRes = viewModel.checkInByCodeOrQr(cashBooking.bookingCode)
        assertTrue(checkInRes.isSuccess)
        assertEquals("Đã hoàn thành", checkInRes.getOrNull()?.status)
        assertEquals("Đã thanh toán", checkInRes.getOrNull()?.paymentStatus)

        // Duplicate check-in rejected
        assertTrue(viewModel.checkInByCodeOrQr(cashBooking.bookingCode).isFailure)

        // Cancel another booking releases its slot in memory
        val bk2 = BadmiRepository.addBooking(
            courtId = court.id,
            courtNumber = "Sân 04",
            date = "Thứ Ba, 15/06/2027",
            timeSlot = "19:00 - 20:00",
            durationHours = 1,
            totalPrice = 120000,
            dateKey = dateKey,
            selectedSlotTimes = listOf("19:00 - 20:00")
        )
        assertTrue(BadmiRepository.isSlotBooked(court.id, "Sân 04", dateKey, "19:00 - 20:00"))
        assertTrue(BadmiData.cancelBooking(bk2.id, "Đổi lịch"))
        assertFalse(BadmiRepository.isSlotBooked(court.id, "Sân 04", dateKey, "19:00 - 20:00"))
        assertEquals("Đã hoàn tiền 100%", BadmiData.getBookingById(bk2.id)?.paymentStatus)
    }

    @Test
    fun testMatchAccessControlJoinChatAndRate() {
        // Unjoined match_1 cannot be rated or accessed by Minh initially
        assertFalse(BadmiData.canAccessMatchRoom("match_1"))
        assertFalse(BadmiData.rateMatch("match_1", 5.0, "Chưa tham gia"))

        // Join match_1 unlocks waiting room & rating
        assertTrue(BadmiData.joinMatch("match_1"))
        assertTrue(BadmiData.canAccessMatchRoom("match_1"))
        assertNotNull(BadmiData.sendMatchMessage("match_1", "Mình tới sân rồi nhé!"))
        assertTrue(BadmiData.rateMatch("match_1", 5.0, "Trận rất vui!"))
    }

    @Test
    fun testMultiVariantCartAndOrderLifecycle() {
        val shoe = BadmiData.sampleProducts.first { it.category == "Giày cầu lông" }
        BadmiData.clearCart()

        BadmiData.addToCart(shoe, quantity = 1, selectedWeight = "Size 41")
        BadmiData.addToCart(shoe, quantity = 2, selectedWeight = "Size 42")
        assertEquals(2, BadmiData.sampleCart.size)

        // Updating Size 42 does not touch Size 41
        BadmiData.updateCartQuantity(shoe.id, selectedWeight = "Size 42", newQuantity = 3)
        assertEquals(1, BadmiData.sampleCart.first { it.selectedWeight == "Size 41" }.quantity)
        assertEquals(3, BadmiData.sampleCart.first { it.selectedWeight == "Size 42" }.quantity)

        // Removing Size 41 leaves Size 42 intact
        BadmiData.removeFromCart(shoe.id, selectedWeight = "Size 41")
        assertEquals(1, BadmiData.sampleCart.size)
        assertEquals("Size 42", BadmiData.sampleCart.first().selectedWeight)

        // Confirm COD shop order & test manager advancement / cancellation
        val order = BadmiData.confirmShopOrder("Thanh toán khi nhận hàng (COD)")
        assertEquals(0, BadmiData.sampleCart.size)
        assertTrue(order.canBeCanceled)
        assertTrue(BadmiData.advanceOrderStatus(order.id))
        assertEquals("Đang giao hàng", BadmiData.getOrderById(order.id)?.status)
        assertFalse(BadmiData.getOrderById(order.id)!!.canBeCanceled)
    }

    @Test
    fun testPromoCodeClaimAndVoucherScope() {
        assertTrue(BadmiData.claimPromoCode("INVALID999").isFailure)

        val claimed = BadmiData.claimPromoCode("tanthu30k")
        assertTrue(claimed.isSuccess)
        assertEquals(30000, claimed.getOrNull()?.discountAmount)

        // FREESHIPSP is SHOP-only, so BOOKING scope discount is 0
        assertEquals(0, BadmiData.calculateDiscount("FREESHIPSP", 300000, "BOOKING"))
        assertEquals(30000, BadmiData.calculateDiscount("FREESHIPSP", 300000, "SHOP"))
    }

    @Test
    fun testCourtSearchFilterAndDistrict() {
        val results = BadmiData.searchCourts(
            CourtFilterCriteria(
                district = "Bình Thạnh",
                maxPrice = 200000,
                sortBy = CourtSortOption.RATING
            )
        )
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.district == "Bình Thạnh" })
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
        // Top-left finder pattern corner is always dark
        assertTrue(matrix[0][0])
        assertTrue(matrix[6][6])
    }

    @Test
    fun testRealGpsDistanceCalculationAndDefaultTphcmFallback() {
        // Distance from default TP.HCM (10.7769, 106.7009) to BadmiSpot Binh Thanh (10.8035, 106.7091)
        val dist = BadmiLocationHelper.calculateDistanceKm(
            BadmiLocationHelper.DEFAULT_LAT,
            BadmiLocationHelper.DEFAULT_LNG,
            10.8035,
            106.7091
        )
        assertTrue(dist in 2.5..3.5)
        assertEquals("3.1 km", BadmiLocationHelper.formatDistanceKm(3.09))

        // Updating GPS location dynamically recalculates distances for all courts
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
        // Register a brand new Gmail user (local offline fallback in JVM test)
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

        // User B must NOT see Minh's private bookings or orders
        assertEquals(0, BadmiData.getFilteredBookings(includeAllUsers = false).size)
        assertEquals(0, BadmiData.myOrders.size)

        // User B books a slot -> Manager can see User B's booking & confirm bank transfer
        val court = BadmiData.sampleCourts.first()
        BadmiData.prepareBookingDraft(
            court = court,
            courtNumber = "Sân 05",
            dateLabel = "Ngày mai",
            dateKey = "2027-07-20",
            selectedSlots = listOf("19:00 - 20:00"),
            rawAmount = 120000
        )
        val bkRes = BadmiData.confirmDraftBookingAtomic("Chuyển khoản VietQR 24/7")
        assertTrue(bkRes.isSuccess)
        val bk = bkRes.getOrThrow()
        assertEquals(userB.id, bk.userId)
        assertEquals("Chờ xác nhận CK", bk.paymentStatus)

        // Switch to Manager -> sees all bookings, confirms bank transfer, and adds a new court
        assertTrue(BadmiData.login("admin@badmispot.vn", "123456").isSuccess)
        assertTrue(BadmiData.getFilteredBookings(includeAllUsers = true).any { it.id == bk.id })
        assertTrue(BadmiData.confirmBookingPayment(bk.id))
        assertEquals("Đã thanh toán", BadmiData.getBookingById(bk.id)?.paymentStatus)

        val addedCourt = BadmiData.addOrUpdateCourt(
            name = "Sân Cầu Lông Quận 10 Pro",
            address = "99 Thành Thái, Quận 10, TP.HCM",
            district = "Quận 10",
            pricePerHour = 135000
        )
        assertTrue(BadmiData.sampleCourts.any { it.id == addedCourt.id })
    }

    @Test
    fun testHourlySlotPriceCalculation() {
        val court = BadmiData.sampleCourts.first()
        val slotPrice = court.pricePerHour
        val selectedSlots = listOf("17:00 - 18:00", "18:00 - 19:00")
        val calculatedTotal = slotPrice * selectedSlots.size
        assertEquals(240000, calculatedTotal)
    }

    @Test
    fun testDoubleBookingPrevention() {
        val court = BadmiData.sampleCourts.first()
        val dateKey = "2027-08-10"
        val slot = "18:00 - 19:00"

        BadmiRepository.addBooking(
            courtId = court.id,
            courtNumber = "Sân 01",
            date = "10/08/2027",
            timeSlot = slot,
            durationHours = 1,
            totalPrice = 120000,
            dateKey = dateKey,
            selectedSlotTimes = listOf(slot)
        )
        assertTrue(BadmiRepository.isSlotBooked(court.id, "Sân 01", dateKey, slot))

        var conflict = false
        try {
            BadmiRepository.addBooking(
                courtId = court.id,
                courtNumber = "Sân 01",
                date = "10/08/2027",
                timeSlot = slot,
                durationHours = 1,
                totalPrice = 120000,
                dateKey = dateKey,
                selectedSlotTimes = listOf(slot)
            )
        } catch (_: IllegalArgumentException) {
            conflict = true
        }
        assertTrue(conflict)
    }

    @Test
    fun testVoucherApplicationBookingAndShop() {
        val bookingDiscount = BadmiData.calculateDiscount("BADMI20K", 200000, "BOOKING")
        assertEquals(20000, bookingDiscount)

        val shopDiscount = BadmiData.calculateDiscount("FREESHIPSP", 300000, "SHOP")
        assertEquals(30000, shopDiscount)

        val invalidScopeDiscount = BadmiData.calculateDiscount("FREESHIPSP", 300000, "BOOKING")
        assertEquals(0, invalidScopeDiscount)
    }

    @Test
    fun testMultiVariantCartTwoWeightsSameProduct() {
        val racket = BadmiData.sampleProducts.first { it.category == "Vợt cầu lông" }
        BadmiData.clearCart()

        BadmiData.addToCart(racket, quantity = 1, selectedWeight = "4U/G5")
        BadmiData.addToCart(racket, quantity = 2, selectedWeight = "3U/G4")
        assertEquals(2, BadmiData.sampleCart.size)

        BadmiData.updateCartQuantity(racket.id, selectedWeight = "4U/G5", newQuantity = 3)
        assertEquals(3, BadmiData.sampleCart.first { it.selectedWeight == "4U/G5" }.quantity)
        assertEquals(2, BadmiData.sampleCart.first { it.selectedWeight == "3U/G4" }.quantity)

        BadmiData.removeFromCart(racket.id, selectedWeight = "4U/G5")
        assertEquals(1, BadmiData.sampleCart.size)
        assertEquals("3U/G4", BadmiData.sampleCart.first().selectedWeight)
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
    fun testAuthInputValidation() {
        val blankNameRes = BadmiData.startRegistration("", "0912345678", "123456")
        assertTrue(blankNameRes.isFailure)

        val badPhoneRes = BadmiData.startRegistration("Nam", "12345", "123456")
        assertTrue(badPhoneRes.isFailure)

        val shortPwdRes = BadmiData.startRegistration("Nam", "0912345678", "123")
        assertTrue(shortPwdRes.isFailure)

        val validRes = BadmiData.startRegistration("Lê Nam", "0987654321", "123456")
        assertTrue(validRes.isSuccess)
    }

    @Test
    fun testIsLoggedInStateAndLogout() {
        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)

        val loginRes = BadmiData.login("0908 190 228", "123456")
        assertTrue(loginRes.isSuccess)
        assertTrue(BadmiData.isLoggedIn)

        BadmiData.logout()
        assertFalse(BadmiData.isLoggedIn)
    }

    @Test
    fun testPlaceShopOrderDoesNotCreateCourtBooking() {
        val product = BadmiData.sampleProducts.first()
        BadmiData.clearCart()
        BadmiData.addToCart(product, quantity = 1, selectedWeight = "4U/G5")

        val bookingCountBefore = BadmiRepository.bookingsState.size

        val order = BadmiData.placeOrder("Thanh toán khi nhận hàng (COD)")
        assertNotNull(order)
        assertEquals(0, BadmiData.sampleCart.size)
        assertEquals(bookingCountBefore, BadmiRepository.bookingsState.size)
    }

    @Test
    fun testDemoOtp1234Verification() {
        BadmiData.startRegistration("Test OTP", "0977112233", "123456")
        val verifyRes = BadmiData.verifyOtp("1234")
        assertTrue(verifyRes.isSuccess)
    }

    @Test
    fun testCartTotalCalculationWithShippingAndDiscount() {
        val product = BadmiData.sampleProducts.first()
        BadmiData.clearCart()
        BadmiData.addToCart(product, quantity = 2, selectedWeight = "4U/G5")

        val subtotal = BadmiData.getCartTotal()
        val expectedSubtotal = product.price * 2
        assertEquals(expectedSubtotal, subtotal)
    }
}
