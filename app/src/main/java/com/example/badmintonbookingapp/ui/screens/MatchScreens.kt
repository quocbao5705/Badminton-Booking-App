package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.R
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.data.BadmiDateUtils
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchListScreen(
    onNavigateToMatchDetail: (String) -> Unit,
    onNavigateToCreateMatch: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("Tất cả") }
    var selectedFormat by remember { mutableStateOf("Tất cả") }
    var searchQuery by remember { mutableStateOf("") }
    var showFormatSheet by remember { mutableStateOf(false) }

    val filters = listOf("Tất cả", "Còn chỗ", "Đã tham gia", "Trình độ phù hợp", "Hôm nay")
    val currentUser = BadmiData.sampleUser
    val userSkill = currentUser.skillLevel

    val displayedMatches = BadmiData.sampleMatches.filter { match ->
        val matchesSearch = searchQuery.isBlank() ||
            match.title.contains(searchQuery, ignoreCase = true) ||
            match.courtName.contains(searchQuery, ignoreCase = true)
        val matchesFormat = selectedFormat == "Tất cả" ||
            match.format.contains(selectedFormat, ignoreCase = true)
        val matchesChip = when (selectedFilter) {
            "Còn chỗ" -> !match.isFull && match.status != "Đã hủy"
            "Đã tham gia" -> match.isJoinedBy(currentUser.id)
            "Trình độ phù hợp" -> match.skillLevel.contains("Trung bình", ignoreCase = true) ||
                userSkill.contains(match.skillLevel.take(4), ignoreCase = true)
            "Hôm nay" -> match.date.contains("Hôm nay", ignoreCase = true)
            else -> true
        }
        matchesSearch && matchesFormat && matchesChip
    }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = stringResource(R.string.match_title),
                subtitle = if (selectedFormat == "Tất cả") "Tìm đồng đội, bắt cặp so tài" else "Thể thức: $selectedFormat",
                showBack = false
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToCreateMatch,
                containerColor = BadmiPrimary,
                contentColor = BadmiTextWhite,
                shape = RoundedCornerShape(25.dp),
                modifier = Modifier.padding(bottom = 72.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.match_create), fontWeight = FontWeight.Bold)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .padding(bottom = 80.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                BadmiSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Tìm kèo theo tên trận, tên sân...",
                    onFilterClick = { showFormatSheet = true }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { filter ->
                    BadmiChip(
                        text = filter,
                        isSelected = selectedFilter == filter,
                        onClick = { selectedFilter = filter }
                    )
                }
            }

            if (displayedMatches.isEmpty()) {
                EmptyStateView(
                    title = "Không tìm thấy kèo phù hợp",
                    subtitle = "Bạn có thể đổi bộ lọc hoặc bấm 'Tạo kèo mới' để rủ bạn cùng chơi!"
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    displayedMatches.forEach { match ->
                        MatchSummaryCard(
                            match = match,
                            onClick = { onNavigateToMatchDetail(match.id) }
                        )
                    }
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }
        }
    }

    if (showFormatSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFormatSheet = false },
            containerColor = BadmiSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Lọc theo thể thức thi đấu", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                listOf("Tất cả", "Đánh đôi", "Đôi nam nữ", "Đơn nam", "Đánh đơn", "Nhóm đông").forEach { fmt ->
                    BadmiCard(onClick = {
                        selectedFormat = fmt
                        showFormatSheet = false
                    }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(fmt, fontWeight = FontWeight.SemiBold, color = BadmiTextPrimary)
                            if (selectedFormat == fmt) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = BadmiPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchDetailScreen(
    matchId: String,
    onBackClick: () -> Unit,
    onJoinClick: () -> Unit,
    onGoToWaitingRoom: () -> Unit,
    onRateMatch: () -> Unit
) {
    val match = BadmiData.sampleMatches.find { it.id == matchId } ?: BadmiData.sampleMatches.firstOrNull()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = BadmiData.sampleUser
    var isJoining by remember { mutableStateOf(false) }

    if (match == null) {
        EmptyStateView("Không tìm thấy trận đấu", "Kèo đấu này không tồn tại.")
        return
    }

    val isJoined = match.isJoinedBy(currentUser.id)
    val canAccessRoom = BadmiData.canAccessMatchRoom(match.id)
    val isHostOrManager = match.isHostedBy(currentUser.id, currentUser.name) || currentUser.isManager
    val alreadyRated = match.hasBeenRatedBy(currentUser.id)

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Chi tiết trận đấu",
                subtitle = "${match.format} • ${match.status}",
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
                            text = "Chi phí mỗi bạn",
                            fontSize = 12.sp,
                            color = BadmiTextSecondary
                        )
                        Text(
                            text = formatCurrency(match.feePerPlayer),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                    }

                    when {
                        canAccessRoom -> {
                            Button(
                                onClick = onGoToWaitingRoom,
                                shape = RoundedCornerShape(25.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BadmiPrimary,
                                    contentColor = BadmiTextWhite
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Vào phòng chờ & Chat →", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                        match.status == "Đã hủy" -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                shape = RoundedCornerShape(25.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Kèo đã hủy", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                        match.isFull -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                shape = RoundedCornerShape(25.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Đã đủ người", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                        else -> {
                            Button(
                                onClick = {
                                    if (isJoining) return@Button
                                    isJoining = true
                                    scope.launch {
                                        BadmiData.joinMatchAtomic(match.id)
                                            .onSuccess {
                                                isJoining = false
                                                Toast.makeText(context, "Đã tham gia kèo thành công!", Toast.LENGTH_SHORT).show()
                                                onJoinClick()
                                            }
                                            .onFailure { err ->
                                                isJoining = false
                                                Toast.makeText(context, err.message ?: "Không thể tham gia kèo.", Toast.LENGTH_LONG).show()
                                            }
                                    }
                                },
                                enabled = !isJoining,
                                shape = RoundedCornerShape(25.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BadmiPrimary,
                                    contentColor = BadmiTextWhite
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(
                                    text = if (isJoining) "Đang tham gia..." else "Tham gia trận này 🏸",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BadmiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadmiBadge(text = match.skillLevel)
                    BadmiBadge(
                        text = if (match.isFull) "Đã đủ người" else "Còn ${match.availableSlots} chỗ",
                        containerColor = if (match.isFull) BadmiOrangeLight else BadmiMintSoft,
                        contentColor = if (match.isFull) BadmiOrange else BadmiTextAccent
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = match.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(label = "Địa điểm", value = match.courtName)
                InfoRow(label = "Địa chỉ", value = match.address)
                InfoRow(label = "Thời gian", value = "${match.date} • ${match.time}")
                InfoRow(label = "Thể thức", value = match.format)
                InfoRow(label = "Trạng thái", value = match.status, valueColor = BadmiPrimary)
            }

            BadmiCard {
                Text(
                    text = "Người tổ chức kèo",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(BadmiPrimaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = match.hostName.firstOrNull()?.uppercaseChar()?.toString() ?: "T",
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextAccent
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = match.hostName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary
                        )
                        Text(
                            text = "Trình độ: ${match.skillLevel} • 98% uy tín đúng giờ",
                            fontSize = 12.sp,
                            color = BadmiTextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "\"${match.description}\"",
                    fontSize = 13.sp,
                    color = BadmiTextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BadmiSurfaceVariant, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                )
            }

            BadmiCard {
                Text(
                    text = "Thành viên tham gia (${match.currentPlayers}/${match.maxPlayers})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                val slotLabels = (0 until match.maxPlayers).map { i ->
                    match.participants.getOrNull(i) ?: "+ Trống"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    slotLabels.forEachIndexed { i, name ->
                        val isSlotFilled = i < match.currentPlayers
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(74.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(
                                        if (isSlotFilled) BadmiPrimaryLight else BadmiSurfaceVariant,
                                        CircleShape
                                    )
                                    .border(
                                        1.dp,
                                        if (isSlotFilled) BadmiPrimary else BadmiBorder,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSlotFilled) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = BadmiPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = BadmiTextMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = name,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                color = if (isSlotFilled) BadmiTextPrimary else BadmiTextMuted,
                                fontWeight = if (isSlotFilled) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            if (canAccessRoom) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onGoToWaitingRoom,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("Phòng chờ & Chat", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onRateMatch,
                        enabled = !alreadyRated,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(if (alreadyRated) "Đã đánh giá ✓" else "Đánh giá trận", fontSize = 12.sp)
                    }
                }

                if (isHostOrManager && match.status == "Đang tìm người") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BadmiOutlinedButton(
                            text = "Chốt sổ kèo",
                            onClick = {
                                BadmiData.closeMatchRecruitment(match.id)
                                Toast.makeText(context, "Đã chốt danh sách kèo đấu!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        BadmiOutlinedButton(
                            text = "Hủy kèo",
                            borderColor = BadmiDanger,
                            contentColor = BadmiDanger,
                            onClick = {
                                BadmiData.cancelMatch(match.id)
                                Toast.makeText(context, "Đã hủy kèo đấu.", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (isJoined && match.currentPlayers > 1 && !match.isHostedBy(currentUser.id, currentUser.name)) {
                    TextButton(
                        onClick = {
                            if (BadmiData.leaveMatch(match.id)) {
                                Toast.makeText(context, "Bạn đã rời khỏi kèo đấu", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Rời khỏi trận đấu này", color = BadmiDanger, fontSize = 12.sp)
                    }
                }
            } else {
                Surface(
                    color = BadmiSurfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔒 Bạn cần tham gia trận đấu để vào Phòng chờ trò chuyện và gửi đánh giá sau trận.",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMatchScreen(
    onBackClick: () -> Unit,
    onSubmit: () -> Unit
) {
    val courts = BadmiData.sampleCourts
    val upcomingDays = remember { BadmiDateUtils.getUpcomingDays(7) }
    var selectedCourt by remember { mutableStateOf(courts.first()) }
    var showCourtPicker by remember { mutableStateOf(false) }

    var matchTitle by remember { mutableStateOf("Đánh đôi giao lưu sau giờ làm") }
    var selectedDate by remember { mutableStateOf(upcomingDays.first().fullLabel) }
    var selectedTime by remember { mutableStateOf("18:00 - 20:00") }
    var selectedFormat by remember { mutableStateOf("Đánh đôi") }
    var selectedLevel by remember { mutableStateOf("Trung bình") }
    var maxPlayers by remember { mutableIntStateOf(4) }
    var feePerPlayer by remember { mutableStateOf("45000") }
    var note by remember { mutableStateOf("Tìm bạn đánh đều tay, rèn thể lực vui vẻ.") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Tạo trận đấu mới",
                subtitle = "Rủ bạn ra sân giao lưu",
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
                        text = "Đăng tạo trận ngay 🏸",
                        onClick = {
                            val fee = feePerPlayer.toIntOrNull()
                            if (matchTitle.isBlank()) {
                                errorMsg = "Vui lòng nhập tên trận đấu"
                                return@BadmiButton
                            }
                            if (fee == null || fee < 0) {
                                errorMsg = "Chi phí chia sẻ không hợp lệ"
                                return@BadmiButton
                            }
                            BadmiData.createMatch(
                                title = matchTitle.trim(),
                                courtName = selectedCourt.name,
                                address = selectedCourt.address,
                                date = selectedDate,
                                time = selectedTime,
                                format = selectedFormat,
                                skillLevel = selectedLevel,
                                maxPlayers = maxPlayers,
                                feePerPlayer = fee,
                                description = note.trim()
                            )
                            onSubmit()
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
            Text("Tên trận đấu", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            OutlinedTextField(
                value = matchTitle,
                onValueChange = {
                    matchTitle = it
                    errorMsg = null
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Text("Chọn sân tổ chức", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            BadmiCard(onClick = { showCourtPicker = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedCourt.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                        Text(selectedCourt.address, fontSize = 12.sp, color = BadmiTextSecondary)
                    }
                    Text("Đổi sân", color = BadmiPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Text("Ngày & Khung giờ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                upcomingDays.forEach { d ->
                    BadmiChip(text = d.fullLabel, isSelected = selectedDate == d.fullLabel, onClick = { selectedDate = d.fullLabel })
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("07:00 - 09:00", "17:00 - 19:00", "18:00 - 20:00", "19:30 - 21:30").forEach { t ->
                    BadmiChip(text = t, isSelected = selectedTime == t, onClick = { selectedTime = t })
                }
            }

            Text("Trình độ yêu cầu", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Mới chơi", "Trung bình", "Khá (B)", "Bán chuyên").forEach { lvl ->
                    BadmiChip(
                        text = lvl,
                        isSelected = selectedLevel == lvl,
                        onClick = { selectedLevel = lvl }
                    )
                }
            }

            Text("Thể thức & Số người", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Đánh đơn (2)", "Đánh đơn", 2),
                    Triple("Đánh đôi (4)", "Đánh đôi", 4),
                    Triple("Nhóm đông (6)", "Nhóm đông", 6)
                ).forEach { (label, fmt, count) ->
                    BadmiChip(
                        text = label,
                        isSelected = maxPlayers == count,
                        onClick = {
                            maxPlayers = count
                            selectedFormat = fmt
                        }
                    )
                }
            }

            Text("Chi phí chia sẻ (đ/người)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            OutlinedTextField(
                value = feePerPlayer,
                onValueChange = {
                    feePerPlayer = it.filter { ch -> ch.isDigit() }
                    errorMsg = null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Text("Lời nhắn cho đồng đội", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(12.dp)
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = BadmiDanger, fontSize = 12.sp)
            }
        }
    }

    if (showCourtPicker) {
        ModalBottomSheet(
            onDismissRequest = { showCourtPicker = false },
            containerColor = BadmiSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Chọn sân tổ chức kèo", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                courts.forEach { c ->
                    BadmiCard(onClick = {
                        selectedCourt = c
                        showCourtPicker = false
                    }) {
                        Text(c.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                        Text(c.address, fontSize = 12.sp, color = BadmiTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun MatchWaitingRoomScreen(
    matchId: String,
    onBackClick: () -> Unit
) {
    val match = BadmiData.sampleMatches.find { it.id == matchId } ?: BadmiData.sampleMatches.firstOrNull()
    val messages = BadmiData.getMessagesForMatch(match?.id ?: matchId)
    val currentUserId = BadmiData.sampleUser.id
    var chatInput by remember { mutableStateOf("") }
    var countdownSeconds by remember(match?.id) {
        mutableIntStateOf(if (match != null) BadmiData.getRemainingSecondsForMatch(match) else 3600)
    }

    LaunchedEffect(Unit) {
        while (countdownSeconds > 0) {
            delay(1000L)
            countdownSeconds--
        }
    }

    val hh = countdownSeconds / 3600
    val mm = (countdownSeconds % 3600) / 60
    val ss = countdownSeconds % 60
    val countdownText = String.format("%02d:%02d:%02d", hh, mm, ss)

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Phòng chờ trận đấu",
                subtitle = match?.title ?: "Sẵn sàng ra sân",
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
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text("Nhắn cho đồng đội...", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (chatInput.isNotBlank()) {
                                BadmiData.sendMatchMessage(match?.id ?: matchId, chatInput)
                                chatInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .background(BadmiPrimary, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Gửi",
                            tint = Color.White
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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = BadmiPrimaryDark
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TRẬN ĐẤU BẮT ĐẦU SAU",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiMint
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = countdownText,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${match?.courtName ?: "BadmiSpot Club"} • ${match?.date ?: "Hôm nay"} ${match?.time ?: ""}",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val maxP = match?.maxPlayers ?: 4
            val curP = match?.currentPlayers ?: 3
            val participants = match?.participants ?: emptyList()

            BadmiCard {
                Text(
                    text = "Danh sách người chơi ($curP/$maxP)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                (0 until maxP).forEach { i ->
                    val name = participants.getOrNull(i) ?: "Vị trí số ${i + 1}"
                    val filled = i < curP
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        if (filled) BadmiPrimaryLight else BadmiSurfaceVariant,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (filled) name.first().toString() else "?",
                                    fontWeight = FontWeight.Bold,
                                    color = if (filled) BadmiTextAccent else BadmiTextMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BadmiTextPrimary
                            )
                        }
                        BadmiBadge(
                            text = if (filled) "Đã sẵn sàng" else "Đang đợi...",
                            containerColor = if (filled) BadmiMintSoft else BadmiSurfaceVariant,
                            contentColor = if (filled) BadmiTextAccent else BadmiTextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            BadmiCard {
                Text(
                    text = "Trò chuyện phòng chờ (${messages.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (messages.isEmpty()) {
                    Text(
                        text = "Chưa có tin nhắn nào. Hãy nhắn để hẹn giờ khởi động cùng mọi người!",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        messages.forEach { msg ->
                            val isMine = msg.isSentBy(currentUserId)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                            ) {
                                Text(
                                    text = "${msg.senderName} • ${msg.timeText}",
                                    fontSize = 10.sp,
                                    color = BadmiTextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Surface(
                                    color = if (isMine) BadmiPrimary else BadmiSurfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = msg.message,
                                        fontSize = 13.sp,
                                        color = if (isMine) Color.White else BadmiTextPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchRatingScreen(
    matchId: String,
    onBackClick: () -> Unit,
    onSubmitRating: () -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("Trận đấu rất vui vẻ, đối thủ và đồng đội đánh đều tay, tính tình thân thiện!") }
    val tags = listOf("Đúng giờ", "Chơi hay", "Thân thiện", "Sân đẹp", "Thể lực tốt")
    var selectedTags by remember { mutableStateOf(setOf("Đúng giờ", "Thân thiện")) }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Đánh giá trận đấu",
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
                        text = "Gửi đánh giá",
                        onClick = {
                            BadmiData.rateMatch(matchId, rating.toDouble(), reviewText, selectedTags.toList())
                            onSubmitRating()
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Trận đấu thế nào?",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Hãy chia sẻ cảm nhận về trận đấu và bạn chơi cùng nhé",
                fontSize = 12.sp,
                color = BadmiTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { starIndex ->
                    IconButton(onClick = { rating = starIndex }) {
                        Icon(
                            imageVector = if (starIndex <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = null,
                            tint = if (starIndex <= rating) BadmiStar else BadmiTextMuted,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Điểm nổi bật",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.take(3).forEach { tag ->
                    val isSelected = selectedTags.contains(tag)
                    BadmiChip(
                        text = tag,
                        isSelected = isSelected,
                        onClick = {
                            selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.drop(3).forEach { tag ->
                    val isSelected = selectedTags.contains(tag)
                    BadmiChip(
                        text = tag,
                        isSelected = isSelected,
                        onClick = {
                            selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Nhận xét chi tiết",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = reviewText,
                onValueChange = { reviewText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                shape = RoundedCornerShape(14.dp)
            )
        }
    }
}
