package com.example.badmintonbookingapp.ui.navigation

import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.badmintonbookingapp.BuildConfig
import com.example.badmintonbookingapp.model.CancelPolicy
import com.example.badmintonbookingapp.model.PaymentPurpose
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.screens.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.ui.viewmodel.BadmiViewModel
import com.example.badmintonbookingapp.ui.viewmodel.LocalBadmiViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector? = null) {
    // 5 Bottom Nav Tabs (Pure Court Booking + GPS Map + Matchmaking)
    object Home : Screen("home", "Trang chủ", Icons.Default.Home)
    object CourtMap : Screen("court_map", "Bản đồ", Icons.Default.Map)
    object Bookings : Screen("bookings", "Lịch hẹn", Icons.Default.CalendarMonth)
    object Matches : Screen("matches", "Ghép trận", Icons.Default.Groups)
    object Profile : Screen("profile", "Cá nhân", Icons.Default.Person)

    // Booking Flow
    object CourtDetail : Screen("court_detail/{courtId}", "Chi tiết sân") {
        fun createRoute(courtId: String) = "court_detail/$courtId"
    }
    object CourtBookingSlot : Screen("court_booking_slot/{courtId}", "Chọn giờ đặt sân") {
        fun createRoute(courtId: String) = "court_booking_slot/$courtId"
    }
    object BookingSummary : Screen("booking_summary", "Xác nhận đặt")
    object PaymentMethod : Screen("payment_method/{amount}/{flowType}", "Phương thức thanh toán") {
        fun createRoute(amount: Int, purpose: PaymentPurpose = PaymentPurpose.COURT_BOOKING) =
            "payment_method/$amount/${purpose.routeValue}"
    }
    object PaymentQr : Screen("payment_qr/{amount}/{flowType}/{method}", "Thanh toán QR") {
        fun createRoute(amount: Int, purpose: PaymentPurpose, method: String) =
            "payment_qr/$amount/${purpose.routeValue}/${Uri.encode(method)}"
    }
    object BookingSuccess : Screen("booking_success/{bookingId}", "Đặt sân thành công!") {
        fun createRoute(bookingId: String) = "booking_success/$bookingId"
    }
    object BookingDetailQr : Screen("booking_detail_qr/{bookingId}", "Chi tiết lịch đặt QR") {
        fun createRoute(bookingId: String) = "booking_detail_qr/$bookingId"
    }

    // Match & Community Flow
    object MatchDetail : Screen("match_detail/{matchId}", "Chi tiết trận đấu") {
        fun createRoute(matchId: String) = "match_detail/$matchId"
    }
    object CreateMatch : Screen("create_match?bookingId={bookingId}", "Tạo trận đấu") {
        fun createRoute(bookingId: String = "") =
            if (bookingId.isBlank()) "create_match?bookingId=" else "create_match?bookingId=${Uri.encode(bookingId)}"
    }
    object MatchWaitingRoom : Screen("match_waiting_room/{matchId}", "Phòng chờ trận") {
        fun createRoute(matchId: String) = "match_waiting_room/$matchId"
    }
    object MatchRating : Screen("match_rating/{matchId}", "Đánh giá trận đấu") {
        fun createRoute(matchId: String) = "match_rating/$matchId"
    }

    // Search & Filter
    object SearchFilter : Screen("search_filter", "Tìm kiếm & Bộ lọc")
    object SearchResults : Screen("search_results", "Kết quả tìm kiếm")

    // Partner Court Manager Workspace & Profile Sub-screens
    object ManagerDashboard : Screen("manager_dashboard", "Cổng Chủ sân Đối tác")
    object EditProfile : Screen("edit_profile", "Chỉnh sửa hồ sơ")
    object Favorites : Screen("favorites", "Sân yêu thích")
    object Vouchers : Screen("vouchers", "Mã ưu đãi")
    object Notifications : Screen("notifications", "Thông báo")
    object Settings : Screen("settings", "Cài đặt")

    // Auth & Onboarding
    object Welcome : Screen("welcome", "Chào mừng")
    object Login : Screen("login", "Đăng nhập")
    object Register : Screen("register", "Đăng ký")
    object Otp : Screen("otp", "Xác nhận OTP")
    object SkillAssessment : Screen("skill_assessment", "Khảo sát trình độ")

    // Empty & Design System
    object EmptySchedule : Screen("empty_schedule", "Lịch trống")
    object EmptyMatches : Screen("empty_matches", "Trận trống")
    object NoInternet : Screen("no_internet", "Trạng thái kết nối")
    object DesignSystem : Screen("design_system", "Hệ thống thiết kế · BadmiSpot")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadmiAppScaffold(
    viewModel: BadmiViewModel = LocalBadmiViewModel.current
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val context = LocalContext.current

    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelTargetBookingId by remember { mutableStateOf("") }
    var showScreenExplorerSheet by remember { mutableStateOf(false) }

    val bottomNavItems = listOf(
        Screen.Home,
        Screen.CourtMap,
        Screen.Bookings,
        Screen.Matches,
        Screen.Profile
    )

    val isBottomBarVisible = bottomNavItems.any { it.route == currentRoute }
    val showDemoFab = BuildConfig.DEBUG && viewModel.appSettings.demoInspectorEnabled

    Scaffold(
        bottomBar = {
            if (isBottomBarVisible) {
                val navShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                Surface(
                    color = BadmiSurface,
                    shape = navShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 14.dp,
                            shape = navShape,
                            ambientColor = BadmiPrimaryDark.copy(alpha = 0.14f),
                            spotColor = BadmiPrimaryDark.copy(alpha = 0.18f)
                        )
                        .border(1.dp, BadmiBorderLight, navShape)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bottomNavItems.forEach { screen ->
                            val selected = currentRoute == screen.route
                            val (interactionSource, isPressed) = rememberTactilePressState()
                            val scale = tactileScale(isPressed, pressedScale = 0.93f)
                            val pillShape = RoundedCornerShape(16.dp)
                            val activeElevation by animateDpAsState(
                                targetValue = if (selected) 4.dp else 0.dp,
                                label = "navItemElev"
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .clip(pillShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = {
                                            if (currentRoute != screen.route) {
                                                navController.navigate(screen.route) {
                                                    popUpTo(Screen.Home.route) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        }
                                    )
                                    .padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .then(
                                            if (selected) {
                                                Modifier
                                                    .shadow(
                                                        elevation = activeElevation,
                                                        shape = pillShape,
                                                        ambientColor = BadmiPrimary.copy(alpha = 0.42f),
                                                        spotColor = BadmiPrimary.copy(alpha = 0.46f)
                                                    )
                                                    .background(badmiVerticalButtonBrush(BadmiPrimary), pillShape)
                                                    .border(0.8.dp, Color.White.copy(alpha = 0.30f), pillShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 14.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    screen.icon?.let {
                                        Icon(
                                            imageVector = it,
                                            contentDescription = screen.title,
                                            tint = if (selected) Color.White else BadmiTextMuted,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = screen.title,
                                    color = if (selected) BadmiPrimaryText else BadmiTextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (showDemoFab) {
                BadmiTactileIconButton(
                    icon = Icons.Default.DashboardCustomize,
                    contentDescription = "Figma Screens Menu",
                    onClick = { showScreenExplorerSheet = true },
                    size = 48.dp,
                    iconSize = 23.dp,
                    containerColor = BadmiPrimaryDark,
                    contentColor = Color.White,
                    isFilledGradient = true
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            BadmiNavHost(
                navController = navController,
                viewModel = viewModel,
                onTriggerCancelDialog = { bookingId ->
                    cancelTargetBookingId = bookingId
                    showCancelDialog = true
                }
            )

            if (showCancelDialog) {
                CancelBookingDialog(
                    bookingId = cancelTargetBookingId,
                    onDismiss = { showCancelDialog = false },
                    onConfirmCancel = { reason ->
                        val targetBk = viewModel.bookings.find { it.id == cancelTargetBookingId }
                        val wasCounterHold = targetBk?.paymentStatus == "Chờ thu tại sân"
                        val policy = viewModel.getCancelPolicy(cancelTargetBookingId)
                        val canceled = viewModel.cancelBooking(cancelTargetBookingId, reason)
                        val message = when {
                            !canceled -> "Không thể hủy lịch này (đã tới giờ chơi hoặc đã hủy trước đó)."
                            wasCounterHold -> "Đã hủy giữ chỗ và giải phóng khung giờ thành công."
                            policy == CancelPolicy.FULL_REFUND -> "Đã hủy lịch, bạn được hoàn 100% và trả lại lượt voucher."
                            else -> "Đã hủy lịch để nhả sân. Hủy sát giờ (dưới 4 tiếng) nên không hoàn tiền."
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        showCancelDialog = false
                        navController.navigate(Screen.Bookings.route) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            if (showScreenExplorerSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showScreenExplorerSheet = false },
                    containerColor = BadmiSurface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    FigmaScreensExplorer(
                        onSelectScreen = { route ->
                            showScreenExplorerSheet = false
                            navController.navigate(route)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BadmiNavHost(
    navController: NavHostController,
    viewModel: BadmiViewModel = LocalBadmiViewModel.current,
    onTriggerCancelDialog: (String) -> Unit
) {
    val context = LocalContext.current
    // Guest Browsing Mode: cho phép xem tự do Trang chủ, Bản đồ, Sân, Giờ, Kèo không cần đăng nhập.
    // Chỉ yêu cầu đăng nhập khi chốt đặt sân / tạo kèo, và giữ nguyên lộ trình quay lại sau khi đăng nhập.
    var pendingPostLoginRoute by remember { mutableStateOf<String?>(null) }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        // Tab 1: Home (Player Workspace)
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToCourtDetail = { id -> navController.navigate(Screen.CourtDetail.createRoute(id)) },
                onNavigateToBookingSlot = { id -> navController.navigate(Screen.CourtBookingSlot.createRoute(id)) },
                onNavigateToMatchDetail = { id -> navController.navigate(Screen.MatchDetail.createRoute(id)) },
                onNavigateToCreateMatch = {
                    if (viewModel.isLoggedIn) {
                        navController.navigate(Screen.CreateMatch.createRoute())
                    } else {
                        pendingPostLoginRoute = Screen.CreateMatch.createRoute()
                        Toast.makeText(context, "Vui lòng đăng nhập để tạo kèo ghép trận", Toast.LENGTH_SHORT).show()
                        navController.navigate(Screen.Login.route)
                    }
                },
                onNavigateToMatches = {
                    navController.navigate(Screen.Matches.route) {
                        popUpTo(Screen.Home.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateToMap = {
                    navController.navigate(Screen.CourtMap.route) {
                        popUpTo(Screen.Home.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateToNotifications = { navController.navigate(Screen.Notifications.route) },
                onNavigateToSearch = { navController.navigate(Screen.SearchFilter.route) },
                onNavigateToSearchResults = { navController.navigate(Screen.SearchResults.route) },
                onNavigateToVouchers = { navController.navigate(Screen.Vouchers.route) },
                onNavigateToManagerDashboard = { navController.navigate(Screen.ManagerDashboard.route) },
                onNavigateToBookingDetail = { bookingId ->
                    navController.navigate(Screen.BookingDetailQr.createRoute(bookingId))
                }
            )
        }

        // Tab 2: Court Map (Real GPS Partner Courts)
        composable(Screen.CourtMap.route) {
            CourtMapScreen(
                onBackClick = null,
                onNavigateToFilter = { navController.navigate(Screen.SearchFilter.route) },
                onNavigateToCourtDetail = { id -> navController.navigate(Screen.CourtDetail.createRoute(id)) },
                onNavigateToBookingSlot = { id -> navController.navigate(Screen.CourtBookingSlot.createRoute(id)) }
            )
        }

        // Tab 3: Bookings
        composable(Screen.Bookings.route) {
            MyBookingsScreen(
                onNavigateToDetail = { id -> navController.navigate(Screen.BookingDetailQr.createRoute(id)) },
                onNavigateToCancel = { id -> onTriggerCancelDialog(id) },
                onNavigateToRebook = { courtId -> navController.navigate(Screen.CourtBookingSlot.createRoute(courtId)) }
            )
        }

        // Tab 4: Matches (Community Matchmaking)
        composable(Screen.Matches.route) {
            MatchListScreen(
                onNavigateToMatchDetail = { id -> navController.navigate(Screen.MatchDetail.createRoute(id)) },
                onNavigateToCreateMatch = {
                    if (viewModel.isLoggedIn) {
                        navController.navigate(Screen.CreateMatch.createRoute())
                    } else {
                        pendingPostLoginRoute = Screen.CreateMatch.createRoute()
                        Toast.makeText(context, "Vui lòng đăng nhập để tạo kèo ghép trận", Toast.LENGTH_SHORT).show()
                        navController.navigate(Screen.Login.route)
                    }
                }
            )
        }

        // Tab 5: Profile
        composable(Screen.Profile.route) {
            ProfileScreen(
                onNavigateToEditProfile = {
                    if (viewModel.isLoggedIn) {
                        navController.navigate(Screen.EditProfile.route)
                    } else {
                        pendingPostLoginRoute = Screen.EditProfile.route
                        navController.navigate(Screen.Login.route)
                    }
                },
                onNavigateToFavorites = { navController.navigate(Screen.Favorites.route) },
                onNavigateToVouchers = { navController.navigate(Screen.Vouchers.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToNotifications = { navController.navigate(Screen.Notifications.route) },
                onNavigateToCourtDetail = { id -> navController.navigate(Screen.CourtDetail.createRoute(id)) },
                onNavigateToManagerDashboard = { navController.navigate(Screen.ManagerDashboard.route) },
                onNavigateToLogin = { navController.navigate(Screen.Login.route) }
            )
        }

        // Partner Court Manager Workspace (4 Real-time Operations Tabs)
        composable(Screen.ManagerDashboard.route) {
            ManagerDashboardScreen(
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onSwitchToPlayerHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onViewBookingDetail = { id -> navController.navigate(Screen.BookingDetailQr.createRoute(id)) }
            )
        }

        // Court Booking Flow
        composable(
            route = Screen.CourtDetail.route,
            arguments = listOf(navArgument("courtId") { type = NavType.StringType })
        ) { backStackEntry ->
            val courtId = backStackEntry.arguments?.getString("courtId") ?: "court_1"
            CourtDetailScreen(
                courtId = courtId,
                onBackClick = { navController.popBackStack() },
                onBookSlotClick = { navController.navigate(Screen.CourtBookingSlot.createRoute(courtId)) },
                onRequireLogin = {
                    pendingPostLoginRoute = Screen.CourtDetail.createRoute(courtId)
                    Toast.makeText(context, "Vui lòng đăng nhập để lưu yêu thích hoặc đánh giá sân", Toast.LENGTH_SHORT).show()
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        composable(
            route = Screen.CourtBookingSlot.route,
            arguments = listOf(navArgument("courtId") { type = NavType.StringType })
        ) { backStackEntry ->
            val courtId = backStackEntry.arguments?.getString("courtId") ?: "court_1"
            CourtBookingSlotScreen(
                courtId = courtId,
                onBackClick = { navController.popBackStack() },
                onProceedToSummary = { navController.navigate(Screen.BookingSummary.route) }
            )
        }

        composable(Screen.BookingSummary.route) {
            BookingSummaryScreen(
                onBackClick = { navController.popBackStack() },
                onProceedToPayment = { finalAmount ->
                    val targetRoute = Screen.PaymentMethod.createRoute(finalAmount, PaymentPurpose.COURT_BOOKING)
                    if (viewModel.isLoggedIn) {
                        navController.navigate(targetRoute)
                    } else {
                        pendingPostLoginRoute = targetRoute
                        Toast.makeText(context, "Vui lòng đăng nhập để chốt đặt sân & thanh toán", Toast.LENGTH_SHORT).show()
                        navController.navigate(Screen.Login.route)
                    }
                }
            )
        }

        composable(
            route = Screen.PaymentMethod.route,
            arguments = listOf(
                navArgument("amount") { type = NavType.IntType },
                navArgument("flowType") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val amount = backStackEntry.arguments?.getInt("amount") ?: 0
            val purpose = PaymentPurpose.fromRoute(backStackEntry.arguments?.getString("flowType"))
            PaymentMethodScreen(
                totalAmount = amount,
                initialPurpose = purpose,
                onBackClick = { navController.popBackStack() },
                onProceedToQr = { payAmount, selectedPurpose, methodLabel ->
                    navController.navigate(Screen.PaymentQr.createRoute(payAmount, selectedPurpose, methodLabel))
                },
                onCashBookingConfirmed = { bookingId ->
                    navController.navigate(Screen.BookingSuccess.createRoute(bookingId)) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                    }
                }
            )
        }

        composable(
            route = Screen.PaymentQr.route,
            arguments = listOf(
                navArgument("amount") { type = NavType.IntType },
                navArgument("flowType") { type = NavType.StringType },
                navArgument("method") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val amount = backStackEntry.arguments?.getInt("amount") ?: 0
            val purpose = PaymentPurpose.fromRoute(backStackEntry.arguments?.getString("flowType"))
            val method = Uri.decode(backStackEntry.arguments?.getString("method") ?: "Chuyển khoản VietQR 24/7")
            PaymentQrScreen(
                amount = amount,
                methodLabel = method,
                purpose = purpose,
                onBackClick = { navController.popBackStack() },
                onBookingConfirmed = { bookingId ->
                    navController.navigate(Screen.BookingSuccess.createRoute(bookingId)) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                    }
                }
            )
        }

        composable(
            route = Screen.BookingSuccess.route,
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            BookingSuccessScreen(
                bookingId = bookingId,
                onViewBookingDetail = { id ->
                    navController.navigate(Screen.BookingDetailQr.createRoute(id)) {
                        popUpTo(Screen.Home.route)
                    }
                },
                onRecruitMatch = { id ->
                    navController.navigate(Screen.CreateMatch.createRoute(id)) {
                        popUpTo(Screen.Home.route)
                    }
                },
                onBackToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.BookingDetailQr.route,
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: "bk_1"
            BookingDetailQrScreen(
                bookingId = bookingId,
                onBackClick = { navController.popBackStack() },
                onCancelClick = { onTriggerCancelDialog(bookingId) },
                onRecruitMatchClick = { id ->
                    navController.navigate(Screen.CreateMatch.createRoute(id))
                }
            )
        }

        // Match Detail & Actions
        composable(
            route = Screen.MatchDetail.route,
            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
        ) { backStackEntry ->
            val matchId = backStackEntry.arguments?.getString("matchId") ?: "match_1"
            MatchDetailScreen(
                matchId = matchId,
                onBackClick = { navController.popBackStack() },
                onJoinClick = { navController.navigate(Screen.MatchWaitingRoom.createRoute(matchId)) },
                onGoToWaitingRoom = { navController.navigate(Screen.MatchWaitingRoom.createRoute(matchId)) },
                onRateMatch = { navController.navigate(Screen.MatchRating.createRoute(matchId)) },
                onRequireLogin = {
                    pendingPostLoginRoute = Screen.MatchDetail.createRoute(matchId)
                    Toast.makeText(context, "Vui lòng đăng nhập để tham gia kèo đấu", Toast.LENGTH_SHORT).show()
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        composable(
            route = Screen.CreateMatch.route,
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val linkedBookingId = backStackEntry.arguments?.getString("bookingId").orEmpty()
            CreateMatchScreen(
                linkedBookingId = linkedBookingId,
                onBackClick = { navController.popBackStack() },
                onSubmit = {
                    navController.navigate(Screen.Matches.route) {
                        popUpTo(Screen.Home.route) { saveState = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Screen.MatchWaitingRoom.route,
            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
        ) { backStackEntry ->
            val matchId = backStackEntry.arguments?.getString("matchId") ?: "match_1"
            MatchWaitingRoomScreen(
                matchId = matchId,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.MatchRating.route,
            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
        ) { backStackEntry ->
            val matchId = backStackEntry.arguments?.getString("matchId") ?: "match_1"
            MatchRatingScreen(
                matchId = matchId,
                onBackClick = { navController.popBackStack() },
                onSubmitRating = { navController.popBackStack() }
            )
        }

        // Search & Filter
        composable(Screen.SearchFilter.route) {
            SearchFilterScreen(
                onBackClick = { navController.popBackStack() },
                onApplyFilter = { navController.navigate(Screen.SearchResults.route) }
            )
        }

        composable(Screen.SearchResults.route) {
            SearchResultsScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToCourtDetail = { id -> navController.navigate(Screen.CourtDetail.createRoute(id)) },
                onNavigateToBookingSlot = { id -> navController.navigate(Screen.CourtBookingSlot.createRoute(id)) },
                onNavigateToFilter = { navController.navigate(Screen.SearchFilter.route) },
                onNavigateToMap = {
                    navController.navigate(Screen.CourtMap.route) {
                        popUpTo(Screen.Home.route) { saveState = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        // Profile Sub-screens
        composable(Screen.EditProfile.route) {
            EditProfileScreen(
                onBackClick = { navController.popBackStack() },
                onSaveSuccess = { navController.popBackStack() }
            )
        }

        composable(Screen.Favorites.route) {
            FavoritesScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToCourtDetail = { id -> navController.navigate(Screen.CourtDetail.createRoute(id)) },
                onNavigateToBookingSlot = { id -> navController.navigate(Screen.CourtBookingSlot.createRoute(id)) }
            )
        }

        composable(Screen.Vouchers.route) {
            VouchersScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToLogin = {
                    pendingPostLoginRoute = Screen.Vouchers.route
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        composable(Screen.Notifications.route) {
            NotificationsScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToLogin = {
                    pendingPostLoginRoute = Screen.Notifications.route
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
                onLogout = {
                    pendingPostLoginRoute = null
                    navController.navigate(Screen.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        // Auth & Onboarding Flow
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onGetStarted = { navController.navigate(Screen.Register.route) },
                onLoginClick = { navController.navigate(Screen.Login.route) }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    val resumeRoute = pendingPostLoginRoute
                    pendingPostLoginRoute = null
                    if (resumeRoute != null) {
                        val prevTemplate = navController.previousBackStackEntry?.destination?.route
                        val isSameDetailScreen = (prevTemplate == Screen.CourtDetail.route && resumeRoute.startsWith("court_detail/")) ||
                            (prevTemplate == Screen.MatchDetail.route && resumeRoute.startsWith("match_detail/"))
                        navController.popBackStack()
                        if (!isSameDetailScreen) {
                            navController.navigate(resumeRoute) { launchSingleTop = true }
                        }
                    } else if (viewModel.currentUser.isManager) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                        navController.navigate(Screen.ManagerDashboard.route)
                    } else {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onBackClick = {
                    pendingPostLoginRoute = null
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToOtp = { navController.navigate(Screen.Otp.route) },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Otp.route) {
            OtpScreen(
                onVerifySuccess = {
                    navController.navigate(Screen.SkillAssessment.route) {
                        popUpTo(Screen.Login.route) { inclusive = false }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.SkillAssessment.route) {
            SkillAssessmentScreen(
                onComplete = {
                    val resumeRoute = pendingPostLoginRoute
                    pendingPostLoginRoute = null
                    if (resumeRoute != null) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                        navController.navigate(resumeRoute)
                    } else {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        // System & Empty States
        composable(Screen.EmptySchedule.route) {
            EmptyScheduleScreen(onActionClick = { navController.navigate(Screen.SearchFilter.route) })
        }
        composable(Screen.EmptyMatches.route) {
            EmptyMatchesScreen(onActionClick = { navController.navigate(Screen.CreateMatch.createRoute()) })
        }
        composable(Screen.NoInternet.route) {
            NoInternetScreen(onRetry = { navController.navigate(Screen.Home.route) })
        }
        composable(Screen.DesignSystem.route) {
            BadmiDesignSystemShowcaseScreen(onBackClick = { navController.popBackStack() })
        }
    }
}

@Composable
fun FigmaScreensExplorer(
    onSelectScreen: (String) -> Unit
) {
    val figmaScreenCategories = listOf(
        Pair("1. Hai Không gian Chủ sân & Hệ thống", listOf(
            Pair("Cổng Chủ sân Đối tác (Sơ đồ giờ sân & Đồ tại quầy)", Screen.ManagerDashboard.route),
            Pair("Bảng tổng hợp UI · BadmiSpot", Screen.DesignSystem.route),
            Pair("Kiểm tra kết nối Offline/Online", Screen.NoInternet.route)
        )),
        Pair("2. Đặt sân Đối tác & Thanh toán", listOf(
            Pair("Trang chủ Người chơi", Screen.Home.route),
            Pair("Chi tiết sân & Đồ thuê tại sân", Screen.CourtDetail.createRoute("court_1")),
            Pair("Chọn khung giờ & Lịch cố định", Screen.CourtBookingSlot.createRoute("court_1")),
            Pair("Xác nhận đặt sân & Thuê dụng cụ", Screen.BookingSummary.route),
            Pair("Phương thức thanh toán (100% / Cọc 30%)", Screen.PaymentMethod.createRoute(220000, PaymentPurpose.COURT_BOOKING)),
            Pair("Thanh toán VietQR Chủ sân", Screen.PaymentQr.createRoute(220000, PaymentPurpose.COURT_BOOKING, "VietQR")),
            Pair("Đặt sân thành công!", Screen.BookingSuccess.createRoute("bk_1")),
            Pair("Lịch hẹn ra sân & Đổi giờ", Screen.Bookings.route),
            Pair("Vé vào sân QR & Tạo kèo từ sân", Screen.BookingDetailQr.createRoute("bk_1"))
        )),
        Pair("3. Ghép trận & Hồ sơ Thành viên", listOf(
            Pair("Danh sách ghép trận", Screen.Matches.route),
            Pair("Chi tiết trận & Xem hồ sơ nhau", Screen.MatchDetail.createRoute("match_1")),
            Pair("Tạo kèo mới", Screen.CreateMatch.createRoute()),
            Pair("Phòng chờ trận đấu & Chat nhóm", Screen.MatchWaitingRoom.createRoute("match_1")),
            Pair("Đánh giá sau trận", Screen.MatchRating.createRoute("match_1"))
        )),
        Pair("4. Tìm kiếm & Bản đồ GPS", listOf(
            Pair("Bản đồ 10 sân đối tác quanh bạn", Screen.CourtMap.route),
            Pair("Bộ lọc mặt sân & giờ trống tối nay", Screen.SearchFilter.route),
            Pair("Kết quả tìm kiếm", Screen.SearchResults.route)
        )),
        Pair("5. Hồ sơ & Tiện ích", listOf(
            Pair("Hồ sơ cá nhân", Screen.Profile.route),
            Pair("Chỉnh sửa hồ sơ", Screen.EditProfile.route),
            Pair("Sân yêu thích", Screen.Favorites.route),
            Pair("Ví mã giảm giá & Đổi điểm thưởng", Screen.Vouchers.route),
            Pair("Thông báo", Screen.Notifications.route),
            Pair("Cài đặt & Chuyển vai trò Demo", Screen.Settings.route)
        )),
        Pair("6. Đăng nhập & Khởi tạo", listOf(
            Pair("Chào mừng / Onboarding", Screen.Welcome.route),
            Pair("Đăng nhập", Screen.Login.route),
            Pair("Đăng ký", Screen.Register.route),
            Pair("Xác nhận OTP", Screen.Otp.route),
            Pair("Khảo sát trình độ", Screen.SkillAssessment.route)
        ))
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .heightIn(max = 520.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Bản đồ Màn hình BadmiSpot",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Text(
                    text = "Bấm vào màn hình bất kỳ để mở xem ngay",
                    fontSize = 12.sp,
                    color = BadmiTextSecondary
                )
            }
            BadmiBadge(text = "28 Screens")
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = BadmiBorderLight)
        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            figmaScreenCategories.forEach { (categoryName, screens) ->
                item {
                    Text(
                        text = categoryName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        screens.forEach { (name, route) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectScreen(route) }
                                    .padding(vertical = 8.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• $name",
                                    fontSize = 13.sp,
                                    color = BadmiTextPrimary
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = BadmiTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
