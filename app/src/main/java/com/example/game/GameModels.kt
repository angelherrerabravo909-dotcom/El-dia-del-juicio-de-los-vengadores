package com.example.game

enum class GamePhase {
    MENU,
    INTRO_VIDEO,
    PLAYING,
    FREE_ROAM,
    PAUSED,
    BOMB_CUTSCENE,
    VICTORY,
    DEFEAT
}

/** Named cutscene slots so future uploaded intros can be plugged right into exact fight moments */
enum class IntroSlot {
    WOLVERINE_INTRO,
    DEADPOOL_INTRO,
    MAGNETO_INTRO
}

enum class QualityPreset(val renderScale: Float, val maxParticles: Int, val maxDebris: Int, val label: String) {
    LOW(0.72f, 45, 22, "BAJO"),
    MEDIUM(0.85f, 80, 38, "MEDIO"),
    HIGH(1.0f, 125, 56, "ALTO");

    fun next(): QualityPreset = when (this) {
        LOW -> MEDIUM
        MEDIUM -> HIGH
        HIGH -> LOW
    }
}

enum class BossKind(val displayName: String) {
    WOLVERINE("WOLVERINE"),
    DEADPOOL("DEADPOOL")
}

data class GameHudState(
    val phase: GamePhase = GamePhase.MENU,
    val activeIntroSlot: IntroSlot = IntroSlot.WOLVERINE_INTRO,
    val health: Int = 120,
    val maxHealth: Int = 120,
    val score: Int = 0,
    val combo: Int = 0,
    val bossStage: Int = 1, // 1 = Wolverine, 2 = Deadpool, 3 = Magneto & Bomba Hexagonal
    val totalBosses: Int = 3,
    val activeBossName: String = "WOLVERINE",
    val activeBossHealth: Int = 130,
    val activeBossMaxHealth: Int = 130,
    val activeBossIsWolverine: Boolean = true,
    val activeBossActive: Boolean = false,
    val activeBossTelegraph: Boolean = false,
    val activeBossStunned: Boolean = false,
    val bombPhaseActive: Boolean = false,
    val bombSensorProximity: Float = 0f, // 0..1 glow as Spider-Man closes in
    val onAlternatePlanet: Boolean = false,
    val incursionProgress: Float = 0f,
    val elapsedSeconds: Int = 0,
    val fps: Int = 60,
    val speedKmh: Int = 0,
    val isSwinging: Boolean = false,
    val isAirborne: Boolean = false,
    val nearestTargetAngleDeg: Float = 0f,
    val nearestTargetDistM: Int = 0,
    val quality: QualityPreset = QualityPreset.MEDIUM,
    val muted: Boolean = false,
    val planetViewActive: Boolean = false,
    val zipCooldownFraction: Float = 0f,
    val eventBanner: String? = null
)

data class Building(
    val x: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val height: Float,
    val topTiltX: Float = 0f,
    val topTiltZ: Float = 0f,
    val style: Int = 0,
    val hasBrokenCap: Boolean = true,
    val hasAntenna: Boolean = false,
    val tintR: Float = 0.56f,
    val tintG: Float = 0.58f,
    val tintB: Float = 0.62f,
    val hasUpperTier: Boolean = false,
    val upperWidthFactor: Float = 0.62f,
    val upperDepthFactor: Float = 0.62f,
    val upperHeight: Float = 8f,
    val solidTop: Boolean = true
) {
    val halfW: Float get() = width * 0.5f
    val halfD: Float get() = depth * 0.5f
    val minX: Float get() = x - halfW
    val maxX: Float get() = x + halfW
    val minZ: Float get() = z - halfD
    val maxZ: Float get() = z + halfD
}

data class OverpassBridge(
    val x: Float,
    val y: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val thickness: Float
)

data class StreetProp(
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val yawDeg: Float,
    val tiltZ: Float,
    val kind: Int,
    val r: Float,
    val g: Float,
    val b: Float,
    val collides: Boolean = true
)

data class IncursionFissure(
    val x: Float,
    val z: Float,
    val length: Float,
    val width: Float,
    val yawDeg: Float
)

class SwingAnchor(
    val x: Float,
    val y: Float,
    val z: Float
)

class MagneticIronShard(
    val angleOffset: Float,
    val baseRadius: Float,
    val verticalOffset: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val speed: Float,
    val rotSpeed: Float,
    val phase: Float
)

class BossFighter(
    val kind: BossKind,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var yawDeg: Float = 0f,
    var health: Float = 120f,
    var maxHealth: Float = 120f,
    var active: Boolean = false,
    var defeated: Boolean = false,
    var hitFlash: Float = 0f,
    var stunTimer: Float = 0f,
    var attackTimer: Float = 1.6f,
    var telegraphTimer: Float = 0f,
    var lungeTimer: Float = 0f,
    var dashCooldown: Float = 2.6f,
    var attackSwingAnim: Float = 0f,
    var comboStep: Int = 0,
    var runCycle: Float = 0f,
    var bodyPitchDeg: Float = 0f,
    var leftArmPitch: Float = 0f,
    var leftArmRoll: Float = 0f,
    var rightArmPitch: Float = 0f,
    var rightArmRoll: Float = 0f,
    var leftLegPitch: Float = 0f,
    var rightLegPitch: Float = 0f,
    var leftKneePitch: Float = 0f,
    var rightKneePitch: Float = 0f,
    var strafeDir: Float = 1f,
    var strafeTimer: Float = 1.8f
)

class WebProjectile(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var life: Float = 0f,
    var active: Boolean = false,
    var isEnemy: Boolean = false
)

class Particle(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var r: Float = 1f,
    var g: Float = 1f,
    var b: Float = 1f,
    var size: Float = 0.35f,
    var life: Float = 0f,
    var maxLife: Float = 0.6f,
    var gravity: Float = 0f,
    var active: Boolean = false
)

class FloatingDebris(
    val x: Float,
    val baseY: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val speedY: Float,
    val rotSpeedX: Float,
    val rotSpeedY: Float,
    val phase: Float,
    val heightSpan: Float
)

data class PlayerRenderPose(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var yawDeg: Float = 0f,
    var bodyPitchDeg: Float = 0f,
    var bodyRollDeg: Float = 0f,
    var headPitchDeg: Float = 0f,
    var headYawDeg: Float = 0f,
    var runCycle: Float = 0f,
    var leftArmPitch: Float = 0f,
    var leftArmRoll: Float = 0f,
    var rightArmPitch: Float = 0f,
    var rightArmRoll: Float = 0f,
    var leftLegPitch: Float = 0f,
    var rightLegPitch: Float = 0f,
    var leftKneePitch: Float = 0f,
    var rightKneePitch: Float = 0f,
    var shadowY: Float = 0.04f,
    var shadowScale: Float = 1f,
    var isSwinging: Boolean = false,
    var swingAnchorX: Float = 0f,
    var swingAnchorY: Float = 0f,
    var swingAnchorZ: Float = 0f,
    var zipWebActive: Boolean = false,
    var zipTargetX: Float = 0f,
    var zipTargetY: Float = 0f,
    var zipTargetZ: Float = 0f,
    var previewAnchorValid: Boolean = false,
    var previewAnchorX: Float = 0f,
    var previewAnchorY: Float = 0f,
    var previewAnchorZ: Float = 0f,
    var hitFlash: Float = 0f,
    var punchTimer: Float = 0f,
    var punchComboStep: Int = 0
)
