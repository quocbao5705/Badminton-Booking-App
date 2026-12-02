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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.CourtSortOption
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiLocationHelper

@Composable
fun SearchFilterScreen(
    onBackClick: () -> Unit,
    onApplyFilter: () -> Unit
) {
    val existing = BadmiData.currentCourtFilter
    var selectedDistrict by remember { mutableStateOf(existing.district) }
    var distanceKm by remember { mutableFloatStateOf(existing.maxDistanceKm.toFloat().coerceIn(1f, 25f)) }
    var pricePerHour by remember { mutableFloatStateOf(existing.maxPrice.toFloat().coerceIn(80000f, 300000f)) }
    var selectedSurface by remember { mutableStateOf(existing.surfaceType) }
    val amenities = listOf("Bãi đỗ ô tô", "Máy lạnh", "Tắm nóng lạnh", "Căng vợt", "Wifi", "HLV hướng dẫn")
    var selectedAmenities by remember { mutableStateOf(existing.requiredAmenities) }

    val previewCriteria = CourtFilterCriteria(
        query = existing.query,
        district = selectedDistrict,
        maxPrice = pricePerHour.toInt(),
        maxDistanceKm = distanceKm.toDouble(),
        surfaceType = selectedSurface,
        requiredAmenities = selectedAmenities,
        sortBy = existing.sortBy,
    )
    val matchingCount = BadmiData.searchCourts(previewCriteria).size

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Tìm kiếm & Bộ lọc sân",
                subtitle = "Tùy biến theo nhu cầu của bạn",
                onBackClick = onBackClick,
                actions = {
                    TextButton(onClick = {
                        selectedDistrict = "Tất cả"
                        distanceKm = 25f
                        pricePerHour = 300000f
                        selectedSurface = "Tất cả"
                        selectedAmenities = emptySet()
                    }) {
                        Text("Đặt lại", color = BadmiPrimary, fontSize = 12.sp)
                    }
                }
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
                        text = "Áp dụng bộ lọc ($matchingCount sân phù hợp)",
                        onClick = {
                            BadmiData.updateCourtFilter(previewCriteria)
                            onApplyFilter()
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // District Selector
            BadmiCard {
                Text("Quận / Khu vực TP.HCM", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Tất cả", "Bình Thạnh", "Tân Bình", "Phú Nhuận", "Quận 7", "Thủ Đức").forEach { dist ->
                        BadmiChip(
                            text = dist,
                            isSelected = selectedDistrict == dist,
                            onClick = { selectedDistrict = dist }
                        )
                    }
                }
            }

            // Distance Slider
            BadmiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Khoảng cách tối đa", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                    Text("${distanceKm.toInt()} km", fontWeight = FontWeight.Bold, color = BadmiPrimary)
                }
                Slider(
                    value = distanceKm,
                    onValueChange = { distanceKm = it },
                    valueRange = 1f..25f,
                    colors = SliderDefaults.colors(
                        thumbColor = BadmiPrimary,
                        activeTrackColor = BadmiPrimary
                    )
                )
            }

            // Price Slider
            BadmiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mức giá tối đa", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                    Text("${formatCurrency(pricePerHour.toInt())}/h", fontWeight = FontWeight.Bold, color = BadmiPrimary)
                }
                Slider(
                    value = pricePerHour,
                    onValueChange = { pricePerHour = it },
                    valueRange = 80000f..300000f,
                    colors = SliderDefaults.colors(
                        thumbColor = BadmiPrimary,
                        activeTrackColor = BadmiPrimary
                    )
                )
            }

            // Surface type
            BadmiCard {
                Text("Loại mặt sân", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Tất cả", "Thảm BWF", "Sàn gỗ", "Thảm PVC").forEach { surface ->
                        BadmiChip(
                            text = surface,
                            isSelected = selectedSurface == surface,
                            onClick = { selectedSurface = surface }
                        )
                    }
                }
            }

            // Amenities checkboxes
            BadmiCard {
                Text("Tiện ích kèm theo", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                amenities.forEach { item ->
                    val isChecked = selectedAmenities.contains(item)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedAmenities = if (isChecked) selectedAmenities - item else selectedAmenities + item
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                selectedAmenities = if (checked) selectedAmenities + item else selectedAmenities - item
                            },
                            colors = CheckboxDefaults.colors(checkedColor = BadmiPrimary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = item, fontSize = 13.sp, color = BadmiTextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
fun SearchResultsScreen(
    onBackClick: () -> Unit,
    onNavigateToCourtDetail: (String) -> Unit,
    onNavigateToBookingSlot: (String) -> Unit,
    onNavigateToFilter: () -> Unit,
    onNavigateToMap: () -> Unit
) {
    val activeFilter = BadmiData.currentCourtFilter
    var searchQuery by remember(activeFilter.query) { mutableStateOf(activeFilter.query) }
    var sortOption by remember(activeFilter.sortBy) { mutableStateOf(activeFilter.sortBy) }

    val effectiveFilter = activeFilter.copy(query = searchQuery, sortBy = sortOption)
    val results = BadmiData.searchCourts(effectiveFilter)

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Kết quả tìm kiếm",
                subtitle = "Tìm thấy ${results.size} sân quanh bạn",
                onBackClick = onBackClick,
                actions = {
                    IconButton(onClick = onNavigateToMap) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = "Bản đồ",
                            tint = BadmiPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .padding(bottom = 16.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                BadmiSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Tìm tên sân, quận (vd: Bình Thạnh)...",
                    onFilterClick = onNavigateToFilter
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sorts = listOf(
                    CourtSortOption.DISTANCE to "Gần nhất",
                    CourtSortOption.RATING to "Đánh giá cao",
                    CourtSortOption.PRICE_LOW_TO_HIGH to "Giá tăng dần",
                    CourtSortOption.POPULARITY to "Phổ biến"
                )
                sorts.forEach { (opt, label) ->
                    BadmiChip(
                        text = label,
                        isSelected = sortOption == opt,
                        onClick = { sortOption = opt }
                    )
                }
            }

            if (results.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = BadmiPrimary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Không có sân nào khớp bộ lọc",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Thử nới lỏng khoảng cách, mức giá hoặc xóa từ khóa tìm kiếm.",
                        fontSize = 13.sp,
                        color = BadmiTextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    BadmiOutlinedButton(
                        text = "Đặt lại tất cả bộ lọc",
                        onClick = {
                            searchQuery = ""
                            BadmiData.updateCourtFilter(CourtFilterCriteria())
                        },
                        modifier = Modifier.fillMaxWidth(0.7f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    results.forEach { court ->
                        CourtSummaryCard(
                            court = court,
                            onClick = { onNavigateToCourtDetail(court.id) },
                            onBookClick = { onNavigateToBookingSlot(court.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CourtMapScreen(
    onBackClick: () -> Unit,
    onNavigateToCourtDetail: (String) -> Unit,
    onNavigateToBookingSlot: (String) -> Unit = onNavigateToCourtDetail
) {
    val courts = BadmiData.sampleCourts
    val userLoc = BadmiData.userLocation
    var selectedCourtId by remember { mutableStateOf(courts.minByOrNull { it.distanceKm }?.id ?: "court_1") }
    val selectedCourt = courts.find { it.id == selectedCourtId } ?: courts.first()
    val context = LocalContext.current

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> BadmiData.refreshUserLocation(context) }

    val allLats = courts.map { it.latitude } + userLoc.latitude
    val allLngs = courts.map { it.longitude } + userLoc.longitude
    val minLat = allLats.min()
    val maxLat = allLats.max().coerceAtLeast(minLat + 0.01)
    val minLng = allLngs.min()
    val maxLng = allLngs.max().coerceAtLeast(minLng + 0.01)

    val mapCanvasBg = if (BadmiThemeState.isDark) Color(0xFF111D18) else Color(0xFFE5EDE8)
    val mapRoadLine = if (BadmiThemeState.isDark) Color(0xFF1A2B24) else Color(0xFFD4E2D8)

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Định vị sân gần bạn",
                subtitle = userLoc.statusLabel,
                onBackClick = onBackClick,
                actions = {
                    IconButton(onClick = {
                        if (BadmiLocationHelper.hasLocationPermission(context)) {
                            BadmiData.refreshUserLocation(context)
                        } else {
                            permLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Cập nhật GPS",
                            tint = BadmiPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(mapCanvasBg)
                .padding(innerPadding)
        ) {
            val mapWidth = maxWidth
            val mapHeight = maxHeight

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceAround
            ) {
                repeat(6) {
                    HorizontalDivider(color = mapRoadLine, thickness = 6.dp)
                }
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                repeat(4) {
                    VerticalDivider(color = mapRoadLine, thickness = 6.dp)
                }
            }

            // Real GPS User Location Pin
            val userNormX = ((userLoc.longitude - minLng) / (maxLng - minLng)).toFloat().coerceIn(0f, 1f)
            val userNormY = (1f - ((userLoc.latitude - minLat) / (maxLat - minLat)).toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .offset(x = mapWidth * (0.10f + userNormX * 0.72f), y = mapHeight * (0.08f + userNormY * 0.48f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(BadmiBlue, CircleShape)
                            .border(3.dp, Color.White, CircleShape)
                    )
                    Surface(color = BadmiBlue, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = if (userLoc.isRealGps) "GPS của bạn" else "TP.HCM",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Interactive Court Pins positioned by real lat/lng
            courts.forEach { court ->
                val normX = ((court.longitude - minLng) / (maxLng - minLng)).toFloat().coerceIn(0f, 1f)
                val normY = (1f - ((court.latitude - minLat) / (maxLat - minLat)).toFloat()).coerceIn(0f, 1f)
                val pinX = mapWidth * (0.10f + normX * 0.72f)
                val pinY = mapHeight * (0.08f + normY * 0.48f)
                val isSelected = court.id == selectedCourt.id

                Column(
                    modifier = Modifier
                        .offset(x = pinX, y = pinY)
                        .clickable { selectedCourtId = court.id },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = if (isSelected) BadmiPrimary else BadmiSurface,
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = if (isSelected) 8.dp else 3.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            if (isSelected) BadmiMint else BadmiPrimary
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsTennis,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else BadmiPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = BadmiLocationHelper.formatDistanceKm(court.distanceKm),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else BadmiTextAccent
                            )
                        }
                    }
                    Surface(
                        color = if (isSelected) BadmiPrimaryDark else BadmiSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = court.district,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else BadmiTextPrimary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Bottom Selected Court Floating Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                BadmiCard(onClick = { onNavigateToCourtDetail(selectedCourt.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BadmiResImage(
                            resName = selectedCourt.imageRes,
                            contentDescription = selectedCourt.name,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            BadmiBadge(text = "${selectedCourt.district} • ${BadmiLocationHelper.formatDistanceKm(selectedCourt.distanceKm)}")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = selectedCourt.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = BadmiTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedCourt.address,
                                fontSize = 11.sp,
                                color = BadmiTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${formatCurrency(selectedCourt.pricePerHour)}/giờ",
                                fontWeight = FontWeight.Bold,
                                color = BadmiPrimary,
                                fontSize = 13.sp
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Button(
                                onClick = { onNavigateToBookingSlot(selectedCourt.id) },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Đặt sân", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    BadmiLocationHelper.openGoogleMapsDirections(
                                        context,
                                        selectedCourt.latitude,
                                        selectedCourt.longitude,
                                        selectedCourt.name
                                    )
                                },
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Chỉ đường", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourtDetailScreen(
    courtId: String,
    onBackClick: () -> Unit,
    onBookSlotClick: () -> Unit
) {
    val court = BadmiData.sampleCourts.find { it.id == courtId } ?: BadmiData.sampleCourts[0]
    val reviews = BadmiData.getReviewsForCourt(court.id)
    val context = LocalContext.current
    var showReviewDialog by remember { mutableStateOf(false) }

    Scaffold(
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
                        Text("Giá thuê sân", fontSize = 12.sp, color = BadmiTextSecondary)
                        Text(
                            text = "${formatCurrency(court.pricePerHour)}/h",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                    }

                    Button(
                        onClick = onBookSlotClick,
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Đặt sân ngay →", fontWeight = FontWeight.Bold)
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
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .background(BadmiPrimaryDark)
            ) {
                BadmiResImage(
                    resName = court.imageRes,
                    contentDescription = court.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, Color.Black.copy(alpha = 0.35f))
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }

                    IconButton(
                        onClick = { BadmiData.toggleFavorite(court.id) },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (court.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (court.isFavorite) BadmiDanger else Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadmiBadge(text = court.tag)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = BadmiStar, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${court.rating} (${court.reviewCount} đánh giá)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiTextPrimary
                        )
                    }
                }

                Text(
                    text = court.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${court.address} (${BadmiLocationHelper.formatDistanceKm(court.distanceKm)})",
                        fontSize = 13.sp,
                        color = BadmiTextSecondary
                    )
                }

                // Real-world quick actions: Direct Phone Call & Google Maps Directions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { BadmiLocationHelper.openPhoneDialer(context, court.phoneNumber) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gọi sân", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            BadmiLocationHelper.openGoogleMapsDirections(context, court.latitude, court.longitude, court.name)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chỉ đường Maps", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                HorizontalDivider(color = BadmiBorderLight)

                Text("Tiện ích tại sân", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BadmiTextPrimary)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    court.amenities.forEach { item ->
                        BadmiBadge(text = item, containerColor = BadmiSurfaceVariant, contentColor = BadmiTextPrimary)
                    }
                }

                BadmiCard {
                    Text("Thông số sân bãi", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow(label = "Quy mô", value = "${court.totalCourts} sân tiêu chuẩn")
                    InfoRow(label = "Chất liệu mặt sân", value = court.surfaceType)
                    InfoRow(label = "Giờ mở cửa", value = court.openingHours)
                    InfoRow(label = "Hotline sân", value = court.phoneNumber)
                    InfoRow(label = "Khoảng cách GPS", value = BadmiLocationHelper.formatDistanceKm(court.distanceKm))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Đánh giá từ người chơi (${reviews.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BadmiTextPrimary)
                    TextButton(onClick = { showReviewDialog = true }) {
                        Text("+ Viết đánh giá", color = BadmiPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                if (reviews.isEmpty()) {
                    BadmiCard {
                        Text(
                            text = "Chưa có nhận xét nào. Hãy là người đầu tiên đánh giá sân này!",
                            fontSize = 12.sp,
                            color = BadmiTextSecondary
                        )
                    }
                } else {
                    reviews.forEach { review ->
                        BadmiCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(review.authorName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = BadmiStar, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("${review.rating}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(review.comment, fontSize = 12.sp, color = BadmiTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(review.createdAt, fontSize = 10.sp, color = BadmiTextMuted)
                        }
                    }
                }
            }
        }
    }

    if (showReviewDialog) {
        var starRating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Đánh giá ${court.name}", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { s ->
                            IconButton(onClick = { starRating = s }) {
                                Icon(
                                    imageVector = if (s <= starRating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = null,
                                    tint = if (s <= starRating) BadmiStar else BadmiTextMuted
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Nhận xét của bạn") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (comment.isNotBlank()) {
                            BadmiData.addCourtReview(court.id, starRating.toDouble(), comment)
                            showReviewDialog = false
                        }
                    },
                    enabled = comment.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary)
                ) {
                    Text("Gửi đánh giá")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}
