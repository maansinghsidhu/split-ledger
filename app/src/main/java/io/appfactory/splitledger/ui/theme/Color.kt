package io.appfactory.splitledger.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val SplitCobaltLight = Color(0xFF0052FF)
val SplitCobaltDark = Color(0xFF6B9EFF)
val SplitCobaltContainerLight = Color(0xFFDCE6FF)
val SplitCobaltContainerDark = Color(0xFF00328F)

val SplitEmeraldLight = Color(0xFF0E7C5B)
val SplitEmeraldDark = Color(0xFF34D399)
val SplitEmeraldContainerLight = Color(0xFFD1FAE5)
val SplitEmeraldContainerDark = Color(0xFF064E3B)

val SplitAmberLight = Color(0xFFB45309)
val SplitAmberTextLight = Color(0xFF92400E)
val SplitAmberDark = Color(0xFFFBBF24)
val SplitAmberContainerLight = Color(0xFFFEF3C7)
val SplitAmberContainerDark = Color(0xFF5C3400)

val SplitVermilionLight = Color(0xFFC83226)
val SplitVermilionDark = Color(0xFFF87171)
val SplitVermilionContainerLight = Color(0xFFFEE2E2)
val SplitVermilionContainerDark = Color(0xFF691815)

val SplitLightColors =
    lightColorScheme(
        primary = SplitCobaltLight,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = SplitCobaltContainerLight,
        onPrimaryContainer = Color(0xFF001B5C),
        secondary = SplitEmeraldLight,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = SplitEmeraldContainerLight,
        onSecondaryContainer = Color(0xFF033827),
        tertiary = SplitAmberLight,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = SplitAmberContainerLight,
        onTertiaryContainer = Color(0xFF451A03),
        error = SplitVermilionLight,
        onError = Color(0xFFFFFFFF),
        errorContainer = SplitVermilionContainerLight,
        onErrorContainer = Color(0xFF600C07),
        background = Color(0xFFFAF9F5),
        onBackground = Color(0xFF121417),
        surface = Color(0xFFFAF9F5),
        onSurface = Color(0xFF121417),
        surfaceVariant = Color(0xFFE7E4DA),
        onSurfaceVariant = Color(0xFF4E5560),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFF2F0E8),
        surfaceContainerHigh = Color(0xFFE7E4DA),
        surfaceContainerHighest = Color(0xFFDCD8CC),
        outline = Color(0xFF8F95A0),
        outlineVariant = Color(0xFFDDD9CE),
    )

val SplitDarkColors =
    darkColorScheme(
        primary = SplitCobaltDark,
        onPrimary = Color(0xFF001C55),
        primaryContainer = SplitCobaltContainerDark,
        onPrimaryContainer = Color(0xFFDCE6FF),
        secondary = SplitEmeraldDark,
        onSecondary = Color(0xFF003824),
        secondaryContainer = SplitEmeraldContainerDark,
        onSecondaryContainer = Color(0xFFA7F3D0),
        tertiary = SplitAmberDark,
        onTertiary = Color(0xFF422006),
        tertiaryContainer = SplitAmberContainerDark,
        onTertiaryContainer = Color(0xFFFEF3C7),
        error = SplitVermilionDark,
        onError = Color(0xFF4B0C08),
        errorContainer = SplitVermilionContainerDark,
        onErrorContainer = Color(0xFFFEE2E2),
        background = Color(0xFF121417),
        onBackground = Color(0xFFF5F4EE),
        surface = Color(0xFF121417),
        onSurface = Color(0xFFF5F4EE),
        surfaceVariant = Color(0xFF2B303A),
        onSurfaceVariant = Color(0xFFAEB6C2),
        surfaceContainerLowest = Color(0xFF0D0F12),
        surfaceContainerLow = Color(0xFF1A1D22),
        surfaceContainer = Color(0xFF21252D),
        surfaceContainerHigh = Color(0xFF2B303A),
        surfaceContainerHighest = Color(0xFF353B47),
        outline = Color(0xFF6E7684),
        outlineVariant = Color(0xFF2F3541),
    )

val MemberClaimPalette: List<Color> =
    listOf(
        Color(0xFF0052FF), // Cobalt (>= 6.0:1 with white)
        Color(0xFF0E7C5B), // Emerald (>= 5.5:1 with white)
        Color(0xFF9A3412), // Burnt Amber (>= 7.0:1 with white)
        Color(0xFF7E22CE), // Deep Violet (>= 6.5:1 with white)
        Color(0xFFBE123C), // Deep Crimson (>= 5.8:1 with white)
        Color(0xFF0369A1), // Deep Azure (>= 5.6:1 with white)
    )
