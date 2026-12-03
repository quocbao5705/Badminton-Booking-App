package com.example.badmintonbookingapp.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import com.example.badmintonbookingapp.data.BadmiRepository
import com.example.badmintonbookingapp.model.AppSettings
import com.example.badmintonbookingapp.model.BookingDraft
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.CourtServiceItem
import com.example.badmintonbookingapp.model.ManagerDashboardSummary
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.PaymentPurpose
import com.example.badmintonbookingapp.model.SlotLockInfo
import com.example.badmintonbookingapp.model.SlotLockType
import com.example.badmintonbookingapp.model.UserProfile
import com.example.badmintonbookingapp.model.VoucherItem
import com.example.badmintonbookingapp.util.UserLocationState

/**
 * Lifecycle-aware MVVM ViewModel coordinating UI state and user intents
 * between Partner Court Manager Mode, Player Mode, Firebase Cloud Backend, GPS, and SQLite cache.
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

    val bookings: List<BookingItem> get() = repository.bookingsState
    val matches: List<MatchItem> get() = repository.matchesState
    val vouchers: List<VoucherItem> get() = repository.vouchersState
    val notifications: List<NotificationItem> get() = repository.getNotifications()

    fun getServicesForCourt(courtId: String): List<CourtServiceItem> =
        repository.getServicesForCourt(courtId)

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

    // Booking, Slot Lock & Manager Check-in Actions
    fun toggleFavorite(courtId: String): Boolean = repository.toggleFavorite(courtId)
    fun toggleDraftAddOn(serviceId: String) = repository.toggleBookingDraftAddOn(serviceId)
    fun updateDraftServiceQuantity(serviceId: String, qty: Int) =
        repository.updateBookingDraftServiceQuantity(serviceId, qty)
    fun updateDraftRepeatWeeks(weeks: Int) = repository.updateBookingDraftRepeatWeeks(weeks)
    fun updateDraftNote(note: String) = repository.updateBookingDraftNote(note)

    suspend fun confirmDraftBookingAtomic(
        paymentMethod: String,
        purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    ): Result<BookingItem> = repository.confirmDraftBookingAtomic(paymentMethod, purpose)

    fun confirmDraftBooking(
        paymentMethod: String,
        purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    ): BookingItem = repository.confirmDraftBooking(paymentMethod, purpose)

    fun rescheduleBooking(
        bookingId: String,
        newCourtNumber: String,
        newDateLabel: String,
        newDateKey: String,
        newSelectedSlots: List<String>,
    ): Result<BookingItem> =
        repository.rescheduleBooking(bookingId, newCourtNumber, newDateLabel, newDateKey, newSelectedSlots)

    fun lockSlotByManager(
        courtId: String,
        courtNumber: String,
        dateKey: String,
        timeSlot: String,
        lockType: SlotLockType,
        note: String = "",
    ): Result<SlotLockInfo> = repository.lockSlotByManager(courtId, courtNumber, dateKey, timeSlot, lockType, note)

    fun unlockSlotByManager(courtId: String, courtNumber: String, dateKey: String, timeSlot: String): Boolean =
        repository.unlockSlotByManager(courtId, courtNumber, dateKey, timeSlot)

    fun confirmBookingPayment(bookingId: String): Boolean =
        repository.confirmBookingPayment(bookingId)

    fun cancelBooking(bookingId: String, reason: String, byManager: Boolean = false): Boolean =
        repository.cancelBooking(bookingId, reason, byManager)

    fun getCancelPolicy(bookingId: String): CancelPolicy =
        repository.getCancelPolicy(bookingId)

    fun checkInByCodeOrQr(codeOrQr: String): Result<BookingItem> =
        repository.checkInBookingByCodeOrQr(codeOrQr)

    fun getManagerSummary(courtIdFilter: String = "ALL", periodDays: Int = 0): ManagerDashboardSummary =
        repository.getManagerDashboardSummary(courtIdFilter, periodDays)

    // Voucher & Loyalty Actions
    fun claimPromoCode(code: String): Result<VoucherItem> = repository.claimPromoCode(code)
    fun redeemLoyaltyVoucher(): Result<VoucherItem> = repository.redeemLoyaltyVoucher()

    fun updateSettings(
        notificationsEnabled: Boolean = appSettings.notificationsEnabled,
        soundEnabled: Boolean = appSettings.soundEnabled,
        darkModeEnabled: Boolean = appSettings.darkModeEnabled,
        demoInspectorEnabled: Boolean = appSettings.demoInspectorEnabled,
    ) = repository.updateSettings(notificationsEnabled, soundEnabled, darkModeEnabled, demoInspectorEnabled)
}

val LocalBadmiViewModel = staticCompositionLocalOf { BadmiViewModel() }
