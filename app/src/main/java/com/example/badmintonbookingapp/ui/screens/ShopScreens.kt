package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.R
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.model.ProductItem
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*

@Composable
fun ShopScreen(
    onNavigateToProductDetail: (String) -> Unit,
    onNavigateToCart: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Tất cả") }
    var searchQuery by remember { mutableStateOf("") }
    val categories = listOf("Tất cả", "Vợt cầu lông", "Quả cầu lông", "Giày cầu lông", "Phụ kiện")

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = stringResource(R.string.shop_title),
                subtitle = stringResource(R.string.shop_subtitle),
                showBack = false,
                actions = {
                    val cartCount = BadmiData.getCartItemCount()
                    IconButton(onClick = onNavigateToCart) {
                        if (cartCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = BadmiPrimary) {
                                        Text("$cartCount", color = Color.White)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingCart,
                                    contentDescription = "Giỏ hàng",
                                    tint = BadmiTextPrimary
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingCart,
                                contentDescription = "Giỏ hàng",
                                tint = BadmiTextPrimary
                            )
                        }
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
                .padding(bottom = 80.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                BadmiSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Tìm vợt, giày, cầu lông..."
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    BadmiChip(
                        text = cat,
                        isSelected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            val displayedProducts = BadmiData.getProductsByCategory(selectedCategory).filter { prod ->
                searchQuery.isBlank() || prod.name.contains(searchQuery, ignoreCase = true)
            }

            if (displayedProducts.isEmpty()) {
                EmptyStateView(
                    title = "Không có sản phẩm phù hợp",
                    subtitle = "Hãy thử tìm với từ khóa khác hoặc chọn danh mục 'Tất cả'."
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    displayedProducts.forEach { product ->
                        ProductSummaryCard(
                            product = product,
                            onClick = { onNavigateToProductDetail(product.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductSummaryCard(
    product: ProductItem,
    onClick: () -> Unit
) {
    BadmiCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BadmiSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                BadmiResImage(
                    resName = product.imageRes,
                    contentDescription = product.name,
                    fallbackIcon = when (product.category) {
                        "Giày cầu lông" -> Icons.Default.DirectionsRun
                        "Quả cầu lông" -> Icons.Default.FilterVintage
                        "Phụ kiện" -> Icons.Default.Build
                        else -> Icons.Default.SportsTennis
                    },
                    modifier = Modifier.fillMaxSize()
                )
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
                    BadmiBadge(text = product.badge)
                    if (product.discountPercent > 0) {
                        BadmiBadge(
                            text = "-${product.discountPercent}%",
                            containerColor = BadmiDangerLight,
                            contentColor = BadmiDanger
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BadmiTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${product.weightGrip} • ${product.category}",
                    fontSize = 11.sp,
                    color = BadmiTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = formatCurrency(product.price),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadmiPrimary
                        )
                        Text(
                            text = formatCurrency(product.originalPrice),
                            fontSize = 11.sp,
                            color = BadmiTextMuted,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }

                    Text(
                        text = "Đã bán ${product.soldCount}",
                        fontSize = 11.sp,
                        color = BadmiTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ProductDetailScreen(
    productId: String,
    onBackClick: () -> Unit,
    onGoToCart: () -> Unit
) {
    val product = BadmiData.sampleProducts.find { it.id == productId } ?: BadmiData.sampleProducts[0]
    val context = LocalContext.current

    val variantOptions = remember(product.id) {
        when (product.category) {
            "Vợt cầu lông" -> listOf("4U/G5 (83g)", "3U/G5 (88g)")
            "Giày cầu lông" -> listOf("Size 40", "Size 41", "Size 42", "Size 43")
            "Quả cầu lông" -> listOf("Tốc độ 76", "Tốc độ 77")
            else -> listOf(product.weightGrip, "Phiên bản Pro")
        }
    }
    var selectedVariant by remember(product.id) { mutableStateOf(variantOptions.first()) }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Chi tiết sản phẩm",
                subtitle = product.category,
                onBackClick = onBackClick,
                actions = {
                    val cartCount = BadmiData.getCartItemCount()
                    IconButton(onClick = onGoToCart) {
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge(containerColor = BadmiPrimary) {
                                        Text("$cartCount", color = Color.White)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.ShoppingCart, contentDescription = "Giỏ hàng", tint = BadmiTextPrimary)
                        }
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BadmiOutlinedButton(
                        text = "Thêm vào giỏ",
                        onClick = {
                            BadmiData.addToCart(product, quantity = 1, selectedWeight = selectedVariant)
                            Toast.makeText(context, "Đã thêm ${product.name} ($selectedVariant)!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BadmiButton(
                        text = "Mua ngay",
                        onClick = {
                            BadmiData.addToCart(product, quantity = 1, selectedWeight = selectedVariant)
                            onGoToCart()
                        },
                        modifier = Modifier.weight(1f)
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BadmiSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                BadmiResImage(
                    resName = product.imageRes,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = product.name,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatCurrency(product.price),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiPrimary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = formatCurrency(product.originalPrice),
                    fontSize = 14.sp,
                    color = BadmiTextMuted,
                    textDecoration = TextDecoration.LineThrough
                )
            }

            HorizontalDivider(color = BadmiBorderLight)

            Text(
                text = when (product.category) {
                    "Giày cầu lông" -> "Chọn kích cỡ giày"
                    "Quả cầu lông" -> "Chọn tốc độ cầu"
                    else -> "Chọn phiên bản"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = BadmiTextPrimary
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                variantOptions.forEach { variant ->
                    BadmiChip(
                        text = variant,
                        isSelected = selectedVariant == variant,
                        onClick = { selectedVariant = variant }
                    )
                }
            }

            BadmiCard {
                Text("Thông số kỹ thuật", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                InfoRow(label = "Phân loại", value = product.category)
                InfoRow(label = "Đặc điểm", value = product.balancePoint)
                InfoRow(label = "Quy cách", value = product.tension)
                InfoRow(label = "Đánh giá", value = "${product.rating} ★ (${product.soldCount} đã bán)")
            }

            BadmiCard {
                Text("Mô tả sản phẩm", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = product.description,
                    fontSize = 13.sp,
                    color = BadmiTextSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    onBackClick: () -> Unit,
    onExploreShop: () -> Unit = onBackClick,
    onCheckout: (totalAmount: Int) -> Unit
) {
    val cartItems = BadmiData.sampleCart
    val user = BadmiData.sampleUser
    val context = LocalContext.current
    var receiverName by remember(user.name) { mutableStateOf(user.name) }
    var receiverPhone by remember(user.phone) { mutableStateOf(user.phone) }
    var shippingAddress by remember(user.address) { mutableStateOf(user.address) }
    var showVoucherSheet by remember { mutableStateOf(false) }

    val subtotal = cartItems.sumOf { it.product.price * it.quantity }
    val shipping = if (cartItems.isEmpty()) 0 else 30000
    val activeVoucher = BadmiData.getSelectedVoucher()?.takeIf { it.isValidFor(subtotal, "SHOP") }
    val discount = if (cartItems.isEmpty()) 0 else (activeVoucher?.discountAmount ?: 0)
    val total = (subtotal + shipping - discount).coerceAtLeast(0)

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = stringResource(R.string.cart_title),
                subtitle = "${cartItems.sumOf { it.quantity }} sản phẩm đã chọn",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            if (cartItems.isNotEmpty()) {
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
                            Text("Tổng thanh toán", fontSize = 14.sp, color = BadmiTextSecondary)
                            Text(
                                text = formatCurrency(total),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = BadmiPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        BadmiButton(
                            text = "Tiến hành thanh toán (${formatCurrency(total)})",
                            enabled = receiverName.isNotBlank() && receiverPhone.isNotBlank() && shippingAddress.isNotBlank(),
                            onClick = {
                                BadmiData.updateUserProfile(
                                    name = receiverName,
                                    phone = receiverPhone,
                                    address = shippingAddress
                                )
                                onCheckout(total)
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (cartItems.isEmpty()) {
            Box(modifier = Modifier.padding(innerPadding)) {
                EmptyCartScreen(onActionClick = onExploreShop)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            cartItems.forEach { item ->
                BadmiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BadmiSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            BadmiResImage(
                                resName = item.product.imageRes,
                                contentDescription = item.product.name,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.product.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = BadmiTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(text = "Phân loại: ${item.selectedWeight}", fontSize = 12.sp, color = BadmiTextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatCurrency(item.product.price),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = BadmiPrimary
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    BadmiData.updateCartQuantity(item.product.id, item.quantity - 1, item.selectedWeight)
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Giảm", tint = BadmiTextSecondary)
                            }
                            Text(
                                text = "${item.quantity}",
                                fontWeight = FontWeight.Bold,
                                color = BadmiTextPrimary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = {
                                    BadmiData.updateCartQuantity(item.product.id, item.quantity + 1, item.selectedWeight)
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Tăng", tint = BadmiPrimary)
                            }
                            IconButton(
                                onClick = {
                                    BadmiData.removeFromCart(item.product.id, item.selectedWeight)
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Xóa", tint = BadmiDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Voucher Card in Cart
            BadmiCard(onClick = { showVoucherSheet = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ConfirmationNumber, contentDescription = null, tint = BadmiPrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (activeVoucher != null) "Voucher ${activeVoucher.code}" else "Chọn mã Freeship / Giảm giá",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadmiTextPrimary
                        )
                    }
                    Text(
                        text = if (discount > 0) "-${formatCurrency(discount)}" else "Chọn mã →",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiPrimary
                    )
                }
            }

            // Shipping Address Card
            BadmiCard {
                Text("Thông tin giao hàng", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = receiverName,
                    onValueChange = { receiverName = it },
                    label = { Text("Người nhận") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = receiverPhone,
                    onValueChange = { receiverPhone = it },
                    label = { Text("Số điện thoại") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = shippingAddress,
                    onValueChange = { shippingAddress = it },
                    label = { Text("Địa chỉ nhận hàng") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            BadmiCard {
                Text("Tóm tắt chi phí", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(label = "Tạm tính hàng", value = formatCurrency(subtotal))
                InfoRow(label = "Phí giao hàng toàn quốc", value = formatCurrency(shipping))
                InfoRow(
                    label = if (activeVoucher != null) "Mã giảm giá ${activeVoucher.code}" else "Mã giảm giá",
                    value = if (discount > 0) "-${formatCurrency(discount)}" else "0 đ",
                    valueColor = BadmiPrimary
                )
                HorizontalDivider(color = BadmiBorderLight, modifier = Modifier.padding(vertical = 6.dp))
                InfoRow(label = "Tổng cộng", value = formatCurrency(total), isBold = true, valueColor = BadmiPrimary)
            }
        }
    }

    if (showVoucherSheet) {
        var promoInput by remember { mutableStateOf("") }
        var promoErr by remember { mutableStateOf<String?>(null) }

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
                Text("Mã giảm giá BadmiStore", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BadmiTextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = {
                            promoInput = it
                            promoErr = null
                        },
                        placeholder = { Text("Nhập mã (VD: FREESHIPSP, TANTHU30K)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            BadmiData.claimPromoCode(promoInput)
                                .onSuccess {
                                    Toast.makeText(context, "Đã kích hoạt mã ${it.code}!", Toast.LENGTH_SHORT).show()
                                    showVoucherSheet = false
                                }
                                .onFailure { promoErr = it.message }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BadmiPrimary)
                    ) {
                        Text("Áp dụng")
                    }
                }
                if (promoErr != null) {
                    Text(promoErr!!, color = BadmiDanger, fontSize = 12.sp)
                }

                BadmiData.sampleVouchers.forEach { v ->
                    val eligible = v.isValidFor(subtotal, "SHOP")
                    BadmiCard(
                        onClick = if (eligible) {
                            {
                                if (!v.isSelected) BadmiData.selectVoucher(v.code)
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
                                BadmiBadge(text = "${v.code} • Còn ${v.remainingUses} lượt")
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(v.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
                                Text(
                                    text = when {
                                        v.scope == "BOOKING" -> "Chỉ áp dụng cho Đặt sân"
                                        eligible -> "Đủ điều kiện áp dụng"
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
            }
        }
    }
}

@Composable
fun OrderHistoryScreen(onBackClick: () -> Unit) {
    val orders = BadmiData.myOrders
    val context = LocalContext.current

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Đơn hàng BadmiStore",
                subtitle = "${orders.size} đơn hàng đã đặt",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        if (orders.isEmpty()) {
            Box(modifier = Modifier.padding(innerPadding)) {
                EmptyStateView(
                    title = "Chưa có đơn hàng nào",
                    subtitle = "Hãy ghé cửa hàng BadmiStore để chọn vợt và phụ kiện nhé!"
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            orders.forEach { order ->
                BadmiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(order.orderCode, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BadmiTextPrimary)
                        BadmiBadge(
                            text = order.status,
                            containerColor = if (order.status == "Đã hủy") BadmiDangerLight else BadmiMintSoft,
                            contentColor = if (order.status == "Đã hủy") BadmiDanger else BadmiTextAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(order.itemsSummary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = BadmiTextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${order.receiverName} (${order.receiverPhone}) • ${order.shippingAddress}",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary
                    )
                    if (order.status != "Đã hủy") {
                        Spacer(modifier = Modifier.height(8.dp))
                        val stepIndex = when (order.status) {
                            "Đang giao hàng" -> 1
                            "Đã giao hàng" -> 2
                            else -> 0
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("Chuẩn bị hàng", "Đang giao", "Đã giao").forEachIndexed { i, label ->
                                val active = i <= stepIndex
                                Text(
                                    text = "${if (active) "●" else "○"} $label",
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) BadmiPrimary else BadmiTextMuted
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = BadmiBorderLight)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(order.paymentMethod, fontSize = 11.sp, color = BadmiTextMuted)
                            Text(
                                text = formatCurrency(order.totalPrice),
                                fontWeight = FontWeight.Bold,
                                color = BadmiPrimary,
                                fontSize = 14.sp
                            )
                        }
                        if (order.canBeCanceled) {
                            TextButton(
                                onClick = {
                                    BadmiData.cancelOrder(order.id)
                                    Toast.makeText(context, "Đã hủy đơn hàng ${order.orderCode}", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Hủy đơn", color = BadmiDanger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
