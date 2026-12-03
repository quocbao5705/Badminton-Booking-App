package com.example.badmintonbookingapp.model

data class CourtServiceItem(
    val id: String,
    val name: String,
    val category: String = "Cho thuê", // "Cho thuê", "Bán tại sân", "Dịch vụ"
    val price: Int,
    val unit: String = "lượt",
    val subtitle: String = "",
    val imageRes: String = "",
    val isAvailable: Boolean = true,
)

data class Court(
    val id: String,
    val name: String,
    val tag: String,
    val address: String,
    val district: String,
    val distanceKm: Double,
    val rating: Double,
    val reviewCount: Int,
    val pricePerHour: Int,
    val peakPricePerHour: Int = pricePerHour + 20000,
    val weekendExtra: Int = 15000,
    val openingHours: String = "06:00 - 23:00",
    val totalCourts: Int = 8,
    val surfaceType: String = "Thảm tiêu chuẩn BWF",
    val amenities: List<String> = listOf("Bãi đỗ ô tô", "Máy lạnh", "Tắm nóng lạnh", "Căng vợt", "Wifi"),
    val isFavorite: Boolean = false,
    val imageUrl: String = "",
    val imageRes: String = "",
    val latitude: Double = 10.7985,
    val longitude: Double = 106.7055,
    val hasCoach: Boolean = false,
    val phoneNumber: String = "028 3899 1228",
    val ownerId: String = "user_admin",
    val description: String = "",
    val services: List<CourtServiceItem> = emptyList(),
    val bankBin: String = "970422",
    val bankName: String = "MBBank",
    val bankAccount: String = "1908190228",
    val bankOwner: String = "BADMISPOT PARTNER",
    val offPeakDiscountPercent: Int = 0, // Flash Sale giờ thấp điểm 11:00 - 16:00 (0..40%)
    val galleryImages: List<String> = emptyList(),
)

data class CourtReview(
    val id: String,
    val courtId: String,
    val authorId: String = "",
    val authorName: String,
    val rating: Double,
    val comment: String,
    val createdAt: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

enum class SlotLockType(val code: String, val label: String) {
    BOOKING("BOOKING", "Khách App"),
    WALK_IN("WALK_IN", "Khách vãng lai"),
    MAINTENANCE("MAINTENANCE", "Bảo trì");

    companion object {
        fun fromCode(code: String?): SlotLockType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BOOKING
    }
}

data class SlotLockInfo(
    val slotKey: String,
    val bookingId: String,
    val lockType: SlotLockType = SlotLockType.BOOKING,
    val note: String = "",
)

data class TimeSlot(
    val time: String,
    val courtName: String = "Sân 01",
    val isBooked: Boolean = false,
    val isSelected: Boolean = false,
    val price: Int = 120000,
    val isPast: Boolean = false,
    val priceTierLabel: String = "Tiêu chuẩn",
    val lockType: SlotLockType? = null,
    val lockNote: String = "",
    val lockedBookingId: String? = null,
) {
    val isAvailable: Boolean get() = !isBooked && !isPast
    val startHour: Int get() = time.substringBefore(":").trim().toIntOrNull() ?: 6
}

data class BookingDraft(
    val courtId: String = "court_1",
    val courtName: String = "",
    val courtNumber: String = "Sân 01",
    val address: String = "",
    val dateLabel: String = "",
    val dateKey: String = "",
    val selectedSlots: List<String> = emptyList(),
    val rawAmount: Int = 0,
    val serviceQuantities: Map<String, Int> = emptyMap(),
    val serviceNotes: Map<String, String> = emptyMap(), // VD: Size giày 41, căng vợt 10.5kg, Size L
    val addOnAmount: Int = 0,
    val repeatWeeks: Int = 1,
    val playerNote: String = "",
    val discountAmount: Int = 0,
    val voucherCode: String? = null,
    val finalAmount: Int = 0,
) {
    val grossAmount: Int get() = (rawAmount + addOnAmount) * repeatWeeks.coerceAtLeast(1)
    val depositAmount: Int get() = if (finalAmount <= 0) 0 else ((finalAmount * 30) / 100).coerceAtLeast(10000).coerceAtMost(finalAmount)
}

/**
 * Mục đích của một lần thanh toán đặt sân.
 * Thay chuỗi truyền tay bằng enum giữa thanh toán đủ 100% ("booking") và đặt cọc 30% ("deposit").
 */
enum class PaymentPurpose(val routeValue: String) {
    COURT_BOOKING("booking"),
    DEPOSIT_30("deposit");

    companion object {
        fun fromRoute(value: String?): PaymentPurpose =
            entries.firstOrNull { it.routeValue == value } ?: COURT_BOOKING
    }
}

/** Kết quả áp dụng chính sách hủy lịch "hủy trước 4 tiếng được hoàn 100%". */
enum class CancelPolicy {
    /** Còn từ 4 tiếng trở lên trước giờ chơi: hoàn 100%. */
    FULL_REFUND,
    /** Còn dưới 4 tiếng: vẫn được hủy để nhả sân nhưng không hoàn tiền. */
    NO_REFUND,
    /** Đã tới giờ chơi hoặc lịch không còn ở trạng thái "Sắp tới": không cho hủy. */
    NOT_ALLOWED,
}

data class MatchMemberInfo(
    val userId: String,
    val name: String,
    val nickname: String = "",
    val avatarUri: String = "",
    val heightCm: Int = 172,
    val skillLevel: String = "Trung bình",
    val handedness: String = "Tay phải",
    val playStyle: String = "Công thủ toàn diện",
    val strengths: String = "Đánh đều tay, di chuyển linh hoạt",
    val weaknesses: String = "Trái tay cuối sân đang rèn thêm",
    val racketModel: String = "Yonex Astrox",
    val bio: String = "",
    val matchesPlayed: Int = 12,
    val punctualityRate: Int = 96,
    val phone: String = "",
    val isHost: Boolean = false,
    val skillSmash: Int = 7,
    val skillDefense: Int = 7,
    val skillNet: Int = 7,
    val skillFootwork: Int = 7,
    val skillStamina: Int = 7,
) {
    val displayName: String get() = if (nickname.isNotBlank()) nickname else name
    val overallScore: Double get() = (skillSmash + skillDefense + skillNet + skillFootwork + skillStamina) / 5.0
}

data class MatchPollOption(
    val id: String,
    val label: String,
    val voterIds: List<String> = emptyList(),
)

data class MatchPoll(
    val question: String,
    val options: List<MatchPollOption> = emptyList(),
)

data class MatchSetScore(
    val setNumber: Int,
    val teamAScore: Int,
    val teamBScore: Int,
)

data class MatchItem(
    val id: String,
    val title: String,
    val courtId: String = "",
    val courtName: String,
    val address: String,
    val date: String,
    val dateKey: String = "",
    val time: String,
    val format: String = "Đánh đôi",
    val skillLevel: String = "Trung bình+",
    val currentPlayers: Int = 3,
    val maxPlayers: Int = 4,
    val feePerPlayer: Int = 45000,
    val hostId: String = "seed_host",
    val hostName: String = "Minh Tuấn",
    val hostAvatar: String = "",
    val description: String = "Tìm bạn đánh giao lưu vui vẻ, rèn thể lực sau giờ làm.",
    val status: String = "Đang tìm người", // Đang tìm người, Sắp diễn ra, Đã hoàn tất, Đã hủy
    val isUserJoined: Boolean = false,
    val participants: List<String> = listOf("Minh Tuấn (Chủ kèo)", "Duy Nam", "Hoàng Hải"),
    val participantIds: List<String> = emptyList(),
    val memberProfiles: List<MatchMemberInfo> = emptyList(),
    val ratedByUserIds: List<String> = emptyList(),
    val linkedBookingId: String = "",
    val startEpochMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isUrgent: Boolean = false,
    val requiresApproval: Boolean = false,
    val pendingRequestIds: List<String> = emptyList(),
    val pendingMembers: List<MatchMemberInfo> = emptyList(),
    val waitlistIds: List<String> = emptyList(),
    val pinnedMessage: String = "",
    val setScores: List<MatchSetScore> = emptyList(),
    val activePoll: MatchPoll? = null,
) {
    val isFull: Boolean get() = currentPlayers >= maxPlayers
    val availableSlots: Int get() = (maxPlayers - currentPlayers).coerceAtLeast(0)
    val hasVerifiedCourtBooking: Boolean get() = linkedBookingId.isNotBlank()
    fun isJoinedBy(userId: String): Boolean =
        if (participantIds.isNotEmpty()) participantIds.contains(userId) else isUserJoined
    fun isHostedBy(userId: String, userName: String): Boolean =
        if (hostId.isNotBlank()) hostId == userId else hostName.equals(userName, ignoreCase = true)
    fun hasBeenRatedBy(userId: String): Boolean = ratedByUserIds.contains(userId)
}

data class MatchMessage(
    val id: String,
    val matchId: String,
    val senderId: String = "",
    val senderName: String,
    val message: String,
    val timeText: String,
    val isMine: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val imageUri: String = "",
    val reactions: Map<String, List<String>> = emptyMap(),
) {
    fun isSentBy(userId: String): Boolean =
        if (senderId.isNotBlank()) senderId == userId else isMine
}

data class BookingItem(
    val id: String,
    val userId: String = "user_1",
    val bookingCode: String,
    val courtName: String,
    val courtNumber: String,
    val address: String,
    val date: String,
    val timeSlot: String,
    val durationHours: Int,
    val totalPrice: Int,
    val paidAmount: Int = totalPrice,
    val status: String, // "Sắp tới", "Đã hoàn thành", "Đã hủy"
    val qrCode: String = "BADMI-QR-8823",
    val courtId: String = "court_1",
    val dateKey: String = "",
    val selectedSlotTimes: List<String> = emptyList(),
    val paymentMethod: String = "VietQR 24/7",
    val paymentStatus: String = "Đã thanh toán",
    val voucherCode: String? = null,
    val discountAmount: Int = 0,
    val cancelReason: String = "",
    val extrasSummary: String = "",
    val playerNote: String = "",
    val checkedInAt: String = "",
    val customerName: String = "Minh",
    val customerPhone: String = "0908 190 228",
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val canBeCanceled: Boolean get() = status == "Sắp tới"
    val remainingAtCounter: Int get() = (totalPrice - paidAmount).coerceAtLeast(0)
}

data class VoucherItem(
    val code: String,
    val title: String,
    val discountText: String,
    val discountAmount: Int,
    val minSpend: Int,
    val expiryDate: String,
    val isSelected: Boolean = false,
    val scope: String = "ALL", // "ALL", "BOOKING"
    val remainingUses: Int = 3,
) {
    fun isNotExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (expiryDate.isBlank()) return true
        return runCatching {
            val fmt = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).apply { isLenient = false }
            val parsed = fmt.parse(expiryDate.trim()) ?: return true
            val cal = java.util.Calendar.getInstance().apply {
                time = parsed
                set(java.util.Calendar.HOUR_OF_DAY, 23)
                set(java.util.Calendar.MINUTE, 59)
                set(java.util.Calendar.SECOND, 59)
                set(java.util.Calendar.MILLISECOND, 999)
            }
            cal.timeInMillis >= nowMillis
        }.getOrDefault(true)
    }

    fun isValidFor(amount: Int, targetScope: String = "ALL", nowMillis: Long = System.currentTimeMillis()): Boolean {
        val scopeMatches = scope == "ALL" || targetScope == "ALL" || scope.equals(targetScope, ignoreCase = true)
        return remainingUses > 0 && amount >= minSpend && scopeMatches && isNotExpired(nowMillis)
    }
}

data class NotificationItem(
    val id: String,
    val userId: String = "", // "" = broadcast to all users, otherwise targeted
    val title: String,
    val message: String,
    val timeAgo: String,
    val category: String, // "Lịch đặt", "Trận đấu", "Khuyến mãi", "Hệ thống"
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class UserProfile(
    val id: String = "user_1",
    val name: String = "Minh",
    val nickname: String = "Minh Smash",
    val avatarUri: String = "preset:emerald",
    val heightCm: Int = 174,
    val phone: String = "0908 190 228",
    val email: String = "minh.badmi@gmail.com",
    val role: String = "PLAYER", // "PLAYER" or "MANAGER"
    val managedCourtId: String = "", // "" = player, "ALL" = super admin, "court_1".."court_10" = specific partner owner
    val skillLevel: String = "Trung bình khá (B+)",
    val matchesPlayed: Int = 24,
    val hoursPlayed: Int = 48,
    val punctualityRate: Int = 96,
    val handedness: String = "Tay phải",
    val playStyle: String = "Thiên Công (Đập cầu)",
    val strengths: String = "Đập cầu uy lực, Chạy bao sân bền, Bắt lưới nhanh",
    val weaknesses: String = "Trái tay cuối sân còn yếu, Đôi lúc lỗi giao cầu ngắn",
    val racketModel: String = "Yonex Astrox 88D Pro",
    val bio: String = "Thích đánh đôi giao lưu sau giờ làm khu Bình Thạnh & Quận 1.",
    val address: String = "182 Bạch Đằng, P.24, Bình Thạnh, TP.HCM",
    val loyaltyPoints: Int = 240,
    val favoriteCourtIds: List<String> = emptyList(),
    val isEmailVerified: Boolean = false,
    val authProvider: String = "email", // "google", "email", "demo_phone"
    val skillSmash: Int = 8,
    val skillDefense: Int = 7,
    val skillNet: Int = 8,
    val skillFootwork: Int = 7,
    val skillStamina: Int = 8,
    val stringType: String = "Yonex BG65",
    val stringTensionKg: Double = 10.5,
    val lastStrungDate: String = "15/11/2026",
    val buddyUserIds: List<String> = emptyList(),
) {
    val isManager: Boolean get() = role.equals("MANAGER", ignoreCase = true)
    val isSuperAdmin: Boolean get() = isManager && (managedCourtId.isBlank() || managedCourtId.equals("ALL", ignoreCase = true))
    val displayName: String get() = if (nickname.isNotBlank()) nickname else name
}

data class CourtFilterCriteria(
    val query: String = "",
    val district: String = "Tất cả",
    val maxPrice: Int = 500000,
    val maxDistanceKm: Double = 25.0,
    val isFavoriteOnly: Boolean = false,
    val surfaceType: String = "Tất cả",
    val requiredAmenities: Set<String> = emptySet(),
    val availableTonightOnly: Boolean = false,
    val hasRentalServiceOnly: Boolean = false,
    val sortBy: CourtSortOption = CourtSortOption.DISTANCE,
)

enum class CourtSortOption {
    DISTANCE,
    RATING,
    PRICE_LOW_TO_HIGH,
    PRICE_HIGH_TO_LOW,
    POPULARITY
}

data class MatchFilterCriteria(
    val query: String = "",
    val format: String = "Tất cả",
    val skillLevel: String = "Tất cả",
)

data class MatchRating(
    val matchId: String,
    val userId: String = "",
    val rating: Double,
    val comment: String,
    val courtRating: Double = 5.0,
    val hostRating: Double = 5.0,
    val tags: List<String> = emptyList(),
)

data class UserStatsSummary(
    val totalMatchesPlayed: Int,
    val totalBookings: Int,
    val totalSpent: Int,
    val favoriteCourtsCount: Int,
    val punctualityRate: Int,
)

data class ManagerDashboardSummary(
    val bookingRevenue: Int,
    val totalRevenue: Int,
    val upcomingBookingsCount: Int,
    val completedBookingsCount: Int,
    val canceledBookingsCount: Int,
    val pendingPaymentConfirmCount: Int,
    val walkInLocksCount: Int,
    val maintenanceLocksCount: Int,
    val activeCourtsCount: Int,
    val totalUsersCount: Int,
)

data class AppSettings(
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val darkModeEnabled: Boolean = false,
    val demoInspectorEnabled: Boolean = false,
    val isLoggedIn: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val currentUserId: String = "user_1",
)
