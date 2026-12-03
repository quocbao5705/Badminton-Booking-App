package com.example.badmintonbookingapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.badmintonbookingapp.model.AppSettings
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtReview
import com.example.badmintonbookingapp.model.CourtServiceItem
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.model.MatchMemberInfo
import com.example.badmintonbookingapp.model.MatchMessage
import com.example.badmintonbookingapp.model.MatchPoll
import com.example.badmintonbookingapp.model.MatchPollOption
import com.example.badmintonbookingapp.model.MatchRating
import com.example.badmintonbookingapp.model.MatchSetScore
import com.example.badmintonbookingapp.model.NotificationItem
import com.example.badmintonbookingapp.model.SlotLockInfo
import com.example.badmintonbookingapp.model.SlotLockType
import com.example.badmintonbookingapp.model.UserProfile
import com.example.badmintonbookingapp.model.VoucherItem
import org.json.JSONArray
import org.json.JSONObject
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
        private const val DATABASE_VERSION = 8
        private const val LIST_DELIM = "|||"
        private const val ITEM_DELIM = "###"
        private const val FIELD_DELIM = "^^^"

        private const val TABLE_USERS = "users"
        private const val TABLE_COURTS = "courts"
        private const val TABLE_COURT_REVIEWS = "court_reviews"
        private const val TABLE_BOOKED_SLOTS = "booked_slots"
        private const val TABLE_BOOKINGS = "bookings"
        private const val TABLE_MATCHES = "matches"
        private const val TABLE_MATCH_MESSAGES = "match_messages"
        private const val TABLE_MATCH_RATINGS = "match_ratings"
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
                nickname TEXT NOT NULL,
                avatar_uri TEXT NOT NULL,
                height_cm INTEGER NOT NULL,
                phone TEXT NOT NULL,
                email TEXT NOT NULL,
                password TEXT NOT NULL,
                role TEXT NOT NULL,
                managed_court_id TEXT NOT NULL,
                skill_level TEXT NOT NULL,
                matches_played INTEGER NOT NULL,
                hours_played INTEGER NOT NULL,
                punctuality_rate INTEGER NOT NULL,
                handedness TEXT NOT NULL,
                play_style TEXT NOT NULL,
                strengths TEXT NOT NULL,
                weaknesses TEXT NOT NULL,
                racket_model TEXT NOT NULL,
                bio TEXT NOT NULL,
                address TEXT NOT NULL,
                loyalty_points INTEGER NOT NULL,
                favorite_court_ids TEXT NOT NULL,
                is_email_verified INTEGER NOT NULL,
                auth_provider TEXT NOT NULL,
                radar_encoded TEXT NOT NULL DEFAULT ''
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
                peak_price_per_hour INTEGER NOT NULL,
                weekend_extra INTEGER NOT NULL,
                opening_hours TEXT NOT NULL,
                total_courts INTEGER NOT NULL,
                surface_type TEXT NOT NULL,
                amenities TEXT NOT NULL,
                is_favorite INTEGER NOT NULL,
                image_res TEXT NOT NULL,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                has_coach INTEGER NOT NULL,
                phone_number TEXT NOT NULL,
                owner_id TEXT NOT NULL,
                description TEXT NOT NULL,
                services_encoded TEXT NOT NULL,
                bank_bin TEXT NOT NULL,
                bank_name TEXT NOT NULL,
                bank_account TEXT NOT NULL,
                bank_owner TEXT NOT NULL,
                off_peak_discount INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_COURT_REVIEWS (
                id TEXT PRIMARY KEY,
                court_id TEXT NOT NULL,
                author_id TEXT NOT NULL,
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
                booking_id TEXT NOT NULL,
                lock_type TEXT NOT NULL,
                lock_note TEXT NOT NULL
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
                selected_slots TEXT NOT NULL,
                duration_hours INTEGER NOT NULL,
                total_price INTEGER NOT NULL,
                paid_amount INTEGER NOT NULL,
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
            CREATE TABLE $TABLE_MATCHES (
                id TEXT PRIMARY KEY,
                sort_order INTEGER NOT NULL,
                title TEXT NOT NULL,
                court_id TEXT NOT NULL,
                court_name TEXT NOT NULL,
                address TEXT NOT NULL,
                date TEXT NOT NULL,
                date_key TEXT NOT NULL,
                time TEXT NOT NULL,
                format TEXT NOT NULL,
                skill_level TEXT NOT NULL,
                current_players INTEGER NOT NULL,
                max_players INTEGER NOT NULL,
                fee_per_player INTEGER NOT NULL,
                host_id TEXT NOT NULL,
                host_name TEXT NOT NULL,
                description TEXT NOT NULL,
                status TEXT NOT NULL,
                is_user_joined INTEGER NOT NULL,
                participants TEXT NOT NULL,
                participant_ids TEXT NOT NULL,
                member_profiles_encoded TEXT NOT NULL,
                rated_by_ids TEXT NOT NULL,
                linked_booking_id TEXT NOT NULL,
                start_epoch_millis INTEGER NOT NULL,
                pro_json TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_MATCH_MESSAGES (
                id TEXT PRIMARY KEY,
                sort_order INTEGER NOT NULL,
                match_id TEXT NOT NULL,
                sender_id TEXT NOT NULL,
                sender_name TEXT NOT NULL,
                message TEXT NOT NULL,
                time_text TEXT NOT NULL,
                is_mine INTEGER NOT NULL,
                image_uri TEXT NOT NULL DEFAULT '',
                reactions_json TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_MATCH_RATINGS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                match_id TEXT NOT NULL,
                user_id TEXT NOT NULL,
                rating REAL NOT NULL,
                comment TEXT NOT NULL,
                tags TEXT NOT NULL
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
                user_id TEXT NOT NULL,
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
            "user_profile", "orders", "cart_items",
            TABLE_USERS, TABLE_COURTS, TABLE_COURT_REVIEWS, TABLE_BOOKED_SLOTS,
            TABLE_BOOKINGS, TABLE_MATCHES, TABLE_MATCH_MESSAGES,
            TABLE_MATCH_RATINGS, TABLE_VOUCHERS, TABLE_NOTIFICATIONS, TABLE_SETTINGS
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
                TABLE_BOOKINGS, TABLE_MATCHES, TABLE_MATCH_MESSAGES,
                TABLE_MATCH_RATINGS, TABLE_VOUCHERS, TABLE_NOTIFICATIONS, TABLE_SETTINGS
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
        BadmiSeedData.partnerOwnerAccounts.forEach { (profile, pwd) ->
            insertOrReplaceUser(db, profile, pwd)
        }

        BadmiSeedData.initialCourts.forEach { insertOrReplaceCourt(db, it) }
        BadmiSeedData.initialReviews.forEach { insertOrReplaceReview(db, it) }

        val todayKey = todayDateKey()
        BadmiSeedData.initialBookedSlots.forEach { (courtId, courtNum, timeSlot) ->
            val key = slotKey(courtId, courtNum, todayKey, timeSlot)
            val isBk1 = courtId == "court_1" && courtNum == "Sân 02"
            val cv = ContentValues().apply {
                put("slot_key", key)
                put("court_id", courtId)
                put("court_number", courtNum)
                put("date_key", todayKey)
                put("time_slot", timeSlot)
                put("booking_id", if (isBk1) "bk_1" else "walkin_seed")
                put("lock_type", if (isBk1) SlotLockType.BOOKING.code else SlotLockType.WALK_IN.code)
                put("lock_note", if (isBk1) "Đặt qua App" else "Khách quen đặt tại quầy")
            }
            db.insertWithOnConflict(TABLE_BOOKED_SLOTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }

        BadmiSeedData.initialBookings.forEachIndexed { idx, b ->
            val bWithKey = if (b.id == "bk_1" && b.dateKey.isBlank()) b.copy(dateKey = todayKey) else b
            insertOrReplaceBooking(db, bWithKey, (BadmiSeedData.initialBookings.size - idx).toLong())
        }

        BadmiSeedData.initialMatches.forEachIndexed { idx, m ->
            val withKey = if (m.date.contains("Hôm nay", true) && m.dateKey.isBlank()) m.copy(dateKey = todayKey) else m
            insertOrReplaceMatch(db, withKey, (BadmiSeedData.initialMatches.size - idx).toLong())
        }

        BadmiSeedData.initialMatchMessages.forEachIndexed { idx, msg ->
            insertOrReplaceMatchMessage(db, msg, (idx + 1).toLong())
        }

        BadmiSeedData.initialVouchers.forEach { insertOrReplaceVoucher(db, it) }
        BadmiSeedData.initialNotifications.forEachIndexed { idx, n ->
            insertOrReplaceNotification(db, n, (BadmiSeedData.initialNotifications.size - idx).toLong())
        }

        saveSettingsInternal(db, AppSettings())
    }

    fun slotKey(courtId: String, courtNumber: String, dateKey: String, timeSlot: String): String =
        "$courtId|$courtNumber|$dateKey|$timeSlot"

    private fun cleanToken(s: String): String =
        s.replace(ITEM_DELIM, " ").replace(FIELD_DELIM, " ").replace(LIST_DELIM, " ")

    private fun serializeServices(services: List<CourtServiceItem>): String =
        services.joinToString(ITEM_DELIM) { s ->
            listOf(
                cleanToken(s.id),
                cleanToken(s.name),
                cleanToken(s.category),
                s.price.toString(),
                cleanToken(s.unit),
                cleanToken(s.subtitle),
                cleanToken(s.imageRes),
                if (s.isAvailable) "1" else "0",
            ).joinToString(FIELD_DELIM)
        }

    private fun deserializeServices(raw: String): List<CourtServiceItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split(ITEM_DELIM).mapNotNull { row ->
            val p = row.split(FIELD_DELIM)
            if (p.size < 8) null
            else CourtServiceItem(
                id = p[0],
                name = p[1],
                category = p[2],
                price = p[3].toIntOrNull() ?: 0,
                unit = p[4],
                subtitle = p[5],
                imageRes = p[6],
                isAvailable = p[7] == "1",
            )
        }
    }

    private fun serializeMemberProfiles(members: List<MatchMemberInfo>): String =
        members.joinToString(ITEM_DELIM) { m ->
            listOf(
                cleanToken(m.userId),
                cleanToken(m.name),
                cleanToken(m.skillLevel),
                cleanToken(m.handedness),
                cleanToken(m.playStyle),
                m.matchesPlayed.toString(),
                m.punctualityRate.toString(),
                cleanToken(m.phone),
                if (m.isHost) "1" else "0",
                cleanToken(m.nickname),
                cleanToken(m.avatarUri),
                m.heightCm.toString(),
                cleanToken(m.strengths),
                cleanToken(m.weaknesses),
                cleanToken(m.racketModel),
                cleanToken(m.bio),
            ).joinToString(FIELD_DELIM)
        }

    private fun deserializeMemberProfiles(raw: String): List<MatchMemberInfo> {
        if (raw.isBlank()) return emptyList()
        return raw.split(ITEM_DELIM).mapNotNull { row ->
            val p = row.split(FIELD_DELIM)
            if (p.size < 9) null
            else MatchMemberInfo(
                userId = p[0],
                name = p[1],
                skillLevel = p[2],
                handedness = p[3],
                playStyle = p[4],
                matchesPlayed = p[5].toIntOrNull() ?: 0,
                punctualityRate = p[6].toIntOrNull() ?: 95,
                phone = p[7],
                isHost = p[8] == "1",
                nickname = p.getOrNull(9).orEmpty(),
                avatarUri = p.getOrNull(10).orEmpty(),
                heightCm = p.getOrNull(11)?.toIntOrNull() ?: 172,
                strengths = p.getOrNull(12).orEmpty(),
                weaknesses = p.getOrNull(13).orEmpty(),
                racketModel = p.getOrNull(14).orEmpty(),
                bio = p.getOrNull(15).orEmpty(),
            )
        }
    }

    // --- Users & Auth ---
    private fun insertOrReplaceUser(db: SQLiteDatabase, user: UserProfile, password: String) {
        val cv = ContentValues().apply {
            put("id", user.id)
            put("name", user.name)
            put("nickname", user.nickname)
            put("avatar_uri", user.avatarUri)
            put("height_cm", user.heightCm)
            put("phone", user.phone)
            put("email", user.email)
            put("password", password)
            put("role", user.role)
            put("managed_court_id", user.managedCourtId)
            put("skill_level", user.skillLevel)
            put("matches_played", user.matchesPlayed)
            put("hours_played", user.hoursPlayed)
            put("punctuality_rate", user.punctualityRate)
            put("handedness", user.handedness)
            put("play_style", user.playStyle)
            put("strengths", user.strengths)
            put("weaknesses", user.weaknesses)
            put("racket_model", user.racketModel)
            put("bio", user.bio)
            put("address", user.address)
            put("loyalty_points", user.loyaltyPoints)
            put("favorite_court_ids", user.favoriteCourtIds.joinToString(LIST_DELIM))
            put("is_email_verified", if (user.isEmailVerified) 1 else 0)
            put("auth_provider", user.authProvider)
            val radarPacked = listOf(
                user.skillSmash, user.skillDefense, user.skillNet, user.skillFootwork, user.skillStamina,
                cleanToken(user.stringType), user.stringTensionKg, cleanToken(user.lastStrungDate),
                user.buddyUserIds.joinToString(LIST_DELIM)
            ).joinToString(FIELD_DELIM)
            put("radar_encoded", radarPacked)
        }
        db.insertWithOnConflict(TABLE_USERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadAllUsers(): List<StoredUserAccount> {
        val list = mutableListOf<StoredUserAccount>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_USERS", null).use { c ->
            while (c.moveToNext()) {
                val favRaw = c.getString(c.getColumnIndexOrThrow("favorite_court_ids"))
                val radarRaw = runCatching { c.getString(c.getColumnIndexOrThrow("radar_encoded")) }.getOrDefault("")
                val rParts = if (radarRaw.isBlank()) emptyList() else radarRaw.split(FIELD_DELIM)
                val profile = UserProfile(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    name = c.getString(c.getColumnIndexOrThrow("name")),
                    nickname = c.getString(c.getColumnIndexOrThrow("nickname")),
                    avatarUri = c.getString(c.getColumnIndexOrThrow("avatar_uri")),
                    heightCm = c.getInt(c.getColumnIndexOrThrow("height_cm")),
                    phone = c.getString(c.getColumnIndexOrThrow("phone")),
                    email = c.getString(c.getColumnIndexOrThrow("email")),
                    role = c.getString(c.getColumnIndexOrThrow("role")),
                    managedCourtId = c.getString(c.getColumnIndexOrThrow("managed_court_id")),
                    skillLevel = c.getString(c.getColumnIndexOrThrow("skill_level")),
                    matchesPlayed = c.getInt(c.getColumnIndexOrThrow("matches_played")),
                    hoursPlayed = c.getInt(c.getColumnIndexOrThrow("hours_played")),
                    punctualityRate = c.getInt(c.getColumnIndexOrThrow("punctuality_rate")),
                    handedness = c.getString(c.getColumnIndexOrThrow("handedness")),
                    playStyle = c.getString(c.getColumnIndexOrThrow("play_style")),
                    strengths = c.getString(c.getColumnIndexOrThrow("strengths")),
                    weaknesses = c.getString(c.getColumnIndexOrThrow("weaknesses")),
                    racketModel = c.getString(c.getColumnIndexOrThrow("racket_model")),
                    bio = c.getString(c.getColumnIndexOrThrow("bio")),
                    address = c.getString(c.getColumnIndexOrThrow("address")),
                    loyaltyPoints = c.getInt(c.getColumnIndexOrThrow("loyalty_points")),
                    favoriteCourtIds = if (favRaw.isBlank()) emptyList() else favRaw.split(LIST_DELIM),
                    isEmailVerified = c.getInt(c.getColumnIndexOrThrow("is_email_verified")) == 1,
                    authProvider = c.getString(c.getColumnIndexOrThrow("auth_provider")),
                    skillSmash = rParts.getOrNull(0)?.toIntOrNull() ?: 8,
                    skillDefense = rParts.getOrNull(1)?.toIntOrNull() ?: 7,
                    skillNet = rParts.getOrNull(2)?.toIntOrNull() ?: 8,
                    skillFootwork = rParts.getOrNull(3)?.toIntOrNull() ?: 7,
                    skillStamina = rParts.getOrNull(4)?.toIntOrNull() ?: 8,
                    stringType = rParts.getOrNull(5)?.ifBlank { "Yonex BG65" } ?: "Yonex BG65",
                    stringTensionKg = rParts.getOrNull(6)?.toDoubleOrNull() ?: 10.5,
                    lastStrungDate = rParts.getOrNull(7)?.ifBlank { "15/11/2026" } ?: "15/11/2026",
                    buddyUserIds = rParts.getOrNull(8)?.takeIf { it.isNotBlank() }?.split(LIST_DELIM) ?: emptyList(),
                )
                val pwd = c.getString(c.getColumnIndexOrThrow("password"))
                list.add(StoredUserAccount(profile = profile, password = pwd))
            }
        }
        if (list.isEmpty()) {
            list.add(StoredUserAccount(BadmiSeedData.initialUser, "123456"))
            BadmiSeedData.partnerOwnerAccounts.forEach { (p, pw) -> list.add(StoredUserAccount(p, pw)) }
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
            put("peak_price_per_hour", court.peakPricePerHour)
            put("weekend_extra", court.weekendExtra)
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
            put("owner_id", court.ownerId)
            put("description", court.description)
            put("services_encoded", serializeServices(court.services))
            put("bank_bin", court.bankBin)
            put("bank_name", court.bankName)
            put("bank_account", court.bankAccount)
            put("bank_owner", court.bankOwner)
            put("off_peak_discount", court.offPeakDiscountPercent)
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
                val id = c.getString(c.getColumnIndexOrThrow("id"))
                val amenitiesRaw = c.getString(c.getColumnIndexOrThrow("amenities"))
                val servicesRaw = c.getString(c.getColumnIndexOrThrow("services_encoded"))
                val services = deserializeServices(servicesRaw).ifEmpty {
                    BadmiSeedData.defaultServicesForCourt(id)
                }
                list.add(
                    Court(
                        id = id,
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        tag = c.getString(c.getColumnIndexOrThrow("tag")),
                        address = c.getString(c.getColumnIndexOrThrow("address")),
                        district = c.getString(c.getColumnIndexOrThrow("district")),
                        distanceKm = c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                        rating = c.getDouble(c.getColumnIndexOrThrow("rating")),
                        reviewCount = c.getInt(c.getColumnIndexOrThrow("review_count")),
                        pricePerHour = c.getInt(c.getColumnIndexOrThrow("price_per_hour")),
                        peakPricePerHour = c.getInt(c.getColumnIndexOrThrow("peak_price_per_hour")),
                        weekendExtra = c.getInt(c.getColumnIndexOrThrow("weekend_extra")),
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
                        ownerId = c.getString(c.getColumnIndexOrThrow("owner_id")),
                        description = c.getString(c.getColumnIndexOrThrow("description")),
                        services = services,
                        bankBin = c.getString(c.getColumnIndexOrThrow("bank_bin")),
                        bankName = c.getString(c.getColumnIndexOrThrow("bank_name")),
                        bankAccount = c.getString(c.getColumnIndexOrThrow("bank_account")),
                        bankOwner = c.getString(c.getColumnIndexOrThrow("bank_owner")),
                        offPeakDiscountPercent = runCatching { c.getInt(c.getColumnIndexOrThrow("off_peak_discount")) }.getOrDefault(0),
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
            put("author_id", review.authorId)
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
                        authorId = c.getString(c.getColumnIndexOrThrow("author_id")),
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

    // --- Booked Slots & Manager Locks ---
    fun loadSlotLockMap(): Map<String, SlotLockInfo> {
        val map = mutableMapOf<String, SlotLockInfo>()
        readableDatabase.rawQuery("SELECT slot_key, booking_id, lock_type, lock_note FROM $TABLE_BOOKED_SLOTS", null).use { c ->
            while (c.moveToNext()) {
                val key = c.getString(0)
                map[key] = SlotLockInfo(
                    slotKey = key,
                    bookingId = c.getString(1),
                    lockType = SlotLockType.fromCode(c.getString(2)),
                    note = c.getString(3),
                )
            }
        }
        return map
    }

    fun insertBookedSlot(
        courtId: String,
        courtNumber: String,
        dateKey: String,
        timeSlot: String,
        bookingId: String,
        lockType: SlotLockType = SlotLockType.BOOKING,
        lockNote: String = "",
    ) {
        val key = slotKey(courtId, courtNumber, dateKey, timeSlot)
        val cv = ContentValues().apply {
            put("slot_key", key)
            put("court_id", courtId)
            put("court_number", courtNumber)
            put("date_key", dateKey)
            put("time_slot", timeSlot)
            put("booking_id", bookingId)
            put("lock_type", lockType.code)
            put("lock_note", lockNote)
        }
        writableDatabase.insertWithOnConflict(TABLE_BOOKED_SLOTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteSlotByKey(slotKey: String) {
        writableDatabase.delete(TABLE_BOOKED_SLOTS, "slot_key = ?", arrayOf(slotKey))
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
            put("selected_slots", b.selectedSlotTimes.joinToString(LIST_DELIM))
            put("duration_hours", b.durationHours)
            put("total_price", b.totalPrice)
            put("paid_amount", b.paidAmount)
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
        paidAmount: Int? = null,
    ) {
        val cv = ContentValues().apply {
            put("status", status)
            put("payment_status", paymentStatus)
            if (cancelReason.isNotBlank()) put("cancel_reason", cancelReason)
            if (checkedInAt.isNotBlank()) put("checked_in_at", checkedInAt)
            if (paidAmount != null) put("paid_amount", paidAmount)
        }
        writableDatabase.update(TABLE_BOOKINGS, cv, "id = ?", arrayOf(bookingId))
    }

    fun loadBookings(): List<BookingItem> {
        val list = mutableListOf<BookingItem>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_BOOKINGS ORDER BY sort_order DESC", null).use { c ->
            while (c.moveToNext()) {
                val slotsRaw = c.getString(c.getColumnIndexOrThrow("selected_slots"))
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
                        selectedSlotTimes = if (slotsRaw.isBlank()) emptyList() else slotsRaw.split(LIST_DELIM),
                        durationHours = c.getInt(c.getColumnIndexOrThrow("duration_hours")),
                        totalPrice = c.getInt(c.getColumnIndexOrThrow("total_price")),
                        paidAmount = c.getInt(c.getColumnIndexOrThrow("paid_amount")),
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

    // --- Matches, Messages, Ratings ---
    private fun insertOrReplaceMatch(db: SQLiteDatabase, m: MatchItem, sortOrder: Long) {
        val cv = ContentValues().apply {
            put("id", m.id)
            put("sort_order", sortOrder)
            put("title", m.title)
            put("court_id", m.courtId)
            put("court_name", m.courtName)
            put("address", m.address)
            put("date", m.date)
            put("date_key", m.dateKey)
            put("time", m.time)
            put("format", m.format)
            put("skill_level", m.skillLevel)
            put("current_players", m.currentPlayers)
            put("max_players", m.maxPlayers)
            put("fee_per_player", m.feePerPlayer)
            put("host_id", m.hostId)
            put("host_name", m.hostName)
            put("description", m.description)
            put("status", m.status)
            put("is_user_joined", if (m.isUserJoined) 1 else 0)
            put("participants", m.participants.joinToString(LIST_DELIM))
            put("participant_ids", m.participantIds.joinToString(LIST_DELIM))
            put("member_profiles_encoded", serializeMemberProfiles(m.memberProfiles))
            put("rated_by_ids", m.ratedByUserIds.joinToString(LIST_DELIM))
            put("linked_booking_id", m.linkedBookingId)
            put("start_epoch_millis", m.startEpochMillis)
            put("pro_json", serializeMatchProJson(m))
        }
        db.insertWithOnConflict(TABLE_MATCHES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun serializeMatchProJson(m: MatchItem): String = runCatching {
        JSONObject().apply {
            put("isUrgent", m.isUrgent)
            put("requiresApproval", m.requiresApproval)
            put("pinnedMessage", m.pinnedMessage)
            put("pendingRequestIds", JSONArray(m.pendingRequestIds))
            put("waitlistIds", JSONArray(m.waitlistIds))
            put(
                "setScores",
                JSONArray().apply {
                    m.setScores.forEach { s ->
                        put(JSONObject().apply {
                            put("setNumber", s.setNumber)
                            put("teamAScore", s.teamAScore)
                            put("teamBScore", s.teamBScore)
                        })
                    }
                }
            )
            m.activePoll?.let { p ->
                put(
                    "activePoll",
                    JSONObject().apply {
                        put("question", p.question)
                        put(
                            "options",
                            JSONArray().apply {
                                p.options.forEach { opt ->
                                    put(JSONObject().apply {
                                        put("id", opt.id)
                                        put("label", opt.label)
                                        put("voterIds", JSONArray(opt.voterIds))
                                    })
                                }
                            }
                        )
                    }
                )
            }
        }.toString()
    }.getOrDefault("")

    fun saveMatch(match: MatchItem, sortOrder: Long = System.currentTimeMillis()) {
        insertOrReplaceMatch(writableDatabase, match, sortOrder)
    }

    fun loadMatches(): List<MatchItem> {
        val list = mutableListOf<MatchItem>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_MATCHES ORDER BY sort_order DESC", null).use { c ->
            while (c.moveToNext()) {
                val partRaw = c.getString(c.getColumnIndexOrThrow("participants"))
                val idsRaw = c.getString(c.getColumnIndexOrThrow("participant_ids"))
                val ratedRaw = c.getString(c.getColumnIndexOrThrow("rated_by_ids"))
                val membersRaw = c.getString(c.getColumnIndexOrThrow("member_profiles_encoded"))
                val proIdx = c.getColumnIndex("pro_json")
                val proRaw = if (proIdx >= 0) c.getString(proIdx) ?: "" else ""
                val proObj = runCatching { if (proRaw.isNotBlank()) JSONObject(proRaw) else null }.getOrNull()
                val pendingArr = proObj?.optJSONArray("pendingRequestIds")
                val pendingIds = buildList {
                    if (pendingArr != null) for (i in 0 until pendingArr.length()) add(pendingArr.getString(i))
                }
                val waitArr = proObj?.optJSONArray("waitlistIds")
                val waitlistIds = buildList {
                    if (waitArr != null) for (i in 0 until waitArr.length()) add(waitArr.getString(i))
                }
                val scoresArr = proObj?.optJSONArray("setScores")
                val setScores = buildList {
                    if (scoresArr != null) {
                        for (i in 0 until scoresArr.length()) {
                            val s = scoresArr.getJSONObject(i)
                            add(MatchSetScore(s.optInt("setNumber", i + 1), s.optInt("teamAScore"), s.optInt("teamBScore")))
                        }
                    }
                }
                val pollObj = proObj?.optJSONObject("activePoll")
                val activePoll = pollObj?.let { p ->
                    val optsArr = p.optJSONArray("options")
                    val opts = buildList {
                        if (optsArr != null) {
                            for (i in 0 until optsArr.length()) {
                                val o = optsArr.getJSONObject(i)
                                val vArr = o.optJSONArray("voterIds")
                                val voters = buildList {
                                    if (vArr != null) for (j in 0 until vArr.length()) add(vArr.getString(j))
                                }
                                add(MatchPollOption(o.optString("id", "opt_$i"), o.optString("label"), voters))
                            }
                        }
                    }
                    MatchPoll(question = p.optString("question"), options = opts)
                }
                list.add(
                    MatchItem(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        courtId = c.getString(c.getColumnIndexOrThrow("court_id")),
                        courtName = c.getString(c.getColumnIndexOrThrow("court_name")),
                        address = c.getString(c.getColumnIndexOrThrow("address")),
                        date = c.getString(c.getColumnIndexOrThrow("date")),
                        dateKey = c.getString(c.getColumnIndexOrThrow("date_key")),
                        time = c.getString(c.getColumnIndexOrThrow("time")),
                        format = c.getString(c.getColumnIndexOrThrow("format")),
                        skillLevel = c.getString(c.getColumnIndexOrThrow("skill_level")),
                        currentPlayers = c.getInt(c.getColumnIndexOrThrow("current_players")),
                        maxPlayers = c.getInt(c.getColumnIndexOrThrow("max_players")),
                        feePerPlayer = c.getInt(c.getColumnIndexOrThrow("fee_per_player")),
                        hostId = c.getString(c.getColumnIndexOrThrow("host_id")),
                        hostName = c.getString(c.getColumnIndexOrThrow("host_name")),
                        description = c.getString(c.getColumnIndexOrThrow("description")),
                        status = c.getString(c.getColumnIndexOrThrow("status")),
                        isUserJoined = c.getInt(c.getColumnIndexOrThrow("is_user_joined")) == 1,
                        participants = if (partRaw.isBlank()) emptyList() else partRaw.split(LIST_DELIM),
                        participantIds = if (idsRaw.isBlank()) emptyList() else idsRaw.split(LIST_DELIM),
                        memberProfiles = deserializeMemberProfiles(membersRaw),
                        ratedByUserIds = if (ratedRaw.isBlank()) emptyList() else ratedRaw.split(LIST_DELIM),
                        linkedBookingId = c.getString(c.getColumnIndexOrThrow("linked_booking_id")),
                        startEpochMillis = c.getLong(c.getColumnIndexOrThrow("start_epoch_millis")),
                        isUrgent = proObj?.optBoolean("isUrgent", false) ?: false,
                        requiresApproval = proObj?.optBoolean("requiresApproval", false) ?: false,
                        pinnedMessage = proObj?.optString("pinnedMessage", "") ?: "",
                        pendingRequestIds = pendingIds,
                        waitlistIds = waitlistIds,
                        setScores = setScores,
                        activePoll = activePoll,
                    )
                )
            }
        }
        return list
    }

    private fun serializeReactions(map: Map<String, List<String>>): String = runCatching {
        if (map.isEmpty()) return@runCatching ""
        JSONObject().apply {
            map.forEach { (k, v) -> put(k, JSONArray(v)) }
        }.toString()
    }.getOrDefault("")

    private fun deserializeReactions(raw: String): Map<String, List<String>> = runCatching {
        if (raw.isBlank()) return@runCatching emptyMap()
        val obj = JSONObject(raw)
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val arr = obj.optJSONArray(k) ?: continue
                put(k, buildList { for (i in 0 until arr.length()) add(arr.getString(i)) })
            }
        }
    }.getOrDefault(emptyMap())

    private fun insertOrReplaceMatchMessage(db: SQLiteDatabase, msg: MatchMessage, sortOrder: Long) {
        val cv = ContentValues().apply {
            put("id", msg.id)
            put("sort_order", sortOrder)
            put("match_id", msg.matchId)
            put("sender_id", msg.senderId)
            put("sender_name", msg.senderName)
            put("message", msg.message)
            put("time_text", msg.timeText)
            put("is_mine", if (msg.isMine) 1 else 0)
            put("image_uri", msg.imageUri)
            put("reactions_json", serializeReactions(msg.reactions))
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
                val imgIdx = c.getColumnIndex("image_uri")
                val reactIdx = c.getColumnIndex("reactions_json")
                val reactRaw = if (reactIdx >= 0) c.getString(reactIdx) ?: "" else ""
                list.add(
                    MatchMessage(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        matchId = c.getString(c.getColumnIndexOrThrow("match_id")),
                        senderId = c.getString(c.getColumnIndexOrThrow("sender_id")),
                        senderName = c.getString(c.getColumnIndexOrThrow("sender_name")),
                        message = c.getString(c.getColumnIndexOrThrow("message")),
                        timeText = c.getString(c.getColumnIndexOrThrow("time_text")),
                        isMine = c.getInt(c.getColumnIndexOrThrow("is_mine")) == 1,
                        imageUri = if (imgIdx >= 0) c.getString(imgIdx) ?: "" else "",
                        reactions = deserializeReactions(reactRaw),
                    )
                )
            }
        }
        return list
    }

    fun saveMatchRating(rating: MatchRating) {
        val cv = ContentValues().apply {
            put("match_id", rating.matchId)
            put("user_id", rating.userId)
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
                        userId = c.getString(c.getColumnIndexOrThrow("user_id")),
                        rating = c.getDouble(c.getColumnIndexOrThrow("rating")),
                        comment = c.getString(c.getColumnIndexOrThrow("comment")),
                        tags = if (tagsRaw.isBlank()) emptyList() else tagsRaw.split(LIST_DELIM),
                    )
                )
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
            put("user_id", n.userId)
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
                        userId = c.getString(c.getColumnIndexOrThrow("user_id")),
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
