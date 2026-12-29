package io.github.grapedjuice.ytmrs.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.innertube.LyricsSync
import io.github.grapedjuice.ytmrs.innertube.Thumb
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.QueueItem
import io.github.grapedjuice.ytmrs.player.QueueView
import io.github.grapedjuice.ytmrs.player.SourceKind
import io.github.grapedjuice.ytmrs.player.toTrack
import io.github.grapedjuice.ytmrs.ui.Cover
import io.github.grapedjuice.ytmrs.ui.Follow
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LyricsOptions
import io.github.grapedjuice.ytmrs.ui.LyricsPane
import io.github.grapedjuice.ytmrs.ui.LyricsTiming
import io.github.grapedjuice.ytmrs.ui.PlaceIcons
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.lyricsClock
import io.github.grapedjuice.ytmrs.ui.np.NowPlayingBackdrop
import io.github.grapedjuice.ytmrs.ui.np.PDim
import io.github.grapedjuice.ytmrs.ui.np.PText
import io.github.grapedjuice.ytmrs.ui.np.formatTime
import io.github.grapedjuice.ytmrs.ui.openPlayOn
import io.github.grapedjuice.ytmrs.ui.rememberSongLyrics
import io.github.grapedjuice.ytmrs.ui.tight
import kotlinx.coroutines.delay

private enum class TvRightPane { Lyrics, Queue }

private const val TV_SEEK_STEP_MS = 10_000L

/**
 * Fullscreen 16:9 Android TV Now Playing screen designed for D-pad remote controls.
 * Left column: large cover art, song info, Like, D-pad seek bar, transport controls, pane toggles.
 * Right column: live word-synced Lyrics or scrollable Up Next queue.
 */
@Composable
internal fun TvNowPlaying(
    ui: Ui,
    state: PlayerState,
    queue: QueueView,
    awake: Boolean,
) {
    val player = ui.player
    val theme = Ytm.theme
    val empty = state.mediaId == null
    val song = rememberSongLyrics(ui, queue, up = awake)
    val options = song?.shown ?: LyricsOptions()
    val lyrics = song?.lyrics
    val sync = lyrics?.let { LyricsTiming.shownSync(it, options.wordSync) } ?: LyricsSync.None
    val clock = lyricsClock(state, awake && state.isPlaying && sync != LyricsSync.None, player::positionMs)
    val follow = remember(song?.track?.id, lyrics?.provider) { Follow() }
    val liked by ui.library.liked.collectAsState()
    val source by player.source.collectAsState()
    var rightPane by remember { mutableStateOf(TvRightPane.Lyrics) }

    val playFocus = remember { FocusRequester() }
    LaunchedEffect(awake) {
        if (awake) {
            delay(150)
            runCatching { playFocus.requestFocus() }
        }
    }

    Box(Modifier.fillMaxSize()) {
        NowPlayingBackdrop(theme, moving = awake && state.isPlaying, modifier = Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 40.dp, vertical = 22.dp),
        ) {
            // Top bar
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TvIconButton(
                    icon = Icons.ArrowLeft,
                    description = stringResource(R.string.close_now_playing),
                    size = 44.dp,
                    iconSize = 22.dp,
                    onClick = ui::closeNowPlaying,
                )
                Column(Modifier.weight(1f)) {
                    val label = when (source?.kind) {
                        SourceKind.Playlist -> R.string.playing_from_playlist
                        SourceKind.Album -> R.string.playing_from_album
                        SourceKind.Radio -> R.string.playing_from_radio
                        SourceKind.Artist -> R.string.playing_from_artist
                        SourceKind.Songs -> R.string.playing_from
                        null -> R.string.now_playing
                    }
                    Text(
                        text = stringResource(label).uppercase(),
                        color = PDim,
                        style = tight(11.sp, FontWeight.SemiBold, letterSpacing = 0.09.em),
                        maxLines = 1,
                    )
                    val subtitle = state.computer?.name ?: source?.name
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = PText,
                            style = tight(16.sp, FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                TvChipButton(
                    icon = PlaceIcons.Cast,
                    label = stringResource(R.string.play_on),
                    selected = false,
                    onClick = { ui.openPlayOn() },
                )
                TvIconButton(
                    icon = Icons.MoreH,
                    description = stringResource(R.string.more_options),
                    size = 44.dp,
                    iconSize = 22.dp,
                    enabled = queue.current != null,
                    onClick = { queue.current?.let { ui.openMenu(it.item.toTrack(), player = true) } },
                )
            }

            Spacer(Modifier.height(18.dp))

            // Main 2-column TV stage
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 1280.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // LEFT COLUMN: Cover + Metadata + Seek bar + Transport + Toggle
                BoxWithConstraints(
                    Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                ) {
                    val coverSize = minOf(maxWidth * 0.85f, maxHeight - 250.dp).coerceIn(140.dp, 320.dp)
                    val thumbs = queue.current?.item?.toTrack()?.thumbs
                        ?: state.artworkUri?.let { listOf(Thumb(it, 600, 600)) }.orEmpty()

                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Cover(
                            thumbs = thumbs,
                            size = coverSize,
                            modifier = Modifier.size(coverSize),
                            shape = Ytm.corners.cover(14),
                        )
                        Spacer(Modifier.height(18.dp))
                        // Title, Artist, Like
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (empty) stringResource(R.string.nothing_playing) else state.title.orEmpty(),
                                    color = PText,
                                    style = tight(24.sp, FontWeight.ExtraBold, letterSpacing = (-0.02).em),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = state.artist.orEmpty(),
                                    color = PDim,
                                    style = tight(15.sp, FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            val isLiked = state.computer?.liked ?: (state.mediaId != null && state.mediaId in liked)
                            TvIconButton(
                                icon = if (isLiked) Icons.HeartFilled else Icons.Heart,
                                description = stringResource(if (isLiked) R.string.unlike else R.string.like),
                                tint = if (isLiked) Ytm.accentText else PText,
                                size = 44.dp,
                                iconSize = 22.dp,
                                enabled = !empty,
                                onClick = {
                                    if (state.computer != null) player.toggleLikeThere()
                                    else queue.current?.item?.toTrack()?.let { t -> ui.library.toggleLike(t) { ui.toast(ui.string(it)) } }
                                },
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // D-pad controllable seek bar (Left/Right = -10s/+10s, OK = Play/Pause)
                        TvSeekBar(
                            state = state,
                            awake = awake,
                            position = player::positionMs,
                            seekTo = player::seekTo,
                            togglePlayPause = player::togglePlayPause,
                        )

                        Spacer(Modifier.height(14.dp))

                        // Transport row
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TvIconButton(
                                icon = Icons.ShuffleL,
                                description = stringResource(R.string.shuffle),
                                tint = if (state.shuffle && !empty) Ytm.accentText else PText,
                                size = 44.dp,
                                iconSize = 22.dp,
                                enabled = !empty,
                                onClick = player::toggleShuffle,
                            )
                            TvIconButton(
                                icon = Icons.SkipBack,
                                description = stringResource(R.string.previous),
                                size = 50.dp,
                                iconSize = 26.dp,
                                enabled = !empty,
                                onClick = player::previousSong,
                            )
                            TvPlayPauseButton(
                                playing = state.playWhenReady,
                                enabled = !empty,
                                focusRequester = playFocus,
                                onClick = player::togglePlayPause,
                            )
                            TvIconButton(
                                icon = Icons.SkipForward,
                                description = stringResource(R.string.next),
                                size = 50.dp,
                                iconSize = 26.dp,
                                enabled = !empty && state.hasNext,
                                onClick = player::next,
                            )
                            val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
                            TvIconButton(
                                icon = Icons.Repeat,
                                description = stringResource(
                                    when (state.repeatMode) {
                                        Player.REPEAT_MODE_ONE -> R.string.repeat_one
                                        Player.REPEAT_MODE_ALL -> R.string.repeat_all
                                        else -> R.string.repeat
                                    },
                                ),
                                tint = if (repeatActive && !empty) Ytm.accentText else PText,
                                size = 44.dp,
                                iconSize = 22.dp,
                                enabled = !empty,
                                onClick = player::cycleRepeat,
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        // Right pane switch pills
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TvChipButton(
                                icon = Icons.Mic,
                                label = stringResource(R.string.lyrics),
                                selected = rightPane == TvRightPane.Lyrics,
                                onClick = { rightPane = TvRightPane.Lyrics },
                            )
                            TvChipButton(
                                icon = Icons.ListMusic,
                                label = stringResource(R.string.up_next),
                                selected = rightPane == TvRightPane.Queue,
                                onClick = { rightPane = TvRightPane.Queue },
                            )
                        }
                    }
                }

                // RIGHT COLUMN: Live Synced Lyrics or Up Next queue
                Box(
                    Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = if (Ytm.light) 0.06f else 0.24f))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    when (rightPane) {
                        TvRightPane.Lyrics -> {
                            LyricsPane(
                                song = song,
                                sync = sync,
                                options = options,
                                clock = clock,
                                playing = awake && state.isPlaying,
                                jumps = state.jumps,
                                sheetOpen = false,
                                follow = follow,
                                seekTo = player::seekTo,
                                modifier = Modifier.fillMaxSize(),
                                margin = 4.dp,
                            )
                        }
                        TvRightPane.Queue -> {
                            TvQueuePane(
                                queue = queue,
                                onPick = { item -> player.skipTo(item.index) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvSeekBar(
    state: PlayerState,
    awake: Boolean,
    position: () -> Long,
    seekTo: (Long) -> Unit,
    togglePlayPause: () -> Unit,
) {
    var posMs by remember { mutableLongStateOf(position()) }
    LaunchedEffect(awake, state.isPlaying, state.mediaId, state.jumps) {
        while (awake) {
            posMs = position().coerceAtLeast(0L)
            if (!state.isPlaying) break
            delay(500)
        }
    }
    val duration = state.durationMs.coerceAtLeast(0L)
    val fraction = if (duration > 0L) (posMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    val shape = RoundedCornerShape(10.dp)
    val interaction = remember { MutableInteractionSource() }

    Column(
        Modifier
            .fillMaxWidth()
            .tvFocusRing(shape = shape, color = Color.White, borderWidth = 2.dp, scaleOnFocus = 1.02f)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || duration <= 0L) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        val next = (position() - TV_SEEK_STEP_MS).coerceAtLeast(0L)
                        seekTo(next)
                        posMs = next
                        true
                    }
                    Key.DirectionRight -> {
                        val next = (position() + TV_SEEK_STEP_MS).coerceAtMost(duration)
                        seekTo(next)
                        posMs = next
                        true
                    }
                    else -> false
                }
            }
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = togglePlayPause)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(PText.copy(alpha = 0.25f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Ytm.accentText),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(posMs), color = PDim, style = tight(12.sp, FontWeight.Medium))
            if (duration > 0L) {
                Text(formatTime(duration), color = PDim, style = tight(12.sp, FontWeight.Medium))
            }
        }
    }
}

@Composable
private fun TvPlayPauseButton(
    playing: Boolean,
    enabled: Boolean,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val desc = stringResource(if (playing) R.string.pause else R.string.play)
    Box(
        modifier = Modifier
            .size(68.dp)
            .focusRequester(focusRequester)
            .tvFocusRing(shape = shape, color = Color.White, borderWidth = 3.dp, scaleOnFocus = 1.08f)
            .clip(shape)
            .background(if (enabled) Ytm.accent else Ytm.accent.copy(alpha = 0.4f))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (playing) Icons.PauseSolid else Icons.PlaySolid,
            contentDescription = desc,
            tint = Ytm.onAccent,
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
private fun TvIconButton(
    icon: ImageVector,
    description: String,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    tint: Color = PText,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .tvFocusRing(shape = CircleShape, color = Color.White, borderWidth = 2.5.dp, scaleOnFocus = 1.1f)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun TvChipButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val interaction = remember { MutableInteractionSource() }
    val bg = if (selected) Ytm.accent else Color.White.copy(alpha = 0.12f)
    val fg = if (selected) Ytm.onAccent else PText
    Row(
        modifier = Modifier
            .tvFocusRing(shape = shape, color = Color.White, borderWidth = 2.dp, scaleOnFocus = 1.05f)
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(text = label, color = fg, style = tight(13.sp, FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun TvQueuePane(
    queue: QueueView,
    onPick: (QueueItem) -> Unit,
) {
    val upcoming = remember(queue) { (queue.user + queue.rest).filterNot { it.hidden } }
    Column(Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.up_next),
            color = PText,
            style = tight(20.sp, FontWeight.ExtraBold),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        )
        if (upcoming.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.nothing_playing), color = PDim, style = tight(14.sp, FontWeight.Medium))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(upcoming, key = { "${it.index}:${it.id}" }) { item ->
                    val shape = RoundedCornerShape(12.dp)
                    val interaction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusRing(shape = shape, color = Ytm.accentText, borderWidth = 2.dp, scaleOnFocus = 1.02f)
                            .clip(shape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable(interactionSource = interaction, indication = null, role = Role.Button) { onPick(item) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val thumbs = item.artwork?.let { listOf(Thumb(it, 160, 160)) }.orEmpty()
                        Cover(thumbs, 44.dp, Modifier.size(44.dp), Ytm.corners.thumb(8))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = PText,
                                style = tight(15.sp, FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.artist,
                                color = PDim,
                                style = tight(13.sp, FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
