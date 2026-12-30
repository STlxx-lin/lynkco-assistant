package com.lynkco.assistant.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Apple pure-white gallery palette (4-step neutral + 1 global accent).
 */
data class GalleryPalette(
    val background: Color,
    val surface: Color,
    val surfacePressed: Color,
    val border: Color,
    val borderStrong: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accent: Color,
    val accentPressed: Color,
    val accentTint: Color,
    val danger: Color,
    val dangerTint: Color,
    val dangerBorder: Color,
    val ok: Color,
    val onAccent: Color,
    val onInk: Color,
    val dockBackground: Color,
    val track: Color,
    val thumb: Color,
    val inkPressed: Color,
    val handle: Color,
)

private val LightGalleryPalette = GalleryPalette(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF5F5F7),
    surfacePressed = Color(0xFFEAEAEF),
    border = Color(0x14111113),
    borderStrong = Color(0x29111113),
    ink = Color(0xFF111113),
    inkSecondary = Color(0x8C111113),
    inkTertiary = Color(0x57111113),
    accent = Color(0xFFE8521A),
    accentPressed = Color(0xFFCC4412),
    accentTint = Color(0x17E8521A),
    danger = Color(0xFFD93025),
    dangerTint = Color(0x12D93025),
    dangerBorder = Color(0x3DD93025),
    ok = Color(0xFF18794E),
    onAccent = Color.White,
    onInk = Color.White,
    dockBackground = Color(0xF5FFFFFF),
    track = Color(0x17111113),
    thumb = Color.White,
    inkPressed = Color(0xFF26262A),
    handle = Color(0x29111113),
)

private val DarkGalleryPalette = GalleryPalette(
    background = Color(0xFF0E0E10),
    surface = Color(0xFF1C1C1E),
    surfacePressed = Color(0xFF2C2C2E),
    border = Color(0x1FFFFFFF),
    borderStrong = Color(0x38FFFFFF),
    ink = Color(0xFFF5F5F7),
    inkSecondary = Color(0xB3F5F5F7),
    inkTertiary = Color(0x7AF5F5F7),
    accent = Color(0xFFFF6B35),
    accentPressed = Color(0xFFE8521A),
    accentTint = Color(0x29FF6B35),
    danger = Color(0xFFFF6B5E),
    dangerTint = Color(0x24FF6B5E),
    dangerBorder = Color(0x4DFF6B5E),
    ok = Color(0xFF34C77B),
    onAccent = Color(0xFF111113),
    onInk = Color(0xFF111113),
    dockBackground = Color(0xF2161618),
    track = Color(0x24FFFFFF),
    thumb = Color(0xFFF5F5F7),
    inkPressed = Color(0xFFD9D9DE),
    handle = Color(0x38FFFFFF),
)

val LocalGalleryPalette = staticCompositionLocalOf { LightGalleryPalette }

/**
 * 主题化颜色 token：所有取值来自 [LocalGalleryPalette]，深浅色自动切换。
 * 现有界面继续使用 `GalleryColors.X` 即可，无需逐个改写调用点。
 */
object GalleryColors {
    val Background: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.background
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.surface
    val SurfacePressed: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.surfacePressed
    val Border: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.border
    val BorderStrong: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.borderStrong
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.ink
    val InkSecondary: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.inkSecondary
    val InkTertiary: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.inkTertiary
    val Accent: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.accent
    val AccentPressed: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.accentPressed
    val AccentTint: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.accentTint
    val Danger: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.danger
    val DangerTint: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.dangerTint
    val DangerBorder: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.dangerBorder
    val Ok: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.ok
    val OnAccent: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.onAccent
    val OnInk: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.onInk
    val DockBackground: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.dockBackground
    val Track: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.track
    val Thumb: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.thumb
    val InkPressed: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.inkPressed
    val Handle: Color @Composable @ReadOnlyComposable get() = LocalGalleryPalette.current.handle
}

/**
 * Restrained deceleration curve: cubic-bezier(0.22, 1, 0.36, 1).
 */
val RamsEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/* ==================== 间距阶梯 ==================== */

/**
 * 4 栅格间距阶梯。页面内所有 padding / spacedBy / Spacer 统一从这里取值，
 * 不再散落 3 / 5 / 7 / 9 / 13 / 15 / 18 / 22 / 26 / 28 这类非栅格魔法值。
 */
object GallerySpacing {
    val s4 = 4.dp
    val s6 = 6.dp
    val s8 = 8.dp
    val s12 = 12.dp
    val s16 = 16.dp
    val s20 = 20.dp
    val s24 = 24.dp
    val s32 = 32.dp
}

/** `GallerySurface` 内部统一内边距。 */
val GalleryCardPadding = GallerySpacing.s16

/** 同一页内相邻 section 的纵向间距。 */
val GallerySectionGap = GallerySpacing.s20

/** 正文最大宽度：平板与横屏下保持可读行宽，避免单行拉满整屏。 */
val GalleryContentMaxWidth = 640.dp

/** 最小可点击高度（Material 无障碍建议 48dp）。 */
val GalleryMinTouchTarget = 48.dp

/**
 * 旧引用保留：默认中等宽度下的水平内边距。
 * 页面请改用 [rememberGalleryHorizontalPadding] 以获得随宽度分级的内边距。
 */
val GalleryHorizontalPadding = 24.dp

/**
 * 随屏幕宽度分级的水平内边距：compact 20 / medium 24 / expanded 32。
 */
@Composable
fun rememberGalleryHorizontalPadding(): Dp {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return remember(widthDp) {
        when {
            widthDp < 600 -> GallerySpacing.s20
            widthDp < 840 -> GallerySpacing.s24
            else -> GallerySpacing.s32
        }
    }
}

/* ==================== 字号阶梯 ==================== */

private val GallerySans = FontFamily.SansSerif

/**
 * 语义化字号 token。每个 token 自带 fontSize + lineHeight + letterSpacing + fontWeight，
 * 数值类 token 内置 `tnum` 等宽数字。
 *
 * 全站只允许使用这些 token（外加 [GalleryTypography] 的 displayLarge），
 * 禁止再写 `.copy(fontSize = X.sp)`——那会连带沿用基础样式的 lineHeight，
 * 造成 23sp 字号配 24sp 行高的挤压问题。
 */
object GalleryType {
    /** 超大数值（剩余续航等），48/52。 */
    val hero = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum",
    )

    /** 页面级大数值，28/34。 */
    val numXL = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
    )

    /** 指标大数字（资产四宫格、遥测、油耗），23/28。 */
    val numL = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum",
    )

    /** 次级指标数字，19/24。 */
    val numM = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
    )

    val titleL = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    )

    val titleM = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp,
    )

    val titleS = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    )

    val bodyL = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    val bodyM = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )

    val bodyS = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    val labelL = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    )

    val labelM = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    val labelS = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    )
}

fun TextStyle.tnum(): TextStyle = copy(fontFeatureSettings = "tnum")

private fun galleryColorScheme(palette: GalleryPalette, dark: Boolean): ColorScheme {
    fun build(
        primary: Color, onPrimary: Color, primaryContainer: Color, onPrimaryContainer: Color,
        secondary: Color, onSecondary: Color, secondaryContainer: Color, onSecondaryContainer: Color,
        tertiary: Color, onTertiary: Color, background: Color, onBackground: Color,
        surface: Color, onSurface: Color, surfaceVariant: Color, onSurfaceVariant: Color,
        surfaceContainerLowest: Color, surfaceContainerLow: Color, surfaceContainer: Color,
        surfaceContainerHigh: Color, surfaceContainerHighest: Color, outline: Color,
        outlineVariant: Color, error: Color, onError: Color, errorContainer: Color, onErrorContainer: Color,
    ): ColorScheme = if (dark) {
        darkColorScheme(
            primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer, secondary = secondary, onSecondary = onSecondary,
            secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary, onTertiary = onTertiary, background = background, onBackground = onBackground,
            surface = surface, onSurface = onSurface, surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant, surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow, surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh, surfaceContainerHighest = surfaceContainerHighest,
            outline = outline, outlineVariant = outlineVariant, error = error, onError = onError,
            errorContainer = errorContainer, onErrorContainer = onErrorContainer,
        )
    } else {
        lightColorScheme(
            primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer, secondary = secondary, onSecondary = onSecondary,
            secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary, onTertiary = onTertiary, background = background, onBackground = onBackground,
            surface = surface, onSurface = onSurface, surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant, surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow, surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh, surfaceContainerHighest = surfaceContainerHighest,
            outline = outline, outlineVariant = outlineVariant, error = error, onError = onError,
            errorContainer = errorContainer, onErrorContainer = onErrorContainer,
        )
    }
    return build(
        primary = palette.accent, onPrimary = palette.onAccent,
        primaryContainer = palette.accentTint, onPrimaryContainer = palette.accent,
        secondary = palette.ink, onSecondary = palette.onInk,
        secondaryContainer = palette.surface, onSecondaryContainer = palette.ink,
        tertiary = palette.inkSecondary, onTertiary = palette.onInk,
        background = palette.background, onBackground = palette.ink,
        surface = palette.background, onSurface = palette.ink,
        surfaceVariant = palette.surface, onSurfaceVariant = palette.inkSecondary,
        surfaceContainerLowest = palette.background, surfaceContainerLow = palette.surface,
        surfaceContainer = palette.surface, surfaceContainerHigh = palette.surface,
        surfaceContainerHighest = palette.surfacePressed,
        outline = palette.borderStrong, outlineVariant = palette.border,
        error = palette.danger, onError = palette.onAccent,
        errorContainer = palette.dangerTint, onErrorContainer = palette.danger,
    )
}

/**
 * Material 映射全部指向 [GalleryType]，保证 `MaterialTheme.typography.*` 与显式 token 完全一致。
 */
private val GalleryTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = GallerySans,
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 58.sp,
        letterSpacing = (-1.8).sp,
        fontFeatureSettings = "tnum",
    ),
    displayMedium = GalleryType.hero,
    headlineMedium = GalleryType.numXL,
    titleLarge = GalleryType.titleL,
    titleMedium = GalleryType.titleM,
    titleSmall = GalleryType.titleS,
    bodyLarge = GalleryType.bodyL,
    bodyMedium = GalleryType.bodyM,
    bodySmall = GalleryType.bodyS,
    labelLarge = GalleryType.labelL,
    labelMedium = GalleryType.labelM,
    labelSmall = GalleryType.labelS,
)

private val GalleryShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun LynkCoGalleryTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkGalleryPalette else LightGalleryPalette
    val colorScheme = remember(darkTheme) { galleryColorScheme(palette, darkTheme) }
    CompositionLocalProvider(LocalGalleryPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GalleryTypography,
            shapes = GalleryShapes,
            content = content,
        )
    }
}
