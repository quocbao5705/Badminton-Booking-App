package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.data.BadmiRepository
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiEmailService
import com.example.badmintonbookingapp.util.EmailJsConfig
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onNavigateToEditProfile: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToVouchers: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToCourtDetail: (String) -> Unit,
    onNavigateToManagerDashboard: () -> Unit = {},
    onNavigateToLogin: () -> Unit = {}
) {
    val user = BadmiData.sampleUser
    val partnerManager = BadmiData.activePartnerManager
    val isPartnerOn = partnerManager != null
    val isLoggedIn = BadmiData.isLoggedIn
    val favCount = if (isLoggedIn) BadmiData.sampleCourts.count { it.isFavorite } else 0
    val voucherCount = if (isLoggedIn) BadmiData.sampleVouchers.count { it.remainingUses > 0 } else 0
    val unreadNotif = if (isLoggedIn) BadmiData.getUnreadNotificationCount() else 0
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showPartnerAuthDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BadmiBackground)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        BadmiTopBar(
            title = "Hồ sơ người chơi",
            showBack = false,
            actions = {
                BadmiTactileIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Cài đặt",
                    onClick = onNavigateToSettings,
                    size = 38.dp,
                    iconSize = 19.dp,
                    containerColor = BadmiSurface,
                    contentColor = BadmiTextPrimary,
                    borderColor = BadmiBorder,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!BadmiData.isLoggedIn) {
                BadmiCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorderColor = BadmiPrimary
                ) {
                    Text(
                        text = "Bạn đang ở chế độ Khách",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Đăng nhập để lưu lịch đặt sân, tạo kèo ghép trận, nhận ưu đãi và đồng bộ chỉ số kỹ năng.",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    BadmiButton(
                        text = "Đăng nhập / Tạo tài khoản",
                        onClick = onNavigateToLogin
                    )
                }
            } else {

            BadmiUserAvatar(
                name = user.name,
                avatarUri = user.avatarUri,
                size = 86.dp,
                ringColor = BadmiPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = user.name,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            if (user.nickname.isNotBlank()) {
                Text(
                    text = "@${user.nickname} • ${user.heightCm} cm • ${user.playStyle}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BadmiPrimary
                )
            }
            Text(
                text = "${user.phone} • ${user.email}",
                fontSize = 12.sp,
                color = BadmiTextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BadmiBadge(text = user.skillLevel)
                BadmiBadge(
                    text = "${user.loyaltyPoints} điểm thưởng",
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
                    Text("Gmail chưa xác thực • Bấm nhập mã OTP 6 số", fontSize = 11.sp, color = BadmiOrange, fontWeight = FontWeight.SemiBold)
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
                            BadmiCompactButton(
                                text = "Xác nhận",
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
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            )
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
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Nút gạt Chế độ Chủ sân Đối tác (yêu cầu tài khoản & mật khẩu riêng do App cấp)
            BadmiCard(
                isSelected = isPartnerOn,
                onClick = {
                    if (isPartnerOn) onNavigateToManagerDashboard() else showPartnerAuthDialog = true
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(if (isPartnerOn) BadmiPrimary else BadmiPrimaryLight, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPartnerOn) Icons.Default.Storefront else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isPartnerOn) Color.White else BadmiPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chế độ Chủ sân Đối tác",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary
                        )
                        Text(
                            text = if (isPartnerOn) {
                                "Đã mở khóa: ${partnerManager.name} • Bấm để quản lý sân →"
                            } else {
                                "Gạt bật & nhập tài khoản Chủ sân do BadmiSpot cấp"
                            },
                            fontSize = 11.sp,
                            color = if (isPartnerOn) BadmiPrimary else BadmiTextSecondary
                        )
                    }
                    Switch(
                        checked = isPartnerOn,
                        onCheckedChange = { turnOn ->
                            if (turnOn) {
                                showPartnerAuthDialog = true
                            } else {
                                BadmiData.exitPartnerPortal()
                                Toast.makeText(context, "Đã tắt Chế độ Chủ sân Đối tác.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = BadmiPrimary)
                    )
                }
            }

            if (isLoggedIn) {
                ProfileMenuItem(
                    icon = Icons.Outlined.Person,
                    title = "Chỉnh sửa hồ sơ cầu lông & Ảnh đại diện",
                    subtitle = "Chiều cao ${user.heightCm}cm • ${user.handedness} • ${user.playStyle}",
                    onClick = onNavigateToEditProfile
                )
                ProfileMenuItem(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = "Sân đối tác yêu thích",
                    subtitle = "$favCount sân đã đánh dấu",
                    onClick = onNavigateToFavorites
                )
                ProfileMenuItem(
                    icon = Icons.Outlined.ConfirmationNumber,
                    title = "Ví mã ưu đãi & Đổi điểm thưởng",
                    subtitle = "$voucherCount mã khả dụng • Đang có ${user.loyaltyPoints} điểm",
                    onClick = onNavigateToVouchers
                )
                ProfileMenuItem(
                    icon = Icons.Outlined.Notifications,
                    title = "Thông báo hệ thống",
                    subtitle = if (unreadNotif > 0) "$unreadNotif thông báo chưa đọc" else "Đã xem tất cả thông báo",
                    onClick = onNavigateToNotifications
                )
            }
            ProfileMenuItem(
                icon = Icons.Outlined.Settings,
                title = "Cài đặt ứng dụng & Giao diện",
                subtitle = "Dark Mode, thông báo, đồng bộ đám mây, đăng xuất",
                onClick = onNavigateToSettings
            )
        }
    }

    if (showPartnerAuthDialog) {
        PartnerPortalAuthDialog(
            onDismiss = { showPartnerAuthDialog = false },
            onAuthenticated = { manager ->
                showPartnerAuthDialog = false
                Toast.makeText(context, "Xin chào ${manager.name}!", Toast.LENGTH_SHORT).show()
                onNavigateToManagerDashboard()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartnerPortalAuthDialog(
    onDismiss: () -> Unit,
    onAuthenticated: (com.example.badmintonbookingapp.model.UserProfile) -> Unit
) {
    var partnerAccount by remember { mutableStateOf("") }
    var partnerPassword by remember { mutableStateOf("") }
    var pwdVisible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BadmiSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = BadmiPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Xác thực Chủ sân Đối tác", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = BadmiTextPrimary)
            }
            Text(
                text = "Chỉ tài khoản & mật khẩu Chủ sân do BadmiSpot cấp riêng cho từng cụm sân mới có quyền truy cập trang quản lý.",
                fontSize = 12.sp,
                color = BadmiTextSecondary
            )
            OutlinedTextField(
                value = partnerAccount,
                onValueChange = {
                    partnerAccount = it
                    errorMsg = null
                },
                label = { Text("Tài khoản / Email Chủ sân") },
                placeholder = { Text("VD: bt1@badmispot.vn") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = partnerPassword,
                onValueChange = {
                    partnerPassword = it
                    errorMsg = null
                },
                label = { Text("Mật khẩu được cấp") },
                singleLine = true,
                visualTransformation = if (pwdVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { pwdVisible = !pwdVisible }) {
                        Icon(
                            imageVector = if (pwdVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Hiện/ẩn mật khẩu"
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Surface(
                    color = BadmiDangerLight,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg!!,
                        color = BadmiDanger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadmiOutlinedButton(
                    text = "Hủy",
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.8f)
                )
                BadmiButton(
                    text = "Mở Cổng Chủ sân",
                    onClick = {
                        BadmiData.authenticatePartnerPortal(partnerAccount, partnerPassword)
                            .onSuccess { onAuthenticated(it) }
                            .onFailure { errorMsg = it.message }
                    },
                    modifier = Modifier.weight(1.2f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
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
    var name by remember(currentUser.id) { mutableStateOf(currentUser.name) }
    var nickname by remember(currentUser.id) { mutableStateOf(currentUser.nickname) }
    var avatarUri by remember(currentUser.id) { mutableStateOf(currentUser.avatarUri) }
    var heightText by remember(currentUser.id) { mutableStateOf(currentUser.heightCm.toString()) }
    var phone by remember(currentUser.id) { mutableStateOf(currentUser.phone) }
    var email by remember(currentUser.id) { mutableStateOf(currentUser.email) }
    var address by remember(currentUser.id) { mutableStateOf(currentUser.address) }
    var handedness by remember(currentUser.id) { mutableStateOf(currentUser.handedness) }
    var style by remember(currentUser.id) { mutableStateOf(currentUser.playStyle) }
    var skillLevel by remember(currentUser.id) { mutableStateOf(currentUser.skillLevel) }
    var strengths by remember(currentUser.id) { mutableStateOf(currentUser.strengths) }
    var weaknesses by remember(currentUser.id) { mutableStateOf(currentUser.weaknesses) }
    var racketModel by remember(currentUser.id) { mutableStateOf(currentUser.racketModel) }
    var bio by remember(currentUser.id) { mutableStateOf(currentUser.bio) }
    var skillSmash by remember(currentUser.id) { mutableIntStateOf(currentUser.skillSmash) }
    var skillDefense by remember(currentUser.id) { mutableIntStateOf(currentUser.skillDefense) }
    var skillNet by remember(currentUser.id) { mutableIntStateOf(currentUser.skillNet) }
    var skillFootwork by remember(currentUser.id) { mutableIntStateOf(currentUser.skillFootwork) }
    var skillStamina by remember(currentUser.id) { mutableIntStateOf(currentUser.skillStamina) }
    var stringType by remember(currentUser.id) { mutableStateOf(currentUser.stringType) }
    var stringTensionText by remember(currentUser.id) { mutableStateOf(currentUser.stringTensionKg.toString()) }
    var lastStrungDate by remember(currentUser.id) { mutableStateOf(currentUser.lastStrungDate) }
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = saveAvatarImageToInternalStorage(context, uri)
            if (savedPath != null) {
                avatarUri = savedPath
                Toast.makeText(context, "Đã cập nhật ảnh đại diện mới!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Không thể đọc ảnh này, vui lòng chọn ảnh khác.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val quickStrengths = listOf("Đập cầu mạnh", "Bắt lưới nhanh", "Thể lực bền", "Bao sân sau tốt", "Điều cầu hiểm", "Giao cầu ổn định")
    val quickWeaknesses = listOf("Trái tay yếu", "Hay lỗi giao cầu", "Phản tạt tầm thấp", "Hụt hơi set 3", "Bỏ nhỏ chưa đều")

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = "Hồ sơ cầu lông của bạn",
                subtitle = "Hiển thị công khai khi ghép trận với đồng đội",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    BadmiButton(
                        text = "Lưu hồ sơ cầu lông",
                        enabled = name.isNotBlank() && phone.isNotBlank(),
                        onClick = {
                            val cleanName = name.trim()
                            val cleanPhone = phone.trim().replace(" ", "")
                            val cleanEmail = email.trim()
                            val parsedHeight = heightText.toIntOrNull()
                            val parsedTension = stringTensionText.replace(',', '.').toDoubleOrNull()
                            when {
                                cleanName.length < 2 -> {
                                    Toast.makeText(context, "Họ và tên cần tối thiểu 2 ký tự.", Toast.LENGTH_SHORT).show()
                                }
                                cleanPhone.isNotBlank() && !cleanPhone.matches(Regex("^0\\d{9}$")) -> {
                                    Toast.makeText(context, "Số điện thoại liên hệ phải gồm 10 chữ số bắt đầu bằng số 0.", Toast.LENGTH_SHORT).show()
                                }
                                cleanEmail.isNotBlank() && (!cleanEmail.contains("@") || !cleanEmail.contains(".")) -> {
                                    Toast.makeText(context, "Địa chỉ Email chưa đúng định dạng.", Toast.LENGTH_SHORT).show()
                                }
                                parsedHeight != null && (parsedHeight < 130 || parsedHeight > 220) -> {
                                    Toast.makeText(context, "Chiều cao hợp lệ từ 130 đến 220 cm.", Toast.LENGTH_SHORT).show()
                                }
                                parsedTension != null && (parsedTension < 8.0 || parsedTension > 15.0) -> {
                                    Toast.makeText(context, "Mức căng cước hợp lệ từ 8.0 đến 15.0 kg.", Toast.LENGTH_SHORT).show()
                                }
                                else -> {
                                    BadmiData.updateUserProfile(
                                        name = cleanName,
                                        nickname = nickname.trim(),
                                        avatarUri = avatarUri,
                                        heightCm = parsedHeight?.coerceIn(130, 220) ?: 172,
                                        phone = phone.trim(),
                                        email = cleanEmail,
                                        skillLevel = skillLevel,
                                        playStyle = style,
                                        handedness = handedness,
                                        strengths = strengths.trim(),
                                        weaknesses = weaknesses.trim(),
                                        racketModel = racketModel.trim(),
                                        bio = bio.trim(),
                                        address = address.trim(),
                                        skillSmash = skillSmash,
                                        skillDefense = skillDefense,
                                        skillNet = skillNet,
                                        skillFootwork = skillFootwork,
                                        skillStamina = skillStamina,
                                        stringType = stringType.trim(),
                                        stringTensionKg = parsedTension?.coerceIn(8.0, 15.0) ?: 10.5,
                                        lastStrungDate = lastStrungDate.trim()
                                    )
                                    Toast.makeText(context, "Đã cập nhật hồ sơ thành công!", Toast.LENGTH_SHORT).show()
                                    onSaveSuccess()
                                }
                            }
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
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar Picker + Presets
            BadmiCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        BadmiUserAvatar(
                            name = name.ifBlank { currentUser.name },
                            avatarUri = avatarUri,
                            size = 92.dp,
                            ringColor = BadmiPrimary
                        )
                        Surface(
                            color = BadmiPrimary,
                            shape = CircleShape,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(32.dp)
                                .border(2.dp, Color.White, CircleShape)
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Đổi ảnh đại diện",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiCompactOutlinedButton(
                        text = "Chọn ảnh đại diện từ thư viện máy",
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        borderColor = BadmiPrimary.copy(alpha = 0.4f),
                        contentColor = BadmiPrimaryText,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    )
                    Text("Hoặc chọn khung màu đại diện nhanh:", fontSize = 11.sp, color = BadmiTextMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BadmiAvatarPresets.forEach { (presetKey, label) ->
                            val isSel = avatarUri == presetKey
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { avatarUri = presetKey }
                            ) {
                                BadmiUserAvatar(
                                    name = name.ifBlank { "B" },
                                    avatarUri = presetKey,
                                    size = 42.dp,
                                    ringColor = if (isSel) BadmiOrange else BadmiBorder
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) BadmiPrimary else BadmiTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Identity & Height
            BadmiCard {
                Text("Thông tin cơ bản", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Họ và tên") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("Biệt danh trên sân") },
                        placeholder = { Text("VD: Minh Smash") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Cao (cm)") },
                        placeholder = { Text("174") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Số điện thoại liên hệ nhóm kèo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Khu vực thường đánh") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Badminton Style, Strengths & Weaknesses
            BadmiCard {
                Text("Phong cách & Sở trường thi đấu", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Trình độ hiện tại", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = BadmiTextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Mới làm quen", "Trung bình", "Trung bình khá (B+)", "Khá (B)", "Bán chuyên").forEach { lvl ->
                        BadmiChip(text = lvl, isSelected = skillLevel == lvl, onClick = { skillLevel = lvl })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Tay thuận", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = BadmiTextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Tay phải", "Tay trái").forEach { h ->
                        BadmiChip(text = h, isSelected = handedness == h, onClick = { handedness = h })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Sở trường lối đánh (Công / Thủ)", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = BadmiTextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Thiên Công (Đập cầu)",
                        "Thiên Thủ (Phản tạt / Điều cầu)",
                        "Công thủ toàn diện",
                        "Chuyên đứng lưới",
                        "Chuyên bao sân sau"
                    ).forEach { s ->
                        BadmiChip(text = s, isSelected = style == s, onClick = { style = s })
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Ưu điểm bản thân (bấm chọn nhanh hoặc tự gõ)", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = BadmiPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickStrengths.forEach { tag ->
                        val hasTag = strengths.contains(tag, ignoreCase = true)
                        BadmiChip(
                            text = if (hasTag) "✓ $tag" else "+ $tag",
                            isSelected = hasTag,
                            onClick = {
                                strengths = if (hasTag) {
                                    strengths.split(",").map { it.trim() }.filterNot { it.equals(tag, true) }.joinToString(", ")
                                } else {
                                    listOf(strengths.trim(), tag).filter { it.isNotBlank() }.joinToString(", ")
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = strengths,
                    onValueChange = { strengths = it },
                    placeholder = { Text("VD: Đập cầu uy lực, chạy bao sân bền...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("Nhược điểm cần đồng đội bù trừ", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = BadmiOrange)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickWeaknesses.forEach { tag ->
                        val hasTag = weaknesses.contains(tag, ignoreCase = true)
                        BadmiChip(
                            text = if (hasTag) "✓ $tag" else "+ $tag",
                            isSelected = hasTag,
                            onClick = {
                                weaknesses = if (hasTag) {
                                    weaknesses.split(",").map { it.trim() }.filterNot { it.equals(tag, true) }.joinToString(", ")
                                } else {
                                    listOf(weaknesses.trim(), tag).filter { it.isNotBlank() }.joinToString(", ")
                                }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = weaknesses,
                    onValueChange = { weaknesses = it },
                    placeholder = { Text("VD: Trái tay cuối sân còn yếu...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = racketModel,
                    onValueChange = { racketModel = it },
                    label = { Text("Cây vợt đang sử dụng") },
                    placeholder = { Text("VD: Yonex Astrox 88D Pro") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Giới thiệu ngắn cho bạn chơi cùng") },
                    placeholder = { Text("VD: Thích đánh đôi vui vẻ sau giờ làm...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // 5-Axis Skill Radar & Sliders
            BadmiCard {
                Text("Biểu đồ kỹ năng 5 trục", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BadmiSkillRadarChart(
                        smash = skillSmash,
                        defense = skillDefense,
                        netPlay = skillNet,
                        footwork = skillFootwork,
                        stamina = skillStamina,
                        modifier = Modifier.size(210.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val axes = listOf(
                    Triple("Đập cầu (Smash)", skillSmash) { v: Int -> skillSmash = v },
                    Triple("Phòng thủ", skillDefense) { v: Int -> skillDefense = v },
                    Triple("Bắt lưới", skillNet) { v: Int -> skillNet = v },
                    Triple("Di chuyển", skillFootwork) { v: Int -> skillFootwork = v },
                    Triple("Thể lực", skillStamina) { v: Int -> skillStamina = v }
                )
                axes.forEach { (label, value, onUpdate) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, fontSize = 12.sp, color = BadmiTextSecondary)
                        Text("$value/10", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BadmiPrimary)
                    }
                    Slider(
                        value = value.toFloat(),
                        onValueChange = { onUpdate(it.toInt().coerceIn(1, 10)) },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(thumbColor = BadmiPrimary, activeTrackColor = BadmiPrimary)
                    )
                }
            }

            // Racket Stringing Tracker
            BadmiCard {
                Text("Theo dõi đan cước & cây vợt", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = stringType,
                    onValueChange = { stringType = it },
                    label = { Text("Loại cước (VD: Yonex BG65 Ti / Exbolt 63)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = stringTensionText,
                        onValueChange = { input ->
                            val filtered = buildString {
                                var hasDot = false
                                for (ch in input) {
                                    if (ch.isDigit()) append(ch)
                                    else if ((ch == '.' || ch == ',') && !hasDot) {
                                        append('.')
                                        hasDot = true
                                    }
                                }
                            }.take(4)
                            stringTensionText = filtered
                        },
                        label = { Text("Mức căng (kg)") },
                        placeholder = { Text("10.5") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = lastStrungDate,
                        onValueChange = { lastStrungDate = it },
                        label = { Text("Ngày đan gần nhất") },
                        placeholder = { Text("dd/MM/yyyy") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun FavoritesScreen(
    onBackClick: () -> Unit,
    onNavigateToCourtDetail: (String) -> Unit,
    onNavigateToBookingSlot: (String) -> Unit = onNavigateToCourtDetail
) {
    val favorites = if (BadmiData.isLoggedIn) BadmiData.sampleCourts.filter { it.isFavorite } else emptyList()

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Sân đối tác yêu thích",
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
fun VouchersScreen(
    onBackClick: () -> Unit,
    onNavigateToLogin: () -> Unit = {}
) {
    val context = LocalContext.current
    val user = BadmiData.sampleUser
    var promoInput by remember { mutableStateOf("") }
    var promoMessage by remember { mutableStateOf<String?>(null) }
    var isPromoError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Mã ưu đãi & Đổi điểm",
                subtitle = "Tích điểm mỗi giờ ra sân • Đổi voucher giảm giá trực tiếp",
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
            if (!BadmiData.isLoggedIn) {
                EmptyStateTemplate(
                    icon = Icons.Outlined.ConfirmationNumber,
                    title = "Đăng nhập để mở ví ưu đãi",
                    description = "Quà điểm thưởng và mã giảm giá cá nhân sẽ hiển thị ngay sau khi bạn đăng nhập tài khoản.",
                    buttonText = "Đăng nhập ngay",
                    onButtonClick = onNavigateToLogin
                )
                return@Scaffold
            }
            // Đổi điểm thưởng Loyalty
            BadmiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BadmiBadge(
                            text = "Đang có ${user.loyaltyPoints} điểm thưởng",
                            containerColor = BadmiOrangeLight,
                            contentColor = BadmiOrange
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Đổi 200 điểm → Voucher giảm 20.000 đ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                        Text("Đặt sân +10 điểm/giờ • Hoàn tất kèo đấu +15 điểm", fontSize = 11.sp, color = BadmiTextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    BadmiCompactButton(
                        text = "Đổi ngay",
                        enabled = user.loyaltyPoints >= BadmiRepository.LOYALTY_REDEEM_POINTS_COST,
                        onClick = {
                            BadmiData.redeemLoyaltyVoucher()
                                .onSuccess { v ->
                                    Toast.makeText(context, "Đã đổi thành công mã ${v.code}!", Toast.LENGTH_SHORT).show()
                                }
                                .onFailure { err ->
                                    Toast.makeText(context, err.message, Toast.LENGTH_LONG).show()
                                }
                        },
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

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
                    BadmiCompactButton(
                        text = "Lưu mã",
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
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    )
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
                                    text = "Đặt sân • Còn ${voucher.remainingUses}",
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
                        BadmiCompactButton(
                            text = when {
                                voucher.remainingUses <= 0 -> "Hết lượt"
                                voucher.isSelected -> "Đang chọn"
                                else -> "Dùng ngay"
                            },
                            enabled = voucher.remainingUses > 0,
                            containerColor = if (voucher.isSelected) BadmiMint else BadmiPrimary,
                            onClick = {
                                val res = BadmiData.selectVoucher(voucher.code)
                                val msg = if (res != null) "Đã chọn mã ${voucher.code}" else "Đã bỏ chọn mã ${voucher.code}"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    onBackClick: () -> Unit,
    onNavigateToLogin: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Thông báo",
                subtitle = "Cập nhật lịch đặt, kèo đấu & ưu đãi",
                onBackClick = onBackClick,
                actions = {
                    if (BadmiData.isLoggedIn) {
                        BadmiCompactOutlinedButton(
                            text = "Đã đọc hết",
                            onClick = { BadmiData.markAllNotificationsAsRead() },
                            borderColor = BadmiPrimary.copy(alpha = 0.35f),
                            contentColor = BadmiPrimaryText,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.padding(end = 10.dp)
                        )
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
            if (!BadmiData.isLoggedIn) {
                EmptyStateTemplate(
                    icon = Icons.Outlined.Notifications,
                    title = "Bạn chưa đăng nhập",
                    description = "Đăng nhập để nhận nhắc nhở lịch ra sân và thông báo từ phòng ghép trận.",
                    buttonText = "Đăng nhập ngay",
                    onButtonClick = onNavigateToLogin
                )
                return@Scaffold
            }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onLogout: () -> Unit
) {
    val settings = BadmiData.appSettings
    val activeUser = BadmiData.sampleUser
    val playerAccounts = BadmiData.getAllRegisteredUsers().filterNot { it.isManager }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showTermsDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showEmailJsSheet by remember { mutableStateOf(false) }
    var emailJsConfigured by remember { mutableStateOf(BadmiEmailService.isConfigured(context)) }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Cài đặt ứng dụng",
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
            if (BadmiData.isLoggedIn && playerAccounts.size > 1) {
                BadmiCard {
                    Text("Tài khoản Người chơi cục bộ (${playerAccounts.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Chuyển đổi giữa các tài khoản người chơi đã đăng ký trên máy này:", fontSize = 11.sp, color = BadmiTextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        playerAccounts.forEach { acc ->
                            BadmiChip(
                                text = acc.displayName,
                                isSelected = acc.id == activeUser.id,
                                onClick = {
                                    BadmiData.switchAccountForDemo(acc.id)
                                    Toast.makeText(context, "Đã chuyển sang ${acc.name}", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }

            BadmiCard {
                Text("Thông báo & Giao diện", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Thông báo nhắc giờ ra sân (trước 1 tiếng)",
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
                    title = "Hiện nút Demo bản đồ màn hình (Debug)",
                    checked = settings.demoInspectorEnabled,
                    onCheckedChange = { BadmiData.updateSettings(demoInspectorEnabled = it) }
                )
            }

            BadmiCard {
                Text("Gửi Email xác nhận đặt sân (EmailJS)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                BadmiBadge(
                    text = if (emailJsConfigured) "Đã cấu hình EmailJS" else "Chưa nhập mã EmailJS",
                    containerColor = if (emailJsConfigured) BadmiMintSoft else BadmiOrangeLight,
                    contentColor = if (emailJsConfigured) BadmiTextAccent else BadmiOrange
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tự động gửi thông tin đặt sân về hộp thư khách hàng ngay khi xác nhận thanh toán.",
                    fontSize = 12.sp,
                    color = BadmiTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                BadmiOutlinedButton(
                    text = if (emailJsConfigured) "Chỉnh sửa & Gửi thử EmailJS" else "Cấu hình mã EmailJS ngay",
                    onClick = { showEmailJsSheet = true }
                )
            }

            BadmiCard {
                Text("Trạng thái Đồng bộ Đám mây (Firebase)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                val isCloud = BadmiData.isFirebaseConnected
                BadmiBadge(
                    text = if (isCloud) "Đã kết nối Cloud Firestore Realtime" else "Đang dùng Cache cục bộ",
                    containerColor = if (isCloud) BadmiMintSoft else BadmiOrangeLight,
                    contentColor = if (isCloud) BadmiTextAccent else BadmiOrange
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Mọi thay đổi về giờ trống/kín từ Cổng Chủ sân, đặt lịch người chơi và tin nhắn phòng ghép trận đều đồng bộ thời gian thực.",
                    fontSize = 12.sp,
                    color = BadmiTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                BadmiOutlinedButton(
                    text = "Khôi phục dữ liệu mẫu 10 sân đối tác",
                    onClick = { showResetDialog = true }
                )
            }

            BadmiCard(onClick = { showTermsDialog = true }) {
                Text("Hỗ trợ & Quy chế Kết nối", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(label = "Hotline hỗ trợ đối tác", value = "1900 1910 228")
                InfoRow(label = "Kiến trúc ứng dụng", value = "MVVM + Firestore Realtime + GPS")
                InfoRow(label = "Quy chế Chủ sân & Người chơi", value = "Bấm để xem →", valueColor = BadmiPrimary)
            }

            if (BadmiData.isLoggedIn) {
                BadmiOutlinedButton(
                    text = "Đổi mật khẩu tài khoản",
                    onClick = { showChangePasswordDialog = true }
                )
                Spacer(modifier = Modifier.height(6.dp))
                BadmiOutlinedButton(
                    text = "Đăng xuất tài khoản",
                    borderColor = BadmiDanger,
                    contentColor = BadmiDanger,
                    onClick = {
                        BadmiData.logout()
                        onLogout()
                    }
                )
            } else {
                BadmiButton(
                    text = "Đăng nhập / Tạo tài khoản",
                    onClick = onLogout
                )
            }
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Quy chế Kết nối BadmiSpot", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "1. Chủ sân Đối tác cam kết cập nhật chính xác bảng giá, mặt sân, dụng cụ tại quầy và giờ trống thực tế.\n" +
                        "2. Người chơi hủy lịch trước ≥ 4 giờ được hoàn 100% và giải phóng khung giờ ngay lập tức.\n" +
                        "3. Khi ghép trận, thành viên cùng phòng chờ mới xem được SĐT liên hệ trực tiếp để bảo mật thông tin.",
                    fontSize = 13.sp,
                    color = BadmiTextSecondary
                )
            },
            confirmButton = {
                BadmiCompactButton(
                    text = "Đã hiểu",
                    onClick = { showTermsDialog = false },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Khôi phục dữ liệu mẫu?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Toàn bộ 10 sân đối tác, lịch đặt sân, kèo đấu và danh sách tài khoản cục bộ sẽ đưa về trạng thái ban đầu để chuẩn bị demo.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                BadmiCompactButton(
                    text = "Khôi phục",
                    containerColor = BadmiDanger,
                    onClick = {
                        BadmiData.resetDataToSeed()
                        BadmiData.switchAccountForDemo("user_1")
                        showResetDialog = false
                        Toast.makeText(context, "Đã khôi phục dữ liệu mẫu!", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    if (showChangePasswordDialog) {
        var curPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var curVisible by remember { mutableStateOf(false) }
        var newVisible by remember { mutableStateOf(false) }
        var confirmVisible by remember { mutableStateOf(false) }
        var passError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showChangePasswordDialog = false },
            containerColor = BadmiSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Đổi mật khẩu tài khoản", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = BadmiTextPrimary)
                OutlinedTextField(
                    value = curPass,
                    onValueChange = { curPass = it; passError = null },
                    label = { Text("Mật khẩu hiện tại") },
                    singleLine = true,
                    visualTransformation = if (curVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { curVisible = !curVisible }) {
                            Icon(
                                imageVector = if (curVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Hiện/ẩn"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; passError = null },
                    label = { Text("Mật khẩu mới (tối thiểu 6 ký tự)") },
                    singleLine = true,
                    visualTransformation = if (newVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { newVisible = !newVisible }) {
                            Icon(
                                imageVector = if (newVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Hiện/ẩn"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; passError = null },
                    label = { Text("Nhập lại mật khẩu mới") },
                    singleLine = true,
                    visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { confirmVisible = !confirmVisible }) {
                            Icon(
                                imageVector = if (confirmVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Hiện/ẩn"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                passError?.let { err ->
                    Text(err, fontSize = 12.sp, color = BadmiDanger)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BadmiOutlinedButton(
                        text = "Hủy",
                        onClick = { showChangePasswordDialog = false },
                        modifier = Modifier.weight(0.8f)
                    )
                    BadmiButton(
                        text = "Xác nhận đổi",
                        onClick = {
                            if (newPass != confirmPass) {
                                passError = "Mật khẩu xác nhận không khớp."
                            } else {
                                BadmiData.changePassword(curPass, newPass)
                                    .onSuccess {
                                        showChangePasswordDialog = false
                                        Toast.makeText(context, "Đã đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show()
                                    }
                                    .onFailure { err ->
                                        passError = err.message ?: "Không thể đổi mật khẩu."
                                    }
                            }
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showEmailJsSheet) {
        val savedCfg = remember { BadmiEmailService.loadConfig(context) }
        var serviceId by remember { mutableStateOf(savedCfg.serviceId) }
        var templateId by remember { mutableStateOf(savedCfg.templateId) }
        var reminderTemplateId by remember { mutableStateOf(savedCfg.reminderTemplateId) }
        var publicKey by remember { mutableStateOf(savedCfg.publicKey) }
        var testEmail by remember { mutableStateOf(activeUser.email) }
        var isSendingTest by remember { mutableStateOf(false) }
        var statusMessage by remember { mutableStateOf<String?>(null) }
        var isErrorMsg by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showEmailJsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = BadmiSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Cấu hình EmailJS gửi mail tự động", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BadmiTextPrimary)
                Text(
                    text = "Lấy 3 mã từ dashboard.emailjs.com (Service ID, Template ID, Public Key) và bật 'Allow EmailJS API for non-browser applications' trong Account → Security.",
                    fontSize = 11.sp,
                    color = BadmiTextSecondary
                )
                OutlinedTextField(
                    value = serviceId,
                    onValueChange = { serviceId = it; statusMessage = null },
                    label = { Text("Service ID (VD: service_xxxxxxx)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = templateId,
                    onValueChange = { templateId = it; statusMessage = null },
                    label = { Text("Template ID xác nhận đặt sân") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reminderTemplateId,
                    onValueChange = { reminderTemplateId = it; statusMessage = null },
                    label = { Text("Template ID nhắc hẹn 1h (để trống dùng chung)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = publicKey,
                    onValueChange = { publicKey = it; statusMessage = null },
                    label = { Text("Public Key (User ID)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = testEmail,
                    onValueChange = { testEmail = it; statusMessage = null },
                    label = { Text("Email nhận thử nghiệm") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        color = if (isErrorMsg) BadmiDanger else BadmiPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BadmiOutlinedButton(
                        text = if (isSendingTest) "Đang gửi..." else "Gửi thử",
                        enabled = !isSendingTest,
                        onClick = {
                            val cfg = EmailJsConfig(
                                serviceId = serviceId.trim(),
                                templateId = templateId.trim(),
                                reminderTemplateId = reminderTemplateId.trim(),
                                publicKey = publicKey.trim(),
                                accessToken = savedCfg.accessToken,
                            )
                            BadmiEmailService.saveConfig(context, cfg)
                            emailJsConfigured = cfg.isConfigured
                            isSendingTest = true
                            statusMessage = null
                            scope.launch {
                                BadmiEmailService.sendTestEmail(
                                    context = context,
                                    recipientEmail = testEmail,
                                    customerName = activeUser.name,
                                    customerPhone = activeUser.phone,
                                ).onSuccess {
                                    isSendingTest = false
                                    isErrorMsg = false
                                    statusMessage = "Đã gửi email thử nghiệm thành công tới $testEmail!"
                                }.onFailure { err ->
                                    isSendingTest = false
                                    isErrorMsg = true
                                    statusMessage = err.message ?: "Không thể gửi email thử nghiệm."
                                }
                            }
                        },
                        modifier = Modifier.weight(0.95f)
                    )
                    BadmiButton(
                        text = "Lưu cấu hình",
                        onClick = {
                            val cfg = EmailJsConfig(
                                serviceId = serviceId.trim(),
                                templateId = templateId.trim(),
                                reminderTemplateId = reminderTemplateId.trim(),
                                publicKey = publicKey.trim(),
                                accessToken = savedCfg.accessToken,
                            )
                            BadmiEmailService.saveConfig(context, cfg)
                            emailJsConfigured = cfg.isConfigured
                            Toast.makeText(context, "Đã lưu cấu hình EmailJS!", Toast.LENGTH_SHORT).show()
                            showEmailJsSheet = false
                        },
                        modifier = Modifier.weight(1.05f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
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
