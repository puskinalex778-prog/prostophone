package com.aura.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Плоская индустриальная ретро-кассета в стиле 2026 года.
 * На наклейке отображается обложка альбома, встроенная в аудиофайл (если она есть).
 * Катушки крутятся при проигрывании, а плёнка перематывается слева направо по мере прогресса.
 */
@Composable
fun Cassette(
    art: ImageBitmap?,
    title: String,
    subtitle: String,
    progress: Float,
    playing: Boolean,
    modifier: Modifier = Modifier,
    badge: String = "C-90",
    seed: String = title,
) {
    val c = LocalAura.current
    var angleL by remember { mutableFloatStateOf(0f) }
    var angleR by remember { mutableFloatStateOf(0f) }
    val p = progress.coerceIn(0f, 1f)

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = (now - last) / 1_000_000_000f
                    val rl = 0.45f + 0.55f * (1f - p)
                    val rr = 0.45f + 0.55f * p
                    // Настоящая кассета (сторона A, плёнка идёт слева направо по нижнему краю):
                    // обе катушки вращаются против часовой стрелки
                    angleL = (angleL - dt * 155f / rl + 360f) % 360f
                    angleR = (angleR - dt * 155f / rr + 360f) % 360f
                }
                last = now
            }
        }
    }

    val measurer = rememberTextMeasurer()
    val seedCol = remember(seed) { flatSeedColor(seed) }

    Canvas(modifier.aspectRatio(1f / 0.64f)) {
        val w = size.width
        val h = size.height
        val corner = w * 0.042f

        val isGlass = c.style == UiStyle.GLASS
        val isRetroAnalog = c.style == UiStyle.RETRO_ANALOG
        val isLightMin = c.style == UiStyle.LIGHT_MINIMAL
        val isCyber = c.style == UiStyle.CYBER_OLED

        val cyberCyan = Color(0xFF22D3EE)
        val cyberMagenta = Color(0xFFD946EF)

        val shellColor = when {
            isCyber -> Color(0xFF070A14)
            isLightMin -> Color(0xFFFDF8F5)
            isRetroAnalog -> Color(0xFF232529)
            isGlass -> Color(0xCC22202E)
            c.dark -> Color(0xFF1A1D26)
            else -> Color(0xFF20242E)
        }
        val shellRim = when {
            isLightMin -> Color(0xFFE5D4CC)
            isRetroAnalog -> Color(0xFF474A52)
            isGlass -> Color.White.copy(alpha = 0.28f)
            c.dark -> Color(0xFF323747)
            else -> Color(0xFF3A4052)
        }

        // ---- внешнее свечение корпуса для Glassmorphism и Cyber OLED ----
        if (isCyber) {
            drawRoundRect(
                Brush.horizontalGradient(listOf(cyberCyan.copy(alpha = 0.30f), cyberMagenta.copy(alpha = 0.30f))),
                Offset(-w * 0.014f, -h * 0.018f),
                Size(w * 1.028f, h * 1.036f),
                CornerRadius(corner * 1.25f),
            )
        } else if (isGlass) {
            drawRoundRect(
                Brush.horizontalGradient(listOf(c.accent.copy(alpha = 0.22f), Color.Transparent, c.accent.copy(alpha = 0.22f))),
                Offset(-w * 0.012f, -h * 0.015f),
                Size(w * 1.024f, h * 1.030f),
                CornerRadius(corner * 1.2f),
            )
        }

        // ---- корпус кассеты ----
        drawRoundRect(shellColor, Offset.Zero, Size(w, h), CornerRadius(corner))
        if (isGlass) {
            // Стеклянный диагональный блик
            drawRoundRect(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, c.accent.copy(alpha = 0.08f))),
                Offset.Zero,
                Size(w, h),
                CornerRadius(corner),
            )
        }
        if (isCyber) {
            drawRoundRect(
                Brush.horizontalGradient(listOf(cyberCyan, cyberMagenta)),
                Offset.Zero,
                Size(w, h),
                CornerRadius(corner),
                style = Stroke(w * 0.008f),
            )
        } else {
            drawRoundRect(shellRim, Offset.Zero, Size(w, h), CornerRadius(corner), style = Stroke(w * 0.005f))
        }

        // ---- винты ----
        val sr = w * 0.015f
        val screwColor = if (isLightMin) Color(0xFFDCC7BD) else if (isCyber) cyberCyan.copy(alpha = 0.7f) else Color(0xFF454B5C)
        listOf(
            Offset(w * 0.036f, h * 0.055f),
            Offset(w * 0.964f, h * 0.055f),
            Offset(w * 0.036f, h * 0.945f),
            Offset(w * 0.964f, h * 0.945f),
            Offset(w * 0.5f, h * 0.905f),
        ).forEach { o -> screw(o, sr, screwColor) }

        // ---- наклейка с обложкой альбома ----
        val lx = w * 0.068f
        val ly = h * 0.068f
        val lw = w * 0.864f
        val lh = h * 0.635f
        val lc = w * 0.022f
        val labelPath = Path().apply { addRoundRect(RoundRect(lx, ly, lx + lw, ly + lh, CornerRadius(lc))) }
        clipPath(labelPath) {
            if (art != null) {
                val iw = art.width.toFloat()
                val ih = art.height.toFloat()
                val scale = maxOf(lw / iw, lh / ih)
                val sw = lw / scale
                val sh = lh / scale
                val sx = (iw - sw) / 2
                val sy = (ih - sh) / 2
                drawImage(
                    art,
                    srcOffset = IntOffset(sx.roundToInt(), sy.roundToInt()),
                    srcSize = IntSize(sw.roundToInt().coerceAtLeast(1), sh.roundToInt().coerceAtLeast(1)),
                    dstOffset = IntOffset(lx.roundToInt(), ly.roundToInt()),
                    dstSize = IntSize(lw.roundToInt(), lh.roundToInt()),
                )
                if (isLightMin) {
                    drawRect(Color(0xD8FDF6F2), Offset(lx, ly), Size(lw, lh))
                } else if (isCyber) {
                    drawRect(Color(0xAA070B18), Offset(lx, ly), Size(lw, lh))
                } else {
                    drawRect(
                        Brush.verticalGradient(listOf(Color(0xCC0D0E12), Color.Transparent), ly, ly + lh * 0.42f),
                        Offset(lx, ly),
                        Size(lw, lh * 0.42f),
                    )
                }
            } else {
                when {
                    isCyber -> {
                        drawRect(Brush.horizontalGradient(listOf(Color(0xFF0A1628), Color(0xFF140C24))), Offset(lx, ly), Size(lw, lh))
                    }
                    isLightMin -> {
                        drawRect(Color(0xFFFBF3EE), Offset(lx, ly), Size(lw, lh))
                        drawLine(Color(0xFFE7D3C9), Offset(lx + lw * 0.03f, ly + lh * 0.28f), Offset(lx + lw * 0.97f, ly + lh * 0.28f), w * 0.002f)
                        drawRect(Color(0xFFF3CFC6).copy(alpha = 0.55f), Offset(lx, ly + lh * 0.78f), Size(lw, lh * 0.22f))
                    }
                    isGlass -> {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFF282738), Color(0xFF1A1926))), Offset(lx, ly), Size(lw, lh))
                    }
                    else -> {
                        drawRect(Color(0xFFF5F1E8), Offset(lx, ly), Size(lw, lh))
                        drawLine(Color(0x22000000), Offset(lx + lw * 0.03f, ly + lh * 0.28f), Offset(lx + lw * 0.97f, ly + lh * 0.28f), w * 0.002f)
                        drawRect(c.accent, Offset(lx, ly + lh * 0.66f), Size(lw, lh * 0.09f))
                        drawRect(seedCol, Offset(lx, ly + lh * 0.77f), Size(lw, lh * 0.07f))
                        drawRect(Color(0xFF1F232E), Offset(lx, ly + lh * 0.86f), Size(lw, lh * 0.14f))
                    }
                }
            }
        }
        drawRoundRect(
            if (isCyber) cyberCyan.copy(alpha = 0.45f) else if (isLightMin) Color(0xFFE6D6CE) else Color.Black.copy(alpha = 0.25f),
            Offset(lx, ly), Size(lw, lh), CornerRadius(lc), style = Stroke(w * 0.003f),
        )

        // ---- неоновые дорожки микросхемы для Cyber OLED ----
        if (isCyber) {
            for (side in intArrayOf(-1, 1)) {
                val col = if (side < 0) cyberCyan.copy(alpha = 0.72f) else cyberMagenta.copy(alpha = 0.72f)
                val xEdge = if (side < 0) w * 0.05f else w * 0.95f
                val xMid = if (side < 0) w * 0.16f else w * 0.84f
                val xIn = if (side < 0) w * 0.23f else w * 0.77f
                for (row in 0..3) {
                    val y0 = h * (0.34f + row * 0.11f)
                    val y1 = y0 + (if (row % 2 == 0) -h * 0.03f else h * 0.03f)
                    drawLine(col, Offset(xEdge, y0), Offset(xMid, y0), w * 0.0045f)
                    drawLine(col, Offset(xMid, y0), Offset(xIn, y1), w * 0.0045f)
                    drawCircle(col, w * 0.009f, Offset(xIn, y1))
                }
            }
        }

        // ---- значок «A» + название и исполнитель ----
        val textColor = when {
            isLightMin -> Color(0xFF2B221E)
            isGlass || isCyber -> Color.White
            art != null -> Color.White
            else -> Color(0xFF181A22)
        }
        val sideSize = lh * 0.175f
        val sideBadgeCol = if (isCyber) cyberCyan else c.accent
        drawRoundRect(sideBadgeCol, Offset(lx + lw * 0.028f, ly + lh * 0.055f), Size(sideSize, sideSize), CornerRadius(sideSize * 0.22f))
        val sideLayout = measurer.measure(
            "A",
            TextStyle(color = Color.White, fontSize = (sideSize * 0.6f).toSp(), fontWeight = FontWeight.Black),
        )
        drawText(
            sideLayout,
            topLeft = Offset(
                lx + lw * 0.028f + (sideSize - sideLayout.size.width) / 2,
                ly + lh * 0.055f + (sideSize - sideLayout.size.height) / 2,
            ),
        )

        val badgeLayout = measurer.measure(
            badge,
            TextStyle(
                color = textColor.copy(alpha = 0.72f),
                fontSize = (lh * 0.072f).toSp(),
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            ),
        )
        drawText(badgeLayout, topLeft = Offset(lx + lw - badgeLayout.size.width - lw * 0.03f, ly + lh * 0.075f))

        val tx = lx + lw * 0.052f + sideSize
        val tWidth = (lw - (tx - lx) - badgeLayout.size.width - lw * 0.06f).roundToInt().coerceAtLeast(10)
        val titleLayout = measurer.measure(
            title.ifBlank { "PoliSANPlayer" },
            TextStyle(color = textColor, fontSize = (lh * 0.095f).toSp(), fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.SansSerif),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = tWidth),
        )
        drawText(titleLayout, topLeft = Offset(tx, ly + lh * 0.045f))

        val subLayout = measurer.measure(
            subtitle,
            TextStyle(color = textColor.copy(alpha = 0.74f), fontSize = (lh * 0.068f).toSp(), fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = tWidth),
        )
        drawText(subLayout, topLeft = Offset(tx, ly + lh * 0.045f + titleLayout.size.height))

        // ---- окошко с плёнкой ----
        val ww = w * 0.56f
        val wh = h * 0.225f
        val wx = (w - ww) / 2
        val wy = ly + lh * 0.49f
        val cy = wy + wh / 2
        val lcx = w / 2 - w * 0.165f
        val rcx = w / 2 + w * 0.165f
        val hub = w * 0.046f
        val maxR = w * 0.118f
        val rL = hub + (maxR - hub) * (1f - p)
        val rR = hub + (maxR - hub) * p
        val winPath = Path().apply { addRoundRect(RoundRect(wx, wy, wx + ww, wy + wh, CornerRadius(wh * 0.5f))) }
        drawPath(winPath, if (isLightMin) Color(0xFFF3E6E0) else Color(0xFF0D0F14))
        clipPath(winPath) {
            val tapeCol = if (isLightMin) Color(0xFFD6BCB0) else Color(0xFF3E2719)
            val tapeRim = if (isLightMin) Color(0xFFE7CFC4) else Color(0xFF563723)
            drawCircle(tapeCol, rL, Offset(lcx, cy))
            drawCircle(tapeRim, rL * 0.85f, Offset(lcx, cy), style = Stroke(w * 0.004f))
            drawCircle(tapeCol, rR, Offset(rcx, cy))
            drawCircle(tapeRim, rR * 0.85f, Offset(rcx, cy), style = Stroke(w * 0.004f))
            for (i in 0..6) {
                val x = w / 2 - w * 0.048f + i * w * 0.016f
                val tall = if (i % 3 == 0) wh * 0.22f else wh * 0.13f
                drawLine(
                    (if (isLightMin) Color(0xFF9C8478) else Color.White).copy(alpha = 0.34f),
                    Offset(x, cy - tall),
                    Offset(x, cy + tall),
                    w * 0.0025f,
                )
            }
        }
        drawPath(
            winPath,
            if (isCyber) cyberCyan.copy(alpha = 0.55f) else if (isLightMin) Color(0xFFDDC9C0) else Color.White.copy(alpha = 0.20f),
            style = Stroke(w * 0.0038f),
        )

        // Неоновые ореолы катушек для Glassmorphism и Cyber OLED
        if (isGlass || isCyber) {
            val lGlow = if (isCyber) cyberCyan else c.accent
            val rGlow = if (isCyber) cyberMagenta else c.accent
            drawCircle(Brush.radialGradient(listOf(lGlow.copy(alpha = 0.55f), Color.Transparent), Offset(lcx, cy), hub * 2.2f), hub * 2.2f, Offset(lcx, cy))
            drawCircle(Brush.radialGradient(listOf(rGlow.copy(alpha = 0.55f), Color.Transparent), Offset(rcx, cy), hub * 2.2f), hub * 2.2f, Offset(rcx, cy))
        }

        reel(Offset(lcx, cy), hub, angleL, if (isCyber) cyberCyan else c.accent, lightMode = isLightMin)
        reel(Offset(rcx, cy), hub, angleR, if (isCyber) cyberMagenta else c.accent, lightMode = isLightMin)

        // ---- нижняя трапеция лентопротяга ----
        val tp = Path().apply {
            moveTo(w * 0.17f, h)
            lineTo(w * 0.23f, h * 0.80f)
            lineTo(w * 0.77f, h * 0.80f)
            lineTo(w * 0.83f, h)
            close()
        }
        drawPath(tp, if (isLightMin) Color(0xFFF6ECE7) else if (isCyber) Color(0xFF0A0E1B) else Color(0xFF13151C))
        drawPath(tp, if (isCyber) cyberMagenta.copy(alpha = 0.55f) else shellRim, style = Stroke(w * 0.0035f))
        val holeCol = if (isLightMin) Color(0xFFE0CEC5) else Color(0xFF090A0D)
        listOf(0.30f, 0.70f).forEach { fx ->
            if (isGlass || isCyber) {
                val gc = if (isCyber && fx < 0.5f) cyberCyan else if (isCyber) cyberMagenta else c.accent
                drawCircle(gc.copy(alpha = 0.32f), w * 0.036f, Offset(w * fx, h * 0.90f))
            }
            drawCircle(holeCol, w * 0.02f, Offset(w * fx, h * 0.90f))
        }
        listOf(0.42f, 0.56f).forEach { fx -> drawRect(holeCol, Offset(w * fx, h * 0.86f), Size(w * 0.024f, h * 0.058f)) }
        drawLine(
            if (isCyber) cyberCyan.copy(alpha = 0.65f) else if (isLightMin) Color(0xFFD5B7A9) else Color(0xFF5A3720),
            Offset(w * 0.25f, h * 0.985f),
            Offset(w * 0.75f, h * 0.985f),
            h * 0.012f,
        )

        // ---- маркировка ----
        val brand = measurer.measure(
            "POLISAN  ·  HIGH BIAS  ·  TYPE II",
            TextStyle(
                color = if (isLightMin) Color(0xFF8C776E) else if (isCyber) cyberCyan.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.45f),
                fontSize = (h * 0.031f).toSp(),
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp,
            ),
        )
        drawText(brand, topLeft = Offset((w - brand.size.width) / 2, ly + lh + h * 0.022f))
    }
}

private fun DrawScope.screw(o: Offset, r: Float, tint: Color = Color(0xFF454B5C)) {
    drawCircle(tint, r, o)
    drawLine(Color(0xFF1B1E26).copy(alpha = 0.7f), Offset(o.x - r * 0.55f, o.y), Offset(o.x + r * 0.55f, o.y), r * 0.28f)
    drawLine(Color(0xFF1B1E26).copy(alpha = 0.7f), Offset(o.x, o.y - r * 0.55f), Offset(o.x, o.y + r * 0.55f), r * 0.28f)
}

private fun DrawScope.reel(center: Offset, r: Float, angle: Float, accent: Color, lightMode: Boolean = false) {
    val ringCol = if (lightMode) Color(0xFFE7D6CE) else Color(0xFFF0F1F5)
    val spokeCol = if (lightMode) Color(0xFFCBB5AB) else Color(0xFFB5BAC7)
    drawCircle(ringCol, r, center)
    withTransform({ rotate(angle, center) }) {
        for (i in 0 until 3) {
            val a = (i * 120.0) * PI / 180.0
            drawLine(
                spokeCol,
                center,
                Offset(center.x + (cos(a) * r * 0.82f).toFloat(), center.y + (sin(a) * r * 0.82f).toFloat()),
                r * 0.16f,
            )
        }
        drawCircle(if (lightMode) Color(0xFFFAF3EF) else Color(0xFF15171E), r * 0.46f, center)
        for (i in 0 until 6) {
            val a = (i * 60.0) * PI / 180.0
            val p1 = Offset(center.x + (cos(a) * r * 0.46f).toFloat(), center.y + (sin(a) * r * 0.46f).toFloat())
            val p2 = Offset(center.x + (cos(a) * r * 0.26f).toFloat(), center.y + (sin(a) * r * 0.26f).toFloat())
            drawLine(if (lightMode) Color(0xFFC4ABA0) else Color(0xFFF0F1F5), p1, p2, r * 0.12f)
        }
    }
    drawCircle(accent, r * 0.15f, center)
}
