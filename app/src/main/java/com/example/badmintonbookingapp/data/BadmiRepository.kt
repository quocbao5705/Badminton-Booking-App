package com.example.badmintonbookingapp.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.badmintonbookingapp.model.MatchRating
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.OrderItem
import com.example.badmintonbookingapp.model.ProductItem
import com.example.badmintonbookingapp.model.TimeSlot
import com.example.badmintonbookingapp.model.UserProfile
import com.example.badmintonbookingapp.model.UserStatsSummary
import com.example.badmintonbookingapp.model.VoucherItem
import com.example.badmintonbookingapp.util.BadmiLocationHelper
import com.example.badmintonbookingapp.util.UserLocationState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

data class BookingDayOption(
    val dayOfWeek: String,
    val dayNumber: String,
    val fullLabel: String,
    val dateKey: String,
    val isWeekend: Boolean = false,
)

object BadmiDateUtils {
    fun getUpcomingDays(count: Int = 7): List<BookingDayOption> {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayNumFmt = SimpleDateFormat("dd", Locale.US)
        val fullDateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val cal = Calendar.getInstance()
        return (0 until count).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val dayOfWeekVal = c.get(Calendar.DAY_OF_WEEK)
            val weekend = dayOfWeekVal == Calendar.SATURDAY || dayOfWeekVal == Calendar.SUNDAY
            val dow = when (dayOfWeekVal) {
                Calendar.MONDAY -> "T2"
                Calendar.TUESDAY -> "T3"
                Calendar.WEDNESDAY -> "T4"
                Calendar.THURSDAY -> "T5"
                Calendar.FRIDAY -> "T6"
                Calendar.SATURDAY -> "T7"
                else -> "CN"
            }
            val dowLong = when (dayOfWeekVal) {
                Calendar.MONDAY -> "Thứ Hai"
                Calendar.TUESDAY -> "Thứ Ba"
                Calendar.WEDNESDAY -> "Thứ Tư"
                Calendar.THURSDAY -> "Thứ Năm"
                Calendar.FRIDAY -> "Thứ Sáu"
                Calendar.SATURDAY -> "Thứ Bảy"
                else -> "Chủ Nhật"
            }
            val dateStr = fullDateFmt.format(c.time)
            val label = when (offset) {
                0 -> "Hôm nay, $dateStr"
                1 -> "Ngày mai, $dateStr"
                else -> "$dowLong, $dateStr"
            }
            BookingDayOption(
                dayOfWeek = dow,
                dayNumber = dayNumFmt.format(c.time),
                fullLabel = label,
                dateKey = keyFmt.format(c.time),
                isWeekend = weekend,
            )
        }
    }

    fun isWeekendDateKey(dateKey: String): Boolean {
        if (dateKey.isBlank()) return false
        return runCatching {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return false
            val c = Calendar.getInstance().apply { time = parsed }
            val d = c.get(Calendar.DAY_OF_WEEK)
            d == Calendar.SATURDAY || d == Calendar.SUNDAY
        }.getOrDefault(false)
    }

    fun computeEpochMillisForMatch(dateLabel: String, timeRange: String): Long {
        val startHour = timeRange.substringBefore(":").trim().toIntOrNull() ?: 18
        val startMinute = timeRange.substringAfter(":").substringBefore(" ").trim().toIntOrNull() ?: 0
        val cal = Calendar.getInstance()
        val parsedDate = Regex("\\d{2}/\\d{2}/\\d{4}").find(dateLabel)?.value
        if (parsedDate != null) {
            runCatching {
                val d = SimpleDateFormat("dd/MM/yyyy", Locale.US).parse(parsedDate)
                if (d != null) cal.time = d
            }
        } else {
            when {
                dateLabel.contains("Ngày mai", true) -> cal.add(Calendar.DAY_OF_YEAR, 1)
                dateLabel.contains("Thứ Bảy", true) -> {
                    val diff = (Calendar.SATURDAY - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
                    cal.add(Calendar.DAY_OF_YEAR, if (diff == 0) 7 else diff)
                }
                dateLabel.contains("Chủ Nhật", true) -> {
                    val diff = (Calendar.SUNDAY - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
                    cal.add(Calendar.DAY_OF_YEAR, if (diff == 0) 7 else diff)
                }
            }
        }
        cal.set(Calendar.HOUR_OF_DAY, startHour)
        cal.set(Calendar.MINUTE, startMinute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis < System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    fun currentTimeHm(): String = SimpleDateFormat("HH:mm", Locale.US).format(Calendar.getInstance().time)
    fun currentDateTimeText(): String = SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.US).format(Calendar.getInstance().time)
    fun currentHour24(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    /**
     * Thời điểm bắt đầu chơi (epoch millis) từ dateKey "yyyy-MM-dd" và khung giờ "HH:mm - HH:mm".
     * Trả về null nếu thiếu ngày hoặc sai định dạng (ví dụ dữ liệu mẫu cũ không có dateKey).
     */
    fun bookingStartMillis(dateKey: String, timeSlot: String): Long? {
        if (dateKey.isBlank()) return null
        val startText = timeSlot.trim().substringBefore(" ").substringBefore("-").trim()
        val hour = startText.substringBefore(":").toIntOrNull() ?: return null
        val minute = startText.substringAfter(":", "0").toIntOrNull() ?: 0
        if (hour !in 0..23 || minute !in 0..59) return null
        val day = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(dateKey)
        }.getOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = day
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}

object BadmiRepository {
    private var dbHelper: BadmiDatabaseHelper? = null
    private var isInitialized = false
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val orderSeq = AtomicLong(System.currentTimeMillis())

    private fun nextSortOrder(): Long {
        val now = System.currentTimeMillis()
        return orderSeq.updateAndGet { prev -> if (now > prev) now else prev + 1 }
    }

    // Cloud & GPS Status States
    val isFirebaseConnectedState = mutableStateOf(false)
    val cloudUsersCountState = mutableStateOf(2)
    val userLocationState = mutableStateOf(UserLocationState())

    val usersState = mutableStateListOf<StoredUserAccount>().apply {
        add(StoredUserAccount(BadmiSeedData.initialUser, "123456"))
        add(StoredUserAccount(BadmiSeedData.managerUser, "123456"))
    }
    val userProfileState = mutableStateOf(BadmiSeedData.initialUser)
    val currentOtpCodeState = mutableStateOf("8823")
    val currentEmailOtpState = mutableStateOf("")

    private var pendingRegName: String = ""
    private var pendingRegPhone: String = ""
    private var pendingRegPassword: String = ""

    val appSettingsState = mutableStateOf(AppSettings())
    val courtsState = mutableStateListOf<Court>().apply {
        addAll(applyLocationAndFavorites(BadmiSeedData.initialCourts, BadmiSeedData.initialUser.favoriteCourtIds, UserLocationState()))
    }
    val courtReviewsState = mutableStateListOf<CourtReview>().apply { addAll(BadmiSeedData.initialReviews) }
    val timeSlotsState = mutableStateListOf<TimeSlot>().apply { addAll(BadmiSeedData.initialTimeSlots) }
    val bookedSlotMapState = mutableStateOf(initialSeedBookedMap())
    val bookingDraftState = mutableStateOf(BookingDraft())
    val courtFilterState = mutableStateOf(CourtFilterCriteria())

    val matchesState = mutableStateListOf<MatchItem>().apply { addAll(BadmiSeedData.initialMatches) }
    val matchMessagesState = mutableStateListOf<MatchMessage>().apply { addAll(BadmiSeedData.initialMatchMessages) }
    val productsState = mutableStateListOf<ProductItem>().apply { addAll(BadmiSeedData.initialProducts) }
    val cartItemsState = mutableStateListOf<CartItem>().apply { addAll(BadmiSeedData.initialCart) }
    val bookingsState = mutableStateListOf<BookingItem>().apply { addAll(BadmiSeedData.initialBookings) }
    val ordersState = mutableStateListOf<OrderItem>().apply { addAll(BadmiSeedData.initialOrders) }
    val vouchersState = mutableStateListOf<VoucherItem>().apply { addAll(BadmiSeedData.initialVouchers) }
    val notificationsState = mutableStateListOf<NotificationItem>().apply { addAll(BadmiSeedData.initialNotifications) }
    val matchRatingsState = mutableStateListOf<MatchRating>()

    private fun initialSeedBookedMap(): Map<String, String> {
        val today = BadmiDateUtils.todayKey()
        return BadmiSeedData.initialBookedSlots.associate { (cId, cNum, time) ->
            val bkId = if (cId == "court_1" && cNum == "Sân 02") "bk_1" else "seed_bk"
            "$cId|$cNum|$today|$time" to bkId
        }
    }

    private fun applyLocationAndFavorites(
        courts: List<Court>,
        favoriteIds: List<String>,
        loc: UserLocationState,
    ): List<Court> {
        return courts.map { c ->
            val dist = BadmiLocationHelper.calculateDistanceKm(
                startLat = loc.latitude,
                startLng = loc.longitude,
                endLat = c.latitude,
                endLng = c.longitude,
            )
            c.copy(
                distanceKm = dist,
                isFavorite = favoriteIds.contains(c.id),
            )
        }
    }

    fun init(context: Context) {
        if (isInitialized) return
        val appCtx = context.applicationContext
        val helper = BadmiDatabaseHelper(appCtx)
        dbHelper = helper
        loadAllFromLocalCache(helper)

        // Initialize Firebase Cloud Backend (activates automatically if google-services.json exists)
        val cloudReady = BadmiFirebaseService.init(appCtx)
        isFirebaseConnectedState.value = cloudReady

        if (cloudReady) {
            attachCloudRealtimeListeners()
            // Restore existing signed-in Firebase user session if present
            val fbUser = BadmiFirebaseService.getCurrentFirebaseUser()
            if (fbUser != null) {
                repoScope.launch {
                    val profile = BadmiFirebaseService.fetchOrCreateUserProfile(fbUser)
                    applySignedInUser(profile, isOnboardingDone = true)
                }
            }
        }

        // Fetch real GPS location (or safe TP.HCM default)
        refreshUserLocation(appCtx)
        isInitialized = true
    }

    fun refreshUserLocation(context: Context) {
        BadmiLocationHelper.fetchCurrentLocation(context) { locState ->
            updateUserLocation(locState)
        }
    }

    fun updateUserLocation(locState: UserLocationState) {
        userLocationState.value = locState
        val favs = userProfileState.value.favoriteCourtIds
        val updated = applyLocationAndFavorites(courtsState.toList(), favs, locState)
        courtsState.clear()
        courtsState.addAll(updated)
    }

    private fun attachCloudRealtimeListeners() {
        val currentUser = userProfileState.value
        BadmiFirebaseService.startRealtimeSync(
            currentUserId = currentUser.id,
            isManager = currentUser.isManager,
            onCourtsUpdated = { cloudCourts ->
                val favs = userProfileState.value.favoriteCourtIds
                val withGps = applyLocationAndFavorites(cloudCourts, favs, userLocationState.value)
                courtsState.clear()
                courtsState.addAll(withGps)
            },
            onReviewsUpdated = { cloudReviews ->
                courtReviewsState.clear()
                courtReviewsState.addAll(cloudReviews)
            },
            onBookedSlotsUpdated = { cloudSlotMap ->
                bookedSlotMapState.value = cloudSlotMap
            },
            onBookingsUpdated = { cloudBookings ->
                bookingsState.clear()
                bookingsState.addAll(cloudBookings)
            },
            onOrdersUpdated = { cloudOrders ->
                ordersState.clear()
                ordersState.addAll(cloudOrders)
            },
            onMatchesUpdated = { cloudMatches ->
                val uid = userProfileState.value.id
                matchesState.clear()
                matchesState.addAll(cloudMatches.map { it.copy(isUserJoined = it.isJoinedBy(uid)) })
            },
            onMatchMessagesUpdated = { cloudMsgs ->
                val uid = userProfileState.value.id
                matchMessagesState.clear()
                matchMessagesState.addAll(cloudMsgs.map { it.copy(isMine = it.isSentBy(uid)) })
            },
            onVouchersUpdated = { cloudVouchers ->
                val currentSelected = vouchersState.find { it.isSelected }?.code
                vouchersState.clear()
                vouchersState.addAll(
                    cloudVouchers.mapIndexed { idx, v ->
                        val selected = if (currentSelected != null) v.code == currentSelected else idx == 0
                        v.copy(isSelected = selected && v.remainingUses > 0)
                    }
                )
            },
            onNotificationsUpdated = { cloudNotifs ->
                notificationsState.clear()
                notificationsState.addAll(cloudNotifs)
            },
            onUsersCountUpdated = { count ->
                cloudUsersCountState.value = count.coerceAtLeast(usersState.size)
            }
        )
    }

    private fun loadAllFromLocalCache(helper: BadmiDatabaseHelper) {
        val loadedUsers = helper.loadAllUsers()
        usersState.clear()
        usersState.addAll(loadedUsers)

        val settings = helper.loadSettings()
        appSettingsState.value = settings

        val activeAccount = usersState.find { it.profile.id == settings.currentUserId }
            ?: usersState.firstOrNull()
            ?: StoredUserAccount(BadmiSeedData.initialUser, "123456")
        userProfileState.value = activeAccount.profile

        courtsState.clear()
        courtsState.addAll(
            applyLocationAndFavorites(helper.loadCourts(), activeAccount.profile.favoriteCourtIds, userLocationState.value)
        )

        courtReviewsState.clear()
        courtReviewsState.addAll(helper.loadCourtReviews())

        bookedSlotMapState.value = helper.loadBookedSlotMap()

        bookingsState.clear()
        bookingsState.addAll(helper.loadBookings())

        ordersState.clear()
        ordersState.addAll(helper.loadOrders())

        matchesState.clear()
        matchesState.addAll(helper.loadMatches())

        matchMessagesState.clear()
        matchMessagesState.addAll(helper.loadMatchMessages())

        matchRatingsState.clear()
        matchRatingsState.addAll(helper.loadMatchRatings())

        productsState.clear()
        productsState.addAll(BadmiSeedData.initialProducts)

        cartItemsState.clear()
        cartItemsState.addAll(helper.loadCart(productsState))

        vouchersState.clear()
        vouchersState.addAll(helper.loadVouchers())

        notificationsState.clear()
        notificationsState.addAll(helper.loadNotifications())
    }

    fun resetDataToSeed() {
        pendingRegName = ""
        pendingRegPhone = ""
        pendingRegPassword = ""
        currentOtpCodeState.value = "8823"

        dbHelper?.let { helper ->
            helper.resetToSeed()
            loadAllFromLocalCache(helper)
            bookingDraftState.value = BookingDraft()
            courtFilterState.value = CourtFilterCriteria()
            return
        }
        usersState.clear()
        usersState.add(StoredUserAccount(BadmiSeedData.initialUser, "123456"))
        usersState.add(StoredUserAccount(BadmiSeedData.managerUser, "123456"))
        userProfileState.value = BadmiSeedData.initialUser
        appSettingsState.value = AppSettings()
        courtsState.clear()
        courtsState.addAll(
            applyLocationAndFavorites(
                BadmiSeedData.initialCourts,
                BadmiSeedData.initialUser.favoriteCourtIds,
                userLocationState.value
            )
        )
        courtReviewsState.clear()
        courtReviewsState.addAll(BadmiSeedData.initialReviews)
        timeSlotsState.clear()
        timeSlotsState.addAll(BadmiSeedData.initialTimeSlots)
        bookedSlotMapState.value = initialSeedBookedMap()
        bookingDraftState.value = BookingDraft()
        courtFilterState.value = CourtFilterCriteria()
        matchesState.clear()
        matchesState.addAll(BadmiSeedData.initialMatches)
        matchMessagesState.clear()
        matchMessagesState.addAll(BadmiSeedData.initialMatchMessages)
        productsState.clear()
        productsState.addAll(BadmiSeedData.initialProducts)
        cartItemsState.clear()
        cartItemsState.addAll(BadmiSeedData.initialCart)
        bookingsState.clear()
        bookingsState.addAll(BadmiSeedData.initialBookings)
        ordersState.clear()
        ordersState.addAll(BadmiSeedData.initialOrders)
        vouchersState.clear()
        vouchersState.addAll(BadmiSeedData.initialVouchers)
        notificationsState.clear()
        notificationsState.addAll(BadmiSeedData.initialNotifications)
        matchRatingsState.clear()
    }

    private fun applySignedInUser(profile: UserProfile, isOnboardingDone: Boolean) {
        persistCurrentUser(profile)
        val nextSettings = appSettingsState.value.copy(
            isLoggedIn = true,
            hasCompletedOnboarding = isOnboardingDone,
            currentUserId = profile.id,
        )
        appSettingsState.value = nextSettings
        dbHelper?.saveSettings(nextSettings)
        // Re-evaluate per-user favorite flags, joined matches, and message ownership
        val refreshedCourts = applyLocationAndFavorites(courtsState.toList(), profile.favoriteCourtIds, userLocationState.value)
        courtsState.clear()
        courtsState.addAll(refreshedCourts)
        val refreshedMatches = matchesState.map { it.copy(isUserJoined = it.isJoinedBy(profile.id)) }
        matchesState.clear()
        matchesState.addAll(refreshedMatches)
        val refreshedMessages = matchMessagesState.map { it.copy(isMine = it.isSentBy(profile.id)) }
        matchMessagesState.clear()
        matchMessagesState.addAll(refreshedMessages)

        if (BadmiFirebaseService.isAvailable) {
            attachCloudRealtimeListeners()
        }
    }

    private fun persistCurrentUser(updatedProfile: UserProfile, newPassword: String? = null) {
        userProfileState.value = updatedProfile
        val idx = usersState.indexOfFirst { it.profile.id == updatedProfile.id }
        val pwd = newPassword ?: usersState.getOrNull(idx)?.password ?: "123456"
        if (idx != -1) {
            usersState[idx] = StoredUserAccount(updatedProfile, pwd)
        } else {
            usersState.add(StoredUserAccount(updatedProfile, pwd))
        }
        dbHelper?.saveUser(updatedProfile, pwd)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveUserProfile(updatedProfile)
        }
    }

    // =========================================================================
    // AUTHENTICATION: FIREBASE GMAIL / GOOGLE SIGN-IN + DEMO PHONE FALLBACK
    // =========================================================================

    fun isLoggedIn(): Boolean = appSettingsState.value.isLoggedIn
    fun isFirebaseConnected(): Boolean = isFirebaseConnectedState.value
    fun getAllRegisteredUsers(): List<UserProfile> = usersState.map { it.profile }

    suspend fun loginWithGoogleIdToken(idToken: String): Result<UserProfile> {
        val result = BadmiFirebaseService.signInWithGoogleIdToken(idToken)
        result.onSuccess { profile ->
            applySignedInUser(profile, isOnboardingDone = true)
        }
        return result
    }

    suspend fun loginWithGmail(email: String, password: String): Result<UserProfile> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập địa chỉ Gmail/Email hợp lệ."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự."))
        }
        if (BadmiFirebaseService.isAvailable) {
            val cloudRes = BadmiFirebaseService.signInWithEmail(cleanEmail, password)
            if (cloudRes.isSuccess) {
                val profile = cloudRes.getOrThrow()
                applySignedInUser(profile, isOnboardingDone = true)
                return cloudRes
            }
            // If user entered built-in local manager/demo account before creating it in Firebase, fall back gracefully
            val localMatch = login(cleanEmail, password)
            if (localMatch.isSuccess) return localMatch
            return cloudRes
        }
        return login(cleanEmail, password)
    }

    suspend fun registerWithGmail(
        fullName: String,
        email: String,
        phone: String,
        password: String,
    ): Result<UserProfile> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim().replace(" ", "")
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập họ và tên hợp lệ (từ 2 ký tự)."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập địa chỉ Gmail/Email hợp lệ (VD: tenban@gmail.com)."))
        }
        if (cleanPhone.isNotBlank() && (cleanPhone.length !in 9..11 || !cleanPhone.all { it.isDigit() })) {
            return Result.failure(IllegalArgumentException("Số điện thoại không hợp lệ (9–11 chữ số)."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự."))
        }

        if (BadmiFirebaseService.isAvailable) {
            val cloudRes = BadmiFirebaseService.registerWithEmail(cleanName, cleanEmail, phone.trim(), password)
            cloudRes.onSuccess { profile ->
                val otp = BadmiFirebaseService.issueEmailOtp(profile.id, profile.email).getOrDefault((100000..999999).random().toString())
                currentEmailOtpState.value = otp
                applySignedInUser(profile, isOnboardingDone = false)
            }
            return cloudRes
        }

        // Local offline fallback when google-services.json hasn't been added yet
        val dupEmail = usersState.any { it.profile.email.equals(cleanEmail, ignoreCase = true) }
        if (dupEmail) {
            return Result.failure(IllegalArgumentException("Địa chỉ Email này đã tồn tại trên hệ thống."))
        }
        val newProfile = UserProfile(
            id = "user_${nextSortOrder()}",
            name = cleanName,
            phone = phone.trim().ifBlank { "Chưa cập nhật" },
            email = cleanEmail,
            role = if (cleanEmail.equals("admin@badmispot.vn", ignoreCase = true)) "MANAGER" else "PLAYER",
            skillLevel = "Trung bình",
            matchesPlayed = 0,
            hoursPlayed = 0,
            punctualityRate = 100,
            handedness = "Tay phải",
            playStyle = "Công thủ toàn diện",
            address = "TP. Hồ Chí Minh",
            loyaltyPoints = 50,
            favoriteCourtIds = emptyList(),
            isEmailVerified = false,
            authProvider = "email",
        )
        currentEmailOtpState.value = (100000..999999).random().toString()
        persistCurrentUser(newProfile, password)
        applySignedInUser(newProfile, isOnboardingDone = false)
        return Result.success(newProfile)
    }

    suspend fun resendEmailOtp(): Result<String> {
        val user = userProfileState.value
        val fresh = if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.issueEmailOtp(user.id, user.email).getOrDefault((100000..999999).random().toString())
        } else {
            (100000..999999).random().toString()
        }
        currentEmailOtpState.value = fresh
        return Result.success(fresh)
    }

    suspend fun verifyEmailOtp(inputCode: String): Result<Boolean> {
        val user = userProfileState.value
        val fallback = currentEmailOtpState.value.ifBlank { "123456" }
        val res = if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.verifyEmailOtp(user.id, inputCode, fallback)
        } else {
            val clean = inputCode.trim()
            if (clean.length != 6 || !clean.all { it.isDigit() }) {
                Result.failure(IllegalArgumentException("Mã OTP phải gồm đúng 6 chữ số."))
            } else if (clean == fallback) {
                Result.success(true)
            } else {
                Result.failure(IllegalArgumentException("Mã OTP chưa chính xác."))
            }
        }
        res.onSuccess { verified ->
            if (verified) {
                persistCurrentUser(user.copy(isEmailVerified = true))
            }
        }
        return res
    }

    suspend fun sendPasswordReset(emailOrPhone: String, newLocalPassword: String = ""): Result<Unit> {
        val clean = emailOrPhone.trim()
        if (clean.contains("@") && BadmiFirebaseService.isAvailable) {
            return BadmiFirebaseService.sendPasswordResetEmail(clean)
        }
        return resetPassword(clean, newLocalPassword)
    }

    // Demo Phone Login (backward-compatible)
    fun login(phoneOrEmail: String, password: String): Result<UserProfile> {
        val cleanInput = phoneOrEmail.trim().replace(" ", "")
        if (cleanInput.isBlank() || password.length < 6) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập đầy đủ tài khoản và mật khẩu (tối thiểu 6 ký tự)."))
        }
        val matchedAccount = usersState.find { acc ->
            val savedPhone = acc.profile.phone.replace(" ", "")
            cleanInput == savedPhone || cleanInput.equals(acc.profile.email, ignoreCase = true)
        }
        if (matchedAccount == null || matchedAccount.password != password) {
            return Result.failure(IllegalArgumentException("Tài khoản hoặc mật khẩu không chính xác."))
        }
        applySignedInUser(matchedAccount.profile, isOnboardingDone = true)
        return Result.success(matchedAccount.profile)
    }

    fun switchAccountForDemo(userId: String): Boolean {
        val target = usersState.find { it.profile.id == userId } ?: return false
        applySignedInUser(target.profile, isOnboardingDone = true)
        return true
    }

    fun startRegistration(fullName: String, phone: String, password: String): Result<Unit> {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim().replace(" ", "")
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Họ và tên không được để trống."))
        }
        if (!cleanPhone.matches(Regex("^0\\d{9}$"))) {
            return Result.failure(IllegalArgumentException("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự."))
        }
        val duplicate = usersState.any { it.profile.phone.replace(" ", "") == cleanPhone }
        if (duplicate) {
            return Result.failure(IllegalArgumentException("Số điện thoại này đã được đăng ký. Vui lòng đăng nhập."))
        }
        pendingRegName = cleanName
        pendingRegPhone = phone.trim()
        pendingRegPassword = password
        currentOtpCodeState.value = (1000..9999).random().toString()
        return Result.success(Unit)
    }

    fun regenerateOtp(): String {
        val fresh = (1000..9999).random().toString()
        currentOtpCodeState.value = fresh
        return fresh
    }

    fun verifyOtp(otp: String): Result<Unit> {
        if (otp.length != 4 || !otp.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Mã OTP phải gồm đúng 4 chữ số."))
        }
        val expected = currentOtpCodeState.value
        if (otp != expected && otp != "1234" && otp != "8823") {
            return Result.failure(IllegalArgumentException("Mã OTP chưa đúng. Mã hiện tại của bạn là $expected."))
        }
        if (pendingRegName.isNotBlank()) {
            val newId = "user_${nextSortOrder()}"
            val cleanPhone = pendingRegPhone.replace(" ", "")
            val newUser = UserProfile(
                id = newId,
                name = pendingRegName,
                phone = pendingRegPhone,
                email = "${cleanPhone}@badmispot.vn",
                role = "PLAYER",
                skillLevel = "Trung bình",
                matchesPlayed = 0,
                hoursPlayed = 0,
                punctualityRate = 100,
                handedness = "Tay phải",
                playStyle = "Công thủ toàn diện",
                address = "TP. Hồ Chí Minh",
                loyaltyPoints = 50,
                favoriteCourtIds = emptyList(),
                isEmailVerified = false,
                authProvider = "demo_phone",
            )
            val pwd = pendingRegPassword.ifBlank { "123456" }
            persistCurrentUser(newUser, pwd)
            applySignedInUser(newUser, isOnboardingDone = false)
            pendingRegName = ""
            pendingRegPhone = ""
            pendingRegPassword = ""
        }
        return Result.success(Unit)
    }

    fun completeOnboarding(skillLevel: String) {
        val updatedUser = userProfileState.value.copy(skillLevel = skillLevel)
        applySignedInUser(updatedUser, isOnboardingDone = true)
    }

    fun resetPassword(phoneOrEmail: String, newPassword: String): Result<Unit> {
        val cleanInput = phoneOrEmail.trim().replace(" ", "")
        if (cleanInput.isBlank() || newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập tài khoản và mật khẩu mới từ 6 ký tự."))
        }
        val index = usersState.indexOfFirst { acc ->
            acc.profile.phone.replace(" ", "") == cleanInput ||
                acc.profile.email.equals(cleanInput, ignoreCase = true)
        }
        if (index == -1) {
            return Result.failure(IllegalArgumentException("Không tìm thấy tài khoản khớp với SĐT/Email này."))
        }
        val target = usersState[index]
        usersState[index] = target.copy(password = newPassword)
        dbHelper?.saveUser(target.profile, newPassword)
        return Result.success(Unit)
    }

    fun logout() {
        BadmiFirebaseService.stopRealtimeSync()
        BadmiFirebaseService.signOut()
        val nextSettings = appSettingsState.value.copy(isLoggedIn = false)
        appSettingsState.value = nextSettings
        dbHelper?.saveSettings(nextSettings)
    }

    fun updateSettings(
        notificationsEnabled: Boolean = appSettingsState.value.notificationsEnabled,
        soundEnabled: Boolean = appSettingsState.value.soundEnabled,
        darkModeEnabled: Boolean = appSettingsState.value.darkModeEnabled,
        demoInspectorEnabled: Boolean = appSettingsState.value.demoInspectorEnabled,
    ) {
        val updated = appSettingsState.value.copy(
            notificationsEnabled = notificationsEnabled,
            soundEnabled = soundEnabled,
            darkModeEnabled = darkModeEnabled,
            demoInspectorEnabled = demoInspectorEnabled,
        )
        appSettingsState.value = updated
        dbHelper?.saveSettings(updated)
    }

    // --- User Profile API ---
    fun getUserProfile(): UserProfile = userProfileState.value

    fun updateUserProfile(
        name: String = userProfileState.value.name,
        phone: String = userProfileState.value.phone,
        email: String = userProfileState.value.email,
        skillLevel: String = userProfileState.value.skillLevel,
        playStyle: String = userProfileState.value.playStyle,
        handedness: String = userProfileState.value.handedness,
        address: String = userProfileState.value.address,
    ): UserProfile {
        val updated = userProfileState.value.copy(
            name = name,
            phone = phone,
            email = email,
            skillLevel = skillLevel,
            playStyle = playStyle,
            handedness = handedness,
            address = address,
        )
        persistCurrentUser(updated)
        return updated
    }

    // --- Courts & Reviews API (Per-User Favorites + Real GPS Distances + Manager CRUD) ---
    fun getCourts(): List<Court> = courtsState

    fun getCourtById(id: String): Court? = courtsState.find { it.id == id }

    fun toggleFavorite(courtId: String): Boolean {
        val user = userProfileState.value
        val curFavs = user.favoriteCourtIds.toMutableList()
        val nowFav = if (curFavs.contains(courtId)) {
            curFavs.remove(courtId)
            false
        } else {
            curFavs.add(courtId)
            true
        }
        persistCurrentUser(user.copy(favoriteCourtIds = curFavs))

        val index = courtsState.indexOfFirst { it.id == courtId }
        if (index != -1) {
            val updatedCourt = courtsState[index].copy(isFavorite = nowFav)
            courtsState[index] = updatedCourt
            dbHelper?.saveCourt(updatedCourt)
        }
        return nowFav
    }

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
        latitude: Double = BadmiLocationHelper.DEFAULT_LAT,
        longitude: Double = BadmiLocationHelper.DEFAULT_LNG,
    ): Court {
        val id = courtId ?: "court_${nextSortOrder()}"
        val existing = getCourtById(id)
        val dist = BadmiLocationHelper.calculateDistanceKm(
            userLocationState.value.latitude,
            userLocationState.value.longitude,
            latitude,
            longitude,
        )
        val court = Court(
            id = id,
            name = name.trim(),
            tag = existing?.tag ?: "Sân mới cập nhật",
            address = address.trim(),
            district = district.trim(),
            distanceKm = dist,
            rating = existing?.rating ?: 5.0,
            reviewCount = existing?.reviewCount ?: 1,
            pricePerHour = pricePerHour,
            openingHours = openingHours,
            totalCourts = totalCourts.coerceIn(1, 20),
            surfaceType = surfaceType,
            amenities = existing?.amenities ?: listOf("Bãi đỗ ô tô", "Máy lạnh", "Wifi", "Căng vợt"),
            isFavorite = userProfileState.value.favoriteCourtIds.contains(id),
            imageRes = existing?.imageRes ?: "img_court_1",
            latitude = latitude,
            longitude = longitude,
            hasCoach = existing?.hasCoach ?: false,
            phoneNumber = phoneNumber,
        )
        val idx = courtsState.indexOfFirst { it.id == id }
        if (idx != -1) courtsState[idx] = court else courtsState.add(0, court)
        dbHelper?.saveCourt(court)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveCourtInCloud(court)
        }
        return court
    }

    fun updateCourtFilter(filter: CourtFilterCriteria) {
        courtFilterState.value = filter
    }

    fun searchCourts(filter: CourtFilterCriteria): List<Court> {
        val filtered = courtsState.filter { court ->
            val matchesQuery = filter.query.isBlank() ||
                court.name.contains(filter.query, ignoreCase = true) ||
                court.address.contains(filter.query, ignoreCase = true) ||
                court.district.contains(filter.query, ignoreCase = true)
            val matchesDistrict = filter.district == "Tất cả" || court.district.contains(filter.district, ignoreCase = true)
            val matchesPrice = court.pricePerHour <= filter.maxPrice
            val matchesDistance = court.distanceKm <= filter.maxDistanceKm
            val matchesFav = !filter.isFavoriteOnly || court.isFavorite
            val matchesSurface = filter.surfaceType == "Tất cả" ||
                court.surfaceType.contains(filter.surfaceType, ignoreCase = true) ||
                (filter.surfaceType == "Thảm BWF" && court.surfaceType.contains("BWF", ignoreCase = true)) ||
                (filter.surfaceType == "Thảm PVC" && court.surfaceType.contains("PVC", ignoreCase = true))
            val matchesAmenities = filter.requiredAmenities.isEmpty() ||
                filter.requiredAmenities.all { req ->
                    court.amenities.any { it.contains(req, ignoreCase = true) }
                }
            matchesQuery && matchesDistrict && matchesPrice && matchesDistance && matchesFav && matchesSurface && matchesAmenities
        }

        return when (filter.sortBy) {
            CourtSortOption.DISTANCE -> filtered.sortedBy { it.distanceKm }
            CourtSortOption.RATING -> filtered.sortedByDescending { it.rating }
            CourtSortOption.PRICE_LOW_TO_HIGH -> filtered.sortedBy { it.pricePerHour }
            CourtSortOption.PRICE_HIGH_TO_LOW -> filtered.sortedByDescending { it.pricePerHour }
            CourtSortOption.POPULARITY -> filtered.sortedByDescending { it.reviewCount }
        }
    }

    fun getSortedCourts(sortBy: CourtSortOption = CourtSortOption.DISTANCE): List<Court> {
        return when (sortBy) {
            CourtSortOption.DISTANCE -> courtsState.sortedBy { it.distanceKm }
            CourtSortOption.RATING -> courtsState.sortedByDescending { it.rating }
            CourtSortOption.PRICE_LOW_TO_HIGH -> courtsState.sortedBy { it.pricePerHour }
            CourtSortOption.PRICE_HIGH_TO_LOW -> courtsState.sortedByDescending { it.pricePerHour }
            CourtSortOption.POPULARITY -> courtsState.sortedByDescending { it.reviewCount }
        }
    }

    fun getNearbyCourts(maxDistanceKm: Double = 3.0): List<Court> =
        courtsState.filter { it.distanceKm <= maxDistanceKm }.sortedBy { it.distanceKm }

    fun getTopRatedCourts(minRating: Double = 4.8): List<Court> =
        courtsState.filter { it.rating >= minRating }.sortedByDescending { it.rating }

    fun getReviewsForCourt(courtId: String): List<CourtReview> =
        courtReviewsState.filter { it.courtId == courtId }

    fun addCourtReview(courtId: String, rating: Double, comment: String): CourtReview {
        val now = System.currentTimeMillis()
        val review = CourtReview(
            id = "rev_${nextSortOrder()}",
            courtId = courtId,
            authorId = userProfileState.value.id,
            authorName = userProfileState.value.name,
            rating = rating,
            comment = comment.trim(),
            createdAt = BadmiDateUtils.currentDateTimeText(),
            createdAtMillis = now,
        )
        courtReviewsState.add(0, review)
        dbHelper?.saveCourtReview(review)

        var updatedCourt: Court? = null
        val idx = courtsState.indexOfFirst { it.id == courtId }
        if (idx != -1) {
            val court = courtsState[idx]
            val newCount = court.reviewCount + 1
            val newAvg = (((court.rating * court.reviewCount) + rating) / newCount * 10).roundToInt() / 10.0
            updatedCourt = court.copy(rating = newAvg, reviewCount = newCount)
            courtsState[idx] = updatedCourt
            dbHelper?.saveCourt(updatedCourt)
        }
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveCourtReviewInCloud(review, updatedCourt)
        }
        return review
    }

    // --- TimeSlot & Booking Draft API ---
    fun getBookingAddOns(): List<BookingAddOnOption> = BadmiSeedData.bookingAddOns

    fun getTimeSlots(): List<TimeSlot> = timeSlotsState

    fun getTimeSlotsForCourt(court: Court, courtNumber: String, dateKey: String): List<TimeSlot> {
        val isToday = dateKey == BadmiDateUtils.todayKey()
        val currentHour = BadmiDateUtils.currentHour24()
        val isWeekend = BadmiDateUtils.isWeekendDateKey(dateKey)
        val weekendExtra = if (isWeekend) 15000 else 0

        return timeSlotsState.map { base ->
            val startHour = base.time.substringBefore(":").toIntOrNull() ?: 18
            val baseSlotPrice = when {
                startHour in 6..7 -> (court.pricePerHour - 25000).coerceAtLeast(60000)
                startHour in 8..9 -> (court.pricePerHour - 15000).coerceAtLeast(70000)
                startHour >= 21 -> (court.pricePerHour - 10000).coerceAtLeast(70000)
                else -> court.pricePerHour
            }
            val finalSlotPrice = baseSlotPrice + weekendExtra
            val tierLabel = when {
                isWeekend -> "Cuối tuần"
                startHour in 6..9 -> "Ưu đãi sáng"
                startHour in 17..20 -> "Giờ vàng"
                else -> "Tiêu chuẩn"
            }
            val booked = isSlotBooked(court.id, courtNumber, dateKey, base.time)
            val past = isToday && startHour <= currentHour

            base.copy(
                courtName = courtNumber,
                isBooked = booked,
                isPast = past,
                price = finalSlotPrice,
                priceTierLabel = tierLabel,
            )
        }
    }

    fun isSlotBooked(courtId: String, courtNumber: String, dateKey: String, timeSlot: String): Boolean {
        val key = "$courtId|$courtNumber|$dateKey|$timeSlot"
        return bookedSlotMapState.value.containsKey(key)
    }

    fun updateSlotSelection(slotIndex: Int, isSelected: Boolean) {
        if (slotIndex in timeSlotsState.indices) {
            val slot = timeSlotsState[slotIndex]
            if (!slot.isBooked && !slot.isPast) {
                timeSlotsState[slotIndex] = slot.copy(isSelected = isSelected)
            }
        }
    }

    fun resetSlotSelections() {
        for (i in timeSlotsState.indices) {
            val slot = timeSlotsState[i]
            if (slot.isSelected) {
                timeSlotsState[i] = slot.copy(isSelected = false)
            }
        }
    }

    fun prepareBookingDraft(
        court: Court,
        courtNumber: String,
        dateLabel: String,
        dateKey: String,
        selectedSlots: List<String>,
        rawAmount: Int,
    ) {
        val bestVoucher = getSelectedVoucher()?.takeIf { it.isValidFor(rawAmount, "BOOKING") }
            ?: getBestAvailableVoucher(rawAmount, "BOOKING")
        val discount = bestVoucher?.discountAmount ?: 0
        bookingDraftState.value = BookingDraft(
            courtId = court.id,
            courtName = court.name,
            courtNumber = courtNumber,
            address = court.address,
            dateLabel = dateLabel,
            dateKey = dateKey,
            selectedSlots = selectedSlots.sorted(),
            rawAmount = rawAmount,
            addOnIds = emptySet(),
            addOnAmount = 0,
            playerNote = "",
            discountAmount = discount,
            voucherCode = bestVoucher?.code,
            finalAmount = (rawAmount - discount).coerceAtLeast(0),
        )
    }

    fun toggleBookingDraftAddOn(addOnId: String) {
        val draft = bookingDraftState.value
        val nextIds = if (draft.addOnIds.contains(addOnId)) {
            draft.addOnIds - addOnId
        } else {
            draft.addOnIds + addOnId
        }
        val addOnTotal = BadmiSeedData.bookingAddOns
            .filter { nextIds.contains(it.id) }
            .sumOf { it.price }
        val gross = draft.rawAmount + addOnTotal
        val currentVoucher = draft.voucherCode?.let { code -> vouchersState.find { it.code == code } }
            ?.takeIf { it.isValidFor(gross, "BOOKING") }
        val discount = currentVoucher?.discountAmount ?: 0
        bookingDraftState.value = draft.copy(
            addOnIds = nextIds,
            addOnAmount = addOnTotal,
            voucherCode = currentVoucher?.code,
            discountAmount = discount,
            finalAmount = (gross - discount).coerceAtLeast(0),
        )
    }

    fun updateBookingDraftNote(note: String) {
        bookingDraftState.value = bookingDraftState.value.copy(playerNote = note)
    }

    fun applyVoucherToDraft(voucher: VoucherItem?) {
        val draft = bookingDraftState.value
        val gross = draft.grossAmount
        val validVoucher = voucher?.takeIf { it.isValidFor(gross, "BOOKING") }
        val discount = validVoucher?.discountAmount ?: 0
        bookingDraftState.value = draft.copy(
            discountAmount = discount,
            voucherCode = validVoucher?.code,
            finalAmount = (gross - discount).coerceAtLeast(0),
        )
    }

    /**
     * Cloud-atomic booking confirmation (prevents multi-device race double-booking via Firestore Transaction).
     */
    /**
     * Kiểm tra bản nháp trước khi tạo lịch: phải có khung giờ và không khung nào đã trôi qua
     * (trường hợp người dùng để màn hình mở lâu rồi mới thanh toán). Trả về thông báo lỗi hoặc null.
     */
    fun validateBookingDraft(
        draft: BookingDraft = bookingDraftState.value,
        nowMillis: Long = System.currentTimeMillis(),
    ): String? {
        if (draft.selectedSlots.isEmpty()) return "Bạn chưa chọn khung giờ nào."
        if (draft.finalAmount < 0) return "Số tiền thanh toán không hợp lệ."
        val pastSlot = draft.selectedSlots.firstOrNull { slot ->
            val start = BadmiDateUtils.bookingStartMillis(draft.dateKey, slot)
            start != null && start <= nowMillis
        }
        if (pastSlot != null) return "Khung giờ $pastSlot đã qua, vui lòng chọn lại khung giờ khác."
        return null
    }

    suspend fun confirmDraftBookingAtomic(paymentMethod: String): Result<BookingItem> {
        val draft = bookingDraftState.value
        validateBookingDraft(draft)?.let { return Result.failure(IllegalStateException(it)) }
        val formattedTime = formatSelectedSlotsLabel(draft.selectedSlots)
        val duration = draft.selectedSlots.size.coerceAtLeast(1)
        val extrasText = BadmiSeedData.bookingAddOns
            .filter { draft.addOnIds.contains(it.id) }
            .joinToString(", ") { it.name }

        val candidate = buildBookingItem(
            courtId = draft.courtId,
            courtName = draft.courtName,
            courtNumber = draft.courtNumber,
            address = draft.address,
            date = draft.dateLabel,
            timeSlot = formattedTime,
            durationHours = duration,
            totalPrice = draft.finalAmount,
            dateKey = draft.dateKey,
            paymentMethod = paymentMethod,
            voucherCode = draft.voucherCode,
            discountAmount = draft.discountAmount,
            extrasSummary = extrasText,
            playerNote = draft.playerNote.trim(),
        )

        if (BadmiFirebaseService.isAvailable && draft.selectedSlots.isNotEmpty()) {
            val cloudRes = BadmiFirebaseService.createBookingAtomic(candidate, draft.selectedSlots)
            if (cloudRes.isFailure) return cloudRes
        } else {
            val conflict = draft.selectedSlots.firstOrNull {
                isSlotBooked(draft.courtId, draft.courtNumber, draft.dateKey, it)
            }
            if (conflict != null) {
                return Result.failure(IllegalStateException("Rất tiếc! Khung giờ $conflict tại ${draft.courtNumber} đã có người đặt trước."))
            }
        }

        commitBookingLocally(candidate, draft.selectedSlots)
        draft.voucherCode?.let { consumeVoucherUse(it) }
        bookingDraftState.value = BookingDraft()
        return Result.success(candidate)
    }

    fun confirmDraftBooking(paymentMethod: String): BookingItem {
        val draft = bookingDraftState.value
        validateBookingDraft(draft)?.let { throw IllegalStateException(it) }
        val formattedTime = formatSelectedSlotsLabel(draft.selectedSlots)
        val duration = draft.selectedSlots.size.coerceAtLeast(1)
        val extrasText = BadmiSeedData.bookingAddOns
            .filter { draft.addOnIds.contains(it.id) }
            .joinToString(", ") { it.name }

        val booking = addBooking(
            courtId = draft.courtId,
            courtName = draft.courtName,
            courtNumber = draft.courtNumber,
            address = draft.address,
            date = draft.dateLabel,
            timeSlot = formattedTime,
            durationHours = duration,
            totalPrice = draft.finalAmount,
            dateKey = draft.dateKey,
            selectedSlotTimes = draft.selectedSlots,
            paymentMethod = paymentMethod,
            voucherCode = draft.voucherCode,
            discountAmount = draft.discountAmount,
            extrasSummary = extrasText,
            playerNote = draft.playerNote.trim(),
        )

        draft.voucherCode?.let { consumeVoucherUse(it) }
        bookingDraftState.value = BookingDraft()
        return booking
    }

    private fun buildBookingItem(
        courtId: String,
        courtName: String,
        courtNumber: String,
        address: String,
        date: String,
        timeSlot: String,
        durationHours: Int,
        totalPrice: Int,
        dateKey: String,
        paymentMethod: String,
        voucherCode: String?,
        discountAmount: Int,
        extrasSummary: String,
        playerNote: String,
    ): BookingItem {
        val court = getCourtById(courtId)
        val finalCourtName = courtName.ifBlank { court?.name ?: "BadmiSpot Club" }
        val finalAddress = address.ifBlank { court?.address ?: "Bình Thạnh, TP.HCM" }
        val sortOrd = nextSortOrder()
        val newId = "bk_$sortOrd"
        val codeNumber = (1000..9999).random()
        val isPayAtCounter = paymentMethod.contains("quầy", ignoreCase = true) ||
            paymentMethod.contains("tiền mặt", ignoreCase = true)
        val payStatus = when {
            isPayAtCounter -> "Chờ thu tại sân"
            paymentMethod.contains("VietQR", ignoreCase = true) ||
                paymentMethod.contains("Chuyển khoản", ignoreCase = true) -> "Chờ xác nhận CK"
            else -> "Đã thanh toán"
        }
        val currentUser = userProfileState.value
        return BookingItem(
            id = newId,
            userId = currentUser.id,
            bookingCode = "BMSP-$codeNumber",
            courtName = finalCourtName,
            courtNumber = courtNumber,
            address = finalAddress,
            date = date,
            timeSlot = timeSlot,
            durationHours = durationHours,
            totalPrice = totalPrice,
            status = "Sắp tới",
            qrCode = "BADMI-QR-$codeNumber",
            courtId = courtId,
            dateKey = dateKey,
            paymentMethod = paymentMethod,
            paymentStatus = payStatus,
            voucherCode = voucherCode,
            discountAmount = discountAmount,
            extrasSummary = extrasSummary,
            playerNote = playerNote,
            customerName = currentUser.name,
            customerPhone = currentUser.phone,
            createdAtMillis = sortOrd,
        )
    }

    private fun commitBookingLocally(booking: BookingItem, selectedSlotTimes: List<String>) {
        if (bookingsState.none { it.id == booking.id }) {
            bookingsState.add(0, booking)
        }
        dbHelper?.saveBooking(booking, booking.createdAtMillis)

        if (selectedSlotTimes.isNotEmpty()) {
            val newMap = bookedSlotMapState.value.toMutableMap()
            selectedSlotTimes.forEach { slotTime ->
                newMap["${booking.courtId}|${booking.courtNumber}|${booking.dateKey}|$slotTime"] = booking.id
                dbHelper?.insertBookedSlot(booking.courtId, booking.courtNumber, booking.dateKey, slotTime, booking.id)
            }
            bookedSlotMapState.value = newMap
        }

        val currentUser = userProfileState.value
        persistCurrentUser(
            currentUser.copy(
                hoursPlayed = currentUser.hoursPlayed + booking.durationHours,
                loyaltyPoints = currentUser.loyaltyPoints + booking.durationHours * 10,
            )
        )

        addNotification(
            title = "Đặt sân thành công (${booking.bookingCode})",
            message = "Lịch hẹn tại ${booking.courtName} (${booking.courtNumber}) ngày ${booking.date} đã được ghi nhận (${booking.paymentStatus}).",
            category = "Lịch đặt",
            targetUserId = currentUser.id,
        )
    }

    private fun formatSelectedSlotsLabel(slots: List<String>): String {
        if (slots.isEmpty()) return "18:00 - 20:00 (2 tiếng)"
        val sorted = slots.sorted()
        if (sorted.size == 1) return "${sorted.first()} (1 tiếng)"
        val firstStart = sorted.first().substringBefore(" - ")
        val lastEnd = sorted.last().substringAfter(" - ")
        val contiguous = sorted.zipWithNext().all { (a, b) ->
            a.substringAfter(" - ") == b.substringBefore(" - ")
        }
        return if (contiguous) {
            "$firstStart - $lastEnd (${sorted.size} tiếng)"
        } else {
            "${sorted.joinToString(", ")} (${sorted.size} tiếng)"
        }
    }

    // --- Bookings & Manager Check-in API ---
    fun getBookings(): List<BookingItem> = bookingsState
    fun getBookingById(id: String): BookingItem? = bookingsState.find { it.id == id }

    fun addBooking(
        courtId: String,
        courtName: String = "",
        courtNumber: String = "Sân 02",
        address: String = "",
        date: String,
        timeSlot: String,
        durationHours: Int,
        totalPrice: Int,
        dateKey: String = BadmiDateUtils.todayKey(),
        selectedSlotTimes: List<String> = emptyList(),
        paymentMethod: String = "Chuyển khoản VietQR 24/7",
        voucherCode: String? = null,
        discountAmount: Int = 0,
        extrasSummary: String = "",
        playerNote: String = "",
    ): BookingItem {
        if (selectedSlotTimes.isNotEmpty()) {
            val conflicting = selectedSlotTimes.firstOrNull { isSlotBooked(courtId, courtNumber, dateKey, it) }
            require(conflicting == null) { "Khung giờ $conflicting tại $courtNumber đã có người đặt trước." }
        }
        val booking = buildBookingItem(
            courtId = courtId,
            courtName = courtName,
            courtNumber = courtNumber,
            address = address,
            date = date,
            timeSlot = timeSlot,
            durationHours = durationHours,
            totalPrice = totalPrice,
            dateKey = dateKey,
            paymentMethod = paymentMethod,
            voucherCode = voucherCode,
            discountAmount = discountAmount,
            extrasSummary = extrasSummary,
            playerNote = playerNote,
        )
        commitBookingLocally(booking, selectedSlotTimes)
        if (BadmiFirebaseService.isAvailable) {
            repoScope.launch {
                BadmiFirebaseService.createBookingAtomic(booking, selectedSlotTimes)
            }
        }
        return booking
    }

    fun confirmBookingPayment(bookingId: String): Boolean {
        val index = bookingsState.indexOfFirst { it.id == bookingId }
        if (index != -1) {
            val item = bookingsState[index]
            val updated = item.copy(paymentStatus = "Đã thanh toán")
            bookingsState[index] = updated
            dbHelper?.updateBookingFields(bookingId, updated.status, updated.paymentStatus)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.updateBookingInCloud(updated, releaseSlots = false)
            }
            addNotification(
                title = "Đã xác nhận thanh toán (${item.bookingCode})",
                message = "Chủ sân đã xác nhận nhận chuyển khoản cho lịch đặt tại ${item.courtName}.",
                category = "Lịch đặt",
                targetUserId = item.userId,
            )
            return true
        }
        return false
    }

    fun completeBooking(bookingId: String): Boolean {
        val index = bookingsState.indexOfFirst { it.id == bookingId }
        if (index != -1) {
            val item = bookingsState[index]
            if (item.status == "Sắp tới") {
                val nowStr = BadmiDateUtils.currentDateTimeText()
                val updated = item.copy(
                    status = "Đã hoàn thành",
                    paymentStatus = "Đã thanh toán",
                    checkedInAt = nowStr,
                )
                bookingsState[index] = updated
                dbHelper?.updateBookingFields(
                    bookingId = bookingId,
                    status = updated.status,
                    paymentStatus = updated.paymentStatus,
                    checkedInAt = nowStr,
                )
                if (BadmiFirebaseService.isAvailable) {
                    BadmiFirebaseService.updateBookingInCloud(updated, releaseSlots = false)
                }
                addNotification(
                    title = "Check-in thành công (${item.bookingCode})!",
                    message = "Vé tại ${item.courtName} (${item.courtNumber}) đã check-in lúc $nowStr.",
                    category = "Lịch đặt",
                    targetUserId = item.userId,
                )
                return true
            }
        }
        return false
    }

    fun checkInBookingByCodeOrQr(rawCode: String): Result<BookingItem> {
        val query = rawCode.trim()
        if (query.isBlank()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập mã đặt sân (BMSP-xxxx) hoặc mã QR."))
        }
        val target = bookingsState.find {
            it.bookingCode.equals(query, ignoreCase = true) ||
                it.qrCode.equals(query, ignoreCase = true) ||
                it.id.equals(query, ignoreCase = true)
        } ?: return Result.failure(IllegalArgumentException("Không tìm thấy vé nào khớp với mã '$query'."))

        if (target.status == "Đã hủy") {
            return Result.failure(IllegalStateException("Vé ${target.bookingCode} đã bị hủy trước đó."))
        }
        if (target.status == "Đã hoàn thành") {
            return Result.failure(IllegalStateException("Vé ${target.bookingCode} đã được check-in trước đó (${target.checkedInAt.ifBlank { "Đã sử dụng" }})."))
        }
        completeBooking(target.id)
        return Result.success(getBookingById(target.id) ?: target)
    }

    /** Số tiếng tối thiểu trước giờ chơi để được hoàn 100% khi hủy. */
    const val CANCEL_FULL_REFUND_HOURS = 4

    /**
     * Áp dụng chính sách hủy cho một lịch đặt tại thời điểm [nowMillis].
     * - Lịch không còn "Sắp tới" hoặc đã tới giờ chơi -> NOT_ALLOWED.
     * - Còn >= 4 tiếng -> FULL_REFUND; còn < 4 tiếng -> NO_REFUND.
     * Lịch thiếu dateKey (dữ liệu mẫu cũ) được coi là còn xa giờ chơi.
     */
    fun getCancelPolicy(booking: BookingItem, nowMillis: Long = System.currentTimeMillis()): CancelPolicy {
        if (!booking.canBeCanceled) return CancelPolicy.NOT_ALLOWED
        val start = BadmiDateUtils.bookingStartMillis(booking.dateKey, booking.timeSlot)
            ?: return CancelPolicy.FULL_REFUND
        val remaining = start - nowMillis
        return when {
            remaining <= 0L -> CancelPolicy.NOT_ALLOWED
            remaining >= CANCEL_FULL_REFUND_HOURS * 60L * 60L * 1000L -> CancelPolicy.FULL_REFUND
            else -> CancelPolicy.NO_REFUND
        }
    }

    fun getCancelPolicy(bookingId: String, nowMillis: Long = System.currentTimeMillis()): CancelPolicy {
        val booking = getBookingById(bookingId) ?: return CancelPolicy.NOT_ALLOWED
        return getCancelPolicy(booking, nowMillis)
    }

    /**
     * Hủy lịch theo chính sách 4 tiếng. Quản lý hủy hộ khách ([byManager] = true) thì luôn hoàn 100%.
     * Trả về false nếu không tìm thấy lịch hoặc chính sách không cho hủy.
     */
    fun cancelBooking(
        bookingId: String,
        reason: String = "",
        byManager: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val index = bookingsState.indexOfFirst { it.id == bookingId }
        if (index != -1) {
            val item = bookingsState[index]
            val policy = if (byManager) {
                if (item.canBeCanceled) CancelPolicy.FULL_REFUND else CancelPolicy.NOT_ALLOWED
            } else {
                getCancelPolicy(item, nowMillis)
            }
            if (policy != CancelPolicy.NOT_ALLOWED) {
                val refundStatus = when {
                    item.paymentStatus == "Chờ thu tại sân" -> "Đã hủy giữ chỗ"
                    policy == CancelPolicy.FULL_REFUND -> "Đã hoàn tiền 100%"
                    else -> "Không hoàn tiền (hủy sát giờ)"
                }
                if (policy == CancelPolicy.FULL_REFUND) {
                    item.voucherCode?.let { restoreVoucherUse(it) }
                }
                val updated = item.copy(
                    status = "Đã hủy",
                    paymentStatus = refundStatus,
                    cancelReason = reason,
                )
                bookingsState[index] = updated
                dbHelper?.updateBookingFields(
                    bookingId = bookingId,
                    status = updated.status,
                    paymentStatus = refundStatus,
                    cancelReason = reason,
                )
                dbHelper?.deleteBookedSlotsForBooking(bookingId)
                bookedSlotMapState.value = bookedSlotMapState.value.filterValues { it != bookingId }

                if (BadmiFirebaseService.isAvailable) {
                    BadmiFirebaseService.updateBookingInCloud(updated, releaseSlots = true)
                }

                addNotification(
                    title = "Lịch đặt đã hủy (${item.bookingCode})",
                    message = "Lịch tại ${item.courtName} đã hủy và giải phóng khung giờ ($refundStatus).",
                    category = "Lịch đặt",
                    targetUserId = item.userId,
                )
                return true
            }
        }
        return false
    }

    fun getUpcomingBookings(): List<BookingItem> = getFilteredBookings(status = "Sắp tới")
    fun getCompletedBookings(): List<BookingItem> = getFilteredBookings(status = "Đã hoàn thành")
    fun getCanceledBookings(): List<BookingItem> = getFilteredBookings(status = "Đã hủy")

    // --- Matches & Real-time Group Chat API ---
    fun getMatches(): List<MatchItem> = matchesState
    fun getMatchById(id: String): MatchItem? = matchesState.find { it.id == id }

    fun canAccessMatchRoom(matchId: String): Boolean {
        val match = getMatchById(matchId) ?: return false
        val user = userProfileState.value
        return match.isJoinedBy(user.id) || match.isHostedBy(user.id, user.name) || user.isManager
    }

    fun getRemainingSecondsForMatch(match: MatchItem): Int {
        val targetMillis = if (match.startEpochMillis > 0L) {
            match.startEpochMillis
        } else {
            BadmiDateUtils.computeEpochMillisForMatch(match.date, match.time)
        }
        return ((targetMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
    }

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
        hostName: String = userProfileState.value.name,
        description: String = "",
    ): MatchItem {
        val sortOrd = nextSortOrder()
        val newId = "match_$sortOrd"
        val user = userProfileState.value
        val startEpoch = BadmiDateUtils.computeEpochMillisForMatch(date, time)
        val match = MatchItem(
            id = newId,
            title = title,
            courtName = courtName,
            address = address,
            date = date,
            time = time,
            format = format,
            skillLevel = skillLevel,
            currentPlayers = 1,
            maxPlayers = maxPlayers,
            feePerPlayer = feePerPlayer,
            hostId = user.id,
            hostName = hostName,
            description = description,
            status = "Đang tìm người",
            isUserJoined = true,
            participants = listOf("$hostName (Chủ kèo)"),
            participantIds = listOf(user.id),
            startEpochMillis = startEpoch,
            createdAtMillis = sortOrd,
        )
        matchesState.add(0, match)
        dbHelper?.saveMatch(match, sortOrd)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveMatchInCloud(match)
        }

        persistCurrentUser(user.copy(matchesPlayed = user.matchesPlayed + 1))

        addNotification(
            title = "Tạo trận đấu thành công",
            message = "Trận '$title' tại $courtName đã được đăng công khai cho mọi người tham gia.",
            category = "Trận đấu",
            targetUserId = user.id,
        )
        return match
    }

    suspend fun joinMatchAtomic(matchId: String): Result<Boolean> {
        val user = userProfileState.value
        if (BadmiFirebaseService.isAvailable) {
            val res = BadmiFirebaseService.joinMatchAtomic(matchId, user.id, user.name)
            return res.map { updated ->
                val idx = matchesState.indexOfFirst { it.id == matchId }
                if (idx != -1) matchesState[idx] = updated
                persistCurrentUser(user.copy(matchesPlayed = user.matchesPlayed + 1))
                true
            }
        }
        val ok = joinMatch(matchId)
        return if (ok) Result.success(true) else Result.failure(IllegalStateException("Trận đấu đã đủ người hoặc không khả dụng."))
    }

    fun joinMatch(matchId: String): Boolean {
        val index = matchesState.indexOfFirst { it.id == matchId }
        if (index != -1) {
            val match = matchesState[index]
            val user = userProfileState.value
            if (match.status == "Đã hủy") return false
            if (match.isJoinedBy(user.id)) return true
            if (match.currentPlayers < match.maxPlayers) {
                val updatedCount = match.currentPlayers + 1
                val newStatus = if (updatedCount >= match.maxPlayers) "Sắp diễn ra" else "Đang tìm người"
                val myLabel = user.name
                val updatedParticipants = if (match.participants.contains(myLabel)) {
                    match.participants
                } else {
                    match.participants + myLabel
                }
                val updatedIds = if (match.participantIds.contains(user.id)) {
                    match.participantIds
                } else {
                    match.participantIds + user.id
                }
                val updatedMatch = match.copy(
                    currentPlayers = updatedCount,
                    status = newStatus,
                    isUserJoined = true,
                    participants = updatedParticipants,
                    participantIds = updatedIds,
                )
                matchesState[index] = updatedMatch
                dbHelper?.saveMatch(updatedMatch)
                if (BadmiFirebaseService.isAvailable) {
                    BadmiFirebaseService.saveMatchInCloud(updatedMatch)
                }

                persistCurrentUser(user.copy(matchesPlayed = user.matchesPlayed + 1))
                addNotification(
                    title = "Tham gia trận đấu",
                    message = "Bạn đã tham gia trận '${match.title}' tại ${match.courtName}.",
                    category = "Trận đấu",
                    targetUserId = user.id,
                )
                return true
            }
        }
        return false
    }

    fun leaveMatch(matchId: String): Boolean {
        val index = matchesState.indexOfFirst { it.id == matchId }
        if (index != -1) {
            val match = matchesState[index]
            val user = userProfileState.value
            if (match.currentPlayers > 1 && match.isJoinedBy(user.id)) {
                val updatedMatch = match.copy(
                    currentPlayers = match.currentPlayers - 1,
                    status = "Đang tìm người",
                    isUserJoined = false,
                    participants = match.participants.filterNot { it == user.name || it == "${user.name} (Bạn)" },
                    participantIds = match.participantIds.filterNot { it == user.id },
                )
                matchesState[index] = updatedMatch
                dbHelper?.saveMatch(updatedMatch)
                if (BadmiFirebaseService.isAvailable) {
                    BadmiFirebaseService.saveMatchInCloud(updatedMatch)
                }
                return true
            }
        }
        return false
    }

    fun closeMatchRecruitment(matchId: String): Boolean {
        val index = matchesState.indexOfFirst { it.id == matchId }
        if (index != -1) {
            val updated = matchesState[index].copy(status = "Sắp diễn ra")
            matchesState[index] = updated
            dbHelper?.saveMatch(updated)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.saveMatchInCloud(updated)
            }
            return true
        }
        return false
    }

    fun cancelMatch(matchId: String): Boolean {
        val index = matchesState.indexOfFirst { it.id == matchId }
        if (index != -1) {
            val updated = matchesState[index].copy(status = "Đã hủy")
            matchesState[index] = updated
            dbHelper?.saveMatch(updated)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.saveMatchInCloud(updated)
            }
            return true
        }
        return false
    }

    fun rateMatch(matchId: String, rating: Double, comment: String, tags: List<String> = emptyList()): Boolean {
        val match = getMatchById(matchId) ?: return false
        val user = userProfileState.value
        if (!canAccessMatchRoom(match.id)) return false
        if (match.hasBeenRatedBy(user.id)) return false

        val ratingObj = MatchRating(matchId, userId = user.id, rating = rating, comment = comment, tags = tags)
        matchRatingsState.add(ratingObj)
        dbHelper?.saveMatchRating(ratingObj)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveMatchRatingInCloud(ratingObj)
        }

        val index = matchesState.indexOfFirst { it.id == matchId }
        if (index != -1) {
            val updated = matchesState[index].copy(
                status = "Đã hoàn tất",
                ratedByUserIds = matchesState[index].ratedByUserIds + user.id,
            )
            matchesState[index] = updated
            dbHelper?.saveMatch(updated)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.saveMatchInCloud(updated)
            }
        }
        addNotification(
            title = "Đánh giá trận đấu",
            message = "Cảm ơn bạn đã gửi đánh giá cho trận '${match.title}'!",
            category = "Trận đấu",
            targetUserId = user.id,
        )
        return true
    }

    fun getMessagesForMatch(matchId: String): List<MatchMessage> {
        val uid = userProfileState.value.id
        return matchMessagesState
            .filter { it.matchId == matchId }
            .map { it.copy(isMine = it.isSentBy(uid)) }
    }

    fun sendMatchMessage(matchId: String, text: String): MatchMessage? {
        val clean = text.trim()
        if (clean.isBlank()) return null
        val sortOrd = nextSortOrder()
        val user = userProfileState.value
        val msg = MatchMessage(
            id = "msg_$sortOrd",
            matchId = matchId,
            senderId = user.id,
            senderName = user.name,
            message = clean,
            timeText = BadmiDateUtils.currentTimeHm(),
            isMine = true,
            createdAtMillis = sortOrd,
        )
        matchMessagesState.add(msg)
        dbHelper?.saveMatchMessage(msg, sortOrd)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveMatchMessageInCloud(msg)
        }
        return msg
    }

    fun filterMatches(filter: MatchFilterCriteria): List<MatchItem> {
        return matchesState.filter { match ->
            val matchesQuery = filter.query.isBlank() ||
                match.title.contains(filter.query, ignoreCase = true) ||
                match.courtName.contains(filter.query, ignoreCase = true)
            val matchesFormat = filter.format == "Tất cả" || match.format.contains(filter.format, ignoreCase = true)
            val matchesSkill = filter.skillLevel == "Tất cả" || match.skillLevel.contains(filter.skillLevel, ignoreCase = true)
            matchesQuery && matchesFormat && matchesSkill
        }
    }

    fun getAvailableMatches(): List<MatchItem> = matchesState.filter { !it.isFull && it.status != "Đã hủy" }

    // --- Products, Cart & Orders API ---
    fun getProducts(): List<ProductItem> = productsState

    fun getProductsByCategory(category: String): List<ProductItem> {
        if (category == "Tất cả") return productsState
        return productsState.filter { it.category.equals(category, ignoreCase = true) }
    }

    fun getProductById(id: String): ProductItem? = productsState.find { it.id == id }
    fun getCartItems(): List<CartItem> = cartItemsState

    fun addToCart(product: ProductItem, quantity: Int = 1, selectedWeight: String = "4U/G5"): Boolean {
        if (quantity <= 0) return false
        val index = cartItemsState.indexOfFirst { it.product.id == product.id && it.selectedWeight == selectedWeight }
        if (index != -1) {
            val item = cartItemsState[index]
            cartItemsState[index] = item.copy(quantity = (item.quantity + quantity).coerceAtMost(20))
        } else {
            cartItemsState.add(CartItem(product = product, quantity = quantity.coerceAtMost(20), selectedWeight = selectedWeight))
        }
        dbHelper?.syncCart(cartItemsState)
        return true
    }

    fun removeFromCart(productId: String, selectedWeight: String = "4U/G5"): Boolean {
        val removed = cartItemsState.removeAll { it.product.id == productId && it.selectedWeight == selectedWeight }
        if (removed) dbHelper?.syncCart(cartItemsState)
        return removed
    }

    fun updateCartQuantity(productId: String, selectedWeight: String, newQuantity: Int): Boolean {
        if (newQuantity <= 0) {
            return removeFromCart(productId, selectedWeight)
        }
        val capped = newQuantity.coerceAtMost(20)
        val index = cartItemsState.indexOfFirst { it.product.id == productId && it.selectedWeight == selectedWeight }
        if (index != -1) {
            cartItemsState[index] = cartItemsState[index].copy(quantity = capped)
            dbHelper?.syncCart(cartItemsState)
            return true
        }
        return false
    }

    fun clearCart() {
        cartItemsState.clear()
        dbHelper?.syncCart(cartItemsState)
    }

    fun getCartTotal(): Int = cartItemsState.sumOf { it.itemTotalPrice }
    fun getCartItemCount(): Int = cartItemsState.sumOf { it.quantity }

    fun placeOrder(
        paymentMethod: String,
        receiverName: String = userProfileState.value.name,
        receiverPhone: String = userProfileState.value.phone,
        shippingAddress: String = userProfileState.value.address,
        discountAmount: Int = 0,
        voucherCode: String? = null,
    ): OrderItem {
        return confirmShopOrder(
            paymentMethod = paymentMethod,
            receiverName = receiverName,
            receiverPhone = receiverPhone,
            shippingAddress = shippingAddress,
            discountAmount = discountAmount,
            voucherCode = voucherCode,
        )
    }

    fun confirmShopOrder(
        paymentMethod: String,
        receiverName: String = userProfileState.value.name,
        receiverPhone: String = userProfileState.value.phone,
        shippingAddress: String = userProfileState.value.address,
        discountAmount: Int = 0,
        voucherCode: String? = null,
    ): OrderItem {
        val items = cartItemsState.toList()
        val subtotal = items.sumOf { it.itemTotalPrice }
        val shipping = if (items.isEmpty()) 0 else 30000
        val appliedVoucher = voucherCode?.let { code -> vouchersState.find { it.code == code } }
            ?: getSelectedVoucher()?.takeIf { it.isValidFor(subtotal, "SHOP") }
        val effectiveDiscount = if (discountAmount > 0) discountAmount else (appliedVoucher?.discountAmount ?: 0)
        val total = (subtotal + shipping - effectiveDiscount).coerceAtLeast(0)
        val summary = items.joinToString(", ") { "${it.product.name} (${it.selectedWeight}) x${it.quantity}" }
        val sortOrd = nextSortOrder()
        val codeNum = (1000..9999).random()
        val user = userProfileState.value
        val order = OrderItem(
            id = "ord_$sortOrd",
            userId = user.id,
            orderCode = "ORD-$codeNum",
            itemsSummary = summary.ifBlank { "Đơn hàng BadmiStore" },
            totalItems = items.sumOf { it.quantity },
            subtotal = subtotal,
            shippingFee = shipping,
            discountAmount = effectiveDiscount,
            totalPrice = total,
            paymentMethod = paymentMethod,
            shippingAddress = shippingAddress,
            receiverName = receiverName,
            receiverPhone = receiverPhone,
            status = "Đang chuẩn bị hàng",
            createdAt = BadmiDateUtils.currentDateTimeText(),
            voucherCode = voucherCode ?: appliedVoucher?.code,
            createdAtMillis = sortOrd,
        )
        ordersState.add(0, order)
        dbHelper?.saveOrder(order, sortOrd)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveOrderInCloud(order)
        }
        order.voucherCode?.let { consumeVoucherUse(it) }
        clearCart()
        addNotification(
            title = "Đặt hàng thành công (${order.orderCode})",
            message = "Đơn hàng BadmiStore (${formatCurrencyPlain(order.totalPrice)}) đang được đóng gói.",
            category = "Khuyến mãi",
            targetUserId = user.id,
        )
        return order
    }

    fun cancelOrder(orderId: String, reason: String = "Đổi ý / đặt nhầm sản phẩm"): Boolean {
        val index = ordersState.indexOfFirst { it.id == orderId }
        if (index != -1) {
            val order = ordersState[index]
            if (order.canBeCanceled) {
                val updated = order.copy(status = "Đã hủy", cancelReason = reason)
                ordersState[index] = updated
                dbHelper?.updateOrderStatus(orderId, "Đã hủy", reason)
                if (BadmiFirebaseService.isAvailable) {
                    BadmiFirebaseService.saveOrderInCloud(updated)
                }
                addNotification(
                    title = "Đã hủy đơn hàng ${order.orderCode}",
                    message = "Đơn hàng của bạn đã được hủy theo yêu cầu.",
                    category = "Hệ thống",
                    targetUserId = order.userId,
                )
                return true
            }
        }
        return false
    }

    fun advanceOrderStatus(orderId: String): Boolean {
        val index = ordersState.indexOfFirst { it.id == orderId }
        if (index != -1) {
            val cur = ordersState[index]
            val nextStatus = when (cur.status) {
                "Đang chuẩn bị hàng" -> "Đang giao hàng"
                "Đang giao hàng" -> "Đã giao hàng"
                else -> return false
            }
            val updated = cur.copy(status = nextStatus)
            ordersState[index] = updated
            dbHelper?.updateOrderStatus(orderId, nextStatus)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.saveOrderInCloud(updated)
            }
            addNotification(
                title = "Cập nhật đơn hàng ${cur.orderCode}",
                message = "Trạng thái mới: $nextStatus.",
                category = "Hệ thống",
                targetUserId = cur.userId,
            )
            return true
        }
        return false
    }

    private fun formatCurrencyPlain(amount: Int): String = "%,d đ".format(Locale.US, amount).replace(',', '.')

    fun getMyOrders(): List<OrderItem> {
        val uid = userProfileState.value.id
        return if (userProfileState.value.isManager) ordersState
        else ordersState.filter { it.userId == uid || it.userId.isBlank() }
    }

    fun getOrders(): List<OrderItem> = ordersState
    fun getOrderById(id: String): OrderItem? = ordersState.find { it.id == id }

    fun getActiveBookingsCount(): Int = getFilteredBookings(status = "Sắp tới").size
    fun getTotalAmountSpent(): Int = getFilteredBookings().filter { it.status != "Đã hủy" }.sumOf { it.totalPrice }

    fun getUserStatisticsSummary(): UserStatsSummary {
        val user = userProfileState.value
        return UserStatsSummary(
            totalMatchesPlayed = user.matchesPlayed,
            totalBookings = getFilteredBookings().size,
            totalSpent = getTotalAmountSpent(),
            favoriteCourtsCount = courtsState.count { it.isFavorite },
            punctualityRate = user.punctualityRate,
        )
    }

    fun getManagerDashboardSummary(): ManagerDashboardSummary {
        val bookingRev = bookingsState.filter { it.status != "Đã hủy" }.sumOf { it.totalPrice }
        val shopRev = ordersState.filter { it.status != "Đã hủy" }.sumOf { it.totalPrice }
        return ManagerDashboardSummary(
            bookingRevenue = bookingRev,
            shopRevenue = shopRev,
            totalRevenue = bookingRev + shopRev,
            upcomingBookingsCount = bookingsState.count { it.status == "Sắp tới" },
            completedBookingsCount = bookingsState.count { it.status == "Đã hoàn thành" },
            canceledBookingsCount = bookingsState.count { it.status == "Đã hủy" },
            pendingPaymentConfirmCount = bookingsState.count { it.status == "Sắp tới" && it.paymentStatus == "Chờ xác nhận CK" },
            pendingOrdersCount = ordersState.count { it.status == "Đang chuẩn bị hàng" || it.status == "Đang giao hàng" },
            totalUsersCount = maxOf(usersState.size, cloudUsersCountState.value),
        )
    }

    fun getFilteredBookings(status: String = "Tất cả", query: String = "", includeAllUsers: Boolean = false): List<BookingItem> {
        val currentUser = userProfileState.value
        val showAll = includeAllUsers || currentUser.isManager
        return bookingsState.filter { booking ->
            val matchesOwner = showAll || booking.userId == currentUser.id || booking.userId.isBlank()
            val matchesStatus = status == "Tất cả" || booking.status.equals(status, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                booking.courtName.contains(query, ignoreCase = true) ||
                booking.bookingCode.contains(query, ignoreCase = true) ||
                booking.courtNumber.contains(query, ignoreCase = true) ||
                booking.customerName.contains(query, ignoreCase = true)
            matchesOwner && matchesStatus && matchesQuery
        }
    }

    // --- Vouchers & Promo Code API ---
    fun getVouchers(): List<VoucherItem> = vouchersState

    fun selectVoucher(code: String): VoucherItem? {
        var selected: VoucherItem? = null
        for (i in vouchersState.indices) {
            val voucher = vouchersState[i]
            val isThis = voucher.code.equals(code, ignoreCase = true)
            val canSelect = isThis && !voucher.isSelected && voucher.remainingUses > 0
            val updated = voucher.copy(isSelected = canSelect)
            vouchersState[i] = updated
            if (updated.isSelected) {
                selected = updated
            }
        }
        dbHelper?.syncVouchers(vouchersState)
        return selected
    }

    fun claimPromoCode(rawCode: String): Result<VoucherItem> {
        val clean = rawCode.trim().uppercase(Locale.US)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập mã khuyến mãi."))
        }
        val existing = vouchersState.find { it.code.equals(clean, ignoreCase = true) }
        if (existing != null) {
            if (existing.remainingUses <= 0) {
                return Result.failure(IllegalStateException("Mã $clean đã hết lượt sử dụng."))
            }
            if (!existing.isSelected) selectVoucher(existing.code)
            return Result.success(vouchersState.find { it.code == existing.code } ?: existing)
        }
        val promo = BadmiSeedData.claimablePromoVouchers.find { it.code.equals(clean, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("Mã '$clean' không tồn tại hoặc đã hết hạn (Thử: TANTHU30K, CLB40K)."))

        vouchersState.add(0, promo.copy(isSelected = false))
        selectVoucher(promo.code)
        dbHelper?.syncVouchers(vouchersState)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveVoucherInCloud(promo)
        }
        return Result.success(vouchersState.first { it.code == promo.code })
    }

    /** Trả lại 1 lượt dùng voucher khi lịch đặt được hủy và hoàn tiền 100%. */
    private fun restoreVoucherUse(code: String) {
        val idx = vouchersState.indexOfFirst { it.code.equals(code, ignoreCase = true) }
        if (idx != -1) {
            val updated = vouchersState[idx].copy(remainingUses = vouchersState[idx].remainingUses + 1)
            vouchersState[idx] = updated
            dbHelper?.syncVouchers(vouchersState)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.saveVoucherInCloud(updated)
            }
        }
    }

    private fun consumeVoucherUse(code: String) {
        val idx = vouchersState.indexOfFirst { it.code.equals(code, ignoreCase = true) }
        if (idx != -1) {
            val cur = vouchersState[idx]
            val nextUses = (cur.remainingUses - 1).coerceAtLeast(0)
            val updated = cur.copy(
                remainingUses = nextUses,
                isSelected = cur.isSelected && nextUses > 0,
            )
            vouchersState[idx] = updated
            dbHelper?.syncVouchers(vouchersState)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.saveVoucherInCloud(updated)
            }
        }
    }

    fun getSelectedVoucher(): VoucherItem? = vouchersState.find { it.isSelected && it.remainingUses > 0 }

    fun getBestAvailableVoucher(amount: Int, targetScope: String = "ALL"): VoucherItem? {
        return vouchersState
            .filter { it.isValidFor(amount, targetScope) }
            .maxByOrNull { it.discountAmount }
    }

    fun calculateDiscount(code: String, amount: Int, targetScope: String = "ALL"): Int {
        val voucher = vouchersState.find { it.code.equals(code, ignoreCase = true) } ?: return 0
        return if (voucher.isValidFor(amount, targetScope)) voucher.discountAmount else 0
    }

    // --- Notifications API (User-Scoped) ---
    fun getNotifications(): List<NotificationItem> {
        val uid = userProfileState.value.id
        return notificationsState.filter { it.userId.isBlank() || it.userId == uid }
    }

    fun markNotificationAsRead(id: String): Boolean {
        val index = notificationsState.indexOfFirst { it.id == id }
        if (index != -1) {
            val updated = notificationsState[index].copy(isRead = true)
            notificationsState[index] = updated
            dbHelper?.saveNotification(updated)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.saveNotificationInCloud(updated)
            }
            return true
        }
        return false
    }

    fun markAllNotificationsAsRead() {
        val uid = userProfileState.value.id
        for (i in notificationsState.indices) {
            val n = notificationsState[i]
            if (!n.isRead && (n.userId.isBlank() || n.userId == uid)) {
                val updated = n.copy(isRead = true)
                notificationsState[i] = updated
                if (BadmiFirebaseService.isAvailable) {
                    BadmiFirebaseService.saveNotificationInCloud(updated)
                }
            }
        }
        dbHelper?.markAllNotificationsRead()
    }

    fun addNotification(
        title: String,
        message: String,
        category: String,
        targetUserId: String = userProfileState.value.id,
    ): NotificationItem {
        val sortOrd = nextSortOrder()
        val notif = NotificationItem(
            id = "notif_$sortOrd",
            userId = targetUserId,
            title = title,
            message = message,
            timeAgo = "Vừa xong",
            category = category,
            isRead = false,
            createdAtMillis = sortOrd,
        )
        notificationsState.add(0, notif)
        dbHelper?.saveNotification(notif, sortOrd)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveNotificationInCloud(notif)
        }
        return notif
    }

    fun getUnreadNotificationCount(): Int = getNotifications().count { !it.isRead }
}
