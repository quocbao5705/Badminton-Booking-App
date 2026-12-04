package com.example.badmintonbookingapp.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.badmintonbookingapp.model.MatchRating
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.PaymentPurpose
import com.example.badmintonbookingapp.model.SlotLockInfo
import com.example.badmintonbookingapp.model.SlotLockType
import com.example.badmintonbookingapp.model.TimeSlot
import com.example.badmintonbookingapp.model.UserProfile
import com.example.badmintonbookingapp.model.UserStatsSummary
import com.example.badmintonbookingapp.model.VoucherItem
import com.example.badmintonbookingapp.util.BadmiEmailService
import com.example.badmintonbookingapp.util.BadmiLocationHelper
import com.example.badmintonbookingapp.util.BadmiShareAndNotifyHelper
import com.example.badmintonbookingapp.util.BookingReminderScheduler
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
            buildDayOption(c, offset, keyFmt, dayNumFmt, fullDateFmt)
        }
    }

    fun addDaysToDateKey(dateKey: String, daysToAdd: Int): Pair<String, String> {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fullDateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val baseDate = runCatching { keyFmt.parse(dateKey) }.getOrNull() ?: Calendar.getInstance().time
        val c = Calendar.getInstance().apply {
            time = baseDate
            add(Calendar.DAY_OF_YEAR, daysToAdd)
        }
        val dowLong = when (c.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Thứ Hai"
            Calendar.TUESDAY -> "Thứ Ba"
            Calendar.WEDNESDAY -> "Thứ Tư"
            Calendar.THURSDAY -> "Thứ Năm"
            Calendar.FRIDAY -> "Thứ Sáu"
            Calendar.SATURDAY -> "Thứ Bảy"
            else -> "Chủ Nhật"
        }
        return keyFmt.format(c.time) to "$dowLong, ${fullDateFmt.format(c.time)}"
    }

    private fun buildDayOption(
        c: Calendar,
        offset: Int,
        keyFmt: SimpleDateFormat,
        dayNumFmt: SimpleDateFormat,
        fullDateFmt: SimpleDateFormat,
    ): BookingDayOption {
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
        return BookingDayOption(
            dayOfWeek = dow,
            dayNumber = dayNumFmt.format(c.time),
            fullLabel = label,
            dateKey = keyFmt.format(c.time),
            isWeekend = weekend,
        )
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

    fun parseOpeningHoursRange(openingHours: String): IntRange {
        val parts = openingHours.split("-")
        val openHour = parts.getOrNull(0)?.trim()?.substringBefore(":")?.toIntOrNull()?.coerceIn(0, 22) ?: 6
        val rawClose = parts.getOrNull(1)?.trim()?.substringBefore(":")?.toIntOrNull() ?: 23
        val closeHour = if (rawClose <= openHour) 24 else rawClose.coerceIn(openHour + 1, 24)
        return openHour until closeHour
    }

    fun computeEpochMillisForMatch(dateLabel: String, timeRange: String): Long {
        val startHour = timeRange.substringBefore(":").trim().toIntOrNull() ?: 18
        val startMinute = timeRange.substringAfter(":").substringBefore(" ").substringBefore("-").trim().toIntOrNull() ?: 0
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

    fun bookingEndMillis(dateKey: String, timeSlot: String): Long? {
        if (dateKey.isBlank()) return null
        val range = parseHourRange(timeSlot) ?: return null
        val day = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(dateKey)
        }.getOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = day
            set(Calendar.HOUR_OF_DAY, range.second.coerceAtMost(24))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun parseHourRange(timeText: String): Pair<Int, Int>? {
        val nums = Regex("(\\d{1,2}):\\d{2}").findAll(timeText)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .toList()
        if (nums.isEmpty()) return null
        val start = nums.first()
        val end = if (nums.size >= 2 && nums[1] > start) nums[1] else start + 1
        return start to end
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
        BadmiSeedData.partnerOwnerAccounts.forEach { (profile, pwd) ->
            add(StoredUserAccount(profile, pwd))
        }
    }
    val userProfileState = mutableStateOf(BadmiSeedData.initialUser)
    /** Phiên đăng nhập Cổng Chủ Sân riêng (kích hoạt bằng nút gạt + mật khẩu cấp riêng cho từng chủ sân). */
    val activePartnerManagerState = mutableStateOf<UserProfile?>(null)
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
    val slotLocksState = mutableStateOf(initialSeedSlotLockMap())
    val bookingDraftState = mutableStateOf(BookingDraft())
    val courtFilterState = mutableStateOf(CourtFilterCriteria())

    val matchesState = mutableStateListOf<MatchItem>().apply { addAll(normalizedSeedMatches(BadmiSeedData.initialMatches)) }
    val matchMessagesState = mutableStateListOf<MatchMessage>().apply { addAll(BadmiSeedData.initialMatchMessages) }
    val bookingsState = mutableStateListOf<BookingItem>().apply {
        addAll(normalizedSeedBookings(BadmiSeedData.initialBookings))
    }
    val vouchersState = mutableStateListOf<VoucherItem>().apply { addAll(BadmiSeedData.initialVouchers) }
    val notificationsState = mutableStateListOf<NotificationItem>().apply { addAll(BadmiSeedData.initialNotifications) }
    val matchRatingsState = mutableStateListOf<MatchRating>()
    val lastBookingEmailStatusState = mutableStateOf<String?>(null)
    private var appContext: Context? = null

    private fun normalizedSeedBookings(list: List<BookingItem>): List<BookingItem> {
        val today = BadmiDateUtils.todayKey()
        val tomorrowOpt = BadmiDateUtils.getUpcomingDays(2).last()
        val nowHour = BadmiDateUtils.currentHour24()
        return list.map { b ->
            if (b.id == "bk_1" && b.status == "Sắp tới" && (b.date.contains("Hôm nay", true) || b.dateKey.isBlank() || b.dateKey == today)) {
                val endHour = BadmiDateUtils.parseHourRange(b.timeSlot)?.second ?: 20
                if (nowHour >= endHour - 2) {
                    b.copy(date = tomorrowOpt.fullLabel, dateKey = tomorrowOpt.dateKey)
                } else {
                    b.copy(dateKey = b.dateKey.ifBlank { today })
                }
            } else b
        }
    }

    private fun normalizedSeedMatches(list: List<MatchItem>): List<MatchItem> {
        val today = BadmiDateUtils.todayKey()
        val tomorrowOpt = BadmiDateUtils.getUpcomingDays(2).last()
        val nowHour = BadmiDateUtils.currentHour24()
        return list.map { m ->
            if (m.date.contains("Hôm nay", true) && (m.dateKey.isBlank() || m.dateKey == today)) {
                val startHour = BadmiDateUtils.parseHourRange(m.time)?.first ?: 18
                if (nowHour >= startHour) {
                    m.copy(
                        date = tomorrowOpt.fullLabel,
                        dateKey = tomorrowOpt.dateKey,
                        startEpochMillis = BadmiDateUtils.bookingStartMillis(tomorrowOpt.dateKey, m.time)
                            ?: BadmiDateUtils.computeEpochMillisForMatch(tomorrowOpt.fullLabel, m.time),
                    )
                } else {
                    m.copy(
                        dateKey = today,
                        startEpochMillis = BadmiDateUtils.bookingStartMillis(today, m.time) ?: m.startEpochMillis,
                    )
                }
            } else {
                val computed = if (m.dateKey.isNotBlank()) {
                    BadmiDateUtils.bookingStartMillis(m.dateKey, m.time)
                } else null
                if (computed != null) m.copy(startEpochMillis = computed) else m
            }
        }
    }

    private fun initialSeedSlotLockMap(): Map<String, SlotLockInfo> {
        val today = BadmiDateUtils.todayKey()
        val tomorrowKey = BadmiDateUtils.getUpcomingDays(2).last().dateKey
        val bk1DateKey = if (BadmiDateUtils.currentHour24() >= 18) tomorrowKey else today
        return BadmiSeedData.initialBookedSlots.associate { (cId, cNum, time) ->
            val isBk1 = cId == "court_1" && cNum == "Sân 02"
            val key = "$cId|$cNum|${if (isBk1) bk1DateKey else today}|$time"
            key to SlotLockInfo(
                slotKey = key,
                bookingId = if (isBk1) "bk_1" else "walkin_seed",
                lockType = if (isBk1) SlotLockType.BOOKING else SlotLockType.WALK_IN,
                note = if (isBk1) "Minh (BMSP-8823)" else "Khách vãng lai đặt tại quầy",
            )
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
        appContext = appCtx
        val helper = BadmiDatabaseHelper(appCtx)
        dbHelper = helper
        loadAllFromLocalCache(helper)

        val cloudReady = BadmiFirebaseService.init(appCtx)
        isFirebaseConnectedState.value = cloudReady

        if (cloudReady) {
            attachCloudRealtimeListeners()
            val fbUser = BadmiFirebaseService.getCurrentFirebaseUser()
            if (fbUser != null) {
                repoScope.launch {
                    val profile = BadmiFirebaseService.fetchOrCreateUserProfile(fbUser)
                    applySignedInUser(profile, isOnboardingDone = true)
                }
            }
        }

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
                if (cloudCourts.isNotEmpty()) {
                    val favs = userProfileState.value.favoriteCourtIds
                    val withGps = applyLocationAndFavorites(cloudCourts, favs, userLocationState.value)
                    courtsState.clear()
                    courtsState.addAll(withGps)
                }
            },
            onReviewsUpdated = { cloudReviews ->
                courtReviewsState.clear()
                courtReviewsState.addAll(cloudReviews)
            },
            onSlotLocksUpdated = { cloudLockMap ->
                slotLocksState.value = cloudLockMap
            },
            onBookingsUpdated = { cloudBookings ->
                bookingsState.clear()
                bookingsState.addAll(cloudBookings)
            },
            onMatchesUpdated = { cloudMatches ->
                val uid = userProfileState.value.id
                val existingById = matchesState.associateBy { it.id }
                matchesState.clear()
                matchesState.addAll(
                    cloudMatches.map { cm ->
                        val local = existingById[cm.id]
                        if (local != null) {
                            cm.copy(
                                isUserJoined = cm.isJoinedBy(uid),
                                isUrgent = cm.isUrgent || local.isUrgent,
                                requiresApproval = cm.requiresApproval || local.requiresApproval,
                                pendingRequestIds = cm.pendingRequestIds.ifEmpty { local.pendingRequestIds },
                                pendingMembers = cm.pendingMembers.ifEmpty { local.pendingMembers },
                                waitlistIds = cm.waitlistIds.ifEmpty { local.waitlistIds },
                                pinnedMessage = cm.pinnedMessage.ifBlank { local.pinnedMessage },
                                setScores = cm.setScores.ifEmpty { local.setScores },
                                activePoll = cm.activePoll ?: local.activePoll,
                            )
                        } else {
                            cm.copy(isUserJoined = cm.isJoinedBy(uid))
                        }
                    }
                )
            },
            onMatchMessagesUpdated = { cloudMsgs ->
                val uid = userProfileState.value.id
                val existingReactions = matchMessagesState.associate { it.id to it.reactions }
                matchMessagesState.clear()
                matchMessagesState.addAll(
                    cloudMsgs.map { m ->
                        val mergedReactions = if (m.reactions.isEmpty()) existingReactions[m.id] ?: emptyMap() else m.reactions
                        m.copy(isMine = m.isSentBy(uid), reactions = mergedReactions)
                    }
                )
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
            onUsersUpdated = { cloudUsers ->
                cloudUsers.forEach { cu ->
                    val existingIdx = usersState.indexOfFirst { it.profile.id == cu.id }
                    val pwd = usersState.getOrNull(existingIdx)?.password ?: "123456"
                    if (existingIdx != -1) {
                        usersState[existingIdx] = StoredUserAccount(cu, pwd)
                    } else {
                        usersState.add(StoredUserAccount(cu, pwd))
                    }
                    if (cu.id == userProfileState.value.id) {
                        userProfileState.value = cu
                    }
                }
                cloudUsersCountState.value = maxOf(cloudUsers.size, usersState.size)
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

        slotLocksState.value = helper.loadSlotLockMap()

        bookingsState.clear()
        bookingsState.addAll(normalizedSeedBookings(helper.loadBookings()))

        matchesState.clear()
        matchesState.addAll(
            normalizedSeedMatches(helper.loadMatches()).map { it.copy(isUserJoined = it.isJoinedBy(activeAccount.profile.id)) }
        )

        matchMessagesState.clear()
        matchMessagesState.addAll(helper.loadMatchMessages().map { it.copy(isMine = it.isSentBy(activeAccount.profile.id)) })

        matchRatingsState.clear()
        matchRatingsState.addAll(helper.loadMatchRatings())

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
        bookingDraftState.value = BookingDraft()
        courtFilterState.value = CourtFilterCriteria()

        dbHelper?.let { helper ->
            helper.resetToSeed()
            loadAllFromLocalCache(helper)
            return
        }

        activePartnerManagerState.value = null
        usersState.clear()
        usersState.add(StoredUserAccount(BadmiSeedData.initialUser, "123456"))
        BadmiSeedData.partnerOwnerAccounts.forEach { (profile, pwd) ->
            usersState.add(StoredUserAccount(profile, pwd))
        }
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
        slotLocksState.value = initialSeedSlotLockMap()
        matchesState.clear()
        matchesState.addAll(normalizedSeedMatches(BadmiSeedData.initialMatches))
        matchMessagesState.clear()
        matchMessagesState.addAll(BadmiSeedData.initialMatchMessages)
        bookingsState.clear()
        bookingsState.addAll(normalizedSeedBookings(BadmiSeedData.initialBookings))
        vouchersState.clear()
        vouchersState.addAll(BadmiSeedData.initialVouchers)
        notificationsState.clear()
        notificationsState.addAll(BadmiSeedData.initialNotifications)
        matchRatingsState.clear()
    }

    private fun applySignedInUser(profile: UserProfile, isOnboardingDone: Boolean) {
        persistCurrentUser(profile)
        // Giữ nguyên BookingDraft nếu khách vừa chọn sân/giờ trước khi được yêu cầu đăng nhập
        val nextSettings = appSettingsState.value.copy(
            isLoggedIn = true,
            hasCompletedOnboarding = isOnboardingDone,
            currentUserId = profile.id,
        )
        appSettingsState.value = nextSettings
        dbHelper?.saveSettings(nextSettings)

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
        if (cleanPhone.isNotBlank() && !cleanPhone.matches(Regex("^0\\d{9}$"))) {
            return Result.failure(IllegalArgumentException("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0."))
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

    private var pendingResetTargetAccountId: String = ""
    val currentPasswordResetOtpState = mutableStateOf("")

    suspend fun sendPasswordReset(emailOrPhone: String, newLocalPassword: String = ""): Result<Unit> {
        val clean = emailOrPhone.trim()
        if (clean.contains("@") && BadmiFirebaseService.isAvailable) {
            return BadmiFirebaseService.sendPasswordResetEmail(clean)
        }
        return resetPassword(clean, newLocalPassword)
    }

    /**
     * Cấp mã OTP 6 số trực tiếp trong app để người dùng đặt lại mật khẩu ngay
     * (khắc phục trường hợp email Firebase chỉ gửi link web mà không có mã OTP).
     */
    fun requestPasswordResetOtp(emailOrPhone: String): Result<String> {
        val clean = emailOrPhone.trim()
        val digits = clean.replace(" ", "")
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập Gmail hoặc Số điện thoại đã đăng ký."))
        }
        val target = usersState.firstOrNull { acc ->
            acc.profile.email.equals(clean, ignoreCase = true) ||
                (digits.length >= 9 && acc.profile.phone.replace(" ", "") == digits)
        } ?: return Result.failure(IllegalArgumentException("Không tìm thấy tài khoản khớp với '$clean'."))

        val otp = (100000..999999).random().toString()
        pendingResetTargetAccountId = target.profile.id
        currentPasswordResetOtpState.value = otp
        return Result.success(otp)
    }

    fun confirmPasswordResetWithOtp(otpInput: String, newPassword: String): Result<Unit> {
        val expected = currentPasswordResetOtpState.value
        if (expected.isBlank() || pendingResetTargetAccountId.isBlank()) {
            return Result.failure(IllegalStateException("Vui lòng bấm 'Lấy mã OTP' trước."))
        }
        if (otpInput.trim() != expected) {
            return Result.failure(IllegalArgumentException("Mã OTP 6 số chưa chính xác."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Mật khẩu mới phải từ 6 ký tự trở lên."))
        }
        val idx = usersState.indexOfFirst { it.profile.id == pendingResetTargetAccountId }
        if (idx == -1) {
            return Result.failure(IllegalStateException("Tài khoản không tồn tại."))
        }
        val updated = usersState[idx].copy(password = newPassword)
        usersState[idx] = updated
        dbHelper?.saveUser(updated.profile, newPassword)
        currentPasswordResetOtpState.value = ""
        pendingResetTargetAccountId = ""
        return Result.success(Unit)
    }

    fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        val user = userProfileState.value
        val idx = usersState.indexOfFirst { it.profile.id == user.id }
        if (idx == -1) return Result.failure(IllegalStateException("Chưa đăng nhập tài khoản."))
        if (usersState[idx].password != currentPassword) {
            return Result.failure(IllegalArgumentException("Mật khẩu hiện tại không đúng."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự."))
        }
        val updated = usersState[idx].copy(password = newPassword)
        usersState[idx] = updated
        dbHelper?.saveUser(updated.profile, newPassword)
        return Result.success(Unit)
    }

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
        activePartnerManagerState.value = null
        bookingDraftState.value = BookingDraft()
        val guestProfile = UserProfile(
            id = "guest",
            name = "Khách BadmiSpot",
            nickname = "",
            phone = "",
            email = "",
            loyaltyPoints = 0,
            favoriteCourtIds = emptyList(),
        )
        userProfileState.value = guestProfile
        val nextSettings = appSettingsState.value.copy(isLoggedIn = false, currentUserId = "")
        appSettingsState.value = nextSettings
        dbHelper?.saveSettings(nextSettings)

        val clearedCourts = applyLocationAndFavorites(courtsState.toList(), emptyList(), userLocationState.value)
        courtsState.clear()
        courtsState.addAll(clearedCourts)
        val clearedMatches = matchesState.map { it.copy(isUserJoined = false) }
        matchesState.clear()
        matchesState.addAll(clearedMatches)
        val clearedMsgs = matchMessagesState.map { it.copy(isMine = false) }
        matchMessagesState.clear()
        matchMessagesState.addAll(clearedMsgs)
        for (i in vouchersState.indices) {
            if (vouchersState[i].isSelected) {
                vouchersState[i] = vouchersState[i].copy(isSelected = false)
            }
        }
        dbHelper?.syncVouchers(vouchersState)
    }

    /**
     * Xác thực cổng Chủ sân Đối tác bằng Tài khoản & Mật khẩu cấp riêng cho từng chủ sân.
     * Người dùng thường (PLAYER) không thể vào trang quản trị sân nếu không có tài khoản Chủ sân hợp lệ.
     */
    fun authenticatePartnerPortal(emailOrPhone: String, password: String): Result<UserProfile> {
        val raw = emailOrPhone.trim()
        val digits = raw.filter { it.isDigit() }
        val pwd = password.trim()
        if (raw.isBlank() || pwd.isBlank()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập đầy đủ tài khoản và mật khẩu Chủ sân."))
        }
        val matched = usersState.firstOrNull { acc ->
            acc.profile.isManager && (
                acc.profile.email.equals(raw, ignoreCase = true) ||
                    (digits.length >= 9 && acc.profile.phone.filter { it.isDigit() } == digits)
                )
        } ?: return Result.failure(IllegalArgumentException("Tài khoản này không có quyền Chủ sân Đối tác do BadmiSpot cấp."))

        if (matched.password != pwd) {
            return Result.failure(IllegalArgumentException("Mật khẩu Chủ sân không chính xác."))
        }
        activePartnerManagerState.value = matched.profile
        if (BadmiFirebaseService.isAvailable) {
            attachCloudRealtimeListeners()
        }
        return Result.success(matched.profile)
    }

    fun exitPartnerPortal() {
        activePartnerManagerState.value = null
        if (BadmiFirebaseService.isAvailable) {
            attachCloudRealtimeListeners()
        }
    }

    fun getEffectivePartnerManager(): UserProfile? =
        activePartnerManagerState.value ?: userProfileState.value.takeIf { it.isManager }

    fun getManagedCourtsForCurrentManager(): List<Court> {
        val manager = getEffectivePartnerManager() ?: return emptyList()
        if (manager.isSuperAdmin) return courtsState.toList()
        return courtsState.filter {
            it.id == manager.managedCourtId || it.ownerId == manager.id
        }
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
        nickname: String = userProfileState.value.nickname,
        avatarUri: String = userProfileState.value.avatarUri,
        heightCm: Int = userProfileState.value.heightCm,
        strengths: String = userProfileState.value.strengths,
        weaknesses: String = userProfileState.value.weaknesses,
        racketModel: String = userProfileState.value.racketModel,
        bio: String = userProfileState.value.bio,
        skillSmash: Int = userProfileState.value.skillSmash,
        skillDefense: Int = userProfileState.value.skillDefense,
        skillNet: Int = userProfileState.value.skillNet,
        skillFootwork: Int = userProfileState.value.skillFootwork,
        skillStamina: Int = userProfileState.value.skillStamina,
        stringType: String = userProfileState.value.stringType,
        stringTensionKg: Double = userProfileState.value.stringTensionKg,
        lastStrungDate: String = userProfileState.value.lastStrungDate,
    ): UserProfile {
        val updated = userProfileState.value.copy(
            name = name.trim().ifBlank { userProfileState.value.name },
            nickname = nickname.trim(),
            avatarUri = avatarUri.trim(),
            heightCm = heightCm.coerceIn(130, 220),
            phone = phone.trim().ifBlank { userProfileState.value.phone },
            email = email.trim().ifBlank { userProfileState.value.email },
            skillLevel = skillLevel,
            playStyle = playStyle,
            handedness = handedness,
            strengths = strengths.trim(),
            weaknesses = weaknesses.trim(),
            racketModel = racketModel.trim(),
            bio = bio.trim(),
            address = address.trim(),
            skillSmash = skillSmash.coerceIn(1, 10),
            skillDefense = skillDefense.coerceIn(1, 10),
            skillNet = skillNet.coerceIn(1, 10),
            skillFootwork = skillFootwork.coerceIn(1, 10),
            skillStamina = skillStamina.coerceIn(1, 10),
            stringType = stringType.trim(),
            stringTensionKg = stringTensionKg.coerceIn(8.0, 14.0),
            lastStrungDate = lastStrungDate.trim(),
        )
        persistCurrentUser(updated)
        return updated
    }

    fun toggleBuddy(targetUserId: String): Boolean {
        val user = userProfileState.value
        if (targetUserId.isBlank() || targetUserId == user.id) return false
        val next = user.buddyUserIds.toMutableList()
        val added = if (next.contains(targetUserId)) {
            next.remove(targetUserId)
            false
        } else {
            next.add(targetUserId)
            true
        }
        persistCurrentUser(user.copy(buddyUserIds = next))
        return added
    }

    // =========================================================================
    // PARTNER COURTS, IN-VENUE SERVICES & REAL-TIME SLOT MATRIX API
    // =========================================================================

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
            tag = existing?.tag ?: "Đối tác mới",
            address = address.trim(),
            district = district.trim(),
            distanceKm = dist,
            rating = existing?.rating ?: 5.0,
            reviewCount = existing?.reviewCount ?: 1,
            pricePerHour = pricePerHour.coerceAtLeast(50000),
            peakPricePerHour = peakPricePerHour.coerceAtLeast(pricePerHour),
            weekendExtra = weekendExtra.coerceAtLeast(0),
            openingHours = openingHours.trim().ifBlank { "06:00 - 23:00" },
            totalCourts = totalCourts.coerceIn(1, 20),
            surfaceType = surfaceType,
            amenities = amenities ?: existing?.amenities ?: listOf("Bãi đỗ ô tô", "Máy lạnh", "Wifi", "Cho thuê vợt"),
            isFavorite = userProfileState.value.favoriteCourtIds.contains(id),
            imageRes = existing?.imageRes ?: "img_court_1",
            latitude = latitude,
            longitude = longitude,
            hasCoach = hasCoach,
            phoneNumber = phoneNumber.trim(),
            ownerId = existing?.ownerId ?: userProfileState.value.id,
            description = description ?: existing?.description ?: "Cụm sân đối tác chuẩn thi đấu phong trào.",
            services = existing?.services ?: BadmiSeedData.defaultServicesForCourt(id),
            bankBin = bankBin.trim().ifBlank { "970422" },
            bankName = bankName.trim().ifBlank { "MBBank" },
            bankAccount = bankAccount.trim().ifBlank { "1908190228" },
            bankOwner = bankOwner.trim().ifBlank { "BADMISPOT PARTNER" },
            offPeakDiscountPercent = existing?.offPeakDiscountPercent ?: 0,
            galleryImages = existing?.galleryImages ?: emptyList(),
        )
        saveUpdatedCourt(court)
        return court
    }

    private fun saveUpdatedCourt(court: Court) {
        val idx = courtsState.indexOfFirst { it.id == court.id }
        if (idx != -1) courtsState[idx] = court else courtsState.add(0, court)
        dbHelper?.saveCourt(court)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveCourtInCloud(court)
        }
    }

    /** Chủ sân thêm hoặc cập nhật dụng cụ bán kèm / cho thuê ngay tại sân. */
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
    ): CourtServiceItem? {
        val court = getCourtById(courtId) ?: return null
        val cleanName = name.trim()
        if (cleanName.isBlank() || price < 0) return null
        val id = serviceId ?: "srv_${nextSortOrder()}"
        val chosenImg = imageRes.ifBlank {
            when {
                cleanName.contains("vợt", true) && cleanName.contains("túi", true) || cleanName.contains("bao", true) -> "img_prod_9"
                cleanName.contains("cước", true) || cleanName.contains("đan", true) -> "img_prod_12"
                cleanName.contains("vợt", true) -> "img_prod_1"
                cleanName.contains("áo", true) || cleanName.contains("quần", true) -> "img_prod_7"
                cleanName.contains("giày", true) -> "img_prod_4"
                cleanName.contains("nước", true) || cleanName.contains("trà", true) -> "img_prod_8"
                cleanName.contains("vớ", true) || cleanName.contains("băng", true) -> "img_prod_10"
                cleanName.contains("cầu", true) -> "img_prod_11"
                else -> "img_prod_5"
            }
        }
        val item = CourtServiceItem(
            id = id,
            name = cleanName,
            category = category,
            price = price,
            unit = unit.trim().ifBlank { "lượt" },
            subtitle = subtitle.trim().ifBlank { "Phục vụ trực tiếp tại quầy sân" },
            imageRes = chosenImg,
            isAvailable = isAvailable,
        )
        val nextList = court.services.toMutableList()
        val sIdx = nextList.indexOfFirst { it.id == id }
        if (sIdx != -1) nextList[sIdx] = item else nextList.add(item)
        saveUpdatedCourt(court.copy(services = nextList))
        return item
    }

    fun toggleCourtServiceAvailability(courtId: String, serviceId: String): Boolean {
        val court = getCourtById(courtId) ?: return false
        val idx = court.services.indexOfFirst { it.id == serviceId }
        if (idx == -1) return false
        val nextList = court.services.toMutableList()
        val toggled = !nextList[idx].isAvailable
        nextList[idx] = nextList[idx].copy(isAvailable = toggled)
        saveUpdatedCourt(court.copy(services = nextList))
        return toggled
    }

    fun removeCourtServiceItem(courtId: String, serviceId: String): Boolean {
        val court = getCourtById(courtId) ?: return false
        val filtered = court.services.filterNot { it.id == serviceId }
        if (filtered.size == court.services.size) return false
        saveUpdatedCourt(court.copy(services = filtered))
        return true
    }

    /** Đếm số khung giờ trong ngày còn ít nhất 1 sân trống tại cụm sân. */
    fun countOpenHourWindowsToday(court: Court, dateKey: String = BadmiDateUtils.todayKey()): Int {
        val sampleSlots = getTimeSlotsForCourt(court, "Sân 01", dateKey)
        val courtNums = (1..court.totalCourts.coerceIn(1, 20)).map { "Sân %02d".format(it) }
        return sampleSlots.count { slot ->
            !slot.isPast && courtNums.any { cNum -> !isSlotBooked(court.id, cNum, dateKey, slot.time) }
        }
    }

    fun hasAvailableEveningSlotToday(court: Court, dateKey: String = BadmiDateUtils.todayKey()): Boolean {
        val sampleSlots = getTimeSlotsForCourt(court, "Sân 01", dateKey)
        val eveningSlots = sampleSlots.filter { slot ->
            val h = slot.time.substringBefore(":").toIntOrNull() ?: 0
            h in 17..21 && !slot.isPast
        }
        if (eveningSlots.isEmpty()) return false
        val courtNums = (1..court.totalCourts.coerceIn(1, 20)).map { "Sân %02d".format(it) }
        return eveningSlots.any { slot ->
            courtNums.any { cNum -> !isSlotBooked(court.id, cNum, dateKey, slot.time) }
        }
    }

    fun updateCourtFilter(filter: CourtFilterCriteria) {
        courtFilterState.value = filter
    }

    private fun normalizeVi(input: String): String {
        val decomposed = java.text.Normalizer.normalize(input.trim(), java.text.Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase()
    }

    fun getSearchSuggestions(query: String): List<String> {
        val q = normalizeVi(query)
        val pool = linkedSetOf<String>()
        courtsState.forEach { c ->
            pool.add(c.district)
            pool.add(c.name)
            c.services.filter { it.isAvailable }.forEach { s -> pool.add(s.name) }
        }
        pool.addAll(listOf("Thuê vợt", "Thuê giày", "Thảm BWF", "Cầu Hải Yến", "Máy lạnh"))
        if (q.isBlank()) {
            return listOf("Bình Thạnh", "Quận 1", "Gò Vấp", "Thuê vợt", "Thuê giày", "Thảm BWF", "Cầu Hải Yến")
        }
        return pool.filter { normalizeVi(it).contains(q) }.take(8)
    }

    fun searchCourts(filter: CourtFilterCriteria): List<Court> {
        val cleanQuery = normalizeVi(filter.query)
        val hasLocalGpsDistances = courtsState.any { it.distanceKm <= 80.0 }
        val filtered = courtsState.filter { court ->
            val matchesQuery = cleanQuery.isBlank() ||
                normalizeVi(court.name).contains(cleanQuery) ||
                normalizeVi(court.address).contains(cleanQuery) ||
                normalizeVi(court.district).contains(cleanQuery) ||
                normalizeVi(court.surfaceType).contains(cleanQuery) ||
                court.amenities.any { normalizeVi(it).contains(cleanQuery) } ||
                court.services.any { it.isAvailable && (normalizeVi(it.name).contains(cleanQuery) || normalizeVi(it.subtitle).contains(cleanQuery)) }
            val matchesDistrict = filter.district == "Tất cả" || normalizeVi(court.district).contains(normalizeVi(filter.district))
            val matchesPrice = court.pricePerHour <= filter.maxPrice
            val matchesDistance = !hasLocalGpsDistances || court.distanceKm <= filter.maxDistanceKm
            val matchesFav = !filter.isFavoriteOnly || court.isFavorite
            val matchesSurface = filter.surfaceType == "Tất cả" ||
                normalizeVi(court.surfaceType).contains(normalizeVi(filter.surfaceType)) ||
                (filter.surfaceType == "Thảm BWF" && court.surfaceType.contains("BWF", ignoreCase = true)) ||
                (filter.surfaceType == "Thảm PVC" && court.surfaceType.contains("PVC", ignoreCase = true))
            val matchesAmenities = filter.requiredAmenities.isEmpty() ||
                filter.requiredAmenities.all { req ->
                    court.amenities.any { normalizeVi(it).contains(normalizeVi(req)) }
                }
            val matchesTonight = !filter.availableTonightOnly || hasAvailableEveningSlotToday(court)
            val matchesRental = !filter.hasRentalServiceOnly || court.services.any { it.isAvailable && it.category == "Cho thuê" }
            matchesQuery && matchesDistrict && matchesPrice && matchesDistance &&
                matchesFav && matchesSurface && matchesAmenities && matchesTonight && matchesRental
        }

        return when (filter.sortBy) {
            CourtSortOption.DISTANCE -> filtered.sortedBy { it.distanceKm }
            CourtSortOption.RATING -> filtered.sortedByDescending { it.rating }
            CourtSortOption.PRICE_LOW_TO_HIGH -> filtered.sortedBy { it.pricePerHour }
            CourtSortOption.PRICE_HIGH_TO_LOW -> filtered.sortedByDescending { it.pricePerHour }
            CourtSortOption.POPULARITY -> filtered.sortedByDescending { it.reviewCount }
        }
    }

    fun getSortedCourts(sortBy: CourtSortOption = CourtSortOption.DISTANCE): List<Court> =
        searchCourts(CourtFilterCriteria(sortBy = sortBy))

    fun getNearbyCourts(maxDistanceKm: Double = 3.5): List<Court> =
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
            rating = rating.coerceIn(1.0, 5.0),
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

    // =========================================================================
    // DYNAMIC OPENING-HOURS SLOTS, MANAGER LOCKS & BOOKING DRAFT
    // =========================================================================

    fun getServicesForCourt(courtId: String): List<CourtServiceItem> =
        getCourtById(courtId)?.services?.filter { it.isAvailable }
            ?: BadmiSeedData.defaultServicesForCourt(courtId)

    fun getTimeSlots(): List<TimeSlot> = timeSlotsState

    /**
     * Sinh đầy đủ danh sách khung giờ theo đúng [Court.openingHours] của từng cụm sân
     * (không bị khuyết khung trưa/chiều 10:00 - 17:00), kèm mức giá theo khung giờ & cuối tuần.
     */
    fun getTimeSlotsForCourt(court: Court, courtNumber: String, dateKey: String): List<TimeSlot> {
        val isToday = dateKey == BadmiDateUtils.todayKey()
        val currentHour = BadmiDateUtils.currentHour24()
        val isWeekend = BadmiDateUtils.isWeekendDateKey(dateKey)
        val weekendExtra = if (isWeekend) court.weekendExtra else 0
        val hourRange = BadmiDateUtils.parseOpeningHoursRange(court.openingHours)

        return hourRange.map { startHour ->
            val slotTime = "%02d:00 - %02d:00".format(startHour, startHour + 1)
            val baseSlotPrice = when {
                startHour in 6..7 -> (court.pricePerHour - 15000).coerceAtLeast(60000)
                startHour in 17..20 -> court.peakPricePerHour
                startHour >= 21 -> (court.peakPricePerHour - 15000).coerceAtLeast(70000)
                else -> court.pricePerHour
            }
            val offPeakMultiplier = if (court.offPeakDiscountPercent > 0 && startHour in 11..15 && !isWeekend) {
                (100 - court.offPeakDiscountPercent.coerceIn(0, 40)) / 100.0
            } else 1.0
            val finalSlotPrice = ((baseSlotPrice * offPeakMultiplier).roundToInt() / 1000 * 1000) + weekendExtra
            val tierLabel = when {
                court.offPeakDiscountPercent > 0 && startHour in 11..15 && !isWeekend -> "Flash Sale -${court.offPeakDiscountPercent}%"
                isWeekend -> "Cuối tuần"
                startHour in 6..8 -> "Ưu đãi sáng"
                startHour in 17..20 -> "Giờ vàng"
                else -> "Tiêu chuẩn"
            }
            val lockKey = "${court.id}|$courtNumber|$dateKey|$slotTime"
            val lockInfo = slotLocksState.value[lockKey]
            val booked = lockInfo != null
            val past = isToday && startHour <= currentHour

            TimeSlot(
                time = slotTime,
                courtName = courtNumber,
                isBooked = booked,
                isPast = past,
                price = finalSlotPrice,
                priceTierLabel = tierLabel,
                lockType = lockInfo?.lockType,
                lockNote = lockInfo?.note.orEmpty(),
                lockedBookingId = lockInfo?.bookingId,
            )
        }
    }

    fun getSlotLockInfo(courtId: String, courtNumber: String, dateKey: String, timeSlot: String): SlotLockInfo? =
        slotLocksState.value["$courtId|$courtNumber|$dateKey|$timeSlot"]

    fun isSlotBooked(courtId: String, courtNumber: String, dateKey: String, timeSlot: String): Boolean {
        val key = "$courtId|$courtNumber|$dateKey|$timeSlot"
        return slotLocksState.value.containsKey(key)
    }

    /**
     * Chủ sân 1 chạm khóa khung giờ cho Khách vãng lai / Zalo hoặc Bảo trì sân (đồng bộ real-time).
     */
    fun lockSlotByManager(
        courtId: String,
        courtNumber: String,
        dateKey: String,
        timeSlot: String,
        lockType: SlotLockType,
        note: String = "",
    ): Result<SlotLockInfo> {
        val key = "$courtId|$courtNumber|$dateKey|$timeSlot"
        val existing = slotLocksState.value[key]
        if (existing != null && existing.lockType == SlotLockType.BOOKING) {
            return Result.failure(IllegalStateException("Khung giờ này đã có khách đặt trên App (${existing.note})."))
        }
        val cleanNote = note.trim().ifBlank {
            if (lockType == SlotLockType.MAINTENANCE) "Bảo trì mặt sân / đèn" else "Khách vãng lai đặt trực tiếp"
        }
        val lockId = "${lockType.code.lowercase()}_${nextSortOrder()}"
        val info = SlotLockInfo(slotKey = key, bookingId = lockId, lockType = lockType, note = cleanNote)
        val nextMap = slotLocksState.value.toMutableMap()
        nextMap[key] = info
        slotLocksState.value = nextMap
        dbHelper?.insertBookedSlot(courtId, courtNumber, dateKey, timeSlot, lockId, lockType, cleanNote)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.lockSlotInCloud(
                courtId = courtId,
                courtNumber = courtNumber,
                dateKey = dateKey,
                timeSlot = timeSlot,
                lockType = lockType,
                note = cleanNote,
                managerUid = userProfileState.value.id,
            )
        }
        return Result.success(info)
    }

    /** Chủ sân mở khóa lại khung giờ vãng lai / bảo trì để mở bán lại trên App. */
    fun unlockSlotByManager(courtId: String, courtNumber: String, dateKey: String, timeSlot: String): Boolean {
        val key = "$courtId|$courtNumber|$dateKey|$timeSlot"
        val existing = slotLocksState.value[key] ?: return false
        if (existing.lockType == SlotLockType.BOOKING) {
            // Vé khách đặt qua App phải hủy qua luồng cancelBooking(byManager = true) để hoàn tiền minh bạch
            return false
        }
        val nextMap = slotLocksState.value.toMutableMap()
        nextMap.remove(key)
        slotLocksState.value = nextMap
        dbHelper?.deleteSlotByKey(key)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.unlockSlotInCloud(key)
        }
        return true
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
        repeatWeeks: Int = 1,
    ) {
        val weeks = repeatWeeks.coerceIn(1, 8)
        val gross = rawAmount * weeks
        val bestVoucher = getSelectedVoucher()?.takeIf { it.isValidFor(gross, "BOOKING") }
            ?: getBestAvailableVoucher(gross, "BOOKING")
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
            serviceQuantities = emptyMap(),
            addOnAmount = 0,
            repeatWeeks = weeks,
            playerNote = "",
            discountAmount = discount,
            voucherCode = bestVoucher?.code,
            finalAmount = (gross - discount).coerceAtLeast(0),
        )
    }

    fun updateBookingDraftServiceQuantity(serviceId: String, newQty: Int) {
        val draft = bookingDraftState.value
        val services = getServicesForCourt(draft.courtId)
        val capped = newQty.coerceIn(0, 20)
        val nextMap = draft.serviceQuantities.toMutableMap()
        if (capped == 0) nextMap.remove(serviceId) else nextMap[serviceId] = capped
        recalculateDraftTotals(draft.copy(serviceQuantities = nextMap), services)
    }

    fun toggleBookingDraftAddOn(serviceId: String) {
        val currentQty = bookingDraftState.value.serviceQuantities[serviceId] ?: 0
        updateBookingDraftServiceQuantity(serviceId, if (currentQty > 0) 0 else 1)
    }

    fun updateBookingDraftRepeatWeeks(weeks: Int) {
        val draft = bookingDraftState.value
        val services = getServicesForCourt(draft.courtId)
        recalculateDraftTotals(draft.copy(repeatWeeks = weeks.coerceIn(1, 8)), services)
    }

    private fun recalculateDraftTotals(draft: BookingDraft, services: List<CourtServiceItem>) {
        val addOnPerSession = services.sumOf { s -> (draft.serviceQuantities[s.id] ?: 0) * s.price }
        val gross = (draft.rawAmount + addOnPerSession) * draft.repeatWeeks.coerceAtLeast(1)
        val validVoucher = draft.voucherCode?.let { code -> vouchersState.find { it.code == code } }
            ?.takeIf { it.isValidFor(gross, "BOOKING") }
            ?: getSelectedVoucher()?.takeIf { it.isValidFor(gross, "BOOKING") }
        val discount = validVoucher?.discountAmount ?: 0
        bookingDraftState.value = draft.copy(
            addOnAmount = addOnPerSession,
            voucherCode = validVoucher?.code,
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
        val valid = voucher?.takeIf { it.isValidFor(gross, "BOOKING") }
        for (i in vouchersState.indices) {
            val shouldSelect = valid != null && vouchersState[i].code.equals(valid.code, ignoreCase = true)
            if (vouchersState[i].isSelected != shouldSelect) {
                vouchersState[i] = vouchersState[i].copy(isSelected = shouldSelect)
            }
        }
        dbHelper?.syncVouchers(vouchersState)
        val discount = valid?.discountAmount ?: 0
        bookingDraftState.value = draft.copy(
            voucherCode = valid?.code,
            discountAmount = discount,
            finalAmount = (gross - discount).coerceAtLeast(0),
        )
    }

    /**
     * Kiểm tra bản nháp trước khi tạo lịch: phải có khung giờ, không khung nào đã qua,
     * và nếu đặt cố định nhiều tuần thì không tuần nào bị trùng sân.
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

        val weeks = draft.repeatWeeks.coerceAtLeast(1)
        for (w in 0 until weeks) {
            val (targetDateKey, targetLabel) = if (w == 0) {
                draft.dateKey to draft.dateLabel
            } else {
                BadmiDateUtils.addDaysToDateKey(draft.dateKey, w * 7)
            }
            val conflict = draft.selectedSlots.firstOrNull { slot ->
                isSlotBooked(draft.courtId, draft.courtNumber, targetDateKey, slot)
            }
            if (conflict != null) {
                return "Khung giờ $conflict ngày $targetLabel tại ${draft.courtNumber} đã kín, vui lòng chọn sân hoặc giờ khác."
            }
        }
        return null
    }

    fun setCourtOffPeakDiscount(courtId: String, percent: Int): Boolean {
        val court = getCourtById(courtId) ?: return false
        saveUpdatedCourt(court.copy(offPeakDiscountPercent = percent.coerceIn(0, 40)))
        return true
    }

    fun updateBookingDraftServiceNote(serviceId: String, note: String) {
        val draft = bookingDraftState.value
        val nextNotes = draft.serviceNotes.toMutableMap()
        if (note.isBlank()) nextNotes.remove(serviceId) else nextNotes[serviceId] = note.trim()
        bookingDraftState.value = draft.copy(serviceNotes = nextNotes)
    }

    private fun buildServicesSummaryText(draft: BookingDraft): String {
        if (draft.serviceQuantities.isEmpty()) return ""
        val services = getServicesForCourt(draft.courtId)
        return services.mapNotNull { s ->
            val q = draft.serviceQuantities[s.id] ?: 0
            if (q > 0) {
                val note = draft.serviceNotes[s.id]?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                "${s.name} x$q$note"
            } else null
        }.joinToString(", ")
    }

    suspend fun confirmDraftBookingAtomic(
        paymentMethod: String,
        purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    ): Result<BookingItem> {
        val draft = bookingDraftState.value
        validateBookingDraft(draft)?.let { return Result.failure(IllegalStateException(it)) }

        val isCounterPay = paymentMethod.contains("quầy", ignoreCase = true) ||
            paymentMethod.contains("tiền mặt", ignoreCase = true)
        if (isCounterPay) {
            val uid = userProfileState.value.id
            val activeCounterHolds = bookingsState.count {
                it.userId == uid && it.status == "Sắp tới" && it.paymentStatus == "Chờ thu tại sân"
            }
            val newHolds = draft.repeatWeeks.coerceAtLeast(1)
            if (activeCounterHolds + newHolds > 2) {
                return Result.failure(
                    IllegalStateException("Bạn chỉ được giữ tối đa 2 lịch thanh toán tại quầy (đang giữ $activeCounterHolds lịch). Vui lòng hoàn tất hoặc thanh toán qua VietQR/MoMo để đặt thêm.")
                )
            }
        }

        val bookingsWithSlots = buildDraftBookingsList(draft, paymentMethod, purpose)
        val fbUid = BadmiFirebaseService.getCurrentFirebaseUser()?.uid
        if (BadmiFirebaseService.isAvailable &&
            draft.selectedSlots.isNotEmpty() &&
            fbUid != null &&
            bookingsWithSlots.all { it.first.userId == fbUid }
        ) {
            val cloudRes = BadmiFirebaseService.createBookingsAtomic(bookingsWithSlots)
            if (cloudRes.isFailure) return cloudRes.map { it.first() }
        }

        bookingsWithSlots.forEach { (bk, slots) ->
            commitBookingLocally(bk, slots)
            appContext?.let { ctx ->
                BookingReminderScheduler.scheduleOneHourReminder(ctx, bk, userProfileState.value.email)
            }
        }
        draft.voucherCode?.let { consumeVoucherUse(it) }
        bookingDraftState.value = BookingDraft()
        return Result.success(bookingsWithSlots.first().first)
    }

    /**
     * Gọi ngay sau khi khách đặt sân thành công:
     * 1. Hiện thông báo xác nhận trên thiết bị (nếu bật thông báo).
     * 2. Lên lịch thông báo nhắc hẹn trước 1 tiếng (cả Push Notification + Email nhắc hẹn).
     * 3. Gửi Email xác nhận đơn đặt sân qua EmailJS chạy nền không chặn UI.
     */
    fun notifyBookingConfirmed(
        context: Context,
        booking: BookingItem,
        transferContent: String = "",
    ) {
        val appCtx = context.applicationContext
        val recipientEmail = userProfileState.value.email.trim()
        if (appSettingsState.value.notificationsEnabled) {
            BadmiShareAndNotifyHelper.showBookingConfirmationNotification(appCtx, booking)
        }
        BookingReminderScheduler.scheduleOneHourReminder(appCtx, booking, recipientEmail)

        if (!BadmiEmailService.isValidEmail(recipientEmail) || !BadmiEmailService.isConfigured(appCtx)) {
            lastBookingEmailStatusState.value = null
            return
        }

        lastBookingEmailStatusState.value = "Đang gửi email xác nhận tới $recipientEmail..."
        repoScope.launch {
            BadmiEmailService.sendBookingConfirmationEmail(appCtx, booking, recipientEmail, transferContent)
                .onSuccess {
                    lastBookingEmailStatusState.value = "Đã gửi email xác nhận đặt sân tới $recipientEmail"
                    addNotification(
                        title = "Đã gửi email xác nhận (${booking.bookingCode})",
                        message = "Thông tin vé sân ${booking.courtName} đã được gửi tới $recipientEmail.",
                        category = "Lịch đặt",
                        targetUserId = booking.userId,
                    )
                }
                .onFailure { err ->
                    lastBookingEmailStatusState.value = "Gửi email chưa thành công: ${err.message ?: "Lỗi kết nối"}"
                }
        }
    }

    fun confirmDraftBooking(
        paymentMethod: String,
        purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    ): BookingItem {
        val draft = bookingDraftState.value
        validateBookingDraft(draft)?.let { throw IllegalStateException(it) }

        val bookingsWithSlots = buildDraftBookingsList(draft, paymentMethod, purpose)
        bookingsWithSlots.forEach { (bk, slots) -> commitBookingLocally(bk, slots) }
        if (BadmiFirebaseService.isAvailable && draft.selectedSlots.isNotEmpty()) {
            repoScope.launch {
                BadmiFirebaseService.createBookingsAtomic(bookingsWithSlots)
            }
        }
        draft.voucherCode?.let { consumeVoucherUse(it) }
        bookingDraftState.value = BookingDraft()
        return bookingsWithSlots.first().first
    }

    private fun buildDraftBookingsList(
        draft: BookingDraft,
        paymentMethod: String,
        purpose: PaymentPurpose,
    ): List<Pair<BookingItem, List<String>>> {
        val formattedTime = formatSelectedSlotsLabel(draft.selectedSlots)
        val duration = draft.selectedSlots.size.coerceAtLeast(1)
        val extrasText = buildServicesSummaryText(draft)
        val weeks = draft.repeatWeeks.coerceAtLeast(1)
        val perSessionGross = draft.rawAmount + draft.addOnAmount

        val isCounterPay = paymentMethod.contains("quầy", true) || paymentMethod.contains("tiền mặt", true)
        val sessionTotals = (0 until weeks).map { w ->
            val discountForThis = if (w == 0) draft.discountAmount else 0
            (perSessionGross - discountForThis).coerceAtLeast(0)
        }
        val paidAmounts = when {
            isCounterPay -> List(weeks) { 0 }
            purpose == PaymentPurpose.DEPOSIT_30 -> {
                var remainingDeposit = draft.depositAmount
                sessionTotals.mapIndexed { idx, sTotal ->
                    if (sTotal <= 0 || remainingDeposit <= 0) 0
                    else if (idx == weeks - 1) remainingDeposit.coerceAtMost(sTotal)
                    else {
                        val share = ((sTotal * 30) / 100).coerceAtMost(remainingDeposit).coerceAtMost(sTotal)
                        remainingDeposit -= share
                        share
                    }
                }
            }
            else -> sessionTotals
        }

        return (0 until weeks).map { w ->
            val (wkDateKey, wkLabel) = if (w == 0) {
                draft.dateKey to draft.dateLabel.ifBlank { draft.dateKey }
            } else {
                BadmiDateUtils.addDaysToDateKey(draft.dateKey, w * 7)
            }
            val discountForThis = if (w == 0) draft.discountAmount else 0
            val sessionTotal = sessionTotals[w]
            val paidNow = paidAmounts[w]
            val notePrefix = if (weeks > 1) "[Lịch cố định tuần ${w + 1}/$weeks] " else ""
            val item = buildBookingItem(
                courtId = draft.courtId,
                courtName = draft.courtName,
                courtNumber = draft.courtNumber,
                address = draft.address,
                date = wkLabel,
                timeSlot = formattedTime,
                selectedSlotTimes = draft.selectedSlots,
                durationHours = duration,
                totalPrice = sessionTotal,
                paidAmount = paidNow,
                dateKey = wkDateKey,
                paymentMethod = paymentMethod,
                purpose = purpose,
                voucherCode = if (w == 0) draft.voucherCode else null,
                discountAmount = discountForThis,
                extrasSummary = extrasText,
                playerNote = (notePrefix + draft.playerNote.trim()).trim(),
            )
            item to draft.selectedSlots
        }
    }

    private fun buildBookingItem(
        courtId: String,
        courtName: String,
        courtNumber: String,
        address: String,
        date: String,
        timeSlot: String,
        selectedSlotTimes: List<String>,
        durationHours: Int,
        totalPrice: Int,
        paidAmount: Int,
        dateKey: String,
        paymentMethod: String,
        purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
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
        val isBankQr = paymentMethod.contains("VietQR", ignoreCase = true) ||
            paymentMethod.contains("Chuyển khoản", ignoreCase = true)

        val payStatus = when {
            isPayAtCounter -> "Chờ thu tại sân"
            purpose == PaymentPurpose.DEPOSIT_30 && isBankQr -> "Chờ duyệt cọc 30%"
            purpose == PaymentPurpose.DEPOSIT_30 -> "Đã đặt cọc 30%"
            isBankQr -> "Chờ xác nhận CK"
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
            selectedSlotTimes = selectedSlotTimes,
            durationHours = durationHours,
            totalPrice = totalPrice,
            paidAmount = paidAmount,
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
            val newMap = slotLocksState.value.toMutableMap()
            selectedSlotTimes.forEach { slotTime ->
                val key = "${booking.courtId}|${booking.courtNumber}|${booking.dateKey}|$slotTime"
                newMap[key] = SlotLockInfo(
                    slotKey = key,
                    bookingId = booking.id,
                    lockType = SlotLockType.BOOKING,
                    note = "${booking.customerName} (${booking.bookingCode})",
                )
                dbHelper?.insertBookedSlot(
                    courtId = booking.courtId,
                    courtNumber = booking.courtNumber,
                    dateKey = booking.dateKey,
                    timeSlot = slotTime,
                    bookingId = booking.id,
                    lockType = SlotLockType.BOOKING,
                    lockNote = "${booking.customerName} (${booking.bookingCode})",
                )
            }
            slotLocksState.value = newMap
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

    // =========================================================================
    // BOOKINGS, RESCHEDULE, 4H CANCEL POLICY & MANAGER CHECK-IN
    // =========================================================================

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
            selectedSlotTimes = selectedSlotTimes,
            durationHours = durationHours,
            totalPrice = totalPrice,
            paidAmount = totalPrice,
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

    /**
     * Đổi giờ / Đổi số sân miễn phí cho lịch "Sắp tới" khi còn >= 4 tiếng trước giờ chơi.
     */
    fun rescheduleBooking(
        bookingId: String,
        newCourtNumber: String,
        newDateLabel: String,
        newDateKey: String,
        newSelectedSlots: List<String>,
        nowMillis: Long = System.currentTimeMillis(),
    ): Result<BookingItem> {
        val index = bookingsState.indexOfFirst { it.id == bookingId }
        if (index == -1) return Result.failure(IllegalArgumentException("Không tìm thấy lịch đặt cần đổi."))
        val existing = bookingsState[index]
        if (getCancelPolicy(existing, nowMillis) != CancelPolicy.FULL_REFUND) {
            return Result.failure(IllegalStateException("Chỉ hỗ trợ đổi lịch miễn phí khi còn từ 4 tiếng trở lên trước giờ chơi."))
        }
        if (newSelectedSlots.size != existing.durationHours) {
            return Result.failure(IllegalArgumentException("Vui lòng chọn đúng ${existing.durationHours} khung giờ để đổi tương đương."))
        }
        val sortedNew = newSelectedSlots.sorted()
        val past = sortedNew.firstOrNull { slot ->
            val st = BadmiDateUtils.bookingStartMillis(newDateKey, slot)
            st != null && st <= nowMillis
        }
        if (past != null) return Result.failure(IllegalStateException("Khung giờ $past đã qua, vui lòng chọn giờ khác."))

        val conflict = sortedNew.firstOrNull { slot ->
            val key = "${existing.courtId}|$newCourtNumber|$newDateKey|$slot"
            val lock = slotLocksState.value[key]
            lock != null && lock.bookingId != existing.id
        }
        if (conflict != null) {
            return Result.failure(IllegalStateException("Khung giờ $conflict tại $newCourtNumber đã kín."))
        }

        val oldKeys = slotLocksState.value.filterValues { it.bookingId == existing.id }.keys.toList()
        val nextMap = slotLocksState.value.toMutableMap()
        oldKeys.forEach { nextMap.remove(it) }
        dbHelper?.deleteBookedSlotsForBooking(existing.id)

        sortedNew.forEach { slotTime ->
            val newKey = "${existing.courtId}|$newCourtNumber|$newDateKey|$slotTime"
            nextMap[newKey] = SlotLockInfo(
                slotKey = newKey,
                bookingId = existing.id,
                lockType = SlotLockType.BOOKING,
                note = "${existing.customerName} (${existing.bookingCode})",
            )
            dbHelper?.insertBookedSlot(
                courtId = existing.courtId,
                courtNumber = newCourtNumber,
                dateKey = newDateKey,
                timeSlot = slotTime,
                bookingId = existing.id,
                lockType = SlotLockType.BOOKING,
                lockNote = "${existing.customerName} (${existing.bookingCode})",
            )
        }
        slotLocksState.value = nextMap

        // Tính lại giá nếu đổi sang khung giờ / ngày cuối tuần có biểu giá khác
        val recalculatedTotal = getCourtById(existing.courtId)?.let { courtObj ->
            val oldSlotsList = existing.selectedSlotTimes.ifEmpty {
                val range = BadmiDateUtils.parseHourRange(existing.timeSlot)
                if (range != null && range.second > range.first) {
                    (range.first until range.second).map { h -> "%02d:00 - %02d:00".format(h, h + 1) }
                } else {
                    listOf(existing.timeSlot.substringBefore(" ("))
                }
            }
            val oldSlotsCost = getTimeSlotsForCourt(courtObj, existing.courtNumber, existing.dateKey)
                .filter { oldSlotsList.contains(it.time) }
                .sumOf { it.price }
            val newSlotsCost = getTimeSlotsForCourt(courtObj, newCourtNumber, newDateKey)
                .filter { sortedNew.contains(it.time) }
                .sumOf { it.price }
            if (oldSlotsCost > 0) {
                val deltaAddOnsOrDiscount = existing.totalPrice - oldSlotsCost
                (newSlotsCost + deltaAddOnsOrDiscount).coerceAtLeast(0)
            } else {
                existing.totalPrice
            }
        } ?: existing.totalPrice

        val nextPaid = existing.paidAmount.coerceAtMost(recalculatedTotal)
        val nextPayStatus = if (existing.paidAmount > 0 && recalculatedTotal > existing.paidAmount && existing.paymentStatus == "Đã thanh toán") {
            "Đã thanh toán (thu thêm chênh lệch tại sân)"
        } else {
            existing.paymentStatus
        }

        val updated = existing.copy(
            courtNumber = newCourtNumber,
            date = newDateLabel,
            dateKey = newDateKey,
            timeSlot = formatSelectedSlotsLabel(sortedNew),
            selectedSlotTimes = sortedNew,
            totalPrice = recalculatedTotal,
            paidAmount = nextPaid,
            paymentStatus = nextPayStatus,
        )
        bookingsState[index] = updated
        dbHelper?.saveBooking(updated, updated.createdAtMillis)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.rescheduleBookingInCloud(updated, oldKeys, sortedNew)
        }
        appContext?.let { ctx ->
            BookingReminderScheduler.cancelReminder(ctx, updated.id)
            val ownerEmail = usersState.find { it.profile.id == updated.userId }?.profile?.email
                ?: userProfileState.value.email
            BookingReminderScheduler.scheduleOneHourReminder(ctx, updated, ownerEmail)
        }

        addNotification(
            title = "Đã đổi lịch đặt sân (${updated.bookingCode})",
            message = "Vé đã chuyển sang $newCourtNumber ngày $newDateLabel (${updated.timeSlot}).",
            category = "Lịch đặt",
            targetUserId = updated.userId,
        )
        return Result.success(updated)
    }

    fun confirmBookingPayment(bookingId: String): Boolean {
        val index = bookingsState.indexOfFirst { it.id == bookingId }
        if (index != -1) {
            val item = bookingsState[index]
            val newPayStatus = if (item.paymentStatus == "Chờ duyệt cọc 30%") "Đã đặt cọc 30%" else "Đã thanh toán"
            val newPaid = if (newPayStatus == "Đã thanh toán") item.totalPrice else item.paidAmount
            val updated = item.copy(paymentStatus = newPayStatus, paidAmount = newPaid)
            bookingsState[index] = updated
            dbHelper?.updateBookingFields(bookingId, updated.status, updated.paymentStatus, paidAmount = newPaid)
            if (BadmiFirebaseService.isAvailable) {
                BadmiFirebaseService.updateBookingInCloud(updated, releaseSlots = false)
            }
            addNotification(
                title = "Đã xác nhận thanh toán (${item.bookingCode})",
                message = "Chủ sân đã xác nhận giao dịch ($newPayStatus) cho lịch tại ${item.courtName}.",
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
                    paidAmount = item.totalPrice,
                    checkedInAt = nowStr,
                )
                bookingsState[index] = updated
                dbHelper?.updateBookingFields(
                    bookingId = bookingId,
                    status = updated.status,
                    paymentStatus = updated.paymentStatus,
                    checkedInAt = nowStr,
                    paidAmount = item.totalPrice,
                )
                if (BadmiFirebaseService.isAvailable) {
                    BadmiFirebaseService.updateBookingInCloud(updated, releaseSlots = false)
                }

                // Thưởng uy tín đúng hẹn cho người chơi khi check-in thực tế
                val uIdx = usersState.indexOfFirst { it.profile.id == item.userId }
                if (uIdx != -1) {
                    val targetUser = usersState[uIdx].profile
                    val boosted = targetUser.copy(punctualityRate = (targetUser.punctualityRate + 1).coerceAtMost(100))
                    if (boosted.id == userProfileState.value.id) {
                        persistCurrentUser(boosted)
                    } else {
                        usersState[uIdx] = usersState[uIdx].copy(profile = boosted)
                        dbHelper?.saveUser(boosted, usersState[uIdx].password)
                        if (BadmiFirebaseService.isAvailable) {
                            BadmiFirebaseService.saveUserProfile(boosted)
                        }
                    }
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

        // Khóa chặt phân quyền: Chủ sân nào chỉ check-in được vé của đúng sân mình quản lý
        val manager = getEffectivePartnerManager()
        if (manager != null && !manager.isSuperAdmin) {
            val allowedCourts = getManagedCourtsForCurrentManager()
            if (allowedCourts.none { it.id == target.courtId }) {
                return Result.failure(
                    IllegalStateException("Vé ${target.bookingCode} thuộc cụm sân ${target.courtName}. Bạn chỉ có quyền check-in tại sân của mình.")
                )
            }
        }

        if (target.status == "Đã hủy") {
            return Result.failure(IllegalStateException("Vé ${target.bookingCode} đã bị hủy trước đó."))
        }
        if (target.status == "Đã hoàn thành") {
            return Result.failure(IllegalStateException("Vé ${target.bookingCode} đã được check-in trước đó (${target.checkedInAt.ifBlank { "Đã sử dụng" }})."))
        }
        completeBooking(target.id)
        return Result.success(getBookingById(target.id) ?: target)
    }

    const val CANCEL_FULL_REFUND_HOURS = 4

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
                } else if (!byManager && item.userId == userProfileState.value.id) {
                    val u = userProfileState.value
                    persistCurrentUser(u.copy(punctualityRate = (u.punctualityRate - 2).coerceAtLeast(50)))
                }
                // Hoàn lại giờ chơi & điểm tích lũy đã cộng tạm lúc đặt đơn để tránh trục lợi đổi voucher
                val ownerIdx = usersState.indexOfFirst { it.profile.id == item.userId }
                if (ownerIdx != -1) {
                    val baseProfile = if (item.userId == userProfileState.value.id) {
                        userProfileState.value
                    } else {
                        usersState[ownerIdx].profile
                    }
                    val rolledBack = baseProfile.copy(
                        hoursPlayed = (baseProfile.hoursPlayed - item.durationHours).coerceAtLeast(0),
                        loyaltyPoints = (baseProfile.loyaltyPoints - item.durationHours * 10).coerceAtLeast(0),
                    )
                    if (rolledBack.id == userProfileState.value.id) {
                        persistCurrentUser(rolledBack)
                    } else {
                        usersState[ownerIdx] = usersState[ownerIdx].copy(profile = rolledBack)
                        dbHelper?.saveUser(rolledBack, usersState[ownerIdx].password)
                        if (BadmiFirebaseService.isAvailable) {
                            BadmiFirebaseService.saveUserProfile(rolledBack)
                        }
                    }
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
                slotLocksState.value = slotLocksState.value.filterValues { it.bookingId != bookingId }
                appContext?.let { ctx ->
                    BookingReminderScheduler.cancelReminder(ctx, bookingId)
                }

                // Gỡ nhãn "Đã đặt sân" ở phòng ghép kèo liên kết với vé vừa hủy
                matchesState.forEachIndexed { mIdx, m ->
                    if (m.linkedBookingId == bookingId) {
                        val unlinked = m.copy(linkedBookingId = "")
                        matchesState[mIdx] = unlinked
                        dbHelper?.saveMatch(unlinked)
                        if (BadmiFirebaseService.isAvailable) {
                            BadmiFirebaseService.saveMatchInCloud(unlinked)
                        }
                        sendMatchMessage(
                            m.id,
                            "Lưu ý: Lịch đặt sân liên kết (${item.bookingCode}) vừa bị hủy."
                        )
                    }
                }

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

    fun getUpcomingBookings(nowMillis: Long = System.currentTimeMillis()): List<BookingItem> =
        getFilteredBookings(status = "Sắp tới")
            .filter { bk ->
                val endMs = BadmiDateUtils.bookingEndMillis(bk.dateKey, bk.timeSlot)
                endMs == null || endMs > nowMillis
            }
            .sortedBy { bk ->
                BadmiDateUtils.bookingStartMillis(bk.dateKey, bk.timeSlot) ?: Long.MAX_VALUE
            }
    fun getCompletedBookings(): List<BookingItem> = getFilteredBookings(status = "Đã hoàn thành")
    fun getCanceledBookings(): List<BookingItem> = getFilteredBookings(status = "Đã hủy")

    // =========================================================================
    // MATCHMAKING, MEMBER PROFILES, SCHEDULE CONFLICT & REAL-TIME GROUP CHAT
    // =========================================================================

    fun getMatches(): List<MatchItem> = matchesState
    fun getMatchById(id: String): MatchItem? = matchesState.find { it.id == id }

    fun canAccessMatchRoom(matchId: String): Boolean {
        val match = getMatchById(matchId) ?: return false
        val user = userProfileState.value
        return match.isJoinedBy(user.id) || match.isHostedBy(user.id, user.name) || user.isManager
    }

    fun getRemainingSecondsForMatch(match: MatchItem): Int {
        val targetMillis = when {
            match.dateKey.isNotBlank() ->
                BadmiDateUtils.bookingStartMillis(match.dateKey, match.time)
                    ?: match.startEpochMillis.takeIf { it > 0L }
                    ?: BadmiDateUtils.computeEpochMillisForMatch(match.date, match.time)
            match.startEpochMillis > System.currentTimeMillis() -> match.startEpochMillis
            else -> BadmiDateUtils.computeEpochMillisForMatch(match.date, match.time)
        }
        return ((targetMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
    }

    private fun toMemberInfo(user: UserProfile, isHost: Boolean = false): MatchMemberInfo = MatchMemberInfo(
        userId = user.id,
        name = user.name,
        nickname = user.nickname,
        avatarUri = user.avatarUri,
        heightCm = user.heightCm,
        skillLevel = user.skillLevel,
        handedness = user.handedness,
        playStyle = user.playStyle,
        strengths = user.strengths,
        weaknesses = user.weaknesses,
        racketModel = user.racketModel,
        bio = user.bio,
        matchesPlayed = user.matchesPlayed,
        punctualityRate = user.punctualityRate,
        phone = user.phone,
        isHost = isHost,
        skillSmash = user.skillSmash,
        skillDefense = user.skillDefense,
        skillNet = user.skillNet,
        skillFootwork = user.skillFootwork,
        skillStamina = user.skillStamina,
    )

    /** Lấy danh sách hồ sơ chi tiết của mọi thành viên trong phòng kèo để họ xem thông tin & liên lạc. */
    fun getMatchMembers(match: MatchItem): List<MatchMemberInfo> {
        if (match.memberProfiles.isNotEmpty()) {
            return match.memberProfiles.map { mp ->
                val freshUser = usersState.find { it.profile.id == mp.userId }?.profile
                if (freshUser != null) {
                    mp.copy(
                        name = freshUser.name,
                        nickname = freshUser.nickname,
                        avatarUri = freshUser.avatarUri,
                        heightCm = freshUser.heightCm,
                        skillLevel = freshUser.skillLevel,
                        handedness = freshUser.handedness,
                        playStyle = freshUser.playStyle,
                        strengths = freshUser.strengths,
                        weaknesses = freshUser.weaknesses,
                        racketModel = freshUser.racketModel,
                        bio = freshUser.bio,
                        matchesPlayed = freshUser.matchesPlayed,
                        punctualityRate = freshUser.punctualityRate,
                        phone = freshUser.phone,
                        skillSmash = freshUser.skillSmash,
                        skillDefense = freshUser.skillDefense,
                        skillNet = freshUser.skillNet,
                        skillFootwork = freshUser.skillFootwork,
                        skillStamina = freshUser.skillStamina,
                    )
                } else mp
            }
        }
        return match.participants.mapIndexed { idx, rawName ->
            val clean = rawName.replace("(Chủ kèo)", "").replace("(Bạn)", "").trim()
            val uid = match.participantIds.getOrNull(idx) ?: ""
            val found = usersState.find { it.profile.id == uid || it.profile.name.equals(clean, true) }?.profile
            if (found != null) toMemberInfo(found, isHost = idx == 0)
            else MatchMemberInfo(userId = uid.ifBlank { "member_$idx" }, name = clean, isHost = idx == 0)
        }
    }

    /** Kiểm tra người chơi có đang tham gia trận khác bị trùng ngày + khung giờ hay không. */
    fun findConflictingMatch(target: MatchItem, userId: String = userProfileState.value.id): MatchItem? {
        val targetRange = BadmiDateUtils.parseHourRange(target.time) ?: return null
        return matchesState.firstOrNull { other ->
            other.id != target.id &&
                other.status != "Đã hủy" &&
                other.status != "Đã hoàn tất" &&
                other.isJoinedBy(userId) &&
                isSameMatchDay(other, target) &&
                rangesOverlap(targetRange, BadmiDateUtils.parseHourRange(other.time))
        }
    }

    private fun isSameMatchDay(a: MatchItem, b: MatchItem): Boolean {
        if (a.dateKey.isNotBlank() && b.dateKey.isNotBlank()) return a.dateKey == b.dateKey
        return a.date.trim().equals(b.date.trim(), ignoreCase = true)
    }

    private fun rangesOverlap(r1: Pair<Int, Int>, r2: Pair<Int, Int>?): Boolean {
        if (r2 == null) return false
        return r1.first < r2.second && r2.first < r1.second
    }

    fun isSkillCompatible(userSkill: String, matchSkill: String): Boolean {
        fun rank(s: String): Int = when {
            s.contains("Mới", true) || s.contains("Yếu", true) -> 1
            s.contains("Trung bình khá", true) || s.contains("B+", true) || s.contains("Trung bình+", true) -> 3
            s.contains("Khá", true) || s.contains("Giỏi", true) || s.contains("(B)", true) -> 4
            else -> 2
        }
        return kotlin.math.abs(rank(userSkill) - rank(matchSkill)) <= 1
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
        courtId: String = "",
        dateKey: String = "",
        linkedBookingId: String = "",
    ): MatchItem {
        val sortOrd = nextSortOrder()
        val newId = "match_$sortOrd"
        val user = userProfileState.value
        val matchedCourt = if (courtId.isNotBlank()) getCourtById(courtId) else courtsState.find { it.name.equals(courtName, true) }
        val startEpoch = BadmiDateUtils.computeEpochMillisForMatch(date, time)
        val hostMember = toMemberInfo(user.copy(name = hostName), isHost = true)

        val match = MatchItem(
            id = newId,
            title = title.trim(),
            courtId = matchedCourt?.id ?: courtId,
            courtName = courtName.trim(),
            address = address.trim().ifBlank { matchedCourt?.address.orEmpty() },
            date = date.trim(),
            dateKey = dateKey,
            time = time.trim(),
            format = format,
            skillLevel = skillLevel,
            currentPlayers = 1,
            maxPlayers = maxPlayers.coerceIn(2, 16),
            feePerPlayer = feePerPlayer.coerceAtLeast(0),
            hostId = user.id,
            hostName = hostName,
            description = description.trim(),
            status = "Đang tìm người",
            isUserJoined = true,
            participants = listOf("$hostName (Chủ kèo)"),
            participantIds = listOf(user.id),
            memberProfiles = listOf(hostMember),
            linkedBookingId = linkedBookingId,
            startEpochMillis = startEpoch,
            createdAtMillis = sortOrd,
        )
        matchesState.add(0, match)
        dbHelper?.saveMatch(match, sortOrd)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveMatchInCloud(match)
        }

        // Gửi câu chào mở phòng tự động vào nhóm chat
        val intro = if (linkedBookingId.isNotBlank()) {
            "Chào anh em! Mình đã đặt chắc sân ($courtName • $time). Mọi người vào phòng điểm danh nhé!"
        } else {
            "Chào mọi người! Ai tham gia kèo '$title' nhắn vào nhóm để chốt sân nhé!"
        }
        sendMatchMessage(newId, intro)

        addNotification(
            title = "Tạo kèo ghép trận thành công",
            message = "Kèo '$title' tại $courtName đã mở phòng chờ cho người chơi tham gia.",
            category = "Trận đấu",
            targetUserId = user.id,
        )
        return match
    }

    suspend fun joinMatchAtomic(matchId: String): Result<Boolean> {
        val target = getMatchById(matchId)
            ?: return Result.failure(IllegalArgumentException("Không tìm thấy trận đấu."))
        val user = userProfileState.value
        if (!target.isJoinedBy(user.id)) {
            val conflict = findConflictingMatch(target, user.id)
            if (conflict != null) {
                return Result.failure(IllegalStateException("Bạn đang tham gia kèo '${conflict.title}' (${conflict.time}) bị trùng khung giờ."))
            }
        }
        val fbUid = BadmiFirebaseService.getCurrentFirebaseUser()?.uid
        if (BadmiFirebaseService.isAvailable && fbUid != null && user.id == fbUid) {
            val member = toMemberInfo(user, isHost = false)
            val res = BadmiFirebaseService.joinMatchAtomic(matchId, member)
            if (res.isSuccess) {
                val updated = res.getOrThrow()
                val idx = matchesState.indexOfFirst { it.id == matchId }
                if (idx != -1) matchesState[idx] = updated
                dbHelper?.saveMatch(updated)
                return Result.success(true)
            }
            val msg = res.exceptionOrNull()?.message.orEmpty()
            if (msg.contains("đủ người", true) || msg.contains("bị hủy", true)) {
                return Result.failure(res.exceptionOrNull()!!)
            }
        }
        val ok = joinMatch(matchId)
        return if (ok) Result.success(true) else Result.failure(IllegalStateException("Trận đấu đã đủ người hoặc bị trùng lịch."))
    }

    fun joinMatch(matchId: String): Boolean {
        val index = matchesState.indexOfFirst { it.id == matchId }
        if (index != -1) {
            val match = matchesState[index]
            val user = userProfileState.value
            if (match.status == "Đã hủy") return false
            if (match.isJoinedBy(user.id)) return true
            if (findConflictingMatch(match, user.id) != null) return false
            if (match.currentPlayers < match.maxPlayers) {
                val updatedCount = match.currentPlayers + 1
                val newStatus = if (updatedCount >= match.maxPlayers) "Sắp diễn ra" else "Đang tìm người"
                val myLabel = user.name
                val updatedParticipants = if (match.participants.contains(myLabel)) match.participants else match.participants + myLabel
                val updatedIds = if (match.participantIds.contains(user.id)) match.participantIds else match.participantIds + user.id
                val member = toMemberInfo(user, isHost = false)
                val updatedMembers = if (match.memberProfiles.any { it.userId == user.id }) match.memberProfiles else match.memberProfiles + member

                val updatedMatch = match.copy(
                    currentPlayers = updatedCount,
                    status = newStatus,
                    isUserJoined = true,
                    participants = updatedParticipants,
                    participantIds = updatedIds,
                    memberProfiles = updatedMembers,
                )
                matchesState[index] = updatedMatch
                dbHelper?.saveMatch(updatedMatch)
                if (BadmiFirebaseService.isAvailable) {
                    BadmiFirebaseService.saveMatchInCloud(updatedMatch)
                }

                addNotification(
                    title = "Đã vào phòng ghép trận",
                    message = "Bạn đã tham gia '${match.title}' tại ${match.courtName}. Vào phòng chat để chào nhóm nhé!",
                    category = "Trận đấu",
                    targetUserId = user.id,
                )
                return true
            }
        }
        return false
    }

    private fun promoteWaitlistIfAny(match: MatchItem): MatchItem {
        if (match.currentPlayers >= match.maxPlayers || match.waitlistIds.isEmpty()) return match
        val nextUserId = match.waitlistIds.first()
        val nextUser = usersState.find { it.profile.id == nextUserId }?.profile
        val restWaitlist = match.waitlistIds.drop(1)
        if (nextUser == null || match.isJoinedBy(nextUserId)) {
            return match.copy(waitlistIds = restWaitlist)
        }
        val nextCount = match.currentPlayers + 1
        val promotedMember = toMemberInfo(nextUser, isHost = false)
        addNotification(
            title = "Đã tự động vào kèo '${match.title}'!",
            message = "Vị trí trống vừa mở từ hàng chờ tại ${match.courtName} (${match.time}).",
            category = "Trận đấu",
            targetUserId = nextUserId,
        )
        return match.copy(
            currentPlayers = nextCount,
            status = if (nextCount >= match.maxPlayers) "Sắp diễn ra" else "Đang tìm người",
            isUserJoined = nextUserId == userProfileState.value.id || match.isUserJoined,
            participants = match.participants + nextUser.name,
            participantIds = match.participantIds + nextUserId,
            memberProfiles = match.memberProfiles + promotedMember,
            waitlistIds = restWaitlist,
        )
    }

    fun leaveMatch(matchId: String): Boolean {
        val index = matchesState.indexOfFirst { it.id == matchId }
        if (index != -1) {
            val match = matchesState[index]
            val user = userProfileState.value
            if (match.isHostedBy(user.id, user.name)) return false
            if (match.currentPlayers > 1 && match.isJoinedBy(user.id)) {
                val leavingProfileName = match.memberProfiles.find { it.userId == user.id }?.name
                val dropped = match.copy(
                    currentPlayers = match.currentPlayers - 1,
                    status = "Đang tìm người",
                    isUserJoined = false,
                    participants = match.participants.filterNot {
                        it == user.name || it == "${user.name} (Bạn)" || (leavingProfileName != null && it.equals(leavingProfileName, true))
                    },
                    participantIds = match.participantIds.filterNot { it == user.id },
                    memberProfiles = match.memberProfiles.filterNot { it.userId == user.id },
                )
                val updatedMatch = promoteWaitlistIfAny(dropped)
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

    /** Chủ kèo hoặc Quản lý mời một thành viên rời phòng (nếu không khớp trình độ). */
    fun kickMatchMember(matchId: String, targetUserId: String): Boolean {
        val index = matchesState.indexOfFirst { it.id == matchId }
        if (index == -1) return false
        val match = matchesState[index]
        val caller = userProfileState.value
        if (!match.isHostedBy(caller.id, caller.name) && !caller.isManager) return false
        if (targetUserId == match.hostId) return false

        val targetMember = getMatchMembers(match).find { it.userId == targetUserId } ?: return false
        val origName = match.memberProfiles.find { it.userId == targetUserId }?.name
        val nextCount = (match.currentPlayers - 1).coerceAtLeast(1)
        val kicked = match.copy(
            currentPlayers = nextCount,
            status = if (match.status == "Đã hủy") "Đã hủy" else "Đang tìm người",
            participants = match.participants.filterNot {
                it.equals(targetMember.name, true) || (origName != null && it.equals(origName, true))
            },
            participantIds = match.participantIds.filterNot { it == targetUserId },
            memberProfiles = match.memberProfiles.filterNot { it.userId == targetUserId },
        )
        val updated = if (kicked.status == "Đã hủy") kicked else promoteWaitlistIfAny(kicked)
        matchesState[index] = updated
        dbHelper?.saveMatch(updated)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveMatchInCloud(updated)
        }
        addNotification(
            title = "Cập nhật phòng kèo '${match.title}'",
            message = "Chủ kèo đã điều chỉnh danh sách thành viên phòng chờ.",
            category = "Trận đấu",
            targetUserId = targetUserId,
        )
        return true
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

        // Cập nhật thật số trận đã đấu, điểm thưởng và độ uy tín sau trận
        val punctualityDelta = if (tags.any { it.contains("Đúng giờ", true) } || rating >= 4.0) 1 else 0
        persistCurrentUser(
            user.copy(
                matchesPlayed = user.matchesPlayed + 1,
                loyaltyPoints = user.loyaltyPoints + 15,
                punctualityRate = (user.punctualityRate + punctualityDelta).coerceAtMost(100),
            )
        )

        addNotification(
            title = "Hoàn tất & Đánh giá trận đấu (+15 điểm)",
            message = "Cảm ơn bạn đã đánh giá trận '${match.title}'! Hồ sơ trình độ của bạn đã được cập nhật.",
            category = "Trận đấu",
            targetUserId = user.id,
        )
        return true
    }

    // =========================================================================
    // MATCHMAKING PRO: URGENT FILL, BALANCER, APPROVAL, WAITLIST, POLL & SCORE
    // =========================================================================

    fun toggleMatchUrgent(matchId: String): Boolean {
        val idx = matchesState.indexOfFirst { it.id == matchId }
        if (idx == -1) return false
        val next = !matchesState[idx].isUrgent
        val updated = matchesState[idx].copy(isUrgent = next)
        matchesState[idx] = updated
        dbHelper?.saveMatch(updated)
        return next
    }

    fun requestJoinOrWaitlistMatch(matchId: String): Result<String> {
        val idx = matchesState.indexOfFirst { it.id == matchId }
        if (idx == -1) return Result.failure(IllegalArgumentException("Không tìm thấy phòng kèo."))
        val match = matchesState[idx]
        val user = userProfileState.value
        if (match.status == "Đã hủy") return Result.failure(IllegalStateException("Kèo này đã hủy."))
        if (match.isJoinedBy(user.id)) return Result.success("JOINED")
        findConflictingMatch(match, user.id)?.let { conflict ->
            return Result.failure(IllegalStateException("Trùng giờ với kèo '${conflict.title}' (${conflict.time})."))
        }

        if (match.isFull) {
            val nextWait = if (match.waitlistIds.contains(user.id)) match.waitlistIds else match.waitlistIds + user.id
            matchesState[idx] = match.copy(waitlistIds = nextWait)
            dbHelper?.saveMatch(matchesState[idx])
            return Result.success("WAITLISTED")
        }

        if (match.requiresApproval) {
            val reqMember = toMemberInfo(user, isHost = false)
            val nextIds = if (match.pendingRequestIds.contains(user.id)) match.pendingRequestIds else match.pendingRequestIds + user.id
            val nextMembers = if (match.pendingMembers.any { it.userId == user.id }) match.pendingMembers else match.pendingMembers + reqMember
            matchesState[idx] = match.copy(pendingRequestIds = nextIds, pendingMembers = nextMembers)
            dbHelper?.saveMatch(matchesState[idx])
            return Result.success("PENDING_APPROVAL")
        }

        return if (joinMatch(matchId)) Result.success("JOINED")
        else Result.failure(IllegalStateException("Không thể tham gia phòng kèo."))
    }

    fun approveMatchRequest(matchId: String, targetUserId: String): Boolean {
        val idx = matchesState.indexOfFirst { it.id == matchId }
        if (idx == -1) return false
        val match = matchesState[idx]
        val reqMember = match.pendingMembers.find { it.userId == targetUserId } ?: return false
        if (match.currentPlayers >= match.maxPlayers) return false
        val nextCount = match.currentPlayers + 1
        val updated = match.copy(
            currentPlayers = nextCount,
            status = if (nextCount >= match.maxPlayers) "Sắp diễn ra" else "Đang tìm người",
            participants = match.participants + reqMember.name,
            participantIds = match.participantIds + reqMember.userId,
            memberProfiles = match.memberProfiles + reqMember,
            pendingRequestIds = match.pendingRequestIds.filterNot { it == targetUserId },
            pendingMembers = match.pendingMembers.filterNot { it.userId == targetUserId },
        )
        matchesState[idx] = updated
        dbHelper?.saveMatch(updated)
        return true
    }

    fun rejectMatchRequest(matchId: String, targetUserId: String): Boolean {
        val idx = matchesState.indexOfFirst { it.id == matchId }
        if (idx == -1) return false
        val match = matchesState[idx]
        val updated = match.copy(
            pendingRequestIds = match.pendingRequestIds.filterNot { it == targetUserId },
            pendingMembers = match.pendingMembers.filterNot { it.userId == targetUserId },
        )
        matchesState[idx] = updated
        dbHelper?.saveMatch(updated)
        return true
    }

    /** Chia 2 đội cân sức nhất dựa trên điểm tổng hợp kỹ năng, chiều cao & sở trường công/thủ. */
    fun generateBalancedTeams(match: MatchItem): Pair<List<MatchMemberInfo>, List<MatchMemberInfo>> {
        val members = getMatchMembers(match)
        if (members.size < 2) return members to emptyList()
        val sorted = members.sortedByDescending { it.overallScore + (it.heightCm - 170) * 0.03 }
        val teamA = mutableListOf<MatchMemberInfo>()
        val teamB = mutableListOf<MatchMemberInfo>()
        sorted.forEachIndexed { index, m ->
            // Snake draft (0->A, 1->B, 2->B, 3->A...) giúp tổng lực 2 đội cân bằng nhất
            val round = index / 2
            val pickA = if (round % 2 == 0) index % 2 == 0 else index % 2 == 1
            if (pickA) teamA.add(m) else teamB.add(m)
        }
        return teamA to teamB
    }

    fun saveMatchSetScore(matchId: String, teamAScore: Int, teamBScore: Int): Boolean {
        val idx = matchesState.indexOfFirst { it.id == matchId }
        if (idx == -1) return false
        val match = matchesState[idx]
        val nextSet = com.example.badmintonbookingapp.model.MatchSetScore(
            setNumber = match.setScores.size + 1,
            teamAScore = teamAScore.coerceIn(0, 30),
            teamBScore = teamBScore.coerceIn(0, 30),
        )
        val updated = match.copy(setScores = match.setScores + nextSet)
        matchesState[idx] = updated
        dbHelper?.saveMatch(updated)
        sendMatchMessage(matchId, "Tỷ số Set ${nextSet.setNumber}: Đội A ${nextSet.teamAScore} - ${nextSet.teamBScore} Đội B")
        return true
    }

    fun createMatchPoll(matchId: String, question: String, options: List<String>): Boolean {
        val idx = matchesState.indexOfFirst { it.id == matchId }
        if (idx == -1 || question.isBlank() || options.size < 2) return false
        val poll = com.example.badmintonbookingapp.model.MatchPoll(
            question = question.trim(),
            options = options.mapIndexed { i, lbl ->
                com.example.badmintonbookingapp.model.MatchPollOption(id = "opt_$i", label = lbl.trim())
            }
        )
        val updated = matchesState[idx].copy(activePoll = poll)
        matchesState[idx] = updated
        dbHelper?.saveMatch(updated)
        return true
    }

    fun voteMatchPoll(matchId: String, optionId: String): Boolean {
        val idx = matchesState.indexOfFirst { it.id == matchId }
        if (idx == -1) return false
        val match = matchesState[idx]
        val poll = match.activePoll ?: return false
        val uid = userProfileState.value.id
        val nextOpts = poll.options.map { opt ->
            val cleaned = opt.voterIds.filterNot { it == uid }
            if (opt.id == optionId) opt.copy(voterIds = cleaned + uid) else opt.copy(voterIds = cleaned)
        }
        val updated = match.copy(activePoll = poll.copy(options = nextOpts))
        matchesState[idx] = updated
        dbHelper?.saveMatch(updated)
        return true
    }

    fun pinMatchMessage(matchId: String, text: String): Boolean {
        val idx = matchesState.indexOfFirst { it.id == matchId }
        if (idx == -1) return false
        val updated = matchesState[idx].copy(pinnedMessage = text.trim())
        matchesState[idx] = updated
        dbHelper?.saveMatch(updated)
        return true
    }

    fun toggleMessageReaction(matchId: String, messageId: String, reactionKey: String): Boolean {
        val idx = matchMessagesState.indexOfFirst { it.id == messageId && it.matchId == matchId }
        if (idx == -1) return false
        val msg = matchMessagesState[idx]
        val uid = userProfileState.value.id
        val nextMap = msg.reactions.toMutableMap()
        val curList = (nextMap[reactionKey] ?: emptyList()).toMutableList()
        if (curList.contains(uid)) curList.remove(uid) else curList.add(uid)
        if (curList.isEmpty()) nextMap.remove(reactionKey) else nextMap[reactionKey] = curList
        val updatedMsg = msg.copy(reactions = nextMap)
        matchMessagesState[idx] = updatedMsg
        dbHelper?.saveMatchMessage(updatedMsg, updatedMsg.createdAtMillis)
        return true
    }

    fun sendMatchImageMessage(matchId: String, imagePath: String, caption: String = ""): MatchMessage? {
        val sortOrd = nextSortOrder()
        val user = userProfileState.value
        val msg = MatchMessage(
            id = "msg_$sortOrd",
            matchId = matchId,
            senderId = user.id,
            senderName = user.name,
            message = caption.trim().ifBlank { "Đã gửi 1 hình ảnh" },
            timeText = BadmiDateUtils.currentTimeHm(),
            isMine = true,
            createdAtMillis = sortOrd,
            imageUri = imagePath,
        )
        matchMessagesState.add(msg)
        dbHelper?.saveMatchMessage(msg, sortOrd)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveMatchMessageInCloud(msg)
        }
        return msg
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

    fun isMatchPast(match: MatchItem, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (match.dateKey.isNotBlank()) {
            val endMs = BadmiDateUtils.bookingEndMillis(match.dateKey, match.time)
            if (endMs != null) return endMs <= nowMillis
        }
        return false
    }

    fun getAvailableMatches(): List<MatchItem> =
        matchesState.filter { !it.isFull && it.status != "Đã hủy" && !isMatchPast(it) }

    // =========================================================================
    // STATISTICS, MANAGER REVENUE DASHBOARD, VOUCHERS & LOYALTY REDEMPTION
    // =========================================================================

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

    fun getManagerDashboardSummary(courtIdFilter: String = "ALL", periodDays: Int = 0): ManagerDashboardSummary {
        val now = System.currentTimeMillis()
        val cutoffMillis = if (periodDays > 0) now - periodDays * 24L * 60L * 60L * 1000L else 0L
        val todayKey = BadmiDateUtils.todayKey()

        val scopedBookings = bookingsState.filter { bk ->
            val matchesCourt = courtIdFilter == "ALL" || bk.courtId == courtIdFilter
            val matchesPeriod = when {
                periodDays == 1 -> bk.dateKey == todayKey || bk.date.contains("Hôm nay", true)
                periodDays > 1 -> bk.createdAtMillis >= cutoffMillis
                else -> true
            }
            matchesCourt && matchesPeriod
        }

        val activeValid = scopedBookings.filter { it.status != "Đã hủy" }
        val nonRefundCanceled = scopedBookings.filter { it.paymentStatus == "Không hoàn tiền (hủy sát giờ)" }
        val bookingRev = activeValid.sumOf { it.totalPrice } + nonRefundCanceled.sumOf { it.paidAmount }

        val locks = slotLocksState.value.values.filter { info ->
            courtIdFilter == "ALL" || info.slotKey.startsWith("$courtIdFilter|")
        }

        return ManagerDashboardSummary(
            bookingRevenue = bookingRev,
            totalRevenue = bookingRev,
            upcomingBookingsCount = scopedBookings.count { it.status == "Sắp tới" },
            completedBookingsCount = scopedBookings.count { it.status == "Đã hoàn thành" },
            canceledBookingsCount = scopedBookings.count { it.status == "Đã hủy" },
            pendingPaymentConfirmCount = scopedBookings.count {
                it.status == "Sắp tới" && (it.paymentStatus == "Chờ xác nhận CK" || it.paymentStatus == "Chờ duyệt cọc 30%")
            },
            walkInLocksCount = locks.count { it.lockType == SlotLockType.WALK_IN },
            maintenanceLocksCount = locks.count { it.lockType == SlotLockType.MAINTENANCE },
            activeCourtsCount = courtsState.size,
            totalUsersCount = maxOf(usersState.size, cloudUsersCountState.value),
        )
    }

    fun getFilteredBookings(
        status: String = "Tất cả",
        query: String = "",
        includeAllUsers: Boolean = false,
        courtIdFilter: String = "ALL",
    ): List<BookingItem> {
        if (!includeAllUsers && !isLoggedIn()) return emptyList()
        val currentUser = userProfileState.value
        val showAll = includeAllUsers || currentUser.isSuperAdmin
        return bookingsState.filter { booking ->
            val matchesOwner = showAll || booking.userId == currentUser.id
            val matchesCourt = courtIdFilter == "ALL" || booking.courtId == courtIdFilter
            val matchesStatus = status == "Tất cả" || booking.status.equals(status, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                booking.courtName.contains(query, ignoreCase = true) ||
                booking.bookingCode.contains(query, ignoreCase = true) ||
                booking.courtNumber.contains(query, ignoreCase = true) ||
                booking.customerName.contains(query, ignoreCase = true)
            matchesOwner && matchesCourt && matchesStatus && matchesQuery
        }
    }

    // --- Vouchers, Promo Codes & Loyalty Points Exchange ---
    const val LOYALTY_REDEEM_POINTS_COST = 200

    fun getVouchers(): List<VoucherItem> = vouchersState

    fun redeemLoyaltyVoucher(): Result<VoucherItem> {
        val user = userProfileState.value
        if (user.loyaltyPoints < LOYALTY_REDEEM_POINTS_COST) {
            return Result.failure(
                IllegalStateException("Bạn cần tối thiểu $LOYALTY_REDEEM_POINTS_COST điểm để đổi ưu đãi (hiện có ${user.loyaltyPoints} điểm).")
            )
        }
        persistCurrentUser(user.copy(loyaltyPoints = user.loyaltyPoints - LOYALTY_REDEEM_POINTS_COST))

        val code = "DIEMTHUONG20K"
        val existingIdx = vouchersState.indexOfFirst { it.code == code }
        val redeemed = if (existingIdx != -1) {
            val cur = vouchersState[existingIdx]
            cur.copy(remainingUses = cur.remainingUses + 1)
        } else {
            VoucherItem(
                code = code,
                title = "Đổi 200 điểm thưởng: Giảm 20.000 đ đặt sân",
                discountText = "Đổi điểm 20K",
                discountAmount = 20000,
                minSpend = 100000,
                expiryDate = "31/12/2026",
                isSelected = false,
                scope = "BOOKING",
                remainingUses = 1,
            )
        }
        if (existingIdx != -1) vouchersState[existingIdx] = redeemed else vouchersState.add(0, redeemed)
        selectVoucher(code)
        dbHelper?.syncVouchers(vouchersState)
        if (BadmiFirebaseService.isAvailable) {
            BadmiFirebaseService.saveVoucherInCloud(redeemed)
        }
        addNotification(
            title = "Đổi điểm thưởng thành công!",
            message = "Bạn đã dùng $LOYALTY_REDEEM_POINTS_COST điểm đổi 1 lượt mã $code (-20.000 đ đặt sân).",
            category = "Khuyến mãi",
            targetUserId = user.id,
        )
        return Result.success(vouchersState.first { it.code == code })
    }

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

    fun getBestAvailableVoucher(amount: Int, targetScope: String = "BOOKING"): VoucherItem? {
        return vouchersState
            .filter { it.isValidFor(amount, targetScope) }
            .maxByOrNull { it.discountAmount }
    }

    fun calculateDiscount(code: String, amount: Int, targetScope: String = "BOOKING"): Int {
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
