package com.example.game

/** 3 custom LEGO citizen NPC archetypes matching the uploaded reference photos. */
enum class CitizenKind {
    RAGLAN_GUY,       // Citizen_3a2adc94.webp — white raglan tee with royal blue sleeves & jeans
    YELLOW_CAP_GIRL,  // fort024.jpg — backwards yellow cap, brown braids, striped grey/red tank & boots
    POLICE_OFFICER    // i_37238_14d84ecc.png — yellow LEGO head, sky-blue shirt, tactical vest & badge
}

/** Walking, damageable citizen NPC supporting 30% retaliation & Void shadow erasure. */
class CitizenNpc(
    val id: Int,
    val kind: CitizenKind,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float = 0f,
    val homeX: Float = x,
    val homeZ: Float = z,
    val patrolRadius: Float = 26f,
    var targetX: Float = x,
    var targetZ: Float = z,
    var speed: Float = 3.2f,
    var walkPhase: Float = 0f,
    var waitTimer: Float = 0f,
    val maxHealth: Float = 40f,
    var health: Float = 40f,
    var hitFlash: Float = 0f,
    var vx: Float = 0f,
    var vz: Float = 0f,
    var hostile: Boolean = false,
    var attackCooldown: Float = 0f,
    var attackSwingAnim: Float = 0f,
    var defeated: Boolean = false,
    var respawnTimer: Float = 0f,
    val pose: PlayerRenderPose = PlayerRenderPose()
)

/** Battle Mode AI opponent fighter reusing full playable hero 3D models & animations. */
class BattleFighter(
    val id: Int,
    val character: PlayableCharacter,
    val skinIndex: Int = 0,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var grounded: Boolean = true,
    val maxHealth: Float = 150f,
    var health: Float = 150f,
    var hitFlash: Float = 0f,
    var stunTimer: Float = 0f,
    var attackCooldown: Float = 0.6f,
    var attackSwingAnim: Float = 0f,
    var specialCooldown: Float = 2.8f,
    var walkPhase: Float = 0f,
    var squashY: Float = 1f,
    var defeated: Boolean = false,
    val pose: PlayerRenderPose = PlayerRenderPose()
)

enum class BattleSetupStep {
    SELECT_PLAYER,
    SELECT_OPPONENTS,
    SELECT_MAP
}

enum class BattleMatchState {
    NONE,
    SETUP,
    FIGHTING,
    VICTORY,
    DEFEAT
}

/** Expanding fiery shockwave/fireball visual when powers explode a vehicle. */
data class CarExplosionFx(
    val x: Float,
    val y: Float,
    val z: Float,
    var life: Float,
    val maxLife: Float,
    val maxRadius: Float
)

/** Swirling black void cloud when an NPC vanishes upon touching Sentry's Void shadow. */
data class VoidDissolveFx(
    val x: Float,
    val y: Float,
    val z: Float,
    var life: Float,
    val maxLife: Float
)
