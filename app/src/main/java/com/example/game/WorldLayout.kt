package com.example.game

import kotlin.math.sqrt
import kotlin.random.Random

/**
 * More spacious desolated city square (224m x 224m) with a clear skyway of floating
 * magnetic iron beams ascending toward the SOLID WALKABLE colliding alternate Earth,
 * where Magneto hovers amidst drifting scrap iron next to the Hexagonal Bomb!
 */
object WorldLayout {
    const val ARENA_HALF = 108f

    // Shared exact coordinates for the solid colliding planet — looming CLOSE directly ABOVE Magneto (Incursion with Tierra-10005!)
    const val PLANET_X = -10f
    const val PLANET_Y = 92f
    const val PLANET_Z = -146f
    const val PLANET_RADIUS = 54f

    // Magneto floats statically right BELOW the colliding Earth so the giant planet hovers directly above him!
    const val MAGNETO_X = PLANET_X
    const val MAGNETO_Y = PLANET_Y - PLANET_RADIUS - 12f // y = 26m (planet bottom is at y = 38m!)
    const val MAGNETO_Z = PLANET_Z + 32f // z = -114m, clearly visible in front/below the planet

    // Bomb ascends toward Magneto right underneath the looming planet
    const val BOMB_X = MAGNETO_X
    const val BOMB_Y = MAGNETO_Y + 4.5f
    const val BOMB_Z = MAGNETO_Z + 7.5f
    const val BOMB_SENSOR_RADIUS = 7.8f

    val buildings: List<Building>
    val bridges: List<OverpassBridge>
    val props: List<StreetProp>
    val fissures: List<IncursionFissure>
    val anchors: List<SwingAnchor>
    val floatingDebris: List<FloatingDebris>
    val magneticIronShards: List<MagneticIronShard>

    init {
        val b = mutableListOf<Building>()

        // Wider, more spacious avenue framing the colliding planet ahead!
        b.add(Building(x = -46f, z = -34f, width = 18f, depth = 16f, height = 44f, topTiltX = 6f, style = 0, hasAntenna = true, tintR = 0.62f, tintG = 0.56f, tintB = 0.54f, hasUpperTier = true, upperHeight = 9f))
        b.add(Building(x = 46f, z = -34f, width = 19f, depth = 17f, height = 48f, topTiltZ = -8f, style = 1, hasBrokenCap = true, tintR = 0.50f, tintG = 0.58f, tintB = 0.66f, hasUpperTier = true, upperHeight = 10f))
        b.add(Building(x = -76f, z = -68f, width = 22f, depth = 20f, height = 62f, topTiltX = 11f, style = 1, hasAntenna = true, tintR = 0.44f, tintG = 0.48f, tintB = 0.56f))
        b.add(Building(x = 74f, z = -68f, width = 22f, depth = 20f, height = 58f, topTiltZ = -9f, style = 0, hasAntenna = true, tintR = 0.56f, tintG = 0.48f, tintB = 0.46f))

        // East corridor towers (wider spacing)
        b.add(Building(x = 56f, z = 4f, width = 18f, depth = 20f, height = 38f, topTiltX = -5f, style = 0, tintR = 0.60f, tintG = 0.56f, tintB = 0.52f, hasUpperTier = true, upperHeight = 7f))
        b.add(Building(x = 86f, z = -22f, width = 18f, depth = 18f, height = 52f, style = 1, hasAntenna = true, tintR = 0.48f, tintG = 0.52f, tintB = 0.58f))
        b.add(Building(x = 86f, z = 34f, width = 19f, depth = 18f, height = 46f, topTiltZ = 7f, style = 0, tintR = 0.55f, tintG = 0.50f, tintB = 0.48f))

        // West corridor towers
        b.add(Building(x = -56f, z = 6f, width = 18f, depth = 20f, height = 36f, topTiltZ = 6f, style = 1, hasAntenna = true, tintR = 0.48f, tintG = 0.56f, tintB = 0.62f, hasUpperTier = true, upperHeight = 8f))
        b.add(Building(x = -86f, z = -22f, width = 18f, depth = 18f, height = 50f, style = 0, hasAntenna = true, tintR = 0.58f, tintG = 0.52f, tintB = 0.48f))
        b.add(Building(x = -86f, z = 36f, width = 18f, depth = 19f, height = 44f, topTiltX = -8f, style = 1, tintR = 0.46f, tintG = 0.52f, tintB = 0.58f))

        // South plaza framing towers
        b.add(Building(x = -46f, z = 54f, width = 18f, depth = 17f, height = 40f, topTiltZ = 9f, style = 0, tintR = 0.58f, tintG = 0.52f, tintB = 0.50f, hasUpperTier = true, upperHeight = 6f))
        b.add(Building(x = 46f, z = 54f, width = 18f, depth = 18f, height = 42f, topTiltX = 6f, style = 1, tintR = 0.48f, tintG = 0.54f, tintB = 0.60f, hasUpperTier = true, upperHeight = 7f))
        b.add(Building(x = 0f, z = 82f, width = 26f, depth = 16f, height = 49f, topTiltX = -10f, style = 0, hasAntenna = true, tintR = 0.56f, tintG = 0.48f, tintB = 0.46f))

        // Two low climbable corner ruins for playful vertical fighting
        b.add(Building(x = -29f, z = 24f, width = 10f, depth = 10f, height = 10f, topTiltZ = 2f, style = 0, hasBrokenCap = false, tintR = 0.62f, tintG = 0.58f, tintB = 0.54f))
        b.add(Building(x = 29f, z = -14f, width = 10f, depth = 9f, height = 12f, topTiltX = -2f, style = 1, hasBrokenCap = false, tintR = 0.52f, tintG = 0.58f, tintB = 0.64f))

        buildings = b

        // Overpass + ascending magnetic floating iron platforms leading straight up to Magneto AND the planet above!
        bridges = listOf(
            // City collapsed overpass
            OverpassBridge(x = 0f, y = 10.5f, z = -22f, width = 32f, depth = 8.0f, thickness = 1.4f),
            OverpassBridge(x = -22f, y = 7.5f, z = -22f, width = 15f, depth = 7.5f, thickness = 1.4f),
            // Magnetic skyway platforms ascending cleanly to Magneto & continuing onto the solid colliding Earth
            OverpassBridge(x = -3f, y = 20f, z = -48f, width = 15f, depth = 8.0f, thickness = 1.2f),
            OverpassBridge(x = -6f, y = 28f, z = -76f, width = 15f, depth = 8.5f, thickness = 1.2f),
            OverpassBridge(x = -9f, y = 34f, z = -104f, width = 16f, depth = 9.0f, thickness = 1.2f),
            // High stepped slabs leading around the front face up onto the planet's upper hemisphere
            OverpassBridge(x = -10f, y = 58f, z = -114f, width = 15f, depth = 9.0f, thickness = 1.2f),
            OverpassBridge(x = -10f, y = 88f, z = -112f, width = 15f, depth = 9.0f, thickness = 1.2f),
            OverpassBridge(x = -10f, y = 120f, z = -120f, width = 15f, depth = 9.0f, thickness = 1.2f)
        )

        fissures = listOf(
            IncursionFissure(x = 0f, z = -4f, length = 34f, width = 1.15f, yawDeg = 18f),
            IncursionFissure(x = 8f, z = -12f, length = 26f, width = 0.85f, yawDeg = -46f),
            IncursionFissure(x = -12f, z = 6f, length = 22f, width = 0.85f, yawDeg = 72f),
            IncursionFissure(x = 18f, z = 20f, length = 18f, width = 0.72f, yawDeg = 32f),
            IncursionFissure(x = -16f, z = -36f, length = 28f, width = 0.90f, yawDeg = -18f)
        )

        val p = mutableListOf<StreetProp>()
        p.add(StreetProp(-12f, 0.75f, 12f, 2.0f, 1.3f, 4.3f, 28f, 6f, 0, 0.42f, 0.16f, 0.16f))
        p.add(StreetProp(14f, 0.75f, 8f, 2.0f, 1.3f, 4.2f, -42f, -4f, 0, 0.24f, 0.28f, 0.34f))
        p.add(StreetProp(-18f, 0.75f, -12f, 2.1f, 1.35f, 4.4f, 64f, 8f, 0, 0.56f, 0.44f, 0.14f))
        p.add(StreetProp(18f, 0.75f, -16f, 2.0f, 1.3f, 4.3f, -110f, -5f, 0, 0.30f, 0.32f, 0.30f))
        p.add(StreetProp(-6f, 0.55f, 3f, 3.2f, 1.1f, 0.9f, 14f, 0f, 1, 0.46f, 0.46f, 0.48f))
        p.add(StreetProp(8f, 0.55f, -8f, 3.2f, 1.1f, 0.9f, -22f, 0f, 1, 0.46f, 0.46f, 0.48f))
        p.add(StreetProp(-15f, 5.1f, -22f, 2.4f, 10.2f, 2.4f, 0f, 0f, 2, 0.42f, 0.41f, 0.44f))
        p.add(StreetProp(15f, 5.1f, -22f, 2.4f, 10.2f, 2.4f, 0f, 0f, 2, 0.42f, 0.41f, 0.44f))
        p.add(StreetProp(-26f, 1.1f, -2f, 0.8f, 0.8f, 8.5f, 42f, 14f, 2, 0.34f, 0.24f, 0.22f, false))
        p.add(StreetProp(26f, 1.1f, 12f, 0.8f, 0.8f, 7.6f, -35f, -12f, 2, 0.32f, 0.26f, 0.24f, false))
        p.add(StreetProp(-14f, 3.2f, 22f, 0.26f, 6.4f, 0.26f, 0f, 12f, 4, 0.28f, 0.30f, 0.34f, false))
        p.add(StreetProp(14f, 3.2f, 22f, 0.26f, 6.4f, 0.26f, 0f, -8f, 4, 0.28f, 0.30f, 0.34f, false))
        props = p

        // Swing anchors across the wide plaza AND along the skyway up to Magneto & the colliding Earth!
        val a = mutableListOf<SwingAnchor>()
        for (bd in b) {
            if (bd.height < 16f) continue
            val ay = (bd.height * 0.80f).coerceIn(18f, 42f)
            val signX = if (bd.x > 0f) -1f else 1f
            val signZ = if (bd.z > 0f) -1f else 1f
            a.add(SwingAnchor(bd.x + signX * bd.halfW, ay, bd.z))
            a.add(SwingAnchor(bd.x, ay, bd.z + signZ * bd.halfD))
        }
        // High central sky-swing anchors leading cleanly up to Magneto & onto the colliding planet above
        a.add(SwingAnchor(0f, 19f, -22f))
        a.add(SwingAnchor(-3f, 32f, -48f))
        a.add(SwingAnchor(-6f, 40f, -76f))
        a.add(SwingAnchor(-9f, 48f, -104f))
        a.add(SwingAnchor(-10f, 72f, -114f))
        a.add(SwingAnchor(-10f, 102f, -112f))
        a.add(SwingAnchor(-10f, 134f, -120f))
        a.add(SwingAnchor(-10f, 160f, -148f))
        a.add(SwingAnchor(-18f, 24f, -10f))
        a.add(SwingAnchor(18f, 24f, -10f))
        a.add(SwingAnchor(0f, 26f, 14f))
        anchors = a

        val rng = Random(2026)
        floatingDebris = List(52) { i ->
            val angle = rng.nextFloat() * Math.PI.toFloat() * 2f
            val dist = 16f + rng.nextFloat() * 68f
            FloatingDebris(
                x = kotlin.math.cos(angle) * dist,
                baseY = 5f + rng.nextFloat() * 44f,
                z = kotlin.math.sin(angle) * dist - 8f,
                sx = 0.45f + rng.nextFloat() * 1.45f,
                sy = 0.35f + rng.nextFloat() * 1.15f,
                sz = 0.45f + rng.nextFloat() * 1.40f,
                speedY = 0.6f + rng.nextFloat() * 1.4f,
                rotSpeedX = (rng.nextFloat() - 0.5f) * 32f,
                rotSpeedY = (rng.nextFloat() - 0.5f) * 44f,
                phase = i * 0.7f,
                heightSpan = 34f
            )
        }

        // Lightweight metallic iron beams & scrap shards drifting slowly toward Magneto!
        magneticIronShards = List(16) { i ->
            MagneticIronShard(
                angleOffset = i * (Math.PI.toFloat() * 2f / 16f),
                baseRadius = 6f + (i % 4) * 5.5f,
                verticalOffset = -26f + (i % 5) * 6f,
                sx = if (i % 2 == 0) 0.42f else 0.75f,
                sy = if (i % 2 == 0) 0.42f else 0.35f,
                sz = if (i % 2 == 0) 4.4f else 2.2f,
                speed = 0.22f + (i % 3) * 0.08f,
                rotSpeed = 16f + (i % 4) * 10f,
                phase = i * 0.63f
            )
        }
    }
}
