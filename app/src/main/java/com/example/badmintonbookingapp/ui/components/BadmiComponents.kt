package com.example.badmintonbookingapp.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.ui.theme.*
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

fun formatCurrency(amount: Int): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
    return "${formatter.format(amount)} đ"
}

/**
 * Renders a drawable resource by its name (stored in SQLite), falling back to a crisp icon
 * placeholder if the resource is missing.
 */
@SuppressLint("DiscouragedApi")
@Composable
fun BadmiResImage(
    resName: String,
    contentDescription: String?,
    fallbackIcon: ImageVector = Icons.Default.SportsTennis,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val resId = remember(resName) {
        if (resName.isBlank()) 0
        else context.resources.getIdentifier(resName, "drawable", context.packageName)
    }
    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(BadmiPrimaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = BadmiTextAccent,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

/**
 * Real scannable ISO/IEC 18004 QR Code rendered natively in Compose Canvas
 * with a standard 4-module white Quiet Zone for camera detection.
 */
@Composable
fun BadmiQrCodeView(
    payload: String,
    modifier: Modifier = Modifier,
    moduleColor: Color = Color(0xFF0A2E20),
    backgroundColor: Color = Color.White,
) {
    val grid = remember(payload) { BadmiQrEncoder.encode(payload) }

    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(14.dp))
            .border(1.5.dp, BadmiPrimaryLight, RoundedCornerShape(14.dp))
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val n = grid.size
            val quietZone = 3 // modules on each side
            val totalCells = n + quietZone * 2
            val cellSize = size.minDimension / totalCells
            val offsetX = (size.width - cellSize * n) / 2f
            val offsetY = (size.height - cellSize * n) / 2f

            drawRect(color = backgroundColor, size = size)

            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (grid[r][c]) {
                        drawRect(
                            color = moduleColor,
                            topLeft = Offset(offsetX + c * cellSize, offsetY + r * cellSize),
                            size = Size(cellSize + 0.5f, cellSize + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadmiTopBar(
    title: String,
    subtitle: String? = null,
    showBack: Boolean = true,
    onBackClick: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = BadmiTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = BadmiTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (showBack) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = BadmiTextPrimary
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = BadmiBackground
        )
    )
}

@Composable
fun BadmiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    containerColor: Color = BadmiPrimary,
    contentColor: Color = BadmiTextWhite
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(25.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.45f),
            disabledContentColor = contentColor.copy(alpha = 0.72f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BadmiOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = BadmiPrimaryText,
    contentColor: Color = BadmiPrimaryText
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(25.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.2.dp,
            if (enabled) borderColor else borderColor.copy(alpha = 0.4f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = contentColor,
            disabledContentColor = contentColor.copy(alpha = 0.45f)
        )
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun saveAvatarImageToInternalStorage(context: Context, sourceUri: Uri): String? {
    return runCatching {
        val input = context.contentResolver.openInputStream(sourceUri) ?: return null
        val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
        val maxDim = 420
        val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height).coerceAtLeast(1))
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            original
        }
        val dir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
        val outFile = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            target.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        if (target !== original) original.recycle()
        outFile.absolutePath
    }.getOrNull()
}

private fun presetAvatarBrush(avatarUri: String): Brush = when (avatarUri) {
    "preset:ocean" -> Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8)))
    "preset:sunset" -> Brush.linearGradient(listOf(Color(0xFFEA580C), Color(0xFFFB923C)))
    "preset:violet" -> Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFA78BFA)))
    "preset:gold" -> Brush.linearGradient(listOf(Color(0xFFD97706), Color(0xFFFBBF24)))
    "preset:ruby" -> Brush.linearGradient(listOf(Color(0xFFBE123C), Color(0xFFFB7185)))
    else -> Brush.linearGradient(listOf(BadmiPrimaryDark, BadmiPrimary, BadmiMint))
}

val BadmiAvatarPresets = listOf(
    "preset:emerald" to "Ngọc bích",
    "preset:ocean" to "Xanh biển",
    "preset:gold" to "Vàng cúp",
    "preset:sunset" to "Cam năng lượng",
    "preset:violet" to "Tím tốc độ",
    "preset:ruby" to "Đỏ smash",
)

/**
 * Circular User Avatar supporting real gallery photos (file path), preset gradients,
 * and a crisp 2dp status ring (gold for Host, emerald for Player).
 */
@Composable
fun BadmiUserAvatar(
    name: String,
    avatarUri: String = "",
    size: Dp = 44.dp,
    isHost: Boolean = false,
    ringColor: Color = if (isHost) BadmiOrange else BadmiPrimary,
    modifier: Modifier = Modifier,
) {
    val fileBitmap = remember(avatarUri) {
        if (avatarUri.isNotBlank() && !avatarUri.startsWith("preset:")) {
            runCatching {
                val f = File(avatarUri)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }.getOrNull()
        } else null
    }
    val initials = remember(name) {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            parts.size == 1 -> parts.first().take(1).uppercase()
            else -> "B"
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(if (size >= 56.dp) 2.2.dp else 1.8.dp, ringColor, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(presetAvatarBrush(avatarUri)),
        contentAlignment = Alignment.Center
    ) {
        if (fileBitmap != null) {
            Image(
                bitmap = fileBitmap,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Clean 5-axis Skill Radar Chart rendered natively in Compose Canvas
 * (Smash, Defense, Net Play, Footwork, Stamina — scale 1..10).
 */
@Composable
fun BadmiSkillRadarChart(
    smash: Int,
    defense: Int,
    netPlay: Int,
    footwork: Int,
    stamina: Int,
    modifier: Modifier = Modifier,
) {
    val labels = listOf(
        "Đập cầu ($smash)",
        "Phòng thủ ($defense)",
        "Bắt lưới ($netPlay)",
        "Di chuyển ($footwork)",
        "Thể lực ($stamina)"
    )
    val values = listOf(smash, defense, netPlay, footwork, stamina).map { it.coerceIn(1, 10) / 10f }
    val gridColor = BadmiBorder
    val fillColor = BadmiPrimary.copy(alpha = 0.24f)
    val strokeColor = BadmiPrimary

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(188.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.minDimension * 0.36f
                val count = 5
                val angleStep = (2.0 * PI / count).toFloat()
                val startAngle = (-PI / 2.0).toFloat()

                // Concentric pentagon rings (20%, 40%, 60%, 80%, 100%)
                listOf(0.2f, 0.4f, 0.6f, 0.8f, 1f).forEach { ring ->
                    val ringPath = Path()
                    for (i in 0 until count) {
                        val a = startAngle + i * angleStep
                        val px = cx + radius * ring * cos(a)
                        val py = cy + radius * ring * sin(a)
                        if (i == 0) ringPath.moveTo(px, py) else ringPath.lineTo(px, py)
                    }
                    ringPath.close()
                    drawPath(ringPath, color = gridColor, style = Stroke(width = 1.2f))
                }

                // Spokes
                for (i in 0 until count) {
                    val a = startAngle + i * angleStep
                    drawLine(
                        color = gridColor,
                        start = Offset(cx, cy),
                        end = Offset(cx + radius * cos(a), cy + radius * sin(a)),
                        strokeWidth = 1f
                    )
                }

                // Athlete polygon
                val dataPath = Path()
                values.forEachIndexed { i, v ->
                    val a = startAngle + i * angleStep
                    val px = cx + radius * v * cos(a)
                    val py = cy + radius * v * sin(a)
                    if (i == 0) dataPath.moveTo(px, py) else dataPath.lineTo(px, py)
                }
                dataPath.close()
                drawPath(dataPath, color = fillColor)
                drawPath(dataPath, color = strokeColor, style = Stroke(width = 3f))

                // Dots
                values.forEachIndexed { i, v ->
                    val a = startAngle + i * angleStep
                    val px = cx + radius * v * cos(a)
                    val py = cy + radius * v * sin(a)
                    drawCircle(color = Color.White, radius = 6f, center = Offset(px, py))
                    drawCircle(color = strokeColor, radius = 4f, center = Offset(px, py))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEach { lbl ->
                Text(
                    text = lbl,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BadmiTextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BadmiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    accentBorderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable { onClick() }
    } else {
        modifier
    }
    val shape = RoundedCornerShape(16.dp)
    val borderColor = if (isSelected) BadmiPrimary else BadmiBorderLight
    val borderWidth = if (isSelected) 1.6.dp else 1.dp
    val containerColor = if (isSelected) BadmiPrimaryLight.copy(alpha = 0.55f) else BadmiSurface

    Card(
        modifier = cardModifier
            .fillMaxWidth()
            .border(borderWidth, borderColor, shape),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.5.dp)
    ) {
        if (accentBorderColor != null) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(accentBorderColor)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(14.dp),
                    content = content
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(14.dp),
                content = content
            )
        }
    }
}

@Composable
fun BadmiChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        color = if (isSelected) BadmiPrimary else BadmiSurface,
        shape = RoundedCornerShape(20.dp),
        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, BadmiBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (isSelected) BadmiTextWhite else BadmiTextSecondary
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = if (isSelected) BadmiTextWhite else BadmiTextSecondary,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BadmiBadge(
    text: String,
    containerColor: Color = BadmiPrimaryLight,
    contentColor: Color = BadmiTextAccent
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun BadmiSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Tìm sân, bạn chơi, khu vực...",
    onFilterClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(BadmiSurface, RoundedCornerShape(26.dp))
            .border(1.dp, BadmiBorder, RoundedCornerShape(26.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Tìm kiếm",
            tint = BadmiTextMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = BadmiTextMuted,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                cursorBrush = SolidColor(BadmiPrimaryText),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 14.sp,
                    color = BadmiTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Xóa tìm kiếm",
                    tint = BadmiTextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (onFilterClick != null) {
            IconButton(
                onClick = onFilterClick,
                modifier = Modifier
                    .size(34.dp)
                    .background(BadmiPrimaryLight, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Bộ lọc",
                    tint = BadmiTextAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun BadmintonRacketIconPlaceholder(
    modifier: Modifier = Modifier,
    tint: Color = BadmiTextAccent
) {
    Box(
        modifier = modifier
            .background(BadmiPrimaryLight, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.SportsTennis,
            contentDescription = "Badminton",
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
    }
}
