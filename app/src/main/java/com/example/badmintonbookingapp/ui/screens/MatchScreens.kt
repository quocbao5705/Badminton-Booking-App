package com.example.badmintonbookingapp.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.R
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.data.BadmiDateUtils
import com.example.badmintonbookingapp.model.MatchMemberInfo
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiLocationHelper
import com.example.badmintonbookingapp.util.BadmiShareAndNotifyHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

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

    val filters = listOf(
        "Tất cả",
        "Tuyển gấp",
        "Còn chỗ",
        "Đã đặt sân",
        "Hợp trình độ",
        "Đã tham gia",
        "Hôm nay"
    )
    val isLoggedIn = BadmiData.isLoggedIn
    val currentUser = BadmiData.sampleUser
    val todayKey = BadmiDateUtils.todayKey()

    val displayedMatches = BadmiData.sampleMatches
        .filter { match ->
            val notEndedToday = !BadmiData.repository.isMatchPast(match) || (isLoggedIn && match.isJoinedBy(currentUser.id))
            val matchesSearch = searchQuery.isBlank() ||
                match.title.contains(searchQuery, ignoreCase = true) ||
                match.courtName.contains(searchQuery, ignoreCase = true) ||
                match.hostName.contains(searchQuery, ignoreCase = true)
            val matchesFormat = selectedFormat == "Tất cả" ||
                match.format.contains(selectedFormat, ignoreCase = true)
            val matchesChip = when (selectedFilter) {
                "Tuyển gấp" -> match.isUrgent && !match.isFull && match.status != "Đã hủy"
                "Còn chỗ" -> !match.isFull && match.status != "Đã hủy"
                "Đã đặt sân" -> match.hasVerifiedCourtBooking && match.status != "Đã hủy"
                "Hợp trình độ" -> !isLoggedIn || BadmiData.isSkillCompatible(currentUser.skillLevel, match.skillLevel)
                "Đã tham gia" -> isLoggedIn && match.isJoinedBy(currentUser.id)
                "Hôm nay" -> match.dateKey == todayKey || match.date.contains("Hôm nay", ignoreCase = true)
                else -> true
            }
            notEndedToday && matchesSearch && matchesFormat && matchesChip
        }
        .sortedWith(compareByDescending<com.example.badmintonbookingapp.model.MatchItem> { it.isUrgent && !it.isFull }.thenBy { it.isFull })

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = stringResource(R.string.match_title),
                subtitle = if (selectedFormat == "Tất cả") {
                    "${displayedMatches.size} phòng giao lưu quanh bạn"
                } else {
                    "Thể thức: $selectedFormat (${displayedMatches.size} kèo)"
                },
                showBack = false
            )
        },
        floatingActionButton = {
            BadmiCompactButton(
                text = stringResource(R.string.match_create),
                leadingIcon = Icons.Default.Add,
                onClick = onNavigateToCreateMatch,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                BadmiSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Tìm kèo theo sân, quận, chủ kèo...",
                    onFilterClick = { showFormatSheet = true }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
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
                    title = "Chưa có kèo nào khớp bộ lọc",
                    subtitle = "Thử đổi bộ lọc hoặc bấm 'Tạo kèo mới' để mời đồng đội quanh khu vực cùng đánh!"
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayedMatches, key = { it.id }) { match ->
                        MatchSummaryCard(
                            match = match,
                            onClick = { onNavigateToMatchDetail(match.id) }
                        )
                    }
                }
            }
        }
    }

    if (showFormatSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFormatSheet = false },
            containerColor = BadmiSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Lọc theo thể thức thi đấu",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                listOf("Tất cả", "Đánh đôi", "Đôi nam nữ", "Đơn nam", "Đánh đơn", "Nhóm đông").forEach { fmt ->
                    BadmiCard(
                        isSelected = selectedFormat == fmt,
                        onClick = {
                            selectedFormat = fmt
                            showFormatSheet = false
                        }
                    ) {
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
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailScreen(
    matchId: String,
    onBackClick: () -> Unit,
    onJoinClick: () -> Unit,
    onGoToWaitingRoom: () -> Unit,
    onRateMatch: () -> Unit,
    onRequireLogin: () -> Unit = {}
) {
    val match = BadmiData.sampleMatches.find { it.id == matchId } ?: BadmiData.sampleMatches.firstOrNull()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = BadmiData.sampleUser
    var isJoining by remember { mutableStateOf(false) }
    var selectedMember by remember { mutableStateOf<MatchMemberInfo?>(null) }
    var showTeamBalancerDialog by remember { mutableStateOf(false) }
    var showScoreboardDialog by remember { mutableStateOf(false) }
    var showSplitBillDialog by remember { mutableStateOf(false) }

    if (match == null) {
        EmptyStateView("Không tìm thấy trận đấu", "Kèo đấu này không tồn tại.")
        return
    }

    val isLoggedIn = BadmiData.isLoggedIn
    val isJoined = isLoggedIn && match.isJoinedBy(currentUser.id)
    val canAccessRoom = isLoggedIn && BadmiData.canAccessMatchRoom(match.id)
    val isHostOrManager = isLoggedIn && (match.isHostedBy(currentUser.id, currentUser.name) || currentUser.isManager)
    val alreadyRated = isLoggedIn && match.hasBeenRatedBy(currentUser.id)
    val members = BadmiData.getMatchMembers(match)
    val skillCompatible = BadmiData.isSkillCompatible(currentUser.skillLevel, match.skillLevel)
    val conflictingMatch = if (!isJoined) BadmiData.findConflictingMatch(match, currentUser.id) else null
    val linkedBooking = if (match.linkedBookingId.isNotBlank()) BadmiData.getBookingById(match.linkedBookingId) else null
    val linkedCourt = BadmiData.sampleCourts.find { it.id == match.courtId || it.name.equals(match.courtName, true) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = "Chi tiết kèo ghép trận",
                subtitle = "${match.format} • ${match.currentPlayers}/${match.maxPlayers} người",
                onBackClick = onBackClick,
                actions = {
                    BadmiTactileIconButton(
                        icon = Icons.Default.Share,
                        contentDescription = "Chia sẻ kèo",
                        onClick = {
                            BadmiShareAndNotifyHelper.shareMatchInvite(
                                context = context,
                                match = match,
                                lat = linkedCourt?.latitude,
                                lng = linkedCourt?.longitude
                            )
                        },
                        size = 38.dp,
                        iconSize = 18.dp,
                        containerColor = BadmiPrimaryLight,
                        contentColor = BadmiPrimary,
                        borderColor = BadmiPrimary.copy(alpha = 0.25f),
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
            )
        },
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = BadmiBorderLight)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Chia phí mỗi bạn", fontSize = 11.sp, color = BadmiTextSecondary)
                            Text(
                                text = formatCurrency(match.feePerPlayer),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = BadmiPrimary
                            )
                        }

                        when {
                            canAccessRoom -> {
                                BadmiCompactButton(
                                    text = "Vào Chat nhóm",
                                    leadingIcon = Icons.Default.Forum,
                                    onClick = onGoToWaitingRoom,
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                            match.status == "Đã hủy" -> {
                                BadmiCompactButton(
                                    text = "Kèo đã hủy",
                                    enabled = false,
                                    onClick = {},
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                            match.isFull || match.status == "Sắp diễn ra" -> {
                                val inWaitlist = isLoggedIn && match.waitlistIds.contains(currentUser.id)
                                BadmiCompactButton(
                                    text = if (inWaitlist) "Đã trong hàng chờ" else "Vào hàng chờ",
                                    enabled = !inWaitlist,
                                    containerColor = BadmiOrange,
                                    onClick = {
                                        if (!isLoggedIn) {
                                            onRequireLogin()
                                        } else if (!inWaitlist) {
                                            val msg = BadmiData.requestJoinOrWaitlistMatch(match.id)
                                                .fold(onSuccess = { it }, onFailure = { it.message ?: "Không thể vào hàng chờ" })
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                            conflictingMatch != null -> {
                                BadmiCompactButton(
                                    text = "Trùng khung giờ",
                                    enabled = false,
                                    onClick = {},
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                            match.requiresApproval -> {
                                val isPending = isLoggedIn && match.pendingRequestIds.contains(currentUser.id)
                                BadmiCompactButton(
                                    text = if (isPending) "Đang chờ duyệt" else "Xin vào phòng",
                                    enabled = !isPending,
                                    onClick = {
                                        if (!isLoggedIn) {
                                            onRequireLogin()
                                        } else if (!isPending) {
                                            val msg = BadmiData.requestJoinOrWaitlistMatch(match.id)
                                                .fold(onSuccess = { it }, onFailure = { it.message ?: "Không thể gửi yêu cầu" })
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                            else -> {
                                BadmiCompactButton(
                                    text = if (isJoining) "Đang vào phòng..." else "Tham gia ghép kèo",
                                    enabled = !isJoining,
                                    onClick = {
                                        if (!isLoggedIn) {
                                            onRequireLogin()
                                            return@BadmiCompactButton
                                        }
                                        if (isJoining) return@BadmiCompactButton
                                        isJoining = true
                                        scope.launch {
                                            BadmiData.joinMatchAtomic(match.id)
                                                .onSuccess {
                                                    isJoining = false
                                                    Toast.makeText(context, "Đã vào phòng kèo! Hãy chào nhóm nhé.", Toast.LENGTH_SHORT).show()
                                                    onJoinClick()
                                                }
                                                .onFailure { err ->
                                                    isJoining = false
                                                    Toast.makeText(context, err.message ?: "Không thể tham gia kèo.", Toast.LENGTH_LONG).show()
                                                }
                                        }
                                    },
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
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
            if (conflictingMatch != null) {
                Surface(
                    color = BadmiDangerLight,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BadmiDanger.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = BadmiDangerText, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Trùng khung giờ với kèo \"${conflictingMatch.title}\" (${conflictingMatch.date} • ${conflictingMatch.time}) bạn đang tham gia.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = BadmiDangerText
                        )
                    }
                }
            }

            // Hero Info Card
            BadmiCard(accentBorderColor = if (match.hasVerifiedCourtBooking) BadmiPrimary else BadmiBlue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BadmiBadge(text = match.skillLevel)
                        if (skillCompatible) {
                            BadmiBadge(text = "Hợp trình độ", containerColor = BadmiBlueLight, contentColor = BadmiBlue)
                        }
                    }
                    BadmiBadge(
                        text = if (match.isFull) "Đã đủ người" else "Còn ${match.availableSlots} chỗ",
                        containerColor = if (match.isFull) BadmiOrangeLight else BadmiMintSoft,
                        contentColor = if (match.isFull) BadmiOrange else BadmiPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(text = match.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)

                if (match.hasVerifiedCourtBooking) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = BadmiMintSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BadmiPrimary.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (linkedBooking != null) {
                                    "Đã đặt sân xác thực (${linkedBooking.courtNumber} • Mã ${linkedBooking.bookingCode})"
                                } else {
                                    "Chủ kèo đã đặt sân xác thực trên BadmiSpot"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BadmiTextAccent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                InfoRow(label = "Thời gian", value = "${match.date} • ${match.time}", isBold = true, valueColor = BadmiPrimary)
                InfoRow(label = "Cụm sân", value = match.courtName)
                InfoRow(label = "Địa chỉ", value = match.address)
                InfoRow(label = "Thể thức", value = match.format)

                if (linkedCourt != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    BadmiOutlinedButton(
                        text = "Mở Google Maps chỉ đường tới sân",
                        leadingIcon = Icons.Default.Directions,
                        onClick = {
                            BadmiLocationHelper.openGoogleMapsDirections(
                                context,
                                linkedCourt.latitude,
                                linkedCourt.longitude,
                                linkedCourt.name
                            )
                        }
                    )
                }

                if (match.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = BadmiSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "\"${match.description}\"",
                            fontSize = 12.sp,
                            color = BadmiTextSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // Athlete Member Cards (Tap any player to view full Badminton Profile!)
            BadmiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đội hình tham gia (${match.currentPlayers}/${match.maxPlayers})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    Text(
                        text = "Bấm xem hồ sơ →",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BadmiPrimary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    (0 until match.maxPlayers).forEach { i ->
                        val member = members.getOrNull(i)
                        if (member != null) {
                            Surface(
                                color = BadmiSurface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (member.isHost) BadmiOrange.copy(alpha = 0.45f) else BadmiBorderLight,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedMember = member }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BadmiUserAvatar(
                                        name = member.name,
                                        avatarUri = member.avatarUri,
                                        size = 46.dp,
                                        isHost = member.isHost
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = member.name,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BadmiTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (member.isHost) {
                                                BadmiBadge(
                                                    text = "Chủ kèo",
                                                    containerColor = BadmiOrangeLight,
                                                    contentColor = BadmiOrange
                                                )
                                            }
                                        }
                                        val subTitle = buildString {
                                            if (member.nickname.isNotBlank()) append("@${member.nickname} • ")
                                            append("${member.heightCm}cm • ${member.playStyle}")
                                        }
                                        Text(
                                            text = subTitle,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = BadmiPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${member.skillLevel} • ${member.handedness} • ${member.punctualityRate}% đúng giờ",
                                            fontSize = 11.sp,
                                            color = BadmiTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (canAccessRoom && member.phone.isNotBlank() && member.userId != currentUser.id) {
                                        BadmiTactileIconButton(
                                            icon = Icons.Default.Phone,
                                            contentDescription = "Gọi đồng đội",
                                            onClick = { BadmiLocationHelper.openPhoneDialer(context, member.phone) },
                                            size = 38.dp,
                                            iconSize = 18.dp,
                                            containerColor = BadmiMintSoft,
                                            contentColor = BadmiPrimary,
                                            borderColor = BadmiPrimary.copy(alpha = 0.25f)
                                        )
                                    } else {
                                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = BadmiTextMuted)
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BadmiBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(BadmiSurfaceVariant, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PersonAddAlt1, contentDescription = null, tint = BadmiTextMuted, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Vị trí số ${i + 1} đang trống — Chờ bạn chơi ghép vào",
                                    fontSize = 12.sp,
                                    color = BadmiTextMuted
                                )
                            }
                        }
                    }
                }
            }

            if (canAccessRoom) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BadmiOutlinedButton(
                        text = "Phòng Chat nhóm",
                        onClick = onGoToWaitingRoom,
                        modifier = Modifier.weight(1f)
                    )
                    BadmiOutlinedButton(
                        text = if (alreadyRated) "Đã đánh giá" else "Đánh giá bạn chơi",
                        enabled = !alreadyRated,
                        onClick = onRateMatch,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isHostOrManager && match.status == "Đang tìm người") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BadmiOutlinedButton(
                            text = if (match.isUrgent) "Tắt Tuyển gấp" else "Bật Tuyển gấp",
                            borderColor = if (match.isUrgent) BadmiOrange else BadmiBorder,
                            contentColor = if (match.isUrgent) BadmiOrange else BadmiTextPrimary,
                            onClick = {
                                BadmiData.toggleMatchUrgent(match.id)
                                Toast.makeText(context, if (match.isUrgent) "Đã tắt chế độ Tuyển gấp" else "Đã bật Tuyển gấp!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        BadmiOutlinedButton(
                            text = "Chia đội cân kèo",
                            onClick = { showTeamBalancerDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

                    if (match.pendingMembers.isNotEmpty()) {
                        BadmiCard(accentBorderColor = BadmiOrange) {
                            Text(
                                text = "Yêu cầu xin vào phòng (${match.pendingMembers.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = BadmiTextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            match.pendingMembers.forEach { reqMember ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(reqMember.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BadmiTextPrimary)
                                        Text("${reqMember.skillLevel} • ${reqMember.playStyle}", fontSize = 11.sp, color = BadmiTextSecondary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BadmiCompactOutlinedButton(
                                            text = "Từ chối",
                                            onClick = { BadmiData.rejectMatchRequest(match.id, reqMember.userId) },
                                            borderColor = BadmiDanger.copy(alpha = 0.4f),
                                            contentColor = BadmiDangerText,
                                            cornerRadius = 10.dp,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                        BadmiCompactButton(
                                            text = "Duyệt",
                                            onClick = { BadmiData.approveMatchRequest(match.id, reqMember.userId) },
                                            cornerRadius = 10.dp,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // BWF 21-pt Live Scoreboard & Split Bill Tools
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BadmiOutlinedButton(
                        text = "Bảng điểm BWF (${match.setScores.size} set)",
                        onClick = { showScoreboardDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    BadmiOutlinedButton(
                        text = "Chia tiền sân & cầu",
                        onClick = { showSplitBillDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (match.setScores.isNotEmpty()) {
                    BadmiCard {
                        Text("Kết quả các set đã ghi", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        match.setScores.forEach { s ->
                            InfoRow(label = "Set ${s.setNumber}", value = "Đội A ${s.teamAScore} – ${s.teamBScore} Đội B", isBold = true)
                        }
                    }
                }

                if (isJoined && match.currentPlayers > 1 && !match.isHostedBy(currentUser.id, currentUser.name)) {
                    BadmiOutlinedButton(
                        text = "Rời khỏi kèo đấu này",
                        borderColor = BadmiDanger,
                        contentColor = BadmiDangerText,
                        onClick = {
                            if (BadmiData.leaveMatch(match.id)) {
                                Toast.makeText(context, "Bạn đã rời khỏi kèo đấu", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            } else {
                Surface(
                    color = BadmiSurfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tham gia phòng kèo để mở khóa Box Chat nhóm và số điện thoại liên hệ trực tiếp với đồng đội.",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }

    selectedMember?.let { member ->
        MemberProfileBottomSheet(
            member = member,
            isCurrentUser = member.userId == currentUser.id,
            canViewPhone = canAccessRoom,
            canKick = isHostOrManager && !member.isHost && member.userId != currentUser.id,
            onCallClick = { BadmiLocationHelper.openPhoneDialer(context, member.phone) },
            onKickClick = {
                if (BadmiData.kickMatchMember(match.id, member.userId)) {
                    Toast.makeText(context, "Đã mời ${member.name} rời phòng kèo.", Toast.LENGTH_SHORT).show()
                    selectedMember = null
                }
            },
            onDismiss = { selectedMember = null }
        )
    }

    if (showTeamBalancerDialog) {
        val (teamA, teamB) = remember(match.id, members.size) { BadmiData.generateBalancedTeams(match) }
        AlertDialog(
            onDismissRequest = { showTeamBalancerDialog = false },
            title = { Text("Chia đội cân kèo tự động", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Thuật toán cân bằng dựa trên chỉ số kỹ năng 5 trục:", fontSize = 12.sp, color = BadmiTextSecondary)
                    val avgA = if (teamA.isEmpty()) 0.0 else teamA.map { it.overallScore }.average()
                    val avgB = if (teamB.isEmpty()) 0.0 else teamB.map { it.overallScore }.average()
                    BadmiCard(accentBorderColor = BadmiPrimary) {
                        Text("Đội A (TB ${String.format("%.1f", avgA)} điểm)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiPrimary)
                        teamA.forEach { m -> Text("• ${m.name} (${m.skillLevel})", fontSize = 12.sp, color = BadmiTextPrimary) }
                    }
                    BadmiCard(accentBorderColor = BadmiOrange) {
                        Text("Đội B (TB ${String.format("%.1f", avgB)} điểm)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiOrange)
                        teamB.forEach { m -> Text("• ${m.name} (${m.skillLevel})", fontSize = 12.sp, color = BadmiTextPrimary) }
                    }
                }
            },
            confirmButton = {
                BadmiCompactButton(
                    text = "Đóng",
                    onClick = { showTeamBalancerDialog = false },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        )
    }

    if (showScoreboardDialog) {
        var scoreA by remember { mutableIntStateOf(0) }
        var scoreB by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showScoreboardDialog = false },
            title = { Text("Bảng điểm BWF 21 điểm", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Đội A", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BadmiPrimary)
                            Text("$scoreA", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BadmiTactileIconButton(
                                    icon = Icons.Default.Remove,
                                    contentDescription = "Giảm điểm A",
                                    onClick = { if (scoreA > 0) scoreA-- },
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    containerColor = BadmiSurface,
                                    contentColor = BadmiPrimary,
                                    borderColor = BadmiBorder
                                )
                                BadmiTactileIconButton(
                                    icon = Icons.Default.Add,
                                    contentDescription = "Tăng điểm A",
                                    onClick = { if (scoreA < 30) scoreA++ },
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    containerColor = BadmiPrimary,
                                    contentColor = Color.White,
                                    isFilledGradient = true
                                )
                            }
                        }
                        Text("–", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Đội B", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BadmiOrange)
                            Text("$scoreB", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BadmiTactileIconButton(
                                    icon = Icons.Default.Remove,
                                    contentDescription = "Giảm điểm B",
                                    onClick = { if (scoreB > 0) scoreB-- },
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    containerColor = BadmiSurface,
                                    contentColor = BadmiOrange,
                                    borderColor = BadmiBorder
                                )
                                BadmiTactileIconButton(
                                    icon = Icons.Default.Add,
                                    contentDescription = "Tăng điểm B",
                                    onClick = { if (scoreB < 30) scoreB++ },
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    containerColor = BadmiOrange,
                                    contentColor = Color.White,
                                    isFilledGradient = true
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                BadmiCompactButton(
                    text = "Lưu Set",
                    onClick = {
                        BadmiData.saveMatchSetScore(match.id, scoreA, scoreB)
                        showScoreboardDialog = false
                        Toast.makeText(context, "Đã lưu điểm Set mới!", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showScoreboardDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showSplitBillDialog) {
        var courtFeeText by remember { mutableStateOf((match.feePerPlayer * match.currentPlayers.coerceAtLeast(1)).toString()) }
        var tubeCountText by remember { mutableStateOf("1") }
        var tubePriceText by remember { mutableStateOf("240000") }
        val playersCount = match.currentPlayers.coerceAtLeast(1)
        val totalBill = (courtFeeText.toIntOrNull() ?: 0) + (tubeCountText.toIntOrNull() ?: 0) * (tubePriceText.toIntOrNull() ?: 0)
        val perPerson = totalBill / playersCount
        AlertDialog(
            onDismissRequest = { showSplitBillDialog = false },
            title = { Text("Chia tiền sân & ống cầu", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = courtFeeText,
                        onValueChange = { courtFeeText = it.filter(Char::isDigit) },
                        label = { Text("Tổng tiền sân (VNĐ)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tubeCountText,
                            onValueChange = { tubeCountText = it.filter(Char::isDigit) },
                            label = { Text("Số ống cầu") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tubePriceText,
                            onValueChange = { tubePriceText = it.filter(Char::isDigit) },
                            label = { Text("Giá/ống") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                    InfoRow(label = "Tổng chi phí", value = formatCurrency(totalBill), isBold = true)
                    InfoRow(label = "Chia đều $playersCount người", value = "${formatCurrency(perPerson)}/người", isBold = true, valueColor = BadmiPrimary)
                }
            },
            confirmButton = {
                BadmiCompactButton(
                    text = "Gửi vào Chat",
                    onClick = {
                        BadmiData.sendMatchMessage(
                            match.id,
                            "Chia tiền sân & cầu: Tổng ${formatCurrency(totalBill)} / $playersCount bạn = ${formatCurrency(perPerson)}/người"
                        )
                        showSplitBillDialog = false
                        Toast.makeText(context, "Đã gửi bảng chia tiền vào nhóm!", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showSplitBillDialog = false }) { Text("Đóng") }
            }
        )
    }
}

/**
 * Thẻ Hồ Sơ Vận Động Viên Cầu Lông (Player Profile Card BottomSheet):
 * Hiển thị Ảnh đại diện thật, Tên + Biệt danh, Chiều cao, Sở trường Công/Thủ,
 * Ưu điểm, Nhược điểm, Cây vợt đang dùng, Giới thiệu & Nút gọi trực tiếp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberProfileBottomSheet(
    member: MatchMemberInfo,
    isCurrentUser: Boolean,
    canViewPhone: Boolean,
    canKick: Boolean,
    onCallClick: () -> Unit,
    onKickClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BadmiSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Athlete Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                BadmiUserAvatar(
                    name = member.name,
                    avatarUri = member.avatarUri,
                    size = 72.dp,
                    isHost = member.isHost
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isCurrentUser) "${member.name} (Bạn)" else member.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary
                        )
                        if (member.isHost) {
                            BadmiBadge(text = "Chủ kèo", containerColor = BadmiOrangeLight, contentColor = BadmiOrange)
                        }
                    }
                    if (member.nickname.isNotBlank()) {
                        Text(
                            text = "@${member.nickname}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadmiPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BadmiBadge(text = member.skillLevel)
                        BadmiBadge(text = member.handedness, containerColor = BadmiSurfaceVariant, contentColor = BadmiTextPrimary)
                    }
                }
            }

            // 3-Column Athlete Metrics
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BadmiSurfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .border(1.dp, BadmiBorderLight, RoundedCornerShape(14.dp))
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatColumn(number = "${member.heightCm} cm", label = "Chiều cao")
                VerticalDivider(modifier = Modifier.height(34.dp), color = BadmiBorder)
                StatColumn(number = "${member.matchesPlayed}", label = "Trận đã đấu")
                VerticalDivider(modifier = Modifier.height(34.dp), color = BadmiBorder)
                StatColumn(number = "${member.punctualityRate}%", label = "Đúng giờ")
            }

            // 5-Axis Skill Radar & Buddy Follow
            BadmiCard {
                Text("Biểu đồ kỹ năng 5 trục (${String.format("%.1f", member.overallScore)}/10)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BadmiSkillRadarChart(
                        smash = member.skillSmash,
                        defense = member.skillDefense,
                        netPlay = member.skillNet,
                        footwork = member.skillFootwork,
                        stamina = member.skillStamina
                    )
                }
            }

            if (!isCurrentUser) {
                val isBuddy = BadmiData.sampleUser.buddyUserIds.contains(member.userId)
                BadmiOutlinedButton(
                    text = if (isBuddy) "Đã kết bạn đánh cặp (Bỏ theo dõi)" else "Kết bạn đánh cặp (Buddy)",
                    borderColor = if (isBuddy) BadmiPrimary else BadmiBorder,
                    contentColor = if (isBuddy) BadmiPrimary else BadmiTextPrimary,
                    onClick = { BadmiData.toggleBuddy(member.userId) }
                )
            }

            // Play Style & Racket
            BadmiCard {
                InfoRow(label = "Sở trường lối đánh", value = member.playStyle, isBold = true, valueColor = BadmiPrimary)
                if (member.racketModel.isNotBlank()) {
                    InfoRow(label = "Vợt đang sử dụng", value = member.racketModel)
                }
                if (member.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "\"${member.bio}\"",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BadmiSurfaceVariant, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    )
                }
            }

            // Strengths & Weaknesses Side-by-side / Stacked Badges
            if (member.strengths.isNotBlank()) {
                Surface(
                    color = BadmiMintSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BadmiPrimary.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ThumbUp, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ưu điểm trên sân", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextAccent)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(member.strengths, fontSize = 12.sp, color = BadmiTextPrimary)
                    }
                }
            }

            if (member.weaknesses.isNotBlank()) {
                Surface(
                    color = BadmiOrangeLight,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BadmiOrange.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = BadmiOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nhược điểm (đồng đội lưu ý bù trừ)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiOrange)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(member.weaknesses, fontSize = 12.sp, color = BadmiTextPrimary)
                    }
                }
            }

            if (canViewPhone && member.phone.isNotBlank()) {
                if (!isCurrentUser) {
                    BadmiButton(
                        text = "Gọi điện hẹn sân (${member.phone})",
                        leadingIcon = Icons.Default.Phone,
                        onClick = onCallClick
                    )
                }
            } else if (!canViewPhone) {
                Surface(
                    color = BadmiSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Số điện thoại được bảo mật và chỉ mở cho các thành viên đã tham gia chung phòng kèo.",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (canKick) {
                BadmiOutlinedButton(
                    text = "Mời thành viên này rời phòng",
                    borderColor = BadmiDanger,
                    contentColor = BadmiDanger,
                    onClick = onKickClick
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private fun cleanBookingSlotTime(rawTimeSlot: String): String {
    return rawTimeSlot.substringBefore("(").trim().ifBlank { "18:00 - 20:00" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMatchScreen(
    linkedBookingId: String = "",
    onBackClick: () -> Unit,
    onSubmit: () -> Unit
) {
    val courts = BadmiData.sampleCourts
    val currentUser = BadmiData.sampleUser
    val upcomingDays = remember { BadmiDateUtils.getUpcomingDays(7) }
    val linkedBooking = remember(linkedBookingId) {
        if (linkedBookingId.isNotBlank()) BadmiData.getBookingById(linkedBookingId) else null
    }

    val initialCourt = remember(linkedBooking) {
        if (linkedBooking != null) {
            courts.find { it.id == linkedBooking.courtId || it.name.equals(linkedBooking.courtName, ignoreCase = true) }
                ?: courts.first()
        } else {
            courts.first()
        }
    }

    var selectedCourt by remember(initialCourt) { mutableStateOf(initialCourt) }
    var showCourtPicker by remember { mutableStateOf(false) }

    var matchTitle by remember(linkedBooking) {
        mutableStateOf(
            if (linkedBooking != null) {
                "Tuyển bạn ghép kèo tại ${linkedBooking.courtName} (${linkedBooking.courtNumber})"
            } else {
                "Đánh đôi giao lưu sau giờ làm"
            }
        )
    }
    val initialDay = remember(linkedBooking, upcomingDays) {
        if (linkedBooking != null) upcomingDays.first()
        else if (BadmiDateUtils.currentHour24() >= 20 && upcomingDays.size > 1) upcomingDays[1]
        else upcomingDays.first()
    }
    var selectedDate by remember(linkedBooking) {
        mutableStateOf(linkedBooking?.date ?: initialDay.fullLabel)
    }
    var selectedDateKey by remember(linkedBooking) {
        mutableStateOf(
            linkedBooking?.dateKey?.ifBlank { initialDay.dateKey } ?: initialDay.dateKey
        )
    }
    val allPresetTimes = remember {
        listOf("07:00 - 09:00", "09:00 - 11:00", "15:00 - 17:00", "17:00 - 19:00", "18:00 - 20:00", "19:00 - 21:00", "20:00 - 22:00")
    }
    val isSelectedToday = selectedDateKey == BadmiDateUtils.todayKey()
    val currentHour = BadmiDateUtils.currentHour24()
    val validTodayTimes = remember(allPresetTimes, currentHour) {
        allPresetTimes.filter { t ->
            val startH = BadmiDateUtils.parseHourRange(t)?.first ?: 18
            startH > currentHour
        }
    }
    var selectedTime by remember(linkedBooking) {
        mutableStateOf(
            if (linkedBooking != null) cleanBookingSlotTime(linkedBooking.timeSlot)
            else if (initialDay.dateKey == BadmiDateUtils.todayKey()) {
                validTodayTimes.firstOrNull() ?: "18:00 - 20:00"
            } else {
                "18:00 - 20:00"
            }
        )
    }
    var selectedFormat by remember { mutableStateOf("Đánh đôi") }
    var selectedLevel by remember { mutableStateOf(currentUser.skillLevel.ifBlank { "Trung bình" }) }
    var maxPlayers by remember { mutableIntStateOf(4) }
    var feePerPlayer by remember(linkedBooking) {
        mutableStateOf(
            if (linkedBooking != null) ((linkedBooking.totalPrice / 4).coerceAtLeast(25000)).toString() else "45000"
        )
    }
    var note by remember(linkedBooking) {
        mutableStateOf(
            if (linkedBooking != null) {
                "Mình đã đặt trước ${linkedBooking.courtNumber} trên BadmiSpot (Mã vé ${linkedBooking.bookingCode}). Anh em vào phòng đúng giờ khởi động vui vẻ nhé!"
            } else {
                "Tìm bạn đánh đều tay, chia tiền sân + cầu công bằng, giao lưu vui vẻ."
            }
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val presetTimes = remember(selectedTime, isSelectedToday, validTodayTimes) {
        val base = if (isSelectedToday) validTodayTimes else allPresetTimes
        if (linkedBooking != null && !base.contains(selectedTime)) listOf(selectedTime) + base else base
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = if (linkedBooking != null) "Tuyển bạn cho sân đã đặt" else "Tạo kèo ghép trận mới",
                subtitle = if (linkedBooking != null) "Liên kết vé ${linkedBooking.bookingCode} • ${linkedBooking.courtNumber}" else "Kết nối bạn chơi thật trên sân đối tác",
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
                        text = if (linkedBooking != null) "Đăng kèo (✓ Đã đặt sân)" else "Đăng tạo kèo ngay",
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
                            val startH = BadmiDateUtils.parseHourRange(selectedTime)?.first ?: 18
                            if (linkedBooking == null && selectedDateKey == BadmiDateUtils.todayKey() && startH <= BadmiDateUtils.currentHour24()) {
                                errorMsg = "Khung giờ hôm nay đã qua. Vui lòng chọn giờ muộn hơn hoặc chọn Ngày mai."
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
                                description = note.trim(),
                                courtId = selectedCourt.id,
                                dateKey = selectedDateKey,
                                linkedBookingId = linkedBooking?.id.orEmpty()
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
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (linkedBooking != null) {
                Surface(
                    color = BadmiMintSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BadmiPrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Đã tự động điền từ vé ${linkedBooking.bookingCode}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextAccent)
                            Text(
                                "${linkedBooking.courtName} • ${linkedBooking.courtNumber} • $selectedDate ($selectedTime).",
                                fontSize = 12.sp,
                                color = BadmiTextSecondary
                            )
                        }
                    }
                }
            }

            Text("Tên trận đấu", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            OutlinedTextField(
                value = matchTitle,
                onValueChange = { matchTitle = it; errorMsg = null },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Text("Sân đối tác tổ chức", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            BadmiCard(onClick = if (linkedBooking == null) ({ showCourtPicker = true }) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedCourt.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                        Text("${selectedCourt.district} • ${selectedCourt.address}", fontSize = 12.sp, color = BadmiTextSecondary)
                    }
                    if (linkedBooking == null) {
                        Text("Đổi sân", color = BadmiPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    } else {
                        BadmiBadge(text = linkedBooking.courtNumber)
                    }
                }
            }

            if (linkedBooking == null) {
                Text("Ngày & Khung giờ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                val selectableDays = if (validTodayTimes.isEmpty()) upcomingDays.drop(1) else upcomingDays
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectableDays.forEach { d ->
                        BadmiChip(
                            text = d.fullLabel,
                            isSelected = selectedDateKey == d.dateKey || selectedDate == d.fullLabel,
                            onClick = {
                                selectedDate = d.fullLabel
                                selectedDateKey = d.dateKey
                                errorMsg = null
                                if (d.dateKey == BadmiDateUtils.todayKey() && validTodayTimes.isNotEmpty() && !validTodayTimes.contains(selectedTime)) {
                                    selectedTime = validTodayTimes.first()
                                }
                            }
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetTimes.forEach { t ->
                        BadmiChip(text = t, isSelected = selectedTime == t, onClick = { selectedTime = t; errorMsg = null })
                    }
                }
            }

            Text("Trình độ mong muốn", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Mới chơi", "Trung bình", "Trung bình+", "Khá (B)", "Bán chuyên").forEach { lvl ->
                    BadmiChip(text = lvl, isSelected = selectedLevel == lvl, onClick = { selectedLevel = lvl })
                }
            }

            Text("Thể thức & Tổng số người", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple("Đánh đơn (2)", "Đánh đơn", 2), Triple("Đánh đôi (4)", "Đánh đôi", 4), Triple("Nhóm đông (6)", "Nhóm đông", 6)).forEach { (label, fmt, count) ->
                    BadmiChip(
                        text = label,
                        isSelected = maxPlayers == count,
                        onClick = {
                            maxPlayers = count
                            selectedFormat = fmt
                            if (linkedBooking != null) {
                                feePerPlayer = ((linkedBooking.totalPrice / count).coerceAtLeast(20000)).toString()
                            }
                        }
                    )
                }
            }

            Text("Chi phí chia sẻ (đ/người)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            OutlinedTextField(
                value = feePerPlayer,
                onValueChange = { feePerPlayer = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Text("Lời nhắn hẹn đồng đội", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(14.dp)
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = BadmiDanger, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCourtPicker) {
        ModalBottomSheet(
            onDismissRequest = { showCourtPicker = false },
            containerColor = BadmiSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Chọn 1 trong ${courts.size} sân đối tác", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                courts.forEach { c ->
                    BadmiCard(
                        isSelected = c.id == selectedCourt.id,
                        onClick = { selectedCourt = c; showCourtPicker = false }
                    ) {
                        Text(c.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                        Text("${c.district} • ${c.address}", fontSize = 12.sp, color = BadmiTextSecondary)
                    }
                }
            }
        }
    }
}

/**
 * Box Chat Phòng Chờ Nhóm thiết kế mới kiểu Messenger / Zalo Group:
 * - TopBar gọn gàng + Nút mở danh sách thành viên & chỉ đường (nhường ~82% màn hình cho khung chat).
 * - Thanh ghim 1 dòng hiển thị Sân, Giờ, Đếm ngược.
 * - Bong bóng tin nhắn có Avatar thật (bấm xem hồ sơ cầu lông!), bong bóng gradient cho tin mình, giờ gửi & tích đã gửi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchWaitingRoomScreen(
    matchId: String,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val match = BadmiData.sampleMatches.find { it.id == matchId } ?: BadmiData.sampleMatches.firstOrNull()
    val effectiveMatchId = match?.id ?: matchId
    val messages = BadmiData.getMessagesForMatch(effectiveMatchId)
    val currentUser = BadmiData.sampleUser
    val isHostOrManager = match?.isHostedBy(currentUser.id, currentUser.name) == true || currentUser.isManager
    val currentMembers = if (match != null) BadmiData.getMatchMembers(match) else emptyList()
    val memberById = remember(currentMembers) { currentMembers.associateBy { it.userId } }
    val linkedCourt = remember(match?.courtId) {
        BadmiData.sampleCourts.find { it.id == match?.courtId || it.name.equals(match?.courtName, true) }
    }

    var selectedMember by remember { mutableStateOf<MatchMemberInfo?>(null) }
    var showRoomInfoSheet by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }
    val chatScope = rememberCoroutineScope()
    val chatPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            chatScope.launch {
                val encodedImage = withContext(Dispatchers.IO) {
                    runCatching {
                        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                            BitmapFactory.decodeStream(input)
                        } ?: return@runCatching null
                        val maxDim = 640f
                        val scale = minOf(1f, maxDim / maxOf(decoded.width, decoded.height).coerceAtLeast(1))
                        val scaled = if (scale < 1f) {
                            Bitmap.createScaledBitmap(
                                decoded,
                                (decoded.width * scale).toInt().coerceAtLeast(1),
                                (decoded.height * scale).toInt().coerceAtLeast(1),
                                true
                            )
                        } else decoded
                        val baos = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 72, baos)
                        val bytes = baos.toByteArray()
                        if (scaled !== decoded) decoded.recycle()
                        if (bytes.size <= 200_000) {
                            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                        } else {
                            val dir = java.io.File(context.filesDir, "chat_images").apply { mkdirs() }
                            val dest = java.io.File(dir, "chat_${System.currentTimeMillis()}.jpg")
                            dest.writeBytes(bytes)
                            dest.absolutePath
                        }
                    }.getOrNull()
                }
                if (!encodedImage.isNullOrBlank()) {
                    BadmiData.sendMatchImageMessage(effectiveMatchId, encodedImage, chatInput.trim())
                    chatInput = ""
                    Toast.makeText(context, "Đã gửi hình ảnh!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không thể đọc ảnh đã chọn.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val listState = rememberLazyListState()
    var countdownSeconds by remember(match?.id) {
        mutableIntStateOf(if (match != null) BadmiData.getRemainingSecondsForMatch(match) else 3600)
    }

    LaunchedEffect(Unit) {
        while (countdownSeconds > 0) {
            delay(1000L)
            countdownSeconds--
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val hh = countdownSeconds / 3600
    val mm = (countdownSeconds % 3600) / 60
    val ss = countdownSeconds % 60
    val countdownText = String.format("%02d:%02d:%02d", hh, mm, ss)

    val quickReplies = listOf(
        "Mình đang ra sân nhé!",
        "Mình mang ống cầu rồi",
        "Đánh sân số mấy vậy anh em?",
        "Tới quầy lễ tân gọi mình nha"
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                BadmiTopBar(
                    title = match?.title ?: "Nhóm ghép trận",
                    subtitle = "${match?.currentPlayers ?: currentMembers.size}/${match?.maxPlayers ?: 4} thành viên • Bấm avatar xem hồ sơ",
                    onBackClick = onBackClick,
                    actions = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            BadmiTactileIconButton(
                                icon = Icons.Default.Poll,
                                contentDescription = "Tạo bình chọn",
                                onClick = { showCreatePollDialog = true },
                                size = 38.dp,
                                iconSize = 18.dp,
                                containerColor = BadmiSurface,
                                contentColor = BadmiPrimary,
                                borderColor = BadmiBorder
                            )
                            BadmiTactileIconButton(
                                icon = Icons.Default.Groups,
                                contentDescription = "Thành viên phòng",
                                onClick = { showRoomInfoSheet = true },
                                size = 38.dp,
                                iconSize = 18.dp,
                                containerColor = BadmiPrimaryLight,
                                contentColor = BadmiPrimary,
                                borderColor = BadmiPrimary.copy(alpha = 0.25f)
                            )
                        }
                    }
                )
                // Ultra-clean 1-line Pinned Schedule Strip
                Surface(
                    color = BadmiPrimaryDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRoomInfoSheet = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = BadmiMint, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${match?.courtName ?: "BadmiSpot"} • ${match?.time ?: ""}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = BadmiMint,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = countdownText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BadmiMint
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = BadmiBorderLight)
                    // Quick-reply chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickReplies.forEach { quickText ->
                            BadmiCompactOutlinedButton(
                                text = quickText,
                                onClick = { BadmiData.sendMatchMessage(effectiveMatchId, quickText) },
                                borderColor = BadmiPrimary.copy(alpha = 0.28f),
                                contentColor = BadmiTextAccent,
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Composer row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BadmiTactileIconButton(
                            icon = Icons.Default.Image,
                            contentDescription = "Gửi ảnh",
                            onClick = { chatPhotoLauncher.launch("image/*") },
                            size = 42.dp,
                            iconSize = 20.dp,
                            containerColor = BadmiSurfaceVariant,
                            contentColor = BadmiPrimary,
                            borderColor = BadmiBorder
                        )
                        Spacer(modifier = Modifier.width(6.dp))

                        if (linkedCourt != null) {
                            BadmiTactileIconButton(
                                icon = Icons.Default.AddLocationAlt,
                                contentDescription = "Gửi địa chỉ sân",
                                onClick = {
                                    BadmiData.sendMatchMessage(
                                        effectiveMatchId,
                                        "Địa điểm sân: ${linkedCourt.name} (${linkedCourt.address})"
                                    )
                                },
                                size = 42.dp,
                                iconSize = 20.dp,
                                containerColor = BadmiSurfaceVariant,
                                contentColor = BadmiPrimary,
                                borderColor = BadmiBorder
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }

                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Nhắn tin cho đồng đội...", fontSize = 13.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (chatInput.isNotBlank()) {
                                        BadmiData.sendMatchMessage(effectiveMatchId, chatInput)
                                        chatInput = ""
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = BadmiBorder,
                                focusedBorderColor = BadmiPrimary,
                                unfocusedContainerColor = BadmiBackground,
                                focusedContainerColor = BadmiSurface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BadmiTactileIconButton(
                            icon = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Gửi tin nhắn",
                            enabled = chatInput.isNotBlank(),
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    BadmiData.sendMatchMessage(effectiveMatchId, chatInput)
                                    chatInput = ""
                                }
                            },
                            size = 46.dp,
                            iconSize = 20.dp,
                            containerColor = BadmiPrimary,
                            contentColor = Color.White,
                            isFilledGradient = true
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
        ) {
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .background(BadmiPrimaryLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(34.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Bắt đầu trò chuyện cùng nhóm", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BadmiTextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Bấm vào gợi ý nhanh phía dưới để hẹn giờ khởi động và chốt số sân nhé!",
                            fontSize = 12.sp,
                            color = BadmiTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                color = BadmiSurfaceVariant,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = "Phòng nhóm ${match?.courtName ?: ""} • Chạm vào Avatar để xem hồ sơ đồng đội",
                                    fontSize = 11.sp,
                                    color = BadmiTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    if (!match?.pinnedMessage.isNullOrBlank()) {
                        item {
                            Surface(
                                color = BadmiMintSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BadmiPrimary.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.PushPin, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = match?.pinnedMessage.orEmpty(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BadmiTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    match?.activePoll?.let { poll ->
                        item {
                            BadmiCard(accentBorderColor = BadmiPrimary) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Poll, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(16.dp))
                                    Text(poll.question, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                val totalVotes = poll.options.sumOf { it.voterIds.size }.coerceAtLeast(1)
                                poll.options.forEach { opt ->
                                    val voted = opt.voterIds.contains(currentUser.id)
                                    val pct = (opt.voterIds.size * 100) / totalVotes
                                    Surface(
                                        color = if (voted) BadmiPrimaryLight else BadmiSurfaceVariant,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .border(
                                                1.dp,
                                                if (voted) BadmiPrimary else BadmiBorderLight,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { BadmiData.voteMatchPoll(effectiveMatchId, opt.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = opt.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (voted) FontWeight.Bold else FontWeight.Normal,
                                                color = BadmiTextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${opt.voterIds.size} ($pct%)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BadmiPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.isSentBy(currentUser.id)
                        val senderMember = memberById[msg.senderId]
                            ?: currentMembers.find { it.name.equals(msg.senderName, ignoreCase = true) }

                        if (isMine) {
                            // Own Message Bubble (Right, Emerald Gradient)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = 18.dp,
                                                    topEnd = 18.dp,
                                                    bottomStart = 18.dp,
                                                    bottomEnd = 4.dp
                                                )
                                            )
                                            .background(Brush.horizontalGradient(listOf(BadmiPrimaryDark, BadmiPrimary)))
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        if (msg.imageUri.isNotBlank()) {
                                            BadmiResImage(
                                                resName = msg.imageUri,
                                                contentDescription = "Ảnh trong nhóm",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(160.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                            if (msg.message.isNotBlank() && msg.message != "Đã gửi 1 hình ảnh") {
                                                Spacer(modifier = Modifier.height(6.dp))
                                            }
                                        }
                                        if (msg.imageUri.isBlank() || msg.message != "Đã gửi 1 hình ảnh") {
                                            Text(
                                                text = msg.message,
                                                fontSize = 13.5.sp,
                                                color = Color.White,
                                                lineHeight = 19.sp
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 3.dp)
                                    ) {
                                        Text(
                                            text = "${msg.timeText} ✓",
                                            fontSize = 10.sp,
                                            color = BadmiTextMuted
                                        )
                                        listOf("LIKE" to "Thích", "BADMI" to "Hay").forEach { (key, label) ->
                                            val count = msg.reactions[key]?.size ?: 0
                                            val reacted = msg.reactions[key]?.contains(currentUser.id) == true
                                            Surface(
                                                color = if (reacted) BadmiPrimaryLight else BadmiSurfaceVariant.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        BadmiData.toggleMessageReaction(effectiveMatchId, msg.id, key)
                                                    }
                                            ) {
                                                Text(
                                                    text = if (count > 0) "$label $count" else label,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (reacted) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (reacted) BadmiPrimary else BadmiTextSecondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (isHostOrManager) {
                                            Surface(
                                                color = BadmiSurfaceVariant.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        BadmiData.pinMatchMessage(effectiveMatchId, msg.message)
                                                        Toast.makeText(context, "Đã ghim tin nhắn!", Toast.LENGTH_SHORT).show()
                                                    }
                                            ) {
                                                Text(
                                                    text = "Ghim",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = BadmiTextSecondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Teammate Message Bubble (Left, Real Avatar + White Bordered Card)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                BadmiUserAvatar(
                                    name = senderMember?.name ?: msg.senderName,
                                    avatarUri = senderMember?.avatarUri.orEmpty(),
                                    size = 34.dp,
                                    isHost = senderMember?.isHost == true,
                                    modifier = Modifier.clickable {
                                        if (senderMember != null) selectedMember = senderMember
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.widthIn(max = 270.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(start = 4.dp, bottom = 3.dp)
                                    ) {
                                        Text(
                                            text = senderMember?.displayName ?: msg.senderName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BadmiTextPrimary
                                        )
                                        if (senderMember != null) {
                                            Text(
                                                text = "• ${senderMember.skillLevel}",
                                                fontSize = 10.sp,
                                                color = BadmiPrimary
                                            )
                                        }
                                    }
                                    Surface(
                                        color = BadmiSurface,
                                        shape = RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = 4.dp,
                                            bottomEnd = 18.dp
                                        ),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier.border(
                                            1.dp,
                                            BadmiBorderLight,
                                            RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = 4.dp,
                                                bottomEnd = 18.dp
                                            )
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                            if (msg.imageUri.isNotBlank()) {
                                                BadmiResImage(
                                                    resName = msg.imageUri,
                                                    contentDescription = "Ảnh đồng đội gửi",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(160.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                                if (msg.message.isNotBlank() && msg.message != "Đã gửi 1 hình ảnh") {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                }
                                            }
                                            if (msg.imageUri.isBlank() || msg.message != "Đã gửi 1 hình ảnh") {
                                                Text(
                                                    text = msg.message,
                                                    fontSize = 13.5.sp,
                                                    color = BadmiTextPrimary,
                                                    lineHeight = 19.sp
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 4.dp, top = 3.dp)
                                    ) {
                                        Text(
                                            text = msg.timeText,
                                            fontSize = 10.sp,
                                            color = BadmiTextMuted
                                        )
                                        listOf("LIKE" to "Thích", "BADMI" to "Hay").forEach { (key, label) ->
                                            val count = msg.reactions[key]?.size ?: 0
                                            val reacted = msg.reactions[key]?.contains(currentUser.id) == true
                                            Surface(
                                                color = if (reacted) BadmiPrimaryLight else BadmiSurfaceVariant.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        BadmiData.toggleMessageReaction(effectiveMatchId, msg.id, key)
                                                    }
                                            ) {
                                                Text(
                                                    text = if (count > 0) "$label $count" else label,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (reacted) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (reacted) BadmiPrimary else BadmiTextSecondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (isHostOrManager) {
                                            Surface(
                                                color = BadmiSurfaceVariant.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        BadmiData.pinMatchMessage(effectiveMatchId, msg.message)
                                                        Toast.makeText(context, "Đã ghim tin nhắn!", Toast.LENGTH_SHORT).show()
                                                    }
                                            ) {
                                                Text(
                                                    text = "Ghim",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = BadmiTextSecondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
        }
    }

    if (showRoomInfoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRoomInfoSheet = false },
            containerColor = BadmiSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Thành viên trong phòng (${currentMembers.size}/${match?.maxPlayers ?: 4})",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                currentMembers.forEach { member ->
                    BadmiCard(onClick = {
                        showRoomInfoSheet = false
                        selectedMember = member
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BadmiUserAvatar(
                                name = member.name,
                                avatarUri = member.avatarUri,
                                size = 42.dp,
                                isHost = member.isHost
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (member.isHost) "${member.name} (Chủ kèo)" else member.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = BadmiTextPrimary
                                )
                                Text(
                                    text = "${member.heightCm}cm • ${member.playStyle} • ${member.skillLevel}",
                                    fontSize = 11.sp,
                                    color = BadmiTextSecondary
                                )
                            }
                            if (member.phone.isNotBlank() && member.userId != currentUser.id) {
                                BadmiTactileIconButton(
                                    icon = Icons.Default.Phone,
                                    contentDescription = "Gọi",
                                    onClick = { BadmiLocationHelper.openPhoneDialer(context, member.phone) },
                                    size = 36.dp,
                                    iconSize = 17.dp,
                                    containerColor = BadmiMintSoft,
                                    contentColor = BadmiPrimary,
                                    borderColor = BadmiPrimary.copy(alpha = 0.25f)
                                )
                            }
                        }
                    }
                }
                if (linkedCourt != null) {
                    BadmiOutlinedButton(
                        text = "Chỉ đường tới ${linkedCourt.name}",
                        onClick = {
                            BadmiLocationHelper.openGoogleMapsDirections(
                                context,
                                linkedCourt.latitude,
                                linkedCourt.longitude,
                                linkedCourt.name
                            )
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showCreatePollDialog) {
        var pollQuestion by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("Đánh cầu Hải Yến") }
        var opt2 by remember { mutableStateOf("Đánh cầu Thành Công") }
        AlertDialog(
            onDismissRequest = { showCreatePollDialog = false },
            title = { Text("Tạo bình chọn nhóm", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pollQuestion,
                        onValueChange = { pollQuestion = it },
                        label = { Text("Câu hỏi bình chọn") },
                        placeholder = { Text("VD: Hôm nay đánh loại cầu nào?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt1,
                        onValueChange = { opt1 = it },
                        label = { Text("Lựa chọn 1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt2,
                        onValueChange = { opt2 = it },
                        label = { Text("Lựa chọn 2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                BadmiCompactButton(
                    text = "Đăng bình chọn",
                    enabled = pollQuestion.isNotBlank() && opt1.isNotBlank() && opt2.isNotBlank(),
                    onClick = {
                        val opts = listOf(opt1.trim(), opt2.trim()).filter { it.isNotBlank() }
                        if (pollQuestion.isNotBlank() && opts.size >= 2) {
                            BadmiData.createMatchPoll(effectiveMatchId, pollQuestion.trim(), opts)
                            showCreatePollDialog = false
                            Toast.makeText(context, "Đã tạo bình chọn nhóm!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreatePollDialog = false }) { Text("Hủy") }
            }
        )
    }

    selectedMember?.let { member ->
        MemberProfileBottomSheet(
            member = member,
            isCurrentUser = member.userId == currentUser.id,
            canViewPhone = true,
            canKick = match != null && isHostOrManager && !member.isHost && member.userId != currentUser.id,
            onCallClick = { BadmiLocationHelper.openPhoneDialer(context, member.phone) },
            onKickClick = {
                if (match != null && BadmiData.kickMatchMember(match.id, member.userId)) {
                    Toast.makeText(context, "Đã mời ${member.name} rời phòng kèo.", Toast.LENGTH_SHORT).show()
                    selectedMember = null
                }
            },
            onDismiss = { selectedMember = null }
        )
    }
}

@Composable
fun MatchRatingScreen(
    matchId: String,
    onBackClick: () -> Unit,
    onSubmitRating: () -> Unit
) {
    val context = LocalContext.current
    var rating by remember { mutableIntStateOf(5) }
    var reviewText by remember {
        mutableStateOf("Trận đấu rất vui vẻ, đồng đội ra sân đúng giờ, đánh đều tay và chia tiền sân cầu rõ ràng!")
    }
    val tags = listOf("Đúng giờ", "Chơi hay", "Thân thiện", "Sân đẹp", "Thể lực tốt")
    var selectedTags by remember { mutableStateOf(setOf("Đúng giờ", "Thân thiện")) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = "Đánh giá kèo & Bạn chơi",
                subtitle = "Cập nhật điểm uy tín đúng giờ cho nhóm",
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
                Column(modifier = Modifier.padding(20.dp)) {
                    BadmiButton(
                        text = "Gửi đánh giá uy tín",
                        onClick = {
                            val ok = BadmiData.rateMatch(matchId, rating.toDouble(), reviewText, selectedTags.toList())
                            if (ok) {
                                Toast.makeText(
                                    context,
                                    "Cảm ơn bạn! Đã cập nhật số trận & tỷ lệ đúng giờ cho kèo đấu.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onSubmitRating()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Bạn đã đánh giá kèo này rồi hoặc chưa tham gia phòng kèo.",
                                    Toast.LENGTH_SHORT
                                ).show()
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Trận giao lưu hôm nay thế nào?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Đánh giá giúp cộng đồng BadmiSpot lọc được bạn chơi uy tín, đúng giờ và đúng trình độ",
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
            Text("Nhận xét nhanh về đồng đội", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary, modifier = Modifier.align(Alignment.Start))
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.take(3).forEach { tag ->
                    val isSelected = selectedTags.contains(tag)
                    BadmiChip(
                        text = tag,
                        isSelected = isSelected,
                        onClick = { selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.drop(3).forEach { tag ->
                    val isSelected = selectedTags.contains(tag)
                    BadmiChip(
                        text = tag,
                        isSelected = isSelected,
                        onClick = { selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag }
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text("Nhận xét chi tiết", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary, modifier = Modifier.align(Alignment.Start))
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
