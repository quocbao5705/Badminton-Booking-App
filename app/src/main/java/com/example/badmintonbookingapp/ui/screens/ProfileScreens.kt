package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onNavigateToEditProfile: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToVouchers: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToCourtDetail: (String) -> Unit,
    onNavigateToManagerDashboard: () -> Unit = {}
) {
    val user = BadmiData.sampleUser
    val favCount = BadmiData.sampleCourts.count { it.isFavorite }
    val voucherCount = BadmiData.sampleVouchers.count { it.remainingUses > 0 }
    val orderCount = BadmiData.myOrders.size
    val unreadNotif = BadmiData.getUnreadNotificationCount()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BadmiBackground)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 90.dp)
    ) {
        BadmiTopBar(
            title = "Hồ sơ cá nhân",
            showBack = false,
            actions = {
                IconButton(onClick = onNavigateToSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Cài đặt",
                        tint = BadmiTextPrimary
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(BadmiPrimaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "B",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextAccent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = user.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Text(
                text = "${user.phone} • ${user.email}",
                fontSize = 12.sp,
                color = BadmiTextSecondary
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BadmiBadge(text = user.skillLevel)
                BadmiBadge(
                    text = "⭐ ${user.loyaltyPoints} điểm",
                    containerColor = BadmiOrangeLight,
                    contentColor = BadmiOrange
                )
            }

            if (user.authProvider == "email" && !user.isEmailVerified) {
                Spacer(modifier = Modifier.height(8.dp))
                var showOtpVerifyDialog by remember { mutableStateOf(false) }
                TextButton(
                    onClick = {
                        scope.launch {
                            BadmiData.resendEmailOtp()
                            showOtpVerifyDialog = true
                        }
                    }
                ) {
                    Text("⚠️ Gmail chưa xác thực • Bấm nhập mã OTP 6 số", fontSize = 11.sp, color = BadmiOrange, fontWeight = FontWeight.SemiBold)
                }
                if (showOtpVerifyDialog) {
                    var otpInput by remember { mutableStateOf("") }
                    var otpErr by remember { mutableStateOf<String?>(null) }
                    AlertDialog(
                        onDismissRequest = { showOtpVerifyDialog = false },
                        title = { Text("Xác thực Gmail bằng OTP", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Mã OTP của ${user.email}: ${BadmiData.currentEmailOtp}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiPrimary)
                                OutlinedTextField(
                                    value = otpInput,
                                    onValueChange = {
                                        otpInput = it.filter { ch -> ch.isDigit() }.take(6)
                                        otpErr = null
                                    },
                                    label = { Text("Nhập 6 chữ số OTP") },
                                    singleLine = true
                                )
                                if (otpErr != null) {
                                    Text(otpErr!!, color = BadmiDanger, fontSize = 12.sp)
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    scope.launch {
                                        BadmiData.verifyEmailOtp(otpInput)
                                            .onSuccess {
                                                showOtpVerifyDialog = false
                                                Toast.makeText(context, "Đã xác thực Gmail thành công!", Toast.LENGTH_SHORT).show()
                                            }
                                            .onFailure { otpErr = it.message }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary)
                            ) {
                                Text("Xác nhận")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showOtpVerifyDialog = false }) { Text("Đóng") }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BadmiSurface, RoundedCornerShape(16.dp))
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatColumn(number = "${user.matchesPlayed}", label = "Trận đã đấu")
                VerticalDivider(modifier = Modifier.height(36.dp), color = BadmiBorderLight)
                StatColumn(number = "${user.hoursPlayed}h", label = "Giờ ra sân")
                VerticalDivider(modifier = Modifier.height(36.dp), color = BadmiBorderLight)
                StatColumn(number = "${user.punctualityRate}%", label = "Đúng hẹn")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileMenuItem(
                icon = Icons.Default.QrCodeScanner,
                title = "Quầy Lễ tân & Quản lý Cụm Sân",
                subtitle = if (user.isManager) "Đang đăng nhập quyền Chủ sân • Soát vé QR & Doanh thu" else "Mở cổng soát vé QR, doanh thu & điều phối đơn hàng",
                onClick = onNavigateToManagerDashboard
            )
            ProfileMenuItem(
                icon = Icons.Outlined.Person,
                title = "Chỉnh sửa thông tin",
                subtitle = "Tên, số điện thoại, địa chỉ, phong cách chơi",
                onClick = onNavigateToEditProfile
            )
            ProfileMenuItem(
                icon = Icons.Outlined.ShoppingBag,
                title = "Đơn hàng BadmiStore",
                subtitle = "$orderCount đơn hàng đã đặt",
                onClick = onNavigateToOrders
            )
            ProfileMenuItem(
                icon = Icons.Outlined.FavoriteBorder,
                title = "Sân đấu yêu thích",
                subtitle = "$favCount sân đã đánh dấu",
                onClick = onNavigateToFavorites
            )
            ProfileMenuItem(
                icon = Icons.Outlined.ConfirmationNumber,
                title = "Ví mã giảm giá & Khuyến mãi",
                subtitle = "$voucherCount mã khả dụng • Nhập thêm mã mới",
                onClick = onNavigateToVouchers
            )
            ProfileMenuItem(
                icon = Icons.Outlined.Notifications,
                title = "Thông báo hệ thống",
                subtitle = if (unreadNotif > 0) "$unreadNotif thông báo chưa đọc" else "Đã xem tất cả thông báo",
                onClick = onNavigateToNotifications
            )
            ProfileMenuItem(
                icon = Icons.Outlined.Settings,
                title = "Cài đặt, Đa tài khoản & Dữ liệu",
                subtitle = "Dark Mode, chuyển nhanh tài khoản, khôi phục SQLite",
                onClick = onNavigateToSettings
            )
        }
    }
}

@Composable
fun StatColumn(number: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = number,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = BadmiPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = BadmiTextSecondary
        )
    }
}

@Composable
fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    BadmiCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(BadmiPrimaryLight, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BadmiPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BadmiTextPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = BadmiTextSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = BadmiTextMuted,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun EditProfileScreen(
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val currentUser = BadmiData.sampleUser
    var name by remember { mutableStateOf(currentUser.name) }
    var phone by remember { mutableStateOf(currentUser.phone) }
    var email by remember { mutableStateOf(currentUser.email) }
    var address by remember { mutableStateOf(currentUser.address) }
    var handedness by remember { mutableStateOf(currentUser.handedness) }
    var style by remember { mutableStateOf(currentUser.playStyle) }
    var skillLevel by remember { mutableStateOf(currentUser.skillLevel) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Chỉnh sửa hồ sơ",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    BadmiButton(
                        text = "Lưu thay đổi",
                        enabled = name.isNotBlank() && phone.isNotBlank(),
                        onClick = {
                            BadmiData.updateUserProfile(
                                name = name.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                skillLevel = skillLevel,
                                playStyle = style,
                                handedness = handedness,
                                address = address.trim()
                            )
                            Toast.makeText(context, "Đã cập nhật hồ sơ thành công!", Toast.LENGTH_SHORT).show()
                            onSaveSuccess()
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Họ và tên", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Text("Số điện thoại", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Text("Email", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Text("Địa chỉ mặc định", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Text("Trình độ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Mới làm quen", "Trung bình", "Trung bình khá (B+)", "Bán chuyên / Thi đấu").forEach { lvl ->
                    BadmiChip(text = lvl, isSelected = skillLevel == lvl, onClick = { skillLevel = lvl })
                }
            }

            Text("Tay thuận", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Tay phải", "Tay trái").forEach { h ->
                    BadmiChip(text = h, isSelected = handedness == h, onClick = { handedness = h })
                }
            }

            Text("Lối chơi sở trường", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("Tấn công", "Phòng thủ phản tạt", "Tấn công / Công thủ toàn diện").forEach { s ->
                    BadmiChip(text = s, isSelected = style == s, onClick = { style = s })
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    onBackClick: () -> Unit,
    onNavigateToCourtDetail: (String) -> Unit,
    onNavigateToBookingSlot: (String) -> Unit = onNavigateToCourtDetail
) {
    val favorites = BadmiData.sampleCourts.filter { it.isFavorite }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Sân đấu yêu thích",
                subtitle = "${favorites.size} sân bạn đã đánh dấu",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        if (favorites.isEmpty()) {
            Box(modifier = Modifier.padding(innerPadding)) {
                EmptyStateView(
                    title = "Chưa có sân yêu thích",
                    subtitle = "Hãy nhấn biểu tượng trái tim ở trang chi tiết sân để lưu sân quen thuộc của bạn."
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            favorites.forEach { court ->
                CourtSummaryCard(
                    court = court,
                    onClick = { onNavigateToCourtDetail(court.id) },
                    onBookClick = { onNavigateToBookingSlot(court.id) }
                )
            }
        }
    }
}

@Composable
fun VouchersScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    var promoInput by remember { mutableStateOf("") }
    var promoMessage by remember { mutableStateOf<String?>(null) }
    var isPromoError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Mã ưu đãi của bạn",
                subtitle = "Nhập mã khuyến mãi hoặc chọn áp dụng tự động",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BadmiCard {
                Text("Nhập mã khuyến mãi mới", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Gợi ý mã tặng thêm: TANTHU30K, CLB40K", fontSize = 11.sp, color = BadmiTextSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = {
                            promoInput = it
                            promoMessage = null
                        },
                        placeholder = { Text("Nhập mã ưu đãi...", fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            BadmiData.claimPromoCode(promoInput)
                                .onSuccess { v ->
                                    isPromoError = false
                                    promoMessage = "Đã lưu và chọn mã ${v.code} (-${formatCurrency(v.discountAmount)})!"
                                    promoInput = ""
                                }
                                .onFailure { err ->
                                    isPromoError = true
                                    promoMessage = err.message
                                }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary)
                    ) {
                        Text("Lưu mã")
                    }
                }
                if (promoMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = promoMessage!!,
                        fontSize = 12.sp,
                        color = if (isPromoError) BadmiDanger else BadmiPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            BadmiData.sampleVouchers.forEach { voucher ->
                val scopeLabel = when (voucher.scope) {
                    "BOOKING" -> "Đặt sân"
                    "SHOP" -> "BadmiStore"
                    else -> "Mọi dịch vụ"
                }
                BadmiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BadmiBadge(text = voucher.discountText)
                                BadmiBadge(
                                    text = voucher.code,
                                    containerColor = BadmiSurfaceVariant,
                                    contentColor = BadmiTextPrimary
                                )
                                BadmiBadge(
                                    text = "$scopeLabel • Còn ${voucher.remainingUses}",
                                    containerColor = BadmiMintSoft,
                                    contentColor = BadmiTextAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = voucher.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = BadmiTextPrimary
                            )
                            Text(
                                text = "Đơn tối thiểu: ${formatCurrency(voucher.minSpend)} • HSD: ${voucher.expiryDate}",
                                fontSize = 11.sp,
                                color = BadmiTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val res = BadmiData.selectVoucher(voucher.code)
                                val msg = if (res != null) "Đã chọn mã ${voucher.code}" else "Đã bỏ chọn mã ${voucher.code}"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            enabled = voucher.remainingUses > 0,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (voucher.isSelected) BadmiMint else BadmiPrimary
                            )
                        ) {
                            Text(
                                text = when {
                                    voucher.remainingUses <= 0 -> "Hết lượt"
                                    voucher.isSelected -> "Đang chọn"
                                    else -> "Dùng ngay"
                                },
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(onBackClick: () -> Unit) {
    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Thông báo",
                subtitle = "Cập nhật lịch đặt, kèo đấu & ưu đãi",
                onBackClick = onBackClick,
                actions = {
                    TextButton(onClick = { BadmiData.markAllNotificationsAsRead() }) {
                        Text("Đánh dấu đã đọc", fontSize = 12.sp, color = BadmiPrimary)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BadmiData.sampleNotifications.forEach { notif ->
                BadmiCard(onClick = { BadmiData.markNotificationAsRead(notif.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!notif.isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(BadmiDanger, CircleShape)
                                )
                            }
                            BadmiBadge(text = notif.category)
                        }
                        Text(text = notif.timeAgo, fontSize = 11.sp, color = BadmiTextMuted)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = notif.title,
                        fontWeight = if (notif.isRead) FontWeight.SemiBold else FontWeight.Bold,
                        fontSize = 14.sp,
                        color = BadmiTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = notif.message,
                        fontSize = 12.sp,
                        color = BadmiTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onLogout: () -> Unit
) {
    val settings = BadmiData.appSettings
    val activeUser = BadmiData.sampleUser
    val allUsers = BadmiData.getAllRegisteredUsers()
    val context = LocalContext.current
    var showTermsDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Cài đặt & Hỗ trợ",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BadmiCard {
                Text("Chuyển nhanh tài khoản trên máy (${allUsers.size} tài khoản)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Hỗ trợ kiểm thử nhanh giữa vai trò Người chơi và Chủ sân / Lễ tân:", fontSize = 11.sp, color = BadmiTextSecondary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allUsers.forEach { acc ->
                        BadmiChip(
                            text = "${acc.name} (${if (acc.isManager) "Chủ sân" else "Người chơi"})",
                            isSelected = acc.id == activeUser.id,
                            onClick = {
                                BadmiData.switchAccountForDemo(acc.id)
                                Toast.makeText(context, "Đã chuyển sang ${acc.name}", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }

            BadmiCard {
                Text("Thông báo & Giao diện", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Thông báo nhắc giờ ra sân",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { BadmiData.updateSettings(notificationsEnabled = it) }
                )
                SettingToggleRow(
                    title = "Âm thanh hiệu ứng trong app",
                    checked = settings.soundEnabled,
                    onCheckedChange = { BadmiData.updateSettings(soundEnabled = it) }
                )
                SettingToggleRow(
                    title = "Chế độ nền tối (Dark Mode)",
                    checked = settings.darkModeEnabled,
                    onCheckedChange = { BadmiData.updateSettings(darkModeEnabled = it) }
                )
                SettingToggleRow(
                    title = "Hiện nút Demo bản đồ 30+ màn hình Figma",
                    checked = settings.demoInspectorEnabled,
                    onCheckedChange = { BadmiData.updateSettings(demoInspectorEnabled = it) }
                )
            }

            BadmiCard {
                Text("Trạng thái Đồng bộ Đám mây (Firebase)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                val isCloud = BadmiData.isFirebaseConnected
                BadmiBadge(
                    text = if (isCloud) "☁️ Đã kết nối Cloud Firestore Realtime" else "💾 Đang dùng Cache cục bộ (Chưa có google-services.json)",
                    containerColor = if (isCloud) BadmiMintSoft else BadmiOrangeLight,
                    contentColor = if (isCloud) BadmiTextAccent else BadmiOrange
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isCloud) {
                        "Dữ liệu đặt sân, phòng chờ ghép trận, đánh giá và đơn hàng đang được đồng bộ thời gian thực giữa tất cả người dùng qua Firebase."
                    } else {
                        "Để kích hoạt đồng bộ nhiều người dùng qua Firebase Auth & Firestore, hãy thêm tệp app/google-services.json theo hướng dẫn trong FIREBASE_SETUP.md."
                    },
                    fontSize = 12.sp,
                    color = BadmiTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                BadmiOutlinedButton(
                    text = "Khôi phục dữ liệu mẫu cục bộ",
                    onClick = { showResetDialog = true }
                )
            }

            BadmiCard(onClick = { showTermsDialog = true }) {
                Text("Hỗ trợ & Thông tin", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(label = "Hotline CSKH", value = "1900 1910 228")
                InfoRow(label = "Kiến trúc ứng dụng", value = "MVVM + Firebase Firestore + GPS")
                InfoRow(label = "Điều khoản dịch vụ", value = "Bấm để xem →", valueColor = BadmiPrimary)
            }

            Spacer(modifier = Modifier.height(10.dp))
            BadmiOutlinedButton(
                text = "Đăng xuất tài khoản",
                borderColor = BadmiDanger,
                contentColor = BadmiDanger,
                onClick = {
                    BadmiData.logout()
                    onLogout()
                }
            )
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Điều khoản dịch vụ BadmiSpot", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "1. Đặt sân: Người chơi có thể hủy lịch trước 4 giờ để hoàn 100% phí và tự động giải phóng khung giờ.\n" +
                        "2. Ghép trận: Thành viên tham gia mới được vào Phòng chờ trò chuyện và đánh giá sau trận.\n" +
                        "3. Lưu trữ: Ứng dụng vận hành theo mô hình Offline-First với 13 bảng SQLite chuẩn hóa.",
                    fontSize = 13.sp,
                    color = BadmiTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { showTermsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary)
                ) {
                    Text("Đã hiểu")
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Khôi phục dữ liệu mẫu?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Toàn bộ lịch đặt sân, kèo đấu, giỏ hàng và danh sách tài khoản sẽ được đưa về trạng thái ban đầu để chuẩn bị demo.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        BadmiData.resetDataToSeed()
                        BadmiData.switchAccountForDemo("user_1")
                        showResetDialog = false
                        Toast.makeText(context, "Đã khôi phục dữ liệu mẫu!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BadmiDanger)
                ) {
                    Text("Khôi phục", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 13.sp, color = BadmiTextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = BadmiPrimary)
        )
    }
}
