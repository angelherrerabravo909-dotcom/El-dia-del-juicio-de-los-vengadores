package com.example.game

/**
 * Tierra-10005 ("Tierra X-Men"):
 *  - Mansión X Exterior (guided by Xmansion_6f6e4133.jpg) with destroyed nature, fallen trunks, rubble & Spider-Man Earth looming close overhead!
 *  - Mansión X Interior (guided by f4ad8a89...jpg) destroyed grand foyer with ornate rug, split staircase, arched window, chandeliers & debris!
 *  - Zona de los Centinelas (guided by images__5__...jpeg) apocalyptic ruined spire, gothic fountain, broken statue, embers & Sentinel battlefield!
 */
object Earth10005Layout {
    const val MANSION_ARENA_HALF = 128f
    const val SENTINEL_ARENA_HALF = 118f

    // Player always spawns directly in front of the X-Mansion entrance looking north (-Z)
    const val SPAWN_X = 0f
    const val SPAWN_Z = 18f
    const val SPAWN_YAW = 180f

    // Front door portal coordinates (walk here to enter destroyed X-Mansion interior)
    const val DOOR_X = 0f
    const val DOOR_Z = -18.5f
    const val DOOR_RADIUS = 5.2f

    // Incursion planet (Spider-Man's Earth-1127) looming CLOSE in the X-Mansion sky!
    const val SKY_PLANET_X = -18f
    const val SKY_PLANET_Y = 104f
    const val SKY_PLANET_Z = -152f
    const val SKY_PLANET_RADIUS = 52f

    // X-Mansion Interior dimensions (f4ad8a89...jpg)
    const val INT_HALF_W = 24f
    const val INT_HALF_D = 19f
    const val INT_HEIGHT = 15.5f
    const val INT_EXIT_X = 0f
    const val INT_EXIT_Z = 17.5f
    const val INT_SPAWN_Z = 12.5f

    // Sentinel Zone coordinates (images__5__...jpeg)
    const val SENTINEL_SPAWN_X = 0f
    const val SENTINEL_SPAWN_Z = 22f
    const val SENTINEL_RETURN_X = 0f
    const val SENTINEL_RETURN_Z = 34f

    data class TreePlacement(
        val x: Float,
        val z: Float,
        val scale: Float,
        val yawDeg: Float,
        val withered: Boolean,
        val inBarrel: Boolean = false
    )

    val mansionTrees: List<TreePlacement> = listOf(
        // Framing driveway & ruined grounds (organic branching trees + rusted barrel planters)
        TreePlacement(-24f, 16f, 1.35f, 18f, withered = true),
        TreePlacement(24f, 14f, 1.25f, 140f, withered = false),
        TreePlacement(-34f, -4f, 1.55f, 75f, withered = true),
        TreePlacement(36f, -6f, 1.45f, 210f, withered = true),
        TreePlacement(-46f, -26f, 1.70f, 35f, withered = false),
        TreePlacement(48f, -24f, 1.65f, 115f, withered = true),
        TreePlacement(-42f, -52f, 1.50f, 260f, withered = true),
        TreePlacement(44f, -50f, 1.60f, 45f, withered = false),
        TreePlacement(-18f, 38f, 1.20f, 95f, withered = true),
        TreePlacement(20f, 36f, 1.30f, 290f, withered = true),
        TreePlacement(-36f, 32f, 1.45f, 175f, withered = false),
        TreePlacement(38f, 30f, 1.50f, 12f, withered = true),
        // Destroyed houseplants in rusty steel drums beside manor steps & conservatory wings
        TreePlacement(-9.5f, -15.0f, 1.0f, 20f, withered = false, inBarrel = true),
        TreePlacement(9.5f, -15.0f, 1.0f, 160f, withered = true, inBarrel = true),
        TreePlacement(-22.5f, -15.5f, 0.95f, 70f, withered = true, inBarrel = true),
        TreePlacement(22.5f, -15.5f, 0.95f, 240f, withered = false, inBarrel = true)
    )

    val sentinelTrees: List<TreePlacement> = listOf(
        TreePlacement(-22f, 12f, 1.25f, 40f, withered = true),
        TreePlacement(28f, 16f, 1.15f, 195f, withered = true),
        TreePlacement(-38f, -16f, 1.45f, 110f, withered = true),
        TreePlacement(36f, -22f, 1.35f, 280f, withered = true),
        TreePlacement(-14f, 6f, 0.90f, 15f, withered = true, inBarrel = true),
        TreePlacement(16f, -4f, 0.95f, 130f, withered = true, inBarrel = true)
    )

    // Solid collision footprint boxes for X-Mansion exterior walls
    val mansionBuildings: List<Building> = listOf(
        // Central manor block
        Building(x = 0f, z = -30f, width = 22f, depth = 22f, height = 16f, style = 0, hasBrokenCap = false, solidTop = true),
        // Left & right symmetrical wings
        Building(x = -24f, z = -29f, width = 22f, depth = 18f, height = 12f, style = 0, hasBrokenCap = false, solidTop = true),
        Building(x = 24f, z = -29f, width = 22f, depth = 18f, height = 12f, style = 0, hasBrokenCap = false, solidTop = true)
    )

    val mansionAnchors: List<SwingAnchor> = listOf(
        SwingAnchor(-14f, 22f, -18f),
        SwingAnchor(14f, 22f, -18f),
        SwingAnchor(0f, 28f, -24f),
        SwingAnchor(-32f, 18f, -12f),
        SwingAnchor(32f, 18f, -12f),
        SwingAnchor(-22f, 20f, 18f),
        SwingAnchor(22f, 20f, 18f)
    )

    val sentinelBuildings: List<Building> = listOf(
        // Ruined jagged skyscraper spire on the left (images__5__...jpeg)
        Building(x = -46f, z = -54f, width = 18f, depth = 18f, height = 62f, style = 0, hasBrokenCap = true, solidTop = true),
        // Broken statue pedestal
        Building(x = 18f, z = -28f, width = 7f, depth = 7f, height = 10f, style = 0, hasBrokenCap = true, solidTop = true)
    )

    val sentinelAnchors: List<SwingAnchor> = listOf(
        SwingAnchor(-36f, 38f, -44f),
        SwingAnchor(-24f, 26f, -12f),
        SwingAnchor(22f, 24f, -14f),
        SwingAnchor(0f, 28f, -34f)
    )

    // Scattered rubble slabs for destroyed X-Mansion & Sentinel Zone
    data class RubbleChunk(val x: Float, val y: Float, val z: Float, val sx: Float, val sy: Float, val sz: Float, val rotY: Float, val rotZ: Float)

    val mansionRubble: List<RubbleChunk> = listOf(
        RubbleChunk(-12f, 0.55f, 4f, 2.8f, 1.1f, 1.8f, 24f, 8f),
        RubbleChunk(13f, 0.45f, 8f, 2.4f, 0.9f, 1.6f, -32f, -10f),
        RubbleChunk(-20f, 0.40f, -8f, 3.2f, 0.8f, 2.0f, 14f, 6f),
        RubbleChunk(18f, 0.50f, -10f, 2.6f, 1.0f, 1.9f, -18f, 12f),
        RubbleChunk(-6f, 0.35f, -10f, 1.9f, 0.7f, 1.4f, 42f, -5f),
        RubbleChunk(7f, 0.38f, -8f, 2.2f, 0.75f, 1.3f, -45f, 7f)
    )

    val sentinelRubble: List<RubbleChunk> = listOf(
        RubbleChunk(-12f, 0.65f, 6f, 3.8f, 1.3f, 2.2f, 22f, 11f),
        RubbleChunk(14f, 0.75f, 10f, 4.2f, 1.5f, 2.5f, -28f, -9f),
        RubbleChunk(-18f, 0.85f, -14f, 4.8f, 1.7f, 2.8f, 36f, 14f),
        RubbleChunk(8f, 0.55f, -6f, 3.1f, 1.1f, 2.0f, -15f, 6f),
        RubbleChunk(-28f, 1.0f, -26f, 5.5f, 2.0f, 3.4f, 18f, -12f),
        RubbleChunk(28f, 0.9f, -16f, 4.4f, 1.8f, 2.8f, -38f, 10f),
        RubbleChunk(0f, 0.50f, -18f, 3.6f, 1.0f, 2.1f, 50f, -4f)
    )
}
