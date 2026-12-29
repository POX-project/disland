/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.expanded

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.poxproject.disland.R
import io.github.poxproject.disland.service.lyrics.LrcLibLyricsService
import io.github.poxproject.disland.service.lyrics.SongLyrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.di.DislandRepositories
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.ui.WavyMusicSeekBar
import io.github.poxproject.disland.ui.bounceClick
import io.github.poxproject.disland.util.runCatchingLogged
import kotlin.math.sin
import kotlin.math.cos

@Composable
fun MusicExpanded(
    notification: IslandNotification?,
    bottomPadding: Dp,
    settings: DislandSettings = DislandSettings.Default
) {
    val context = LocalContext.current
    val positionMs = notification?.mediaPositionMs
    val durationMs = notification?.mediaDurationMs
    
    val controller = remember(notification?.mediaToken) {
        notification?.mediaToken?.let { token ->
            runCatchingLogged("MusicExpanded", "Failed to create MediaController") {
                android.media.session.MediaController(context, token)
            }
        }
    }

    val getEstimatedPosition = remember {
        { ctrl: android.media.session.MediaController?, fallbackPos: Long? ->
            val state = ctrl?.playbackState
            if (state != null && state.state == android.media.session.PlaybackState.STATE_PLAYING) {
                val elapsed = android.os.SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
                (state.position + (elapsed * state.playbackSpeed).toLong()).coerceAtLeast(0L)
            } else {
                state?.position ?: fallbackPos ?: 0L
            }
        }
    }

    var lastSeekTimeMs by remember { mutableStateOf(0L) }

    var localIsPlaying by remember(notification?.key, notification?.mediaIsPlaying) {
        mutableStateOf(notification?.mediaIsPlaying == true)
    }

    var livePositionMs by remember(positionMs, controller) {
        mutableStateOf(getEstimatedPosition(controller, positionMs))
    }

    var showLyrics by remember { mutableStateOf(false) }
    var songLyrics by remember(notification?.title, notification?.text) {
        mutableStateOf<SongLyrics?>(null)
    }
    var isLyricsLoading by remember(notification?.title, notification?.text) {
        mutableStateOf(false)
    }

    LaunchedEffect(notification?.title, notification?.text, settings.allowNetworkChecks) {
        val track = notification?.title.orEmpty()
        val artist = notification?.text.orEmpty()
        // Feature-preserving: lyrics still fetch fully when user opts in via allowNetworkChecks.
        // When opted out, skip network entirely (no silent exfiltration), keep player usable.
        if (track.isNotBlank() && settings.allowNetworkChecks) {
            isLyricsLoading = true
            songLyrics = LrcLibLyricsService.getLyrics(
                trackName = track,
                artistName = artist,
                durationSeconds = durationMs?.let { it / 1000.0 }
            )
            isLyricsLoading = false
        } else {
            songLyrics = null
            isLyricsLoading = false
        }
    }

    if (localIsPlaying) {
        LaunchedEffect(controller, positionMs) {
            while (true) {
                if (System.currentTimeMillis() - lastSeekTimeMs > 1500L) {
                    livePositionMs = getEstimatedPosition(controller, positionMs)
                }
                kotlinx.coroutines.delay(30) // 30ms for 33fps smooth progress sliding
            }
        }
    }

    val progress = when {
        durationMs != null && durationMs > 0 ->
            (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        notification?.progressMax?.let { it > 0 } == true ->
            (notification.progress.toFloat() / notification.progressMax.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    val getRepeatModeReflect = remember {
        { ctrl: android.media.session.MediaController? ->
            if (ctrl != null) {
                var mode = -1
                
                // 1. Try AndroidX repeat mode extras first (highly accurate for modern apps like Spotify/YT Music)
                val extras = ctrl.extras
                if (extras != null && extras.containsKey("androidx.media.MediaSessionCompat.Extras.KEY_REPEAT_MODE")) {
                    mode = extras.getInt("androidx.media.MediaSessionCompat.Extras.KEY_REPEAT_MODE", -1)
                }
                
                // 2. Try standard framework repeat mode if extras not found or invalid
                if (mode == -1) {
                    mode = runCatchingLogged("MusicExpanded", "Failed to getRepeatMode via reflection") {
                        val method = ctrl.javaClass.getMethod("getRepeatMode")
                        method.invoke(ctrl) as Int
                    } ?: -1
                }
                
                // 3. Try custom action states fallback
                if (mode == -1 || mode == 0) {
                    val customActions = ctrl.playbackState?.customActions.orEmpty()
                    val activeRepeatAction = customActions.firstOrNull { action ->
                        val actionName = action.action.lowercase()
                        actionName.contains("repeat") || actionName.contains("loop")
                    }
                    if (activeRepeatAction != null) {
                        val title = activeRepeatAction.name.toString().lowercase()
                        if (title.contains("one") || title.contains("single") || title.contains("track")) {
                            mode = 1 // loop one
                        } else if (title.contains("all") || title.contains("playlist") || title.contains("on") || title.contains("enable")) {
                            mode = 2 // loop all
                        } else {
                            mode = 0
                        }
                    }
                }
                if (mode == -1) 0 else mode
            } else {
                0
            }
        }
    }

    val getIsHeartedReflect = remember {
        { metadata: android.media.MediaMetadata? ->
            if (metadata != null) {
                runCatchingLogged("MusicExpanded", "Failed to get isHearted rating") {
                    val rating = metadata.getRating(android.media.MediaMetadata.METADATA_KEY_USER_RATING)
                    if (rating != null) {
                        val method = rating.javaClass.getMethod("isHearted")
                        method.invoke(rating) as Boolean
                    } else {
                        false
                    }
                } ?: false
            } else {
                false
            }
        }
    }

    val resolveLikeState = remember(getIsHeartedReflect) {
        { ctrl: android.media.session.MediaController? ->
            if (ctrl != null) {
                val ratingIsHearted = getIsHeartedReflect(ctrl.metadata)
                if (ratingIsHearted) {
                    true
                } else {
                    val customActions = ctrl.playbackState?.customActions.orEmpty()
                    customActions.any { action ->
                        val actionName = action.action.lowercase()
                        val title = action.name.toString().lowercase()
                        actionName.contains("unlike") || actionName.contains("remove") ||
                        title.contains("unlike") || title.contains("remove")
                    }
                }
            } else {
                false
            }
        }
    }

    var isLiked by remember(notification?.key) { mutableStateOf(false) }
    var localIsLiked by remember(notification?.key, isLiked) {
        mutableStateOf(isLiked)
    }
    var repeatMode by remember(notification?.key) { mutableStateOf(0) }

    DisposableEffect(controller) {
        if (controller == null) return@DisposableEffect onDispose {}
        val callback = object : android.media.session.MediaController.Callback() {
            override fun onPlaybackStateChanged(state: android.media.session.PlaybackState?) {
                repeatMode = getRepeatModeReflect(controller)
                isLiked = resolveLikeState(controller)
            }
            override fun onMetadataChanged(metadata: android.media.MediaMetadata?) {
                isLiked = resolveLikeState(controller)
            }
            override fun onExtrasChanged(extras: android.os.Bundle?) {
                repeatMode = getRepeatModeReflect(controller)
            }
            override fun onQueueChanged(queue: MutableList<android.media.session.MediaSession.QueueItem>?) {
                repeatMode = getRepeatModeReflect(controller)
            }
            // Public method invoked by platform dynamically at runtime via reflection
            @Suppress("unused")
            fun onRepeatModeChanged(mode: Int) {
                repeatMode = mode
            }
        }
        repeatMode = getRepeatModeReflect(controller)
        isLiked = resolveLikeState(controller)
        controller.registerCallback(callback)
        onDispose {
            controller.unregisterCallback(callback)
        }
    }

    val toggleLike = {
        val newLike = !localIsLiked
        localIsLiked = newLike
        if (controller != null) {
            runCatchingLogged("MusicExpanded", "Failed to toggleLike / setRating") {
                val customActions = controller.playbackState?.customActions.orEmpty()
                val likeAction = customActions.firstOrNull { action ->
                    val actionName = action.action.lowercase()
                    val title = action.name.toString().lowercase()
                    actionName.contains("like") || actionName.contains("favorite") ||
                    title.contains("like") || title.contains("favorite")
                }
                if (likeAction != null) {
                    controller.transportControls.sendCustomAction(likeAction.action, null)
                } else {
                    // Doing both would toggle twice in players that support both.
                    controller.transportControls.setRating(android.media.Rating.newHeartRating(newLike))
                }
            }
        }
    }

    val toggleLoop = {
        val nextMode = when (repeatMode) {
            0 -> 1 // REPEAT_MODE_NONE -> REPEAT_MODE_ONE (Repeat One)
            1 -> 2 // REPEAT_MODE_ONE -> REPEAT_MODE_ALL (Repeat All)
            2 -> 0 // REPEAT_MODE_ALL -> REPEAT_MODE_NONE (None)
            else -> 1
        }
        repeatMode = nextMode
        if (controller != null) {
            var standardInvoked = false
            runCatchingLogged("MusicExpanded", "Failed to setRepeatMode standard") {
                // 1. Try framework standard repeat mode setter via reflection
                val transportControls = controller.transportControls
                val method = transportControls.javaClass.getMethod("setRepeatMode", Int::class.javaPrimitiveType)
                method.invoke(transportControls, nextMode)
                standardInvoked = true
            }
            
            if (!standardInvoked) {
                runCatchingLogged("MusicExpanded", "Failed to setRepeatMode custom action fallback") {
                    // 2. Custom repeat toggle action fallback (only when standard method cannot be resolved)
                    val customActions = controller.playbackState?.customActions.orEmpty()
                    val repeatAction = customActions.firstOrNull { action ->
                        val actionName = action.action.lowercase()
                        val title = action.name.toString().lowercase()
                        actionName.contains("repeat") || actionName.contains("loop") ||
                        title.contains("repeat") || title.contains("loop")
                    }
                    if (repeatAction != null) {
                        controller.transportControls.sendCustomAction(repeatAction.action, null)
                    }
                }
            }
        }
    }

    val metadataArtwork = remember(controller, controller?.metadata) {
        val meta = controller?.metadata
        if (meta != null) {
            runCatchingLogged("MusicExpanded", "Failed to extract metadata artwork") {
                meta.getBitmap(android.media.MediaMetadata.METADATA_KEY_ART)
                    ?: meta.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta.getBitmap(android.media.MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            }
        } else null
    }

    val artwork = notification?.largeIcon ?: metadataArtwork ?: notification?.icon

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        if (settings.enableMusicArtworkBackground && artwork != null) {
            Image(
                bitmap = artwork.asImageBitmap(),
                contentDescription = "Album artwork background",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 0.45f }
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(
                    start = settings.expandedContentHorizontalPadding.dp,
                    top = settings.expandedContentVerticalPadding.dp,
                    end = settings.expandedContentHorizontalPadding.dp,
                    bottom = bottomPadding
                )
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (artwork != null) {
                Image(
                    bitmap = artwork.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(settings.musicVisualizerColor))
                        .padding(8.dp)
                )
            }
                Column(Modifier.weight(1f)) {
                    Text(
                        notification?.title?.takeIf { it.isNotBlank() } ?: "Song",
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        notification?.text?.takeIf { it.isNotBlank() } ?: notification?.appName ?: "Artist",
                        color = Color(0xFFD5DAE0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp
                    )
                }

                // Apple Music-style Lyrics Toggle Button
                val hasLyrics = songLyrics?.syncedLines?.isNotEmpty() == true
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (showLyrics) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else Color.White.copy(alpha = 0.12f)
                        )
                        .bounceClick {
                            showLyrics = !showLyrics
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = "Lyrics",
                        tint = if (showLyrics) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val activeLyricIndex = remember(songLyrics, livePositionMs) {
                songLyrics?.syncedLines?.let {
                    LrcLibLyricsService.getCurrentLineIndex(it, livePositionMs)
                } ?: -1
            }

            // Compact 1-line dynamic lyric preview when lyrics panel is closed
            if (!showLyrics && activeLyricIndex >= 0 && activeLyricIndex < (songLyrics?.syncedLines?.size ?: 0)) {
                val currentLineText = songLyrics?.syncedLines?.get(activeLyricIndex)?.text.orEmpty()
                if (currentLineText.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "“$currentLineText”",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLyrics = true }
                    )
                }
            }

            val seekToLyric: (Long) -> Unit = { targetMs ->
                livePositionMs = targetMs
                lastSeekTimeMs = System.currentTimeMillis()
                if (controller != null) {
                    runCatchingLogged("MusicExpanded", "Failed to seekTo position") {
                        controller.transportControls.seekTo(targetMs)
                    }
                }
            }

            // If lyrics should be above controls: render here
            if (!settings.showLyricsUnderControls && showLyrics) {
                Spacer(Modifier.height(8.dp))
                SyncedLyricsView(
                    showLyrics = showLyrics,
                    isLyricsLoading = isLyricsLoading,
                    songLyrics = songLyrics,
                    activeLyricIndex = activeLyricIndex,
                    onSeek = seekToLyric
                )
            }
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(formatDuration(livePositionMs), color = Color.White, fontSize = 10.sp)
            WavyMusicSeekBar(
                progress = progress,
                isPlaying = localIsPlaying,
                onSeek = { newProgress ->
                    if (durationMs != null && durationMs > 0) {
                        val newPosition = (newProgress * durationMs).toLong()
                        livePositionMs = newPosition
                        lastSeekTimeMs = System.currentTimeMillis()
                        DislandRepositories.notificationRepository(context).resetTimer()
                        if (controller != null) {
                            runCatchingLogged("MusicExpanded", "Failed to seekTo position") {
                                controller.transportControls.seekTo(newPosition)
                            }
                        } else {
                            notification?.packageName?.let { pkg ->
                                DislandRepositories.notificationRepository(context).sendCommand(
                                    io.github.poxproject.disland.data.DislandCommand.SeekTo(pkg, newPosition)
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Text(formatDuration(durationMs), color = Color.White, fontSize = 10.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Song Like Button (left of skip previous)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .bounceClick {
                        DislandRepositories.notificationRepository(context).resetTimer()
                        toggleLike()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (localIsLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.island_music_like),
                    tint = if (localIsLiked) Color(0xFFFF4B72) else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            
            // 2. Skip Previous Button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .bounceClick {
                        DislandRepositories.notificationRepository(context).resetTimer()
                        if (controller != null) {
                            runCatchingLogged("MusicExpanded", "Failed to skipToPrevious") {
                                controller.transportControls.skipToPrevious()
                            }
                        } else {
                            notification.sendFirstAction(context, "previous", "prev", "rewind")
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.island_music_previous), tint = Color.White)
            }
            Spacer(Modifier.width(16.dp))
            
            // 3. Play/Pause Button
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .bounceClick {
                        DislandRepositories.notificationRepository(context).resetTimer()
                        val targetState = !localIsPlaying
                        localIsPlaying = targetState
                        if (controller != null) {
                            runCatchingLogged("MusicExpanded", "Failed to play/pause") {
                                if (targetState) {
                                    controller.transportControls.play()
                                } else {
                                    controller.transportControls.pause()
                                }
                            }
                        } else {
                            notification.sendFirstAction(context, *(if (targetState) arrayOf("play", "resume") else arrayOf("pause", "stop")), "play", "pause")
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (localIsPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (localIsPlaying) R.string.island_music_pause else R.string.island_music_play),
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            
            // 4. Skip Next Button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .bounceClick {
                        DislandRepositories.notificationRepository(context).resetTimer()
                        if (controller != null) {
                            runCatchingLogged("MusicExpanded", "Failed to skipToNext") {
                                controller.transportControls.skipToNext()
                            }
                        } else {
                            notification.sendFirstAction(context, "next", "skip", "forward")
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.island_music_next), tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            
            // 5. Song Loop Button (right of skip next)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .bounceClick {
                        DislandRepositories.notificationRepository(context).resetTimer()
                        toggleLoop()
                    },
                contentAlignment = Alignment.Center
            ) {
                val tintColor = when (repeatMode) {
                    1, 2 -> Color(0xFF1DB954) // spotify green loop active
                    else -> Color.White
                }
                Icon(
                    imageVector = if (repeatMode == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = stringResource(R.string.island_music_repeat),
                    tint = tintColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Real-time Synced Lyrics positioned UNDER song playback controls
        if (settings.showLyricsUnderControls && showLyrics) {
            Spacer(Modifier.height(10.dp))
            SyncedLyricsView(
                showLyrics = showLyrics,
                isLyricsLoading = isLyricsLoading,
                songLyrics = songLyrics,
                activeLyricIndex = activeLyricIndex,
                onSeek = seekToLyric
            )
        }
    }
}
}

@Composable
private fun SyncedLyricsView(
    showLyrics: Boolean,
    isLyricsLoading: Boolean,
    songLyrics: SongLyrics?,
    activeLyricIndex: Int,
    onSeek: (Long) -> Unit
) {
    if (!showLyrics) return
    val lyricsListState = rememberLazyListState()
    LaunchedEffect(activeLyricIndex) {
        if (activeLyricIndex in 0 until (songLyrics?.syncedLines?.size ?: 0)) {
            lyricsListState.animateScrollToItem((activeLyricIndex - 1).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(155.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.38f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        when {
            isLyricsLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.lyrics_searching),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                }
            }
            songLyrics?.syncedLines.isNullOrEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.lyrics_not_found),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                LazyColumn(
                    state = lyricsListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(songLyrics?.syncedLines.orEmpty()) { index, line ->
                        val isActive = index == activeLyricIndex
                        val alpha by animateFloatAsState(
                            targetValue = if (isActive) 1f else 0.35f,
                            label = "lyricAlpha"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isActive) 1.04f else 0.96f,
                            label = "lyricScale"
                        )
                        Text(
                            text = line.text,
                            color = if (isActive) Color.White else Color.White.copy(alpha = alpha),
                            fontSize = if (isActive) 16.sp else 13.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .padding(vertical = 3.dp)
                                .bounceClick {
                                    onSeek(line.timeMs)
                                }
                        )
                    }
                }
            }
        }
    }
}
