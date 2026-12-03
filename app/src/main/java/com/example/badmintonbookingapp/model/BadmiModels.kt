package com.example.badmintonbookingapp.model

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

data class TimeSlot(
    val time: String,
    val courtName: String = "Sân 01",
    val isBooked: Boolean = false,
    val isSelected: Boolean = false,
    val price: Int = 120000,
    val isPast: Boolean = false,
    val priceTierLabel: String = "Tiêu chuẩn",
) {
    val isAvailable: Boolean get() = !isBooked && !isPast
}

data class BookingAddOnOption(
    val id: String,
    val name: String,
    val subtitle: String,
    val price: Int,
)

data class BookingDraft(
    val courtId: String = "court_1",
    val courtName: String = "",
    val courtNumber: String = "Sân 01",
    val address: String = "",
    val dateLabel: String = "",
    val dateKey: String = "",
    val selectedSlots: List<String> = emptyList(),
    val rawAmount: Int = 0,
    val addOnIds: Set<String> = emptySet(),
    val addOnAmount: Int = 0,
    val playerNote: String = "",
    val discountAmount: Int = 0,
    val voucherCode: String? = null,
    val finalAmount: Int = 0,
) {
    val grossAmount: Int get() = rawAmount + addOnAmount
}

/**
 * Mục đích của một lần thanh toán. Thay cho chuỗi "booking" / "shop" truyền tay trước đây
 * để trình biên dịch bắt lỗi gõ sai. [routeValue] giữ nguyên giá trị cũ nên route không đổi.
 */
enum class PaymentPurpose(val routeValue: String) {
    COURT_BOOKING("booking"),
    SHOP_ORDER("shop");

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

data class MatchItem(
    val id: String,
    val title: String,
    val courtName: String,
    val address: String,
    val date: String,
    val time: String,
    val format: String = "Đánh đôi",
    val skillLevel: String = "Trung bình+",
    val currentPlayers: Int = 3,
    val maxPlayers: Int = 4,
    val feePerPlayer: Int = 45000,
    val hostId: String = "seed_host",
    val hostName: String = "Minh Tuấn",
    val hostAvatar: String = "",
    val description: String = "Tìm 1 bạn đánh đôi trình trung bình giao lưu vui vẻ, sau giờ làm xả stress.",
    val status: String = "Đang tìm người", // Đang tìm người, Sắp diễn ra, Đã hoàn tất, Đã hủy
    val isUserJoined: Boolean = false,
    val participants: List<String> = listOf("Minh Tuấn (Chủ kèo)", "Duy Nam", "Hoàng Hải"),
    val participantIds: List<String> = emptyList(),
    val ratedByUserIds: List<String> = emptyList(),
    val startEpochMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val isFull: Boolean get() = currentPlayers >= maxPlayers
    val availableSlots: Int get() = (maxPlayers - currentPlayers).coerceAtLeast(0)
    fun isJoinedBy(userId: String): Boolean =
        if (participantIds.isNotEmpty()) participantIds.contains(userId) else isUserJoined
    fun isHostedBy(userId: String, userName: String): Boolean =
        (hostId.isNotBlank() && hostId == userId) || hostName.equals(userName, ignoreCase = true)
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
) {
    fun isSentBy(userId: String): Boolean =
        if (senderId.isNotBlank()) senderId == userId else isMine
}

data class ProductItem(
    val id: String,
    val name: String,
    val category: String,
    val price: Int,
    val originalPrice: Int,
    val rating: Double,
    val soldCount: Int,
    val badge: String = "Bán chạy",
    val weightGrip: String = "4U/G5",
    val balancePoint: String = "Nặng đầu (Head Heavy)",
    val tension: String = "20 - 28 lbs",
    val description: String = "Dòng vợt tấn công linh hoạt, trợ lực tốt cho các pha đập cầu nhanh và chuẩn xác.",
    val imageRes: String = "",
    val stockCount: Int = 50,
) {
    val discountPercent: Int
        get() = if (originalPrice > price) {
            (((originalPrice - price).toDouble() / originalPrice) * 100).toInt()
        } else 0
}

data class CartItem(
    val product: ProductItem,
    val quantity: Int = 1,
    val selectedWeight: String = "4U/G5",
) {
    val itemTotalPrice: Int get() = product.price * quantity
}

data class OrderItem(
    val id: String,
    val userId: String = "user_1",
    val orderCode: String,
    val itemsSummary: String,
    val totalItems: Int,
    val subtotal: Int,
    val shippingFee: Int,
    val discountAmount: Int,
    val totalPrice: Int,
    val paymentMethod: String,
    val shippingAddress: String,
    val receiverName: String,
    val receiverPhone: String,
    val status: String = "Đang chuẩn bị hàng", // Đang chuẩn bị hàng, Đang giao hàng, Đã giao hàng, Đã hủy
    val createdAt: String = "Vừa xong",
    val voucherCode: String? = null,
    val cancelReason: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val canBeCanceled: Boolean get() = status == "Đang chuẩn bị hàng"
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
    val status: String, // "Sắp tới", "Đã hoàn thành", "Đã hủy"
    val qrCode: String = "BADMI-QR-8823",
    val courtId: String = "court_1",
    val dateKey: String = "",
    val paymentMethod: String = "VietQR 24/7",
    val paymentStatus: String = "Đã thanh toán", // "Chờ xác nhận chuyển khoản", "Đã thanh toán", "Chờ thu tại sân", "Đã hoàn tiền 100%", "Đã hủy giữ chỗ"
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
}

data class VoucherItem(
    val code: String,
    val title: String,
    val discountText: String,
    val discountAmount: Int,
    val minSpend: Int,
    val expiryDate: String,
    val isSelected: Boolean = false,
    val scope: String = "ALL", // "ALL", "BOOKING", "SHOP"
    val remainingUses: Int = 3,
) {
    fun isValidFor(amount: Int, targetScope: String = "ALL"): Boolean {
        val scopeMatches = scope == "ALL" || targetScope == "ALL" || scope.equals(targetScope, ignoreCase = true)
        return remainingUses > 0 && amount >= minSpend && scopeMatches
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
    val phone: String = "0908 190 228",
    val email: String = "minh.badmi@gmail.com",
    val role: String = "PLAYER", // "PLAYER" or "MANAGER"
    val skillLevel: String = "Trung bình khá (B+)",
    val matchesPlayed: Int = 24,
    val hoursPlayed: Int = 48,
    val punctualityRate: Int = 96,
    val handedness: String = "Tay phải",
    val playStyle: String = "Tấn công / Công thủ toàn diện",
    val address: String = "182 Bạch Đằng, P.24, Bình Thạnh, TP.HCM",
    val loyaltyPoints: Int = 240,
    val favoriteCourtIds: List<String> = emptyList(),
    val isEmailVerified: Boolean = false,
    val authProvider: String = "email", // "google", "email", "demo_phone"
) {
    val isManager: Boolean get() = role.equals("MANAGER", ignoreCase = true)
}

data class CourtFilterCriteria(
    val query: String = "",
    val district: String = "Tất cả",
    val maxPrice: Int = 500000,
    val maxDistanceKm: Double = 25.0,
    val isFavoriteOnly: Boolean = false,
    val surfaceType: String = "Tất cả",
    val requiredAmenities: Set<String> = emptySet(),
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
    val shopRevenue: Int,
    val totalRevenue: Int,
    val upcomingBookingsCount: Int,
    val completedBookingsCount: Int,
    val canceledBookingsCount: Int,
    val pendingPaymentConfirmCount: Int,
    val pendingOrdersCount: Int,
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
