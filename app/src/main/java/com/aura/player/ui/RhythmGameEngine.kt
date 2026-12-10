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
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

internal data class RhythmHudSnapshot(
    val score: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val accuracy: Int = 100,
    val lastJudge: String = "",
    val judgeColor: Color = Color.White,
    val bpm: Int = 0,
    val ready: Boolean = false,
)

internal enum class RhythmDifficulty(
    val title: String,
    val lanes: Int,
    val windowMs: Long,
    val lateGraceMs: Long,
) {
    EASY("3 лада", 3, 175L, 110L),
    NORMAL("4 лада", 4, 145L, 95L),
    HARD("5 ладов", 5, 120L, 80L);

    val lateWindowMs: Long get() = windowMs + lateGraceMs

    fun canHit(offsetMs: Long): Boolean = offsetMs in -windowMs..lateWindowMs
}

private const val approachMs = 1_220L
internal val fretColors = listOf(Color(0xFF7EFFA8), Color(0xFFFF7290), Color(0xFFFFD56E), Color(0xFF78C9FF), Color(0xFFD5A2FF))
private val missColor = Color(0xFFFF7797)

internal data class RhythmNote(val time: Long, val slot: Int, val color: Color)
internal data class RhythmBurst(val at: Long, val slot: Int, val color: Color)

internal class RhythmGame(val difficulty: RhythmDifficulty) {
    private val pressedAt = LongArray(difficulty.lanes) { Long.MIN_VALUE }
    val notes = ArrayList<RhythmNote>(12)
    val bursts = ArrayList<RhythmBurst>(12)
    var position = 0L
        private set
    private var lastOnset = Long.MIN_VALUE
    private var sampleStart: Long? = null
    private var lastGridBeat = Long.MIN_VALUE
    private var nextBeat: Long? = null
    private var period = 0.0
    private val intervals = ArrayDeque<Long>()
    private var phaseOutliers = 0
    private var sequence = 0
    private var lastLane = -1
    private var sameLaneStreak = 0
    private var currentTrackSeed = 0
    private var score = 0
    private var combo = 0
    private var bestCombo = 0
    private var graded = 0
    private var earned = 0
    private var judgment = ""
    private var judgmentColor = Color.White
    private var judgmentTime = 0L

    fun resetTiming() {
        notes.clear()
        bursts.clear()
        intervals.clear()
        lastOnset = Long.MIN_VALUE
        sampleStart = null
        lastGridBeat = Long.MIN_VALUE
        nextBeat = null
        judgment = ""
        period = 0.0
        phaseOutliers = 0
        sequence = 0
        lastLane = -1
        sameLaneStreak = 0
        pressedAt.fill(Long.MIN_VALUE)
    }

    fun resetScore() {
        resetTiming()
        score = 0
        combo = 0
        bestCombo = 0
        graded = 0
        earned = 0
    }

    val tempo: Int get() = if (period > 0) (60_000 / period).roundToInt() else 0

    fun snapshot() = RhythmHudSnapshot(
        score = score,
        combo = combo,
        maxCombo = bestCombo,
        accuracy = if (graded == 0) 100 else (earned.toFloat() / graded).roundToInt(),
        lastJudge = if (position < judgmentTime) judgment else "",
        judgeColor = judgmentColor,
        bpm = tempo,
        ready = nextBeat != null,
    )

    /**
     * Выбирает полосу (лад) динамически под реальный спектр и ритм текущей песни,
     * с уникальной сигнатурой для каждого трека (trackSeed).
     */
    private fun pickMusicalLane(
        trackSeed: Int,
        bass: Float,
        mid: Float,
        high: Float,
        kick: Float,
        snare: Float,
        vocal: Float,
        synth: Float,
        dominantPos01: Float,
    ): Int {
        val lanes = difficulty.lanes
        // Уникальный для каждой песни сдвиг и направление спектра
        val songShift = ((trackSeed ushr 3) and 0x7FFFFFFF) % lanes
        val invert = (trackSeed and 1) == 1
        val mixHash = ((trackSeed * 31 + sequence * 17 + (position / 120L).toInt() * 7) and 0x7FFFFFFF)

        // Определяем ведущий музыкальный элемент в этот момент песни
        val rawLane = when {
            kick > 0.55f && kick >= snare && bass > mid -> {
                // Бас-бочка -> левые / опорные дорожки (с уникальным сдвигом песни)
                (0 + (mixHash % 2)) % lanes
            }
            snare > 0.52f && snare > kick -> {
                // Снейр / хлопок -> правые или центрально-правые дорожки
                (lanes - 1 - (mixHash % 2)).coerceIn(0, lanes - 1)
            }
            vocal > 0.45f && vocal >= synth -> {
                // Вокал -> центральные дорожки с лёгким движением
                val center = lanes / 2
                (center + ((mixHash % 3) - 1)).coerceIn(0, lanes - 1)
            }
            synth > 0.42f || high > 0.48f -> {
                // Синтезатор / мелодия -> следит за доминирующей частотой в спектре
                (dominantPos01 * lanes).toInt().coerceIn(0, lanes - 1)
            }
            else -> {
                // Общий спектральный пик + музыкальный шаг
                val specLane = (dominantPos01 * lanes).toInt().coerceIn(0, lanes - 1)
                (specLane + (mixHash % 2)) % lanes
            }
        }

        var mapped = (rawLane + songShift) % lanes
        if (invert) mapped = (lanes - 1) - mapped

        // Не допускаем однообразного спама одной и той же кнопки > 2 раз подряд
        if (mapped == lastLane) {
            sameLaneStreak++
            if (sameLaneStreak >= 2) {
                val step = if ((mixHash and 1) == 0) 1 else lanes - 1
                mapped = (mapped + step) % lanes
                sameLaneStreak = 0
            }
        } else {
            sameLaneStreak = 0
        }
        lastLane = mapped
        return mapped
    }

    fun update(
        time: Long,
        playing: Boolean,
        onset: Boolean,
        tempoHint: Int,
        interactive: Boolean,
        trackSeed: Int = 0,
        bass: Float = 0f,
        mid: Float = 0f,
        high: Float = 0f,
        kick: Float = 0f,
        snare: Float = 0f,
        vocal: Float = 0f,
        synth: Float = 0f,
        dominantPos01: Float = 0.5f,
    ) {
        if (trackSeed != 0 && trackSeed != currentTrackSeed) {
            currentTrackSeed = trackSeed
            resetTiming()
        }
        if (time < position - 120L || time > position + 420L) {
            resetTiming()
            combo = 0
        }
        position = time
        if (!playing) return

        if (onset && (lastOnset == Long.MIN_VALUE || position - lastOnset >= 220L)) {
            observeBeat(position, tempoHint)
        }
        val start = sampleStart ?: position.also { sampleStart = it }
        if (nextBeat == null && tempoHint in 65..195 && position - start >= 700L) {
            period = 60_000.0 / tempoHint
            lastGridBeat = lastOnset.takeUnless { it == Long.MIN_VALUE } ?: start
            val steps = ((position + 650L - lastGridBeat) / period).toLong() + 1
            nextBeat = lastGridBeat + (period * steps).roundToLong()
        }
        if (tempoHint !in 65..195 && lastOnset != Long.MIN_VALUE && period > 0 && position - lastOnset > period * 6.0) {
            resetTiming()
            return
        }

        val energy = (bass * 0.45f + mid * 0.35f + high * 0.20f).coerceIn(0f, 1f)
        var beat = nextBeat
        while (beat != null && beat <= position + approachMs) {
            if (beat > position + 220L) {
                val lane = pickMusicalLane(trackSeed, bass, mid, high, kick, snare, vocal, synth, dominantPos01)
                notes += RhythmNote(beat, lane, fretColors[lane])

                // На высокой энергии / в сложных режимах добавляем синкопу в ритм песни
                val wantsSyncopation = when (difficulty) {
                    RhythmDifficulty.HARD -> period >= 360.0 && (energy > 0.48f || snare > 0.55f) && sequence % 3 == 2
                    RhythmDifficulty.NORMAL -> period >= 430.0 && energy > 0.62f && snare > 0.60f && sequence % 4 == 3
                    RhythmDifficulty.EASY -> false
                }
                if (interactive && wantsSyncopation) {
                    val extra = (lane + 1 + ((trackSeed + sequence) and 1)) % difficulty.lanes
                    notes += RhythmNote(beat + (period * 0.5).roundToLong(), extra, fretColors[extra])
                }
            }
            sequence++
            beat += period.roundToLong().coerceAtLeast(275L)
        }
        nextBeat = beat

        for (index in notes.lastIndex downTo 0) {
            val note = notes[index]
            val expired = if (interactive) position > note.time + difficulty.lateWindowMs else position >= note.time
            if (!expired) continue
            notes.removeAt(index)
            if (interactive) {
                graded++
                combo = 0
                showJudge("Мимо", missColor)
            }
            bursts += RhythmBurst(position, note.slot, if (interactive) missColor else note.color)
        }
        bursts.removeAll { position - it.at > 420L }
    }

    private fun observeBeat(time: Long, hint: Int) {
        val previous = lastOnset
        lastOnset = time
        if (period == 0.0 && hint in 65..195) period = 60_000.0 / hint
        if (previous != Long.MIN_VALUE) {
            val interval = time - previous
            if (interval in 220L..1_500L) {
                val normalized = when {
                    interval < 290L -> interval * 2
                    interval > 850L -> interval / 2
                    else -> interval
                }
                intervals.addLast(normalized)
                if (intervals.size > 5) intervals.removeFirst()
                if (period == 0.0 && intervals.size >= 2) {
                    period = intervals.sorted()[intervals.size / 2].toDouble()
                }
            }
        }
        if (period == 0.0) return
        if (nextBeat == null) {
            lastGridBeat = time
            nextBeat = time + (period.roundToLong() * 2).coerceAtLeast(720L)
            return
        }

        val gridSteps = ((time - lastGridBeat) / period).roundToInt()
        if (gridSteps < 1) return
        val predicted = lastGridBeat + (period * gridSteps).roundToLong()
        val error = time - predicted
        if (abs(error) > period * 0.27) {
            phaseOutliers++
            if (phaseOutliers >= 3) {
                if (hint !in 65..195) {
                    period = intervals.sorted().getOrNull(intervals.size / 2)?.toDouble() ?: period
                }
                lastGridBeat = time
                nextBeat = time + (period.roundToLong() * 2).coerceAtLeast(720L)
                notes.removeAll { it.time - time > 230L }
                phaseOutliers = 0
            }
            return
        }
        phaseOutliers = 0
        val phaseCorrection = (error * 0.38).roundToLong()
        period = (period + error * 0.10 / gridSteps).coerceIn(275.0, 925.0)
        lastGridBeat = predicted + phaseCorrection
        nextBeat = nextBeat?.plus(phaseCorrection)
        for (index in notes.indices) {
            val note = notes[index]
            if (note.time - time > 190L) notes[index] = note.copy(time = note.time + phaseCorrection)
        }
    }

    /**
     * Подсветка-подсказка «НАЖМИ СЕЙЧАС!» для нижней кнопки конкретного лада:
     * 0f = далеко, плавно нарастает до 1f точно в момент пересечения линии попадания.
     */
    fun laneTargetGlow(lane: Int): Float {
        val window = difficulty.windowMs.toFloat()
        val lateWindow = difficulty.lateWindowMs
        val leadIn = window * 1.65f
        var best = 0f
        for (note in notes) {
            if (note.slot != lane) continue
            val delta = note.time - position
            if (delta in -lateWindow..leadIn.toLong()) {
                val proximity = if (delta >= 0L) {
                    1f - (delta / leadIn).coerceIn(0f, 1f)
                } else {
                    1f - ((-delta) / lateWindow.toFloat()).coerceIn(0f, 1f)
                }
                // Яркий пик именно в окне попадания
                val boosted = if (abs(delta) <= window * 0.72f) max(proximity, 0.88f) else proximity * 0.75f
                if (boosted > best) best = boosted
            }
        }
        return best.coerceIn(0f, 1f)
    }

    /** Нижняя зона арены — полная сенсорная область для каждого лада (и полосок, и кругов). */
    fun tap(point: Offset, bounds: Size, time: Long) {
        if (bounds.minDimension < 1f || point.y < bounds.height * 0.62f) return
        val lane = (point.x / (bounds.width / difficulty.lanes)).toInt().coerceIn(0, difficulty.lanes - 1)
        position = time
        val lastPress = pressedAt[lane]
        if (lastPress != Long.MIN_VALUE && time - lastPress in 0..75L) return
        pressedAt[lane] = time
        if (nextBeat == null) return
        val note = notes.asSequence()
            .filter { it.slot == lane && difficulty.canHit(time - it.time) }
            .minByOrNull { abs(time - it.time - difficulty.lateGraceMs / 2) }
        if (note == null) {
            val wrongFret = notes.any { difficulty.canHit(time - it.time) }
            val label = if (wrongFret) "Другой лад" else "Вне ритма"
            combo = 0
            graded++
            showJudge(label, missColor)
            bursts += RhythmBurst(time, lane, missColor)
            return
        }
        val error = time - note.time
        notes.remove(note)
        graded++
        combo++
        bestCombo = maxOf(bestCombo, combo)
        val power = when {
            error in -60L..(60L + difficulty.lateGraceMs / 2) -> 100
            error in -110L..(110L + difficulty.lateGraceMs * 3 / 4) -> 75
            else -> 45
        }
        earned += power
        score += power * (1 + (combo - 1).div(8).coerceAtMost(4))
        val grade = when (power) {
            100 -> "Точно!"
            75 -> "В ритме"
            else -> if (error < 0) "Чуть раньше" else "Чуть позже"
        }
        val offset = if (error > 0) "+${error} мс" else "${error} мс"
        showJudge("$grade · $offset", note.color)
        bursts += RhythmBurst(time, note.slot, note.color)
    }

    fun fretPressure(lane: Int): Float {
        val last = pressedAt[lane]
        if (last == Long.MIN_VALUE) return 0f
        return (1f - (position - last) / 160f).coerceIn(0f, 1f)
    }

    fun clearTimingAfterSeek() {
        resetTiming()
        combo = 0
    }

    private fun showJudge(label: String, color: Color) {
        judgment = label
        judgmentColor = color
        judgmentTime = position + 570L
    }
}

private val sunset = Color(0xFFFFC264)
private val horizonPink = Color(0xFFFF4F9E)
private val neonBlue = Color(0xFF4DEBFF)
private val asphalt = Color(0xFF101223)
private val laneWhite = Color(0xFFFFF4EC)

// =========================================================================
// ИГРА «РИТМ» (подсветка нижних кнопок в момент нажатия + круги в полноэкране!)
// =========================================================================
internal fun DrawScope.drawRhythmArena(
    a: FrequencyAnalyzer,
    game: RhythmGame,
    interactive: Boolean,
    circularPads: Boolean = false,
) {
    if (size.minDimension < 1f) return
    val roadTop = size.height * if (circularPads) 0.24f else 0.34f
    val hitY = size.height * if (circularPads) 0.74f else 0.78f
    val count = game.difficulty.lanes
    val laneWidth = size.width / count
    val farStride = laneWidth * if (circularPads) 0.44f else 0.48f
    val pulse = maxOf(a.bassPulse, a.drumKick).coerceIn(0f, 1f)
    drawRetroHorizon(a, roadTop)

    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF150A2B), Color(0xFF0A0919)), roadTop, size.height),
        Offset(0f, roadTop),
        Size(size.width, size.height - roadTop),
    )

    fun lineX(edge: Float, depth: Float): Float {
        val spacing = farStride + (laneWidth - farStride) * depth
        return center.x + (edge - count * 0.5f) * spacing
    }

    fun roadY(depth: Float) = roadTop + (hitY - roadTop) * depth

    val bpm = game.tempo
    val phase = if (bpm > 0) (game.position % (60_000L / bpm)).toFloat() / (60_000L / bpm) else (a.phase * 0.22f) % 1f
    for (row in 0..8) {
        val t = (row + phase) / 9f
        val depth = t * t
        val y = roadTop + (size.height - roadTop) * depth
        drawLine(horizonPink.copy(alpha = 0.07f + depth * 0.26f), Offset(0f, y), Offset(size.width, y), 1f + depth)
    }

    // Дорожные полосы (подсвечиваются мягко, когда по этой полосе летит нота в зону нажатия)
    for (lane in 0 until count) {
        val color = fretColors[lane]
        val cue = if (interactive) game.laneTargetGlow(lane) else 0f
        val lanePath = Path().apply {
            moveTo(lineX(lane.toFloat(), 0f), roadTop)
            lineTo(lineX(lane + 1f, 0f), roadTop)
            lineTo(lineX(lane + 1f, 1f), hitY)
            lineTo(lineX(lane.toFloat(), 1f), hitY)
            close()
        }
        drawPath(
            lanePath,
            Brush.verticalGradient(
                listOf(Color(0xFF0B0D1D), lerp(asphalt, color, 0.20f + pulse * 0.08f + cue * 0.24f)),
                roadTop,
                hitY,
            ),
        )
        drawLine(
            color.copy(alpha = 0.62f + cue * 0.35f),
            Offset(lineX(lane.toFloat(), 0f), roadTop),
            Offset(lane * laneWidth, hitY),
            if (lane == 0) 2.4f else 1.5f,
        )
    }
    drawLine(
        fretColors[count - 1].copy(alpha = 0.85f),
        Offset(lineX(count.toFloat(), 0f), roadTop),
        Offset(size.width, hitY),
        2.4f,
    )

    for (row in 0..7) {
        val t = (row + phase) / 8f
        val depth = t * t
        val y = roadY(depth)
        drawLine(laneWhite.copy(alpha = 0.09f + depth * 0.42f), Offset(lineX(0f, depth), y), Offset(lineX(count.toFloat(), depth), y), 1f + 1.5f * depth)
    }

    // Линия попадания + светящиеся мишени на ней
    drawLine(neonBlue.copy(alpha = 0.20f + pulse * 0.16f), Offset(0f, hitY), Offset(size.width, hitY), 9f)
    drawLine(laneWhite.copy(alpha = 0.94f), Offset(0f, hitY), Offset(size.width, hitY), 2.2f)
    for (lane in 0 until count) {
        val cue = game.laneTargetGlow(lane)
        if (cue > 0.12f) {
            val lx = laneWidth * (lane + 0.5f)
            val col = fretColors[lane]
            drawLine(col.copy(alpha = cue * 0.85f), Offset(lx - laneWidth * 0.38f, hitY), Offset(lx + laneWidth * 0.38f, hitY), 6.5f, StrokeCap.Round)
            drawCircle(lerp(col, Color.White, 0.55f).copy(alpha = cue), 5f + cue * 5f, Offset(lx, hitY))
        }
    }

    // Летящие столбики-ноты в такт музыке
    for (note in game.notes.asReversed()) {
        val progress = (1f - (note.time - game.position) / approachMs.toFloat()).coerceIn(0f, 1f)
        val depth = progress * progress
        val x = lineX(note.slot + 0.5f, depth)
        val y = roadY(depth)
        val wide = laneWidth * (0.25f + depth * 0.48f)
        val tall = (size.height * (0.020f + depth * 0.044f)).coerceAtLeast(3f)
        val inHitZone = game.difficulty.canHit(game.position - note.time)
        val tint = if (note.time < game.position) note.color.copy(alpha = 0.84f) else note.color
        val shape = CornerRadius(tall * 0.36f)
        val p = Offset(x - wide / 2f, y - tall / 2f)
        drawRoundRect(tint.copy(alpha = if (inHitZone) 0.55f else 0.30f), p - Offset(4f, 4f), Size(wide + 8f, tall + 8f), shape)
        drawRoundRect(
            Brush.verticalGradient(listOf(lerp(tint, Color.White, if (inHitZone) 0.92f else 0.75f), tint, lerp(tint, asphalt, 0.35f)), p.y, p.y + tall),
            p,
            Size(wide, tall),
            shape,
        )
        drawRoundRect(Color.White.copy(alpha = 0.72f), Offset(p.x + wide * 0.14f, p.y + tall * 0.16f), Size(wide * 0.72f, tall * 0.24f), CornerRadius(tall * 0.12f))
    }

    // Нижние кнопки касания: КРУГИ в полноэкранном режиме, ПОЛОСКИ в компактном режиме!
    // ЯРКО ЗАГОРАЮТСЯ, когда нота входит в зону нажатия (cue)!
    for (lane in 0 until count) {
        val color = fretColors[lane]
        val press = game.fretPressure(lane)
        val cue = if (interactive) game.laneTargetGlow(lane) else 0f
        val glow = max(press, cue)

        if (circularPads) {
            val padCenter = Offset(laneWidth * (lane + 0.5f), hitY + (size.height - hitY) * 0.52f)
            val radius = minOf(laneWidth * 0.39f, (size.height - hitY) * 0.40f).coerceAtLeast(18f)

            // Внешний ореол «НАЖМИ!»
            if (glow > 0.08f) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(color.copy(alpha = glow * 0.58f), color.copy(alpha = glow * 0.14f), Color.Transparent),
                        padCenter,
                        radius * (1.42f + cue * 0.18f),
                    ),
                    radius * (1.42f + cue * 0.18f),
                    padCenter,
                )
            }
            // Внутренняя заливка круглой кнопки
            drawCircle(
                Brush.radialGradient(
                    listOf(
                        lerp(color, Color.White, glow * 0.55f).copy(alpha = 0.16f + glow * 0.76f),
                        color.copy(alpha = 0.08f + glow * 0.42f),
                    ),
                    padCenter,
                    radius,
                ),
                radius,
                padCenter,
            )
            // Чёткий неоновый обод
            drawCircle(
                lerp(color, Color.White, glow * 0.55f).copy(alpha = 0.65f + glow * 0.35f),
                radius,
                padCenter,
                style = Stroke(2.4f + glow * 2.8f),
            )
            // Сжимающееся тайминг-кольцо внутри круга, когда пора нажимать
            if (cue > 0.15f) {
                val innerRingR = radius * (1.0f - cue * 0.42f)
                drawCircle(Color.White.copy(alpha = cue * 0.85f), innerRingR, padCenter, style = Stroke(2.0f))
            }
            // Центральный маячок
            drawCircle(
                lerp(color, Color.White, glow * 0.82f),
                radius * (0.20f + glow * 0.18f),
                padCenter,
            )
        } else {
            val pad = Offset(laneWidth * (lane + 0.08f), hitY + size.height * 0.052f)
            val dim = Size(laneWidth * 0.84f, size.height * 0.125f)
            val shape = CornerRadius(dim.height * 0.34f)
            if (glow > 0.08f) {
                drawRoundRect(
                    color.copy(alpha = glow * 0.44f),
                    pad - Offset(4f, 4f),
                    Size(dim.width + 8f, dim.height + 8f),
                    CornerRadius(dim.height * 0.42f),
                )
            }
            drawRoundRect(
                Brush.verticalGradient(
                    listOf(
                        lerp(color, Color.White, glow * 0.45f).copy(alpha = 0.18f + glow * 0.72f),
                        color.copy(alpha = 0.08f + glow * 0.45f),
                    ),
                    pad.y,
                    pad.y + dim.height,
                ),
                pad,
                dim,
                shape,
            )
            drawRoundRect(
                lerp(color, Color.White, glow * 0.55f).copy(alpha = 0.70f + glow * 0.30f),
                pad,
                dim,
                shape,
                style = Stroke(2.0f + glow * 2.0f),
            )
            // Центральный маячок загорается ярко-белым в момент нажатия!
            drawCircle(
                lerp(color, Color.White, glow * 0.85f),
                dim.height * (0.14f + glow * 0.16f),
                pad + Offset(dim.width / 2f, dim.height / 2f),
            )
        }
    }

    // Искрящиеся вспышки попаданий
    for (burst in game.bursts) {
        val fade = (1f - (game.position - burst.at) / 420f).coerceIn(0f, 1f)
        val x = laneWidth * (burst.slot + 0.5f)
        val color = burst.color
        val ringR = laneWidth * (0.16f + (1f - fade) * 0.40f)
        drawCircle(color.copy(alpha = fade * 0.32f), ringR, Offset(x, hitY))
        drawCircle(lerp(color, Color.White, 0.55f).copy(alpha = fade * 0.88f), ringR, Offset(x, hitY), style = Stroke(2.4f * fade))
        drawLine(lerp(color, Color.White, 0.45f).copy(alpha = fade), Offset(x - laneWidth * 0.42f, hitY), Offset(x + laneWidth * 0.42f, hitY), 4.5f, StrokeCap.Round)
    }
}

// =========================================================================
// РИТМ-ДОРОГА · 80-е (MIRROR) — Ночное синтвейв-шоссе с едущими машинами!
// =========================================================================
internal fun DrawScope.drawRetroHighwayCars(a: FrequencyAnalyzer) {
    if (size.minDimension < 1f) return
    val w = size.width
    val h = size.height
    val horizonY = h * 0.45f
    val pulse = maxOf(a.bassPulse, a.drumKick).coerceIn(0f, 1f)
    val kick = a.drumKick.coerceIn(0f, 1f)
    val t = a.phase * 0.45f

    drawRetroHorizon(a, horizonY)

    // Пустошь и неоновая сетка 80-х по бокам дороги
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF1A0A33), Color(0xFF0A081A)), horizonY, h),
        Offset(0f, horizonY),
        Size(w, h - horizonY),
    )

    val roadTopHalfW = w * 0.055f
    val roadBotHalfW = w * 0.47f
    fun roadHalfW(depth: Float) = roadTopHalfW + (roadBotHalfW - roadTopHalfW) * depth
    fun roadY(depth: Float) = horizonY + (h - horizonY) * depth
    fun laneCenterX(laneOffset: Float, depth: Float) = center.x + laneOffset * roadHalfW(depth)

    // Бегущая сетка пустоши
    val gridPhase = (t * 1.6f) % 1f
    for (row in 0..9) {
        val frac = (row + gridPhase) / 10f
        val d = frac * frac
        val y = roadY(d)
        drawLine(horizonPink.copy(alpha = 0.08f + d * 0.32f), Offset(0f, y), Offset(w, y), 1f + d * 1.1f)
    }
    for (side in intArrayOf(-1, 1)) {
        for (ray in 1..4) {
            val topX = center.x + side * (roadTopHalfW + ray * w * 0.08f)
            val botX = center.x + side * (roadBotHalfW + ray * w * 0.24f)
            drawLine(horizonPink.copy(alpha = 0.18f), Offset(topX, horizonY), Offset(botX, h), 1.1f)
        }
    }

    // Силуэты пальм 80-х, проносящихся вдоль обочин шоссе
    for (pIdx in 0..4) {
        val raw = (t * 0.72f + pIdx * 0.20f) % 1f
        val d = raw * raw
        if (d < 0.03f) continue
        val py = roadY(d)
        val scale = (0.18f + d * 1.25f) * (size.minDimension / 270f)
        for (side in intArrayOf(-1, 1)) {
            val px = center.x + side * (roadHalfW(d) + 26f * scale + (pIdx % 2) * 14f * scale)
            drawPalmSilhouette(px, py, scale, flip = side > 0)
        }
    }

    // Полотно 3-полосного ночного шоссе с влажным отражением заката
    val roadPath = Path().apply {
        moveTo(center.x - roadTopHalfW, horizonY)
        lineTo(center.x + roadTopHalfW, horizonY)
        lineTo(center.x + roadBotHalfW, h)
        lineTo(center.x - roadBotHalfW, h)
        close()
    }
    drawPath(
        roadPath,
        Brush.verticalGradient(listOf(Color(0xFF17122B), Color(0xFF0E1021), Color(0xFF090B17)), horizonY, h),
    )
    // Закатный отблеск на асфальте
    val sheenPath = Path().apply {
        moveTo(center.x - roadTopHalfW * 0.55f, horizonY)
        lineTo(center.x + roadTopHalfW * 0.55f, horizonY)
        lineTo(center.x + roadBotHalfW * 0.28f, h)
        lineTo(center.x - roadBotHalfW * 0.28f, h)
        close()
    }
    drawPath(
        sheenPath,
        Brush.verticalGradient(
            listOf(horizonPink.copy(alpha = 0.26f + pulse * 0.14f), sunset.copy(alpha = 0.08f), Color.Transparent),
            horizonY,
            h * 0.92f,
        ),
    )

    // Неоновые боковые отбойники дороги
    for (side in intArrayOf(-1, 1)) {
        val sx0 = center.x + side * roadTopHalfW
        val sx1 = center.x + side * roadBotHalfW
        drawLine(neonBlue.copy(alpha = 0.35f + pulse * 0.25f), Offset(sx0, horizonY), Offset(sx1, h), 6f)
        drawLine(lerp(neonBlue, Color.White, 0.55f), Offset(sx0, horizonY), Offset(sx1, h), 2.0f)
    }

    // Пунктирные разделители 3 полос
    val dashPhase = (t * 2.2f) % 1f
    for (div in floatArrayOf(-0.33f, 0.33f)) {
        for (seg in 0..7) {
            val f0 = (seg + dashPhase) / 8f
            val f1 = ((seg + dashPhase + 0.45f) / 8f).coerceAtMost(1f)
            val d0 = f0 * f0
            val d1 = f1 * f1
            val x0 = laneCenterX(div, d0)
            val y0 = roadY(d0)
            val x1 = laneCenterX(div, d1)
            val y1 = roadY(d1)
            drawLine(
                sunset.copy(alpha = (0.18f + d1 * 0.65f).coerceIn(0f, 0.9f)),
                Offset(x0, y0),
                Offset(x1, y1),
                1.0f + d1 * 2.6f,
                StrokeCap.Round,
            )
        }
    }

    // ---- ПОПУТНЫЕ И ВСТРЕЧНЫЕ МАШИНЫ НА ВСЕХ 3 ПОЛОСАХ (сортировка от дальних к ближним) ----
    val sortedTraffic = a.trafficCars.sortedBy { it.progress }
    for (car in sortedTraffic) {
        val raw = car.progress
        val d = raw * raw
        if (d < 0.032f || d > 0.96f) continue
        val laneOffset = car.lane * 0.66f
        val cx = laneCenterX(laneOffset, d)
        val cy = roadY(d)
        val carW = (18f + d * 94f) * (size.minDimension / 270f)
        if (car.oncoming) {
            drawOncomingCar(cx, cy, carW, pulse)
        } else {
            drawPassingTailCar(cx, cy, carW, pulse, car.variant)
        }
    }

    // ---- ГЛАВНЫЙ СПОРТКАР 80-Х (уворачивается от машин с креном, дрифт-следами и поворотником!) ----
    val heroDepth = 0.78f
    val heroX = laneCenterX(a.heroLanePos * 0.64f, heroDepth)
    val heroY = h * 0.81f + sin(a.phase * 5.2f) * 1.2f - kick * 2.8f
    val heroScale = (size.minDimension / 270f).coerceIn(0.65f, 2.6f)
    val steerVel = a.heroLaneVel
    val steerTilt = (steerVel * 3.8f).coerceIn(-11f, 11f)

    // Неоновые следы дрифта из-под задних колёс при резком перестроении!
    if (abs(steerVel) > 0.30f) {
        val driftAlpha = ((abs(steerVel) - 0.25f) * 0.42f).coerceIn(0f, 0.75f)
        val trailCol = if (steerVel < 0f) neonBlue else horizonPink
        for (side in intArrayOf(-1, 1)) {
            val tx = heroX + side * 40f * heroScale
            val ty = heroY + 13f * heroScale
            val backX = tx - steerVel * 28f * heroScale
            val backY = h + 8f
            drawLine(
                Brush.verticalGradient(listOf(trailCol.copy(alpha = driftAlpha), Color.Transparent), ty, backY),
                Offset(tx, ty),
                Offset(backX, backY),
                5.5f * heroScale,
                StrokeCap.Round,
            )
        }
    }

    translate(heroX, heroY) {
        rotate(steerTilt, Offset(0f, 4f * heroScale)) {
            drawHeroSynthCar(heroScale, pulse, kick, a.phase, steerVel)
        }
    }
}

private fun DrawScope.drawPalmSilhouette(x: Float, y: Float, s: Float, flip: Boolean) {
    val dir = if (flip) 1f else -1f
    val trunkTop = Offset(x + dir * 7f * s, y - 38f * s)
    val trunk = Path().apply {
        moveTo(x - 2.2f * s, y)
        quadraticTo(x + dir * 2f * s, y - 20f * s, trunkTop.x, trunkTop.y)
        lineTo(trunkTop.x + 2.5f * s, trunkTop.y)
        quadraticTo(x + dir * 4.5f * s, y - 20f * s, x + 2.2f * s, y)
        close()
    }
    drawPath(trunk, Color(0xFF140A26))
    for (frond in -2..2) {
        val ang = frond * 0.45f
        val fx = trunkTop.x + cos(ang - 0.5f) * 20f * s * (if (frond >= 0) 1f else -1f)
        val fy = trunkTop.y + 6f * s + abs(frond) * 4f * s
        val leaf = Path().apply {
            moveTo(trunkTop.x, trunkTop.y)
            quadraticTo((trunkTop.x + fx) * 0.5f, trunkTop.y - 7f * s, fx, fy)
        }
        drawPath(leaf, Color(0xFF140A26), style = Stroke(2.4f * s, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawOncomingCar(cx: Float, cy: Float, w: Float, pulse: Float) {
    val h = w * 0.42f
    // Световые конусы фар на асфальте
    for (side in floatArrayOf(-0.34f, 0.34f)) {
        val lx = cx + side * w
        val ly = cy - h * 0.36f
        val beam = Path().apply {
            moveTo(lx - w * 0.08f, ly)
            lineTo(lx + w * 0.08f, ly)
            lineTo(lx + w * 0.28f, cy + h * 1.45f)
            lineTo(lx - w * 0.28f, cy + h * 1.45f)
            close()
        }
        drawPath(beam, Brush.verticalGradient(listOf(neonBlue.copy(alpha = 0.24f + pulse * 0.14f), Color.Transparent), ly, cy + h * 1.45f))
    }
    // Тень и низкий силуэт встречного купе
    drawOval(Color.Black.copy(alpha = 0.55f), Offset(cx - w * 0.54f, cy - h * 0.12f), Size(w * 1.08f, h * 0.32f))
    val body = Path().apply {
        moveTo(cx - w * 0.50f, cy)
        lineTo(cx - w * 0.46f, cy - h * 0.58f)
        lineTo(cx - w * 0.30f, cy - h)
        lineTo(cx + w * 0.30f, cy - h)
        lineTo(cx + w * 0.46f, cy - h * 0.58f)
        lineTo(cx + w * 0.50f, cy)
        close()
    }
    drawPath(body, Color(0xFF161C34))
    drawPath(body, neonBlue.copy(alpha = 0.55f), style = Stroke(1.2f))
    // Лобовое стекло
    val glass = Path().apply {
        moveTo(cx - w * 0.34f, cy - h * 0.58f)
        lineTo(cx - w * 0.24f, cy - h * 0.90f)
        lineTo(cx + w * 0.24f, cy - h * 0.90f)
        lineTo(cx + w * 0.34f, cy - h * 0.58f)
        close()
    }
    drawPath(glass, Color(0xFF2B2252))
    // Яркие двойные фары
    for (side in floatArrayOf(-0.34f, 0.34f)) {
        val lx = cx + side * w
        val ly = cy - h * 0.36f
        drawCircle(neonBlue.copy(alpha = 0.45f), w * 0.13f, Offset(lx, ly))
        drawRoundRect(Color.White, Offset(lx - w * 0.08f, ly - h * 0.10f), Size(w * 0.16f, h * 0.20f), CornerRadius(2f))
    }
}

private fun DrawScope.drawPassingTailCar(cx: Float, cy: Float, w: Float, pulse: Float, variant: Int = 0) {
    val h = w * 0.44f
    val trimCol = when (variant % 3) {
        0 -> horizonPink
        1 -> neonBlue
        else -> sunset
    }
    val bodyCol = when (variant % 3) {
        0 -> Color(0xFF1D1633)
        1 -> Color(0xFF142238)
        else -> Color(0xFF28192A)
    }
    // Красный отблеск на асфальте
    drawOval(horizonPink.copy(alpha = 0.22f + pulse * 0.16f), Offset(cx - w * 0.52f, cy - h * 0.10f), Size(w * 1.04f, h * 0.42f))
    val body = Path().apply {
        moveTo(cx - w * 0.50f, cy)
        lineTo(cx - w * 0.47f, cy - h * 0.62f)
        lineTo(cx - w * 0.30f, cy - h)
        lineTo(cx + w * 0.30f, cy - h)
        lineTo(cx + w * 0.47f, cy - h * 0.62f)
        lineTo(cx + w * 0.50f, cy)
        close()
    }
    drawPath(body, bodyCol)
    drawPath(body, trimCol.copy(alpha = 0.72f), style = Stroke(1.3f))
    // Неоновая задняя полоса стоп-сигналов
    drawRoundRect(Color(0xFFFF2E63).copy(alpha = 0.45f), Offset(cx - w * 0.44f, cy - h * 0.50f), Size(w * 0.88f, h * 0.24f), CornerRadius(3f))
    drawRoundRect(Color(0xFFFF6B8B), Offset(cx - w * 0.40f, cy - h * 0.44f), Size(w * 0.80f, h * 0.12f), CornerRadius(2f))
}

private fun DrawScope.drawHeroSynthCar(s: Float, pulse: Float, kick: Float, phase: Float, steerVel: Float = 0f) {
    // Неоновая подсветка днища (underglow) и тень на мокром асфальте
    drawOval(
        Brush.radialGradient(
            listOf(horizonPink.copy(alpha = 0.38f + pulse * 0.26f), neonBlue.copy(alpha = 0.14f), Color.Transparent),
            Offset(0f, 16f * s),
            76f * s,
        ),
        Offset(-76f * s, 0f),
        Size(152f * s, 32f * s),
    )
    drawOval(Color.Black.copy(alpha = 0.72f), Offset(-56f * s, 7f * s), Size(112f * s, 16f * s))

    // Широкие задние спортивные колёса
    for (side in intArrayOf(-1, 1)) {
        val wx = side * 40f * s
        drawRoundRect(Color(0xFF0A0D16), Offset(wx - 11f * s, -4f * s), Size(22f * s, 21f * s), CornerRadius(4f * s))
        drawRoundRect(Color(0xFF28324B), Offset(wx - 9f * s, -2f * s), Size(18f * s, 16f * s), CornerRadius(3f * s), style = Stroke(1.1f * s))
    }

    // Нижний диффузор и двойной выхлоп с неоновым нитро-пламенем на басах!
    drawRoundRect(Color(0xFF0E1220), Offset(-42f * s, 4f * s), Size(84f * s, 10f * s), CornerRadius(2.5f * s))
    for (side in intArrayOf(-1, 1)) {
        val ex = side * 24f * s
        val ey = 10f * s
        drawCircle(Color(0xFF475569), 3.6f * s, Offset(ex, ey))
        drawCircle(Color(0xFF050811), 2.3f * s, Offset(ex, ey))
        if (pulse > 0.22f || kick > 0.15f) {
            val flameR = (4.5f + pulse * 6.5f + kick * 5f + sin(phase * 18f) * 1.2f) * s
            drawCircle(
                Brush.radialGradient(listOf(Color.White, neonBlue, Color(0xFF8B5CF6).copy(alpha = 0.5f), Color.Transparent), Offset(ex, ey), flameR),
                flameR,
                Offset(ex, ey),
            )
        }
    }

    // Широкий клиновидный кузов спорткара 80-х
    val body = Path().apply {
        moveTo(-55f * s, 7f * s)
        lineTo(-52f * s, -15f * s)
        lineTo(-37f * s, -21f * s)
        lineTo(-27f * s, -38f * s)
        lineTo(27f * s, -38f * s)
        lineTo(37f * s, -21f * s)
        lineTo(52f * s, -15f * s)
        lineTo(55f * s, 7f * s)
        close()
    }
    drawPath(
        body,
        Brush.verticalGradient(
            listOf(Color(0xFF3E4870), Color(0xFF1F2640), Color(0xFF12162A)),
            -38f * s,
            7f * s,
        ),
    )
    // Неоновый закатный отблеск по крыше и крыльям
    drawLine(sunset.copy(alpha = 0.78f), Offset(-25f * s, -37.5f * s), Offset(25f * s, -37.5f * s), 2.0f * s, StrokeCap.Round)
    drawPath(body, neonBlue.copy(alpha = 0.55f + pulse * 0.30f), style = Stroke(1.5f * s, join = StrokeJoin.Round))

    // Заднее стекло с культовыми жалюзи 80-х (DeLorean / Countach louvers)
    val glass = Path().apply {
        moveTo(-24f * s, -35f * s)
        lineTo(24f * s, -35f * s)
        lineTo(33f * s, -20f * s)
        lineTo(-33f * s, -20f * s)
        close()
    }
    drawPath(glass, Brush.verticalGradient(listOf(Color(0xFF3B1A54), Color(0xFF15122B)), -35f * s, -20f * s))
    for (slat in 1..4) {
        val frac = slat / 5f
        val sy = -35f * s + frac * 15f * s
        val half = (24f + frac * 9f) * s
        drawLine(Color(0xFF0A0C18), Offset(-half, sy), Offset(half, sy), 1.6f * s)
    }

    // Задний спортивный спойлер
    drawLine(Color(0xFF101524), Offset(-36f * s, -20f * s), Offset(-38f * s, -27f * s), 3.0f * s)
    drawLine(Color(0xFF101524), Offset(36f * s, -20f * s), Offset(38f * s, -27f * s), 3.0f * s)
    drawRoundRect(Color(0xFF283252), Offset(-48f * s, -29.5f * s), Size(96f * s, 4.2f * s), CornerRadius(2f * s))
    drawLine(horizonPink.copy(alpha = 0.85f), Offset(-47f * s, -29f * s), Offset(47f * s, -29f * s), 1.3f * s)

    // Световая решётка задних фонарей во всю ширину + яркие стоп-сигналы
    drawRoundRect(Color(0xFF110A1A), Offset(-48f * s, -13f * s), Size(96f * s, 11f * s), CornerRadius(2.5f * s))
    val glowAlpha = (0.45f + pulse * 0.35f + kick * 0.25f).coerceIn(0f, 1f)
    for (side in intArrayOf(-1, 1)) {
        val lx = if (side < 0) -45f * s else 17f * s
        val lw = 28f * s
        drawRoundRect(Color(0xFFFF265C).copy(alpha = glowAlpha * 0.55f), Offset(lx - 3f * s, -14.5f * s), Size(lw + 6f * s, 14f * s), CornerRadius(4f * s))
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFFFF3366), Color(0xFFFFB088), Color(0xFFFF3366)), lx, lx + lw),
            Offset(lx, -11.2f * s),
            Size(lw, 7.2f * s),
            CornerRadius(2f * s),
        )
        // Мигающий янтарный поворотник в сторону перестроения
        val turningThisSide = (side < 0 && steerVel < -0.35f) || (side > 0 && steerVel > 0.35f)
        if (turningThisSide && sin(phase * 14f) > -0.1f) {
            val bx = if (side < 0) -46f * s else 38f * s
            drawCircle(Color(0xFFFFC857).copy(alpha = 0.55f), 8.5f * s, Offset(bx + 4f * s, -7.5f * s))
            drawRoundRect(Color(0xFFFFE57F), Offset(bx, -11f * s), Size(8f * s, 7f * s), CornerRadius(2f * s))
        }
    }
    // Центральная неоновая табличка номера
    drawRoundRect(Color(0xFF0A1424), Offset(-11f * s, -11f * s), Size(22f * s, 7.5f * s), CornerRadius(1.5f * s))
    drawRoundRect(neonBlue.copy(alpha = 0.85f), Offset(-11f * s, -11f * s), Size(22f * s, 7.5f * s), CornerRadius(1.5f * s), style = Stroke(1.1f * s))
}

private fun DrawScope.drawRetroHorizon(a: FrequencyAnalyzer, y: Float) {
    val w = size.width
    val pulse = a.bassPulse.coerceIn(0f, 1f)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0A0620), Color(0xFF2F0F42), Color(0xFF5A164E), Color(0xFF170D2C)), 0f, y))
    for (star in 0..33) {
        val sx = ((star * 197 + star * star * 31 + 17) % 283) / 283f * w
        val sy = ((star * 109 + star * star * 43 + 11) % 141) / 141f * y * 0.84f
        val tw = 0.25f + 0.55f * (0.5f + 0.5f * sin(a.phase * 1.8f + star))
        drawCircle(laneWhite.copy(alpha = tw), if (star % 6 == 0) 1.8f else 1.0f, Offset(sx, sy))
    }
    val r = minOf(w * 0.20f, y * 0.72f)
    val sun = Offset(center.x, y - r * 0.34f)
    val glow = r * (1.75f + 0.24f * pulse)
    drawCircle(
        Brush.radialGradient(listOf(horizonPink.copy(alpha = 0.48f + pulse * 0.20f), Color(0xFFFF8A4C).copy(alpha = 0.16f), Color.Transparent), sun, glow),
        glow,
        sun,
    )
    clipRect(bottom = y) {
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFE57F), sunset, horizonPink), sun.y - r, sun.y + r), r, sun)
        for (line in 0..5) {
            val stripeY = sun.y - r * 0.08f + line * r * 0.14f
            val z = (stripeY - sun.y) / r
            val width = r * kotlin.math.sqrt((1f - z * z).coerceAtLeast(0f))
            drawRect(Color(0xFF33103D), Offset(sun.x - width, stripeY), Size(width * 2f, 1.2f + line * r * 0.022f))
        }
    }
    // Слоистые неоновые горы по краям
    for (side in intArrayOf(-1, 1)) {
        val mountains = Path().apply {
            moveTo(center.x + side * w * 0.12f, y)
            lineTo(center.x + side * w * 0.24f, y * 0.72f)
            lineTo(center.x + side * w * 0.31f, y * 0.84f)
            lineTo(center.x + side * w * 0.41f, y * 0.52f)
            lineTo(center.x + side * w * 0.48f, y * 0.74f)
            lineTo(center.x + side * w * 0.52f, y)
            close()
        }
        drawPath(mountains, Brush.verticalGradient(listOf(Color(0xFF2B1345), Color(0xFF150B29)), y * 0.5f, y))
        drawPath(mountains, horizonPink.copy(alpha = 0.62f + pulse * 0.32f), style = Stroke(1.6f))
    }
    drawLine(horizonPink.copy(alpha = 0.65f + pulse * 0.25f), Offset(0f, y), Offset(w, y), 6f)
    drawLine(Color(0xFFFFE5A3), Offset(0f, y), Offset(w, y), 1.6f)
}
