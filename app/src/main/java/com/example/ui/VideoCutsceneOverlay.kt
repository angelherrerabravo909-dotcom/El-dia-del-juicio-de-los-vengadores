package com.example.ui

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.game.IntroSlot
import com.example.ui.theme.IncursionEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverWeb

/**
 * Reusable fullscreen intro cutscene player using TextureView + MediaPlayer
 * so it never z-fights or conflicts with GLSurfaceView on physical devices or emulators.
 * Ready for future Deadpool & Magneto intro videos.
 */
@Composable
fun VideoCutsceneOverlay(
    slot: IntroSlot,
    muted: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentOnFinished by rememberUpdatedState(onFinished)
    val currentMuted by rememberUpdatedState(muted)

    val rawResId = remember(slot) {
        when (slot) {
            IntroSlot.WOLVERINE_INTRO -> R.raw.intro_wolverine
            IntroSlot.DEADPOOL_INTRO -> R.raw.intro_wolverine
            IntroSlot.MAGNETO_INTRO -> R.raw.intro_wolverine
            IntroSlot.BOMB_ENDING -> R.raw.cutscene_bomb_sensor
            IntroSlot.CASTLE_DOOM_INTRO -> R.raw.intro_wolverine
        }
    }
    val videoUri = remember(rawResId) {
        Uri.parse("android.resource://${context.packageName}/$rawResId")
    }

    val mediaPlayerHolder = remember { arrayOfNulls<MediaPlayer>(1) }
    val surfaceHolder = remember { arrayOfNulls<Surface>(1) }
    val finishGuard = remember(slot) { booleanArrayOf(false) }

    fun releasePlayer() {
        val mp = mediaPlayerHolder[0]
        mediaPlayerHolder[0] = null
        if (mp != null) {
            try {
                mp.setOnCompletionListener(null)
                mp.setOnErrorListener(null)
                mp.setOnPreparedListener(null)
                mp.setOnVideoSizeChangedListener(null)
                if (mp.isPlaying) mp.stop()
            } catch (_: Throwable) {
            }
            try {
                mp.release()
            } catch (_: Throwable) {
            }
        }
        val sf = surfaceHolder[0]
        surfaceHolder[0] = null
        try {
            sf?.release()
        } catch (_: Throwable) {
        }
    }

    fun finishOnce() {
        if (!finishGuard[0]) {
            finishGuard[0] = true
            releasePlayer()
            currentOnFinished()
        }
    }

    DisposableEffect(videoUri) {
        onDispose { releasePlayer() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    val textureView = this
                    isOpaque = true
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            texture: SurfaceTexture,
                            viewW: Int,
                            viewH: Int
                        ) {
                            try {
                                releasePlayer()
                                val surface = Surface(texture)
                                surfaceHolder[0] = surface
                                val mp = MediaPlayer().apply {
                                    setAudioAttributes(
                                        AudioAttributes.Builder()
                                            .setUsage(AudioAttributes.USAGE_MEDIA)
                                            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                            .build()
                                    )
                                    setSurface(surface)
                                    setDataSource(ctx, videoUri)
                                    setOnVideoSizeChangedListener { _, vw, vh ->
                                        if (vw > 0 && vh > 0 && textureView.width > 0 && textureView.height > 0) {
                                            applyFitTransform(textureView, textureView.width, textureView.height, vw, vh)
                                        }
                                    }
                                    setOnPreparedListener { player ->
                                        val vol = if (currentMuted) 0f else 1f
                                        player.setVolume(vol, vol)
                                        player.isLooping = false
                                        if (player.videoWidth > 0 && player.videoHeight > 0 && textureView.width > 0 && textureView.height > 0) {
                                            applyFitTransform(textureView, textureView.width, textureView.height, player.videoWidth, player.videoHeight)
                                        }
                                        player.start()
                                    }
                                    setOnCompletionListener { finishOnce() }
                                    setOnErrorListener { _, what, extra ->
                                        Log.e("VideoCutscene", "MediaPlayer error: what=$what extra=$extra")
                                        finishOnce()
                                        true
                                    }
                                    prepareAsync()
                                }
                                mediaPlayerHolder[0] = mp
                            } catch (t: Throwable) {
                                Log.e("VideoCutscene", "Failed to start intro video", t)
                                finishOnce()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            texture: SurfaceTexture,
                            viewW: Int,
                            viewH: Int
                        ) {
                            val mp = mediaPlayerHolder[0] ?: return
                            try {
                                if (mp.videoWidth > 0 && mp.videoHeight > 0) {
                                    applyFitTransform(textureView, viewW, viewH, mp.videoWidth, mp.videoHeight)
                                }
                            } catch (_: Throwable) {
                            }
                        }

                        override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                            releasePlayer()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center)
        )

        // Safe-area Skip Intro button (>= 48.dp touch target)
        M3Surface(
            color = Color(0xCC0D1320),
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .border(1.5.dp, IncursionEmerald, RoundedCornerShape(50.dp))
                .clickable { finishOnce() }
                .testTag("skip_intro_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val skipText = stringResource(
                    if (slot == IntroSlot.BOMB_ENDING) R.string.btn_skip_scene else R.string.btn_skip_intro
                )
                Text(
                    text = skipText,
                    style = MaterialTheme.typography.labelLarge,
                    color = SilverWeb
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = skipText,
                    tint = IncursionEmerald,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Scales the video inside TextureView preserving aspect ratio (center-fit) without stretching */
private fun applyFitTransform(view: TextureView, viewW: Int, viewH: Int, videoW: Int, videoH: Int) {
    if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
    val viewAspect = viewW.toFloat() / viewH.toFloat()
    val videoAspect = videoW.toFloat() / videoH.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoAspect > viewAspect) {
        scaleX = 1f
        scaleY = viewAspect / videoAspect
    } else {
        scaleX = videoAspect / viewAspect
        scaleY = 1f
    }
    val pivotX = viewW * 0.5f
    val pivotY = viewH * 0.5f
    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, pivotX, pivotY)
    view.setTransform(matrix)
}
