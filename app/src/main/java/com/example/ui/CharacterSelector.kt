package com.example.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.CustomGlbProfile
import com.example.game.CustomPower
import com.example.game.GameEngine
import com.example.game.GameHudState
import com.example.game.GameZone
import com.example.game.GlbStorage
import com.example.game.PlayableCharacter
import com.example.ui.theme.CardGlass
import com.example.ui.theme.IncursionEmerald
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverWeb
import com.example.ui.theme.SoftBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * In-game Character Selector overlay matching the user's exact layout:
 * Left side: grid of face portrait boxes with names underneath ("Acá los personajes").
 * Right side: SKIN / MODELO preview panel with skin chips & confirm button ("Acá la skin o modelo").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterSelectorOverlay(
    hud: GameHudState,
    engine: GameEngine
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var glbProfiles by remember {
        mutableStateOf(
            if (hud.customGlbProfiles.isNotEmpty()) hud.customGlbProfiles else GlbStorage.peekCachedProfiles()
        )
    }
    var previewGlbId by remember(hud.activeGlbId, hud.selectedCharacter) {
        mutableStateOf(if (hud.selectedCharacter == PlayableCharacter.CUSTOM_GLB) hud.activeGlbId else null)
    }
    var previewChar by remember(hud.selectedCharacter) { mutableStateOf(hud.selectedCharacter) }
    var previewSkin by remember(hud.selectedCharacter, hud.selectedSkinIndex) {
        mutableIntStateOf(hud.selectedSkinIndex.coerceIn(0, hud.selectedCharacter.skinLabels.lastIndex))
    }
    var importStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { GlbStorage.loadProfiles(context) }
        if (loaded != glbProfiles) {
            glbProfiles = loaded
            engine.setCustomGlbProfiles(loaded)
        }
    }

    val glbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        importStatus = "Importando…"
        scope.launch {
            val fileName = withContext(Dispatchers.IO) {
                var name: String? = null
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) name = c.getString(0)
                }
                name ?: uri.lastPathSegment?.substringAfterLast('/')
            }
            val imported = withContext(Dispatchers.IO) { GlbStorage.importFromUri(context, uri, fileName) }
            if (imported != null) {
                val updated = withContext(Dispatchers.IO) { GlbStorage.loadProfiles(context) }
                glbProfiles = updated
                engine.setCustomGlbProfiles(updated)
                previewChar = PlayableCharacter.CUSTOM_GLB
                previewGlbId = imported.id
                importStatus = "GLB importado: ${imported.name}"
            } else {
                importStatus = "No se pudo leer el archivo .glb"
            }
        }
    }

    val selectedGlbProfile = glbProfiles.firstOrNull { it.id == previewGlbId }
    val isPreviewingGlb = previewChar == PlayableCharacter.CUSTOM_GLB && selectedGlbProfile != null
    val accent = if (isPreviewingGlb && selectedGlbProfile != null) {
        Color(selectedGlbProfile.accentHex)
    } else {
        Color(previewChar.primaryColor)
    }
    val builtInChars = remember { PlayableCharacter.entries.filter { it != PlayableCharacter.CUSTOM_GLB } }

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
                .widthIn(max = 860.dp)
                .border(1.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Header with top-corner IMPORTAR GLB button!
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
                            text = importStatus ?: "Toca una cara o importa tu propio modelo .glb",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (importStatus?.startsWith("No") == true) Color(0xFFFF7A6A) else MutedAsh
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = IncursionEmerald.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .border(1.5.dp, IncursionEmerald.copy(alpha = 0.85f), RoundedCornerShape(50.dp))
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { glbPicker.launch(arrayOf("*/*")) }
                                .testTag("import_glb_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = IncursionEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.btn_import_glb),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = IncursionEmerald
                                )
                            }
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
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Split layout: LEFT face + custom GLB grid | RIGHT Skin/Model & 3-Power panel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                    ) {
                        // Built-in Marvel minifigure heroes
                        items(builtInChars) { character ->
                            val isSelected = !isPreviewingGlb && character == previewChar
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
                                        previewGlbId = null
                                        previewSkin = if (character == hud.selectedCharacter) hud.selectedSkinIndex else 0
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("char_card_${character.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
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
                                        skinIndex = if (character == previewChar && !isPreviewingGlb) previewSkin else 0,
                                        modifier = Modifier.size(52.dp)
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

                        // Imported custom GLB characters
                        items(glbProfiles, key = { it.id }) { profile ->
                            val isSelected = isPreviewingGlb && profile.id == previewGlbId
                            val isActive = hud.selectedCharacter == PlayableCharacter.CUSTOM_GLB && hud.activeGlbId == profile.id
                            val pColor = Color(profile.accentHex)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) pColor.copy(alpha = 0.28f) else Color(0x66121A2B))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) pColor else IncursionEmerald.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        previewChar = PlayableCharacter.CUSTOM_GLB
                                        previewGlbId = profile.id
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("glb_card_${profile.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(pColor.copy(alpha = 0.50f), Color(0xFF0A0F1A))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = profile.name,
                                        tint = SilverWeb,
                                        modifier = Modifier.size(34.dp)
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
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = IncursionEmerald,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // RIGHT PANEL: Built-in skin showcase OR Custom GLB 3-Power configurator
                    Surface(
                        color = Color(0x99101829),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1.02f)
                            .fillMaxHeight()
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    ) {
                        if (isPreviewingGlb && selectedGlbProfile != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(accent.copy(alpha = 0.25f))
                                                .border(1.dp, accent, RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = SilverWeb, modifier = Modifier.size(28.dp))
                                        }
                                        Column {
                                            Text(
                                                text = selectedGlbProfile.name,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = SilverWeb,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${selectedGlbProfile.vertexCount} vért. • Configura 3 poderes",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedAsh
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val deleteId = selectedGlbProfile.id
                                            scope.launch {
                                                val updated = withContext(Dispatchers.IO) {
                                                    engine.deleteCustomGlb(context, deleteId)
                                                }
                                                glbProfiles = updated
                                                previewGlbId = null
                                                previewChar = PlayableCharacter.SPIDER_MAN
                                                previewSkin = 0
                                                importStatus = "Modelo eliminado y guardado actualizado"
                                            }
                                        },
                                        modifier = Modifier.testTag("glb_delete_button")
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = Color(0xFFFF6D5A))
                                    }
                                }

                                // 3-Power selector chips + persistent full-body rig & scale config
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Compact auto-saved full-body rig badge + scale slider + rig mode selector
                                    var sliderScale by remember(selectedGlbProfile.id, selectedGlbProfile.baseScale) {
                                        mutableFloatStateOf(selectedGlbProfile.baseScale.coerceIn(0.55f, 1.65f))
                                    }
                                    val rigBadge = when {
                                        selectedGlbProfile.rigMode == "PARTS" -> "PARTES / PIVOTES"
                                        selectedGlbProfile.mappedBones in 6..14 -> "ESQUELETO • ${selectedGlbProfile.mappedBones}h"
                                        else -> "AUTO-RIG • 15h"
                                    }
                                    Surface(
                                        color = Color(0x66121E32),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "RIG: $rigBadge",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = IncursionEmerald
                                                )
                                                Text(
                                                    text = "Escala ${(sliderScale * 100f).roundToInt()}%",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = SilverWeb
                                                )
                                            }
                                            Slider(
                                                value = sliderScale,
                                                onValueChange = { sliderScale = it },
                                                onValueChangeFinished = {
                                                    val committed = sliderScale.coerceIn(0.55f, 1.65f)
                                                    val targetId = selectedGlbProfile.id
                                                    scope.launch {
                                                        val updated = withContext(Dispatchers.IO) {
                                                            GlbStorage.updateProfileConfig(context, targetId, baseScale = committed)
                                                        }
                                                        glbProfiles = updated
                                                        engine.updateCustomGlbConfigLocal(targetId, baseScale = committed, rigMode = null, list = updated)
                                                    }
                                                },
                                                valueRange = 0.55f..1.65f,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = IncursionEmerald,
                                                    activeTrackColor = IncursionEmerald,
                                                    inactiveTrackColor = SoftBorder
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("glb_scale_slider")
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                listOf("AUTO" to "Cuerpo completo", "PARTS" to "Partes").forEach { (code, label) ->
                                                    val isSelectedMode = selectedGlbProfile.rigMode == code ||
                                                        (code == "AUTO" && selectedGlbProfile.rigMode != "PARTS")
                                                    Surface(
                                                        color = if (isSelectedMode) IncursionEmerald.copy(alpha = 0.25f) else Color(0x55182236),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .minimumInteractiveComponentSize()
                                                            .border(
                                                                1.dp,
                                                                if (isSelectedMode) IncursionEmerald else SoftBorder,
                                                                RoundedCornerShape(8.dp)
                                                            )
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                val targetId = selectedGlbProfile.id
                                                                scope.launch {
                                                                    val updated = withContext(Dispatchers.IO) {
                                                                        GlbStorage.updateProfileConfig(context, targetId, rigMode = code)
                                                                    }
                                                                    glbProfiles = updated
                                                                    engine.updateCustomGlbConfigLocal(targetId, baseScale = null, rigMode = code, list = updated)
                                                                }
                                                            }
                                                            .testTag("glb_rig_mode_${code.lowercase()}")
                                                    ) {
                                                        Text(
                                                            text = (if (isSelectedMode) "✓ " else "") + label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 9.5.sp,
                                                                fontWeight = if (isSelectedMode) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            color = if (isSelectedMode) SilverWeb else MutedAsh,
                                                            textAlign = TextAlign.Center,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "PODERES SELECCIONADOS (${selectedGlbProfile.powers.size}/3)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                        color = IncursionEmerald
                                    )
                                    // Quick 1-tap hero power kits so players can copy any hero's full combo instantly!
                                    val heroPresets = listOf(
                                        "Cíclope" to listOf(CustomPower.OPTIC_BLAST, CustomPower.OPTIC_MEGA, CustomPower.SUPER_JUMP),
                                        "Thor" to listOf(CustomPower.LIGHTNING, CustomPower.ODIN_FORCE, CustomPower.FLIGHT),
                                        "Spider" to listOf(CustomPower.WEB_SWING, CustomPower.SUPER_JUMP, CustomPower.SUPER_PUNCH),
                                        "Ant-Man" to listOf(CustomPower.SIZE_SHIFT, CustomPower.SUPER_JUMP, CustomPower.SUPER_PUNCH),
                                        "Namor" to listOf(CustomPower.WATER_BLAST, CustomPower.TSUNAMI, CustomPower.FLIGHT),
                                        "Shang-Chi" to listOf(CustomPower.TEN_RINGS, CustomPower.SUPER_PUNCH, CustomPower.SUPER_JUMP),
                                        "Sue" to listOf(CustomPower.INVIS_DOME, CustomPower.SUPER_JUMP, CustomPower.WEB_SWING),
                                        "Sentry" to listOf(CustomPower.VOID_SHADOW, CustomPower.FLIGHT, CustomPower.SUPER_PUNCH)
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        heroPresets.forEach { (kitName, kitPowers) ->
                                            Surface(
                                                color = Color(0x661A2840),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .border(1.dp, IncursionEmerald.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        val targetId = selectedGlbProfile.id
                                                        scope.launch {
                                                            val updated = withContext(Dispatchers.IO) {
                                                                GlbStorage.updatePowers(context, targetId, kitPowers)
                                                            }
                                                            glbProfiles = updated
                                                            engine.updateCustomGlbPowersLocal(targetId, kitPowers, updated)
                                                        }
                                                    }
                                                    .testTag("preset_${kitName.lowercase()}")
                                            ) {
                                                Text(
                                                    text = "★ $kitName",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                    color = SilverWeb,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "O ELIGE 3 DE LOS ${CustomPower.entries.size} PODERES:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                        color = MutedAsh
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CustomPower.entries.forEach { power ->
                                            val active = selectedGlbProfile.powers.contains(power)
                                            val pColor = Color(power.colorHex)
                                            Surface(
                                                color = if (active) pColor.copy(alpha = 0.28f) else Color(0x55182236),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .border(
                                                        width = if (active) 1.5.dp else 1.dp,
                                                        color = if (active) pColor else SoftBorder,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        val cur = selectedGlbProfile.powers.toMutableList()
                                                        if (active) {
                                                            if (cur.size > 1) cur.remove(power)
                                                        } else {
                                                            if (cur.size >= 3) cur.removeAt(0)
                                                            cur.add(power)
                                                        }
                                                        val targetId = selectedGlbProfile.id
                                                        scope.launch {
                                                            val updated = withContext(Dispatchers.IO) {
                                                                GlbStorage.updatePowers(context, targetId, cur)
                                                            }
                                                            glbProfiles = updated
                                                            engine.updateCustomGlbPowersLocal(targetId, cur, updated)
                                                        }
                                                    }
                                                    .testTag("power_chip_${power.name.lowercase()}")
                                            ) {
                                                Text(
                                                    text = (if (active) "✓ " else "") + power.displayName,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 10.sp
                                                    ),
                                                    color = if (active) SilverWeb else MutedAsh,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        val latest = glbProfiles.firstOrNull { it.id == selectedGlbProfile.id } ?: selectedGlbProfile
                                        engine.selectCustomGlb(latest, glbProfiles)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IncursionEmerald, contentColor = ObsidianVoid),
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
                        } else {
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

                                Button(
                                    onClick = { engine.selectCharacter(previewChar, previewSkin) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = if (
                                            previewChar == PlayableCharacter.WOLVERINE ||
                                            previewChar == PlayableCharacter.BEN_GRIMM ||
                                            previewChar == PlayableCharacter.SENTRY ||
                                            previewChar == PlayableCharacter.PROFESSOR_X
                                        ) ObsidianVoid else SilverWeb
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
            character == PlayableCharacter.SENTRY && skinIndex == 1 -> Color(0xFF0A0A0D)
            character == PlayableCharacter.SAM_WILSON -> Color(0xFF6B412A)
            character == PlayableCharacter.NAMOR -> Color(0xFFC4723A)
            character == PlayableCharacter.BEAST -> Color(0xFF1C5AA8)
            character == PlayableCharacter.THANOS -> Color(0xFF7B3FA6)
            character == PlayableCharacter.HULK -> Color(0xFF839B40)
            character == PlayableCharacter.RED_HULK -> Color(0xFFD6241E)
            character == PlayableCharacter.HULK_MAESTRO -> Color(0xFF5A8D4C)
            character == PlayableCharacter.VENOM -> Color(0xFF14161C)
            character == PlayableCharacter.SHANG_CHI -> Color(0xFFECC4AA)
            character == PlayableCharacter.ANT_MAN -> Color(0xFFBFC6CE)
            character == PlayableCharacter.AVA_STARR -> Color(0xFFE8ECF0)
            character == PlayableCharacter.LOKI -> Color(0xFFECC49E)
            character == PlayableCharacter.GHOST_RIDER -> Color(0xFFF5F6F8)
            character == PlayableCharacter.MOON_KNIGHT -> Color(0xFFF6F8FA)
            character == PlayableCharacter.SPIDER_TOM -> Color(0xFFD61E1C)
            character == PlayableCharacter.SPIDER_ANDREW -> Color(0xFFC41A1C)
            character == PlayableCharacter.SPIDER_MILES -> Color(0xFF14161C)
            character == PlayableCharacter.DR_STRANGE -> Color(0xFFEAC29E)
            character == PlayableCharacter.KANG -> Color(0xFF3486BC)
            character == PlayableCharacter.NIGHTCRAWLER -> Color(0xFF166CCE)
            character == PlayableCharacter.MYSTIQUE -> Color(0xFF166CCA)
            character == PlayableCharacter.SHURI -> Color(0xFF14161C)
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
                    drawLine(Color(0x55121216), Offset(cx, headTop), Offset(cx, headTop + headH), 1.6f)
                    drawLine(Color(0x55121216), Offset(headLeft, cy), Offset(headLeft + headW, cy), 1.6f)
                }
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
                val hood = if (skinIndex == 1) Color(0xFF1C4852) else Color(0xFF0E6828)
                drawRoundRect(
                    color = hood,
                    topLeft = Offset(headLeft - w * 0.08f, headTop - h * 0.12f),
                    size = Size(headW + w * 0.16f, headH + h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.26f, w * 0.26f),
                    style = Stroke(width = w * 0.14f)
                )
                drawCircle(Color(0xFF121418), radius = w * 0.065f, center = Offset(cx - headW * 0.20f, cy - headH * 0.08f))
                drawCircle(Color(0xFF121418), radius = w * 0.065f, center = Offset(cx + headW * 0.20f, cy - headH * 0.08f))
                drawCircle(Color.White, radius = w * 0.025f, center = Offset(cx - headW * 0.20f, cy - headH * 0.08f))
                drawCircle(Color.White, radius = w * 0.025f, center = Offset(cx + headW * 0.20f, cy - headH * 0.08f))
                drawLine(Color(0xFF181B20), Offset(cx - headW * 0.22f, cy + headH * 0.22f), Offset(cx + headW * 0.22f, cy + headH * 0.22f), 3.5f)
            }
            PlayableCharacter.BEN_GRIMM -> {
                drawLine(Color(0x668A3208), Offset(headLeft, headTop + headH * 0.26f), Offset(headLeft + headW, headTop + headH * 0.22f), 2.5f)
                drawLine(Color(0x668A3208), Offset(cx - w * 0.08f, headTop), Offset(cx + w * 0.04f, headTop + headH * 0.28f), 2.5f)
                drawCircle(Color(0xFF141418), radius = w * 0.045f, center = Offset(cx - headW * 0.20f, cy - headH * 0.04f))
                drawCircle(Color(0xFF141418), radius = w * 0.045f, center = Offset(cx + headW * 0.20f, cy - headH * 0.04f))
                drawRect(Color.White, Offset(cx - headW * 0.20f, cy + headH * 0.18f), Size(headW * 0.40f, headH * 0.12f))
                drawRect(Color(0xFF141418), Offset(cx - headW * 0.20f, cy + headH * 0.18f), Size(headW * 0.40f, headH * 0.12f), style = Stroke(2.4f))
            }
            PlayableCharacter.SENTRY -> {
                val isVoid = skinIndex == 1
                val hairCol = if (isVoid) Color(0xFF16181F) else Color(0xFFEDE09E)
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.09f, headTop + headH * 0.65f)
                    lineTo(headLeft - w * 0.08f, headTop - h * 0.14f)
                    lineTo(cx, headTop - h * 0.20f)
                    lineTo(headLeft + headW + w * 0.08f, headTop - h * 0.14f)
                    lineTo(headLeft + headW + w * 0.09f, headTop + headH * 0.65f)
                    lineTo(headLeft + headW - w * 0.02f, headTop + headH * 0.22f)
                    lineTo(headLeft + w * 0.02f, headTop + headH * 0.22f)
                    close()
                }
                drawPath(hairPath, hairCol)
                if (isVoid) {
                    // Iconic Void pinpoint glowing white eyes on solid black face!
                    drawCircle(Color.White, radius = w * 0.032f, center = Offset(cx - headW * 0.18f, cy - headH * 0.02f))
                    drawCircle(Color.White, radius = w * 0.032f, center = Offset(cx + headW * 0.18f, cy - headH * 0.02f))
                } else {
                    drawCircle(Color(0xFF16161B), radius = w * 0.042f, center = Offset(cx - headW * 0.19f, cy - headH * 0.02f))
                    drawCircle(Color(0xFF16161B), radius = w * 0.042f, center = Offset(cx + headW * 0.19f, cy - headH * 0.02f))
                    drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx - headW * 0.21f, cy - headH * 0.05f))
                    drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx + headW * 0.17f, cy - headH * 0.05f))
                    drawLine(Color(0xFF2B201A), Offset(cx - headW * 0.16f, cy + headH * 0.22f), Offset(cx + headW * 0.16f, cy + headH * 0.22f), 2.8f)
                }
            }
            PlayableCharacter.PROFESSOR_X -> {
                // Iconic yellow hoverchair framing bald Charles Xavier!
                drawRoundRect(
                    color = Color(0xFFF2D422),
                    topLeft = Offset(headLeft - w * 0.14f, headTop + headH * 0.04f),
                    size = Size(headW + w * 0.28f, headH * 0.96f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = Stroke(width = w * 0.09f)
                )
                drawRoundRect(
                    color = skinColor,
                    topLeft = Offset(headLeft, headTop),
                    size = Size(headW, headH),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                )
                // Forehead lines & gray brows
                drawLine(Color(0x558B654B), Offset(cx - headW * 0.22f, headTop + headH * 0.20f), Offset(cx + headW * 0.22f, headTop + headH * 0.20f), 1.8f)
                drawLine(Color(0xFF9EA4AC), Offset(cx - headW * 0.30f, cy - headH * 0.14f), Offset(cx - headW * 0.08f, cy - headH * 0.12f), 3f)
                drawLine(Color(0xFF9EA4AC), Offset(cx + headW * 0.08f, cy - headH * 0.12f), Offset(cx + headW * 0.30f, cy - headH * 0.14f), 3f)
                drawCircle(Color(0xFF16161B), radius = w * 0.040f, center = Offset(cx - headW * 0.19f, cy - headH * 0.02f))
                drawCircle(Color(0xFF16161B), radius = w * 0.040f, center = Offset(cx + headW * 0.19f, cy - headH * 0.02f))
                drawLine(Color(0xFF1A1618), Offset(cx - headW * 0.16f, cy + headH * 0.22f), Offset(cx + headW * 0.16f, cy + headH * 0.22f), 2.5f)
            }
            PlayableCharacter.SAM_WILSON -> {
                // Dark swept hair + crisp white mask framing + red goggles!
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.05f, headTop + headH * 0.32f)
                    lineTo(headLeft - w * 0.04f, headTop - h * 0.12f)
                    lineTo(cx, headTop - h * 0.17f)
                    lineTo(headLeft + headW + w * 0.04f, headTop - h * 0.12f)
                    lineTo(headLeft + headW + w * 0.05f, headTop + headH * 0.32f)
                    close()
                }
                drawPath(hairPath, Color(0xFF181A20))
                // White chin cowl & red goggles
                drawRoundRect(Color(0xFFEFF3F8), Offset(headLeft, headTop + headH * 0.22f), Size(headW, headH * 0.42f), CornerRadius(6f, 6f), style = Stroke(3.2f))
                drawCircle(Color(0xFFDF2426), radius = w * 0.088f, center = Offset(cx - headW * 0.19f, cy - headH * 0.03f))
                drawCircle(Color(0xFFDF2426), radius = w * 0.088f, center = Offset(cx + headW * 0.19f, cy - headH * 0.03f))
                drawCircle(Color(0xFF181A20), radius = w * 0.088f, center = Offset(cx - headW * 0.19f, cy - headH * 0.03f), style = Stroke(2.4f))
                drawCircle(Color(0xFF181A20), radius = w * 0.088f, center = Offset(cx + headW * 0.19f, cy - headH * 0.03f), style = Stroke(2.4f))
                drawLine(Color.White, Offset(cx - headW * 0.16f, cy + headH * 0.24f), Offset(cx + headW * 0.16f, cy + headH * 0.24f), 3.2f)
            }
            PlayableCharacter.RED_GUARDIAN -> {
                // Dark crimson helmet dome + white star + dark bearded jaw!
                val helmPath = Path().apply {
                    moveTo(headLeft - w * 0.06f, headTop + headH * 0.62f)
                    lineTo(headLeft - w * 0.06f, headTop - h * 0.12f)
                    lineTo(cx, headTop - h * 0.19f)
                    lineTo(headLeft + headW + w * 0.06f, headTop - h * 0.12f)
                    lineTo(headLeft + headW + w * 0.06f, headTop + headH * 0.62f)
                    lineTo(headLeft + headW - w * 0.04f, headTop + headH * 0.48f)
                    lineTo(headLeft + w * 0.04f, headTop + headH * 0.48f)
                    close()
                }
                drawPath(helmPath, Color(0xFF8C1B20))
                // White forehead star
                drawCircle(Color.White, radius = w * 0.068f, center = Offset(cx, headTop + headH * 0.06f))
                drawCircle(Color(0xFF8C1B20), radius = w * 0.068f, center = Offset(cx, headTop + headH * 0.06f), style = Stroke(1.6f))
                // Flesh eye cutout + brown beard
                drawRect(Color(0xFFF0C6A8), Offset(headLeft + headW * 0.12f, cy - headH * 0.16f), Size(headW * 0.76f, headH * 0.30f))
                drawCircle(Color(0xFF16161B), radius = w * 0.038f, center = Offset(cx - headW * 0.18f, cy - headH * 0.02f))
                drawCircle(Color(0xFF16161B), radius = w * 0.038f, center = Offset(cx + headW * 0.18f, cy - headH * 0.02f))
                drawRect(Color(0xFF3A2418), Offset(headLeft + headW * 0.08f, cy + headH * 0.16f), Size(headW * 0.84f, headH * 0.24f))
            }
            PlayableCharacter.SHANG_CHI -> {
                // Swept black hair + determined face + twin golden Ten Rings at bottom corners!
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.06f, headTop + headH * 0.36f)
                    lineTo(headLeft - w * 0.05f, headTop - h * 0.14f)
                    lineTo(cx, headTop - h * 0.20f)
                    lineTo(headLeft + headW + w * 0.05f, headTop - h * 0.14f)
                    lineTo(headLeft + headW + w * 0.06f, headTop + headH * 0.36f)
                    close()
                }
                drawPath(hairPath, Color(0xFF18191E))
                drawLine(Color(0xFF221A18), Offset(cx - headW * 0.30f, cy - headH * 0.16f), Offset(cx - headW * 0.08f, cy - headH * 0.11f), 3.2f)
                drawLine(Color(0xFF221A18), Offset(cx + headW * 0.30f, cy - headH * 0.16f), Offset(cx + headW * 0.08f, cy - headH * 0.11f), 3.2f)
                drawCircle(Color(0xFF16161B), radius = w * 0.044f, center = Offset(cx - headW * 0.19f, cy - headH * 0.02f))
                drawCircle(Color(0xFF16161B), radius = w * 0.044f, center = Offset(cx + headW * 0.19f, cy - headH * 0.02f))
                drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx - headW * 0.21f, cy - headH * 0.05f))
                drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx + headW * 0.17f, cy - headH * 0.05f))
                drawLine(Color(0xFF2A1D18), Offset(cx - headW * 0.16f, cy + headH * 0.22f), Offset(cx + headW * 0.16f, cy + headH * 0.22f), 2.8f)
                // Twin glowing golden Ten Rings flanking lower portrait
                drawCircle(Color(0xFFF2B624), radius = w * 0.11f, center = Offset(headLeft - w * 0.03f, headTop + headH * 0.92f), style = Stroke(4.2f))
                drawCircle(Color(0xFFF2B624), radius = w * 0.11f, center = Offset(headLeft + headW + w * 0.03f, headTop + headH * 0.92f), style = Stroke(4.2f))
            }
            PlayableCharacter.NAMOR -> {
                // Slicked black hair + pointed bronze/teal ears + fierce brows + hint of golden collar
                drawOval(Color(0xFF1D9FA8), Offset(headLeft - w * 0.10f, cy - headH * 0.18f), Size(w * 0.14f, h * 0.20f))
                drawOval(Color(0xFF1D9FA8), Offset(headLeft + headW - w * 0.04f, cy - headH * 0.18f), Size(w * 0.14f, h * 0.20f))
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.05f, headTop + headH * 0.30f)
                    lineTo(headLeft - w * 0.02f, headTop - h * 0.14f)
                    lineTo(cx, headTop - h * 0.19f)
                    lineTo(headLeft + headW + w * 0.02f, headTop - h * 0.14f)
                    lineTo(headLeft + headW + w * 0.05f, headTop + headH * 0.30f)
                    close()
                }
                drawPath(hairPath, Color(0xFF15161A))
                drawLine(Color(0xFF1C1412), Offset(cx - headW * 0.32f, cy - headH * 0.14f), Offset(cx - headW * 0.08f, cy - headH * 0.10f), 3.4f)
                drawLine(Color(0xFF1C1412), Offset(cx + headW * 0.32f, cy - headH * 0.14f), Offset(cx + headW * 0.08f, cy - headH * 0.10f), 3.4f)
                drawCircle(Color(0xFF16161B), radius = w * 0.042f, center = Offset(cx - headW * 0.19f, cy - headH * 0.01f))
                drawCircle(Color(0xFF16161B), radius = w * 0.042f, center = Offset(cx + headW * 0.19f, cy - headH * 0.01f))
                drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx - headW * 0.21f, cy - headH * 0.04f))
                drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx + headW * 0.17f, cy - headH * 0.04f))
                drawLine(Color(0xFF281812), Offset(cx - headW * 0.18f, cy + headH * 0.22f), Offset(cx + headW * 0.18f, cy + headH * 0.22f), 3f)
                drawRoundRect(Color(0xFFF2C22E), Offset(headLeft + headW * 0.06f, headTop + headH * 0.90f), Size(headW * 0.88f, h * 0.09f), CornerRadius(4f, 4f))
            }
            PlayableCharacter.BEAST -> {
                // Iconic wild horned royal-blue mane + dark charcoal sideburn tufts!
                val manePath = Path().apply {
                    moveTo(headLeft - w * 0.14f, headTop + headH * 0.56f)
                    lineTo(headLeft - w * 0.16f, headTop - h * 0.16f)
                    lineTo(cx - headW * 0.18f, headTop - h * 0.04f)
                    lineTo(cx, headTop - h * 0.18f)
                    lineTo(cx + headW * 0.18f, headTop - h * 0.04f)
                    lineTo(headLeft + headW + w * 0.16f, headTop - h * 0.16f)
                    lineTo(headLeft + headW + w * 0.14f, headTop + headH * 0.56f)
                    lineTo(headLeft + headW - w * 0.02f, headTop + headH * 0.20f)
                    lineTo(headLeft + w * 0.02f, headTop + headH * 0.20f)
                    close()
                }
                drawPath(manePath, Color(0xFF246AC4))
                // Dark grey sideburn tufts framing both sides
                drawOval(Color(0xFF333942), Offset(headLeft - w * 0.10f, headTop + headH * 0.18f), Size(w * 0.13f, headH * 0.36f))
                drawOval(Color(0xFF333942), Offset(headLeft + headW - w * 0.03f, headTop + headH * 0.18f), Size(w * 0.13f, headH * 0.36f))
                drawLine(Color(0xFF0E1826), Offset(cx - headW * 0.30f, cy - headH * 0.18f), Offset(cx - headW * 0.08f, cy - headH * 0.10f), 3.6f)
                drawLine(Color(0xFF0E1826), Offset(cx + headW * 0.30f, cy - headH * 0.18f), Offset(cx + headW * 0.08f, cy - headH * 0.10f), 3.6f)
                drawCircle(Color(0xFF101318), radius = w * 0.044f, center = Offset(cx - headW * 0.20f, cy - headH * 0.02f))
                drawCircle(Color(0xFF101318), radius = w * 0.044f, center = Offset(cx + headW * 0.20f, cy - headH * 0.02f))
                drawCircle(Color.White, radius = w * 0.016f, center = Offset(cx - headW * 0.22f, cy - headH * 0.05f))
                drawCircle(Color.White, radius = w * 0.016f, center = Offset(cx + headW * 0.18f, cy - headH * 0.05f))
                // Scowl mouth + two crisp white bottom fangs!
                drawLine(Color(0xFF0B1C36), Offset(cx - headW * 0.20f, cy + headH * 0.22f), Offset(cx + headW * 0.20f, cy + headH * 0.22f), 3f)
                drawCircle(Color.White, radius = w * 0.022f, center = Offset(cx - headW * 0.14f, cy + headH * 0.18f))
                drawCircle(Color.White, radius = w * 0.022f, center = Offset(cx + headW * 0.14f, cy + headH * 0.18f))
                if (skinIndex == 1) {
                    // Round black-rimmed scientist glasses matching reference inset!
                    drawCircle(Color(0xFF121418), radius = w * 0.105f, center = Offset(cx - headW * 0.20f, cy - headH * 0.02f), style = Stroke(3f))
                    drawCircle(Color(0xFF121418), radius = w * 0.105f, center = Offset(cx + headW * 0.20f, cy - headH * 0.02f), style = Stroke(3f))
                    drawLine(Color(0xFF121418), Offset(cx - headW * 0.09f, cy - headH * 0.02f), Offset(cx + headW * 0.09f, cy - headH * 0.02f), 2.8f)
                }
            }
            PlayableCharacter.ANT_MAN -> {
                // Silver helmet with crimson side stripes, glowing red lenses & respirator
                drawRoundRect(Color(0xFFC81E24), Offset(cx - headW * 0.14f, headTop), Size(headW * 0.28f, headH * 0.30f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFF1B1E24), Offset(headLeft + headW * 0.06f, cy - headH * 0.16f), Size(headW * 0.88f, headH * 0.26f), CornerRadius(8f, 8f))
                drawOval(Color(0xFFE6282E), Offset(cx - headW * 0.38f, cy - headH * 0.12f), Size(headW * 0.30f, headH * 0.18f))
                drawOval(Color(0xFFE6282E), Offset(cx + headW * 0.08f, cy - headH * 0.12f), Size(headW * 0.30f, headH * 0.18f))
                // Silver antennae/earplates and mouth respirator
                drawRoundRect(Color(0xFF8C949E), Offset(headLeft - w * 0.06f, cy - headH * 0.26f), Size(w * 0.09f, headH * 0.40f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFF8C949E), Offset(headLeft + headW - w * 0.03f, cy - headH * 0.26f), Size(w * 0.09f, headH * 0.40f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFF282C34), Offset(cx - headW * 0.22f, cy + headH * 0.16f), Size(headW * 0.44f, headH * 0.20f), CornerRadius(4f, 4f))
                drawLine(Color(0xFF9EA6B0), Offset(cx - headW * 0.12f, cy + headH * 0.26f), Offset(cx + headW * 0.12f, cy + headH * 0.26f), 2.2f)
                // Collar stripe
                drawRoundRect(Color(0xFFC81E24), Offset(headLeft + headW * 0.06f, headTop + headH * 0.90f), Size(headW * 0.88f, h * 0.09f), CornerRadius(4f, 4f))
            }
            PlayableCharacter.BUCKY -> {
                // Swept dark brown hair + stern Winter Soldier face + vibranium silver shoulder bar
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.06f, headTop + headH * 0.42f)
                    lineTo(headLeft - w * 0.04f, headTop - h * 0.10f)
                    lineTo(cx, headTop - h * 0.14f)
                    lineTo(headLeft + headW + w * 0.06f, headTop - h * 0.06f)
                    lineTo(headLeft + headW + w * 0.08f, headTop + headH * 0.40f)
                    lineTo(headLeft + headW - w * 0.04f, headTop + headH * 0.16f)
                    lineTo(headLeft + w * 0.04f, headTop + headH * 0.16f)
                    close()
                }
                drawPath(hairPath, Color(0xFF3E271C))
                drawLine(Color(0xFF2A1C16), Offset(cx - headW * 0.30f, cy - headH * 0.14f), Offset(cx - headW * 0.08f, cy - headH * 0.08f), 3.2f)
                drawLine(Color(0xFF2A1C16), Offset(cx + headW * 0.30f, cy - headH * 0.14f), Offset(cx + headW * 0.08f, cy - headH * 0.08f), 3.2f)
                drawCircle(Color(0xFF16161B), radius = w * 0.042f, center = Offset(cx - headW * 0.19f, cy - headH * 0.01f))
                drawCircle(Color(0xFF16161B), radius = w * 0.042f, center = Offset(cx + headW * 0.19f, cy - headH * 0.01f))
                drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx - headW * 0.21f, cy - headH * 0.04f))
                drawCircle(Color.White, radius = w * 0.015f, center = Offset(cx + headW * 0.17f, cy - headH * 0.04f))
                // Light stubble jaw & firm frown
                drawRoundRect(Color(0x333A2E28), Offset(cx - headW * 0.30f, cy + headH * 0.12f), Size(headW * 0.60f, headH * 0.28f), CornerRadius(6f, 6f))
                drawLine(Color(0xFF332018), Offset(cx - headW * 0.18f, cy + headH * 0.22f), Offset(cx + headW * 0.18f, cy + headH * 0.22f), 2.8f)
                // Silver left arm shoulder hint & tactical collar
                drawRoundRect(Color(0xFF242830), Offset(headLeft + headW * 0.06f, headTop + headH * 0.90f), Size(headW * 0.88f, h * 0.09f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFFB8C4CE), Offset(headLeft + headW * 0.68f, headTop + headH * 0.90f), Size(headW * 0.26f, h * 0.09f), CornerRadius(4f, 4f))
            }
            PlayableCharacter.AVA_STARR -> {
                // White Ghost hood + dark visor + asymmetric glowing red optics
                val hoodPath = Path().apply {
                    moveTo(headLeft - w * 0.05f, headTop + headH * 0.82f)
                    lineTo(headLeft - w * 0.06f, headTop - h * 0.06f)
                    lineTo(cx, headTop - h * 0.16f)
                    lineTo(headLeft + headW + w * 0.06f, headTop - h * 0.06f)
                    lineTo(headLeft + headW + w * 0.05f, headTop + headH * 0.82f)
                    lineTo(headLeft + headW - w * 0.04f, headTop + headH * 0.32f)
                    lineTo(headLeft + w * 0.04f, headTop + headH * 0.32f)
                    close()
                }
                drawPath(hoodPath, Color(0xFFDCE2E8))
                drawRoundRect(Color(0xFF181C22), Offset(headLeft + headW * 0.08f, cy - headH * 0.18f), Size(headW * 0.84f, headH * 0.30f), CornerRadius(8f, 8f))
                // Asymmetric glowing red Ghost goggles
                drawCircle(Color(0xFFE6282E), radius = w * 0.072f, center = Offset(cx - headW * 0.20f, cy - headH * 0.03f))
                drawCircle(Color(0xFFE6282E), radius = w * 0.048f, center = Offset(cx + headW * 0.20f, cy - headH * 0.03f))
                drawCircle(Color(0xFFFF8888), radius = w * 0.020f, center = Offset(cx - headW * 0.22f, cy - headH * 0.06f))
                drawLine(Color(0xFF7B838E), Offset(cx - headW * 0.20f, cy + headH * 0.24f), Offset(cx + headW * 0.20f, cy + headH * 0.24f), 2.4f)
                drawRoundRect(Color(0xFF282C34), Offset(headLeft + headW * 0.06f, headTop + headH * 0.90f), Size(headW * 0.88f, h * 0.09f), CornerRadius(4f, 4f))
            }
            PlayableCharacter.YELENA -> {
                // Blonde bob hair + confident eyes + olive tactical vest collar
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.07f, headTop + headH * 0.62f)
                    lineTo(headLeft - w * 0.06f, headTop - h * 0.08f)
                    lineTo(cx, headTop - h * 0.14f)
                    lineTo(headLeft + headW + w * 0.06f, headTop - h * 0.08f)
                    lineTo(headLeft + headW + w * 0.07f, headTop + headH * 0.62f)
                    lineTo(headLeft + headW - w * 0.04f, headTop + headH * 0.18f)
                    lineTo(headLeft + w * 0.04f, headTop + headH * 0.18f)
                    close()
                }
                drawPath(hairPath, Color(0xFFEBD27C))
                drawLine(Color(0xFF6B5624), Offset(cx - headW * 0.28f, cy - headH * 0.13f), Offset(cx - headW * 0.08f, cy - headH * 0.10f), 2.8f)
                drawLine(Color(0xFF6B5624), Offset(cx + headW * 0.28f, cy - headH * 0.13f), Offset(cx + headW * 0.08f, cy - headH * 0.10f), 2.8f)
                drawCircle(Color(0xFF16161B), radius = w * 0.040f, center = Offset(cx - headW * 0.19f, cy - headH * 0.01f))
                drawCircle(Color(0xFF16161B), radius = w * 0.040f, center = Offset(cx + headW * 0.19f, cy - headH * 0.01f))
                drawCircle(Color.White, radius = w * 0.014f, center = Offset(cx - headW * 0.21f, cy - headH * 0.04f))
                drawCircle(Color.White, radius = w * 0.014f, center = Offset(cx + headW * 0.17f, cy - headH * 0.04f))
                drawLine(Color(0xFF9C423A), Offset(cx - headW * 0.15f, cy + headH * 0.22f), Offset(cx + headW * 0.16f, cy + headH * 0.19f), 2.8f)
                drawRoundRect(Color(0xFF4A5842), Offset(headLeft + headW * 0.06f, headTop + headH * 0.90f), Size(headW * 0.88f, h * 0.09f), CornerRadius(4f, 4f))
            }
            PlayableCharacter.CYCLOPS -> {
                // Classic 90s Jim Lee LEGO Cyclops: blue cowl, peach jaw, yellow visor w/ red optic slit & ginger swept hair!
                drawRoundRect(
                    color = Color(0xFF1C6EE0),
                    topLeft = Offset(headLeft, headTop),
                    size = Size(headW, headH),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                )
                // Exposed peach jaw
                drawRoundRect(
                    color = Color(0xFFF0C6A8),
                    topLeft = Offset(headLeft + headW * 0.16f, cy + headH * 0.02f),
                    size = Size(headW * 0.68f, headH * 0.42f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                drawLine(Color(0xFF1A1618), Offset(cx - headW * 0.18f, cy + headH * 0.25f), Offset(cx + headW * 0.18f, cy + headH * 0.22f), 2.8f)
                // Swept ginger-brown tousled hair
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.06f, headTop + headH * 0.34f)
                    lineTo(headLeft - w * 0.05f, headTop - h * 0.10f)
                    lineTo(cx - headW * 0.10f, headTop - h * 0.16f)
                    lineTo(headLeft + headW + w * 0.05f, headTop - h * 0.10f)
                    lineTo(headLeft + headW + w * 0.07f, headTop + headH * 0.36f)
                    lineTo(headLeft + headW - w * 0.04f, headTop + headH * 0.14f)
                    lineTo(cx + headW * 0.04f, headTop + headH * 0.22f)
                    lineTo(headLeft + w * 0.06f, headTop + headH * 0.12f)
                    close()
                }
                drawPath(hairPath, Color(0xFFC8691E))
                // Wrap-around golden-yellow visor + glowing crimson optic slit
                drawRoundRect(
                    color = Color(0xFFFFD828),
                    topLeft = Offset(headLeft - w * 0.02f, cy - headH * 0.22f),
                    size = Size(headW + w * 0.04f, headH * 0.28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color(0xFF16161B),
                    topLeft = Offset(headLeft - w * 0.02f, cy - headH * 0.22f),
                    size = Size(headW + w * 0.04f, headH * 0.28f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(2.2f)
                )
                drawRoundRect(
                    color = if (skinIndex == 1) Color(0xFFFF5240) else Color(0xFFFF1A1A),
                    topLeft = Offset(headLeft + headW * 0.06f, cy - headH * 0.14f),
                    size = Size(headW * 0.88f, headH * 0.12f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Yellow chest harness collar + mini red X emblem
                drawRoundRect(Color(0xFFFFD828), Offset(headLeft + headW * 0.06f, headTop + headH * 0.90f), Size(headW * 0.88f, h * 0.09f), CornerRadius(4f, 4f))
                drawCircle(Color(0xFF16161B), radius = w * 0.08f, center = Offset(cx + headW * 0.22f, headTop + headH * 0.94f))
                drawLine(Color(0xFFE02020), Offset(cx + headW * 0.16f, headTop + headH * 0.89f), Offset(cx + headW * 0.28f, headTop + headH * 0.99f), 2.4f)
                drawLine(Color(0xFFE02020), Offset(cx + headW * 0.28f, headTop + headH * 0.89f), Offset(cx + headW * 0.16f, headTop + headH * 0.99f), 2.4f)
            }
            PlayableCharacter.THANOS -> {
                // Gold striped helmet framing angry purple Titan face with yellow eyes & chin lines
                drawRoundRect(Color(0xFFD9AE2C), Offset(headLeft - w * 0.05f, headTop - h * 0.10f), Size(headW + w * 0.10f, headH * 0.44f), CornerRadius(w * 0.16f, w * 0.16f))
                drawRect(Color(0xFF222C4A), Offset(cx - headW * 0.08f, headTop - h * 0.10f), Size(headW * 0.16f, headH * 0.34f))
                drawRect(Color(0xFF222C4A), Offset(headLeft + w * 0.02f, headTop - h * 0.06f), Size(headW * 0.14f, headH * 0.32f))
                drawRect(Color(0xFF222C4A), Offset(headLeft + headW - headW * 0.16f, headTop - h * 0.06f), Size(headW * 0.14f, headH * 0.32f))
                // Gold cheek guards
                drawRect(Color(0xFFD9AE2C), Offset(headLeft - w * 0.02f, headTop + headH * 0.22f), Size(headW * 0.14f, headH * 0.78f))
                drawRect(Color(0xFFD9AE2C), Offset(headLeft + headW - headW * 0.12f, headTop + headH * 0.22f), Size(headW * 0.14f, headH * 0.78f))
                // Glowing yellow eyes & grimacing white teeth
                drawOval(Color(0xFFFFDE36), Offset(cx - headW * 0.28f, cy - headH * 0.12f), Size(headW * 0.19f, headH * 0.11f))
                drawOval(Color(0xFFFFDE36), Offset(cx + headW * 0.09f, cy - headH * 0.12f), Size(headW * 0.19f, headH * 0.11f))
                drawRoundRect(Color.White, Offset(cx - headW * 0.22f, cy + headH * 0.08f), Size(headW * 0.44f, headH * 0.14f), CornerRadius(4f, 4f))
                // Chin grooves
                for (i in -2..2) {
                    val gx = cx + i * headW * 0.075f
                    drawLine(Color(0xFF3E185C), Offset(gx, cy + headH * 0.26f), Offset(gx, headTop + headH * 0.94f), 1.8f)
                }
                // Gold armor collar
                drawRoundRect(Color(0xFFD9AE2C), Offset(headLeft + headW * 0.02f, headTop + headH * 0.90f), Size(headW * 0.96f, h * 0.10f), CornerRadius(4f, 4f))
            }
            PlayableCharacter.HULK -> {
                // Spiky black hair, olive green brow, white clenched teeth & purple shorts collar hint
                val hair = Path().apply {
                    moveTo(headLeft - w * 0.04f, headTop + headH * 0.30f)
                    lineTo(headLeft - w * 0.02f, headTop - h * 0.12f)
                    lineTo(cx - headW * 0.22f, headTop - h * 0.02f)
                    lineTo(cx, headTop - h * 0.16f)
                    lineTo(cx + headW * 0.22f, headTop - h * 0.02f)
                    lineTo(headLeft + headW + w * 0.02f, headTop - h * 0.12f)
                    lineTo(headLeft + headW + w * 0.04f, headTop + headH * 0.30f)
                    close()
                }
                drawPath(hair, Color(0xFF141518))
                drawLine(Color(0xFF151618), Offset(cx - headW * 0.32f, cy - headH * 0.16f), Offset(cx - headW * 0.08f, cy - headH * 0.08f), 3.4f)
                drawLine(Color(0xFF151618), Offset(cx + headW * 0.32f, cy - headH * 0.16f), Offset(cx + headW * 0.08f, cy - headH * 0.08f), 3.4f)
                drawCircle(Color(0xFF141618), radius = w * 0.044f, center = Offset(cx - headW * 0.19f, cy - headH * 0.01f))
                drawCircle(Color(0xFF141618), radius = w * 0.044f, center = Offset(cx + headW * 0.19f, cy - headH * 0.01f))
                drawCircle(Color.White, radius = w * 0.016f, center = Offset(cx - headW * 0.20f, cy - headH * 0.04f))
                drawCircle(Color.White, radius = w * 0.016f, center = Offset(cx + headW * 0.18f, cy - headH * 0.04f))
                drawRoundRect(Color.White, Offset(cx - headW * 0.25f, cy + headH * 0.12f), Size(headW * 0.50f, headH * 0.18f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFF1E1E1E), Offset(cx - headW * 0.25f, cy + headH * 0.12f), Size(headW * 0.50f, headH * 0.18f), CornerRadius(4f, 4f), style = Stroke(2f))
                drawLine(Color(0xFF1E1E1E), Offset(cx - headW * 0.25f, cy + headH * 0.21f), Offset(cx + headW * 0.25f, cy + headH * 0.21f), 1.6f)
                if (skinIndex == 1) {
                    drawCircle(Color(0xFF42FF4C), radius = w * 0.44f, center = Offset(cx, cy), style = Stroke(3.2f))
                }
            }
            PlayableCharacter.RED_HULK -> {
                // Spiky black hair, crimson skin, glowing yellow eyes & fierce white teeth
                val hair = Path().apply {
                    moveTo(headLeft - w * 0.04f, headTop + headH * 0.30f)
                    lineTo(headLeft - w * 0.02f, headTop - h * 0.12f)
                    lineTo(cx - headW * 0.22f, headTop - h * 0.02f)
                    lineTo(cx, headTop - h * 0.16f)
                    lineTo(cx + headW * 0.22f, headTop - h * 0.02f)
                    lineTo(headLeft + headW + w * 0.02f, headTop - h * 0.12f)
                    lineTo(headLeft + headW + w * 0.04f, headTop + headH * 0.30f)
                    close()
                }
                drawPath(hair, Color(0xFF141518))
                drawLine(Color(0xFF180D0E), Offset(cx - headW * 0.32f, cy - headH * 0.16f), Offset(cx - headW * 0.08f, cy - headH * 0.08f), 3.6f)
                drawLine(Color(0xFF180D0E), Offset(cx + headW * 0.32f, cy - headH * 0.16f), Offset(cx + headW * 0.08f, cy - headH * 0.08f), 3.6f)
                drawOval(Color(0xFFFFE628), Offset(cx - headW * 0.28f, cy - headH * 0.09f), Size(headW * 0.18f, headH * 0.12f))
                drawOval(Color(0xFFFFE628), Offset(cx + headW * 0.10f, cy - headH * 0.09f), Size(headW * 0.18f, headH * 0.12f))
                drawRoundRect(Color.White, Offset(cx - headW * 0.25f, cy + headH * 0.12f), Size(headW * 0.50f, headH * 0.18f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFF180D0E), Offset(cx - headW * 0.25f, cy + headH * 0.12f), Size(headW * 0.50f, headH * 0.18f), CornerRadius(4f, 4f), style = Stroke(2f))
                if (skinIndex == 1) {
                    drawCircle(Color(0xFFFF2F24), radius = w * 0.44f, center = Offset(cx, cy), style = Stroke(3.2f))
                }
            }
            PlayableCharacter.HULK_MAESTRO -> {
                // Darker sage-green brow, white dot eyes, puffy white beard & mustache, gold coin collar!
                drawLine(Color(0xFF284822), Offset(cx - headW * 0.34f, cy - headH * 0.18f), Offset(cx - headW * 0.06f, cy - headH * 0.08f), 3.6f)
                drawLine(Color(0xFF284822), Offset(cx + headW * 0.34f, cy - headH * 0.18f), Offset(cx + headW * 0.06f, cy - headH * 0.08f), 3.6f)
                drawCircle(Color(0xFF121C12), radius = w * 0.044f, center = Offset(cx - headW * 0.18f, cy - headH * 0.02f))
                drawCircle(Color(0xFF121C12), radius = w * 0.044f, center = Offset(cx + headW * 0.18f, cy - headH * 0.02f))
                drawCircle(Color.White, radius = w * 0.016f, center = Offset(cx - headW * 0.19f, cy - headH * 0.04f))
                drawCircle(Color.White, radius = w * 0.016f, center = Offset(cx + headW * 0.17f, cy - headH * 0.04f))
                // Big puffy white sculpted LEGO beard
                drawRoundRect(Color(0xFFF2F5FA), Offset(headLeft - w * 0.05f, cy + headH * 0.05f), Size(headW + w * 0.10f, headH * 0.56f), CornerRadius(w * 0.18f, w * 0.18f))
                drawOval(Color(0xFF1C1616), Offset(cx - headW * 0.18f, cy + headH * 0.10f), Size(headW * 0.36f, headH * 0.16f))
                drawRect(Color.White, Offset(cx - headW * 0.14f, cy + headH * 0.11f), Size(headW * 0.28f, headH * 0.06f))
                // Gold coin necklace hint
                for (i in -2..2) {
                    drawCircle(Color(0xFFF2C83E), radius = w * 0.045f, center = Offset(cx + i * w * 0.09f, headTop + headH * 0.96f))
                }
                if (skinIndex == 1) {
                    drawCircle(Color(0xFF42FF4C), radius = w * 0.44f, center = Offset(cx, cy), style = Stroke(3.2f))
                }
            }
            PlayableCharacter.VENOM -> {
                // Glossy black rounded symbiote head, huge curved white eyes, gaping red-gummed fangs & pink tongue!
                val lEye = Path().apply {
                    moveTo(cx - headW * 0.38f, cy - headH * 0.30f)
                    quadraticTo(cx - headW * 0.10f, cy - headH * 0.20f, cx - headW * 0.06f, cy - headH * 0.02f)
                    quadraticTo(cx - headW * 0.28f, cy - headH * 0.02f, cx - headW * 0.38f, cy - headH * 0.30f)
                    close()
                }
                val rEye = Path().apply {
                    moveTo(cx + headW * 0.38f, cy - headH * 0.30f)
                    quadraticTo(cx + headW * 0.10f, cy - headH * 0.20f, cx + headW * 0.06f, cy - headH * 0.02f)
                    quadraticTo(cx + headW * 0.28f, cy - headH * 0.02f, cx + headW * 0.38f, cy - headH * 0.30f)
                    close()
                }
                drawPath(lEye, Color.White)
                drawPath(rEye, Color.White)
                drawOval(Color(0xFF9E181D), Offset(cx - headW * 0.34f, cy + headH * 0.02f), Size(headW * 0.68f, headH * 0.36f))
                drawRect(Color.White, Offset(cx - headW * 0.26f, cy + headH * 0.05f), Size(headW * 0.52f, headH * 0.08f))
                // Curling pink tongue
                drawOval(Color(0xFFF2708C), Offset(cx - headW * 0.04f, cy + headH * 0.14f), Size(headW * 0.16f, headH * 0.34f))
                // White spider shoulders collar hint
                drawLine(Color.White, Offset(headLeft + headW * 0.15f, headTop + headH * 0.94f), Offset(headLeft + headW * 0.85f, headTop + headH * 0.94f), 3.0f)
            }
            PlayableCharacter.LOKI -> {
                // Dark hair + tall curved horns + green collar + mischievous eyes & smirk
                drawRect(Color(0xFF15161A), Offset(headLeft - w * 0.04f, headTop - h * 0.06f), Size(headW + w * 0.08f, headH * 0.34f))
                drawLine(Color(0xFF15161A), Offset(cx - headW * 0.34f, headTop + headH * 0.04f), Offset(cx - headW * 0.42f, headTop - h * 0.24f), 4.5f)
                drawLine(Color(0xFF15161A), Offset(cx + headW * 0.34f, headTop + headH * 0.04f), Offset(cx + headW * 0.42f, headTop - h * 0.24f), 4.5f)
                drawCircle(Color(0xFF111216), radius = w * 0.055f, center = Offset(cx - headW * 0.20f, cy + headH * 0.02f))
                drawCircle(Color(0xFF111216), radius = w * 0.055f, center = Offset(cx + headW * 0.20f, cy + headH * 0.02f))
                drawLine(Color(0xFF1A1412), Offset(cx - headW * 0.16f, cy + headH * 0.28f), Offset(cx + headW * 0.20f, cy + headH * 0.22f), 2.5f)
                drawRect(Color(0xFF164226), Offset(headLeft, headTop + headH * 0.86f), Size(headW, headH * 0.16f))
            }
            PlayableCharacter.GHOST_RIDER -> {
                // Flame crown BEHIND/ABOVE white skull so face stays 100% crisp & uncovered!
                drawOval(Color(0xFFFF6D12), Offset(headLeft - w * 0.10f, headTop - h * 0.22f), Size(headW + w * 0.20f, headH * 0.46f))
                drawOval(Color(0xFFFFCC26), Offset(headLeft + w * 0.04f, headTop - h * 0.14f), Size(headW - w * 0.08f, headH * 0.24f))
                drawRoundRect(Color(0xFFF5F6F8), Offset(headLeft, headTop + headH * 0.08f), Size(headW, headH * 0.90f), CornerRadius(12f, 12f))
                // Black eye sockets + yellow glowing pupils
                drawCircle(Color(0xFF141518), radius = w * 0.11f, center = Offset(cx - headW * 0.20f, cy + headH * 0.04f))
                drawCircle(Color(0xFF141518), radius = w * 0.11f, center = Offset(cx + headW * 0.20f, cy + headH * 0.04f))
                drawCircle(Color(0xFFFFE02E), radius = w * 0.055f, center = Offset(cx - headW * 0.20f, cy + headH * 0.04f))
                drawCircle(Color(0xFFFFE02E), radius = w * 0.055f, center = Offset(cx + headW * 0.20f, cy + headH * 0.04f))
                // Grinning skull teeth
                drawLine(Color(0xFF141518), Offset(cx - headW * 0.22f, cy + headH * 0.30f), Offset(cx + headW * 0.22f, cy + headH * 0.30f), 2.5f)
                for (i in -2..2) {
                    drawLine(Color(0xFF141518), Offset(cx + i * headW * 0.08f, cy + headH * 0.24f), Offset(cx + i * headW * 0.08f, cy + headH * 0.36f), 2f)
                }
            }
            PlayableCharacter.MOON_KNIGHT -> {
                // White pointed hood + silver crescent on forehead + mummy eye band
                drawRoundRect(Color(0xFFE6ECF4), Offset(headLeft - w * 0.06f, headTop - h * 0.12f), Size(headW + w * 0.12f, headH * 0.36f), CornerRadius(16f, 16f))
                drawCircle(Color(0xFF8C96A6), radius = w * 0.08f, center = Offset(cx, headTop + headH * 0.06f), style = Stroke(2.4f))
                drawRect(Color(0xFF232730), Offset(headLeft + headW * 0.14f, cy - headH * 0.08f), Size(headW * 0.72f, headH * 0.18f))
                drawOval(Color.White, Offset(cx - headW * 0.28f, cy - headH * 0.04f), Size(headW * 0.22f, headH * 0.11f))
                drawOval(Color.White, Offset(cx + headW * 0.06f, cy - headH * 0.04f), Size(headW * 0.22f, headH * 0.11f))
            }
            PlayableCharacter.SPIDER_TOM -> {
                // Webbed red mask + squinted black-rimmed white lenses
                drawOval(Color(0xFF111216), Offset(cx - headW * 0.36f, cy - headH * 0.16f), Size(headW * 0.32f, headH * 0.22f))
                drawOval(Color(0xFF111216), Offset(cx + headW * 0.04f, cy - headH * 0.16f), Size(headW * 0.32f, headH * 0.22f))
                drawOval(Color.White, Offset(cx - headW * 0.31f, cy - headH * 0.11f), Size(headW * 0.22f, headH * 0.13f))
                drawOval(Color.White, Offset(cx + headW * 0.09f, cy - headH * 0.11f), Size(headW * 0.22f, headH * 0.13f))
            }
            PlayableCharacter.SPIDER_ANDREW -> {
                // Large expressive white TASM2 eyes with thin black rims
                drawOval(Color(0xFF121318), Offset(cx - headW * 0.40f, cy - headH * 0.26f), Size(headW * 0.36f, headH * 0.34f))
                drawOval(Color(0xFF121318), Offset(cx + headW * 0.04f, cy - headH * 0.26f), Size(headW * 0.36f, headH * 0.34f))
                drawOval(Color.White, Offset(cx - headW * 0.36f, cy - headH * 0.22f), Size(headW * 0.28f, headH * 0.26f))
                drawOval(Color.White, Offset(cx + headW * 0.08f, cy - headH * 0.22f), Size(headW * 0.28f, headH * 0.26f))
            }
            PlayableCharacter.SPIDER_MILES -> {
                // Jet-black suit with crisp crimson-rimmed white eyes
                drawOval(Color(0xFFD62020), Offset(cx - headW * 0.39f, cy - headH * 0.24f), Size(headW * 0.34f, headH * 0.28f))
                drawOval(Color(0xFFD62020), Offset(cx + headW * 0.05f, cy - headH * 0.24f), Size(headW * 0.34f, headH * 0.28f))
                drawOval(Color.White, Offset(cx - headW * 0.33f, cy - headH * 0.18f), Size(headW * 0.23f, headH * 0.17f))
                drawOval(Color.White, Offset(cx + headW * 0.10f, cy - headH * 0.18f), Size(headW * 0.23f, headH * 0.17f))
            }
            PlayableCharacter.DR_STRANGE -> {
                // Black hair + grey temples + goatee + red cloak collar hint
                drawRect(Color(0xFF16181C), Offset(headLeft - w * 0.02f, headTop - h * 0.08f), Size(headW + w * 0.04f, headH * 0.28f))
                drawRect(Color(0xFFB4BAC2), Offset(headLeft - w * 0.02f, headTop + headH * 0.12f), Size(headW * 0.14f, headH * 0.16f))
                drawRect(Color(0xFFB4BAC2), Offset(headLeft + headW - headW * 0.12f, headTop + headH * 0.12f), Size(headW * 0.14f, headH * 0.16f))
                drawCircle(Color(0xFF15161A), radius = w * 0.055f, center = Offset(cx - headW * 0.20f, cy + headH * 0.02f))
                drawCircle(Color(0xFF15161A), radius = w * 0.055f, center = Offset(cx + headW * 0.20f, cy + headH * 0.02f))
                drawRect(Color(0xFF1E1A18), Offset(cx - headW * 0.16f, cy + headH * 0.24f), Size(headW * 0.32f, headH * 0.12f))
                drawRect(Color(0xFFB8141A), Offset(headLeft - w * 0.06f, headTop + headH * 0.86f), Size(headW + w * 0.12f, headH * 0.18f))
            }
            PlayableCharacter.KANG -> {
                // Rounded magenta-purple helmet + blue visor face + glowing pink-white eyes
                drawRoundRect(Color(0xFFAA268A), Offset(headLeft - w * 0.06f, headTop - h * 0.08f), Size(headW + w * 0.12f, headH * 0.34f), CornerRadius(14f, 14f))
                drawOval(Color(0xFFFFD8F0), Offset(cx - headW * 0.29f, cy - headH * 0.04f), Size(headW * 0.20f, headH * 0.12f))
                drawOval(Color(0xFFFFD8F0), Offset(cx + headW * 0.09f, cy - headH * 0.04f), Size(headW * 0.20f, headH * 0.12f))
                drawLine(Color(0xFF142E58), Offset(cx - headW * 0.14f, headTop + headH * 0.20f), Offset(cx - headW * 0.14f, headTop + headH * 0.92f), 2.2f)
                drawLine(Color(0xFF142E58), Offset(cx + headW * 0.14f, headTop + headH * 0.20f), Offset(cx + headW * 0.14f, headTop + headH * 0.92f), 2.2f)
            }
            PlayableCharacter.NIGHTCRAWLER -> {
                // Dark grey hair + cobalt-blue face + glowing yellow eyes + pointed ears
                drawRect(Color(0xFF5A5E66), Offset(headLeft - w * 0.04f, headTop - h * 0.08f), Size(headW + w * 0.08f, headH * 0.30f))
                drawCircle(Color(0xFFFFE234), radius = w * 0.07f, center = Offset(cx - headW * 0.20f, cy + headH * 0.02f))
                drawCircle(Color(0xFFFFE234), radius = w * 0.07f, center = Offset(cx + headW * 0.20f, cy + headH * 0.02f))
                drawLine(Color(0xFF0A244A), Offset(cx - headW * 0.18f, cy + headH * 0.26f), Offset(cx + headW * 0.18f, cy + headH * 0.26f), 2.4f)
            }
            PlayableCharacter.MYSTIQUE -> {
                // Wavy auburn-orange hair + skull tiara + cobalt face + fierce yellow eyes
                drawRoundRect(Color(0xFFC63E18), Offset(headLeft - w * 0.10f, headTop - h * 0.12f), Size(headW + w * 0.20f, headH * 0.42f), CornerRadius(14f, 14f))
                drawCircle(Color(0xFFF2F4F8), radius = w * 0.06f, center = Offset(cx, headTop + headH * 0.10f))
                drawCircle(Color(0xFFFFE234), radius = w * 0.065f, center = Offset(cx - headW * 0.20f, cy + headH * 0.08f))
                drawCircle(Color(0xFFFFE234), radius = w * 0.065f, center = Offset(cx + headW * 0.20f, cy + headH * 0.08f))
            }
            PlayableCharacter.SHURI -> {
                // Black Panther cat ears + silver-gold forehead accents + crisp white eye slits
                drawLine(Color(0xFF14161C), Offset(cx - headW * 0.36f, headTop + headH * 0.08f), Offset(cx - headW * 0.28f, headTop - h * 0.22f), 5.5f)
                drawLine(Color(0xFF14161C), Offset(cx + headW * 0.36f, headTop + headH * 0.08f), Offset(cx + headW * 0.28f, headTop - h * 0.22f), 5.5f)
                drawOval(Color.White, Offset(cx - headW * 0.30f, cy - headH * 0.06f), Size(headW * 0.20f, headH * 0.10f))
                drawOval(Color.White, Offset(cx + headW * 0.10f, cy - headH * 0.06f), Size(headW * 0.20f, headH * 0.10f))
                drawRect(Color(0xFFDFB848), Offset(headLeft + headW * 0.18f, headTop + headH * 0.86f), Size(headW * 0.64f, headH * 0.12f))
            }
            else -> {
                // Hair cap for Reed, Sue, Johnny, Wolverine, Magneto, Thor, Steve Rogers
                val hairColor = when (character) {
                    PlayableCharacter.REED_RICHARDS -> Color(0xFF563420)
                    PlayableCharacter.SUE_STORM -> Color(0xFFF6D93C)
                    PlayableCharacter.JOHNNY_STORM -> if (skinIndex == 1) Color(0xFFFFF046) else Color(0xFFFFE126)
                    PlayableCharacter.WOLVERINE -> Color(0xFF111216)
                    PlayableCharacter.MAGNETO -> Color(0xFFD8DEE6)
                    PlayableCharacter.THOR -> Color(0xFFF5E55C)
                    PlayableCharacter.STEVE_ROGERS -> Color(0xFF5E3A24)
                    else -> Color(0xFF2B2B30)
                }
                val hairPath = Path().apply {
                    moveTo(headLeft - w * 0.06f, headTop + headH * (if (character == PlayableCharacter.THOR) 0.52f else 0.24f))
                    lineTo(headLeft - w * 0.04f, headTop - h * 0.12f)
                    lineTo(cx, headTop - h * 0.18f)
                    lineTo(headLeft + headW + w * 0.04f, headTop - h * 0.12f)
                    lineTo(headLeft + headW + w * 0.06f, headTop + headH * (if (character == PlayableCharacter.THOR) 0.52f else 0.24f))
                    close()
                }
                drawPath(hairPath, hairColor)
                // Beard for Thor & Steve Rogers
                if (character == PlayableCharacter.THOR || character == PlayableCharacter.STEVE_ROGERS) {
                    val beardColor = if (character == PlayableCharacter.THOR) Color(0xFF9C7244) else Color(0xFF52321E)
                    drawRoundRect(
                        color = beardColor,
                        topLeft = Offset(headLeft + headW * 0.08f, cy + headH * 0.12f),
                        size = Size(headW * 0.84f, headH * 0.30f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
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

/** Free Roam world-edge teleport picker: mode 0 = Baxter/Latveria, mode 1 = Mansión X/Zona de los Centinelas */
@Composable
fun TravelPickerOverlay(engine: GameEngine, mode: Int = 0) {
    val isXMen = mode == 1
    val accent = if (isXMen) IncursionEmerald else Color(0xFF39A8E8)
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
                .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Flight, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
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
                    if (isXMen) {
                        Button(
                            onClick = { engine.travelToZone(GameZone.EARTH_10005_MANSION) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F6A4A), contentColor = SilverWeb),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("travel_mansion_button")
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.travel_x_mansion), style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { engine.travelToZone(GameZone.SENTINEL_ZONE) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9C4620), contentColor = SilverWeb),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("travel_sentinel_button")
                        ) {
                            Text(stringResource(R.string.travel_sentinel_zone), style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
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
