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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

// Палитра концертной сцены и персонажей
private val rbInk = Color(0xFF0C101B)
private val rbOutline = Color(0xFF1A2033)
private val rbChrome = Color(0xFFD6DFEB)
private val rbChromeDark = Color(0xFF6B7B93)
private val rbStageWood = Color(0xFF141A29)
private val rbStageEdge = Color(0xFF33415A)

// Шотландский вислоухий кот-вокалист
private val catFurLight = Color(0xFFABB8CA)
private val catFurMid = Color(0xFF7D8DA3)
private val catFurDark = Color(0xFF546379)
private val catMuzzle = Color(0xFFDDE4EE)
private val catStripe = Color(0xFF475569)
private val catNose = Color(0xFFF48EA4)
private val catEyeBright = Color(0xFFFFE57F)
private val catEyeAmber = Color(0xFFF59E0B)
private val catEyeRim = Color(0xFF8C4A08)
private val catLeather = Color(0xFF1A1F2E)
private val catLeatherHi = Color(0xFF374157)
private val catBandana = Color(0xFFE11D48)

// Таракан-барабанщик
private val roachLight = Color(0xFFD47442)
private val roachMid = Color(0xFF9F4925)
private val roachDark = Color(0xFF5D2512)
private val roachDeep = Color(0xFF381409)
private val roachVest = Color(0xFF1E2230)
private val roachBandana = Color(0xFFEF4444)
private val drumShell = Color(0xFF28437A)
private val drumShellHi = Color(0xFF4F7AD1)
private val drumHead = Color(0xFFF2EDE4)
private val cymbalHi = Color(0xFFFFF0A8)
private val cymbalMid = Color(0xFFE5A436)
private val cymbalDark = Color(0xFF9B6416)

// Белая крыса на синтезаторе
private val ratFurWhite = Color(0xFFFAFBFD)
private val ratFurSoft = Color(0xFFDFE6F2)
private val ratFurShade = Color(0xFFB5C0D4)
private val ratPinkLight = Color(0xFFFCC7D6)
private val ratPinkMid = Color(0xFFF28CA8)
private val ratPinkDark = Color(0xFFC9607E)
private val ratJacket = Color(0xFF241D3D)
private val ratJacketTrim = Color(0xFFA855F7)

// Концертный свет
private val spotCyan = Color(0xFF38BDF8)
private val spotGold = Color(0xFFFFBE4F)
private val spotViolet = Color(0xFFB388FF)
private val spotMagenta = Color(0xFFF472B6)

internal fun DrawScope.drawRockBand(a: FrequencyAnalyzer) {
    val scale = minOf(size.width / 480f, size.height / 270f)
    if (scale <= 0f) return

    // Полное заполнение контейнера глубоким концертным фоном
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF05070E), Color(0xFF0D1222), Color(0xFF13192C), Color(0xFF070A12)),
        ),
    )

    val pulse = maxOf(a.bassPulse, a.drumKick, a.drumSnare * 0.85f).coerceIn(0f, 1f)
    val vocal = a.vocalLevel.coerceIn(0f, 1f)
    val synth = a.synthLevel.coerceIn(0f, 1f)
    val kick = a.drumKick.coerceIn(0f, 1f)
    val snare = a.drumSnare.coerceIn(0f, 1f)

    withTransform({
        translate((size.width - 480f * scale) / 2f, (size.height - 270f * scale) / 2f)
        scale(scale, scale, Offset.Zero)
    }) {
        clipRect(0f, 0f, 480f, 270f) {
            drawStageBackdrop(a, pulse, vocal, synth)
            drawLightingRig(a, pulse, vocal, synth)
            drawAmpStack(x = 6f, y = 84f, flip = false, pulse = maxOf(pulse, vocal * 0.55f), accent = spotCyan)
            drawAmpStack(x = 428f, y = 84f, flip = true, pulse = maxOf(pulse, synth * 0.65f), accent = spotViolet)
            drawStageDeck(pulse, vocal, synth)

            // 1. Таракан-барабанщик в центре на подиуме (задний план сцены)
            translate(240f, 121f) {
                drawCockroachDrummer(
                    kick = kick,
                    snare = snare,
                    left = a.drumLeftStick.coerceIn(0f, 1f),
                    right = a.drumRightStick.coerceIn(0f, 1f),
                    phase = a.phase,
                )
            }

            // 2. Шотландский вислоухий кот-певец (слева на переднем плане)
            val catBob = sin(a.phase * 2.1f) * (1.2f + vocal * 2.2f) + kick * 2.6f
            translate(98f, 174f - catBob * 0.5f) {
                drawScottishFoldSinger(
                    mouth = a.vocalMouth.coerceIn(0f, 1f),
                    voice = vocal,
                    pulse = pulse,
                    phase = a.phase,
                )
            }

            // 3. Белая крыса на синтезаторе (справа на переднем плане)
            val ratBob = sin(a.phase * 2.3f + 1.1f) * (1.0f + synth * 2.0f) + a.synthHit * 2.2f
            translate(382f, 174f - ratBob * 0.45f) {
                drawWhiteRatKeyboardist(
                    level = synth,
                    hit = a.synthHit.coerceIn(0f, 1f),
                    synthPhase = a.synthPhase,
                    phase = a.phase,
                )
            }

            // Сценические напольные мониторы на переднем краю
            drawStageMonitor(178f, 229f, facingLeft = true, glow = spotCyan.copy(alpha = 0.25f + vocal * 0.4f))
            drawStageMonitor(302f, 229f, facingLeft = false, glow = spotViolet.copy(alpha = 0.25f + synth * 0.4f))

            // Концертный дым у края сцены + силуэты фанатов с поднятыми руками
            drawRockCrowdAndFog(a.phase, pulse, vocal, synth)

            // Тонкие живые индикаторы партий вдоль рампы сцены
            drawStemMeters(vocal, a.drumsLevel.coerceIn(0f, 1f), synth)
        }
    }
}

private fun DrawScope.drawRockCrowdAndFog(phase: Float, pulse: Float, vocal: Float, synth: Float) {
    // Мягкие клубы сценического дыма у пола
    for (i in 0..5) {
        val fx = ((i * 92f + sin(phase * 0.6f + i) * 18f) % 520f) - 20f
        val fy = 242f + (i % 2) * 8f
        val col = when (i % 3) {
            0 -> spotCyan
            1 -> spotGold
            else -> spotViolet
        }
        drawOval(
            Brush.radialGradient(listOf(col.copy(alpha = 0.10f + pulse * 0.08f), Color.Transparent), Offset(fx, fy), 64f),
            Offset(fx - 64f, fy - 22f),
            Size(128f, 44f),
        )
    }
    // Силуэты прыгающих фанатов на переднем крае сцены (добавляет глубину мульт-концерта)
    for (i in 0..9) {
        val cx = 24f + i * 48f
        val jump = abs(sin(phase * 3.2f + i * 0.9f)) * (3f + pulse * 7f)
        val cy = 266f - jump
        val rim = when {
            i < 3 -> spotCyan.copy(alpha = 0.35f + vocal * 0.35f)
            i < 7 -> spotGold.copy(alpha = 0.30f + pulse * 0.35f)
            else -> spotViolet.copy(alpha = 0.35f + synth * 0.35f)
        }
        // Плечи и голова зрителя
        drawOval(Color(0xFF070A14), Offset(cx - 20f, cy - 2f), Size(40f, 22f))
        drawCircle(Color(0xFF070A14), 10.5f, Offset(cx, cy - 7f))
        drawArc(rim, 200f, 140f, false, Offset(cx - 10.5f, cy - 17.5f), Size(21f, 21f), style = Stroke(1.6f, cap = StrokeCap.Round))
        // Поднятые руки на каждом втором зрителе
        if (i % 2 == 0) {
            val wave = sin(phase * 4.2f + i) * 4f
            drawLine(Color(0xFF070A14), Offset(cx + 12f, cy - 2f), Offset(cx + 17f + wave, cy - 24f - pulse * 5f), 4.8f, StrokeCap.Round)
            drawLine(rim, Offset(cx + 12f, cy - 2f), Offset(cx + 17f + wave, cy - 24f - pulse * 5f), 1.2f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawStageBackdrop(a: FrequencyAnalyzer, pulse: Float, vocal: Float, synth: Float) {
    // Атмосферная дымка концертного зала
    drawCircle(
        Brush.radialGradient(
            listOf(spotCyan.copy(alpha = 0.14f + vocal * 0.14f), Color.Transparent),
            Offset(105f, 128f),
            165f,
        ),
        165f,
        Offset(105f, 128f),
    )
    drawCircle(
        Brush.radialGradient(
            listOf(spotGold.copy(alpha = 0.13f + pulse * 0.16f), Color.Transparent),
            Offset(240f, 108f),
            175f,
        ),
        175f,
        Offset(240f, 108f),
    )
    drawCircle(
        Brush.radialGradient(
            listOf(spotViolet.copy(alpha = 0.14f + synth * 0.14f), Color.Transparent),
            Offset(378f, 128f),
            165f,
        ),
        165f,
        Offset(378f, 128f),
    )

    // Фоновый световой LED-задник за ударной установкой
    val panelRect = Offset(132f, 34f)
    val panelSize = Size(216f, 118f)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF0A0F1D), Color(0xFF12192E)), 34f, 152f),
        panelRect,
        panelSize,
        CornerRadius(8f),
    )
    drawRoundRect(Color(0xFF28344E), panelRect, panelSize, CornerRadius(8f), style = Stroke(1.4f))

    // Спектральные огни на заднике сцены (мягко реагируют на весь микс)
    val barCount = 18
    val barStep = (panelSize.width - 20f) / barCount
    for (i in 0 until barCount) {
        val sym = if (i < barCount / 2) barCount / 2 - 1 - i else i - barCount / 2
        val bin = (sym * a.bands / (barCount / 2 + 1)).coerceIn(0, a.bands - 1)
        val lvl = a.levels[bin].coerceIn(0f, 1f)
        val bh = 6f + lvl * 64f
        val bx = panelRect.x + 10f + i * barStep
        val barCol = when {
            i < 6 -> spotCyan
            i < 12 -> spotGold
            else -> spotViolet
        }
        drawRoundRect(
            Brush.verticalGradient(
                listOf(barCol.copy(alpha = 0.42f + lvl * 0.35f), barCol.copy(alpha = 0.06f)),
                148f - bh,
                148f,
            ),
            Offset(bx, 148f - bh),
            Size(barStep * 0.62f, bh),
            CornerRadius(2.5f),
        )
    }

    // Неоновая арка-ореол над барабанщиком
    val haloR = 54f + pulse * 8f
    drawArc(
        Brush.horizontalGradient(listOf(spotCyan, spotGold, spotViolet), 180f, 300f),
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(240f - haloR, 116f - haloR),
        size = Size(haloR * 2f, haloR * 2f),
        alpha = 0.25f + pulse * 0.35f,
        style = Stroke(3.2f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawLightingRig(a: FrequencyAnalyzer, pulse: Float, vocal: Float, synth: Float) {
    // Верхняя металлическая ферма
    drawRect(Color(0xFF141A29), Offset(0f, 0f), Size(480f, 19f))
    drawLine(Color(0xFF33415A), Offset(0f, 6f), Offset(480f, 6f), 2f)
    drawLine(Color(0xFF475772), Offset(0f, 19f), Offset(480f, 19f), 2.4f)
    for (x in 0..460 step 24) {
        drawLine(Color(0xFF28334A), Offset(x.toFloat(), 6f), Offset(x + 12f, 19f), 1.3f)
        drawLine(Color(0xFF28334A), Offset(x + 12f, 19f), Offset(x + 24f, 6f), 1.3f)
    }

    // Лучи прожекторов с мягким покачиванием и пылинками в свете
    val sway = sin(a.phase * 0.9f) * (10f + pulse * 18f)
    drawSpotlightBeam(74f, 94f + sway, 238f, spotCyan, 0.35f + vocal * 0.65f, 64f)
    drawSpotlightBeam(164f, 206f - sway * 0.5f, 205f, spotMagenta, 0.22f + pulse * 0.45f, 52f)
    drawSpotlightBeam(240f, 240f + sway * 0.3f, 188f, spotGold, 0.38f + pulse * 0.62f, 68f)
    drawSpotlightBeam(316f, 274f + sway * 0.5f, 205f, spotCyan, 0.22f + pulse * 0.45f, 52f)
    drawSpotlightBeam(406f, 386f - sway, 238f, spotViolet, 0.35f + synth * 0.65f, 64f)

    // Мерцающие пылинки в лучах прожекторов
    for (i in 0 until 14) {
        val px = ((i * 37.3f + a.phase * (6f + i % 4 * 2f)) % 456f) + 12f
        val py = 36f + ((i * 53f + sin(a.phase + i) * 14f) % 145f)
        val alpha = (0.14f + pulse * 0.32f) * (0.5f + 0.5f * sin(a.phase * 2.2f + i * 1.7f))
        drawCircle(Color.White.copy(alpha = alpha.coerceIn(0f, 0.65f)), 1.0f + (i % 3) * 0.55f, Offset(px, py))
    }
}

private fun DrawScope.drawSpotlightBeam(
    lampX: Float,
    targetX: Float,
    targetY: Float,
    color: Color,
    intensity: Float,
    spread: Float,
) {
    val cone = Path().apply {
        moveTo(lampX - 5f, 23f)
        lineTo(lampX + 5f, 23f)
        lineTo(targetX + spread, targetY)
        quadraticTo(targetX, targetY + 14f, targetX - spread, targetY)
        close()
    }
    drawPath(
        cone,
        Brush.verticalGradient(
            listOf(
                color.copy(alpha = (0.24f + intensity * 0.26f).coerceIn(0f, 0.55f)),
                color.copy(alpha = (0.06f + intensity * 0.08f).coerceIn(0f, 0.2f)),
                Color.Transparent,
            ),
            23f,
            targetY,
        ),
    )
    // Корпус прожектора
    drawRoundRect(Color(0xFF222A3C), Offset(lampX - 7.5f, 15f), Size(15f, 10f), CornerRadius(3f))
    drawRoundRect(Color(0xFF475772), Offset(lampX - 7.5f, 15f), Size(15f, 10f), CornerRadius(3f), style = Stroke(1f))
    drawCircle(color.copy(alpha = 0.55f + intensity * 0.45f), 5.8f, Offset(lampX, 24f))
    drawCircle(Color.White.copy(alpha = 0.9f), 2.5f, Offset(lampX, 24f))
}

private fun DrawScope.drawAmpStack(x: Float, y: Float, flip: Boolean, pulse: Float, accent: Color) {
    val w = 46f
    val h = 92f
    // Верхняя голова усилителя
    drawRoundRect(Color(0xFF161C2B), Offset(x, y), Size(w, 22f), CornerRadius(4f))
    drawRoundRect(Color(0xFF3A4760), Offset(x, y), Size(w, 22f), CornerRadius(4f), style = Stroke(1.2f))
    // Золотая панель управления с ручками и LED
    drawRect(Color(0xFF2D251C), Offset(x + 4f, y + 6f), Size(w - 8f, 10f))
    for (k in 0..3) {
        drawCircle(cymbalMid, 1.8f, Offset(x + 9f + k * 7.5f, y + 11f))
    }
    drawCircle(accent.copy(alpha = 0.65f + pulse * 0.35f), 2.1f, Offset(x + w - 8f, y + 11f))

    // Кабинет с двумя вибрирующими динамиками
    val cabY = y + 24f
    val cabH = h - 24f
    drawRoundRect(Color(0xFF121724), Offset(x, cabY), Size(w, cabH), CornerRadius(4f))
    drawRoundRect(Color(0xFF33415A), Offset(x, cabY), Size(w, cabH), CornerRadius(4f), style = Stroke(1.2f))
    // Тканевая сетка
    drawRoundRect(Color(0xFF1B2233), Offset(x + 4f, cabY + 4f), Size(w - 8f, cabH - 8f), CornerRadius(2.5f))
    val cx = x + w * 0.5f + if (flip) -1f else 1f
    for (spk in 0..1) {
        val cy = cabY + 19f + spk * 30f
        val r = 12.2f + pulse * 1.9f
        drawCircle(Color(0xFF0B0F18), r + 1.5f, Offset(cx, cy))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF39465E), Color(0xFF151B29)), Offset(cx, cy), r),
            r,
            Offset(cx, cy),
        )
        drawCircle(accent.copy(alpha = 0.25f + pulse * 0.55f), r, Offset(cx, cy), style = Stroke(1.3f))
        drawCircle(Color(0xFF0A0D16), 4.2f + pulse * 0.9f, Offset(cx, cy))
        drawCircle(Color.White.copy(alpha = 0.22f + pulse * 0.2f), 1.5f, Offset(cx - 1.5f, cy - 1.5f))
    }
}

private fun DrawScope.drawStageDeck(pulse: Float, vocal: Float, synth: Float) {
    // Подиум для ударной установки
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF20293E), Color(0xFF141B2B)), 153f, 174f),
        Offset(146f, 153f),
        Size(188f, 20f),
        CornerRadius(5f),
    )
    drawLine(spotGold.copy(alpha = 0.45f + pulse * 0.4f), Offset(152f, 155f), Offset(328f, 155f), 1.8f, StrokeCap.Round)
    drawRoundRect(rbStageEdge, Offset(146f, 153f), Size(188f, 20f), CornerRadius(5f), style = Stroke(1.2f))

    // Основной пол сцены с перспективой
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF171E30), rbStageWood, Color(0xFF090C15)), 170f, 270f),
        Offset(0f, 170f),
        Size(480f, 100f),
    )
    drawLine(Color(0xFF435370), Offset(0f, 171f), Offset(480f, 171f), 2f)

    // Лёгкие перспективные швы досок сцены
    for (i in -4..4) {
        val topX = 240f + i * 54f
        val botX = 240f + i * 74f
        drawLine(Color.White.copy(alpha = 0.045f), Offset(topX, 172f), Offset(botX, 270f), 1f)
    }

    // Световые пятна на полу под музыкантами
    drawOval(
        Brush.radialGradient(listOf(spotCyan.copy(alpha = 0.22f + vocal * 0.20f), Color.Transparent), Offset(98f, 232f), 74f),
        Offset(24f, 214f),
        Size(148f, 36f),
    )
    drawOval(
        Brush.radialGradient(listOf(spotGold.copy(alpha = 0.18f + pulse * 0.18f), Color.Transparent), Offset(240f, 174f), 86f),
        Offset(154f, 160f),
        Size(172f, 28f),
    )
    drawOval(
        Brush.radialGradient(listOf(spotViolet.copy(alpha = 0.22f + synth * 0.20f), Color.Transparent), Offset(382f, 232f), 74f),
        Offset(308f, 214f),
        Size(148f, 36f),
    )
}

private fun DrawScope.drawStageMonitor(cx: Float, cy: Float, facingLeft: Boolean, glow: Color) {
    val dir = if (facingLeft) -1f else 1f
    val wedge = Path().apply {
        moveTo(cx - 18f, cy + 10f)
        lineTo(cx + 18f, cy + 10f)
        lineTo(cx + 13f + dir * 2.5f, cy - 5f)
        lineTo(cx - 13f + dir * 2.5f, cy - 5f)
        close()
    }
    drawPath(wedge, Color(0xFF141926))
    drawPath(wedge, Color(0xFF394762), style = Stroke(1.3f, join = StrokeJoin.Round))
    drawLine(glow, Offset(cx - 10f + dir * 2f, cy - 1.5f), Offset(cx + 10f + dir * 2f, cy - 1.5f), 2.2f, StrokeCap.Round)
}

private fun DrawScope.drawStemMeters(vocal: Float, drums: Float, synth: Float) {
    val items = listOf(vocal to spotCyan, drums to spotGold, synth to spotViolet)
    for ((i, item) in items.withIndex()) {
        val x = 26f + i * 150f
        val y = 256f
        drawRoundRect(Color(0xFF1A2233), Offset(x, y), Size(128f, 5f), CornerRadius(2.5f))
        val fillW = (6f + 122f * item.first).coerceIn(6f, 128f)
        drawRoundRect(
            Brush.horizontalGradient(listOf(item.second.copy(alpha = 0.7f), item.second, Color.White), x, x + fillW),
            Offset(x, y),
            Size(fillW, 5f),
            CornerRadius(2.5f),
        )
    }
}

// =========================================================================
// 1. ШОТЛАНДСКИЙ ВИСЛОУХИЙ КОТ-ПЕВЕЦ (Scottish Fold Rock Vocalist)
// =========================================================================
private fun DrawScope.drawScottishFoldSinger(mouth: Float, voice: Float, pulse: Float, phase: Float) {
    // Контактная тень на сцене
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(-36f, 51f), Size(74f, 14f))

    // Пушистый полосатый хвост, мягко раскачивающийся в такт
    val tailSwing = sin(phase * 2.4f) * (6f + voice * 8f)
    val tailPath = Path().apply {
        moveTo(-16f, 38f)
        cubicTo(-48f, 44f, -64f, 16f + tailSwing * 0.4f, -49f + tailSwing * 0.35f, -4f + tailSwing * 0.5f)
    }
    drawPath(tailPath, rbOutline, style = Stroke(13.5f, cap = StrokeCap.Round))
    drawPath(tailPath, catFurDark, style = Stroke(10.5f, cap = StrokeCap.Round))
    drawPath(tailPath, catFurMid, style = Stroke(7.2f, cap = StrokeCap.Round))
    // Светлый кончик и мягкие полоски на хвосте
    drawCircle(catFurLight, 3.6f, Offset(-49f + tailSwing * 0.35f, -4f + tailSwing * 0.5f))

    // Ноги в тёмных рок-джинсах и пушистые кошачьи лапки
    for (side in intArrayOf(-1, 1)) {
        val lx = side * 13.5f
        drawRoundRect(Color(0xFF1C2333), Offset(lx - 8f, 36f), Size(16f, 19f), CornerRadius(6f))
        drawRoundRect(rbOutline, Offset(lx - 8f, 36f), Size(16f, 19f), CornerRadius(6f), style = Stroke(1.4f))
        // Лапка
        drawOval(catFurMid, Offset(lx - 9.5f, 49f), Size(19f, 11f))
        drawOval(catFurLight, Offset(lx - 7f, 50f), Size(14f, 6f))
        drawOval(rbOutline, Offset(lx - 9.5f, 49f), Size(19f, 11f), style = Stroke(1.3f))
        // Пальчики
        drawLine(rbOutline, Offset(lx - 2.5f, 54f), Offset(lx - 3f, 59f), 1.1f)
        drawLine(rbOutline, Offset(lx + 2.5f, 54f), Offset(lx + 3f, 59f), 1.1f)
    }

    // Поднятая левая лапа (рок-жест в такт голосу, чисто отделена от головы и хвоста)
    val armLift = sin(phase * 2.4f) * 3.0f + voice * 6.5f + pulse * 3.0f
    val leftElbow = Offset(-33f, 24f - armLift * 0.25f)
    val leftHand = Offset(-46f, 10f - armLift * 0.65f)
    drawLine(rbOutline, Offset(-21f, 16f), leftElbow, 13.0f, StrokeCap.Round)
    drawLine(catLeather, Offset(-21f, 16f), leftElbow, 10.0f, StrokeCap.Round)
    drawLine(rbOutline, leftElbow, leftHand, 11.2f, StrokeCap.Round)
    drawLine(catLeather, leftElbow, leftHand, 8.5f, StrokeCap.Round)
    // Рокерская кошачья лапка «коза»
    drawCircle(catFurMid, 6.0f, leftHand)
    drawCircle(catFurLight, 3.6f, Offset(leftHand.x - 1f, leftHand.y - 1f))
    drawCircle(rbOutline, 6.0f, leftHand, style = Stroke(1.3f))
    drawLine(rbOutline, Offset(leftHand.x - 3f, leftHand.y - 3.5f), Offset(leftHand.x - 6.5f, leftHand.y - 10.5f), 4.0f, StrokeCap.Round)
    drawLine(catFurLight, Offset(leftHand.x - 3f, leftHand.y - 3.5f), Offset(leftHand.x - 6.5f, leftHand.y - 10.5f), 2.2f, StrokeCap.Round)
    drawLine(rbOutline, Offset(leftHand.x + 2.5f, leftHand.y - 4f), Offset(leftHand.x + 3.5f, leftHand.y - 11f), 4.0f, StrokeCap.Round)
    drawLine(catFurLight, Offset(leftHand.x + 2.5f, leftHand.y - 4f), Offset(leftHand.x + 3.5f, leftHand.y - 11f), 2.2f, StrokeCap.Round)

    // Туловище в кожаной косухе с красной банданой и пушистой грудкой
    val torsoPath = Path().apply {
        moveTo(-24f, 10f)
        cubicTo(-28f, 26f, -26f, 44f, -18f, 47f)
        lineTo(18f, 47f)
        cubicTo(26f, 44f, 28f, 26f, 24f, 10f)
        quadraticTo(0f, 3f, -24f, 10f)
        close()
    }
    drawPath(torsoPath, Brush.verticalGradient(listOf(catLeatherHi, catLeather, rbInk), 6f, 47f))
    drawPath(torsoPath, rbOutline, style = Stroke(1.6f, join = StrokeJoin.Round))

    // Футболка / бандана и пушистая светлая грудка
    val shirt = Path().apply {
        moveTo(-11f, 9f)
        lineTo(11f, 9f)
        lineTo(7f, 44f)
        lineTo(-7f, 44f)
        close()
    }
    drawPath(shirt, Brush.verticalGradient(listOf(catBandana, Color(0xFF9F1239)), 9f, 44f))
    // Пушистый воротник-грудка кота
    drawOval(catMuzzle, Offset(-11f, 7f), Size(22f, 13f))
    // Отвороты байкерской куртки с металлическими заклёпками
    for (side in intArrayOf(-1, 1)) {
        val lapel = Path().apply {
            moveTo(side * 10f, 10f)
            lineTo(side * 22f, 15f)
            lineTo(side * 15f, 31f)
            lineTo(side * 8f, 24f)
            close()
        }
        drawPath(lapel, catLeatherHi)
        drawPath(lapel, rbOutline, style = Stroke(1.1f))
        drawCircle(rbChrome, 1.5f, Offset(side * 17.5f, 17.5f))
        drawCircle(rbChrome, 1.4f, Offset(side * 14f, 25f))
    }
    // Ремень с металлической пряжкой
    drawRect(Color(0xFF111521), Offset(-21f, 40f), Size(42f, 5f))
    drawRoundRect(rbChrome, Offset(-5f, 39.5f), Size(10f, 6f), CornerRadius(1.5f), style = Stroke(1.6f))

    // ---- ГОЛОВА ШОТЛАНДСКОГО ВИСЛОУХОГО КОТА (лёгкий наклон при пении!) ----
    val headTilt = -voice * 7f + sin(phase * 1.8f) * 3.5f
    rotate(headTilt, Offset(0f, 4f)) {
        // Округлая плюшевая голова с пухлыми щёчками (фирменный силуэт Scottish Fold!)
        val headPath = Path().apply {
            moveTo(0f, -43f)
            cubicTo(24f, -43f, 35f, -29f, 36f, -12f)
            cubicTo(38f, 3f, 24f, 13f, 0f, 13f)
            cubicTo(-24f, 13f, -38f, 3f, -36f, -12f)
            cubicTo(-35f, -29f, -24f, -43f, 0f, -43f)
            close()
        }
        drawPath(
            headPath,
            Brush.radialGradient(
                listOf(catFurLight, catFurMid, catFurDark),
                Offset(-6f, -26f),
                48f,
            ),
        )
        // Голубой контровой свет слева от прожектора
        drawPath(headPath, spotCyan.copy(alpha = 0.25f + voice * 0.22f), style = Stroke(2.2f))
        drawPath(headPath, rbOutline, style = Stroke(1.8f))

        // Мягкие плюшевые штрихи «М» на лбу (как у британца/шотландца)
        for (s in intArrayOf(-1, 0, 1)) {
            val sx = s * 6.5f
            drawLine(
                catStripe.copy(alpha = 0.35f),
                Offset(sx, -37f + kotlin.math.abs(s) * 2f),
                Offset(sx * 0.85f, -28f),
                2.0f,
                StrokeCap.Round,
            )
        }

        // НАСТОЯЩИЕ ВИСЛОУХИЕ УШКИ: плотно прижаты и загнуты вперёд-вниз по контуру черепа!
        for (side in intArrayOf(-1, 1)) {
            val earFold = voice * 2.5f
            // Тень под загнутым ухом
            val earShadow = Path().apply {
                moveTo(side * 16f, -39f)
                quadraticTo(side * 34f, -35f, side * 34f, -16f + earFold)
                quadraticTo(side * 24f, -22f, side * 18f, -28f)
                close()
            }
            drawPath(earShadow, rbInk.copy(alpha = 0.42f))

            // Само загнутое треугольно-округлое вислоухое ушко
            val earPath = Path().apply {
                moveTo(side * 13f, -40f)
                cubicTo(side * 28f, -43f, side * 38f, -33f, side * 35f, -16f + earFold)
                quadraticTo(side * 25f, -21f + earFold * 0.5f, side * 20f, -29f)
                quadraticTo(side * 17f, -35f, side * 13f, -40f)
                close()
            }
            drawPath(
                earPath,
                Brush.linearGradient(
                    listOf(catFurLight, catFurMid, catFurDark),
                    Offset(side * 16f, -40f),
                    Offset(side * 34f, -17f),
                ),
            )
            // Лёгкий розоватый внутренний край у самой кромки сгиба
            drawArc(
                catNose.copy(alpha = 0.38f),
                startAngle = if (side < 0) 15f else 115f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = Offset(side * 26f - 6f, -27f + earFold * 0.5f),
                size = Size(12f, 8f),
                style = Stroke(1.8f, cap = StrokeCap.Round),
            )
            drawPath(earPath, rbOutline, style = Stroke(1.6f, join = StrokeJoin.Round))
        }

        // БОЛЬШИЕ ВЫРАЗИТЕЛЬНЫЕ МЕДОВЫЕ ГЛАЗА ШОТЛАНДЦА
        for (side in intArrayOf(-1, 1)) {
            val ex = side * 13.5f
            val ey = -15.5f
            val eyeR = 9.2f
            // Тёмная подводка
            drawCircle(rbInk, eyeR + 1.1f, Offset(ex, ey))
            // Насыщенная янтарно-медовая радужка
            drawCircle(
                Brush.radialGradient(
                    listOf(catEyeBright, catEyeAmber, catEyeRim),
                    Offset(ex - 1.5f, ey - 1.5f),
                    eyeR,
                ),
                eyeR,
                Offset(ex, ey),
            )
            // Живой расширенный зрачок (чуть расширяется от драйва)
            val pupilR = 4.9f + voice * 0.9f
            drawOval(rbInk, Offset(ex - pupilR * 0.85f, ey - pupilR), Size(pupilR * 1.7f, pupilR * 2f))
            // Двойной живой блик
            drawCircle(Color.White, 2.5f, Offset(ex - 3.1f, ey - 3.4f))
            drawCircle(Color.White.copy(alpha = 0.85f), 1.1f, Offset(ex + 2.8f, ey + 2.6f))
            // Выразительное верхнее веко (прищур от экспрессии на громких нотах)
            val squint = voice * 2.2f
            drawArc(
                catFurDark,
                startAngle = 198f,
                sweepAngle = 144f,
                useCenter = false,
                topLeft = Offset(ex - eyeR - 0.5f, ey - eyeR - 0.8f + squint * 0.4f),
                size = Size((eyeR + 0.5f) * 2f, (eyeR + 0.5f) * 2f),
                style = Stroke(2.2f, cap = StrokeCap.Round),
            )
            // Уверенная драйвовая бровь (приподнятая к внешнему краю)
            val browInner = Offset(ex - side * 5.5f, ey - 10.8f - voice * 1.2f)
            val browOuter = Offset(ex + side * 5.8f, ey - 12.8f - voice * 2.6f)
            drawLine(rbOutline, browInner, browOuter, 2.0f, StrokeCap.Round)
        }

        // Пухлые светлые щёчки-подушечки усов + мягкий мультяшный румянец
        drawOval(catMuzzle, Offset(-17.5f, -6f), Size(18f, 13.5f))
        drawOval(catMuzzle, Offset(-0.5f, -6f), Size(18f, 13.5f))
        drawOval(catNose.copy(alpha = 0.28f), Offset(-24f, -7.5f), Size(8.5f, 4.5f))
        drawOval(catNose.copy(alpha = 0.28f), Offset(15.5f, -7.5f), Size(8.5f, 4.5f))

        // Деликатный розовый треугольный носик с бликом
        val nosePath = Path().apply {
            moveTo(-4.8f, -5.8f)
            quadraticTo(0f, -7.2f, 4.8f, -5.8f)
            quadraticTo(3.6f, -1.2f, 0f, -0.4f)
            quadraticTo(-3.6f, -1.2f, -4.8f, -5.8f)
            close()
        }
        drawPath(nosePath, catNose)
        drawPath(nosePath, rbOutline, style = Stroke(1.0f))
        drawCircle(Color.White.copy(alpha = 0.7f), 1.0f, Offset(-1.5f, -4.5f))

        // Артикулированный поющий рот с клычками и язычком!
        if (mouth > 0.08f) {
            val openH = 3.5f + mouth * 11.5f
            val openW = 9.5f + mouth * 4.5f
            val mouthPath = Path().apply {
                moveTo(-openW * 0.5f, 1.5f)
                quadraticTo(0f, -0.5f, openW * 0.5f, 1.5f)
                cubicTo(openW * 0.55f, 2f + openH, -openW * 0.55f, 2f + openH, -openW * 0.5f, 1.5f)
                close()
            }
            drawPath(mouthPath, Color(0xFF2B0815))
            // Язычок внутри рта
            if (mouth > 0.22f) {
                drawOval(
                    Color(0xFFF47292),
                    Offset(-openW * 0.28f, 2f + openH * 0.45f),
                    Size(openW * 0.56f, openH * 0.45f),
                )
            }
            // Маленькие милые верхние клычки
            for (side in intArrayOf(-1, 1)) {
                val fang = Path().apply {
                    moveTo(side * (openW * 0.28f - 1.6f), 1.4f)
                    lineTo(side * (openW * 0.28f + 1.4f), 1.4f)
                    lineTo(side * (openW * 0.28f), 4.2f)
                    close()
                }
                drawPath(fang, Color.White)
            }
            drawPath(mouthPath, rbOutline, style = Stroke(1.4f))
        } else {
            // Уверенная кошачья ухмылка :3
            drawArc(rbOutline, 15f, 150f, false, Offset(-8.5f, -2.5f), Size(8.5f, 6f), style = Stroke(1.5f, cap = StrokeCap.Round))
            drawArc(rbOutline, 15f, 150f, false, Offset(0f, -2.5f), Size(8.5f, 6f), style = Stroke(1.5f, cap = StrokeCap.Round))
        }

        // Изящные изогнутые белые усы по обе стороны
        for (side in intArrayOf(-1, 1)) {
            for (row in 0..2) {
                val wy = -2f + row * 3.5f
                val wp = Path().apply {
                    moveTo(side * 13f, wy)
                    quadraticTo(side * 28f, wy - 2.5f + row * 2.2f, side * 43f, wy - 4f + row * 4.5f)
                }
                drawPath(wp, Color.White.copy(alpha = 0.78f), style = Stroke(1.1f, cap = StrokeCap.Round))
            }
        }
    }

    // ---- ХРОМИРОВАННАЯ СТОЙКА И РЕТРО-МИКРОФОН SHURE-55 ----
    val micX = 43f
    val micY = -4f - voice * 2.5f
    // Тяжёлая круглая база стойки
    drawOval(Color(0xFF283247), Offset(32f, 52f), Size(28f, 9f))
    drawOval(rbChromeDark, Offset(32f, 52f), Size(28f, 9f), style = Stroke(1.3f))
    // Вертикальная стойка + наклонный журавль
    drawLine(rbChromeDark, Offset(46f, 55f), Offset(46f, 14f), 3.4f, StrokeCap.Round)
    drawLine(rbChrome, Offset(45.4f, 55f), Offset(45.4f, 14f), 1.4f, StrokeCap.Round)
    drawRoundRect(Color(0xFF1F2738), Offset(43f, 24f), Size(6f, 8f), CornerRadius(2f))
    drawLine(rbChrome, Offset(46f, 14f), Offset(micX, micY + 5f), 2.8f, StrokeCap.Round)

    // Правая лапа кота обхватывает стойку микрофона
    val grip = Offset(45f, 16f - voice * 3f)
    val rightElbow = Offset(28f, 28f)
    drawLine(rbOutline, Offset(19f, 15f), rightElbow, 13f, StrokeCap.Round)
    drawLine(catLeather, Offset(19f, 15f), rightElbow, 10f, StrokeCap.Round)
    drawLine(rbOutline, rightElbow, grip, 11f, StrokeCap.Round)
    drawLine(catLeather, rightElbow, grip, 8.2f, StrokeCap.Round)
    drawCircle(catFurMid, 5.8f, grip)
    drawCircle(catFurLight, 3.4f, Offset(grip.x - 1f, grip.y - 1f))
    drawCircle(rbOutline, 5.8f, grip, style = Stroke(1.3f))

    // Ретро-микрофон с рёбрами и акустическими волнами
    rotate(-18f, Offset(micX, micY)) {
        drawRoundRect(
            Brush.horizontalGradient(listOf(rbChromeDark, Color.White, rbChromeDark), micX - 7f, micX + 7f),
            Offset(micX - 6.5f, micY - 11f),
            Size(13f, 17f),
            CornerRadius(6f),
        )
        drawRoundRect(rbOutline, Offset(micX - 6.5f, micY - 11f), Size(13f, 17f), CornerRadius(6f), style = Stroke(1.3f))
        for (rib in 0..3) {
            val ry = micY - 7.5f + rib * 3.1f
            drawLine(rbOutline.copy(alpha = 0.65f), Offset(micX - 5.5f, ry), Offset(micX + 5.5f, ry), 1.1f)
        }
    }
    if (voice > 0.16f) {
        for (wave in 1..2) {
            val r = 10f + wave * 8f + ((phase * 18f) % 10f)
            val a = ((1f - (r - 10f) / 28f) * voice * 0.65f).coerceIn(0f, 0.7f)
            drawArc(
                spotCyan.copy(alpha = a),
                startAngle = 140f,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = Offset(micX - r, micY - 3f - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(1.6f, cap = StrokeCap.Round),
            )
        }
        // Летящая неоновая нотка при пении
        val ny = micY - 22f - ((phase * 14f) % 18f)
        val nx = micX + 10f + sin(phase * 3f) * 4f
        drawCircle(spotCyan.copy(alpha = voice * 0.85f), 2.8f, Offset(nx, ny))
        drawLine(spotCyan.copy(alpha = voice * 0.85f), Offset(nx + 2.4f, ny), Offset(nx + 2.4f, ny - 10f), 1.6f, StrokeCap.Round)
        drawLine(spotCyan.copy(alpha = voice * 0.85f), Offset(nx + 2.4f, ny - 10f), Offset(nx + 8f, ny - 7.5f), 1.8f, StrokeCap.Round)
    }
}

// =========================================================================
// 2. ТАРАКАН НА БАРАБАНАХ (Cockroach Rock Drummer)
// =========================================================================
private fun DrawScope.drawCockroachDrummer(
    kick: Float,
    snare: Float,
    left: Float,
    right: Float,
    phase: Float,
) {
    // ---- ТАРЕЛКИ И СТОЙКИ (на заднем плане установки) ----
    drawCymbalStand(x = -76f, y = -8f, radiusX = 22f, tilt = -8f - left * 10f, hit = left)
    drawCymbalStand(x = -56f, y = -34f, radiusX = 25f, tilt = -14f + left * 16f, hit = max(left, snare * 0.7f))
    drawCymbalStand(x = 64f, y = -30f, radiusX = 26f, tilt = 13f - right * 16f, hit = max(right, snare))

    // ---- САМ ТАРАКАН-БАРАБАНЩИК ----
    val bounce = kick * 4.5f + snare * 2.5f
    translate(0f, -bounce) {
        // Глянцевый сегментированный панцирь / грудная клетка таракана
        val bodyPath = Path().apply {
            moveTo(-24f, -18f)
            cubicTo(-30f, -2f, -26f, 22f, 0f, 26f)
            cubicTo(26f, 22f, 30f, -2f, 24f, -18f)
            quadraticTo(0f, -27f, -24f, -18f)
            close()
        }
        drawPath(bodyPath, Brush.verticalGradient(listOf(roachLight, roachMid, roachDark), -25f, 26f))
        drawPath(bodyPath, rbOutline, style = Stroke(1.7f))

        // Сегменты хитина с тёплым блеском
        for (seg in 0..2) {
            val sy = -13f + seg * 10f
            drawArc(
                cymbalHi.copy(alpha = 0.25f),
                12f,
                156f,
                false,
                Offset(-22f, sy),
                Size(44f, 14f),
                style = Stroke(1.8f, cap = StrokeCap.Round),
            )
        }
        // Панк-жилетка и ремень с шипами через грудь
        for (side in intArrayOf(-1, 1)) {
            val strap = Path().apply {
                moveTo(side * 11f, -22f)
                lineTo(side * 22f, -17f)
                lineTo(side * 20f, 12f)
                lineTo(side * 12f, 14f)
                close()
            }
            drawPath(strap, roachVest)
            drawPath(strap, rbOutline, style = Stroke(1.1f))
            drawCircle(rbChrome, 1.5f, Offset(side * 16.5f, -11f))
            drawCircle(rbChrome, 1.5f, Offset(side * 16.5f, -2f))
        }

        // Дополнительная нижняя пара лапок таракана (характерный силуэт насекомого!)
        for (side in intArrayOf(-1, 1)) {
            val midElbow = Offset(side * 34f, 4f + sin(phase * 3f + side) * 2f)
            val midHand = Offset(side * 42f, 16f)
            drawLine(rbOutline, Offset(side * 20f, -2f), midElbow, 6.5f, StrokeCap.Round)
            drawLine(roachDark, Offset(side * 20f, -2f), midElbow, 4.2f, StrokeCap.Round)
            drawLine(rbOutline, midElbow, midHand, 5.5f, StrokeCap.Round)
            drawLine(roachMid, midElbow, midHand, 3.4f, StrokeCap.Round)
        }

        // Длинные гибкие изогнутые усы-антенны (хлёстко реагируют на удары!)
        val antWhip = sin(phase * 3.4f) * 5f + kick * 10f + snare * 8f
        for (side in intArrayOf(-1, 1)) {
            val ant = Path().apply {
                moveTo(side * 8f, -43f)
                cubicTo(
                    side * 24f,
                    -76f - antWhip * 0.5f,
                    side * 54f,
                    -72f + antWhip * 0.3f,
                    side * (66f + antWhip * 0.3f),
                    -54f + antWhip * 0.6f,
                )
            }
            drawPath(ant, rbOutline, style = Stroke(4.4f, cap = StrokeCap.Round))
            drawPath(ant, roachLight, style = Stroke(2.4f, cap = StrokeCap.Round))
            drawCircle(cymbalHi, 1.6f, Offset(side * (66f + antWhip * 0.3f), -54f + antWhip * 0.6f))
        }

        // ---- ГОЛОВА ТАРАКАНА В КРАСНОЙ РОК-БАНДАНЕ ----
        val headBang = sin(phase * 2.8f) * 4f + (right - left) * 7f
        rotate(headBang, Offset(0f, -26f)) {
            // Хвостики банданы, развевающиеся справа сзади
            val tailBand = Path().apply {
                moveTo(19f, -41f)
                quadraticTo(33f, -46f - kick * 5f, 38f, -35f + snare * 5f)
                lineTo(31f, -32f)
                quadraticTo(26f, -38f, 18f, -36f)
                close()
            }
            drawPath(tailBand, roachBandana)
            drawPath(tailBand, rbOutline, style = Stroke(1.2f))

            // Выразительная обтекаемая голова-щиток
            val headPath = Path().apply {
                moveTo(0f, -51f)
                cubicTo(20f, -51f, 25f, -37f, 21f, -24f)
                cubicTo(17f, -14f, 8f, -12f, 0f, -12f)
                cubicTo(-8f, -12f, -17f, -14f, -21f, -24f)
                cubicTo(-25f, -37f, -20f, -51f, 0f, -51f)
                close()
            }
            drawPath(headPath, Brush.radialGradient(listOf(roachLight, roachMid, roachDark), Offset(-4f, -40f), 32f))
            drawPath(headPath, rbOutline, style = Stroke(1.7f))
            // Хитиновый блик на макушке
            drawOval(Color.White.copy(alpha = 0.22f), Offset(-9f, -48f), Size(14f, 5f))

            // Красная панк-бандана поперёк лба + яркий панк-чубчик над ней
            val mohawk = Path().apply {
                moveTo(-6f, -49f)
                lineTo(-3f, -58f - kick * 3f)
                lineTo(1f, -51f)
                lineTo(5f, -57f - snare * 3f)
                lineTo(8f, -48f)
                close()
            }
            drawPath(mohawk, Color(0xFFFF4D6D))
            drawPath(mohawk, rbOutline, style = Stroke(1.3f, join = StrokeJoin.Round))

            val bandana = Path().apply {
                moveTo(-21f, -40f)
                quadraticTo(0f, -45f, 21f, -40f)
                lineTo(22f, -34f)
                quadraticTo(0f, -39f, -22f, -34f)
                close()
            }
            drawPath(bandana, Brush.horizontalGradient(listOf(Color(0xFFB91C1C), roachBandana, Color(0xFFDC2626)), -22f, 22f))
            drawPath(bandana, rbOutline, style = Stroke(1.2f))

            // Яркие озорные мультяшные глаза с драйвовыми бровями
            for (side in intArrayOf(-1, 1)) {
                val ex = side * 8.5f
                val ey = -30f
                drawOval(Color.White, Offset(ex - 6f, ey - 6.5f), Size(12f, 13f))
                drawOval(rbOutline, Offset(ex - 6f, ey - 6.5f), Size(12f, 13f), style = Stroke(1.3f))
                drawCircle(rbInk, 3.2f, Offset(ex - side * 0.6f, ey + 0.5f))
                drawCircle(Color.White, 1.3f, Offset(ex - side * 0.6f - 1.2f, ey - 1.2f))
                // Нахмуренная драйвовая бровь
                drawLine(
                    roachDeep,
                    Offset(ex - side * 6.5f, ey - 7.5f),
                    Offset(ex + side * 5.5f, ey - 4.5f),
                    2.6f,
                    StrokeCap.Round,
                )
            }

            // Широкая рок-ухмылка с зубами!
            val grinOpen = 3.5f + max(kick, snare) * 6.5f
            val grin = Path().apply {
                moveTo(-11f, -21f)
                quadraticTo(0f, -19.5f, 11f, -21f)
                quadraticTo(9f, -20f + grinOpen, 0f, -19f + grinOpen)
                quadraticTo(-9f, -20f + grinOpen, -11f, -21f)
                close()
            }
            drawPath(grin, Color(0xFF280A10))
            // Верхний ряд сияющих зубов
            drawLine(Color.White, Offset(-8f, -19.6f), Offset(8f, -19.6f), 2.3f, StrokeCap.Round)
            drawPath(grin, rbOutline, style = Stroke(1.2f))
        }

        // ---- ОСНОВНЫЕ БАРАБАННЫЕ РУКИ + ПАЛОЧКИ С РАЗМЫТИЕМ ДВИЖЕНИЯ ----
        for (side in intArrayOf(-1, 1)) {
            val hit = if (side < 0) left else right
            val shoulder = Offset(side * 20f, -14f)
            val elbow = Offset(side * 37f, -12f + hit * 9f)
            val wrist = Offset(side * 44f, -22f + hit * 24f)
            val stickTip = Offset(side * (52f - hit * 10f), -44f + hit * 56f)

            // Деликатная дуга взмаха палочки над точкой удара
            if (hit > 0.30f) {
                drawArc(
                    cymbalHi.copy(alpha = (hit - 0.25f) * 0.55f),
                    startAngle = if (side < 0) 205f else -70f,
                    sweepAngle = 42f,
                    useCenter = false,
                    topLeft = Offset(wrist.x - 16f, wrist.y - 20f),
                    size = Size(32f, 32f),
                    style = Stroke(2.6f, cap = StrokeCap.Round),
                )
            }

            // Сегментированная рука
            drawLine(rbOutline, shoulder, elbow, 8.5f, StrokeCap.Round)
            drawLine(roachMid, shoulder, elbow, 5.8f, StrokeCap.Round)
            drawLine(rbOutline, elbow, wrist, 7.5f, StrokeCap.Round)
            drawLine(roachLight, elbow, wrist, 4.8f, StrokeCap.Round)
            drawCircle(roachLight, 3.8f, wrist)
            drawCircle(rbOutline, 3.8f, wrist, style = Stroke(1.2f))

            // Деревянная барабанная палочка с белым наконечником
            drawLine(Color(0xFF78350F), wrist, stickTip, 4.0f, StrokeCap.Round)
            drawLine(Color(0xFFFDE68A), wrist, stickTip, 2.3f, StrokeCap.Round)
            drawCircle(Color.White, 2.3f, stickTip)
        }
    }

    // ---- УДАРНАЯ УСТАНОВКА (на переднем плане подиума) ----
    // Подвесные томы и рабочий барабан слева и справа
    drawTomDrum(cx = -46f, cy = 17f, w = 36f, h = 24f, hit = max(left, snare * 0.8f))
    drawTomDrum(cx = 46f, cy = 17f, w = 36f, h = 24f, hit = max(right, snare))
    drawTomDrum(cx = -24f, cy = 1f, w = 29f, h = 18f, hit = left)
    drawTomDrum(cx = 24f, cy = 1f, w = 29f, h = 18f, hit = right)

    // Главная бас-бочка в центре с LED-кольцом и молнией
    val kickCenter = Offset(0f, 27f)
    val kickScale = 1f + kick * 0.085f
    // Ножки бочки
    drawLine(rbChromeDark, Offset(-24f, 44f), Offset(-35f, 54f), 2.8f, StrokeCap.Round)
    drawLine(rbChromeDark, Offset(24f, 44f), Offset(35f, 54f), 2.8f, StrokeCap.Round)
    // Ударная световая волна на бочке
    if (kick > 0.08f) {
        drawCircle(
            spotGold.copy(alpha = kick * 0.55f),
            34f + kick * 12f,
            kickCenter,
            style = Stroke(2.4f + kick * 2.5f),
        )
    }
    withTransform({
        translate(kickCenter.x, kickCenter.y)
        scale(kickScale, kickScale, Offset.Zero)
    }) {
        // Обод и корпус бочки
        drawCircle(Brush.radialGradient(listOf(drumShellHi, drumShell, rbInk), Offset(-8f, -8f), 34f), 33.5f, Offset.Zero)
        drawCircle(rbChrome, 32f, Offset.Zero, style = Stroke(3.2f))
        // 8 хромированных лагов натяжения по кругу
        for (lug in 0 until 8) {
            val ang = (lug * 45.0) * PI / 180.0
            drawCircle(rbChrome, 2.2f, Offset(cos(ang).toFloat() * 31.5f, sin(ang).toFloat() * 31.5f))
        }
        // Глянцевый чёрный пластик бочки
        drawCircle(Brush.radialGradient(listOf(Color(0xFF20273B), rbInk), Offset(-7f, -9f), 29f), 28.8f, Offset.Zero)
        drawCircle(spotGold.copy(alpha = 0.7f + kick * 0.3f), 23.5f, Offset.Zero, style = Stroke(1.8f))
        // Стилизованная рок-молния в центре
        val bolt = Path().apply {
            moveTo(4f, -15f)
            lineTo(-10f, 2f)
            lineTo(-1f, 2f)
            lineTo(-6f, 16f)
            lineTo(11f, -2f)
            lineTo(2f, -2f)
            close()
        }
        drawPath(bolt, Brush.verticalGradient(listOf(Color.White, cymbalHi, spotGold), -15f, 16f))
        drawPath(bolt, rbOutline, style = Stroke(1.0f))
    }
}

private fun DrawScope.drawCymbalStand(x: Float, y: Float, radiusX: Float, tilt: Float, hit: Float) {
    // Хромированная стойка и тренога
    drawLine(rbChromeDark, Offset(x, y), Offset(x, 51f), 2.4f)
    drawLine(rbChrome, Offset(x - 0.5f, y), Offset(x - 0.5f, 51f), 1.0f)
    drawLine(rbChromeDark, Offset(x, 40f), Offset(x - 11f, 52f), 1.8f, StrokeCap.Round)
    drawLine(rbChromeDark, Offset(x, 40f), Offset(x + 11f, 52f), 1.8f, StrokeCap.Round)

    rotate(tilt, Offset(x, y)) {
        // Свечение при ударе по тарелке
        if (hit > 0.15f) {
            drawOval(
                cymbalHi.copy(alpha = hit * 0.4f),
                Offset(x - radiusX - 5f, y - 9f),
                Size((radiusX + 5f) * 2f, 18f),
            )
        }
        drawOval(
            Brush.horizontalGradient(listOf(cymbalDark, cymbalHi, cymbalMid, cymbalHi, cymbalDark), x - radiusX, x + radiusX),
            Offset(x - radiusX, y - 5.2f),
            Size(radiusX * 2f, 10.4f),
        )
        drawOval(rbOutline, Offset(x - radiusX, y - 5.2f), Size(radiusX * 2f, 10.4f), style = Stroke(1.1f))
        // Купол тарелки
        drawOval(cymbalHi, Offset(x - 5.5f, y - 4.2f), Size(11f, 5.2f))
        drawCircle(rbChrome, 1.8f, Offset(x, y - 2f))
    }
}

private fun DrawScope.drawTomDrum(cx: Float, cy: Float, w: Float, h: Float, hit: Float) {
    val left = cx - w * 0.5f
    val top = cy - h * 0.5f
    // Корпус барабана
    drawRoundRect(
        Brush.horizontalGradient(listOf(rbInk, drumShell, drumShellHi, drumShell, rbInk), left, left + w),
        Offset(left, top + 3f),
        Size(w, h),
        CornerRadius(5f),
    )
    drawRoundRect(rbOutline, Offset(left, top + 3f), Size(w, h), CornerRadius(5f), style = Stroke(1.2f))
    // Верхний пластик + хромированный обод
    val headCol = lerp(drumHead, Color.White, hit * 0.7f)
    drawOval(headCol, Offset(left, top - 1f), Size(w, 9.5f))
    drawOval(rbChrome, Offset(left, top - 1f), Size(w, 9.5f), style = Stroke(1.7f))
    if (hit > 0.18f) {
        drawOval(
            spotGold.copy(alpha = hit * 0.7f),
            Offset(left + 4f, top + 0.5f),
            Size(w - 8f, 6.5f),
            style = Stroke(1.6f),
        )
    }
}

// =========================================================================
// 3. БЕЛАЯ КРЫСА НА СИНТЕЗАТОРЕ (White Fancy Rat Synth Player)
// =========================================================================
private fun DrawScope.drawWhiteRatKeyboardist(
    level: Float,
    hit: Float,
    synthPhase: Float,
    phase: Float,
) {
    // Контактная тень
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(-48f, 51f), Size(100f, 14f))

    // Длинный грациозный розовый крысиный хвост справа-сзади
    val tailWave = sin(phase * 2.5f + 0.5f) * (5f + level * 9f)
    val tailPath = Path().apply {
        moveTo(18f, 36f)
        cubicTo(58f, 44f, 70f, 16f + tailWave * 0.4f, 55f + tailWave * 0.4f, -6f + tailWave * 0.5f)
    }
    drawPath(tailPath, rbOutline, style = Stroke(7.6f, cap = StrokeCap.Round))
    drawPath(tailPath, ratPinkDark, style = Stroke(5.4f, cap = StrokeCap.Round))
    drawPath(tailPath, ratPinkLight, style = Stroke(3.0f, cap = StrokeCap.Round))

    // Задние ножки за стойкой синтезатора
    for (side in intArrayOf(-1, 1)) {
        val rx = side * 12f + 4f
        drawRoundRect(Color(0xFF1A1D2E), Offset(rx - 6f, 36f), Size(12f, 20f), CornerRadius(5f))
        drawOval(ratPinkMid, Offset(rx - 8f, 51f), Size(15f, 7.5f))
    }

    // Пушистое белое туловище в стильной синтвейв-жилетке
    val bodyPath = Path().apply {
        moveTo(-16f, 6f)
        cubicTo(-26f, 18f, -24f, 42f, -14f, 46f)
        lineTo(22f, 46f)
        cubicTo(30f, 38f, 30f, 16f, 20f, 4f)
        quadraticTo(2f, -2f, -16f, 6f)
        close()
    }
    drawPath(bodyPath, Brush.verticalGradient(listOf(ratFurWhite, ratFurSoft, ratFurShade), 0f, 46f))
    // Стильная тёмно-фиолетовая куртка-жилетка с неоновым кантом
    val vest = Path().apply {
        moveTo(-14f, 8f)
        lineTo(-4f, 14f)
        lineTo(-7f, 42f)
        lineTo(-20f, 40f)
        quadraticTo(-23f, 22f, -14f, 8f)
        close()
    }
    val vestRight = Path().apply {
        moveTo(19f, 6f)
        lineTo(8f, 14f)
        lineTo(10f, 42f)
        lineTo(24f, 40f)
        quadraticTo(28f, 22f, 19f, 6f)
        close()
    }
    drawPath(vest, ratJacket)
    drawPath(vestRight, ratJacket)
    drawLine(ratJacketTrim.copy(alpha = 0.85f), Offset(-4f, 14f), Offset(-7f, 41f), 1.8f, StrokeCap.Round)
    drawLine(ratJacketTrim.copy(alpha = 0.85f), Offset(8f, 14f), Offset(10f, 41f), 1.8f, StrokeCap.Round)
    drawPath(bodyPath, rbOutline, style = Stroke(1.6f))

    // Наушники, стильно висящие на шее крысы (ушки полностью открыты и узнаваемы!)
    drawArc(
        Color(0xFF2E364D),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(-14f, 1f),
        size = Size(32f, 16f),
        style = Stroke(3.4f, cap = StrokeCap.Round),
    )
    drawOval(Color(0xFF1F2638), Offset(-17f, 5f), Size(9f, 12f))
    drawOval(spotViolet, Offset(-15.5f, 7f), Size(6f, 8f), style = Stroke(1.4f))
    drawOval(Color(0xFF1F2638), Offset(12f, 5f), Size(9f, 12f))
    drawOval(spotViolet, Offset(13.5f, 7f), Size(6f, 8f), style = Stroke(1.4f))

    // ---- ГОЛОВА БЕЛОЙ КРЫСЫ (выразительная вытянутая мордочка 3/4 влево!) ----
    val headNod = sin(synthPhase * 1.4f) * (3.5f + level * 5f) + hit * 5f
    rotate(-headNod, Offset(4f, 4f)) {
        // Дальнее большое округлое крысиное ухо (чуть позади для объёма)
        val farEar = Offset(1f, -32f)
        drawCircle(ratFurSoft, 12.5f, farEar)
        drawCircle(ratPinkMid.copy(alpha = 0.78f), 8.6f, farEar)
        drawCircle(rbOutline, 12.5f, farEar, style = Stroke(1.5f))

        // Скульптурный силуэт головы крысы: округлая макушка -> изящная острая мордочка!
        val headPath = Path().apply {
            moveTo(-36f, -8f) // кончик носа
            cubicTo(-34f, -16f, -20f, -26f, -3f, -28f) // спинка носа и лоб
            cubicTo(16f, -30f, 28f, -18f, 26f, -2f) // затылок
            cubicTo(24f, 10f, 10f, 13f, -4f, 11f) // пухлая щёчка и подбородок
            cubicTo(-19f, 9f, -32f, 1f, -36f, -8f) // нижняя челюсть к носику
            close()
        }
        drawPath(
            headPath,
            Brush.radialGradient(listOf(ratFurWhite, ratFurSoft, ratFurShade), Offset(-6f, -16f), 42f),
        )
        // Фиолетовый контровой свет от правого прожектора
        drawPath(headPath, spotViolet.copy(alpha = 0.24f + level * 0.24f), style = Stroke(2.2f))
        drawPath(headPath, rbOutline, style = Stroke(1.7f, join = StrokeJoin.Round))

        // Ближнее большое полупрозрачное розовое крысиное ухо
        val nearEar = Offset(17f, -24f)
        drawOval(ratFurWhite, Offset(nearEar.x - 12f, nearEar.y - 13.5f), Size(24f, 27f))
        drawOval(
            Brush.radialGradient(listOf(ratPinkMid, ratPinkLight), nearEar, 11f),
            Offset(nearEar.x - 8.5f, nearEar.y - 9.5f),
            Size(17f, 19f),
        )
        drawArc(
            rbOutline,
            startAngle = -140f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(nearEar.x - 12f, nearEar.y - 13.5f),
            size = Size(24f, 27f),
            style = Stroke(1.6f, cap = StrokeCap.Round),
        )

        // Блестящий тёмный живой крысиный глаз с двойным бликом
        val eyeAt = Offset(-8.5f, -12.5f)
        drawOval(Color(0xFF1A1026), Offset(eyeAt.x - 5.2f, eyeAt.y - 5.8f), Size(10.4f, 11.6f))
        drawCircle(Color(0xFF4C1D42), 2.8f, Offset(eyeAt.x + 1.2f, eyeAt.y + 1.5f))
        drawCircle(Color.White, 2.3f, Offset(eyeAt.x - 1.8f, eyeAt.y - 2.3f))
        drawCircle(Color.White.copy(alpha = 0.8f), 1.0f, Offset(eyeAt.x + 1.8f, eyeAt.y + 1.8f))
        // Выразительная наклонная бровь драйва + стильный неоновый визор на лбу + румянец
        drawLine(
            rbOutline,
            Offset(eyeAt.x - 5.5f, eyeAt.y - 7.8f - level * 1.8f),
            Offset(eyeAt.x + 5.5f, eyeAt.y - 9.5f - level * 0.8f),
            1.8f,
            StrokeCap.Round,
        )
        drawOval(ratPinkMid.copy(alpha = 0.34f), Offset(-17f, -4.5f), Size(8.5f, 4.6f))
        // Неоновые кибер-очки на лбу крысы
        drawRoundRect(
            Brush.horizontalGradient(listOf(spotCyan, spotViolet), -18f, 4f),
            Offset(-17f, -24.5f),
            Size(20f, 6.2f),
            CornerRadius(3f),
        )
        drawRoundRect(rbOutline, Offset(-17f, -24.5f), Size(20f, 6.2f), CornerRadius(3f), style = Stroke(1.2f))
        drawLine(Color.White.copy(alpha = 0.65f), Offset(-14f, -22.5f), Offset(-5f, -22.5f), 1.3f, StrokeCap.Round)

        // Милый подвижный розовый носик на самом кончике мордочки
        val noseTwitch = sin(phase * 7f) * hit * 1.4f
        drawOval(ratPinkMid, Offset(-40f, -11.5f + noseTwitch), Size(8.5f, 7f))
        drawOval(rbOutline, Offset(-40f, -11.5f + noseTwitch), Size(8.5f, 7f), style = Stroke(1.1f))
        drawCircle(Color.White.copy(alpha = 0.8f), 1.3f, Offset(-37.2f, -9.6f + noseTwitch))

        // Улыбка крысы
        drawArc(
            rbOutline,
            startAngle = 18f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(-27f, -4f),
            size = Size(13f, 7f + level * 2.5f),
            style = Stroke(1.4f, cap = StrokeCap.Round),
        )

        // Тонкие длинные крысиные усы
        for (row in 0..2) {
            val wy = -4.5f + row * 3.0f
            val wp = Path().apply {
                moveTo(-31f, wy)
                quadraticTo(-43f, wy - 2.5f + row * 2.2f, -53f, wy - 4.5f + row * 4.5f)
            }
            drawPath(wp, Color.White.copy(alpha = 0.72f), style = Stroke(1.0f, cap = StrokeCap.Round))
        }
    }

    // ---- ПРОФЕССИОНАЛЬНЫЙ СИНТЕЗАТОР НА X-СТОЙКЕ ----
    // Двойная X-стойка
    drawLine(Color(0xFF1F2739), Offset(-34f, 44f), Offset(32f, 57f), 4.6f, StrokeCap.Round)
    drawLine(rbChromeDark, Offset(-34f, 44f), Offset(32f, 57f), 2.2f, StrokeCap.Round)
    drawLine(Color(0xFF1F2739), Offset(34f, 44f), Offset(-32f, 57f), 4.6f, StrokeCap.Round)
    drawLine(rbChromeDark, Offset(34f, 44f), Offset(-32f, 57f), 2.2f, StrokeCap.Round)
    drawCircle(rbChrome, 2.8f, Offset(0f, 50.5f))

    // Корпус синтезатора с неоновой окантовкой
    val synthLeft = -60f
    val synthTop = 24f
    val synthW = 118f
    val synthH = 25f
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF23293F), Color(0xFF121625)), synthTop, synthTop + synthH),
        Offset(synthLeft, synthTop),
        Size(synthW, synthH),
        CornerRadius(5f),
    )
    // Неоновые боковины и обводка
    drawRoundRect(Color(0xFF7C3AED), Offset(synthLeft, synthTop), Size(6f, synthH), CornerRadius(3f))
    drawRoundRect(Color(0xFF7C3AED), Offset(synthLeft + synthW - 6f, synthTop), Size(6f, synthH), CornerRadius(3f))
    drawRoundRect(
        spotViolet.copy(alpha = 0.65f + level * 0.35f),
        Offset(synthLeft, synthTop),
        Size(synthW, synthH),
        CornerRadius(5f),
        style = Stroke(1.4f),
    )

    // Верхняя панель управления синтезатора (OLED-экран с живой волной + ручки)
    val screenX = synthLeft + 18f
    val screenY = synthTop + 3f
    drawRoundRect(Color(0xFF090D18), Offset(screenX, screenY), Size(32f, 7.5f), CornerRadius(2f))
    val miniWave = Path().apply {
        for (px in 0..14) {
            val wx = screenX + 2f + px * 2f
            val wy = screenY + 3.8f + sin(synthPhase * 2f + px * 0.8f) * (0.8f + level * 2.2f)
            if (px == 0) moveTo(wx, wy) else lineTo(wx, wy)
        }
    }
    drawPath(miniWave, spotCyan, style = Stroke(1.1f, cap = StrokeCap.Round))
    for (k in 0..4) {
        val kx = synthLeft + 58f + k * 9.5f
        drawCircle(Color(0xFF3E4B68), 2.3f, Offset(kx, synthTop + 6.8f))
        drawCircle(if (k % 2 == 0) spotViolet else spotCyan, 1.0f, Offset(kx, synthTop + 6.8f))
    }

    // Клавиатура (18 белых клавиш + чёрные диезы, нажатые клавиши светятся!)
    val key1 = (6 + (sin(synthPhase) * 4.5f).toInt()).coerceIn(1, 10)
    val key2 = (key1 + 5 + (cos(synthPhase * 0.7f) * 1.5f).toInt()).coerceIn(key1 + 3, 16)
    val keyStart = synthLeft + 9f
    val keyStep = 5.55f
    for (i in 0..17) {
        val kx = keyStart + i * keyStep
        val active = level > 0.08f && (i == key1 || i == key2)
        val ky = synthTop + 12.5f + if (active) 1.8f else 0f
        drawRoundRect(
            if (active) lerp(spotViolet, Color.White, 0.35f) else Color(0xFFF6F7FB),
            Offset(kx, ky),
            Size(4.6f, 11.2f),
            CornerRadius(1.2f),
        )
        if (active) {
            drawCircle(spotViolet.copy(alpha = 0.45f + hit * 0.45f), 6.5f, Offset(kx + 2.3f, ky + 5f))
        }
    }
    // Чёрные клавиши (настоящий рисунок октав 2+3)
    for (i in 0..16) {
        if (i % 7 in intArrayOf(0, 1, 3, 4, 5)) {
            drawRoundRect(
                rbInk,
                Offset(keyStart + i * keyStep + 3.2f, synthTop + 12.2f),
                Size(2.9f, 6.6f),
                CornerRadius(0.8f),
            )
        }
    }

    // ---- БЕЛЫЕ ЛАПКИ КРЫСЫ ИГРАЮТ НА КЛАВИШАХ ----
    val pawTargets = listOf(
        Triple(Offset(-13f, 16f), keyStart + key1 * keyStep + 2.2f, sin(synthPhase * 2f) * 2.5f),
        Triple(Offset(15f, 16f), keyStart + key2 * keyStep + 2.2f, cos(synthPhase * 2f) * 2.5f),
    )
    for ((shoulder, tx, lift) in pawTargets) {
        val paw = Offset(tx, synthTop + 13f - max(0f, lift) * level + hit * 2.4f)
        val elbow = Offset((shoulder.x + paw.x) * 0.5f + if (shoulder.x < 0) -6f else 6f, 22f)
        drawLine(rbOutline, shoulder, elbow, 8.2f, StrokeCap.Round)
        drawLine(ratFurWhite, shoulder, elbow, 5.8f, StrokeCap.Round)
        drawLine(rbOutline, elbow, paw, 7.2f, StrokeCap.Round)
        drawLine(ratFurWhite, elbow, paw, 5.0f, StrokeCap.Round)
        // Розовая лапка с крошечными пальчиками на клавишах
        drawOval(ratPinkMid, Offset(paw.x - 4.8f, paw.y - 3.2f), Size(9.6f, 6.4f))
        drawOval(rbOutline, Offset(paw.x - 4.8f, paw.y - 3.2f), Size(9.6f, 6.4f), style = Stroke(1.0f))
    }

    // Неоновые синт-искры, поднимающиеся слева и справа от нажатых клавиш (не перекрывая мордочку)
    if (level > 0.14f) {
        for (spark in 0..2) {
            val sx = if (spark == 0) synthLeft - 6f - (phase * 4f % 8f)
            else if (spark == 1) synthLeft + synthW + 6f + (phase * 4f % 8f)
            else keyStart + key2 * keyStep + 2f
            val sy = synthTop + 8f - ((phase * 18f + spark * 9f) % 18f)
            val sa = (level * 0.85f * (1f - (synthTop + 10f - sy) / 22f)).coerceIn(0f, 0.9f)
            drawCircle(if (spark == 1) spotCyan.copy(alpha = sa) else spotViolet.copy(alpha = sa), 2.0f, Offset(sx, sy))
        }
    }
}


// =========================================================================
// ПОП-ГРУППА (BAND_ARCADE) — Яркий мультяшный 2D поп-концерт!
// Персонажи: Зайка-вокалистка (Поп-дива), Панда-DJ на битах, Лис-гитарист со звёздной гитарой
// =========================================================================

private val popPink = Color(0xFFFF5FA2)
private val popCyan = Color(0xFF38E8FF)
private val popLemon = Color(0xFFFFE45E)
private val popMint = Color(0xFF5BF5C3)
private val popLavender = Color(0xFFC084FC)
private val popInk = Color(0xFF1A102B)

internal fun DrawScope.drawArcadeRockBand(a: FrequencyAnalyzer) {
    val scale = minOf(size.width / 480f, size.height / 270f)
    if (scale <= 0f) return

    val pulse = maxOf(a.bassPulse, a.drumKick, a.drumSnare * 0.85f).coerceIn(0f, 1f)
    val vocal = a.vocalLevel.coerceIn(0f, 1f)
    val synth = a.synthLevel.coerceIn(0f, 1f)
    val kick = a.drumKick.coerceIn(0f, 1f)
    val snare = a.drumSnare.coerceIn(0f, 1f)
    val phase = a.phase

    // Яркий поп-арена фон
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF1A0B3B), Color(0xFF34125E), Color(0xFF4F186E), Color(0xFF180A2E)),
        ),
    )

    withTransform({
        translate((size.width - 480f * scale) / 2f, (size.height - 270f * scale) / 2f)
        scale(scale, scale, Offset.Zero)
    }) {
        clipRect(0f, 0f, 480f, 270f) {
            // 1. Задник поп-шоу: светодиодный экран со звёздами и частотным эквалайзером
            drawPopBackdrop(a, pulse, vocal, synth, phase)

            // 2. Пастельно-неоновый танцпол-сцена с клетками
            drawPopStageFloor(pulse, vocal, synth, phase)

            // 3. Панда-DJ на центральном светящемся пульте (задний план)
            translate(240f, 126f) {
                drawPopPandaDj(kick, snare, a.drumLeftStick, a.drumRightStick, pulse, phase)
            }

            // 4. Зайка-поп-дива с микрофоном (слева на переднем плане)
            val bunnyBounce = abs(sin(phase * 2.5f)) * (2.5f + vocal * 5.5f) + kick * 3.5f
            translate(106f, 178f - bunnyBounce) {
                drawPopBunnySinger(a.vocalMouth.coerceIn(0f, 1f), vocal, pulse, phase)
            }

            // 5. Лис-гитарист со звёздной электрогитарой (справа на переднем плане)
            val foxBounce = abs(sin(phase * 2.6f + 1.2f)) * (2.2f + synth * 5.0f) + a.synthHit * 3.2f
            translate(374f, 178f - foxBounce) {
                drawPopFoxGuitarist(synth, a.synthHit.coerceIn(0f, 1f), a.synthPhase, phase)
            }

            // 6. Плавающие звёздочки и сердечки-конфетти + фанаты с неоновыми лайтстиками
            drawPopConfettiAndCrowd(phase, pulse, vocal, synth)

            // 7. Яркие индикаторы партий внизу
            drawPopStemMeters(vocal, a.drumsLevel.coerceIn(0f, 1f), synth)
        }
    }
}

private fun DrawScope.drawPopBackdrop(a: FrequencyAnalyzer, pulse: Float, vocal: Float, synth: Float, phase: Float) {
    // Мягкие разноцветные поп-ореолы
    drawCircle(
        Brush.radialGradient(listOf(popPink.copy(alpha = 0.24f + vocal * 0.20f), Color.Transparent), Offset(108f, 118f), 170f),
        170f, Offset(108f, 118f),
    )
    drawCircle(
        Brush.radialGradient(listOf(popCyan.copy(alpha = 0.22f + pulse * 0.20f), Color.Transparent), Offset(240f, 102f), 185f),
        185f, Offset(240f, 102f),
    )
    drawCircle(
        Brush.radialGradient(listOf(popLemon.copy(alpha = 0.20f + synth * 0.18f), Color.Transparent), Offset(374f, 118f), 165f),
        165f, Offset(374f, 118f),
    )

    // Гигантский центральный поп-экран со скруглённой неоновой рамкой
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF210E48), Color(0xFF150930)), 22f, 152f),
        Offset(106f, 22f), Size(268f, 130f), CornerRadius(18f),
    )
    drawRoundRect(
        Brush.horizontalGradient(listOf(popPink, popLemon, popCyan, popLavender), 106f, 374f),
        Offset(106f, 22f), Size(268f, 130f), CornerRadius(18f),
        style = Stroke(2.4f),
    )

    // Полосы частотного эквалайзера на поп-экране
    val bars = 22
    val step = 244f / bars
    for (i in 0 until bars) {
        val sym = if (i < bars / 2) bars / 2 - 1 - i else i - bars / 2
        val bin = (sym * a.bands / (bars / 2 + 1)).coerceIn(0, a.bands - 1)
        val lvl = a.levels[bin].coerceIn(0f, 1f)
        val bh = 8f + lvl * 86f
        val bx = 118f + i * step
        val col = when {
            i < 7 -> popPink
            i < 15 -> popCyan
            else -> popLemon
        }
        drawRoundRect(
            Brush.verticalGradient(listOf(col.copy(alpha = 0.72f), col.copy(alpha = 0.10f)), 146f - bh, 146f),
            Offset(bx, 146f - bh),
            Size(step * 0.64f, bh),
            CornerRadius(3.5f),
        )
    }

    // Две вращающиеся поп-звёзды по бокам экрана
    drawPopStar(Offset(54f, 64f), 15f + pulse * 4f, popLemon.copy(alpha = 0.85f), phase * 25f)
    drawPopStar(Offset(426f, 64f), 15f + pulse * 4f, popCyan.copy(alpha = 0.85f), -phase * 25f)

    // Радужные лучи прожекторов сверху
    val sway = sin(phase * 1.05f) * (14f + pulse * 18f)
    drawSpotlightBeam(76f, 102f + sway, 232f, popPink, 0.38f + vocal * 0.60f, 68f)
    drawSpotlightBeam(240f, 240f + sway * 0.35f, 186f, popCyan, 0.40f + pulse * 0.60f, 74f)
    drawSpotlightBeam(404f, 378f - sway, 232f, popLemon, 0.38f + synth * 0.60f, 68f)
}

private fun DrawScope.drawPopStageFloor(pulse: Float, vocal: Float, synth: Float, phase: Float) {
    // Подиум для диджея
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF421870), Color(0xFF2B1252), Color(0xFF421870)), 142f, 338f),
        Offset(142f, 154f), Size(196f, 20f), CornerRadius(8f),
    )
    drawLine(popCyan.copy(alpha = 0.75f + pulse * 0.25f), Offset(148f, 156f), Offset(332f, 156f), 2.4f, StrokeCap.Round)

    // Глянцевый неоновый пол
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF2E1257), Color(0xFF1A0B38), Color(0xFF100624)), 172f, 270f),
        Offset(0f, 172f), Size(480f, 98f),
    )
    drawLine(Brush.horizontalGradient(listOf(popPink, popCyan, popLemon, popPink)), Offset(0f, 172f), Offset(480f, 172f), 2.4f)

    // Сетка неоновых диско-плиток с перспективой
    for (r in 1..3) {
        val y = 172f + r * 24f
        drawLine(popLavender.copy(alpha = 0.20f + pulse * 0.14f), Offset(0f, y), Offset(480f, y), 1.2f)
    }
    for (i in -5..5) {
        val topX = 240f + i * 48f
        val botX = 240f + i * 74f
        drawLine(popPink.copy(alpha = 0.16f + pulse * 0.12f), Offset(topX, 172f), Offset(botX, 270f), 1.2f)
    }

    // Световые круги под артистами
    drawOval(Brush.radialGradient(listOf(popPink.copy(alpha = 0.30f + vocal * 0.24f), Color.Transparent), Offset(106f, 232f), 74f), Offset(32f, 214f), Size(148f, 36f))
    drawOval(Brush.radialGradient(listOf(popLemon.copy(alpha = 0.28f + synth * 0.24f), Color.Transparent), Offset(374f, 232f), 74f), Offset(300f, 214f), Size(148f, 36f))
}

// ---- ПЕРСОНАЖ 1: ЗАЙКА-ПОП-ДИВА (Cartoon Pop Bunny Vocalist) ----
private fun DrawScope.drawPopBunnySinger(mouth: Float, voice: Float, pulse: Float, phase: Float) {
    val furLight = Color(0xFFFFF8FB)
    val furMid = Color(0xFFF3E2EC)
    val earPink = Color(0xFFFF9EC4)

    // Тень
    drawOval(Color.Black.copy(alpha = 0.38f), Offset(-34f, 51f), Size(68f, 13f))

    // Ножки в белых сапожках со звёздами
    for (side in intArrayOf(-1, 1)) {
        val lx = side * 12f
        drawRoundRect(Color(0xFFFFE0EE), Offset(lx - 6.5f, 36f), Size(13f, 20f), CornerRadius(6f))
        drawRoundRect(popPink, Offset(lx - 7f, 45f), Size(14f, 11f), CornerRadius(5f))
        drawRoundRect(popInk, Offset(lx - 7f, 36f), Size(14f, 20f), CornerRadius(6f), style = Stroke(1.6f))
    }

    // Левая лапка в радостном поп-жесте вверх
    val wave = sin(phase * 3.4f) * 6f + voice * 7f
    val lElbow = Offset(-28f, 18f - wave * 0.2f)
    val lHand = Offset(-41f, 0f - wave * 0.65f)
    drawLine(popInk, Offset(-17f, 15f), lElbow, 11.5f, StrokeCap.Round)
    drawLine(popPink, Offset(-17f, 15f), lElbow, 8.2f, StrokeCap.Round)
    drawLine(popInk, lElbow, lHand, 10.5f, StrokeCap.Round)
    drawLine(furLight, lElbow, lHand, 7.4f, StrokeCap.Round)
    drawCircle(furLight, 5.2f, lHand)
    drawCircle(popInk, 5.2f, lHand, style = Stroke(1.5f))

    // Стильное поп-платье / куртка-бомбер со звёздочкой
    val dress = Path().apply {
        moveTo(-18f, 9f)
        lineTo(18f, 9f)
        cubicTo(26f, 22f, 28f, 38f, 23f, 44f)
        lineTo(-23f, 44f)
        cubicTo(-28f, 38f, -26f, 22f, -18f, 9f)
        close()
    }
    drawPath(dress, Brush.verticalGradient(listOf(popPink, Color(0xFFD946EF), Color(0xFF7E22CE)), 9f, 44f))
    // Белый воротничок и светящийся пояс
    drawOval(Color.White, Offset(-11f, 7f), Size(22f, 9f))
    drawRoundRect(popCyan, Offset(-21f, 28f), Size(42f, 4.5f), CornerRadius(2f))
    drawPath(dress, popInk, style = Stroke(1.8f, join = StrokeJoin.Round))
    drawPopStar(Offset(0f, 20f), 6.2f, popLemon, 0f)

    // ---- ГОЛОВА ЗАЙКИ С ДЛИННЫМИ УШКАМИ И БАНТОМ ----
    val tilt = -voice * 8f + sin(phase * 2.1f) * 4f
    rotate(tilt, Offset(0f, 4f)) {
        // Длинные выразительные заячьи ушки, покачивающиеся в такт!
        for (side in intArrayOf(-1, 1)) {
            val earSway = sin(phase * 3.0f + side) * (4f + pulse * 5f)
            rotate(side * 16f + earSway, Offset(side * 11f, -34f)) {
                drawOval(furLight, Offset(side * 11f - 9f, -72f), Size(18f, 44f))
                drawOval(earPink, Offset(side * 11f - 4.8f, -66f), Size(9.6f, 32f))
                drawOval(popInk, Offset(side * 11f - 9f, -72f), Size(18f, 44f), style = Stroke(1.8f))
            }
        }
        // Яркий поп-бант у основания левого уха
        val bowX = -13f
        val bowY = -36f
        val bowL = Path().apply { moveTo(bowX, bowY); lineTo(bowX - 11f, bowY - 7f); lineTo(bowX - 10f, bowY + 6f); close() }
        val bowR = Path().apply { moveTo(bowX, bowY); lineTo(bowX + 10f, bowY - 7f); lineTo(bowX + 10f, bowY + 5f); close() }
        drawPath(bowL, popCyan); drawPath(bowL, popInk, style = Stroke(1.3f))
        drawPath(bowR, popCyan); drawPath(bowR, popInk, style = Stroke(1.3f))
        drawCircle(popLemon, 3.4f, Offset(bowX, bowY))
        drawCircle(popInk, 3.4f, Offset(bowX, bowY), style = Stroke(1.2f))

        // Округлая милая мультяшная голова
        drawOval(
            Brush.radialGradient(listOf(furLight, furMid), Offset(-4f, -24f), 36f),
            Offset(-30f, -40f),
            Size(60f, 50f),
        )
        drawOval(popPink.copy(alpha = 0.25f + voice * 0.25f), Offset(-30f, -40f), Size(60f, 50f), style = Stroke(2.4f))
        drawOval(popInk, Offset(-30f, -40f), Size(60f, 50f), style = Stroke(1.9f))

        // Розовые мультяшные щёчки
        drawOval(popPink.copy(alpha = 0.42f), Offset(-23f, -10f), Size(10f, 5.5f))
        drawOval(popPink.copy(alpha = 0.42f), Offset(13f, -10f), Size(10f, 5.5f))

        // Большие сияющие голубые глаза с ресничками и двойными бликами
        for (side in intArrayOf(-1, 1)) {
            val ex = side * 12f
            val ey = -17f
            drawOval(popInk, Offset(ex - 7.5f, ey - 8.5f), Size(15f, 17f))
            drawOval(
                Brush.verticalGradient(listOf(Color(0xFF0EA5E9), popCyan, Color(0xFFA5F3FC)), ey - 7f, ey + 7f),
                Offset(ex - 6.2f, ey - 7.2f),
                Size(12.4f, 14.4f),
            )
            drawCircle(popInk, 3.6f, Offset(ex, ey - 0.5f))
            drawCircle(Color.White, 2.5f, Offset(ex - 2.3f, ey - 3.2f))
            drawCircle(Color.White, 1.1f, Offset(ex + 2.4f, ey + 2.6f))
            // Милые реснички
            drawLine(popInk, Offset(ex + side * 6f, ey - 5f), Offset(ex + side * 9.5f, ey - 8f), 1.8f, StrokeCap.Round)
        }

        // Носик-сердечко
        drawOval(popPink, Offset(-3.5f, -9f), Size(7f, 4.8f))
        drawOval(popInk, Offset(-3.5f, -9f), Size(7f, 4.8f), style = Stroke(1.0f))

        // Поющий рот, синхронизированный с вокалом
        if (mouth > 0.08f) {
            val mh = 3.5f + mouth * 10.5f
            val mw = 9f + mouth * 4f
            drawOval(Color(0xFF4A0E2E), Offset(-mw * 0.5f, -2f), Size(mw, mh))
            drawOval(popPink, Offset(-mw * 0.30f, -2f + mh * 0.52f), Size(mw * 0.60f, mh * 0.42f))
            drawOval(popInk, Offset(-mw * 0.5f, -2f), Size(mw, mh), style = Stroke(1.4f))
        } else {
            drawArc(popInk, 15f, 150f, false, Offset(-7f, -4f), Size(14f, 7f), style = Stroke(1.6f, cap = StrokeCap.Round))
        }
    }

    // Правая лапка держит сияющий беспроводной поп-микрофон!
    val micHand = Offset(28f, 4f - voice * 4f)
    drawLine(popInk, Offset(17f, 15f), micHand, 10.5f, StrokeCap.Round)
    drawLine(furLight, Offset(17f, 15f), micHand, 7.4f, StrokeCap.Round)
    drawCircle(furLight, 5.0f, micHand)
    drawCircle(popInk, 5.0f, micHand, style = Stroke(1.4f))
    // Микрофон
    rotate(-26f, micHand) {
        drawRoundRect(popPink, Offset(micHand.x - 2.6f, micHand.y - 10f), Size(5.2f, 16f), CornerRadius(2.5f))
        drawRoundRect(popInk, Offset(micHand.x - 2.6f, micHand.y - 10f), Size(5.2f, 16f), CornerRadius(2.5f), style = Stroke(1.2f))
        drawCircle(Brush.radialGradient(listOf(Color.White, popCyan), Offset(micHand.x - 1f, micHand.y - 14f), 6.5f), 6.2f, Offset(micHand.x, micHand.y - 13f))
        drawCircle(popInk, 6.2f, Offset(micHand.x, micHand.y - 13f), style = Stroke(1.3f))
    }
    // Розовые поп-нотки при пении
    if (voice > 0.15f) {
        val ny = -24f - ((phase * 16f) % 22f)
        val nx = 34f + sin(phase * 3.5f) * 5f
        drawPopStar(Offset(nx, ny), 4.5f * voice + 2f, popLemon.copy(alpha = voice), phase * 50f)
    }
}

// ---- ПЕРСОНАЖ 2: ПАНДА-DJ НА БИТАХ (Cartoon Panda DJ-Beatmaker) ----
private fun DrawScope.drawPopPandaDj(kick: Float, snare: Float, left: Float, right: Float, pulse: Float, phase: Float) {
    val bounce = kick * 5.0f + snare * 2.8f
    translate(0f, -bounce) {
        // Туловище панды в ярком худи
        drawOval(Color(0xFF1E1B3A), Offset(-30f, -14f), Size(60f, 44f))
        drawOval(Color.White, Offset(-16f, -6f), Size(32f, 30f))
        drawOval(popInk, Offset(-30f, -14f), Size(60f, 44f), style = Stroke(1.9f))

        // Голова панды (качает головой в ритм бита!)
        val nod = sin(phase * 2.8f) * 4.5f + (right - left) * 6f
        rotate(nod, Offset(0f, -22f)) {
            // Круглые чёрные ушки панды
            drawCircle(popInk, 10.5f, Offset(-21f, -45f))
            drawCircle(popInk, 10.5f, Offset(21f, -45f))

            // Ободок больших неоновых наушников DJ
            drawArc(
                popCyan, 192f, 156f, false,
                Offset(-30f, -56f), Size(60f, 44f),
                style = Stroke(4.5f, cap = StrokeCap.Round),
            )

            // Белая плюшевая голова
            drawOval(Color.White, Offset(-27f, -50f), Size(54f, 42f))
            drawOval(popInk, Offset(-27f, -50f), Size(54f, 42f), style = Stroke(1.9f))

            // Чашки наушников по бокам головы
            for (side in intArrayOf(-1, 1)) {
                drawRoundRect(popPink, Offset(side * 26f - 4.5f, -38f), Size(9f, 16f), CornerRadius(4f))
                drawRoundRect(popInk, Offset(side * 26f - 4.5f, -38f), Size(9f, 16f), CornerRadius(4f), style = Stroke(1.4f))
            }

            // Фирменные чёрные пятна панды + стильные неоновые очки
            for (side in intArrayOf(-1, 1)) {
                val ex = side * 10.5f
                drawOval(popInk, Offset(ex - 7.5f, -37f), Size(15f, 13f))
                // Очки со звёздным бликом
                drawRoundRect(
                    Brush.linearGradient(listOf(popCyan, popPink), Offset(ex - 7f, -36f), Offset(ex + 7f, -24f)),
                    Offset(ex - 8f, -36f), Size(16f, 11f), CornerRadius(4f),
                )
                drawRoundRect(Color.White, Offset(ex - 8f, -36f), Size(16f, 11f), CornerRadius(4f), style = Stroke(1.4f))
                drawLine(Color.White.copy(alpha = 0.7f), Offset(ex - 5f, -33.5f), Offset(ex + 1f, -33.5f), 1.6f, StrokeCap.Round)
            }
            drawLine(Color.White, Offset(-2.5f, -31f), Offset(2.5f, -31f), 1.8f)

            // Носик и довольная улыбка DJ
            drawOval(popInk, Offset(-4.5f, -24f), Size(9f, 5.5f))
            drawArc(popInk, 15f, 150f, false, Offset(-8f, -20f), Size(16f, 8f + kick * 3f), style = Stroke(1.7f, cap = StrokeCap.Round))
        }

        // Лапки панды скретчат пластинки и жмут пэды!
        for (side in intArrayOf(-1, 1)) {
            val hHit = if (side < 0) left else right
            val paw = Offset(side * (34f - hHit * 6f), 10f + hHit * 6f)
            drawLine(popInk, Offset(side * 22f, -4f), paw, 12f, StrokeCap.Round)
            drawCircle(popInk, 6.2f, paw)
            drawCircle(popPink, 2.2f, paw)
        }
    }

    // ---- СВЕТЯЩИЙСЯ DJ-ПУЛЬТ С ВЕРТУШКАМИ И БИТ-ПЭДАМИ ----
    val deskLeft = -76f
    val deskTop = 14f
    val deskW = 152f
    val deskH = 38f
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF281552), Color(0xFF140A2E)), deskTop, deskTop + deskH),
        Offset(deskLeft, deskTop), Size(deskW, deskH), CornerRadius(9f),
    )
    drawRoundRect(
        Brush.horizontalGradient(listOf(popPink, popCyan, popLemon), deskLeft, deskLeft + deskW),
        Offset(deskLeft, deskTop), Size(deskW, deskH), CornerRadius(9f),
        style = Stroke(2.0f),
    )

    // Две крутящиеся неоновые виниловые вертушки слева и справа
    for (side in intArrayOf(-1, 1)) {
        val cx = side * 46f
        val cy = deskTop + 18f
        val spin = phase * (if (side < 0) 65f else -65f)
        drawCircle(Color(0xFF0A0618), 14.5f, Offset(cx, cy))
        drawCircle(if (side < 0) popPink else popCyan, 14.5f, Offset(cx, cy), style = Stroke(1.8f))
        rotate(spin, Offset(cx, cy)) {
            drawArc(Color.White.copy(alpha = 0.55f), 0f, 75f, false, Offset(cx - 10f, cy - 10f), Size(20f, 20f), style = Stroke(1.5f, cap = StrokeCap.Round))
            drawArc(Color.White.copy(alpha = 0.55f), 180f, 75f, false, Offset(cx - 10f, cy - 10f), Size(20f, 20f), style = Stroke(1.5f, cap = StrokeCap.Round))
        }
        drawCircle(popLemon, 4.2f, Offset(cx, cy))
    }

    // Центральные светящиеся бит-пэды (мигают в такт кику и снейру!)
    val padCols = listOf(popPink, popCyan, popLemon, popMint)
    for (r in 0..1) {
        for (cIdx in 0..3) {
            val px = -22f + cIdx * 11.5f
            val py = deskTop + 8f + r * 11f
            val lit = (r == 0 && kick > 0.25f && cIdx % 2 == 0) || (r == 1 && snare > 0.25f && cIdx % 2 == 1) || pulse > 0.55f
            val col = padCols[(cIdx + r) % padCols.size]
            drawRoundRect(
                col.copy(alpha = if (lit) 0.95f else 0.28f),
                Offset(px, py), Size(9.2f, 8.2f), CornerRadius(2.2f),
            )
        }
    }
}

// ---- ПЕРСОНАЖ 3: ЛИС-ГИТАРИСТ СО ЗВЁЗДНОЙ ГИТАРОЙ (Cartoon Pop Fox Guitarist) ----
private fun DrawScope.drawPopFoxGuitarist(level: Float, hit: Float, synthPhase: Float, phase: Float) {
    val foxOrange = Color(0xFFFF8C42)
    val foxDark = Color(0xFFD95B26)
    val foxCream = Color(0xFFFFF4E6)

    // Тень
    drawOval(Color.Black.copy(alpha = 0.38f), Offset(-36f, 51f), Size(72f, 13f))

    // Пушистый рыжий хвост с белым кончиком, весело виляет!
    val tailWag = sin(phase * 3.2f) * (6f + level * 8f)
    val tail = Path().apply {
        moveTo(15f, 34f)
        cubicTo(48f, 38f, 60f, 12f + tailWag * 0.4f, 48f + tailWag * 0.3f, -4f + tailWag * 0.6f)
    }
    drawPath(tail, popInk, style = Stroke(16f, cap = StrokeCap.Round))
    drawPath(tail, foxOrange, style = Stroke(12.2f, cap = StrokeCap.Round))
    drawCircle(foxCream, 6.2f, Offset(48f + tailWag * 0.3f, -4f + tailWag * 0.6f))

    // Ножки в кедах
    for (side in intArrayOf(-1, 1)) {
        val lx = side * 12f
        drawRoundRect(Color(0xFF28204B), Offset(lx - 6.5f, 36f), Size(13f, 18f), CornerRadius(5f))
        drawOval(popCyan, Offset(lx - 8.5f, 49f), Size(17f, 9f))
        drawOval(popInk, Offset(lx - 8.5f, 49f), Size(17f, 9f), style = Stroke(1.4f))
    }

    // Модное мятно-лавандовое поп-худи
    val hoodie = Path().apply {
        moveTo(-20f, 10f)
        lineTo(20f, 10f)
        cubicTo(26f, 24f, 24f, 42f, 16f, 45f)
        lineTo(-16f, 45f)
        cubicTo(-24f, 42f, -26f, 24f, -20f, 10f)
        close()
    }
    drawPath(hoodie, Brush.verticalGradient(listOf(popMint, Color(0xFF0EA5E9)), 10f, 45f))
    drawPath(hoodie, popInk, style = Stroke(1.8f, join = StrokeJoin.Round))

    // ---- ГОЛОВА ЛИСА С ОСТРЫМИ УШКАМИ ----
    val nod = sin(synthPhase * 1.5f) * (3.5f + level * 5f) + hit * 5f
    rotate(-nod, Offset(0f, 4f)) {
        // Большие треугольные лисьи уши
        for (side in intArrayOf(-1, 1)) {
            val ear = Path().apply {
                moveTo(side * 8f, -35f)
                lineTo(side * 28f, -62f)
                lineTo(side * 27f, -24f)
                close()
            }
            drawPath(ear, foxOrange)
            val innerEar = Path().apply {
                moveTo(side * 12f, -34f)
                lineTo(side * 24f, -52f)
                lineTo(side * 24f, -28f)
                close()
            }
            drawPath(innerEar, foxCream)
            drawPath(ear, popInk, style = Stroke(1.8f, join = StrokeJoin.Round))
        }

        // Выразительная треугольно-пушистая голова лиса
        val head = Path().apply {
            moveTo(0f, -40f)
            cubicTo(20f, -40f, 32f, -25f, 32f, -10f)
            cubicTo(30f, 4f, 16f, 12f, 0f, 12f)
            cubicTo(-16f, 12f, -30f, 4f, -32f, -10f)
            cubicTo(-32f, -25f, -20f, -40f, 0f, -40f)
            close()
        }
        drawPath(head, Brush.verticalGradient(listOf(foxOrange, foxDark), -40f, 12f))
        // Кремовые щёчки лиса
        val cheeks = Path().apply {
            moveTo(-30f, -8f)
            quadraticTo(-12f, -14f, 0f, -4f)
            quadraticTo(12f, -14f, 30f, -8f)
            cubicTo(26f, 8f, 14f, 12f, 0f, 12f)
            cubicTo(-14f, 12f, -26f, 8f, -30f, -8f)
            close()
        }
        drawPath(cheeks, foxCream)
        drawPath(head, popInk, style = Stroke(1.9f))

        // Яркие мультяшные изумрудные глаза + озорные брови
        for (side in intArrayOf(-1, 1)) {
            val ex = side * 11.5f
            val ey = -17f
            drawOval(Color.White, Offset(ex - 6.5f, ey - 7.5f), Size(13f, 15f))
            drawOval(popInk, Offset(ex - 6.5f, ey - 7.5f), Size(13f, 15f), style = Stroke(1.5f))
            drawCircle(Color(0xFF10B981), 4.6f, Offset(ex - 0.8f, ey))
            drawCircle(popInk, 2.5f, Offset(ex - 0.8f, ey))
            drawCircle(Color.White, 1.8f, Offset(ex - 2.3f, ey - 2.4f))
            drawLine(popInk, Offset(ex - side * 6f, ey - 9f), Offset(ex + side * 6f, ey - 10.5f - level * 2f), 2.0f, StrokeCap.Round)
        }

        // Чёрный треугольный носик и уверенная улыбка
        drawOval(popInk, Offset(-4.5f, -7.5f), Size(9f, 6f))
        drawCircle(Color.White.copy(alpha = 0.7f), 1.3f, Offset(-1.5f, -5.8f))
        drawArc(popInk, 15f, 145f, false, Offset(-9f, -2f), Size(18f, 7f + level * 2.5f), style = Stroke(1.7f, cap = StrokeCap.Round))
    }

    // ---- ЗВЁЗДНАЯ ПОП-ЭЛЕКТРОГИТАРА ----
    val guitarTilt = -18f + sin(synthPhase) * (3f + level * 5f)
    rotate(guitarTilt, Offset(0f, 24f)) {
        // Гриф гитары
        drawRoundRect(Color(0xFF3B245C), Offset(-50f, 20f), Size(54f, 7.5f), CornerRadius(3f))
        drawRoundRect(popInk, Offset(-50f, 20f), Size(54f, 7.5f), CornerRadius(3f), style = Stroke(1.4f))
        // Головка грифа со звездой
        drawRoundRect(popLemon, Offset(-58f, 18f), Size(11f, 11f), CornerRadius(3f))
        drawRoundRect(popInk, Offset(-58f, 18f), Size(11f, 11f), CornerRadius(3f), style = Stroke(1.3f))
        // Корпус гитары в форме большой неоновой звезды!
        drawPopStar(Offset(14f, 24f), 22f + hit * 2.5f, popPink, 12f)
        drawPopStar(Offset(14f, 24f), 11f, popLemon, 12f)
        // Струны
        drawLine(Color.White.copy(alpha = 0.85f), Offset(-48f, 22.5f), Offset(18f, 22.5f), 1.0f)
        drawLine(Color.White.copy(alpha = 0.85f), Offset(-48f, 25.0f), Offset(18f, 25.0f), 1.0f)
    }

    // Лапки лиса играют на гитаре
    val strumY = 23f + sin(synthPhase * 3.5f) * (3.5f + hit * 5f)
    drawCircle(foxOrange, 5.5f, Offset(-24f, 29f))
    drawCircle(popInk, 5.5f, Offset(-24f, 29f), style = Stroke(1.4f))
    drawCircle(foxOrange, 5.8f, Offset(12f, strumY))
    drawCircle(popInk, 5.8f, Offset(12f, strumY), style = Stroke(1.4f))

    // Сияющие аккорды вокруг гитары при игре
    if (level > 0.14f) {
        val sx = -32f + sin(phase * 4f) * 6f
        val sy = -4f - ((phase * 18f) % 24f)
        drawPopStar(Offset(sx, sy), 4.5f + level * 2.5f, popCyan.copy(alpha = level), phase * 40f)
    }
}

private fun DrawScope.drawPopStar(center: Offset, outerR: Float, color: Color, rotDeg: Float) {
    val innerR = outerR * 0.46f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val ang = ((i * 36f - 90f + rotDeg) * PI / 180.0).toFloat()
        val px = center.x + cos(ang) * r
        val py = center.y + sin(ang) * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color)
    drawPath(path, popInk.copy(alpha = 0.75f), style = Stroke(1.3f, join = StrokeJoin.Round))
}

private fun DrawScope.drawPopConfettiAndCrowd(phase: Float, pulse: Float, vocal: Float, synth: Float) {
    // Падающие и мерцающие поп-звёздочки / конфетти
    val confettiCols = listOf(popPink, popCyan, popLemon, popMint, popLavender)
    for (i in 0 until 16) {
        val cx = ((i * 33.7f + sin(phase * 1.1f + i) * 16f) % 468f + 468f) % 468f + 6f
        val cy = ((i * 41f + phase * (16f + (i % 4) * 5f)) % 190f) + 12f
        val col = confettiCols[i % confettiCols.size]
        drawCircle(col.copy(alpha = 0.50f + pulse * 0.40f), 2.0f + (i % 3) * 0.8f, Offset(cx, cy))
    }

    // Фанаты поп-группы внизу с разноцветными светящимися лайтстиками!
    for (i in 0..9) {
        val cx = 24f + i * 48f
        val hop = abs(sin(phase * 3.6f + i * 0.85f)) * (3f + pulse * 7.5f)
        val cy = 266f - hop
        val stickCol = when (i % 3) {
            0 -> popPink
            1 -> popCyan
            else -> popLemon
        }
        drawOval(Color(0xFF140828), Offset(cx - 19f, cy - 2f), Size(38f, 22f))
        drawCircle(Color(0xFF140828), 10f, Offset(cx, cy - 7f))
        val wave = sin(phase * 4.5f + i) * 7f
        val tip = Offset(cx + 14f + wave, cy - 27f - pulse * 5f)
        drawLine(stickCol.copy(alpha = 0.35f), Offset(cx + 11f, cy - 11f), tip, 7.5f, StrokeCap.Round)
        drawLine(stickCol, Offset(cx + 11f, cy - 11f), tip, 3.2f, StrokeCap.Round)
        drawCircle(Color.White, 1.8f, tip)
    }
}

private fun DrawScope.drawPopStemMeters(vocal: Float, drums: Float, synth: Float) {
    val items = listOf(vocal to popPink, drums to popCyan, synth to popLemon)
    for ((i, item) in items.withIndex()) {
        val x = 26f + i * 150f
        val y = 256f
        drawRoundRect(Color(0xFF21103D), Offset(x, y), Size(128f, 5f), CornerRadius(2.5f))
        val fillW = (6f + 122f * item.first).coerceIn(6f, 128f)
        drawRoundRect(
            Brush.horizontalGradient(listOf(item.second.copy(alpha = 0.75f), item.second, Color.White), x, x + fillW),
            Offset(x, y), Size(fillW, 5f), CornerRadius(2.5f),
        )
    }
}
