package com.example.badmintonbookingapp.data

import android.content.Context
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtReview
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.model.MatchMessage
import com.example.badmintonbookingapp.model.MatchRating
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.OrderItem
import com.example.badmintonbookingapp.model.UserProfile
import com.example.badmintonbookingapp.model.VoucherItem
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Multi-user Cloud Backend powered by Firebase Authentication (Google/Gmail + Email/Password)
 * and Cloud Firestore (real-time listeners + atomic transactions for slot locking & matchmaking).
 *
 * Activates automatically whenever `app/google-services.json` is present.
 * Gracefully reports `isAvailable = false` if Firebase hasn't been configured yet so the app
 * never crashes and seamlessly uses local cache until Firebase is connected.
 */
object BadmiFirebaseService {

    private var auth: FirebaseAuth? = null
    private var firestore: FirebaseFirestore? = null
    private val listeners = mutableListOf<ListenerRegistration>()

    @Volatile
    var isAvailable: Boolean = false
        private set

    private const val COL_USERS = "users"
    private const val COL_COURTS = "courts"
    private const val COL_COURT_REVIEWS = "court_reviews"
    private const val COL_BOOKED_SLOTS = "booked_slots"
    private const val COL_BOOKINGS = "bookings"
    private const val COL_ORDERS = "orders"
    private const val COL_MATCHES = "matches"
    private const val COL_MATCH_MESSAGES = "match_messages"
    private const val COL_MATCH_RATINGS = "match_ratings"
    private const val COL_VOUCHERS = "vouchers"
    private const val COL_NOTIFICATIONS = "notifications"
    private const val COL_EMAIL_OTPS = "email_otps"

    fun init(context: Context): Boolean {
        if (isAvailable) return true
        return runCatching {
            val app = FirebaseApp.getApps(context).firstOrNull()
                ?: FirebaseApp.initializeApp(context)
            if (app == null) {
                isAvailable = false
                return false
            }
            val firebaseAuth = FirebaseAuth.getInstance(app)
            val db = FirebaseFirestore.getInstance(app).apply {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            }
            auth = firebaseAuth
            firestore = db
            isAvailable = true
            true
        }.getOrElse {
            isAvailable = false
            false
        }
    }

    fun getCurrentFirebaseUser(): FirebaseUser? = auth?.currentUser

    fun sanitizeDocId(raw: String): String =
        raw.replace("/", "_").replace("|", "__").replace(" ", "_")

    // =========================================================================
    // AUTHENTICATION (GMAIL / GOOGLE SIGN-IN + EMAIL/PASSWORD + VERIFICATION)
    // =========================================================================

    suspend fun signInWithGoogleIdToken(idToken: String): Result<UserProfile> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase chưa được cấu hình (thiếu google-services.json)."))
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = firebaseAuth.signInWithCredential(credential).await()
            val fbUser = authResult.user ?: return Result.failure(IllegalStateException("Không lấy được thông tin tài khoản Google."))
            val profile = fetchOrCreateUserProfile(fbUser, authProvider = "google")
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirebaseAuthError(e)))
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase chưa được cấu hình."))
        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val fbUser = authResult.user ?: return Result.failure(IllegalStateException("Đăng nhập thất bại."))
            val profile = fetchOrCreateUserProfile(fbUser, authProvider = "email")
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirebaseAuthError(e)))
        }
    }

    suspend fun registerWithEmail(
        fullName: String,
        email: String,
        phone: String,
        password: String,
    ): Result<UserProfile> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase chưa được cấu hình."))
        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val fbUser = authResult.user ?: return Result.failure(IllegalStateException("Không thể tạo tài khoản."))

            val profileUpdate = UserProfileChangeRequest.Builder()
                .setDisplayName(fullName.trim())
                .build()
            runCatching { fbUser.updateProfile(profileUpdate).await() }

            val isAdmin = email.trim().equals("admin@badmispot.vn", ignoreCase = true)
            val newProfile = UserProfile(
                id = fbUser.uid,
                name = fullName.trim(),
                phone = phone.trim().ifBlank { "Chưa cập nhật" },
                email = email.trim(),
                role = if (isAdmin) "MANAGER" else "PLAYER",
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
            saveUserProfile(newProfile)
            Result.success(newProfile)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirebaseAuthError(e)))
        }
    }

    suspend fun issueEmailOtp(uid: String, email: String): Result<String> {
        val code = (100000..999999).random().toString()
        val db = firestore ?: return Result.success(code)
        return try {
            val expiresAt = System.currentTimeMillis() + 5 * 60 * 1000L
            db.collection(COL_EMAIL_OTPS).document(uid).set(
                hashMapOf(
                    "uid" to uid,
                    "email" to email,
                    "code" to code,
                    "expiresAtMillis" to expiresAt,
                    "verified" to false,
                    "createdAtMillis" to System.currentTimeMillis(),
                )
            ).await()
            Result.success(code)
        } catch (e: Exception) {
            // Still return generated code so offline/cache fallback works seamlessly
            Result.success(code)
        }
    }

    suspend fun verifyEmailOtp(uid: String, inputCode: String, fallbackCode: String): Result<Boolean> {
        val clean = inputCode.trim()
        if (clean.length != 6 || !clean.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Mã OTP phải gồm đúng 6 chữ số."))
        }
        val db = firestore
        if (db != null) {
            val snap = runCatching { db.collection(COL_EMAIL_OTPS).document(uid).get().await() }.getOrNull()
            if (snap != null && snap.exists()) {
                val expected = snap.getString("code") ?: fallbackCode
                val expiresAt = (snap.getLong("expiresAtMillis") ?: Long.MAX_VALUE)
                if (System.currentTimeMillis() > expiresAt) {
                    return Result.failure(IllegalStateException("Mã OTP đã hết hạn (5 phút). Vui lòng bấm gửi lại mã mới."))
                }
                if (clean != expected) {
                    return Result.failure(IllegalArgumentException("Mã OTP chưa chính xác. Vui lòng kiểm tra lại."))
                }
                runCatching {
                    db.collection(COL_EMAIL_OTPS).document(uid).set(mapOf("verified" to true), SetOptions.merge()).await()
                    db.collection(COL_USERS).document(uid).set(mapOf("isEmailVerified" to true), SetOptions.merge()).await()
                }
                return Result.success(true)
            }
        }
        return if (clean == fallbackCode) {
            Result.success(true)
        } else {
            Result.failure(IllegalArgumentException("Mã OTP chưa chính xác."))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase chưa được cấu hình."))
        return try {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirebaseAuthError(e)))
        }
    }

    fun signOut() {
        runCatching { auth?.signOut() }
    }

    suspend fun fetchOrCreateUserProfile(fbUser: FirebaseUser, authProvider: String = "google"): UserProfile {
        val db = firestore
        val uid = fbUser.uid
        if (db != null) {
            val snap = runCatching { db.collection(COL_USERS).document(uid).get().await() }.getOrNull()
            if (snap != null && snap.exists()) {
                val data = snap.data ?: emptyMap()
                return mapToUserProfile(uid, data).copy(
                    isEmailVerified = fbUser.isEmailVerified || (data["isEmailVerified"] as? Boolean == true),
                    email = fbUser.email ?: (data["email"] as? String ?: ""),
                )
            }
        }
        val email = fbUser.email.orEmpty()
        val isAdmin = email.equals("admin@badmispot.vn", ignoreCase = true)
        val created = UserProfile(
            id = uid,
            name = fbUser.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@").ifBlank { "Người chơi" },
            phone = fbUser.phoneNumber?.takeIf { it.isNotBlank() } ?: "Chưa cập nhật",
            email = email,
            role = if (isAdmin) "MANAGER" else "PLAYER",
            skillLevel = "Trung bình",
            matchesPlayed = 0,
            hoursPlayed = 0,
            punctualityRate = 100,
            handedness = "Tay phải",
            playStyle = "Công thủ toàn diện",
            address = "TP. Hồ Chí Minh",
            loyaltyPoints = 50,
            favoriteCourtIds = emptyList(),
            isEmailVerified = fbUser.isEmailVerified,
            authProvider = authProvider,
        )
        saveUserProfile(created)
        return created
    }

    fun saveUserProfile(user: UserProfile) {
        val db = firestore ?: return
        val data = hashMapOf(
            "id" to user.id,
            "name" to user.name,
            "phone" to user.phone,
            "email" to user.email,
            "role" to user.role,
            "skillLevel" to user.skillLevel,
            "matchesPlayed" to user.matchesPlayed,
            "hoursPlayed" to user.hoursPlayed,
            "punctualityRate" to user.punctualityRate,
            "handedness" to user.handedness,
            "playStyle" to user.playStyle,
            "address" to user.address,
            "loyaltyPoints" to user.loyaltyPoints,
            "favoriteCourtIds" to user.favoriteCourtIds,
            "isEmailVerified" to user.isEmailVerified,
            "authProvider" to user.authProvider,
        )
        db.collection(COL_USERS).document(user.id).set(data, SetOptions.merge())
    }

    // =========================================================================
    // INITIAL CLOUD SEED & REALTIME SNAPSHOT LISTENERS
    // =========================================================================

    fun ensureCloudSeedIfEmpty() {
        val db = firestore ?: return
        db.collection(COL_COURTS).limit(1).get().addOnSuccessListener { snap ->
            if (snap.isEmpty) {
                val batch = db.batch()
                BadmiSeedData.initialCourts.forEach { court ->
                    batch.set(db.collection(COL_COURTS).document(court.id), courtToMap(court))
                }
                BadmiSeedData.initialReviews.forEach { rev ->
                    batch.set(db.collection(COL_COURT_REVIEWS).document(rev.id), reviewToMap(rev))
                }
                BadmiSeedData.initialMatches.forEach { match ->
                    batch.set(db.collection(COL_MATCHES).document(match.id), matchToMap(match))
                }
                BadmiSeedData.initialMatchMessages.forEach { msg ->
                    batch.set(db.collection(COL_MATCH_MESSAGES).document(msg.id), matchMessageToMap(msg))
                }
                BadmiSeedData.initialVouchers.forEach { v ->
                    batch.set(db.collection(COL_VOUCHERS).document(v.code), voucherToMap(v))
                }
                batch.commit()
            }
        }
    }

    fun startRealtimeSync(
        currentUserId: String,
        isManager: Boolean,
        onCourtsUpdated: (List<Court>) -> Unit,
        onReviewsUpdated: (List<CourtReview>) -> Unit,
        onBookedSlotsUpdated: (Map<String, String>) -> Unit,
        onBookingsUpdated: (List<BookingItem>) -> Unit,
        onOrdersUpdated: (List<OrderItem>) -> Unit,
        onMatchesUpdated: (List<MatchItem>) -> Unit,
        onMatchMessagesUpdated: (List<MatchMessage>) -> Unit,
        onVouchersUpdated: (List<VoucherItem>) -> Unit,
        onNotificationsUpdated: (List<NotificationItem>) -> Unit,
        onUsersCountUpdated: (Int) -> Unit,
    ) {
        val db = firestore ?: return
        stopRealtimeSync()
        val isSignedInFirebase = auth?.currentUser != null
        if (isSignedInFirebase) {
            ensureCloudSeedIfEmpty()
        }

        listeners += db.collection(COL_COURTS)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || snap.isEmpty) return@addSnapshotListener
                onCourtsUpdated(snap.documents.mapNotNull { doc -> doc.data?.let { mapToCourt(doc.id, it) } })
            }

        listeners += db.collection(COL_COURT_REVIEWS)
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                onReviewsUpdated(snap.documents.mapNotNull { doc -> doc.data?.let { mapToReview(doc.id, it) } })
            }

        listeners += db.collection(COL_BOOKED_SLOTS)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val map = mutableMapOf<String, String>()
                snap.documents.forEach { doc ->
                    val slotKey = doc.getString("slotKey")
                    val bookingId = doc.getString("bookingId")
                    if (!slotKey.isNullOrBlank() && !bookingId.isNullOrBlank()) {
                        map[slotKey] = bookingId
                    }
                }
                onBookedSlotsUpdated(map)
            }

        listeners += db.collection(COL_VOUCHERS)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || snap.isEmpty) return@addSnapshotListener
                onVouchersUpdated(snap.documents.mapNotNull { doc -> doc.data?.let { mapToVoucher(doc.id, it) } })
            }

        // Protected collections require Firebase Auth sign-in
        if (!isSignedInFirebase) return

        val bookingsQuery = if (isManager) {
            db.collection(COL_BOOKINGS).orderBy("createdAtMillis", Query.Direction.DESCENDING)
        } else {
            db.collection(COL_BOOKINGS).whereEqualTo("userId", currentUserId)
        }
        listeners += bookingsQuery.addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            val list = snap.documents
                .mapNotNull { doc -> doc.data?.let { mapToBooking(doc.id, it) } }
                .sortedByDescending { it.createdAtMillis }
            onBookingsUpdated(list)
        }

        val ordersQuery = if (isManager) {
            db.collection(COL_ORDERS).orderBy("createdAtMillis", Query.Direction.DESCENDING)
        } else {
            db.collection(COL_ORDERS).whereEqualTo("userId", currentUserId)
        }
        listeners += ordersQuery.addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            val list = snap.documents
                .mapNotNull { doc -> doc.data?.let { mapToOrder(doc.id, it) } }
                .sortedByDescending { it.createdAtMillis }
            onOrdersUpdated(list)
        }

        listeners += db.collection(COL_MATCHES)
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                onMatchesUpdated(snap.documents.mapNotNull { doc -> doc.data?.let { mapToMatch(doc.id, it) } })
            }

        listeners += db.collection(COL_MATCH_MESSAGES)
            .orderBy("createdAtMillis", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                onMatchMessagesUpdated(snap.documents.mapNotNull { doc -> doc.data?.let { mapToMatchMessage(doc.id, it) } })
            }

        val notifQuery = if (isManager) {
            db.collection(COL_NOTIFICATIONS).orderBy("createdAtMillis", Query.Direction.DESCENDING)
        } else {
            db.collection(COL_NOTIFICATIONS).whereIn("userId", listOf("", currentUserId))
        }
        listeners += notifQuery.addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            val list = snap.documents
                .mapNotNull { doc -> doc.data?.let { mapToNotification(doc.id, it) } }
                .sortedByDescending { it.createdAtMillis }
            onNotificationsUpdated(list)
        }

        if (isManager) {
            listeners += db.collection(COL_USERS)
                .addSnapshotListener { snap, err ->
                    if (err != null || snap == null) return@addSnapshotListener
                    onUsersCountUpdated(snap.size())
                }
        }
    }

    fun stopRealtimeSync() {
        listeners.forEach { runCatching { it.remove() } }
        listeners.clear()
    }

    // =========================================================================
    // ATOMIC TRANSACTIONS & CLOUD WRITES
    // =========================================================================

    /**
     * Atomically locks all selected time slots in Firestore and saves the booking.
     * Prevents race-condition double bookings when two users book the exact same slot.
     */
    suspend fun createBookingAtomic(
        booking: BookingItem,
        selectedSlotTimes: List<String>,
    ): Result<BookingItem> {
        val db = firestore ?: return Result.success(booking)
        return try {
            db.runTransaction { tx ->
                val slotDocs = selectedSlotTimes.map { slotTime ->
                    val slotKey = "${booking.courtId}|${booking.courtNumber}|${booking.dateKey}|$slotTime"
                    val ref = db.collection(COL_BOOKED_SLOTS).document(sanitizeDocId(slotKey))
                    Triple(slotTime, slotKey, ref)
                }

                // Read phase first (required by Firestore transactions)
                slotDocs.forEach { (slotTime, _, ref) ->
                    val snap = tx.get(ref)
                    if (snap.exists()) {
                        throw IllegalStateException("Rất tiếc! Khung giờ $slotTime tại ${booking.courtNumber} vừa có người khác đặt.")
                    }
                }

                // Write phase
                slotDocs.forEach { (slotTime, slotKey, ref) ->
                    tx.set(
                        ref,
                        hashMapOf(
                            "slotKey" to slotKey,
                            "courtId" to booking.courtId,
                            "courtNumber" to booking.courtNumber,
                            "dateKey" to booking.dateKey,
                            "timeSlot" to slotTime,
                            "bookingId" to booking.id,
                            "userId" to booking.userId,
                        )
                    )
                }
                tx.set(db.collection(COL_BOOKINGS).document(booking.id), bookingToMap(booking))
            }.await()
            Result.success(booking)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Không thể giữ khung giờ lúc này. Vui lòng thử lại."))
        }
    }

    fun updateBookingInCloud(booking: BookingItem, releaseSlots: Boolean = false) {
        val db = firestore ?: return
        db.collection(COL_BOOKINGS).document(booking.id).set(bookingToMap(booking), SetOptions.merge())
        if (releaseSlots) {
            db.collection(COL_BOOKED_SLOTS)
                .whereEqualTo("bookingId", booking.id)
                .get()
                .addOnSuccessListener { snap ->
                    val batch = db.batch()
                    snap.documents.forEach { batch.delete(it.reference) }
                    batch.commit()
                }
        }
    }

    fun saveCourtInCloud(court: Court) {
        firestore?.collection(COL_COURTS)?.document(court.id)?.set(courtToMap(court), SetOptions.merge())
    }

    fun saveCourtReviewInCloud(review: CourtReview, updatedCourt: Court?) {
        val db = firestore ?: return
        db.collection(COL_COURT_REVIEWS).document(review.id).set(reviewToMap(review))
        if (updatedCourt != null) {
            db.collection(COL_COURTS).document(updatedCourt.id).set(
                mapOf("rating" to updatedCourt.rating, "reviewCount" to updatedCourt.reviewCount),
                SetOptions.merge()
            )
        }
    }

    fun saveMatchInCloud(match: MatchItem) {
        firestore?.collection(COL_MATCHES)?.document(match.id)?.set(matchToMap(match), SetOptions.merge())
    }

    suspend fun joinMatchAtomic(matchId: String, userId: String, userName: String): Result<MatchItem> {
        val db = firestore ?: return Result.failure(IllegalStateException("Offline"))
        return try {
            val updated = db.runTransaction { tx ->
                val ref = db.collection(COL_MATCHES).document(matchId)
                val snap = tx.get(ref)
                val data = snap.data ?: throw IllegalStateException("Trận đấu không tồn tại.")
                val match = mapToMatch(matchId, data)
                if (match.status == "Đã hủy") throw IllegalStateException("Kèo đấu đã bị hủy.")
                if (match.participantIds.contains(userId)) return@runTransaction match
                if (match.currentPlayers >= match.maxPlayers) throw IllegalStateException("Trận đấu đã đủ người.")

                val nextIds = match.participantIds + userId
                val nextNames = if (match.participants.contains(userName)) match.participants else match.participants + userName
                val nextCount = match.currentPlayers + 1
                val nextStatus = if (nextCount >= match.maxPlayers) "Sắp diễn ra" else "Đang tìm người"
                val nextMatch = match.copy(
                    currentPlayers = nextCount,
                    status = nextStatus,
                    participants = nextNames,
                    participantIds = nextIds,
                    isUserJoined = true,
                )
                tx.set(ref, matchToMap(nextMatch), SetOptions.merge())
                nextMatch
            }.await()
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Không thể tham gia trận đấu."))
        }
    }

    fun saveMatchMessageInCloud(msg: MatchMessage) {
        firestore?.collection(COL_MATCH_MESSAGES)?.document(msg.id)?.set(matchMessageToMap(msg))
    }

    fun saveMatchRatingInCloud(rating: MatchRating) {
        firestore?.collection(COL_MATCH_RATINGS)?.add(
            hashMapOf(
                "matchId" to rating.matchId,
                "userId" to rating.userId,
                "rating" to rating.rating,
                "comment" to rating.comment,
                "tags" to rating.tags,
            )
        )
    }

    fun saveOrderInCloud(order: OrderItem) {
        firestore?.collection(COL_ORDERS)?.document(order.id)?.set(orderToMap(order), SetOptions.merge())
    }

    fun saveVoucherInCloud(voucher: VoucherItem) {
        firestore?.collection(COL_VOUCHERS)?.document(voucher.code)?.set(voucherToMap(voucher), SetOptions.merge())
    }

    fun saveNotificationInCloud(notif: NotificationItem) {
        firestore?.collection(COL_NOTIFICATIONS)?.document(notif.id)?.set(notificationToMap(notif), SetOptions.merge())
    }

    // =========================================================================
    // SERIALIZATION MAPPERS
    // =========================================================================

    private fun mapToUserProfile(uid: String, d: Map<String, Any>): UserProfile = UserProfile(
        id = uid,
        name = d["name"] as? String ?: "Người chơi",
        phone = d["phone"] as? String ?: "Chưa cập nhật",
        email = d["email"] as? String ?: "",
        role = d["role"] as? String ?: "PLAYER",
        skillLevel = d["skillLevel"] as? String ?: "Trung bình",
        matchesPlayed = (d["matchesPlayed"] as? Number)?.toInt() ?: 0,
        hoursPlayed = (d["hoursPlayed"] as? Number)?.toInt() ?: 0,
        punctualityRate = (d["punctualityRate"] as? Number)?.toInt() ?: 100,
        handedness = d["handedness"] as? String ?: "Tay phải",
        playStyle = d["playStyle"] as? String ?: "Công thủ toàn diện",
        address = d["address"] as? String ?: "TP. Hồ Chí Minh",
        loyaltyPoints = (d["loyaltyPoints"] as? Number)?.toInt() ?: 50,
        favoriteCourtIds = (d["favoriteCourtIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        isEmailVerified = d["isEmailVerified"] as? Boolean ?: false,
        authProvider = d["authProvider"] as? String ?: "email",
    )

    private fun courtToMap(c: Court) = hashMapOf(
        "id" to c.id,
        "name" to c.name,
        "tag" to c.tag,
        "address" to c.address,
        "district" to c.district,
        "distanceKm" to c.distanceKm,
        "rating" to c.rating,
        "reviewCount" to c.reviewCount,
        "pricePerHour" to c.pricePerHour,
        "openingHours" to c.openingHours,
        "totalCourts" to c.totalCourts,
        "surfaceType" to c.surfaceType,
        "amenities" to c.amenities,
        "imageRes" to c.imageRes,
        "latitude" to c.latitude,
        "longitude" to c.longitude,
        "hasCoach" to c.hasCoach,
        "phoneNumber" to c.phoneNumber,
    )

    private fun mapToCourt(id: String, d: Map<String, Any>) = Court(
        id = id,
        name = d["name"] as? String ?: "Sân cầu lông",
        tag = d["tag"] as? String ?: "Nổi bật",
        address = d["address"] as? String ?: "",
        district = d["district"] as? String ?: "TP.HCM",
        distanceKm = (d["distanceKm"] as? Number)?.toDouble() ?: 2.0,
        rating = (d["rating"] as? Number)?.toDouble() ?: 4.8,
        reviewCount = (d["reviewCount"] as? Number)?.toInt() ?: 0,
        pricePerHour = (d["pricePerHour"] as? Number)?.toInt() ?: 120000,
        openingHours = d["openingHours"] as? String ?: "06:00 - 23:00",
        totalCourts = (d["totalCourts"] as? Number)?.toInt() ?: 6,
        surfaceType = d["surfaceType"] as? String ?: "Thảm tiêu chuẩn BWF",
        amenities = (d["amenities"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        imageRes = d["imageRes"] as? String ?: "img_court_1",
        latitude = (d["latitude"] as? Number)?.toDouble() ?: 10.7769,
        longitude = (d["longitude"] as? Number)?.toDouble() ?: 106.7009,
        hasCoach = d["hasCoach"] as? Boolean ?: false,
        phoneNumber = d["phoneNumber"] as? String ?: "028 3899 1228",
    )

    private fun reviewToMap(r: CourtReview) = hashMapOf(
        "id" to r.id,
        "courtId" to r.courtId,
        "authorId" to r.authorId,
        "authorName" to r.authorName,
        "rating" to r.rating,
        "comment" to r.comment,
        "createdAt" to r.createdAt,
        "createdAtMillis" to r.createdAtMillis,
    )

    private fun mapToReview(id: String, d: Map<String, Any>) = CourtReview(
        id = id,
        courtId = d["courtId"] as? String ?: "",
        authorId = d["authorId"] as? String ?: "",
        authorName = d["authorName"] as? String ?: "Người chơi",
        rating = (d["rating"] as? Number)?.toDouble() ?: 5.0,
        comment = d["comment"] as? String ?: "",
        createdAt = d["createdAt"] as? String ?: "Vừa xong",
        createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )

    private fun bookingToMap(b: BookingItem) = hashMapOf(
        "id" to b.id,
        "userId" to b.userId,
        "bookingCode" to b.bookingCode,
        "courtId" to b.courtId,
        "courtName" to b.courtName,
        "courtNumber" to b.courtNumber,
        "address" to b.address,
        "date" to b.date,
        "dateKey" to b.dateKey,
        "timeSlot" to b.timeSlot,
        "durationHours" to b.durationHours,
        "totalPrice" to b.totalPrice,
        "status" to b.status,
        "qrCode" to b.qrCode,
        "paymentMethod" to b.paymentMethod,
        "paymentStatus" to b.paymentStatus,
        "voucherCode" to b.voucherCode,
        "discountAmount" to b.discountAmount,
        "cancelReason" to b.cancelReason,
        "extrasSummary" to b.extrasSummary,
        "playerNote" to b.playerNote,
        "checkedInAt" to b.checkedInAt,
        "customerName" to b.customerName,
        "customerPhone" to b.customerPhone,
        "createdAtMillis" to b.createdAtMillis,
    )

    private fun mapToBooking(id: String, d: Map<String, Any>) = BookingItem(
        id = id,
        userId = d["userId"] as? String ?: "",
        bookingCode = d["bookingCode"] as? String ?: "BMSP-0000",
        courtId = d["courtId"] as? String ?: "court_1",
        courtName = d["courtName"] as? String ?: "",
        courtNumber = d["courtNumber"] as? String ?: "Sân 01",
        address = d["address"] as? String ?: "",
        date = d["date"] as? String ?: "",
        dateKey = d["dateKey"] as? String ?: "",
        timeSlot = d["timeSlot"] as? String ?: "",
        durationHours = (d["durationHours"] as? Number)?.toInt() ?: 1,
        totalPrice = (d["totalPrice"] as? Number)?.toInt() ?: 0,
        status = d["status"] as? String ?: "Sắp tới",
        qrCode = d["qrCode"] as? String ?: "",
        paymentMethod = d["paymentMethod"] as? String ?: "",
        paymentStatus = d["paymentStatus"] as? String ?: "Đã thanh toán",
        voucherCode = d["voucherCode"] as? String,
        discountAmount = (d["discountAmount"] as? Number)?.toInt() ?: 0,
        cancelReason = d["cancelReason"] as? String ?: "",
        extrasSummary = d["extrasSummary"] as? String ?: "",
        playerNote = d["playerNote"] as? String ?: "",
        checkedInAt = d["checkedInAt"] as? String ?: "",
        customerName = d["customerName"] as? String ?: "",
        customerPhone = d["customerPhone"] as? String ?: "",
        createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )

    private fun orderToMap(o: OrderItem) = hashMapOf(
        "id" to o.id,
        "userId" to o.userId,
        "orderCode" to o.orderCode,
        "itemsSummary" to o.itemsSummary,
        "totalItems" to o.totalItems,
        "subtotal" to o.subtotal,
        "shippingFee" to o.shippingFee,
        "discountAmount" to o.discountAmount,
        "totalPrice" to o.totalPrice,
        "paymentMethod" to o.paymentMethod,
        "shippingAddress" to o.shippingAddress,
        "receiverName" to o.receiverName,
        "receiverPhone" to o.receiverPhone,
        "status" to o.status,
        "createdAt" to o.createdAt,
        "voucherCode" to o.voucherCode,
        "cancelReason" to o.cancelReason,
        "createdAtMillis" to o.createdAtMillis,
    )

    private fun mapToOrder(id: String, d: Map<String, Any>) = OrderItem(
        id = id,
        userId = d["userId"] as? String ?: "",
        orderCode = d["orderCode"] as? String ?: "ORD-0000",
        itemsSummary = d["itemsSummary"] as? String ?: "",
        totalItems = (d["totalItems"] as? Number)?.toInt() ?: 1,
        subtotal = (d["subtotal"] as? Number)?.toInt() ?: 0,
        shippingFee = (d["shippingFee"] as? Number)?.toInt() ?: 30000,
        discountAmount = (d["discountAmount"] as? Number)?.toInt() ?: 0,
        totalPrice = (d["totalPrice"] as? Number)?.toInt() ?: 0,
        paymentMethod = d["paymentMethod"] as? String ?: "",
        shippingAddress = d["shippingAddress"] as? String ?: "",
        receiverName = d["receiverName"] as? String ?: "",
        receiverPhone = d["receiverPhone"] as? String ?: "",
        status = d["status"] as? String ?: "Đang chuẩn bị hàng",
        createdAt = d["createdAt"] as? String ?: "",
        voucherCode = d["voucherCode"] as? String,
        cancelReason = d["cancelReason"] as? String ?: "",
        createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )

    private fun matchToMap(m: MatchItem) = hashMapOf(
        "id" to m.id,
        "title" to m.title,
        "courtName" to m.courtName,
        "address" to m.address,
        "date" to m.date,
        "time" to m.time,
        "format" to m.format,
        "skillLevel" to m.skillLevel,
        "currentPlayers" to m.currentPlayers,
        "maxPlayers" to m.maxPlayers,
        "feePerPlayer" to m.feePerPlayer,
        "hostId" to m.hostId,
        "hostName" to m.hostName,
        "description" to m.description,
        "status" to m.status,
        "participants" to m.participants,
        "participantIds" to m.participantIds,
        "ratedByUserIds" to m.ratedByUserIds,
        "startEpochMillis" to m.startEpochMillis,
        "createdAtMillis" to m.createdAtMillis,
    )

    private fun mapToMatch(id: String, d: Map<String, Any>) = MatchItem(
        id = id,
        title = d["title"] as? String ?: "",
        courtName = d["courtName"] as? String ?: "",
        address = d["address"] as? String ?: "",
        date = d["date"] as? String ?: "",
        time = d["time"] as? String ?: "",
        format = d["format"] as? String ?: "Đánh đôi",
        skillLevel = d["skillLevel"] as? String ?: "Trung bình",
        currentPlayers = (d["currentPlayers"] as? Number)?.toInt() ?: 1,
        maxPlayers = (d["maxPlayers"] as? Number)?.toInt() ?: 4,
        feePerPlayer = (d["feePerPlayer"] as? Number)?.toInt() ?: 45000,
        hostId = d["hostId"] as? String ?: "",
        hostName = d["hostName"] as? String ?: "",
        description = d["description"] as? String ?: "",
        status = d["status"] as? String ?: "Đang tìm người",
        participants = (d["participants"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        participantIds = (d["participantIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        ratedByUserIds = (d["ratedByUserIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        startEpochMillis = (d["startEpochMillis"] as? Number)?.toLong() ?: 0L,
        createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )

    private fun matchMessageToMap(m: MatchMessage) = hashMapOf(
        "id" to m.id,
        "matchId" to m.matchId,
        "senderId" to m.senderId,
        "senderName" to m.senderName,
        "message" to m.message,
        "timeText" to m.timeText,
        "createdAtMillis" to m.createdAtMillis,
    )

    private fun mapToMatchMessage(id: String, d: Map<String, Any>) = MatchMessage(
        id = id,
        matchId = d["matchId"] as? String ?: "",
        senderId = d["senderId"] as? String ?: "",
        senderName = d["senderName"] as? String ?: "",
        message = d["message"] as? String ?: "",
        timeText = d["timeText"] as? String ?: "",
        createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )

    private fun voucherToMap(v: VoucherItem) = hashMapOf(
        "code" to v.code,
        "title" to v.title,
        "discountText" to v.discountText,
        "discountAmount" to v.discountAmount,
        "minSpend" to v.minSpend,
        "expiryDate" to v.expiryDate,
        "scope" to v.scope,
        "remainingUses" to v.remainingUses,
    )

    private fun mapToVoucher(code: String, d: Map<String, Any>) = VoucherItem(
        code = code,
        title = d["title"] as? String ?: "",
        discountText = d["discountText"] as? String ?: "",
        discountAmount = (d["discountAmount"] as? Number)?.toInt() ?: 0,
        minSpend = (d["minSpend"] as? Number)?.toInt() ?: 0,
        expiryDate = d["expiryDate"] as? String ?: "31/12/2026",
        scope = d["scope"] as? String ?: "ALL",
        remainingUses = (d["remainingUses"] as? Number)?.toInt() ?: 1,
    )

    private fun notificationToMap(n: NotificationItem) = hashMapOf(
        "id" to n.id,
        "userId" to n.userId,
        "title" to n.title,
        "message" to n.message,
        "timeAgo" to n.timeAgo,
        "category" to n.category,
        "isRead" to n.isRead,
        "createdAtMillis" to n.createdAtMillis,
    )

    private fun mapToNotification(id: String, d: Map<String, Any>) = NotificationItem(
        id = id,
        userId = d["userId"] as? String ?: "",
        title = d["title"] as? String ?: "",
        message = d["message"] as? String ?: "",
        timeAgo = d["timeAgo"] as? String ?: "Vừa xong",
        category = d["category"] as? String ?: "Hệ thống",
        isRead = d["isRead"] as? Boolean ?: false,
        createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
    )

    private fun mapFirebaseAuthError(e: Exception): String {
        val msg = e.message.orEmpty()
        return when {
            msg.contains("INVALID_LOGIN_CREDENTIALS", true) ||
                msg.contains("WRONG_PASSWORD", true) ||
                msg.contains("USER_NOT_FOUND", true) -> "Email hoặc mật khẩu không chính xác."
            msg.contains("EMAIL_ALREADY_IN_USE", true) -> "Địa chỉ Gmail này đã được đăng ký. Vui lòng đăng nhập."
            msg.contains("INVALID_EMAIL", true) -> "Định dạng địa chỉ Email không hợp lệ."
            msg.contains("WEAK_PASSWORD", true) -> "Mật khẩu quá yếu (cần tối thiểu 6 ký tự)."
            msg.contains("NETWORK", true) -> "Không thể kết nối máy chủ Firebase. Vui lòng kiểm tra Internet."
            else -> e.localizedMessage ?: "Xác thực thất bại. Vui lòng thử lại."
        }
    }
}
