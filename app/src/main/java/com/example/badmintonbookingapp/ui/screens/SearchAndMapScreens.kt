package com.example.badmintonbookingapp.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.RectF
import android.location.LocationManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.model.Court
import com.example.badmintonbookingapp.model.CourtFilterCriteria
import com.example.badmintonbookingapp.model.CourtServiceItem
import com.example.badmintonbookingapp.model.CourtSortOption
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.BadmiLocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Composable
fun SearchFilterScreen(
    onBackClick: () -> Unit,
    onApplyFilter: () -> Unit
) {
    val existing = BadmiData.currentCourtFilter
    var query by remember { mutableStateOf(existing.query) }
    var selectedDistrict by remember { mutableStateOf(existing.district) }
    var distanceKm by remember { mutableFloatStateOf(existing.maxDistanceKm.toFloat().coerceIn(1f, 25f)) }
    var pricePerHour by remember { mutableFloatStateOf(existing.maxPrice.toFloat().coerceIn(80000f, 300000f)) }
    var selectedSurface by remember { mutableStateOf(existing.surfaceType) }
    var availableTonightOnly by remember { mutableStateOf(existing.availableTonightOnly) }
    var hasRentalServiceOnly by remember { mutableStateOf(existing.hasRentalServiceOnly) }
    val amenities = listOf("Bãi đỗ ô tô", "Máy lạnh", "Tắm nóng lạnh", "Căng vợt", "Wifi", "HLV hướng dẫn")
    var selectedAmenities by remember { mutableStateOf(existing.requiredAmenities) }

    val previewCriteria = CourtFilterCriteria(
        query = query,
        district = selectedDistrict,
        maxPrice = pricePerHour.toInt(),
        maxDistanceKm = distanceKm.toDouble(),
        surfaceType = selectedSurface,
        requiredAmenities = selectedAmenities,
        availableTonightOnly = availableTonightOnly,
        hasRentalServiceOnly = hasRentalServiceOnly,
        sortBy = existing.sortBy,
    )
    val matchingCount = BadmiData.searchCourts(previewCriteria).size

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = "Bộ lọc chuyên sâu cầu lông",
                subtitle = "Tìm sân còn giờ trống, đúng mặt sân & tiện ích",
                onBackClick = onBackClick,
                actions = {
                    BadmiCompactOutlinedButton(
                        text = "Đặt lại",
                        onClick = {
                            query = ""
                            selectedDistrict = "Tất cả"
                            distanceKm = 25f
                            pricePerHour = 300000f
                            selectedSurface = "Tất cả"
                            availableTonightOnly = false
                            hasRentalServiceOnly = false
                            selectedAmenities = emptySet()
                        },
                        borderColor = BadmiPrimary.copy(alpha = 0.35f),
                        contentColor = BadmiPrimaryText,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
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
                        text = "Xem kết quả ($matchingCount sân đối tác phù hợp)",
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
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Keyword Search + Live Autocomplete Suggestions
            BadmiCard {
                Text("Từ khóa sân hoặc dụng cụ", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                BadmiSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Tên sân, quận, thuê vợt, giày..."
                )
                Spacer(modifier = Modifier.height(8.dp))
                val filterHints = remember(query) { BadmiData.getSearchSuggestions(query) }
                if (filterHints.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filterHints.forEach { hint ->
                            BadmiChip(
                                text = hint,
                                isSelected = query.equals(hint, ignoreCase = true),
                                icon = Icons.Default.Search,
                                onClick = { query = hint }
                            )
                        }
                    }
                }
            }
            // Smart availability & in-venue gear switches
            BadmiCard {
                Text("Tiêu chí nhanh (Hơn Google Maps)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Còn sân trống tối nay (17:00 – 22:00)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = BadmiTextPrimary)
                        Text("Chỉ hiện cụm sân còn ít nhất 1 khung giờ trống tối nay", fontSize = 11.sp, color = BadmiTextSecondary)
                    }
                    Switch(
                        checked = availableTonightOnly,
                        onCheckedChange = { availableTonightOnly = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = BadmiPrimary)
                    )
                }
                HorizontalDivider(color = BadmiBorderLight, modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Có quầy cho thuê vợt / giày / bán cầu", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = BadmiTextPrimary)
                        Text("Tiện lợi cho người đi làm không mang sẵn dụng cụ", fontSize = 11.sp, color = BadmiTextSecondary)
                    }
                    Switch(
                        checked = hasRentalServiceOnly,
                        onCheckedChange = { hasRentalServiceOnly = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = BadmiPrimary)
                    )
                }
            }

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
                    listOf("Tất cả", "Bình Thạnh", "Quận 1", "Gò Vấp", "Tân Bình", "Phú Nhuận", "Quận 7", "Thủ Đức").forEach { dist ->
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
                    Text("Mức giá cơ bản tối đa", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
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
    val searchSuggestions = remember(searchQuery) { BadmiData.getSearchSuggestions(searchQuery) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = "Danh sách Sân Đối tác",
                subtitle = "Tìm thấy ${results.size} cụm sân quanh bạn",
                onBackClick = onBackClick,
                actions = {
                    BadmiTactileIconButton(
                        icon = Icons.Default.Map,
                        contentDescription = "Bản đồ",
                        onClick = onNavigateToMap,
                        size = 38.dp,
                        iconSize = 19.dp,
                        containerColor = BadmiPrimaryLight,
                        contentColor = BadmiPrimary,
                        borderColor = BadmiPrimary.copy(alpha = 0.25f),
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
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BadmiSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Tìm tên sân, quận, thuê vợt/giày...",
                    onFilterClick = onNavigateToFilter
                )
                if (searchSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        searchSuggestions.forEach { hint ->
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
                        text = "Thử nới lỏng khoảng cách, mức giá hoặc tắt lọc giờ tối.",
                        fontSize = 13.sp,
                        color = BadmiTextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    BadmiOutlinedButton(
                        text = "Đặt lại tất cả bộ lọc",
                        onClick = {
                            searchQuery = ""
                            sortOption = CourtSortOption.DISTANCE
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

private fun isSystemLocationEnabled(context: Context): Boolean {
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)
}

private data class OsrmRouteResult(
    val points: List<Point>,
    val distanceKm: Double,
    val durationMinutes: Int
)

private data class HcmPlacePreset(
    val label: String,
    val lat: Double,
    val lng: Double
)

private val hcmPlacePresets = listOf(
    HcmPlacePreset("Landmark 81", 10.7950, 106.7218),
    HcmPlacePreset("Chợ Bến Thành", 10.7725, 106.6980),
    HcmPlacePreset("ĐH Bách Khoa", 10.7721, 106.6579),
    HcmPlacePreset("Emart Gò Vấp", 10.8226, 106.6929)
)

private suspend fun fetchOsrmRoute(
    fromLat: Double,
    fromLng: Double,
    toLat: Double,
    toLng: Double
): OsrmRouteResult? = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL(
            "https://router.project-osrm.org/route/v1/driving/" +
                "$fromLng,$fromLat;$toLng,$toLat?overview=full&geometries=geojson"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("User-Agent", "BadmiSpot-Android/1.0")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(body)
        val routes = json.optJSONArray("routes") ?: return@runCatching null
        if (routes.length() == 0) return@runCatching null
        val first = routes.getJSONObject(0)
        val distanceKm = first.optDouble("distance", 0.0) / 1000.0
        val durationMin = (first.optDouble("duration", 0.0) / 60.0).toInt().coerceAtLeast(1)
        val coords = first.getJSONObject("geometry").getJSONArray("coordinates")
        val pts = buildList {
            for (i in 0 until coords.length()) {
                val pair = coords.getJSONArray(i)
                add(Point.fromLngLat(pair.getDouble(0), pair.getDouble(1)))
            }
        }
        OsrmRouteResult(pts, distanceKm, durationMin)
    }.getOrNull()
}

private suspend fun searchHcmPlaceNominatim(query: String): HcmPlacePreset? = withContext(Dispatchers.IO) {
    val clean = query.trim()
    if (clean.isBlank()) return@withContext null
    runCatching {
        val encoded = URLEncoder.encode("$clean, Ho Chi Minh City, Vietnam", "UTF-8")
        val url = URL("https://nominatim.openstreetmap.org/search?format=json&q=$encoded&limit=1")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("User-Agent", "BadmiSpot-Android/1.0")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val arr = JSONArray(body)
        if (arr.length() == 0) return@runCatching null
        val obj = arr.getJSONObject(0)
        HcmPlacePreset(
            label = clean,
            lat = obj.getDouble("lat"),
            lng = obj.getDouble("lon")
        )
    }.getOrNull()
}

private fun buildCourtFeatures(courts: List<Court>, selectedId: String): FeatureCollection {
    val features = courts.map { c ->
        Feature.fromGeometry(Point.fromLngLat(c.longitude, c.latitude)).apply {
            addStringProperty("id", c.id)
            addStringProperty("name", c.name)
            addBooleanProperty("selected", c.id == selectedId)
        }
    }
    return FeatureCollection.fromFeatures(features)
}

@Composable
fun CourtMapScreen(
    onBackClick: (() -> Unit)? = null,
    onNavigateToFilter: () -> Unit = {},
    onNavigateToCourtDetail: (String) -> Unit,
    onNavigateToBookingSlot: (String) -> Unit = onNavigateToCourtDetail
) {
    val allCourts = BadmiData.sampleCourts
    val userLoc = BadmiData.userLocation
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    if (allCourts.isEmpty()) {
        EmptyStateView("Chưa có dữ liệu sân", "Hệ thống đang tải danh sách sân đối tác.")
        return
    }

    val activeFilter = BadmiData.currentCourtFilter
    val districts = listOf("Tất cả", "Bình Thạnh", "Quận 1", "Gò Vấp", "Tân Bình", "Quận 7", "Phú Nhuận", "Thủ Đức")
    var selectedDistrict by remember(activeFilter.district) { mutableStateOf(activeFilter.district) }
    var placeSearchQuery by remember { mutableStateOf("") }
    var activePlaceLabel by remember { mutableStateOf<String?>(null) }
    val baseFiltered = BadmiData.searchCourts(
        activeFilter.copy(district = selectedDistrict, query = "")
    )
    val filteredCourts = remember(baseFiltered, allCourts, selectedDistrict) {
        if (baseFiltered.isNotEmpty()) baseFiltered
        else if (selectedDistrict == "Tất cả") allCourts.sortedBy { it.distanceKm }
        else allCourts.filter { it.district.equals(selectedDistrict, ignoreCase = true) }.sortedBy { it.distanceKm }
    }

    var selectedCourtId by remember {
        mutableStateOf(allCourts.minByOrNull { it.distanceKm }?.id ?: allCourts.first().id)
    }
    var gpsProviderEnabled by remember { mutableStateOf(isSystemLocationEnabled(context)) }
    var shouldAnimateToFreshGps by remember { mutableStateOf(false) }
    var hasLocationPermission by remember { mutableStateOf(BadmiLocationHelper.hasLocationPermission(context)) }
    var routeSummary by remember { mutableStateOf<OsrmRouteResult?>(null) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    LaunchedEffect(userLoc.latitude, userLoc.longitude) {
        if (shouldAnimateToFreshGps) {
            shouldAnimateToFreshGps = false
            mapLibreMap?.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(userLoc.latitude, userLoc.longitude),
                    14.2
                )
            )
        }
    }
    var mapStyleLoaded by remember { mutableStateOf(false) }
    val carouselState = rememberLazyListState()

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        hasLocationPermission = granted || BadmiLocationHelper.hasLocationPermission(context)
        gpsProviderEnabled = isSystemLocationEnabled(context)
        BadmiData.refreshUserLocation(context)
    }

    LaunchedEffect(Unit) {
        hasLocationPermission = BadmiLocationHelper.hasLocationPermission(context)
        gpsProviderEnabled = isSystemLocationEnabled(context)
        if (!hasLocationPermission) {
            permLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            BadmiData.refreshUserLocation(context)
        }
    }

    val isDark = BadmiThemeState.isDark
    val styleUrl = remember(isDark) {
        if (isDark) "https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json"
        else "https://tiles.openfreemap.org/styles/liberty"
    }

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(mapLibreMap, styleUrl) {
        val map = mapLibreMap ?: return@LaunchedEffect
        mapStyleLoaded = false
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            style.addSource(GeoJsonSource("user-source", Feature.fromGeometry(Point.fromLngLat(userLoc.longitude, userLoc.latitude))))
            style.addSource(GeoJsonSource("route-source", FeatureCollection.fromFeatures(emptyArray())))
            style.addSource(GeoJsonSource("courts-source", buildCourtFeatures(filteredCourts, selectedCourtId)))

            style.addLayer(
                LineLayer("route-layer", "route-source").withProperties(
                    PropertyFactory.lineColor("#0F9D58"),
                    PropertyFactory.lineWidth(4.5f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            )

            style.addLayer(
                CircleLayer("user-pulse-layer", "user-source").withProperties(
                    PropertyFactory.circleRadius(12f),
                    PropertyFactory.circleColor("#2563EB"),
                    PropertyFactory.circleOpacity(0.22f)
                )
            )
            style.addLayer(
                CircleLayer("user-dot-layer", "user-source").withProperties(
                    PropertyFactory.circleRadius(6.5f),
                    PropertyFactory.circleColor("#2563EB"),
                    PropertyFactory.circleStrokeWidth(2.5f),
                    PropertyFactory.circleStrokeColor("#FFFFFF")
                )
            )

            style.addLayer(
                CircleLayer("courts-circle-layer", "courts-source").withProperties(
                    PropertyFactory.circleRadius(
                        Expression.switchCase(Expression.get("selected"), Expression.literal(11f), Expression.literal(8.5f))
                    ),
                    PropertyFactory.circleColor(
                        Expression.switchCase(Expression.get("selected"), Expression.literal("#EA580C"), Expression.literal("#0F9D58"))
                    ),
                    PropertyFactory.circleStrokeWidth(2.5f),
                    PropertyFactory.circleStrokeColor("#FFFFFF")
                )
            )

            style.addLayer(
                SymbolLayer("courts-label-layer", "courts-source").withProperties(
                    PropertyFactory.textField(Expression.get("name")),
                    PropertyFactory.textSize(11f),
                    PropertyFactory.textOffset(arrayOf(0f, 1.5f)),
                    PropertyFactory.textColor(if (isDark) "#F3F4F6" else "#111827"),
                    PropertyFactory.textHaloColor(if (isDark) "#111827" else "#FFFFFF"),
                    PropertyFactory.textHaloWidth(1.5f),
                    PropertyFactory.textAllowOverlap(false)
                )
            )

            mapStyleLoaded = true
        }
    }

    LaunchedEffect(mapStyleLoaded, userLoc.latitude, userLoc.longitude) {
        if (!mapStyleLoaded) return@LaunchedEffect
        mapLibreMap?.style?.getSourceAs<GeoJsonSource>("user-source")?.setGeoJson(
            Feature.fromGeometry(Point.fromLngLat(userLoc.longitude, userLoc.latitude))
        )
    }

    LaunchedEffect(mapStyleLoaded, filteredCourts, selectedCourtId) {
        if (!mapStyleLoaded) return@LaunchedEffect
        mapLibreMap?.style?.getSourceAs<GeoJsonSource>("courts-source")?.setGeoJson(
            buildCourtFeatures(filteredCourts, selectedCourtId)
        )
    }

    LaunchedEffect(mapStyleLoaded, selectedCourtId, userLoc.latitude, userLoc.longitude) {
        val court = allCourts.find { it.id == selectedCourtId } ?: return@LaunchedEffect
        val osrm = fetchOsrmRoute(userLoc.latitude, userLoc.longitude, court.latitude, court.longitude)
        routeSummary = osrm
        if (mapStyleLoaded) {
            val routeGeo = if (osrm != null && osrm.points.size >= 2) {
                FeatureCollection.fromFeature(Feature.fromGeometry(LineString.fromLngLats(osrm.points)))
            } else {
                FeatureCollection.fromFeature(
                    Feature.fromGeometry(
                        LineString.fromLngLats(
                            listOf(
                                Point.fromLngLat(userLoc.longitude, userLoc.latitude),
                                Point.fromLngLat(court.longitude, court.latitude)
                            )
                        )
                    )
                )
            }
            mapLibreMap?.style?.getSourceAs<GeoJsonSource>("route-source")?.setGeoJson(routeGeo)
        }
    }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Bản đồ ${allCourts.size} Sân Đối tác",
                subtitle = userLoc.statusLabel,
                showBack = onBackClick != null,
                onBackClick = onBackClick ?: {},
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        BadmiTactileIconButton(
                            icon = Icons.Default.Tune,
                            contentDescription = "Bộ lọc nâng cao",
                            onClick = onNavigateToFilter,
                            size = 38.dp,
                            iconSize = 18.dp,
                            containerColor = BadmiSurface,
                            contentColor = BadmiPrimary,
                            borderColor = BadmiBorder
                        )
                        BadmiTactileIconButton(
                            icon = Icons.Default.MyLocation,
                            contentDescription = "Định vị GPS",
                            onClick = {
                                gpsProviderEnabled = isSystemLocationEnabled(context)
                                if (BadmiLocationHelper.hasLocationPermission(context)) {
                                    shouldAnimateToFreshGps = true
                                    BadmiData.refreshUserLocation(context)
                                    mapLibreMap?.animateCamera(
                                        CameraUpdateFactory.newLatLngZoom(
                                            LatLng(userLoc.latitude, userLoc.longitude),
                                            13.8
                                        )
                                    )
                                } else {
                                    permLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            size = 38.dp,
                            iconSize = 18.dp,
                            containerColor = BadmiPrimaryLight,
                            contentColor = BadmiPrimary,
                            borderColor = BadmiPrimary.copy(alpha = 0.25f)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AndroidView(
                factory = {
                    mapView.getMapAsync { map ->
                        mapLibreMap = map
                        map.uiSettings.isCompassEnabled = true
                        map.uiSettings.isRotateGesturesEnabled = true
                        map.uiSettings.isTiltGesturesEnabled = true
                        val boundsBuilder = LatLngBounds.Builder()
                            .include(LatLng(userLoc.latitude, userLoc.longitude))
                        allCourts.forEach { boundsBuilder.include(LatLng(it.latitude, it.longitude)) }
                        map.moveCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 90))
                        map.addOnMapClickListener { point ->
                            val screenPoint = map.projection.toScreenLocation(point)
                            val hitBox = RectF(
                                screenPoint.x - 32f,
                                screenPoint.y - 32f,
                                screenPoint.x + 32f,
                                screenPoint.y + 32f
                            )
                            val hit = map.queryRenderedFeatures(hitBox, "courts-circle-layer")
                            val tappedId = hit.firstOrNull()?.getStringProperty("id")
                            if (!tappedId.isNullOrBlank()) {
                                selectedCourtId = tappedId
                                val idx = filteredCourts.indexOfFirst { it.id == tappedId }
                                if (idx >= 0) {
                                    scope.launch { carouselState.animateScrollToItem(idx) }
                                }
                                true
                            } else {
                                false
                            }
                        }
                    }
                    mapView
                },
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = BadmiSurface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .border(1.dp, BadmiBorderLight, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = BadmiPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        androidx.compose.foundation.text.BasicTextField(
                            value = placeSearchQuery,
                            onValueChange = { placeSearchQuery = it },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = BadmiTextPrimary,
                                fontSize = 13.sp
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    val q = placeSearchQuery.trim()
                                    if (q.isNotBlank()) {
                                        scope.launch {
                                            val found = searchHcmPlaceNominatim(q)
                                            if (found != null) {
                                                activePlaceLabel = found.label
                                                mapLibreMap?.animateCamera(
                                                    CameraUpdateFactory.newCameraPosition(
                                                        CameraPosition.Builder()
                                                            .target(LatLng(found.lat, found.lng))
                                                            .zoom(14.2)
                                                            .tilt(35.0)
                                                            .build()
                                                    )
                                                )
                                            } else {
                                                Toast.makeText(context, "Không tìm thấy địa điểm \"$q\" hoặc đang ngoại tuyến", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            ),
                            decorationBox = { inner ->
                                if (placeSearchQuery.isEmpty()) {
                                    Text(
                                        text = "Tìm địa điểm TP.HCM (Landmark 81, Bến Thành...)",
                                        fontSize = 12.sp,
                                        color = BadmiTextMuted
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp)
                        )
                        if (placeSearchQuery.isNotBlank()) {
                            BadmiTactileIconButton(
                                icon = Icons.Default.Close,
                                contentDescription = "Xóa",
                                onClick = {
                                    placeSearchQuery = ""
                                    activePlaceLabel = null
                                },
                                size = 28.dp,
                                iconSize = 14.dp,
                                containerColor = BadmiSurfaceVariant,
                                contentColor = BadmiTextSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    hcmPlacePresets.forEach { preset ->
                        val isActive = activePlaceLabel == preset.label
                        val pShape = RoundedCornerShape(14.dp)
                        Surface(
                            color = if (isActive) BadmiPrimaryDark else BadmiSurface.copy(alpha = 0.96f),
                            shape = pShape,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .clip(pShape)
                                .border(1.dp, if (isActive) BadmiMint else BadmiBorderLight, pShape)
                                .clickable {
                                    placeSearchQuery = preset.label
                                    activePlaceLabel = preset.label
                                    mapLibreMap?.animateCamera(
                                        CameraUpdateFactory.newCameraPosition(
                                            CameraPosition.Builder()
                                                .target(LatLng(preset.lat, preset.lng))
                                                .zoom(14.2)
                                                .tilt(35.0)
                                                .build()
                                        )
                                    )
                                }
                        ) {
                            Text(
                                text = preset.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isActive) Color.White else BadmiTextPrimary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (!hasLocationPermission || !gpsProviderEnabled) {
                    Surface(
                        color = BadmiSurface.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .border(1.dp, BadmiPrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationSearching,
                                    contentDescription = null,
                                    tint = BadmiPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (!hasLocationPermission) {
                                        "Cấp quyền vị trí để tìm sân gần bạn nhất"
                                    } else {
                                        "Bật GPS điện thoại để định vị chính xác"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BadmiTextPrimary
                                )
                            }
                            TextButton(
                                onClick = {
                                    if (!hasLocationPermission) {
                                        permLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (!hasLocationPermission) "Cấp quyền" else "Bật GPS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BadmiPrimary
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    districts.forEach { dist ->
                        val count = if (dist == "Tất cả") allCourts.size
                        else allCourts.count { it.district.equals(dist, ignoreCase = true) }
                        val isSel = selectedDistrict == dist
                        BadmiChip(
                            text = "$dist ($count)",
                            isSelected = isSel,
                            onClick = {
                                selectedDistrict = dist
                                val nextList = if (dist == "Tất cả") allCourts
                                else allCourts.filter { it.district.equals(dist, ignoreCase = true) }
                                nextList.minByOrNull { it.distanceKm }?.let { first ->
                                    selectedCourtId = first.id
                                    mapLibreMap?.animateCamera(
                                        CameraUpdateFactory.newLatLngZoom(
                                            LatLng(first.latitude, first.longitude),
                                            13.5
                                        )
                                    )
                                }
                                scope.launch { carouselState.animateScrollToItem(0) }
                            }
                        )
                    }
                }
            }

            routeSummary?.let { osrm ->
                Surface(
                    color = BadmiSurface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 162.dp)
                        .border(1.dp, BadmiPrimary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TwoWheeler,
                            contentDescription = null,
                            tint = BadmiPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "~${osrm.durationMinutes} phút (${String.format("%.1f", osrm.distanceKm)} km đường đi)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadmiTextPrimary
                        )
                    }
                }
            }

            BadmiTactileIconButton(
                icon = Icons.Default.MyLocation,
                contentDescription = "Vị trí của tôi",
                onClick = {
                    gpsProviderEnabled = isSystemLocationEnabled(context)
                    if (BadmiLocationHelper.hasLocationPermission(context)) {
                        shouldAnimateToFreshGps = true
                        BadmiData.refreshUserLocation(context)
                        mapLibreMap?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(userLoc.latitude, userLoc.longitude),
                                14.0
                            )
                        )
                    } else {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                size = 44.dp,
                iconSize = 20.dp,
                containerColor = BadmiSurface,
                contentColor = BadmiPrimary,
                borderColor = BadmiBorder,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 166.dp)
            )

            LazyRow(
                state = carouselState,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredCourts, key = { it.id }) { court ->
                    val isSelected = court.id == selectedCourtId
                    val openHours = BadmiData.countOpenHourWindowsToday(court)
                    Box(modifier = Modifier.width(336.dp)) {
                        BadmiCard(
                            isSelected = isSelected,
                            onClick = {
                                selectedCourtId = court.id
                                mapLibreMap?.animateCamera(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(LatLng(court.latitude, court.longitude))
                                            .zoom(14.5)
                                            .tilt(30.0)
                                            .build()
                                    )
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, BadmiBorderLight, RoundedCornerShape(12.dp))
                                ) {
                                    BadmiResImage(
                                        resName = court.imageRes,
                                        contentDescription = court.name,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        color = BadmiPrimaryDark.copy(alpha = 0.9f),
                                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                                        modifier = Modifier.align(Alignment.TopStart)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = BadmiStar,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "${court.rating}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    val isLateNight = openHours == 0 && remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) } >= 21
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BadmiBadge(text = "${court.district} • ${BadmiLocationHelper.formatDistanceKm(court.distanceKm)}")
                                        BadmiBadge(
                                            text = when {
                                                openHours > 0 -> "Trống ${openHours}h"
                                                isLateNight -> "Đặt mai"
                                                else -> "Kín lịch"
                                            },
                                            containerColor = if (openHours > 0) BadmiMintSoft else if (isLateNight) BadmiPrimaryLight else BadmiDangerLight,
                                            contentColor = if (openHours > 0) BadmiTextAccent else if (isLateNight) BadmiPrimary else BadmiDanger
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = court.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = BadmiTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Từ ${formatCurrency(court.pricePerHour)}/h • ${court.totalCourts} sân",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BadmiPrimary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BadmiCompactButton(
                                            text = "Đặt sân",
                                            onClick = { onNavigateToBookingSlot(court.id) },
                                            cornerRadius = 10.dp,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                        BadmiCompactOutlinedButton(
                                            text = "Chỉ đường",
                                            onClick = {
                                                BadmiLocationHelper.openGoogleMapsDirections(
                                                    context,
                                                    court.latitude,
                                                    court.longitude,
                                                    court.name
                                                )
                                            },
                                            borderColor = BadmiBorder,
                                            contentColor = BadmiPrimaryText,
                                            cornerRadius = 10.dp,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
                                        )
                                        BadmiCompactOutlinedButton(
                                            text = "Chi tiết",
                                            onClick = { onNavigateToCourtDetail(court.id) },
                                            borderColor = BadmiBorderLight,
                                            contentColor = BadmiTextSecondary,
                                            cornerRadius = 10.dp,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourtDetailScreen(
    courtId: String,
    onBackClick: () -> Unit,
    onBookSlotClick: () -> Unit,
    onRequireLogin: () -> Unit = {}
) {
    val court = BadmiData.sampleCourts.find { it.id == courtId } ?: BadmiData.sampleCourts.firstOrNull()
    if (court == null) {
        EmptyStateView("Không tìm thấy sân", "Cụm sân này hiện không tồn tại.")
        return
    }
    val reviews = BadmiData.getReviewsForCourt(court.id)
    val courtServices = court.services.filter { it.isAvailable }
    val openHoursToday = BadmiData.countOpenHourWindowsToday(court)
    val context = LocalContext.current
    var showReviewDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val gallery = remember(court.id, court.imageRes, court.galleryImages) {
        (listOf(court.imageRes) + court.galleryImages).filter { it.isNotBlank() }.distinct()
    }
    val pagerState = rememberPagerState(pageCount = { gallery.size.coerceAtLeast(1) })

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
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Giá sân (Sáng/Thường → Giờ vàng)", fontSize = 11.sp, color = BadmiTextSecondary)
                        Text(
                            text = "${formatCurrency(court.pricePerHour)} – ${formatCurrency(court.peakPricePerHour)}/h",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    BadmiCompactButton(
                        text = "Chọn giờ & Đặt sân",
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = onBookSlotClick,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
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
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .background(BadmiPrimaryDark)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    BadmiResImage(
                        resName = gallery.getOrElse(page) { court.imageRes },
                        contentDescription = court.name,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, Color.Black.copy(alpha = 0.4f))
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BadmiTactileIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        onClick = onBackClick,
                        size = 42.dp,
                        iconSize = 20.dp,
                        containerColor = BadmiSurface.copy(alpha = 0.92f),
                        contentColor = BadmiTextPrimary,
                        borderColor = Color.White.copy(alpha = 0.7f)
                    )

                    BadmiTactileIconButton(
                        icon = if (court.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Yêu thích",
                        onClick = {
                            if (BadmiData.isLoggedIn) {
                                BadmiData.toggleFavorite(court.id)
                            } else {
                                onRequireLogin()
                            }
                        },
                        size = 42.dp,
                        iconSize = 20.dp,
                        containerColor = BadmiSurface.copy(alpha = 0.92f),
                        contentColor = if (court.isFavorite) BadmiDanger else BadmiTextPrimary,
                        borderColor = Color.White.copy(alpha = 0.7f)
                    )
                }

                if (gallery.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(gallery.size) { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (pagerState.currentPage == index) Color.White
                                        else Color.White.copy(alpha = 0.45f)
                                    )
                            )
                        }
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
                    val isLateNight = openHoursToday == 0 && remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) } >= 21
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BadmiBadge(text = court.tag)
                        BadmiBadge(
                            text = when {
                                openHoursToday > 0 -> "Còn $openHoursToday giờ trống hôm nay"
                                isLateNight -> "Đặt trước lịch mai"
                                else -> "Kín lịch hôm nay"
                            },
                            containerColor = if (openHoursToday > 0) BadmiMintSoft else if (isLateNight) BadmiPrimaryLight else BadmiDangerLight,
                            contentColor = if (openHoursToday > 0) BadmiTextAccent else if (isLateNight) BadmiPrimary else BadmiDanger
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = BadmiStar, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${court.rating} (${court.reviewCount})",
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

                if (court.description.isNotBlank()) {
                    Text(
                        text = court.description,
                        fontSize = 13.sp,
                        color = BadmiTextSecondary,
                        lineHeight = 18.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${court.address} (${BadmiLocationHelper.formatDistanceKm(court.distanceKm)})",
                        fontSize = 13.sp,
                        color = BadmiTextSecondary
                    )
                }

                // Direct Phone Call & Google Maps Directions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BadmiOutlinedButton(
                        text = "Gọi chủ sân",
                        leadingIcon = Icons.Default.Call,
                        onClick = { BadmiLocationHelper.openPhoneDialer(context, court.phoneNumber) },
                        modifier = Modifier.weight(1f)
                    )
                    BadmiOutlinedButton(
                        text = "Chỉ đường Maps",
                        leadingIcon = Icons.Default.Navigation,
                        onClick = {
                            BadmiLocationHelper.openGoogleMapsDirections(context, court.latitude, court.longitude, court.name)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // 3-Tab Switcher: Tổng quan & Giá | Đồ thuê tại sân | Đánh giá
                val tabs = listOf(
                    "Tổng quan & Giá",
                    "Đồ thuê (${courtServices.size})",
                    "Đánh giá (${reviews.size})"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        BadmiChip(
                            text = label,
                            isSelected = selectedTab == idx,
                            onClick = { selectedTab = idx }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (court.offPeakDiscountPercent > 0) {
                            BadmiCard(accentBorderColor = BadmiOrange) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalOffer,
                                        contentDescription = null,
                                        tint = BadmiOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Ưu đãi giờ trưa (11:00–16:00): Giảm ${court.offPeakDiscountPercent}% trực tiếp trên giá sân",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BadmiTextPrimary
                                    )
                                }
                            }
                        }

                        // Bảng giá chi tiết của Sân Đối tác
                        BadmiCard {
                            Text("Bảng giá & Thông số sân", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                            Spacer(modifier = Modifier.height(8.dp))
                            val openStart = court.openingHours.substringBefore("-").trim().ifBlank { "06:00" }
                            InfoRow(label = "Sáng sớm ($openStart – 08:00)", value = "${formatCurrency((court.pricePerHour - 15000).coerceAtLeast(60000))}/h")
                            InfoRow(label = "Giờ tiêu chuẩn (08:00 – 17:00)", value = "${formatCurrency(court.pricePerHour)}/h")
                            InfoRow(label = "Giờ vàng tối (17:00 – 21:00)", value = "${formatCurrency(court.peakPricePerHour)}/h", isBold = true, valueColor = BadmiPrimary)
                            InfoRow(label = "Phụ thu Thứ 7 & Chủ Nhật", value = "+${formatCurrency(court.weekendExtra)}/h", valueColor = BadmiOrange)
                            HorizontalDivider(color = BadmiBorderLight, modifier = Modifier.padding(vertical = 6.dp))
                            InfoRow(label = "Quy mô & Mặt sân", value = "${court.totalCourts} sân • ${court.surfaceType}")
                            InfoRow(label = "Giờ mở cửa", value = court.openingHours)
                            InfoRow(label = "Ngân hàng VietQR", value = "${court.bankName} • ${court.bankAccount}")
                        }

                        Text("Tiện ích cụm sân", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BadmiTextPrimary)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            court.amenities.forEach { item ->
                                BadmiBadge(text = item, containerColor = BadmiSurfaceVariant, contentColor = BadmiTextPrimary)
                            }
                        }
                    }

                    1 -> {
                        if (courtServices.isEmpty()) {
                            BadmiCard {
                                Text(
                                    text = "Sân này hiện chưa mở bán/cho thuê dụng cụ trực tuyến.",
                                    fontSize = 13.sp,
                                    color = BadmiTextSecondary
                                )
                            }
                        } else {
                            Text(
                                text = "Do chủ sân cung cấp trực tiếp • Chọn mượn/mua kèm ngay ở bước xác nhận đặt sân",
                                fontSize = 12.sp,
                                color = BadmiTextSecondary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                courtServices.forEach { srv ->
                                    CourtServiceShowcaseRow(service = srv)
                                }
                            }
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Đánh giá từ người chơi (${reviews.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BadmiTextPrimary)
                            BadmiCompactOutlinedButton(
                                text = "Viết đánh giá",
                                leadingIcon = Icons.Default.Add,
                                onClick = {
                                    if (BadmiData.isLoggedIn) showReviewDialog = true
                                    else onRequireLogin()
                                },
                                borderColor = BadmiPrimary.copy(alpha = 0.4f),
                                contentColor = BadmiPrimaryText,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            )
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
                BadmiCompactButton(
                    text = "Gửi đánh giá",
                    enabled = comment.isNotBlank(),
                    onClick = {
                        if (comment.isNotBlank()) {
                            BadmiData.addCourtReview(court.id, starRating.toDouble(), comment)
                            showReviewDialog = false
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun CourtServiceShowcaseRow(service: CourtServiceItem) {
    BadmiCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BadmiResImage(
                resName = service.imageRes,
                contentDescription = service.name,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                BadmiBadge(
                    text = service.category,
                    containerColor = if (service.category == "Cho thuê") BadmiPrimaryLight else BadmiOrangeLight,
                    contentColor = if (service.category == "Cho thuê") BadmiPrimary else BadmiOrange
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(service.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
                if (service.subtitle.isNotBlank()) {
                    Text(service.subtitle, fontSize = 11.sp, color = BadmiTextSecondary)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatCurrency(service.price), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiPrimary)
                Text("/ ${service.unit}", fontSize = 10.sp, color = BadmiTextMuted)
            }
        }
    }
}
