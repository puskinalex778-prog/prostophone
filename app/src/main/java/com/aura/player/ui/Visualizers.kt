package com.aura.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.media3.common.Player
import com.aura.player.playback.AudioEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class VisualizerType(val title: String) {
    BARS("Спектр"),
    PARTY("Пульсар"),
    LEDS_62("LED-спектр"),
    PIXELS("Пиксельная панель"),
    WAVE("Осциллограф"),
    RADIAL("Неоновое кольцо"),
    LED_VU("Неоновые VU"),
    PARTICLES("Полярное сияние"),
    MIRROR("Ритм-дорога · 80-е"),
    BAND("Рок-группа · концерт"),
    BAND_ARCADE("Поп-группа"),
    RHYTHM("Лады"),
    RUNNER("Кот в городе");

    fun next(): VisualizerType {
        val variants = selectable
        val idx = variants.indexOf(this)
        return if (idx < 0) variants.first() else variants[(idx + 1) % variants.size]
    }

    companion object {
        val selectable: List<VisualizerType> = entries.filter { it != RHYTHM }
        fun fromName(name: String): VisualizerType = selectable.firstOrNull { it.name == name } ?: BARS
    }
}

/**
 * Единая сдержанная цветовая иерархия для всех визуализаций:
 * глубокий базовый цвет -> основной тон -> бирюзовый/светлый акцент -> редкий почти белый пик.
 */
internal class VizPalette(accent: Color, accent2: Color) {
    val bgDeep = Color(0xFF060911)
    val deep: Color
    val mid: Color
    val bright: Color
    val peak: Color

    init {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(accent.toArgb(), hsv)
        if (hsv[1] < 0.08f) {
            // Монохромная тема
            deep = Color(0xFF334155)
            mid = Color(0xFF94A3B8)
            bright = Color(0xFFCBD5E1)
            peak = Color(0xFFF8FAFC)
        } else {
            val baseHue = hsv[0]
            val deepHue = if (baseHue in 190f..265f) (baseHue + 8f) % 360f else baseHue
            val brightHue = (baseHue - 24f + 360f) % 360f
            deep = Color.hsv(deepHue, hsv[1].coerceAtLeast(0.84f), 0.66f)
            mid = lerp(accent, accent2, 0.35f)
            bright = Color.hsv(brightHue, (hsv[1] * 0.92f).coerceIn(0.68f, 0.92f), 0.96f)
            peak = lerp(bright, Color.White, 0.85f)
        }
    }

    /** Цвет по частотной оси: 0 = бас (глубокий), 0.5 = середина, 1 = верх (светлый/бирюзовый). */
    fun freq(pos01: Float): Color {
        val t = pos01.coerceIn(0f, 1f)
        return if (t < 0.48f) lerp(deep, mid, t / 0.48f) else lerp(mid, bright, (t - 0.48f) / 0.52f)
    }

    /** Цвет по амплитуде с редким почти белым акцентом на самых пиках. */
    fun amp(level01: Float): Color {
        val t = level01.coerceIn(0f, 1f)
        return when {
            t < 0.48f -> lerp(deep, mid, t / 0.48f)
            t < 0.86f -> lerp(mid, bright, (t - 0.48f) / 0.38f)
            else -> lerp(bright, peak, (t - 0.86f) / 0.14f)
        }
    }
}

internal class FrequencyAnalyzer(val bands: Int) {
    private val n = 1024
    private val buf = FloatArray(n)
    private val re = FloatArray(n)
    private val im = FloatArray(n)
    private val window = FloatArray(n) { (0.5f - 0.5f * cos(2 * PI * it / (n - 1))).toFloat() }
    private val rawLevels = FloatArray(bands)

    val levels = FloatArray(bands)
    val peaks = FloatArray(bands)
    private val peakHold = FloatArray(bands)
    private val peakVel = FloatArray(bands)

    // Точная 24-полосная матрица для LED-деки (24x12)
    val bands24 = 24
    private val raw24 = FloatArray(bands24)
    val levels24 = FloatArray(bands24)
    val peaks24 = FloatArray(bands24)
    private val peakHold24 = FloatArray(bands24)
    private val peakVel24 = FloatArray(bands24)
    val sparkMatrix = FloatArray(bands24 * 12)

    // 62 светодиода с аналоговым послесвечением
    val leds62 = FloatArray(62)
    val ledAfterglow62 = FloatArray(62)

    // Снимок PCM для осциллографа.
    val streamLen = 132
    val streamMain = FloatArray(streamLen)

    // Переиспользуемые Path для отрисовки без лишних аллокаций
    val pathMain = Path()
    val pathFill = Path()


    var bass = 0f
    var mid = 0f
    var high = 0f
    var energy = 0f
    var runnerSeconds = 0f
        private set
    var phase = 0f
    var bassHit = 0f
    var bassPulse = 0f

    // Состояние 3-полосного трафика и уклонения спорткара 80-х (VisualizerType.MIRROR)
    internal class TrafficCar(
        var lane: Int, // -1 = левая, 0 = центр, 1 = правая
        var progress: Float,
        var speed: Float,
        var oncoming: Boolean,
        var variant: Int,
    )
    internal val trafficCars = arrayOf(
        TrafficCar(-1, 0.15f, 0.42f, oncoming = true, variant = 0),
        TrafficCar(0, 0.48f, 0.28f, oncoming = false, variant = 1),
        TrafficCar(1, 0.78f, 0.25f, oncoming = false, variant = 2),
        TrafficCar(0, 0.02f, 0.31f, oncoming = false, variant = 0),
    )
    var heroLanePos = 0f
        private set
    var heroLaneVel = 0f
        private set
    var heroTargetLane = 0
        private set
    private var highwaySeed = 7
    private var highwayIdleTimer = 0f

    // Частотные огибающие и транзиенты для ударных, вокала и клавиш.
    var drumsLevel = 0f
    var drumKick = 0f
    var drumSnare = 0f
    var drumLeftStick = 0f
    var drumRightStick = 0f
    private var drumSideToggle = false
    var vocalLevel = 0f
    var vocalMouth = 0f
    var synthLevel = 0f
    var synthHit = 0f
    var synthPhase = 0f
    var rhythmOnset = false
        private set
    private var prevKickRaw = 0f
    private var prevSnareRaw = 0f
    private var prevSynthRaw = 0f

    // Живой медианный детектор темпа (BPM) по ударам баса
    private val bpmIntervals = FloatArray(8)
    private var bpmCount = 0
    private var bpmIdx = 0
    private var lastBeatNs = 0L
    private var smoothBpm = 0f

    private var agcPeak = 0.55f
    private var agc24 = 0.55f
    private var bassAvg = 0f
    private var prevTimeNs = 0L
    private val sparkRnd = Random(1337)

    private var sampleRate = 44100
    private var edges = buildEdges(bands)
    private var edges24 = buildEdges(bands24)

    private fun buildEdges(count: Int) = IntArray(count + 1) { i ->
        val fMin = 38.0
        val fMax = 15500.0
        val f = fMin * (fMax / fMin).pow(i / count.toDouble())
        (f / sampleRate * n).toInt().coerceIn(1, n / 2 - 1)
    }

    var vuL = 0f
        private set
    var vuR = 0f
        private set

    fun update(active: Boolean, frameNs: Long, type: VisualizerType) {
        val rate = AudioEngine.fx.liveSampleRate
        if (rate != sampleRate) {
            sampleRate = rate
            edges = buildEdges(bands)
            edges24 = buildEdges(bands24)
        }
        val dt = if (prevTimeNs == 0L) 0.016f else ((frameNs - prevTimeNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
        prevTimeNs = frameNs
        if (active && type == VisualizerType.RUNNER) runnerSeconds += dt

        var rms = 0f
        if (active) {
            AudioEngine.fx.snapshot(buf, AudioEngine.effectiveVizDelayMs())
            var sumSq = 0f
            for (i in 0 until n) {
                val s = buf[i]
                sumSq += s * s
                re[i] = s * window[i]
                im[i] = 0f
            }
            rms = kotlin.math.sqrt(sumSq / n)
            fft(re, im)
        }

        // Шумовой порог + реальная динамика громкости: в тишине колонки опускаются в 0, на пиках сохраняется запас
        val rmsGate = ((rms - 0.004f) * 8.5f).coerceIn(0f, 1f)
        val loudnessScale = if (active && rms > 0.004f) rmsGate.pow(0.52f) else 0f

        var rawMax = 0f
        for (b in 0 until bands) {
            var raw = 0f
            if (active && loudnessScale > 0.01f) {
                val a = edges[b]
                val e = max(edges[b + 1], a + 1)
                var peak = 0f
                for (k in a until e) peak = max(peak, hypot(re[k], im[k]))
                val db = 20f * ln(peak + 1e-6f) / ln(10f)
                val tilt = (b.toFloat() / bands) * 6.0f
                raw = ((db + 12f + tilt) / 42f).coerceIn(0f, 1f)
            }
            rawLevels[b] = raw
            if (raw > rawMax) rawMax = raw
        }
        agcPeak = max(rawMax, agcPeak * exp(-dt * 0.45f)).coerceAtLeast(0.42f)

        if (type == VisualizerType.LED_VU) {
            val release = exp(-dt * 8f)
            vuL = max(if (active) AudioEngine.fx.vizPeakLeft else 0f, vuL * release)
            vuR = max(if (active) AudioEngine.fx.vizPeakRight else 0f, vuR * release)
            var rawMax24 = 0f
            for (b in 0 until bands24) {
                var raw = 0f
                if (active && loudnessScale > 0.01f) {
                    val a = edges24[b]
                    val e = max(edges24[b + 1], a + 1)
                    var peak = 0f
                    for (k in a until e) peak = max(peak, hypot(re[k], im[k]))
                    val db = 20f * ln(peak + 1e-6f) / ln(10f)
                    val tilt = (b.toFloat() / bands24) * 6.0f
                    raw = ((db + 12f + tilt) / 42f).coerceIn(0f, 1f)
                }
                raw24[b] = raw
                if (raw > rawMax24) rawMax24 = raw
            }
            agc24 = max(rawMax24, agc24 * exp(-dt * 0.45f)).coerceAtLeast(0.42f)

        }

        val atkFactor = 1f - exp(-dt * 36f)
        val decFactor = 1f - exp(-dt * 14.5f)

        var bSum = 0f
        var mSum = 0f
        var hSum = 0f
        val bEnd = (bands * 0.22f).toInt().coerceAtLeast(1)
        val mEnd = (bands * 0.65f).toInt().coerceAtLeast(bEnd + 1)

        for (b in 0 until bands) {
            val norm = if (active) {
                val x = ((rawLevels[b] / agcPeak).coerceIn(0f, 1f)).pow(1.32f) * loudnessScale
                softCap(x * 1.12f)
            } else 0f

            val cur = if (norm > levels[b]) {
                levels[b] + (norm - levels[b]) * atkFactor
            } else {
                levels[b] + (norm - levels[b]) * decFactor
            }
            levels[b] = cur

            // Баллистика пиков с коротким зависанием и быстрым плавным падением
            if (cur >= peaks[b]) {
                peaks[b] = cur
                peakHold[b] = 0.08f
                peakVel[b] = 0f
            } else if (peakHold[b] > 0f) {
                peakHold[b] = (peakHold[b] - dt).coerceAtLeast(0f)
            } else {
                peakVel[b] += dt * 3.4f
                peaks[b] = (peaks[b] - peakVel[b] * dt).coerceAtLeast(cur)
            }

            when {
                b < bEnd -> bSum += cur
                b < mEnd -> mSum += cur
                else -> hSum += cur
            }
        }

        // Обновление 24 полос и матрицы искр для LED-деки
        if (type == VisualizerType.LED_VU) {
            for (b in 0 until bands24) {
                val norm = if (active) {
                    val x = ((raw24[b] / agc24).coerceIn(0f, 1f)).pow(1.28f) * loudnessScale
                    softCap(x * 1.15f)
                } else 0f
                levels24[b] = if (norm > levels24[b]) {
                    levels24[b] + (norm - levels24[b]) * atkFactor
                } else {
                    levels24[b] + (norm - levels24[b]) * decFactor
                }
                val lvl = levels24[b]
                if (lvl >= peaks24[b]) {
                    peaks24[b] = lvl
                    peakHold24[b] = 0.08f
                    peakVel24[b] = 0f
                } else if (peakHold24[b] > 0f) {
                    peakHold24[b] = (peakHold24[b] - dt).coerceAtLeast(0f)
                } else {
                    peakVel24[b] += dt * 3.2f
                    peaks24[b] = (peaks24[b] - peakVel24[b] * dt).coerceAtLeast(lvl)
                }

                // Плавное затухание и зажигание искр в этой частотной полосе
                val sparkDecay = exp(-dt * 5.8f)
                for (r in 0 until 12) {
                    val idx = b * 12 + r
                    sparkMatrix[idx] *= sparkDecay
                }
                if (active && lvl > 0.09f) {
                    val maxRow = (lvl * 11.5f).toInt().coerceIn(0, 11)
                    if (sparkRnd.nextFloat() < lvl * 0.72f + (if (b < 8) bassHit * 0.35f else 0f)) {
                        val row = sparkRnd.nextInt(maxRow + 1)
                        sparkMatrix[b * 12 + row] = (0.65f + lvl * 0.35f).coerceIn(0f, 1f)
                    }
                    if (peaks24[b] > 0.32f && sparkRnd.nextFloat() < 0.22f) {
                        val pRow = (peaks24[b] * 11f).toInt().coerceIn(0, 11)
                        sparkMatrix[b * 12 + pRow] = 1f
                    }
                }
            }
        }

        bass = bSum / bEnd
        mid = mSum / (mEnd - bEnd)
        high = hSum / max(1, bands - mEnd)
        energy = (bass * 0.50f + mid * 0.35f + high * 0.15f).coerceIn(0f, 1f)

        // Детектор басового удара (быстрая атака, мягкий спад) + живой BPM-счётчик
        bassAvg = bassAvg * exp(-dt * 3.5f) + bass * (1f - exp(-dt * 3.5f))
        val bassJump = bass - bassAvg
        if (active && bassJump > 0.065f && bass > 0.22f) {
            bassHit = max(bassHit, ((bassJump * 5.5f).coerceIn(0.45f, 1f)))
            if (bassJump > 0.08f && bass > 0.25f) {
                val sinceLastMs = (frameNs - lastBeatNs) / 1_000_000L
                if (lastBeatNs > 0L && sinceLastMs in 280L..1150L) {
                    bpmIntervals[bpmIdx] = sinceLastMs / 1000f
                    bpmIdx = (bpmIdx + 1) % bpmIntervals.size
                    if (bpmCount < bpmIntervals.size) bpmCount++
                    if (bpmCount >= 4) {
                        val sorted = bpmIntervals.copyOf(bpmCount).also { it.sort() }
                        val med = sorted[bpmCount / 2]
                        var rawBpm = 60f / med
                        while (rawBpm < 68f) rawBpm *= 2f
                        while (rawBpm > 188f) rawBpm *= 0.5f
                        smoothBpm = if (smoothBpm < 40f) rawBpm else smoothBpm * 0.78f + rawBpm * 0.22f
                        val rounded = smoothBpm.toInt()
                        if (abs(AudioEngine.liveBpm.value - rounded) >= 2 || AudioEngine.liveBpm.value == 0) {
                            AudioEngine.liveBpm.value = rounded
                        }
                    }
                    lastBeatNs = frameNs
                } else if (lastBeatNs == 0L || sinceLastMs > 1150L) {
                    lastBeatNs = frameNs
                }
            }
        } else {
            bassHit *= exp(-dt * 7.5f)
        }
        bassPulse = bassPulse + ((bass * 0.6f + bassHit * 0.4f) - bassPulse) * (1f - exp(-dt * 16f))

        if (type == VisualizerType.LEDS_62) {
            for (i in leds62.indices) {
                val band = i * bands / leds62.size
                val target = levels[band]
                leds62[i] += (target - leds62[i]) * atkFactor
                ledAfterglow62[i] = max(leds62[i], ledAfterglow62[i] * exp(-dt * 3.8f))
            }
        }
        if (type == VisualizerType.WAVE) updateWaveStream(active, dt, rms)
        if (type == VisualizerType.BAND || type == VisualizerType.BAND_ARCADE || type == VisualizerType.MIRROR || type == VisualizerType.RHYTHM) {
            updateBandChannels(active && loudnessScale > 0.02f, dt, loudnessScale)
        }
        if (type == VisualizerType.MIRROR) updateHighwayDodge(active, dt)
        phase += dt * (1.25f + bass * 2.1f)
    }

    private fun updateHighwayDodge(active: Boolean, dt: Float) {
        val pace = if (active) (0.85f + bass * 0.65f + bassPulse * 0.35f) else 0.45f
        for (car in trafficCars) {
            car.progress += dt * car.speed * pace
            if (car.progress > 1.06f) {
                car.progress = 0.01f
                highwaySeed = (highwaySeed * 1103515245 + 12345) and 0x7FFFFFFF
                // Выбираем полосу, не создавая непроходимую «стену» из 3 машин в одной глубине
                val candidates = intArrayOf(-1, 0, 1)
                var chosen = candidates[highwaySeed % 3]
                val busyAtTop = trafficCars.count { it !== car && it.progress < 0.32f }
                if (busyAtTop >= 1) {
                    val free = candidates.filter { lane -> trafficCars.none { it !== car && it.lane == lane && it.progress < 0.45f } }
                    if (free.isNotEmpty()) chosen = free[highwaySeed % free.size]
                }
                car.lane = chosen
                car.oncoming = chosen == -1 && (highwaySeed % 3 != 0)
                car.speed = if (car.oncoming) 0.44f + (highwaySeed % 5) * 0.025f else 0.24f + (highwaySeed % 5) * 0.024f
                car.variant = (highwaySeed ushr 4) % 3
            }
        }

        // Оцениваем опасность в каждой из 3 полос и заранее уворачиваемся от машин
        fun laneDanger(lane: Int): Float {
            var worst = 0f
            for (car in trafficCars) {
                if (car.lane != lane) continue
                // Опасная зона перед нашей машиной (мы находимся около progress ~0.86)
                if (car.progress in 0.28f..0.94f) {
                    val proximity = 1f - abs(0.84f - car.progress) / 0.56f
                    val boost = if (car.oncoming) 1.35f else 1.0f
                    worst = max(worst, proximity.coerceIn(0f, 1f) * boost)
                }
            }
            return worst
        }

        val currentDanger = laneDanger(heroTargetLane)
        if (currentDanger > 0.24f) {
            var bestLane = heroTargetLane
            var bestScore = Float.MAX_VALUE
            for (cand in intArrayOf(-1, 0, 1)) {
                val score = laneDanger(cand) + abs(cand - heroLanePos) * 0.14f
                if (score < bestScore) {
                    bestScore = score
                    bestLane = cand
                }
            }
            heroTargetLane = bestLane
            highwayIdleTimer = 0f
        } else {
            highwayIdleTimer += dt
            // Периодически красиво перестраиваемся, если дорога свободна
            if (highwayIdleTimer > 3.2f && active) {
                val alt = if (heroTargetLane == 0) (if ((highwaySeed and 1) == 0) 1 else -1) else 0
                if (laneDanger(alt) < 0.12f) {
                    heroTargetLane = alt
                    highwayIdleTimer = 0f
                }
            }
        }

        // Плавная пружинная физика перестроения (без рывков)
        val err = heroTargetLane.toFloat() - heroLanePos
        val accel = err * 28f - heroLaneVel * 8.2f
        heroLaneVel = (heroLaneVel + accel * dt).coerceIn(-4.2f, 4.2f)
        heroLanePos = (heroLanePos + heroLaneVel * dt).coerceIn(-1.05f, 1.05f)
    }

    private fun bandMagnitude(lowHz: Float, highHz: Float, peak: Boolean = false): Float {
        val first = (lowHz * n / sampleRate).toInt().coerceIn(1, n / 2 - 1)
        val last = (highHz * n / sampleRate).toInt().coerceIn(first, n / 2 - 1)
        var value = 0f
        for (bin in first..last) {
            val magnitude = hypot(re[bin], im[bin])
            value = if (peak) max(value, magnitude) else value + magnitude
        }
        return if (peak) value else value / (last - first + 1)
    }

    private fun updateBandChannels(hasSound: Boolean, dt: Float, loud: Float) {
        rhythmOnset = false
        if (!hasSound) {
            prevKickRaw = 0f
            prevSnareRaw = 0f
            val dec = exp(-dt * 9f)
            drumsLevel *= dec; drumKick *= dec; drumSnare *= dec
            drumLeftStick *= dec; drumRightStick *= dec
            vocalLevel *= dec; vocalMouth *= dec
            synthLevel *= dec; synthHit *= dec
            return
        }

        val kickBin = bandMagnitude(40f, 175f, peak = true)
        val snareBin = bandMagnitude(2_200f, 6_500f)
        val kickRaw = (((20f * ln(kickBin + 1e-6f) / ln(10f) + 10f) / 40f).coerceIn(0f, 1f) * loud)
        val snareRaw = (((20f * ln(snareBin + 1e-6f) / ln(10f) + 18f) / 38f).coerceIn(0f, 1f) * loud)
        val snareJump = (snareRaw - prevSnareRaw).coerceAtLeast(0f)
        prevSnareRaw = prevSnareRaw * 0.65f + snareRaw * 0.35f

        val kickAttack = kickRaw - prevKickRaw
        prevKickRaw += (kickRaw - prevKickRaw) * 0.30f
        val kickTrigger = kickAttack > 0.07f && kickRaw > 0.15f
        val snareTrigger = snareJump > 0.065f && snareRaw > 0.16f
        rhythmOnset = kickTrigger || snareTrigger
        if (kickTrigger) {
            drumKick = max(drumKick, (0.55f + kickRaw * 0.45f).coerceIn(0f, 1f))
            drumSideToggle = !drumSideToggle
            if (drumSideToggle) drumLeftStick = 1f else drumRightStick = 1f
        } else {
            drumKick *= exp(-dt * 12f)
        }

        if (snareTrigger) {
            drumSnare = max(drumSnare, (0.55f + snareJump * 3.5f).coerceIn(0f, 1f))
            drumRightStick = max(drumRightStick, 0.95f)
            if (drumKick > 0.4f) drumLeftStick = max(drumLeftStick, 0.9f)
        } else {
            drumSnare *= exp(-dt * 13f)
        }
        drumLeftStick *= exp(-dt * 10f)
        drumRightStick *= exp(-dt * 10f)
        val targetDrums = max(kickRaw * 0.92f, max(drumKick, drumSnare * 0.85f)).coerceIn(0f, 1f)
        drumsLevel += (targetDrums - drumsLevel) * (1f - exp(-dt * (if (targetDrums > drumsLevel) 24f else 10f)))

        // Форманты голоса и его присутствие в средней полосе.
        val vLow = bandMagnitude(300f, 1_150f)
        val vPres = bandMagnitude(1_800f, 3_300f)
        val vCore = (((20f * ln(vLow + 1e-6f) / ln(10f) + 14f) / 38f).coerceIn(0f, 1f))
        val vAir = (((20f * ln(vPres + 1e-6f) / ln(10f) + 20f) / 36f).coerceIn(0f, 1f))
        // Изоляция вокала: голос проявляется, когда форманты выражены относительно глухого баса
        val vocalFocus = (vCore * 0.62f + vAir * 0.38f) * loud
        val vocalGate = ((vocalFocus - kickRaw * 0.22f - snareRaw * 0.14f - 0.11f) * 1.55f).coerceIn(0f, 1f)
        vocalLevel += (vocalGate - vocalLevel) * (1f - exp(-dt * (if (vocalGate > vocalLevel) 20f else 11f)))
        val mouthTarget = if (vocalLevel > 0.12f) (vocalLevel * 0.92f).coerceIn(0f, 1f) else 0f
        vocalMouth += (mouthTarget - vocalMouth) * (1f - exp(-dt * 22f))

        val gBody = bandMagnitude(175f, 290f)
        val gHarm = bandMagnitude(3_350f, 9_600f)
        val gRaw = ((((20f * ln(gBody + 1e-6f) / ln(10f) + 13f) / 38f).coerceIn(0f, 1f) * 0.50f) +
            (((20f * ln(gHarm + 1e-6f) / ln(10f) + 19f) / 36f).coerceIn(0f, 1f) * 0.50f)) * loud
        val gJump = (gRaw - prevSynthRaw).coerceAtLeast(0f)
        prevSynthRaw = prevSynthRaw * 0.72f + gRaw * 0.28f
        val guitarGate = ((gRaw - vocalGate * 0.26f - drumSnare * 0.12f - 0.09f) * 1.45f).coerceIn(0f, 1f)
        synthLevel += (guitarGate - synthLevel) * (1f - exp(-dt * (if (guitarGate > synthLevel) 22f else 10f)))
        if (gJump > 0.045f && synthLevel > 0.14f) {
            synthHit = max(synthHit, (0.55f + gJump * 5.5f).coerceIn(0f, 1f))
        } else {
            synthHit *= exp(-dt * 9.5f)
        }
        if (synthLevel > 0.12f) synthPhase += dt * (4.5f + synthLevel * 8.5f + synthHit * 6f)
    }

    private fun updateWaveStream(active: Boolean, dt: Float, rms: Float) {
        val gain = (0.32f / (rms + 0.025f)).coerceIn(0.8f, 4.0f)
        val fade = exp(-dt * 10f)
        for (index in streamMain.indices) {
            val sample = index * (buf.size - 3) / (streamLen - 1)
            streamMain[index] = if (active) {
                ((buf[sample] + buf[sample + 1] + buf[sample + 2]) * gain / 3f).coerceIn(-1f, 1f)
            } else {
                streamMain[index] * fade
            }
        }
    }

    private fun softCap(x: Float): Float = if (x <= 0f) 0f else x / (1f + x * 0.22f)

    private fun fft(x: FloatArray, y: FloatArray) {
        val n = x.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) {
                var t = x[i]; x[i] = x[j]; x[j] = t
                t = y[i]; y[i] = y[j]; y[j] = t
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2 * PI / len
            val wr = cos(ang).toFloat()
            val wi = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var cr = 1f
                var ci = 0f
                for (k in 0 until len / 2) {
                    val ur = x[i + k]; val ui = y[i + k]
                    val vr = x[i + k + len / 2] * cr - y[i + k + len / 2] * ci
                    val vi = x[i + k + len / 2] * ci + y[i + k + len / 2] * cr
                    x[i + k] = ur + vr; y[i + k] = ui + vi
                    x[i + k + len / 2] = ur - vr; y[i + k + len / 2] = ui - vi
                    val nr = cr * wr - ci * wi
                    ci = cr * wi + ci * wr
                    cr = nr
                }
                i += len
            }
            len = len shl 1
        }
    }
}

@Composable
internal fun AudioVisualizer(
    type: VisualizerType,
    playing: Boolean,
    modifier: Modifier = Modifier,
    bands: Int = 36,
    large: Boolean = false,
    ledDeckSparks: Boolean = false,
    interactiveGame: Boolean = false,
    fullscreenGame: Boolean = false,
    gameResetKey: Int = 0,
    difficulty: RhythmDifficulty = RhythmDifficulty.NORMAL,
    onHudUpdate: ((RhythmHudSnapshot) -> Unit)? = null,
    enabled: Boolean = true,
    onBeat: (Float) -> Unit = {},
) {
    val c = LocalAura.current
    val analyzer = remember(bands, type) { FrequencyAnalyzer(bands) }
    val hasGame = type == VisualizerType.RHYTHM
    val game = remember(type, difficulty) { if (hasGame) RhythmGame(difficulty) else null }
    val updateHud by rememberUpdatedState(onHudUpdate)
    val palette = remember(c.accent, c.accent2) { VizPalette(c.accent, c.accent2) }
    var tick by remember { mutableLongStateOf(0L) }

    DisposableEffect(game) {
        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                game?.clearTimingAfterSeek()
            }
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) game?.resetScore()
            }
        }
        if (game != null) AudioEngine.player.addListener(listener)
        onDispose { if (game != null) AudioEngine.player.removeListener(listener) }
    }

    LaunchedEffect(game, gameResetKey) {
        game?.resetScore()
        if (game != null) updateHud?.invoke(game.snapshot())
    }

    LaunchedEffect(playing, bands, type, game, interactiveGame, enabled) {
        if (!enabled) return@LaunchedEffect
        var previousFrame = 0L
        var previousPulse = 0f
        var lastHud = RhythmHudSnapshot()
        val frameInterval = if (large && type != VisualizerType.BARS) 15_000_000L else 31_000_000L
        while (true) {
            withFrameNanos { frameNs ->
                if (frameNs - previousFrame < frameInterval) return@withFrameNanos
                previousFrame = frameNs
                val fresh = System.nanoTime() - AudioEngine.fx.lastWriteNs < 420_000_000L
                analyzer.update(playing && fresh, frameNs, type)
                tick = frameNs
                if (game != null) {
                    val nowState = AudioEngine.now.value
                    val track = nowState.track
                    val trackSeed = (track?.uri ?: nowState.title).hashCode()
                    val bpm = AudioEngine.trackAnalysis.value?.takeIf { it.uri == track?.uri }?.overallBpm ?: 0
                    var bestBand = 0
                    var bestVal = -1f
                    for (b in analyzer.levels.indices) {
                        if (analyzer.levels[b] > bestVal) {
                            bestVal = analyzer.levels[b]
                            bestBand = b
                        }
                    }
                    val domPos01 = bestBand / (analyzer.bands - 1f).coerceAtLeast(1f)
                    game.update(
                        time = AudioEngine.player.currentPosition,
                        playing = playing,
                        onset = analyzer.rhythmOnset,
                        tempoHint = bpm,
                        interactive = interactiveGame && large,
                        trackSeed = trackSeed,
                        bass = analyzer.bass,
                        mid = analyzer.mid,
                        high = analyzer.high,
                        kick = analyzer.drumKick,
                        snare = analyzer.drumSnare,
                        vocal = analyzer.vocalLevel,
                        synth = analyzer.synthLevel,
                        dominantPos01 = domPos01,
                    )
                    val hud = game.snapshot()
                    if (interactiveGame && hud != lastHud) {
                        lastHud = hud
                        updateHud?.invoke(hud)
                    }
                }
                if (abs(analyzer.bassPulse - previousPulse) > 0.035f || (!playing && analyzer.bassPulse < 0.008f && previousPulse != 0f)) {
                    previousPulse = if (analyzer.bassPulse < 0.008f) 0f else analyzer.bassPulse
                    onBeat(previousPulse)
                }
            }
            if (!playing && analyzer.levels.all { it < 0.008f } && analyzer.peaks.all { it < 0.008f } &&
                analyzer.bassPulse < 0.008f && analyzer.vocalLevel < 0.008f && analyzer.drumsLevel < 0.008f && analyzer.synthLevel < 0.008f &&
                analyzer.vuL < 0.008f && analyzer.vuR < 0.008f && analyzer.ledAfterglow62.all { it < 0.008f } &&
                (type != VisualizerType.WAVE || analyzer.streamMain.all { abs(it) < 0.008f })
            ) break
        }
    }

    val touchMod = if (enabled && large && interactiveGame && playing && game != null) {
        Modifier.pointerInput(game) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.type != PointerEventType.Press || !AudioEngine.player.isPlaying) continue
                    for (change in event.changes) {
                        if (!change.pressed || change.previousPressed) continue
                        change.consume()
                        game.tap(change.position, Size(size.width.toFloat(), size.height.toFloat()), AudioEngine.player.currentPosition)
                        updateHud?.invoke(game.snapshot())
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(modifier.then(touchMod)) {
        tick
        if (large && type == VisualizerType.BARS) {
            // Единый чистый глубокий тёмный фон с минимальной атмосферной глубиной в центре
            drawRoundRect(palette.bgDeep, Offset.Zero, size, CornerRadius(14f))
            val bgCenter = Offset(size.width * 0.5f, size.height * 0.5f)
            val rad = max(size.width, size.height) * 0.62f
            drawCircle(
                Brush.radialGradient(
                    listOf(palette.deep.copy(alpha = 0.08f + analyzer.bassPulse * 0.04f), Color.Transparent),
                    bgCenter,
                    rad,
                ),
                rad,
                bgCenter,
            )
        }
        clipRect {
            when (type) {
                VisualizerType.BARS -> when {
                    large -> referenceSpectrum(analyzer, segments = false, palette)
                    c.style == UiStyle.RETRO_ANALOG -> drawRetroAnalogStrip(analyzer)
                    c.style == UiStyle.CYBER_OLED -> drawCyberOledStrip(analyzer)
                    else -> drawSpectrumColumns(analyzer, palette)
                }
                VisualizerType.PARTY -> pulsarVisualizer(analyzer, palette)
                VisualizerType.LEDS_62 -> referenceSpectrum(analyzer, segments = true, palette)
                VisualizerType.PIXELS -> drawPixelMatrix(analyzer, palette)
                VisualizerType.WAVE -> oscilloscopeWave(analyzer, palette)
                VisualizerType.RADIAL -> neonRingSpectrum(analyzer, palette)
                VisualizerType.LED_VU -> neonMeters(analyzer, ledDeckSparks, palette)
                VisualizerType.PARTICLES -> auroraParticles(analyzer, palette)
                VisualizerType.BAND -> drawRockBand(analyzer)
                VisualizerType.BAND_ARCADE -> drawArcadeRockBand(analyzer)
                VisualizerType.RUNNER -> drawCatRunner(analyzer)
                VisualizerType.MIRROR -> drawRetroHighwayCars(analyzer)
                VisualizerType.RHYTHM -> {
                    if (game != null) drawRhythmArena(analyzer, game, interactive = true, circularPads = fullscreenGame)
                }
            }
        }
    }
}
