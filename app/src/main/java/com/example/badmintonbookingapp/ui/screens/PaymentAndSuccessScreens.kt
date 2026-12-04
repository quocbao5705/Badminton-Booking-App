package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.model.PaymentPurpose
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiShareAndNotifyHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PaymentMethodScreen(
    totalAmount: Int,
    initialPurpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    onBackClick: () -> Unit,
    onProceedToQr: (payAmount: Int, purpose: PaymentPurpose, methodLabel: String) -> Unit,
    onCashBookingConfirmed: (bookingId: String) -> Unit = {},
) {
    var selectedMethodKey by remember { mutableStateOf("qr_bank") }
    var selectedPurpose by remember { mutableStateOf(initialPurpose) }
    var isProcessing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val draft = BadmiData.currentBookingDraft
    val court = BadmiData.getCourtById(draft.courtId)
    if (court == null || draft.selectedSlots.isEmpty()) {
        Scaffold(
            topBar = { BadmiTopBar(title = "Phương thức thanh toán", onBackClick = onBackClick) }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                EmptyStateView("Bản nháp đặt sân trống", "Vui lòng chọn lại sân và khung giờ trước khi thanh toán.")
            }
        }
        return
    }

    val deposit30Amount = if (totalAmount <= 0) 0 else ((totalAmount * 30) / 100).coerceAtLeast(10000).coerceAtMost(totalAmount)
    val payableAmount = when {
        selectedMethodKey == "cash" -> totalAmount
        selectedPurpose == PaymentPurpose.DEPOSIT_30 -> deposit30Amount
        else -> totalAmount
    }

    val methodLabels = mapOf(
        "qr_bank" to "Chuyển khoản VietQR 24/7",
        "momo" to "Ví điện tử MoMo",
        "vnpay" to "Cổng thanh toán VNPay",
        "cash" to "Thanh toán tại quầy lễ tân sân"
    )

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Phương thức thanh toán",
                subtitle = court?.let { "Thanh toán về chủ sân: ${it.name}" } ?: "An toàn & minh bạch",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding().padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when {
                                    selectedMethodKey == "cash" -> "Thu tại quầy khi nhận sân"
                                    selectedPurpose == PaymentPurpose.DEPOSIT_30 -> "Đặt cọc 30% giữ chỗ ngay"
                                    else -> "Thanh toán đủ 100%"
                                },
                                fontSize = 13.sp,
                                color = BadmiTextSecondary
                            )
                            if (selectedMethodKey != "cash" && selectedPurpose == PaymentPurpose.DEPOSIT_30) {
                                Text(
                                    text = "Còn lại ${formatCurrency((totalAmount - deposit30Amount).coerceAtLeast(0))} trả tại sân",
                                    fontSize = 11.sp,
                                    color = BadmiOrange
                                )
                            }
                        }
                        Text(
                            text = formatCurrency(payableAmount),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    BadmiButton(
                        text = when {
                            isProcessing -> "Đang khóa khung giờ..."
                            selectedMethodKey == "cash" -> "Xác nhận giữ sân ngay →"
                            selectedPurpose == PaymentPurpose.DEPOSIT_30 -> "Quét QR đặt cọc 30% →"
                            else -> "Tiến hành thanh toán QR →"
                        },
                        enabled = !isProcessing,
                        onClick = {
                            val label = methodLabels[selectedMethodKey] ?: "Chuyển khoản VietQR 24/7"
                            if (selectedMethodKey == "cash") {
                                isProcessing = true
                                scope.launch {
                                    BadmiData.confirmDraftBookingAtomic(label, PaymentPurpose.COURT_BOOKING)
                                        .onSuccess { created ->
                                            isProcessing = false
                                            BadmiData.notifyBookingConfirmed(context, created)
                                            onCashBookingConfirmed(created.id)
                                        }
                                        .onFailure { err ->
                                            isProcessing = false
                                            Toast.makeText(context, err.message ?: "Khung giờ đã có người đặt!", Toast.LENGTH_LONG).show()
                                        }
                                }
                            } else {
                                onProceedToQr(payableAmount, selectedPurpose, label)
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (selectedMethodKey != "cash") {
                BadmiCard {
                    Text(
                        text = "Chọn mức thanh toán trực tuyến",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaymentAmountChoiceTile(
                            title = "Thanh toán 100%",
                            amountText = formatCurrency(totalAmount),
                            subtitle = "Hoàn tất đơn ngay",
                            isSelected = selectedPurpose == PaymentPurpose.COURT_BOOKING,
                            onClick = { selectedPurpose = PaymentPurpose.COURT_BOOKING },
                            modifier = Modifier.weight(1f)
                        )
                        PaymentAmountChoiceTile(
                            title = "Đặt cọc 30%",
                            amountText = formatCurrency(deposit30Amount),
                            subtitle = "Giữ chỗ nhanh",
                            isSelected = selectedPurpose == PaymentPurpose.DEPOSIT_30,
                            onClick = { selectedPurpose = PaymentPurpose.DEPOSIT_30 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Text(
                text = "Thanh toán điện tử về Chủ sân",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )

            PaymentOptionCard(
                title = "Chuyển khoản VietQR 24/7",
                subtitle = if (court != null) {
                    "Quét QR nhận tiền trực tiếp tại ${court.bankName} (${court.bankOwner})"
                } else {
                    "Mã VietQR chuẩn EMVCo Napas quét bằng mọi app Ngân hàng"
                },
                badgeText = "Khuyên dùng",
                icon = Icons.Default.QrCodeScanner,
                iconTint = BadmiPrimary,
                isSelected = selectedMethodKey == "qr_bank",
                onClick = { selectedMethodKey = "qr_bank" }
            )

            PaymentOptionCard(
                title = "Ví điện tử MoMo",
                subtitle = "Mở mã MoMo / quét QR thanh toán tức thì",
                icon = Icons.Default.AccountBalanceWallet,
                iconTint = Color(0xFFA50064),
                isSelected = selectedMethodKey == "momo",
                onClick = { selectedMethodKey = "momo" }
            )

            PaymentOptionCard(
                title = "Cổng thanh toán VNPay",
                subtitle = "Quét VNPAY-QR bằng mọi app Ngân hàng Việt Nam",
                icon = Icons.Default.CreditCard,
                iconTint = BadmiBlue,
                isSelected = selectedMethodKey == "vnpay",
                onClick = { selectedMethodKey = "vnpay" }
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Thanh toán trực tiếp tại sân",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )

            PaymentOptionCard(
                title = "Thanh toán tại quầy lễ tân sân",
                subtitle = "Giữ chỗ trước, thanh toán tiền mặt/QR khi tới check-in tại sân",
                icon = Icons.Default.Storefront,
                iconTint = BadmiOrange,
                isSelected = selectedMethodKey == "cash",
                onClick = { selectedMethodKey = "cash" }
            )
        }
    }
}

@Composable
private fun PaymentAmountChoiceTile(
    title: String,
    amountText: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val bgColor = if (isSelected) lerp(BadmiSurface, BadmiPrimaryLight, 0.72f) else BadmiSurfaceVariant
    val borderColor = if (isSelected) BadmiPrimary else BadmiBorder
    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(if (isSelected) 1.6.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) BadmiPrimaryText else BadmiTextSecondary
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = BadmiPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = amountText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) BadmiPrimary else BadmiTextPrimary
        )
        Text(
            text = subtitle,
            fontSize = 10.sp,
            color = BadmiTextMuted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    badgeText: String? = null,
) {
    val (interactionSource, isPressed) = rememberTactilePressState()
    val scale = tactileScale(isPressed, 0.985f)
    val elev by animateDpAsState(
        targetValue = when {
            isPressed -> 1.dp
            isSelected -> 5.dp
            else -> 2.dp
        },
        label = "payCardElev"
    )
    val shape = RoundedCornerShape(16.dp)
    // Màu nền đặc hoàn toàn (composite trên BadmiSurface) để bóng đổ không hằn viền xám bên trong
    val cardBg = if (isSelected) lerp(BadmiSurface, iconTint, 0.08f) else BadmiSurface
    val borderColor = if (isSelected) iconTint else BadmiBorder
    val iconBoxBg = lerp(BadmiSurface, iconTint, if (isSelected) 0.16f else 0.10f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = elev,
                shape = shape,
                ambientColor = if (isSelected) iconTint.copy(alpha = 0.22f) else BadmiTextPrimary.copy(alpha = 0.08f),
                spotColor = if (isSelected) iconTint.copy(alpha = 0.25f) else BadmiTextPrimary.copy(alpha = 0.10f)
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = iconTint),
                onClick = onClick
            )
            .border(
                width = if (isSelected) 1.8.dp else 1.dp,
                color = borderColor,
                shape = shape
            ),
        color = cardBg,
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(iconBoxBg, RoundedCornerShape(13.dp))
                    .border(1.dp, iconTint.copy(alpha = 0.2f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(23.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            color = lerp(BadmiSurface, iconTint, 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = iconTint,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = BadmiTextSecondary,
                    lineHeight = 15.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Đã chọn",
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Chưa chọn",
                    tint = BadmiTextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun PaymentQrScreen(
    amount: Int,
    methodLabel: String = "Chuyển khoản VietQR 24/7",
    purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    onBackClick: () -> Unit,
    onBookingConfirmed: (bookingId: String) -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(5 * 60 - 1) }
    var isSubmitting by remember { mutableStateOf(false) }
    var hasConfirmedNavigated by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val user = BadmiData.sampleUser
    val draft = BadmiData.currentBookingDraft
    val court = BadmiData.getCourtById(draft.courtId)
    if (!hasConfirmedNavigated && (court == null || draft.selectedSlots.isEmpty())) {
        Scaffold(
            topBar = { BadmiTopBar(title = "Thanh toán QR Chủ sân", onBackClick = onBackClick) }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                EmptyStateView("Bản nháp đặt sân trống", "Vui lòng chọn lại sân và khung giờ trước khi thanh toán.")
            }
        }
        return
    }
    if (court == null) return

    val bankBin = court.bankBin
    val bankName = court.bankName
    val bankAcc = court.bankAccount
    val bankOwner = court.bankOwner

    val refCode = remember(amount, purpose) {
        val prefix = if (purpose == PaymentPurpose.DEPOSIT_30) "COC30" else "BMSP"
        "$prefix${(1000..9999).random()}"
    }
    val vietQrPayload = remember(amount, refCode, bankBin, bankAcc) {
        BadmiQrEncoder.buildVietQrPayload(
            bankBin = bankBin,
            accountNumber = bankAcc,
            amount = amount,
            description = refCode
        )
    }

    LaunchedEffect(secondsLeft) {
        if (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val mm = secondsLeft / 60
    val ss = secondsLeft % 60
    val timerText = String.format("%02d:%02d", mm, ss)

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = if (purpose == PaymentPurpose.DEPOSIT_30) "Quét QR Đặt cọc 30%" else "Thanh toán QR Chủ sân",
                subtitle = "${court?.name ?: methodLabel}",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding().padding(20.dp)) {
                    if (secondsLeft == 0) {
                        BadmiButton(
                            text = "Làm mới mã QR thanh toán",
                            leadingIcon = Icons.Default.Refresh,
                            onClick = { secondsLeft = 5 * 60 - 1 }
                        )
                    } else {
                        BadmiButton(
                            text = if (isSubmitting) "Đang khóa sân & thông báo chủ sân..." else "Tôi đã chuyển khoản thành công",
                            enabled = !isSubmitting,
                            onClick = {
                                isSubmitting = true
                                scope.launch {
                                    BadmiData.confirmDraftBookingAtomic(methodLabel, purpose)
                                        .onSuccess { booking ->
                                            hasConfirmedNavigated = true
                                            isSubmitting = false
                                            BadmiData.notifyBookingConfirmed(context, booking, refCode)
                                            onBookingConfirmed(booking.id)
                                        }
                                        .onFailure { err ->
                                            isSubmitting = false
                                            Toast.makeText(context, err.message ?: "Khung giờ vừa có người đặt!", Toast.LENGTH_LONG).show()
                                        }
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiOutlinedButton(
                        text = "Hủy giao dịch",
                        enabled = !isSubmitting,
                        onClick = onBackClick
                    )
                }
            }
        }
    ) { innerPadding ->
        val isMoMo = methodLabel.contains("MoMo", ignoreCase = true)
        val isVnPay = methodLabel.contains("VNPay", ignoreCase = true)
        val brandPrimary = when {
            isMoMo -> Color(0xFFA50064)
            isVnPay -> Color(0xFF005BAA)
            else -> BadmiPrimary
        }
        val brandSecondary = when {
            isMoMo -> Color(0xFFD82D8B)
            isVnPay -> Color(0xFF0077CC)
            else -> BadmiPrimaryDark
        }
        val brandHeaderTitle = when {
            isMoMo -> "MOMO QR • VÍ ĐIỆN TỬ"
            isVnPay -> "VNPAY-QR • CỔNG THANH TOÁN"
            else -> "VIETQR • NAPAS 24/7"
        }
        val transferNote = "$refCode ${user.name.uppercase()}"

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = BadmiOrangeLight,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.border(1.dp, BadmiOrange.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = BadmiOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Giữ chỗ tạm thời hết hạn sau: $timerText",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiOrange
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Real Fintech Payment Slip Card (VietQR / MoMo / VNPay)
            val cardShape = RoundedCornerShape(22.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 6.dp,
                        shape = cardShape,
                        ambientColor = brandPrimary.copy(alpha = 0.20f),
                        spotColor = brandPrimary.copy(alpha = 0.24f)
                    )
                    .clip(cardShape)
                    .border(1.dp, BadmiBorderLight, cardShape),
                color = BadmiSurface,
                shape = cardShape
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Branded Top Gradient Strip matching real payment apps
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(brandPrimary, brandSecondary)))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isMoMo -> Icons.Default.AccountBalanceWallet
                                        isVnPay -> Icons.Default.CreditCard
                                        else -> Icons.Default.QrCode2
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = brandHeaderTitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (purpose == PaymentPurpose.DEPOSIT_30) "Cọc 30%" else "Đủ 100%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (purpose == PaymentPurpose.DEPOSIT_30) "Số tiền cọc giữ sân ngay" else "Số tiền cần thanh toán",
                            fontSize = 12.sp,
                            color = BadmiTextSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatCurrency(amount),
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = brandPrimary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // QR Scanner Viewfinder with crisp L-shaped corner brackets
                        Box(
                            modifier = Modifier
                                .size(232.dp)
                                .background(Color.White, RoundedCornerShape(18.dp))
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BadmiQrCodeView(
                                payload = vietQrPayload,
                                moduleColor = if (isMoMo) Color(0xFF3A0023) else Color(0xFF0A2E20),
                                backgroundColor = Color.White,
                                modifier = Modifier.fillMaxSize()
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cornerLen = 22.dp.toPx()
                                val strokeW = 3.dp.toPx()
                                val w = size.width
                                val h = size.height
                                // Top-Left
                                drawLine(brandPrimary, Offset(0f, cornerLen), Offset(0f, 0f), strokeW, StrokeCap.Round)
                                drawLine(brandPrimary, Offset(0f, 0f), Offset(cornerLen, 0f), strokeW, StrokeCap.Round)
                                // Top-Right
                                drawLine(brandPrimary, Offset(w - cornerLen, 0f), Offset(w, 0f), strokeW, StrokeCap.Round)
                                drawLine(brandPrimary, Offset(w, 0f), Offset(w, cornerLen), strokeW, StrokeCap.Round)
                                // Bottom-Left
                                drawLine(brandPrimary, Offset(0f, h - cornerLen), Offset(0f, h), strokeW, StrokeCap.Round)
                                drawLine(brandPrimary, Offset(0f, h), Offset(cornerLen, h), strokeW, StrokeCap.Round)
                                // Bottom-Right
                                drawLine(brandPrimary, Offset(w - cornerLen, h), Offset(w, h), strokeW, StrokeCap.Round)
                                drawLine(brandPrimary, Offset(w, h), Offset(w, h - cornerLen), strokeW, StrokeCap.Round)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadmiCompactOutlinedButton(
                                text = "Lưu ảnh QR",
                                leadingIcon = Icons.Default.Download,
                                borderColor = brandPrimary.copy(alpha = 0.35f),
                                contentColor = brandPrimary,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = {
                                    val ok = BadmiShareAndNotifyHelper.saveQrToGallery(context, vietQrPayload, "QR_$refCode")
                                    Toast.makeText(
                                        context,
                                        if (ok) "Đã lưu ảnh mã QR vào Thư viện ảnh!" else "Không thể lưu ảnh QR lúc này.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            BadmiCompactOutlinedButton(
                                text = "Copy nội dung CK",
                                leadingIcon = Icons.Default.ContentCopy,
                                borderColor = BadmiBorder,
                                contentColor = BadmiTextPrimary,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = {
                                    clipboard.setText(AnnotatedString(transferNote))
                                    Toast.makeText(context, "Đã sao chép: $transferNote", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Structured Bank Transfer Details Box (authentic receipt style)
                        Surface(
                            color = BadmiSurfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BadmiBorderLight, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Ngân hàng", fontSize = 12.sp, color = BadmiTextSecondary)
                                    Text(bankName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Chủ tài khoản", fontSize = 12.sp, color = BadmiTextSecondary)
                                    Text(bankOwner, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                                }
                                HorizontalDivider(color = BadmiBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Số tài khoản", fontSize = 11.sp, color = BadmiTextSecondary)
                                        Text(bankAcc, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                                    }
                                    BadmiCompactOutlinedButton(
                                        text = "Sao chép",
                                        leadingIcon = Icons.Default.ContentCopy,
                                        borderColor = brandPrimary.copy(alpha = 0.35f),
                                        contentColor = brandPrimary,
                                        cornerRadius = 9.dp,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                        onClick = {
                                            clipboard.setText(AnnotatedString(bankAcc))
                                            Toast.makeText(context, "Đã sao chép STK: $bankAcc", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Nội dung chuyển khoản", fontSize = 11.sp, color = BadmiTextSecondary)
                                        Text(transferNote, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = brandPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Quét mã bằng app Ngân hàng hoặc MoMo (hoặc bấm Lưu ảnh QR rồi quét từ Thư viện). Chuyển xong bấm xác nhận bên dưới để giữ sân.",
                fontSize = 11.5.sp,
                color = BadmiTextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun BookingSuccessScreen(
    bookingId: String = "",
    onViewBookingDetail: (String) -> Unit,
    onRecruitMatch: (String) -> Unit = {},
    onBackToHome: () -> Unit
) {
    val booking = BadmiData.getBookingById(bookingId) ?: BadmiData.sampleBookings.firstOrNull()

    Scaffold(
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding().padding(20.dp)) {
                    BadmiButton(
                        text = "Xem chi tiết vé QR →",
                        onClick = {
                            if (booking != null) onViewBookingDetail(booking.id)
                            else onBackToHome()
                        }
                    )
                    if (booking != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        BadmiOutlinedButton(
                            text = "Tuyển thêm bạn ghép kèo sân này",
                            onClick = { onRecruitMatch(booking.id) }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiCompactOutlinedButton(
                        text = "Về trang chủ",
                        onClick = onBackToHome,
                        borderColor = BadmiBorder,
                        contentColor = BadmiTextSecondary,
                        modifier = Modifier.fillMaxWidth()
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(76.dp)
                    .background(BadmiPrimaryLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Thành công",
                    tint = BadmiPrimary,
                    modifier = Modifier.size(52.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Giữ sân thành công!",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Khung giờ đã được khóa đồng bộ tới Cổng Chủ sân Đối tác",
                fontSize = 13.sp,
                color = BadmiTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (booking != null) {
                BadmiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BadmiBadge(
                                text = "MÃ ĐẶT: ${booking.bookingCode}",
                                containerColor = BadmiPrimaryLight,
                                contentColor = BadmiTextAccent
                            )
                            BadmiBadge(
                                text = booking.paymentStatus,
                                containerColor = BadmiMintSoft,
                                contentColor = BadmiTextAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = booking.courtName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${booking.courtNumber} • ${booking.timeSlot}",
                            fontSize = 13.sp,
                            color = BadmiTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${booking.date} • Tổng ${formatCurrency(booking.totalPrice)}",
                            fontSize = 12.sp,
                            color = BadmiPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (booking.remainingAtCounter > 0) {
                            Text(
                                text = "Đã cọc ${formatCurrency(booking.paidAmount)} • Còn trả tại quầy ${formatCurrency(booking.remainingAtCounter)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BadmiOrange
                            )
                        }
                        if (booking.extrasSummary.isNotBlank()) {
                            Text(
                                text = "Đồ chuẩn bị tại quầy: ${booking.extrasSummary}",
                                fontSize = 11.sp,
                                color = BadmiTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        BadmiQrCodeView(
                            payload = booking.qrCode,
                            modifier = Modifier.size(136.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Đưa mã ${booking.qrCode} cho lễ tân sân quét check-in",
                            fontSize = 11.sp,
                            color = BadmiTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val emailStatus = BadmiData.lastBookingEmailStatus
                BadmiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = BadmiPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nhắc hẹn tự động trước 1 tiếng",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = BadmiTextPrimary
                            )
                            Text(
                                text = "Ứng dụng sẽ gửi thông báo nhắc lịch trên điện thoại trước giờ chơi 60 phút.",
                                fontSize = 11.sp,
                                color = BadmiTextSecondary
                            )
                        }
                    }
                    if (!emailStatus.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = BadmiBorderLight)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MarkEmailRead,
                                contentDescription = null,
                                tint = if (emailStatus.startsWith("Đã gửi")) BadmiPrimary else BadmiOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = emailStatus,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = BadmiTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
