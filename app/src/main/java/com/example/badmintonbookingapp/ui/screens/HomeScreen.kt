package com.example.badmintonbookingapp.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
            .padding(bottom = 90.dp)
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

            val unreadCount = BadmiData.getUnreadNotificationCount()
            IconButton(
                onClick = onNavigateToNotifications,
                modifier = Modifier
                    .size(42.dp)
                    .background(BadmiSurface, CircleShape)
                    .border(1.dp, BadmiBorderLight, CircleShape)
                    .clip(CircleShape)
            ) {
                if (unreadCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge(containerColor = BadmiDanger) {
                                Text("$unreadCount", color = Color.White, fontSize = 10.sp)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Thông báo",
                            tint = BadmiTextPrimary
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Thông báo",
                        tint = BadmiTextPrimary
                    )
                }
            }
        }

        // Search Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            BadmiSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Tìm 10 sân đối tác, quận (Bình Thạnh, Q1, Gò Vấp)...",
                onFilterClick = onNavigateToSearch
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(145.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(BadmiPrimaryDark, BadmiPrimary, BadmiMint)
                    )
                )
                .clickable {
                    val nearestId = BadmiData.getSortedCourts().firstOrNull()?.id ?: "court_1"
                    onNavigateToBookingSlot(nearestId)
                }
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.76f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                BadmiBadge(
                    text = "5 Sân Đối tác chính thức",
                    containerColor = Color.White.copy(alpha = 0.22f),
                    contentColor = BadmiTextWhite
                )
                Column {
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
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = Color.White,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Xem khung giờ trống ngay →",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimaryDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.SportsTennis,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val upcomingBooking = if (BadmiData.isLoggedIn) {
            BadmiData.sampleBookings.firstOrNull { it.status == "Sắp tới" }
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            Text(
                                text = "Lịch sắp ra sân • ${upcomingBooking.date}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BadmiPrimary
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
                                text = "${upcomingBooking.timeSlot} • ${upcomingBooking.courtNumber}",
                                fontSize = 12.sp,
                                color = BadmiTextSecondary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (linkedCourt != null) {
                            IconButton(
                                onClick = {
                                    BadmiLocationHelper.openGoogleMapsDirections(
                                        context,
                                        linkedCourt.latitude,
                                        linkedCourt.longitude,
                                        linkedCourt.name
                                    )
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(BadmiSurfaceVariant, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Directions,
                                    contentDescription = "Chỉ đường",
                                    tint = BadmiTextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            color = BadmiPrimary,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.clickable { onNavigateToBookingDetail(upcomingBooking.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Vé QR",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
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
            Text(
                text = "Xem tất cả (${BadmiData.sampleCourts.size})",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = BadmiPrimary,
                modifier = Modifier.clickable { onNavigateToSearchResults() }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val selectedCategory = categories.getOrElse(selectedCategoryIndex) { "Tất cả" }
        val filteredCourts = BadmiData.sampleCourts
            .filter { court ->
                val matchesSearch = searchQuery.isBlank() ||
                    court.name.contains(searchQuery, ignoreCase = true) ||
                    court.address.contains(searchQuery, ignoreCase = true) ||
                    court.district.contains(searchQuery, ignoreCase = true)
                val matchesCategory = when (selectedCategory) {
                    "Tất cả" -> true
                    "Còn trống tối nay" -> BadmiData.repository.hasAvailableEveningSlotToday(court)
                    "Có thuê vợt/giày" -> court.services.any { it.isAvailable && it.category == "Cho thuê" }
                    "Giá tốt" -> court.pricePerHour <= 105000
                    else -> court.district.equals(selectedCategory, ignoreCase = true)
                }
                matchesSearch && matchesCategory
            }
            .sortedBy { it.distanceKm }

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
                        TextButton(onClick = {
                            searchQuery = ""
                            selectedCategoryIndex = 0
                        }) {
                            Text("Hiển thị tất cả sân", color = BadmiPrimary, fontWeight = FontWeight.Bold)
                        }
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
            Text(
                text = "+ Tạo kèo",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = BadmiPrimary,
                modifier = Modifier.clickable { onNavigateToCreateMatch() }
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(bgColor, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = BadmiTextPrimary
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))
                            )
                        )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = BadmiStar,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${court.rating}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BadmiBadge(
                        text = if (openHoursToday > 0) "Còn $openHoursToday giờ trống hôm nay" else "Kín lịch hôm nay",
                        containerColor = if (openHoursToday > 0) BadmiMintSoft else BadmiDangerLight,
                        contentColor = if (openHoursToday > 0) BadmiTextAccent else BadmiDanger
                    )
                    if (court.offPeakDiscountPercent > 0) {
                        BadmiBadge(
                            text = "-${court.offPeakDiscountPercent}% giờ trưa",
                            containerColor = BadmiOrangeLight,
                            contentColor = BadmiOrange
                        )
                    } else if (activeServiceCount > 0) {
                        BadmiBadge(
                            text = "$activeServiceCount dịch vụ tại sân",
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
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )

                    Surface(
                        color = BadmiPrimaryLight,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { onBookClick() }
                    ) {
                        Text(
                            text = "Chọn giờ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadmiPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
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
    val currentUser = BadmiData.sampleUser
    val joined = match.isJoinedBy(currentUser.id)
    val skillMatched = BadmiData.isSkillCompatible(currentUser.skillLevel, match.skillLevel)
    val linkedCourt = BadmiData.sampleCourts.find { it.id == match.courtId || it.name.equals(match.courtName, true) }
    val members = BadmiData.getMatchMembers(match)
    val fillRatio = (match.currentPlayers.toFloat() / match.maxPlayers.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    val stripeColor = when {
        match.status == "Đã hủy" -> BadmiDanger
        match.isFull -> BadmiOrange
        match.hasVerifiedCourtBooking -> BadmiPrimary
        skillMatched -> BadmiBlue
        else -> BadmiMint
    }

    BadmiCard(
        onClick = onClick,
        accentBorderColor = stripeColor
    ) {
        // Tier 1: Title + Single Clean Slot Status Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = match.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = match.skillLevel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BadmiTextAccent
                    )
                    Text("•", fontSize = 11.sp, color = BadmiTextMuted)
                    Text(
                        text = match.format,
                        fontSize = 11.sp,
                        color = BadmiTextSecondary
                    )
                    if (match.hasVerifiedCourtBooking) {
                        Surface(
                            color = BadmiMintSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "✓ Đã đặt sân",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BadmiPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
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
                        match.isFull -> "Đã đủ ${match.maxPlayers}/${match.maxPlayers}"
                        else -> "Còn ${match.availableSlots} chỗ"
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

        Spacer(modifier = Modifier.height(10.dp))

        // Progress bar for visual fill status
        LinearProgressIndicator(
            progress = { fillRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = stripeColor,
            trackColor = BadmiSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Tier 2: Time & Court Info (Clean 2-row layout)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = BadmiPrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${match.date}  •  ${match.time}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = BadmiTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = BadmiTextMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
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

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = BadmiBorderLight)
        Spacer(modifier = Modifier.height(10.dp))

        // Tier 3: Overlapping Member Avatars + Fee + Action Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.height(30.dp)) {
                    members.take(4).forEachIndexed { idx, m ->
                        BadmiUserAvatar(
                            name = m.name,
                            avatarUri = m.avatarUri,
                            size = 28.dp,
                            isHost = m.isHost,
                            modifier = Modifier.offset(x = (idx * 20).dp)
                        )
                    }
                    if (!match.isFull) {
                        val nextIdx = members.take(4).size
                        Box(
                            modifier = Modifier
                                .offset(x = (nextIdx * 20).dp)
                                .size(28.dp)
                                .background(BadmiSurfaceVariant, CircleShape)
                                .border(1.dp, BadmiBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadmiPrimary)
                        }
                    }
                }
                val avatarsSpan = (members.take(4).size + if (!match.isFull) 1 else 0)
                Spacer(modifier = Modifier.width(((avatarsSpan * 20) + 14).dp))
                Column {
                    Text(
                        text = formatCurrency(match.feePerPlayer),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )
                    Text(
                        text = "/ người",
                        fontSize = 10.sp,
                        color = BadmiTextMuted
                    )
                }
            }

            Surface(
                color = BadmiPrimaryLight,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.border(1.dp, BadmiPrimary.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            ) {
                Text(
                    text = if (joined) "Vào phòng →" else "Xem & Ghép",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
