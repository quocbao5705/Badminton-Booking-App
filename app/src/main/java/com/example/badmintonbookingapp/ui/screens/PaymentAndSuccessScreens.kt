package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PaymentMethodScreen(
    totalAmount: Int,
    purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    onBackClick: () -> Unit,
    onProceedToQr: (methodLabel: String) -> Unit,
    onCashBookingConfirmed: (bookingId: String) -> Unit = {},
    onCodOrderConfirmed: (orderId: String) -> Unit = {}
) {
    var selectedMethodKey by remember { mutableStateOf("qr_bank") }
    var isProcessing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val methodLabels = mapOf(
        "qr_bank" to "Chuyển khoản VietQR 24/7",
        "momo" to "Ví điện tử MoMo",
        "vnpay" to "Cổng thanh toán VNPay",
        "cash" to "Thanh toán tại quầy lễ tân sân",
        "cod" to "Thanh toán khi nhận hàng (COD)"
    )

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Phương thức thanh toán",
                subtitle = if (purpose == PaymentPurpose.SHOP_ORDER) "Thanh toán đơn hàng BadmiStore" else "Thanh toán an toàn & bảo mật",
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Số tiền thanh toán",
                            fontSize = 14.sp,
                            color = BadmiTextSecondary
                        )
                        Text(
                            text = formatCurrency(totalAmount),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    BadmiButton(
                        text = when {
                            isProcessing -> "Đang giữ khung giờ..."
                            selectedMethodKey == "cash" && purpose == PaymentPurpose.COURT_BOOKING -> "Xác nhận giữ sân ngay →"
                            selectedMethodKey == "cod" && purpose == PaymentPurpose.SHOP_ORDER -> "Xác nhận đặt hàng COD →"
                            else -> "Tiến hành thanh toán QR →"
                        },
                        enabled = !isProcessing,
                        onClick = {
                            val label = methodLabels[selectedMethodKey] ?: "Chuyển khoản VietQR 24/7"
                            when {
                                selectedMethodKey == "cash" && purpose == PaymentPurpose.COURT_BOOKING -> {
                                    isProcessing = true
                                    scope.launch {
                                        BadmiData.confirmDraftBookingAtomic(label)
                                            .onSuccess { created ->
                                                isProcessing = false
                                                onCashBookingConfirmed(created.id)
                                            }
                                            .onFailure { err ->
                                                isProcessing = false
                                                Toast.makeText(context, err.message ?: "Khung giờ đã có người đặt!", Toast.LENGTH_LONG).show()
                                            }
                                    }
                                }
                                selectedMethodKey == "cod" && purpose == PaymentPurpose.SHOP_ORDER -> {
                                    val subtotal = BadmiData.getCartTotal()
                                    val bestVoucher = BadmiData.getSelectedVoucher()?.takeIf { it.isValidFor(subtotal, "SHOP") }
                                    val order = BadmiData.placeOrder(
                                        paymentMethod = label,
                                        discountAmount = bestVoucher?.discountAmount ?: 0,
                                        voucherCode = bestVoucher?.code
                                    )
                                    onCodOrderConfirmed(order.id)
                                }
                                else -> onProceedToQr(label)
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
            Text(
                text = "Thanh toán điện tử (Khuyên dùng)",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )

            PaymentOptionCard(
                title = "Chuyển khoản VietQR 24/7",
                subtitle = "Mã VietQR chuẩn EMVCo Napas quét bằng mọi app Ngân hàng",
                icon = Icons.Default.QrCodeScanner,
                iconTint = BadmiPrimary,
                isSelected = selectedMethodKey == "qr_bank",
                onClick = { selectedMethodKey = "qr_bank" }
            )

            PaymentOptionCard(
                title = "Ví điện tử MoMo",
                subtitle = "Liên kết ví MoMo thanh toán 1 chạm",
                icon = Icons.Default.AccountBalanceWallet,
                iconTint = Color(0xFFA50064),
                isSelected = selectedMethodKey == "momo",
                onClick = { selectedMethodKey = "momo" }
            )

            PaymentOptionCard(
                title = "Cổng thanh toán VNPay",
                subtitle = "Hỗ trợ thẻ ATM & ứng dụng Mobile Banking",
                icon = Icons.Default.CreditCard,
                iconTint = BadmiBlue,
                isSelected = selectedMethodKey == "vnpay",
                onClick = { selectedMethodKey = "vnpay" }
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Thanh toán trực tiếp",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )

            if (purpose == PaymentPurpose.COURT_BOOKING) {
                PaymentOptionCard(
                    title = "Thanh toán tại quầy lễ tân sân",
                    subtitle = "Giữ chỗ tối đa 30 phút trước giờ bắt đầu (Chờ thu tại sân)",
                    icon = Icons.Default.Storefront,
                    iconTint = BadmiOrange,
                    isSelected = selectedMethodKey == "cash",
                    onClick = { selectedMethodKey = "cash" }
                )
            } else {
                PaymentOptionCard(
                    title = "Thanh toán khi nhận hàng (COD)",
                    subtitle = "Kiểm tra dụng cụ thể thao rồi thanh toán cho shipper",
                    icon = Icons.Default.LocalShipping,
                    iconTint = BadmiOrange,
                    isSelected = selectedMethodKey == "cod",
                    onClick = { selectedMethodKey = "cod" }
                )
            }
        }
    }
}

@Composable
fun PaymentOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .border(
                width = if (isSelected) 1.8.dp else 1.dp,
                color = if (isSelected) BadmiPrimary else BadmiBorder,
                shape = RoundedCornerShape(16.dp)
            ),
        color = if (isSelected) BadmiPrimaryLight.copy(alpha = 0.3f) else BadmiSurface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(BadmiSurfaceVariant, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = BadmiTextSecondary
                )
            }

            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = BadmiPrimary,
                    unselectedColor = BadmiTextMuted
                )
            )
        }
    }
}

@Composable
fun PaymentQrScreen(
    amount: Int,
    methodLabel: String = "Chuyển khoản VietQR 24/7",
    purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING,
    onBackClick: () -> Unit,
    onBookingConfirmed: (bookingId: String) -> Unit,
    onOrderConfirmed: (orderId: String) -> Unit = {}
) {
    var secondsLeft by remember { mutableIntStateOf(15 * 60 - 1) }
    var isSubmitting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val user = BadmiData.sampleUser
    val refCode = remember(amount, purpose) {
        val prefix = if (purpose == PaymentPurpose.SHOP_ORDER) "ORD" else "BMSP"
        "$prefix${(1000..9999).random()}"
    }
    val vietQrPayload = remember(amount, refCode) {
        BadmiQrEncoder.buildVietQrPayload(
            bankBin = "970422",
            accountNumber = "1908190228",
            amount = amount,
            description = refCode
        )
    }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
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
                title = "Thanh toán QR",
                subtitle = methodLabel,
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
                        text = if (isSubmitting) "Đang xác nhận giao dịch..." else "Tôi đã chuyển khoản thành công",
                        enabled = secondsLeft > 0 && !isSubmitting,
                        onClick = {
                            if (purpose == PaymentPurpose.SHOP_ORDER) {
                                val subtotal = BadmiData.getCartTotal()
                                val bestVoucher = BadmiData.getSelectedVoucher()?.takeIf { it.isValidFor(subtotal, "SHOP") }
                                val order = BadmiData.placeOrder(
                                    paymentMethod = methodLabel,
                                    discountAmount = bestVoucher?.discountAmount ?: 0,
                                    voucherCode = bestVoucher?.code
                                )
                                onOrderConfirmed(order.id)
                            } else {
                                isSubmitting = true
                                scope.launch {
                                    BadmiData.confirmDraftBookingAtomic(methodLabel)
                                        .onSuccess { booking ->
                                            isSubmitting = false
                                            onBookingConfirmed(booking.id)
                                        }
                                        .onFailure { err ->
                                            isSubmitting = false
                                            Toast.makeText(context, err.message ?: "Khung giờ vừa có người đặt!", Toast.LENGTH_LONG).show()
                                        }
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiOutlinedButton(
                        text = "Hủy giao dịch",
                        onClick = onBackClick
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
            Surface(
                color = BadmiOrangeLight,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
                        text = "Giữ chỗ & mã QR hết hạn sau: $timerText",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BadmiOrange
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            BadmiCard(modifier = Modifier.fillMaxWidth(0.94f)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BadmiBadge(text = "VIETQR NAPAS 24/7 • CRC-16")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Số tiền thanh toán",
                        fontSize = 13.sp,
                        color = BadmiTextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrency(amount),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    BadmiQrCodeView(
                        payload = vietQrPayload,
                        modifier = Modifier.size(210.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Kênh thanh toán: $methodLabel",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString("1908190228"))
                            Toast.makeText(context, "Đã sao chép STK: 1908190228", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text(
                            text = "STK MBBank: 1908 190 228",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadmiPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Sao chép",
                            tint = BadmiPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Tên chủ TK: BADMISPOT JSC",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString("$refCode ${user.name.uppercase()}"))
                            Toast.makeText(context, "Đã sao chép nội dung CK!", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text(
                            text = "Nội dung CK: $refCode ${user.name.uppercase()}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = BadmiTextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Sao chép nội dung",
                            tint = BadmiPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Quét mã VietQR trên ứng dụng Ngân hàng hoặc MoMo để chuyển đúng số tiền. Sau khi chuyển xong, bấm xác nhận bên dưới để giữ sân và gửi thông báo đến chủ sân.",
                fontSize = 12.sp,
                color = BadmiTextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
fun BookingSuccessScreen(
    bookingId: String = "",
    onViewBookingDetail: (String) -> Unit,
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
                Column(modifier = Modifier.padding(20.dp)) {
                    BadmiButton(
                        text = "Xem chi tiết vé QR →",
                        onClick = {
                            if (booking != null) onViewBookingDetail(booking.id)
                            else onBackToHome()
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiOutlinedButton(
                        text = "Về trang chủ",
                        onClick = onBackToHome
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
            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(BadmiPrimaryLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Thành công",
                    tint = BadmiPrimary,
                    modifier = Modifier.size(54.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Đặt sân thành công!",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Khung giờ đã được khóa riêng cho bạn và đồng bộ lên hệ thống BadmiSpot",
                fontSize = 13.sp,
                color = BadmiTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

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
                            text = "${booking.date} • ${formatCurrency(booking.totalPrice)}",
                            fontSize = 12.sp,
                            color = BadmiPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (booking.extrasSummary.isNotBlank()) {
                            Text(
                                text = "Dịch vụ kèm: ${booking.extrasSummary}",
                                fontSize = 11.sp,
                                color = BadmiTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        BadmiQrCodeView(
                            payload = booking.qrCode,
                            modifier = Modifier.size(160.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Đưa mã ${booking.qrCode} cho lễ tân sân để quét check-in",
                            fontSize = 11.sp,
                            color = BadmiTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderSuccessScreen(
    orderId: String,
    onViewOrders: () -> Unit,
    onBackToHome: () -> Unit
) {
    val order = BadmiData.getOrderById(orderId) ?: BadmiData.sampleOrders.firstOrNull()

    Scaffold(
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    BadmiButton(
                        text = "Xem đơn hàng của tôi →",
                        onClick = onViewOrders
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiOutlinedButton(
                        text = "Về trang chủ",
                        onClick = onBackToHome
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
            Spacer(modifier = Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(BadmiPrimaryLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocalShipping,
                    contentDescription = null,
                    tint = BadmiPrimary,
                    modifier = Modifier.size(46.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Đặt hàng thành công!",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Đơn hàng BadmiStore của bạn đang được đóng gói",
                fontSize = 13.sp,
                color = BadmiTextSecondary
            )

            Spacer(modifier = Modifier.height(22.dp))
            if (order != null) {
                BadmiCard(modifier = Modifier.fillMaxWidth()) {
                    BadmiBadge(text = "MÃ ĐƠN HÀNG: ${order.orderCode}")
                    Spacer(modifier = Modifier.height(10.dp))
                    InfoRow(label = "Sản phẩm", value = order.itemsSummary)
                    InfoRow(label = "Người nhận", value = "${order.receiverName} (${order.receiverPhone})")
                    InfoRow(label = "Địa chỉ giao", value = order.shippingAddress)
                    InfoRow(label = "Thanh toán", value = order.paymentMethod)
                    if (order.discountAmount > 0) {
                        InfoRow(
                            label = "Giảm giá (${order.voucherCode ?: "Voucher"})",
                            value = "-${formatCurrency(order.discountAmount)}",
                            valueColor = BadmiPrimary
                        )
                    }
                    InfoRow(
                        label = "Tổng cộng",
                        value = formatCurrency(order.totalPrice),
                        isBold = true,
                        valueColor = BadmiPrimary
                    )
                }
            }
        }
    }
}
