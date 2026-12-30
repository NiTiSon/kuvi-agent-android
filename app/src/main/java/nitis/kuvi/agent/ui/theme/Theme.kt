package nitis.kuvi.agent.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import nitis.kuvi.agent.data.Accent
import nitis.kuvi.agent.data.ThemeMode
import android.provider.Settings as AndroidSettings

enum class GlassTier {
    Full,
    Frosted,
    Lite,
    Off;

    val hasBackdropBlur: Boolean
        get() = this == Full || this == Frosted
}

@Immutable
data class KuviColors(
    val isDark: Boolean,
    val blobs: List<Color>,
    val cardGlass: Color,
    val chromeGlass: Color,
    val softGlass: Color,
    val sheetGlass: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val glassSheen: Color,
    val glassShadow: Color,
    val hazeTint: Color,
    val hazeFallback: Color,
    val online: Color,
    val onlineContainer: Color,
    val onOnlineContainer: Color,
)

val LocalKuviColors = staticCompositionLocalOf<KuviColors> {
    error("KuviColors is only available inside KuviTheme")
}

val LocalGlassTier = compositionLocalOf { GlassTier.Full }
val LocalReduceMotion = compositionLocalOf { false }

@Immutable
data class SystemEffects(
    val tier: GlassTier,
    val reduceMotion: Boolean,
)

@Composable
fun KuviTheme(
    accent: Accent,
    mode: ThemeMode,
    visualEffects: Boolean,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        ThemeMode.System -> systemDark
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val scheme = remember(accent, dark) { materialScheme(accent, dark) }
    val colors = remember(accent, dark) { extendedColors(accent, dark) }
    val systemEffects = rememberSystemEffects(visualEffects, reduceMotion)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(
        LocalKuviColors provides colors,
        LocalGlassTier provides systemEffects.tier,
        LocalReduceMotion provides systemEffects.reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = KuviTypography,
            content = content,
        )
    }
}

@Composable
fun rememberSystemEffects(
    visualEffects: Boolean,
    userReduceMotion: Boolean = false,
): SystemEffects {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var powerSave by remember { mutableStateOf(context.isPowerSaveMode()) }
    var animationsEnabled by remember { mutableStateOf(context.areAnimationsEnabled()) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                powerSave = context.isPowerSaveMode()
                animationsEnabled = context.areAnimationsEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val lowRam = remember(context) {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)
            ?.isLowRamDevice == true
    }
    val sdk = Build.VERSION.SDK_INT
    val hardwareSupportsBlur = sdk >= Build.VERSION_CODES.S && !lowRam

    var tier = if (!visualEffects) {
        GlassTier.Off
    } else when {
        !hardwareSupportsBlur || powerSave -> GlassTier.Lite
        sdk >= Build.VERSION_CODES.TIRAMISU -> GlassTier.Full
        else -> GlassTier.Frosted
    }
    val reduceMotion = !animationsEnabled || userReduceMotion
    if (reduceMotion && tier == GlassTier.Full) {
        tier = GlassTier.Frosted
    }

    return SystemEffects(tier = tier, reduceMotion = reduceMotion)
}

private fun Context.isPowerSaveMode(): Boolean =
    (getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager)?.isPowerSaveMode == true

private fun Context.areAnimationsEnabled(): Boolean = runCatching {
    AndroidSettings.Global.getFloat(
        contentResolver,
        AndroidSettings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) != 0f
}.getOrDefault(true)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun materialScheme(accent: Accent, dark: Boolean): ColorScheme = when {
    accent == Accent.Orange && !dark -> lightColorScheme(
        primary = Color(0xFFB54708),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDCC7),
        onPrimaryContainer = Color(0xFF3A1A00),
        secondary = Color(0xFF77574A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDBCF),
        onSecondaryContainer = Color(0xFF2C160C),
        tertiary = Color(0xFF6C5D2F),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF5E1A7),
        onTertiaryContainer = Color(0xFF231B00),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFFFF8F5),
        onBackground = Color(0xFF231A14),
        surface = Color(0xFFFFF8F5),
        onSurface = Color(0xFF231A14),
        surfaceVariant = Color(0xFFF4E3D8),
        onSurfaceVariant = Color(0xFF52443B),
        outline = Color(0xFF85736A),
        outlineVariant = Color(0xFFD8C2B6),
        scrim = Color.Black,
        inverseSurface = Color(0xFF392E28),
        inverseOnSurface = Color(0xFFFCEDE6),
        inversePrimary = Color(0xFFFFB68B),
        surfaceDim = Color(0xFFE8D7CE),
        surfaceBright = Color(0xFFFFF8F5),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFFF2EA),
        surfaceContainer = Color(0xFFFCEBE2),
        surfaceContainerHigh = Color(0xFFF6E5DC),
        surfaceContainerHighest = Color(0xFFF0DFD6),
    )

    accent == Accent.Orange && dark -> darkColorScheme(
        primary = Color(0xFFFFB68B),
        onPrimary = Color(0xFF552100),
        primaryContainer = Color(0xFF7A3200),
        onPrimaryContainer = Color(0xFFFFDCC7),
        secondary = Color(0xFFE7BDAE),
        onSecondary = Color(0xFF442B20),
        secondaryContainer = Color(0xFF5D4034),
        onSecondaryContainer = Color(0xFFFFDBCF),
        tertiary = Color(0xFFD8C58C),
        onTertiary = Color(0xFF3B2F00),
        tertiaryContainer = Color(0xFF544500),
        onTertiaryContainer = Color(0xFFF5E1A7),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF1B120D),
        onBackground = Color(0xFFF2DFD5),
        surface = Color(0xFF1B120D),
        onSurface = Color(0xFFF2DFD5),
        surfaceVariant = Color(0xFF52443B),
        onSurfaceVariant = Color(0xFFD8C2B6),
        outline = Color(0xFFA38D80),
        outlineVariant = Color(0xFF52443B),
        scrim = Color.Black,
        inverseSurface = Color(0xFFF2DFD5),
        inverseOnSurface = Color(0xFF392E28),
        inversePrimary = Color(0xFFB54708),
        surfaceDim = Color(0xFF1B120D),
        surfaceBright = Color(0xFF44362F),
        surfaceContainerLowest = Color(0xFF150D09),
        surfaceContainerLow = Color(0xFF241913),
        surfaceContainer = Color(0xFF281D17),
        surfaceContainerHigh = Color(0xFF33261F),
        surfaceContainerHighest = Color(0xFF3F3028),
    )

    accent == Accent.Red && !dark -> lightColorScheme(
        primary = Color(0xFFB3261E),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDAD6),
        onPrimaryContainer = Color(0xFF410E0B),
        secondary = Color(0xFF775652),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDAD7),
        onSecondaryContainer = Color(0xFF2C1512),
        tertiary = Color(0xFF705C2E),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF5E0AA),
        onTertiaryContainer = Color(0xFF261A00),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFFFF8F7),
        onBackground = Color(0xFF231918),
        surface = Color(0xFFFFF8F7),
        onSurface = Color(0xFF231918),
        surfaceVariant = Color(0xFFF5DEDA),
        onSurfaceVariant = Color(0xFF53433F),
        outline = Color(0xFF85736D),
        outlineVariant = Color(0xFFD8C2BE),
        scrim = Color.Black,
        inverseSurface = Color(0xFF392E2D),
        inverseOnSurface = Color(0xFFFFEDEA),
        inversePrimary = Color(0xFFFFB4AB),
        surfaceDim = Color(0xFFE9D6D3),
        surfaceBright = Color(0xFFFFF8F7),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFFF1ED),
        surfaceContainer = Color(0xFFFDE9E6),
        surfaceContainerHigh = Color(0xFFF7E3E0),
        surfaceContainerHighest = Color(0xFFF1DDDA),
    )

    else -> darkColorScheme(
        primary = Color(0xFFFFB4AB),
        onPrimary = Color(0xFF690005),
        primaryContainer = Color(0xFF8C1D18),
        onPrimaryContainer = Color(0xFFFFDAD6),
        secondary = Color(0xFFE7BDB6),
        onSecondary = Color(0xFF442A26),
        secondaryContainer = Color(0xFF5D3F3B),
        onSecondaryContainer = Color(0xFFFFDAD6),
        tertiary = Color(0xFFDCC58F),
        onTertiary = Color(0xFF3B2F05),
        tertiaryContainer = Color(0xFF544600),
        onTertiaryContainer = Color(0xFFF5E0AA),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF1D100F),
        onBackground = Color(0xFFF5DEDB),
        surface = Color(0xFF1D100F),
        onSurface = Color(0xFFF5DEDB),
        surfaceVariant = Color(0xFF524341),
        onSurfaceVariant = Color(0xFFD8C2BE),
        outline = Color(0xFFA08C88),
        outlineVariant = Color(0xFF524341),
        scrim = Color.Black,
        inverseSurface = Color(0xFFF5DEDB),
        inverseOnSurface = Color(0xFF392E2D),
        inversePrimary = Color(0xFFB3261E),
        surfaceDim = Color(0xFF1D100F),
        surfaceBright = Color(0xFF463533),
        surfaceContainerLowest = Color(0xFF160C0B),
        surfaceContainerLow = Color(0xFF251715),
        surfaceContainer = Color(0xFF291A19),
        surfaceContainerHigh = Color(0xFF342321),
        surfaceContainerHighest = Color(0xFF402D2B),
    )
}

private fun extendedColors(accent: Accent, dark: Boolean): KuviColors = when {
    accent == Accent.Orange && !dark -> KuviColors(
        isDark = false,
        blobs = listOf(Color(0xD9FFD2B5), Color(0xCCFFE6D2), Color(0xC4FFDFE0)),
        cardGlass = Color(0xFFFFFCFA).copy(alpha = 0.86f),
        chromeGlass = Color(0xFFFFFCFA).copy(alpha = 0.80f),
        softGlass = Color(0xFFFFFCFA).copy(alpha = 0.62f),
        sheetGlass = Color(0xFFFFFAF7).copy(alpha = 0.97f),
        glassBorder = Color.White.copy(alpha = 0.55f),
        glassHighlight = Color.White.copy(alpha = 0.95f),
        glassSheen = Color.White.copy(alpha = 0.50f),
        glassShadow = Color(0xFF5A2608).copy(alpha = 0.16f),
        hazeTint = Color.White.copy(alpha = 0.58f),
        hazeFallback = Color(0xFFFFF9F5).copy(alpha = 0.92f),
        online = Color(0xFF1F6B3B),
        onlineContainer = Color(0xFFD5F1DF).copy(alpha = 0.92f),
        onOnlineContainer = Color(0xFF103D21),
    )

    accent == Accent.Orange && dark -> KuviColors(
        isDark = true,
        blobs = listOf(Color(0xB3894314), Color(0x8C5A1C25), Color(0x737A2E0A)),
        cardGlass = Color(0xFF2B201A).copy(alpha = 0.82f),
        chromeGlass = Color(0xFF2A1F19).copy(alpha = 0.76f),
        softGlass = Color(0xFF2A1F19).copy(alpha = 0.60f),
        sheetGlass = Color(0xFF261B16).copy(alpha = 0.97f),
        glassBorder = Color.White.copy(alpha = 0.10f),
        glassHighlight = Color.White.copy(alpha = 0.26f),
        glassSheen = Color.White.copy(alpha = 0.14f),
        glassShadow = Color.Black.copy(alpha = 0.42f),
        hazeTint = Color(0xFF2B1F19).copy(alpha = 0.56f),
        hazeFallback = Color(0xFF2B1F19).copy(alpha = 0.92f),
        online = Color(0xFF8CD9A6),
        onlineContainer = Color(0xFF1C4A2E).copy(alpha = 0.92f),
        onOnlineContainer = Color(0xFFBDF2CE),
    )

    accent == Accent.Red && !dark -> KuviColors(
        isDark = false,
        blobs = listOf(Color(0xD9FFD0CC), Color(0xCFFFE0CA), Color(0xC4F0D8F0)),
        cardGlass = Color(0xFFFFFCFB).copy(alpha = 0.86f),
        chromeGlass = Color(0xFFFFFCFB).copy(alpha = 0.80f),
        softGlass = Color(0xFFFFFCFB).copy(alpha = 0.62f),
        sheetGlass = Color(0xFFFFFAF9).copy(alpha = 0.97f),
        glassBorder = Color.White.copy(alpha = 0.55f),
        glassHighlight = Color.White.copy(alpha = 0.95f),
        glassSheen = Color.White.copy(alpha = 0.50f),
        glassShadow = Color(0xFF5A1F1A).copy(alpha = 0.16f),
        hazeTint = Color.White.copy(alpha = 0.58f),
        hazeFallback = Color(0xFFFFF9F8).copy(alpha = 0.92f),
        online = Color(0xFF1F6B3B),
        onlineContainer = Color(0xFFD5F1DF).copy(alpha = 0.92f),
        onOnlineContainer = Color(0xFF103D21),
    )

    else -> KuviColors(
        isDark = true,
        blobs = listOf(Color(0xB38F211E), Color(0x8C731A3B), Color(0x737A2D0A)),
        cardGlass = Color(0xFF2D1E1D).copy(alpha = 0.82f),
        chromeGlass = Color(0xFF2B1D1C).copy(alpha = 0.76f),
        softGlass = Color(0xFF2B1D1C).copy(alpha = 0.60f),
        sheetGlass = Color(0xFF281A19).copy(alpha = 0.97f),
        glassBorder = Color.White.copy(alpha = 0.10f),
        glassHighlight = Color.White.copy(alpha = 0.26f),
        glassSheen = Color.White.copy(alpha = 0.14f),
        glassShadow = Color.Black.copy(alpha = 0.42f),
        hazeTint = Color(0xFF2C1D1C).copy(alpha = 0.56f),
        hazeFallback = Color(0xFF2C1D1C).copy(alpha = 0.92f),
        online = Color(0xFF8CD9A6),
        onlineContainer = Color(0xFF1C4A2E).copy(alpha = 0.92f),
        onOnlineContainer = Color(0xFFBDF2CE),
    )
}
