package com.example.game

/**
 * Large, bright, retro-futuristic mid-century city map for Tierra-828 ("Tierra Fantástica")!
 * Runs ultra-smooth on Mali-G76 MC4 using simple solid-colliding AABBs for EVERY building,
 * street cars driving along clean avenue lanes, flying cars cruising in 3 sky lanes (with solid collision),
 * the iconic hyperbolic-curved Baxter Building at center-north with an open ground entrance,
 * and the retro-futuristic Baxter Penthouse Interior (conversation pit, curved blue sectional,
 * suspended white funnel fireplace with walnut base, brass elevator & red kitchen alcove!).
 */
object Earth828Layout {
    const val ARENA_HALF = 130f

    // Baxter Building centerpiece coordinates
    const val BAXTER_X = 0f
    const val BAXTER_Z = -48f
    const val BAXTER_HEIGHT = 118f
    const val BAXTER_PODIUM_W = 36f
    const val BAXTER_PODIUM_D = 30f
    const val BAXTER_PODIUM_H = 11f
    const val BAXTER_DOOR_HALF_W = 5.4f
    const val BAXTER_DOOR_H = 6.2f

    // Trigger box directly at ground entrance on the front (+Z) face of the Baxter Building podium
    const val DOOR_X = BAXTER_X
    const val DOOR_Z = BAXTER_Z + BAXTER_PODIUM_D * 0.5f - 1.2f // z = -46.2f
    const val OUTSIDE_SPAWN_X = 0f
    const val OUTSIDE_SPAWN_Y = 0f
    const val OUTSIDE_SPAWN_Z = BAXTER_Z + BAXTER_PODIUM_D * 0.5f + 7.5f // z = -37.5f

    // Baxter Penthouse Interior local room bounds (centered at 0,0,0 when inBaxterInterior = true)
    const val INT_HALF_W = 16.5f
    const val INT_HALF_D = 14.0f
    const val INT_CEIL_H = 9.2f
    const val INT_PIT_HALF_W = 7.4f
    const val INT_PIT_HALF_D = 6.2f
    const val INT_UPPER_Y = 0.72f
    const val INT_EXIT_X = 0f
    const val INT_EXIT_Z = INT_HALF_D - 1.6f // +Z south door facing back toward the lobby!
    const val INT_SPAWN_X = 0f
    const val INT_SPAWN_Y = INT_UPPER_Y
    const val INT_SPAWN_Z = INT_HALF_D - 4.8f

    // --- STEVE ROGERS' SUBURBAN HOUSE (left / -X side of Baxter Building, zero road overlap!) ---
    // Fits cleanly in x=-32..-17, z=-30..-13 between west avenue (x=-48..-34) & Baxter plaza (x=-13..+13)
    const val STEVE_HOUSE_X = -24.5f
    const val STEVE_HOUSE_Z = -24.2f
    const val STEVE_HOUSE_W = 13.0f
    const val STEVE_HOUSE_D = 9.4f
    const val STEVE_HOUSE_H = 5.4f
    const val STEVE_PORCH_D = 3.2f
    const val STEVE_PORCH_Y = 0.72f
    const val STEVE_HOUSE_DOOR_X = STEVE_HOUSE_X
    const val STEVE_HOUSE_DOOR_Z = STEVE_HOUSE_Z + STEVE_HOUSE_D * 0.5f + 0.6f // -18.9f
    const val STEVE_HOUSE_OUTSIDE_SPAWN_X = STEVE_HOUSE_X
    const val STEVE_HOUSE_OUTSIDE_SPAWN_Z = STEVE_HOUSE_Z + STEVE_HOUSE_D * 0.5f + 7.2f // -12.3f

    // --- STEVE ROGERS' HOUSE INTERIOR ---
    const val STEVE_INT_HALF_W = 8.4f
    const val STEVE_INT_HALF_D = 7.2f
    const val STEVE_INT_CEIL_H = 5.4f
    const val STEVE_INT_SPAWN_X = 0f
    const val STEVE_INT_SPAWN_Z = 4.6f
    const val STEVE_INT_EXIT_X = 0f
    const val STEVE_INT_EXIT_Z = 6.3f
    const val PEGGY_X = -1.25f
    const val PEGGY_Z = -2.1f
    const val STEVE_NPC_X = 1.45f
    const val STEVE_NPC_Z = -2.25f

    /** Solid collision AABBs inside the Baxter Interior (walls, sofa ring, fireplace drum, elevator, kitchen bar) */
    data class SolidBox(
        val minX: Float, val maxX: Float,
        val minY: Float, val maxY: Float,
        val minZ: Float, val maxZ: Float,
        val solidTop: Boolean = true
    )

    val buildings: List<Building>
    val roads: List<RoadSegment>
    val crosswalks: List<Pair<Float, Float>>
    val sidewalkPads: List<SidewalkPad>
    val interiorSolids: List<SolidBox>
    val steveHouseSolids: List<SolidBox>
    val steveInteriorSolids: List<SolidBox>
    val anchors: List<SwingAnchor>
    val planters: List<StreetProp>
    val lamps: List<StreetProp>
    val baseTraffic: List<TrafficCar>

    init {
        // Explicit connected retro-futuristic avenues & streets (zero clipping under buildings or fountain!)
        roads = listOf(
            // North-South avenues
            RoadSegment(-84f, 0f, 14f, 260f, alongX = false),
            RoadSegment(-41f, 0f, 14f, 260f, alongX = false),
            RoadSegment( 42f, 0f, 14f, 260f, alongX = false),
            RoadSegment( 84f, 0f, 14f, 260f, alongX = false),
            // East-West streets (central street at z=-4 clears fountain at z=-18 & spawn at z=+34!)
            RoadSegment(0f, -84f, 260f, 13f, alongX = true),
            RoadSegment(0f,  -4f, 260f, 15f, alongX = true),
            RoadSegment(0f,  48f, 260f, 14f, alongX = true),
            RoadSegment(0f,  88f, 260f, 13f, alongX = true)
        )
        crosswalks = buildList {
            for (ax in floatArrayOf(-84f, -41f, 42f, 84f)) {
                for (sz in floatArrayOf(-84f, -4f, 48f, 88f)) {
                    add(ax to sz)
                }
            }
        }
        val b = mutableListOf<Building>()

        // 1. Baxter Building solid podium walls (leaving a wide walkable front entrance alcove centered at x=0!)
        val podFrontZ = BAXTER_Z + BAXTER_PODIUM_D * 0.5f
        val podBackZ = BAXTER_Z - BAXTER_PODIUM_D * 0.5f
        val sideW = (BAXTER_PODIUM_W * 0.5f) - BAXTER_DOOR_HALF_W // 12.6m each wing
        // Left & right podium wings framing the front doorway
        b.add(Building(x = -BAXTER_DOOR_HALF_W - sideW * 0.5f, z = BAXTER_Z, width = sideW, depth = BAXTER_PODIUM_D, height = BAXTER_PODIUM_H, style = 2, hasBrokenCap = false, tintR = 0.72f, tintG = 0.80f, tintB = 0.86f))
        b.add(Building(x =  BAXTER_DOOR_HALF_W + sideW * 0.5f, z = BAXTER_Z, width = sideW, depth = BAXTER_PODIUM_D, height = BAXTER_PODIUM_H, style = 2, hasBrokenCap = false, tintR = 0.72f, tintG = 0.80f, tintB = 0.86f))
        // Solid rear core behind the entrance doorway so player walks INTO the foyer & triggers fade!
        b.add(Building(x = 0f, z = podBackZ + 9.5f, width = BAXTER_DOOR_HALF_W * 2f + 0.6f, depth = 19f, height = BAXTER_PODIUM_H, style = 2, hasBrokenCap = false, tintR = 0.66f, tintG = 0.76f, tintB = 0.84f))
        // Solid upper Baxter shaft core above podium (exact footprint matching curved tapering silhouette)
        b.add(Building(x = BAXTER_X, z = BAXTER_Z, width = 26f, depth = 16f, height = BAXTER_HEIGHT, style = 3, hasBrokenCap = false, solidTop = false, tintR = 0.14f, tintG = 0.54f, tintB = 0.74f))

        // 2. Retro-futuristic mid-century city districts arranged cleanly around wide traffic avenues!
        // Wide avenues run along x = ±41/42, x = ±84, z = -4, z = +48, z = -84, z = +88
        val blocks = listOf(
            // Central plaza flanking towers (east & west of grand promenade)
            Triple(-62f, -44f, 52f), Triple(62f, -44f, 58f),
            Triple(-62f, 20f, 46f),  Triple(62f, 20f, 48f),
            Triple(-62f, 68f, 60f),  Triple(62f, 68f, 54f),
            // North skyline behind Baxter Building
            Triple(-62f, -104f, 70f), Triple(0f, -106f, 64f), Triple(62f, -104f, 68f),
            // Outer West avenue towers
            Triple(-104f, -102f, 58f), Triple(-104f, -44f, 62f),
            Triple(-104f, 20f, 56f),   Triple(-104f, 68f, 52f), Triple(-104f, 106f, 54f),
            // Outer East avenue towers
            Triple(104f, -102f, 60f),  Triple(104f, -44f, 58f),
            Triple(104f, 20f, 64f),    Triple(104f, 68f, 54f),  Triple(104f, 106f, 56f),
            // South retro skyline behind player spawn
            Triple(-62f, 106f, 54f), Triple(0f, 108f, 58f), Triple(62f, 106f, 52f),
            // Mid-size stepped boutique buildings framing the wide Baxter promenade
            Triple(-24f, 70f, 28f), Triple(24f, 70f, 30f),
            // Two low scenic terrace pavilions near the front plaza (fun to jump on top of!)
            Triple(-24f, 22f, 9.5f), Triple(24f, 22f, 9.5f)
        )

        val palette = listOf(
            Triple(0.76f, 0.88f, 0.92f), // clean ivory-aqua
            Triple(0.32f, 0.66f, 0.80f), // mid-century cerulean glass
            Triple(0.84f, 0.80f, 0.72f), // warm cream limestone
            Triple(0.46f, 0.78f, 0.76f), // retro seafoam teal
            Triple(0.68f, 0.74f, 0.82f)  // brushed silver-blue
        )

        val pads = mutableListOf<SidewalkPad>()
        blocks.forEachIndexed { idx, (bx, bz, bh) ->
            val p = palette[idx % palette.size]
            val low = bh < 14f
            val w = if (low) 12f else if (kotlin.math.abs(bx) == 24f) 16f else 18f + (idx % 3) * 3f
            val d = if (low) 10f else 16f + ((idx + 1) % 3) * 3f
            b.add(
                Building(
                    x = bx, z = bz, width = w, depth = d, height = bh,
                    style = if (idx % 2 == 0) 2 else 3,
                    hasBrokenCap = false,
                    hasAntenna = !low && idx % 3 == 0,
                    tintR = p.first, tintG = p.second, tintB = p.third,
                    hasUpperTier = !low && idx % 2 == 1,
                    upperWidthFactor = 0.62f, upperDepthFactor = 0.62f,
                    upperHeight = 9f + (idx % 4) * 2f,
                    solidTop = true
                )
            )
            // Curbed sidewalk apron cleanly wrapping each building footprint
            pads.add(SidewalkPad(bx, bz, w + 4.4f, d + 4.4f))
        }
        buildings = b
        sidewalkPads = pads

        // Keep track of front doorway coordinate check
        @Suppress("UNUSED_VARIABLE")
        val unusedFrontCheck = podFrontZ

        // 3. Solid interior furniture & walls inside Baxter Building Penthouse (Image 1!)
        interiorSolids = listOf(
            // Central suspended fireplace walnut drum (players walk cleanly around it!)
            SolidBox(-2.9f, 2.9f, 0f, 3.1f, -3.4f, 0.8f, solidTop = false),
            // Round white tulip coffee table inside conversation pit
            SolidBox(-1.6f, 1.6f, 0f, 0.66f, 1.2f, 4.4f, solidTop = true),
            // Curved sectional sofa segments (east/right arc + north back + west accent)
            SolidBox(4.0f, 6.2f, 0f, 1.15f, -4.6f, 4.6f, solidTop = true),
            SolidBox(-0.6f, 6.0f, 0f, 1.15f, 3.8f, 6.0f, solidTop = true),
            SolidBox(-6.6f, -4.2f, 0f, 1.15f, 0.6f, 4.2f, solidTop = true),
            // Central golden cylindrical elevator shaft at rear north wall
            SolidBox(-2.4f, 2.4f, 0.72f, 5.2f, -INT_HALF_D, -INT_HALF_D + 3.4f, solidTop = false),
            // Left red retro kitchen island counter
            SolidBox(-15.0f, -9.2f, 0.72f, 2.0f, -10.8f, -6.2f, solidTop = true),
            // Right brass console table
            SolidBox(9.2f, 14.8f, 0.72f, 1.85f, -10.6f, -8.8f, solidTop = true),
            // Potted planters flanking elevator
            SolidBox(-5.6f, -3.6f, 0.72f, 2.3f, -12.6f, -10.4f, solidTop = false),
            SolidBox(3.6f, 5.6f, 0.72f, 2.3f, -12.6f, -10.4f, solidTop = false)
        )

        // 3b. Steve Rogers' house solid exterior shell (porch & steps stay walkable!)
        steveHouseSolids = listOf(
            SolidBox(
                STEVE_HOUSE_X - STEVE_HOUSE_W * 0.5f,
                STEVE_HOUSE_X + STEVE_HOUSE_W * 0.5f,
                0f, STEVE_HOUSE_H + 4.4f,
                STEVE_HOUSE_Z - STEVE_HOUSE_D * 0.5f,
                STEVE_HOUSE_Z + STEVE_HOUSE_D * 0.5f,
                solidTop = true
            ),
            // Raised front porch slab
            SolidBox(
                STEVE_HOUSE_X - STEVE_HOUSE_W * 0.5f,
                STEVE_HOUSE_X + STEVE_HOUSE_W * 0.5f,
                0f, STEVE_PORCH_Y,
                STEVE_HOUSE_Z + STEVE_HOUSE_D * 0.5f,
                STEVE_HOUSE_Z + STEVE_HOUSE_D * 0.5f + STEVE_PORCH_D,
                solidTop = true
            )
        )

        // 3c. Steve Rogers' cozy living room interior furniture collisions
        steveInteriorSolids = listOf(
            // Cozy living room sofa on west wall
            SolidBox(-7.4f, -4.8f, 0f, 1.05f, -3.4f, 1.8f, solidTop = true),
            // Wooden coffee table
            SolidBox(-3.6f, -1.8f, 0f, 0.65f, -0.5f, 1.2f, solidTop = true),
            // Fireplace / bookshelf along back north wall
            SolidBox(-3.2f, 3.2f, 0f, 2.8f, -7.2f, -5.9f, solidTop = false),
            // Side armchair & table on east wall
            SolidBox(4.8f, 7.4f, 0f, 1.05f, -2.8f, 0.6f, solidTop = true),
            // Subtle NPC stand spots
            SolidBox(PEGGY_X - 0.45f, PEGGY_X + 0.45f, 0f, 2.0f, PEGGY_Z - 0.45f, PEGGY_Z + 0.45f, solidTop = false),
            SolidBox(STEVE_NPC_X - 0.45f, STEVE_NPC_X + 0.45f, 0f, 2.0f, STEVE_NPC_Z - 0.45f, STEVE_NPC_Z + 0.45f, solidTop = false)
        )

        // 4. Web-swing anchors across the bright retro skyline (so Deadpool can zip & swing effortlessly!)
        val a = mutableListOf<SwingAnchor>()
        for (bd in b) {
            if (bd.height < 16f || bd.z == BAXTER_Z && bd.x == BAXTER_X) continue
            val ay = (bd.height * 0.78f).coerceIn(18f, 48f)
            a.add(SwingAnchor(bd.x + (if (bd.x > 0f) -1f else 1f) * bd.halfW, ay, bd.z))
            a.add(SwingAnchor(bd.x, ay, bd.z + (if (bd.z > 0f) -1f else 1f) * bd.halfD))
        }
        // Scenic high anchors right around the Baxter Building facade
        a.add(SwingAnchor(-16f, 34f, BAXTER_Z + 14f))
        a.add(SwingAnchor(16f, 34f, BAXTER_Z + 14f))
        a.add(SwingAnchor(0f, 58f, BAXTER_Z + 16f))
        a.add(SwingAnchor(0f, 26f, -20f))
        a.add(SwingAnchor(0f, 24f, 20f))
        a.add(SwingAnchor(-36f, 26f, 0f))
        a.add(SwingAnchor(36f, 26f, 0f))
        anchors = a

        // 5. Lush avenue planters & mid-century glowing globe lamps framing the promenade
        val pl = mutableListOf<StreetProp>()
        val lm = mutableListOf<StreetProp>()
        for (z in listOf(-22f, 2f, 24f, 44f)) {
            for (s in floatArrayOf(-1f, 1f)) {
                pl.add(StreetProp(s * 14.5f, 0.5f, z, 2.8f, 1.0f, 2.8f, 0f, 0f, 1, 0.84f, 0.86f, 0.88f, true))
                lm.add(StreetProp(s * 12.2f, 3.6f, z + 5.0f, 0.24f, 7.2f, 0.24f, 0f, 0f, 4, 0.80f, 0.86f, 0.90f, false))
            }
        }
        planters = pl
        lamps = lm

        // 6. Active street & flying retro-futuristic traffic cars (strictly inside connected avenue lanes!)
        baseTraffic = listOf(
            // Street-level retro cars cruising along East-West avenues (z = -84, -4, 48, 88)
            TrafficCar(-72f, 0.72f,  -7.2f, true,  1f, 16f, 120f, false, 0.14f, 0.68f, 0.88f, bobPhase = 0.2f),
            TrafficCar( 35f, 0.72f,  -7.2f, true,  1f, 14f, 120f, false, 0.92f, 0.36f, 0.28f, bobPhase = 1.1f),
            TrafficCar( 85f, 0.72f,  -0.8f, true, -1f, 15f, 120f, false, 0.94f, 0.76f, 0.22f, bobPhase = 2.0f),
            TrafficCar(-20f, 0.72f,  -0.8f, true, -1f, 13f, 120f, false, 0.92f, 0.92f, 0.90f, bobPhase = 2.8f),
            TrafficCar(-78f, 0.72f,  44.8f, true,  1f, 17f, 120f, false, 0.24f, 0.80f, 0.72f, bobPhase = 0.6f),
            TrafficCar( 58f, 0.72f,  51.2f, true, -1f, 15f, 120f, false, 0.18f, 0.48f, 0.86f, bobPhase = 1.7f),
            TrafficCar(-40f, 0.72f,  84.8f, true,  1f, 16f, 120f, false, 0.88f, 0.44f, 0.24f, bobPhase = 2.5f),
            TrafficCar( 30f, 0.72f, -80.8f, true, -1f, 16f, 120f, false, 0.90f, 0.90f, 0.88f, bobPhase = 0.9f),

            // Street-level retro cars cruising along North-South avenues (x = -84, -41, 42, 84)
            TrafficCar(-44.2f, 0.72f,  20f, false, -1f, 16f, 120f, false, 0.94f, 0.34f, 0.28f, bobPhase = 0.4f),
            TrafficCar(-37.8f, 0.72f, -72f, false,  1f, 14f, 120f, false, 0.18f, 0.74f, 0.82f, bobPhase = 1.5f),
            TrafficCar( 38.8f, 0.72f, -52f, false,  1f, 15f, 120f, false, 0.92f, 0.74f, 0.20f, bobPhase = 2.3f),
            TrafficCar( 45.2f, 0.72f,  64f, false, -1f, 17f, 120f, false, 0.22f, 0.82f, 0.74f, bobPhase = 3.1f),
            TrafficCar(-87.2f, 0.72f, -10f, false,  1f, 18f, 120f, false, 0.88f, 0.88f, 0.90f, bobPhase = 0.8f),
            TrafficCar( 80.8f, 0.72f,  30f, false, -1f, 16f, 120f, false, 0.20f, 0.56f, 0.90f, bobPhase = 1.9f),

            // Flying retro-futuristic cars hovering across aerial sky-lanes above the connected avenues
            TrafficCar(-90f, 20f,  -7.2f, true,  1f, 23f, 124f, true, 0.12f, 0.72f, 0.92f, bobPhase = 0.3f),
            TrafficCar( 36f, 20f,  -0.8f, true, -1f, 21f, 124f, true, 0.96f, 0.38f, 0.28f, bobPhase = 1.4f),
            TrafficCar(-54f, 24f,  44.8f, true,  1f, 25f, 124f, true, 0.96f, 0.78f, 0.22f, bobPhase = 2.2f),
            TrafficCar( 74f, 28f,  51.2f, true, -1f, 22f, 124f, true, 0.94f, 0.94f, 0.96f, bobPhase = 3.0f),
            TrafficCar(-20f, 34f,  -7.2f, true, -1f, 26f, 124f, true, 0.22f, 0.86f, 0.78f, bobPhase = 0.7f),
            TrafficCar( 84f, 40f,  84.8f, true, -1f, 24f, 124f, true, 0.94f, 0.42f, 0.30f, bobPhase = 1.8f),
            TrafficCar(-96f, 46f, -80.8f, true,  1f, 25f, 124f, true, 0.18f, 0.62f, 0.94f, bobPhase = 2.6f),
            TrafficCar( 15f, 52f,  44.8f, true,  1f, 27f, 124f, true, 0.96f, 0.82f, 0.28f, bobPhase = 3.4f),

            TrafficCar(-44.2f, 22f, -66f, false,  1f, 23f, 124f, true, 0.20f, 0.76f, 0.92f, bobPhase = 0.5f),
            TrafficCar(-37.8f, 36f,  72f, false, -1f, 25f, 124f, true, 0.96f, 0.40f, 0.30f, bobPhase = 1.6f),
            TrafficCar( 38.8f, 26f,  36f, false, -1f, 22f, 124f, true, 0.96f, 0.80f, 0.24f, bobPhase = 2.7f),
            TrafficCar( 45.2f, 42f, -78f, false,  1f, 26f, 124f, true, 0.24f, 0.84f, 0.78f, bobPhase = 3.8f),
            TrafficCar(-87.2f, 30f,  10f, false,  1f, 24f, 124f, true, 0.94f, 0.94f, 0.96f, bobPhase = 1.2f),
            TrafficCar( 80.8f, 38f, -44f, false, -1f, 25f, 124f, true, 0.16f, 0.58f, 0.92f, bobPhase = 2.4f),
            TrafficCar(-80.8f, 54f,  74f, false, -1f, 28f, 124f, true, 0.96f, 0.36f, 0.26f, bobPhase = 0.9f),
            TrafficCar( 87.2f, 50f, -68f, false,  1f, 25f, 124f, true, 0.96f, 0.78f, 0.22f, bobPhase = 2.9f)
        )
    }
}
