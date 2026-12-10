package com.aura.player.ui

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.player.data.CustomTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class UiStyle(val title: String, val desc: String) {
    FLAT("Flat 2026", "Чистые плоские формы и чёткие линии"),
    GLASS("Glassmorphism", "Матовое стекло, неон и розовый ореол"),
    RETRO_ANALOG("Retro Analog", "Шлифованный металл, VU-стрелки и механика"),
    LIGHT_MINIMAL("Light Minimal", "Тёплый светлый минимализм и пастель"),
    CYBER_OLED("Cyber OLED", "Чистый чёрный OLED, неон и микросхемы"),
    SOFT("Мягкий 3D", "Тактильный объём и плавные скругления"),
    RETRO("Hi-Fi Ретро", "Индустриальный стиль аудиодеки");

    companion object {
        val signatureDesigns: List<UiStyle> = listOf(GLASS, RETRO_ANALOG, LIGHT_MINIMAL, CYBER_OLED)
        fun fromName(name: String): UiStyle = entries.firstOrNull { it.name == name } ?: FLAT
    }
}

enum class AuraTheme(val title: String, val accent: Color, val secondary: Color) {
    STUDIO("Студия", Color(0xFFEF627F), Color(0xFFFFAE91)),
    MOON("Лунный свет", Color(0xFFADA3FF), Color(0xFF7DCAFA)),
    REEF("Морское стекло", Color(0xFF55DAB8), Color(0xFF6CADEE)),
    SAFFRON("Шафран", Color(0xFFF5B85F), Color(0xFFE8896C)),
    COBALT("Кобальт", Color(0xFF3B82F6), Color(0xFF60A5FA)),
    VIOLET("Индиго", Color(0xFF7C5CFF), Color(0xFFA78BFA)),
    EMERALD("Изумруд", Color(0xFF10B981), Color(0xFF34D399)),
    CORAL("Коралл", Color(0xFFF43F5E), Color(0xFFFB7185)),
    AMBER("Янтарь", Color(0xFFF59E0B), Color(0xFFFBBF24)),
    TEAL("Бирюза", Color(0xFF06B6D4), Color(0xFF22D3EE)),
    RETRO("Кассета 80-х", Color(0xFFEA580C), Color(0xFFFB923C)),
    CRIMSON("Рубин", Color(0xFFE11D48), Color(0xFFF43F5E)),
    MONO("Монохром", Color(0xFFE5E7EB), Color(0xFF9CA3AF)),
    DYNAMIC("Material You", Color(0xFF3B82F6), Color(0xFF60A5FA));

    companion object {
        fun fromName(name: String): AuraTheme = entries.firstOrNull { it.name == name } ?: COBALT
    }
}

@Immutable
data class AuraColors(
    val style: UiStyle,
    val accent: Color,
    val accentSoft: Color,
    val accent2: Color,
    val onAccent: Color,
    val bg: Color,
    val surface: Color,
    val surfaceSolid: Color,
    val surface2: Color,
    val border: Color,
    val highlight: Color,
    val text: Color,
    val textDim: Color,
    val danger: Color,
    val dark: Boolean,
    val cardRadius: Dp,
    val controlRadius: Dp,
    val borderWidth: Dp,
)

val LocalAura = staticCompositionLocalOf {
    AuraColors(
        style = UiStyle.FLAT,
        accent = Color(0xFF3B82F6),
        accentSoft = Color(0xFF3B82F6).copy(alpha = 0.14f),
        accent2 = Color(0xFF60A5FA),
        onAccent = Color.White,
        bg = Color(0xFF0D0E12),
        surface = Color(0xFF15171E),
        surfaceSolid = Color(0xFF15171E),
        surface2 = Color(0xFF1E212B),
        border = Color(0xFF292D3A),
        highlight = Color.White.copy(alpha = 0.08f),
        text = Color(0xFFF4F5F8),
        textDim = Color(0xFF8B90A3),
        danger = Color(0xFFEF4444),
        dark = true,
        cardRadius = 14.dp,
        controlRadius = 11.dp,
        borderWidth = 1.dp,
    )
}

private val AuraType = Typography(
    displaySmall = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 13.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
)

@Composable
fun AuraAppTheme(
    theme: AuraTheme,
    customTheme: CustomTheme?,
    style: UiStyle,
    darkMode: Int,
    amoled: Boolean,
    adaptiveAccent: Color?,
    content: @Composable (dark: Boolean) -> Unit,
) {
    val dark = when {
        style == UiStyle.CYBER_OLED -> true
        style == UiStyle.LIGHT_MINIMAL -> false
        style == UiStyle.RETRO_ANALOG -> false
        customTheme != null -> customTheme.isDark
        else -> when (darkMode) { 1 -> true; 2 -> false; else -> isSystemInDarkTheme() }
    }
    val ctx = LocalContext.current
    val dyn: ColorScheme? = if (customTheme == null && theme == AuraTheme.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        (if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)) else null

    var p = when {
        style == UiStyle.RETRO_ANALOG && customTheme == null -> Color(0xFFE86A42)
        style == UiStyle.LIGHT_MINIMAL && customTheme == null -> Color(0xFFEA8A7F)
        style == UiStyle.CYBER_OLED && customTheme == null -> Color(0xFFD946EF)
        customTheme != null -> Color(customTheme.accentArgb)
        dyn != null -> dyn.primary
        theme == AuraTheme.MONO -> if (dark) Color(0xFFF4F5F8) else Color(0xFF14161D)
        else -> theme.accent
    }
    var s = when {
        style == UiStyle.RETRO_ANALOG && customTheme == null -> Color(0xFFFFA952)
        style == UiStyle.LIGHT_MINIMAL && customTheme == null -> Color(0xFFF5B7AE)
        style == UiStyle.CYBER_OLED && customTheme == null -> Color(0xFF22D3EE)
        customTheme != null -> Color(customTheme.secondaryArgb)
        dyn != null -> dyn.secondary
        else -> theme.secondary
    }
    if (adaptiveAccent != null && customTheme == null && theme != AuraTheme.MONO &&
        style !in listOf(UiStyle.RETRO_ANALOG, UiStyle.LIGHT_MINIMAL, UiStyle.CYBER_OLED)
    ) {
        p = adaptiveAccent
        s = adaptiveAccent
    }
    if (!dark && p.luminance() > 0.58f && theme != AuraTheme.MONO && customTheme == null && style != UiStyle.LIGHT_MINIMAL) {
        p = p.copy(red = p.red * 0.68f, green = p.green * 0.68f, blue = p.blue * 0.68f)
    }

    val accent by animateColorAsState(p, tween(220), label = "accent")
    val accent2 by animateColorAsState(s, tween(220), label = "accent2")

    val rawBg = when {
        style == UiStyle.CYBER_OLED -> Color(0xFF000000)
        style == UiStyle.LIGHT_MINIMAL -> Color(0xFFFAF5F2)
        style == UiStyle.RETRO_ANALOG -> Color(0xFFBEB9AF)
        dark && amoled -> Color(0xFF000000)
        customTheme != null -> Color(customTheme.bgArgb)
        dark && style == UiStyle.RETRO -> Color(0xFF12110F)
        dark && style == UiStyle.SOFT -> lerp(Color(0xFF141720), accent, 0.05f)
        dark && style == UiStyle.GLASS -> Color(0xFF11111A)
        dark -> lerp(Color(0xFF100F16), accent, 0.055f)
        style == UiStyle.RETRO -> Color(0xFFECE8DF)
        style == UiStyle.SOFT -> lerp(Color(0xFFE9ECF3), accent, 0.04f)
        else -> lerp(Color(0xFFF3F4F7), accent, 0.03f)
    }
    val bg by animateColorAsState(rawBg, tween(220), label = "bg")

    val rawSurfaceSolid = when {
        style == UiStyle.CYBER_OLED -> Color(0xFF07080F)
        style == UiStyle.LIGHT_MINIMAL -> Color(0xFFFFFFFF)
        style == UiStyle.RETRO_ANALOG -> Color(0xFFC9C4BA)
        dark && amoled -> Color(0xFF0E1015)
        customTheme != null -> if (dark) lerp(bg, Color.White, 0.07f) else lerp(bg, Color.White, 0.72f)
        dark && style == UiStyle.RETRO -> Color(0xFF1C1A17)
        dark && style == UiStyle.SOFT -> lerp(Color(0xFF1C202B), accent, 0.05f)
        dark && style == UiStyle.GLASS -> Color(0xFF1E1D2A)
        dark -> lerp(Color(0xFF1B1922), accent, 0.05f)
        style == UiStyle.RETRO -> Color(0xFFF7F4EC)
        style == UiStyle.SOFT -> Color(0xFFF4F6FB)
        else -> Color(0xFFFFFFFF)
    }
    val surfaceSolid by animateColorAsState(rawSurfaceSolid, tween(220), label = "surf")

    val surface = when (style) {
        UiStyle.GLASS -> if (dark) surfaceSolid.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.72f)
        UiStyle.CYBER_OLED -> Color(0xFF06070D)
        else -> surfaceSolid
    }

    val surface2 = when {
        style == UiStyle.CYBER_OLED -> Color(0xFF101322)
        style == UiStyle.LIGHT_MINIMAL -> Color(0xFFF3EAE5)
        style == UiStyle.RETRO_ANALOG -> Color(0xFFA7A298)
        style == UiStyle.GLASS && dark -> Color.White.copy(alpha = 0.09f)
        style == UiStyle.GLASS && !dark -> Color.Black.copy(alpha = 0.055f)
        customTheme != null -> if (dark) lerp(surfaceSolid, Color.White, 0.08f) else lerp(bg, Color.Black, 0.05f)
        dark && amoled -> Color(0xFF171921)
        dark && style == UiStyle.RETRO -> Color(0xFF26231F)
        dark -> lerp(surfaceSolid, Color.White, 0.07f)
        style == UiStyle.RETRO -> Color(0xFFE3DEC9).copy(alpha = 0.7f)
        else -> lerp(bg, Color.Black, 0.045f)
    }

    val border = when {
        style == UiStyle.CYBER_OLED -> Color(0xFF23324D)
        style == UiStyle.LIGHT_MINIMAL -> Color(0xFFE8DDD7)
        style == UiStyle.RETRO_ANALOG -> Color(0xFF847F75)
        style == UiStyle.GLASS && dark -> Color.White.copy(alpha = 0.16f)
        style == UiStyle.GLASS && !dark -> Color.White.copy(alpha = 0.8f)
        style == UiStyle.RETRO && dark -> Color(0xFF3D382F)
        style == UiStyle.RETRO && !dark -> Color(0xFFC2BA9F)
        dark -> lerp(surfaceSolid, Color.White, 0.14f)
        else -> lerp(bg, Color.Black, 0.11f)
    }

    val highlight = when (style) {
        UiStyle.RETRO_ANALOG -> Color.White.copy(alpha = 0.55f)
        UiStyle.CYBER_OLED -> Color(0xFF22D3EE).copy(alpha = 0.35f)
        else -> if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f)
    }
    val text = when {
        style == UiStyle.RETRO_ANALOG -> Color(0xFF1A1917)
        style == UiStyle.LIGHT_MINIMAL -> Color(0xFF1F1A18)
        dark -> Color(0xFFF4F5F8)
        else -> Color(0xFF14151B)
    }
    val textDim = when {
        style == UiStyle.RETRO_ANALOG -> Color(0xFF4D4A44)
        style == UiStyle.LIGHT_MINIMAL -> Color(0xFF8C7E77)
        dark -> Color(0xFF9096AA)
        else -> Color(0xFF5F657A)
    }
    val onAccent = when (style) {
        UiStyle.LIGHT_MINIMAL, UiStyle.CYBER_OLED, UiStyle.RETRO_ANALOG -> Color.White
        else -> if (accent.luminance() > 0.179f) Color.Black else Color.White
    }

    val cardRadius = when (style) {
        UiStyle.FLAT -> 14.dp
        UiStyle.GLASS -> 18.dp
        UiStyle.RETRO_ANALOG -> 8.dp
        UiStyle.LIGHT_MINIMAL -> 16.dp
        UiStyle.CYBER_OLED -> 14.dp
        UiStyle.SOFT -> 22.dp
        UiStyle.RETRO -> 6.dp
    }
    val controlRadius = when (style) {
        UiStyle.FLAT -> 11.dp
        UiStyle.GLASS -> 14.dp
        UiStyle.RETRO_ANALOG -> 7.dp
        UiStyle.LIGHT_MINIMAL -> 12.dp
        UiStyle.CYBER_OLED -> 11.dp
        UiStyle.SOFT -> 16.dp
        UiStyle.RETRO -> 4.dp
    }
    val borderWidth = if (style == UiStyle.RETRO || style == UiStyle.RETRO_ANALOG) 1.4.dp else 1.dp

    val scheme = if (dark) darkColorScheme(
        primary = accent, onPrimary = onAccent, secondary = accent2,
        background = bg, surface = surfaceSolid, surfaceVariant = surface2,
        onBackground = text, onSurface = text, onSurfaceVariant = textDim,
        surfaceContainer = surfaceSolid, surfaceContainerHigh = surface2, outline = border,
    ) else lightColorScheme(
        primary = accent, onPrimary = onAccent, secondary = accent2,
        background = bg, surface = surfaceSolid, surfaceVariant = surface2,
        onBackground = text, onSurface = text, onSurfaceVariant = textDim,
        surfaceContainer = surfaceSolid, surfaceContainerHigh = surface2, outline = border,
    )

    val colors = AuraColors(
        style = style,
        accent = accent,
        accentSoft = accent.copy(alpha = if (dark) 0.18f else 0.13f),
        accent2 = accent2,
        onAccent = onAccent,
        bg = bg,
        surface = surface,
        surfaceSolid = surfaceSolid,
        surface2 = surface2,
        border = border,
        highlight = highlight,
        text = text,
        textDim = textDim,
        danger = if (dark) Color(0xFFF87171) else Color(0xFFDC2626),
        dark = dark,
        cardRadius = cardRadius,
        controlRadius = controlRadius,
        borderWidth = borderWidth,
    )

    CompositionLocalProvider(LocalAura provides colors) {
        MaterialTheme(colorScheme = scheme, typography = AuraType) {
            content(dark)
        }
    }
}

@Composable
fun StyleBackdrop(modifier: Modifier = Modifier) {
    val c = LocalAura.current
    when (c.style) {
        UiStyle.GLASS -> {
            val tr = rememberInfiniteTransition(label = "glassBg")
            val t by tr.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "t")
            val a = if (c.dark) 0.30f else 0.22f
            Canvas(modifier.fillMaxSize()) {
                drawRect(c.bg)
                val r = max(size.width, size.height) * 0.68f
                val p1 = Offset(size.width * (0.22f + 0.14f * cos(t)), size.height * (0.14f + 0.08f * sin(t)))
                val p2 = Offset(size.width * (0.86f + 0.10f * sin(t)), size.height * (0.52f + 0.12f * cos(t)))
                val p3 = Offset(size.width * (0.28f + 0.16f * sin(t + 1.5f)), size.height * (0.92f + 0.06f * cos(t)))
                drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = a), Color.Transparent), p1, r), r, p1)
                drawCircle(Brush.radialGradient(listOf(c.accent2.copy(alpha = a * 0.85f), Color.Transparent), p2, r * 0.85f), r * 0.85f, p2)
                drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = a * 0.65f), Color.Transparent), p3, r * 0.8f), r * 0.8f, p3)
            }
        }
        UiStyle.RETRO_ANALOG -> {
            Canvas(modifier.fillMaxSize()) {
                // Шлифованная алюминиевая лицевая панель аудиодеки с текстурой и винтами
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFFD5D1C8), Color(0xFFC2BDB3), Color(0xFFB4AFA5), Color(0xFFCBC6BC), Color(0xFFA6A197)),
                    ),
                )
                // Тонкая горизонтальная шлифовка металла
                var y = 0f
                val step = 3.dp.toPx()
                var idx = 0
                while (y < size.height) {
                    val alpha = if (idx % 3 == 0) 0.055f else 0.025f
                    drawLine(if (idx % 2 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha), Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                    idx++
                }
                // Горизонтальные стыки металлической панели
                for (frac in floatArrayOf(0.11f, 0.45f, 0.72f)) {
                    val sy = size.height * frac
                    drawLine(Color.Black.copy(alpha = 0.24f), Offset(0f, sy), Offset(size.width, sy), 1.4f)
                    drawLine(Color.White.copy(alpha = 0.42f), Offset(0f, sy + 1.4f), Offset(size.width, sy + 1.4f), 1.2f)
                }
                // Декоративные винты по краям панели
                val sr = 3.2.dp.toPx()
                val pad = 12.dp.toPx()
                for (sy in floatArrayOf(size.height * 0.13f, size.height * 0.43f, size.height * 0.74f)) {
                    for (sx in floatArrayOf(pad, size.width - pad)) {
                        drawCircle(Color(0xFF7A766E), sr, Offset(sx, sy))
                        drawCircle(Color(0xFFCBC6BC), sr * 0.68f, Offset(sx - 0.5f, sy - 0.5f))
                        drawLine(Color(0xFF3A3833), Offset(sx - sr * 0.5f, sy), Offset(sx + sr * 0.5f, sy), 1.1f)
                    }
                }
            }
        }
        UiStyle.CYBER_OLED -> {
            Canvas(modifier.fillMaxSize()) {
                drawRect(Color(0xFF000000))
                val r = max(size.width, size.height) * 0.48f
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFF22D3EE).copy(alpha = 0.10f), Color.Transparent), Offset(size.width * 0.2f, size.height * 0.22f), r),
                    r, Offset(size.width * 0.2f, size.height * 0.22f),
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFFD946EF).copy(alpha = 0.11f), Color.Transparent), Offset(size.width * 0.82f, size.height * 0.78f), r),
                    r, Offset(size.width * 0.82f, size.height * 0.78f),
                )
            }
        }
        UiStyle.LIGHT_MINIMAL -> {
            Canvas(modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFFFCF8F5), Color(0xFFF7EFEA))))
            }
        }
        UiStyle.RETRO -> {
            Canvas(modifier.fillMaxSize()) {
                drawRect(c.bg)
                val step = 22.dp.toPx()
                val dot = c.border.copy(alpha = 0.32f)
                var y = step
                while (y < size.height) {
                    var x = step
                    while (x < size.width) {
                        drawCircle(dot, 1.dp.toPx(), Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
        else -> {
            Canvas(modifier.fillMaxSize()) { drawRect(c.bg) }
        }
    }
}
