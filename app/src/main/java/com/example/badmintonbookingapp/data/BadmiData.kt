package com.example.badmintonbookingapp.data

import android.content.Context
import com.example.badmintonbookingapp.model.AppSettings
import com.example.badmintonbookingapp.model.BookingDraft
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.CourtReview
import com.example.badmintonbookingapp.model.CourtServiceItem
import com.example.badmintonbookingapp.model.CourtSortOption
import com.example.badmintonbookingapp.model.ManagerDashboardSummary
import com.example.badmintonbookingapp.model.MatchFilterCriteria
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.model.MatchMemberInfo
import com.example.badmintonbookingapp.model.MatchMessage
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.PaymentPurpose
import com.example.badmintonbookingapp.model.SlotLockInfo
import com.example.badmintonbookingapp.model.SlotLockType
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
    val activePartnerManager: UserProfile? get() = BadmiRepository.getEffectivePartnerManager()
    val isPartnerModeActive: Boolean get() = BadmiRepository.getEffectivePartnerManager() != null
    val currentOtpCode: String get() = BadmiRepository.currentOtpCodeState.value
    val currentEmailOtp: String get() = BadmiRepository.currentEmailOtpState.value
    val currentPasswordResetOtp: String get() = BadmiRepository.currentPasswordResetOtpState.value
    val sampleCourts: List<Court> get() = BadmiRepository.courtsState
    val sampleTimeSlots: List<TimeSlot> get() = BadmiRepository.timeSlotsState
    val currentBookingDraft: BookingDraft get() = BadmiRepository.bookingDraftState.value
    val currentCourtFilter: CourtFilterCriteria get() = BadmiRepository.courtFilterState.value
    val sampleMatches: List<MatchItem> get() = BadmiRepository.matchesState
    val sampleBookings: List<BookingItem> get() = BadmiRepository.bookingsState
    val sampleVouchers: List<VoucherItem> get() = BadmiRepository.vouchersState
    val sampleNotifications: List<NotificationItem> get() = BadmiRepository.getNotifications()
    val lastBookingEmailStatus: String? get() = BadmiRepository.lastBookingEmailStatusState.value

    fun notifyBookingConfirmed(context: Context, booking: BookingItem, transferContent: String = "") =
        BadmiRepository.notifyBookingConfirmed(context, booking, transferContent)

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
    fun requestPasswordResetOtp(emailOrPhone: String): Result<String> = BadmiRepository.requestPasswordResetOtp(emailOrPhone)
    fun confirmPasswordResetWithOtp(otpInput: String, newPassword: String): Result<Unit> =
        BadmiRepository.confirmPasswordResetWithOtp(otpInput, newPassword)
    fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
        BadmiRepository.changePassword(currentPassword, newPassword)

    fun login(phoneOrEmail: String, password: String): Result<UserProfile> = BadmiRepository.login(phoneOrEmail, password)
    fun authenticatePartnerPortal(emailOrPhone: String, password: String): Result<UserProfile> =
        BadmiRepository.authenticatePartnerPortal(emailOrPhone, password)
    fun exitPartnerPortal() = BadmiRepository.exitPartnerPortal()
    fun getManagedCourtsForCurrentManager(): List<Court> = BadmiRepository.getManagedCourtsForCurrentManager()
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
        nickname: String = sampleUser.nickname,
        avatarUri: String = sampleUser.avatarUri,
        heightCm: Int = sampleUser.heightCm,
        strengths: String = sampleUser.strengths,
        weaknesses: String = sampleUser.weaknesses,
        racketModel: String = sampleUser.racketModel,
        bio: String = sampleUser.bio,
        skillSmash: Int = sampleUser.skillSmash,
        skillDefense: Int = sampleUser.skillDefense,
        skillNet: Int = sampleUser.skillNet,
        skillFootwork: Int = sampleUser.skillFootwork,
        skillStamina: Int = sampleUser.skillStamina,
        stringType: String = sampleUser.stringType,
        stringTensionKg: Double = sampleUser.stringTensionKg,
        lastStrungDate: String = sampleUser.lastStrungDate,
    ): UserProfile = BadmiRepository.updateUserProfile(
        name = name,
        phone = phone,
        email = email,
        skillLevel = skillLevel,
        playStyle = playStyle,
        handedness = handedness,
        address = address,
        nickname = nickname,
        avatarUri = avatarUri,
        heightCm = heightCm,
        strengths = strengths,
        weaknesses = weaknesses,
        racketModel = racketModel,
        bio = bio,
        skillSmash = skillSmash,
        skillDefense = skillDefense,
        skillNet = skillNet,
        skillFootwork = skillFootwork,
        skillStamina = skillStamina,
        stringType = stringType,
        stringTensionKg = stringTensionKg,
        lastStrungDate = lastStrungDate,
    )

    fun toggleBuddy(targetUserId: String): Boolean = BadmiRepository.toggleBuddy(targetUserId)
    fun setCourtOffPeakDiscount(courtId: String, percent: Int): Boolean = BadmiRepository.setCourtOffPeakDiscount(courtId, percent)
    fun updateBookingDraftServiceNote(serviceId: String, note: String) = BadmiRepository.updateBookingDraftServiceNote(serviceId, note)
    fun toggleMatchUrgent(matchId: String): Boolean = BadmiRepository.toggleMatchUrgent(matchId)
    fun requestJoinOrWaitlistMatch(matchId: String): Result<String> = BadmiRepository.requestJoinOrWaitlistMatch(matchId)
    fun approveMatchRequest(matchId: String, targetUserId: String): Boolean = BadmiRepository.approveMatchRequest(matchId, targetUserId)
    fun rejectMatchRequest(matchId: String, targetUserId: String): Boolean = BadmiRepository.rejectMatchRequest(matchId, targetUserId)
    fun generateBalancedTeams(match: MatchItem): Pair<List<MatchMemberInfo>, List<MatchMemberInfo>> = BadmiRepository.generateBalancedTeams(match)
    fun saveMatchSetScore(matchId: String, teamA: Int, teamB: Int): Boolean = BadmiRepository.saveMatchSetScore(matchId, teamA, teamB)
    fun createMatchPoll(matchId: String, question: String, options: List<String>): Boolean = BadmiRepository.createMatchPoll(matchId, question, options)
    fun voteMatchPoll(matchId: String, optionId: String): Boolean = BadmiRepository.voteMatchPoll(matchId, optionId)
    fun pinMatchMessage(matchId: String, text: String): Boolean = BadmiRepository.pinMatchMessage(matchId, text)
    fun toggleMessageReaction(matchId: String, messageId: String, reactionKey: String): Boolean =
        BadmiRepository.toggleMessageReaction(matchId, messageId, reactionKey)
    fun sendMatchImageMessage(matchId: String, imagePath: String, caption: String = ""): MatchMessage? =
        BadmiRepository.sendMatchImageMessage(matchId, imagePath, caption)

    // Partner Courts, In-Venue Gear/Services & Real-Time Slot Matrix API
    fun toggleFavorite(courtId: String): Boolean = BadmiRepository.toggleFavorite(courtId)
    fun getCourtById(id: String): Court? = BadmiRepository.getCourtById(id)
    fun addOrUpdateCourt(
        courtId: String? = null,
        name: String,
        address: String,
        district: String,
        pricePerHour: Int,
        peakPricePerHour: Int = pricePerHour + 20000,
        weekendExtra: Int = 15000,
        totalCourts: Int = 6,
        surfaceType: String = "Thảm tiêu chuẩn BWF",
        openingHours: String = "06:00 - 23:00",
        phoneNumber: String = "028 3899 1228",
        hasCoach: Boolean = false,
        amenities: List<String>? = null,
        description: String? = null,
        bankBin: String = "970422",
        bankName: String = "MBBank",
        bankAccount: String = "1908190228",
        bankOwner: String = "BADMISPOT PARTNER",
        latitude: Double = userLocation.latitude,
        longitude: Double = userLocation.longitude,
    ): Court = BadmiRepository.addOrUpdateCourt(
        courtId = courtId,
        name = name,
        address = address,
        district = district,
        pricePerHour = pricePerHour,
        peakPricePerHour = peakPricePerHour,
        weekendExtra = weekendExtra,
        totalCourts = totalCourts,
        surfaceType = surfaceType,
        openingHours = openingHours,
        phoneNumber = phoneNumber,
        hasCoach = hasCoach,
        amenities = amenities,
        description = description,
        bankBin = bankBin,
        bankName = bankName,
        bankAccount = bankAccount,
        bankOwner = bankOwner,
        latitude = latitude,
        longitude = longitude,
    )

    fun getServicesForCourt(courtId: String): List<CourtServiceItem> = BadmiRepository.getServicesForCourt(courtId)
    fun saveCourtServiceItem(
        courtId: String,
        serviceId: String? = null,
        name: String,
        category: String,
        price: Int,
        unit: String,
        subtitle: String = "",
        imageRes: String = "",
        isAvailable: Boolean = true,
    ): CourtServiceItem? = BadmiRepository.saveCourtServiceItem(courtId, serviceId, name, category, price, unit, subtitle, imageRes, isAvailable)
    fun toggleCourtServiceAvailability(courtId: String, serviceId: String): Boolean =
        BadmiRepository.toggleCourtServiceAvailability(courtId, serviceId)
    fun removeCourtServiceItem(courtId: String, serviceId: String): Boolean =
        BadmiRepository.removeCourtServiceItem(courtId, serviceId)

    fun countOpenHourWindowsToday(court: Court, dateKey: String = BadmiDateUtils.todayKey()): Int =
        BadmiRepository.countOpenHourWindowsToday(court, dateKey)
    fun lockSlotByManager(
        courtId: String,
        courtNumber: String,
        dateKey: String,
        timeSlot: String,
        lockType: SlotLockType,
        note: String = "",
    ): Result<SlotLockInfo> = BadmiRepository.lockSlotByManager(courtId, courtNumber, dateKey, timeSlot, lockType, note)
    fun unlockSlotByManager(courtId: String, courtNumber: String, dateKey: String, timeSlot: String): Boolean =
        BadmiRepository.unlockSlotByManager(courtId, courtNumber, dateKey, timeSlot)

    fun updateCourtFilter(filter: CourtFilterCriteria) = BadmiRepository.updateCourtFilter(filter)
    fun getSearchSuggestions(query: String): List<String> = BadmiRepository.getSearchSuggestions(query)
    fun searchCourts(filter: CourtFilterCriteria): List<Court> = BadmiRepository.searchCourts(filter)
    fun getSortedCourts(sortBy: CourtSortOption = CourtSortOption.DISTANCE): List<Court> = BadmiRepository.getSortedCourts(sortBy)
    fun getNearbyCourts(maxDistanceKm: Double = 3.5): List<Court> = BadmiRepository.getNearbyCourts(maxDistanceKm)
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
        repeatWeeks: Int = 1,
    ) = BadmiRepository.prepareBookingDraft(court, courtNumber, dateLabel, dateKey, selectedSlots, rawAmount, repeatWeeks)

    fun updateBookingDraftServiceQuantity(serviceId: String, newQty: Int) =
        BadmiRepository.updateBookingDraftServiceQuantity(serviceId, newQty)
    fun toggleBookingDraftAddOn(serviceId: String) = BadmiRepository.toggleBookingDraftAddOn(serviceId)
    fun updateBookingDraftRepeatWeeks(weeks: Int) = BadmiRepository.updateBookingDraftRepeatWeeks(weeks)
    fun updateBookingDraftNote(note: String) = BadmiRepository.updateBookingDraftNote(note)
    fun applyVoucherToDraft(voucher: VoucherItem?) = BadmiRepository.applyVoucherToDraft(voucher)
    suspend fun confirmDraftBookingAtomic(
        paymentMethod: String,
        purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    ): Result<BookingItem> = BadmiRepository.confirmDraftBookingAtomic(paymentMethod, purpose)
    fun confirmDraftBooking(
        paymentMethod: String,
        purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    ): BookingItem = BadmiRepository.confirmDraftBooking(paymentMethod, purpose)

    // Booking, Reschedule & Manager Check-in API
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

    fun rescheduleBooking(
        bookingId: String,
        newCourtNumber: String,
        newDateLabel: String,
        newDateKey: String,
        newSelectedSlots: List<String>,
    ): Result<BookingItem> = BadmiRepository.rescheduleBooking(bookingId, newCourtNumber, newDateLabel, newDateKey, newSelectedSlots)

    fun confirmBookingPayment(bookingId: String): Boolean = BadmiRepository.confirmBookingPayment(bookingId)
    fun completeBooking(bookingId: String): Boolean = BadmiRepository.completeBooking(bookingId)
    fun checkInBookingByCodeOrQr(rawCode: String): Result<BookingItem> = BadmiRepository.checkInBookingByCodeOrQr(rawCode)
    fun cancelBooking(bookingId: String, reason: String = "", byManager: Boolean = false): Boolean =
        BadmiRepository.cancelBooking(bookingId, reason, byManager)
    fun getCancelPolicy(bookingId: String): CancelPolicy = BadmiRepository.getCancelPolicy(bookingId)
    fun validateBookingDraft(): String? = BadmiRepository.validateBookingDraft()
    fun getBookingById(id: String): BookingItem? = BadmiRepository.getBookingById(id)
    fun getUpcomingBookings(): List<BookingItem> = BadmiRepository.getUpcomingBookings()
    fun getActiveBookingsCount(): Int = BadmiRepository.getActiveBookingsCount()
    fun getTotalAmountSpent(): Int = BadmiRepository.getTotalAmountSpent()
    fun getUserStatisticsSummary(): UserStatsSummary = BadmiRepository.getUserStatisticsSummary()
    fun getManagerDashboardSummary(courtIdFilter: String = "ALL", periodDays: Int = 0): ManagerDashboardSummary =
        BadmiRepository.getManagerDashboardSummary(courtIdFilter, periodDays)
    fun getFilteredBookings(
        status: String = "Tất cả",
        query: String = "",
        includeAllUsers: Boolean = false,
        courtIdFilter: String = "ALL",
    ): List<BookingItem> = BadmiRepository.getFilteredBookings(status, query, includeAllUsers, courtIdFilter)

    // Match & Community API
    fun canAccessMatchRoom(matchId: String): Boolean = BadmiRepository.canAccessMatchRoom(matchId)
    fun getRemainingSecondsForMatch(match: MatchItem): Int = BadmiRepository.getRemainingSecondsForMatch(match)
    fun getMatchMembers(match: MatchItem): List<MatchMemberInfo> = BadmiRepository.getMatchMembers(match)
    fun findConflictingMatch(target: MatchItem, userId: String = sampleUser.id): MatchItem? =
        BadmiRepository.findConflictingMatch(target, userId)
    fun isSkillCompatible(userSkill: String, matchSkill: String): Boolean =
        BadmiRepository.isSkillCompatible(userSkill, matchSkill)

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
        courtId: String = "",
        dateKey: String = "",
        linkedBookingId: String = "",
    ): MatchItem = BadmiRepository.createMatch(
        title = title,
        courtName = courtName,
        address = address,
        date = date,
        time = time,
        format = format,
        skillLevel = skillLevel,
        maxPlayers = maxPlayers,
        feePerPlayer = feePerPlayer,
        hostName = hostName,
        description = description,
        courtId = courtId,
        dateKey = dateKey,
        linkedBookingId = linkedBookingId,
    )

    suspend fun joinMatchAtomic(matchId: String): Result<Boolean> = BadmiRepository.joinMatchAtomic(matchId)
    fun joinMatch(matchId: String): Boolean = BadmiRepository.joinMatch(matchId)
    fun leaveMatch(matchId: String): Boolean = BadmiRepository.leaveMatch(matchId)
    fun kickMatchMember(matchId: String, targetUserId: String): Boolean = BadmiRepository.kickMatchMember(matchId, targetUserId)
    fun closeMatchRecruitment(matchId: String): Boolean = BadmiRepository.closeMatchRecruitment(matchId)
    fun cancelMatch(matchId: String): Boolean = BadmiRepository.cancelMatch(matchId)
    fun rateMatch(matchId: String, rating: Double, comment: String, tags: List<String> = emptyList()): Boolean = BadmiRepository.rateMatch(matchId, rating, comment, tags)
    fun getMessagesForMatch(matchId: String): List<MatchMessage> = BadmiRepository.getMessagesForMatch(matchId)
    fun sendMatchMessage(matchId: String, text: String): MatchMessage? = BadmiRepository.sendMatchMessage(matchId, text)
    fun filterMatches(filter: MatchFilterCriteria): List<MatchItem> = BadmiRepository.filterMatches(filter)
    fun getAvailableMatches(): List<MatchItem> = BadmiRepository.getAvailableMatches()

    // Voucher, Promo & Loyalty API
    fun redeemLoyaltyVoucher(): Result<VoucherItem> = BadmiRepository.redeemLoyaltyVoucher()
    fun selectVoucher(code: String): VoucherItem? = BadmiRepository.selectVoucher(code)
    fun claimPromoCode(rawCode: String): Result<VoucherItem> = BadmiRepository.claimPromoCode(rawCode)
    fun getSelectedVoucher(): VoucherItem? = BadmiRepository.getSelectedVoucher()
    fun getBestAvailableVoucher(amount: Int, targetScope: String = "BOOKING"): VoucherItem? = BadmiRepository.getBestAvailableVoucher(amount, targetScope)
    fun calculateDiscount(code: String, amount: Int, targetScope: String = "BOOKING"): Int = BadmiRepository.calculateDiscount(code, amount, targetScope)

    // Notification API
    fun markNotificationAsRead(id: String): Boolean = BadmiRepository.markNotificationAsRead(id)
    fun markAllNotificationsAsRead() = BadmiRepository.markAllNotificationsAsRead()
    fun addNotification(title: String, message: String, category: String): NotificationItem = BadmiRepository.addNotification(title, message, category)
    fun getUnreadNotificationCount(): Int = BadmiRepository.getUnreadNotificationCount()
}
