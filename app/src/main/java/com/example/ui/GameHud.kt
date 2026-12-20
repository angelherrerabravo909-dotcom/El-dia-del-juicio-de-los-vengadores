package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameEngine
import com.example.game.GameHudState
import com.example.game.GamePhase
import com.example.game.QualityPreset
import com.example.ui.theme.CardGlass
import com.example.ui.theme.IncursionEmerald
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverWeb
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SpiderCrimson
import com.example.ui.theme.WarningCoral
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun GameHudOverlay(
    hud: GameHudState,
    engine: GameEngine,
    modifier: Modifier = Modifier
) {
    when (hud.phase) {
        GamePhase.INTRO_VIDEO -> {
            VideoCutsceneOverlay(
                slot = hud.activeIntroSlot,
                muted = hud.muted,
                onFinished = { engine.onIntroFinished() },
                modifier = modifier
            )
        }
        GamePhase.BOMB_CUTSCENE -> {
            BombCutsceneOverlay(modifier = modifier)
        }
        else -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                when (hud.phase) {
                    GamePhase.MENU -> MenuOverlay(hud = hud, engine = engine)
                    GamePhase.PLAYING, GamePhase.FREE_ROAM -> ActiveGameplayHud(hud = hud, engine = engine)
                    GamePhase.PAUSED -> PauseOverlay(hud = hud, engine = engine)
                    GamePhase.VICTORY -> EndOverlay(
                        title = stringResource(R.string.victory_title),
                        subtitle = stringResource(R.string.victory_subtitle),
                        accent = IncursionEmerald,
                        hud = hud,
                        engine = engine
                    )
                    GamePhase.DEFEAT -> EndOverlay(
                        title = stringResource(R.string.defeat_title),
                        subtitle = stringResource(R.string.defeat_subtitle),
                        accent = WarningCoral,
                        hud = hud,
                        engine = engine
                    )
                    GamePhase.INTRO_VIDEO, GamePhase.BOMB_CUTSCENE -> Unit
                }
            }
        }
    }
}

@Composable
private fun BombCutsceneOverlay(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "sensor_cut")
    val pulse by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 220),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sensor_pulse"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("bomb_cutscene_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Surface(
                color = WarningCoral.copy(alpha = 0.16f * pulse),
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.border(
                    2.dp,
                    WarningCoral.copy(alpha = pulse),
                    RoundedCornerShape(50.dp)
                )
            ) {
                Text(
                    text = stringResource(R.string.sensor_cut_text),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp),
                    color = WarningCoral.copy(alpha = pulse),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun MenuOverlay(hud: GameHudState, engine: GameEngine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xCC070A11),
                        Color(0x55070A11),
                        Color(0x22070A11)
                    )
                )
            )
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 390.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = Color(0x3316F29E),
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.border(1.dp, IncursionEmerald.copy(alpha = 0.5f), RoundedCornerShape(50.dp))
            ) {
                Text(
                    text = stringResource(R.string.subtitle_main),
                    style = MaterialTheme.typography.labelSmall,
                    color = IncursionEmerald,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Text(
                text = stringResource(R.string.title_main),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                color = SilverWeb
            )

            Surface(
                color = Color(0x550D1320),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, MoltenGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = "MISIÓN: ${stringResource(R.string.mission_name)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoltenGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { engine.startMission() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpiderCrimson,
                        contentColor = SilverWeb
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("play_mission_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_play), style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { engine.startFreeRoam() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0x550D1320),
                        contentColor = SilverWeb
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, IncursionEmerald.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("free_roam_button")
                ) {
                    Text(stringResource(R.string.btn_free_roam), style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.btn_quality),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedAsh
                )
                QualityPreset.entries.forEach { preset ->
                    val selected = hud.quality == preset
                    Surface(
                        color = if (selected) IncursionEmerald.copy(alpha = 0.22f) else Color(0x660D1320),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (selected) IncursionEmerald else SoftBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { engine.setQualityPreset(preset) }
                            .testTag("quality_${preset.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) IncursionEmerald else SilverWeb
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = CardGlass,
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .border(1.dp, SoftBorder, RoundedCornerShape(50.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = IncursionEmerald, modifier = Modifier.size(14.dp))
                Text(
                    text = "${hud.fps} FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverWeb
                )
            }
        }
    }
}

@Composable
private fun ActiveGameplayHud(hud: GameHudState, engine: GameEngine) {
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        // TOP LEFT: Spider-Man Health + Combo + Score
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = CardGlass,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, SoftBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_health),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedAsh
                        )
                        Box(
                            modifier = Modifier
                                .width(112.dp)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x55FFFFFF))
                        ) {
                            val frac = (hud.health.toFloat() / hud.maxHealth).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .fillMaxWidth(frac)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (frac > 0.35f) SpiderCrimson else WarningCoral)
                            )
                        }
                        Text("${hud.health}", style = MaterialTheme.typography.labelSmall, color = SilverWeb)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${stringResource(R.string.label_phase)} ${hud.bossStage}/${hud.totalBosses}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IncursionEmerald
                        )
                        Text(
                            text = "${hud.score} PTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MoltenGold
                        )
                    }
                }
            }

            AnimatedVisibility(visible = hud.combo > 1, enter = fadeIn() + scaleIn(), exit = fadeOut()) {
                Surface(
                    color = SpiderCrimson.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${stringResource(R.string.label_combo)} x${hud.combo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverWeb,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // TOP CENTER: Boss Health Bar (Wolverine -> Deadpool) OR Phase 3 Hexagonal Bomb + Magneto Sensor Tracker
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hud.phase == GamePhase.PLAYING && hud.bombPhaseActive) {
                val prox = hud.bombSensorProximity.coerceIn(0f, 1f)
                val bombColor = if (prox > 0.5f) WarningCoral else MoltenGold
                Surface(
                    color = CardGlass,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(1.dp, bombColor.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                        .testTag("bomb_objective_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${stringResource(R.string.boss_magneto)} • ${stringResource(R.string.mission_name)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = MutedAsh
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.objective_bomb),
                                style = MaterialTheme.typography.labelSmall,
                                color = bombColor
                            )
                            Box(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x44FFFFFF))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .fillMaxWidth(prox.coerceAtLeast(0.06f))
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(bombColor)
                                )
                            }
                            Text(
                                text = "${(prox * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverWeb
                            )
                        }
                    }
                }
            } else if (hud.phase == GamePhase.PLAYING) {
                val bossColor = if (hud.activeBossIsWolverine) MoltenGold else SpiderCrimson
                Surface(
                    color = CardGlass,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(
                        1.dp,
                        if (hud.activeBossTelegraph) WarningCoral else bossColor.copy(alpha = 0.6f),
                        RoundedCornerShape(12.dp)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.mission_name),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = MutedAsh
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = hud.activeBossName,
                                style = MaterialTheme.typography.labelSmall,
                                color = bossColor
                            )
                            Box(
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x44FFFFFF))
                            ) {
                                val bFrac = (hud.activeBossHealth.toFloat() / hud.activeBossMaxHealth.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .fillMaxWidth(bFrac)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(bossColor)
                                )
                            }
                            Text(
                                text = "${hud.activeBossHealth}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverWeb
                            )
                        }
                    }
                }
            }

            if (hud.nearestTargetDistM > 0 && (hud.activeBossActive || hud.bombPhaseActive)) {
                val targetLabel = if (hud.bombPhaseActive) stringResource(R.string.objective_bomb) else hud.activeBossName
                val arrowTint = when {
                    hud.bombPhaseActive -> WarningCoral
                    hud.activeBossIsWolverine -> MoltenGold
                    else -> SpiderCrimson
                }
                Surface(
                    color = Color(0xAA070A11),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = null,
                            tint = arrowTint,
                            modifier = Modifier
                                .size(13.dp)
                                .rotate(-hud.nearestTargetAngleDeg)
                        )
                        Text(
                            text = "$targetLabel ${hud.nearestTargetDistM}m" +
                                if (!hud.bombPhaseActive && hud.activeBossStunned) " • ¡ATURDIDO!" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverWeb
                        )
                    }
                }
            }

            AnimatedVisibility(visible = hud.onAlternatePlanet, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = Color(0xAA0B1814),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.border(1.dp, IncursionEmerald.copy(alpha = 0.65f), RoundedCornerShape(50.dp))
                ) {
                    Text(
                        text = "PLANETA EN INCURSIÓN",
                        style = MaterialTheme.typography.labelSmall,
                        color = IncursionEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            AnimatedVisibility(visible = hud.eventBanner != null, enter = fadeIn() + scaleIn(), exit = fadeOut()) {
                hud.eventBanner?.let { banner ->
                    Surface(
                        color = Color(0xDD0D1320),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.dp, IncursionEmerald.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge,
                            color = IncursionEmerald,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // TOP RIGHT: Live FPS, Quality Toggle, Planet View, Audio, Pause
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = CardGlass,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .border(1.dp, SoftBorder, RoundedCornerShape(12.dp))
                    .clickable { engine.cycleQuality() }
                    .testTag("hud_quality_toggle")
            ) {
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)) {
                    Text(
                        text = "${hud.fps} FPS • ${hud.quality.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IncursionEmerald
                    )
                }
            }

            Surface(
                color = if (hud.planetViewActive) IncursionEmerald.copy(alpha = 0.28f) else CardGlass,
                shape = CircleShape,
                modifier = Modifier.border(
                    1.dp,
                    if (hud.planetViewActive) IncursionEmerald else SoftBorder,
                    CircleShape
                )
            ) {
                IconButton(
                    onClick = { engine.togglePlanetView() },
                    modifier = Modifier.testTag("planet_view_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = stringResource(R.string.desc_planet_view),
                        tint = if (hud.planetViewActive) IncursionEmerald else SilverWeb,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                color = CardGlass,
                shape = CircleShape,
                modifier = Modifier.border(1.dp, SoftBorder, CircleShape)
            ) {
                IconButton(
                    onClick = { engine.toggleMute() },
                    modifier = Modifier.testTag("mute_button")
                ) {
                    Icon(
                        imageVector = if (hud.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.desc_audio),
                        tint = SilverWeb,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                color = CardGlass,
                shape = CircleShape,
                modifier = Modifier.border(1.dp, SoftBorder, CircleShape)
            ) {
                IconButton(
                    onClick = { engine.togglePause() },
                    modifier = Modifier.testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.desc_pause),
                        tint = SilverWeb,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // BOTTOM LEFT: Smooth Virtual Movement Joystick
        VirtualJoystick(
            onMove = { mx, my ->
                engine.inputMoveX = mx
                engine.inputMoveY = my
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 6.dp)
        )

        if (hud.speedKmh >= 24) {
            Text(
                text = "${hud.speedKmh} km/h",
                style = MaterialTheme.typography.labelLarge,
                color = SilverWeb.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            )
        }

        // BOTTOM RIGHT: Ergonomic 5-button Spider-Man Action Cluster with dedicated GOLPE button!
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(width = 252.dp, height = 186.dp)
                .padding(end = 2.dp, bottom = 2.dp)
        ) {
            // Large primary melee PUNCH button (GOLPE) — right under thumb!
            TapActionButton(
                label = stringResource(R.string.action_punch),
                icon = Icons.Rounded.FrontHand,
                accentColor = SpiderCrimson,
                size = 74.dp,
                description = stringResource(R.string.desc_punch),
                testTag = "punch_button",
                onTap = { engine.requestPunch() },
                modifier = Modifier.align(Alignment.BottomEnd)
            )

            // Large HOLD button: BALANCEO (Web-Swing)
            HoldActionButton(
                label = stringResource(R.string.action_swing),
                icon = Icons.Rounded.Bolt,
                accentColor = if (hud.isSwinging) IncursionEmerald else MoltenGold,
                size = 66.dp,
                description = stringResource(R.string.desc_swing),
                testTag = "swing_button",
                onHoldChanged = { held -> engine.swingHeld = held },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 26.dp, end = 4.dp)
            )

            // Secondary tap button: SALTO (Jump)
            TapActionButton(
                label = stringResource(R.string.action_jump),
                icon = Icons.Rounded.VerticalAlignTop,
                accentColor = SilverWeb,
                size = 56.dp,
                description = stringResource(R.string.desc_jump),
                testTag = "jump_button",
                onTap = { engine.requestJump() },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 98.dp, bottom = 4.dp)
            )

            // Secondary tap button: RED (Web-Shot / Stun!)
            TapActionButton(
                label = stringResource(R.string.action_web),
                icon = Icons.Rounded.SportsMartialArts,
                accentColor = SilverWeb,
                size = 58.dp,
                description = stringResource(R.string.desc_web),
                testTag = "web_shot_button",
                onTap = { engine.requestWebShot() },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 78.dp, bottom = 18.dp)
            )

            // Secondary tap button: IMPULSO (Web-Zip Dash)
            TapActionButton(
                label = stringResource(R.string.action_zip),
                icon = Icons.Rounded.Navigation,
                accentColor = IncursionEmerald,
                size = 52.dp,
                cooldownFraction = hud.zipCooldownFraction,
                description = stringResource(R.string.desc_zip),
                testTag = "zip_button",
                onTap = { engine.requestZip() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp, end = 12.dp)
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val desc = stringResource(R.string.desc_joystick)

    Box(
        modifier = modifier
            .size(128.dp)
            .semantics { contentDescription = desc }
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = { knobOffset = Offset.Zero; onMove(0f, 0f) },
                    onDragCancel = { knobOffset = Offset.Zero; onMove(0f, 0f) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val rawX = knobOffset.x + dragAmount.x
                        val rawY = knobOffset.y + dragAmount.y
                        val dist = hypot(rawX, rawY)
                        val clamped = if (dist > maxR && dist > 0.01f) {
                            val angle = atan2(rawY, rawX)
                            Offset(cos(angle) * maxR, sin(angle) * maxR)
                        } else Offset(rawX, rawY)
                        knobOffset = clamped
                        onMove((clamped.x / maxR).coerceIn(-1f, 1f), (clamped.y / maxR).coerceIn(-1f, 1f))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.45f
            drawCircle(color = Color(0x550B101C), radius = r, center = center)
            drawCircle(color = Color(0x55E5ECF4), radius = r, center = center, style = Stroke(width = 2.dp.toPx()))
            drawLine(Color(0x28E5ECF4), Offset(center.x - r * 0.65f, center.y), Offset(center.x + r * 0.65f, center.y), 1.dp.toPx())
            drawLine(Color(0x28E5ECF4), Offset(center.x, center.y - r * 0.65f), Offset(center.x, center.y + r * 0.65f), 1.dp.toPx())
            val knobPos = Offset(center.x + knobOffset.x, center.y + knobOffset.y)
            drawCircle(color = SpiderCrimson.copy(alpha = 0.85f), radius = r * 0.40f, center = knobPos)
            drawCircle(color = SilverWeb.copy(alpha = 0.85f), radius = r * 0.40f, center = knobPos, style = Stroke(width = 2.dp.toPx()))
        }
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    size: Dp,
    description: String,
    testTag: String,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) accentColor.copy(alpha = 0.85f) else Color(0x99101624))
            .border(2.dp, accentColor, CircleShape)
            .semantics { contentDescription = description }
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onHoldChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = SilverWeb, modifier = Modifier.size(24.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = SilverWeb)
        }
    }
}

@Composable
private fun TapActionButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    size: Dp,
    description: String,
    testTag: String,
    onTap: () -> Unit,
    cooldownFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    val enabled = cooldownFraction <= 0.02f
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (enabled) Color(0xAA101624) else Color(0x55080B12))
            .border(2.dp, if (enabled) accentColor.copy(alpha = 0.92f) else SoftBorder, CircleShape)
            .semantics { contentDescription = description }
            .testTag(testTag)
            .clickable(enabled = enabled) { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) accentColor else MutedAsh,
                modifier = Modifier.size(if (size >= 70.dp) 26.dp else 19.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (size >= 70.dp) 10.sp else 8.sp),
                color = if (enabled) SilverWeb else MutedAsh
            )
        }
    }
}

@Composable
private fun PauseOverlay(hud: GameHudState, engine: GameEngine) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xA6070A11)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CardGlass,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.widthIn(max = 360.dp).border(1.dp, SoftBorder, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.paused_title), style = MaterialTheme.typography.titleLarge, color = SilverWeb)
                    IconButton(onClick = { engine.resumeGame() }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_resume), tint = SilverWeb)
                    }
                }
                StatRow(hud)
                Button(
                    onClick = { engine.resumeGame() },
                    colors = ButtonDefaults.buttonColors(containerColor = IncursionEmerald, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button")
                ) {
                    Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.labelLarge)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { engine.restartCurrentMode() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("restart_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_restart), style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { engine.returnToMenu() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("menu_button")
                    ) {
                        Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun EndOverlay(
    title: String,
    subtitle: String,
    accent: Color,
    hud: GameHudState,
    engine: GameEngine
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xB8070A11)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CardGlass,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.widthIn(max = 420.dp).border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = accent, textAlign = TextAlign.Center)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SilverWeb, textAlign = TextAlign.Center)
                StatRow(hud)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { engine.startMission() },
                        colors = ButtonDefaults.buttonColors(containerColor = SpiderCrimson, contentColor = SilverWeb),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("end_retry_button")
                    ) {
                        Text(stringResource(R.string.btn_restart), style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { engine.startFreeRoam() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("end_free_roam_button")
                    ) {
                        Text(stringResource(R.string.btn_free_roam), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(hud: GameHudState) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        StatChip(stringResource(R.string.label_phase), "${hud.bossStage}/${hud.totalBosses}", IncursionEmerald)
        StatChip(stringResource(R.string.label_score), "${hud.score}", MoltenGold)
        StatChip(stringResource(R.string.label_time), "${hud.elapsedSeconds}s", MutedAsh)
    }
}

@Composable
private fun StatChip(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedAsh)
    }
}
