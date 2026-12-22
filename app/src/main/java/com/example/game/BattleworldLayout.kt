package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Full-scale Secret Wars Battleworld open-world layout (41 comic domains + ocean + cosmic rift + The Shield).
 * Enhanced with grand mountain ranges, rolling hills filling empty zones, denser realistic cities,
 * battle-scarred ruined districts, and dense organic forests matching the user's tree references.
 * Completely isolated from Space. Zero enemies spawned (reserved for future updates).
 */
object BattleworldLayout {
    const val HALF_X = 1160f
    const val HALF_Z = 790f
    const val WATER_Y = -0.35f
    const val SEAFLOOR_Y = -4.2f
    const val MAX_SKY_Y = 260f
    const val SHIELD_Z = 435f
    const val SHIELD_HEIGHT = 36f
    const val SHIELD_THICK = 14f

    // Player spawns on the grand stone plaza right outside Castle Doom in Doomstadt
    const val SPAWN_X = 118f
    const val SPAWN_Z = -102f
    const val SPAWN_YAW = 180f

    enum class Biome {
        DOOMSTADT,
        EGYPTIA,
        SPIDER_ISLAND,
        WEIRDWORLD,
        VALLEY_OF_FLAME,
        TECH_NEON,
        DEADLANDS,
        SNOW_PEAK,
        MEDIEVAL,
        WASTELAND,
        LUSH,
        COSMIC_RUIN,
        DARK_GOTHIC,
        SYMBIOTE_RIFT,
        ARENA_STEEL,
        ASIAN_TEMPLE,
        MANHATTAN_MULTI
    }

    data class Domain(
        val id: Int,
        val name: String,
        val cx: Float,
        val cz: Float,
        val rx: Float,
        val rz: Float,
        val groundY: Float,
        val biome: Biome,
        val r: Float,
        val g: Float,
        val b: Float,
        val accentR: Float,
        val accentG: Float,
        val accentB: Float,
        val seed: Int
    )

    data class SolidBox(
        val cx: Float,
        val cz: Float,
        val hw: Float,
        val hd: Float,
        val minY: Float,
        val maxY: Float,
        val solidTop: Boolean = true
    )

    data class SolidCyl(
        val cx: Float,
        val cz: Float,
        val radius: Float,
        val minY: Float,
        val maxY: Float,
        val solidTop: Boolean = true
    )

    data class Bridge(
        val x1: Float,
        val z1: Float,
        val x2: Float,
        val z2: Float,
        val width: Float,
        val deckY: Float,
        val style: Int // 0=stone, 1=red suspension, 2=neon cyber, 3=obsidian
    )

    data class FloatingIsland(
        val cx: Float,
        val y: Float,
        val cz: Float,
        val radius: Float,
        val depth: Float,
        val hasWaterfall: Boolean
    )

    data class LandmarkBuilding(
        val x: Float,
        val z: Float,
        val w: Float,
        val d: Float,
        val h: Float,
        val baseY: Float,
        val style: Int, // 0=gothic, 1=neon, 2=spider, 3=medieval, 4=sandstone, 5=symbiote, 6=steel, 7=temple, 8=ruined
        val r: Float,
        val g: Float,
        val b: Float,
        val hasSpire: Boolean = false,
        val ruined: Boolean = false,
        val tiltX: Float = 0f,
        val tiltZ: Float = 0f,
        val roundRoof: Boolean = false
    )

    data class MountainPeak(
        val x: Float,
        val z: Float,
        val baseY: Float,
        val radius: Float,
        val height: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        val snowCap: Boolean
    )

    data class HillMound(
        val x: Float,
        val z: Float,
        val baseY: Float,
        val rx: Float,
        val rz: Float,
        val height: Float,
        val r: Float,
        val g: Float,
        val b: Float
    )

    data class TreeProp(
        val x: Float,
        val y: Float,
        val z: Float,
        val scale: Float,
        val style: Int, // 0=realistic olive, 1=palm, 2=dead swamp, 3=weird glowing, 4=pine snow, 5=jungle
        val yawDeg: Float = 0f
    )

    data class DinoProp(
        val x: Float,
        val y: Float,
        val z: Float,
        val yawDeg: Float,
        val kind: Int // 0=T-Rex, 1=Brachiosaur, 2=Pterodactyl (flying)
    )

    data class RubblePile(
        val x: Float,
        val y: Float,
        val z: Float,
        val sx: Float,
        val sy: Float,
        val sz: Float,
        val yawDeg: Float,
        val r: Float,
        val g: Float,
        val b: Float
    )

    data class BoulderProp(
        val x: Float,
        val y: Float,
        val z: Float,
        val sx: Float,
        val sy: Float,
        val sz: Float,
        val yawDeg: Float,
        val desert: Boolean,
        val r: Float,
        val g: Float,
        val b: Float
    )

    data class ShrubProp(
        val x: Float,
        val y: Float,
        val z: Float,
        val scale: Float,
        val style: Int, // 0=lush green, 1=desert sage, 2=weird purple, 3=snow scrub
        val yawDeg: Float
    )

    data class LanternProp(
        val x: Float,
        val y: Float,
        val z: Float,
        val r: Float,
        val g: Float,
        val b: Float
    )

    data class BirdFlock(
        val cx: Float,
        val cy: Float,
        val cz: Float,
        val radius: Float,
        val speed: Float,
        val count: Int,
        val seed: Float
    )

    // Exact 41 canonical domains from the updated Secret Wars Battleworld map!
    val domains: List<Domain> = listOf(
        // 1..2 North
        Domain(1, "Greenland", 30f, -610f, 250f, 125f, 0.9f, Biome.LUSH, 0.24f, 0.50f, 0.24f, 0.38f, 0.78f, 0.36f, 1),
        Domain(2, "Dystopia", 295f, -545f, 130f, 105f, 0.7f, Biome.WASTELAND, 0.34f, 0.36f, 0.30f, 0.62f, 0.52f, 0.38f, 2),
        // 3..13 West & NW
        Domain(3, "Dominio de Apocalipsis", -890f, -55f, 195f, 190f, 1.1f, Biome.EGYPTIA, 0.44f, 0.22f, 0.34f, 0.78f, 0.32f, 0.42f, 3),
        Domain(4, "Egyptia", -660f, -340f, 175f, 155f, 0.8f, Biome.EGYPTIA, 0.82f, 0.65f, 0.36f, 0.96f, 0.80f, 0.34f, 4),
        Domain(5, "Technopolis", -700f, 20f, 160f, 155f, 0.9f, Biome.TECH_NEON, 0.20f, 0.26f, 0.40f, 0.26f, 0.88f, 1.0f, 5),
        Domain(6, "Valle de Doom", -560f, -195f, 145f, 125f, 0.8f, Biome.WASTELAND, 0.62f, 0.44f, 0.26f, 0.90f, 0.56f, 0.24f, 6),
        Domain(7, "Spider-Island", -435f, -385f, 155f, 140f, 0.7f, Biome.SPIDER_ISLAND, 0.34f, 0.32f, 0.36f, 0.88f, 0.22f, 0.26f, 7),
        Domain(8, "La Regencia", -450f, -30f, 125f, 115f, 0.9f, Biome.DARK_GOTHIC, 0.46f, 0.18f, 0.34f, 0.86f, 0.34f, 0.58f, 8),
        Domain(9, "Inglaterra del Rey Jacobo", -310f, -265f, 140f, 120f, 0.9f, Biome.MEDIEVAL, 0.38f, 0.52f, 0.26f, 0.78f, 0.66f, 0.34f, 9),
        Domain(10, "Weirdworld", -240f, 130f, 165f, 155f, 1.0f, Biome.WEIRDWORLD, 0.34f, 0.22f, 0.48f, 0.38f, 0.88f, 1.0f, 10),
        Domain(11, "K'un Lun", -345f, -105f, 115f, 105f, 1.5f, Biome.ASIAN_TEMPLE, 0.44f, 0.42f, 0.50f, 0.94f, 0.68f, 0.28f, 11),
        Domain(12, "Utopolis", -180f, -195f, 125f, 110f, 1.1f, Biome.COSMIC_RUIN, 0.72f, 0.70f, 0.76f, 0.44f, 0.76f, 1.0f, 12),
        Domain(13, "Nuevo Marte", -95f, 95f, 125f, 115f, 0.9f, Biome.WASTELAND, 0.72f, 0.44f, 0.26f, 0.92f, 0.58f, 0.22f, 13),
        // 14..21 Central Heart
        Domain(14, "Doomgard", -45f, -335f, 115f, 110f, 2.2f, Biome.SNOW_PEAK, 0.80f, 0.86f, 0.92f, 0.46f, 0.84f, 1.0f, 14),
        Domain(15, "Higher Avalon", -35f, -95f, 115f, 105f, 1.4f, Biome.MEDIEVAL, 0.44f, 0.54f, 0.38f, 0.90f, 0.82f, 0.44f, 15),
        Domain(16, "Arachnia", -155f, 225f, 110f, 95f, 0.7f, Biome.SPIDER_ISLAND, 0.32f, 0.28f, 0.34f, 0.88f, 0.28f, 0.22f, 16),
        Domain(17, "Marville", -245f, 330f, 95f, 80f, 0.6f, Biome.LUSH, 0.38f, 0.56f, 0.30f, 0.94f, 0.80f, 0.30f, 17),
        Domain(18, "El Ojo de Agamotto", 55f, -430f, 82f, 74f, 1.8f, Biome.COSMIC_RUIN, 0.70f, 0.78f, 0.72f, 0.98f, 0.78f, 0.26f, 18),
        Domain(19, "Doomstadt", 125f, -155f, 165f, 155f, 1.2f, Biome.DOOMSTADT, 0.34f, 0.38f, 0.34f, 0.16f, 0.84f, 0.42f, 19),
        Domain(20, "Manhattan (616 / 1610 / Attilan)", 15f, -210f, 90f, 85f, 1.3f, Biome.MANHATTAN_MULTI, 0.44f, 0.48f, 0.52f, 0.96f, 0.76f, 0.32f, 20),
        Domain(21, "La Ciudad", 145f, 45f, 130f, 120f, 0.9f, Biome.TECH_NEON, 0.46f, 0.44f, 0.42f, 0.36f, 0.84f, 0.98f, 21),
        // 22..26 South-Central & Volcanic
        Domain(22, "Zona de Guerra", 265f, 155f, 130f, 120f, 0.8f, Biome.ARENA_STEEL, 0.28f, 0.38f, 0.26f, 0.86f, 0.54f, 0.20f, 22),
        Domain(23, "New Quack City", -55f, 275f, 95f, 80f, 0.6f, Biome.TECH_NEON, 0.48f, 0.36f, 0.32f, 0.96f, 0.74f, 0.28f, 23),
        Domain(24, "El Lejano Oriente", 30f, 325f, 110f, 90f, 0.9f, Biome.ASIAN_TEMPLE, 0.52f, 0.36f, 0.28f, 0.92f, 0.28f, 0.22f, 24),
        Domain(25, "Valle de la Llama", 215f, 325f, 175f, 110f, 1.0f, Biome.VALLEY_OF_FLAME, 0.22f, 0.36f, 0.18f, 1.0f, 0.42f, 0.12f, 25),
        Domain(26, "Imperio Hydra", 425f, 280f, 130f, 105f, 0.9f, Biome.DARK_GOTHIC, 0.32f, 0.38f, 0.22f, 0.24f, 0.82f, 0.28f, 26),
        // 27..37 East
        Domain(27, "2099", 640f, 10f, 165f, 155f, 1.0f, Biome.TECH_NEON, 0.20f, 0.24f, 0.34f, 0.22f, 0.92f, 1.0f, 27),
        Domain(28, "Campo Hala", 495f, 210f, 95f, 85f, 0.8f, Biome.ARENA_STEEL, 0.40f, 0.42f, 0.48f, 0.36f, 0.78f, 0.98f, 28),
        Domain(29, "Monarquía de M", 425f, -125f, 130f, 115f, 1.1f, Biome.DARK_GOTHIC, 0.54f, 0.30f, 0.34f, 0.94f, 0.22f, 0.34f, 29),
        Domain(30, "Territorios Centinela", 620f, -295f, 160f, 125f, 0.8f, Biome.ARENA_STEEL, 0.48f, 0.42f, 0.30f, 0.92f, 0.44f, 0.18f, 30),
        Domain(31, "Los Páramos", 830f, 80f, 185f, 195f, 0.9f, Biome.WASTELAND, 0.66f, 0.42f, 0.24f, 0.94f, 0.62f, 0.28f, 31),
        Domain(32, "Mutopia", 825f, -280f, 155f, 125f, 0.9f, Biome.LUSH, 0.24f, 0.52f, 0.28f, 0.46f, 0.94f, 0.58f, 32),
        Domain(33, "Westchester", 980f, -170f, 135f, 125f, 0.8f, Biome.MEDIEVAL, 0.30f, 0.48f, 0.24f, 0.88f, 0.72f, 0.36f, 33),
        Domain(34, "Killville", 480f, -305f, 110f, 95f, 0.7f, Biome.DARK_GOTHIC, 0.36f, 0.30f, 0.38f, 0.84f, 0.24f, 0.52f, 34),
        Domain(35, "Arcadia", 660f, 345f, 125f, 95f, 0.7f, Biome.LUSH, 0.36f, 0.56f, 0.42f, 0.96f, 0.86f, 0.44f, 35),
        Domain(36, "Bar Sinister", 645f, 195f, 125f, 95f, 0.9f, Biome.DARK_GOTHIC, 0.30f, 0.20f, 0.40f, 0.78f, 0.22f, 0.86f, 36),
        Domain(37, "Limbo • Grieta Simbionte", -670f, 295f, 160f, 130f, 1.0f, Biome.SYMBIOTE_RIFT, 0.16f, 0.12f, 0.22f, 0.72f, 0.28f, 0.96f, 37),
        // 38..40 South of The Shield!
        Domain(38, "Las Tierras Muertas", -640f, 595f, 285f, 135f, 0.4f, Biome.DEADLANDS, 0.20f, 0.28f, 0.20f, 0.46f, 0.78f, 0.38f, 38),
        Domain(39, "Perfección", -265f, 600f, 180f, 125f, 0.5f, Biome.ARENA_STEEL, 0.42f, 0.32f, 0.26f, 0.92f, 0.52f, 0.24f, 39),
        Domain(40, "Nuevo Xandar", 220f, 600f, 265f, 130f, 0.6f, Biome.COSMIC_RUIN, 0.46f, 0.28f, 0.38f, 0.98f, 0.74f, 0.28f, 40),
        Domain(37, "Limbo Este", 885f, 325f, 175f, 120f, 1.0f, Biome.SYMBIOTE_RIFT, 0.22f, 0.12f, 0.22f, 0.88f, 0.26f, 0.42f, 137),
        Domain(38, "Tierras Muertas Este", 740f, 595f, 280f, 135f, 0.4f, Biome.DEADLANDS, 0.18f, 0.26f, 0.18f, 0.44f, 0.76f, 0.36f, 138),
        Domain(41, "El Escudo (Muralla)", 0f, SHIELD_Z, 1080f, 26f, 1.2f, Biome.ARENA_STEEL, 0.52f, 0.50f, 0.44f, 0.94f, 0.82f, 0.38f, 41)
    )

    val bridges: List<Bridge> = listOf(
        Bridge(-520f, -255f, -620f, 175f, 15f, 4.2f, 1),
        Bridge(-355f, -320f, -280f, -275f, 12f, 2.2f, 1),
        Bridge(65f, -175f, 30f, -195f, 14f, 1.6f, 0),
        Bridge(75f, -245f, -10f, -310f, 12f, 2.2f, 0),
        Bridge(255f, -145f, 355f, -135f, 12f, 1.6f, 0),
        Bridge(135f, -55f, 145f, -10f, 14f, 1.5f, 0),
        Bridge(255f, 30f, 520f, 15f, 13f, 2.8f, 2),
        Bridge(-185f, 175f, -155f, 210f, 11f, 1.6f, 3),
        Bridge(-605f, 5f, -525f, -15f, 12f, 1.8f, 2),
        Bridge(50f, -490f, 40f, -545f, 12f, 1.9f, 0),
        Bridge(745f, 35f, 775f, 65f, 13f, 1.6f, 2),
        Bridge(725f, -290f, 745f, -285f, 12f, 1.4f, 0),
        Bridge(185f, 385f, 110f, 425f, 16f, 1.2f, 0),
        Bridge(-640f, -235f, -680f, -110f, 12f, 1.6f, 0),
        Bridge(490f, -195f, 555f, -255f, 12f, 1.6f, 0),
        Bridge(145f, 105f, 200f, 265f, 13f, 1.8f, 0),
        Bridge(-310f, -195f, -335f, -145f, 12f, 1.8f, 0),
        Bridge(880f, -205f, 920f, -185f, 12f, 1.5f, 0)
    )

    val floatingIslands: List<FloatingIsland> = listOf(
        FloatingIsland(-240f, 20f, 125f, 24f, 18f, true),
        FloatingIsland(-295f, 30f, 160f, 16f, 14f, true),
        FloatingIsland(-185f, 36f, 155f, 14f, 12f, true),
        FloatingIsland(-235f, 48f, 88f, 18f, 15f, false),
        FloatingIsland(-315f, 18f, 92f, 12f, 10f, true),
        FloatingIsland(20f, 28f, -210f, 18f, 10f, false)
    )

    val landmarks: List<LandmarkBuilding>
    val mountains: List<MountainPeak>
    val hills: List<HillMound>
    val trees: List<TreeProp>
    val dinos: List<DinoProp>
    val rubblePiles: List<RubblePile>
    val boulders: List<BoulderProp>
    val shrubs: List<ShrubProp>
    val lanterns: List<LanternProp>
    val birdFlocks: List<BirdFlock>
    val solidBoxes: List<SolidBox>
    val solidCyls: List<SolidCyl>

    val shieldGatesX = floatArrayOf(-560f, 0f, 580f)
    const val SHIELD_GATE_HALF_W = 24f
    const val SHIELD_GATE_H = 18f

    init {
        val lm = mutableListOf<LandmarkBuilding>()
        val mt = mutableListOf<MountainPeak>()
        val hl = mutableListOf<HillMound>()
        val tr = mutableListOf<TreeProp>()
        val dn = mutableListOf<DinoProp>()
        val rb = mutableListOf<RubblePile>()
        val bl = mutableListOf<BoulderProp>()
        val sh = mutableListOf<ShrubProp>()
        val lt = mutableListOf<LanternProp>()
        val bf = mutableListOf<BirdFlock>()
        val boxes = mutableListOf<SolidBox>()
        val cyls = mutableListOf<SolidCyl>()

        fun addSolidBldg(
            x: Float, z: Float, w: Float, d: Float, h: Float, baseY: Float,
            style: Int, r: Float, g: Float, b: Float,
            spire: Boolean = false, ruined: Boolean = false,
            tiltX: Float = 0f, tiltZ: Float = 0f, roundRoof: Boolean = false
        ) {
            lm.add(LandmarkBuilding(x, z, w, d, h, baseY, style, r, g, b, spire, ruined, tiltX, tiltZ, roundRoof))
            if (roundRoof && (style == 0 || style == 3 || style == 7) && !ruined) {
                cyls.add(SolidCyl(x, z, maxOf(w, d) * 0.52f, baseY - 2f, baseY + h + 0.5f, solidTop = true))
            } else {
                boxes.add(SolidBox(x, z, w * 0.5f, d * 0.5f, baseY - 2f, baseY + h, solidTop = true))
            }
        }

        fun addCityCluster(
            cx: Float, cz: Float, baseY: Float, count: Int,
            minRad: Float, maxRad: Float, style: Int,
            minH: Float, maxH: Float, r: Float, g: Float, b: Float,
            seed: Int, ruinedChance: Float = 0f, spireEvery: Int = 4, roundRoof: Boolean = false
        ) {
            for (i in 0 until count) {
                val a = (i * 2.3999f) + seed * 0.91f
                val t = ((i * 37 + seed * 17) % 100) / 100f
                val rad = minRad + t * (maxRad - minRad)
                val bx = cx + cos(a) * rad
                val bz = cz + sin(a) * rad
                val w = 11f + ((i * 19 + seed) % 9)
                val d = 11f + ((i * 23 + seed) % 9)
                val h = minH + (((i * 29 + seed * 7) % 100) / 100f) * (maxH - minH)
                val isRuined = ruinedChance > 0f && (((i * 43 + seed) % 100) / 100f) < ruinedChance
                val tx = if (isRuined) ((i % 5) - 2) * 3.8f else 0f
                val tz = if (isRuined) (((i + 2) % 5) - 2) * 3.5f else 0f
                val shade = 0.86f + ((i * 13) % 24) / 100f
                addSolidBldg(
                    bx, bz, w, d, if (isRuined) h * 0.68f else h, baseY,
                    if (isRuined) 8 else style,
                    (r * shade).coerceAtMost(1f), (g * shade).coerceAtMost(1f), (b * shade).coerceAtMost(1f),
                    spire = !isRuined && spireEvery > 0 && i % spireEvery == 0,
                    ruined = isRuined, tiltX = tx, tiltZ = tz, roundRoof = roundRoof
                )
                if (isRuined) {
                    rb.add(RubblePile(bx + 6f, baseY + 1.2f, bz + 5f, 6.5f, 2.8f, 6.0f, (i * 41f) % 360f, 0.36f, 0.34f, 0.32f))
                }
            }
        }

        // --- GRAND MOUNTAIN RANGES (framing domains & empty vistas for true epic scale!) ---
        fun addMountainRange(cx: Float, cz: Float, baseY: Float, count: Int, spanX: Float, spanZ: Float, minH: Float, maxH: Float, r: Float, g: Float, b: Float, snow: Boolean, seed: Int) {
            for (i in 0 until count) {
                val frac = if (count <= 1) 0.5f else i.toFloat() / (count - 1)
                val mx = cx + (frac - 0.5f) * spanX + sin(i * 2.1f + seed) * 28f
                val mz = cz + cos(i * 1.7f + seed) * spanZ * 0.45f
                val h = minH + (((i * 31 + seed * 11) % 100) / 100f) * (maxH - minH)
                val rad = h * (0.72f + (i % 3) * 0.14f)
                mt.add(MountainPeak(mx, mz, baseY, rad, h, r, g, b, snow))
            }
        }
        // Northern Alpine Spine (Doomgard, Greenland & Eye of Agamotto)
        addMountainRange(-55f, -455f, 1.4f, 7, 260f, 60f, 52f, 108f, 0.54f, 0.58f, 0.64f, true, 1)
        addMountainRange(35f, -700f, 0.8f, 9, 440f, 55f, 58f, 122f, 0.48f, 0.54f, 0.58f, true, 2)
        // K'un Lun & Higher Avalon Sacred Peaks
        addMountainRange(-365f, -155f, 1.2f, 6, 150f, 110f, 44f, 88f, 0.48f, 0.50f, 0.56f, true, 3)
        addMountainRange(-60f, -15f, 1.0f, 4, 95f, 65f, 34f, 62f, 0.46f, 0.50f, 0.48f, false, 4)
        // Doomstadt Backdrop Crags
        addMountainRange(195f, -295f, 1.1f, 6, 200f, 55f, 48f, 96f, 0.40f, 0.44f, 0.44f, true, 5)
        // Wastelands & Valley of Doom Red Canyon Mesas
        addMountainRange(930f, 55f, 0.8f, 8, 170f, 250f, 42f, 84f, 0.64f, 0.36f, 0.22f, false, 6)
        addMountainRange(-615f, -210f, 0.8f, 6, 150f, 120f, 36f, 72f, 0.62f, 0.40f, 0.24f, false, 7)
        // Egyptia Golden Cliffs
        addMountainRange(-810f, -380f, 0.8f, 6, 180f, 110f, 40f, 78f, 0.72f, 0.56f, 0.34f, false, 8)
        // Domain of Apocalypse Basalt Ridge
        addMountainRange(-1035f, -65f, 0.9f, 7, 130f, 260f, 46f, 94f, 0.36f, 0.22f, 0.30f, false, 9)
        // Valley of Flame Basalt Caldera Peaks
        addMountainRange(220f, 390f, 0.9f, 7, 250f, 45f, 44f, 82f, 0.28f, 0.22f, 0.20f, false, 10)
        // Limbo & Deadlands Jagged Dark Spires
        addMountainRange(995f, 330f, 0.8f, 6, 140f, 120f, 48f, 88f, 0.24f, 0.16f, 0.24f, false, 11)
        addMountainRange(-795f, 335f, 0.8f, 5, 130f, 110f, 44f, 82f, 0.20f, 0.16f, 0.26f, false, 12)
        // Westchester & Mutopia Green Alpine Border
        addMountainRange(1045f, -240f, 0.8f, 6, 130f, 175f, 44f, 86f, 0.38f, 0.46f, 0.38f, true, 13)
        // Coastal Sea-Stacks for scenic horizons across the ocean
        addMountainRange(-360f, 240f, -1.5f, 4, 150f, 120f, 36f, 66f, 0.32f, 0.36f, 0.40f, false, 14)
        addMountainRange(340f, -400f, -1.5f, 4, 160f, 90f, 34f, 62f, 0.36f, 0.40f, 0.44f, false, 15)

        // --- ROLLING HILLS FILLING EMPTY EXPANSES (walkable slopes via getGroundHeight!) ---
        for (dom in domains) {
            if (dom.id == 41 || dom.biome == Biome.TECH_NEON || dom.biome == Biome.SPIDER_ISLAND) continue
            val hillCount = when (dom.biome) {
                Biome.LUSH, Biome.MEDIEVAL, Biome.WASTELAND, Biome.DEADLANDS -> 4
                else -> 2
            }
            for (hi in 0 until hillCount) {
                val a = hi * 2.15f + dom.seed * 1.13f
                val rr = 0.45f + (hi % 2) * 0.22f
                val hx = dom.cx + cos(a) * dom.rx * rr
                val hz = dom.cz + sin(a) * dom.rz * rr
                val rad = 26f + ((hi * 17 + dom.seed) % 24)
                val ht = when (dom.biome) {
                    Biome.SNOW_PEAK -> 10f + (hi % 3) * 5f
                    Biome.DEADLANDS -> 5f + (hi % 2) * 3f
                    else -> 6.5f + (hi % 3) * 3.8f
                }
                hl.add(HillMound(hx, hz, dom.groundY, rad * 1.25f, rad, ht, dom.r * 0.92f, dom.g * 0.94f, dom.b * 0.92f))
            }
        }

        // --- 19. DOOMSTADT (Grand circular gothic city + Castle Doomspire + emerald banners + 4 statues) ---
        val dx = 125f; val dz = -155f; val dy = 1.2f
        addSolidBldg(dx, dz - 36f, 44f, 38f, 64f, dy, 0, 0.44f, 0.47f, 0.48f, spire = true, roundRoof = true)
        addSolidBldg(dx - 28f, dz - 30f, 16f, 16f, 46f, dy, 0, 0.38f, 0.41f, 0.43f, spire = true, roundRoof = true)
        addSolidBldg(dx + 28f, dz - 30f, 16f, 16f, 46f, dy, 0, 0.38f, 0.41f, 0.43f, spire = true, roundRoof = true)
        addSolidBldg(dx - 16f, dz - 56f, 14f, 14f, 54f, dy, 0, 0.36f, 0.40f, 0.41f, spire = true, roundRoof = true)
        addSolidBldg(dx + 16f, dz - 56f, 14f, 14f, 54f, dy, 0, 0.36f, 0.40f, 0.41f, spire = true, roundRoof = true)
        // Dense gothic outer ring of Doomstadt town blocks
        addCityCluster(dx, dz, dy, 18, 68f, 118f, 0, 14f, 30f, 0.48f, 0.46f, 0.44f, 19, spireEvery = 3, roundRoof = false)
        for (so in arrayOf(floatArrayOf(-24f, -4f), floatArrayOf(24f, -4f), floatArrayOf(-38f, 24f), floatArrayOf(38f, 24f))) {
            cyls.add(SolidCyl(dx + so[0], dz + so[1], 5.2f, dy, dy + 22f, true))
        }

        // --- 4. EGYPTIA (Great Pyramids + Oasis city) ---
        val ex = -660f; val ez = -340f; val ey = 0.8f
        addSolidBldg(ex, ez - 26f, 76f, 76f, 58f, ey, 4, 0.88f, 0.72f, 0.38f, false)
        addSolidBldg(ex - 72f, ez - 50f, 48f, 48f, 38f, ey, 4, 0.84f, 0.68f, 0.34f, false)
        addSolidBldg(ex + 66f, ez - 46f, 44f, 44f, 34f, ey, 4, 0.82f, 0.66f, 0.34f, false)
        addCityCluster(ex, ez + 42f, ey, 16, 28f, 92f, 4, 9f, 22f, 0.86f, 0.72f, 0.46f, 4, spireEvery = 5)
        cyls.add(SolidCyl(ex - 26f, ez + 22f, 3.2f, ey, ey + 24f, true))
        cyls.add(SolidCyl(ex + 26f, ez + 22f, 3.2f, ey, ey + 24f, true))
        for (i in 0 until 18) {
            val a = i * 0.42f
            tr.add(TreeProp(ex + cos(a) * (44f + (i % 4) * 16f), ey, ez + 55f + sin(a) * 32f, 1.35f, 1, yawDeg = i * 47f))
        }

        // --- 7. SPIDER-ISLAND & 16. ARACHNIA (Dense webbed skyline!) ---
        addSolidBldg(-435f, -407f, 24f, 24f, 82f, 0.7f, 2, 0.76f, 0.18f, 0.22f, spire = true)
        addSolidBldg(-387f, -379f, 20f, 20f, 64f, 0.7f, 2, 0.68f, 0.18f, 0.22f, spire = true)
        addCityCluster(-435f, -385f, 0.7f, 26, 36f, 118f, 2, 20f, 54f, 0.62f, 0.58f, 0.62f, 7, spireEvery = 6)
        addCityCluster(-155f, 225f, 0.7f, 14, 24f, 78f, 2, 16f, 40f, 0.52f, 0.46f, 0.52f, 16, ruinedChance = 0.25f, spireEvery = 5)

        // --- 37. SYMBIOTE / KLYNTAR RIFT & EAST LIMBO (Dark spires + ruined outskirts) ---
        addSolidBldg(-670f, 295f, 26f, 26f, 84f, 1.0f, 5, 0.18f, 0.12f, 0.24f, spire = true)
        addCityCluster(-670f, 295f, 1.0f, 12, 34f, 98f, 5, 20f, 52f, 0.20f, 0.14f, 0.26f, 37, ruinedChance = 0.35f, spireEvery = 2)
        addSolidBldg(885f, 325f, 24f, 24f, 72f, 1.0f, 5, 0.24f, 0.10f, 0.18f, spire = true)
        addCityCluster(885f, 325f, 1.0f, 12, 34f, 96f, 5, 18f, 48f, 0.26f, 0.12f, 0.20f, 137, ruinedChance = 0.45f, spireEvery = 2)

        // --- 5. TECHNOPOLIS, 27. 2099, 21. LA CIUDAD, 23. NEW QUACK CITY (Dense Neon Metropolises!) ---
        addSolidBldg(-700f, 20f, 24f, 24f, 82f, 0.9f, 1, 0.26f, 0.38f, 0.58f, spire = true)
        addCityCluster(-700f, 20f, 0.9f, 22, 34f, 118f, 1, 22f, 62f, 0.24f, 0.34f, 0.52f, 5, spireEvery = 4)
        addSolidBldg(640f, 10f, 26f, 26f, 88f, 1.0f, 1, 0.24f, 0.34f, 0.56f, spire = true)
        addCityCluster(640f, 10f, 1.0f, 24, 34f, 122f, 1, 24f, 66f, 0.24f, 0.32f, 0.50f, 27, spireEvery = 4)
        addCityCluster(145f, 45f, 0.9f, 18, 28f, 96f, 1, 18f, 48f, 0.38f, 0.40f, 0.48f, 21, spireEvery = 5)
        addCityCluster(-55f, 275f, 0.6f, 12, 22f, 64f, 1, 14f, 34f, 0.42f, 0.36f, 0.42f, 23, spireEvery = 6)

        // --- 9. KING JAMES' ENGLAND, 15. HIGHER AVALON, 29. MONARCHY OF M (Proper Castles + Villages!) ---
        val castles = arrayOf(
            floatArrayOf(-310f, -265f, 0.9f, 9f),
            floatArrayOf(-35f, -95f, 1.4f, 15f),
            floatArrayOf(425f, -125f, 1.1f, 29f)
        )
        for (cs in castles) {
            addSolidBldg(cs[0], cs[1], 36f, 34f, 34f, cs[2], 3, 0.66f, 0.64f, 0.58f, spire = true, roundRoof = false)
            addSolidBldg(cs[0] - 22f, cs[1] - 18f, 12f, 12f, 28f, cs[2], 3, 0.60f, 0.58f, 0.54f, spire = true, roundRoof = true)
            addSolidBldg(cs[0] + 22f, cs[1] - 18f, 12f, 12f, 28f, cs[2], 3, 0.60f, 0.58f, 0.54f, spire = true, roundRoof = true)
            addSolidBldg(cs[0] - 22f, cs[1] + 18f, 12f, 12f, 24f, cs[2], 3, 0.60f, 0.58f, 0.54f, spire = true, roundRoof = true)
            addSolidBldg(cs[0] + 22f, cs[1] + 18f, 12f, 12f, 24f, cs[2], 3, 0.60f, 0.58f, 0.54f, spire = true, roundRoof = true)
            // Surrounding medieval village houses!
            addCityCluster(cs[0], cs[1], cs[2], 12, 46f, 88f, 3, 9f, 18f, 0.64f, 0.58f, 0.48f, cs[3].toInt(), spireEvery = 0)
        }

        // --- NEW ADDITIONAL CITIES IN PREVIOUSLY SPARSE DOMAINS! ---
        addCityCluster(30f, -610f, 0.9f, 14, 24f, 118f, 3, 12f, 26f, 0.46f, 0.52f, 0.46f, 1, spireEvery = 4, roundRoof = true) // Greenland Nordic Town
        addCityCluster(-560f, -195f, 0.8f, 11, 20f, 84f, 4, 10f, 22f, 0.72f, 0.52f, 0.34f, 6, ruinedChance = 0.2f, spireEvery = 0) // Valley of Doom
        addCityCluster(-245f, 330f, 0.6f, 12, 18f, 64f, 3, 10f, 22f, 0.70f, 0.64f, 0.56f, 17, spireEvery = 0) // Marville Coastal Town
        addCityCluster(-95f, 95f, 0.9f, 12, 22f, 78f, 6, 14f, 30f, 0.76f, 0.50f, 0.32f, 13, spireEvery = 4) // New Mars Colony
        addCityCluster(495f, 210f, 0.8f, 10, 20f, 64f, 6, 12f, 26f, 0.48f, 0.50f, 0.58f, 28, spireEvery = 0) // Hala Field Base
        addCityCluster(825f, -280f, 0.9f, 14, 24f, 92f, 7, 14f, 32f, 0.78f, 0.84f, 0.72f, 32, spireEvery = 3) // Mutopia Terraces
        addCityCluster(-180f, -195f, 1.1f, 14, 24f, 86f, 3, 18f, 40f, 0.82f, 0.80f, 0.86f, 12, spireEvery = 3, roundRoof = true) // Utopolis
        addCityCluster(660f, 345f, 0.7f, 14, 24f, 84f, 3, 14f, 30f, 0.88f, 0.86f, 0.80f, 35, spireEvery = 3) // Arcadia
        addCityCluster(980f, -170f, 0.8f, 12, 28f, 88f, 3, 12f, 26f, 0.62f, 0.38f, 0.30f, 33, spireEvery = 5) // Westchester Estates
        addCityCluster(480f, -305f, 0.7f, 12, 22f, 74f, 6, 16f, 38f, 0.38f, 0.34f, 0.44f, 34, ruinedChance = 0.3f, spireEvery = 4) // Killville
        addCityCluster(-890f, -55f, 1.1f, 16, 36f, 118f, 4, 16f, 44f, 0.54f, 0.28f, 0.42f, 3, spireEvery = 3) // Apocalypse City
        addCityCluster(-450f, -30f, 0.9f, 12, 26f, 78f, 0, 14f, 32f, 0.54f, 0.22f, 0.38f, 8, spireEvery = 3, roundRoof = true) // La Regencia
        addCityCluster(425f, 280f, 0.9f, 14, 28f, 86f, 0, 16f, 38f, 0.30f, 0.38f, 0.26f, 26, spireEvery = 3) // Hydra Empire
        addCityCluster(645f, 195f, 0.9f, 12, 24f, 78f, 0, 18f, 44f, 0.34f, 0.22f, 0.44f, 36, spireEvery = 2, roundRoof = true) // Bar Sinister

        // --- DESTROYED / BATTLE-SCARRED RUINED ZONES (tilted broken skyscrapers + rubble mounds, ZERO enemies!) ---
        addCityCluster(295f, -545f, 0.7f, 14, 20f, 84f, 8, 16f, 42f, 0.42f, 0.38f, 0.34f, 2, ruinedChance = 0.85f, spireEvery = 0) // Dystopia
        addCityCluster(265f, 155f, 0.8f, 14, 22f, 86f, 8, 14f, 36f, 0.40f, 0.42f, 0.36f, 22, ruinedChance = 0.78f, spireEvery = 0) // Zona de Guerra
        addCityCluster(620f, -295f, 0.8f, 16, 22f, 96f, 8, 18f, 46f, 0.54f, 0.44f, 0.34f, 30, ruinedChance = 0.82f, spireEvery = 0) // Sentinel Territories
        addCityCluster(830f, 80f, 0.9f, 14, 26f, 112f, 8, 12f, 30f, 0.66f, 0.44f, 0.28f, 31, ruinedChance = 0.75f, spireEvery = 0) // Los Páramos
        addCityCluster(-265f, 600f, 0.5f, 14, 24f, 98f, 8, 14f, 34f, 0.50f, 0.40f, 0.34f, 39, ruinedChance = 0.85f, spireEvery = 0) // Perfección
        addCityCluster(220f, 600f, 0.6f, 18, 28f, 126f, 8, 16f, 42f, 0.58f, 0.38f, 0.48f, 40, ruinedChance = 0.80f, spireEvery = 0) // Nuevo Xandar
        addCityCluster(-640f, 595f, 0.4f, 16, 36f, 148f, 8, 12f, 30f, 0.34f, 0.36f, 0.30f, 38, ruinedChance = 0.92f, spireEvery = 0) // Deadlands West Ruins
        addCityCluster(740f, 595f, 0.4f, 16, 36f, 148f, 8, 12f, 30f, 0.32f, 0.34f, 0.28f, 138, ruinedChance = 0.92f, spireEvery = 0) // Deadlands East Ruins

        // Iconic central monuments
        addSolidBldg(-45f, -335f, 36f, 36f, 56f, 2.2f, 0, 0.78f, 0.88f, 0.96f, spire = true, roundRoof = true) // Doomgard
        addSolidBldg(55f, -430f, 24f, 24f, 44f, 1.8f, 7, 0.92f, 0.78f, 0.36f, spire = true) // Eye of Agamotto
        addSolidBldg(15f, -210f, 18f, 18f, 52f, 1.3f, 1, 0.52f, 0.56f, 0.64f, spire = true) // Manhattan 616
        addSolidBldg(36f, -196f, 14f, 14f, 36f, 1.3f, 6, 0.62f, 0.58f, 0.52f, false)
        addSolidBldg(-10f, -220f, 14f, 14f, 32f, 1.3f, 2, 0.46f, 0.48f, 0.56f, false)
        addSolidBldg(-345f, -105f, 22f, 22f, 34f, 1.5f, 7, 0.78f, 0.24f, 0.20f, spire = true) // K'un Lun Pagoda
        addSolidBldg(30f, 325f, 22f, 22f, 30f, 0.9f, 7, 0.82f, 0.26f, 0.18f, spire = true) // Far East Pagoda
        addSolidBldg(980f, -170f, 38f, 24f, 22f, 0.8f, 3, 0.62f, 0.36f, 0.26f, false) // X-Mansion echo

        // --- 25. VALLEY OF FLAME (Active volcano, lava ridge & dinosaurs — sloped walkable collision in getGroundHeight!) ---
        dn.add(DinoProp(125f, 1.0f, 355f, 42f, 0))
        dn.add(DinoProp(245f, 1.0f, 295f, -55f, 1))
        dn.add(DinoProp(295f, 1.0f, 315f, 118f, 1))
        dn.add(DinoProp(195f, 30f, 325f, 25f, 2))
        dn.add(DinoProp(255f, 36f, 355f, -125f, 2))
        dn.add(DinoProp(145f, 34f, 295f, 80f, 2))
        for (i in 0 until 28) {
            val a = i * 0.52f
            val tx = 215f + cos(a) * (46f + (i % 5) * 24f)
            val tz = 325f + sin(a) * (32f + (i % 3) * 18f)
            tr.add(TreeProp(tx, 1.0f, tz, 1.45f + (i % 3) * 0.35f, 5, yawDeg = i * 53f))
        }

        // --- 41. THE SHIELD (Colossal stone wall with passable gates & watchtowers!) ---
        val wallSegs = listOf(
            floatArrayOf(-1080f, -584f),
            floatArrayOf(-536f, -24f),
            floatArrayOf(24f, 556f),
            floatArrayOf(604f, 1080f)
        )
        for (ws in wallSegs) {
            val mid = (ws[0] + ws[1]) * 0.5f
            val hw = (ws[1] - ws[0]) * 0.5f
            boxes.add(SolidBox(mid, SHIELD_Z, hw, SHIELD_THICK * 0.5f, -4f, SHIELD_HEIGHT, solidTop = true))
        }
        for (wx in -960..960 step 160) {
            cyls.add(SolidCyl(wx.toFloat(), SHIELD_Z, 11f, -4f, SHIELD_HEIGHT + 16f, true))
        }

        // --- DENSE REALISTIC ORGANIC FORESTS & FOOTHILL GROVES (every tree trunk has SolidCyl collision!) ---
        for (dom in domains) {
            if (dom.id == 41 || dom.biome == Biome.TECH_NEON || dom.biome == Biome.EGYPTIA || dom.biome == Biome.SPIDER_ISLAND || dom.biome == Biome.VALLEY_OF_FLAME) continue
            val style = when (dom.biome) {
                Biome.DEADLANDS -> 2
                Biome.WEIRDWORLD -> 3
                Biome.SNOW_PEAK -> 4
                Biome.LUSH, Biome.MEDIEVAL, Biome.DOOMSTADT, Biome.ASIAN_TEMPLE -> 0
                Biome.COSMIC_RUIN, Biome.DARK_GOTHIC, Biome.WASTELAND -> 0
                else -> 0
            }
            val count = when (dom.biome) {
                Biome.DEADLANDS -> 48
                Biome.LUSH, Biome.MEDIEVAL -> 44
                Biome.DOOMSTADT, Biome.ASIAN_TEMPLE -> 28
                Biome.SNOW_PEAK, Biome.WEIRDWORLD -> 26
                Biome.WASTELAND -> 14
                else -> 18
            }
            for (i in 0 until count) {
                val a = (i * 2.3999f) + dom.seed * 0.7f
                val rr = 0.22f + ((i * 37 + dom.seed * 13) % 68) / 100f
                val tx = dom.cx + cos(a) * dom.rx * rr
                val tz = dom.cz + sin(a) * dom.rz * rr
                val scale = if (style == 3) 1.55f + (i % 3) * 0.2f else 1.25f + (i % 4) * 0.28f
                tr.add(TreeProp(tx, dom.groundY, tz, scale, style, yawDeg = (i * 67f + dom.seed * 19f) % 360f))
                // Scatter natural undergrowth shrubs beside forest trees
                if (i % 2 == 0) {
                    val sa = a + 1.2f
                    val sx = tx + cos(sa) * (4.2f + (i % 3) * 1.4f)
                    val sz = tz + sin(sa) * (4.2f + (i % 3) * 1.4f)
                    val shStyle = when (dom.biome) {
                        Biome.WEIRDWORLD -> 2
                        Biome.SNOW_PEAK -> 3
                        Biome.WASTELAND, Biome.DEADLANDS -> 1
                        else -> 0
                    }
                    val shSc = 0.9f + (i % 3) * 0.35f
                    sh.add(ShrubProp(sx, dom.groundY, sz, shSc, shStyle, (i * 83f) % 360f))
                }
            }
        }
        // Extra heroic realistic trees framing Doomstadt spawn plaza & avenues!
        val spawnTrees = arrayOf(
            floatArrayOf(96f, -112f), floatArrayOf(140f, -112f),
            floatArrayOf(82f, -92f), floatArrayOf(154f, -92f),
            floatArrayOf(102f, -72f), floatArrayOf(134f, -72f),
            floatArrayOf(74f, -124f), floatArrayOf(166f, -124f),
            floatArrayOf(88f, -148f), floatArrayOf(158f, -148f),
            floatArrayOf(108f, -58f), floatArrayOf(128f, -58f)
        )
        for ((idx, st) in spawnTrees.withIndex()) {
            tr.add(TreeProp(st[0], 1.2f, st[1], 1.65f + (idx % 2) * 0.25f, 0, yawDeg = idx * 62f))
        }
        // Ambient emerald lanterns lining Doomstadt plaza & medieval castles!
        for (lx in arrayOf(108f, 128f)) {
            for (lz in arrayOf(-136f, -114f, -92f, -70f)) {
                lt.add(LanternProp(lx, 1.2f, lz, 0.24f, 0.96f, 0.56f))
                cyls.add(SolidCyl(lx, lz, 0.65f, 0f, 5.4f, solidTop = true))
            }
        }
        for (cs in castles) {
            for (off in arrayOf(floatArrayOf(-14f, 24f), floatArrayOf(14f, 24f), floatArrayOf(-30f, 26f), floatArrayOf(30f, 26f))) {
                val lx = cs[0] + off[0]; val lz = cs[1] + off[1]
                lt.add(LanternProp(lx, cs[2], lz, 1.0f, 0.72f, 0.28f))
                cyls.add(SolidCyl(lx, lz, 0.65f, cs[2] - 1f, cs[2] + 5.2f, solidTop = true))
            }
        }
        // Solid boulders around ALL mountain foothills (full collision — walkable / solid!)
        for ((mi, m) in mt.withIndex()) {
            val isDesert = !m.snowCap && m.r > m.g * 1.18f && m.r > 0.44f
            val yaw = ((m.x * 13f + m.z * 7f) % 360f)
            for (ri in 0 until 5) {
                val ang = yaw * 0.0174f + ri * 1.25f + 0.35f
                val dist = m.radius * (0.52f + (ri % 2) * 0.16f)
                val rs = 4.2f + (ri % 3) * 2.6f
                val bx = m.x + cos(ang) * dist
                val bz = m.z + sin(ang) * dist
                val by = m.baseY - 0.3f
                bl.add(BoulderProp(bx, by, bz, rs * 1.25f, rs * 0.85f, rs, (ri * 97f + yaw) % 360f, isDesert, m.r, m.g, m.b))
                cyls.add(SolidCyl(bx, bz, rs * 0.56f, by - 2f, by + rs * 0.62f, solidTop = true))
            }
            // Extra lush alpine/desert foothill trees around mountain bases!
            if (m.baseY >= 0.4f && mi % 2 == 0) {
                val fStyle = if (m.snowCap) 4 else if (isDesert) 1 else 0
                for (ti in 0 until 4) {
                    val ang = yaw * 0.0174f + ti * 1.57f + 0.8f
                    val td = m.radius * 0.72f + (ti % 2) * 8f
                    val tx = m.x + cos(ang) * td
                    val tz = m.z + sin(ang) * td
                    tr.add(TreeProp(tx, m.baseY, tz, 1.35f + (ti % 3) * 0.3f, fStyle, yawDeg = (ti * 71f + mi * 29f) % 360f))
                }
            }
        }
        // Trees on Weirdworld floating islands
        for (fi in floatingIslands) {
            if (fi.cz > 0f) {
                tr.add(TreeProp(fi.cx - fi.radius * 0.35f, fi.y, fi.cz, 1.35f, 3, yawDeg = 22f))
                tr.add(TreeProp(fi.cx + fi.radius * 0.3f, fi.y, fi.cz + 3f, 1.2f, 3, yawDeg = 148f))
            }
            cyls.add(SolidCyl(fi.cx, fi.cz, fi.radius, fi.y - fi.depth * 0.4f, fi.y, solidTop = true))
        }
        // Give EVERY single tree trunk a solid collision cylinder!
        for (tp in tr) {
            val trunkH = (if (tp.style == 1) 7.4f else if (tp.style == 4) 8.2f else 5.8f) * tp.scale
            val trunkR = (if (tp.style == 1) 0.50f else 0.62f) * tp.scale
            cyls.add(SolidCyl(tp.x, tp.z, trunkR, tp.y - 2f, tp.y + trunkH * 0.85f, solidTop = true))
        }
        // Give EVERY rubble pile solid walkable collision!
        for (rbp in rb) {
            cyls.add(SolidCyl(rbp.x, rbp.z, maxOf(rbp.sx, rbp.sz) * 0.52f, rbp.y - 2f, rbp.y + rbp.sy * 0.52f, solidTop = true))
        }
        // Give dense shrubs gentle solid collision so literally everything is tangible!
        for (sbp in sh) {
            cyls.add(SolidCyl(sbp.x, sbp.z, 1.25f * sbp.scale, sbp.y - 1f, sbp.y + 1.45f * sbp.scale, solidTop = true))
        }

        // Ambient soaring bird flocks gliding across mountains, Doomstadt & coasts!
        bf.add(BirdFlock(125f, 68f, -155f, 58f, 0.35f, 7, 0.2f))
        bf.add(BirdFlock(-55f, 118f, -455f, 82f, 0.28f, 8, 1.4f))
        bf.add(BirdFlock(-660f, 84f, -340f, 74f, 0.32f, 6, 2.7f))
        bf.add(BirdFlock(-435f, 96f, -385f, 68f, 0.38f, 7, 3.8f))
        bf.add(BirdFlock(640f, 92f, 10f, 72f, 0.30f, 6, 5.1f))
        bf.add(BirdFlock(-35f, 62f, -95f, 48f, 0.36f, 6, 4.3f))
        bf.add(BirdFlock(425f, 64f, -125f, 54f, 0.34f, 5, 0.9f))
        bf.add(BirdFlock(830f, 74f, 80f, 78f, 0.26f, 6, 2.1f))

        // Solidify bridge decks & red suspension towers!
        for (br in bridges) {
            val vx = br.x2 - br.x1; val vz = br.z2 - br.z1
            val len = hypot(vx, vz)
            val steps = (len / 24f).toInt().coerceAtLeast(3)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val bx = br.x1 + vx * t
                val bz = br.z1 + vz * t
                boxes.add(SolidBox(bx, bz, br.width * 0.52f, br.width * 0.52f, br.deckY - 1.2f, br.deckY, solidTop = true))
            }
            if (br.style == 1) {
                for (frac in floatArrayOf(0.24f, 0.76f)) {
                    val tx = br.x1 + vx * frac; val tz = br.z1 + vz * frac
                    boxes.add(SolidBox(tx, tz, 2.2f, 2.2f, br.deckY, br.deckY + 37f, solidTop = true))
                }
            }
        }

        landmarks = lm
        mountains = mt
        hills = hl
        trees = tr
        dinos = dn
        rubblePiles = rb
        boulders = bl
        shrubs = sh
        lanterns = lt
        birdFlocks = bf
        solidBoxes = boxes
        solidCyls = cyls
    }

    /** Tiny deterministic height nudge per domain to eliminate z-fighting where neighboring coastlines overlap */
    fun domainTopY(dom: Domain): Float = dom.groundY + (dom.id % 5) * 0.045f

    /** Compute terrain height at (x,z) INCLUDING exact sculpted hills, mountain flanks & volcanoes! Returns < WATER_Y in ocean. */
    fun getGroundHeight(x: Float, z: Float): Float {
        if (abs(z - SHIELD_Z) < 16f && abs(x) < 1090f) {
            return 1.2f
        }
        for (br in bridges) {
            val vx = br.x2 - br.x1
            val vz = br.z2 - br.z1
            val lenSq = vx * vx + vz * vz
            if (lenSq > 0.01f) {
                val t = (((x - br.x1) * vx + (z - br.z1) * vz) / lenSq).coerceIn(0f, 1f)
                val px = br.x1 + vx * t
                val pz = br.z1 + vz * t
                if (hypot(x - px, z - pz) <= br.width * 0.58f) {
                    return br.deckY
                }
            }
        }
        var bestH = SEAFLOOR_Y
        for (dom in domains) {
            if (dom.id == 41) continue
            val nx = (x - dom.cx) / dom.rx
            val nz = (z - dom.cz) / dom.rz
            val d2 = nx * nx + nz * nz
            if (d2 < 1.15f) {
                val d = sqrt(d2)
                val dTop = domainTopY(dom)
                val h = if (d <= 0.88f) {
                    val wave = sin(x * 0.032f + dom.seed) * cos(z * 0.032f) * 0.30f
                    dTop + wave * (if (dom.biome == Biome.DOOMSTADT || dom.biome == Biome.TECH_NEON) 0.2f else 0.7f)
                } else {
                    val edgeT = ((d - 0.88f) / 0.27f).coerceIn(0f, 1f)
                    dTop * (1f - edgeT) + SEAFLOOR_Y * edgeT
                }
                if (h > bestH) bestH = h
            }
        }
        // Smooth walkable hills matching buildSculptedHill mesh footprint!
        for (h in hills) {
            val nx = (x - h.x) / (h.rx * 1.06f)
            val nz = (z - h.z) / (h.rz * 1.06f)
            val d2 = nx * nx + nz * nz
            if (d2 < 1f) {
                val top = h.baseY + h.height * (1f - d2)
                if (top > bestH) bestH = top
            }
        }
        // Exact sculpted mountain flanks matching MeshBuilders.buildSculptedMountain scaled by mt.radius * 1.28f!
        for (m in mountains) {
            val rad = m.radius * 1.08f
            val d = hypot(x - m.x, z - m.z)
            if (d < rad) {
                val frac = (1f - d / rad).coerceIn(0f, 1f)
                val curvePow = if (!m.snowCap && m.r > m.g * 1.18f && m.r > 0.44f) 0.86 else 1.28
                val top = m.baseY + m.height * Math.pow(frac.toDouble(), curvePow).toFloat()
                if (top > bestH) bestH = top
            }
        }
        // Walkable sculpted Valley of Flame volcanoes matching scaleM(86,48,86) and scaleM(56,30,56)!
        val v1d = hypot(x - 165f, z - 315f)
        if (v1d < 76f) {
            val top = if (v1d < 7.5f) 46.2f else 0.4f + 47.6f * Math.pow(((1f - v1d / 76f).coerceIn(0f, 1f)).toDouble(), 1.12).toFloat()
            if (top > bestH) bestH = top
        }
        val v2d = hypot(x - 275f, z - 345f)
        if (v2d < 50f) {
            val top = if (v2d < 5.5f) 28.8f else 0.4f + 29.6f * Math.pow(((1f - v2d / 50f).coerceIn(0f, 1f)).toDouble(), 1.12).toFloat()
            if (top > bestH) bestH = top
        }
        return bestH
    }

    /** Push a hero cleanly outside any ultra-steep mountain peak/volcano core if moving below its solid flank */
    fun isInsideMountainSlope(x: Float, y: Float, z: Float): Boolean {
        val gh = getGroundHeight(x, z)
        return gh > WATER_Y + 0.5f && y < gh - 2.4f
    }

    fun isWaterAt(x: Float, z: Float): Boolean = getGroundHeight(x, z) < WATER_Y - 0.18f

    fun getCurrentDomain(x: Float, z: Float): Domain {
        if (abs(z - SHIELD_Z) < 28f && abs(x) < 1090f) {
            return domains.last()
        }
        var best = domains[0]
        var bestScore = Float.MAX_VALUE
        for (dom in domains) {
            if (dom.id == 41) continue
            val nx = (x - dom.cx) / dom.rx
            val nz = (z - dom.cz) / dom.rz
            val score = nx * nx + nz * nz
            if (score < bestScore) {
                bestScore = score
                best = dom
            }
        }
        return best
    }
}
