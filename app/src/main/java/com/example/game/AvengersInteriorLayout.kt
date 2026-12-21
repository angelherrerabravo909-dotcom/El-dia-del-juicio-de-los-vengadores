package com.example.game

/**
 * New Avengers Tower interior hall (Tierra-616), guided by images__6__...jpeg:
 * Vast polished dark concrete floor, industrial ceiling trusses & angled linear light banks,
 * iconic glowing warm amber-orange backlit grid shaft beside a sculpted curved pale stone wall,
 * floating illuminated steel staircase climbing toward floor-to-ceiling panoramic skyline windows.
 */
object AvengersInteriorLayout {
    const val HALF_W = 28f
    const val HALF_D = 22f
    const val HEIGHT = 14.5f

    // Player spawns inside facing the amber backlit column, staircase & panoramic skyline windows (-Z)
    const val SPAWN_X = 0f
    const val SPAWN_Y = 0f
    const val SPAWN_Z = 14f
    const val SPAWN_YAW = 180f

    // Exit doorway at the south wall back to Midtown Manhattan (Earth-616)
    const val EXIT_X = 0f
    const val EXIT_Z = 20.5f
    const val EXIT_RADIUS = 4.2f

    // Exterior front entrance door trigger on the New Avengers Tower plaza
    const val EXT_DOOR_X = 0f
    const val EXT_DOOR_Z = -31.5f
    const val EXT_DOOR_RADIUS = 5.5f
}
