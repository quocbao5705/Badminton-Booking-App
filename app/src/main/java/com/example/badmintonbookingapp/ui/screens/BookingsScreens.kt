package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.data.BadmiDateUtils
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiLocationHelper
import com.example.badmintonbookingapp.util.BadmiShareAndNotifyHelper

@Composable
fun MyBookingsScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToCancel: (String) -> Unit,
    onNavigateToRebook: (String) -> Unit = {}
) {
    if (!BadmiData.isLoggedIn) {
        EmptyStateView(
            title = "Bạn đang ở chế độ Khách",
            subtitle = "Vui lòng đăng nhập tại tab Hồ sơ hoặc đặt một sân mới để quản lý vé QR và lịch sử đặt sân của bạn."
        )
        return
    }

    val tabs = listOf("Sắp tới", "Đã hoàn thành", "Đã hủy")
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var rescheduleTarget by remember { mutableStateOf<BookingItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BadmiBackground)
    ) {
        BadmiTopBar(
            title = "Lịch hẹn ra sân",
            subtitle = "Quản lý vé QR, đổi giờ chơi & chính sách hủy 4h",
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
                subtitle = "Bạn chưa có lịch hẹn ở mục '$currentStatus'. Hãy chọn sân đối tác và đặt ngay nhé!"
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                filteredBookings.forEach { booking ->
                    val canReschedule = BadmiData.getCancelPolicy(booking.id) == CancelPolicy.FULL_REFUND
                    BookingItemCard(
                        booking = booking,
                        canReschedule = canReschedule,
                        onViewDetail = { onNavigateToDetail(booking.id) },
                        onReschedule = { rescheduleTarget = booking },
                        onCancel = { onNavigateToCancel(booking.id) },
                        onRebook = { onNavigateToRebook(booking.courtId) }
                    )
                }
            }
        }
    }

    if (rescheduleTarget != null) {
        RescheduleBookingDialog(
            booking = rescheduleTarget!!,
            onDismiss = { rescheduleTarget = null },
            onRescheduled = { rescheduleTarget = null }
        )
    }
}

@Composable
fun BookingItemCard(
    booking: BookingItem,
    canReschedule: Boolean = false,
    onViewDetail: () -> Unit,
    onReschedule: () -> Unit = {},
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

    BadmiCard(onClick = onViewDetail, accentBorderColor = statusColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mã: ${booking.bookingCode}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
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
                text = "Đồ chuẩn bị tại quầy: ${booking.extrasSummary}",
                fontSize = 11.sp,
                color = BadmiPrimary
            )
        }
        if (booking.remainingAtCounter > 0 && booking.status == "Sắp tới") {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Còn thu tại quầy: ${formatCurrency(booking.remainingAtCounter)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = BadmiOrange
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

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (booking.status == "Sắp tới") {
                    if (canReschedule) {
                        BadmiCompactOutlinedButton(
                            text = "Đổi giờ",
                            onClick = onReschedule,
                            borderColor = BadmiPrimary.copy(alpha = 0.35f),
                            contentColor = BadmiPrimaryText,
                            cornerRadius = 11.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    BadmiCompactOutlinedButton(
                        text = "Hủy",
                        onClick = onCancel,
                        borderColor = BadmiDanger.copy(alpha = 0.4f),
                        contentColor = BadmiDangerText,
                        cornerRadius = 11.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    )
                    BadmiCompactButton(
                        text = "Vé QR",
                        leadingIcon = Icons.Default.QrCode,
                        onClick = onViewDetail,
                        cornerRadius = 11.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    )
                } else {
                    BadmiCompactButton(
                        text = "Đặt lại",
                        onClick = onRebook,
                        cornerRadius = 11.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    )
                    BadmiCompactOutlinedButton(
                        text = "Chi tiết vé",
                        onClick = onViewDetail,
                        borderColor = BadmiBorder,
                        contentColor = BadmiTextPrimary,
                        cornerRadius = 11.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BookingDetailQrScreen(
    bookingId: String,
    onBackClick: () -> Unit,
    onCancelClick: () -> Unit,
    onRecruitMatchClick: (String) -> Unit = {}
) {
    val booking = BadmiData.sampleBookings.find { it.id == bookingId }
    val context = LocalContext.current
    var showRescheduleDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Chi tiết lịch đặt",
                subtitle = "Vé vào sân điện tử & Ghép kèo",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        if (booking == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                EmptyStateView(
                    title = "Không tìm thấy lịch đặt",
                    subtitle = "Lịch hẹn này không tồn tại."
                )
            }
            return@Scaffold
        }

        val court = BadmiData.sampleCourts.find { it.id == booking.courtId }
        val canReschedule = BadmiData.getCancelPolicy(booking.id) == CancelPolicy.FULL_REFUND
        val isPendingCounterOrCheck = booking.status == "Sắp tới" && (
            booking.paymentStatus.contains("Chờ", ignoreCase = true)
        )
        val badgeText = when {
            booking.status == "Đã hoàn thành" -> "ĐÃ CHECK-IN & HOÀN THÀNH"
            booking.status == "Đã hủy" -> "LỊCH ĐẶT ĐÃ HỦY"
            isPendingCounterOrCheck -> "ĐANG GIỮ CHỖ • CHỜ XÁC NHẬN"
            else -> "VÉ HỢP LỆ • SẴN SÀNG NHẬN SÂN"
        }
        val badgeBg = when {
            booking.status == "Đã hoàn thành" -> BadmiMintSoft
            booking.status == "Đã hủy" -> BadmiDangerLight
            isPendingCounterOrCheck -> BadmiOrangeLight
            else -> BadmiPrimaryLight
        }
        val badgeFg = when {
            booking.status == "Đã hoàn thành" -> BadmiTextAccent
            booking.status == "Đã hủy" -> BadmiDanger
            isPendingCounterOrCheck -> BadmiOrange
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
                        text = "Quét mã tại quầy lễ tân hoặc nhập ở Cổng Chủ sân Đối tác",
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
                    if (booking.remainingAtCounter > 0 && booking.status == "Sắp tới") {
                        InfoRow(
                            label = "Còn thu tại quầy",
                            value = formatCurrency(booking.remainingAtCounter),
                            isBold = true,
                            valueColor = BadmiOrange
                        )
                    }
                    if (booking.extrasSummary.isNotBlank()) {
                        InfoRow(label = "Dụng cụ tại quầy", value = booking.extrasSummary, valueColor = BadmiPrimary)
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

            Spacer(modifier = Modifier.height(16.dp))

            if (booking.status == "Sắp tới") {
                BadmiButton(
                    text = "Tuyển thêm bạn ghép kèo cho sân này",
                    leadingIcon = Icons.Default.Groups,
                    onClick = { onRecruitMatchClick(booking.id) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadmiOutlinedButton(
                    text = "Lưu ảnh QR",
                    leadingIcon = Icons.Default.Download,
                    onClick = {
                        val saved = BadmiShareAndNotifyHelper.saveQrToGallery(
                            context = context,
                            payload = booking.qrCode,
                            fileNamePrefix = "BadmiSpot_${booking.bookingCode}"
                        )
                        Toast.makeText(
                            context,
                            if (saved) "Đã lưu ảnh vé QR vào Thư viện ảnh!" else "Không thể lưu ảnh QR.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                )
                BadmiOutlinedButton(
                    text = "Chia sẻ vé",
                    leadingIcon = Icons.Default.Share,
                    onClick = { BadmiShareAndNotifyHelper.shareBookingTicket(context, booking) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            BadmiOutlinedButton(
                text = "Xem chỉ đường Google Maps",
                leadingIcon = Icons.Default.Directions,
                onClick = {
                    val lat = court?.latitude ?: BadmiLocationHelper.DEFAULT_LAT
                    val lng = court?.longitude ?: BadmiLocationHelper.DEFAULT_LNG
                    BadmiLocationHelper.openGoogleMapsDirections(context, lat, lng, booking.courtName)
                }
            )

            if (booking.status == "Sắp tới") {
                val canCancel = BadmiData.getCancelPolicy(booking.id) != CancelPolicy.NOT_ALLOWED
                val managerProfile = BadmiData.activePartnerManager ?: BadmiData.sampleUser.takeIf { it.isManager }
                val managedCourtIds = BadmiData.getManagedCourtsForCurrentManager().map { it.id }
                val canManagerCheckIn = managerProfile != null && (
                    managerProfile.isSuperAdmin ||
                        managerProfile.managedCourtId == booking.courtId ||
                        booking.courtId in managedCourtIds
                    )

                if (canReschedule) {
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiOutlinedButton(
                        text = "Đổi giờ chơi / Đổi số sân (Miễn phí ≥ 4h)",
                        onClick = { showRescheduleDialog = true }
                    )
                }

                if (canManagerCheckIn) {
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiButton(
                        text = "Xác nhận Check-in giao sân (Chủ sân)",
                        onClick = {
                            BadmiData.completeBooking(booking.id)
                            Toast.makeText(context, "Đã check-in vé ${booking.bookingCode}!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                if (canCancel) {
                    Spacer(modifier = Modifier.height(10.dp))
                    BadmiOutlinedButton(
                        text = "Hủy lịch hẹn này",
                        borderColor = BadmiDanger,
                        contentColor = BadmiDangerText,
                        onClick = onCancelClick
                    )
                }
            }
        }
    }

    if (showRescheduleDialog && booking != null) {
        RescheduleBookingDialog(
            booking = booking,
            onDismiss = { showRescheduleDialog = false },
            onRescheduled = { showRescheduleDialog = false }
        )
    }
}

@Composable
private fun RescheduleBookingDialog(
    booking: BookingItem,
    onDismiss: () -> Unit,
    onRescheduled: () -> Unit
) {
    val context = LocalContext.current
    val court = BadmiData.getCourtById(booking.courtId) ?: BadmiData.sampleCourts.firstOrNull() ?: return
    val days = remember { BadmiDateUtils.getUpcomingDays(7) }
    var dayIdx by remember { mutableIntStateOf(1.coerceAtMost(days.lastIndex)) }
    val selectedDay = days[dayIdx]

    val courtNumbers = remember(court.totalCourts) {
        (1..court.totalCourts.coerceIn(1, 20)).map { "Sân %02d".format(it) }
    }
    var newCourtNum by remember { mutableStateOf(booking.courtNumber) }
    val slots = BadmiData.getTimeSlotsForCourt(court, newCourtNum, selectedDay.dateKey)
    var chosenSlots by remember(dayIdx, newCourtNum) { mutableStateOf(emptySet<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Đổi giờ / Đổi sân (${booking.bookingCode})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Chọn đúng ${booking.durationHours} khung giờ trống mới tại ${court.name}:",
                    fontSize = 12.sp,
                    color = BadmiTextSecondary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    days.forEachIndexed { i, d ->
                        BadmiChip(text = "${d.dayOfWeek} (${d.dayNumber})", isSelected = dayIdx == i, onClick = { dayIdx = i })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    courtNumbers.forEach { cn ->
                        BadmiChip(text = cn, isSelected = newCourtNum == cn, onClick = { newCourtNum = cn })
                    }
                }
                slots.filter { !it.isPast && (it.isAvailable || it.lockedBookingId == booking.id) }.forEach { slot ->
                    val picked = chosenSlots.contains(slot.time)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chosenSlots = if (picked) {
                                    chosenSlots - slot.time
                                } else if (chosenSlots.size < booking.durationHours) {
                                    chosenSlots + slot.time
                                } else {
                                    chosenSlots.drop(1).toSet() + slot.time
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = picked, onCheckedChange = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${slot.time} (${formatCurrency(slot.price)})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadmiTextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            BadmiCompactButton(
                text = "Xác nhận đổi (${chosenSlots.size}/${booking.durationHours}h)",
                enabled = chosenSlots.size == booking.durationHours,
                onClick = {
                    BadmiData.rescheduleBooking(
                        bookingId = booking.id,
                        newCourtNumber = newCourtNum,
                        newDateLabel = selectedDay.fullLabel,
                        newDateKey = selectedDay.dateKey,
                        newSelectedSlots = chosenSlots.toList()
                    ).onSuccess {
                        Toast.makeText(context, "Đã đổi sang $newCourtNum • ${selectedDay.fullLabel}!", Toast.LENGTH_LONG).show()
                        onRescheduled()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Không thể đổi lịch", Toast.LENGTH_LONG).show()
                    }
                },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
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
            "Lịch còn từ 4 tiếng trở lên trước giờ chơi: được hoàn 100%, trả lượt voucher và giải phóng khung giờ ngay."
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
                text = "Xác nhận hủy đặt sân",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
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
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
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
                            fontSize = 13.sp,
                            color = BadmiTextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            BadmiCompactButton(
                text = "Xác nhận hủy lịch",
                enabled = policy != CancelPolicy.NOT_ALLOWED,
                containerColor = BadmiDanger,
                onClick = { onConfirmCancel(selectedReason) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Giữ lại lịch", color = BadmiTextSecondary)
            }
        }
    )
}
