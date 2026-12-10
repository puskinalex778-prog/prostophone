package com.aura.player.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

private val sceneElectric = Color(0xFF5B5BFF)
private val sceneCyan = Color(0xFF38BDF8)
private val sceneIce = Color(0xFF7DEBFA)
private val sceneHot = Color(0xFFFF4D7D)
private val sceneViolet = Color(0xFFA855F7)
private val sceneEmerald = Color(0xFF34D399)
private val sceneGold = Color(0xFFFFC857)
private val sceneDeep = Color(0xFF050812)
private val tau = (2.0 * PI).toFloat()

// =========================================================================
// 1. HI-FI STUDIO SPECTRUM (BARS large) & VINTAGE 24x14 LED RACK (LEDS_62)
// =========================================================================
internal fun DrawScope.referenceSpectrum(a: FrequencyAnalyzer, segments: Boolean, palette: VizPalette) {
    if (size.minDimension < 1f) return
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF050710), Color(0xFF0A0F1F), Color(0xFF060812)),
        ),
    )

    val glowCenter = Offset(center.x, size.height * 0.62f)
    val glowRadius = size.maxDimension * 0.62f
    drawCircle(
        Brush.radialGradient(
            listOf(palette.mid.copy(alpha = 0.14f + a.bassPulse * 0.12f), Color.Transparent),
            glowCenter,
            glowRadius,
        ),
        glowRadius,
        glowCenter,
    )

    val left = size.width * 0.045f
    val right = size.width * 0.955f
    val span = right - left
    val base = size.height * 0.72f
    val maxH = size.height * 0.58f

    if (segments) {
        // ---- ВИНТАЖНЫЙ HI-FI LED-АНАЛИЗАТОР 24x14 ----
        val cols = 24
        val rows = 14
        val framePad = 8f
        drawRoundRect(
            Color(0xFF070B14),
            Offset(left - framePad, base - maxH - framePad),
            Size(span + framePad * 2f, maxH + framePad * 2f),
            CornerRadius(10f),
        )
        drawRoundRect(
            Color(0xFF28344B),
            Offset(left - framePad, base - maxH - framePad),
            Size(span + framePad * 2f, maxH + framePad * 2f),
            CornerRadius(10f),
            style = Stroke(1.3f),
        )

        val pitch = span / cols
        val stepY = maxH / rows
        val cellW = (pitch * 0.76f).coerceAtLeast(2f)
        val cellH = (stepY * 0.72f).coerceAtLeast(1.8f)
        val cellCorner = CornerRadius(cellH * 0.35f)

        for (i in 0 until cols) {
            val bin = (i * a.bands / cols).coerceIn(0, a.bands - 1)
            val level = a.levels[bin].coerceIn(0f, 1f).pow(0.80f)
            val peak = a.peaks[bin].coerceIn(0f, 1f).pow(0.80f)
            val x = left + i * pitch + (pitch - cellW) * 0.5f
            val peakRow = (peak * rows).toInt().coerceIn(0, rows - 1)

            for (row in 0 until rows) {
                val frac = row / (rows - 1f)
                val ledColor = when {
                    frac < 0.54f -> lerp(Color(0xFF10B981), Color(0xFF84CC16), frac / 0.54f)
                    frac < 0.80f -> lerp(Color(0xFFFACC15), Color(0xFFF97316), (frac - 0.54f) / 0.26f)
                    else -> lerp(Color(0xFFFB7185), Color(0xFFEF4444), (frac - 0.80f) / 0.20f)
                }
                val lit = (level * rows - row).coerceIn(0f, 1f)
                val isPeak = peak > 0.08f && row == peakRow
                val y = base - (row + 1) * stepY + (stepY - cellH) * 0.5f

                if (lit > 0.05f || isPeak) {
                    val col = if (isPeak) lerp(ledColor, Color.White, 0.55f) else ledColor
                    val alpha = if (isPeak) 1f else lit
                    // Мягкое свечение светодиода
                    drawRoundRect(
                        col.copy(alpha = alpha * 0.26f),
                        Offset(x - 1.5f, y - 1.2f),
                        Size(cellW + 3f, cellH + 2.4f),
                        CornerRadius(cellH * 0.5f),
                    )
                    drawRoundRect(lerp(Color(0xFF131B24), col, alpha), Offset(x, y), Size(cellW, cellH), cellCorner)
                } else {
                    drawRoundRect(Color(0xFF131926), Offset(x, y), Size(cellW, cellH), cellCorner)
                }
            }

            // Мягкое отражение на стекле под корпусом
            if (level > 0.05f) {
                val refH = (size.height - base - 10f).coerceAtLeast(6f) * level * 0.65f
                drawRoundRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF34D399).copy(alpha = 0.28f * level), Color.Transparent),
                        base + 10f,
                        base + 10f + refH,
                    ),
                    Offset(x, base + 10f),
                    Size(cellW, refH),
                    CornerRadius(2f),
                )
            }
        }
    } else {
        // ---- СТУДИЙНЫЙ СПЕКТР С СЕТКОЙ dB, ПИКАМИ И ОТРАЖЕНИЕМ ----
        for (g in 1..4) {
            val gy = base - maxH * (g / 4f)
            drawLine(Color.White.copy(alpha = 0.055f), Offset(left, gy), Offset(right, gy), 1f)
        }

        val cols = a.bands
        val pitch = span / cols
        val barW = (pitch * 0.74f).coerceAtLeast(2f)
        val radius = CornerRadius(barW * 0.34f)

        for (i in 0 until cols) {
            val t = i / (cols - 1f).coerceAtLeast(1f)
            val hue = (195f + t * 155f) % 360f
            val vivid = Color.hsv(hue, 0.88f, 0.98f)
            val tone = lerp(vivid, palette.freq(t), 0.38f)
            val level = a.levels[i].coerceIn(0f, 1f)
            val peak = a.peaks[i].coerceIn(0f, 1f)
            val h = max(3f, maxH * level.pow(0.76f))
            val x = left + i * pitch + (pitch - barW) * 0.5f
            val topY = base - h

            // Внешнее мягкое свечение
            if (level > 0.25f) {
                drawRoundRect(
                    tone.copy(alpha = (level - 0.25f) * 0.24f),
                    Offset(x - 2f, topY - 2f),
                    Size(barW + 4f, h + 2f),
                    CornerRadius(barW * 0.5f),
                )
            }
            // Основной столбик с градиентом и глянцевым верхом
            drawRoundRect(
                Brush.verticalGradient(
                    listOf(lerp(tone, Color.White, 0.45f), tone, lerp(tone, sceneDeep, 0.45f)),
                    topY,
                    base,
                ),
                Offset(x, topY),
                Size(barW, h),
                radius,
            )
            // Зеркальное отражение в полу
            val refH = (h * 0.34f).coerceAtMost((size.height - base - 4f).coerceAtLeast(1f))
            drawRoundRect(
                Brush.verticalGradient(
                    listOf(tone.copy(alpha = 0.38f), Color.Transparent),
                    base + 2f,
                    base + 2f + refH,
                ),
                Offset(x, base + 2f),
                Size(barW, refH),
                radius,
            )
            // Плавающая крышечка пика
            if (peak > 0.05f) {
                val py = (base - maxH * peak.pow(0.76f) - 3.5f).coerceAtLeast(6f)
                drawRoundRect(
                    lerp(tone, Color.White, 0.82f),
                    Offset(x, py),
                    Size(barW, 2.2f),
                    CornerRadius(1.1f),
                )
            }
        }
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.42f), Color.Transparent), left, right),
            Offset(left, base + 1f),
            Offset(right, base + 1f),
            1.4f,
        )
    }
}

// =========================================================================
// 2. ПУЛЬСАР (PARTY) — Энергетический клубный/космический пульсар
// =========================================================================
internal fun DrawScope.pulsarVisualizer(a: FrequencyAnalyzer, palette: VizPalette) {
    if (size.minDimension < 1f) return
    val minDim = size.minDimension
    val pulse = a.bassPulse.coerceIn(0f, 1f)
    val hit = a.bassHit.coerceIn(0f, 1f)
    val energy = a.energy.coerceIn(0f, 1f)

    // Глубокий космический фон с радиальным импульсом
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xFF1D0E36), Color(0xFF0A081A), Color(0xFF04050C)),
            center,
            size.maxDimension * 0.72f,
        ),
    )

    // Мягкие вращающиеся лучи прожекторов
    val rayCount = 8
    for (r in 0 until rayCount) {
        val ang = a.phase * 0.22f + r * tau / rayCount
        val spread = 0.14f
        val rayLen = size.maxDimension * 0.65f
        val rayPath = Path().apply {
            moveTo(center.x, center.y)
            lineTo(center.x + cos(ang - spread) * rayLen, center.y + sin(ang - spread) * rayLen)
            lineTo(center.x + cos(ang + spread) * rayLen, center.y + sin(ang + spread) * rayLen)
            close()
        }
        val rayCol = if (r % 2 == 0) sceneHot else sceneCyan
        drawPath(
            rayPath,
            Brush.radialGradient(
                listOf(rayCol.copy(alpha = 0.08f + pulse * 0.11f), Color.Transparent),
                center,
                rayLen,
            ),
        )
    }

    // Расходящиеся ударные кольца баса
    val baseR = minDim * (0.21f + pulse * 0.045f)
    for (ring in 0..2) {
        val t = ((a.phase * 0.34f + ring / 3f) % 1f)
        val r = baseR + t * minDim * 0.36f
        val alpha = ((1f - t).pow(1.4f) * (0.22f + hit * 0.55f)).coerceIn(0f, 0.78f)
        drawCircle(
            lerp(sceneHot, sceneCyan, t).copy(alpha = alpha),
            r,
            center,
            style = Stroke(1.2f + (1f - t) * 2.4f),
        )
    }

    // Две встречные плавные органические частотные волны (замкнутые Безье-лепестки)
    drawPulsarWaveBlob(a, baseR * 1.06f, minDim * 0.20f, a.phase * 0.35f, sceneHot, sceneViolet, 0.42f)
    drawPulsarWaveBlob(a, baseR * 0.96f, minDim * 0.15f, -a.phase * 0.48f + 0.8f, sceneCyan, palette.bright, 0.55f)

    // Орбитальные светящиеся частицы
    for (p in 0 until 22) {
        val bin = (p * a.bands / 22).coerceIn(0, a.bands - 1)
        val lvl = a.levels[bin].coerceIn(0f, 1f)
        val ang = p * tau / 22f + a.phase * (if (p % 2 == 0) 0.42f else -0.32f)
        val dist = baseR * (1.28f + (p % 3) * 0.24f) + lvl * minDim * 0.16f
        val pos = center + Offset(cos(ang) * dist, sin(ang) * dist)
        val col = if (p % 3 == 0) sceneCyan else if (p % 3 == 1) sceneHot else sceneGold
        val pr = (1.6f + lvl * 3.4f)
        drawCircle(col.copy(alpha = 0.25f + lvl * 0.35f), pr * 2.3f, pos)
        drawCircle(lerp(col, Color.White, 0.65f).copy(alpha = 0.55f + lvl * 0.45f), pr, pos)
    }

    // Плазменное светящееся ядро пульсара
    drawCircle(
        Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = 0.85f),
                sceneHot.copy(alpha = 0.65f + pulse * 0.35f),
                sceneViolet.copy(alpha = 0.30f + energy * 0.35f),
                Color.Transparent,
            ),
            center,
            baseR * 1.15f,
        ),
        baseR * 1.15f,
        center,
    )
    drawCircle(Color(0xFF0A0716), baseR * 0.72f, center)
    drawCircle(
        Brush.sweepGradient(listOf(sceneHot, sceneViolet, sceneCyan, sceneHot), center),
        baseR * 0.72f,
        center,
        style = Stroke(2.6f + hit * 1.8f),
    )
    // Маленькое пульсирующее сердце ядра
    drawCircle(
        Brush.radialGradient(listOf(Color.White, sceneCyan.copy(alpha = 0.7f), Color.Transparent), center, baseR * (0.28f + pulse * 0.22f)),
        baseR * (0.28f + pulse * 0.22f),
        center,
    )
}

private fun DrawScope.drawPulsarWaveBlob(
    a: FrequencyAnalyzer,
    radius: Float,
    amp: Float,
    rotOffset: Float,
    colorA: Color,
    colorB: Color,
    fillAlpha: Float,
) {
    val count = 48
    val pts = Array(count) { i ->
        val ang = i * tau / count + rotOffset
        val sym = if (i <= count / 2) i else count - i
        val bin = (sym * (a.bands - 1) / (count / 2)).coerceIn(0, a.bands - 1)
        val lvl = a.levels[bin].coerceIn(0f, 1f)
        val r = radius + lvl.pow(0.82f) * amp
        Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
    }
    val path = Path().apply {
        val startMid = Offset((pts[count - 1].x + pts[0].x) * 0.5f, (pts[count - 1].y + pts[0].y) * 0.5f)
        moveTo(startMid.x, startMid.y)
        for (i in 0 until count) {
            val cur = pts[i]
            val next = pts[(i + 1) % count]
            quadraticTo(cur.x, cur.y, (cur.x + next.x) * 0.5f, (cur.y + next.y) * 0.5f)
        }
        close()
    }
    drawPath(
        path,
        Brush.radialGradient(
            listOf(colorA.copy(alpha = fillAlpha * 0.45f), colorB.copy(alpha = fillAlpha * 0.16f)),
            center,
            radius + amp,
        ),
    )
    drawPath(path, colorA.copy(alpha = 0.30f), style = Stroke(6.5f))
    drawPath(path, lerp(colorA, Color.White, 0.42f), style = Stroke(2.0f))
}

// =========================================================================
// 3. НЕОНОВОЕ КОЛЬЦО (RADIAL) — Киберпанк / Hi-Fi круговой спектр
// =========================================================================
internal fun DrawScope.neonRingSpectrum(a: FrequencyAnalyzer, palette: VizPalette) {
    if (size.minDimension < 1f) return
    val minDim = size.minDimension
    val pulse = a.bassPulse.coerceIn(0f, 1f)

    // Глубокий ночной фон с лёгкой звёздной пылью
    drawRect(Brush.radialGradient(listOf(Color(0xFF0D1429), Color(0xFF050812)), center, size.maxDimension * 0.7f))
    for (s in 0 until 26) {
        val sx = ((s * 97 + 19) % 251) / 251f * size.width
        val sy = ((s * 61 + 37) % 199) / 199f * size.height
        val tw = 0.2f + 0.35f * sin(a.phase * 1.4f + s)
        drawCircle(sceneIce.copy(alpha = tw.coerceIn(0.08f, 0.55f)), if (s % 4 == 0) 1.6f else 1.0f, Offset(sx, sy))
    }

    val radius = minDim * (0.215f + pulse * 0.020f)
    // Мягкий неоновый ореол кольца
    drawCircle(
        Brush.radialGradient(
            listOf(sceneCyan.copy(alpha = 0.20f + pulse * 0.18f), sceneViolet.copy(alpha = 0.10f), Color.Transparent),
            center,
            radius * 2.15f,
        ),
        radius * 2.15f,
        center,
    )

    // 72 зеркальных неоновых луча + внутреннее отражение + парящие точки пиков
    val bars = 72
    val strokeW = (tau * radius / bars * 0.56f).coerceIn(2.0f, 5.2f)
    for (i in 0 until bars) {
        val ang = i * tau / bars - (PI * 0.5).toFloat()
        val sym = if (i <= bars / 2) i else bars - i
        val norm = sym / (bars / 2f)
        val bin = (sym * (a.bands - 1) / (bars / 2)).coerceIn(0, a.bands - 1)
        val level = a.levels[bin].coerceIn(0f, 1f)
        val peak = a.peaks[bin].coerceIn(0f, 1f)
        val dir = Offset(cos(ang), sin(ang))

        val barCol = when {
            norm < 0.35f -> lerp(sceneCyan, sceneElectric, norm / 0.35f)
            norm < 0.72f -> lerp(sceneElectric, sceneViolet, (norm - 0.35f) / 0.37f)
            else -> lerp(sceneViolet, sceneHot, (norm - 0.72f) / 0.28f)
        }
        val outLen = radius * (0.06f + level.pow(0.80f) * 0.86f)
        val inLen = radius * (0.04f + level.pow(0.90f) * 0.22f)

        val pStart = center + dir * (radius + 2.5f)
        val pEnd = center + dir * (radius + 2.5f + outLen)
        val pInStart = center + dir * (radius - 2.5f)
        val pInEnd = center + dir * (radius - 2.5f - inLen)

        if (level > 0.12f) {
            drawLine(barCol.copy(alpha = 0.22f + level * 0.25f), pStart, pEnd, strokeW + 3.5f, StrokeCap.Round)
        }
        drawLine(barCol, pStart, pEnd, strokeW, StrokeCap.Round)
        drawLine(lerp(barCol, Color.White, 0.70f), pStart, pEnd, strokeW * 0.36f, StrokeCap.Round)
        // Деликатное внутреннее зеркало
        drawLine(barCol.copy(alpha = 0.45f), pInStart, pInEnd, strokeW * 0.65f, StrokeCap.Round)

        // Парящая пиковая точка снаружи
        if (peak > 0.08f) {
            val peakPos = center + dir * (radius + 8f + radius * peak.pow(0.80f) * 0.88f)
            drawCircle(lerp(barCol, Color.White, 0.82f), strokeW * 0.46f, peakPos)
        }
    }

    // Внутренний HUD-реактор
    drawCircle(Color(0xFF060A16), radius * 0.70f, center)
    drawCircle(
        Brush.sweepGradient(listOf(sceneCyan, sceneElectric, sceneViolet, sceneHot, sceneCyan), center),
        radius,
        center,
        style = Stroke(2.2f),
    )
    drawCircle(sceneIce.copy(alpha = 0.22f + pulse * 0.28f), radius * 0.68f, center, style = Stroke(1.2f))
    // Вращающиеся HUD-дуги внутри кольца
    val hudR = radius * 0.50f
    for (arcIdx in 0..2) {
        drawArc(
            lerp(sceneCyan, palette.bright, arcIdx / 2f).copy(alpha = 0.45f + pulse * 0.4f),
            startAngle = (a.phase * 42f + arcIdx * 120f) % 360f,
            sweepAngle = 62f,
            useCenter = false,
            topLeft = center - Offset(hudR, hudR),
            size = Size(hudR * 2f, hudR * 2f),
            style = Stroke(2.0f, cap = StrokeCap.Round),
        )
    }
}

// =========================================================================
// 4. НЕОНОВЫЕ VU-МЕТРЫ + 24-ПОЛОСНАЯ LED-ДЕКА (LED_VU)
// =========================================================================
internal fun DrawScope.neonMeters(a: FrequencyAnalyzer, sparks: Boolean, palette: VizPalette) {
    if (size.minDimension < 1f) return
    // Лицевая панель из тёмного шлифованного металла
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1A222E), Color(0xFF0A0F17), Color(0xFF131A24))))
    for (lineY in 0 until size.height.toInt() step 4) {
        drawLine(Color.White.copy(alpha = 0.018f), Offset(0f, lineY.toFloat()), Offset(size.width, lineY.toFloat()), 1f)
    }

    val padX = size.width * 0.04f
    val gap = size.width * 0.032f
    val meterW = (size.width - padX * 2f - gap) * 0.5f
    val meterH = minOf(size.height * 0.52f, meterW * 0.72f)
    val topY = size.height * 0.08f

    for (ch in 0..1) {
        val level = if (ch == 0) a.vuL else a.vuR
        val x = padX + ch * (meterW + gap)
        val rectTop = Offset(x, topY)
        val rectSize = Size(meterW, meterH)
        val corner = CornerRadius(meterH * 0.10f)

        // Внешняя металлическая оправа + тёмное утопленное стекло
        drawRoundRect(Color(0xFF04080F), rectTop, rectSize, corner)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFF081421), Color(0xFF050B14)), topY, topY + meterH),
            rectTop + Offset(2f, 2f),
            Size(meterW - 4f, meterH - 4f),
            corner,
        )
        // Мягкая подсветка шкалы снизу
        drawCircle(
            Brush.radialGradient(
                listOf(sceneCyan.copy(alpha = 0.16f + level * 0.18f), Color.Transparent),
                Offset(x + meterW * 0.5f, topY + meterH * 0.85f),
                meterW * 0.65f,
            ),
            meterW * 0.65f,
            Offset(x + meterW * 0.5f, topY + meterH * 0.85f),
        )

        val origin = Offset(x + meterW * 0.5f, topY + meterH * 0.88f)
        val rad = minOf(meterW * 0.44f, meterH * 0.66f)
        val arcPos = origin - Offset(rad, rad)
        val arcSz = Size(rad * 2f, rad * 2f)

        // Шкала dB: ледяной циан (-20..0 dB) + горячий красный (0..+3 dB)
        drawArc(sceneIce.copy(alpha = 0.72f), 212f, 88f, false, arcPos, arcSz, style = Stroke(2.4f, cap = StrokeCap.Round))
        drawArc(sceneHot, 300f, 28f, false, arcPos, arcSz, style = Stroke(3.4f, cap = StrokeCap.Round))

        fun polar(deg: Float, r: Float): Offset {
            val aRad = deg * tau / 360f
            return origin + Offset(cos(aRad), sin(aRad)) * r
        }
        for (tick in 0..16) {
            val deg = 212f + tick * 116f / 16f
            val major = tick % 2 == 0
            val hotZone = tick >= 13
            drawLine(
                if (hotZone) sceneHot else sceneIce.copy(alpha = 0.85f),
                polar(deg, rad * if (major) 0.78f else 0.88f),
                polar(deg, rad),
                if (major) 2.0f else 1.1f,
                StrokeCap.Round,
            )
        }

        // Индикатор клиппинга (PEAK LED) в верхнем правом углу шкалы
        val db = (20f * log10(level.coerceAtLeast(0.001f)) + 38f).coerceIn(0f, 38f) / 38f
        val peakHot = db > 0.80f
        val ledPos = Offset(x + meterW - 12f, topY + 11f)
        if (peakHot) drawCircle(sceneHot.copy(alpha = 0.45f), 6.5f, ledPos)
        drawCircle(if (peakHot) sceneHot else Color(0xFF281822), 3.0f, ledPos)

        // Стрелка с мягкой тенью и неоновым стержнем
        val deg = 212f + db * 116f
        val tip = polar(deg, rad * 0.99f)
        val needleColor = if (peakHot) sceneHot else sceneIce
        drawLine(Color.Black.copy(alpha = 0.5f), origin + Offset(2f, 2f), tip + Offset(2f, 2f), 3.0f, StrokeCap.Round)
        drawLine(needleColor.copy(alpha = 0.30f), origin, tip, 7.0f, StrokeCap.Round)
        drawLine(lerp(needleColor, Color.White, 0.55f), origin, tip, 2.0f, StrokeCap.Round)
        // Металлический колпачок оси стрелки
        drawCircle(Color(0xFF1F2B3A), meterH * 0.07f, origin)
        drawCircle(needleColor, meterH * 0.038f, origin)

        // Диагональный блик стекла прибора
        clipRect(x, topY, x + meterW, topY + meterH) {
            val glare = Path().apply {
                moveTo(x + meterW * 0.08f, topY)
                lineTo(x + meterW * 0.36f, topY)
                lineTo(x + meterW * 0.14f, topY + meterH)
                lineTo(x - meterW * 0.14f, topY + meterH)
                close()
            }
            drawPath(glare, Color.White.copy(alpha = 0.045f))
        }
        drawRoundRect(Color(0xFF475C72), rectTop, rectSize, corner, style = Stroke(1.5f))
    }

    // ---- НИЖНЯЯ 24-ПОЛОСНАЯ LED-ДЕКА (РЕЖИМ «СПЕКТР» ИЛИ «ИСКРЫ») ----
    val deckTop = topY + meterH + size.height * 0.075f
    val deckH = (size.height - deckTop - size.height * 0.07f).coerceAtLeast(18f)
    val deckW = size.width - padX * 2f
    drawRoundRect(Color(0xFF050A11), Offset(padX, deckTop), Size(deckW, deckH), CornerRadius(8f))
    drawRoundRect(Color(0xFF2E3F52), Offset(padX, deckTop), Size(deckW, deckH), CornerRadius(8f), style = Stroke(1.2f))

    val cols = a.bands24
    val rows = 8
    val innerPad = 6f
    val colPitch = (deckW - innerPad * 2f) / cols
    val rowPitch = (deckH - innerPad * 2f) / rows
    val cellW = (colPitch * 0.72f).coerceAtLeast(2f)
    val cellH = (rowPitch * 0.68f).coerceAtLeast(1.8f)

    for (b in 0 until cols) {
        val lvl = a.levels24[b].coerceIn(0f, 1f)
        val peak = a.peaks24[b].coerceIn(0f, 1f)
        val peakRow = (peak * rows).toInt().coerceIn(0, rows - 1)
        val cx = padX + innerPad + b * colPitch + (colPitch - cellW) * 0.5f

        for (r in 0 until rows) {
            val cy = deckTop + deckH - innerPad - (r + 1) * rowPitch + (rowPitch - cellH) * 0.5f
            val baseCol = when {
                r >= 6 -> sceneHot
                r >= 4 -> lerp(sceneIce, palette.bright, 0.45f)
                else -> sceneIce
            }
            val lit = if (sparks) {
                val sparkIdx = b * 12 + (r * 12 / rows).coerceIn(0, 11)
                a.sparkMatrix[sparkIdx].coerceIn(0f, 1f)
            } else {
                (lvl * rows - r).coerceIn(0f, 1f)
            }
            val isPeak = !sparks && peak > 0.08f && r == peakRow
            val col = when {
                isPeak -> Color.White
                lit > 0.06f -> lerp(Color(0xFF101926), baseCol, lit)
                else -> Color(0xFF0E1622)
            }
            if (lit > 0.55f || isPeak) {
                drawRoundRect(baseCol.copy(alpha = 0.25f), Offset(cx - 1f, cy - 1f), Size(cellW + 2f, cellH + 2f), CornerRadius(2f))
            }
            drawRoundRect(col, Offset(cx, cy), Size(cellW, cellH), CornerRadius(1.5f))
        }
    }
}

// =========================================================================
// 5. ОСЦИЛЛОГРАФ (WAVE) — Студийный фосфорный CRT-осциллограф
// =========================================================================
internal fun DrawScope.oscilloscopeWave(a: FrequencyAnalyzer, palette: VizPalette) {
    if (size.minDimension < 1f) return
    drawRect(Brush.verticalGradient(listOf(Color(0xFF050A14), Color(0xFF081220), Color(0xFF04070E))))

    val padX = size.width * 0.045f
    val padY = size.height * 0.09f
    val w = size.width - padX * 2f
    val h = size.height - padY * 2f
    val midY = padY + h * 0.5f

    // ЭЛТ-рамка и калибровочная координатная сетка
    drawRoundRect(Color(0xFF050D17), Offset(padX, padY), Size(w, h), CornerRadius(10f))
    val gridCol = sceneCyan.copy(alpha = 0.09f)
    for (gx in 1..7) {
        val x = padX + w * gx / 8f
        drawLine(gridCol, Offset(x, padY), Offset(x, padY + h), 1f)
    }
    for (gy in 1..5) {
        val y = padY + h * gy / 6f
        drawLine(gridCol, Offset(padX, y), Offset(padX + w, y), 1f)
    }
    // Центральные оси с рисками
    drawLine(sceneCyan.copy(alpha = 0.20f), Offset(padX, midY), Offset(padX + w, midY), 1.2f)
    drawLine(sceneCyan.copy(alpha = 0.18f), Offset(center.x, padY), Offset(center.x, padY + h), 1.2f)

    // Вторичная эхо-волна (гармонический шлейф)
    val echoPath = a.pathFill
    echoPath.reset()
    val len = a.streamMain.size
    for (i in 0 until len) {
        val t = i / (len - 1f)
        val x = padX + t * w
        val shifted = a.streamMain[(i + 5) % len] * 0.72f
        val y = midY + shifted * h * 0.36f
        if (i == 0) echoPath.moveTo(x, y) else echoPath.lineTo(x, y)
    }
    drawPath(echoPath, sceneViolet.copy(alpha = 0.28f), style = Stroke(3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Главная сглаженная кривая осциллографа с 3-слойным фосфорным свечением
    val mainPath = a.pathMain
    mainPath.reset()
    var prevX = padX
    var prevY = midY + a.streamMain[0] * h * 0.40f
    mainPath.moveTo(prevX, prevY)
    for (i in 1 until len) {
        val t = i / (len - 1f)
        val x = padX + t * w
        val y = midY + a.streamMain[i] * h * 0.40f
        mainPath.quadraticTo(prevX, prevY, (prevX + x) * 0.5f, (prevY + y) * 0.5f)
        prevX = x
        prevY = y
    }
    mainPath.lineTo(prevX, prevY)

    val beamBrush = Brush.horizontalGradient(listOf(sceneCyan, palette.bright, sceneHot, sceneCyan), padX, padX + w)
    drawPath(mainPath, sceneCyan.copy(alpha = 0.18f + a.bassPulse * 0.16f), style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(mainPath, beamBrush, style = Stroke(4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(mainPath, Color.White.copy(alpha = 0.88f), style = Stroke(1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    drawRoundRect(sceneCyan.copy(alpha = 0.30f), Offset(padX, padY), Size(w, h), CornerRadius(10f), style = Stroke(1.3f))
}

// =========================================================================
// 6. ПОЛЯРНОЕ СИЯНИЕ (PARTICLES) — Северное сияние над горами и звёздами
// =========================================================================
internal fun DrawScope.auroraParticles(a: FrequencyAnalyzer, palette: VizPalette) {
    if (size.minDimension < 1f) return
    val w = size.width
    val h = size.height
    val pulse = a.bassPulse.coerceIn(0f, 1f)

    // Арктическое ночное небо
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF020612), Color(0xFF071329), Color(0xFF0A1F33), Color(0xFF060E1B)),
        ),
    )

    // Звёздное небо с мягким мерцанием
    for (s in 0 until 38) {
        val sx = ((s * 83 + 17) % 311) / 311f * w
        val sy = ((s * 47 + 29) % 211) / 211f * h * 0.78f
        val tw = 0.25f + 0.55f * (0.5f + 0.5f * sin(a.phase * (1.2f + (s % 4) * 0.4f) + s))
        val r = if (s % 7 == 0) 1.8f else 1.0f
        drawCircle(Color.White.copy(alpha = tw.coerceIn(0.1f, 0.85f)), r, Offset(sx, sy))
    }

    // 5 струящихся лент северного сияния с вертикальным свечением штор
    val curtainColors = listOf(
        sceneEmerald to sceneCyan,
        sceneCyan to sceneViolet,
        Color(0xFF2DD4BF) to sceneEmerald,
        sceneViolet to sceneHot,
        palette.bright to sceneCyan,
    )
    val steps = 34
    for (layer in 0 until 5) {
        val (colBottom, colTop) = curtainColors[layer]
        val baseY = h * (0.34f + layer * 0.085f)
        val curtainH = h * (0.28f + (layer % 3) * 0.06f) * (1f + pulse * 0.28f)
        val ribbon = a.pathMain
        ribbon.reset()

        val bottomPts = Array(steps + 1) { s ->
            val t = s / steps.toFloat()
            val x = t * w
            val bin = (t * (a.bands - 1)).toInt().coerceIn(0, a.bands - 1)
            val lvl = a.levels[bin].coerceIn(0f, 1f)
            val wave = sin(t * tau * (1.15f + layer * 0.22f) + a.phase * (0.45f + layer * 0.12f) + layer * 1.4f)
            val y = baseY + wave * h * 0.085f - lvl * h * 0.12f
            Offset(x, y)
        }

        ribbon.moveTo(bottomPts[0].x, bottomPts[0].y)
        for (s in 1..steps) {
            val prev = bottomPts[s - 1]
            val cur = bottomPts[s]
            ribbon.quadraticTo(prev.x, prev.y, (prev.x + cur.x) * 0.5f, (prev.y + cur.y) * 0.5f)
        }
        ribbon.lineTo(bottomPts[steps].x, bottomPts[steps].y)
        // Верхняя граница шторы уходит к верхнему краю неба с мягким градиентом в ноль (без резких полос!)
        val maxBotY = bottomPts.maxOf { it.y }
        val minTopY = (bottomPts.minOf { it.y } - curtainH * 1.15f).coerceAtLeast(0f)
        ribbon.lineTo(w, minTopY)
        ribbon.lineTo(0f, minTopY)
        ribbon.close()

        drawPath(
            ribbon,
            Brush.verticalGradient(
                listOf(
                    Color.Transparent,
                    colTop.copy(alpha = 0.05f + a.high * 0.10f),
                    colBottom.copy(alpha = 0.24f + a.energy * 0.22f),
                    Color.Transparent,
                ),
                minTopY,
                maxBotY + h * 0.04f,
            ),
        )

        // Яркая светящаяся нижняя кромка сияния
        val edge = a.pathFill
        edge.reset()
        edge.moveTo(bottomPts[0].x, bottomPts[0].y)
        for (s in 1..steps) {
            val prev = bottomPts[s - 1]
            val cur = bottomPts[s]
            edge.quadraticTo(prev.x, prev.y, (prev.x + cur.x) * 0.5f, (prev.y + cur.y) * 0.5f)
        }
        drawPath(edge, colBottom.copy(alpha = 0.36f + pulse * 0.30f), style = Stroke(3.6f, cap = StrokeCap.Round))
        drawPath(edge, lerp(colBottom, Color.White, 0.55f).copy(alpha = 0.45f), style = Stroke(1.3f, cap = StrokeCap.Round))
    }

    // Всплывающие светящиеся частицы сияния
    for (p in 0 until 20) {
        val bin = (p * a.bands / 20).coerceIn(0, a.bands - 1)
        val lvl = a.levels[bin].coerceIn(0f, 1f)
        val px = ((p * 67f + sin(a.phase * 0.6f + p) * 28f) % w + w) % w
        val py = h * 0.86f - ((a.phase * (14f + (p % 4) * 5f) + p * 31f) % (h * 0.78f))
        val col = if (p % 2 == 0) sceneEmerald else sceneCyan
        drawCircle(col.copy(alpha = 0.16f + lvl * 0.34f), 3.6f + lvl * 3.5f, Offset(px, py))
        drawCircle(Color.White.copy(alpha = 0.45f + lvl * 0.5f), 1.3f + lvl * 1.1f, Offset(px, py))
    }

    // Далёкий горный хребет внизу с тонким отблеском северного сияния
    val ridge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.87f)
        lineTo(w * 0.14f, h * 0.76f)
        lineTo(w * 0.28f, h * 0.85f)
        lineTo(w * 0.44f, h * 0.73f)
        lineTo(w * 0.60f, h * 0.84f)
        lineTo(w * 0.78f, h * 0.74f)
        lineTo(w * 0.91f, h * 0.83f)
        lineTo(w, h * 0.79f)
        lineTo(w, h)
        close()
    }
    drawPath(ridge, Color(0xFF040914))
    drawPath(ridge, sceneEmerald.copy(alpha = 0.28f + pulse * 0.25f), style = Stroke(1.4f, join = StrokeJoin.Round))
}

// =========================================================================
// 7. КОТ В ГОРОДЕ (RUNNER) — Неоновый мегаполис-эквалайзер + мультяшный бегущий кот
// =========================================================================
internal fun DrawScope.drawCatRunner(a: FrequencyAnalyzer) {
    if (size.minDimension < 1f) return
    val w = size.width
    val h = size.height
    val u = minOf(w / 240f, h / 140f)
    val ground = h * 0.80f
    val time = a.runnerSeconds
    val catX = w * 0.28f
    val pulse = a.bassPulse.coerceIn(0f, 1f)
    val hit = a.bassHit.coerceIn(0f, 1f)
    val bass = a.bass.coerceIn(0f, 1f)
    val mid = a.mid.coerceIn(0f, 1f)
    val high = a.high.coerceIn(0f, 1f)

    // Глубокое ночное неоновое небо с пульсирующим городским заревом
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF050816), Color(0xFF111636), Color(0xFF251B4A), Color(0xFF432357)),
            0f,
            ground,
        ),
    )

    // Горизонтальное неоновое зарево под ритм баса
    drawCircle(
        Brush.radialGradient(
            listOf(
                sceneHot.copy(alpha = 0.16f + pulse * 0.18f + hit * 0.10f),
                sceneViolet.copy(alpha = 0.08f + mid * 0.08f),
                Color.Transparent,
            ),
            Offset(w * 0.5f, ground),
            w * 0.68f,
        ),
        w * 0.68f,
        Offset(w * 0.5f, ground),
    )

    // Мерцающие звёзды
    for (i in 0..38) {
        val sx = ((i * 197 + i * i * 37 + 19) % 251) / 251f * w
        val sy = ((i * 113 + i * i * 53 + 29) % 197) / 197f * ground * 0.54f
        val tw = 0.22f + 0.68f * (0.5f + 0.5f * sin(time * 2.5f + i * 1.3f))
        val sr = u * (0.42f + (i % 3) * 0.24f) * (1f + high * 0.35f)
        drawCircle(Color(0xFFF0EEFF).copy(alpha = tw.coerceIn(0.1f, 0.95f)), sr, Offset(sx, sy))
    }

    // Большая сияющая луна, мягко дышащая в такт биту
    val moon = Offset(w * 0.82f, h * 0.19f)
    val moonR = (15.5f + pulse * 1.8f) * u
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFE6B8).copy(alpha = 0.32f + pulse * 0.18f), Color.Transparent),
            moon,
            moonR * 3.2f,
        ),
        moonR * 3.2f,
        moon,
    )
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFF9EA), Color(0xFFFFD08E)), moon - Offset(3f * u, 3f * u), moonR),
        moonR,
        moon,
    )
    drawCircle(Color(0xFFE5B47D).copy(alpha = 0.28f), 3.4f * u, moon + Offset(4.2f * u, -1.8f * u))
    drawCircle(Color(0xFFE5B47D).copy(alpha = 0.22f), 2.1f * u, moon + Offset(-3.8f * u, 4.2f * u))

    // Слоистые ночные облака
    for (cIdx in 0..2) {
        val cw = (48f + cIdx * 14f) * u
        val cx = w - ((time * (5.2f + cIdx * 2.3f) * u + cIdx * w * 0.35f) % (w + cw * 1.4f)) + cw * 0.2f
        val cy = h * (0.13f + cIdx * 0.08f)
        drawRoundRect(Color(0xFF45366B).copy(alpha = 0.28f), Offset(cx, cy), Size(cw, 6.2f * u), CornerRadius(3.2f * u))
        drawRoundRect(Color(0xFF5D468C).copy(alpha = 0.22f), Offset(cx + cw * 0.18f, cy - 3f * u), Size(cw * 0.56f, 5.2f * u), CornerRadius(2.8f * u))
    }

    // ---- СЛОЙ 1: ДАЛЬНИЕ НЕБОСКРЁБЫ-ЭКВАЛАЙЗЕРЫ (вырастают и опускаются строго под частоты и бит!) ----
    val farCols = 14
    val farStride = w / farCols
    val farTravel = time * w * 0.045f
    val farFirst = (farTravel / farStride).toInt()
    val farSlip = farTravel % farStride
    for (i in 0..farCols + 1) {
        val seed = ((farFirst + i) % 37 + 37) % 37
        val bx = i * farStride - farSlip
        val screenFrac = ((bx + farStride * 0.5f) / w).coerceIn(0f, 1f)
        val bandIdx = (screenFrac * (a.bands - 1)).toInt().coerceIn(0, a.bands - 1)
        val bandLvl = a.levels[bandIdx].coerceIn(0f, 1f).pow(0.82f)
        val bandPeak = a.peaks[bandIdx].coerceIn(0f, 1f)
        val beatKick = if (bandIdx < a.bands / 3) pulse * 0.24f + hit * 0.16f else pulse * 0.10f

        val baseRatio = 0.14f + (seed % 5) * 0.025f
        val dynamicRatio = bandLvl * 0.54f + beatKick
        val bh = (ground * (baseRatio + dynamicRatio)).coerceIn(ground * 0.13f, ground * 0.80f)
        val bw = farStride * 0.84f
        val bottom = ground - 2f * u
        val topY = bottom - bh

        val roofColor = when {
            screenFrac < 0.33f -> lerp(sceneCyan, sceneElectric, screenFrac / 0.33f)
            screenFrac < 0.66f -> lerp(sceneElectric, sceneViolet, (screenFrac - 0.33f) / 0.33f)
            else -> lerp(sceneViolet, sceneHot, (screenFrac - 0.66f) / 0.34f)
        }

        drawRoundRect(
            Brush.verticalGradient(
                listOf(lerp(Color(0xFF282B59), roofColor, 0.22f + bandLvl * 0.22f), Color(0xFF171A38), Color(0xFF0E1126)),
                topY,
                bottom,
            ),
            Offset(bx, topY),
            Size(bw, bh),
            CornerRadius(2.2f * u),
        )
        // Неоновая светящаяся корона крыши, реагирующая на пик частоты
        drawLine(
            roofColor.copy(alpha = 0.45f + bandLvl * 0.55f),
            Offset(bx + 1f * u, topY + 0.8f * u),
            Offset(bx + bw - 1f * u, topY + 0.8f * u),
            (1.6f + bandLvl * 1.4f) * u,
            StrokeCap.Round,
        )
        // Шпиль с маячком на высоких зданиях
        if (seed % 2 == 0) {
            val ax = bx + bw * 0.5f
            val spireH = (7f + bandPeak * 10f) * u
            drawLine(roofColor.copy(alpha = 0.55f), Offset(ax, topY), Offset(ax, topY - spireH), 1.0f * u)
            drawCircle(roofColor.copy(alpha = 0.35f + bandLvl * 0.65f), (1.4f + bandLvl * 1.2f) * u, Offset(ax, topY - spireH))
        }
        // Тонкие окна дальних башен (появляются по мере роста здания)
        val farWinRows = ((bh - 8f * u) / (7.5f * u)).toInt().coerceIn(0, 12)
        for (r in 1..farWinRows) {
            val wy = bottom - r * 7.5f * u
            val litAlpha = (0.10f + bandLvl * 0.45f).coerceIn(0.08f, 0.72f)
            drawLine(
                roofColor.copy(alpha = litAlpha),
                Offset(bx + bw * 0.20f, wy),
                Offset(bx + bw * 0.80f, wy),
                1.2f * u,
                StrokeCap.Round,
            )
        }
    }

    // ---- СЛОЙ 2: БЛИЖНИЕ ДОМА ГОРОДА (растут и опускаются под конкретные частотные зоны: бас / вокал / синт / верх!) ----
    val midCols = 7
    val midStride = w / midCols
    val midTravel = time * w * 0.145f
    val midFirst = (midTravel / midStride).toInt()
    val midSlip = midTravel % midStride
    for (i in 0..midCols + 1) {
        val seed = ((midFirst + i) % 31 + 31) % 31
        val bx = i * midStride - midSlip
        val bw = midStride * (0.76f + (seed % 3) * 0.05f)
        // Привязываем каждый дом к определённой частотной полосе (бас, нижняя середина, середина, высокие)
        val freqGroup = seed % 4
        val bandEnergy = when (freqGroup) {
            0 -> (bass * 0.75f + pulse * 0.45f + hit * 0.30f).coerceIn(0f, 1.15f)
            1 -> (a.levels[(a.bands * 0.24f).toInt().coerceIn(0, a.bands - 1)] * 0.85f + pulse * 0.28f).coerceIn(0f, 1.1f)
            2 -> (mid * 0.85f + a.levels[(a.bands * 0.52f).toInt().coerceIn(0, a.bands - 1)] * 0.35f).coerceIn(0f, 1.1f)
            else -> (high * 0.85f + a.levels[(a.bands * 0.78f).toInt().coerceIn(0, a.bands - 1)] * 0.40f).coerceIn(0f, 1.1f)
        }
        val accentCol = when (freqGroup) {
            0 -> sceneHot
            1 -> sceneCyan
            2 -> sceneViolet
            else -> sceneGold
        }

        val baseH = ground * (0.16f + (seed % 4) * 0.032f)
        val growH = ground * (0.38f * bandEnergy.pow(0.86f))
        val bh = (baseH + growH).coerceIn(ground * 0.15f, ground * 0.66f)
        val topY = ground - bh

        // Корпус здания с чёткой мультяшной обводкой и неоновым контровым светом
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFF1A2242), Color(0xFF11162E), Color(0xFF0A0E1E)), topY, ground),
            Offset(bx, topY),
            Size(bw, bh),
            CornerRadius(2.4f * u),
        )
        // Боковая неоновая грань
        drawLine(
            accentCol.copy(alpha = 0.28f + bandEnergy.coerceAtMost(1f) * 0.55f),
            Offset(bx + 1f * u, topY + 2f * u),
            Offset(bx + 1f * u, ground),
            1.4f * u,
        )
        // Светящаяся кромка крыши
        drawLine(
            lerp(accentCol, Color.White, 0.35f).copy(alpha = 0.65f + bandEnergy.coerceAtMost(1f) * 0.35f),
            Offset(bx + 1f * u, topY),
            Offset(bx + bw - 1f * u, topY),
            2.0f * u,
            StrokeCap.Round,
        )

        // Надстройки на крыше, движущиеся вместе со зданием
        if (seed % 3 == 0) {
            drawRoundRect(Color(0xFF1E294A), Offset(bx + bw * 0.18f, topY - 5f * u), Size(bw * 0.34f, 5f * u), CornerRadius(1.2f * u))
            drawLine(accentCol.copy(alpha = 0.6f), Offset(bx + bw * 0.72f, topY), Offset(bx + bw * 0.72f, topY - 9f * u), 1.1f * u)
            drawCircle(accentCol, 1.5f * u, Offset(bx + bw * 0.72f, topY - 9.5f * u))
        }

        // Вертикальная неоновая вывеска
        if (seed % 2 == 1 && bh > ground * 0.24f) {
            val sx = bx + bw - 5.2f * u
            val sy = topY + bh * 0.18f
            val sh = minOf(bh * 0.40f, 22f * u)
            drawRoundRect(
                accentCol.copy(alpha = 0.24f + bandEnergy.coerceAtMost(1f) * 0.32f),
                Offset(sx - 2f * u, sy - 1.5f * u),
                Size(6.6f * u, sh + 3f * u),
                CornerRadius(2.5f * u),
            )
            drawRoundRect(lerp(accentCol, Color.White, 0.25f), Offset(sx, sy), Size(2.6f * u, sh), CornerRadius(1.2f * u))
        }

        // Уютные окна: количество этажей меняется в реальном времени по мере роста/опускания дома!
        val winStep = 7.8f * u
        val winRows = ((bh - 6f * u) / winStep).toInt().coerceIn(0, 10)
        for (row in 1..winRows) {
            val wy = ground - row * winStep
            for (col in 0..2) {
                if ((row * 3 + col + seed) % 4 != 0) {
                    val winCol = when {
                        (seed + row) % 5 == 0 -> accentCol
                        else -> Color(0xFFFFD48F)
                    }
                    val wx = bx + bw * (0.14f + col * 0.24f)
                    val wAlpha = (0.20f + bandEnergy * 0.52f + pulse * 0.14f).coerceIn(0.16f, 0.94f)
                    drawRoundRect(
                        winCol.copy(alpha = wAlpha),
                        Offset(wx, wy),
                        Size(bw * 0.15f, 3.0f * u),
                        CornerRadius(0.9f * u),
                    )
                }
            }
        }
    }

    // Уличные фонари с тёплыми конусами света
    val lampStride = w * 0.56f
    val lampTravel = time * w * 0.36f
    val lampSlip = lampTravel % lampStride
    for (l in 0..2) {
        val lx = l * lampStride - lampSlip + lampStride * 0.28f
        val topY = ground - 42f * u
        drawLine(Color(0xFF28324C), Offset(lx, ground), Offset(lx, topY), 2.1f * u, StrokeCap.Round)
        drawArc(Color(0xFF28324C), 180f, 120f, false, Offset(lx, topY - 4f * u), Size(10f * u, 9f * u), style = Stroke(1.8f * u, cap = StrokeCap.Round))
        val bulb = Offset(lx + 8.5f * u, topY - 0.5f * u)
        val cone = Path().apply {
            moveTo(bulb.x - 1.5f * u, bulb.y + 1f * u)
            lineTo(bulb.x + 22f * u, ground)
            lineTo(bulb.x - 20f * u, ground)
            close()
        }
        drawPath(cone, Brush.verticalGradient(listOf(Color(0xFFFFDE9E).copy(alpha = 0.22f + pulse * 0.08f), Color.Transparent), bulb.y, ground))
        drawCircle(Color(0xFFFFE5A8).copy(alpha = 0.45f), 5.5f * u, bulb)
        drawCircle(Color(0xFFFFF7DC), 2.2f * u, bulb)
    }

    // Влажный ночной асфальт с неоновыми отражениями
    drawRect(Brush.verticalGradient(listOf(Color(0xFF151C33), Color(0xFF080C17)), ground, h), Offset(0f, ground), Size(w, h - ground))
    drawLine(
        Brush.horizontalGradient(listOf(sceneCyan, sceneViolet, sceneHot, sceneCyan)),
        Offset(0f, ground),
        Offset(w, ground),
        (1.8f + pulse * 1.2f) * u,
    )
    val dashStride = w / 5.5f
    for (i in 0..6) {
        val dx = i * dashStride - (time * w * 0.50f) % dashStride
        drawRoundRect(
            (if (i % 2 == 0) sceneCyan else sceneHot).copy(alpha = 0.22f + pulse * 0.30f),
            Offset(dx, ground + 9f * u),
            Size(dashStride * 0.40f, 2.2f * u),
            CornerRadius(1.1f * u),
        )
    }

    // Препятствие (неоновый барьер) и плавная парабола прыжка кота
    val cycle = time % 3.1f
    val obstacleX = w * (1.16f - cycle * 0.49f)
    val jumpDist = abs(obstacleX - catX) / (w * 0.21f)
    val jump = (1f - jumpDist).coerceIn(0f, 1f)
    val lift = sin(jump * PI.toFloat() * 0.5f) * 38f * u

    val obW = 16.5f * u
    val obH = 18.5f * u
    drawOval(Color.Black.copy(alpha = 0.48f), Offset(obstacleX - obW * 0.72f, ground - 2f * u), Size(obW * 1.44f, 5f * u))
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF2E234A), Color(0xFF141128)), ground - obH, ground),
        Offset(obstacleX - obW * 0.5f, ground - obH),
        Size(obW, obH),
        CornerRadius(2.8f * u),
    )
    drawLine(sceneHot, Offset(obstacleX - obW * 0.38f, ground - obH * 0.66f), Offset(obstacleX + obW * 0.38f, ground - obH * 0.66f), 2.5f * u, StrokeCap.Round)
    drawLine(sceneCyan, Offset(obstacleX - obW * 0.38f, ground - obH * 0.34f), Offset(obstacleX + obW * 0.38f, ground - obH * 0.34f), 2.1f * u, StrokeCap.Round)
    drawRoundRect(sceneHot.copy(alpha = 0.75f), Offset(obstacleX - obW * 0.5f, ground - obH), Size(obW, obH), CornerRadius(2.8f * u), style = Stroke(1.3f * u))

    // Тень бегущего кота на асфальте
    val shadowScale = (1f - jump * 0.42f).coerceIn(0.35f, 1f)
    drawOval(
        Color.Black.copy(alpha = 0.50f * shadowScale),
        Offset(catX - 25f * u * shadowScale, ground - 2.6f * u),
        Size(50f * u * shadowScale, 6.2f * u),
    )

    // Неоновые искры и облачка пыли из-под лап при беге
    if (jump < 0.09f) {
        for (d in 0..3) {
            val dt = ((time * 4.4f + d * 0.25f) % 1f)
            val dustCol = if (d % 2 == 0) sceneCyan else Color(0xFFFFD8A8)
            drawCircle(
                dustCol.copy(alpha = (1f - dt) * (0.28f + pulse * 0.25f)),
                (1.2f + dt * 3.2f) * u,
                Offset(catX - (16f + dt * 28f) * u, ground - (2f + dt * 6.5f) * u),
            )
        }
    }

    // Выразительный мультяшный бегущий шотландский кот!
    val pitchAngle = when {
        jump > 0.08f && obstacleX > catX -> -17f * jump
        jump > 0.08f && obstacleX <= catX -> 12f * jump
        else -> sin(time * 16f) * 3.6f
    }
    translate(catX, ground - lift) {
        rotate(pitchAngle, Offset(0f, -16f * u)) {
            drawRunningFold(u, time, jump, pulse)
        }
    }
}

private val runnerOutline = Color(0xFF0F1422)
private val runnerFurLight = Color(0xFFC5D0DE)
private val runnerFur = Color(0xFF94A3B8)
private val runnerShadow = Color(0xFF5D6C82)
private val runnerHighlight = Color(0xFFEDF2F7)
private val runnerScarf = Color(0xFFFF5E7E)
private val runnerScarfDark = Color(0xFFD63256)

private fun DrawScope.drawRunningFold(u: Float, time: Float, jump: Float, pulse: Float) {
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    val stride = time * 16.5f
    val bob = sin(stride * 2f) * 1.6f * (1f - jump)
    val stretch = jump * 5.2f + cos(stride) * 1.8f * (1f - jump)

    // 1. Пушистый полосатый хвост (динамичная S-волна за спиной)
    val tailWave = sin(stride * 0.85f) * 4.2f
    val tail = Path().apply {
        moveTo((-19f - stretch * 0.4f) * u, (-18f + bob) * u)
        cubicTo(
            (-32f - stretch * 0.5f) * u, (-17f + bob) * u,
            (-39f - stretch * 0.6f) * u, (-34f + tailWave) * u,
            (-47f - stretch * 0.6f) * u, (-27f + tailWave * 1.2f) * u,
        )
    }
    drawPath(tail, runnerOutline, style = Stroke(9.2f * u, cap = StrokeCap.Round))
    drawPath(tail, runnerShadow, style = Stroke(6.2f * u, cap = StrokeCap.Round))
    drawPath(tail, runnerFur, style = Stroke(3.4f * u, cap = StrokeCap.Round))
    drawCircle(runnerHighlight, 2.4f * u, p(-47f - stretch * 0.6f, -27f + tailWave * 1.2f))

    // Вспомогательная функция для выразительных мультяшных лап с коленом и подушечкой
    fun drawCatLeg(front: Boolean, near: Boolean, phaseOff: Float) {
        val swing = sin(stride + phaseOff)
        val hipX = if (front) 13f + stretch * 0.5f else -14f - stretch * 0.5f
        val hipY = (-16f + bob)
        val reachX = if (front) jump * 11f else -jump * 11f
        val kneeX = hipX + (if (front) -2.5f else 4.5f) + swing * (5.5f - jump * 2.5f) + reachX * 0.45f
        val lift = maxOf(0f, cos(stride + phaseOff)) * 6.8f * (1f - jump * 0.5f) + jump * 7.5f
        val kneeY = -8.5f - lift * 0.42f + bob * 0.4f
        val footX = hipX + swing * (11.5f - jump * 7.5f) + reachX
        val footY = -2.8f - lift
        val legColor = if (near) runnerFur else runnerShadow
        val pawColor = if (near) runnerHighlight else runnerFur

        drawLine(runnerOutline, p(hipX, hipY), p(kneeX, kneeY), 8.0f * u, StrokeCap.Round)
        drawLine(runnerOutline, p(kneeX, kneeY), p(footX, footY), 6.8f * u, StrokeCap.Round)
        drawLine(legColor, p(hipX, hipY), p(kneeX, kneeY), 5.2f * u, StrokeCap.Round)
        drawLine(legColor, p(kneeX, kneeY), p(footX, footY), 4.2f * u, StrokeCap.Round)
        // Округлая лапка с обводкой
        drawOval(runnerOutline, p(footX - 3.6f, footY - 2.6f), Size(8.0f * u, 5.4f * u))
        drawOval(pawColor, p(footX - 2.7f, footY - 1.9f), Size(6.2f * u, 3.9f * u))
        if (lift > 3.5f) {
            drawCircle(Color(0xFFF48EA4), 1.0f * u, p(footX + 0.6f, footY + 0.6f))
        }
    }

    // 2. Дальние лапы (за туловищем)
    drawCatLeg(front = false, near = false, phaseOff = 0.0f)
    drawCatLeg(front = true, near = false, phaseOff = 2.55f)

    // 3. Гибкое плюшевое туловище с градиентом, полосками на спинке и светлым пузиком
    val torsoPath = Path().apply {
        val leftX = -22f - stretch * 0.65f
        val rightX = 21f + stretch * 0.65f
        moveTo(leftX * u, (-17f + bob) * u)
        cubicTo(leftX * u, (-31f + bob) * u, rightX * u, (-32f + bob) * u, rightX * u, (-19f + bob) * u)
        cubicTo((rightX + 2f) * u, (-8f + bob) * u, (leftX + 3f) * u, (-6f + bob) * u, leftX * u, (-17f + bob) * u)
        close()
    }
    drawPath(
        torsoPath,
        Brush.verticalGradient(listOf(runnerFurLight, runnerFur, runnerShadow), (-32f + bob) * u, (-7f + bob) * u),
    )
    // Мягкий светлый животик
    drawOval(runnerHighlight.copy(alpha = 0.85f), p(-10f, -15.5f + bob), Size((24f + stretch * 0.5f) * u, 7.2f * u))
    // Неоновый контровой блик вдоль спины
    drawPath(torsoPath, sceneCyan.copy(alpha = 0.30f + pulse * 0.25f), style = Stroke(2.2f * u))
    drawPath(torsoPath, runnerOutline, style = Stroke(1.9f * u, join = StrokeJoin.Round))
    // Три милых полоски на спинке
    for (s in -1..1) {
        val sx = s * 6.5f - 2f
        drawLine(
            runnerShadow.copy(alpha = 0.65f),
            p(sx, -27.5f + bob),
            p(sx - 1.5f, -21.5f + bob),
            2.1f * u,
            StrokeCap.Round,
        )
    }

    // 4. Ближние лапы (перед туловищем)
    drawCatLeg(front = false, near = true, phaseOff = 0.72f)
    drawCatLeg(front = true, near = true, phaseOff = 3.25f)

    // 5. Развевающийся яркий шарф с двумя лентами на ветру!
    val headX = 18.5f + stretch * 0.65f
    val headY = -30.5f + bob * 0.55f
    val scarfWave1 = sin(stride * 0.9f) * 4.5f
    val scarfWave2 = cos(stride * 0.9f + 0.8f) * 3.8f
    val scarfTailBack = Path().apply {
        moveTo((headX - 6f) * u, (headY + 12f) * u)
        cubicTo((headX - 18f) * u, (headY + 9f + scarfWave2) * u, (headX - 31f) * u, (headY + 16f - scarfWave2) * u, (headX - 40f) * u, (headY + 11f + scarfWave2) * u)
        lineTo((headX - 37f) * u, (headY + 17f + scarfWave2) * u)
        cubicTo((headX - 28f) * u, (headY + 21f - scarfWave2) * u, (headX - 16f) * u, (headY + 15f + scarfWave2) * u, (headX - 4f) * u, (headY + 16f) * u)
        close()
    }
    drawPath(scarfTailBack, runnerScarfDark)
    drawPath(scarfTailBack, runnerOutline, style = Stroke(1.4f * u, join = StrokeJoin.Round))

    val scarfTailFront = Path().apply {
        moveTo((headX - 5f) * u, (headY + 11f) * u)
        cubicTo((headX - 16f) * u, (headY + 5f + scarfWave1) * u, (headX - 28f) * u, (headY + 10f - scarfWave1) * u, (headX - 36f) * u, (headY + 4f + scarfWave1) * u)
        lineTo((headX - 33f) * u, (headY + 11f + scarfWave1) * u)
        cubicTo((headX - 24f) * u, (headY + 16f - scarfWave1) * u, (headX - 14f) * u, (headY + 13f + scarfWave1) * u, (headX - 2f) * u, (headY + 15f) * u)
        close()
    }
    drawPath(scarfTailFront, Brush.horizontalGradient(listOf(runnerScarfDark, runnerScarf), (headX - 36f) * u, headX * u))
    drawPath(scarfTailFront, runnerOutline, style = Stroke(1.5f * u, join = StrokeJoin.Round))

    // Воротник шарфа вокруг шеи
    drawRoundRect(runnerScarf, p(headX - 9f, headY + 9f), Size(18f * u, 6.8f * u), CornerRadius(3.4f * u))
    drawRoundRect(runnerOutline, p(headX - 9f, headY + 9f), Size(18f * u, 6.8f * u), CornerRadius(3.4f * u), style = Stroke(1.5f * u))

    // 6. Крупная выразительная мультяшная голова шотландского вислоухого кота
    // Дальнее ушко
    val farEar = Path().apply {
        moveTo((headX + 5f) * u, (headY - 12f) * u)
        quadraticTo((headX + 14f) * u, (headY - 16f) * u, (headX + 17f) * u, (headY - 8f) * u)
        quadraticTo((headX + 12f) * u, (headY - 6f) * u, (headX + 5f) * u, (headY - 12f) * u)
        close()
    }
    drawPath(farEar, runnerShadow)
    drawPath(farEar, runnerOutline, style = Stroke(1.5f * u, join = StrokeJoin.Round))

    // Округлая плюшевая форма головы
    val headPath = Path().apply {
        moveTo((headX + 3f) * u, (headY - 14f) * u)
        cubicTo((headX + 18f) * u, (headY - 14f) * u, (headX + 23f) * u, (headY - 4f) * u, (headX + 22f) * u, (headY + 4f) * u)
        cubicTo((headX + 21f) * u, (headY + 12f) * u, (headX + 10f) * u, (headY + 14f) * u, (headX + 1f) * u, (headY + 13f) * u)
        cubicTo((headX - 11f) * u, (headY + 12f) * u, (headX - 14f) * u, (headY + 2f) * u, (headX - 12f) * u, (headY - 6f) * u)
        cubicTo((headX - 10f) * u, (headY - 12f) * u, (headX - 4f) * u, (headY - 14f) * u, (headX + 3f) * u, (headY - 14f) * u)
        close()
    }
    drawPath(
        headPath,
        Brush.radialGradient(listOf(runnerFurLight, runnerFur, runnerShadow), p(headX + 2f, headY - 5f), 24f * u),
    )
    // Неоновый блик на макушке
    drawPath(headPath, sceneCyan.copy(alpha = 0.28f + pulse * 0.22f), style = Stroke(2.2f * u))
    drawPath(headPath, runnerOutline, style = Stroke(1.8f * u, join = StrokeJoin.Round))

    // Ближнее загнутое вислоухое ушко
    val earBounce = sin(stride * 2f) * 0.9f
    val nearEar = Path().apply {
        moveTo((headX - 8f) * u, (headY - 9f) * u)
        cubicTo((headX - 1f) * u, (headY - 17f) * u, (headX + 7f) * u, (headY - 12f) * u, (headX + 6f) * u, (headY - 2f + earBounce) * u)
        quadraticTo((headX - 2f) * u, (headY - 1f + earBounce) * u, (headX - 8f) * u, (headY - 9f) * u)
        close()
    }
    drawPath(nearEar, Brush.linearGradient(listOf(runnerFur, runnerShadow), p(headX - 6f, headY - 13f), p(headX + 5f, headY - 2f)))
    drawPath(nearEar, runnerOutline, style = Stroke(1.6f * u, join = StrokeJoin.Round))

    // Пухлая светлая щёчка-мордочка
    drawOval(runnerHighlight, p(headX + 9f, headY + 1.5f), Size(13.5f * u, 9.5f * u))

    // Большой живой янтарный мультяшный глаз с двойным бликом
    val eyeCenter = p(headX + 13.5f, headY - 1.5f)
    drawCircle(runnerOutline, 4.9f * u, eyeCenter)
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFEE99), Color(0xFFF59E0B), Color(0xFFB45309)), eyeCenter - Offset(0.8f * u, 0.8f * u), 4.2f * u),
        4.2f * u,
        eyeCenter,
    )
    drawOval(runnerOutline, p(headX + 12.6f, headY - 4.3f), Size(2.8f * u, 5.4f * u))
    drawCircle(Color.White, 1.55f * u, p(headX + 12.2f, headY - 3.0f))
    drawCircle(Color.White.copy(alpha = 0.85f), 0.75f * u, p(headX + 15.0f, headY + 0.4f))
    // Весёлая решительная бровь
    drawLine(runnerOutline, p(headX + 9.2f, headY - 6.8f), p(headX + 16.5f, headY - 7.8f), 1.4f * u, StrokeCap.Round)

    // Розовый носик и улыбка
    drawOval(Color(0xFFF47292), p(headX + 19.2f, headY + 2.2f), Size(3.6f * u, 2.8f * u))
    drawOval(runnerOutline, p(headX + 19.2f, headY + 2.2f), Size(3.6f * u, 2.8f * u), style = Stroke(0.9f * u))
    drawArc(
        runnerOutline,
        15f,
        145f,
        false,
        p(headX + 14.5f, headY + 4.8f),
        Size(6.5f * u, 4.2f * u),
        style = Stroke(1.2f * u, cap = StrokeCap.Round),
    )

    // Усы
    for (i in 0..2) {
        val wy = headY + 5.2f + i * 1.7f
        drawLine(
            Color.White.copy(alpha = 0.85f),
            p(headX + 14f, wy),
            p(headX + 26.5f, wy - 1.2f + i * 2.2f),
            0.9f * u,
            StrokeCap.Round,
        )
    }
}
