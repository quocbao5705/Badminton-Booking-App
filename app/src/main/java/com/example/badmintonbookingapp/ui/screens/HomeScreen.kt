package com.example.badmintonbookingapp.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
    onNavigateToNotifications: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSearchResults: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToVouchers: () -> Unit,
    onNavigateToManagerDashboard: () -> Unit = {}
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val categories = listOf("Tất cả", "Gần bạn", "Sân thảm BWF", "Có HLV", "Mở 24/7", "Giá tốt")
    val user = BadmiData.sampleUser
    val userLocation = BadmiData.userLocation
    val isOnline by rememberIsNetworkAvailable()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Always refresh: uses real GPS if granted, or safely falls back to default TP.HCM (10.7769, 106.7009)
        BadmiData.refreshUserLocation(context)
    }

    // Request real GPS once on entering Home if permission isn't granted yet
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

        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(BadmiPrimaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "B",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = BadmiTextAccent
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Chào ${user.name} 👋",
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

        if (user.isManager) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                BadmiCard(onClick = onNavigateToManagerDashboard) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = BadmiPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Quầy Quản lý Sân & Check-in QR", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                                Text("Soát vé khách, duyệt CK, quản lý sân & đơn hàng", fontSize = 11.sp, color = BadmiTextSecondary)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = BadmiPrimary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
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
                onFilterClick = onNavigateToSearch
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Hero Banner Promo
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
                    onNavigateToCourtDetail(nearestId)
                }
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.74f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                BadmiBadge(
                    text = "Ưu đãi tuần này",
                    containerColor = Color.White.copy(alpha = 0.22f),
                    contentColor = BadmiTextWhite
                )
                Column {
                    Text(
                        text = "Đặt sân nhanh chỉ 3 chạm",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextWhite
                    )
                    Text(
                        text = "Nhập mã TANTHU30K giảm 30K đơn đầu",
                        fontSize = 12.sp,
                        color = BadmiTextWhite.copy(alpha = 0.9f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = Color.White,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Đặt sân gần nhất →",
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

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Action Shortcuts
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
                icon = Icons.Default.Groups,
                label = "Ghép trận",
                bgColor = BadmiMintSoft,
                iconColor = BadmiTextAccent,
                onClick = onNavigateToMatches
            )
            QuickActionItem(
                icon = Icons.Default.ShoppingBag,
                label = "Cửa hàng",
                bgColor = BadmiOrangeLight,
                iconColor = BadmiOrange,
                onClick = onNavigateToShop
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

        Spacer(modifier = Modifier.height(24.dp))

        // Section: Sân nổi bật gần bạn (sorted by real GPS distance!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sân gần vị trí của bạn",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Text(
                text = "Xem tất cả",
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
                    "Sân thảm BWF" -> court.surfaceType.contains("BWF", ignoreCase = true)
                    "Gần bạn" -> court.distanceKm <= 5.0
                    "Có HLV" -> court.hasCoach || court.amenities.any { it.contains("HLV", ignoreCase = true) }
                    "Giá tốt" -> court.pricePerHour <= 120000
                    "Mở 24/7" -> court.openingHours.contains("23:") || court.openingHours.contains("24:")
                    else -> true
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
                            text = "Không tìm thấy sân phù hợp",
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Hãy thử từ khóa khác hoặc đặt lại bộ lọc",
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
                filteredCourts.take(4).forEach { court ->
                    CourtSummaryCard(
                        court = court,
                        onClick = { onNavigateToCourtDetail(court.id) },
                        onBookClick = { onNavigateToBookingSlot(court.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Section: Trận đấu đang tìm người
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Trận đấu đang tìm người",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Text(
                text = "Tạo trận",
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
            BadmiData.getAvailableMatches().take(2).forEach { match ->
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
    BadmiCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BadmiPrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                BadmiResImage(
                    resName = court.imageRes,
                    contentDescription = court.name,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = BadmiPrimaryDark.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(bottomStart = 8.dp),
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

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = court.address,
                    fontSize = 12.sp,
                    color = BadmiTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatCurrency(court.pricePerHour)}/giờ",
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
                            text = "Đặt ngay",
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
    val currentUserId = BadmiData.sampleUser.id
    val joined = match.isJoinedBy(currentUserId)

    BadmiCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BadmiBadge(text = match.skillLevel)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (joined) {
                    BadmiBadge(
                        text = "Đã tham gia",
                        containerColor = BadmiPrimaryLight,
                        contentColor = BadmiTextAccent
                    )
                }
                Surface(
                    color = BadmiMintSoft,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${match.currentPlayers}/${match.maxPlayers} người",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BadmiTextAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = match.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = BadmiTextPrimary
        )

        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = BadmiTextMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = match.courtName,
                fontSize = 12.sp,
                color = BadmiTextSecondary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                tint = BadmiTextMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "${match.date} • ${match.time}",
                fontSize = 12.sp,
                color = BadmiTextSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = BadmiBorderLight)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatCurrency(match.feePerPlayer)} / người",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiPrimary
            )
            Text(
                text = "Xem chi tiết →",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = BadmiPrimary
            )
        }
    }
}
