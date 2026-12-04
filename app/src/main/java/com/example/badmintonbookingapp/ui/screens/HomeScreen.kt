package com.example.badmintonbookingapp.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.R
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.MatchItem
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiLocationHelper
import com.example.badmintonbookingapp.util.rememberIsNetworkAvailable

@Composable
fun HomeScreen(
    onNavigateToCourtDetail: (String) -> Unit,
    onNavigateToBookingSlot: (String) -> Unit,
    onNavigateToMatchDetail: (String) -> Unit,
    onNavigateToCreateMatch: () -> Unit,
    onNavigateToMatches: () -> Unit,
    onNavigateToMap: () -> Unit = {},
    onNavigateToNotifications: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSearchResults: () -> Unit,
    onNavigateToVouchers: () -> Unit,
    onNavigateToManagerDashboard: () -> Unit = {},
    onNavigateToBookingDetail: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val categories = listOf(
        "Tất cả",
        "Bình Thạnh",
        "Quận 1",
        "Gò Vấp",
        "Tân Bình",
        "Quận 7",
        "Phú Nhuận",
        "Thủ Đức",
        "Còn trống tối nay",
        "Có thuê vợt/giày",
        "Giá tốt"
    )
    val isGuest = !BadmiData.isLoggedIn
    val user = BadmiData.sampleUser
    val userLocation = BadmiData.userLocation
    val isOnline by rememberIsNetworkAvailable()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        BadmiData.refreshUserLocation(context)
    }

    LaunchedEffect(Unit) {
        if (BadmiLocationHelper.hasLocationPermission(context)) {
            BadmiData.refreshUserLocation(context)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BadmiBackground)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        if (!isOnline) {
            Surface(
                color = BadmiOrangeLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = BadmiOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.offline_banner_text),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BadmiOrange
                    )
                }
            }
        }

        // Top Header (Clean player greeting — no waving-hand icon, real avatar ring)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                BadmiUserAvatar(
                    name = user.name,
                    avatarUri = user.avatarUri,
                    size = 46.dp,
                    ringColor = BadmiPrimary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isGuest) "Khám phá 10 sân cầu lông" else "Xin chào, ${user.displayName}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            if (BadmiLocationHelper.hasLocationPermission(context)) {
                                BadmiData.refreshUserLocation(context)
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (userLocation.isRealGps) Icons.Default.MyLocation else Icons.Default.LocationOn,
                            contentDescription = "Định vị GPS",
                            tint = BadmiPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = userLocation.statusLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = BadmiPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val unreadCount = if (BadmiData.isLoggedIn) BadmiData.getUnreadNotificationCount() else 0
            Box(contentAlignment = Alignment.TopEnd) {
                BadmiTactileIconButton(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = "Thông báo",
                    onClick = onNavigateToNotifications,
                    size = 44.dp,
                    iconSize = 21.dp,
                    containerColor = BadmiSurface,
                    contentColor = BadmiTextPrimary,
                    borderColor = BadmiBorder
                )
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .offset(x = 2.dp, y = (-2).dp)
                            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                            .shadow(2.dp, CircleShape)
                            .background(BadmiDanger, CircleShape)
                            .border(1.5.dp, BadmiSurface, CircleShape)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (unreadCount > 9) "9+" else "$unreadCount",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Search Bar + Smart Suggestions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BadmiSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Tìm sân, quận, thuê vợt/giày...",
                onFilterClick = onNavigateToSearch,
                onSearchSubmit = {
                    BadmiData.updateCourtFilter(
                        com.example.badmintonbookingapp.model.CourtFilterCriteria(query = searchQuery.trim())
                    )
                    onNavigateToSearchResults()
                }
            )
            if (searchQuery.isNotBlank()) {
                val suggestions = remember(searchQuery) { BadmiData.getSearchSuggestions(searchQuery) }
                if (suggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.forEach { hint ->
                            BadmiChip(
                                text = hint,
                                isSelected = searchQuery.equals(hint, ignoreCase = true),
                                icon = Icons.Default.Search,
                                onClick = { searchQuery = hint }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hero Banner (flexible height + elevated shadow + crisp tactile CTA)
        val heroShape = RoundedCornerShape(20.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .defaultMinSize(minHeight = 152.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = heroShape,
                    ambientColor = BadmiPrimary.copy(alpha = 0.34f),
                    spotColor = BadmiPrimary.copy(alpha = 0.40f)
                )
                .clip(heroShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(BadmiPrimaryDeep, BadmiPrimaryDark, BadmiPrimary, BadmiMint)
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.18f), heroShape)
                .clickable {
                    val nearestId = BadmiData.getSortedCourts().firstOrNull()?.id ?: "court_1"
                    onNavigateToBookingSlot(nearestId)
                }
                .padding(18.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SportsTennis,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .size(104.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 8.dp, y = 8.dp)
            )

            Column(
                modifier = Modifier.fillMaxWidth(0.86f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadmiBadge(
                    text = "${BadmiData.sampleCourts.size} Sân Đối tác chính thức",
                    containerColor = Color.White.copy(alpha = 0.22f),
                    contentColor = BadmiTextWhite
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Xem giờ trống & Ghép trận thật",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextWhite
                    )
                    Text(
                        text = "Đặt sân tức thì • Thuê vợt/cầu ngay tại quầy",
                        fontSize = 12.sp,
                        color = BadmiTextWhite.copy(alpha = 0.92f)
                    )
                }
                val (ctaInteraction, ctaPressed) = rememberTactilePressState()
                val ctaScale = tactileScale(ctaPressed, pressedScale = 0.96f)
                val ctaShape = RoundedCornerShape(13.dp)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = ctaScale
                            scaleY = ctaScale
                        }
                        .shadow(
                            elevation = if (ctaPressed) 1.dp else 6.dp,
                            shape = ctaShape,
                            ambientColor = BadmiPrimaryDeep.copy(alpha = 0.35f),
                            spotColor = BadmiPrimaryDeep.copy(alpha = 0.42f)
                        )
                        .clip(ctaShape)
                        .background(
                            Brush.verticalGradient(listOf(Color.White, Color(0xFFEBF4EF))),
                            ctaShape
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.9f), ctaShape)
                        .clickable(
                            interactionSource = ctaInteraction,
                            indication = ripple(color = BadmiPrimary),
                            onClick = {
                                val nearestId = BadmiData.getSortedCourts().firstOrNull()?.id ?: "court_1"
                                onNavigateToBookingSlot(nearestId)
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Xem khung giờ trống ngay",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimaryDark
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = BadmiPrimaryDark,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val upcomingBooking = if (BadmiData.isLoggedIn) {
            BadmiData.getUpcomingBookings().firstOrNull()
        } else null
        if (upcomingBooking != null) {
            val linkedCourt = BadmiData.sampleCourts.find { it.id == upcomingBooking.courtId }
            BadmiCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                accentBorderColor = BadmiPrimary,
                onClick = { onNavigateToBookingDetail(upcomingBooking.id) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = BadmiPrimaryLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.EventAvailable,
                                    contentDescription = null,
                                    tint = BadmiPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val shortDate = when {
                                upcomingBooking.date.startsWith("Hôm nay", true) -> "Hôm nay"
                                upcomingBooking.date.startsWith("Ngày mai", true) -> "Ngày mai"
                                else -> upcomingBooking.date.substringAfter(", ").ifBlank { upcomingBooking.date }
                            }
                            Text(
                                text = "Lịch sắp ra sân • $shortDate",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BadmiPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = upcomingBooking.courtName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = BadmiTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${upcomingBooking.timeSlot.substringBefore(" (")} • ${upcomingBooking.courtNumber}",
                                fontSize = 12.sp,
                                color = BadmiTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (linkedCourt != null) {
                            BadmiTactileIconButton(
                                icon = Icons.Default.Directions,
                                contentDescription = "Chỉ đường",
                                onClick = {
                                    BadmiLocationHelper.openGoogleMapsDirections(
                                        context,
                                        linkedCourt.latitude,
                                        linkedCourt.longitude,
                                        linkedCourt.name
                                    )
                                },
                                size = 38.dp,
                                iconSize = 18.dp,
                                containerColor = BadmiSurfaceVariant,
                                contentColor = BadmiTextPrimary,
                                borderColor = BadmiBorder
                            )
                        }
                        BadmiCompactButton(
                            text = "Vé QR",
                            leadingIcon = Icons.Default.QrCode2,
                            onClick = { onNavigateToBookingDetail(upcomingBooking.id) },
                            cornerRadius = 11.dp,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Quick Action Shortcuts (100% Booking & Community Focused)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            QuickActionItem(
                icon = Icons.Default.SportsTennis,
                label = "Đặt sân",
                bgColor = BadmiPrimaryLight,
                iconColor = BadmiPrimary,
                onClick = onNavigateToSearchResults
            )
            QuickActionItem(
                icon = Icons.Default.Map,
                label = "Bản đồ sân",
                bgColor = BadmiOrangeLight,
                iconColor = BadmiOrange,
                onClick = onNavigateToMap
            )
            QuickActionItem(
                icon = Icons.Default.Groups,
                label = "Ghép trận",
                bgColor = BadmiMintSoft,
                iconColor = BadmiTextAccent,
                onClick = onNavigateToMatches
            )
            QuickActionItem(
                icon = Icons.Default.ConfirmationNumber,
                label = "Mã ưu đãi",
                bgColor = BadmiBlueLight,
                iconColor = BadmiBlue,
                onClick = onNavigateToVouchers
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEachIndexed { index, title ->
                BadmiChip(
                    text = title,
                    isSelected = selectedCategoryIndex == index,
                    onClick = { selectedCategoryIndex = index }
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Section: Sân đối tác gần bạn
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sân đối tác gần bạn",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            BadmiCompactOutlinedButton(
                text = "Xem tất cả (${BadmiData.sampleCourts.size})",
                onClick = {
                    BadmiData.updateCourtFilter(com.example.badmintonbookingapp.model.CourtFilterCriteria())
                    onNavigateToSearchResults()
                },
                borderColor = BadmiPrimary.copy(alpha = 0.30f),
                contentColor = BadmiPrimaryText,
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val selectedCategory = categories.getOrElse(selectedCategoryIndex) { "Tất cả" }
        val filteredCourts = BadmiData.searchCourts(
            com.example.badmintonbookingapp.model.CourtFilterCriteria(
                query = searchQuery,
                maxDistanceKm = 100.0,
                maxPrice = Int.MAX_VALUE
            )
        ).filter { court ->
            when (selectedCategory) {
                "Tất cả" -> true
                "Còn trống tối nay" -> BadmiData.repository.hasAvailableEveningSlotToday(court)
                "Có thuê vợt/giày" -> court.services.any { it.isAvailable && it.category == "Cho thuê" }
                "Giá tốt" -> court.pricePerHour <= 105000
                else -> court.district.equals(selectedCategory, ignoreCase = true)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (filteredCourts.isEmpty()) {
                BadmiCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Không có sân khớp tiêu chí đang chọn",
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Hãy chọn quận hoặc bộ lọc khác để xem 10 sân đối tác",
                            fontSize = 12.sp,
                            color = BadmiTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BadmiCompactOutlinedButton(
                            text = "Hiển thị tất cả sân",
                            onClick = {
                                searchQuery = ""
                                selectedCategoryIndex = 0
                            },
                            borderColor = BadmiPrimary,
                            contentColor = BadmiPrimaryText
                        )
                    }
                }
            } else {
                filteredCourts.forEach { court ->
                    CourtSummaryCard(
                        court = court,
                        onClick = { onNavigateToCourtDetail(court.id) },
                        onBookClick = { onNavigateToBookingSlot(court.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Section: Kèo ghép trận đang tìm người
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kèo giao lưu đang tìm người",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            BadmiCompactButton(
                text = "Tạo kèo",
                leadingIcon = Icons.Default.Add,
                onClick = onNavigateToCreateMatch,
                cornerRadius = 11.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BadmiData.getAvailableMatches()
                .sortedByDescending { it.isUrgent }
                .take(3)
                .forEach { match ->
                    MatchSummaryCard(
                        match = match,
                        onClick = { onNavigateToMatchDetail(match.id) }
                    )
                }
        }
    }
}

@Composable
fun QuickActionItem(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    val (interactionSource, isPressed) = rememberTactilePressState()
    val scale = tactileScale(isPressed, pressedScale = 0.92f)
    val elevation by animateDpAsState(
        targetValue = if (isPressed) 1.5.dp else 7.dp,
        label = "quickActionElev"
    )
    val tileShape = RoundedCornerShape(20.dp)
    val medallionShape = RoundedCornerShape(13.dp)
    val topGrad = lerp(bgColor, Color.White, 0.52f)
    val bottomGrad = lerp(bgColor, iconColor, 0.14f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp, horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .shadow(
                    elevation = elevation,
                    shape = tileShape,
                    ambientColor = iconColor.copy(alpha = 0.28f),
                    spotColor = iconColor.copy(alpha = 0.36f)
                )
                .clip(tileShape)
                .background(Brush.verticalGradient(listOf(topGrad, bgColor, bottomGrad)), tileShape)
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.90f),
                            iconColor.copy(alpha = 0.28f)
                        )
                    ),
                    shape = tileShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(2.dp, medallionShape, ambientColor = iconColor.copy(alpha = 0.22f))
                    .clip(medallionShape)
                    .background(
                        Brush.verticalGradient(listOf(Color.White, lerp(Color.White, bgColor, 0.28f))),
                        medallionShape
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.9f), medallionShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = BadmiTextPrimary,
            maxLines = 1
        )
    }
}

@Composable
fun CourtSummaryCard(
    court: Court,
    onClick: () -> Unit,
    onBookClick: () -> Unit
) {
    val openHoursToday = BadmiData.countOpenHourWindowsToday(court)
    val activeServiceCount = court.services.count { it.isAvailable }

    BadmiCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, BadmiBorderLight, RoundedCornerShape(14.dp))
                    .background(BadmiPrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                BadmiResImage(
                    resName = court.imageRes,
                    contentDescription = court.name,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = BadmiPrimaryDark.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(bottomStart = 10.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = BadmiLocationHelper.formatDistanceKm(court.distanceKm),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = court.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = BadmiStar,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = court.rating.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${court.district} • ${court.totalCourts} sân • ${court.surfaceType}",
                    fontSize = 11.sp,
                    color = BadmiTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))
                val currentHour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
                val isLateNight = openHoursToday == 0 && currentHour >= 21
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BadmiBadge(
                        text = when {
                            openHoursToday > 0 -> "Còn $openHoursToday giờ trống"
                            isLateNight -> "Đặt trước lịch mai"
                            else -> "Kín lịch hôm nay"
                        },
                        containerColor = when {
                            openHoursToday > 0 -> BadmiMintSoft
                            isLateNight -> BadmiPrimaryLight
                            else -> BadmiDangerLight
                        },
                        contentColor = when {
                            openHoursToday > 0 -> BadmiTextAccent
                            isLateNight -> BadmiPrimary
                            else -> BadmiDanger
                        }
                    )
                    if (court.offPeakDiscountPercent > 0) {
                        BadmiBadge(
                            text = "-${court.offPeakDiscountPercent}% giờ trưa",
                            containerColor = BadmiOrangeLight,
                            contentColor = BadmiOrange
                        )
                    } else if (activeServiceCount > 0) {
                        BadmiBadge(
                            text = "$activeServiceCount dịch vụ",
                            containerColor = BadmiSurfaceVariant,
                            contentColor = BadmiTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Từ ${formatCurrency(court.pricePerHour)}/h",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )

                    BadmiCompactButton(
                        text = "Chọn giờ",
                        onClick = onBookClick,
                        cornerRadius = 11.dp,
                        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MatchSummaryCard(
    match: MatchItem,
    onClick: () -> Unit
) {
    val isLoggedIn = BadmiData.isLoggedIn
    val currentUser = BadmiData.sampleUser
    val joined = isLoggedIn && match.isJoinedBy(currentUser.id)
    val skillMatched = isLoggedIn && BadmiData.isSkillCompatible(currentUser.skillLevel, match.skillLevel)
    val linkedCourt = BadmiData.sampleCourts.find { it.id == match.courtId || it.name.equals(match.courtName, true) }
    val members = BadmiData.getMatchMembers(match)
    val fillRatio = (match.currentPlayers.toFloat() / match.maxPlayers.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    val stripeColor = when {
        match.status == "Đã hủy" -> BadmiDanger
        match.isUrgent -> BadmiOrange
        match.isFull -> BadmiOrange
        match.hasVerifiedCourtBooking -> BadmiPrimary
        skillMatched -> BadmiBlue
        else -> BadmiMint
    }

    BadmiCard(
        onClick = onClick,
        accentBorderColor = stripeColor
    ) {
        // Row 1: Badges + Slot Count Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (match.isUrgent && !match.isFull) {
                    BadmiBadge(
                        text = "Tuyển gấp",
                        containerColor = BadmiOrangeLight,
                        contentColor = BadmiOrange
                    )
                }
                if (match.hasVerifiedCourtBooking) {
                    BadmiBadge(
                        text = "Đã đặt sân",
                        containerColor = BadmiMintSoft,
                        contentColor = BadmiPrimary
                    )
                }
                BadmiBadge(
                    text = match.format,
                    containerColor = BadmiSurfaceVariant,
                    contentColor = BadmiTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = when {
                    joined -> BadmiPrimary
                    match.isFull -> BadmiOrangeLight
                    else -> BadmiMintSoft
                },
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = when {
                        joined -> "Đã vào (${match.currentPlayers}/${match.maxPlayers})"
                        match.isFull -> "Đủ ${match.maxPlayers}/${match.maxPlayers}"
                        else -> "Còn ${match.availableSlots}/${match.maxPlayers} chỗ"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        joined -> Color.White
                        match.isFull -> BadmiOrange
                        else -> BadmiPrimary
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Row 2: Match Title + Skill Level
        Text(
            text = match.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = BadmiTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Trình độ: ${match.skillLevel}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = BadmiTextAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Row 3: Clean Time & Venue Grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BadmiSurfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = BadmiPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${match.date} • ${match.time}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BadmiTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = BadmiTextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (linkedCourt != null) {
                            "${match.courtName} (${BadmiLocationHelper.formatDistanceKm(linkedCourt.distanceKm)})"
                        } else match.courtName,
                        fontSize = 12.sp,
                        color = BadmiTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 4: Avatars + Fee + Action Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy((-8).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    members.take(4).forEach { m ->
                        BadmiUserAvatar(
                            name = m.name,
                            avatarUri = m.avatarUri,
                            size = 28.dp,
                            isHost = m.isHost
                        )
                    }
                    if (!match.isFull) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(BadmiSurface, CircleShape)
                                .border(1.dp, BadmiPrimary.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BadmiPrimary)
                        }
                    }
                }
                Column {
                    Text(
                        text = "${formatCurrency(match.feePerPlayer)}/bạn",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )
                }
            }

            if (joined) {
                BadmiCompactButton(
                    text = "Vào phòng",
                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = onClick,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                )
            } else {
                BadmiCompactOutlinedButton(
                    text = "Xem & Ghép",
                    onClick = onClick,
                    borderColor = BadmiPrimary.copy(alpha = 0.45f),
                    contentColor = BadmiPrimaryText,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}
