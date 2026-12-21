package com.example.game

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Modular deep-space travel map connecting the multiverse worlds without returning to the menu.
 * Planet spacing is tuned so flying between neighboring worlds takes ~30 seconds at space cruise speed.
 */
object SpaceLayout {
    const val SPACE_CRUISE_SPEED = 72f
    const val SPACE_BOOST_SPEED = 112f
    const val SPACE_BOUNDS = 3200f

    // Altitude thresholds where Free-Roam heroes exit upward into Space
    const val EXIT_HEIGHT_1127 = 44f  // Right before reaching Magneto's upper platform area
    const val EXIT_HEIGHT_828 = 112f
    const val EXIT_HEIGHT_616 = 118f
    const val EXIT_HEIGHT_LATVERIA = 108f
    const val EXIT_HEIGHT_10005 = 82f
    const val EXIT_HEIGHT_SENTINEL = 94f

    // Space Magneto hovering dramatically between Tierra-1127 and Tierra-10005 (X-Men)
    const val SPACE_MAGNETO_X = 0f
    const val SPACE_MAGNETO_Y = 14f
    const val SPACE_MAGNETO_Z = 0f

    // Ground rocket launch pads (placed neatly beside spawn in each outdoor zone)
    data class RocketPad(val zone: GameZone, val x: Float, val z: Float)

    val rocketPads = mapOf(
        GameZone.EARTH_1127_CITY to RocketPad(GameZone.EARTH_1127_CITY, -16f, 14f),
        GameZone.EARTH_828_CITY to RocketPad(GameZone.EARTH_828_CITY, 20f, 28f),
        GameZone.EARTH_616_CITY to RocketPad(GameZone.EARTH_616_CITY, 20f, 20f),
        GameZone.LATVERIA_CITY to RocketPad(GameZone.LATVERIA_CITY, -18f, 84f),
        GameZone.EARTH_10005_MANSION to RocketPad(GameZone.EARTH_10005_MANSION, 24f, 26f),
        GameZone.SENTINEL_ZONE to RocketPad(GameZone.SENTINEL_ZONE, -20f, 26f)
    )

    // Drivable Fantasticar parked outside the Baxter Building on Tierra-828's main promenade
    const val PARKED_FANTASTICAR_X = -11.5f
    const val PARKED_FANTASTICAR_Z = 28f

    data class SpacePlanet(
        val id: WorldId,
        val label: String,
        val x: Float,
        val y: Float,
        val z: Float,
        val radius: Float,
        val entryRadius: Float,
        val glowR: Float,
        val glowG: Float,
        val glowB: Float,
        val moonX: Float,
        val moonY: Float,
        val moonZ: Float,
        val moonRadius: Float,
        val enterZone: GameZone?
    )

    data class SpaceAsteroid(
        val x: Float,
        val y: Float,
        val z: Float,
        val radius: Float,
        val sx: Float,
        val sy: Float,
        val sz: Float,
        val rotSpeedX: Float,
        val rotSpeedY: Float,
        val phase: Float,
        val shade: Float
    )

    // Tierra-1127 & Tierra-10005 are CLOSE because they are actively in incursion!
    // Tierra-828 & Tierra-616 are FAR away across deep space, each with its own solid colliding Moon.
    val planets: List<SpacePlanet> = listOf(
        SpacePlanet(
            id = WorldId.EARTH_1127,
            label = "TIERRA-1127",
            x = -560f, y = 0f, z = 0f,
            radius = 152f,
            entryRadius = 192f,
            glowR = 0.96f, glowG = 0.42f, glowB = 0.22f,
            moonX = -560f + 165f, moonY = 98f, moonZ = -195f, moonRadius = 30f,
            enterZone = GameZone.EARTH_1127_CITY
        ),
        SpacePlanet(
            id = WorldId.EARTH_10005,
            label = "TIERRA-10005",
            x = 560f, y = 0f, z = 0f,
            radius = 152f,
            entryRadius = 192f,
            glowR = 0.16f, glowG = 0.96f, glowB = 0.58f,
            moonX = 560f - 165f, moonY = 92f, moonZ = 195f, moonRadius = 30f,
            enterZone = GameZone.EARTH_10005_MANSION
        ),
        SpacePlanet(
            id = WorldId.EARTH_828,
            label = "TIERRA-828",
            x = 0f, y = 220f, z = -2380f,
            radius = 148f,
            entryRadius = 194f,
            glowR = 0.22f, glowG = 0.80f, glowB = 0.98f,
            moonX = 215f, moonY = 285f, moonZ = -2200f, moonRadius = 32f,
            enterZone = GameZone.EARTH_828_CITY
        ),
        SpacePlanet(
            id = WorldId.EARTH_616,
            label = "TIERRA-616",
            x = 0f, y = -170f, z = 2380f,
            radius = 148f,
            entryRadius = 194f,
            glowR = 0.98f, glowG = 0.72f, glowB = 0.28f,
            moonX = -210f, moonY = -98f, moonZ = 2210f, moonRadius = 32f,
            enterZone = GameZone.EARTH_616_CITY
        )
    )

    val asteroids: List<SpaceAsteroid>

    init {
        val rng = Random(616828)
        val list = mutableListOf<SpaceAsteroid>()
        // Dense belt framing the gap around Magneto and lanes leading toward each planet
        for (i in 0 until 96) {
            val angle = rng.nextFloat() * Math.PI.toFloat() * 2f
            val dist = if (i < 34) {
                70f + rng.nextFloat() * 440f
            } else {
                320f + rng.nextFloat() * 1950f
            }
            val x = cos(angle) * dist + (if (i in 34..60) (rng.nextFloat() - 0.5f) * 900f else 0f)
            val z = sin(angle) * dist + (if (i > 60) (rng.nextFloat() - 0.5f) * 1400f else 0f)
            val y = (rng.nextFloat() - 0.5f) * 520f
            // Keep clear of spawn corridors around Magneto and inside planet cores
            if (x * x + y * y + z * z < 48f * 48f) continue
            var nearPlanet = false
            for (p in planets) {
                val dx = x - p.x; val dy = y - p.y; val dz = z - p.z
                if (dx * dx + dy * dy + dz * dz < (p.radius + 95f) * (p.radius + 95f)) {
                    nearPlanet = true; break
                }
            }
            if (nearPlanet) continue
            val r = 4.5f + rng.nextFloat() * 14f
            list.add(
                SpaceAsteroid(
                    x = x, y = y, z = z, radius = r,
                    sx = 0.78f + rng.nextFloat() * 0.5f,
                    sy = 0.65f + rng.nextFloat() * 0.45f,
                    sz = 0.74f + rng.nextFloat() * 0.5f,
                    rotSpeedX = (rng.nextFloat() - 0.5f) * 16f,
                    rotSpeedY = (rng.nextFloat() - 0.5f) * 20f,
                    phase = i * 0.85f,
                    shade = 0.34f + rng.nextFloat() * 0.28f
                )
            )
        }
        asteroids = list
    }

    fun planetForWorld(world: WorldId): SpacePlanet =
        planets.firstOrNull { it.id == world } ?: planets[0]
}
