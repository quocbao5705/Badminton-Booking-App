package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.data.BadmiDateUtils
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*

@Composable
fun CourtBookingSlotScreen(
    courtId: String,
    onBackClick: () -> Unit,
    onProceedToSummary: () -> Unit
) {
    val court = BadmiData.sampleCourts.find { it.id == courtId } ?: BadmiData.sampleCourts[0]
    val days = remember { BadmiDateUtils.getUpcomingDays(7) }

    val courtCount = court.totalCourts.coerceIn(2, 8)
    val courtNumbers = remember(courtCount) {
        (1..courtCount).map { "Sân %02d".format(it) }
    }
    var selectedCourtNum by remember { mutableStateOf(courtNumbers.getOrElse(1) { "Sân 01" }) }

    val initialDayIdx = remember(court.id) {
        val todaySlots = BadmiData.getTimeSlotsForCourt(court, selectedCourtNum, days[0].dateKey)
        if (todaySlots.any { it.isAvailable }) 0 else 1.coerceAtMost(days.lastIndex)
    }
    var selectedDayIndex by remember { mutableIntStateOf(initialDayIdx) }
    val selectedDay = days[selectedDayIndex]

    val allSlots = BadmiData.getTimeSlotsForCourt(court, selectedCourtNum, selectedDay.dateKey)
    var selectedSlots by remember { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(selectedDayIndex, selectedCourtNum) {
        selectedSlots = selectedSlots.filter { time ->
            allSlots.any { it.time == time && it.isAvailable }
        }.toSet()
    }

    val totalAmount = allSlots.filter { selectedSlots.contains(it.time) }.sumOf { it.price }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Chọn giờ đặt sân",
                subtitle = court.name,
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${selectedSlots.size} giờ đã chọn • $selectedCourtNum",
                            fontSize = 12.sp,
                            color = BadmiTextSecondary
                        )
                        Text(
                            text = formatCurrency(totalAmount),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                    }

                    Button(
                        onClick = {
                            if (selectedSlots.isNotEmpty()) {
                                BadmiData.prepareBookingDraft(
                                    court = court,
                                    courtNumber = selectedCourtNum,
                                    dateLabel = selectedDay.fullLabel,
                                    dateKey = selectedDay.dateKey,
                                    selectedSlots = selectedSlots.toList(),
                                    rawAmount = totalAmount
                                )
                                onProceedToSummary()
                            }
                        },
                        enabled = selectedSlots.isNotEmpty(),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BadmiPrimary,
                            contentColor = BadmiTextWhite
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .padding(start = 16.dp)
                    ) {
                        Text(
                            text = "Tiếp tục đặt sân →",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                .padding(20.dp)
        ) {
            BadmiCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BadmiResImage(
                        resName = court.imageRes,
                        contentDescription = court.name,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = court.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary
                        )
                        Text(
                            text = court.address,
                            fontSize = 12.sp,
                            color = BadmiTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chọn ngày ra sân",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                if (selectedDay.isWeekend) {
                    BadmiBadge(
                        text = "Cuối tuần (+15K/h)",
                        containerColor = BadmiOrangeLight,
                        contentColor = BadmiOrange
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                days.forEachIndexed { index, dayOpt ->
                    val isSelected = selectedDayIndex == index
                    Column(
                        modifier = Modifier
                            .width(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) BadmiPrimary else BadmiSurface)
                            .border(
                                1.dp,
                                if (isSelected) BadmiPrimary else BadmiBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedDayIndex = index }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dayOpt.dayOfWeek,
                            fontSize = 12.sp,
                            color = if (isSelected) BadmiTextWhite.copy(alpha = 0.85f) else if (dayOpt.isWeekend) BadmiOrange else BadmiTextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dayOpt.dayNumber,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) BadmiTextWhite else BadmiTextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Chọn sân thi đấu (${court.totalCourts} sân)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                courtNumbers.forEach { cNum ->
                    BadmiChip(
                        text = cNum,
                        isSelected = selectedCourtNum == cNum,
                        onClick = { selectedCourtNum = cNum }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendItem(color = BadmiSurface, border = BadmiBorder, label = "Trống")
                LegendItem(color = BadmiPrimary, border = null, label = "Đang chọn")
                LegendItem(color = BadmiDangerLight, border = BadmiDanger, label = "Đã kín")
                LegendItem(color = BadmiSurfaceVariant, border = BadmiBorder, label = "Qua giờ")
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Khung giờ ($selectedCourtNum • ${selectedDay.fullLabel})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                allSlots.chunked(2).forEach { rowSlots ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowSlots.forEach { slot ->
                            val isSelected = selectedSlots.contains(slot.time)
                            val isBooked = slot.isBooked
                            val isPast = slot.isPast && !isBooked

                            val bg = when {
                                isBooked -> BadmiDangerLight.copy(alpha = 0.55f)
                                isPast -> BadmiSurfaceVariant
                                isSelected -> BadmiPrimary
                                else -> BadmiSurface
                            }
                            val textColor = when {
                                isBooked -> BadmiDanger
                                isPast -> BadmiTextMuted
                                isSelected -> BadmiTextWhite
                                else -> BadmiTextPrimary
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg)
                                    .border(
                                        1.dp,
                                        when {
                                            isSelected -> BadmiPrimary
                                            isBooked -> BadmiDanger.copy(alpha = 0.4f)
                                            else -> BadmiBorder
                                        },
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable(enabled = slot.isAvailable) {
                                        selectedSlots = if (isSelected) {
                                            selectedSlots - slot.time
                                        } else {
                                            selectedSlots + slot.time
                                        }
                                    }
                                    .padding(vertical = 12.dp, horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = slot.time,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = when {
                                            isBooked -> "Đã đặt kín"
                                            isPast -> "Đã qua giờ"
                                            else -> "${formatCurrency(slot.price)} • ${slot.priceTierLabel}"
                                        },
                                        fontSize = 10.sp,
                                        color = if (isSelected) BadmiTextWhite.copy(alpha = 0.9f) else BadmiTextSecondary
                                    )
                                }
                            }
                        }
                        if (rowSlots.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, border: Color?, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(color, RoundedCornerShape(4.dp))
                .then(
                    if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(4.dp))
                    else Modifier
                )
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = BadmiTextSecondary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingSummaryScreen(
    onBackClick: () -> Unit,
    onProceedToPayment: (Int) -> Unit
) {
    val draft = BadmiData.currentBookingDraft
    val court = BadmiData.sampleCourts.find { it.id == draft.courtId } ?: BadmiData.sampleCourts[0]
    val user = BadmiData.sampleUser
    val addOns = BadmiData.bookingAddOns
    val context = LocalContext.current
    var showVoucherSheet by remember { mutableStateOf(false) }

    val timeLabel = if (draft.selectedSlots.isNotEmpty()) {
        "${draft.selectedSlots.joinToString(", ")} (${draft.selectedSlots.size} tiếng)"
    } else {
        "Chưa chọn giờ"
    }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Xác nhận đặt sân",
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
                            text = "Tổng thanh toán",
                            fontSize = 14.sp,
                            color = BadmiTextSecondary
                        )
                        Text(
                            text = formatCurrency(draft.finalAmount),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    BadmiButton(
                        text = "Chọn phương thức thanh toán →",
                        enabled = draft.selectedSlots.isNotEmpty(),
                        onClick = {
                            val error = BadmiData.validateBookingDraft()
                            if (error != null) {
                                Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                            } else {
                                onProceedToPayment(draft.finalAmount)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BadmiCard {
                Text(
                    text = "Thông tin sân & lịch hẹn",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = BadmiBorderLight)
                Spacer(modifier = Modifier.height(12.dp))

                InfoRow(label = "Địa điểm", value = court.name)
                InfoRow(label = "Địa chỉ", value = court.address)
                InfoRow(label = "Sân đấu", value = "${draft.courtNumber} (${court.surfaceType})")
                InfoRow(label = "Thời gian", value = timeLabel)
                InfoRow(label = "Ngày chơi", value = draft.dateLabel)
            }

            // Real-world Add-ons Card
            BadmiCard {
                Text(
                    text = "Dịch vụ thuê thêm tại sân (Tùy chọn)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                addOns.forEach { item ->
                    val checked = draft.addOnIds.contains(item.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { BadmiData.toggleBookingDraftAddOn(item.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { BadmiData.toggleBookingDraftAddOn(item.id) },
                            colors = CheckboxDefaults.colors(checkedColor = BadmiPrimary)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BadmiTextPrimary)
                            Text(item.subtitle, fontSize = 11.sp, color = BadmiTextSecondary)
                        }
                        Text(
                            text = "+${formatCurrency(item.price)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft.playerNote,
                    onValueChange = { BadmiData.updateBookingDraftNote(it) },
                    label = { Text("Ghi chú cho chủ sân (VD: mượn bảng điểm, giữ xe ô tô...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            BadmiCard {
                Text(
                    text = "Thông tin người đặt",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = BadmiBorderLight)
                Spacer(modifier = Modifier.height(12.dp))

                InfoRow(label = "Họ tên", value = user.name)
                InfoRow(label = "Số điện thoại", value = user.phone)
                InfoRow(label = "Điểm thưởng nhận thêm", value = "+${draft.selectedSlots.size.coerceAtLeast(1) * 10} điểm ⭐", valueColor = BadmiPrimary)
            }

            BadmiCard(onClick = { showVoucherSheet = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ConfirmationNumber,
                            contentDescription = null,
                            tint = BadmiPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (draft.voucherCode != null) "Mã giảm giá ${draft.voucherCode}" else "Chọn / Nhập mã ưu đãi",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadmiTextPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (draft.discountAmount > 0) "-${formatCurrency(draft.discountAmount)}" else "Chọn mã",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = BadmiTextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }

            BadmiCard {
                Text(
                    text = "Chi tiết thanh toán",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = BadmiBorderLight)
                Spacer(modifier = Modifier.height(12.dp))

                InfoRow(label = "Tiền thuê sân (${draft.selectedSlots.size} giờ)", value = formatCurrency(draft.rawAmount))
                if (draft.addOnAmount > 0) {
                    InfoRow(label = "Dịch vụ thuê thêm", value = formatCurrency(draft.addOnAmount))
                }
                InfoRow(label = "Phí giữ chỗ hệ thống", value = "Miễn phí")
                InfoRow(
                    label = "Khuyến mãi voucher",
                    value = if (draft.discountAmount > 0) "-${formatCurrency(draft.discountAmount)}" else "0 đ",
                    valueColor = BadmiPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = BadmiBorderLight)
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(
                    label = "Tổng cộng",
                    value = formatCurrency(draft.finalAmount),
                    isBold = true,
                    valueColor = BadmiPrimary
                )
            }
        }
    }

    if (showVoucherSheet) {
        var promoInput by remember { mutableStateOf("") }
        var promoError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showVoucherSheet = false },
            containerColor = BadmiSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Chọn hoặc nhập mã ưu đãi đặt sân", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = {
                            promoInput = it
                            promoError = null
                        },
                        placeholder = { Text("Nhập mã (VD: TANTHU30K, CLB40K)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            BadmiData.claimPromoCode(promoInput)
                                .onSuccess { claimed ->
                                    if (claimed.isValidFor(draft.grossAmount, "BOOKING")) {
                                        BadmiData.applyVoucherToDraft(claimed)
                                        Toast.makeText(context, "Đã áp mã ${claimed.code}!", Toast.LENGTH_SHORT).show()
                                        showVoucherSheet = false
                                    } else {
                                        promoError = "Đã lưu mã ${claimed.code}, nhưng đơn tối thiểu cần ${formatCurrency(claimed.minSpend)}."
                                    }
                                }
                                .onFailure { promoError = it.message }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary)
                    ) {
                        Text("Áp dụng")
                    }
                }
                if (promoError != null) {
                    Text(promoError!!, color = BadmiDanger, fontSize = 12.sp)
                }

                BadmiData.sampleVouchers.forEach { v ->
                    val eligible = v.isValidFor(draft.grossAmount, "BOOKING")
                    BadmiCard(
                        onClick = if (eligible) {
                            {
                                BadmiData.selectVoucher(v.code)
                                BadmiData.applyVoucherToDraft(v)
                                showVoucherSheet = false
                            }
                        } else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BadmiBadge(text = v.code)
                                    BadmiBadge(
                                        text = "Còn ${v.remainingUses} lượt",
                                        containerColor = BadmiSurfaceVariant,
                                        contentColor = BadmiTextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(v.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
                                Text(
                                    text = when {
                                        v.remainingUses <= 0 -> "Đã hết lượt sử dụng"
                                        v.scope == "SHOP" -> "Chỉ áp dụng cho đơn hàng BadmiStore"
                                        eligible -> "Đủ điều kiện áp dụng ngay"
                                        else -> "Cần đơn tối thiểu ${formatCurrency(v.minSpend)}"
                                    },
                                    fontSize = 11.sp,
                                    color = if (eligible) BadmiPrimary else BadmiDanger
                                )
                            }
                            Text(
                                text = "-${formatCurrency(v.discountAmount)}",
                                fontWeight = FontWeight.Bold,
                                color = if (eligible) BadmiPrimary else BadmiTextMuted
                            )
                        }
                    }
                }
                TextButton(
                    onClick = {
                        BadmiData.applyVoucherToDraft(null)
                        showVoucherSheet = false
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Không dùng mã giảm giá", color = BadmiTextSecondary)
                }
            }
        }
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    valueColor: Color = BadmiTextPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = BadmiTextSecondary
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(0.65f)
        )
    }
}
