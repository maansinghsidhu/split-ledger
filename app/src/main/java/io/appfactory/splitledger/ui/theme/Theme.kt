package io.appfactory.splitledger.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

val LocalSplitHapticsEnabled = staticCompositionLocalOf { true }

private object NoOpHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

@Composable
fun SplitLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> SplitDarkColors
            else -> SplitLightColors
        }
    val platformHaptics = LocalHapticFeedback.current
    val effectiveHaptics = if (hapticsEnabled) platformHaptics else NoOpHapticFeedback

    CompositionLocalProvider(
        LocalSplitHapticsEnabled provides hapticsEnabled,
        LocalHapticFeedback provides effectiveHaptics,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SplitLedgerTypography,
            shapes = SplitLedgerShapes,
            content = content,
        )
    }
}

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    SplitLedgerTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        hapticsEnabled = hapticsEnabled,
        content = content,
    )
}
