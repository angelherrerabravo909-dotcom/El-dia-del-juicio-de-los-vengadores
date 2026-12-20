package com.example.ui

import android.net.Uri
import android.widget.VideoView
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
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
 * Reusable fullscreen intro cutscene player for modular story intros
 * (Wolverine intro wired now; ready for future Deadpool & Magneto intros!).
 */
@Composable
fun VideoCutsceneOverlay(
    slot: IntroSlot,
    muted: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rawResId = remember(slot) {
        when (slot) {
            IntroSlot.WOLVERINE_INTRO -> R.raw.intro_wolverine
            IntroSlot.DEADPOOL_INTRO -> R.raw.intro_wolverine
            IntroSlot.MAGNETO_INTRO -> R.raw.intro_wolverine
        }
    }
    val videoUri = remember(rawResId) {
        Uri.parse("android.resource://${context.packageName}/$rawResId")
    }
    val videoView = remember { VideoView(context) }

    DisposableEffect(videoUri) {
        videoView.setMediaController(null)
        videoView.setVideoURI(videoUri)
        videoView.setOnPreparedListener { mp ->
            val vol = if (muted) 0f else 1f
            mp.setVolume(vol, vol)
            mp.isLooping = false
            videoView.start()
        }
        videoView.setOnCompletionListener { onFinished() }
        videoView.setOnErrorListener { _, _, _ ->
            onFinished()
            true
        }
        onDispose {
            try {
                videoView.stopPlayback()
            } catch (_: Throwable) {}
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        AndroidView(
            factory = { videoView },
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center)
        )

        // Safe-area Skip Intro button (≥ 48.dp touch target)
        Surface(
            color = Color(0xCC0D1320),
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .border(1.5.dp, IncursionEmerald, RoundedCornerShape(50.dp))
                .clickable { onFinished() }
                .testTag("skip_intro_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.btn_skip_intro),
                    style = MaterialTheme.typography.labelLarge,
                    color = SilverWeb
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.btn_skip_intro),
                    tint = IncursionEmerald,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
