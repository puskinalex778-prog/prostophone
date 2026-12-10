package com.aura.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.aura.player.data.AudioQualityMode
import com.aura.player.data.OutputMode
import com.aura.player.data.PlayerDockAction
import com.aura.player.data.StemIsolationMode
import com.aura.player.data.Track
import com.aura.player.playback.AbLoop
import com.aura.player.playback.AudioEngine
import com.aura.player.playback.NowPlaying
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun rememberProgress(): Pair<Long, Long> {
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            val p = AudioEngine.player
            pos = p.currentPosition.coerceAtLeast(0L)
            dur = p.duration.takeIf { it > 0 } ?: 0L
            delay(250)
        }
    }
    return pos to dur
}

// ===================== Адаптивный мини-плеер =====================

@Composable
fun MiniPlayer(now: NowPlaying, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalAura.current
    val (pos, dur) = rememberProgress()
    val art by AudioEngine.art.collectAsState()
    val bg = if (c.style == UiStyle.GLASS) c.surfaceSolid.copy(alpha = 0.88f) else c.surface
    var dragY by remember { mutableFloatStateOf(0f) }
    var scrubFrac by remember { mutableStateOf<Float?>(null) }

    Column(
        modifier
            .fillMaxWidth()
            .background(bg)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragY < -55f) onOpen()
                        dragY = 0f
                    },
                    onDragCancel = { dragY = 0f },
                ) { _, dy -> dragY += dy }
            },
    ) {
        // Интерактивная полоса прогресса — касание или свайп перематывает трек без открытия полного окна
        if (!now.isRadio && dur > 0) {
            val shownFrac = (scrubFrac ?: (pos.toFloat() / dur)).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .pointerInput(dur) {
                        detectTapGestures { offset ->
                            val w = size.width.coerceAtLeast(1)
                            val frac = (offset.x / w).coerceIn(0f, 1f)
                            AudioEngine.seekTo((frac * dur).toLong())
                        }
                    }
                    .pointerInput(dur) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val w = size.width.coerceAtLeast(1)
                                scrubFrac = (offset.x / w).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                scrubFrac?.let { AudioEngine.seekTo((it * dur).toLong()) }
                                scrubFrac = null
                            },
                            onDragCancel = { scrubFrac = null },
                        ) { change, _ ->
                            change.consume()
                            val w = size.width.coerceAtLeast(1)
                            val frac = (change.position.x / w).coerceIn(0f, 1f)
                            scrubFrac = frac
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (scrubFrac != null) 5.dp else 3.5.dp)
                        .background(c.border),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(shownFrac)
                            .height(if (scrubFrac != null) 5.dp else 3.5.dp)
                            .background(c.accent),
                    )
                }
                if (scrubFrac != null) {
                    Text(
                        fmtTime((shownFrac * dur).toLong()),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = c.onAccent,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(c.accent)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        } else {
            HorizontalDivider(thickness = c.borderWidth, color = c.border)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val st = now.station
            if (now.isRadio && st != null) {
                StationLogo(st, size = 44.dp)
            } else {
                val shape = RoundedCornerShape(if (c.style == UiStyle.RETRO) 4.dp else 10.dp)
                Box(Modifier.size(44.dp).clip(shape).border(c.borderWidth, c.border, shape)) {
                    val a = art
                    if (a != null) Image(a.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else ArtThumb(null, now.title, size = 44.dp)
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    now.title.ifBlank { "—" },
                    style = MaterialTheme.typography.titleSmall,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (now.isRadio) (now.streamTitle ?: now.artist) else now.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (now.buffering) {
                CircularProgressIndicator(Modifier.size(20.dp).padding(end = 6.dp), strokeWidth = 2.dp, color = c.accent)
            }
            if (!now.isRadio) {
                IconButton(onClick = { AudioEngine.prev() }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, "Назад", tint = c.text, modifier = Modifier.size(22.dp))
                }
            }
            FlatPlayButton(now.isPlaying, size = 40, onClick = { AudioEngine.toggle() })
            if (!now.isRadio) {
                IconButton(onClick = { AudioEngine.next() }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.SkipNext, "Далее", tint = c.text, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
fun FlatPlayButton(playing: Boolean, size: Int, onClick: () -> Unit) {
    val c = LocalAura.current
    val targetCorner = when (c.style) {
        UiStyle.RETRO -> if (playing) 14f else 22f
        UiStyle.RETRO_ANALOG, UiStyle.CYBER_OLED, UiStyle.LIGHT_MINIMAL -> 50f
        else -> if (playing) 28f else 50f
    }
    val corner by animateFloatAsState(targetCorner, spring(), label = "corner")
    val shape = RoundedCornerShape(corner.toInt())
    val bg = when (c.style) {
        UiStyle.CYBER_OLED -> Brush.linearGradient(listOf(Color(0xFFD946EF), Color(0xFF7C3AED), Color(0xFF22D3EE)))
        UiStyle.RETRO_ANALOG -> Brush.radialGradient(listOf(Color(0xFFFFD194), Color(0xFFE86A42), Color(0xFF8C361E)))
        UiStyle.GLASS -> Brush.linearGradient(listOf(c.accent, c.accent2))
        else -> SolidColor(c.accent)
    }
    val ringMod = when (c.style) {
        UiStyle.RETRO_ANALOG -> Modifier
            .border(3.dp, Brush.verticalGradient(listOf(Color(0xFFE8E4DC), Color(0xFF6E6A62))), shape)
            .shadow(6.dp, shape)
        UiStyle.CYBER_OLED -> Modifier
            .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFFD946EF))), shape)
            .shadow(12.dp, shape, ambientColor = Color(0xFFD946EF), spotColor = Color(0xFF22D3EE))
        UiStyle.GLASS -> Modifier.shadow(10.dp, shape, ambientColor = c.accent, spotColor = c.accent)
        UiStyle.LIGHT_MINIMAL, UiStyle.SOFT -> Modifier.shadow(8.dp, shape)
        else -> Modifier
    }
    Box(
        Modifier
            .size(size.dp)
            .then(ringMod)
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(playing, transitionSpec = { (scaleIn() + fadeIn()) togetherWith fadeOut() }, label = "pp") { p ->
            Icon(
                if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (p) "Пауза" else "Играть",
                tint = if (c.style == UiStyle.RETRO_ANALOG) Color(0xFF1F1611) else c.onAccent,
                modifier = Modifier.size((size * 0.5f).dp),
            )
        }
    }
}

// ===================== Полноэкранный плеер =====================

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FullPlayer(
    vm: MainViewModel,
    onClose: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenRadio: () -> Unit = {},
    onOpenPlaylists: () -> Unit = {},
    onOpenCarMode: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenTempo: () -> Unit = {},
    onCustomizeDock: () -> Unit = {},
    onPickAmbienceMp3: () -> Unit = {},
    onDeletePhysical: (Track) -> Unit = {},
) {
    val c = LocalAura.current
    val ctx = LocalContext.current
    val now by AudioEngine.now.collectAsState()
    val sound by AudioEngine.sound.collectAsState()
    val out by AudioEngine.output.collectAsState()
    val ab by AudioEngine.abLoop.collectAsState()
    val settings by vm.settings.collectAsState()
    val favs by vm.favorites.collectAsState()
    val favTracks by vm.favoriteTracks.collectAsState()
    val allBookmarks by vm.bookmarks.collectAsState()
    val trackNotes by vm.trackNotes.collectAsState()
    val liveBpm by AudioEngine.liveBpm.collectAsState()
    val trackAnalysis by AudioEngine.trackAnalysis.collectAsState()
    val sleepAt by AudioEngine.sleepAt.collectAsState()
    val sleepAfterTrack by AudioEngine.sleepAfterTrack.collectAsState()
    val artBmp by AudioEngine.art.collectAsState()
    val art: ImageBitmap? = remember(artBmp) { artBmp?.asImageBitmap() }
    val (pos, dur) = rememberProgress()
    var seeking by remember { mutableStateOf<Float?>(null) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showOutput by remember { mutableStateOf(false) }
    var showPlaylistAdd by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showVizPicker by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showTrackInfo by remember { mutableStateOf(false) }
    var showNote by remember { mutableStateOf(false) }
    var showAmbience by remember { mutableStateOf(false) }
    var showDesignPicker by remember { mutableStateOf(false) }
    var showPlayerMenu by remember { mutableStateOf(false) }
    var gameResetKey by remember { mutableIntStateOf(0) }
    var rhythmDifficulty by rememberSaveable { mutableStateOf(RhythmDifficulty.EASY) }
    var cinema by rememberSaveable { mutableStateOf(false) }
    var gameHud by remember { mutableStateOf(RhythmHudSnapshot()) }
    var deleteConfirmTrack by remember { mutableStateOf<Track?>(null) }
    var beat by remember { mutableFloatStateOf(0f) }
    var dismissDragY by remember { mutableFloatStateOf(0f) }
    val animDismissY by animateFloatAsState(dismissDragY, spring(stiffness = 700f), label = "dismissY")

    val stage = settings.playerStage
    val isInteractiveGame = stage == 3 && !showVizPicker

    BackHandler(enabled = cinema && (stage == 2 || stage == 3)) { cinema = false }
    if (cinema && (stage == 2 || stage == 3)) {
        val isRhythmCinema = stage == 3
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AudioVisualizer(
                type = if (isRhythmCinema) VisualizerType.RHYTHM else settings.visualizer,
                playing = now.isPlaying,
                modifier = Modifier.fillMaxSize(),
                bands = 48,
                large = true,
                ledDeckSparks = settings.ledDeckSparks,
                interactiveGame = isRhythmCinema,
                fullscreenGame = isRhythmCinema,
                gameResetKey = gameResetKey,
                difficulty = rhythmDifficulty,
                onHudUpdate = { gameHud = it },
            )
            if (isRhythmCinema) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xD90A0F1D))
                                .border(1.dp, c.accent.copy(alpha = 0.7f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("${gameHud.score}", style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace, color = Color.White, fontWeight = FontWeight.Black)
                            if (gameHud.combo > 1) {
                                Text("×${gameHud.combo}", style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace, color = Color(0xFFFDE047), fontWeight = FontWeight.Black)
                            }
                            Text("${gameHud.accuracy}%", style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = c.accent)
                            Icon(
                                Icons.Rounded.Refresh,
                                "Сбросить счёт",
                                tint = c.textDim,
                                modifier = Modifier.size(20.dp).clickable {
                                    gameResetKey++
                                    gameHud = RhythmHudSnapshot()
                                },
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .background(c.surfaceSolid.copy(alpha = 0.88f)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { AudioEngine.toggle() }) {
                                Icon(if (now.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Пауза / Играть", tint = c.text)
                            }
                            IconButton(onClick = { cinema = false }) {
                                Icon(Icons.Rounded.FullscreenExit, "Выйти из полного экрана", tint = c.text)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FlatSegmentedControl(
                            options = RhythmDifficulty.entries.map { it.title },
                            selectedIndex = rhythmDifficulty.ordinal,
                            onSelect = {
                                rhythmDifficulty = RhythmDifficulty.entries[it]
                                gameHud = RhythmHudSnapshot()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        val fsStatus = when {
                            !now.isPlaying -> "Пауза"
                            !gameHud.ready -> "Ловим ритм…"
                            gameHud.lastJudge.isNotBlank() -> gameHud.lastJudge
                            else -> "Жмите круги!"
                        }
                        Text(
                            fsStatus,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (gameHud.lastJudge.isNotBlank()) gameHud.judgeColor else Color.White,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xE6101322))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            } else {
                Row(
                    Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)
                        .clip(RoundedCornerShape(24.dp)).background(c.surfaceSolid.copy(alpha = 0.91f)),
                ) {
                    IconButton(onClick = { vm.setVisualizer(settings.visualizer.next()) }) {
                        Icon(Icons.Rounded.NavigateNext, "Следующая сцена", tint = c.text)
                    }
                    IconButton(onClick = { cinema = false }) {
                        Icon(Icons.Rounded.FullscreenExit, "Закрыть полноэкранный визуал", tint = c.text)
                    }
                }
            }
        }
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val shortScreen = maxHeight < 660.dp
        val narrowPlayer = maxWidth < 375.dp
        StyleBackdrop()

        Column(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, animDismissY.roundToInt()) }
                .statusBarsPadding()
                .navigationBarsPadding()
                .then(if (shortScreen) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ---- верхняя область со свайпом вниз, индикатором таймера справа вверху и переключателем Кассета | Обложка | Визуал ----
            Column(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dismissDragY > 110f) onClose()
                                dismissDragY = 0f
                            },
                            onDragCancel = { dismissDragY = 0f },
                        ) { _, dy ->
                            dismissDragY = (dismissDragY + dy).coerceIn(0f, 360f)
                        }
                    },
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .width(42.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(c.border.copy(alpha = 0.9f)),
                    )
                    if (sleepAt > 0 || sleepAfterTrack) {
                        val timerBadge = if (sleepAfterTrack) "трек"
                        else "${((sleepAt - System.currentTimeMillis()) / 60000).coerceAtLeast(1)} мин"
                        Row(
                            Modifier
                                .align(Alignment.CenterEnd)
                                .clip(RoundedCornerShape(50))
                                .background(c.accentSoft)
                                .border(c.borderWidth, c.accent, RoundedCornerShape(50))
                                .clickable { showSleep = true }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Rounded.Bedtime, "Таймер", tint = c.accent, modifier = Modifier.size(12.dp))
                            Text(timerBadge, style = MaterialTheme.typography.labelSmall, color = c.accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Свернуть", tint = c.text, modifier = Modifier.size(30.dp))
                    }
                    FlatSegmentedControl(
                        options = if (narrowPlayer) listOf("Лента", "Арт", "Сцена", "Ритм")
                        else listOf("Кассета", "Арт", "Визуал", "Ритм"),
                        selectedIndex = stage,
                        onSelect = vm::setPlayerStage,
                        modifier = Modifier.weight(1f),
                    )
                    if (!now.isRadio) {
                        IconButton(onClick = { showQueue = true }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Очередь", tint = c.text)
                        }
                    }
                    Box {
                        IconButton(onClick = { showPlayerMenu = true }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.MoreVert, "Инструменты плеера", tint = c.text)
                        }
                        DropdownMenu(
                            expanded = showPlayerMenu,
                            onDismissRequest = { showPlayerMenu = false },
                            containerColor = c.surfaceSolid,
                        ) {
                            val actions = buildList<Pair<String, () -> Unit>> {
                                add("Дизайн плеера (4 стиля)" to { showDesignPicker = true })
                                add("Радио" to { onClose(); onOpenRadio() })
                                add("Выбрать визуализацию" to { vm.setPlayerStage(2); showVizPicker = true })
                                add("Плейлисты" to { onClose(); onOpenPlaylists() })
                                add("Таймер сна" to { showSleep = true })
                                add("Вывод звука" to { showOutput = true })
                                if (!now.isRadio) add("Скорость воспроизведения" to { showSpeed = true })
                                add("Атмосфера" to { showAmbience = true })
                                if (sound.anyAmbience || !sound.ambienceEnabled) {
                                    val action = if (sound.ambienceEnabled) "Выключить атмосферу" else "Включить атмосферу"
                                    add(action to { AudioEngine.setAmbienceEnabled(!sound.ambienceEnabled) })
                                }
                                if (now.track != null) {
                                    add("Текст песни" to { showLyrics = true })
                                    add("Закладки" to { showBookmarks = true })
                                    add("О треке" to { showTrackInfo = true })
                                }
                                add("Настроить панель" to onCustomizeDock)
                            }
                            actions.forEach { (label, action) ->
                                DropdownMenuItem(
                                    text = { Text(label, color = c.text) },
                                    onClick = { showPlayerMenu = false; action() },
                                )
                            }
                        }
                    }
                }
            }

            // ---- центральная сцена (горизонтальный свайп = трек, свайп вниз = свернуть) ----
            Box(
                (if (shortScreen) Modifier.height(if (stage == 1) 250.dp else 228.dp) else Modifier.weight(1f))
                    .fillMaxWidth()
                    .then(
                        if (isInteractiveGame || shortScreen) Modifier else Modifier.pointerInput(now.isRadio) {
                            var dx = 0f
                            var lockedAxis = 0
                            detectDragGestures(
                                onDragStart = { dx = 0f; lockedAxis = 0 },
                                onDragEnd = {
                                    when (lockedAxis) {
                                        1 -> if (!now.isRadio) {
                                            if (dx < -110f) AudioEngine.next() else if (dx > 110f) AudioEngine.prev()
                                        }
                                        2 -> if (dismissDragY > 110f) onClose()
                                    }
                                    dx = 0f
                                    lockedAxis = 0
                                    dismissDragY = 0f
                                },
                                onDragCancel = {
                                    dx = 0f
                                    lockedAxis = 0
                                    dismissDragY = 0f
                                },
                            ) { change, drag ->
                                if (lockedAxis == 0) {
                                    if (abs(drag.y) > abs(drag.x) && drag.y > 0f) lockedAxis = 2
                                    else if (!now.isRadio && abs(drag.x) > abs(drag.y)) lockedAxis = 1
                                }
                                when (lockedAxis) {
                                    1 -> {
                                        change.consume()
                                        dx += drag.x
                                    }
                                    2 -> {
                                        change.consume()
                                        dismissDragY = (dismissDragY + drag.y).coerceIn(0f, 360f)
                                    }
                                }
                            }
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val progress = if (dur > 0) pos.toFloat() / dur else if (now.isRadio) 0.5f else 0f
                val pulse by animateFloatAsState(1f + beat * 0.025f, spring(stiffness = 600f), label = "pulse")
                AnimatedContent(stage, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "stage") { stg ->
                    when (stg) {
                        0 -> Cassette(
                            art = art,
                            title = now.title,
                            subtitle = if (now.isRadio) (now.streamTitle ?: now.artist)
                            else listOf(now.artist, now.album).filter { it.isNotBlank() }.joinToString(" · "),
                            progress = progress,
                            playing = now.isPlaying,
                            badge = if (now.isRadio) "LIVE" else fmtTime(pos),
                            modifier = Modifier.fillMaxWidth().scale(pulse),
                            seed = now.station?.name ?: now.title,
                        )
                        1 -> {
                            val shape = RoundedCornerShape(c.cardRadius + 4.dp)
                            val st = now.station
                            Box(
                                Modifier
                                    .fillMaxWidth(0.86f)
                                    .aspectRatio(1f)
                                    .scale(pulse)
                                    .clip(shape)
                                    .background(c.surface)
                                    .border(c.borderWidth, c.border, shape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (art != null) {
                                    Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                } else if (now.isRadio && st != null) {
                                    StationLogo(st, Modifier.fillMaxSize(), size = 300.dp)
                                } else {
                                    val base = flatSeedColor(now.title)
                                    Box(Modifier.fillMaxSize().background(base.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Album, null, tint = base, modifier = Modifier.size(96.dp))
                                    }
                                }
                            }
                        }
                        else -> {
                            val vizType = if (stg == 3) VisualizerType.RHYTHM else settings.visualizer
                            val gamePlaying = stg == 3 && isInteractiveGame
                            Column(
                                Modifier.fillMaxSize().padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FlatCard(
                                    Modifier.weight(1f).fillMaxWidth(),
                                    padding = PaddingValues(6.dp),
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        AudioVisualizer(
                                            type = vizType,
                                            playing = now.isPlaying,
                                            modifier = Modifier.fillMaxSize(),
                                            bands = 40,
                                            large = true,
                                            ledDeckSparks = settings.ledDeckSparks,
                                            interactiveGame = gamePlaying,
                                            gameResetKey = gameResetKey,
                                            difficulty = if (stg == 3) rhythmDifficulty else RhythmDifficulty.NORMAL,
                                            onHudUpdate = { gameHud = it },
                                            enabled = !showVizPicker,
                                        )
                                        // ---- HUD счёта и комбо в режиме ритм-игры ----
                                        if (gamePlaying) {
                                            Row(
                                                Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color(0xCC0A0F1D))
                                                    .border(1.dp, c.accent.copy(alpha = 0.65f), RoundedCornerShape(50))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    "${gameHud.score}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Black,
                                                )
                                                if (gameHud.combo > 1) {
                                                    Text(
                                                        "×${gameHud.combo}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = Color(0xFFFDE047),
                                                        fontWeight = FontWeight.Black,
                                                    )
                                                }
                                                Text(
                                                    "${gameHud.accuracy}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = c.accent,
                                                )
                                                Icon(
                                                    Icons.Rounded.Refresh,
                                                    "Сбросить счёт",
                                                    tint = c.textDim,
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clickable {
                                                            gameResetKey++
                                                            gameHud = RhythmHudSnapshot()
                                                        },
                                                )
                                            }
                                            val gameStatus = when {
                                                !now.isPlaying -> "Включите трек"
                                                !gameHud.ready -> "Определяем темп…"
                                                gameHud.lastJudge.isNotBlank() -> gameHud.lastJudge
                                                gameHud.score == 0 -> "Нажмите цветной лад у линии"
                                                else -> ""
                                            }
                                            if (gameStatus.isNotBlank()) {
                                                Text(
                                                    gameStatus,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (gameHud.lastJudge.isNotBlank()) gameHud.judgeColor else Color.White,
                                                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(Color(0xE6101322))
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }

                                        // ---- Верхняя правая кнопка режима (как у LED-деки!) ----
                                        if (vizType == VisualizerType.LED_VU) {
                                            Row(
                                                Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color(0xCC0D1322))
                                                    .border(1.dp, c.border, RoundedCornerShape(50))
                                                    .clickable { vm.setLedDeckSparks(!settings.ledDeckSparks) }
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    if (settings.ledDeckSparks) "Режим: Искры" else "Режим: Спектр",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.accent,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                                if (stg == 3) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FlatSegmentedControl(
                                            options = RhythmDifficulty.entries.map { it.title },
                                            selectedIndex = rhythmDifficulty.ordinal,
                                            onSelect = {
                                                rhythmDifficulty = RhythmDifficulty.entries[it]
                                                gameHud = RhythmHudSnapshot()
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        Box(
                                            Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(c.controlRadius))
                                                .background(c.surface)
                                                .border(c.borderWidth, c.border, RoundedCornerShape(c.controlRadius))
                                                .clickable { cinema = true },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.Fullscreen, "Игра на весь экран", tint = c.accent, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                } else {
                                    FlatCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Row(
                                                Modifier.weight(1f)
                                                    .clickable(role = Role.Button, onClickLabel = "Выбрать визуализацию") { showVizPicker = true }
                                                    .padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(Icons.Rounded.Tune, null, tint = c.accent, modifier = Modifier.size(18.dp))
                                                Text(vizType.title, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(onClick = { vm.setVisualizer(vizType.next()) }, modifier = Modifier.size(44.dp)) {
                                                Icon(Icons.Rounded.NavigateNext, "Следующая сцена", tint = c.textDim)
                                            }
                                            IconButton(onClick = { cinema = true }, modifier = Modifier.size(44.dp)) {
                                                Icon(Icons.Rounded.Fullscreen, "На весь экран", tint = c.textDim)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---- заголовок трека + «В плейлист» / Избранное ----
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        now.title.ifBlank { "Ничего не играет" },
                        style = MaterialTheme.typography.headlineSmall,
                        color = c.text,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (now.isRadio) (now.streamTitle ?: now.artist) else now.artist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.textDim,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                }
                val favSt = now.station
                if (now.isRadio && favSt != null) {
                    val fav = favSt.id in favs
                    IconButton(onClick = { vm.toggleFav(favSt) }) {
                        Icon(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Избранное", tint = if (fav) c.accent else c.textDim)
                    }
                } else if (!now.isRadio && now.track != null) {
                    val tr = now.track!!
                    val liked = tr.uri in favTracks
                    IconButton(onClick = { vm.toggleFavoriteTrack(tr.uri) }, modifier = Modifier.size(40.dp)) {
                        Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Избранное", tint = if (liked) c.danger else c.textDim)
                    }
                    IconButton(onClick = { showPlaylistAdd = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "В плейлист", tint = c.accent)
                    }
                }
            }

            // Вывод звука и анализ трека.
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier.weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .background(c.surface)
                        .border(c.borderWidth, c.border, RoundedCornerShape(8.dp))
                        .clickable { showOutput = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        if (out.mode == com.aura.player.data.OutputMode.SPEAKER) Icons.Rounded.Speaker else Icons.Rounded.Headphones,
                        null,
                        tint = c.accent,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        "${out.activeLabel} · ${sound.quality.badge}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val bpmVal = when {
                    !now.isRadio && (trackAnalysis?.overallBpm ?: 0) in 60..200 -> trackAnalysis!!.overallBpm
                    liveBpm in 60..195 && now.isPlaying -> liveBpm
                    else -> 0
                }
                val keyShort = if (!now.isRadio) trackAnalysis?.keyShort.orEmpty() else ""
                val badgeParts = buildList {
                    if (bpmVal > 0) add("$bpmVal BPM")
                    if (keyShort.isNotBlank()) add(keyShort)
                }
                if (badgeParts.isNotEmpty()) {
                    Text(
                        badgeParts.joinToString(" · "),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = c.accent,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.accentSoft)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!now.isRadio) LoopButton(ab, enabled = dur > 0, compact = narrowPlayer)
            }
            Spacer(Modifier.height(6.dp))

            val spectrumShape = RoundedCornerShape(if (c.style == UiStyle.CYBER_OLED) 18.dp else c.cardRadius)
            val spectrumBg = when (c.style) {
                UiStyle.RETRO_ANALOG -> Color(0xFF14110E)
                UiStyle.CYBER_OLED -> Color(0xFF04060D)
                else -> c.surface
            }
            val spectrumBorder = when (c.style) {
                UiStyle.CYBER_OLED -> Brush.horizontalGradient(listOf(Color(0xFF22D3EE), Color(0xFFD946EF)))
                UiStyle.RETRO_ANALOG -> SolidColor(Color(0xFF5A554D))
                else -> SolidColor(c.border)
            }
            Box(
                Modifier.fillMaxWidth()
                    .clip(spectrumShape)
                    .background(spectrumBg)
                    .border(if (c.style == UiStyle.CYBER_OLED || c.style == UiStyle.RETRO_ANALOG) 1.5.dp else c.borderWidth, spectrumBorder, spectrumShape)
                    .padding(horizontal = if (c.style == UiStyle.RETRO_ANALOG) 6.dp else 12.dp, vertical = if (c.style == UiStyle.RETRO_ANALOG) 5.dp else 8.dp),
            ) {
                AudioVisualizer(
                    type = VisualizerType.BARS,
                    playing = now.isPlaying,
                    modifier = Modifier.fillMaxWidth().height(if (shortScreen) 32.dp else if (c.style == UiStyle.RETRO_ANALOG) 46.dp else 40.dp),
                    bands = 32,
                    enabled = !showVizPicker,
                    onBeat = { beat = it },
                )
            }

            // ---- прогресс или битрейт радио ----
            if (now.isRadio) {
                RadioBitrateRow(now)
            } else {
                val value = seeking ?: if (dur > 0) pos.toFloat() / dur else 0f
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Slider(
                        value = value.coerceIn(0f, 1f),
                        onValueChange = { seeking = it },
                        onValueChangeFinished = {
                            seeking?.let { AudioEngine.seekTo((it * dur).toLong()) }
                            seeking = null
                        },
                        enabled = dur > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = c.accent,
                            activeTrackColor = c.accent,
                            inactiveTrackColor = c.surface2,
                        ),
                    )
                    if (dur > 0 && ab.aMs != null) LoopRange(ab, dur, Modifier.matchParentSize())
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val curMs = seeking?.let { (it * dur).toLong() } ?: pos
                    Text(fmtTime(curMs), style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = c.textDim)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { AudioEngine.seekBy(-10_000L) }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Replay10, "Назад на 10 секунд", tint = c.textDim, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { AudioEngine.seekBy(10_000L) }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Forward10, "Вперёд на 10 секунд", tint = c.textDim, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Text(fmtTime(dur), style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = c.textDim)
                }
            }

            // ---- транспорт ----
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { AudioEngine.toggleShuffle() }, enabled = !now.isRadio) {
                    Icon(
                        Icons.Rounded.Shuffle, "Перемешать",
                        tint = if (now.shuffle && !now.isRadio) c.accent else c.textDim.copy(alpha = if (now.isRadio) 0.3f else 1f),
                    )
                }
                IconButton(onClick = { AudioEngine.prev() }, enabled = !now.isRadio, modifier = Modifier.size(52.dp)) {
                    Icon(
                        Icons.Rounded.SkipPrevious, "Назад",
                        tint = c.text.copy(alpha = if (now.isRadio) 0.25f else 1f),
                        modifier = Modifier.size(34.dp),
                    )
                }
                Box(contentAlignment = Alignment.Center) {
                    FlatPlayButton(now.isPlaying, size = 70, onClick = { AudioEngine.toggle() })
                    if (now.buffering) CircularProgressIndicator(Modifier.size(82.dp), strokeWidth = 2.dp, color = c.accent)
                }
                IconButton(onClick = { AudioEngine.next() }, enabled = !now.isRadio, modifier = Modifier.size(52.dp)) {
                    Icon(
                        Icons.Rounded.SkipNext, "Далее",
                        tint = c.text.copy(alpha = if (now.isRadio) 0.25f else 1f),
                        modifier = Modifier.size(34.dp),
                    )
                }
                IconButton(onClick = { AudioEngine.cycleRepeat() }, enabled = !now.isRadio) {
                    Icon(
                        if (now.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Повтор",
                        tint = if (now.repeat != Player.REPEAT_MODE_OFF && !now.isRadio) c.accent else c.textDim.copy(alpha = if (now.isRadio) 0.3f else 1f),
                    )
                }
            }

            // ---- настраиваемая нижняя панель инструментов (удержание = настроить) ----
            val voiceActive = sound.voice.ordinal != 0 || sound.pitchSemis != 0f || sound.speed != 1f
            val stemActive = sound.stemMode != StemIsolationMode.OFF
            val devEqActive = sound.deviceEqEnabled && sound.activeDeviceProfile != null
            val eqActive = stemActive || devEqActive || (sound.eqOn && (sound.gains.any { it != 0f } || sound.bass > 0f))
            val trackUri = now.track?.uri
            val hasBookmarks = trackUri != null && allBookmarks.any { it.trackUri == trackUri }
            val dockCompact = settings.dockActions.size >= 5
            val dockUltraCompact = settings.dockActions.size >= 6
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(if (dockUltraCompact) 4.dp else if (dockCompact) 6.dp else 8.dp),
            ) {
                settings.dockActions.forEach { action ->
                    val (label, active) = when (action) {
                        PlayerDockAction.VOICE -> (if (sound.voice.ordinal != 0) sound.voice.title else action.title) to voiceActive
                        PlayerDockAction.EQ -> {
                            val lbl = when {
                                stemActive -> sound.stemMode.shortTitle
                                sound.eqOn && (sound.gains.any { it != 0f } || sound.bass > 0f) -> sound.preset
                                devEqActive -> "AutoEQ"
                                else -> action.title
                            }
                            lbl to eqActive
                        }
                        PlayerDockAction.TIMER -> {
                            val lbl = when {
                                sleepAfterTrack -> "Трек"
                                sleepAt > 0 -> "${((sleepAt - System.currentTimeMillis()) / 60000).coerceAtLeast(1)} м"
                                else -> action.title
                            }
                            lbl to (sleepAt > 0 || sleepAfterTrack)
                        }
                        PlayerDockAction.OUTPUT -> action.title to (out.mode != OutputMode.AUTO)
                        PlayerDockAction.RADIO -> action.title to now.isRadio
                        PlayerDockAction.PLAYLISTS -> action.title to false
                        PlayerDockAction.QUEUE -> action.title to showQueue
                        PlayerDockAction.LYRICS -> action.title to showLyrics
                        PlayerDockAction.SPEED -> {
                            val spd = (sound.speed * 100).roundToInt() / 100f
                            val lbl = if (sound.speed != 1f) "${spd}x" else action.title
                            lbl to (sound.speed != 1f || sound.pitchSemis != 0f)
                        }
                        PlayerDockAction.VISUALIZER -> action.title to (stage == 2)
                        PlayerDockAction.BOOKMARK -> action.title to hasBookmarks
                        PlayerDockAction.NOTE -> action.title to (trackUri != null && !trackNotes[trackUri].isNullOrBlank())
                        PlayerDockAction.AMBIENCE -> action.title to sound.anyAmbience
                        PlayerDockAction.CAR_MODE -> action.title to false
                        PlayerDockAction.INFO -> action.title to false
                        PlayerDockAction.AB_LOOP -> {
                            val lbl = when {
                                ab.active -> "A-B ✓"
                                ab.aMs != null -> "A→B"
                                else -> "A-B"
                            }
                            lbl to (ab.aMs != null)
                        }
                        PlayerDockAction.BASS_BOOST -> {
                            val db = sound.bass.roundToInt()
                            (if (db > 0) "Бас+$db" else action.title) to (db > 0)
                        }
                        PlayerDockAction.STEM_MODE -> (if (stemActive) sound.stemMode.shortTitle else action.title) to stemActive
                        PlayerDockAction.NIGHT_MODE -> action.title to sound.nightMode
                        PlayerDockAction.MONO -> action.title to sound.mono
                        PlayerDockAction.NORMALIZE -> action.title to sound.normalize
                        PlayerDockAction.CROSSFADE -> action.title to settings.autoCrossfade
                        PlayerDockAction.AUDIO_QUALITY -> sound.quality.badge.substringBefore(' ') to (sound.quality == AudioQualityMode.STUDIO_FLOAT)
                        PlayerDockAction.SHUFFLE -> action.title to (now.shuffle && !now.isRadio)
                        PlayerDockAction.REPEAT -> {
                            val lbl = when (now.repeat) {
                                Player.REPEAT_MODE_ONE -> "1 трек"
                                Player.REPEAT_MODE_ALL -> "Все"
                                else -> action.title
                            }
                            lbl to (now.repeat != Player.REPEAT_MODE_OFF && !now.isRadio)
                        }
                        PlayerDockAction.AMBIENCE_TOGGLE -> (if (sound.ambienceEnabled && sound.anyAmbience) "Фон" else "Фон выкл") to (sound.ambienceEnabled && sound.anyAmbience)
                        PlayerDockAction.STAGE -> {
                            val lbl = when (stage) {
                                0 -> "Кассета"
                                1 -> "Арт"
                                2 -> "Визуал"
                                else -> "Ритм"
                            }
                            lbl to (stage != 0)
                        }
                        PlayerDockAction.NEXT_VIZ -> action.title to (stage == 2)
                        PlayerDockAction.FULLSCREEN_VIZ -> action.title to cinema
                        PlayerDockAction.RHYTHM -> action.title to (stage == 3)
                        PlayerDockAction.BPM_KEY -> {
                            val bVal = trackAnalysis?.overallBpm?.takeIf { it in 60..200 } ?: liveBpm.takeIf { it in 60..195 } ?: 0
                            (if (bVal > 0) "$bVal" else action.title) to (bVal > 0)
                        }
                        PlayerDockAction.FAVORITE -> {
                            val liked = if (now.isRadio) now.station?.id in favs else (trackUri != null && trackUri in favTracks)
                            action.title to liked
                        }
                        PlayerDockAction.ADD_PLAYLIST -> action.title to false
                        PlayerDockAction.SHARE -> action.title to false
                        PlayerDockAction.STATS -> action.title to false
                    }
                    ToolButton(
                        icon = dockActionIcon(action, out.mode),
                        label = label,
                        active = active,
                        compact = dockCompact,
                        ultraCompact = dockUltraCompact,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            when (action) {
                                PlayerDockAction.VOICE -> onOpenVoice()
                                PlayerDockAction.EQ -> onOpenEq()
                                PlayerDockAction.TIMER -> showSleep = true
                                PlayerDockAction.OUTPUT -> showOutput = true
                                PlayerDockAction.RADIO -> { onClose(); onOpenRadio() }
                                PlayerDockAction.PLAYLISTS -> { onClose(); onOpenPlaylists() }
                                PlayerDockAction.QUEUE -> if (!now.isRadio) showQueue = true else showOutput = true
                                PlayerDockAction.LYRICS -> showLyrics = true
                                PlayerDockAction.SPEED -> showSpeed = true
                                PlayerDockAction.VISUALIZER -> { vm.setPlayerStage(2); showVizPicker = true }
                                PlayerDockAction.BOOKMARK -> showBookmarks = true
                                PlayerDockAction.NOTE -> if (now.track != null) showNote = true else showLyrics = true
                                PlayerDockAction.AMBIENCE -> showAmbience = true
                                PlayerDockAction.CAR_MODE -> onOpenCarMode()
                                PlayerDockAction.INFO -> if (now.track != null) showTrackInfo = true else showOutput = true
                                PlayerDockAction.AB_LOOP -> if (!now.isRadio && dur > 0) AudioEngine.tapAbLoop()
                                PlayerDockAction.BASS_BOOST -> {
                                    val nextBass = when {
                                        sound.bass < 3f -> 6f
                                        sound.bass < 8f -> 10f
                                        else -> 0f
                                    }
                                    AudioEngine.setBass(nextBass)
                                }
                                PlayerDockAction.STEM_MODE -> {
                                    val modes = StemIsolationMode.entries
                                    AudioEngine.setStemMode(modes[(sound.stemMode.ordinal + 1) % modes.size])
                                }
                                PlayerDockAction.NIGHT_MODE -> AudioEngine.setNightMode(!sound.nightMode)
                                PlayerDockAction.MONO -> AudioEngine.setMono(!sound.mono)
                                PlayerDockAction.NORMALIZE -> AudioEngine.setNormalize(!sound.normalize)
                                PlayerDockAction.CROSSFADE -> vm.setAutoCrossfade(!settings.autoCrossfade)
                                PlayerDockAction.AUDIO_QUALITY -> {
                                    val modes = AudioQualityMode.entries
                                    AudioEngine.setAudioQuality(modes[(sound.quality.ordinal + 1) % modes.size])
                                }
                                PlayerDockAction.SHUFFLE -> if (!now.isRadio) AudioEngine.toggleShuffle()
                                PlayerDockAction.REPEAT -> if (!now.isRadio) AudioEngine.cycleRepeat()
                                PlayerDockAction.AMBIENCE_TOGGLE -> {
                                    if (!sound.anyAmbienceLayers && sound.customAmbUri.isBlank()) showAmbience = true
                                    else AudioEngine.setAmbienceEnabled(!sound.ambienceEnabled)
                                }
                                PlayerDockAction.STAGE -> vm.setPlayerStage((stage + 1) % 4)
                                PlayerDockAction.NEXT_VIZ -> {
                                    vm.setPlayerStage(2)
                                    vm.cycleVisualizer()
                                }
                                PlayerDockAction.FULLSCREEN_VIZ -> {
                                    vm.setPlayerStage(2)
                                    cinema = true
                                }
                                PlayerDockAction.RHYTHM -> vm.setPlayerStage(3)
                                PlayerDockAction.BPM_KEY -> onOpenTempo()
                                PlayerDockAction.FAVORITE -> {
                                    if (now.isRadio) now.station?.let { vm.toggleFav(it) }
                                    else now.track?.let { vm.toggleFavoriteTrack(it.uri) }
                                }
                                PlayerDockAction.ADD_PLAYLIST -> if (!now.isRadio && now.track != null) showPlaylistAdd = true
                                PlayerDockAction.SHARE -> now.track?.let { shareAudio(ctx, it) }
                                PlayerDockAction.STATS -> onOpenStats()
                            }
                        },
                        onLongClick = onCustomizeDock,
                    )
                }
            }
        }
    }

    if (showOutput) AudioOutputSheet { showOutput = false }
    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = c.surfaceSolid) {
            QueueList()
        }
    }
    if (showSleep) SleepDialog(sleepAt) { showSleep = false }
    if (showPlaylistAdd) {
        now.track?.let { tr ->
            AddToPlaylistSheet(vm = vm, track = tr, onDismiss = { showPlaylistAdd = false })
        }
    }
    if (showLyrics) LyricsSheet(vm = vm, track = now.track, posMs = pos, onDismiss = { showLyrics = false })
    if (showSpeed) QuickSpeedPitchSheet(onDismiss = { showSpeed = false })
    if (showVizPicker) VisualizerPickerSheet(vm = vm, onDismiss = { showVizPicker = false })
    if (showBookmarks) BookmarksSheet(vm = vm, track = now.track, posMs = pos, onDismiss = { showBookmarks = false })
    if (showTrackInfo) {
        now.track?.let { tr ->
            TrackInfoSheet(
                vm = vm,
                track = tr,
                onDeletePhysical = { deleteConfirmTrack = tr },
                onDismiss = { showTrackInfo = false },
            )
        }
    }
    if (showNote) {
        now.track?.let { tr ->
            TrackNoteDialog(
                track = tr,
                initialNote = trackNotes[tr.uri].orEmpty(),
                onDismiss = { showNote = false },
                onSave = { txt -> vm.saveTrackNote(tr.uri, txt); showNote = false },
            )
        }
    }
    if (showAmbience) AmbienceMixerSheet(onPickCustomMp3 = onPickAmbienceMp3) { showAmbience = false }
    if (showDesignPicker) PlayerDesignSheet(vm = vm, currentStyle = settings.style) { showDesignPicker = false }
    deleteConfirmTrack?.let { tr ->
        ConfirmPhysicalDeleteDialog(
            track = tr,
            onDismiss = { deleteConfirmTrack = null },
            onConfirm = {
                deleteConfirmTrack = null
                onClose()
                onDeletePhysical(tr)
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LoopButton(loop: AbLoop, enabled: Boolean, compact: Boolean = false) {
    val c = LocalAura.current
    val a = loop.aMs
    val b = loop.bMs
    val shape = RoundedCornerShape(8.dp)
    val actionLabel = when {
        loop.active -> "Выключить повтор фрагмента"
        a != null -> "Поставить точку B"
        else -> "Поставить точку A"
    }
    val label = when {
        a != null && b != null -> if (compact) "A-B ✓" else "A-B · ${fmtTime(a)}–${fmtTime(b)}"
        a != null -> if (compact) "A→B" else "A ${fmtTime(a)} → B"
        else -> "A-B"
    }
    val bg = when {
        loop.active -> c.accent
        a != null -> c.accentSoft
        else -> c.surface
    }
    val borderCol = if (a != null) c.accent else c.border
    val textCol = when {
        loop.active -> c.onAccent
        a != null -> c.accent
        enabled -> c.textDim
        else -> c.textDim.copy(alpha = 0.45f)
    }
    Row(
        Modifier
            .clip(shape)
            .background(bg)
            .border(c.borderWidth, borderCol, shape)
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = actionLabel,
                onClick = AudioEngine::tapAbLoop,
                onLongClick = { if (a != null) AudioEngine.clearAbLoop() },
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (a != null) {
            Box(
                Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (loop.active) c.onAccent else c.accent),
            )
        }
        Text(
            label,
            color = textCol,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LoopRange(loop: AbLoop, duration: Long, modifier: Modifier = Modifier) {
    val c = LocalAura.current
    val a = loop.aMs ?: return
    Canvas(modifier) {
        val inset = 10.dp.toPx()
        val span = (size.width - 2 * inset).coerceAtLeast(0f)
        val startX = inset + span * (a.toFloat() / duration).coerceIn(0f, 1f)
        val cy = center.y
        val tickHalf = 9.dp.toPx()
        val stroke = 2.2.dp.toPx()
        val dotR = 3.2.dp.toPx()
        val b = loop.bMs
        if (b != null) {
            val endX = inset + span * (b.toFloat() / duration).coerceIn(0f, 1f)
            val segW = (endX - startX).coerceAtLeast(2f)
            // Светящаяся подсветка зацикленного фрагмента прямо на дорожке
            drawRoundRect(
                c.accent.copy(alpha = 0.28f),
                Offset(startX, cy - 6.dp.toPx()),
                Size(segW, 12.dp.toPx()),
                CornerRadius(6.dp.toPx()),
            )
            drawLine(c.accent, Offset(startX, cy), Offset(endX, cy), 4.dp.toPx(), StrokeCap.Round)
            // Маркер B
            drawLine(c.accent, Offset(endX, cy - tickHalf), Offset(endX, cy + tickHalf), stroke, StrokeCap.Round)
            drawCircle(c.accent, dotR, Offset(endX, cy - tickHalf))
            drawCircle(c.onAccent, dotR * 0.45f, Offset(endX, cy - tickHalf))
        }
        // Маркер A
        drawLine(c.accent, Offset(startX, cy - tickHalf), Offset(startX, cy + tickHalf), stroke, StrokeCap.Round)
        drawCircle(c.accent, dotR, Offset(startX, cy - tickHalf))
        drawCircle(c.onAccent, dotR * 0.45f, Offset(startX, cy - tickHalf))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier,
    compact: Boolean = false,
    ultraCompact: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
) {
    val c = LocalAura.current
    val shape = RoundedCornerShape(c.controlRadius)
    val bgBrush = when {
        c.style == UiStyle.RETRO_ANALOG && active -> Brush.verticalGradient(listOf(Color(0xFF3E3A35), Color(0xFF282522)))
        c.style == UiStyle.RETRO_ANALOG -> Brush.verticalGradient(listOf(Color(0xFFD5D1C8), Color(0xFFB3AEA4)))
        c.style == UiStyle.CYBER_OLED && active -> Brush.verticalGradient(listOf(Color(0xFF280D29), Color(0xFF0E0818)))
        active -> SolidColor(c.accentSoft)
        else -> SolidColor(c.surface)
    }
    val borderBrush = when {
        c.style == UiStyle.CYBER_OLED && active -> Brush.horizontalGradient(listOf(Color(0xFF22D3EE), Color(0xFFD946EF)))
        active -> SolidColor(c.accent)
        c.style == UiStyle.RETRO_ANALOG -> Brush.verticalGradient(listOf(Color(0xFFEAE6DE), Color(0xFF6B675F)))
        else -> SolidColor(c.border)
    }
    val iconTint = when {
        c.style == UiStyle.RETRO_ANALOG && active -> Color(0xFFFF9352)
        active -> c.accent
        else -> c.textDim
    }
    val textTint = when {
        c.style == UiStyle.RETRO_ANALOG && active -> Color(0xFFFFB27A)
        active -> c.accent
        else -> c.text
    }
    Column(
        modifier
            .clip(shape)
            .background(bgBrush)
            .border(if (active && (c.style == UiStyle.CYBER_OLED || c.style == UiStyle.GLASS)) 1.5.dp else c.borderWidth, borderBrush, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = if (ultraCompact) 7.dp else 8.dp, horizontal = if (ultraCompact) 1.dp else if (compact) 2.dp else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, label, tint = iconTint, modifier = Modifier.size(if (ultraCompact) 16.dp else if (compact) 18.dp else 19.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = if (ultraCompact) 9.sp else if (compact) 10.sp else 11.sp,
            color = textTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDesignSheet(vm: MainViewModel, currentStyle: UiStyle, onDismiss: () -> Unit) {
    val c = LocalAura.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceSolid) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Дизайн плеера", style = MaterialTheme.typography.titleLarge, color = c.text)
            Text("Выберите один из 4 фирменных стилей оформления кассеты, кнопок и эквалайзера", style = MaterialTheme.typography.bodySmall, color = c.textDim)
            UiStyle.signatureDesigns.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { design ->
                        PlayerDesignCard(
                            design = design,
                            selected = currentStyle == design,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                vm.applyPlayerDesign(design)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerDesignCard(design: UiStyle, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalAura.current
    val shape = RoundedCornerShape(16.dp)
    val bgA = when (design) {
        UiStyle.GLASS -> Color(0xFF141320)
        UiStyle.RETRO_ANALOG -> Color(0xFFD2CEC5)
        UiStyle.LIGHT_MINIMAL -> Color(0xFFFCF8F5)
        else -> Color(0xFF000000)
    }
    val bgB = when (design) {
        UiStyle.GLASS -> Color(0xFF281828)
        UiStyle.RETRO_ANALOG -> Color(0xFFA7A298)
        UiStyle.LIGHT_MINIMAL -> Color(0xFFF3EAE5)
        else -> Color(0xFF080A14)
    }
    val cassBg = when (design) {
        UiStyle.GLASS -> Color(0xFF252438)
        UiStyle.RETRO_ANALOG -> Color(0xFF1E2024)
        UiStyle.LIGHT_MINIMAL -> Color(0xFFFFFFFF)
        else -> Color(0xFF090E1D)
    }
    val accentA = when (design) {
        UiStyle.GLASS -> Color(0xFFEF627F)
        UiStyle.RETRO_ANALOG -> Color(0xFFE86A42)
        UiStyle.LIGHT_MINIMAL -> Color(0xFFEA8A7F)
        else -> Color(0xFF22D3EE)
    }
    val accentB = when (design) {
        UiStyle.GLASS -> Color(0xFFFF9BB0)
        UiStyle.RETRO_ANALOG -> Color(0xFFFFB24A)
        UiStyle.LIGHT_MINIMAL -> Color(0xFFF5C0B8)
        else -> Color(0xFFD946EF)
    }
    val titleCol = when (design) {
        UiStyle.RETRO_ANALOG -> Color(0xFF1A1917)
        UiStyle.LIGHT_MINIMAL -> Color(0xFF231D1A)
        else -> Color.White
    }
    Column(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(bgA, bgB)))
            .border(if (selected) 2.2.dp else 1.dp, if (selected) accentA else c.border, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Мини-превью кассеты и кнопки Play
        Box(
            Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(cassBg)
                .border(1.2.dp, Brush.horizontalGradient(listOf(accentA, accentB)), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(accentA.copy(alpha = 0.25f)).border(2.dp, accentA, CircleShape))
                Box(Modifier.size(16.dp).clip(CircleShape).background(accentB.copy(alpha = 0.25f)).border(2.dp, accentB, CircleShape))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(design.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = titleCol, maxLines = 1)
                Text(
                    when (design) {
                        UiStyle.GLASS -> "Матовое стекло"
                        UiStyle.RETRO_ANALOG -> "Металл + VU"
                        UiStyle.LIGHT_MINIMAL -> "Светлый стиль"
                        else -> "Неон + OLED"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = titleCol.copy(alpha = 0.72f),
                    maxLines = 1,
                )
            }
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accentA, accentB))),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                } else {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun RadioBitrateRow(now: NowPlaying) {
    val c = LocalAura.current
    val st = now.station ?: return
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFDC2626))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StatusDot(Color.White, size = 6.dp)
                Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(10.dp))
            Text("Битрейт потока:", style = MaterialTheme.typography.labelMedium, color = c.textDim)
        }
        Row(
            Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            st.streams.forEach { s ->
                val text = (if (s.bitrate > 0) "${s.bitrate} кбит/с" else "Авто") +
                    if (s.codec.isNotBlank()) " · ${s.codec}" else ""
                FlatChip(
                    text = text,
                    selected = s.url == now.stream?.url,
                    onClick = { if (s.url != now.stream?.url) AudioEngine.playStation(st, s) },
                )
            }
        }
    }
}

@Composable
private fun QueueList() {
    val c = LocalAura.current
    val now by AudioEngine.now.collectAsState()
    val q = remember(now.count, now.index) { AudioEngine.queue() }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (now.index - 2).coerceAtLeast(0))
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text("Очередь воспроизведения · ${q.size}", style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.padding(bottom = 10.dp))
        LazyColumn(state = state, modifier = Modifier.height(440.dp)) {
            itemsIndexed(q) { i, t ->
                val cur = i == now.index
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(c.controlRadius))
                        .background(if (cur) c.accentSoft else Color.Transparent)
                        .clickable { AudioEngine.jumpTo(i) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtThumb(t.uri, t.title, size = 42.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(t.title, color = if (cur) c.accent else c.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.artist, color = c.textDim, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (cur) Icon(Icons.Rounded.GraphicEq, null, tint = c.accent)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SleepDialog(sleepAt: Long, onDismiss: () -> Unit) {
    val c = LocalAura.current
    val sleepAfterTrack by AudioEngine.sleepAfterTrack.collectAsState()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceSolid,
        title = { Text("Таймер сна", color = c.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    sleepAfterTrack -> Text("Пауза сразу после окончания текущего трека", color = c.accent, fontWeight = FontWeight.SemiBold)
                    sleepAt > 0 -> {
                        val left = ((sleepAt - System.currentTimeMillis()) / 60000).coerceAtLeast(1)
                        Text("Остановка через ~$left мин", color = c.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text("Музыка плавно затихнет и встанет на паузу.", color = c.textDim, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 15, 30, 45, 60, 90).forEach { m ->
                        FlatChip("$m мин", false, onClick = { AudioEngine.setSleep(m); onDismiss() })
                    }
                }
                FlatChip(
                    text = "В конце текущего трека",
                    selected = sleepAfterTrack,
                    onClick = { AudioEngine.setSleepAfterTrack(!sleepAfterTrack); onDismiss() },
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
        dismissButton = {
            if (sleepAt > 0 || sleepAfterTrack) {
                TextButton(onClick = {
                    AudioEngine.setSleep(0)
                    AudioEngine.setSleepAfterTrack(false)
                    onDismiss()
                }) { Text("Выключить") }
            }
        },
    )
}
