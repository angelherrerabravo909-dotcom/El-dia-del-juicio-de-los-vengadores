package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.example.game.GamePhase
import com.example.game.VehicleKind
import com.example.ui.theme.CardGlass
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverWeb
import com.example.ui.theme.SoftBorder

/**
 * In-game Vehicle Selector mirroring CharacterSelectorOverlay:
 * Left side: grid of vehicle miniatures & names (Auto Clásico, Moto Turbo).
 * Right side: SKIN / MODELO preview panel with colorway chips + SACAR / MONTAR actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleSelectorOverlay(
    hud: GameHudState,
    engine: GameEngine
) {
    var previewKind by remember(hud.selectedVehicleKind) { mutableStateOf(hud.selectedVehicleKind) }
    var previewSkin by remember(hud.selectedVehicleKind, hud.selectedVehicleSkin) {
        mutableIntStateOf(hud.selectedVehicleSkin.coerceIn(0, hud.selectedVehicleKind.skinLabels.lastIndex))
    }

    val skinColor = Color(previewKind.skinColors[previewSkin.coerceIn(0, previewKind.skinColors.lastIndex)])
    val canSpawnNow = hud.phase == GamePhase.FREE_ROAM && !hud.isInSpace

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905080F))
            .clickable(enabled = false) {}
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("vehicle_selector_overlay")
    ) {
        Surface(
            color = Color(0xF00B111E),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .align(Alignment.Center)
                .border(1.5.dp, skinColor.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                // Header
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
                            color = skinColor.copy(alpha = 0.22f),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsCar,
                                    contentDescription = null,
                                    tint = skinColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.vehicle_selector_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = SilverWeb
                            )
                            Text(
                                text = "GARAJE • MODO LIBRE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MutedAsh
                            )
                        }
                    }
                    IconButton(
                        onClick = { engine.closeVehicleSelector() },
                        modifier = Modifier.testTag("close_vehicle_selector_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = SilverWeb
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Split body: left vehicle grid, right skin/model showcase
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // LEFT PANEL: Vehicle miniatures & names
                    Surface(
                        color = CardGlass,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .border(1.dp, SoftBorder, RoundedCornerShape(16.dp))
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(VehicleKind.entries) { kind ->
                                val selected = kind == previewKind
                                val cardAccent = Color(kind.primaryColor)
                                Surface(
                                    color = if (selected) cardAccent.copy(alpha = 0.22f) else ObsidianVoid.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) cardAccent else SoftBorder,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            previewKind = kind
                                            previewSkin = 0
                                        }
                                        .testTag("vehicle_card_${kind.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(86.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color(0xFF1A2232), Color(0xFF0E131D))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            VehicleMiniatureCanvas(
                                                kind = kind,
                                                bodyColor = cardAccent,
                                                modifier = Modifier.fillMaxSize().padding(6.dp)
                                            )
                                        }
                                        Text(
                                            text = kind.displayName,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = SilverWeb,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = kind.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = MutedAsh,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // RIGHT PANEL: SKIN / MODELO large preview & spawn/drive buttons
                    Surface(
                        color = CardGlass,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .border(1.dp, skinColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.selector_skin_label),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = skinColor
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(128.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.radialGradient(
                                                listOf(skinColor.copy(alpha = 0.25f), Color(0xFF0A0E17))
                                            )
                                        )
                                        .border(1.dp, skinColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    VehicleMiniatureCanvas(
                                        kind = previewKind,
                                        bodyColor = skinColor,
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 10.dp)
                                    )
                                }
                                Text(
                                    text = "${previewKind.displayName} • ${previewKind.skinLabels[previewSkin]}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SilverWeb
                                )

                                // Skin colorway chips
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    previewKind.skinLabels.forEachIndexed { idx, label ->
                                        val isSel = idx == previewSkin
                                        val swatch = Color(previewKind.skinColors[idx])
                                        Surface(
                                            color = if (isSel) swatch.copy(alpha = 0.28f) else ObsidianVoid.copy(alpha = 0.72f),
                                            shape = RoundedCornerShape(50.dp),
                                            modifier = Modifier
                                                .border(
                                                    width = if (isSel) 1.8.dp else 1.dp,
                                                    color = if (isSel) swatch else SoftBorder,
                                                    shape = RoundedCornerShape(50.dp)
                                                )
                                                .clickable { previewSkin = idx }
                                                .testTag("vehicle_skin_chip_$idx")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch)
                                                        .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = SilverWeb
                                                )
                                                if (isSel) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = swatch,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Action buttons: SACAR (spawn next to hero) + MONTAR (spawn & drive right away!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { engine.selectAndSpawnVehicle(previewKind, previewSkin, mountNow = false) },
                                    enabled = canSpawnNow,
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.2.dp, skinColor.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("vehicle_spawn_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.vehicle_spawn),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SilverWeb
                                    )
                                }
                                Button(
                                    onClick = { engine.selectAndSpawnVehicle(previewKind, previewSkin, mountNow = true) },
                                    enabled = canSpawnNow,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = skinColor,
                                        contentColor = Color(0xFF0A0D14)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("vehicle_drive_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.vehicle_drive),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Crisp side-profile miniature drawing matching the brick-built Auto Clásico and Moto Turbo screenshots */
@Composable
private fun VehicleMiniatureCanvas(
    kind: VehicleKind,
    bodyColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.84f

        if (kind == VehicleKind.CLASSIC_CAR) {
            // Subtle shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.12f, groundY - h * 0.04f),
                size = Size(w * 0.76f, h * 0.09f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            // Gray lower skirt & bumpers
            drawRect(Color(0xFFC8CDD4), Offset(w * 0.08f, h * 0.62f), Size(w * 0.84f, h * 0.11f))
            // Main pastel brick body
            drawRect(bodyColor, Offset(w * 0.10f, h * 0.44f), Size(w * 0.80f, h * 0.20f))
            // Subtle door seam & vertical handle
            drawLine(Color.Black.copy(alpha = 0.22f), Offset(w * 0.39f, h * 0.44f), Offset(w * 0.39f, h * 0.64f), 2f)
            drawLine(Color.Black.copy(alpha = 0.22f), Offset(w * 0.63f, h * 0.44f), Offset(w * 0.63f, h * 0.64f), 2f)
            drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(w * 0.49f, h * 0.50f), Size(w * 0.025f, h * 0.07f), CornerRadius(3f, 3f))
            // Smoked amber wrap-around glass cabin
            val cabin = Path().apply {
                moveTo(w * 0.28f, h * 0.44f)
                lineTo(w * 0.36f, h * 0.20f)
                lineTo(w * 0.66f, h * 0.20f)
                lineTo(w * 0.74f, h * 0.44f)
                close()
            }
            drawPath(cabin, Color(0xCC5C4224))
            // White studded roof bar
            drawRect(Color(0xFFF2F3F7), Offset(w * 0.34f, h * 0.16f), Size(w * 0.34f, h * 0.06f))
            // Black ball-tipped radio antenna on front cowl
            drawLine(Color(0xFF14161A), Offset(w * 0.71f, h * 0.44f), Offset(w * 0.71f, h * 0.24f), 2.5f)
            drawCircle(Color(0xFF14161A), radius = h * 0.032f, center = Offset(w * 0.71f, h * 0.23f))
            // Tall red vertical rear taillight
            drawRect(Color(0xFFED2424), Offset(w * 0.09f, h * 0.44f), Size(w * 0.035f, h * 0.19f))
            // Round translucent front headlight
            drawCircle(Color(0xFFFFF8E2), radius = h * 0.048f, center = Offset(w * 0.90f, h * 0.56f))
            // Grooved rubber wheels with multi-spoke silver rims
            for (wx in floatArrayOf(w * 0.26f, w * 0.74f)) {
                val r = h * 0.155f
                drawCircle(Color(0xFF141518), radius = r, center = Offset(wx, groundY - r * 0.75f))
                drawCircle(Color(0xFFD5DBE2), radius = r * 0.62f, center = Offset(wx, groundY - r * 0.75f))
                drawCircle(Color(0xFF3A3F48), radius = r * 0.20f, center = Offset(wx, groundY - r * 0.75f))
            }
        } else {
            // Moto Turbo miniature
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.14f, groundY - h * 0.04f),
                size = Size(w * 0.72f, h * 0.09f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            val wr = h * 0.21f
            val wy = groundY - wr * 0.78f
            // Rear & front chunky grooved tires with silver rims
            for (wx in floatArrayOf(w * 0.26f, w * 0.76f)) {
                drawCircle(Color(0xFF141518), radius = wr, center = Offset(wx, wy))
                drawCircle(Color(0xFFAEB5BE), radius = wr * 0.60f, center = Offset(wx, wy))
                drawCircle(Color(0xFF282C33), radius = wr * 0.42f, center = Offset(wx, wy), style = Stroke(width = 3f))
            }
            // Black Technic rear swingarm + red/blue pins
            drawRect(Color(0xFF1D2026), Offset(w * 0.26f, wy - h * 0.03f), Size(w * 0.23f, h * 0.07f))
            drawCircle(Color(0xFFDD2C2C), radius = h * 0.025f, center = Offset(w * 0.26f, wy))
            drawCircle(Color(0xFF2B7CE9), radius = h * 0.022f, center = Offset(w * 0.40f, wy))
            drawCircle(Color(0xFFF2CC24), radius = h * 0.024f, center = Offset(w * 0.48f, wy))
            // Yellow telescopic front forks
            drawLine(Color(0xFFF2CC24), Offset(w * 0.66f, h * 0.34f), Offset(w * 0.76f, wy), strokeWidth = 7f)
            // Exposed silver/gray engine block
            drawRect(Color(0xFF9EA5AF), Offset(w * 0.43f, h * 0.40f), Size(w * 0.18f, h * 0.25f))
            drawCircle(Color(0xFFD2D7DE), radius = h * 0.075f, center = Offset(w * 0.50f, h * 0.50f))
            // Orange studded front fairing
            val fairing = Path().apply {
                moveTo(w * 0.57f, h * 0.30f)
                lineTo(w * 0.80f, h * 0.28f)
                lineTo(w * 0.73f, h * 0.48f)
                lineTo(w * 0.60f, h * 0.58f)
                close()
            }
            drawPath(fairing, bodyColor)
            // Smoked windscreen
            val wind = Path().apply {
                moveTo(w * 0.66f, h * 0.29f)
                lineTo(w * 0.77f, h * 0.16f)
                lineTo(w * 0.82f, h * 0.28f)
                close()
            }
            drawPath(wind, Color(0xAA9DA8B6))
            // Silver rocket exhaust muffler angled up
            drawLine(Color(0xFFD0D5DC), Offset(w * 0.40f, h * 0.38f), Offset(w * 0.24f, h * 0.30f), strokeWidth = 10f)
            // Upturned orange tail cowl + red taillight
            val tail = Path().apply {
                moveTo(w * 0.19f, h * 0.22f)
                lineTo(w * 0.39f, h * 0.26f)
                lineTo(w * 0.44f, h * 0.34f)
                lineTo(w * 0.22f, h * 0.30f)
                close()
            }
            drawPath(tail, bodyColor)
            drawCircle(Color(0xFFEF2929), radius = h * 0.032f, center = Offset(w * 0.19f, h * 0.24f))
        }
    }
}
