package com.example.game

enum class GamePhase {
    MENU,
    WORLD_SELECT,
    INTRO_VIDEO,
    PLAYING,
    FREE_ROAM,
    PAUSED,
    BOMB_CUTSCENE,
    VICTORY,
    DEFEAT
}

/** Playable and upcoming multiverse worlds for Free Roam */
enum class WorldId(
    val title: String,
    val subtitle: String,
    val available: Boolean,
    val heroNote: String
) {
    EARTH_1127("Tierra-1127", "Tierra de Spider-Man", true, "Protagonista: Spider-Man"),
    EARTH_828("Tierra-828", "Tierra Fantástica • Torre Baxter", true, "Prueba: Deadpool"),
    EARTH_616("Tierra-616", "Tierra de los Vengadores", true, "Torre New Avengers"),
    EARTH_10005("Tierra-10005", "Tierra X-Men • Mansión X", true, "Mansión X • Centinelas"),
    BATTLEWORLD("Battleworld", "Mundo de Batalla • 41 Dominios", true, "Aislado del espacio")
}

/** Specific playable zone inside the active multiverse world */
enum class GameZone {
    EARTH_1127_CITY,
    EARTH_828_CITY,
    BAXTER_PENTHOUSE,
    BAXTER_GARAGE,
    LATVERIA_CITY,
    DOOM_CASTLE_INTERIOR,
    EARTH_616_CITY,
    AVENGERS_INTERIOR,
    EARTH_10005_MANSION,
    X_MANSION_INTERIOR,
    SENTINEL_ZONE,
    STEVE_HOUSE_INTERIOR,
    BIG_SHIP_INTERIOR,
    BATTLEWORLD_SURFACE,
    SPACE
}

/** Connected road segment aligned strictly with block footprints and traffic lanes */
data class RoadSegment(
    val x: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val alongX: Boolean
)

/** Raised curbed sidewalk pad framing each city block */
data class SidewalkPad(
    val x: Float,
    val z: Float,
    val w: Float,
    val d: Float
)

/** Full playable minifigure roster for the in-game Character Selector */
enum class PlayableCharacter(
    val displayName: String,
    val subtitle: String,
    val primaryColor: Long,
    val accentColor: Long,
    val skinLabels: List<String>,
    val isBigFig: Boolean = false
) {
    SPIDER_MAN("Spider-Man", "Tobey Maguire", 0xFFD91E2A, 0xFF1D4CA3, listOf("Clásico", "Traje Negro")),
    REED_RICHARDS("Reed Richards", "Mr. Fantástico", 0xFF1557B8, 0xFF6BC5FF, listOf("Clásico 4F", "Futuro")),
    SUE_STORM("Sue Storm", "Mujer Invisible", 0xFF1557B8, 0xFF9EE6FF, listOf("Clásico 4F", "Escudo")),
    JOHNNY_STORM("Johnny Storm", "Antorcha Humana", 0xFF1557B8, 0xFFFF9820, listOf("Clásico 4F", "En Llamas")),
    BEN_GRIMM("La Mole", "Ben Grimm", 0xFFEA761C, 0xFF1557B8, listOf("Clásico", "Roca Intensa"), isBigFig = true),
    DR_DOOM("Dr. Doom", "Victor Von Doom", 0xFF188C34, 0xFFD2D8DC, listOf("Clásico", "Infame")),
    WOLVERINE("Wolverine", "X-Men", 0xFFE8B916, 0xFF1B458B, listOf("Clásico", "X-Force")),
    DEADPOOL("Deadpool", "Mercenario", 0xFFBE181E, 0xFF1A1A20, listOf("Clásico", "X-Force")),
    MAGNETO("Magneto", "Hermandad", 0xFFBA1A24, 0xFF5A3296, listOf("Clásico", "Oscuro")),
    SENTRY("Sentry", "El Vacío", 0xFFF2C924, 0xFF1A2238, listOf("Sentry", "El Vacío")),
    THOR("Thor", "Dios del Trueno", 0xFF39A8E8, 0xFFD92626, listOf("Trueno", "Odín")),
    PROFESSOR_X("Dr. X", "Profesor X", 0xFFF2D422, 0xFF1F5D46, listOf("Silla Clásica", "Astral")),
    STEVE_ROGERS("Steve Rogers", "Digno • Mjolnir", 0xFF59687A, 0xFF4CC9FF, listOf("Nómada", "Mjolnir")),
    SAM_WILSON("Sam Wilson", "Capitán América", 0xFF1C62CC, 0xFFE02B2B, listOf("Clásico", "Vuelo")),
    RED_GUARDIAN("Guardián Rojo", "Super Soldado", 0xFF8C1C22, 0xFFD8B86A, listOf("Táctico", "Blindado")),
    SHANG_CHI("Shang-Chi", "Diez Anillos", 0xFFC21E22, 0xFFF2B624, listOf("Clásico", "Maestro")),
    NAMOR("Namor", "Rey de Talokan", 0xFF1D9FA8, 0xFFE8B42A, listOf("Talokan", "Clásico")),
    BEAST("Bestia", "X-Men • Hank", 0xFF1C529E, 0xFFF2D22E, listOf("Clásico", "Con Gafas"), isBigFig = true),
    ANT_MAN("Ant-Man", "Scott Lang", 0xFFCA1F25, 0xFF20242C, listOf("Clásico", "Gigante")),
    BUCKY("Bucky", "Soldado del Invierno", 0xFF222A38, 0xFFB8C4CE, listOf("Táctico", "Brazo Plata")),
    AVA_STARR("Ava Starr", "Fantasma", 0xFFDCE2E8, 0xFFE6282E, listOf("Sigilo", "Fase")),
    YELENA("Yelena", "Viuda Negra", 0xFF4F6138, 0xFFF0D46E, listOf("Táctico", "Blanco")),
    CYCLOPS("Cíclope", "X-Men • Rayo Óptico", 0xFF1C6EE0, 0xFFFFD828, listOf("Clásico 90s", "Óptico Máx.")),
    THANOS("Thanos", "Titán Loco • 6 Gemas", 0xFFD9B02E, 0xFF7B3CE0, listOf("Armadura Dorada", "Guantelete"), isBigFig = true),
    HULK("Hulk", "Fuerza Gamma • 100%", 0xFF7D9238, 0xFF5D2FA0, listOf("Clásico", "Gamma 100%"), isBigFig = true),
    RED_HULK("Red Hulk", "Furia Roja • 100%", 0xFFD6241E, 0xFF1C1C22, listOf("Clásico", "Calor 100%"), isBigFig = true),
    HULK_MAESTRO("Hulk Maestro", "Gamma Supremo • 100%", 0xFF5B8C4B, 0xFFD8AF32, listOf("Maestro", "Supremo 100%"), isBigFig = true),
    VENOM("Venom", "Simbionte Letal", 0xFF17181E, 0xFFEAF0F8, listOf("Clásico", "Letal"), isBigFig = true),
    LOKI("Loki", "Dios de las Historias • TVA", 0xFF19522E, 0xFFFFD84D, listOf("TVA Verde", "Dios Dorado")),
    GHOST_RIDER("Ghost Rider", "Espíritu de Venganza", 0xFF1A1B20, 0xFFFF7A18, listOf("Clásico", "Fuego Intenso")),
    MOON_KNIGHT("Moon Knight", "Puño de Khonshu", 0xFFF2F5F8, 0xFFD4AC3E, listOf("Clásico", "Lunar")),
    SPIDER_TOM("Spider-Man", "Tom Holland • Stark", 0xFFD61E1C, 0xFF163274, listOf("Homecoming", "Fuerza")),
    SPIDER_ANDREW("Spider-Man", "Andrew Garfield • TASM2", 0xFFC41A1E, 0xFF10244E, listOf("TASM2", "Ágil")),
    SPIDER_MILES("Miles Morales", "Spider-Man • Bio-Rayo", 0xFF16171C, 0xFFD62220, listOf("Clásico", "Venom")),
    DR_STRANGE("Dr. Strange", "Hechicero Supremo", 0xFF144286, 0xFFC82824, listOf("Clásico", "Supremo")),
    KANG("Kang", "El Conquistador • Cuántico", 0xFF16A638, 0xFFA82686, listOf("Clásico", "Cuántico")),
    NIGHTCRAWLER("Nightcrawler", "X-Men • Teletransporte", 0xFF166CCE, 0xFFD82424, listOf("X-Men", "Clásico")),
    MYSTIQUE("Mistic", "X-Men • Metamorfosis", 0xFF166CCA, 0xFFE86A1C, listOf("Base", "Camuflaje")),
    SHURI("Shuri", "Pantera Negra • Vibranium", 0xFF181920, 0xFFDAB648, listOf("Clásico", "Vibranium")),
    CUSTOM_GLB("GLB Propio", "Modelo 3D Importado", 0xFF14D4A0, 0xFFFFD84D, listOf("Personalizado"))
}

/** Selectable powers users can assign to any imported GLB character (3 slots) — covers EVERY hero power! */
enum class CustomPower(
    val displayName: String,
    val shortLabel: String,
    val colorHex: Long,
    val isHold: Boolean = false
) {
    SUPER_JUMP("Súper Salto", "SALTO+", 0xFF5CE1FF),
    FLIGHT("Volar", "VOLAR", 0xFF1ED6A0, isHold = true),
    SPEED_GLIDE("Planear con Alas", "PLANEAR", 0xFF388BFF, isHold = true),
    WEB_SWING("Telaraña / Balanceo", "BALAN", 0xFFE2E8F0, isHold = true),
    SUPER_PUNCH("Súper Golpe / Aplastar", "APLAST.", 0xFFFF8A33),
    SIZE_SHIFT("Encoger 1cm / Crecer 3m", "TAMAÑO", 0xFFE84CFF),
    OPTIC_BLAST("Rayo Óptico • Cíclope", "ÓPTICO", 0xFFFF2424),
    OPTIC_MEGA("Ráfaga Óptica Máx. • Cíclope", "LÁSER+", 0xFFFF4D2E),
    FIRE_BLAST("Fuego • Antorcha", "FUEGO", 0xFFFF6D28),
    FLAME_ON("En Llamas • Antorcha", "LLAMAS", 0xFFFF9028),
    LIGHTNING("Rayo Azul • Thor/Steve", "RAYO", 0xFF4CC9FF),
    ODIN_FORCE("Fuerza de Odín • Thor", "ODÍN", 0xFFFFD84D),
    INVIS_DOME("Invis. / Domo • Sue", "DOMO", 0xFF5CE1FF),
    MAGNETISM("Imán • Magneto", "IMÁN", 0xFFC06CFF),
    PSYCHIC("Psíquico • Profesor X", "PSÍQ.", 0xFFFFE066),
    SHIELD_THROW("Escudo Bumerán • Sam", "ESCUDO", 0xFFD92626),
    VOID_SHADOW("El Vacío • Sentry", "SOMBRA", 0xFF7D869A),
    TEN_RINGS("Diez Anillos • Shang-Chi", "10 ANIL.", 0xFFFFC928),
    TSUNAMI("Tsunami • Namor", "TSUNAMI", 0xFF1BB8E0),
    WATER_BLAST("Chorro de Agua • Namor", "AGUA", 0xFF38D4FF),
    DOOM_ENERGY("Energía Verde • Dr. Doom", "DOOM", 0xFF18D458),
    TRACER_GUNS("Disparo Táctico • Deadpool/Bucky", "DISPARO", 0xFFFFD24D),
    PHASE_SHIFT("Fase Cuántica • Fantasma", "FASE", 0xFFE6282E),
    RAPID_COMBO("Combo Relámpago • Yelena", "COMBO", 0xFFF0D46E),
    CLAW_DASH("Salto Bestial • Wolverine/Bestia", "GARRA", 0xFFE8B916),
    STRETCH_STRIKE("Golpe Elástico • Reed", "ELÁST.", 0xFF4CA8FF),
    GAMMA_100("Modo 100% • Hulk/Maestro", "100%", 0xFF42FF4C),
    RED_GAMMA_100("Modo 100% Rojo • Red Hulk", "100% R", 0xFFFF2F24),
    INFINITY_GAUNTLET("Guantelete • 6 Gemas", "GEMAS", 0xFF9C4DFF),
    TIME_REWIND("Gema del Tiempo • Retroceder", "TIEMPO", 0xFF18E674),
    SYMBIOTE_SPEED("Carrera Simbionte • Venom", "VELOC.", 0xFFE6ECF5)
}

data class CustomGlbProfile(
    val id: String,
    val name: String,
    val filePath: String,
    val powers: List<CustomPower>,
    val accentHex: Long = 0xFF14D4A0,
    val vertexCount: Int = 0,
    val baseScale: Float = 1.0f,
    val rigMode: String = "AUTO", // "AUTO" (skinned/auto-rig) or "PARTS" (rigid bone/part fallback)
    val mappedBones: Int = 0
)

data class SavedCharacterSelection(
    val characterName: String,
    val skinIndex: Int,
    val activeGlbId: String?
)

/** Named cutscene slots so future uploaded intros can be plugged right into exact fight moments */
enum class IntroSlot {
    WOLVERINE_INTRO,
    DEADPOOL_INTRO,
    MAGNETO_INTRO,
    BOMB_ENDING,
    CASTLE_DOOM_INTRO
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
    DEADPOOL("DEADPOOL"),
    THING("LA MOLE")
}

/** Selectable drivable street vehicles with detailed brick-built models & skins */
enum class VehicleKind(
    val displayName: String,
    val subtitle: String,
    val primaryColor: Long,
    val skinLabels: List<String>,
    val skinColors: List<Long>
) {
    CLASSIC_CAR(
        displayName = "Auto Clásico",
        subtitle = "Sedán retro con detalles",
        primaryColor = 0xFFDFC8EA,
        skinLabels = listOf("Lavanda", "Rojo Carmín", "Azul Noche", "Crema"),
        skinColors = listOf(0xFFDFC8EA, 0xFFC9343A, 0xFF2B5CA8, 0xFFE9E2CE)
    ),
    TURBO_BIKE(
        displayName = "Moto Turbo",
        subtitle = "Deportiva doble escape",
        primaryColor = 0xFFEE8624,
        skinLabels = listOf("Naranja", "Rojo Fuego", "Azul Turbo", "Verde Doom"),
        skinColors = listOf(0xFFEE8624, 0xFFD92B2B, 0xFF2488E6, 0xFF22A648)
    )
}

class TrafficCar(
    var x: Float,
    var y: Float,
    var z: Float,
    val axisX: Boolean, // true = drives along X axis, false = along Z axis
    val dir: Float,     // +1f or -1f
    val speed: Float,
    val limit: Float,
    val flying: Boolean,
    val r: Float,
    val g: Float,
    val b: Float,
    val width: Float = 2.4f,
    val height: Float = 1.45f,
    val length: Float = 4.9f,
    val bobPhase: Float = 0f,
    val baseY: Float = y,
    var grabbed: Boolean = false,
    var thrownVx: Float = 0f,
    var thrownVy: Float = 0f,
    var thrownVz: Float = 0f,
    var thrownTimer: Float = 0f,
    val vehicleKind: VehicleKind = VehicleKind.CLASSIC_CAR,
    var skinIndex: Int = 0,
    var yawOverrideDeg: Float? = null,
    var isPlayerParked: Boolean = false,
    var damage: Float = 0f,
    var exploded: Boolean = false,
    var respawnTimer: Float = 0f
)

data class GameHudState(
    val phase: GamePhase = GamePhase.MENU,
    val activeWorld: WorldId = WorldId.EARTH_1127,
    val activeZone: GameZone = GameZone.EARTH_1127_CITY,
    val inBaxterInterior: Boolean = false,
    val isPlayerDeadpool: Boolean = false,
    val selectedCharacter: PlayableCharacter = PlayableCharacter.SPIDER_MAN,
    val selectedSkinIndex: Int = 0,
    val characterSelectorOpen: Boolean = false,
    val travelPickerOpen: Boolean = false,
    val isFlyingFantasticar: Boolean = false,
    val missionAct: Int = 1,
    val storyStep: Int = 0,
    val missionObjective: String? = null,
    val doomIntroActive: Boolean = false,
    val victoryIsDoomAct: Boolean = false,
    val victoryIsAct3: Boolean = false,
    val victoryIsAct4: Boolean = false,
    val act4CutsceneActive: Boolean = false,
    val act4CutsceneText: String? = null,
    val dialogueActive: Boolean = false,
    val dialogueSpeaker: String? = null,
    val dialogueText: String? = null,
    val transitionAlpha: Float = 0f,
    val doorPrompt: String? = null,
    val promptActionAvailable: Boolean = false,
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
    val specialCooldownFraction: Float = 0f,
    val isFlameOn: Boolean = false,
    val isInvisible: Boolean = false,
    val forceShieldActive: Boolean = false,
    val hasGrabbedCar: Boolean = false,
    val isFlyingHero: Boolean = false,
    val isVoidForm: Boolean = false,
    val isOdinPower: Boolean = false,
    val isShieldOut: Boolean = false,
    val hasActiveDome: Boolean = false,
    val canSwing: Boolean = false,
    val regenActive: Boolean = false,
    val isInSpace: Boolean = false,
    val isPilotingRocket: Boolean = false,
    val rocketLaunching: Boolean = false,
    val canExitFantasticar: Boolean = false,
    val spacePlanetDistances: List<SpaceMarker> = emptyList(),
    val eventBanner: String? = null,
    val customGlbProfiles: List<CustomGlbProfile> = emptyList(),
    val activeGlbId: String? = null,
    val customSizeMode: Int = 0, // -1 = tiny (~1cm), 0 = normal, +1 = giant (+3m)
    val customPowers: List<CustomPower> = listOf(CustomPower.SUPER_JUMP, CustomPower.FLIGHT, CustomPower.SUPER_PUNCH),
    val travelPickerMode: Int = 0, // 0 = Baxter/Latveria, 1 = X-Mansion/Sentinel Zone
    val vehicleSelectorOpen: Boolean = false,
    val selectedVehicleKind: VehicleKind = VehicleKind.CLASSIC_CAR,
    val selectedVehicleSkin: Int = 0,
    val isDrivingVehicle: Boolean = false,
    val canExitVehicle: Boolean = false,
    val isTsunamiActive: Boolean = false,
    val spaceGuideTargetEarth616: Boolean = false,
    val guideArrowAngleDeg: Float = 0f,
    val guideArrowDistM: Int = 0,
    val showGuideArrow: Boolean = false,
    val isSwimming: Boolean = false,
    val battleworldDomain: String? = null,
    val cyclopsBeamActive: Boolean = false,
    val isHulk100: Boolean = false,
    val selectedInfinityStone: Int = 0,
    val isVenomSpeedBoost: Boolean = false,
    val isLokiGolden: Boolean = false,
    val isStrangeSupreme: Boolean = false,
    val isStrangeShield: Boolean = false,
    val isSpiderBoost: Boolean = false,
    val isShuriSurge: Boolean = false,
    val mystiqueDisguise: PlayableCharacter? = null,
    val showPortalMenu: Boolean = false,
    val showMystiqueMenu: Boolean = false,
    val hasActivePortal: Boolean = false,
    // Battle Mode & Target Lock-On state
    val battleState: BattleMatchState = BattleMatchState.NONE,
    val battleSetupStep: BattleSetupStep = BattleSetupStep.SELECT_PLAYER,
    val battlePlayerChar: PlayableCharacter = PlayableCharacter.SPIDER_MAN,
    val battlePlayerSkin: Int = 0,
    val battleOpponentPool: List<PlayableCharacter> = listOf(PlayableCharacter.DR_DOOM),
    val battleOpponentCount: Int = 1,
    val battleWorld: WorldId = WorldId.EARTH_616,
    val battleAliveCount: Int = 0,
    val battleTotalCount: Int = 0,
    val hasLockOnTarget: Boolean = false,
    val lockTargetName: String? = null,
    val lockTargetHp: Float = 0f,
    val lockTargetMaxHp: Float = 100f,
    val activeCitizenCount: Int = 0
)

data class PortalInstance(
    var x: Float,
    var y: Float,
    var z: Float,
    var yawDeg: Float,
    var isTvaYellow: Boolean,
    var life: Float = 24f
)

data class FireTrailPatch(
    var x: Float,
    var y: Float,
    var z: Float,
    var life: Float = 3.2f,
    var maxLife: Float = 3.2f,
    var scale: Float = 1.0f
)

data class FireTornado(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vz: Float,
    var life: Float = 5.5f,
    var radius: Float = 7.5f
)

data class GroundCrackPatch(
    var x: Float,
    var y: Float,
    var z: Float,
    var radius: Float,
    var yawDeg: Float,
    var isRed: Boolean,
    var life: Float,
    val maxLife: Float
)

data class TimeRewindSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float
)

data class VoidShadowPatch(
    var x: Float,
    var y: Float,
    var z: Float,
    var radius: Float,
    var life: Float,
    val maxLife: Float
)

data class LightningStrike(
    var x: Float,
    var y: Float,
    var z: Float,
    var isGold: Boolean,
    var life: Float,
    val maxLife: Float
)

data class ForceDome(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var radius: Float = 6.8f,
    var life: Float = 0f,
    var maxLife: Float = 5.5f
)

data class ShieldBoomerang(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var spinDeg: Float = 0f,
    var returning: Boolean = false,
    var life: Float = 0f
)

data class TsunamiWave(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var dirX: Float = 0f,
    var dirZ: Float = 1f,
    var speed: Float = 26f,
    var width: Float = 13f,
    var height: Float = 5.0f,
    var life: Float = 0f,
    var maxLife: Float = 1.9f,
    var hitBoss: Boolean = false
)

data class SpaceMarker(
    val label: String,
    val distM: Int,
    val angleDeg: Float,
    val colorHex: Long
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
    var bodyRollDeg: Float = 0f,
    var headBobY: Float = 0f,
    var squashY: Float = 1f,
    var squashVelY: Float = 0f,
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
    var isEnemy: Boolean = false,
    var kind: Int = 0 // 0=web, 1=fire, 2=bullet, 3=force, 4=magnetic, 5=doomEnergy, 6=voidShadow, 7=lightningBlue, 8=lightningGold, 9=psychic, 10=tenRing, 11=waterBlast, 12=opticBeam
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
    var punchComboStep: Int = 0,
    var squashY: Float = 1f,
    var headBobY: Float = 0f
)
