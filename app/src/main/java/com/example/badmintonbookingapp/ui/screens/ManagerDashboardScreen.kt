package com.example.badmintonbookingapp.ui.screens

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.data.BadmiDateUtils
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtServiceItem
import com.example.badmintonbookingapp.model.SlotLockType
import com.example.badmintonbookingapp.model.TimeSlot
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerDashboardScreen(
    onBackClick: () -> Unit,
    onSwitchToPlayerHome: () -> Unit = onBackClick,
    onViewBookingDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val partnerManager = BadmiData.activePartnerManager
    val managedCourts = BadmiData.getManagedCourtsForCurrentManager()

    if (partnerManager == null || managedCourts.isEmpty()) {
        Scaffold(
            topBar = {
                BadmiTopBar(
                    title = "Cổng Chủ sân Đối tác",
                    onBackClick = onBackClick
                )
            }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                EmptyStateView(
                    title = "Yêu cầu tài khoản Chủ sân",
                    subtitle = "Người dùng thường không thể vào khu vực này. Vui lòng bật nút gạt 'Chế độ Chủ sân Đối tác' trong mục Cá nhân và nhập đúng tài khoản, mật khẩu do BadmiSpot cấp."
                )
            }
        }
        return
    }

    val isSuperAdmin = partnerManager.isSuperAdmin
    val tabs = listOf("Sơ đồ giờ sân", "Check-in QR", "Đặt sân & Doanh thu", "Cập nhật Sân & Đồ")
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCourtFilter by remember(partnerManager.id) {
        mutableStateOf(if (isSuperAdmin) "ALL" else managedCourts.first().id)
    }
    var selectedPeriodDays by remember { mutableIntStateOf(0) } // 0 = Tất cả, 1 = Hôm nay, 7 = 7 ngày

    val summary = BadmiData.getManagerDashboardSummary(selectedCourtFilter, selectedPeriodDays)

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Cổng Chủ sân Đối tác",
                subtitle = if (isSuperAdmin) {
                    "Quản trị tổng (${managedCourts.size} cụm sân đối tác)"
                } else {
                    "Quản lý sân: ${managedCourts.first().name}"
                },
                onBackClick = onBackClick,
                actions = {
                    BadmiCompactOutlinedButton(
                        text = "Thoát Chủ sân",
                        onClick = {
                            BadmiData.exitPartnerPortal()
                            onSwitchToPlayerHome()
                        },
                        borderColor = BadmiDanger.copy(alpha = 0.45f),
                        contentColor = BadmiDangerText,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
        ) {
            // Summary KPI Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadmiCard(modifier = Modifier.weight(1f)) {
                    Text("Doanh thu đặt sân", fontSize = 11.sp, color = BadmiTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrency(summary.totalRevenue),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )
                    Text(
                        text = "${summary.completedBookingsCount} hoàn tất • ${summary.upcomingBookingsCount} sắp tới",
                        fontSize = 10.sp,
                        color = BadmiTextMuted
                    )
                }
                BadmiCard(modifier = Modifier.weight(1f)) {
                    Text("Trạng thái sân real-time", fontSize = 11.sp, color = BadmiTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${summary.pendingPaymentConfirmCount} chờ duyệt CK",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.pendingPaymentConfirmCount > 0) BadmiOrange else BadmiTextPrimary
                    )
                    Text(
                        text = "${summary.walkInLocksCount} khách vãng lai • ${summary.maintenanceLocksCount} bảo trì",
                        fontSize = 10.sp,
                        color = BadmiTextSecondary
                    )
                }
            }

            SecondaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = BadmiSurface,
                contentColor = BadmiPrimary,
                edgePadding = 12.dp,
                indicator = {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(selectedTab),
                        color = BadmiPrimary
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> ManagerSlotMatrixTab(courts = managedCourts, onViewDetail = onViewBookingDetail)
                1 -> ManagerCheckInTab(
                    isSuperAdmin = isSuperAdmin,
                    managedCourtId = managedCourts.first().id,
                    onCheckInSuccess = { bk ->
                        Toast.makeText(context, "Đã check-in vé ${bk.bookingCode}!", Toast.LENGTH_SHORT).show()
                    },
                    onViewDetail = onViewBookingDetail
                )
                2 -> ManagerBookingsRevenueTab(
                    courts = managedCourts,
                    isSuperAdmin = isSuperAdmin,
                    selectedCourtFilter = selectedCourtFilter,
                    onCourtFilterChange = { selectedCourtFilter = it },
                    selectedPeriodDays = selectedPeriodDays,
                    onPeriodChange = { selectedPeriodDays = it },
                    onViewDetail = onViewBookingDetail
                )
                3 -> ManagerPartnerCourtsConfigTab(courts = managedCourts, isSuperAdmin = isSuperAdmin)
            }
        }
    }
}

@Composable
private fun ManagerSlotMatrixTab(
    courts: List<Court>,
    onViewDetail: (String) -> Unit
) {
    val context = LocalContext.current
    if (courts.isEmpty()) return

    var selectedCourtId by remember(courts.first().id) { mutableStateOf(courts.first().id) }
    val selectedCourt = courts.find { it.id == selectedCourtId } ?: courts.first()
    val days = remember { BadmiDateUtils.getUpcomingDays(7) }
    var selectedDayIdx by remember { mutableIntStateOf(0) }
    val selectedDay = days[selectedDayIdx]

    val courtNumbers = remember(selectedCourt.totalCourts) {
        (1..selectedCourt.totalCourts.coerceIn(1, 20)).map { "Sân %02d".format(it) }
    }
    var selectedSubCourt by remember(selectedCourt.id, courtNumbers) { mutableStateOf(courtNumbers.first()) }
    val slots = BadmiData.getTimeSlotsForCourt(selectedCourt, selectedSubCourt, selectedDay.dateKey)

    var slotActionTarget by remember { mutableStateOf<TimeSlot?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BadmiCard {
            Text(
                text = "Cập nhật giờ trống / kín Real-time",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = BadmiTextPrimary
            )
            Text(
                text = "Chạm vào khung giờ trống để khóa khi có khách vãng lai / khách gọi Zalo, hoặc mở lại sân trống cho người chơi đặt trên App.",
                fontSize = 12.sp,
                color = BadmiTextSecondary
            )
        }

        // Chọn cụm sân đối tác
        Text("1. Chọn cụm sân đối tác", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            courts.forEach { c ->
                BadmiChip(
                    text = c.name,
                    isSelected = c.id == selectedCourt.id,
                    onClick = { selectedCourtId = c.id }
                )
            }
        }

        // Chọn ngày
        Text("2. Ngày vận hành", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEachIndexed { idx, d ->
                BadmiChip(
                    text = "${d.dayOfWeek} (${d.dayNumber})",
                    isSelected = selectedDayIdx == idx,
                    onClick = { selectedDayIdx = idx }
                )
            }
        }

        // Chọn sân con
        Text("3. Chọn sân (${selectedCourt.totalCourts} sân • Mở cửa ${selectedCourt.openingHours})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            courtNumbers.forEach { cNum ->
                BadmiChip(
                    text = cNum,
                    isSelected = selectedSubCourt == cNum,
                    onClick = { selectedSubCourt = cNum }
                )
            }
        }

        // Chú thích màu trạng thái
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendItem(color = BadmiSurface, border = BadmiBorder, label = "Đang trống")
            LegendItem(color = BadmiPrimary, border = null, label = "Khách App")
            LegendItem(color = BadmiOrangeLight, border = BadmiOrange, label = "Vãng lai")
            LegendItem(color = BadmiSurfaceVariant, border = BadmiBorder, label = "Bảo trì")
        }

        // Lưới khung giờ
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slots.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { slot ->
                        val isPastEmpty = slot.isPast && slot.lockType == null
                        val bg = when {
                            slot.lockType == SlotLockType.BOOKING -> BadmiPrimary
                            slot.lockType == SlotLockType.WALK_IN -> BadmiOrangeLight
                            slot.lockType == SlotLockType.MAINTENANCE -> BadmiSurfaceVariant
                            isPastEmpty -> BadmiSurfaceVariant.copy(alpha = 0.7f)
                            else -> BadmiSurface
                        }
                        val fg = when {
                            slot.lockType == SlotLockType.BOOKING -> Color.White
                            slot.lockType == SlotLockType.WALK_IN -> BadmiOrange
                            slot.lockType == SlotLockType.MAINTENANCE || isPastEmpty -> BadmiTextMuted
                            else -> BadmiTextPrimary
                        }
                        val borderCol = when (slot.lockType) {
                            SlotLockType.BOOKING -> BadmiPrimary
                            SlotLockType.WALK_IN -> BadmiOrange
                            else -> BadmiBorder
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(13.dp))
                                .background(bg)
                                .border(1.dp, borderCol, RoundedCornerShape(13.dp))
                                .clickable(enabled = !isPastEmpty) { slotActionTarget = slot }
                                .padding(10.dp)
                        ) {
                            Column {
                                Text(slot.time, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = fg)
                                Text(
                                    text = when {
                                        slot.lockType == SlotLockType.BOOKING -> "App: ${slot.lockNote.ifBlank { "Đã đặt" }}"
                                        slot.lockType == SlotLockType.WALK_IN -> "Quầy: ${slot.lockNote}"
                                        slot.lockType == SlotLockType.MAINTENANCE -> "Khóa: ${slot.lockNote}"
                                        isPastEmpty -> "Đã qua giờ"
                                        else -> "Trống • ${formatCurrency(slot.price)}"
                                    },
                                    fontSize = 10.sp,
                                    color = if (slot.lockType == SlotLockType.BOOKING) Color.White.copy(alpha = 0.9f) else fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (slotActionTarget != null) {
        val target = slotActionTarget!!
        var walkInNote by remember(target) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { slotActionTarget = null },
            title = {
                Text(
                    text = "$selectedSubCourt • ${target.time}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (target.lockType) {
                        null -> {
                            Text(
                                text = "Khung giờ đang trống trên App (${formatCurrency(target.price)}). Chọn thao tác cập nhật nhanh:",
                                fontSize = 13.sp,
                                color = BadmiTextSecondary
                            )
                            OutlinedTextField(
                                value = walkInNote,
                                onValueChange = { walkInNote = it },
                                label = { Text("Ghi chú khách vãng lai / SĐT Zalo (Tùy chọn)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            BadmiButton(
                                text = "Khóa cho Khách vãng lai / Zalo",
                                onClick = {
                                    BadmiData.lockSlotByManager(
                                        courtId = selectedCourt.id,
                                        courtNumber = selectedSubCourt,
                                        dateKey = selectedDay.dateKey,
                                        timeSlot = target.time,
                                        lockType = SlotLockType.WALK_IN,
                                        note = walkInNote.ifBlank { "Khách vãng lai tại quầy" }
                                    )
                                    Toast.makeText(context, "Đã khóa $selectedSubCourt (${target.time}) trên toàn hệ thống!", Toast.LENGTH_SHORT).show()
                                    slotActionTarget = null
                                }
                            )
                            BadmiOutlinedButton(
                                text = "Khóa Bảo trì mặt sân / đèn",
                                onClick = {
                                    BadmiData.lockSlotByManager(
                                        courtId = selectedCourt.id,
                                        courtNumber = selectedSubCourt,
                                        dateKey = selectedDay.dateKey,
                                        timeSlot = target.time,
                                        lockType = SlotLockType.MAINTENANCE,
                                        note = walkInNote.ifBlank { "Bảo trì định kỳ" }
                                    )
                                    Toast.makeText(context, "Đã đánh dấu bảo trì khung giờ ${target.time}", Toast.LENGTH_SHORT).show()
                                    slotActionTarget = null
                                }
                            )
                        }
                        SlotLockType.BOOKING -> {
                            Text(
                                text = "Khung giờ này do khách đặt qua App: ${target.lockNote}. Bạn có thể xem chi tiết vé hoặc hỗ trợ hủy hoàn 100%.",
                                fontSize = 13.sp,
                                color = BadmiTextSecondary
                            )
                            if (!target.lockedBookingId.isNullOrBlank()) {
                                BadmiButton(
                                    text = "Xem vé QR của khách",
                                    onClick = {
                                        val id = target.lockedBookingId
                                        slotActionTarget = null
                                        onViewDetail(id)
                                    }
                                )
                                BadmiOutlinedButton(
                                    text = "Hủy & hoàn tiền 100%",
                                    borderColor = BadmiDanger,
                                    contentColor = BadmiDangerText,
                                    onClick = {
                                        val ok = BadmiData.cancelBooking(
                                            target.lockedBookingId,
                                            "Chủ sân hỗ trợ hủy & giải phóng khung giờ",
                                            byManager = true
                                        )
                                        Toast.makeText(
                                            context,
                                            if (ok) "Đã hủy vé & nhả khung giờ ${target.time}!" else "Không thể hủy vé này.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        slotActionTarget = null
                                    }
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = "Trạng thái hiện tại: ${target.lockType.label} (${target.lockNote}). Mở khóa để khách trên App có thể đặt lại khung giờ này?",
                                fontSize = 13.sp,
                                color = BadmiTextSecondary
                            )
                            BadmiButton(
                                text = "Mở lại giờ trống trên App",
                                onClick = {
                                    BadmiData.unlockSlotByManager(
                                        courtId = selectedCourt.id,
                                        courtNumber = selectedSubCourt,
                                        dateKey = selectedDay.dateKey,
                                        timeSlot = target.time
                                    )
                                    Toast.makeText(context, "Đã mở lại khung giờ ${target.time}!", Toast.LENGTH_SHORT).show()
                                    slotActionTarget = null
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { slotActionTarget = null }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun ManagerCheckInTab(
    isSuperAdmin: Boolean,
    managedCourtId: String,
    onCheckInSuccess: (BookingItem) -> Unit,
    onViewDetail: (String) -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var lastCheckedBooking by remember { mutableStateOf<BookingItem?>(null) }
    var showQrScanner by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showQrScanner = true
        } else {
            Toast.makeText(context, "Cần quyền Camera để quét mã QR vé.", Toast.LENGTH_SHORT).show()
        }
    }

    val upcoming = BadmiData.getFilteredBookings(
        status = "Sắp tới",
        includeAllUsers = true,
        courtIdFilter = if (isSuperAdmin) "ALL" else managedCourtId
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BadmiCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = BadmiPrimary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Soát vé Check-in & Giao dụng cụ tại quầy", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BadmiTextPrimary)
                    Text("Nhập mã đặt sân (VD: BMSP-8823) hoặc mã QR khách đưa", fontSize = 12.sp, color = BadmiTextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = codeInput,
                onValueChange = {
                    codeInput = it
                    feedbackMessage = null
                },
                placeholder = { Text("Nhập BMSP-xxxx hoặc BADMI-QR-xxxx") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (upcoming.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text("Vé sắp tới chờ check-in (${upcoming.size}):", fontSize = 11.sp, color = BadmiTextMuted)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    upcoming.forEach { bk ->
                        BadmiChip(
                            text = "${bk.bookingCode} • ${bk.customerName}",
                            isSelected = codeInput.equals(bk.bookingCode, ignoreCase = true),
                            onClick = {
                                codeInput = bk.bookingCode
                                feedbackMessage = null
                            }
                        )
                    }
                }
            }

            if (feedbackMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = if (isError) BadmiDangerLight else BadmiMintSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackMessage!!,
                        color = if (isError) BadmiDanger else BadmiTextAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadmiOutlinedButton(
                    text = "Quét QR Camera",
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(0.9f)
                )
                BadmiButton(
                    text = "Check-in ngay",
                    leadingIcon = Icons.Default.Verified,
                    onClick = {
                        BadmiData.checkInBookingByCodeOrQr(codeInput)
                            .onSuccess { checked ->
                                isError = false
                                lastCheckedBooking = checked
                                feedbackMessage = "Check-in thành công! Đã mở ${checked.courtNumber} cho khách ${checked.customerName}."
                                codeInput = ""
                                onCheckInSuccess(checked)
                            }
                            .onFailure { err ->
                                isError = true
                                feedbackMessage = err.message
                            }
                    },
                    modifier = Modifier.weight(1.1f)
                )
            }
        }

        if (lastCheckedBooking != null) {
            val bk = lastCheckedBooking!!
            BadmiCard(onClick = { onViewDetail(bk.id) }, accentBorderColor = BadmiPrimary) {
                BadmiBadge(text = "VỪA CHECK-IN LÚC ${bk.checkedInAt}")
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(label = "Khách hàng", value = "${bk.customerName} (${bk.customerPhone})")
                InfoRow(label = "Sân & Giờ", value = "${bk.courtName} • ${bk.courtNumber} (${bk.timeSlot})")
                if (bk.extrasSummary.isNotBlank()) {
                    InfoRow(label = "Chuẩn bị đồ tại quầy", value = bk.extrasSummary, isBold = true, valueColor = BadmiOrange)
                }
                InfoRow(label = "Trạng thái thu phí", value = "${bk.paymentStatus} (${formatCurrency(bk.totalPrice)})", isBold = true, valueColor = BadmiPrimary)
            }
        }
    }

    if (showQrScanner) {
        CameraQrScannerDialog(
            onQrDetected = { rawQr ->
                showQrScanner = false
                codeInput = rawQr
                BadmiData.checkInBookingByCodeOrQr(rawQr)
                    .onSuccess { checked ->
                        isError = false
                        lastCheckedBooking = checked
                        feedbackMessage = "Quét QR thành công! Đã mở ${checked.courtNumber} cho khách ${checked.customerName}."
                        codeInput = ""
                        onCheckInSuccess(checked)
                    }
                    .onFailure { err ->
                        isError = true
                        feedbackMessage = err.message ?: "Mã QR không hợp lệ."
                    }
            },
            onDismiss = { showQrScanner = false }
        )
    }
}

@Composable
private fun CameraQrScannerDialog(
    onQrDetected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var handled by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quét mã QR Vé BadmiSpot", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Đưa mã QR trên điện thoại khách vào khung camera.", fontSize = 12.sp, color = BadmiTextSecondary)
                val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
                val barcodeScanner = remember { BarcodeScanning.getClient() }
                DisposableEffect(Unit) {
                    onDispose {
                        runCatching { barcodeScanner.close() }
                        runCatching { cameraExecutor.shutdown() }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                runCatching {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                        val mediaImage = imageProxy.image
                                        if (mediaImage != null && !handled) {
                                            val inputImage = InputImage.fromMediaImage(
                                                mediaImage,
                                                imageProxy.imageInfo.rotationDegrees
                                            )
                                            barcodeScanner.process(inputImage)
                                                .addOnSuccessListener { barcodes ->
                                                    val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                                    if (!raw.isNullOrBlank() && !handled) {
                                                        handled = true
                                                        onQrDetected(raw)
                                                    }
                                                }
                                                .addOnCompleteListener { imageProxy.close() }
                                        } else {
                                            imageProxy.close()
                                        }
                                    }
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
private fun ManagerBookingsRevenueTab(
    courts: List<Court>,
    isSuperAdmin: Boolean,
    selectedCourtFilter: String,
    onCourtFilterChange: (String) -> Unit,
    selectedPeriodDays: Int,
    onPeriodChange: (Int) -> Unit,
    onViewDetail: (String) -> Unit
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf("Tất cả") }
    val effectiveFilter = if (isSuperAdmin) selectedCourtFilter else courts.first().id
    val allScopeBookings = BadmiData.getFilteredBookings(
        status = "Tất cả",
        includeAllUsers = true,
        courtIdFilter = effectiveFilter
    )
    val periodScopedBookings = remember(allScopeBookings, selectedPeriodDays) {
        if (selectedPeriodDays <= 0) allScopeBookings
        else {
            val todayKey = BadmiDateUtils.todayKey()
            val minMillis = System.currentTimeMillis() - selectedPeriodDays * 86_400_000L
            allScopeBookings.filter { bk ->
                if (selectedPeriodDays == 1) bk.dateKey == todayKey || bk.date.contains("Hôm nay", true)
                else bk.createdAtMillis >= minMillis
            }
        }
    }
    val bookings = remember(periodScopedBookings, statusFilter) {
        if (statusFilter == "Tất cả") periodScopedBookings
        else periodScopedBookings.filter { it.status.equals(statusFilter, ignoreCase = true) }
    }
    var cancelConfirmTarget by remember { mutableStateOf<com.example.badmintonbookingapp.model.BookingItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Lọc theo kỳ thống kê
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0 to "Tất cả thời gian", 1 to "Hôm nay", 7 to "7 ngày qua").forEach { (days, label) ->
                BadmiChip(
                    text = label,
                    isSelected = selectedPeriodDays == days,
                    onClick = { onPeriodChange(days) }
                )
            }
        }

        // Lọc theo từng sân đối tác (chỉ hiện nhiều sân nếu là Super Admin)
        if (isSuperAdmin) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BadmiChip(
                    text = "Cả ${courts.size} sân",
                    isSelected = selectedCourtFilter == "ALL",
                    onClick = { onCourtFilterChange("ALL") }
                )
                courts.forEach { c ->
                    BadmiChip(
                        text = c.name.removePrefix("Sân Cầu Lông ").removePrefix("CLB Cầu Lông "),
                        isSelected = selectedCourtFilter == c.id,
                        onClick = { onCourtFilterChange(c.id) }
                    )
                }
            }
        }

        // Biểu đồ Doanh thu & Lấp đầy 7 ngày theo dữ liệu thực (khớp với KPI tổng)
        BadmiCard {
            val activeBookings = periodScopedBookings.filter { it.status != "Đã hủy" }
            val nonRefundCanceled = periodScopedBookings.filter { it.paymentStatus == "Không hoàn tiền (hủy sát giờ)" }
            val totalRev = activeBookings.sumOf { it.totalPrice } + nonRefundCanceled.sumOf { it.paidAmount }
            val dayLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
            val dayValues = remember(periodScopedBookings) {
                val buckets = IntArray(7)
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                val cal = java.util.Calendar.getInstance()
                val addBookingToBucket: (com.example.badmintonbookingapp.model.BookingItem, Int) -> Unit = { bk, amount ->
                    val parsedDate = runCatching { if (bk.dateKey.isNotBlank()) sdf.parse(bk.dateKey) else null }.getOrNull()
                    val slotIdx = if (parsedDate != null) {
                        cal.time = parsedDate
                        when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
                            java.util.Calendar.MONDAY -> 0
                            java.util.Calendar.TUESDAY -> 1
                            java.util.Calendar.WEDNESDAY -> 2
                            java.util.Calendar.THURSDAY -> 3
                            java.util.Calendar.FRIDAY -> 4
                            java.util.Calendar.SATURDAY -> 5
                            else -> 6
                        }
                    } else {
                        when {
                            bk.date.contains("Thứ Hai", true) -> 0
                            bk.date.contains("Thứ Ba", true) -> 1
                            bk.date.contains("Thứ Tư", true) -> 2
                            bk.date.contains("Thứ Năm", true) -> 3
                            bk.date.contains("Thứ Sáu", true) -> 4
                            bk.date.contains("Thứ Bảy", true) -> 5
                            bk.date.contains("Chủ Nhật", true) -> 6
                            else -> 0
                        }
                    }
                    buckets[slotIdx] += amount
                }
                activeBookings.forEach { bk -> addBookingToBucket(bk, bk.totalPrice) }
                nonRefundCanceled.forEach { bk -> addBookingToBucket(bk, bk.paidAmount) }
                val maxVal = buckets.maxOrNull()?.coerceAtLeast(1) ?: 1
                buckets.map { v -> if (v == 0) 0.08f else (v.toFloat() / maxVal.toFloat()).coerceIn(0.16f, 1f) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Biểu đồ doanh thu 7 ngày", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Text(formatCurrency(totalRev), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiPrimary)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val barCount = dayValues.size
                val slotW = size.width / barCount
                val barW = slotW * 0.48f
                dayValues.forEachIndexed { i, ratio ->
                    val barH = size.height * ratio
                    val x = i * slotW + (slotW - barW) / 2f
                    val y = size.height - barH
                    drawRoundRect(
                        color = if (i >= 5) BadmiOrange else BadmiPrimary,
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                dayLabels.forEach { d ->
                    Text(d, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = BadmiTextMuted)
                }
            }
        }

        // Lọc trạng thái vé
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Tất cả", "Sắp tới", "Đã hoàn thành", "Đã hủy").forEach { st ->
                BadmiChip(
                    text = st,
                    isSelected = statusFilter == st,
                    onClick = { statusFilter = st }
                )
            }
        }

        if (bookings.isEmpty()) {
            EmptyStateView("Chưa có lượt đặt sân", "Không có vé nào khớp bộ lọc hiện tại.")
        } else {
            bookings.forEach { bk ->
                val needsPaymentApprove = bk.paymentStatus == "Chờ xác nhận CK" || bk.paymentStatus == "Chờ duyệt cọc 30%"
                BadmiCard(onClick = { onViewDetail(bk.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bk.bookingCode,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = BadmiTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BadmiBadge(
                            text = "${bk.status} • ${bk.paymentStatus}",
                            containerColor = when {
                                bk.status == "Đã hủy" -> BadmiDangerLight
                                needsPaymentApprove -> BadmiOrangeLight
                                else -> BadmiPrimaryLight
                            },
                            contentColor = when {
                                bk.status == "Đã hủy" -> BadmiDanger
                                needsPaymentApprove -> BadmiOrange
                                else -> BadmiPrimary
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${bk.courtName} (${bk.courtNumber})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = BadmiTextPrimary)
                    Text("Khách: ${bk.customerName} (${bk.customerPhone}) • ${bk.date} ${bk.timeSlot}", fontSize = 12.sp, color = BadmiTextSecondary)
                    if (bk.extrasSummary.isNotBlank()) {
                        Text("Đồ thuê/mua kèm tại sân: ${bk.extrasSummary}", fontSize = 11.sp, color = BadmiPrimary)
                    }
                    if (bk.remainingAtCounter > 0 && bk.status == "Sắp tới") {
                        Text("Còn thu thêm tại quầy: ${formatCurrency(bk.remainingAtCounter)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BadmiOrange)
                    }
                    if (bk.playerNote.isNotBlank()) {
                        Text("Ghi chú: \"${bk.playerNote}\"", fontSize = 11.sp, color = BadmiTextSecondary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formatCurrency(bk.totalPrice), fontWeight = FontWeight.Bold, color = BadmiPrimary)
                        if (bk.status == "Sắp tới") {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (needsPaymentApprove) {
                                    BadmiCompactOutlinedButton(
                                        text = "Duyệt CK",
                                        onClick = {
                                            BadmiData.confirmBookingPayment(bk.id)
                                            Toast.makeText(context, "Đã duyệt thanh toán cho ${bk.bookingCode}", Toast.LENGTH_SHORT).show()
                                        },
                                        borderColor = BadmiPrimary.copy(alpha = 0.4f),
                                        contentColor = BadmiPrimaryText,
                                        cornerRadius = 11.dp,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                                BadmiCompactOutlinedButton(
                                    text = "Hủy",
                                    onClick = { cancelConfirmTarget = bk },
                                    borderColor = BadmiDanger.copy(alpha = 0.4f),
                                    contentColor = BadmiDangerText,
                                    cornerRadius = 11.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                                )
                                BadmiCompactButton(
                                    text = "Check-in",
                                    onClick = {
                                        BadmiData.completeBooking(bk.id)
                                        Toast.makeText(context, "Đã check-in ${bk.bookingCode}", Toast.LENGTH_SHORT).show()
                                    },
                                    cornerRadius = 11.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    cancelConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelConfirmTarget = null },
            title = { Text("Xác nhận hủy vé ${target.bookingCode}", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Thao tác này sẽ hủy lịch sân ${target.courtName} (${target.courtNumber} • ${target.timeSlot}), nhả khung giờ trống và ghi nhận hoàn tiền 100% cho khách ${target.customerName}.",
                    fontSize = 13.sp,
                    color = BadmiTextSecondary
                )
            },
            confirmButton = {
                BadmiCompactButton(
                    text = "Xác nhận hủy & hoàn tiền",
                    onClick = {
                        BadmiData.cancelBooking(target.id, "Chủ sân hủy & hoàn tiền theo yêu cầu khách", byManager = true)
                        Toast.makeText(context, "Đã hủy & nhả sân vé ${target.bookingCode}", Toast.LENGTH_SHORT).show()
                        cancelConfirmTarget = null
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { cancelConfirmTarget = null }) {
                    Text("Giữ lại")
                }
            }
        )
    }
}

@Composable
private fun ManagerPartnerCourtsConfigTab(
    courts: List<Court>,
    isSuperAdmin: Boolean
) {
    val context = LocalContext.current
    if (courts.isEmpty()) return

    var selectedCourtId by remember(courts.first().id) { mutableStateOf(courts.first().id) }
    val selectedCourt = courts.find { it.id == selectedCourtId } ?: courts.first()

    var editingCourt by remember { mutableStateOf<Court?>(null) }
    var showCreateCourtDialog by remember { mutableStateOf(false) }

    var editingService by remember { mutableStateOf<CourtServiceItem?>(null) }
    var showAddServiceDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isSuperAdmin) "Chọn sân đối tác cần cấu hình" else "Cấu hình cụm sân của bạn",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = BadmiTextPrimary
            )
            if (isSuperAdmin) {
                BadmiCompactOutlinedButton(
                    text = "Thêm sân mới",
                    leadingIcon = Icons.Default.Add,
                    onClick = { showCreateCourtDialog = true },
                    borderColor = BadmiPrimary.copy(alpha = 0.4f),
                    contentColor = BadmiPrimaryText,
                    cornerRadius = 11.dp
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            courts.forEach { c ->
                BadmiChip(
                    text = c.name,
                    isSelected = c.id == selectedCourt.id,
                    onClick = { selectedCourtId = c.id }
                )
            }
        }

        // Thẻ thông tin sân chi tiết của Chủ sân
        BadmiCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedCourt.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BadmiTextPrimary)
                    Text("${selectedCourt.district} • ${selectedCourt.address}", fontSize = 12.sp, color = BadmiTextSecondary)
                }
                BadmiCompactOutlinedButton(
                    text = "Sửa thông tin sân",
                    onClick = { editingCourt = selectedCourt },
                    borderColor = BadmiPrimary.copy(alpha = 0.4f),
                    contentColor = BadmiPrimaryText,
                    cornerRadius = 11.dp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = BadmiBorderLight)
            Spacer(modifier = Modifier.height(8.dp))
            InfoRow(label = "Số lượng & Mặt sân", value = "${selectedCourt.totalCourts} sân • ${selectedCourt.surfaceType}")
            InfoRow(label = "Giờ mở cửa", value = selectedCourt.openingHours)
            InfoRow(label = "Giá thường / Giờ vàng", value = "${formatCurrency(selectedCourt.pricePerHour)} / ${formatCurrency(selectedCourt.peakPricePerHour)}")
            InfoRow(label = "Phụ thu cuối tuần", value = "+${formatCurrency(selectedCourt.weekendExtra)}/h")
            InfoRow(label = "Tài khoản VietQR", value = "${selectedCourt.bankName} • ${selectedCourt.bankAccount} (${selectedCourt.bankOwner})")
            InfoRow(label = "Hotline lễ tân", value = selectedCourt.phoneNumber)
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BadmiBorderLight)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Flash Sale giờ trưa (11:00 – 16:00)",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = BadmiTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Tắt (0%)", 15 to "Giảm 15%", 25 to "Giảm 25%").forEach { (pct, label) ->
                    BadmiChip(
                        text = label,
                        isSelected = selectedCourt.offPeakDiscountPercent == pct,
                        onClick = {
                            BadmiData.setCourtOffPeakDiscount(selectedCourt.id, pct)
                            Toast.makeText(
                                context,
                                if (pct > 0) "Đã bật Flash Sale -$pct% giờ trưa cho ${selectedCourt.name}"
                                else "Đã tắt Flash Sale giờ trưa",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }
        }

        // Quản lý Dụng cụ bán kèm & Cho thuê tại sân (riêng từng sân!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dụng cụ cho thuê & bán tại sân (${selectedCourt.services.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BadmiTextPrimary
                )
                Text(
                    text = "Mỗi sân tự niêm yết giá thuê vợt, quần áo, giày, cầu lông riêng",
                    fontSize = 11.sp,
                    color = BadmiTextSecondary
                )
            }
            BadmiCompactButton(
                text = "Thêm món",
                leadingIcon = Icons.Default.Add,
                onClick = { showAddServiceDialog = true },
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        selectedCourt.services.forEach { srv ->
            BadmiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadmiResImage(
                        resName = srv.imageRes,
                        contentDescription = srv.name,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BadmiBadge(text = srv.category)
                            if (!srv.isAvailable) {
                                BadmiBadge(text = "Tạm hết", containerColor = BadmiDangerLight, contentColor = BadmiDanger)
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(srv.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
                        Text("${formatCurrency(srv.price)} / ${srv.unit}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BadmiPrimary)
                    }
                    Switch(
                        checked = srv.isAvailable,
                        onCheckedChange = {
                            BadmiData.toggleCourtServiceAvailability(selectedCourt.id, srv.id)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = BadmiPrimary)
                    )
                    BadmiTactileIconButton(
                        icon = Icons.Default.Edit,
                        contentDescription = "Sửa",
                        onClick = { editingService = srv },
                        size = 34.dp,
                        iconSize = 17.dp,
                        containerColor = BadmiPrimaryLight,
                        contentColor = BadmiPrimary
                    )
                    BadmiTactileIconButton(
                        icon = Icons.Outlined.Delete,
                        contentDescription = "Xóa",
                        onClick = {
                            BadmiData.removeCourtServiceItem(selectedCourt.id, srv.id)
                            Toast.makeText(context, "Đã xóa ${srv.name}", Toast.LENGTH_SHORT).show()
                        },
                        size = 34.dp,
                        iconSize = 17.dp,
                        containerColor = BadmiDangerLight,
                        contentColor = BadmiDanger
                    )
                }
            }
        }
    }

    // Dialog thêm/sửa thông tin cụm sân chi tiết
    if (showCreateCourtDialog || editingCourt != null) {
        val target = editingCourt
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var address by remember(target) { mutableStateOf(target?.address ?: "") }
        var district by remember(target) { mutableStateOf(target?.district ?: "Bình Thạnh") }
        var surface by remember(target) { mutableStateOf(target?.surfaceType ?: "Thảm tiêu chuẩn BWF") }
        var openingHours by remember(target) { mutableStateOf(target?.openingHours ?: "06:00 - 23:00") }
        var priceText by remember(target) { mutableStateOf((target?.pricePerHour ?: 100000).toString()) }
        var peakPriceText by remember(target) { mutableStateOf((target?.peakPricePerHour ?: 125000).toString()) }
        var weekendExtraText by remember(target) { mutableStateOf((target?.weekendExtra ?: 15000).toString()) }
        var totalCourtsText by remember(target) { mutableStateOf((target?.totalCourts ?: 6).toString()) }
        var phone by remember(target) { mutableStateOf(target?.phoneNumber ?: "028 3899 1228") }
        var description by remember(target) { mutableStateOf(target?.description ?: "") }
        var bankName by remember(target) { mutableStateOf(target?.bankName ?: "MBBank") }
        var bankAccount by remember(target) { mutableStateOf(target?.bankAccount ?: "1908190228") }
        var bankOwner by remember(target) { mutableStateOf(target?.bankOwner ?: "CHU SAN BADMISPOT") }
        var hasCoach by remember(target) { mutableStateOf(target?.hasCoach ?: false) }

        AlertDialog(
            onDismissRequest = {
                showCreateCourtDialog = false
                editingCourt = null
            },
            title = {
                Text(
                    if (target == null) "Đăng ký Cụm Sân Đối tác mới" else "Cập nhật ${target.name}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên cụm sân") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Địa chỉ") }, singleLine = true)
                    OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("Quận / Khu vực") }, singleLine = true)
                    Text("Mặt sân:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BadmiTextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Thảm tiêu chuẩn BWF", "Sàn gỗ tiêu chuẩn", "Thảm cao su PVC").forEach { sf ->
                            BadmiChip(text = sf, isSelected = surface == sf, onClick = { surface = sf })
                        }
                    }
                    OutlinedTextField(value = openingHours, onValueChange = { openingHours = it }, label = { Text("Giờ mở cửa (VD: 06:00 - 23:00)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Giá thường/h") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = peakPriceText,
                            onValueChange = { peakPriceText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Giờ vàng/h") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weekendExtraText,
                            onValueChange = { weekendExtraText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Phụ thu T7/CN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = totalCourtsText,
                            onValueChange = { totalCourtsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Tổng số sân") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("SĐT Hotline lễ tân") }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Mô tả chi tiết sân") }, minLines = 2)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hasCoach, onCheckedChange = { hasCoach = it })
                        Text("Có HLV hướng dẫn tại sân", fontSize = 12.sp)
                    }
                    HorizontalDivider(color = BadmiBorderLight)
                    Text("Tài khoản nhận VietQR của chủ sân", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Tên ngân hàng (MBBank, VCB...)") }, singleLine = true)
                    OutlinedTextField(value = bankAccount, onValueChange = { bankAccount = it }, label = { Text("Số tài khoản") }, singleLine = true)
                    OutlinedTextField(value = bankOwner, onValueChange = { bankOwner = it }, label = { Text("Tên chủ tài khoản") }, singleLine = true)
                }
            },
            confirmButton = {
                val parsedPrice = priceText.toIntOrNull()
                val parsedCount = totalCourtsText.toIntOrNull()
                val isValidCourt = name.isNotBlank() && address.isNotBlank() &&
                    parsedPrice != null && parsedPrice > 0 &&
                    parsedCount != null && parsedCount in 1..30
                BadmiCompactButton(
                    text = "Lưu cấu hình",
                    enabled = isValidCourt,
                    onClick = {
                        val price = parsedPrice ?: return@BadmiCompactButton
                        val peak = (peakPriceText.toIntOrNull() ?: (price + 20000)).coerceAtLeast(price)
                        val wkExtra = weekendExtraText.toIntOrNull() ?: 15000
                        val count = parsedCount ?: return@BadmiCompactButton
                        val saved = BadmiData.addOrUpdateCourt(
                            courtId = target?.id,
                            name = name,
                            address = address,
                            district = district.ifBlank { "TP.HCM" },
                            pricePerHour = price,
                            peakPricePerHour = peak,
                            weekendExtra = wkExtra,
                            totalCourts = count,
                            surfaceType = surface,
                            openingHours = openingHours,
                            phoneNumber = phone,
                            hasCoach = hasCoach,
                            description = description,
                            bankName = bankName,
                            bankAccount = bankAccount,
                            bankOwner = bankOwner,
                            latitude = target?.latitude ?: BadmiData.userLocation.latitude,
                            longitude = target?.longitude ?: BadmiData.userLocation.longitude,
                        )
                        selectedCourtId = saved.id
                        Toast.makeText(context, "Đã lưu cấu hình sân lên hệ thống!", Toast.LENGTH_SHORT).show()
                        showCreateCourtDialog = false
                        editingCourt = null
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateCourtDialog = false
                    editingCourt = null
                }) {
                    Text("Hủy")
                }
            }
        )
    }

    // Dialog thêm/sửa dụng cụ cho thuê hoặc bán tại quầy của sân
    if (showAddServiceDialog || editingService != null) {
        val srv = editingService
        var srvName by remember(srv) { mutableStateOf(srv?.name ?: "") }
        var srvCat by remember(srv) { mutableStateOf(srv?.category ?: "Cho thuê") }
        var srvPriceText by remember(srv) { mutableStateOf((srv?.price ?: 35000).toString()) }
        var srvUnit by remember(srv) { mutableStateOf(srv?.unit ?: "cây/buổi") }
        var srvSub by remember(srv) { mutableStateOf(srv?.subtitle ?: "") }

        AlertDialog(
            onDismissRequest = {
                showAddServiceDialog = false
                editingService = null
            },
            title = {
                Text(
                    if (srv == null) "Thêm dụng cụ / dịch vụ tại sân" else "Sửa ${srv.name}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Cho thuê", "Bán tại sân", "Dịch vụ").forEach { cat ->
                            BadmiChip(text = cat, isSelected = srvCat == cat, onClick = { srvCat = cat })
                        }
                    }
                    OutlinedTextField(
                        value = srvName,
                        onValueChange = { srvName = it },
                        label = { Text("Tên món (VD: Thuê vợt, Thuê quần áo, Ống cầu)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = srvPriceText,
                            onValueChange = { srvPriceText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Đơn giá (VNĐ)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = srvUnit,
                            onValueChange = { srvUnit = it },
                            label = { Text("Đơn vị (ống, bộ, lượt)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = srvSub,
                        onValueChange = { srvSub = it },
                        label = { Text("Mô tả ngắn tại quầy") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                val parsedSrvPrice = srvPriceText.toIntOrNull()
                BadmiCompactButton(
                    text = "Lưu món",
                    enabled = srvName.isNotBlank() && parsedSrvPrice != null && parsedSrvPrice > 0,
                    onClick = {
                        val price = parsedSrvPrice ?: return@BadmiCompactButton
                        BadmiData.saveCourtServiceItem(
                            courtId = selectedCourt.id,
                            serviceId = srv?.id,
                            name = srvName,
                            category = srvCat,
                            price = price,
                            unit = srvUnit,
                            subtitle = srvSub,
                            imageRes = srv?.imageRes.orEmpty(),
                            isAvailable = srv?.isAvailable ?: true,
                        )
                        Toast.makeText(context, "Đã cập nhật danh mục tại sân ${selectedCourt.name}!", Toast.LENGTH_SHORT).show()
                        showAddServiceDialog = false
                        editingService = null
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddServiceDialog = false
                    editingService = null
                }) {
                    Text("Hủy")
                }
            }
        )
    }
}
