package com.example.badmintonbookingapp.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import com.example.badmintonbookingapp.data.BadmiRepository
import com.example.badmintonbookingapp.model.AppSettings
import com.example.badmintonbookingapp.model.BookingAddOnOption
import com.example.badmintonbookingapp.model.BookingDraft
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.model.CartItem
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.ManagerDashboardSummary
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.OrderItem
import com.example.badmintonbookingapp.model.ProductItem
import com.example.badmintonbookingapp.model.UserProfile
import com.example.badmintonbookingapp.model.VoucherItem
import com.example.badmintonbookingapp.util.UserLocationState

/**
 * Lifecycle-aware MVVM ViewModel coordinating UI state and user intents
 * between Jetpack Compose screens, Firebase Cloud Backend, GPS Location, and offline cache.
 */
class BadmiViewModel(
    private val repository: BadmiRepository = BadmiRepository
) : ViewModel() {

    val isFirebaseConnected: Boolean get() = repository.isFirebaseConnected()
    val userLocation: UserLocationState get() = repository.userLocationState.value
    val currentUser: UserProfile get() = repository.userProfileState.value
    val appSettings: AppSettings get() = repository.appSettingsState.value
    val isLoggedIn: Boolean get() = repository.isLoggedIn()
    val currentOtpCode: String get() = repository.currentOtpCodeState.value

    val courts: List<Court> get() = repository.courtsState
    val bookingDraft: BookingDraft get() = repository.bookingDraftState.value
    val courtFilter: CourtFilterCriteria get() = repository.courtFilterState.value
    val bookingAddOns: List<BookingAddOnOption> get() = repository.getBookingAddOns()

    val bookings: List<BookingItem> get() = repository.bookingsState
    val matches: List<MatchItem> get() = repository.matchesState
    val products: List<ProductItem> get() = repository.productsState
    val cartItems: List<CartItem> get() = repository.cartItemsState
    val orders: List<OrderItem> get() = repository.ordersState
    val vouchers: List<VoucherItem> get() = repository.vouchersState
    val notifications: List<NotificationItem> get() = repository.getNotifications()

    // GPS Location Actions
    fun refreshUserLocation(context: Context) = repository.refreshUserLocation(context)

    // Auth Actions (Firebase Google/Gmail + Demo Phone)
    suspend fun loginWithGoogleIdToken(idToken: String): Result<UserProfile> =
        repository.loginWithGoogleIdToken(idToken)

    suspend fun loginWithGmail(email: String, password: String): Result<UserProfile> =
        repository.loginWithGmail(email, password)

    suspend fun registerWithGmail(
        fullName: String,
        email: String,
        phone: String,
        password: String,
    ): Result<UserProfile> = repository.registerWithGmail(fullName, email, phone, password)

    suspend fun resendEmailOtp(): Result<String> = repository.resendEmailOtp()
    suspend fun verifyEmailOtp(inputCode: String): Result<Boolean> = repository.verifyEmailOtp(inputCode)
    suspend fun sendPasswordReset(emailOrPhone: String, newLocalPassword: String = ""): Result<Unit> =
        repository.sendPasswordReset(emailOrPhone, newLocalPassword)

    fun login(phoneOrEmail: String, password: String): Result<UserProfile> =
        repository.login(phoneOrEmail, password)

    fun completeOnboarding(skillLevel: String) = repository.completeOnboarding(skillLevel)
    fun switchAccountForDemo(userId: String): Boolean = repository.switchAccountForDemo(userId)
    fun logout() = repository.logout()

    // Booking & Manager Check-in Actions
    fun toggleFavorite(courtId: String): Boolean = repository.toggleFavorite(courtId)
    fun toggleDraftAddOn(addOnId: String) = repository.toggleBookingDraftAddOn(addOnId)
    fun updateDraftNote(note: String) = repository.updateBookingDraftNote(note)

    suspend fun confirmDraftBookingAtomic(paymentMethod: String): Result<BookingItem> =
        repository.confirmDraftBookingAtomic(paymentMethod)

    fun confirmDraftBooking(paymentMethod: String): BookingItem =
        repository.confirmDraftBooking(paymentMethod)

    fun confirmBookingPayment(bookingId: String): Boolean =
        repository.confirmBookingPayment(bookingId)

    fun cancelBooking(bookingId: String, reason: String): Boolean =
        repository.cancelBooking(bookingId, reason)

    fun getCancelPolicy(bookingId: String): CancelPolicy =
        repository.getCancelPolicy(bookingId)

    fun checkInByCodeOrQr(codeOrQr: String): Result<BookingItem> =
        repository.checkInBookingByCodeOrQr(codeOrQr)

    fun getManagerSummary(): ManagerDashboardSummary =
        repository.getManagerDashboardSummary()

    // Shop & Voucher Actions
    fun claimPromoCode(code: String): Result<VoucherItem> = repository.claimPromoCode(code)

    fun cancelOrder(orderId: String, reason: String = "Đổi ý / đặt nhầm sản phẩm"): Boolean =
        repository.cancelOrder(orderId, reason)

    fun advanceOrderStatus(orderId: String): Boolean = repository.advanceOrderStatus(orderId)

    fun updateSettings(
        notificationsEnabled: Boolean = appSettings.notificationsEnabled,
        soundEnabled: Boolean = appSettings.soundEnabled,
        darkModeEnabled: Boolean = appSettings.darkModeEnabled,
        demoInspectorEnabled: Boolean = appSettings.demoInspectorEnabled,
    ) = repository.updateSettings(notificationsEnabled, soundEnabled, darkModeEnabled, demoInspectorEnabled)
}

val LocalBadmiViewModel = staticCompositionLocalOf { BadmiViewModel() }
