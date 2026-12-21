package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Public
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameEngine
import com.example.game.GameHudState
import com.example.game.GameZone
import com.example.game.PlayableCharacter
import com.example.ui.theme.CardGlass
import com.example.ui.theme.IncursionEmerald
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverWeb
import com.example.ui.theme.SoftBorder

/**
 * In-game Character Selector overlay matching the user's exact layout:
 * Left side: grid of face portrait boxes with names underneath ("Acá los personajes").
 * Right side: SKIN / MODELO preview panel with skin chips & confirm button ("Acá la skin o modelo").
 */
@Composable
fun CharacterSelectorOverlay(
    hud: GameHudState,
    engine: GameEngine
) {
    var previewChar by remember(hud.selectedCharacter) { mutableStateOf(hud.selectedCharacter) }
    var previewSkin by remember(hud.selectedCharacter, hud.selectedSkinIndex) {
        mutableIntStateOf(hud.selectedSkinIndex.coerceIn(0, hud.selectedCharacter.skinLabels.lastIndex))
    }

    val accent = Color(previewChar.primaryColor)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8050810))
            .clickable(enabled = true) {} // consume background touches
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xF00B111E),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .border(1.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.selector_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = SilverWeb
                        )
                        Text(
                            text = "Toca una cara y elige tu skin o modelo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedAsh
                        )
                    }
                    Surface(
                        color = CardGlass,
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, SoftBorder, CircleShape)
                    ) {
                        IconButton(
                            onClick = { engine.closeCharacterSelector() },
                            modifier = Modifier.testTag("selector_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.btn_back),
                                tint = SilverWeb
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Split layout: LEFT face grid | RIGHT Skin/Model panel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // LEFT: Face boxes grid with names underneath
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 98.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                    ) {
                        items(PlayableCharacter.entries) { character ->
                            val isSelected = character == previewChar
                            val isActive = character == hud.selectedCharacter
                            val charColor = Color(character.primaryColor)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) charColor.copy(alpha = 0.24f) else Color(0x66121A2B)
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) charColor else SoftBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        previewChar = character
                                        previewSkin = if (character == hud.selectedCharacter) hud.selectedSkinIndex else 0
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("char_card_${character.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(charColor.copy(alpha = 0.45f), Color(0xFF0A0F1A))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MinifigFacePortrait(
                                        character = character,
                                        skinIndex = if (character == previewChar) previewSkin else 0,
                                        modifier = Modifier.size(54.dp)
                                    )
                                    if (isActive) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(IncursionEmerald),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = ObsidianVoid,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = character.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 10.sp
                                    ),
                                    color = if (isSelected) SilverWeb else SilverWeb.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // RIGHT: SKIN / MODELO preview panel
                    Surface(
                        color = Color(0x99101829),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.selector_skin_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp
                                ),
                                color = accent
                            )

                            // Big glossy face + torso showcase
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.radialGradient(
                                            listOf(accent.copy(alpha = 0.42f), Color(0xFF0A0F1B))
                                        )
                                    )
                                    .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                MinifigFacePortrait(
                                    character = previewChar,
                                    skinIndex = previewSkin,
                                    modifier = Modifier.size(80.dp)
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = previewChar.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SilverWeb
                                )
                                Text(
                                    text = previewChar.subtitle + if (previewChar.isBigFig) " • Big-Fig" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedAsh
                                )
                            }

                            // Skin pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                previewChar.skinLabels.forEachIndexed { idx, label ->
                                    val selected = idx == previewSkin
                                    Surface(
                                        color = if (selected) accent.copy(alpha = 0.28f) else Color(0x55182236),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .border(
                                                1.5.dp,
                                                if (selected) accent else SoftBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { previewSkin = idx }
                                            .testTag("skin_chip_$idx")
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) SilverWeb else MutedAsh,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Confirm selection button
                            Button(
                                onClick = { engine.selectCharacter(previewChar, previewSkin) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = if (previewChar == PlayableCharacter.WOLVERINE || previewChar == PlayableCharacter.BEN_GRIMM) ObsidianVoid else SilverWeb
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("selector_confirm_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.selector_confirm),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Crisp vector minifigure head portrait rendered right on Canvas (zero bitmap bloat!) */
@Composable
private fun MinifigFacePortrait(
    character: PlayableCharacter,
    skinIndex: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.54f
        val headW = w * 0.60f
        val headH = h * 0.56f
        val headLeft = cx - headW * 0.5f
        val headTop = cy - headH * 0.5f
        val skinColor = when {
            character == PlayableCharacter.SPIDER_MAN && skinIndex == 1 -> Color(0xFF1A1D24)
            character == PlayableCharacter.SPIDER_MAN -> Color(0xFFD91E2A)
            character == PlayableCharacter.DEADPOOL && skinIndex == 1 -> Color(0xFFCFD4DC)
            character == PlayableCharacter.DEADPOOL -> Color(0xFFBE181E)
            character == PlayableCharacter.BEN_GRIMM -> if (skinIndex == 1) Color(0xFFE05E14) else Color(0xFFF08124)
            character == PlayableCharacter.JOHNNY_STORM && skinIndex == 1 -> Color(0xFFFF8818)
            character == PlayableCharacter.DR_DOOM -> Color(0xFFC6CCD2)
            else -> Color(0xFFF0C6A8)
        }

        // Top minifigure stud
        drawRoundRect(
            color = skinColor.copy(alpha = 0.9f),
            topLeft = Offset(cx - w * 0.14f, headTop - h * 0.10f),
            size = Size(w * 0.28f, h * 0.12f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Head cylinder body
        drawRoundRect(
            color = skinColor,
            topLeft = Offset(headLeft, headTop),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )

        when (character) {
            PlayableCharacter.SPIDER_MAN -> {
                if (skinIndex == 0) {
                    // Subtle web lines
                    drawLine(Color(0x55121216), Offset(cx, headTop), Offset(cx, headTop + headH), 1.6f)
                    drawLine(Color(0x55121216), Offset(headLeft, cy), Offset(headLeft + headW, cy), 1.6f)
                }
                // Iconic slanted white Spider-Man lenses
                val lensColor = Color.White
                drawOval(lensColor, Offset(cx - headW * 0.40f, cy - headH * 0.20f), Size(headW * 0.30f, headH * 0.24f))
                drawOval(lensColor, Offset(cx + headW * 0.10f, cy - headH * 0.20f), Size(headW * 0.30f, headH * 0.24f))
                drawOval(Color(0xFF101318), Offset(cx - headW * 0.40f, cy - headH * 0.20f), Size(headW * 0.30f, headH * 0.24f), style = Stroke(3.2f))
                drawOval(Color(0xFF101318), Offset(cx + headW * 0.10f, cy - headH * 0.20f), Size(headW * 0.30f, headH * 0.24f), style = Stroke(3.2f))
            }
            PlayableCharacter.DEADPOOL -> {
                val patch = if (skinIndex == 1) Color(0xFF151820) else Color(0xFF121216)
                drawOval(patch, Offset(cx - headW * 0.42f, cy - headH * 0.28f), Size(headW * 0.33f, headH * 0.46f))
                drawOval(patch, Offset(cx + headW * 0.09f, cy - headH * 0.28f), Size(headW * 0.33f, headH * 0.46f))
                drawOval(Color.White, Offset(cx - headW * 0.32f, cy - headH * 0.12f), Size(headW * 0.16f, headH * 0.11f))
                drawOval(Color.White, Offset(cx + headW * 0.16f, cy - headH * 0.12f), Size(headW * 0.16f, headH * 0.11f))
            }
            PlayableCharacter.DR_DOOM -> {
                // Dark emerald hood framing the steel iron mask
                val hood = if (skinIndex == 1) Color(0xFF1C4852) else Color(0xFF0E6828)
                drawRoundRect(
                    color = hood,
                    topLeft = Offset(headLeft - w * 0.08f, headTop - h * 0.12f),
                    size = Size(headW + w * 0.16f, headH + h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.26f, w * 0.26f),
                    style = Stroke(width = w * 0.14f)
                )
                // Stern black eyes + grill mouthplate
                drawCircle(Color(0xFF121418), radius = w * 0.065f, center = Offset(cx - headW * 0.20f, cy - headH * 0.08f))
                drawCircle(Color(0xFF121418), radius = w * 0.065f, center = Offset(cx + headW * 0.20f, cy - headH * 0.08f))
                drawCircle(Color.White, radius = w * 0.025f, center = Offset(cx - headW * 0.20f, cy - headH * 0.08f))
                drawCircle(Color.White, radius = w * 0.025f, center = Offset(cx + headW * 0.20f, cy - headH * 0.08f))
                drawLine(Color(0xFF181B20), Offset(cx - headW * 0.22f, cy + headH * 0.22f), Offset(cx + headW * 0.22f, cy + headH * 0.22f), 3.5f)
            }
            PlayableCharacter.BEN_GRIMM -> {
                // Rock seam lines across orange big-fig head
                drawLine(Color(0x668A3208), Offset(headLeft, headTop + headH * 0.26f), Offset(headLeft + headW, headTop + headH * 0.22f), 2.5f)
                drawLine(Color(0x668A3208), Offset(cx - w * 0.08f, headTop), Offset(cx + w * 0.04f, headTop + headH * 0.28f), 2.5f)
                // Heavy brow & gritted teeth grin
                drawCircle(Color(0xFF141418), radius = w * 0.045f, center = Offset(cx - headW * 0.20f, cy - headH * 0.04f))
                drawCircle(Color(0xFF141418), radius = w * 0.045f, center = Offset(cx + headW * 0.20f, cy - headH * 0.04f))
                drawRect(Color.White, Offset(cx - headW * 0.20f, cy + headH * 0.18f), Size(headW * 0.40f, headH * 0.12f))
                drawRect(Color(0xFF141418), Offset(cx - headW * 0.20f, cy + headH * 0.18f), Size(headW * 0.40f, headH * 0.12f), style = Stroke(2.4f))
            }
            else -> {
                // Hair cap for Reed, Sue, Johnny, Wolverine, Magneto
                val hairColor = when (character) {
                    PlayableCharacter.REED_RICHARDS -> Color(0xFF563420)
                    PlayableCharacter.SUE_STORM -> Color(0xFFF6D93C)
                    PlayableCharacter.JOHNNY_STORM -> if (skinIndex == 1) Color(0xFFFFF046) else Color(0xFFFFE126)
                    PlayableCharacter.WOLVERINE -> Color(0xFF111216)
                    PlayableCharacter.MAGNETO -> Color(0xFFD8DEE6)
                    PlayableCharacter.SPIDER_MAN,
                    PlayableCharacter.DEADPOOL,
                    PlayableCharacter.DR_DOOM,
                    PlayableCharacter.BEN_GRIMM -> Color(0xFF2B2B30)
                }
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.06f, headTop + headH * 0.24f)
                    lineTo(headLeft - w * 0.04f, headTop - h * 0.12f)
                    lineTo(cx, headTop - h * 0.18f)
                    lineTo(headLeft + headW + w * 0.04f, headTop - h * 0.12f)
                    lineTo(headLeft + headW + w * 0.06f, headTop + headH * 0.24f)
                    close()
                }
                drawPath(hairPath, hairColor)
                // Glossy minifigure eyes
                drawCircle(Color(0xFF16161B), radius = w * 0.042f, center = Offset(cx - headW * 0.20f, cy - headH * 0.02f))
                drawCircle(Color(0xFF16161B), radius = w * 0.042f, center = Offset(cx + headW * 0.20f, cy - headH * 0.02f))
                drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx - headW * 0.22f, cy - headH * 0.05f))
                drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx + headW * 0.18f, cy - headH * 0.05f))
                val mouthColor = if (character == PlayableCharacter.SUE_STORM) Color(0xFF8C242C) else Color(0xFF1A1618)
                drawLine(mouthColor, Offset(cx - headW * 0.15f, cy + headH * 0.22f), Offset(cx + headW * 0.15f, cy + headH * 0.22f), 3f)
            }
        }
    }
}

/** Free Roam world-edge teleport picker letting players jump smoothly between Torre Baxter and Latveria */
@Composable
fun TravelPickerOverlay(engine: GameEngine) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8050810))
            .clickable(enabled = true) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xF00B111E),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .border(1.5.dp, Color(0xFF39A8E8).copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Flight, contentDescription = null, tint = Color(0xFF39A8E8), modifier = Modifier.size(30.dp))
                Text(
                    text = stringResource(R.string.travel_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = SilverWeb,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { engine.travelToZone(GameZone.EARTH_828_CITY) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5), contentColor = SilverWeb),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("travel_baxter_button")
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.travel_baxter), style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = { engine.travelToZone(GameZone.LATVERIA_CITY) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B8A3C), contentColor = SilverWeb),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("travel_latveria_button")
                    ) {
                        Text(stringResource(R.string.travel_latveria), style = MaterialTheme.typography.labelLarge)
                    }
                }
                OutlinedButton(
                    onClick = { engine.closeTravelPicker() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("travel_cancel_button")
                ) {
                    Text(stringResource(R.string.travel_cancel), style = MaterialTheme.typography.labelLarge, color = MutedAsh)
                }
            }
        }
    }
}

/** Placeholder intro overlay for approaching Castle Doom (ready for the user's future uploaded cutscene!) */
@Composable
fun DoomIntroPlaceholderOverlay(onFinish: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEE040A06), Color(0xEE0B1F12), Color(0xEE040906))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.doom_intro_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = IncursionEmerald,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.doom_intro_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = SilverWeb,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(containerColor = IncursionEmerald, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("skip_doom_intro_button")
            ) {
                Text(stringResource(R.string.btn_skip_scene), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
