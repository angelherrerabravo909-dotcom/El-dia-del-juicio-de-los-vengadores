package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BattleMatchState
import com.example.game.BattleSetupStep
import com.example.game.GameEngine
import com.example.game.GameHudState
import com.example.game.PlayableCharacter
import com.example.game.WorldId
import com.example.ui.theme.IncursionEmerald
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverWeb
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SpiderCrimson
import com.example.ui.theme.WarningCoral

/**
 * Full Battle Mode UI:
 * - SETUP: Sleek left-side glass panel leaving the RIGHT HALF completely clear so the
 *   player sees a LIVE rotating close-up 3D view of their selected hero!
 *   Steps: SELECT_PLAYER -> SELECT_OPPONENTS (multi + count 1..6) -> SELECT_MAP (ONLY the 4 Earths!)
 * - FIGHTING: Compact top combat badge + locked target HP bar.
 * - VICTORY / DEFEAT: Clean rematch / change / exit dialog.
 */
@Composable
fun BattleModeOverlay(hud: GameHudState, engine: GameEngine) {
    when (hud.battleState) {
        BattleMatchState.NONE -> Unit
        BattleMatchState.SETUP -> BattleSetupSidePanel(hud, engine)
        BattleMatchState.FIGHTING -> BattleCombatHud(hud, engine)
        BattleMatchState.VICTORY -> BattleResultCard(
            title = stringResource(R.string.battle_victory_title),
            subtitle = stringResource(R.string.battle_victory_sub),
            accent = IncursionEmerald,
            engine = engine
        )
        BattleMatchState.DEFEAT -> BattleResultCard(
            title = stringResource(R.string.battle_defeat_title),
            subtitle = stringResource(R.string.battle_defeat_sub),
            accent = WarningCoral,
            engine = engine
        )
    }
}

@Composable
private fun BattleSetupSidePanel(hud: GameHudState, engine: GameEngine) {
    BackHandler {
        when (hud.battleSetupStep) {
            BattleSetupStep.SELECT_PLAYER -> engine.closeBattleSetup()
            BattleSetupStep.SELECT_OPPONENTS -> engine.setBattleSetupStep(BattleSetupStep.SELECT_PLAYER)
            BattleSetupStep.SELECT_MAP -> engine.setBattleSetupStep(BattleSetupStep.SELECT_OPPONENTS)
        }
    }

    val playableRoster = remember {
        PlayableCharacter.entries.filter { it != PlayableCharacter.CUSTOM_GLB }
    }
    // Battle Mode maps: ONLY the 4 Earths (NO Battleworld!)
    val battleEarths = remember {
        listOf(WorldId.EARTH_1127, WorldId.EARTH_828, WorldId.EARTH_616, WorldId.EARTH_10005)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0.0f to Color(0xCC060A14),
                    0.54f to Color(0x88060A14),
                    0.66f to Color.Transparent,
                    1.0f to Color.Transparent
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Left-side setup panel (54% width max so right side cleanly frames the LIVE 3D character!)
        Surface(
            color = Color(0xE00A1120),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                .fillMaxHeight()
                .fillMaxWidth(0.56f)
                .widthIn(min = 310.dp, max = 460.dp)
                .border(1.2.dp, SoftBorder, RoundedCornerShape(18.dp))
                .testTag("battle_setup_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header with Step Pill & Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsMartialArts,
                            contentDescription = null,
                            tint = SpiderCrimson,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.battle_mode_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = SilverWeb
                            )
                            Text(
                                text = when (hud.battleSetupStep) {
                                    BattleSetupStep.SELECT_PLAYER -> stringResource(R.string.battle_step_player)
                                    BattleSetupStep.SELECT_OPPONENTS -> stringResource(R.string.battle_step_opponents)
                                    BattleSetupStep.SELECT_MAP -> stringResource(R.string.battle_step_map)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MoltenGold
                            )
                        }
                    }
                    IconButton(
                        onClick = { engine.closeBattleSetup() },
                        modifier = Modifier.testTag("battle_setup_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.btn_close),
                            tint = SilverWeb
                        )
                    }
                }

                // Step content
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (hud.battleSetupStep) {
                        BattleSetupStep.SELECT_PLAYER -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 104.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(playableRoster, key = { it.name }) { ch ->
                                        val selected = hud.battlePlayerChar == ch
                                        BattleCharacterChip(
                                            character = ch,
                                            selected = selected,
                                            testTag = "battle_player_${ch.name.lowercase()}",
                                            onClick = { engine.selectBattlePlayer(ch, 0) }
                                        )
                                    }
                                }
                                // Skin selector for selected hero
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.battle_skin_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedAsh
                                    )
                                    hud.battlePlayerChar.skinLabels.forEachIndexed { idx, label ->
                                        val active = hud.battlePlayerSkin == idx
                                        Surface(
                                            color = if (active) MoltenGold else Color(0x55162134),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .border(
                                                    1.dp,
                                                    if (active) Color.White else SoftBorder,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable { engine.selectBattlePlayer(hud.battlePlayerChar, idx) }
                                                .testTag("battle_skin_$idx")
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
                                                ),
                                                color = if (active) ObsidianVoid else SilverWeb,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        BattleSetupStep.SELECT_OPPONENTS -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Opponent count selector (1..6)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.battle_count_label),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SilverWeb
                                    )
                                    (1..6).forEach { cnt ->
                                        val active = hud.battleOpponentCount == cnt
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (active) SpiderCrimson else Color(0x66162134))
                                                .border(
                                                    1.dp,
                                                    if (active) Color.White else SoftBorder,
                                                    CircleShape
                                                )
                                                .clickable { engine.setBattleOpponentCount(cnt) }
                                                .testTag("battle_count_$cnt"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$cnt",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                // Multi-select opponent heroes
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 104.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(playableRoster, key = { it.name }) { ch ->
                                        val picked = hud.battleOpponentPool.contains(ch)
                                        BattleCharacterChip(
                                            character = ch,
                                            selected = picked,
                                            accentOverride = SpiderCrimson,
                                            testTag = "battle_opp_${ch.name.lowercase()}",
                                            onClick = { engine.toggleBattleOpponent(ch) }
                                        )
                                    }
                                }
                            }
                        }

                        BattleSetupStep.SELECT_MAP -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.battle_maps_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedAsh
                                )
                                battleEarths.forEach { w ->
                                    val selected = hud.battleWorld == w
                                    Surface(
                                        color = if (selected) Color(0xDD1A2C4A) else Color(0x6610192A),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                width = if (selected) 1.6.dp else 1.dp,
                                                color = if (selected) IncursionEmerald else SoftBorder,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { engine.selectBattleWorld(w) }
                                            .testTag("battle_map_${w.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Public,
                                                contentDescription = null,
                                                tint = if (selected) IncursionEmerald else SilverWeb,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = w.title,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = if (selected) Color.White else SilverWeb
                                                )
                                                Text(
                                                    text = w.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MutedAsh,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = IncursionEmerald,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom navigation row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            when (hud.battleSetupStep) {
                                BattleSetupStep.SELECT_PLAYER -> engine.closeBattleSetup()
                                BattleSetupStep.SELECT_OPPONENTS -> engine.setBattleSetupStep(BattleSetupStep.SELECT_PLAYER)
                                BattleSetupStep.SELECT_MAP -> engine.setBattleSetupStep(BattleSetupStep.SELECT_OPPONENTS)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("battle_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.battle_back))
                    }

                    Button(
                        onClick = {
                            when (hud.battleSetupStep) {
                                BattleSetupStep.SELECT_PLAYER -> engine.setBattleSetupStep(BattleSetupStep.SELECT_OPPONENTS)
                                BattleSetupStep.SELECT_OPPONENTS -> engine.setBattleSetupStep(BattleSetupStep.SELECT_MAP)
                                BattleSetupStep.SELECT_MAP -> engine.startBattleMatch()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hud.battleSetupStep == BattleSetupStep.SELECT_MAP) IncursionEmerald else SpiderCrimson,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("battle_next_button")
                    ) {
                        Text(
                            text = if (hud.battleSetupStep == BattleSetupStep.SELECT_MAP) {
                                stringResource(R.string.battle_fight_btn)
                            } else {
                                stringResource(R.string.battle_next)
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Right-side floating name label underneath the unobstructed LIVE 3D character close-up!
        Surface(
            color = Color(0xCC0A1120),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 26.dp, bottom = 20.dp)
                .border(1.dp, MoltenGold.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = hud.battlePlayerChar.displayName.uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    text = hud.battlePlayerChar.skinLabels.getOrElse(hud.battlePlayerSkin) { "Clásico" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MoltenGold
                )
            }
        }
    }
}

@Composable
private fun BattleCharacterChip(
    character: PlayableCharacter,
    selected: Boolean,
    testTag: String,
    accentOverride: Color? = null,
    onClick: () -> Unit
) {
    val accent = accentOverride ?: Color(character.primaryColor)
    Surface(
        color = if (selected) accent.copy(alpha = 0.28f) else Color(0x66121A2C),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) Color.White else SoftBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(character.primaryColor))
                    .border(1.dp, Color(character.accentColor), CircleShape)
            )
            Text(
                text = character.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 10.sp
                ),
                color = if (selected) Color.White else SilverWeb,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun BattleCombatHud(hud: GameHudState, engine: GameEngine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = 10.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Opponents left badge + quick Exit
            Surface(
                color = Color(0xCC0C1220),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, SpiderCrimson.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "RIVALES: ${hud.battleAliveCount}/${hud.battleTotalCount}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.battle_exit_short),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = WarningCoral,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { engine.exitBattleMode() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("battle_exit_match_btn")
                    )
                }
            }

            // Locked Target Health Bar
            if (hud.hasLockOnTarget && hud.lockTargetName != null) {
                val frac = (hud.lockTargetHp / hud.lockTargetMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
                Surface(
                    color = Color(0xCC0B101D),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(220.dp)
                        .border(1.dp, MoltenGold.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .testTag("lock_target_hp_bar")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text(
                            text = "ENFOCADO: ${hud.lockTargetName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MoltenGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { frac },
                            color = SpiderCrimson,
                            trackColor = Color(0x55FFFFFF),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleResultCard(
    title: String,
    subtitle: String,
    accent: Color,
    engine: GameEngine
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99060911)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xEE0D1524),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.86f)
                .border(1.8.dp, accent, RoundedCornerShape(20.dp))
                .testTag("battle_result_card")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverWeb
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { engine.rematchBattle() },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("battle_rematch_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.battle_rematch), fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = { engine.openBattleSetup() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("battle_change_btn")
                    ) {
                        Text(stringResource(R.string.battle_change))
                    }
                }
                OutlinedButton(
                    onClick = { engine.exitBattleMode() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("battle_exit_btn")
                ) {
                    Text(stringResource(R.string.battle_exit))
                }
            }
        }
    }
}
