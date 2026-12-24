package com.example.presentation.media

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.ConnectoErrorState
import com.example.core.ui.ConnectoGradientBackground
import com.example.core.ui.ConnectoTopBar
import com.example.core.ui.MediaAssets
import com.example.ui.theme.ConnectoAccent
import com.example.ui.theme.ConnectoPrimary
import com.example.ui.theme.ConnectoSurface
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var isPrepared by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(true) } // Never autoplay with sound!
    var isFullscreen by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var reloadKey by remember { mutableIntStateOf(0) }

    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
    }

    LaunchedEffect(isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            val vv = videoViewRef
            if (vv != null) {
                positionMs = vv.currentPosition
                if (vv.duration > 0) durationMs = vv.duration
            }
            delay(250L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            mediaPlayerRef = null
            videoViewRef = null
        }
    }

    fun applyMuteState(muted: Boolean) {
        isMuted = muted
        runCatching {
            val vol = if (muted) 0f else 1f
            mediaPlayerRef?.setVolume(vol, vol)
        }
    }

    ConnectoGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            if (!isFullscreen) {
                ConnectoTopBar(title = strings.videoPlayerTitle, onBack = onBack)
            }

            if (hasError) {
                ConnectoErrorState(
                    message = strings.videoError,
                    onRetry = {
                        hasError = false
                        isPrepared = false
                        reloadKey++
                    }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isFullscreen) 0.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isFullscreen) Modifier.weight(1f)
                                else Modifier
                                    .aspectRatio(9f / 14f)
                                    .clip(RoundedCornerShape(24.dp))
                            )
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.runtime.key(reloadKey) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        val uri = Uri.parse("android.resource://${ctx.packageName}/${MediaAssets.featuredCommunityVideo}")
                                        setVideoURI(uri)
                                        setOnPreparedListener { mp ->
                                            mediaPlayerRef = mp
                                            mp.isLooping = false
                                            val vol = if (isMuted) 0f else 1f
                                            mp.setVolume(vol, vol)
                                            durationMs = mp.duration.coerceAtLeast(1)
                                            isPrepared = true
                                            isCompleted = false
                                            start() // Autoplay starts muted for safety
                                            isPlaying = true
                                        }
                                        setOnCompletionListener {
                                            isPlaying = false
                                            isCompleted = true
                                            positionMs = durationMs
                                        }
                                        setOnErrorListener { _, _, _ ->
                                            hasError = true
                                            isPlaying = false
                                            true
                                        }
                                        videoViewRef = this
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (!isPrepared) {
                            CircularProgressIndicator(color = ConnectoAccent)
                        }

                        // Mute / Fullscreen floating controls
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = CircleShape
                            ) {
                                IconButton(
                                    onClick = { applyMuteState(!isMuted) },
                                    modifier = Modifier.testTag("video_mute_button")
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        tint = Color.White
                                    )
                                }
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = CircleShape
                            ) {
                                IconButton(
                                    onClick = { isFullscreen = !isFullscreen },
                                    modifier = Modifier.testTag("video_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                        contentDescription = if (isFullscreen) strings.exitFullscreen else strings.fullscreen,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isFullscreen) 16.dp else 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Slider(
                                value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1).toFloat()),
                                onValueChange = { newPos ->
                                    positionMs = newPos.toInt()
                                    videoViewRef?.seekTo(positionMs)
                                },
                                valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = ConnectoAccent,
                                    activeTrackColor = ConnectoPrimary
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatMs(positionMs)} / ${formatMs(durationMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ConnectoAccent
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            videoViewRef?.seekTo(0)
                                            videoViewRef?.start()
                                            positionMs = 0
                                            isPlaying = true
                                            isCompleted = false
                                        },
                                        modifier = Modifier.testTag("video_replay_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Replay,
                                            contentDescription = strings.replay,
                                            tint = Color.White
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = ConnectoPrimary
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val vv = videoViewRef ?: return@IconButton
                                                if (isPlaying) {
                                                    vv.pause()
                                                    isPlaying = false
                                                } else {
                                                    if (isCompleted) {
                                                        vv.seekTo(0)
                                                        isCompleted = false
                                                    }
                                                    vv.start()
                                                    isPlaying = true
                                                }
                                            },
                                            modifier = Modifier.testTag("video_play_pause_button")
                                        ) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = if (isPlaying) strings.pause else strings.play,
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            if (isMuted) {
                                Text(
                                    text = strings.videoMutedNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (isFullscreen) {
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}
