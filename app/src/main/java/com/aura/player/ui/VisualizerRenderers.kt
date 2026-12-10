package com.aura.player.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal fun DrawScope.drawSpectrumColumns(a: FrequencyAnalyzer, palette: VizPalette) {
    if (size.minDimension < 1f) return
    val base = size.height * 0.94f
    val pitch = size.width / a.bands
    val width = (pitch * 0.62f).coerceAtLeast(1.5f)
    val minBar = minOf(2.dp.toPx(), base * 0.25f)

    // Тонкая светящаяся базовая линия
    drawLine(
        palette.mid.copy(alpha = 0.22f),
        Offset(0f, base + 1f),
        Offset(size.width, base + 1f),
        1f,
    )

    for (i in 0 until a.bands) {
        val pos01 = i / (a.bands - 1f).coerceAtLeast(1f)
        val tone = palette.freq(pos01)
        val level = a.levels[i].coerceIn(0f, 1f)
        val peak = a.peaks[i].coerceIn(0f, 1f)
        val length = (base * 0.88f * level.pow(0.72f)).coerceIn(minBar, base)
        val x = (i + 0.19f) * pitch
        val topY = base - length
        val radius = CornerRadius(width * 0.36f)

        if (level > 0.015f) {
            // Мягкое фоновое свечение при высокой громкости
            if (level > 0.35f) {
                drawRoundRect(
                    tone.copy(alpha = (level - 0.35f) * 0.24f),
                    Offset(x - 1.5f, topY - 1.5f),
                    Size(width + 3f, length + 2f),
                    CornerRadius(width * 0.5f),
                )
            }
            drawRoundRect(
                Brush.verticalGradient(
                    listOf(lerp(tone, palette.peak, 0.72f), tone, lerp(tone, palette.bgDeep, 0.35f)),
                    topY,
                    base,
                ),
                Offset(x, topY),
                Size(width, length),
                radius,
            )
        } else {
            drawRoundRect(tone.copy(alpha = 0.26f), Offset(x, topY), Size(width, length), radius)
        }

        // Чёткая плавающая пиковая крышечка
        if (peak > 0.06f) {
            val peakY = (base - base * 0.88f * peak.pow(0.72f) - 2.5f).coerceAtLeast(1f)
            drawRoundRect(
                lerp(tone, Color.White, 0.78f).copy(alpha = (0.45f + peak * 0.55f).coerceIn(0f, 1f)),
                Offset(x, peakY),
                Size(width, 2.0f),
                CornerRadius(1f),
            )
        }
    }
}

/**
 * Компактная ретро-аналоговая шкала для стиля Retro Analog:
 * два стрелочных VU-метра по бокам + оранжево-янтарный спектр в центре.
 */
internal fun DrawScope.drawRetroAnalogStrip(a: FrequencyAnalyzer) {
    if (size.minDimension < 1f) return
    val w = size.width
    val h = size.height
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF14110E), Color(0xFF1E1913), Color(0xFF0E0C0A))),
        Offset.Zero,
        size,
        CornerRadius(6f),
    )

    val vuW = (w * 0.22f).coerceAtLeast(h * 1.25f)
    val amber = Color(0xFFFFB24A)
    val hotOrange = Color(0xFFFF5A2A)

    fun drawMiniVu(leftX: Float, level: Float) {
        val origin = Offset(leftX + vuW * 0.5f, h * 0.96f)
        val r = minOf(vuW * 0.44f, h * 0.82f)
        // Тёплая подсветка шкалы
        drawCircle(
            Brush.radialGradient(listOf(amber.copy(alpha = 0.20f + level * 0.16f), Color.Transparent), origin, r * 1.2f),
            r * 1.2f,
            origin,
        )
        drawArc(amber.copy(alpha = 0.65f), 212f, 84f, false, origin - Offset(r, r), Size(r * 2f, r * 2f), style = Stroke(1.6f, cap = StrokeCap.Round))
        drawArc(hotOrange, 296f, 32f, false, origin - Offset(r, r), Size(r * 2f, r * 2f), style = Stroke(2.2f, cap = StrokeCap.Round))
        val deg = 212f + level.coerceIn(0f, 1f) * 116f
        val rad = deg * (PI / 180.0).toFloat()
        val tip = origin + Offset(cos(rad), sin(rad)) * (r * 0.96f)
        drawLine(hotOrange, origin, tip, 1.8f, StrokeCap.Round)
        drawCircle(Color(0xFF3E352B), 3f, origin)
    }

    val lLvl = (a.bass * 0.65f + a.energy * 0.35f).coerceIn(0.04f, 1f)
    val rLvl = (a.mid * 0.55f + a.energy * 0.45f).coerceIn(0.04f, 1f)
    drawMiniVu(4f, lLvl)
    drawMiniVu(w - vuW - 4f, rLvl)

    // Центральный янтарно-оранжевый спектр
    val specL = vuW + 10f
    val specW = (w - (vuW + 10f) * 2f).coerceAtLeast(24f)
    val cols = 22
    val pitch = specW / cols
    val barW = (pitch * 0.62f).coerceAtLeast(1.5f)
    val base = h * 0.88f
    for (i in 0 until cols) {
        val bin = (i * a.bands / cols).coerceIn(0, a.bands - 1)
        val lvl = a.levels[bin].coerceIn(0f, 1f).pow(0.75f)
        val bh = (base * 0.82f * lvl).coerceAtLeast(2.2f)
        val x = specL + i * pitch + (pitch - barW) * 0.5f
        val col = lerp(amber, hotOrange, (lvl * 0.7f + i / cols.toFloat() * 0.3f).coerceIn(0f, 1f))
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFFFFE5A0), col, Color(0xFF7A2810)), base - bh, base),
            Offset(x, base - bh),
            Size(barW, bh),
            CornerRadius(barW * 0.4f),
        )
    }
}

/**
 * Компактная неоновая точечная волна для стиля Cyber OLED (циан -> розовый -> фиолетовый).
 */
internal fun DrawScope.drawCyberOledStrip(a: FrequencyAnalyzer) {
    if (size.minDimension < 1f) return
    val w = size.width
    val h = size.height
    val midY = h * 0.5f
    val cols = 32
    val pitch = w / cols
    val cyan = Color(0xFF22D3EE)
    val pink = Color(0xFFF43F5E)
    val violet = Color(0xFFA855F7)

    for (i in 0 until cols) {
        val t = i / (cols - 1f)
        val sym = if (i < cols / 2) cols / 2 - 1 - i else i - cols / 2
        val bin = (sym * a.bands / (cols / 2 + 1)).coerceIn(0, a.bands - 1)
        val lvl = a.levels[bin].coerceIn(0f, 1f).pow(0.78f)
        val col = when {
            t < 0.45f -> lerp(cyan, pink, t / 0.45f)
            else -> lerp(pink, violet, (t - 0.45f) / 0.55f)
        }
        val x = (i + 0.5f) * pitch
        val halfH = (h * 0.42f * lvl).coerceAtLeast(1.8f)
        val barW = (pitch * 0.46f).coerceAtLeast(2f)

        if (lvl > 0.14f) {
            drawLine(col.copy(alpha = 0.28f), Offset(x, midY - halfH), Offset(x, midY + halfH), barW * 2.1f, StrokeCap.Round)
            drawLine(col, Offset(x, midY - halfH), Offset(x, midY + halfH), barW, StrokeCap.Round)
        } else {
            drawCircle(col.copy(alpha = 0.65f), barW * 0.55f, Offset(x, midY))
        }
    }
}

internal fun DrawScope.drawPixelMatrix(a: FrequencyAnalyzer, palette: VizPalette) {
    if (size.minDimension < 1f) return
    val columns = 24
    val rows = 14

    // Глубокий матовый корпус LED-панели с мягким внутренним свечением
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF060812), Color(0xFF0C1022), Color(0xFF060812)),
        ),
    )
    drawCircle(
        Brush.radialGradient(
            listOf(palette.mid.copy(alpha = 0.14f + a.bassPulse * 0.14f), Color.Transparent),
            center,
            size.maxDimension * 0.58f,
        ),
        size.maxDimension * 0.58f,
        center,
    )

    val padX = size.width * 0.045f
    val padY = size.height * 0.08f
    val pitch = minOf((size.width - padX * 2f) / columns, (size.height - padY * 2f) / rows)
    val gridW = columns * pitch
    val gridH = rows * pitch
    val ox = (size.width - gridW) * 0.5f
    val oy = (size.height - gridH) * 0.5f

    // Рамка матрицы
    drawRoundRect(
        Color(0xFF0A0D18),
        Offset(ox - 6f, oy - 6f),
        Size(gridW + 12f, gridH + 12f),
        CornerRadius(10f),
    )
    drawRoundRect(
        palette.mid.copy(alpha = 0.28f),
        Offset(ox - 6f, oy - 6f),
        Size(gridW + 12f, gridH + 12f),
        CornerRadius(10f),
        style = Stroke(1.2f),
    )

    val tileSize = pitch * 0.78f
    val tileGap = (pitch - tileSize) * 0.5f
    val tileRadius = CornerRadius(tileSize * 0.24f)
    val midRow = (rows - 1) * 0.5f

    for (column in 0 until columns) {
        val bin = (column * a.bands / columns).coerceIn(0, a.bands - 1)
        val signal = a.levels[bin].coerceIn(0f, 1f)
        val peak = a.peaks[bin].coerceIn(0f, 1f)
        val tint = palette.freq(column / (columns - 1f))
        val reach = signal.pow(0.78f) * (rows * 0.52f)
        val peakRowDist = peak.pow(0.78f) * (rows * 0.52f)

        for (row in 0 until rows) {
            val dist = abs(row - midRow)
            val intensity = (reach - dist + 0.65f).coerceIn(0f, 1f)
            val isPeakCell = peak > 0.14f && abs(dist - peakRowDist) < 0.52f
            val tx = ox + column * pitch + tileGap
            val ty = oy + row * pitch + tileGap

            if (intensity > 0.04f || isPeakCell) {
                val coreBoost = (1f - dist / (rows * 0.5f)).coerceIn(0f, 1f)
                val litColor = if (isPeakCell) {
                    lerp(tint, Color.White, 0.85f)
                } else {
                    lerp(tint, palette.peak, coreBoost * 0.55f * intensity)
                }
                // Лёгкий ореол вокруг горящих светодиодов
                if (intensity > 0.55f || isPeakCell) {
                    drawRoundRect(
                        litColor.copy(alpha = if (isPeakCell) 0.34f else intensity * 0.22f),
                        Offset(tx - 1.6f, ty - 1.6f),
                        Size(tileSize + 3.2f, tileSize + 3.2f),
                        CornerRadius(tileSize * 0.34f),
                    )
                }
                drawRoundRect(
                    lerp(Color(0xFF15192B), litColor, if (isPeakCell) 1f else intensity),
                    Offset(tx, ty),
                    Size(tileSize, tileSize),
                    tileRadius,
                )
                // Микро-блик в центре горящего пикселя
                if (intensity > 0.72f) {
                    drawRoundRect(
                        Color.White.copy(alpha = 0.28f * intensity),
                        Offset(tx + tileSize * 0.22f, ty + tileSize * 0.18f),
                        Size(tileSize * 0.56f, tileSize * 0.24f),
                        CornerRadius(tileSize * 0.12f),
                    )
                }
            } else {
                // Погашенный тёмный кристалл LED
                drawRoundRect(Color(0xFF141829), Offset(tx, ty), Size(tileSize, tileSize), tileRadius)
            }
        }
    }
}
