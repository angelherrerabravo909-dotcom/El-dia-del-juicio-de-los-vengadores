package com.example.game

/**
 * Modular, ultra-lightweight geometry & solid collision layouts for:
 * 1. **Baxter Building Garage** (where Reed Richards & Sue Storm meet next to the Fantasticar in Act 2!)
 * 2. **Latveria City & Castle Doom Exterior** (guided by images__2__4014b168.jpeg: misty moat, stone bridge,
 *    clustered cream plaster houses with terracotta roofs, dramatic craggy cliff mountain, soaring Castle Doom!)
 * 3. **Castle Doom Throne Room Interior** (guided by GU9fzlgXgAAlupO_2c617349.jpg: hexagonal marble floor,
 *    green runner carpet, gothic stained-glass windows, circular Doom rose window, curved stair balustrades,
 *    bronze wolf statues, tripod fire braziers, candles, banners & Dr. Doom's throne!)
 */
object LatveriaLayout {
    const val ARENA_HALF = 200f

    // --- BAXTER GARAGE (hangar bay with Fantasticar & Sue Storm) ---
    const val GARAGE_HALF_W = 18.0f
    const val GARAGE_HALF_D = 14.0f
    const val GARAGE_CEIL_H = 8.6f
    const val GARAGE_SPAWN_X = -5.6f
    const val GARAGE_SPAWN_Z = 6.2f
    const val FANTASTICAR_X = 0f
    const val FANTASTICAR_Z = -1.2f
    const val SUE_X = 4.6f
    const val SUE_Z = -0.8f
    const val GARAGE_EXIT_X = -14.2f
    const val GARAGE_EXIT_Z = 10.6f
    // Act 3 Step 3: Team meeting group inside Baxter Garage
    const val ACT3_MEET_X = 0f
    const val ACT3_MEET_Z = 4.2f
    const val ACT3_BEN_X = -4.2f
    const val ACT3_BEN_Z = 2.6f
    const val ACT3_JOHNNY_X = 2.8f
    const val ACT3_JOHNNY_Z = 2.8f
    const val ACT3_DOOM_X = -1.6f
    const val ACT3_DOOM_Z = 1.9f
    const val ACT3_SUE_X = 0.8f
    const val ACT3_SUE_Z = 1.7f

    // Baxter Penthouse elevator door trigger -> Garage (available in Free Roam too!)
    const val PENTHOUSE_ELEVATOR_X = 0f
    const val PENTHOUSE_ELEVATOR_Z = -Earth828Layout.INT_HALF_D + 4.4f

    // --- LATVERIA EXTERIOR ---
    const val LAT_SPAWN_X = 0f
    const val LAT_SPAWN_Z = 98f
    const val LAT_FLY_SPAWN_X = 0f
    const val LAT_FLY_SPAWN_Y = 34f
    const val LAT_FLY_SPAWN_Z = 132f

    // Misty river/moat spanning east-west across foreground
    const val RIVER_MIN_Z = 56f
    const val RIVER_MAX_Z = 78f
    const val BRIDGE_HALF_W = 9.5f

    // Mountain & Castle Doom perched directly north overlooking Latveria village
    const val CASTLE_X = 0f
    const val CASTLE_Z = -96f
    const val CASTLE_BASE_Y = 24f
    const val DOOM_GATE_X = 0f
    const val DOOM_GATE_Y = CASTLE_BASE_Y
    const val DOOM_GATE_Z = -71f
    const val DOOM_GATE_RADIUS = 13f

    // --- CASTLE DOOM THRONE ROOM INTERIOR ---
    const val DOOM_INT_HALF_W = 17.5f
    const val DOOM_INT_HALF_D = 18.5f
    const val DOOM_INT_CEIL_H = 14.5f
    const val DOOM_INT_SPAWN_X = 0f
    const val DOOM_INT_SPAWN_Z = 13.8f
    const val DOOM_INT_EXIT_X = 0f
    const val DOOM_INT_EXIT_Z = 17.2f
    const val THRONE_X = 0f
    const val THRONE_Y = 3.2f
    const val THRONE_Z = -13.0f
    const val DAIS_MIN_Z = -18.5f
    const val DAIS_MAX_Z = -9.0f
    const val STAIR_MIN_Z = -9.0f
    const val STAIR_MAX_Z = -2.2f
    const val STAIR_HALF_W = 4.6f

    // --- DOCTOR DOOM'S SMALL SIDE LABORATORY (connected on east/+X wall of Throne Room!) ---
    const val LAB_DOOR_X = DOOM_INT_HALF_W // 17.5f
    const val LAB_DOOR_MIN_Z = -7.2f
    const val LAB_DOOR_MAX_Z = -1.2f
    const val LAB_DOOR_Z = -4.2f
    const val LAB_MAX_X = 30.2f
    const val LAB_MIN_Z = -9.4f
    const val LAB_MAX_Z = 1.2f
    const val LAB_CEIL_H = 8.4f
    const val LAB_CONSOLE_X = 27.2f
    const val LAB_CONSOLE_Z = -4.2f

    data class VillageHouse(
        val x: Float,
        val z: Float,
        val width: Float,
        val depth: Float,
        val height: Float,
        val roofH: Float,
        val hasChimney: Boolean,
        val wallR: Float,
        val wallG: Float,
        val wallB: Float,
        val roofR: Float,
        val roofG: Float,
        val roofB: Float,
        val ridgeAlongX: Boolean = true
    ) {
        val minX: Float get() = x - width * 0.5f
        val maxX: Float get() = x + width * 0.5f
        val minZ: Float get() = z - depth * 0.5f
        val maxZ: Float get() = z + depth * 0.5f
    }

    data class PineTree(val x: Float, val y: Float, val z: Float, val height: Float, val radius: Float)

    val garageSolids: List<Earth828Layout.SolidBox>
    val villageHouses: List<VillageHouse>
    val solidObstacles: List<Earth828Layout.SolidBox>
    val trees: List<PineTree>
    val anchors: List<SwingAnchor>
    val doomInteriorSolids: List<Earth828Layout.SolidBox>
    val streetLamps: List<StreetProp>

    init {
        // 1. Solid collision boxes inside Baxter Garage
        garageSolids = listOf(
            // Parked Fantasticar footprint (player walks up to it to board)
            Earth828Layout.SolidBox(-2.8f, 2.8f, 0f, 1.8f, -4.6f, 2.2f, solidTop = false),
            // Rear blue computer diagnostic consoles
            Earth828Layout.SolidBox(-13.8f, -5.4f, 0f, 2.2f, -13.6f, -10.4f, solidTop = false),
            Earth828Layout.SolidBox(5.4f, 13.8f, 0f, 2.2f, -13.6f, -10.4f, solidTop = false),
            // Side tool workbenches
            Earth828Layout.SolidBox(14.8f, 17.8f, 0f, 1.6f, -5.0f, 5.0f, solidTop = true),
            // Sue Storm subtle stand volume so you don't clip straight inside her mesh
            Earth828Layout.SolidBox(SUE_X - 0.5f, SUE_X + 0.5f, 0f, 2.0f, SUE_Z - 0.5f, SUE_Z + 0.5f, solidTop = false)
        )

        // 2. Dense European medieval village clusters flanking cobblestone streets (image__2__4014b168.jpeg)
        val vh = mutableListOf<VillageHouse>()
        val houseSpecs = listOf(
            // Inner west village row facing central cobblestone road
            floatArrayOf(-20f, 38f, 11f, 9f, 7.2f, 3.6f),
            floatArrayOf(-34f, 36f, 10f, 10f, 6.6f, 3.4f),
            floatArrayOf(-22f, 20f, 12f, 8.5f, 7.8f, 3.8f),
            floatArrayOf(-38f, 18f, 11f, 9f, 8.2f, 4.0f),
            floatArrayOf(-20f, 2f, 10.5f, 9f, 6.8f, 3.5f),
            floatArrayOf(-36f, 0f, 12f, 9.5f, 7.5f, 3.8f),
            floatArrayOf(-24f, -16f, 11f, 9f, 7.0f, 3.5f),
            floatArrayOf(-42f, -18f, 12f, 10f, 8.4f, 4.2f),
            floatArrayOf(-26f, -34f, 11f, 8.5f, 7.2f, 3.6f),
            floatArrayOf(-44f, -36f, 13f, 9f, 8.0f, 4.0f),
            // Inner east village row
            floatArrayOf(20f, 38f, 11f, 9f, 7.4f, 3.6f),
            floatArrayOf(35f, 35f, 11f, 10f, 6.8f, 3.4f),
            floatArrayOf(22f, 20f, 12f, 8.5f, 8.0f, 3.9f),
            floatArrayOf(39f, 19f, 11f, 9.5f, 7.2f, 3.6f),
            floatArrayOf(20f, 2f, 11f, 8.5f, 7.4f, 3.6f),
            floatArrayOf(37f, 0f, 12f, 9f, 8.2f, 4.1f),
            floatArrayOf(24f, -16f, 10.5f, 9f, 6.8f, 3.4f),
            floatArrayOf(41f, -18f, 12f, 9.5f, 7.6f, 3.8f),
            floatArrayOf(26f, -34f, 11f, 8.5f, 7.4f, 3.6f),
            floatArrayOf(44f, -36f, 12f, 9f, 8.0f, 4.0f),
            // Outer west & east village blocks for expansive feel
            floatArrayOf(-62f, 32f, 12f, 10f, 7.8f, 3.8f),
            floatArrayOf(-64f, 8f, 13f, 10f, 8.6f, 4.0f),
            floatArrayOf(-64f, -14f, 12f, 10f, 7.4f, 3.6f),
            floatArrayOf(-68f, -38f, 13f, 10f, 8.2f, 4.0f),
            floatArrayOf(62f, 32f, 12f, 10f, 7.6f, 3.7f),
            floatArrayOf(64f, 8f, 12.5f, 10f, 8.4f, 4.1f),
            floatArrayOf(64f, -14f, 12f, 10f, 7.2f, 3.5f),
            floatArrayOf(68f, -38f, 13f, 10f, 8.0f, 4.0f),
            // South outpost cottages before bridge
            floatArrayOf(-28f, 94f, 10f, 9f, 6.4f, 3.2f),
            floatArrayOf(28f, 94f, 10f, 9f, 6.6f, 3.3f),
            floatArrayOf(-46f, 108f, 11f, 9.5f, 7.0f, 3.4f),
            floatArrayOf(46f, 108f, 11f, 9.5f, 6.8f, 3.4f)
        )
        val wallPalette = listOf(
            Triple(0.84f, 0.80f, 0.74f),
            Triple(0.78f, 0.76f, 0.72f),
            Triple(0.86f, 0.82f, 0.76f),
            Triple(0.74f, 0.72f, 0.70f)
        )
        val roofPalette = listOf(
            Triple(0.64f, 0.25f, 0.18f), // terracotta red
            Triple(0.56f, 0.22f, 0.16f), // deep brick
            Triple(0.46f, 0.24f, 0.20f), // aged clay
            Triple(0.28f, 0.30f, 0.34f)  // dark slate accent
        )
        houseSpecs.forEachIndexed { i, h ->
            val wp = wallPalette[i % wallPalette.size]
            val rp = roofPalette[(i * 3 + 1) % roofPalette.size]
            vh.add(
                VillageHouse(
                    x = h[0], z = h[1], width = h[2], depth = h[3], height = h[4], roofH = h[5],
                    hasChimney = i % 2 == 0,
                    wallR = wp.first, wallG = wp.second, wallB = wp.third,
                    roofR = rp.first, roofG = rp.second, roofB = rp.third,
                    ridgeAlongX = i % 3 != 0
                )
            )
        }
        villageHouses = vh

        // 3. Solid obstacles (castle crag sides, bridge parapets, courtyard walls, mountain keep!)
        solidObstacles = listOf(
            // Arched stone bridge left & right parapets
            Earth828Layout.SolidBox(-BRIDGE_HALF_W - 0.9f, -BRIDGE_HALF_W + 0.1f, 0f, 3.4f, RIVER_MIN_Z - 1f, RIVER_MAX_Z + 1f, solidTop = true),
            Earth828Layout.SolidBox( BRIDGE_HALF_W - 0.1f,  BRIDGE_HALF_W + 0.9f, 0f, 3.4f, RIVER_MIN_Z - 1f, RIVER_MAX_Z + 1f, solidTop = true),
            // Craggy cliff shoulders on left & right of central castle ramp (keeps wide walkable/flyable ascent ramp!)
            Earth828Layout.SolidBox(-110f, -14f, 0f, CASTLE_BASE_Y + 0.4f, -155f, -54f, solidTop = true),
            Earth828Layout.SolidBox(  14f,  110f, 0f, CASTLE_BASE_Y + 0.4f, -155f, -54f, solidTop = true),
            // Main Castle Doom fortress bulk behind the gate opening
            Earth828Layout.SolidBox(-42f, 42f, CASTLE_BASE_Y, CASTLE_BASE_Y + 34f, -134f, -84f, solidTop = true),
            // Twin towering cylindrical gatehouse towers flanking arched portal
            Earth828Layout.SolidBox(-20f, -8.5f, CASTLE_BASE_Y, CASTLE_BASE_Y + 42f, -86f, -72f, solidTop = false),
            Earth828Layout.SolidBox(  8.5f, 20f, CASTLE_BASE_Y, CASTLE_BASE_Y + 42f, -86f, -72f, solidTop = false)
        )

        // 4. Tall dark European cypress & pine trees dotting hillsides and foreground
        trees = listOf(
            PineTree(-14f, 0f, 88f, 11f, 2.8f), PineTree(14f, 0f, 88f, 12f, 3.0f),
            PineTree(-22f, 0f, 108f, 13f, 3.2f), PineTree(22f, 0f, 108f, 10f, 2.6f),
            PineTree(-42f, 0f, 88f, 14f, 3.5f), PineTree(42f, 0f, 88f, 13f, 3.3f),
            PineTree(-16f, 0f, 48f, 10f, 2.5f), PineTree(16f, 0f, 48f, 11f, 2.7f),
            PineTree(-52f, 0f, 48f, 12f, 3.0f), PineTree(52f, 0f, 48f, 12f, 3.0f),
            PineTree(-52f, 0f, -4f, 11f, 2.8f), PineTree(52f, 0f, -4f, 11f, 2.8f),
            PineTree(-32f, 0f, -48f, 13f, 3.2f), PineTree(32f, 0f, -48f, 12f, 3.0f),
            PineTree(-58f, 0f, -48f, 14f, 3.4f), PineTree(58f, 0f, -48f, 14f, 3.4f),
            PineTree(-28f, CASTLE_BASE_Y, -62f, 12f, 3.0f), PineTree(28f, CASTLE_BASE_Y, -62f, 13f, 3.2f),
            PineTree(-48f, CASTLE_BASE_Y, -68f, 14f, 3.4f), PineTree(48f, CASTLE_BASE_Y, -68f, 13f, 3.2f)
        )

        // 5. Web-swing anchors for Spider-Man/Deadpool Free Roam fun in Latveria
        val a = mutableListOf<SwingAnchor>()
        for (h in villageHouses) {
            a.add(SwingAnchor(h.x, h.height + h.roofH + 4f, h.z))
        }
        a.add(SwingAnchor(-14f, CASTLE_BASE_Y + 32f, -76f))
        a.add(SwingAnchor( 14f, CASTLE_BASE_Y + 32f, -76f))
        a.add(SwingAnchor(0f, CASTLE_BASE_Y + 26f, -66f))
        anchors = a

        // 6. Gothic iron street lamps along central cobblestone avenue & bridge
        val lamps = mutableListOf<StreetProp>()
        for (z in listOf(102f, 84f, 70f, 52f, 30f, 10f, -10f, -30f, -48f)) {
            for (s in floatArrayOf(-1f, 1f)) {
                lamps.add(StreetProp(s * 9.5f, 3.0f, z, 0.22f, 6.0f, 0.22f, 0f, 0f, 4, 0.16f, 0.18f, 0.20f, false))
            }
        }
        streetLamps = lamps

        // 7. Solid collision boxes inside Castle Doom Throne Room (GU9fzlgXgAAlupO_2c617349.jpg)
        doomInteriorSolids = listOf(
            // Ornate stone throne chair itself
            Earth828Layout.SolidBox(-1.9f, 1.9f, THRONE_Y, THRONE_Y + 4.2f, THRONE_Z - 1.5f, THRONE_Z + 1.0f, solidTop = false),
            // Two golden/bronze wolf statues seated flanking the base of the stairs
            Earth828Layout.SolidBox(-8.0f, -5.2f, 0f, 3.6f, -3.8f, -1.2f, solidTop = false),
            Earth828Layout.SolidBox( 5.2f,  8.0f, 0f, 3.6f, -3.8f, -1.2f, solidTop = false),
            // Four tall gothic stone columns supporting green Doom banners
            Earth828Layout.SolidBox(-11.8f, -9.2f, 0f, DOOM_INT_CEIL_H, -10.8f, -8.2f, solidTop = false),
            Earth828Layout.SolidBox(  9.2f, 11.8f, 0f, DOOM_INT_CEIL_H, -10.8f, -8.2f, solidTop = false),
            Earth828Layout.SolidBox(-14.2f, -11.8f, 0f, DOOM_INT_CEIL_H, 1.5f, 4.0f, solidTop = false),
            Earth828Layout.SolidBox( 11.8f,  14.2f, 0f, DOOM_INT_CEIL_H, 1.5f, 4.0f, solidTop = false),
            // Tripod iron fire braziers on left and right sides
            Earth828Layout.SolidBox(-12.6f, -10.8f, 0f, 2.8f, -0.4f, 1.4f, solidTop = false),
            Earth828Layout.SolidBox( 10.8f,  12.6f, 0f, 2.8f, -0.4f, 1.4f, solidTop = false),
            // East wall divider framing the open doorway into Doctor Doom's Laboratory
            Earth828Layout.SolidBox(LAB_DOOR_X - 0.3f, LAB_DOOR_X + 0.5f, 0f, DOOM_INT_CEIL_H, -DOOM_INT_HALF_D, LAB_DOOR_MIN_Z, solidTop = false),
            Earth828Layout.SolidBox(LAB_DOOR_X - 0.3f, LAB_DOOR_X + 0.5f, 0f, DOOM_INT_CEIL_H, LAB_DOOR_MAX_Z, DOOM_INT_HALF_D, solidTop = false),
            // Doom Laboratory side consoles & glowing containment canisters
            Earth828Layout.SolidBox(27.8f, 30.0f, 0f, 2.4f, -6.8f, -1.6f, solidTop = false),
            Earth828Layout.SolidBox(20.6f, 25.0f, 0f, 1.5f, LAB_MIN_Z + 0.3f, LAB_MIN_Z + 2.0f, solidTop = true),
            Earth828Layout.SolidBox(21.2f, 23.0f, 0f, 4.2f, LAB_MAX_Z - 2.0f, LAB_MAX_Z - 0.3f, solidTop = false)
        )
    }

    /** Solid stone bridge deck height across the misty Latveria river/moat */
    fun getBridgeY(x: Float, z: Float): Float {
        val minZ = RIVER_MIN_Z - 2.2f
        val maxZ = RIVER_MAX_Z + 2.2f
        if (kotlin.math.abs(x) <= BRIDGE_HALF_W - 0.1f && z in minZ..maxZ) {
            return 0.76f
        }
        return 0f
    }

    /** Continuous ramp height leading from Latveria village (z=-46, y=0) smoothly up to Castle Doom gate (z=-76, y=24) */
    fun getRampY(x: Float, z: Float): Float {
        if (kotlin.math.abs(x) > 14.5f) return 0f
        if (z > -46f) return 0f
        if (z < -76f) return CASTLE_BASE_Y
        val t = ((-46f - z) / 30f).coerceIn(0f, 1f)
        return t * CASTLE_BASE_Y
    }

    /** Combined exterior floor height in Latveria (bridge deck + castle ramp) */
    fun getExteriorFloorY(x: Float, z: Float): Float =
        maxOf(getBridgeY(x, z), getRampY(x, z))

    /** Smooth stair + dais height inside Castle Doom Throne Room (laboratory side room stays level at 0f!) */
    fun getDoomInteriorFloorY(x: Float, z: Float): Float {
        if (x >= LAB_DOOR_X - 0.5f) return 0f
        if (z <= DAIS_MAX_Z) return THRONE_Y
        if (z in STAIR_MIN_Z..STAIR_MAX_Z && kotlin.math.abs(x) <= STAIR_HALF_W) {
            val t = ((STAIR_MAX_Z - z) / (STAIR_MAX_Z - STAIR_MIN_Z)).coerceIn(0f, 1f)
            return t * THRONE_Y
        }
        return 0f
    }
}
