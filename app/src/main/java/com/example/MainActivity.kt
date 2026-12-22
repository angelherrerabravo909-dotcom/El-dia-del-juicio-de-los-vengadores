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

        audio = GameAudio()
        engine = GameEngine(audio)
        engine.initializePersistence(applicationContext)

        setContent {
            IncursionTheme {
                val hud by engine.hudState.collectAsStateWithLifecycle()
                val activeEngine = remember { engine }

                BackHandler(
                    enabled = hud.phase == GamePhase.WORLD_SELECT ||
                        hud.phase == GamePhase.INTRO_VIDEO ||
                        hud.phase == GamePhase.PLAYING ||
                        hud.phase == GamePhase.FREE_ROAM ||
                        hud.phase == GamePhase.PAUSED ||
                        hud.phase == GamePhase.BOMB_CUTSCENE
                ) {
                    when {
                        hud.characterSelectorOpen -> activeEngine.closeCharacterSelector()
                        hud.travelPickerOpen -> activeEngine.closeTravelPicker()
                        hud.doomIntroActive -> activeEngine.onIntroFinished()
                        hud.phase == GamePhase.WORLD_SELECT -> activeEngine.returnToMenu()
                        hud.phase == GamePhase.INTRO_VIDEO -> activeEngine.onIntroFinished()
                        hud.phase == GamePhase.PAUSED -> activeEngine.returnToMenu()
                        hud.phase == GamePhase.BOMB_CUTSCENE -> activeEngine.onBombCutsceneFinished()
                        else -> activeEngine.togglePause()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    GameSurfaceView(
                        engine = activeEngine,
                        quality = hud.quality,
                        active = hud.phase != GamePhase.INTRO_VIDEO && hud.phase != GamePhase.BOMB_CUTSCENE,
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

        window.decorView.post { hideSystemBarsSafely() }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsSafely()
        }
    }

    private fun hideSystemBarsSafely() {
        try {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        } catch (_: Throwable) {
            // Gracefully ignore on customized OEM ROMs or headless emulators
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::audio.isInitialized) {
            audio.release()
        }
    }
}
