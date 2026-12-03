package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiLocationHelper

@Composable
fun MyBookingsScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToCancel: (String) -> Unit,
    onNavigateToRebook: (String) -> Unit = {}
) {
    val tabs = listOf("Sắp tới", "Đã hoàn thành", "Đã hủy")
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BadmiBackground)
            .padding(bottom = 80.dp)
    ) {
        BadmiTopBar(
            title = "Lịch hẹn ra sân",
            subtitle = "Quản lý lượt đặt & vé check-in QR",
            showBack = false
        )

        SecondaryTabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = BadmiSurface,
            contentColor = BadmiPrimary,
            indicator = {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedTabIndex),
                    color = BadmiPrimary
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                val count = BadmiData.getFilteredBookings(status = title).size
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = {
                        Text(
                            text = "$title ($count)",
                            fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                )
            }
        }

        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            BadmiSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Tìm theo tên sân, mã đặt sân..."
            )
        }

        val currentStatus = tabs[selectedTabIndex]
        val filteredBookings = BadmiData.getFilteredBookings(status = currentStatus, query = searchQuery)

        if (filteredBookings.isEmpty()) {
            EmptyStateView(
                title = "Chưa có lịch đặt nào",
                subtitle = "Bạn chưa có lịch hẹn ở mục '$currentStatus'. Hãy tìm sân và đặt lịch ngay nhé!"
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                filteredBookings.forEach { booking ->
                    BookingItemCard(
                        booking = booking,
                        onViewDetail = { onNavigateToDetail(booking.id) },
                        onCancel = { onNavigateToCancel(booking.id) },
                        onRebook = { onNavigateToRebook(booking.courtId) }
                    )
                }
            }
        }
    }
}

@Composable
fun BookingItemCard(
    booking: BookingItem,
    onViewDetail: () -> Unit,
    onCancel: () -> Unit,
    onRebook: () -> Unit = {}
) {
    val statusColor = when (booking.status) {
        "Sắp tới" -> BadmiPrimary
        "Đã hoàn thành" -> BadmiTextAccent
        else -> BadmiDanger
    }
    val statusBg = when (booking.status) {
        "Sắp tới" -> BadmiPrimaryLight
        "Đã hoàn thành" -> BadmiMintSoft
        else -> BadmiDangerLight
    }

    BadmiCard(onClick = onViewDetail) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mã: ${booking.bookingCode}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BadmiBadge(
                    text = booking.paymentStatus,
                    containerColor = BadmiSurfaceVariant,
                    contentColor = BadmiTextSecondary
                )
                BadmiBadge(
                    text = booking.status,
                    containerColor = statusBg,
                    contentColor = statusColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = booking.courtName,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = BadmiTextPrimary
        )
        Text(
            text = "${booking.courtNumber} • ${booking.address}",
            fontSize = 12.sp,
            color = BadmiTextSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Event,
                contentDescription = null,
                tint = BadmiPrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${booking.date} (${booking.timeSlot})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = BadmiTextPrimary
            )
        }

        if (booking.extrasSummary.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dịch vụ thêm: ${booking.extrasSummary}",
                fontSize = 11.sp,
                color = BadmiPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = BadmiBorderLight)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatCurrency(booking.totalPrice),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiPrimary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (booking.status == "Sắp tới") {
                    TextButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.textButtonColors(contentColor = BadmiDanger)
                    ) {
                        Text("Hủy lịch", fontSize = 12.sp)
                    }

                    Button(
                        onClick = onViewDetail,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BadmiPrimary,
                            contentColor = BadmiTextWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.QrCode,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Check-in QR", fontSize = 12.sp)
                        }
                    }
                } else {
                    TextButton(onClick = onRebook) {
                        Text("Đặt lại sân", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BadmiPrimary)
                    }
                    OutlinedButton(
                        onClick = onViewDetail,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Chi tiết vé", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun BookingDetailQrScreen(
    bookingId: String,
    onBackClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val booking = BadmiData.sampleBookings.find { it.id == bookingId } ?: BadmiData.sampleBookings.firstOrNull()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Chi tiết lịch đặt",
                subtitle = "Vé vào sân điện tử",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        if (booking == null) {
            EmptyStateView("Không tìm thấy lịch đặt", "Lịch hẹn này không tồn tại.")
            return@Scaffold
        }

        val court = BadmiData.sampleCourts.find { it.id == booking.courtId }
        val badgeText = when (booking.status) {
            "Đã hoàn thành" -> "ĐÃ CHECK-IN & HOÀN THÀNH"
            "Đã hủy" -> "LỊCH ĐẶT ĐÃ HỦY"
            else -> "VÉ HỢP LỆ • SẴN SÀNG NHẬN SÂN"
        }
        val badgeBg = when (booking.status) {
            "Đã hoàn thành" -> BadmiMintSoft
            "Đã hủy" -> BadmiDangerLight
            else -> BadmiPrimaryLight
        }
        val badgeFg = when (booking.status) {
            "Đã hoàn thành" -> BadmiTextAccent
            "Đã hủy" -> BadmiDanger
            else -> BadmiTextAccent
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BadmiCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BadmiBadge(
                        text = badgeText,
                        containerColor = badgeBg,
                        contentColor = badgeFg
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = booking.courtName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = booking.courtNumber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BadmiPrimary
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    BadmiQrCodeView(
                        payload = booking.qrCode,
                        modifier = Modifier.size(190.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = booking.qrCode,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    Text(
                        text = "Quét mã tại quầy lễ tân hoặc nhập ở màn Quản lý Sân",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = BadmiBorderLight)
                    Spacer(modifier = Modifier.height(14.dp))

                    InfoRow(label = "Mã đặt sân", value = booking.bookingCode)
                    InfoRow(label = "Người đặt", value = "${booking.customerName} (${booking.customerPhone})")
                    InfoRow(label = "Thời gian", value = booking.timeSlot)
                    InfoRow(label = "Ngày", value = booking.date)
                    InfoRow(label = "Địa chỉ", value = booking.address)
                    InfoRow(label = "Kênh thanh toán", value = booking.paymentMethod)
                    InfoRow(label = "Trạng thái phí", value = booking.paymentStatus, isBold = true)
                    if (booking.extrasSummary.isNotBlank()) {
                        InfoRow(label = "Dịch vụ thuê kèm", value = booking.extrasSummary)
                    }
                    if (booking.playerNote.isNotBlank()) {
                        InfoRow(label = "Ghi chú", value = booking.playerNote)
                    }
                    if (booking.checkedInAt.isNotBlank()) {
                        InfoRow(label = "Giờ Check-in", value = booking.checkedInAt, valueColor = BadmiPrimary)
                    }
                    if (booking.cancelReason.isNotBlank()) {
                        InfoRow(label = "Lý do hủy", value = booking.cancelReason, valueColor = BadmiDanger)
                    }
                    InfoRow(
                        label = "Tổng tiền",
                        value = formatCurrency(booking.totalPrice),
                        isBold = true,
                        valueColor = BadmiPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            BadmiButton(
                text = "Xem chỉ đường Google Maps",
                leadingIcon = Icons.Default.Navigation,
                onClick = {
                    val lat = court?.latitude ?: BadmiLocationHelper.DEFAULT_LAT
                    val lng = court?.longitude ?: BadmiLocationHelper.DEFAULT_LNG
                    BadmiLocationHelper.openGoogleMapsDirections(context, lat, lng, booking.courtName)
                }
            )

            if (booking.status == "Sắp tới") {
                if (BadmiData.sampleUser.isManager) {
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiOutlinedButton(
                        text = "Xác nhận Check-in giao sân (Quản lý)",
                        onClick = {
                            BadmiData.completeBooking(booking.id)
                            Toast.makeText(context, "Đã check-in vé ${booking.bookingCode}!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                TextButton(onClick = onCancelClick) {
                    Text(
                        text = "Bạn muốn hủy lịch hẹn này?",
                        color = BadmiDanger,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun CancelBookingDialog(
    bookingId: String,
    onDismiss: () -> Unit,
    onConfirmCancel: (reason: String) -> Unit
) {
    val reasons = listOf(
        "Bận việc đột xuất không sắp xếp được",
        "Thay đổi địa điểm chơi khác",
        "Đặt nhầm khung giờ",
        "Lý do thời tiết / sức khỏe",
        "Lý do khác"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    val policy = remember(bookingId) { BadmiData.getCancelPolicy(bookingId) }
    val policyText = when (policy) {
        CancelPolicy.FULL_REFUND ->
            "Lịch còn từ 4 tiếng trở lên trước giờ chơi: được hoàn 100% và giải phóng khung giờ ngay."
        CancelPolicy.NO_REFUND ->
            "Lịch còn dưới 4 tiếng trước giờ chơi: vẫn hủy được để nhường sân nhưng KHÔNG được hoàn tiền."
        CancelPolicy.NOT_ALLOWED ->
            "Lịch này đã tới giờ chơi hoặc không còn ở trạng thái sắp tới nên không thể hủy."
    }
    val policyColor = if (policy == CancelPolicy.FULL_REFUND) BadmiTextSecondary else BadmiDanger

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Hủy lịch hẹn ra sân",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = BadmiTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Chính sách: hủy trước 4 tiếng được hoàn 100%.",
                    fontSize = 12.sp,
                    color = BadmiTextSecondary
                )
                Text(
                    text = policyText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = policyColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Vui lòng chọn lý do hủy:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BadmiTextPrimary
                )

                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            colors = RadioButtonDefaults.colors(selectedColor = BadmiPrimary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = reason,
                            fontSize = 12.sp,
                            color = BadmiTextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCancel(selectedReason) },
                enabled = policy != CancelPolicy.NOT_ALLOWED,
                colors = ButtonDefaults.buttonColors(containerColor = BadmiDanger)
            ) {
                Text("Xác nhận hủy lịch", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Giữ lại lịch", color = BadmiTextSecondary)
            }
        }
    )
}

@Composable
fun EmptyStateView(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .background(BadmiPrimaryLight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.EventBusy,
                contentDescription = null,
                tint = BadmiPrimary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = BadmiTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = BadmiTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
