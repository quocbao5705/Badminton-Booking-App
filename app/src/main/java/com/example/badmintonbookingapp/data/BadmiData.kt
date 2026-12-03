package com.example.badmintonbookingapp.data

import android.content.Context
import com.example.badmintonbookingapp.model.AppSettings
import com.example.badmintonbookingapp.model.BookingAddOnOption
import com.example.badmintonbookingapp.model.BookingDraft
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.model.CartItem
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.CourtReview
import com.example.badmintonbookingapp.model.CourtSortOption
import com.example.badmintonbookingapp.model.ManagerDashboardSummary
import com.example.badmintonbookingapp.model.MatchFilterCriteria
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.model.MatchMessage
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.OrderItem
import com.example.badmintonbookingapp.model.ProductItem
import com.example.badmintonbookingapp.model.TimeSlot
import com.example.badmintonbookingapp.model.UserProfile
import com.example.badmintonbookingapp.model.UserStatsSummary
import com.example.badmintonbookingapp.model.VoucherItem
import com.example.badmintonbookingapp.util.UserLocationState

/**
 * Reactive Facade exposing Cloud Firestore + GPS + SQLite offline cache state from [BadmiRepository].
 */
object BadmiData {
    val repository: BadmiRepository get() = BadmiRepository

    fun init(context: Context) = BadmiRepository.init(context)

    // Dynamic Reactive Getters
    val isFirebaseConnected: Boolean get() = BadmiRepository.isFirebaseConnected()
    val userLocation: UserLocationState get() = BadmiRepository.userLocationState.value
    val sampleUser: UserProfile get() = BadmiRepository.userProfileState.value
    val appSettings: AppSettings get() = BadmiRepository.appSettingsState.value
    val isLoggedIn: Boolean get() = BadmiRepository.isLoggedIn()
    val currentOtpCode: String get() = BadmiRepository.currentOtpCodeState.value
    val currentEmailOtp: String get() = BadmiRepository.currentEmailOtpState.value
    val sampleCourts: List<Court> get() = BadmiRepository.courtsState
    val sampleTimeSlots: List<TimeSlot> get() = BadmiRepository.timeSlotsState
    val bookingAddOns: List<BookingAddOnOption> get() = BadmiRepository.getBookingAddOns()
    val currentBookingDraft: BookingDraft get() = BadmiRepository.bookingDraftState.value
    val currentCourtFilter: CourtFilterCriteria get() = BadmiRepository.courtFilterState.value
    val sampleMatches: List<MatchItem> get() = BadmiRepository.matchesState
    val sampleProducts: List<ProductItem> get() = BadmiRepository.productsState
    val sampleCart: List<CartItem> get() = BadmiRepository.cartItemsState
    val sampleBookings: List<BookingItem> get() = BadmiRepository.bookingsState
    val sampleOrders: List<OrderItem> get() = BadmiRepository.ordersState
    val myOrders: List<OrderItem> get() = BadmiRepository.getMyOrders()
    val sampleVouchers: List<VoucherItem> get() = BadmiRepository.vouchersState
    val sampleNotifications: List<NotificationItem> get() = BadmiRepository.getNotifications()

    fun resetDataToSeed() = BadmiRepository.resetDataToSeed()
    fun refreshUserLocation(context: Context) = BadmiRepository.refreshUserLocation(context)
    fun updateUserLocation(locState: UserLocationState) = BadmiRepository.updateUserLocation(locState)

    // Firebase Auth (Google / Gmail) + Demo Phone Auth API
    fun getAllRegisteredUsers(): List<UserProfile> = BadmiRepository.getAllRegisteredUsers()
    suspend fun loginWithGoogleIdToken(idToken: String): Result<UserProfile> = BadmiRepository.loginWithGoogleIdToken(idToken)
    suspend fun loginWithGmail(email: String, password: String): Result<UserProfile> = BadmiRepository.loginWithGmail(email, password)
    suspend fun registerWithGmail(fullName: String, email: String, phone: String, password: String): Result<UserProfile> =
        BadmiRepository.registerWithGmail(fullName, email, phone, password)
    suspend fun resendEmailOtp(): Result<String> = BadmiRepository.resendEmailOtp()
    suspend fun verifyEmailOtp(inputCode: String): Result<Boolean> = BadmiRepository.verifyEmailOtp(inputCode)
    suspend fun sendPasswordReset(emailOrPhone: String, newLocalPassword: String = ""): Result<Unit> =
        BadmiRepository.sendPasswordReset(emailOrPhone, newLocalPassword)

    fun login(phoneOrEmail: String, password: String): Result<UserProfile> = BadmiRepository.login(phoneOrEmail, password)
    fun switchAccountForDemo(userId: String): Boolean = BadmiRepository.switchAccountForDemo(userId)
    fun startRegistration(fullName: String, phone: String, password: String): Result<Unit> = BadmiRepository.startRegistration(fullName, phone, password)
    fun regenerateOtp(): String = BadmiRepository.regenerateOtp()
    fun verifyOtp(otp: String): Result<Unit> = BadmiRepository.verifyOtp(otp)
    fun completeOnboarding(skillLevel: String) = BadmiRepository.completeOnboarding(skillLevel)
    fun resetPassword(phoneOrEmail: String, newPassword: String): Result<Unit> = BadmiRepository.resetPassword(phoneOrEmail, newPassword)
    fun logout() = BadmiRepository.logout()
    fun updateSettings(
        notificationsEnabled: Boolean = appSettings.notificationsEnabled,
        soundEnabled: Boolean = appSettings.soundEnabled,
        darkModeEnabled: Boolean = appSettings.darkModeEnabled,
        demoInspectorEnabled: Boolean = appSettings.demoInspectorEnabled,
    ) = BadmiRepository.updateSettings(notificationsEnabled, soundEnabled, darkModeEnabled, demoInspectorEnabled)

    // User Profile API
    fun updateUserProfile(
        name: String = sampleUser.name,
        phone: String = sampleUser.phone,
        email: String = sampleUser.email,
        skillLevel: String = sampleUser.skillLevel,
        playStyle: String = sampleUser.playStyle,
        handedness: String = sampleUser.handedness,
        address: String = sampleUser.address,
    ): UserProfile = BadmiRepository.updateUserProfile(name, phone, email, skillLevel, playStyle, handedness, address)

    // Court & Slot API
    fun toggleFavorite(courtId: String): Boolean = BadmiRepository.toggleFavorite(courtId)
    fun addOrUpdateCourt(
        courtId: String? = null,
        name: String,
        address: String,
        district: String,
        pricePerHour: Int,
        totalCourts: Int = 6,
        surfaceType: String = "Thảm tiêu chuẩn BWF",
        openingHours: String = "06:00 - 23:00",
        phoneNumber: String = "028 3899 1228",
        latitude: Double = userLocation.latitude,
        longitude: Double = userLocation.longitude,
    ): Court = BadmiRepository.addOrUpdateCourt(courtId, name, address, district, pricePerHour, totalCourts, surfaceType, openingHours, phoneNumber, latitude, longitude)
    fun updateCourtFilter(filter: CourtFilterCriteria) = BadmiRepository.updateCourtFilter(filter)
    fun searchCourts(filter: CourtFilterCriteria): List<Court> = BadmiRepository.searchCourts(filter)
    fun getSortedCourts(sortBy: CourtSortOption = CourtSortOption.DISTANCE): List<Court> = BadmiRepository.getSortedCourts(sortBy)
    fun getNearbyCourts(maxDistanceKm: Double = 3.0): List<Court> = BadmiRepository.getNearbyCourts(maxDistanceKm)
    fun getTopRatedCourts(minRating: Double = 4.8): List<Court> = BadmiRepository.getTopRatedCourts(minRating)
    fun getReviewsForCourt(courtId: String): List<CourtReview> = BadmiRepository.getReviewsForCourt(courtId)
    fun addCourtReview(courtId: String, rating: Double, comment: String): CourtReview = BadmiRepository.addCourtReview(courtId, rating, comment)
    fun getTimeSlotsForCourt(court: Court, courtNumber: String, dateKey: String): List<TimeSlot> = BadmiRepository.getTimeSlotsForCourt(court, courtNumber, dateKey)
    fun updateSlotSelection(slotIndex: Int, isSelected: Boolean) = BadmiRepository.updateSlotSelection(slotIndex, isSelected)
    fun resetSlotSelections() = BadmiRepository.resetSlotSelections()
    fun prepareBookingDraft(
        court: Court,
        courtNumber: String,
        dateLabel: String,
        dateKey: String,
        selectedSlots: List<String>,
        rawAmount: Int,
    ) = BadmiRepository.prepareBookingDraft(court, courtNumber, dateLabel, dateKey, selectedSlots, rawAmount)
    fun toggleBookingDraftAddOn(addOnId: String) = BadmiRepository.toggleBookingDraftAddOn(addOnId)
    fun updateBookingDraftNote(note: String) = BadmiRepository.updateBookingDraftNote(note)
    fun applyVoucherToDraft(voucher: VoucherItem?) = BadmiRepository.applyVoucherToDraft(voucher)
    suspend fun confirmDraftBookingAtomic(paymentMethod: String): Result<BookingItem> = BadmiRepository.confirmDraftBookingAtomic(paymentMethod)
    fun confirmDraftBooking(paymentMethod: String): BookingItem = BadmiRepository.confirmDraftBooking(paymentMethod)

    // Booking & Manager Check-in API
    fun addBooking(
        courtId: String,
        courtName: String = "",
        courtNumber: String = "Sân 02",
        address: String = "",
        date: String,
        timeSlot: String,
        durationHours: Int,
        totalPrice: Int,
    ): BookingItem = BadmiRepository.addBooking(courtId, courtName, courtNumber, address, date, timeSlot, durationHours, totalPrice)

    fun confirmBookingPayment(bookingId: String): Boolean = BadmiRepository.confirmBookingPayment(bookingId)
    fun completeBooking(bookingId: String): Boolean = BadmiRepository.completeBooking(bookingId)
    fun checkInBookingByCodeOrQr(rawCode: String): Result<BookingItem> = BadmiRepository.checkInBookingByCodeOrQr(rawCode)
    fun cancelBooking(bookingId: String, reason: String = "", byManager: Boolean = false): Boolean =
        BadmiRepository.cancelBooking(bookingId, reason, byManager)
    fun getCancelPolicy(bookingId: String): CancelPolicy = BadmiRepository.getCancelPolicy(bookingId)
    fun validateBookingDraft(): String? = BadmiRepository.validateBookingDraft()
    fun getBookingById(id: String): BookingItem? = BadmiRepository.getBookingById(id)
    fun getActiveBookingsCount(): Int = BadmiRepository.getActiveBookingsCount()
    fun getTotalAmountSpent(): Int = BadmiRepository.getTotalAmountSpent()
    fun getUserStatisticsSummary(): UserStatsSummary = BadmiRepository.getUserStatisticsSummary()
    fun getManagerDashboardSummary(): ManagerDashboardSummary = BadmiRepository.getManagerDashboardSummary()
    fun getFilteredBookings(status: String = "Tất cả", query: String = "", includeAllUsers: Boolean = false): List<BookingItem> =
        BadmiRepository.getFilteredBookings(status, query, includeAllUsers)

    // Match API
    fun canAccessMatchRoom(matchId: String): Boolean = BadmiRepository.canAccessMatchRoom(matchId)
    fun getRemainingSecondsForMatch(match: MatchItem): Int = BadmiRepository.getRemainingSecondsForMatch(match)
    fun createMatch(
        title: String,
        courtName: String,
        address: String,
        date: String,
        time: String,
        format: String = "Đánh đôi",
        skillLevel: String = "Trung bình+",
        maxPlayers: Int = 4,
        feePerPlayer: Int = 45000,
        hostName: String = sampleUser.name,
        description: String = "",
    ): MatchItem = BadmiRepository.createMatch(title, courtName, address, date, time, format, skillLevel, maxPlayers, feePerPlayer, hostName, description)

    suspend fun joinMatchAtomic(matchId: String): Result<Boolean> = BadmiRepository.joinMatchAtomic(matchId)
    fun joinMatch(matchId: String): Boolean = BadmiRepository.joinMatch(matchId)
    fun leaveMatch(matchId: String): Boolean = BadmiRepository.leaveMatch(matchId)
    fun closeMatchRecruitment(matchId: String): Boolean = BadmiRepository.closeMatchRecruitment(matchId)
    fun cancelMatch(matchId: String): Boolean = BadmiRepository.cancelMatch(matchId)
    fun rateMatch(matchId: String, rating: Double, comment: String, tags: List<String> = emptyList()): Boolean = BadmiRepository.rateMatch(matchId, rating, comment, tags)
    fun getMessagesForMatch(matchId: String): List<MatchMessage> = BadmiRepository.getMessagesForMatch(matchId)
    fun sendMatchMessage(matchId: String, text: String): MatchMessage? = BadmiRepository.sendMatchMessage(matchId, text)
    fun filterMatches(filter: MatchFilterCriteria): List<MatchItem> = BadmiRepository.filterMatches(filter)
    fun getAvailableMatches(): List<MatchItem> = BadmiRepository.getAvailableMatches()

    // Shop, Cart & Orders API
    fun addToCart(product: ProductItem, quantity: Int = 1, selectedWeight: String = "4U/G5"): Boolean = BadmiRepository.addToCart(product, quantity, selectedWeight)
    fun removeFromCart(productId: String, selectedWeight: String = "4U/G5"): Boolean = BadmiRepository.removeFromCart(productId, selectedWeight)
    fun updateCartQuantity(productId: String, selectedWeight: String, newQuantity: Int): Boolean = BadmiRepository.updateCartQuantity(productId, selectedWeight, newQuantity)
    fun clearCart() = BadmiRepository.clearCart()
    fun getCartTotal(): Int = BadmiRepository.getCartTotal()
    fun getCartItemCount(): Int = BadmiRepository.getCartItemCount()
    fun getProductsByCategory(category: String): List<ProductItem> = BadmiRepository.getProductsByCategory(category)
    fun placeOrder(
        paymentMethod: String,
        receiverName: String = sampleUser.name,
        receiverPhone: String = sampleUser.phone,
        shippingAddress: String = sampleUser.address,
        discountAmount: Int = 0,
        voucherCode: String? = null,
    ): OrderItem = BadmiRepository.placeOrder(paymentMethod, receiverName, receiverPhone, shippingAddress, discountAmount, voucherCode)
    fun confirmShopOrder(
        paymentMethod: String,
        receiverName: String = sampleUser.name,
        receiverPhone: String = sampleUser.phone,
        shippingAddress: String = sampleUser.address,
        discountAmount: Int = 0,
        voucherCode: String? = null,
    ): OrderItem = BadmiRepository.confirmShopOrder(paymentMethod, receiverName, receiverPhone, shippingAddress, discountAmount, voucherCode)
    fun cancelOrder(orderId: String, reason: String = "Đổi ý / đặt nhầm sản phẩm"): Boolean = BadmiRepository.cancelOrder(orderId, reason)
    fun advanceOrderStatus(orderId: String): Boolean = BadmiRepository.advanceOrderStatus(orderId)
    fun getOrderById(id: String): OrderItem? = BadmiRepository.getOrderById(id)

    // Voucher & Promo API
    fun selectVoucher(code: String): VoucherItem? = BadmiRepository.selectVoucher(code)
    fun claimPromoCode(rawCode: String): Result<VoucherItem> = BadmiRepository.claimPromoCode(rawCode)
    fun getSelectedVoucher(): VoucherItem? = BadmiRepository.getSelectedVoucher()
    fun getBestAvailableVoucher(amount: Int, targetScope: String = "ALL"): VoucherItem? = BadmiRepository.getBestAvailableVoucher(amount, targetScope)
    fun calculateDiscount(code: String, amount: Int, targetScope: String = "ALL"): Int = BadmiRepository.calculateDiscount(code, amount, targetScope)

    // Notification API
    fun markNotificationAsRead(id: String): Boolean = BadmiRepository.markNotificationAsRead(id)
    fun markAllNotificationsAsRead() = BadmiRepository.markAllNotificationsAsRead()
    fun addNotification(title: String, message: String, category: String): NotificationItem = BadmiRepository.addNotification(title, message, category)
    fun getUnreadNotificationCount(): Int = BadmiRepository.getUnreadNotificationCount()
}
