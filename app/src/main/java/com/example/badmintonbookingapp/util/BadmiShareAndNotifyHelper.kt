package com.example.badmintonbookingapp.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.badmintonbookingapp.MainActivity
import com.example.badmintonbookingapp.R
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.ui.components.BadmiQrEncoder
import com.example.badmintonbookingapp.ui.components.formatCurrency
import java.io.File
import java.io.FileOutputStream

object BadmiShareAndNotifyHelper {
    private const val CHANNEL_ID = "badmispot_reminders"
    private const val CHANNEL_REMINDER_ID = "badmispot_reminders_1h"

    fun shareMatchInvite(context: Context, match: MatchItem, lat: Double?, lng: Double?) {
        val mapLink = if (lat != null && lng != null) {
            "\nBản đồ: https://www.google.com/maps/search/?api=1&query=$lat,$lng"
        } else ""
        val verifiedTag = if (match.hasVerifiedCourtBooking) " [Đã đặt sân]" else ""
        val text = buildString {
            appendLine("KÈO CẦU LÔNG BADMISPOT$verifiedTag")
            appendLine("Trận: ${match.title}")
            appendLine("Sân: ${match.courtName} (${match.address})")
            appendLine("Thời gian: ${match.date} • ${match.time}")
            appendLine("Trình độ: ${match.skillLevel} • Thể thức: ${match.format}")
            appendLine("Hiện có: ${match.currentPlayers}/${match.maxPlayers} người (Còn ${match.availableSlots} chỗ)")
            append("Chi phí dự kiến: ${formatCurrency(match.feePerPlayer)}/người$mapLink")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Mời ghép kèo: ${match.title}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Chia sẻ kèo qua"))
    }

    fun shareBookingTicket(context: Context, booking: BookingItem) {
        val text = buildString {
            appendLine("VÉ ĐẶT SÂN BADMISPOT (${booking.bookingCode})")
            appendLine("Sân: ${booking.courtName} - ${booking.courtNumber}")
            appendLine("Địa chỉ: ${booking.address}")
            appendLine("Thời gian: ${booking.date} • ${booking.timeSlot}")
            appendLine("Tổng tiền: ${formatCurrency(booking.totalPrice)} (${booking.paymentStatus})")
            if (booking.extrasSummary.isNotBlank()) appendLine("Thuê tại quầy: ${booking.extrasSummary}")
            append("Mã QR Check-in: ${booking.qrCode}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Vé đặt sân ${booking.bookingCode}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Chia sẻ vé đặt sân"))
    }

    fun saveQrToGallery(context: Context, payload: String, fileNamePrefix: String): Boolean {
        return runCatching {
            val matrix = BadmiQrEncoder.encode(payload)
            val n = matrix.size
            val scale = 18
            val quiet = 3
            val imgSize = (n + quiet * 2) * scale
            val bmp = Bitmap.createBitmap(imgSize, imgSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.WHITE)
            val paint = Paint().apply {
                color = Color.parseColor("#0A2E20")
                style = Paint.Style.FILL
            }
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (matrix[r][c]) {
                        val left = ((c + quiet) * scale).toFloat()
                        val top = ((r + quiet) * scale).toFloat()
                        canvas.drawRect(left, top, left + scale, top + scale, paint)
                    }
                }
            }

            val displayName = "${fileNamePrefix}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BadmiSpot")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "BadmiSpot"
                ).apply { if (!exists()) mkdirs() }
                FileOutputStream(File(dir, displayName)).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            bmp.recycle()
            true
        }.getOrDefault(false)
    }

    fun showBookingConfirmationNotification(context: Context, booking: BookingItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Nhắc lịch ra sân BadmiSpot",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Thông báo xác nhận đặt sân và nhắc giờ ra sân trước 60 phút / 15 phút"
                }
                nm.createNotificationChannel(channel)
            }
            val openAppIntent = PendingIntent.getActivity(
                context,
                booking.bookingCode.hashCode(),
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Đặt sân thành công (${booking.bookingCode})")
                .setContentText("${booking.courtName} • ${booking.courtNumber} • ${booking.date} ${booking.timeSlot}")
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        "Lịch tại ${booking.courtName} (${booking.courtNumber}) vào ${booking.date} ${booking.timeSlot} đã được giữ. Nhớ mang vợt & mở mã QR ${booking.qrCode} trước giờ chơi 15 phút."
                    )
                )
                .setContentIntent(openAppIntent)
                .setAutoCancel(true)
                .build()
            nm.notify(booking.bookingCode.hashCode(), notif)
        }
    }

    fun showOneHourReminderNotification(context: Context, booking: BookingItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_REMINDER_ID,
                    "Nhắc giờ ra sân trước 1 tiếng",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo nhắc giờ ra sân trên điện thoại trước giờ chơi 60 phút"
                }
                nm.createNotificationChannel(channel)
            }
            val openAppIntent = PendingIntent.getActivity(
                context,
                ("rem_${booking.bookingCode}").hashCode(),
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_REMINDER_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentTitle("Sắp tới giờ ra sân sau 1 tiếng! (${booking.bookingCode})")
                .setContentText("${booking.courtName} • ${booking.courtNumber} • ${booking.timeSlot}")
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        "Còn 1 tiếng nữa tới lịch đánh tại ${booking.courtName} (${booking.courtNumber}) lúc ${booking.timeSlot}. Địa chỉ: ${booking.address}. Chuẩn bị vợt và mã QR ${booking.qrCode} để check-in nhé!"
                    )
                )
                .setContentIntent(openAppIntent)
                .setAutoCancel(true)
                .build()
            nm.notify(("rem_${booking.bookingCode}").hashCode(), notif)
        }
    }
}
