package com.example.badmintonbookingapp.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
    val decodedBitmap = remember(resName) {
        when {
            resName.startsWith("data:image") -> {
                runCatching {
                    val base64Part = resName.substringAfter("base64,", "")
                    if (base64Part.isNotBlank()) {
                        val bytes = android.util.Base64.decode(base64Part, android.util.Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } else null
                }.getOrNull()
            }
            resName.startsWith("/") -> {
                runCatching {
                    val f = File(resName)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                }.getOrNull()
            }
            resName.startsWith("file:") -> {
                runCatching {
                    val path = Uri.parse(resName).path
                    if (!path.isNullOrBlank()) BitmapFactory.decodeFile(path) else null
                }.getOrNull()
            }
            resName.startsWith("content:") -> {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(resName))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }.getOrNull()
            }
            else -> null
        }
    }
    if (decodedBitmap != null) {
        Image(
            bitmap = decodedBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        return
    }
    val resId = remember(resName) {
        if (resName.isBlank() || resName.contains("/") || resName.contains(":")) 0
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

@Composable
fun rememberTactilePressState(): Pair<MutableInteractionSource, Boolean> {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    return interactionSource to isPressed
}

@Composable
fun tactileScale(isPressed: Boolean, pressedScale: Float = 0.965f): Float {
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tactileScale"
    )
    return scale
}

fun badmiVerticalButtonBrush(baseColor: Color, enabled: Boolean = true): Brush {
    if (!enabled) {
        val muted = baseColor.copy(alpha = 0.42f)
        return Brush.verticalGradient(listOf(muted, muted))
    }
    val top = lerp(baseColor, Color.White, 0.14f)
    val bottom = lerp(baseColor, Color.Black, 0.14f)
    return Brush.verticalGradient(listOf(top, baseColor, bottom))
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
            Column(modifier = Modifier.padding(start = if (showBack) 4.dp else 0.dp)) {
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
                BadmiTactileIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    onClick = onBackClick,
                    size = 38.dp,
                    modifier = Modifier.padding(start = 8.dp)
                )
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
    trailingIcon: ImageVector? = null,
    containerColor: Color = BadmiPrimary,
    contentColor: Color = BadmiTextWhite
) {
    val (interactionSource, isPressed) = rememberTactilePressState()
    val scale = tactileScale(isPressed && enabled, pressedScale = 0.97f)
    val elevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            isPressed -> 1.dp
            else -> 6.dp
        },
        label = "btnElev"
    )
    val shape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = containerColor.copy(alpha = 0.45f),
                spotColor = containerColor.copy(alpha = 0.50f)
            )
            .clip(shape)
            .background(badmiVerticalButtonBrush(containerColor, enabled), shape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.34f else 0.12f),
                        Color.Black.copy(alpha = if (enabled) 0.10f else 0.04f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        val fg = if (enabled) contentColor else contentColor.copy(alpha = 0.78f)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
fun BadmiOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    borderColor: Color = BadmiPrimaryText,
    contentColor: Color = BadmiPrimaryText
) {
    val (interactionSource, isPressed) = rememberTactilePressState()
    val scale = tactileScale(isPressed && enabled, pressedScale = 0.97f)
    val elevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            isPressed -> 0.5.dp
            else -> 2.5.dp
        },
        label = "outBtnElev"
    )
    val shape = RoundedCornerShape(15.dp)
    val surfaceTop = if (enabled) BadmiSurface else BadmiSurfaceVariant.copy(alpha = 0.5f)
    val surfaceBottom = if (enabled) lerp(BadmiSurface, BadmiSurfaceVariant, 0.55f) else BadmiSurfaceVariant.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = BadmiTextPrimary.copy(alpha = 0.08f),
                spotColor = BadmiTextPrimary.copy(alpha = 0.12f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(surfaceTop, surfaceBottom)), shape)
            .border(
                width = 1.2.dp,
                color = if (enabled) borderColor.copy(alpha = 0.65f) else borderColor.copy(alpha = 0.28f),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = borderColor),
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val fg = if (enabled) contentColor else contentColor.copy(alpha = 0.45f)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BadmiCompactButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    containerColor: Color = BadmiPrimary,
    contentColor: Color = BadmiTextWhite,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
) {
    val (interactionSource, isPressed) = rememberTactilePressState()
    val scale = tactileScale(isPressed && enabled, pressedScale = 0.95f)
    val elevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            isPressed -> 1.dp
            else -> 4.dp
        },
        label = "compactBtnElev"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = containerColor.copy(alpha = 0.42f),
                spotColor = containerColor.copy(alpha = 0.48f)
            )
            .clip(shape)
            .background(badmiVerticalButtonBrush(containerColor, enabled), shape)
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.34f else 0.12f),
                        Color.Black.copy(alpha = if (enabled) 0.10f else 0.04f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                enabled = enabled,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        val fg = if (enabled) contentColor else contentColor.copy(alpha = 0.72f)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(5.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun BadmiCompactOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    borderColor: Color = BadmiBorder,
    contentColor: Color = BadmiPrimaryText,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
) {
    val (interactionSource, isPressed) = rememberTactilePressState()
    val scale = tactileScale(isPressed && enabled, pressedScale = 0.95f)
    val elevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            isPressed -> 0.5.dp
            else -> 2.dp
        },
        label = "compactOutElev"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = BadmiTextPrimary.copy(alpha = 0.08f),
                spotColor = BadmiTextPrimary.copy(alpha = 0.12f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (enabled) BadmiSurface else BadmiSurfaceVariant.copy(alpha = 0.5f),
                        if (enabled) lerp(BadmiSurface, BadmiSurfaceVariant, 0.55f) else BadmiSurfaceVariant.copy(alpha = 0.4f)
                    )
                ),
                shape
            )
            .border(
                width = 1.dp,
                color = if (enabled) borderColor else borderColor.copy(alpha = 0.35f),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor),
                enabled = enabled,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        val fg = if (enabled) contentColor else contentColor.copy(alpha = 0.45f)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BadmiTactileIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    containerColor: Color = BadmiSurface,
    contentColor: Color = BadmiTextPrimary,
    borderColor: Color = BadmiBorderLight,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
    isFilledGradient: Boolean = false,
) {
    val (interactionSource, isPressed) = rememberTactilePressState()
    val scale = tactileScale(isPressed && enabled, pressedScale = 0.92f)
    val elevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            isPressed -> 1.dp
            isFilledGradient -> 5.dp
            else -> 3.dp
        },
        label = "iconBtnElev"
    )
    val bgBrush = if (isFilledGradient) {
        badmiVerticalButtonBrush(containerColor, enabled)
    } else {
        Brush.verticalGradient(
            listOf(
                containerColor,
                lerp(containerColor, BadmiSurfaceVariant, 0.5f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (isFilledGradient) containerColor.copy(alpha = 0.4f) else BadmiTextPrimary.copy(alpha = 0.12f),
                spotColor = if (isFilledGradient) containerColor.copy(alpha = 0.45f) else BadmiTextPrimary.copy(alpha = 0.16f)
            )
            .clip(shape)
            .background(bgBrush, shape)
            .border(
                width = 1.dp,
                color = if (isFilledGradient) Color.White.copy(alpha = 0.25f) else borderColor,
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isFilledGradient) Color.White else contentColor),
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) contentColor else contentColor.copy(alpha = 0.4f),
            modifier = Modifier.size(iconSize)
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
            modifier = Modifier.size(168.dp),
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
    val shape = RoundedCornerShape(16.dp)
    val borderColor = if (isSelected) BadmiPrimary else BadmiBorderLight
    val borderWidth = if (isSelected) 1.6.dp else 1.dp
    val containerColor = if (isSelected) lerp(BadmiSurface, BadmiPrimaryLight, 0.58f) else BadmiSurface
    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isSelected) 6.dp else 3.dp,
                shape = shape,
                ambientColor = if (isSelected) BadmiPrimary.copy(alpha = 0.25f) else BadmiTextPrimary.copy(alpha = 0.08f),
                spotColor = if (isSelected) BadmiPrimary.copy(alpha = 0.30f) else BadmiTextPrimary.copy(alpha = 0.12f)
            )
            .clip(shape)
            .clickable { onClick() }
    } else {
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isSelected) 5.dp else 2.5.dp,
                shape = shape,
                ambientColor = BadmiTextPrimary.copy(alpha = 0.07f),
                spotColor = BadmiTextPrimary.copy(alpha = 0.10f)
            )
            .clip(shape)
    }

    Card(
        modifier = cardModifier.border(borderWidth, borderColor, shape),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
    val (interactionSource, isPressed) = rememberTactilePressState()
    val scale = tactileScale(isPressed, pressedScale = 0.95f)
    val elevation by animateDpAsState(
        targetValue = when {
            isPressed -> 1.dp
            isSelected -> 4.dp
            else -> 2.dp
        },
        label = "chipElev"
    )
    val shape = RoundedCornerShape(13.dp)
    val bgBrush = if (isSelected) {
        badmiVerticalButtonBrush(BadmiPrimary, enabled = true)
    } else {
        Brush.verticalGradient(listOf(BadmiSurface, lerp(BadmiSurface, BadmiSurfaceVariant, 0.45f)))
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (isSelected) BadmiPrimary.copy(alpha = 0.4f) else BadmiTextPrimary.copy(alpha = 0.08f),
                spotColor = if (isSelected) BadmiPrimary.copy(alpha = 0.45f) else BadmiTextPrimary.copy(alpha = 0.10f)
            )
            .clip(shape)
            .background(bgBrush, shape)
            .border(
                width = 1.dp,
                color = if (isSelected) Color.White.copy(alpha = 0.25f) else BadmiBorder,
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isSelected) Color.White else BadmiPrimary),
                onClick = onClick
            )
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (isSelected) BadmiTextWhite else BadmiPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = if (isSelected) BadmiTextWhite else BadmiTextPrimary,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = 0.1.sp,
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
    onFilterClick: (() -> Unit)? = null,
    onSearchSubmit: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        color = BadmiSurface,
        shape = shape,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .border(1.dp, BadmiBorder, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Tìm kiếm",
                tint = BadmiPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = BadmiTextMuted,
                        fontSize = 13.5.sp,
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
                    keyboardActions = KeyboardActions(
                        onSearch = { onSearchSubmit?.invoke() }
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 14.sp,
                        color = BadmiTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                BadmiTactileIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Xóa tìm kiếm",
                    onClick = { onQueryChange("") },
                    size = 32.dp,
                    iconSize = 15.dp,
                    containerColor = BadmiSurfaceVariant,
                    contentColor = BadmiTextSecondary,
                    borderColor = BadmiBorderLight
                )
            }
            if (onFilterClick != null) {
                Spacer(modifier = Modifier.width(6.dp))
                BadmiTactileIconButton(
                    icon = Icons.Default.Tune,
                    contentDescription = "Bộ lọc",
                    onClick = onFilterClick,
                    size = 38.dp,
                    iconSize = 18.dp,
                    containerColor = BadmiPrimaryLight,
                    contentColor = BadmiTextAccent,
                    borderColor = BadmiPrimary.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(11.dp)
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
