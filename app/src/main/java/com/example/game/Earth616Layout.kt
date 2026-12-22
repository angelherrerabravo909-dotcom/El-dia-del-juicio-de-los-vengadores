package com.example.game

import kotlin.math.abs

/**
 * Large golden-hour Midtown Manhattan city map for Tierra-616 ("Tierra de los Vengadores").
 * Guided by the user's reference photos:
 *  - New Avengers Tower (Watchtower) centerpiece facing the open grand plaza at (0, -44)
 *  - Empire State Building stepped Art Deco landmark at (97, -102)
 *  - One WTC-style glass supertall at (-97, -102)
 *  - Chrysler-style terraced spire at (97, -44)
 * Every avenue, intersection, crosswalk, sidewalk pad, building footprint, and NYC traffic lane
 * shares exact coordinates so streets always connect cleanly with zero clipping.
 */
object Earth616Layout {
    const val ARENA_HALF = 175f

    // New Avengers Tower (Watchtower) landmark centered north of the open entrance plaza
    const val TOWER_X = 0f
    const val TOWER_Z = -44f
    const val TOWER_HEIGHT = 132f

    // Player spawn directly in front of the New Avengers Tower plaza facing north (-Z)
    const val SPAWN_X = 0f
    const val SPAWN_Y = 0f
    const val SPAWN_Z = 14f
    const val SPAWN_YAW = 180f

    // Act 4 large starship hovering in the sky south of New Avengers Tower + interior bay
    const val BIG_SHIP_X = 0f
    const val BIG_SHIP_Y = 26f
    const val BIG_SHIP_Z = -6f
    const val BIG_SHIP_BEACON_X = 0f
    const val BIG_SHIP_BEACON_Z = -6f
    const val BIG_SHIP_BOARD_DIST = 16.5f
    const val SHIP_INT_HALF_W = 20f
    const val SHIP_INT_HALF_D = 16f
    const val SHIP_INT_HEIGHT = 11.0f
    const val SHIP_INT_SPAWN_X = 0f
    const val SHIP_INT_SPAWN_Z = 10.5f
    const val SHIP_INT_EXIT_X = 0f
    const val SHIP_INT_EXIT_Z = 14.8f

    // Special Midtown landmark coordinates
    const val EMPIRE_X = 97f
    const val EMPIRE_Z = -102f
    const val ONE_WTC_X = -97f
    const val ONE_WTC_Z = -102f
    const val CHRYSLER_X = 97f
    const val CHRYSLER_Z = -44f

    // Connected avenue & street centerlines
    val avX = floatArrayOf(-126f, -68f, -32f, 32f, 68f, 126f)
    val avW = floatArrayOf(14f, 14f, 12f, 12f, 14f, 14f)
    val stZ = floatArrayOf(-126f, -78f, -10f, 46f, 104f, 146f)
    val stW = floatArrayOf(13f, 14f, 15f, 14f, 14f, 12f)

    val roads: List<RoadSegment>
    val crosswalks: List<Pair<Float, Float>>
    val sidewalkPads: List<SidewalkPad>
    val buildings: List<Building>
    val anchors: List<SwingAnchor>
    val planters: List<StreetProp>
    val lamps: List<StreetProp>
    val baseTraffic: List<TrafficCar>

    init {
        // 1. Connected Manhattan road grid spanning [-166..+166]
        val r = mutableListOf<RoadSegment>()
        for (i in avX.indices) {
            r.add(RoadSegment(avX[i], 0f, avW[i], 334f, alongX = false))
        }
        for (j in stZ.indices) {
            r.add(RoadSegment(0f, stZ[j], 334f, stW[j], alongX = true))
        }
        roads = r

        val cw = mutableListOf<Pair<Float, Float>>()
        for (ax in avX) {
            for (sz in stZ) {
                cw.add(ax to sz)
            }
        }
        crosswalks = cw

        // 2. Raised curbed sidewalk pads strictly bounded between adjacent road edges
        val xBands = listOf(
            -164f to -133f,
            -119f to -75f,
            -61f to -38f,
            -26f to 26f,
            38f to 61f,
            75f to 119f,
            133f to 164f
        )
        val zBands = listOf(
            -164f to -132.5f,
            -119.5f to -85f,
            -71f to -17.5f,
            -2.5f to 39f,
            53f to 97f,
            111f to 140f,
            152f to 164f
        )

        val pads = mutableListOf<SidewalkPad>()
        val b = mutableListOf<Building>()

        // Solid collision podium & upper tower shaft for the New Avengers Tower (Watchtower)
        b.add(Building(x = TOWER_X, z = TOWER_Z, width = 30f, depth = 24f, height = 16f, style = 0, hasBrokenCap = false, tintR = 0.24f, tintG = 0.27f, tintB = 0.32f, solidTop = false))
        b.add(Building(x = TOWER_X, z = TOWER_Z - 1.5f, width = 22f, depth = 16f, height = TOWER_HEIGHT, style = 1, hasBrokenCap = false, tintR = 0.22f, tintG = 0.28f, tintB = 0.36f, solidTop = false))

        // Landmarks in their exact blocks
        b.add(Building(x = EMPIRE_X, z = EMPIRE_Z, width = 26f, depth = 26f, height = 122f, style = 2, hasBrokenCap = false, hasAntenna = true, tintR = 0.78f, tintG = 0.69f, tintB = 0.62f, solidTop = false))
        b.add(Building(x = ONE_WTC_X, z = ONE_WTC_Z, width = 26f, depth = 26f, height = 128f, style = 1, hasBrokenCap = false, hasAntenna = true, tintR = 0.62f, tintG = 0.74f, tintB = 0.86f, solidTop = false))
        b.add(Building(x = CHRYSLER_X, z = CHRYSLER_Z, width = 24f, depth = 24f, height = 98f, style = 2, hasBrokenCap = false, hasAntenna = true, tintR = 0.82f, tintG = 0.74f, tintB = 0.66f, solidTop = false))

        // Golden-hour warm limestone, terracotta & reflective Manhattan glass palette
        val palette = listOf(
            Triple(0.76f, 0.68f, 0.60f), // warm sunset limestone
            Triple(0.30f, 0.38f, 0.48f), // sleek dark blue-slate glass
            Triple(0.56f, 0.48f, 0.44f), // classic Midtown masonry
            Triple(0.46f, 0.56f, 0.66f), // dusk mirror glass
            Triple(0.70f, 0.58f, 0.50f), // peach-lit sandstone
            Triple(0.36f, 0.38f, 0.42f)  // steel curtain wall
        )

        var idx = 0
        for ((xi, xr) in xBands.withIndex()) {
            val bw = xr.second - xr.first
            val bx = (xr.first + xr.second) * 0.5f
            for ((zi, zr) in zBands.withIndex()) {
                val bd = zr.second - zr.first
                val bz = (zr.first + zr.second) * 0.5f
                if (bw < 14f || bd < 10f) continue

                pads.add(SidewalkPad(bx, bz, bw, bd))

                // Leave the grand open central plaza right in front of Avengers Tower!
                if (xi == 3 && zi == 3) continue
                // Skip blocks already occupied by centerpiece/landmarks
                if (xi == 3 && zi == 2) continue // New Avengers Tower plaza
                if (xi == 5 && zi == 1) continue // Empire State Building
                if (xi == 1 && zi == 1) continue // One WTC supertall
                if (xi == 5 && zi == 2) continue // Chrysler-style tower

                // Outer narrow fringe bands get mid-rise sunset filler buildings
                val isOuter = xi == 0 || xi == 6 || zi == 0 || zi == 6
                val isWideBlock = bw >= 38f && bd >= 32f

                if (isWideBlock) {
                    // Pair two cleanly separated towers inside wide Midtown blocks
                    val subW = (bw - 12f) * 0.5f
                    val subD = (bd - 9f).coerceIn(14f, 30f)
                    for (side in floatArrayOf(-1f, 1f)) {
                        val sx = bx + side * (subW * 0.5f + 2.2f)
                        val p = palette[idx % palette.size]
                        val h = 38f + ((idx * 17) % 44)
                        val isGlass = idx % 2 == 1
                        b.add(
                            Building(
                                x = sx, z = bz, width = subW - 1.2f, depth = subD, height = h,
                                style = if (isGlass) 1 else 0,
                                hasBrokenCap = false,
                                hasAntenna = idx % 4 == 0,
                                tintR = p.first, tintG = p.second, tintB = p.third,
                                hasUpperTier = idx % 2 == 0,
                                upperWidthFactor = 0.62f, upperDepthFactor = 0.62f,
                                upperHeight = 8f + (idx % 3) * 4f,
                                solidTop = true
                            )
                        )
                        idx++
                    }
                } else {
                    val p = palette[idx % palette.size]
                    val buildW = (bw - 5.5f).coerceAtLeast(10f)
                    val buildD = (bd - 5.5f).coerceAtLeast(8f)
                    val baseH = if (isOuter) 34f + ((idx * 13) % 32) else 44f + ((idx * 19) % 46)
                    val isGlass = idx % 2 == 0
                    b.add(
                        Building(
                            x = bx, z = bz, width = buildW, depth = buildD, height = baseH,
                            style = if (isGlass) 1 else 0,
                            hasBrokenCap = false,
                            hasAntenna = !isOuter && idx % 5 == 0,
                            tintR = p.first, tintG = p.second, tintB = p.third,
                            hasUpperTier = !isOuter && idx % 3 == 1,
                            upperWidthFactor = 0.60f, upperDepthFactor = 0.60f,
                            upperHeight = 9f + (idx % 4) * 3f,
                            solidTop = true
                        )
                    )
                    idx++
                }
            }
        }
        sidewalkPads = pads
        buildings = b

        // 3. Swing anchors around Avengers Tower, Midtown avenues & landmarks
        val a = mutableListOf<SwingAnchor>()
        for (bd in b) {
            if (bd.height < 20f || (bd.x == TOWER_X && bd.z == TOWER_Z)) continue
            val ay = (bd.height * 0.72f).coerceIn(20f, 54f)
            a.add(SwingAnchor(bd.x + (if (bd.x > 0f) -1f else 1f) * bd.halfW, ay, bd.z))
        }
        a.add(SwingAnchor(-16f, 40f, TOWER_Z + 14f))
        a.add(SwingAnchor(16f, 40f, TOWER_Z + 14f))
        a.add(SwingAnchor(0f, 64f, TOWER_Z + 15f))
        a.add(SwingAnchor(-24f, 26f, 10f))
        a.add(SwingAnchor(24f, 26f, 10f))
        anchors = a

        // 4. Street trees, plaza planters & warm Midtown avenue lamps framing Avengers Plaza
        val pl = mutableListOf<StreetProp>()
        val lm = mutableListOf<StreetProp>()
        for (z in listOf(-24f, 2f, 22f, 34f)) {
            for (s in floatArrayOf(-1f, 1f)) {
                pl.add(StreetProp(s * 20.5f, 0.55f, z, 2.8f, 1.1f, 2.8f, 0f, 0f, 1, 0.56f, 0.54f, 0.50f, true))
                lm.add(StreetProp(s * 24.0f, 3.6f, z + 3.0f, 0.22f, 7.2f, 0.22f, 0f, 0f, 4, 0.26f, 0.28f, 0.30f, false))
            }
        }
        // Extra warm boulevard streetlamps flanking the main cross avenues
        for (ax in listOf(-68f, 68f)) {
            for (z in listOf(-56f, 16f, 74f)) {
                lm.add(StreetProp(ax + 8.2f, 3.6f, z, 0.22f, 7.2f, 0.22f, 0f, 0f, 4, 0.26f, 0.28f, 0.30f, false))
            }
        }
        planters = pl
        lamps = lm

        // 5. Ambient NYC street traffic strictly aligned with connected avenue centerlines (±3.2m lanes!)
        baseTraffic = listOf(
            // East-West on z = -10 (right in front of Avengers Plaza!)
            TrafficCar(-110f, 0.72f, -6.8f, true,  1f, 14f, 160f, false, 0.96f, 0.76f, 0.14f, bobPhase = 0.2f), // NYC cab
            TrafficCar(  44f, 0.72f, -6.8f, true,  1f, 13f, 160f, false, 0.18f, 0.20f, 0.24f, bobPhase = 1.0f), // dark sedan
            TrafficCar(  98f, 0.72f, -13.2f, true, -1f, 15f, 160f, false, 0.96f, 0.76f, 0.14f, bobPhase = 1.6f), // NYC cab
            TrafficCar( -16f, 0.72f, -13.2f, true, -1f, 12f, 160f, false, 0.88f, 0.90f, 0.92f, bobPhase = 2.4f), // white van
            // East-West on z = +46
            TrafficCar( -82f, 0.72f,  49.2f, true,  1f, 15f, 160f, false, 0.78f, 0.18f, 0.18f, bobPhase = 0.7f), // red sedan
            TrafficCar(  60f, 0.72f,  42.8f, true, -1f, 14f, 160f, false, 0.96f, 0.76f, 0.14f, bobPhase = 1.8f), // NYC cab
            // East-West on z = -78 (behind Avengers Tower)
            TrafficCar( -60f, 0.72f, -74.8f, true,  1f, 15f, 160f, false, 0.22f, 0.36f, 0.58f, bobPhase = 0.5f),
            TrafficCar(  88f, 0.72f, -81.2f, true, -1f, 16f, 160f, false, 0.96f, 0.76f, 0.14f, bobPhase = 2.1f),
            // East-West on z = +104 & -126
            TrafficCar( -30f, 0.72f, 107.2f, true,  1f, 14f, 160f, false, 0.86f, 0.86f, 0.88f, bobPhase = 1.3f),
            TrafficCar(  40f, 0.72f, -122.8f, true, -1f, 16f, 160f, false, 0.24f, 0.26f, 0.30f, bobPhase = 2.9f),

            // North-South on x = -32 & +32 (flanking Avengers Plaza!)
            TrafficCar(-34.8f, 0.72f, -20f, false,  1f, 14f, 160f, false, 0.96f, 0.76f, 0.14f, bobPhase = 0.4f),
            TrafficCar(-29.2f, 0.72f,  58f, false, -1f, 15f, 160f, false, 0.26f, 0.30f, 0.36f, bobPhase = 1.5f),
            TrafficCar( 29.2f, 0.72f,  12f, false,  1f, 14f, 160f, false, 0.82f, 0.22f, 0.20f, bobPhase = 2.0f),
            TrafficCar( 34.8f, 0.72f, -54f, false, -1f, 15f, 160f, false, 0.96f, 0.76f, 0.14f, bobPhase = 2.8f),
            // North-South on x = -68 & +68
            TrafficCar(-71.2f, 0.72f, -88f, false,  1f, 16f, 160f, false, 0.92f, 0.92f, 0.94f, bobPhase = 0.9f),
            TrafficCar(-64.8f, 0.72f,  32f, false, -1f, 15f, 160f, false, 0.22f, 0.42f, 0.62f, bobPhase = 1.7f),
            TrafficCar( 64.8f, 0.72f,  74f, false,  1f, 14f, 160f, false, 0.96f, 0.76f, 0.14f, bobPhase = 2.5f),
            TrafficCar( 71.2f, 0.72f, -34f, false, -1f, 16f, 160f, false, 0.18f, 0.20f, 0.24f, bobPhase = 3.1f),
            // North-South outer avenues x = -126 & +126
            TrafficCar(-129.2f, 0.72f, 18f, false,  1f, 16f, 160f, false, 0.96f, 0.76f, 0.14f, bobPhase = 0.3f),
            TrafficCar( 129.2f, 0.72f, -24f, false, -1f, 15f, 160f, false, 0.78f, 0.22f, 0.20f, bobPhase = 1.9f)
        )
    }

    fun isLandmark(b: Building): Boolean =
        (b.x == TOWER_X && b.z == TOWER_Z) ||
            (b.x == TOWER_X && b.z == TOWER_Z - 1.5f) ||
            (abs(b.x - EMPIRE_X) < 0.5f && abs(b.z - EMPIRE_Z) < 0.5f) ||
            (abs(b.x - ONE_WTC_X) < 0.5f && abs(b.z - ONE_WTC_Z) < 0.5f) ||
            (abs(b.x - CHRYSLER_X) < 0.5f && abs(b.z - CHRYSLER_Z) < 0.5f)
}
