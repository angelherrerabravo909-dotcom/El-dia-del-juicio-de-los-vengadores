package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameAudio
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameSurfaceView
import com.example.ui.GameHudOverlay
import com.example.ui.theme.IncursionTheme

class MainActivity : ComponentActivity() {

    private lateinit var audio: GameAudio
    private lateinit var engine: GameEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Immersive fullscreen for crisp landscape gameplay on Tecno Camon 17 Pro
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        audio = GameAudio()
        engine = GameEngine(audio)

        setContent {
            IncursionTheme {
                val hud by engine.hudState.collectAsStateWithLifecycle()
                val activeEngine = remember { engine }

                BackHandler(
                    enabled = hud.phase == GamePhase.INTRO_VIDEO ||
                        hud.phase == GamePhase.PLAYING ||
                        hud.phase == GamePhase.FREE_ROAM ||
                        hud.phase == GamePhase.PAUSED ||
                        hud.phase == GamePhase.BOMB_CUTSCENE
                ) {
                    when (hud.phase) {
                        GamePhase.INTRO_VIDEO -> activeEngine.onIntroFinished()
                        GamePhase.PAUSED -> activeEngine.returnToMenu()
                        GamePhase.BOMB_CUTSCENE -> Unit
                        else -> activeEngine.togglePause()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    GameSurfaceView(
                        engine = activeEngine,
                        quality = hud.quality,
                        modifier = Modifier.fillMaxSize()
                    )
                    GameHudOverlay(
                        hud = hud,
                        engine = activeEngine,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::audio.isInitialized) {
            audio.release()
        }
    }
}
