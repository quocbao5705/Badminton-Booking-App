package com.example.badmintonbookingapp.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object BadmiThemeState {
    var isDark by mutableStateOf(false)
}

// Primary BadmiSpot Emerald & Forest Greens (matching Figma)
val BadmiPrimary = Color(0xFF0F6B4D)
val BadmiPrimaryDark = Color(0xFF094E37)
val BadmiPrimaryDeep = Color(0xFF063A28)
val BadmiPrimaryLight: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF15382B) else Color(0xFFEAF5EF)
val BadmiPrimaryContainer: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF1B4736) else Color(0xFFD2EBE0)

// Accent & Mint Shades
val BadmiMint = Color(0xFF2EC486)
val BadmiMintSoft: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF143A2C) else Color(0xFFE4F7EE)
val BadmiMintVibrant = Color(0xFF10B981)

// Background & Surfaces
val BadmiBackground: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF0D1512) else Color(0xFFF7FAF8)
val BadmiSurface: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF16221D) else Color(0xFFFFFFFF)
val BadmiSurfaceVariant: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF1E2E27) else Color(0xFFF0F5F2)
val BadmiSurfaceCard: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF16221D) else Color(0xFFFFFFFF)

// Typography & Content Colors
val BadmiTextPrimary: Color
    get() = if (BadmiThemeState.isDark) Color(0xFFF1F7F4) else Color(0xFF16251F)
val BadmiTextSecondary: Color
    get() = if (BadmiThemeState.isDark) Color(0xFFA7BCB3) else Color(0xFF6B7E76)
val BadmiTextMuted: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF7B9188) else Color(0xFF9AA8A1)
val BadmiTextAccent: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF5EEAD4) else Color(0xFF094E37)
val BadmiPrimaryText: Color
    get() = if (BadmiThemeState.isDark) BadmiMint else BadmiPrimary
val BadmiTextWhite = Color(0xFFFFFFFF)

// Borders & Dividers
val BadmiBorder: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF283D34) else Color(0xFFE2ECE7)
val BadmiBorderLight: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF21332B) else Color(0xFFEDF3F0)

// Functional & Status Colors
val BadmiStar = Color(0xFFFFB800)
val BadmiDanger = Color(0xFFE53935)
val BadmiDangerText: Color
    get() = if (BadmiThemeState.isDark) Color(0xFFFF8A80) else BadmiDanger
val BadmiDangerLight: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF3E1919) else Color(0xFFFFEBEE)
val BadmiOrange = Color(0xFFFF9800)
val BadmiOrangeLight: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF3A2912) else Color(0xFFFFF3E0)
val BadmiBlue = Color(0xFF1976D2)
val BadmiBlueText: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF64B5F6) else BadmiBlue
val BadmiBlueLight: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF132A42) else Color(0xFFE3F2FD)

// Court Slot Status Colors
val SlotAvailable: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF16221D) else Color(0xFFFFFFFF)
val SlotBooked: Color
    get() = if (BadmiThemeState.isDark) Color(0xFF2A3330) else Color(0xFFE5E7EB)
val SlotSelected = Color(0xFF0F6B4D)
