package com.example.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MeetingRoom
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.game.BattleMatchState
import com.example.game.CustomPower
import com.example.game.GameEngine
import com.example.game.GameHudState
import com.example.game.GamePhase
import com.example.game.GameZone
import com.example.game.IntroSlot
import com.example.game.PlayableCharacter
import com.example.game.QualityPreset
import com.example.game.WorldId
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
    Box(modifier = modifier.fillMaxSize()) {
        when (hud.phase) {
            GamePhase.INTRO_VIDEO -> {
                if (hud.activeIntroSlot == IntroSlot.CASTLE_DOOM_INTRO) {
                    DoomIntroPlaceholderOverlay(onFinish = { engine.onIntroFinished() })
                } else {
                    VideoCutsceneOverlay(
                        slot = hud.activeIntroSlot,
                        muted = hud.muted,
                        onFinished = { engine.onIntroFinished() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            GamePhase.BOMB_CUTSCENE -> {
                VideoCutsceneOverlay(
                    slot = IntroSlot.BOMB_ENDING,
                    muted = hud.muted,
                    onFinished = { engine.onBombCutsceneFinished() },
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    if (hud.battleState != BattleMatchState.SETUP) {
                        when (hud.phase) {
                            GamePhase.MENU -> MenuOverlay(hud = hud, engine = engine)
                            GamePhase.WORLD_SELECT -> WorldSelectOverlay(hud = hud, engine = engine)
                            GamePhase.PLAYING, GamePhase.FREE_ROAM -> if (!hud.act4CutsceneActive && hud.battleState != BattleMatchState.VICTORY && hud.battleState != BattleMatchState.DEFEAT) {
                                ActiveGameplayHud(hud = hud, engine = engine)
                            }
                            GamePhase.PAUSED -> PauseOverlay(hud = hud, engine = engine)
                            GamePhase.VICTORY -> EndOverlay(
                                title = stringResource(
                                    when {
                                        hud.victoryIsAct4 -> R.string.victory_act4_title
                                        hud.victoryIsAct3 -> R.string.victory_act3_title
                                        hud.victoryIsDoomAct -> R.string.victory_doom_title
                                        else -> R.string.victory_title
                                    }
                                ),
                                subtitle = stringResource(
                                    when {
                                        hud.victoryIsAct4 -> R.string.victory_act4_subtitle
                                        hud.victoryIsAct3 -> R.string.victory_act3_subtitle
                                        hud.victoryIsDoomAct -> R.string.victory_doom_subtitle
                                        else -> R.string.victory_subtitle
                                    }
                                ),
                                accent = when {
                                    hud.victoryIsAct4 -> Color(0xFF4CC9FF)
                                    hud.victoryIsAct3 -> MoltenGold
                                    else -> IncursionEmerald
                                },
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

        // Full Battle Mode setup (with live 3D close-up preview), combat bar & Victory/Defeat card
        if (hud.battleState != BattleMatchState.NONE) {
            BattleModeOverlay(hud = hud, engine = engine)
        }

        // In-game Character Selector ("Acá los personajes / Acá la skin o modelo")
        if (hud.characterSelectorOpen) {
            CharacterSelectorOverlay(hud = hud, engine = engine)
        }

        // In-game Vehicle Selector (beside Character Selector in HUD!)
        if (hud.vehicleSelectorOpen) {
            VehicleSelectorOverlay(hud = hud, engine = engine)
        }

        // Free Roam World-Edge Destination Travel Picker (strictly isolated per active Earth!)
        if (hud.travelPickerOpen) {
            val safeMode = if (
                hud.activeWorld == WorldId.EARTH_10005 ||
                hud.activeZone == GameZone.EARTH_10005_MANSION ||
                hud.activeZone == GameZone.X_MANSION_INTERIOR ||
                hud.activeZone == GameZone.SENTINEL_ZONE
            ) 1 else 0
            TravelPickerOverlay(engine = engine, mode = safeMode)
        }

        // Loki TVA & Dr. Strange Sling-Ring Unrestricted Multiverse Portal Menu (incl. Battleworld!)
        if (hud.showPortalMenu) {
            MultiversePortalOverlay(engine = engine)
        }

        // Mystique Disguise Picker (copies BOTH appearance AND powers!)
        if (hud.showMystiqueMenu) {
            MystiqueDisguiseOverlay(hud = hud, engine = engine)
        }

        // Peggy Carter / Steve Rogers farewell dialogue card (Act 3 Step 5)
        if (hud.dialogueActive && hud.dialogueText != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = Color(0xEE0D1522),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .border(1.5.dp, MoltenGold.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                        .testTag("dialogue_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = hud.dialogueSpeaker.orEmpty(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MoltenGold
                        )
                        Text(
                            text = hud.dialogueText.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverWeb
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { engine.advanceDialogue() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoltenGold,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dialogue_continue_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_continue_dialogue),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Act 4 close-up cinematic speech overlay (Thor)
        if (hud.act4CutsceneActive && hud.act4CutsceneText != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = Color(0xEE0B1220),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .border(1.5.dp, Color(0xFF4CC9FF).copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                        .testTag("act4_cutscene_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.act4_title)} • ${stringResource(R.string.thor_name)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF4CC9FF)
                        )
                        Text(
                            text = hud.act4CutsceneText.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            color = SilverWeb
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { engine.finishAct4Cutscene() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4CC9FF),
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("act4_cutscene_continue_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_continue_dialogue),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Edge-to-edge black fade overlay for Baxter, Fantasticar & Latveria transitions
        if (hud.transitionAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = hud.transitionAlpha.coerceIn(0f, 1f)))
            )
        }
    }
}

@Composable
private fun WorldSelectOverlay(hud: GameHudState, engine: GameEngine) {
    val fantasticBlue = Color(0xFF39A8E8)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xE8060910),
                        Color(0xD80A111F),
                        Color(0xEE060910)
                    )
                )
            )
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header row with back button and title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = CardGlass,
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, SoftBorder, CircleShape)
                    ) {
                        IconButton(
                            onClick = { engine.returnToMenu() },
                            modifier = Modifier.testTag("world_select_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.btn_back),
                                tint = SilverWeb,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.world_select_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = IncursionEmerald
                        )
                        Text(
                            text = stringResource(R.string.world_select_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = SilverWeb
                        )
                    }
                }

                Surface(
                    color = CardGlass,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.border(1.dp, SoftBorder, RoundedCornerShape(50.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = IncursionEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${hud.fps} FPS • ${hud.quality.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverWeb
                        )
                    }
                }
            }

            // Horizontally scrollable multiverse cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorldId.entries.forEach { world ->
                    val accent = when (world) {
                        WorldId.EARTH_1127 -> SpiderCrimson
                        WorldId.EARTH_828 -> fantasticBlue
                        WorldId.EARTH_616 -> MoltenGold
                        WorldId.EARTH_10005 -> IncursionEmerald
                        WorldId.BATTLEWORLD -> Color(0xFFB37BFF)
                    }
                    WorldSelectionCard(
                        world = world,
                        accent = accent,
                        onSelect = { engine.selectFreeRoamWorld(world) }
                    )
                }
            }

            Text(
                text = "Desliza para ver más mundos del multiverso • Toca un mundo disponible para entrar",
                style = MaterialTheme.typography.labelSmall,
                color = MutedAsh,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun WorldSelectionCard(
    world: WorldId,
    accent: Color,
    onSelect: () -> Unit
) {
    val available = world.available
    val borderColor = if (available) accent.copy(alpha = 0.85f) else SoftBorder
    val bgBrush = if (available) {
        Brush.verticalGradient(
            colors = listOf(
                accent.copy(alpha = 0.24f),
                Color(0xD80D1422),
                Color(0xEB080C15)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x88111622),
                Color(0xAA0A0E17)
            )
        )
    }

    val badgeText = if (world == WorldId.EARTH_828) "4" else if (world == WorldId.EARTH_1127) "1127" else if (world == WorldId.EARTH_616) "616" else if (world == WorldId.EARTH_10005) "X" else "BW"

    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .width(220.dp)
            .height(216.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgBrush)
            .border(if (available) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(enabled = available) { onSelect() }
            .testTag("world_card_${world.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (available) accent.copy(alpha = 0.26f) else Color(0x44FFFFFF))
                        .border(1.5.dp, if (available) accent else SoftBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (badgeText.length >= 4) 12.sp else 18.sp
                        ),
                        color = if (available) SilverWeb else MutedAsh
                    )
                }

                Surface(
                    color = if (available) IncursionEmerald.copy(alpha = 0.20f) else Color(0x440D1320),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.border(
                        1.dp,
                        if (available) IncursionEmerald.copy(alpha = 0.65f) else SoftBorder,
                        RoundedCornerShape(50.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (available) Icons.Rounded.Public else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (available) IncursionEmerald else MutedAsh,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (available) "LISTO" else "BLOQ",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (available) IncursionEmerald else MutedAsh
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = world.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (available) SilverWeb else MutedAsh
                )
                Text(
                    text = world.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (available) SilverWeb.copy(alpha = 0.85f) else MutedAsh.copy(alpha = 0.72f)
                )
                Text(
                    text = world.heroNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (available) accent else MutedAsh.copy(alpha = 0.6f)
                )
            }

            Surface(
                color = if (available) accent else Color(0x331C2333),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (available) stringResource(R.string.world_explore) else stringResource(R.string.world_coming_soon),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (available) {
                            if (world == WorldId.EARTH_828 || world == WorldId.EARTH_616) ObsidianVoid else SilverWeb
                        } else MutedAsh
                    )
                }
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // MODO LIBRE is active and primary
                Button(
                    onClick = { engine.startFreeRoam() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpiderCrimson,
                        contentColor = SilverWeb
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("free_roam_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_free_roam), style = MaterialTheme.typography.labelLarge)
                }

                // MODO HISTORIA set back to Próximamente per user request
                Surface(
                    color = Color(0x550D1320),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .border(1.dp, SoftBorder, RoundedCornerShape(14.dp))
                        .testTag("story_mode_soon")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MutedAsh,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.btn_play),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = SilverWeb.copy(alpha = 0.78f)
                            )
                            Text(
                                text = stringResource(R.string.world_coming_soon),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MutedAsh
                            )
                        }
                    }
                }
            }

            // Active Batallas button + Tutorial placeholder
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = Color(0xDD8C1B2A),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.3.dp, MoltenGold.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                        .clickable { engine.openBattleSetup() }
                        .testTag("menu_battles_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsMartialArts,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.btn_battles),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.menu_battles_sub),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = MoltenGold
                            )
                        }
                    }
                }

                Surface(
                    color = Color(0x550D1320),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(1.dp, SoftBorder, RoundedCornerShape(12.dp))
                        .testTag("menu_tutorial_soon")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MutedAsh,
                            modifier = Modifier.size(14.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.btn_tutorial),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SilverWeb.copy(alpha = 0.78f)
                            )
                            Text(
                                text = stringResource(R.string.world_coming_soon),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = MutedAsh
                            )
                        }
                    }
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
                        val modeLabel = when {
                            hud.activeZone == GameZone.SPACE && hud.isPilotingRocket ->
                                "${stringResource(R.string.label_space)} • ${stringResource(R.string.label_rocket)}"
                            hud.activeZone == GameZone.SPACE ->
                                "${stringResource(R.string.label_space)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.activeZone == GameZone.LATVERIA_CITY ->
                                "${stringResource(R.string.label_latveria)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.activeZone == GameZone.DOOM_CASTLE_INTERIOR ->
                                "${stringResource(if (hud.missionAct == 3 && hud.storyStep == 1) R.string.label_doom_lab else R.string.label_doom_castle)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.activeZone == GameZone.STEVE_HOUSE_INTERIOR ->
                                "${stringResource(R.string.label_steve_house)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.activeZone == GameZone.AVENGERS_INTERIOR ->
                                "${stringResource(R.string.label_avengers_int)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.activeZone == GameZone.X_MANSION_INTERIOR ->
                                "${stringResource(R.string.label_x_mansion_int)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.activeZone == GameZone.SENTINEL_ZONE ->
                                "${stringResource(R.string.label_sentinel_zone)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.activeZone == GameZone.BIG_SHIP_INTERIOR ->
                                "${stringResource(R.string.label_big_ship_interior)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.activeZone == GameZone.BATTLEWORLD_SURFACE ->
                                "${stringResource(R.string.label_battleworld)} • ${(hud.battleworldDomain ?: "DOOMSTADT").uppercase()}"
                            hud.activeZone == GameZone.EARTH_10005_MANSION ->
                                "${stringResource(R.string.label_earth_10005_badge)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.phase == GamePhase.FREE_ROAM && hud.activeWorld == WorldId.EARTH_828 ->
                                "${stringResource(R.string.label_earth_828_badge)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.phase == GamePhase.FREE_ROAM && hud.activeWorld == WorldId.EARTH_616 ->
                                "${stringResource(R.string.label_earth_616_badge)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.phase == GamePhase.FREE_ROAM ->
                                "${stringResource(R.string.label_earth_1127_free)} • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.missionAct >= 4 ->
                                "ACTO 4 • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.missionAct >= 3 ->
                                "ACTO 3 • ${hud.selectedCharacter.displayName.uppercase()}"
                            hud.missionAct == 2 ->
                                "ACTO 2 • ${hud.selectedCharacter.displayName.uppercase()}"
                            else ->
                                "${stringResource(R.string.label_phase)} ${hud.bossStage}/${hud.totalBosses}"
                        }
                        val modeColor = when {
                            hud.activeZone == GameZone.SPACE -> Color(0xFF7EC8FF)
                            hud.activeZone == GameZone.BIG_SHIP_INTERIOR -> Color(0xFF4CC9FF)
                            hud.activeZone == GameZone.BATTLEWORLD_SURFACE -> Color(0xFFB37BFF)
                            hud.activeZone == GameZone.LATVERIA_CITY || hud.activeZone == GameZone.DOOM_CASTLE_INTERIOR -> IncursionEmerald
                            hud.activeZone == GameZone.SENTINEL_ZONE -> Color(0xFFFF8844)
                            hud.missionAct >= 4 -> Color(0xFF4CC9FF)
                            hud.activeWorld == WorldId.EARTH_10005 -> IncursionEmerald
                            hud.activeWorld == WorldId.EARTH_828 -> Color(0xFF39A8E8)
                            hud.activeWorld == WorldId.EARTH_616 -> MoltenGold
                            else -> IncursionEmerald
                        }
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = modeColor
                        )
                        if (hud.phase == GamePhase.PLAYING || hud.score > 0) {
                            Text(
                                text = "${hud.score} PTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MoltenGold
                            )
                        }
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

            AnimatedVisibility(visible = hud.regenActive, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = Color(0xCC0D2418),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.border(1.dp, IncursionEmerald.copy(alpha = 0.78f), RoundedCornerShape(50.dp))
                ) {
                    Text(
                        text = "✚ ${stringResource(R.string.label_regen)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IncursionEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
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
            } else if (hud.phase == GamePhase.PLAYING && hud.missionAct >= 2) {
                hud.missionObjective?.let { objText ->
                    val isAct3 = hud.missionAct >= 3
                    val objBorder = if (isAct3 && hud.spaceGuideTargetEarth616) MoltenGold else Color(0xFF39A8E8)
                    Surface(
                        color = CardGlass,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(1.5.dp, objBorder.copy(alpha = 0.88f), RoundedCornerShape(12.dp))
                            .testTag("mission_act_objective")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (hud.showGuideArrow) {
                                Icon(
                                    imageVector = Icons.Rounded.Navigation,
                                    contentDescription = null,
                                    tint = objBorder,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(-hud.guideArrowAngleDeg)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isAct3) {
                                        if (hud.spaceGuideTargetEarth616) stringResource(R.string.space_target_earth616)
                                        else "ACTO 3 • MISIÓN DE HISTORIA"
                                    } else {
                                        "ACTO 2 • TIERRA-828 → LATVERIA"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = if (isAct3 && hud.spaceGuideTargetEarth616) MoltenGold else Color(0xFF8CD6FF)
                                )
                                Text(
                                    text = if (hud.showGuideArrow && hud.guideArrowDistM > 0) "$objText (${hud.guideArrowDistM}m)" else objText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SilverWeb,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (hud.showGuideArrow && hud.spaceGuideTargetEarth616) {
                                Icon(
                                    imageVector = Icons.Rounded.Navigation,
                                    contentDescription = null,
                                    tint = MoltenGold,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(-hud.guideArrowAngleDeg)
                                )
                            }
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

            AnimatedVisibility(visible = hud.onAlternatePlanet && hud.activeWorld == WorldId.EARTH_1127, enter = fadeIn(), exit = fadeOut()) {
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

            val zoneBadge = when (hud.activeZone) {
                GameZone.SPACE -> if (hud.isPilotingRocket) {
                    "${stringResource(R.string.label_space)} • ${stringResource(R.string.label_rocket)}"
                } else {
                    stringResource(R.string.label_space)
                }
                GameZone.BAXTER_PENTHOUSE -> stringResource(R.string.label_baxter_interior)
                GameZone.BAXTER_GARAGE -> stringResource(R.string.label_baxter_garage)
                GameZone.LATVERIA_CITY -> stringResource(R.string.label_latveria)
                GameZone.DOOM_CASTLE_INTERIOR -> stringResource(if (hud.missionAct == 3 && hud.storyStep == 1) R.string.label_doom_lab else R.string.label_doom_castle)
                GameZone.STEVE_HOUSE_INTERIOR -> stringResource(R.string.label_steve_house)
                GameZone.AVENGERS_INTERIOR -> stringResource(R.string.label_avengers_int)
                GameZone.EARTH_10005_MANSION -> stringResource(R.string.label_x_mansion)
                GameZone.X_MANSION_INTERIOR -> stringResource(R.string.label_x_mansion_int)
                GameZone.SENTINEL_ZONE -> stringResource(R.string.label_sentinel_zone)
                GameZone.BIG_SHIP_INTERIOR -> stringResource(R.string.label_big_ship_interior)
                GameZone.BATTLEWORLD_SURFACE -> if (hud.isSwimming) {
                    "${(hud.battleworldDomain ?: "BATTLEWORLD").uppercase()} • ${stringResource(R.string.label_swimming)}"
                } else {
                    (hud.battleworldDomain ?: stringResource(R.string.label_battleworld)).uppercase()
                }
                else -> null
            }
            AnimatedVisibility(visible = zoneBadge != null, enter = fadeIn(), exit = fadeOut()) {
                zoneBadge?.let { label ->
                    val badgeAccent = when {
                        hud.activeZone == GameZone.SPACE -> Color(0xFF7EC8FF)
                        hud.activeZone == GameZone.BATTLEWORLD_SURFACE && hud.isSwimming -> Color(0xFF4CC9FF)
                        hud.activeZone == GameZone.BATTLEWORLD_SURFACE -> Color(0xFFB37BFF)
                        hud.activeZone == GameZone.BIG_SHIP_INTERIOR -> Color(0xFF4CC9FF)
                        hud.activeZone == GameZone.SENTINEL_ZONE -> Color(0xFFFF8844)
                        hud.activeZone == GameZone.AVENGERS_INTERIOR -> MoltenGold
                        hud.activeZone == GameZone.LATVERIA_CITY || hud.activeZone == GameZone.DOOM_CASTLE_INTERIOR ||
                            hud.activeZone == GameZone.EARTH_10005_MANSION || hud.activeZone == GameZone.X_MANSION_INTERIOR -> IncursionEmerald
                        else -> Color(0xFF39A8E8)
                    }
                    Surface(
                        color = Color(0xCC0D1B2A),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.border(1.dp, badgeAccent.copy(alpha = 0.75f), RoundedCornerShape(50.dp))
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = hud.isInSpace && hud.spacePlanetDistances.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .testTag("space_planet_radar"),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    hud.spacePlanetDistances.forEach { marker ->
                        val markerColor = Color(marker.colorHex)
                        Surface(
                            color = Color(0xBA060A14),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.border(1.dp, markerColor.copy(alpha = 0.65f), RoundedCornerShape(50.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Navigation,
                                    contentDescription = null,
                                    tint = markerColor,
                                    modifier = Modifier
                                        .size(11.dp)
                                        .rotate(-marker.angleDeg)
                                )
                                Text(
                                    text = "${marker.label} ${marker.distM}m",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                                    color = SilverWeb
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = hud.doorPrompt != null, enter = fadeIn() + scaleIn(), exit = fadeOut()) {
                hud.doorPrompt?.let { prompt ->
                    Surface(
                        color = Color(0xEE0A1624),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .border(1.5.dp, Color(0xFF39A8E8), RoundedCornerShape(50.dp))
                            .clickable(enabled = hud.promptActionAvailable) { engine.interactWithPrompt() }
                            .testTag("interact_prompt_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MeetingRoom,
                                contentDescription = null,
                                tint = Color(0xFF8CD6FF),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SilverWeb
                            )
                        }
                    }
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

            // Character Selector button (accessible in gameplay!)
            Surface(
                color = CardGlass,
                shape = CircleShape,
                modifier = Modifier.border(1.dp, Color(hud.selectedCharacter.primaryColor).copy(alpha = 0.8f), CircleShape)
            ) {
                IconButton(
                    onClick = { engine.openCharacterSelector() },
                    modifier = Modifier.testTag("character_selector_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = stringResource(R.string.desc_characters),
                        tint = SilverWeb,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // Vehicle Selector button right next to Character Selector!
            Surface(
                color = CardGlass,
                shape = CircleShape,
                modifier = Modifier.border(1.dp, Color(hud.selectedVehicleKind.primaryColor).copy(alpha = 0.85f), CircleShape)
            ) {
                IconButton(
                    onClick = { engine.openVehicleSelector() },
                    modifier = Modifier.testTag("vehicle_selector_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = stringResource(R.string.desc_vehicles),
                        tint = SilverWeb,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (hud.activeZone == GameZone.EARTH_1127_CITY) {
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

        AnimatedVisibility(
            visible = hud.canExitFantasticar || hud.canExitVehicle,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (hud.speedKmh >= 24) 38.dp else 14.dp)
        ) {
            val exitDesc = if (hud.canExitVehicle) stringResource(R.string.desc_exit_vehicle) else stringResource(R.string.desc_exit_car)
            val exitLabel = if (hud.canExitVehicle) stringResource(R.string.action_exit_vehicle) else stringResource(R.string.action_exit_car)
            Surface(
                color = Color(0xEE0A1624),
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier
                    .border(1.5.dp, Color(0xFF39A8E8), RoundedCornerShape(50.dp))
                    .semantics { contentDescription = exitDesc }
                    .clickable {
                        if (hud.canExitVehicle) engine.exitVehicle() else engine.exitOutsideFantasticar()
                    }
                    .testTag("exit_fantasticar_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MeetingRoom,
                        contentDescription = null,
                        tint = Color(0xFF8CD6FF),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = exitLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SilverWeb
                    )
                }
            }
        }

        val isVehicleFlight = hud.isFlyingFantasticar || hud.isPilotingRocket
        val isAnyVehicle = isVehicleFlight || hud.isDrivingVehicle
        val effChar = if (hud.selectedCharacter == PlayableCharacter.MYSTIQUE && hud.mystiqueDisguise != null) {
            hud.mystiqueDisguise
        } else {
            hud.selectedCharacter
        }

        // Quick action pill for Loki/Dr. Strange portal spawn/travel OR Mystique re-disguise (bottom center)
        if (!isAnyVehicle && (effChar == PlayableCharacter.LOKI || effChar == PlayableCharacter.DR_STRANGE || hud.selectedCharacter == PlayableCharacter.MYSTIQUE)) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (hud.speedKmh >= 24) 40.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (effChar == PlayableCharacter.LOKI || effChar == PlayableCharacter.DR_STRANGE) {
                    val isTva = effChar == PlayableCharacter.LOKI
                    val accent = if (isTva) Color(0xFFFFC12E) else if (hud.isStrangeSupreme) Color(0xFF9C4DFF) else Color(0xFFFF881E)
                    Surface(
                        color = Color(0xCC0D1422),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.5.dp, accent, RoundedCornerShape(24.dp))
                            .clickable {
                                if (hud.hasActivePortal) engine.openPortalTravelMenu()
                                else engine.spawnMultiversePortal(isTvaYellow = isTva)
                            }
                            .testTag("portal_quick_button")
                    ) {
                        Text(
                            text = stringResource(if (hud.hasActivePortal) R.string.action_open_portal else R.string.action_portal),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                    if (effChar == PlayableCharacter.DR_STRANGE) {
                        val sColor = if (hud.isStrangeShield) Color(0xFF5CE1FF) else Color(0xFFFFA533)
                        Surface(
                            color = Color(0xCC0D1422),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.5.dp, sColor, RoundedCornerShape(24.dp))
                                .clickable {
                                    engine.isStrangeShield = !engine.isStrangeShield
                                }
                                .testTag("strange_shield_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_strange_shield),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = sColor,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
                if (hud.selectedCharacter == PlayableCharacter.MYSTIQUE) {
                    Surface(
                        color = Color(0xCC0D1422),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.5.dp, Color(0xFF3A9BFF), RoundedCornerShape(24.dp))
                            .clickable { engine.openMystiqueMenu() }
                            .testTag("mystique_copy_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_mystique_copy),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF66B8FF),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // Thanos 6-Infinity-Stone selector strip (bottom center, accessible 48dp touch targets)
        if (!isAnyVehicle && hud.selectedCharacter == PlayableCharacter.THANOS) {
            val stoneColors = listOf(
                Color(0xFFB832FF), // Poder
                Color(0xFF2E9BFF), // Espacio
                Color(0xFFFF2B3A), // Realidad
                Color(0xFFFF9420), // Alma
                Color(0xFF24FF6E), // Tiempo
                Color(0xFFFFE030)  // Mente
            )
            val stoneLabels = listOf(
                stringResource(R.string.stone_power),
                stringResource(R.string.stone_space),
                stringResource(R.string.stone_reality),
                stringResource(R.string.stone_soul),
                stringResource(R.string.stone_time),
                stringResource(R.string.stone_mind)
            )
            val stoneDesc = stringResource(R.string.desc_infinity_stone)
            Surface(
                color = Color(0xBB0A0E18),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (hud.speedKmh >= 24) 40.dp else 10.dp)
                    .border(1.dp, Color(0x66D6B04C), RoundedCornerShape(28.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    stoneColors.forEachIndexed { idx, gemColor ->
                        val selected = hud.selectedInfinityStone == idx
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) gemColor.copy(alpha = 0.34f) else Color(0x44161B2A)
                                )
                                .border(
                                    width = if (selected) 2.2.dp else 1.dp,
                                    color = if (selected) Color.White else gemColor.copy(alpha = 0.72f),
                                    shape = CircleShape
                                )
                                .semantics { contentDescription = "$stoneDesc: ${stoneLabels[idx]}" }
                                .clickable { engine.activateInfinityStone(idx) }
                                .testTag("infinity_stone_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(gemColor)
                                )
                                Text(
                                    text = stoneLabels[idx],
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (selected) Color.White else gemColor
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM RIGHT: Ergonomic 5-button Spider-Man Action Cluster with dedicated GOLPE button!
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(width = 252.dp, height = 186.dp)
                .padding(end = 2.dp, bottom = 2.dp)
        ) {
            // Large primary melee PUNCH / BOOST button
            TapActionButton(
                label = if (isAnyVehicle) stringResource(R.string.action_fly_boost) else stringResource(R.string.action_punch),
                icon = if (isAnyVehicle) Icons.Rounded.Speed else Icons.Rounded.FrontHand,
                accentColor = if (isAnyVehicle) Color(0xFF39A8E8) else SpiderCrimson,
                size = 74.dp,
                description = stringResource(R.string.desc_punch),
                testTag = "punch_button",
                onTap = { engine.requestPunch() },
                modifier = Modifier.align(Alignment.BottomEnd)
            )

            // Target Lock-On button (ENFOCAR) — aims powers, web shots & punches accurately!
            if (!isVehicleFlight) {
                TapActionButton(
                    label = stringResource(R.string.action_lock_on),
                    icon = Icons.Rounded.GpsFixed,
                    accentColor = if (hud.hasLockOnTarget) MoltenGold else Color(0xFF9FB4D4),
                    size = 48.dp,
                    description = stringResource(R.string.desc_lock_on),
                    testTag = "lock_on_button",
                    onTap = { engine.toggleLockOnTarget() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 102.dp, top = 2.dp)
                )
            }

            // Large HOLD button: ALL 4 Spider-Men (Tobey, Tom, Andrew, Miles!), flying heroes, Dr. Doom, flying vehicles, and custom GLB with FLIGHT/WEB_SWING
            val isCustomGlb = hud.selectedCharacter == PlayableCharacter.CUSTOM_GLB
            val customHasFlight = isCustomGlb && hud.customPowers.contains(CustomPower.FLIGHT)
            val customHasSwing = isCustomGlb && hud.customPowers.contains(CustomPower.WEB_SWING)
            val isAnySpider = effChar == PlayableCharacter.SPIDER_MAN ||
                effChar == PlayableCharacter.SPIDER_TOM ||
                effChar == PlayableCharacter.SPIDER_ANDREW ||
                effChar == PlayableCharacter.SPIDER_MILES
            val showHoldAction = !hud.isDrivingVehicle && (
                isVehicleFlight ||
                    hud.isFlyingHero ||
                    isAnySpider ||
                    effChar == PlayableCharacter.DR_DOOM ||
                    customHasFlight || customHasSwing
                )
            if (showHoldAction) {
                val swingLabel = when {
                    isVehicleFlight -> stringResource(R.string.action_fly_up)
                    customHasFlight -> stringResource(R.string.action_fly)
                    customHasSwing -> stringResource(R.string.action_swing)
                    hud.selectedCharacter == PlayableCharacter.PROFESSOR_X -> stringResource(R.string.action_hover)
                    hud.isFlyingHero -> stringResource(R.string.action_fly)
                    hud.selectedCharacter == PlayableCharacter.DR_DOOM -> stringResource(R.string.action_glide)
                    else -> stringResource(R.string.action_swing)
                }
                val swingAccent = when {
                    hud.isSwinging || isVehicleFlight || customHasFlight -> IncursionEmerald
                    hud.selectedCharacter == PlayableCharacter.JOHNNY_STORM && hud.isFlameOn -> Color(0xFFFF8822)
                    hud.selectedCharacter == PlayableCharacter.MAGNETO -> Color(0xFFC06CFF)
                    hud.selectedCharacter == PlayableCharacter.SENTRY -> if (hud.isVoidForm) Color(0xFF9EA7B8) else MoltenGold
                    hud.selectedCharacter == PlayableCharacter.THOR -> if (hud.isOdinPower) Color(0xFFFFD84D) else Color(0xFF5CE1FF)
                    hud.selectedCharacter == PlayableCharacter.STEVE_ROGERS -> Color(0xFF5CE1FF)
                    hud.selectedCharacter == PlayableCharacter.PROFESSOR_X -> MoltenGold
                    hud.selectedCharacter == PlayableCharacter.SAM_WILSON -> Color(0xFF4BA6FF)
                    hud.isFlyingHero -> IncursionEmerald
                    else -> MoltenGold
                }
                HoldActionButton(
                    label = swingLabel,
                    icon = Icons.Rounded.Bolt,
                    accentColor = swingAccent,
                    size = 66.dp,
                    description = stringResource(R.string.desc_swing),
                    testTag = "swing_button",
                    onHoldChanged = { held -> engine.swingHeld = held },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 26.dp, end = 4.dp)
                )
            }

            // Secondary tap button: SALTO / BAJAR (descend in Fantasticar or Rocket!)
            TapActionButton(
                label = if (isVehicleFlight) stringResource(R.string.action_fly_down) else stringResource(R.string.action_jump),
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

            // Secondary tap button: Ranged Power / Weapon
            if (!isVehicleFlight) {
                val infinityColors = listOf(
                    Color(0xFFB832FF),
                    Color(0xFF2E9BFF),
                    Color(0xFFFF2B3A),
                    Color(0xFFFF9420),
                    Color(0xFF24FF6E),
                    Color(0xFFFFE030)
                )
                val activeStoneColor = infinityColors.getOrElse(hud.selectedInfinityStone) { Color(0xFFB832FF) }
                val rangedLabel = when {
                    isCustomGlb -> when {
                        hud.customPowers.contains(CustomPower.INFINITY_GAUNTLET) -> stringResource(R.string.action_gauntlet)
                        hud.customPowers.contains(CustomPower.TIME_REWIND) -> stringResource(R.string.action_time_rewind)
                        hud.customPowers.contains(CustomPower.OPTIC_BLAST) -> stringResource(R.string.action_optic)
                        hud.customPowers.contains(CustomPower.FIRE_BLAST) -> stringResource(R.string.action_fireball)
                        hud.customPowers.contains(CustomPower.LIGHTNING) -> stringResource(R.string.action_lightning)
                        hud.customPowers.contains(CustomPower.TEN_RINGS) -> stringResource(R.string.action_rings)
                        hud.customPowers.contains(CustomPower.WATER_BLAST) -> stringResource(R.string.action_water)
                        hud.customPowers.contains(CustomPower.DOOM_ENERGY) -> stringResource(R.string.action_energy)
                        hud.customPowers.contains(CustomPower.TRACER_GUNS) -> stringResource(R.string.action_shoot)
                        hud.customPowers.contains(CustomPower.MAGNETISM) -> stringResource(R.string.action_magnet_pulse)
                        hud.customPowers.contains(CustomPower.PSYCHIC) -> stringResource(R.string.action_psychic)
                        hud.customPowers.contains(CustomPower.VOID_SHADOW) -> stringResource(R.string.action_void_blast)
                        hud.customPowers.contains(CustomPower.INVIS_DOME) -> stringResource(R.string.action_force_blast)
                        hud.customPowers.contains(CustomPower.SHIELD_THROW) -> stringResource(R.string.action_shield)
                        hud.customPowers.contains(CustomPower.GAMMA_100) ||
                            hud.customPowers.contains(CustomPower.RED_GAMMA_100) -> stringResource(R.string.action_smash)
                        hud.customPowers.contains(CustomPower.SYMBIOTE_SPEED) -> stringResource(R.string.action_web)
                        else -> stringResource(R.string.action_web)
                    }
                    effChar == PlayableCharacter.THANOS -> stringResource(R.string.action_gauntlet)
                    effChar == PlayableCharacter.HULK ||
                        effChar == PlayableCharacter.RED_HULK ||
                        effChar == PlayableCharacter.HULK_MAESTRO -> stringResource(R.string.action_smash)
                    effChar == PlayableCharacter.VENOM -> stringResource(R.string.action_web)
                    effChar == PlayableCharacter.LOKI -> stringResource(R.string.action_energy)
                    effChar == PlayableCharacter.GHOST_RIDER -> stringResource(R.string.action_fireball)
                    effChar == PlayableCharacter.MOON_KNIGHT -> stringResource(R.string.action_moon_wave)
                    effChar == PlayableCharacter.SPIDER_TOM ||
                        effChar == PlayableCharacter.SPIDER_ANDREW ||
                        effChar == PlayableCharacter.SPIDER_MILES -> stringResource(R.string.action_web)
                    effChar == PlayableCharacter.DR_STRANGE -> stringResource(R.string.action_energy)
                    effChar == PlayableCharacter.KANG -> stringResource(R.string.action_quantum)
                    effChar == PlayableCharacter.SHURI -> stringResource(R.string.action_sonic)
                    effChar == PlayableCharacter.CYCLOPS -> stringResource(R.string.action_optic)
                    effChar == PlayableCharacter.JOHNNY_STORM -> stringResource(R.string.action_fireball)
                    effChar == PlayableCharacter.DEADPOOL ||
                        effChar == PlayableCharacter.RED_GUARDIAN ||
                        effChar == PlayableCharacter.BUCKY ||
                        effChar == PlayableCharacter.AVA_STARR ||
                        effChar == PlayableCharacter.YELENA -> stringResource(R.string.action_shoot)
                    effChar == PlayableCharacter.SUE_STORM -> stringResource(R.string.action_force_blast)
                    effChar == PlayableCharacter.MAGNETO -> stringResource(R.string.action_magnet_pulse)
                    effChar == PlayableCharacter.DR_DOOM -> stringResource(R.string.action_energy)
                    effChar == PlayableCharacter.SENTRY -> stringResource(if (hud.isVoidForm) R.string.action_void_blast else R.string.action_energy)
                    effChar == PlayableCharacter.THOR || effChar == PlayableCharacter.STEVE_ROGERS -> stringResource(R.string.action_lightning)
                    effChar == PlayableCharacter.PROFESSOR_X -> stringResource(R.string.action_psychic)
                    effChar == PlayableCharacter.SAM_WILSON -> stringResource(if (hud.isShieldOut) R.string.action_shield_out else R.string.action_shield)
                    effChar == PlayableCharacter.SHANG_CHI -> stringResource(R.string.action_rings)
                    effChar == PlayableCharacter.NAMOR -> stringResource(R.string.action_water)
                    else -> stringResource(R.string.action_web)
                }
                val rangedAccent = when {
                    isCustomGlb -> when {
                        hud.customPowers.contains(CustomPower.INFINITY_GAUNTLET) -> activeStoneColor
                        hud.customPowers.contains(CustomPower.TIME_REWIND) -> Color(0xFF24FF6E)
                        hud.customPowers.contains(CustomPower.GAMMA_100) -> Color(0xFF42FF4C)
                        hud.customPowers.contains(CustomPower.RED_GAMMA_100) -> Color(0xFFFF2F24)
                        hud.customPowers.contains(CustomPower.SYMBIOTE_SPEED) -> Color(0xFFE6ECF5)
                        hud.customPowers.contains(CustomPower.OPTIC_BLAST) -> Color(0xFFFF2424)
                        hud.customPowers.contains(CustomPower.FIRE_BLAST) -> Color(0xFFFF8822)
                        hud.customPowers.contains(CustomPower.LIGHTNING) -> Color(0xFF5CE1FF)
                        hud.customPowers.contains(CustomPower.TEN_RINGS) -> Color(0xFFFFC928)
                        hud.customPowers.contains(CustomPower.WATER_BLAST) -> Color(0xFF28D2E8)
                        hud.customPowers.contains(CustomPower.DOOM_ENERGY) -> IncursionEmerald
                        hud.customPowers.contains(CustomPower.TRACER_GUNS) -> MoltenGold
                        hud.customPowers.contains(CustomPower.MAGNETISM) -> Color(0xFFC06CFF)
                        hud.customPowers.contains(CustomPower.PSYCHIC) -> Color(0xFFFFE066)
                        hud.customPowers.contains(CustomPower.VOID_SHADOW) -> Color(0xFF8C96AA)
                        hud.customPowers.contains(CustomPower.INVIS_DOME) -> Color(0xFF5CE1FF)
                        hud.customPowers.contains(CustomPower.SHIELD_THROW) -> SpiderCrimson
                        else -> SilverWeb
                    }
                    effChar == PlayableCharacter.THANOS -> activeStoneColor
                    effChar == PlayableCharacter.HULK || effChar == PlayableCharacter.HULK_MAESTRO -> Color(0xFF42FF4C)
                    effChar == PlayableCharacter.RED_HULK -> Color(0xFFFF2F24)
                    effChar == PlayableCharacter.VENOM -> Color(0xFFE6ECF5)
                    effChar == PlayableCharacter.LOKI -> if (hud.isLokiGolden) Color(0xFFFFD83B) else Color(0xFF28E068)
                    effChar == PlayableCharacter.GHOST_RIDER -> Color(0xFFFF6D12)
                    effChar == PlayableCharacter.MOON_KNIGHT -> Color(0xFFE6EEF8)
                    effChar == PlayableCharacter.SPIDER_TOM -> Color(0xFFE6282E)
                    effChar == PlayableCharacter.SPIDER_ANDREW -> Color(0xFF3E8BFF)
                    effChar == PlayableCharacter.SPIDER_MILES -> Color(0xFFFF3A3A)
                    effChar == PlayableCharacter.DR_STRANGE -> if (hud.isStrangeSupreme) Color(0xFF9C4DFF) else Color(0xFFFF881E)
                    effChar == PlayableCharacter.KANG -> Color(0xFF3CE6FF)
                    effChar == PlayableCharacter.NIGHTCRAWLER -> Color(0xFFB54CFF)
                    effChar == PlayableCharacter.MYSTIQUE -> Color(0xFF3A9BFF)
                    effChar == PlayableCharacter.SHURI -> Color(0xFFB24CFF)
                    effChar == PlayableCharacter.CYCLOPS -> Color(0xFFFF2424)
                    effChar == PlayableCharacter.JOHNNY_STORM -> Color(0xFFFF8822)
                    effChar == PlayableCharacter.DEADPOOL -> MoltenGold
                    effChar == PlayableCharacter.RED_GUARDIAN || effChar == PlayableCharacter.BUCKY -> Color(0xFFFF6D5A)
                    effChar == PlayableCharacter.AVA_STARR -> Color(0xFFE6282E)
                    effChar == PlayableCharacter.YELENA -> Color(0xFF4CC9FF)
                    effChar == PlayableCharacter.SUE_STORM -> Color(0xFF5CE1FF)
                    effChar == PlayableCharacter.MAGNETO -> Color(0xFFC06CFF)
                    effChar == PlayableCharacter.DR_DOOM -> IncursionEmerald
                    effChar == PlayableCharacter.SENTRY -> if (hud.isVoidForm) Color(0xFF8C96AA) else MoltenGold
                    effChar == PlayableCharacter.THOR -> if (hud.isOdinPower) Color(0xFFFFD84D) else Color(0xFF5CE1FF)
                    effChar == PlayableCharacter.STEVE_ROGERS -> Color(0xFF5CE1FF)
                    effChar == PlayableCharacter.PROFESSOR_X -> Color(0xFFFFE066)
                    effChar == PlayableCharacter.SAM_WILSON -> if (hud.isShieldOut) WarningCoral else SpiderCrimson
                    effChar == PlayableCharacter.SHANG_CHI -> Color(0xFFFFC928)
                    effChar == PlayableCharacter.NAMOR -> Color(0xFF28D2E8)
                    else -> SilverWeb
                }
                TapActionButton(
                    label = rangedLabel,
                    icon = Icons.Rounded.SportsMartialArts,
                    accentColor = rangedAccent,
                    size = 58.dp,
                    description = stringResource(R.string.desc_web),
                    testTag = "web_shot_button",
                    onTap = { engine.requestWebShot() },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 78.dp, bottom = 18.dp)
                )

                // Dedicated INVOCAR button for Thor & Steve Rogers (sky-to-ground lightning strike)
                if (hud.selectedCharacter == PlayableCharacter.THOR || hud.selectedCharacter == PlayableCharacter.STEVE_ROGERS) {
                    val summonAccent = if (hud.selectedCharacter == PlayableCharacter.THOR && hud.isOdinPower) {
                        Color(0xFFFFD84D)
                    } else {
                        Color(0xFF5CE1FF)
                    }
                    TapActionButton(
                        label = stringResource(R.string.action_summon_bolt),
                        icon = Icons.Rounded.Bolt,
                        accentColor = summonAccent,
                        size = 54.dp,
                        cooldownFraction = hud.zipCooldownFraction,
                        description = stringResource(R.string.action_summon_bolt),
                        testTag = "summon_lightning_button",
                        onTap = { engine.requestZip() },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, bottom = 18.dp)
                    )
                }

                // Secondary tap button: Unique Character Special Power (incl. Custom GLB SIZE_SHIFT 1cm/3m!)
                val showSpecialButton = hud.selectedCharacter != PlayableCharacter.STEVE_ROGERS
                if (showSpecialButton) {
                    val customHasSpecial = isCustomGlb && (
                        hud.customPowers.contains(CustomPower.GAMMA_100) ||
                            hud.customPowers.contains(CustomPower.RED_GAMMA_100) ||
                            hud.customPowers.contains(CustomPower.INFINITY_GAUNTLET) ||
                            hud.customPowers.contains(CustomPower.TIME_REWIND) ||
                            hud.customPowers.contains(CustomPower.SYMBIOTE_SPEED) ||
                            hud.customPowers.contains(CustomPower.SIZE_SHIFT) ||
                            hud.customPowers.contains(CustomPower.OPTIC_MEGA) ||
                            hud.customPowers.contains(CustomPower.FLAME_ON) ||
                            hud.customPowers.contains(CustomPower.ODIN_FORCE) ||
                            hud.customPowers.contains(CustomPower.TSUNAMI) ||
                            hud.customPowers.contains(CustomPower.TEN_RINGS) ||
                            hud.customPowers.contains(CustomPower.PHASE_SHIFT) ||
                            hud.customPowers.contains(CustomPower.RAPID_COMBO) ||
                            hud.customPowers.contains(CustomPower.CLAW_DASH) ||
                            hud.customPowers.contains(CustomPower.STRETCH_STRIKE) ||
                            hud.customPowers.contains(CustomPower.INVIS_DOME) ||
                            hud.customPowers.contains(CustomPower.SUPER_PUNCH) ||
                            hud.customPowers.contains(CustomPower.LIGHTNING) ||
                            hud.customPowers.contains(CustomPower.VOID_SHADOW) ||
                            hud.customPowers.contains(CustomPower.PSYCHIC) ||
                            hud.customPowers.contains(CustomPower.MAGNETISM) ||
                            hud.customPowers.contains(CustomPower.DOOM_ENERGY)
                        )
                    val hasSpecial = customHasSpecial ||
                        effChar == PlayableCharacter.THANOS ||
                        effChar == PlayableCharacter.HULK ||
                        effChar == PlayableCharacter.RED_HULK ||
                        effChar == PlayableCharacter.HULK_MAESTRO ||
                        effChar == PlayableCharacter.VENOM ||
                        effChar == PlayableCharacter.LOKI ||
                        effChar == PlayableCharacter.GHOST_RIDER ||
                        effChar == PlayableCharacter.MOON_KNIGHT ||
                        effChar == PlayableCharacter.SPIDER_TOM ||
                        effChar == PlayableCharacter.SPIDER_ANDREW ||
                        effChar == PlayableCharacter.SPIDER_MILES ||
                        effChar == PlayableCharacter.DR_STRANGE ||
                        effChar == PlayableCharacter.KANG ||
                        effChar == PlayableCharacter.NIGHTCRAWLER ||
                        effChar == PlayableCharacter.MYSTIQUE ||
                        effChar == PlayableCharacter.SHURI ||
                        effChar == PlayableCharacter.CYCLOPS ||
                        effChar == PlayableCharacter.JOHNNY_STORM ||
                        effChar == PlayableCharacter.SUE_STORM ||
                        effChar == PlayableCharacter.MAGNETO ||
                        effChar == PlayableCharacter.BEN_GRIMM ||
                        effChar == PlayableCharacter.DR_DOOM ||
                        effChar == PlayableCharacter.SENTRY ||
                        effChar == PlayableCharacter.THOR ||
                        effChar == PlayableCharacter.PROFESSOR_X ||
                        effChar == PlayableCharacter.SAM_WILSON ||
                        effChar == PlayableCharacter.RED_GUARDIAN ||
                        effChar == PlayableCharacter.SHANG_CHI ||
                        effChar == PlayableCharacter.NAMOR ||
                        effChar == PlayableCharacter.BEAST ||
                        effChar == PlayableCharacter.ANT_MAN ||
                        effChar == PlayableCharacter.BUCKY ||
                        effChar == PlayableCharacter.AVA_STARR ||
                        effChar == PlayableCharacter.YELENA
                    val specialLabel = when {
                        isCustomGlb -> when {
                            hud.customPowers.contains(CustomPower.GAMMA_100) -> stringResource(if (hud.isHulk100) R.string.action_gamma_off else R.string.action_gamma_100)
                            hud.customPowers.contains(CustomPower.RED_GAMMA_100) -> stringResource(if (hud.isHulk100) R.string.action_gamma_off else R.string.action_gamma_100)
                            hud.customPowers.contains(CustomPower.TIME_REWIND) -> stringResource(R.string.action_time_rewind)
                            hud.customPowers.contains(CustomPower.INFINITY_GAUNTLET) -> stringResource(R.string.action_gauntlet)
                            hud.customPowers.contains(CustomPower.SYMBIOTE_SPEED) -> stringResource(if (hud.isVenomSpeedBoost) R.string.action_speed_off else R.string.action_symbiote_speed)
                            hud.customPowers.contains(CustomPower.SIZE_SHIFT) -> when {
                                hud.customSizeMode < 0 -> "1 CM"
                                hud.customSizeMode > 0 -> "3 M"
                                else -> stringResource(R.string.action_size_shift)
                            }
                            hud.customPowers.contains(CustomPower.OPTIC_MEGA) -> stringResource(R.string.action_optic_mega)
                            hud.customPowers.contains(CustomPower.FLAME_ON) -> stringResource(if (hud.isFlameOn) R.string.action_flame_off else R.string.action_flame_on)
                            hud.customPowers.contains(CustomPower.ODIN_FORCE) -> stringResource(if (hud.isOdinPower) R.string.action_odin_off else R.string.action_odin_on)
                            hud.customPowers.contains(CustomPower.TSUNAMI) -> stringResource(R.string.action_tsunami)
                            hud.customPowers.contains(CustomPower.TEN_RINGS) -> stringResource(R.string.action_ring_burst)
                            hud.customPowers.contains(CustomPower.PHASE_SHIFT) -> stringResource(if (hud.isInvisible) R.string.action_phase else R.string.action_invis)
                            hud.customPowers.contains(CustomPower.RAPID_COMBO) -> stringResource(R.string.action_combo)
                            hud.customPowers.contains(CustomPower.CLAW_DASH) -> stringResource(R.string.action_smash)
                            hud.customPowers.contains(CustomPower.STRETCH_STRIKE) -> stringResource(R.string.action_smash)
                            hud.customPowers.contains(CustomPower.INVIS_DOME) -> stringResource(R.string.action_force_dome)
                            hud.customPowers.contains(CustomPower.SUPER_PUNCH) -> stringResource(R.string.action_smash)
                            hud.customPowers.contains(CustomPower.LIGHTNING) -> stringResource(R.string.action_summon_bolt)
                            hud.customPowers.contains(CustomPower.VOID_SHADOW) -> stringResource(if (hud.isVoidForm) R.string.action_void_off else R.string.action_void_on)
                            hud.customPowers.contains(CustomPower.PSYCHIC) -> stringResource(R.string.action_mind_pulse)
                            hud.customPowers.contains(CustomPower.MAGNETISM) -> stringResource(if (hud.hasGrabbedCar) R.string.action_magnet_throw else R.string.action_magnet_grab)
                            hud.customPowers.contains(CustomPower.DOOM_ENERGY) -> stringResource(R.string.action_energy)
                            else -> stringResource(R.string.action_zip)
                        }
                        effChar == PlayableCharacter.HULK ||
                            effChar == PlayableCharacter.RED_HULK ||
                            effChar == PlayableCharacter.HULK_MAESTRO -> stringResource(if (hud.isHulk100) R.string.action_gamma_off else R.string.action_gamma_100)
                        effChar == PlayableCharacter.VENOM -> stringResource(if (hud.isVenomSpeedBoost) R.string.action_speed_off else R.string.action_symbiote_speed)
                        effChar == PlayableCharacter.THANOS -> stringResource(R.string.action_gauntlet)
                        effChar == PlayableCharacter.LOKI -> stringResource(if (hud.isLokiGolden) R.string.action_loki_normal else R.string.action_loki_gold)
                        effChar == PlayableCharacter.GHOST_RIDER -> stringResource(R.string.action_tornado)
                        effChar == PlayableCharacter.MOON_KNIGHT -> stringResource(R.string.action_moon_wave)
                        effChar == PlayableCharacter.SPIDER_TOM -> stringResource(R.string.action_spider_boost)
                        effChar == PlayableCharacter.SPIDER_ANDREW -> stringResource(R.string.action_spider_agility)
                        effChar == PlayableCharacter.SPIDER_MILES -> stringResource(R.string.action_venom_blast)
                        effChar == PlayableCharacter.DR_STRANGE -> stringResource(if (hud.isStrangeSupreme) R.string.action_strange_normal else R.string.action_strange_supreme)
                        effChar == PlayableCharacter.KANG -> stringResource(R.string.action_time_freeze)
                        effChar == PlayableCharacter.NIGHTCRAWLER -> stringResource(R.string.action_teleport)
                        effChar == PlayableCharacter.MYSTIQUE -> stringResource(R.string.action_mystique_copy)
                        effChar == PlayableCharacter.SHURI -> stringResource(R.string.action_shuri_surge)
                        effChar == PlayableCharacter.CYCLOPS -> stringResource(R.string.action_optic_mega)
                        effChar == PlayableCharacter.ANT_MAN -> when {
                            hud.customSizeMode < 0 -> "1 CM"
                            hud.customSizeMode > 0 -> "3 M"
                            else -> stringResource(R.string.action_size_shift)
                        }
                        effChar == PlayableCharacter.AVA_STARR -> stringResource(if (hud.isInvisible) R.string.action_phase else R.string.action_invis)
                        effChar == PlayableCharacter.YELENA -> stringResource(R.string.action_combo)
                        effChar == PlayableCharacter.JOHNNY_STORM -> stringResource(if (hud.isFlameOn) R.string.action_flame_off else R.string.action_flame_on)
                        effChar == PlayableCharacter.SUE_STORM -> stringResource(R.string.action_force_dome)
                        effChar == PlayableCharacter.MAGNETO -> stringResource(if (hud.hasGrabbedCar) R.string.action_magnet_throw else R.string.action_magnet_grab)
                        effChar == PlayableCharacter.BEN_GRIMM ||
                            effChar == PlayableCharacter.RED_GUARDIAN ||
                            effChar == PlayableCharacter.BUCKY ||
                            effChar == PlayableCharacter.BEAST -> stringResource(R.string.action_smash)
                        effChar == PlayableCharacter.DR_DOOM -> stringResource(R.string.action_energy)
                        effChar == PlayableCharacter.SENTRY -> stringResource(if (hud.isVoidForm) R.string.action_void_off else R.string.action_void_on)
                        effChar == PlayableCharacter.THOR -> stringResource(if (hud.isOdinPower) R.string.action_odin_off else R.string.action_odin_on)
                        effChar == PlayableCharacter.PROFESSOR_X -> stringResource(R.string.action_mind_pulse)
                        effChar == PlayableCharacter.SAM_WILSON -> stringResource(R.string.action_force_blast)
                        effChar == PlayableCharacter.SHANG_CHI -> stringResource(R.string.action_ring_burst)
                        effChar == PlayableCharacter.NAMOR -> stringResource(R.string.action_tsunami)
                        else -> stringResource(R.string.action_zip)
                    }
                    val specialAccent = when {
                        isCustomGlb -> when {
                            hud.customPowers.contains(CustomPower.GAMMA_100) -> if (hud.isHulk100) WarningCoral else Color(0xFF42FF4C)
                            hud.customPowers.contains(CustomPower.RED_GAMMA_100) -> if (hud.isHulk100) MoltenGold else Color(0xFFFF2F24)
                            hud.customPowers.contains(CustomPower.TIME_REWIND) -> Color(0xFF24FF6E)
                            hud.customPowers.contains(CustomPower.INFINITY_GAUNTLET) -> activeStoneColor
                            hud.customPowers.contains(CustomPower.SYMBIOTE_SPEED) -> if (hud.isVenomSpeedBoost) Color(0xFF7CF4FF) else Color(0xFFE6ECF5)
                            hud.customPowers.contains(CustomPower.SIZE_SHIFT) -> Color(0xFFE84CFF)
                            hud.customPowers.contains(CustomPower.OPTIC_MEGA) -> Color(0xFFFF4D2E)
                            hud.customPowers.contains(CustomPower.FLAME_ON) -> if (hud.isFlameOn) WarningCoral else Color(0xFFFF8822)
                            hud.customPowers.contains(CustomPower.ODIN_FORCE) -> if (hud.isOdinPower) Color(0xFF5CE1FF) else Color(0xFFFFD84D)
                            hud.customPowers.contains(CustomPower.TSUNAMI) -> if (hud.isTsunamiActive) Color(0xFF7CF4FF) else Color(0xFF1BB8E0)
                            hud.customPowers.contains(CustomPower.TEN_RINGS) -> Color(0xFFFFC928)
                            hud.customPowers.contains(CustomPower.PHASE_SHIFT) -> if (hud.isInvisible) Color(0xFFE6282E) else Color(0xFFDCE2E8)
                            hud.customPowers.contains(CustomPower.RAPID_COMBO) -> Color(0xFFF0D46E)
                            hud.customPowers.contains(CustomPower.CLAW_DASH) -> Color(0xFFE8B916)
                            hud.customPowers.contains(CustomPower.STRETCH_STRIKE) -> Color(0xFF4CA8FF)
                            hud.customPowers.contains(CustomPower.INVIS_DOME) -> Color(0xFF5CE1FF)
                            hud.customPowers.contains(CustomPower.SUPER_PUNCH) -> Color(0xFFFF8A33)
                            hud.customPowers.contains(CustomPower.LIGHTNING) -> Color(0xFF5CE1FF)
                            hud.customPowers.contains(CustomPower.VOID_SHADOW) -> Color(0xFF7D869A)
                            hud.customPowers.contains(CustomPower.PSYCHIC) -> Color(0xFFFFE066)
                            hud.customPowers.contains(CustomPower.MAGNETISM) -> Color(0xFFC06CFF)
                            hud.customPowers.contains(CustomPower.DOOM_ENERGY) -> IncursionEmerald
                            else -> IncursionEmerald
                        }
                        effChar == PlayableCharacter.HULK ||
                            effChar == PlayableCharacter.HULK_MAESTRO -> if (hud.isHulk100) WarningCoral else Color(0xFF42FF4C)
                        effChar == PlayableCharacter.RED_HULK -> if (hud.isHulk100) MoltenGold else Color(0xFFFF2F24)
                        effChar == PlayableCharacter.VENOM -> if (hud.isVenomSpeedBoost) Color(0xFF7CF4FF) else Color(0xFFE6ECF5)
                        effChar == PlayableCharacter.THANOS -> activeStoneColor
                        effChar == PlayableCharacter.LOKI -> if (hud.isLokiGolden) Color(0xFFFFD83B) else Color(0xFF28E068)
                        effChar == PlayableCharacter.GHOST_RIDER -> Color(0xFFFF6D12)
                        effChar == PlayableCharacter.MOON_KNIGHT -> Color(0xFFE6EEF8)
                        effChar == PlayableCharacter.SPIDER_TOM -> if (hud.isSpiderBoost) MoltenGold else Color(0xFFE6282E)
                        effChar == PlayableCharacter.SPIDER_ANDREW -> if (hud.isSpiderBoost) Color(0xFF5CE1FF) else Color(0xFF3E8BFF)
                        effChar == PlayableCharacter.SPIDER_MILES -> Color(0xFFFFD426)
                        effChar == PlayableCharacter.DR_STRANGE -> if (hud.isStrangeSupreme) Color(0xFF9C4DFF) else Color(0xFFFF881E)
                        effChar == PlayableCharacter.KANG -> Color(0xFF3CE6FF)
                        effChar == PlayableCharacter.NIGHTCRAWLER -> Color(0xFFB54CFF)
                        effChar == PlayableCharacter.MYSTIQUE -> Color(0xFF3A9BFF)
                        effChar == PlayableCharacter.SHURI -> if (hud.isShuriSurge) Color(0xFFFFD426) else Color(0xFFB24CFF)
                        effChar == PlayableCharacter.CYCLOPS -> Color(0xFFFF4D2E)
                        effChar == PlayableCharacter.ANT_MAN -> Color(0xFFE84CFF)
                        effChar == PlayableCharacter.BUCKY -> Color(0xFFB8C4CE)
                        effChar == PlayableCharacter.AVA_STARR -> if (hud.isInvisible) Color(0xFFE6282E) else Color(0xFFDCE2E8)
                        effChar == PlayableCharacter.YELENA -> Color(0xFFF0D46E)
                        effChar == PlayableCharacter.JOHNNY_STORM -> if (hud.isFlameOn) WarningCoral else Color(0xFFFF8822)
                        effChar == PlayableCharacter.SUE_STORM -> if (hud.hasActiveDome || hud.forceShieldActive || hud.isInvisible) Color(0xFF5CE1FF) else SilverWeb
                        effChar == PlayableCharacter.MAGNETO -> if (hud.hasGrabbedCar) WarningCoral else Color(0xFFC06CFF)
                        effChar == PlayableCharacter.BEN_GRIMM -> Color(0xFFFF9032)
                        effChar == PlayableCharacter.RED_GUARDIAN -> Color(0xFFD94A38)
                        effChar == PlayableCharacter.DR_DOOM -> IncursionEmerald
                        effChar == PlayableCharacter.SENTRY -> if (hud.isVoidForm) MoltenGold else Color(0xFF7D869A)
                        effChar == PlayableCharacter.THOR -> if (hud.isOdinPower) Color(0xFF5CE1FF) else Color(0xFFFFD84D)
                        effChar == PlayableCharacter.PROFESSOR_X -> Color(0xFFFFE066)
                        effChar == PlayableCharacter.SAM_WILSON -> Color(0xFF4BA6FF)
                        effChar == PlayableCharacter.SHANG_CHI -> Color(0xFFFFC928)
                        effChar == PlayableCharacter.NAMOR -> if (hud.isTsunamiActive) Color(0xFF7CF4FF) else Color(0xFF1BB8E0)
                        effChar == PlayableCharacter.BEAST -> Color(0xFF3E84E8)
                        else -> IncursionEmerald
                    }
                    val showSpecialCooldown = hud.selectedCharacter == PlayableCharacter.CYCLOPS ||
                        hud.selectedCharacter == PlayableCharacter.THANOS ||
                        hud.selectedCharacter == PlayableCharacter.BEN_GRIMM ||
                        hud.selectedCharacter == PlayableCharacter.RED_GUARDIAN ||
                        hud.selectedCharacter == PlayableCharacter.BUCKY ||
                        hud.selectedCharacter == PlayableCharacter.AVA_STARR ||
                        hud.selectedCharacter == PlayableCharacter.YELENA ||
                        hud.selectedCharacter == PlayableCharacter.BEAST ||
                        hud.selectedCharacter == PlayableCharacter.SHANG_CHI ||
                        hud.selectedCharacter == PlayableCharacter.NAMOR ||
                        hud.selectedCharacter == PlayableCharacter.DR_DOOM ||
                        hud.selectedCharacter == PlayableCharacter.PROFESSOR_X ||
                        hud.selectedCharacter == PlayableCharacter.SAM_WILSON ||
                        hud.selectedCharacter == PlayableCharacter.SPIDER_MAN ||
                        customHasSpecial
                    val specialCooldown = if (hasSpecial) hud.specialCooldownFraction else hud.zipCooldownFraction
                    TapActionButton(
                        label = specialLabel,
                        icon = Icons.Rounded.Navigation,
                        accentColor = specialAccent,
                        size = 54.dp,
                        cooldownFraction = if (showSpecialCooldown) specialCooldown else 0f,
                        description = stringResource(if (hasSpecial) R.string.desc_special else R.string.desc_zip),
                        testTag = "zip_button",
                        onTap = { if (hasSpecial) engine.requestSpecial() else engine.requestZip() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp, end = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiversePortalOverlay(engine: GameEngine) {
    val destinations = listOf(
        GameZone.EARTH_828_CITY to R.string.portal_dest_baxter,
        GameZone.LATVERIA_CITY to R.string.portal_dest_latveria,
        GameZone.BAXTER_GARAGE to R.string.portal_dest_garage,
        GameZone.BATTLEWORLD_SURFACE to R.string.portal_dest_battleworld,
        GameZone.EARTH_616_CITY to R.string.portal_dest_616,
        GameZone.EARTH_10005_MANSION to R.string.portal_dest_mansion,
        GameZone.SENTINEL_ZONE to R.string.portal_dest_sentinels,
        GameZone.EARTH_1127_CITY to R.string.portal_dest_1127
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA060812))
            .clickable { engine.dismissPortalTravelMenu() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xF0101728),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.92f)
                .border(2.dp, Color(0xFFFFB82E), RoundedCornerShape(22.dp))
                .clickable(enabled = false) { }
                .testTag("multiverse_portal_menu")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.portal_menu_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFFFFD054)
                )
                Text(
                    text = stringResource(R.string.portal_menu_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFB5C4DF)
                )
                destinations.forEach { (zone, labelRes) ->
                    Surface(
                        color = Color(0xFF1A2540),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .border(1.dp, Color(0x66FFC43D), RoundedCornerShape(12.dp))
                            .clickable { engine.teleportViaPortal(zone) }
                            .testTag("portal_dest_${zone.name.lowercase()}")
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
                Surface(
                    color = Color(0xFF281A22),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { engine.dismissPortalTravelMenu() }
                        .testTag("portal_menu_cancel")
                ) {
                    Text(
                        text = stringResource(R.string.travel_cancel),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = WarningCoral,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MystiqueDisguiseOverlay(hud: GameHudState, engine: GameEngine) {
    val options = listOf(
        PlayableCharacter.YELENA,
        PlayableCharacter.BUCKY,
        PlayableCharacter.SHURI,
        PlayableCharacter.SPIDER_MAN,
        PlayableCharacter.SPIDER_TOM,
        PlayableCharacter.SPIDER_ANDREW,
        PlayableCharacter.SPIDER_MILES,
        PlayableCharacter.WOLVERINE,
        PlayableCharacter.CYCLOPS,
        PlayableCharacter.DEADPOOL,
        PlayableCharacter.STEVE_ROGERS,
        PlayableCharacter.RED_GUARDIAN,
        PlayableCharacter.DR_STRANGE,
        PlayableCharacter.LOKI,
        PlayableCharacter.GHOST_RIDER,
        PlayableCharacter.MOON_KNIGHT,
        PlayableCharacter.KANG,
        PlayableCharacter.NIGHTCRAWLER
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA060812))
            .clickable { engine.dismissMystiqueMenu() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xF0101728),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 440.dp)
                .border(2.dp, Color(0xFF3A9BFF), RoundedCornerShape(22.dp))
                .clickable(enabled = false) { }
                .testTag("mystique_disguise_menu")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.mystique_menu_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFF66B8FF)
                )
                Text(
                    text = stringResource(R.string.mystique_menu_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFB5C4DF)
                )
                androidx.compose.foundation.lazy.LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    item {
                        val isOrig = hud.mystiqueDisguise == null
                        Surface(
                            color = if (isOrig) Color(0xFF1E4C8A) else Color(0xFF1A2540),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { engine.applyMystiqueDisguise(null) }
                                .testTag("mystique_orig_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.mystique_original),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }
                    items(options.size) { idx ->
                        val c = options[idx]
                        val selected = hud.mystiqueDisguise == c
                        Surface(
                            color = if (selected) Color(0xFF1E4C8A) else Color(0xFF1A2540),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { engine.applyMystiqueDisguise(c) }
                                .testTag("mystique_pick_${c.name.lowercase()}")
                        ) {
                            Text(
                                text = c.displayName.uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
                Surface(
                    color = Color(0xFF281A22),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { engine.dismissMystiqueMenu() }
                        .testTag("mystique_menu_cancel")
                ) {
                    Text(
                        text = stringResource(R.string.travel_cancel),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = WarningCoral,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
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
