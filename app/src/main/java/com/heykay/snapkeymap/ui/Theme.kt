package com.heykay.snapkeymap.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.heykay.snapkeymap.Config
import com.heykay.snapkeymap.ThemeColors
import com.heykay.snapkeymap.ThemeMode

val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "System default"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
    }

val ThemeMode.icon: ImageVector
    get() = when (this) {
        ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
    }

val ThemeColors.label: String
    get() = when (this) {
        ThemeColors.WALLPAPER -> "Wallpaper"
        ThemeColors.BLUE -> "Blue"
        ThemeColors.GREEN -> "Green"
        ThemeColors.AMBER -> "Amber"
        ThemeColors.MONO -> "Monochrome"
        ThemeColors.OCEAN -> "Ocean"
        ThemeColors.VIOLET -> "Violet"
        ThemeColors.ROSE -> "Rose"
        ThemeColors.CRIMSON -> "Crimson"
        ThemeColors.SLATE -> "Slate"
        ThemeColors.LIME -> "Lime"
    }

val availableThemeColors: List<ThemeColors> =
    ThemeColors.entries.filter { shownThemeColors(it, Build.VERSION.SDK_INT) == it }

@Composable
fun resolveDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun themeColorScheme(colors: ThemeColors, dark: Boolean, pureBlack: Boolean): ColorScheme {
    val context = LocalContext.current
    val shown = shownThemeColors(colors, Build.VERSION.SDK_INT)
    val scheme = if (shown == ThemeColors.WALLPAPER && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        presetScheme(shown, dark)
    }
    return if (dark && pureBlack) {
        scheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceDim = Color.Black,
            surfaceContainerLowest = Color.Black,
        )
    } else {
        scheme
    }
}

@Composable
fun SnapTheme(config: Config, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = themeColorScheme(config.themeColors, resolveDark(config.theme), config.pureBlack),
        content = content,
    )
}

internal fun presetScheme(colors: ThemeColors, dark: Boolean): ColorScheme = when (colors) {
    ThemeColors.WALLPAPER, ThemeColors.BLUE -> if (dark) {
        darkColorScheme(
            primary = Color(0xFFB5C4FF), onPrimary = Color(0xFF00297A), primaryContainer = Color(0xFF0657EA),
            onPrimaryContainer = Color(0xFFDBE1FF), inversePrimary = Color(0xFF0051DF), secondary = Color(0xFFB5C4FF),
            onSecondary = Color(0xFF152C69), secondaryContainer = Color(0xFF2F4381), onSecondaryContainer = Color(0xFF9FB3F8),
            tertiary = Color(0xFFF0B0FF), onTertiary = Color(0xFF54006D), tertiaryContainer = Color(0xFF9A33BB),
            onTertiaryContainer = Color(0xFFFBD7FF), background = Color(0xFF11131B), onBackground = Color(0xFFE1E1EE),
            surface = Color(0xFF11131B), onSurface = Color(0xFFE1E1EE), surfaceVariant = Color(0xFF434655),
            onSurfaceVariant = Color(0xFFC3C5D8), surfaceTint = Color(0xFFB5C4FF), inverseSurface = Color(0xFFE1E1EE),
            inverseOnSurface = Color(0xFF2E3039), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFF8D90A1),
            outlineVariant = Color(0xFF434655), scrim = Color(0xFF000000), surfaceBright = Color(0xFF373942),
            surfaceContainer = Color(0xFF1D1F28), surfaceContainerHigh = Color(0xFF282A33), surfaceContainerHighest = Color(0xFF32343E),
            surfaceContainerLow = Color(0xFF191B24), surfaceContainerLowest = Color(0xFF0C0E16), surfaceDim = Color(0xFF11131B),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0042B7), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFF0657EA),
            onPrimaryContainer = Color(0xFFDBE1FF), inversePrimary = Color(0xFFB5C4FF), secondary = Color(0xFF475B9B),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFA5B9FF), onSecondaryContainer = Color(0xFF334886),
            tertiary = Color(0xFF7E0DA0), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFF9A33BB),
            onTertiaryContainer = Color(0xFFFBD7FF), background = Color(0xFFFAF8FF), onBackground = Color(0xFF191B24),
            surface = Color(0xFFFAF8FF), onSurface = Color(0xFF191B24), surfaceVariant = Color(0xFFDFE1F4),
            onSurfaceVariant = Color(0xFF434655), surfaceTint = Color(0xFF0051DF), inverseSurface = Color(0xFF2E3039),
            inverseOnSurface = Color(0xFFF0F0FC), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF737687),
            outlineVariant = Color(0xFFC3C5D8), scrim = Color(0xFF000000), surfaceBright = Color(0xFFFAF8FF),
            surfaceContainer = Color(0xFFEDEDF9), surfaceContainerHigh = Color(0xFFE7E7F3), surfaceContainerHighest = Color(0xFFE1E1EE),
            surfaceContainerLow = Color(0xFFF3F3FF), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFD9D9E5),
        )
    }
    ThemeColors.GREEN -> if (dark) {
        darkColorScheme(
            primary = Color(0xFFA1D39A), onPrimary = Color(0xFF0A390F), primaryContainer = Color(0xFF245024),
            onPrimaryContainer = Color(0xFFBCF0B4), inversePrimary = Color(0xFF3C6939), secondary = Color(0xFFBACCB3),
            onSecondary = Color(0xFF253423), secondaryContainer = Color(0xFF3B4B38), onSecondaryContainer = Color(0xFFD6E8CE),
            tertiary = Color(0xFFA0CFD4), onTertiary = Color(0xFF00363B), tertiaryContainer = Color(0xFF1F4D52),
            onTertiaryContainer = Color(0xFFBCEBF0), background = Color(0xFF10140F), onBackground = Color(0xFFE0E4DB),
            surface = Color(0xFF10140F), onSurface = Color(0xFFE0E4DB), surfaceVariant = Color(0xFF424940),
            onSurfaceVariant = Color(0xFFC2C9BD), surfaceTint = Color(0xFFA1D39A), inverseSurface = Color(0xFFE0E4DB),
            inverseOnSurface = Color(0xFF2D322C), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFF8C9388),
            outlineVariant = Color(0xFF424940), scrim = Color(0xFF000000), surfaceBright = Color(0xFF363A34),
            surfaceContainer = Color(0xFF1D211B), surfaceContainerHigh = Color(0xFF272B25), surfaceContainerHighest = Color(0xFF323630),
            surfaceContainerLow = Color(0xFF191D17), surfaceContainerLowest = Color(0xFF0B0F0A), surfaceDim = Color(0xFF10140F),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF3C6939), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFBCF0B4),
            onPrimaryContainer = Color(0xFF245024), inversePrimary = Color(0xFFA1D39A), secondary = Color(0xFF52634F),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFD6E8CE), onSecondaryContainer = Color(0xFF3B4B38),
            tertiary = Color(0xFF38656A), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFBCEBF0),
            onTertiaryContainer = Color(0xFF1F4D52), background = Color(0xFFF7FBF1), onBackground = Color(0xFF191D17),
            surface = Color(0xFFF7FBF1), onSurface = Color(0xFF191D17), surfaceVariant = Color(0xFFDEE5D8),
            onSurfaceVariant = Color(0xFF424940), surfaceTint = Color(0xFF3C6939), inverseSurface = Color(0xFF2D322C),
            inverseOnSurface = Color(0xFFEFF2E9), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF72796F),
            outlineVariant = Color(0xFFC2C9BD), scrim = Color(0xFF000000), surfaceBright = Color(0xFFF7FBF1),
            surfaceContainer = Color(0xFFECEFE6), surfaceContainerHigh = Color(0xFFE6E9E0), surfaceContainerHighest = Color(0xFFE0E4DB),
            surfaceContainerLow = Color(0xFFF1F5EB), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFD8DBD2),
        )
    }
    ThemeColors.AMBER -> if (dark) {
        darkColorScheme(
            primary = Color(0xFFF9BA72), onPrimary = Color(0xFF482A00), primaryContainer = Color(0xFF663D00),
            onPrimaryContainer = Color(0xFFFFDDBA), inversePrimary = Color(0xFF835414), secondary = Color(0xFFE0C1A3),
            onSecondary = Color(0xFF3F2D17), secondaryContainer = Color(0xFF58432B), onSecondaryContainer = Color(0xFFFDDDBD),
            tertiary = Color(0xFFBDCD9D), onTertiary = Color(0xFF283412), tertiaryContainer = Color(0xFF3E4B26),
            onTertiaryContainer = Color(0xFFD8E9B7), background = Color(0xFF18120C), onBackground = Color(0xFFEEE0D5),
            surface = Color(0xFF18120C), onSurface = Color(0xFFEEE0D5), surfaceVariant = Color(0xFF50453A),
            onSurfaceVariant = Color(0xFFD4C4B5), surfaceTint = Color(0xFFF9BA72), inverseSurface = Color(0xFFEEE0D5),
            inverseOnSurface = Color(0xFF372F27), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFF9D8E81),
            outlineVariant = Color(0xFF50453A), scrim = Color(0xFF000000), surfaceBright = Color(0xFF403830),
            surfaceContainer = Color(0xFF251E17), surfaceContainerHigh = Color(0xFF302921), surfaceContainerHighest = Color(0xFF3B332C),
            surfaceContainerLow = Color(0xFF211A13), surfaceContainerLowest = Color(0xFF130D07), surfaceDim = Color(0xFF18120C),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF835414), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFFFDDBA),
            onPrimaryContainer = Color(0xFF663D00), inversePrimary = Color(0xFFF9BA72), secondary = Color(0xFF715A41),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFFDDDBD), onSecondaryContainer = Color(0xFF58432B),
            tertiary = Color(0xFF55633C), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFD8E9B7),
            onTertiaryContainer = Color(0xFF3E4B26), background = Color(0xFFFFF8F4), onBackground = Color(0xFF211A13),
            surface = Color(0xFFFFF8F4), onSurface = Color(0xFF211A13), surfaceVariant = Color(0xFFF1E0D0),
            onSurfaceVariant = Color(0xFF50453A), surfaceTint = Color(0xFF835414), inverseSurface = Color(0xFF372F27),
            inverseOnSurface = Color(0xFFFDEEE3), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF827568),
            outlineVariant = Color(0xFFD4C4B5), scrim = Color(0xFF000000), surfaceBright = Color(0xFFFFF8F4),
            surfaceContainer = Color(0xFFFAEBE0), surfaceContainerHigh = Color(0xFFF4E6DA), surfaceContainerHighest = Color(0xFFEEE0D5),
            surfaceContainerLow = Color(0xFFFFF1E6), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFE5D8CC),
        )
    }
    ThemeColors.MONO -> if (dark) {
        darkColorScheme(
            primary = Color(0xFFFFFFFF), onPrimary = Color(0xFF1B1B1B), primaryContainer = Color(0xFFD4D4D4),
            onPrimaryContainer = Color(0xFF000000), inversePrimary = Color(0xFF5E5E5E), secondary = Color(0xFFC6C6C6),
            onSecondary = Color(0xFF1B1B1B), secondaryContainer = Color(0xFF474747), onSecondaryContainer = Color(0xFFE2E2E2),
            tertiary = Color(0xFFE2E2E2), onTertiary = Color(0xFF1B1B1B), tertiaryContainer = Color(0xFF919191),
            onTertiaryContainer = Color(0xFF000000), background = Color(0xFF131313), onBackground = Color(0xFFE2E2E2),
            surface = Color(0xFF131313), onSurface = Color(0xFFE2E2E2), surfaceVariant = Color(0xFF474747),
            onSurfaceVariant = Color(0xFFC6C6C6), surfaceTint = Color(0xFFFFFFFF), inverseSurface = Color(0xFFE2E2E2),
            inverseOnSurface = Color(0xFF303030), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFF919191),
            outlineVariant = Color(0xFF474747), scrim = Color(0xFF000000), surfaceBright = Color(0xFF393939),
            surfaceContainer = Color(0xFF1F1F1F), surfaceContainerHigh = Color(0xFF2A2A2A), surfaceContainerHighest = Color(0xFF353535),
            surfaceContainerLow = Color(0xFF1B1B1B), surfaceContainerLowest = Color(0xFF0E0E0E), surfaceDim = Color(0xFF131313),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF000000), onPrimary = Color(0xFFE2E2E2), primaryContainer = Color(0xFF3B3B3B),
            onPrimaryContainer = Color(0xFFFFFFFF), inversePrimary = Color(0xFFC6C6C6), secondary = Color(0xFF5E5E5E),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFD4D4D4), onSecondaryContainer = Color(0xFF1B1B1B),
            tertiary = Color(0xFF3B3B3B), onTertiary = Color(0xFFE2E2E2), tertiaryContainer = Color(0xFF747474),
            onTertiaryContainer = Color(0xFFFFFFFF), background = Color(0xFFF9F9F9), onBackground = Color(0xFF1B1B1B),
            surface = Color(0xFFF9F9F9), onSurface = Color(0xFF1B1B1B), surfaceVariant = Color(0xFFE2E2E2),
            onSurfaceVariant = Color(0xFF474747), surfaceTint = Color(0xFF000000), inverseSurface = Color(0xFF303030),
            inverseOnSurface = Color(0xFFF1F1F1), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002), outline = Color(0xFF777777),
            outlineVariant = Color(0xFFC6C6C6), scrim = Color(0xFF000000), surfaceBright = Color(0xFFF9F9F9),
            surfaceContainer = Color(0xFFEEEEEE), surfaceContainerHigh = Color(0xFFE8E8E8), surfaceContainerHighest = Color(0xFFE2E2E2),
            surfaceContainerLow = Color(0xFFF3F3F3), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFDADADA),
        )
    }
    ThemeColors.OCEAN -> if (dark) {
        darkColorScheme(
            primary = Color(0xFF61DAC8), onPrimary = Color(0xFF003731), primaryContainer = Color(0xFF005048),
            onPrimaryContainer = Color(0xFF7FF6E4), inversePrimary = Color(0xFF006B5F), secondary = Color(0xFF9FD0C7),
            onSecondary = Color(0xFF033731), secondaryContainer = Color(0xFF1F4E47), onSecondaryContainer = Color(0xFFBAEDE3),
            tertiary = Color(0xFF7BD1FA), onTertiary = Color(0xFF003547), tertiaryContainer = Color(0xFF004D66),
            onTertiaryContainer = Color(0xFFC0E8FF), background = Color(0xFF0B1513), onBackground = Color(0xFFDAE5E2),
            surface = Color(0xFF0B1513), onSurface = Color(0xFFDAE5E2), surfaceVariant = Color(0xFF384A47),
            onSurfaceVariant = Color(0xFFB6CBC7), surfaceTint = Color(0xFF61DAC8), inverseSurface = Color(0xFFDAE5E2),
            inverseOnSurface = Color(0xFF2A3230), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFF819591),
            outlineVariant = Color(0xFF384A47), scrim = Color(0xFF000000), surfaceBright = Color(0xFF323B39),
            surfaceContainer = Color(0xFF192120), surfaceContainerHigh = Color(0xFF232C2A), surfaceContainerHighest = Color(0xFF2E3635),
            surfaceContainerLow = Color(0xFF151D1C), surfaceContainerLowest = Color(0xFF04100E), surfaceDim = Color(0xFF0B1513),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF006B5F), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFF7FF6E4),
            onPrimaryContainer = Color(0xFF005048), inversePrimary = Color(0xFF61DAC8), secondary = Color(0xFF38665F),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFBAEDE3), onSecondaryContainer = Color(0xFF1F4E47),
            tertiary = Color(0xFF006686), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFC0E8FF),
            onTertiaryContainer = Color(0xFF004D66), background = Color(0xFFF1FCF9), onBackground = Color(0xFF151D1C),
            surface = Color(0xFFF1FCF9), onSurface = Color(0xFF151D1C), surfaceVariant = Color(0xFFD1E7E3),
            onSurfaceVariant = Color(0xFF384A47), surfaceTint = Color(0xFF006B5F), inverseSurface = Color(0xFF2A3230),
            inverseOnSurface = Color(0xFFE8F3F1), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF677B77),
            outlineVariant = Color(0xFFB6CBC7), scrim = Color(0xFF000000), surfaceBright = Color(0xFFF1FCF9),
            surfaceContainer = Color(0xFFE5F0EE), surfaceContainerHigh = Color(0xFFE0EAE8), surfaceContainerHighest = Color(0xFFDAE5E2),
            surfaceContainerLow = Color(0xFFEBF6F4), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFD2DCDA),
        )
    }
    ThemeColors.VIOLET -> if (dark) {
        darkColorScheme(
            primary = Color(0xFFD7BAFF), onPrimary = Color(0xFF392169), primaryContainer = Color(0xFF533882),
            onPrimaryContainer = Color(0xFFECDCFF), inversePrimary = Color(0xFF6D4F9D), secondary = Color(0xFFCFC1E1),
            onSecondary = Color(0xFF362C45), secondaryContainer = Color(0xFF4D425D), onSecondaryContainer = Color(0xFFEBDDFE),
            tertiary = Color(0xFFFFB1C0), onTertiary = Color(0xFF5A182B), tertiaryContainer = Color(0xFF743041),
            onTertiaryContainer = Color(0xFFFFD9DF), background = Color(0xFF151218), onBackground = Color(0xFFE4E1E8),
            surface = Color(0xFF151218), onSurface = Color(0xFFE4E1E8), surfaceVariant = Color(0xFF4A4550),
            onSurfaceVariant = Color(0xFFCAC4D2), surfaceTint = Color(0xFFD7BAFF), inverseSurface = Color(0xFFE4E1E8),
            inverseOnSurface = Color(0xFF322F35), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFF948E9C),
            outlineVariant = Color(0xFF4A4550), scrim = Color(0xFF000000), surfaceBright = Color(0xFF3B383E),
            surfaceContainer = Color(0xFF211F24), surfaceContainerHigh = Color(0xFF2B292E), surfaceContainerHighest = Color(0xFF363439),
            surfaceContainerLow = Color(0xFF1D1B20), surfaceContainerLowest = Color(0xFF100D14), surfaceDim = Color(0xFF151218),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF6D4F9D), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFECDCFF),
            onPrimaryContainer = Color(0xFF533882), inversePrimary = Color(0xFFD7BAFF), secondary = Color(0xFF655975),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFEBDDFE), onSecondaryContainer = Color(0xFF4D425D),
            tertiary = Color(0xFF8F4858), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFFFD9DF),
            onTertiaryContainer = Color(0xFF743041), background = Color(0xFFFBF8FF), onBackground = Color(0xFF1D1B20),
            surface = Color(0xFFFBF8FF), onSurface = Color(0xFF1D1B20), surfaceVariant = Color(0xFFE7E0EE),
            onSurfaceVariant = Color(0xFF4A4550), surfaceTint = Color(0xFF6D4F9D), inverseSurface = Color(0xFF322F35),
            inverseOnSurface = Color(0xFFF3EFF7), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF7B7582),
            outlineVariant = Color(0xFFCAC4D2), scrim = Color(0xFF000000), surfaceBright = Color(0xFFFBF8FF),
            surfaceContainer = Color(0xFFF0ECF4), surfaceContainerHigh = Color(0xFFEAE7EE), surfaceContainerHighest = Color(0xFFE4E1E8),
            surfaceContainerLow = Color(0xFFF6F2FA), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFDCD9E0),
        )
    }
    ThemeColors.ROSE -> if (dark) {
        darkColorScheme(
            primary = Color(0xFFFFB2BC), onPrimary = Color(0xFF660026), primaryContainer = Color(0xFF881A3A),
            onPrimaryContainer = Color(0xFFFFD9DD), inversePrimary = Color(0xFFA43751), secondary = Color(0xFFEABBC0),
            onSecondary = Color(0xFF4A262C), secondaryContainer = Color(0xFF623C42), onSecondaryContainer = Color(0xFFFFD9DD),
            tertiary = Color(0xFFECBE8E), onTertiary = Color(0xFF472A00), tertiaryContainer = Color(0xFF614016),
            onTertiaryContainer = Color(0xFFFFDDBB), background = Color(0xFF191112), onBackground = Color(0xFFEBE0E1),
            surface = Color(0xFF191112), onSurface = Color(0xFFEBE0E1), surfaceVariant = Color(0xFF544244),
            onSurfaceVariant = Color(0xFFD7C1C4), surfaceTint = Color(0xFFFFB2BC), inverseSurface = Color(0xFFEBE0E1),
            inverseOnSurface = Color(0xFF372E2F), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFFA08C8E),
            outlineVariant = Color(0xFF544244), scrim = Color(0xFF000000), surfaceBright = Color(0xFF403738),
            surfaceContainer = Color(0xFF251E1E), surfaceContainerHigh = Color(0xFF302829), surfaceContainerHighest = Color(0xFF3B3334),
            surfaceContainerLow = Color(0xFF211A1A), surfaceContainerLowest = Color(0xFF160B0D), surfaceDim = Color(0xFF191112),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFA43751), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFFFD9DD),
            onPrimaryContainer = Color(0xFF881A3A), inversePrimary = Color(0xFFFFB2BC), secondary = Color(0xFF7C5359),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFFFD9DD), onSecondaryContainer = Color(0xFF623C42),
            tertiary = Color(0xFF7B572C), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFFFDDBB),
            onTertiaryContainer = Color(0xFF614016), background = Color(0xFFFFF8F8), onBackground = Color(0xFF211A1A),
            surface = Color(0xFFFFF8F8), onSurface = Color(0xFF211A1A), surfaceVariant = Color(0xFFF3DDE0),
            onSurfaceVariant = Color(0xFF544244), surfaceTint = Color(0xFFA43751), inverseSurface = Color(0xFF372E2F),
            inverseOnSurface = Color(0xFFF9EEEF), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF867274),
            outlineVariant = Color(0xFFD7C1C4), scrim = Color(0xFF000000), surfaceBright = Color(0xFFFFF8F8),
            surfaceContainer = Color(0xFFF6EBEC), surfaceContainerHigh = Color(0xFFF1E6E7), surfaceContainerHighest = Color(0xFFEBE0E1),
            surfaceContainerLow = Color(0xFFFCF1F2), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFE2D7D8),
        )
    }
    ThemeColors.CRIMSON -> if (dark) {
        darkColorScheme(
            primary = Color(0xFFFFB4A8), onPrimary = Color(0xFF690007), primaryContainer = Color(0xFF8F0F15),
            onPrimaryContainer = Color(0xFFFFDAD4), inversePrimary = Color(0xFFAD312B), secondary = Color(0xFFE9BCB4),
            onSecondary = Color(0xFF492722), secondaryContainer = Color(0xFF613E38), onSecondaryContainer = Color(0xFFFFDAD4),
            tertiary = Color(0xFFD8C68B), onTertiary = Color(0xFF393000), tertiaryContainer = Color(0xFF514611),
            onTertiaryContainer = Color(0xFFF5E2A5), background = Color(0xFF1A1110), onBackground = Color(0xFFEBE0DE),
            surface = Color(0xFF1A1110), onSurface = Color(0xFFEBE0DE), surfaceVariant = Color(0xFF544340),
            onSurfaceVariant = Color(0xFFD7C2BE), surfaceTint = Color(0xFFFFB4A8), inverseSurface = Color(0xFFEBE0DE),
            inverseOnSurface = Color(0xFF372F2D), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFFA08C89),
            outlineVariant = Color(0xFF544340), scrim = Color(0xFF000000), surfaceBright = Color(0xFF403736),
            surfaceContainer = Color(0xFF251E1D), surfaceContainerHigh = Color(0xFF302827), surfaceContainerHighest = Color(0xFF3B3331),
            surfaceContainerLow = Color(0xFF211A19), surfaceContainerLowest = Color(0xFF160C09), surfaceDim = Color(0xFF1A1110),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFAD312B), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFFFDAD4),
            onPrimaryContainer = Color(0xFF8F0F15), inversePrimary = Color(0xFFFFB4A8), secondary = Color(0xFF7B554F),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFFFDAD4), onSecondaryContainer = Color(0xFF613E38),
            tertiary = Color(0xFF6B5E28), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFF5E2A5),
            onTertiaryContainer = Color(0xFF514611), background = Color(0xFFFFF8F6), onBackground = Color(0xFF211A19),
            surface = Color(0xFFFFF8F6), onSurface = Color(0xFF211A19), surfaceVariant = Color(0xFFF3DEDA),
            onSurfaceVariant = Color(0xFF544340), surfaceTint = Color(0xFFAD312B), inverseSurface = Color(0xFF372F2D),
            inverseOnSurface = Color(0xFFF9EEEC), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF857370),
            outlineVariant = Color(0xFFD7C2BE), scrim = Color(0xFF000000), surfaceBright = Color(0xFFFFF8F6),
            surfaceContainer = Color(0xFFF6ECEA), surfaceContainerHigh = Color(0xFFF1E6E4), surfaceContainerHighest = Color(0xFFEBE0DE),
            surfaceContainerLow = Color(0xFFFCF1EF), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFE2D8D6),
        )
    }
    ThemeColors.SLATE -> if (dark) {
        darkColorScheme(
            primary = Color(0xFF96CFE8), onPrimary = Color(0xFF003545), primaryContainer = Color(0xFF004D63),
            onPrimaryContainer = Color(0xFFBBE9FF), inversePrimary = Color(0xFF28657C), secondary = Color(0xFFB3CAD6),
            onSecondary = Color(0xFF1E333C), secondaryContainer = Color(0xFF354A53), onSecondaryContainer = Color(0xFFCEE6F2),
            tertiary = Color(0xFFC7C2E8), onTertiary = Color(0xFF2F2D4A), tertiaryContainer = Color(0xFF464362),
            onTertiaryContainer = Color(0xFFE3DFFF), background = Color(0xFF0C1518), onBackground = Color(0xFFDBE4E9),
            surface = Color(0xFF0C1518), onSurface = Color(0xFFDBE4E9), surfaceVariant = Color(0xFF394951),
            onSurfaceVariant = Color(0xFFB7C9D3), surfaceTint = Color(0xFF96CFE8), inverseSurface = Color(0xFFDBE4E9),
            inverseOnSurface = Color(0xFF2A3135), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFF82939C),
            outlineVariant = Color(0xFF394951), scrim = Color(0xFF000000), surfaceBright = Color(0xFF333A3E),
            surfaceContainer = Color(0xFF1A2124), surfaceContainerHigh = Color(0xFF242B2F), surfaceContainerHighest = Color(0xFF2E3639),
            surfaceContainerLow = Color(0xFF161D20), surfaceContainerLowest = Color(0xFF051014), surfaceDim = Color(0xFF0C1518),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF28657C), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFBBE9FF),
            onPrimaryContainer = Color(0xFF004D63), inversePrimary = Color(0xFF96CFE8), secondary = Color(0xFF4C626C),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFCEE6F2), onSecondaryContainer = Color(0xFF354A53),
            tertiary = Color(0xFF5E5B7B), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFE3DFFF),
            onTertiaryContainer = Color(0xFF464362), background = Color(0xFFF2FBFF), onBackground = Color(0xFF161D20),
            surface = Color(0xFFF2FBFF), onSurface = Color(0xFF161D20), surfaceVariant = Color(0xFFD3E5EF),
            onSurfaceVariant = Color(0xFF394951), surfaceTint = Color(0xFF28657C), inverseSurface = Color(0xFF2A3135),
            inverseOnSurface = Color(0xFFE9F2F7), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF687A82),
            outlineVariant = Color(0xFFB7C9D3), scrim = Color(0xFF000000), surfaceBright = Color(0xFFF2FBFF),
            surfaceContainer = Color(0xFFE6EFF4), surfaceContainerHigh = Color(0xFFE0EAEE), surfaceContainerHighest = Color(0xFFDBE4E9),
            surfaceContainerLow = Color(0xFFECF5FA), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFD2DBE0),
        )
    }
    ThemeColors.LIME -> if (dark) {
        darkColorScheme(
            primary = Color(0xFFCFCA6D), onPrimary = Color(0xFF333200), primaryContainer = Color(0xFF494900),
            onPrimaryContainer = Color(0xFFECE687), inversePrimary = Color(0xFF616200), secondary = Color(0xFFCCC8A6),
            onSecondary = Color(0xFF333116), secondaryContainer = Color(0xFF4A482B), onSecondaryContainer = Color(0xFFE8E4C1),
            tertiary = Color(0xFF8AD6B4), onTertiary = Color(0xFF003826), tertiaryContainer = Color(0xFF005138),
            onTertiaryContainer = Color(0xFFA6F2D0), background = Color(0xFF15130C), onBackground = Color(0xFFE4E3DB),
            surface = Color(0xFF15130C), onSurface = Color(0xFFE4E3DB), surfaceVariant = Color(0xFF49473B),
            onSurfaceVariant = Color(0xFFC9C7B8), surfaceTint = Color(0xFFCFCA6D), inverseSurface = Color(0xFFE4E3DB),
            inverseOnSurface = Color(0xFF31312B), error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), outline = Color(0xFF939183),
            outlineVariant = Color(0xFF49473B), scrim = Color(0xFF000000), surfaceBright = Color(0xFF3A3933),
            surfaceContainer = Color(0xFF20201A), surfaceContainerHigh = Color(0xFF2B2A24), surfaceContainerHighest = Color(0xFF36352F),
            surfaceContainerLow = Color(0xFF1C1C16), surfaceContainerLowest = Color(0xFF100E05), surfaceDim = Color(0xFF15130C),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF616200), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFECE687),
            onPrimaryContainer = Color(0xFF494900), inversePrimary = Color(0xFFCFCA6D), secondary = Color(0xFF625F42),
            onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFE8E4C1), onSecondaryContainer = Color(0xFF4A482B),
            tertiary = Color(0xFF1D6B4E), onTertiary = Color(0xFFFFFFFF), tertiaryContainer = Color(0xFFA6F2D0),
            onTertiaryContainer = Color(0xFF005138), background = Color(0xFFFBF9F2), onBackground = Color(0xFF1C1C16),
            surface = Color(0xFFFBF9F2), onSurface = Color(0xFF1C1C16), surfaceVariant = Color(0xFFE5E3D3),
            onSurfaceVariant = Color(0xFF49473B), surfaceTint = Color(0xFF616200), inverseSurface = Color(0xFF31312B),
            inverseOnSurface = Color(0xFFF2F1E9), error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A), outline = Color(0xFF79776A),
            outlineVariant = Color(0xFFC9C7B8), scrim = Color(0xFF000000), surfaceBright = Color(0xFFFBF9F2),
            surfaceContainer = Color(0xFFEFEEE6), surfaceContainerHigh = Color(0xFFEAE8E1), surfaceContainerHighest = Color(0xFFE4E3DB),
            surfaceContainerLow = Color(0xFFF5F4EC), surfaceContainerLowest = Color(0xFFFFFFFF), surfaceDim = Color(0xFFDBDAD2),
        )
    }
}
