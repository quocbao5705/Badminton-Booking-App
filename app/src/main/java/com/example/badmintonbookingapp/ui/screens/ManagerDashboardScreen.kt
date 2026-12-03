package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.model.BookingItem
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiLocationHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerDashboardScreen(
    onBackClick: () -> Unit,
    onViewBookingDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val tabs = listOf("Check-in QR", "Đặt sân & CK", "Đơn hàng", "Quản lý Sân")
    var selectedTab by remember { mutableIntStateOf(0) }
    val summary = BadmiData.getManagerDashboardSummary()

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Quản lý Cụm Sân & Lễ tân",
                subtitle = if (BadmiData.isFirebaseConnected) "Đồng bộ Cloud Firestore thời gian thực" else "Soát vé QR, duyệt chuyển khoản & sân bãi",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadmiCard(modifier = Modifier.weight(1f)) {
                    Text("Tổng doanh thu", fontSize = 11.sp, color = BadmiTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrency(summary.totalRevenue),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )
                    Text(
                        text = "Sân: ${formatCurrency(summary.bookingRevenue)}",
                        fontSize = 10.sp,
                        color = BadmiTextMuted
                    )
                }
                BadmiCard(modifier = Modifier.weight(1f)) {
                    Text("Vận hành hệ thống", fontSize = 11.sp, color = BadmiTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${summary.upcomingBookingsCount} vé chờ • ${summary.pendingPaymentConfirmCount} chờ duyệt CK",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    Text(
                        text = "${summary.pendingOrdersCount} đơn chờ giao • ${summary.totalUsersCount} thành viên",
                        fontSize = 10.sp,
                        color = BadmiOrange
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
                0 -> ManagerCheckInTab(
                    onCheckInSuccess = { bk ->
                        Toast.makeText(context, "Đã check-in vé ${bk.bookingCode}!", Toast.LENGTH_SHORT).show()
                    },
                    onViewDetail = onViewBookingDetail
                )
                1 -> ManagerBookingsListTab(onViewDetail = onViewBookingDetail)
                2 -> ManagerOrdersListTab()
                3 -> ManagerCourtsTab()
            }
        }
    }
}

@Composable
private fun ManagerCheckInTab(
    onCheckInSuccess: (BookingItem) -> Unit,
    onViewDetail: (String) -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var lastCheckedBooking by remember { mutableStateOf<BookingItem?>(null) }

    val upcoming = BadmiData.getFilteredBookings(status = "Sắp tới", includeAllUsers = true)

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
                    Text("Soát vé Check-in tại quầy", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BadmiTextPrimary)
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
                Text("Vé sắp tới trong hệ thống (${upcoming.size}):", fontSize = 11.sp, color = BadmiTextMuted)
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
            BadmiButton(
                text = "Xác nhận Check-in & Giao sân",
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
                }
            )
        }

        if (lastCheckedBooking != null) {
            val bk = lastCheckedBooking!!
            BadmiCard(onClick = { onViewDetail(bk.id) }) {
                BadmiBadge(text = "VỪA CHECK-IN LÚC ${bk.checkedInAt}")
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(label = "Khách hàng", value = "${bk.customerName} (${bk.customerPhone})")
                InfoRow(label = "Sân & Giờ", value = "${bk.courtNumber} • ${bk.timeSlot}")
                InfoRow(label = "Trạng thái thu phí", value = bk.paymentStatus, isBold = true, valueColor = BadmiPrimary)
            }
        }
    }
}

@Composable
private fun ManagerBookingsListTab(
    onViewDetail: (String) -> Unit
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf("Tất cả") }
    val bookings = BadmiData.getFilteredBookings(status = statusFilter, includeAllUsers = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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

        bookings.forEach { bk ->
            BadmiCard(onClick = { onViewDetail(bk.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(bk.bookingCode, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                    BadmiBadge(
                        text = "${bk.status} • ${bk.paymentStatus}",
                        containerColor = when {
                            bk.status == "Đã hủy" -> BadmiDangerLight
                            bk.paymentStatus == "Chờ xác nhận CK" -> BadmiOrangeLight
                            else -> BadmiPrimaryLight
                        },
                        contentColor = when {
                            bk.status == "Đã hủy" -> BadmiDanger
                            bk.paymentStatus == "Chờ xác nhận CK" -> BadmiOrange
                            else -> BadmiPrimary
                        }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("${bk.courtName} (${bk.courtNumber})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = BadmiTextPrimary)
                Text("Khách: ${bk.customerName} (${bk.customerPhone}) • ${bk.date} ${bk.timeSlot}", fontSize = 12.sp, color = BadmiTextSecondary)
                if (bk.extrasSummary.isNotBlank()) {
                    Text("Dịch vụ thêm: ${bk.extrasSummary}", fontSize = 11.sp, color = BadmiPrimary)
                }
                if (bk.playerNote.isNotBlank()) {
                    Text("Ghi chú: \"${bk.playerNote}\"", fontSize = 11.sp, color = BadmiOrange)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(formatCurrency(bk.totalPrice), fontWeight = FontWeight.Bold, color = BadmiPrimary)
                    if (bk.status == "Sắp tới") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (bk.paymentStatus == "Chờ xác nhận CK") {
                                OutlinedButton(
                                    onClick = {
                                        BadmiData.confirmBookingPayment(bk.id)
                                        Toast.makeText(context, "Đã xác nhận nhận CK cho ${bk.bookingCode}", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Duyệt CK", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            TextButton(
                                onClick = {
                                    BadmiData.cancelBooking(bk.id, "Quản lý hủy theo yêu cầu khách", byManager = true)
                                    Toast.makeText(context, "Đã hủy lịch ${bk.bookingCode}", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Hủy", color = BadmiDanger, fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    BadmiData.completeBooking(bk.id)
                                    Toast.makeText(context, "Đã check-in ${bk.bookingCode}", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Check-in", fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManagerOrdersListTab() {
    val context = LocalContext.current
    val orders = BadmiData.sampleOrders

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        orders.forEach { ord ->
            BadmiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(ord.orderCode, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                    BadmiBadge(
                        text = ord.status,
                        containerColor = if (ord.status == "Đã hủy") BadmiDangerLight else BadmiMintSoft,
                        contentColor = if (ord.status == "Đã hủy") BadmiDanger else BadmiTextAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(ord.itemsSummary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = BadmiTextPrimary)
                Text("Người nhận: ${ord.receiverName} (${ord.receiverPhone})", fontSize = 12.sp, color = BadmiTextSecondary)
                Text("Giao tới: ${ord.shippingAddress}", fontSize = 12.sp, color = BadmiTextSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(formatCurrency(ord.totalPrice), fontWeight = FontWeight.Bold, color = BadmiPrimary)
                    if (ord.status == "Đang chuẩn bị hàng" || ord.status == "Đang giao hàng") {
                        Button(
                            onClick = {
                                BadmiData.advanceOrderStatus(ord.id)
                                Toast.makeText(context, "Đã cập nhật trạng thái đơn ${ord.orderCode}", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (ord.status == "Đang chuẩn bị hàng") "Xuất kho giao hàng →" else "Xác nhận đã giao ✓",
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManagerCourtsTab() {
    val context = LocalContext.current
    val courts = BadmiData.sampleCourts
    var editingCourt by remember { mutableStateOf<Court?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BadmiButton(
            text = "+ Thêm cụm sân mới lên hệ thống",
            leadingIcon = Icons.Default.AddBusiness,
            onClick = { showCreateDialog = true }
        )

        courts.forEach { court ->
            BadmiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(court.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                        Text("${court.district} • ${court.totalCourts} sân • ${BadmiLocationHelper.formatDistanceKm(court.distanceKm)}", fontSize = 12.sp, color = BadmiTextSecondary)
                        Text("${formatCurrency(court.pricePerHour)}/giờ • ${court.phoneNumber}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BadmiPrimary)
                    }
                    OutlinedButton(
                        onClick = { editingCourt = court },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Sửa giá", fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingCourt != null) {
        val target = editingCourt
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var address by remember(target) { mutableStateOf(target?.address ?: "") }
        var district by remember(target) { mutableStateOf(target?.district ?: "Quận 1") }
        var priceText by remember(target) { mutableStateOf((target?.pricePerHour ?: 120000).toString()) }
        var totalCourtsText by remember(target) { mutableStateOf((target?.totalCourts ?: 6).toString()) }
        var phone by remember(target) { mutableStateOf(target?.phoneNumber ?: "028 3899 1228") }

        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                editingCourt = null
            },
            title = { Text(if (target == null) "Thêm sân cầu lông mới" else "Cập nhật thông tin sân", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên cụm sân") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Địa chỉ") }, singleLine = true)
                    OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("Quận / Huyện") }, singleLine = true)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Giá thuê / giờ (VNĐ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = totalCourtsText,
                        onValueChange = { totalCourtsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Tổng số sân") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Hotline sân") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = priceText.toIntOrNull() ?: 120000
                        val count = totalCourtsText.toIntOrNull() ?: 6
                        if (name.isNotBlank() && address.isNotBlank()) {
                            BadmiData.addOrUpdateCourt(
                                courtId = target?.id,
                                name = name,
                                address = address,
                                district = district.ifBlank { "TP.HCM" },
                                pricePerHour = price,
                                totalCourts = count,
                                phoneNumber = phone,
                                latitude = target?.latitude ?: BadmiData.userLocation.latitude,
                                longitude = target?.longitude ?: BadmiData.userLocation.longitude,
                            )
                            Toast.makeText(context, "Đã lưu thông tin sân lên hệ thống!", Toast.LENGTH_SHORT).show()
                            showCreateDialog = false
                            editingCourt = null
                        }
                    },
                    enabled = name.isNotBlank() && address.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary)
                ) {
                    Text("Lưu sân")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                    editingCourt = null
                }) {
                    Text("Hủy")
                }
            }
        )
    }
}
