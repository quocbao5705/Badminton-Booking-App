package com.example.badmintonbookingapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.badmintonbookingapp.model.AppSettings
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.CartItem
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtReview
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.model.MatchMessage
import com.example.badmintonbookingapp.model.MatchRating
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.OrderItem
import com.example.badmintonbookingapp.model.ProductItem
import com.example.badmintonbookingapp.model.UserProfile
import com.example.badmintonbookingapp.model.VoucherItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class StoredUserAccount(
    val profile: UserProfile,
    val password: String,
)

class BadmiDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "badmispot_local.db"
        private const val DATABASE_VERSION = 3
        private const val LIST_DELIM = "|||"

        private const val TABLE_USERS = "users"
        private const val TABLE_COURTS = "courts"
        private const val TABLE_COURT_REVIEWS = "court_reviews"
        private const val TABLE_BOOKED_SLOTS = "booked_slots"
        private const val TABLE_BOOKINGS = "bookings"
        private const val TABLE_ORDERS = "orders"
        private const val TABLE_MATCHES = "matches"
        private const val TABLE_MATCH_MESSAGES = "match_messages"
        private const val TABLE_MATCH_RATINGS = "match_ratings"
        private const val TABLE_CART = "cart_items"
        private const val TABLE_VOUCHERS = "vouchers"
        private const val TABLE_NOTIFICATIONS = "notifications"
        private const val TABLE_SETTINGS = "app_settings"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                phone TEXT NOT NULL,
                email TEXT NOT NULL,
                password TEXT NOT NULL,
                role TEXT NOT NULL,
                skill_level TEXT NOT NULL,
                matches_played INTEGER NOT NULL,
                hours_played INTEGER NOT NULL,
                punctuality_rate INTEGER NOT NULL,
                handedness TEXT NOT NULL,
                play_style TEXT NOT NULL,
                address TEXT NOT NULL,
                loyalty_points INTEGER NOT NULL,
                favorite_court_ids TEXT NOT NULL,
                is_email_verified INTEGER NOT NULL,
                auth_provider TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_COURTS (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                tag TEXT NOT NULL,
                address TEXT NOT NULL,
                district TEXT NOT NULL,
                distance_km REAL NOT NULL,
                rating REAL NOT NULL,
                review_count INTEGER NOT NULL,
                price_per_hour INTEGER NOT NULL,
                opening_hours TEXT NOT NULL,
                total_courts INTEGER NOT NULL,
                surface_type TEXT NOT NULL,
                amenities TEXT NOT NULL,
                is_favorite INTEGER NOT NULL,
                image_res TEXT NOT NULL,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                has_coach INTEGER NOT NULL,
                phone_number TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_COURT_REVIEWS (
                id TEXT PRIMARY KEY,
                court_id TEXT NOT NULL,
                author_name TEXT NOT NULL,
                rating REAL NOT NULL,
                comment TEXT NOT NULL,
                created_at TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_BOOKED_SLOTS (
                slot_key TEXT PRIMARY KEY,
                court_id TEXT NOT NULL,
                court_number TEXT NOT NULL,
                date_key TEXT NOT NULL,
                time_slot TEXT NOT NULL,
                booking_id TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_BOOKINGS (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                sort_order INTEGER NOT NULL,
                booking_code TEXT NOT NULL,
                court_id TEXT NOT NULL,
                court_name TEXT NOT NULL,
                court_number TEXT NOT NULL,
                address TEXT NOT NULL,
                date TEXT NOT NULL,
                date_key TEXT NOT NULL,
                time_slot TEXT NOT NULL,
                duration_hours INTEGER NOT NULL,
                total_price INTEGER NOT NULL,
                status TEXT NOT NULL,
                qr_code TEXT NOT NULL,
                payment_method TEXT NOT NULL,
                payment_status TEXT NOT NULL,
                voucher_code TEXT,
                discount_amount INTEGER NOT NULL,
                cancel_reason TEXT NOT NULL,
                extras_summary TEXT NOT NULL,
                player_note TEXT NOT NULL,
                checked_in_at TEXT NOT NULL,
                customer_name TEXT NOT NULL,
                customer_phone TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_ORDERS (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                sort_order INTEGER NOT NULL,
                order_code TEXT NOT NULL,
                items_summary TEXT NOT NULL,
                total_items INTEGER NOT NULL,
                subtotal INTEGER NOT NULL,
                shipping_fee INTEGER NOT NULL,
                discount_amount INTEGER NOT NULL,
                total_price INTEGER NOT NULL,
                payment_method TEXT NOT NULL,
                shipping_address TEXT NOT NULL,
                receiver_name TEXT NOT NULL,
                receiver_phone TEXT NOT NULL,
                status TEXT NOT NULL,
                created_at TEXT NOT NULL,
                voucher_code TEXT,
                cancel_reason TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_MATCHES (
                id TEXT PRIMARY KEY,
                sort_order INTEGER NOT NULL,
                title TEXT NOT NULL,
                court_name TEXT NOT NULL,
                address TEXT NOT NULL,
                date TEXT NOT NULL,
                time TEXT NOT NULL,
                format TEXT NOT NULL,
                skill_level TEXT NOT NULL,
                current_players INTEGER NOT NULL,
                max_players INTEGER NOT NULL,
                fee_per_player INTEGER NOT NULL,
                host_name TEXT NOT NULL,
                description TEXT NOT NULL,
                status TEXT NOT NULL,
                is_user_joined INTEGER NOT NULL,
                participants TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_MATCH_MESSAGES (
                id TEXT PRIMARY KEY,
                sort_order INTEGER NOT NULL,
                match_id TEXT NOT NULL,
                sender_name TEXT NOT NULL,
                message TEXT NOT NULL,
                time_text TEXT NOT NULL,
                is_mine INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_MATCH_RATINGS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                match_id TEXT NOT NULL,
                rating REAL NOT NULL,
                comment TEXT NOT NULL,
                tags TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_CART (
                product_id TEXT NOT NULL,
                selected_weight TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                PRIMARY KEY (product_id, selected_weight)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_VOUCHERS (
                code TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                discount_text TEXT NOT NULL,
                discount_amount INTEGER NOT NULL,
                min_spend INTEGER NOT NULL,
                expiry_date TEXT NOT NULL,
                is_selected INTEGER NOT NULL,
                scope TEXT NOT NULL,
                remaining_uses INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_NOTIFICATIONS (
                id TEXT PRIMARY KEY,
                sort_order INTEGER NOT NULL,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                time_ago TEXT NOT NULL,
                category TEXT NOT NULL,
                is_read INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_SETTINGS (
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT NOT NULL
            )
            """.trimIndent()
        )

        seedAll(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        val tables = listOf(
            "user_profile", TABLE_USERS, TABLE_COURTS, TABLE_COURT_REVIEWS, TABLE_BOOKED_SLOTS,
            TABLE_BOOKINGS, TABLE_ORDERS, TABLE_MATCHES, TABLE_MATCH_MESSAGES,
            TABLE_MATCH_RATINGS, TABLE_CART, TABLE_VOUCHERS, TABLE_NOTIFICATIONS, TABLE_SETTINGS
        )
        tables.forEach { db.execSQL("DROP TABLE IF EXISTS $it") }
        onCreate(db)
    }

    fun resetToSeed() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            listOf(
                TABLE_USERS, TABLE_COURTS, TABLE_COURT_REVIEWS, TABLE_BOOKED_SLOTS,
                TABLE_BOOKINGS, TABLE_ORDERS, TABLE_MATCHES, TABLE_MATCH_MESSAGES,
                TABLE_MATCH_RATINGS, TABLE_CART, TABLE_VOUCHERS, TABLE_NOTIFICATIONS, TABLE_SETTINGS
            ).forEach { db.delete(it, null, null) }
            seedAll(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun todayDateKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Calendar.getInstance().time)
    }

    private fun seedAll(db: SQLiteDatabase) {
        insertOrReplaceUser(db, BadmiSeedData.initialUser, "123456")
        insertOrReplaceUser(db, BadmiSeedData.managerUser, "123456")

        BadmiSeedData.initialCourts.forEach { insertOrReplaceCourt(db, it) }
        BadmiSeedData.initialReviews.forEach { insertOrReplaceReview(db, it) }

        val todayKey = todayDateKey()
        BadmiSeedData.initialBookedSlots.forEach { (courtId, courtNum, timeSlot) ->
            val key = slotKey(courtId, courtNum, todayKey, timeSlot)
            val cv = ContentValues().apply {
                put("slot_key", key)
                put("court_id", courtId)
                put("court_number", courtNum)
                put("date_key", todayKey)
                put("time_slot", timeSlot)
                put("booking_id", if (courtId == "court_1" && courtNum == "Sân 02") "bk_1" else "seed_bk")
            }
            db.insertWithOnConflict(TABLE_BOOKED_SLOTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }

        BadmiSeedData.initialBookings.forEachIndexed { idx, b ->
            val bWithKey = if (b.id == "bk_1" && b.dateKey.isBlank()) b.copy(dateKey = todayKey) else b
            insertOrReplaceBooking(db, bWithKey, (BadmiSeedData.initialBookings.size - idx).toLong())
        }

        BadmiSeedData.initialOrders.forEachIndexed { idx, o ->
            insertOrReplaceOrder(db, o, (BadmiSeedData.initialOrders.size - idx).toLong())
        }

        BadmiSeedData.initialMatches.forEachIndexed { idx, m ->
            insertOrReplaceMatch(db, m, (BadmiSeedData.initialMatches.size - idx).toLong())
        }

        BadmiSeedData.initialMatchMessages.forEachIndexed { idx, msg ->
            insertOrReplaceMatchMessage(db, msg, (idx + 1).toLong())
        }

        BadmiSeedData.initialCart.forEach { insertOrReplaceCartItem(db, it) }
        BadmiSeedData.initialVouchers.forEach { insertOrReplaceVoucher(db, it) }
        BadmiSeedData.initialNotifications.forEachIndexed { idx, n ->
            insertOrReplaceNotification(db, n, (BadmiSeedData.initialNotifications.size - idx).toLong())
        }

        saveSettingsInternal(db, AppSettings())
    }

    fun slotKey(courtId: String, courtNumber: String, dateKey: String, timeSlot: String): String =
        "$courtId|$courtNumber|$dateKey|$timeSlot"

    // --- Users & Auth ---
    private fun insertOrReplaceUser(db: SQLiteDatabase, user: UserProfile, password: String) {
        val cv = ContentValues().apply {
            put("id", user.id)
            put("name", user.name)
            put("phone", user.phone)
            put("email", user.email)
            put("password", password)
            put("role", user.role)
            put("skill_level", user.skillLevel)
            put("matches_played", user.matchesPlayed)
            put("hours_played", user.hoursPlayed)
            put("punctuality_rate", user.punctualityRate)
            put("handedness", user.handedness)
            put("play_style", user.playStyle)
            put("address", user.address)
            put("loyalty_points", user.loyaltyPoints)
            put("favorite_court_ids", user.favoriteCourtIds.joinToString(LIST_DELIM))
            put("is_email_verified", if (user.isEmailVerified) 1 else 0)
            put("auth_provider", user.authProvider)
        }
        db.insertWithOnConflict(TABLE_USERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadAllUsers(): List<StoredUserAccount> {
        val list = mutableListOf<StoredUserAccount>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_USERS", null).use { c ->
            while (c.moveToNext()) {
                val favRaw = c.getString(c.getColumnIndexOrThrow("favorite_court_ids"))
                val profile = UserProfile(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    name = c.getString(c.getColumnIndexOrThrow("name")),
                    phone = c.getString(c.getColumnIndexOrThrow("phone")),
                    email = c.getString(c.getColumnIndexOrThrow("email")),
                    role = c.getString(c.getColumnIndexOrThrow("role")),
                    skillLevel = c.getString(c.getColumnIndexOrThrow("skill_level")),
                    matchesPlayed = c.getInt(c.getColumnIndexOrThrow("matches_played")),
                    hoursPlayed = c.getInt(c.getColumnIndexOrThrow("hours_played")),
                    punctualityRate = c.getInt(c.getColumnIndexOrThrow("punctuality_rate")),
                    handedness = c.getString(c.getColumnIndexOrThrow("handedness")),
                    playStyle = c.getString(c.getColumnIndexOrThrow("play_style")),
                    address = c.getString(c.getColumnIndexOrThrow("address")),
                    loyaltyPoints = c.getInt(c.getColumnIndexOrThrow("loyalty_points")),
                    favoriteCourtIds = if (favRaw.isBlank()) emptyList() else favRaw.split(LIST_DELIM),
                    isEmailVerified = c.getInt(c.getColumnIndexOrThrow("is_email_verified")) == 1,
                    authProvider = c.getString(c.getColumnIndexOrThrow("auth_provider")),
                )
                val pwd = c.getString(c.getColumnIndexOrThrow("password"))
                list.add(StoredUserAccount(profile = profile, password = pwd))
            }
        }
        if (list.isEmpty()) {
            list.add(StoredUserAccount(BadmiSeedData.initialUser, "123456"))
            list.add(StoredUserAccount(BadmiSeedData.managerUser, "123456"))
        }
        return list
    }

    fun saveUser(user: UserProfile, password: String) {
        insertOrReplaceUser(writableDatabase, user, password)
    }

    // --- Settings ---
    private fun saveSettingsInternal(db: SQLiteDatabase, settings: AppSettings) {
        val map = mapOf(
            "notifications_enabled" to settings.notificationsEnabled.toString(),
            "sound_enabled" to settings.soundEnabled.toString(),
            "dark_mode_enabled" to settings.darkModeEnabled.toString(),
            "demo_inspector_enabled" to settings.demoInspectorEnabled.toString(),
            "is_logged_in" to settings.isLoggedIn.toString(),
            "has_completed_onboarding" to settings.hasCompletedOnboarding.toString(),
            "current_user_id" to settings.currentUserId,
        )
        map.forEach { (k, v) ->
            val cv = ContentValues().apply {
                put("setting_key", k)
                put("setting_value", v)
            }
            db.insertWithOnConflict(TABLE_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun saveSettings(settings: AppSettings) {
        saveSettingsInternal(writableDatabase, settings)
    }

    fun loadSettings(): AppSettings {
        val map = mutableMapOf<String, String>()
        readableDatabase.rawQuery("SELECT setting_key, setting_value FROM $TABLE_SETTINGS", null).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getString(1)
            }
        }
        return AppSettings(
            notificationsEnabled = map["notifications_enabled"]?.toBooleanStrictOrNull() ?: true,
            soundEnabled = map["sound_enabled"]?.toBooleanStrictOrNull() ?: false,
            darkModeEnabled = map["dark_mode_enabled"]?.toBooleanStrictOrNull() ?: false,
            demoInspectorEnabled = map["demo_inspector_enabled"]?.toBooleanStrictOrNull() ?: false,
            isLoggedIn = map["is_logged_in"]?.toBooleanStrictOrNull() ?: false,
            hasCompletedOnboarding = map["has_completed_onboarding"]?.toBooleanStrictOrNull() ?: false,
            currentUserId = map["current_user_id"]?.takeIf { it.isNotBlank() } ?: "user_1",
        )
    }

    // --- Courts & Reviews ---
    private fun insertOrReplaceCourt(db: SQLiteDatabase, court: Court) {
        val cv = ContentValues().apply {
            put("id", court.id)
            put("name", court.name)
            put("tag", court.tag)
            put("address", court.address)
            put("district", court.district)
            put("distance_km", court.distanceKm)
            put("rating", court.rating)
            put("review_count", court.reviewCount)
            put("price_per_hour", court.pricePerHour)
            put("opening_hours", court.openingHours)
            put("total_courts", court.totalCourts)
            put("surface_type", court.surfaceType)
            put("amenities", court.amenities.joinToString(LIST_DELIM))
            put("is_favorite", if (court.isFavorite) 1 else 0)
            put("image_res", court.imageRes)
            put("latitude", court.latitude)
            put("longitude", court.longitude)
            put("has_coach", if (court.hasCoach) 1 else 0)
            put("phone_number", court.phoneNumber)
        }
        db.insertWithOnConflict(TABLE_COURTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveCourt(court: Court) {
        insertOrReplaceCourt(writableDatabase, court)
    }

    fun loadCourts(): List<Court> {
        val list = mutableListOf<Court>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_COURTS", null).use { c ->
            while (c.moveToNext()) {
                val amenitiesRaw = c.getString(c.getColumnIndexOrThrow("amenities"))
                list.add(
                    Court(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        tag = c.getString(c.getColumnIndexOrThrow("tag")),
                        address = c.getString(c.getColumnIndexOrThrow("address")),
                        district = c.getString(c.getColumnIndexOrThrow("district")),
                        distanceKm = c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                        rating = c.getDouble(c.getColumnIndexOrThrow("rating")),
                        reviewCount = c.getInt(c.getColumnIndexOrThrow("review_count")),
                        pricePerHour = c.getInt(c.getColumnIndexOrThrow("price_per_hour")),
                        openingHours = c.getString(c.getColumnIndexOrThrow("opening_hours")),
                        totalCourts = c.getInt(c.getColumnIndexOrThrow("total_courts")),
                        surfaceType = c.getString(c.getColumnIndexOrThrow("surface_type")),
                        amenities = if (amenitiesRaw.isBlank()) emptyList() else amenitiesRaw.split(LIST_DELIM),
                        isFavorite = c.getInt(c.getColumnIndexOrThrow("is_favorite")) == 1,
                        imageRes = c.getString(c.getColumnIndexOrThrow("image_res")),
                        latitude = c.getDouble(c.getColumnIndexOrThrow("latitude")),
                        longitude = c.getDouble(c.getColumnIndexOrThrow("longitude")),
                        hasCoach = c.getInt(c.getColumnIndexOrThrow("has_coach")) == 1,
                        phoneNumber = c.getString(c.getColumnIndexOrThrow("phone_number")),
                    )
                )
            }
        }
        return list
    }

    private fun insertOrReplaceReview(db: SQLiteDatabase, review: CourtReview) {
        val cv = ContentValues().apply {
            put("id", review.id)
            put("court_id", review.courtId)
            put("author_name", review.authorName)
            put("rating", review.rating)
            put("comment", review.comment)
            put("created_at", review.createdAt)
        }
        db.insertWithOnConflict(TABLE_COURT_REVIEWS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveCourtReview(review: CourtReview) {
        insertOrReplaceReview(writableDatabase, review)
    }

    fun loadCourtReviews(): List<CourtReview> {
        val list = mutableListOf<CourtReview>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_COURT_REVIEWS", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CourtReview(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        courtId = c.getString(c.getColumnIndexOrThrow("court_id")),
                        authorName = c.getString(c.getColumnIndexOrThrow("author_name")),
                        rating = c.getDouble(c.getColumnIndexOrThrow("rating")),
                        comment = c.getString(c.getColumnIndexOrThrow("comment")),
                        createdAt = c.getString(c.getColumnIndexOrThrow("created_at")),
                    )
                )
            }
        }
        return list
    }

    // --- Booked Slots ---
    fun loadBookedSlotMap(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        readableDatabase.rawQuery("SELECT slot_key, booking_id FROM $TABLE_BOOKED_SLOTS", null).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getString(1)
            }
        }
        return map
    }

    fun insertBookedSlot(courtId: String, courtNumber: String, dateKey: String, timeSlot: String, bookingId: String) {
        val key = slotKey(courtId, courtNumber, dateKey, timeSlot)
        val cv = ContentValues().apply {
            put("slot_key", key)
            put("court_id", courtId)
            put("court_number", courtNumber)
            put("date_key", dateKey)
            put("time_slot", timeSlot)
            put("booking_id", bookingId)
        }
        writableDatabase.insertWithOnConflict(TABLE_BOOKED_SLOTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteBookedSlotsForBooking(bookingId: String) {
        writableDatabase.delete(TABLE_BOOKED_SLOTS, "booking_id = ?", arrayOf(bookingId))
    }

    // --- Bookings ---
    private fun insertOrReplaceBooking(db: SQLiteDatabase, b: BookingItem, sortOrder: Long) {
        val cv = ContentValues().apply {
            put("id", b.id)
            put("user_id", b.userId)
            put("sort_order", sortOrder)
            put("booking_code", b.bookingCode)
            put("court_id", b.courtId)
            put("court_name", b.courtName)
            put("court_number", b.courtNumber)
            put("address", b.address)
            put("date", b.date)
            put("date_key", b.dateKey)
            put("time_slot", b.timeSlot)
            put("duration_hours", b.durationHours)
            put("total_price", b.totalPrice)
            put("status", b.status)
            put("qr_code", b.qrCode)
            put("payment_method", b.paymentMethod)
            put("payment_status", b.paymentStatus)
            put("voucher_code", b.voucherCode)
            put("discount_amount", b.discountAmount)
            put("cancel_reason", b.cancelReason)
            put("extras_summary", b.extrasSummary)
            put("player_note", b.playerNote)
            put("checked_in_at", b.checkedInAt)
            put("customer_name", b.customerName)
            put("customer_phone", b.customerPhone)
        }
        db.insertWithOnConflict(TABLE_BOOKINGS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveBooking(booking: BookingItem, sortOrder: Long = System.currentTimeMillis()) {
        insertOrReplaceBooking(writableDatabase, booking, sortOrder)
    }

    fun updateBookingFields(
        bookingId: String,
        status: String,
        paymentStatus: String,
        cancelReason: String = "",
        checkedInAt: String = "",
    ) {
        val cv = ContentValues().apply {
            put("status", status)
            put("payment_status", paymentStatus)
            if (cancelReason.isNotBlank()) put("cancel_reason", cancelReason)
            if (checkedInAt.isNotBlank()) put("checked_in_at", checkedInAt)
        }
        writableDatabase.update(TABLE_BOOKINGS, cv, "id = ?", arrayOf(bookingId))
    }

    fun loadBookings(): List<BookingItem> {
        val list = mutableListOf<BookingItem>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_BOOKINGS ORDER BY sort_order DESC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    BookingItem(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        userId = c.getString(c.getColumnIndexOrThrow("user_id")),
                        bookingCode = c.getString(c.getColumnIndexOrThrow("booking_code")),
                        courtId = c.getString(c.getColumnIndexOrThrow("court_id")),
                        courtName = c.getString(c.getColumnIndexOrThrow("court_name")),
                        courtNumber = c.getString(c.getColumnIndexOrThrow("court_number")),
                        address = c.getString(c.getColumnIndexOrThrow("address")),
                        date = c.getString(c.getColumnIndexOrThrow("date")),
                        dateKey = c.getString(c.getColumnIndexOrThrow("date_key")),
                        timeSlot = c.getString(c.getColumnIndexOrThrow("time_slot")),
                        durationHours = c.getInt(c.getColumnIndexOrThrow("duration_hours")),
                        totalPrice = c.getInt(c.getColumnIndexOrThrow("total_price")),
                        status = c.getString(c.getColumnIndexOrThrow("status")),
                        qrCode = c.getString(c.getColumnIndexOrThrow("qr_code")),
                        paymentMethod = c.getString(c.getColumnIndexOrThrow("payment_method")),
                        paymentStatus = c.getString(c.getColumnIndexOrThrow("payment_status")),
                        voucherCode = c.getString(c.getColumnIndexOrThrow("voucher_code")),
                        discountAmount = c.getInt(c.getColumnIndexOrThrow("discount_amount")),
                        cancelReason = c.getString(c.getColumnIndexOrThrow("cancel_reason")),
                        extrasSummary = c.getString(c.getColumnIndexOrThrow("extras_summary")),
                        playerNote = c.getString(c.getColumnIndexOrThrow("player_note")),
                        checkedInAt = c.getString(c.getColumnIndexOrThrow("checked_in_at")),
                        customerName = c.getString(c.getColumnIndexOrThrow("customer_name")),
                        customerPhone = c.getString(c.getColumnIndexOrThrow("customer_phone")),
                    )
                )
            }
        }
        return list
    }

    // --- Orders ---
    private fun insertOrReplaceOrder(db: SQLiteDatabase, order: OrderItem, sortOrder: Long) {
        val cv = ContentValues().apply {
            put("id", order.id)
            put("user_id", order.userId)
            put("sort_order", sortOrder)
            put("order_code", order.orderCode)
            put("items_summary", order.itemsSummary)
            put("total_items", order.totalItems)
            put("subtotal", order.subtotal)
            put("shipping_fee", order.shippingFee)
            put("discount_amount", order.discountAmount)
            put("total_price", order.totalPrice)
            put("payment_method", order.paymentMethod)
            put("shipping_address", order.shippingAddress)
            put("receiver_name", order.receiverName)
            put("receiver_phone", order.receiverPhone)
            put("status", order.status)
            put("created_at", order.createdAt)
            put("voucher_code", order.voucherCode)
            put("cancel_reason", order.cancelReason)
        }
        db.insertWithOnConflict(TABLE_ORDERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveOrder(order: OrderItem, sortOrder: Long = System.currentTimeMillis()) {
        insertOrReplaceOrder(writableDatabase, order, sortOrder)
    }

    fun updateOrderStatus(orderId: String, status: String, cancelReason: String = "") {
        val cv = ContentValues().apply {
            put("status", status)
            if (cancelReason.isNotBlank()) put("cancel_reason", cancelReason)
        }
        writableDatabase.update(TABLE_ORDERS, cv, "id = ?", arrayOf(orderId))
    }

    fun loadOrders(): List<OrderItem> {
        val list = mutableListOf<OrderItem>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_ORDERS ORDER BY sort_order DESC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    OrderItem(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        userId = c.getString(c.getColumnIndexOrThrow("user_id")),
                        orderCode = c.getString(c.getColumnIndexOrThrow("order_code")),
                        itemsSummary = c.getString(c.getColumnIndexOrThrow("items_summary")),
                        totalItems = c.getInt(c.getColumnIndexOrThrow("total_items")),
                        subtotal = c.getInt(c.getColumnIndexOrThrow("subtotal")),
                        shippingFee = c.getInt(c.getColumnIndexOrThrow("shipping_fee")),
                        discountAmount = c.getInt(c.getColumnIndexOrThrow("discount_amount")),
                        totalPrice = c.getInt(c.getColumnIndexOrThrow("total_price")),
                        paymentMethod = c.getString(c.getColumnIndexOrThrow("payment_method")),
                        shippingAddress = c.getString(c.getColumnIndexOrThrow("shipping_address")),
                        receiverName = c.getString(c.getColumnIndexOrThrow("receiver_name")),
                        receiverPhone = c.getString(c.getColumnIndexOrThrow("receiver_phone")),
                        status = c.getString(c.getColumnIndexOrThrow("status")),
                        createdAt = c.getString(c.getColumnIndexOrThrow("created_at")),
                        voucherCode = c.getString(c.getColumnIndexOrThrow("voucher_code")),
                        cancelReason = c.getString(c.getColumnIndexOrThrow("cancel_reason")),
                    )
                )
            }
        }
        return list
    }

    // --- Matches, Messages, Ratings ---
    private fun insertOrReplaceMatch(db: SQLiteDatabase, m: MatchItem, sortOrder: Long) {
        val cv = ContentValues().apply {
            put("id", m.id)
            put("sort_order", sortOrder)
            put("title", m.title)
            put("court_name", m.courtName)
            put("address", m.address)
            put("date", m.date)
            put("time", m.time)
            put("format", m.format)
            put("skill_level", m.skillLevel)
            put("current_players", m.currentPlayers)
            put("max_players", m.maxPlayers)
            put("fee_per_player", m.feePerPlayer)
            put("host_name", m.hostName)
            put("description", m.description)
            put("status", m.status)
            put("is_user_joined", if (m.isUserJoined) 1 else 0)
            put("participants", m.participants.joinToString(LIST_DELIM))
        }
        db.insertWithOnConflict(TABLE_MATCHES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveMatch(match: MatchItem, sortOrder: Long = System.currentTimeMillis()) {
        insertOrReplaceMatch(writableDatabase, match, sortOrder)
    }

    fun loadMatches(): List<MatchItem> {
        val list = mutableListOf<MatchItem>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_MATCHES ORDER BY sort_order DESC", null).use { c ->
            while (c.moveToNext()) {
                val partRaw = c.getString(c.getColumnIndexOrThrow("participants"))
                list.add(
                    MatchItem(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        courtName = c.getString(c.getColumnIndexOrThrow("court_name")),
                        address = c.getString(c.getColumnIndexOrThrow("address")),
                        date = c.getString(c.getColumnIndexOrThrow("date")),
                        time = c.getString(c.getColumnIndexOrThrow("time")),
                        format = c.getString(c.getColumnIndexOrThrow("format")),
                        skillLevel = c.getString(c.getColumnIndexOrThrow("skill_level")),
                        currentPlayers = c.getInt(c.getColumnIndexOrThrow("current_players")),
                        maxPlayers = c.getInt(c.getColumnIndexOrThrow("max_players")),
                        feePerPlayer = c.getInt(c.getColumnIndexOrThrow("fee_per_player")),
                        hostName = c.getString(c.getColumnIndexOrThrow("host_name")),
                        description = c.getString(c.getColumnIndexOrThrow("description")),
                        status = c.getString(c.getColumnIndexOrThrow("status")),
                        isUserJoined = c.getInt(c.getColumnIndexOrThrow("is_user_joined")) == 1,
                        participants = if (partRaw.isBlank()) emptyList() else partRaw.split(LIST_DELIM),
                    )
                )
            }
        }
        return list
    }

    private fun insertOrReplaceMatchMessage(db: SQLiteDatabase, msg: MatchMessage, sortOrder: Long) {
        val cv = ContentValues().apply {
            put("id", msg.id)
            put("sort_order", sortOrder)
            put("match_id", msg.matchId)
            put("sender_name", msg.senderName)
            put("message", msg.message)
            put("time_text", msg.timeText)
            put("is_mine", if (msg.isMine) 1 else 0)
        }
        db.insertWithOnConflict(TABLE_MATCH_MESSAGES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveMatchMessage(msg: MatchMessage, sortOrder: Long = System.currentTimeMillis()) {
        insertOrReplaceMatchMessage(writableDatabase, msg, sortOrder)
    }

    fun loadMatchMessages(): List<MatchMessage> {
        val list = mutableListOf<MatchMessage>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_MATCH_MESSAGES ORDER BY sort_order ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    MatchMessage(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        matchId = c.getString(c.getColumnIndexOrThrow("match_id")),
                        senderName = c.getString(c.getColumnIndexOrThrow("sender_name")),
                        message = c.getString(c.getColumnIndexOrThrow("message")),
                        timeText = c.getString(c.getColumnIndexOrThrow("time_text")),
                        isMine = c.getInt(c.getColumnIndexOrThrow("is_mine")) == 1,
                    )
                )
            }
        }
        return list
    }

    fun saveMatchRating(rating: MatchRating) {
        val cv = ContentValues().apply {
            put("match_id", rating.matchId)
            put("rating", rating.rating)
            put("comment", rating.comment)
            put("tags", rating.tags.joinToString(LIST_DELIM))
        }
        writableDatabase.insert(TABLE_MATCH_RATINGS, null, cv)
    }

    fun loadMatchRatings(): List<MatchRating> {
        val list = mutableListOf<MatchRating>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_MATCH_RATINGS", null).use { c ->
            while (c.moveToNext()) {
                val tagsRaw = c.getString(c.getColumnIndexOrThrow("tags"))
                list.add(
                    MatchRating(
                        matchId = c.getString(c.getColumnIndexOrThrow("match_id")),
                        rating = c.getDouble(c.getColumnIndexOrThrow("rating")),
                        comment = c.getString(c.getColumnIndexOrThrow("comment")),
                        tags = if (tagsRaw.isBlank()) emptyList() else tagsRaw.split(LIST_DELIM),
                    )
                )
            }
        }
        return list
    }

    // --- Cart ---
    private fun insertOrReplaceCartItem(db: SQLiteDatabase, item: CartItem) {
        val cv = ContentValues().apply {
            put("product_id", item.product.id)
            put("selected_weight", item.selectedWeight)
            put("quantity", item.quantity)
        }
        db.insertWithOnConflict(TABLE_CART, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun syncCart(items: List<CartItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_CART, null, null)
            items.forEach { insertOrReplaceCartItem(db, it) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadCart(products: List<ProductItem>): List<CartItem> {
        val list = mutableListOf<CartItem>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_CART", null).use { c ->
            while (c.moveToNext()) {
                val prodId = c.getString(c.getColumnIndexOrThrow("product_id"))
                val weight = c.getString(c.getColumnIndexOrThrow("selected_weight"))
                val qty = c.getInt(c.getColumnIndexOrThrow("quantity"))
                val product = products.find { it.id == prodId }
                if (product != null) {
                    list.add(CartItem(product = product, quantity = qty, selectedWeight = weight))
                }
            }
        }
        return list
    }

    // --- Vouchers ---
    private fun insertOrReplaceVoucher(db: SQLiteDatabase, v: VoucherItem) {
        val cv = ContentValues().apply {
            put("code", v.code)
            put("title", v.title)
            put("discount_text", v.discountText)
            put("discount_amount", v.discountAmount)
            put("min_spend", v.minSpend)
            put("expiry_date", v.expiryDate)
            put("is_selected", if (v.isSelected) 1 else 0)
            put("scope", v.scope)
            put("remaining_uses", v.remainingUses)
        }
        db.insertWithOnConflict(TABLE_VOUCHERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun syncVouchers(vouchers: List<VoucherItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            vouchers.forEach { insertOrReplaceVoucher(db, it) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadVouchers(): List<VoucherItem> {
        val list = mutableListOf<VoucherItem>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_VOUCHERS", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    VoucherItem(
                        code = c.getString(c.getColumnIndexOrThrow("code")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        discountText = c.getString(c.getColumnIndexOrThrow("discount_text")),
                        discountAmount = c.getInt(c.getColumnIndexOrThrow("discount_amount")),
                        minSpend = c.getInt(c.getColumnIndexOrThrow("min_spend")),
                        expiryDate = c.getString(c.getColumnIndexOrThrow("expiry_date")),
                        isSelected = c.getInt(c.getColumnIndexOrThrow("is_selected")) == 1,
                        scope = c.getString(c.getColumnIndexOrThrow("scope")),
                        remainingUses = c.getInt(c.getColumnIndexOrThrow("remaining_uses")),
                    )
                )
            }
        }
        return list
    }

    // --- Notifications ---
    private fun insertOrReplaceNotification(db: SQLiteDatabase, n: NotificationItem, sortOrder: Long) {
        val cv = ContentValues().apply {
            put("id", n.id)
            put("sort_order", sortOrder)
            put("title", n.title)
            put("message", n.message)
            put("time_ago", n.timeAgo)
            put("category", n.category)
            put("is_read", if (n.isRead) 1 else 0)
        }
        db.insertWithOnConflict(TABLE_NOTIFICATIONS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveNotification(n: NotificationItem, sortOrder: Long = System.currentTimeMillis()) {
        insertOrReplaceNotification(writableDatabase, n, sortOrder)
    }

    fun markAllNotificationsRead() {
        val cv = ContentValues().apply { put("is_read", 1) }
        writableDatabase.update(TABLE_NOTIFICATIONS, cv, null, null)
    }

    fun loadNotifications(): List<NotificationItem> {
        val list = mutableListOf<NotificationItem>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_NOTIFICATIONS ORDER BY sort_order DESC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    NotificationItem(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        message = c.getString(c.getColumnIndexOrThrow("message")),
                        timeAgo = c.getString(c.getColumnIndexOrThrow("time_ago")),
                        category = c.getString(c.getColumnIndexOrThrow("category")),
                        isRead = c.getInt(c.getColumnIndexOrThrow("is_read")) == 1,
                    )
                )
            }
        }
        return list
    }
}
