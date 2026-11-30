package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class WeFriendPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val mint: Color,          // Primary Instagram Blue accent (#0095F6)
    val mint2: Color,         // Soft tint / highlight
    val violet: Color,        // Secondary IG Magenta/Purple accent (#D62976)
    val text: Color,
    val muted: Color,
    val line: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroBorder: Color,
    val familyStart: Color,
    val familyEnd: Color,
    val familyBorder: Color,
    val bubbleMineStart: Color,
    val bubbleMineEnd: Color,
    val bubbleMineText: Color,
    val bubbleOther: Color,
    val bubbleOtherText: Color,
    val buttonTextOnMint: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val badgeBorder: Color,
    val navBg: Color,
    val navActiveBg: Color,
    val navInactiveText: Color,
    val igGradient: List<Color>,
    val igRed: Color,
    val onlineGreen: Color
)

val IgStoryGradientColors = listOf(
    Color(0xFFFEDA75),
    Color(0xFFFA7E1E),
    Color(0xFFD62976),
    Color(0xFF962FBF),
    Color(0xFF4F5BD5)
)

val WeFriendDarkPalette = WeFriendPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF121212),
    surface2 = Color(0xFF1C1C1E),
    surface3 = Color(0xFF262626),
    mint = Color(0xFF0095F6),
    mint2 = Color(0xFF7EC8FF),
    violet = Color(0xFFD62976),
    text = Color(0xFFFFFFFF),
    muted = Color(0xFFA8A8A8),
    line = Color(0xFF262626),
    heroStart = Color(0xFF161618),
    heroEnd = Color(0xFF101014),
    heroBorder = Color(0xFF2A2A2E),
    familyStart = Color(0xFF1A1423),
    familyEnd = Color(0xFF121824),
    familyBorder = Color(0x66D62976),
    bubbleMineStart = Color(0xFF7C3AED),
    bubbleMineEnd = Color(0xFF3797F0),
    bubbleMineText = Color(0xFFFFFFFF),
    bubbleOther = Color(0xFF262626),
    bubbleOtherText = Color(0xFFF5F5F5),
    buttonTextOnMint = Color(0xFFFFFFFF),
    badgeBg = Color(0x1F0095F6),
    badgeText = Color(0xFF7EC8FF),
    badgeBorder = Color(0x4D0095F6),
    navBg = Color(0xFF000000),
    navActiveBg = Color(0x1AFFFFFF),
    navInactiveText = Color(0xFF8E8E8E),
    igGradient = IgStoryGradientColors,
    igRed = Color(0xFFFF3040),
    onlineGreen = Color(0xFF34C759)
)

val WeFriendLightPalette = WeFriendPalette(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFFAFAFA),
    surface3 = Color(0xFFEFEFEF),
    mint = Color(0xFF0095F6),
    mint2 = Color(0xFFE0F1FF),
    violet = Color(0xFFD62976),
    text = Color(0xFF262626),
    muted = Color(0xFF737373),
    line = Color(0xFFDBDBDB),
    heroStart = Color(0xFFFAFAFA),
    heroEnd = Color(0xFFF3F4F8),
    heroBorder = Color(0xFFDBDBDB),
    familyStart = Color(0xFFFFF3F8),
    familyEnd = Color(0xFFF1F5FF),
    familyBorder = Color(0x4DD62976),
    bubbleMineStart = Color(0xFF3797F0),
    bubbleMineEnd = Color(0xFF5B51D8),
    bubbleMineText = Color(0xFFFFFFFF),
    bubbleOther = Color(0xFFEFEFEF),
    bubbleOtherText = Color(0xFF262626),
    buttonTextOnMint = Color(0xFFFFFFFF),
    badgeBg = Color(0xFFEAF5FF),
    badgeText = Color(0xFF0095F6),
    badgeBorder = Color(0xFFB3DBFF),
    navBg = Color(0xFFFFFFFF),
    navActiveBg = Color(0x120095F6),
    navInactiveText = Color(0xFF737373),
    igGradient = IgStoryGradientColors,
    igRed = Color(0xFFFF3040),
    onlineGreen = Color(0xFF34C759)
)

val LocalWeFriendColors = staticCompositionLocalOf { WeFriendDarkPalette }
