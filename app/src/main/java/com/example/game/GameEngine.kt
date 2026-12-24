package com.example.game

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Fixed-timestep 3D simulation for "Solo quise salvar los dos planetas":
 * - Plays modular intro video before Wolverine fight (and ready for future Deadpool/Magneto intros!)
 * - Phase 1: Wolverine (melee claws & berserker lunge)
 * - Phase 2: Deadpool (pure agile hand-to-hand combat & katana strikes — NO guns!)
 * - Phase 3: Magneto hovering statically near the SOLID WALKABLE colliding Earth amidst floating iron,
 *   guarding the Hexagonal Bomb whose proximity sensor triggers the cliffhanger cut-to-black victory!
 */
class GameEngine(private val audio: GameAudio) {

    private val _hudState = MutableStateFlow(GameHudState())
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    @Volatile var phase: GamePhase = GamePhase.MENU
    @Volatile var activeWorld: WorldId = WorldId.EARTH_1127
    @Volatile var activeZone: GameZone = GameZone.EARTH_1127_CITY
    @Volatile var inBaxterInterior: Boolean = false
    @Volatile var selectedCharacter: PlayableCharacter = PlayableCharacter.SPIDER_MAN
    @Volatile var selectedSkinIndex: Int = 0
    @Volatile var characterSelectorOpen: Boolean = false
    @Volatile var travelPickerOpen: Boolean = false
    @Volatile var isFlyingFantasticar: Boolean = false
    @Volatile var isPilotingRocket: Boolean = false
    @Volatile var rocketLaunching: Boolean = false
    @Volatile var parkedFantasticarX: Float = SpaceLayout.PARKED_FANTASTICAR_X
    @Volatile var parkedFantasticarZ: Float = SpaceLayout.PARKED_FANTASTICAR_Z
    @Volatile var missionAct: Int = 1
    @Volatile var storyStep: Int = 0 // Act 3 sequential sub-steps 1..6
    @Volatile var victoryIsDoomAct: Boolean = false
    @Volatile var victoryIsAct3: Boolean = false
    @Volatile var victoryIsAct4: Boolean = false
    @Volatile var act4CutsceneActive: Boolean = false
    private var act4CutsceneTimer: Float = 0f
    private var transitionStartAct4Cutscene: Boolean = false
    private var transitionStartAct4Victory: Boolean = false
    private var avaPhaseTimer: Float = 0f
    @Volatile var cyclopsBeamTimer: Float = 0f
    @Volatile var cyclopsBeamDirX: Float = 0f
    @Volatile var cyclopsBeamDirZ: Float = 1f
    @Volatile var doomIntroActive: Boolean = false
    @Volatile var dialogueActive: Boolean = false
    @Volatile var dialogueSpeaker: String? = null
    @Volatile var dialogueText: String? = null
    private var dialogueIndex: Int = 0
    private var farewellDone: Boolean = false
    @Volatile var reedAllyX: Float = -2.4f
    @Volatile var reedAllyY: Float = 0f
    @Volatile var reedAllyZ: Float = -8.5f
    @Volatile var reedAllyYaw: Float = 90f
    @Volatile var reedAllyWalkPhase: Float = 0f
    @Volatile var reedAllyActive: Boolean = false
    @Volatile var transitionAlpha: Float = 0f
    @Volatile var doorPrompt: String? = null
    @Volatile var promptActionAvailable: Boolean = false
    @Volatile var activeIntroSlot: IntroSlot = IntroSlot.WOLVERINE_INTRO
    @Volatile var quality: QualityPreset = QualityPreset.MEDIUM

    val isPlayerDeadpool: Boolean get() = selectedCharacter == PlayableCharacter.DEADPOOL
    @Volatile var travelPickerMode: Int = 0 // 0=Baxter/Latveria, 1=X-Mansion/Sentinel Zone
    @Volatile var customGlbProfiles: List<CustomGlbProfile> = emptyList()
        private set
    @Volatile var activeGlbId: String? = null
    @Volatile var activeGlbFilePath: String? = null
    @Volatile var pendingGlbLoadPath: String? = null
    @Volatile var customPowers: List<CustomPower> = listOf(CustomPower.SUPER_JUMP, CustomPower.FLIGHT, CustomPower.SUPER_PUNCH)
    @Volatile var customSizeMode: Int = 0 // -1=tiny (~1cm), 0=normal, +1=giant (+3m)
    @Volatile var customScaleCurrent: Float = 1.0f
    @Volatile var customGlbBaseScale: Float = 1.0f
    @Volatile var customGlbRigMode: String = "AUTO"
    private val pendingGlbEvictPaths = ConcurrentLinkedQueue<String>()
    @Volatile private var appContext: Context? = null
    @Volatile private var userChangedCharacterManually: Boolean = false
    private var transitionState = 0 // 0=none, 1=fadeOut, 2=hold, 3=fadeIn
    private var transitionHoldTimer = 0f
    private var transitionTargetZone: GameZone = GameZone.EARTH_1127_CITY
    private var transitionTargetFly: Boolean = false
    private var transitionTargetBanner: String? = null
    private var transitionFromSpace: Boolean = false
    private var transitionEnterRocket: Boolean = false
    private var rocketLaunchTimer: Float = 0f
    private var spaceOriginWorld: WorldId = WorldId.EARTH_1127
    private var doorCooldown = 0f
    @Volatile var vehicleSelectorOpen: Boolean = false
    @Volatile var selectedVehicleKind: VehicleKind = VehicleKind.CLASSIC_CAR
    @Volatile var selectedVehicleSkin: Int = 0
    @Volatile var isDrivingVehicle: Boolean = false
    @Volatile var drivingVehicleKind: VehicleKind = VehicleKind.CLASSIC_CAR
    @Volatile var drivingVehicleSkin: Int = 0
    @Volatile var drivingSpeed: Float = 0f
    @Volatile var drivingSteerTilt: Float = 0f
    @Volatile var wheelSpinDeg: Float = 0f
    @Volatile var parkedVehicle: TrafficCar? = null
    @Volatile var parkedVehicleZone: GameZone? = null
    private var activeDrivenTrafficCar: TrafficCar? = null
    private var nearbyVehicleToMount: TrafficCar? = null
    private var promptTargetAction: Int = 0 // 0=none, 1=boardGarageCar, 2=toPenthouse, 3=toGarage, 4=toExterior, 5=toDoomInterior, 6=toLatveria, 7=launchRocket, 8=boardOutsideFantasticar, 9=toAvengersInt, 10=toEarth616, 11=toXMansionInt, 12=toXMansionExt, 13=toSentinelZone, 14=mountVehicle, 15=completeDoomLab, 16=toSteveHouse, 17=toEarth828FromSteve, 18=takeoffAct3Space

    val trafficCars: ArrayList<TrafficCar> = ArrayList<TrafficCar>(Earth828Layout.baseTraffic.size).apply {
        for ((idx, c) in Earth828Layout.baseTraffic.withIndex()) {
            val isBike = !c.flying && (idx % 3 == 1)
            add(
                TrafficCar(
                    c.x, c.y, c.z, c.axisX, c.dir, c.speed, c.limit, c.flying,
                    c.r, c.g, c.b,
                    width = if (isBike) 1.35f else c.width,
                    height = if (isBike) 1.55f else c.height,
                    length = if (isBike) 3.45f else c.length,
                    bobPhase = c.bobPhase,
                    vehicleKind = if (isBike) VehicleKind.TURBO_BIKE else VehicleKind.CLASSIC_CAR,
                    skinIndex = idx % 4
                )
            )
        }
    }

    val trafficCars616: ArrayList<TrafficCar> = ArrayList<TrafficCar>(Earth616Layout.baseTraffic.size).apply {
        for ((idx, c) in Earth616Layout.baseTraffic.withIndex()) {
            val isBike = !c.flying && (idx % 3 == 1)
            add(
                TrafficCar(
                    c.x, c.y, c.z, c.axisX, c.dir, c.speed, c.limit, c.flying,
                    c.r, c.g, c.b,
                    width = if (isBike) 1.35f else c.width,
                    height = if (isBike) 1.55f else c.height,
                    length = if (isBike) 3.45f else c.length,
                    bobPhase = c.bobPhase,
                    vehicleKind = if (isBike) VehicleKind.TURBO_BIKE else VehicleKind.CLASSIC_CAR,
                    skinIndex = idx % 4
                )
            )
        }
    }

    private fun activeTrafficCars(): ArrayList<TrafficCar> =
        if (activeZone == GameZone.EARTH_616_CITY) trafficCars616 else trafficCars

    // Thread-safe input from Compose UI
    @Volatile var inputMoveX: Float = 0f
    @Volatile var inputMoveY: Float = 0f
    @Volatile var swingHeld: Boolean = false
    @Volatile var planetViewActive: Boolean = false
    @Volatile private var pendingJump: Boolean = false
    @Volatile private var pendingWebShot: Boolean = false
    @Volatile private var pendingPunch: Boolean = false
    @Volatile private var pendingZip: Boolean = false
    @Volatile private var pendingSpecial: Boolean = false
    @Volatile private var camDeltaYaw: Float = 0f
    @Volatile private var camDeltaPitch: Float = 0f

    // Player physics state
    var playerX = 0f
    var playerY = 0f
    var playerZ = 18f
    var velX = 0f
    var velY = 0f
    var velZ = 0f
    var playerYaw = 180f
    var grounded = true
    var onAlternatePlanet = false
    var jumpsLeft = 2
    var hitFlash = 0f
    var hurtInvuln = 0f
    var flipTimer = 0f
    var landingCrouch = 0f
    var zipCooldown = 0f
    var zipVisualTimer = 0f
    var webCooldown = 0f
    var punchCooldown = 0f
    var punchTimer = 0f
    var punchComboStep = 0
    var punchComboReset = 0f
    var runCycle = 0f
    private var squashY = 1f
    private var squashVelY = 0f
    private var headBobY = 0f

    // Character-specific unique power states
    var isFlameOn = false
    var isInvisible = false
    var forceShieldTimer = 0f
    var grabbedCarIndex = -1
    var specialCooldown = 0f
    var isVoidForm = false
    var isOdinPower = false
    @Volatile var isHulk100 = false
    @Volatile var selectedInfinityStone = 0 // 0=Power, 1=Space, 2=Reality, 3=Soul, 4=Time, 5=Mind
    @Volatile var isVenomSpeedBoost = false
    @Volatile var isLokiGolden = false
    @Volatile var isStrangeSupreme = false
    @Volatile var isStrangeShield = false
    @Volatile var isSpiderBoost = false
    @Volatile var isShuriSurge = false
    @Volatile var mystiqueDisguise: PlayableCharacter? = null
    @Volatile var showPortalMenu = false
    @Volatile var showMystiqueMenu = false
    @Volatile var activePortal: PortalInstance? = null
    val fireTrailPatches = ArrayList<FireTrailPatch>(48)
    val fireTornadoes = ArrayList<FireTornado>(6)
    private var ghostFireTrailAccum = 0f
    private var swingReleaseCooldown = 0f
    private var swingDuration = 0f
    private var portalIgnoreTimer = 0f
    val groundCrackPatches = ArrayList<GroundCrackPatch>(48)
    private var groundCrackAccum = 0f
    private val timeHistory = ArrayList<TimeRewindSample>(28)
    private var timeSampleAccum = 0f
    val voidTrailPatches = ArrayList<VoidShadowPatch>(40)
    val lightningStrikes = ArrayList<LightningStrike>(12)
    val forceDome = ForceDome()
    val shieldBoomerang = ShieldBoomerang()
    val tsunamiWave = TsunamiWave()
    private var tsunamiSprayAccum = 0f
    private var voidTrailAccum = 0f
    private var timeSinceHurt = 99f
    private var regenAccum = 0f
    private var flameTrailAccum = 0f
    private var regenActiveNow = false

    fun effectiveChar(): PlayableCharacter =
        if (selectedCharacter == PlayableCharacter.MYSTIQUE && mystiqueDisguise != null) mystiqueDisguise!! else selectedCharacter

    private fun isSpiderHero(c: PlayableCharacter): Boolean =
        c == PlayableCharacter.SPIDER_MAN ||
            c == PlayableCharacter.SPIDER_TOM ||
            c == PlayableCharacter.SPIDER_ANDREW ||
            c == PlayableCharacter.SPIDER_MILES

    // Web-swing pendulum state
    var isSwinging = false
    var swingAnchorX = 0f
    var swingAnchorY = 0f
    var swingAnchorZ = 0f
    var swingRopeLen = 14f
    var zipTargetX = 0f
    var zipTargetY = 0f
    var zipTargetZ = 0f

    // Candidate preview anchor
    var previewAnchorValid = false
    var previewAnchorX = 0f
    var previewAnchorY = 0f
    var previewAnchorZ = 0f

    // Camera state
    var camYaw = 180f
    var camPitch = 14f
    var camPosX = 0f
    var camPosY = 4.5f
    var camPosZ = 25f
    var camTargetX = 0f
    var camTargetY = 2.0f
    var camTargetZ = 12f
    var camFov = 58f
    var camShake = 0f

    // Sequential phases: 1) Wolverine, 2) Deadpool (hand-to-hand!), 3) Magneto + Hexagonal Bomb, Act 4) La Mole
    val wolverine = BossFighter(kind = BossKind.WOLVERINE, maxHealth = 130f, health = 130f)
    val deadpool = BossFighter(kind = BossKind.DEADPOOL, maxHealth = 150f, health = 150f)
    val thingBoss = BossFighter(kind = BossKind.THING, maxHealth = 150f, health = 150f)
    var bossStage = 1 // 1 = Wolverine, 2 = Deadpool, 3 = Magneto / Bomb
    var bombPhaseActive = false
    var bombSensorProximity = 0f
    var bombX = WorldLayout.BOMB_X
    var bombY = WorldLayout.BOMB_Y
    var bombZ = WorldLayout.BOMB_Z
    var bombRiseProgress = 0f
    private var bossTransitionTimer = 0f
    private var deadpoolEntered = false

    val projectiles = Array(20) { WebProjectile() }
    val particles = Array(130) { Particle() }

    // Mission & progression
    var timeSeconds = 0f
    var missionTime = 0f
    var incursionProgress = 0.24f
    var health = 120
    val maxHealth = 120
    var score = 0
    var combo = 0
    var comboTimer = 0f
    var eventBanner: String? = null
    var eventBannerTimer = 0f
    private var hudEmitAccum = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    var currentFps = 60
    @Volatile var isSwimming = false
    private var swimSplashAccum = 0f
    private var swimCycle = 0f
    var currentBattleworldDomain: String? = null

    val pose = PlayerRenderPose()
    private val rng = Random(42)
    private var prevSwingHeld = false

    // --- BATTLE MODE, CITIZEN NPCs, LOCK-ON & EXPLOSIONS ---
    val citizens = ArrayList<CitizenNpc>(36)
    val battleFighters = ArrayList<BattleFighter>(8)
    val carExplosions = ArrayList<CarExplosionFx>(12)
    val voidDissolves = ArrayList<VoidDissolveFx>(20)
    @Volatile var battleState: BattleMatchState = BattleMatchState.NONE
        private set
    @Volatile var battleSetupStep: BattleSetupStep = BattleSetupStep.SELECT_PLAYER
        private set
    @Volatile var battlePlayerChar: PlayableCharacter = PlayableCharacter.SPIDER_MAN
        private set
    @Volatile var battlePlayerSkin: Int = 0
        private set
    @Volatile var battleOpponentPool: List<PlayableCharacter> = listOf(PlayableCharacter.DR_DOOM)
        private set
    @Volatile var battleOpponentCount: Int = 1
        private set
    @Volatile var battleWorld: WorldId = WorldId.EARTH_616
        private set
    @Volatile var lockOnKind: Int = 0 // 0=none, 1=boss, 2=battleFighter, 3=citizen
    @Volatile var lockOnId: Int = -1
    private var battlePrevWorld: WorldId = WorldId.EARTH_1127
    private var battlePrevZone: GameZone = GameZone.EARTH_1127_CITY
    private var battlePrevChar: PlayableCharacter = PlayableCharacter.SPIDER_MAN
    private var battlePrevSkin: Int = 0
    private var battleShowcaseAngle = 180f
    private var nextCitizenId = 1
    private var nextBattleFighterId = 1
    private var citizensZoneSpawned: GameZone? = null
    private var lastPlayMode: GamePhase = GamePhase.PLAYING

    init {
        resetWorld(GamePhase.MENU)
    }

    fun activeBoss(): BossFighter? = when {
        phase == GamePhase.FREE_ROAM -> null
        thingBoss.active && activeZone == GameZone.BIG_SHIP_INTERIOR -> thingBoss
        wolverine.active -> wolverine
        deadpool.active -> deadpool
        else -> null
    }

    /** Starts mission on Earth-1127 by playing the Wolverine intro video first! */
    fun startMission() {
        activeWorld = WorldId.EARTH_1127
        activeZone = GameZone.EARTH_1127_CITY
        inBaxterInterior = false
        selectedCharacter = PlayableCharacter.SPIDER_MAN
        selectedSkinIndex = 0
        missionAct = 1
        storyStep = 0
        victoryIsDoomAct = false
        victoryIsAct3 = false
        victoryIsAct4 = false
        act4CutsceneActive = false
        act4CutsceneTimer = 0f
        transitionStartAct4Cutscene = false
        transitionStartAct4Victory = false
        dialogueActive = false; dialogueSpeaker = null; dialogueText = null; dialogueIndex = 0
        farewellDone = false
        reedAllyActive = false
        travelPickerMode = 0
        isFlyingFantasticar = false
        doomIntroActive = false
        characterSelectorOpen = false
        travelPickerOpen = false
        resetWorld(GamePhase.INTRO_VIDEO)
        activeIntroSlot = IntroSlot.WOLVERINE_INTRO
        lastPlayMode = GamePhase.PLAYING
        emitHud()
    }

    /** Called by VideoCutsceneOverlay when the intro finishes or user taps Saltar */
    fun onIntroFinished() {
        if (phase != GamePhase.INTRO_VIDEO) return
        when (activeIntroSlot) {
            IntroSlot.WOLVERINE_INTRO -> {
                phase = GamePhase.PLAYING
                wolverine.active = true
                showBanner("«SOLO QUISE SALVAR LOS DOS PLANETAS» — ¡WOLVERINE!", 3.8f)
            }
            IntroSlot.DEADPOOL_INTRO -> {
                phase = GamePhase.PLAYING
                deadpool.active = true
            }
            IntroSlot.MAGNETO_INTRO -> {
                phase = GamePhase.PLAYING
            }
            IntroSlot.BOMB_ENDING -> {
                startMissionAct2BaxterGarage()
            }
            IntroSlot.CASTLE_DOOM_INTRO -> {
                doomIntroActive = false
                phase = GamePhase.PLAYING
                activeWorld = WorldId.EARTH_828
                activeZone = GameZone.DOOM_CASTLE_INTERIOR
                inBaxterInterior = false
                isFlyingFantasticar = false
                playerX = LatveriaLayout.DOOM_INT_SPAWN_X
                playerY = 0f
                playerZ = LatveriaLayout.DOOM_INT_SPAWN_Z
                playerYaw = 180f; camYaw = 180f; camPitch = 8f
                velX = 0f; velY = 0f; velZ = 0f
                doorCooldown = 1.6f
                updateCameraInstant()
                updatePose(0.016f)
                showBanner("ACÉRCATE AL TRONO DE DR. DOOM", 4.2f)
            }
        }
        emitHud()
    }

    /** Called when Spider-Man's post-sensor bomb cutscene completes -> launches Mission Act 2 (Reed & Sue in Baxter Garage!) */
    fun onBombCutsceneFinished() {
        if (phase != GamePhase.BOMB_CUTSCENE) return
        startMissionAct2BaxterGarage()
    }

    private fun startMissionAct2BaxterGarage() {
        missionAct = 2
        storyStep = 0
        victoryIsDoomAct = false
        victoryIsAct3 = false
        dialogueActive = false; dialogueSpeaker = null; dialogueText = null; dialogueIndex = 0
        farewellDone = false
        reedAllyActive = false
        travelPickerMode = 0
        activeWorld = WorldId.EARTH_828
        activeZone = GameZone.BAXTER_GARAGE
        inBaxterInterior = false
        selectedCharacter = PlayableCharacter.REED_RICHARDS
        selectedSkinIndex = 0
        isFlyingFantasticar = false
        characterSelectorOpen = false
        travelPickerOpen = false
        doomIntroActive = false
        bombPhaseActive = false
        phase = GamePhase.PLAYING
        lastPlayMode = GamePhase.PLAYING
        playerX = LatveriaLayout.GARAGE_SPAWN_X
        playerY = 0f
        playerZ = LatveriaLayout.GARAGE_SPAWN_Z
        playerYaw = 128f; camYaw = 128f; camPitch = 10f
        velX = 0f; velY = 0f; velZ = 0f
        grounded = true
        isSwinging = false; swingHeld = false; prevSwingHeld = false
        doorCooldown = 1.2f
        transitionAlpha = 0f; transitionState = 0
        updateCameraInstant()
        updatePose(0.016f)
        showBanner("REED Y SUE: SÚBETE AL FANTASTICAR PARA IR A LATVERIA", 4.6f)
        emitHud()
    }

    /** Act 3 Step 1: Doctor Doom becomes playable protagonist with Reed Richards AI ally inside Castle Doom */
    private fun beginAct3Step1DoomLab() {
        missionAct = 3
        storyStep = 1
        victoryIsDoomAct = false
        victoryIsAct3 = false
        dialogueActive = false; dialogueSpeaker = null; dialogueText = null; dialogueIndex = 0
        farewellDone = false
        travelPickerMode = 0
        selectedCharacter = PlayableCharacter.DR_DOOM
        selectedSkinIndex = 0
        reedAllyActive = true
        reedAllyX = 2.6f; reedAllyY = 0f; reedAllyZ = -2.2f; reedAllyYaw = 90f
        isFlyingFantasticar = false
        startZoneTransition(
            target = GameZone.DOOM_CASTLE_INTERIOR,
            fly = false,
            banner = "ACTO 3 • VE CON REED RICHARDS AL LABORATORIO"
        )
    }

    /** Advances Peggy Carter's farewell dialogue inside Steve Rogers' house */
    fun advanceDialogue() {
        if (!dialogueActive) return
        dialogueIndex++
        when (dialogueIndex) {
            1 -> {
                dialogueSpeaker = "STEVE ROGERS"
                dialogueText = "Volveré por ti, Peggy. El equipo me necesita allá afuera."
            }
            2 -> {
                dialogueSpeaker = "PEGGY CARTER"
                dialogueText = "Cuídate, Steve. Siempre te voy a esperar aquí."
            }
            else -> {
                dialogueActive = false
                dialogueSpeaker = null
                dialogueText = null
                farewellDone = true
                if (missionAct == 3 && storyStep == 5) {
                    storyStep = 6
                    selectedCharacter = PlayableCharacter.REED_RICHARDS
                    selectedSkinIndex = 0
                    parkedFantasticarX = 0f
                    parkedFantasticarZ = -24.5f
                    startZoneTransition(
                        target = GameZone.EARTH_828_CITY,
                        fly = false,
                        banner = "REÚNE A LOS 6 HÉROES EN LA NAVE PARA DESPEGAR"
                    )
                }
            }
        }
        emitHud()
    }

    /** Opens the multiverse "Elige tu mundo" screen when user taps MODO LIBRE */
    fun openWorldSelect() {
        characterSelectorOpen = false
        travelPickerOpen = false
        phase = GamePhase.WORLD_SELECT
        emitHud()
    }

    fun selectFreeRoamWorld(world: WorldId) {
        if (!world.available) return
        activeWorld = world
        activeZone = when (world) {
            WorldId.EARTH_828 -> GameZone.EARTH_828_CITY
            WorldId.EARTH_616 -> GameZone.EARTH_616_CITY
            WorldId.EARTH_10005 -> GameZone.EARTH_10005_MANSION
            WorldId.BATTLEWORLD -> GameZone.BATTLEWORLD_SURFACE
            else -> GameZone.EARTH_1127_CITY
        }
        inBaxterInterior = false
        isFlyingFantasticar = false
        isPilotingRocket = false
        rocketLaunching = false
        parkedFantasticarX = SpaceLayout.PARKED_FANTASTICAR_X
        parkedFantasticarZ = SpaceLayout.PARKED_FANTASTICAR_Z
        doomIntroActive = false
        characterSelectorOpen = false
        travelPickerOpen = false
        travelPickerMode = if (world == WorldId.EARTH_10005) 1 else 0
        storyStep = 0
        dialogueActive = false; dialogueSpeaker = null; dialogueText = null; dialogueIndex = 0
        farewellDone = false
        reedAllyActive = false
        selectedCharacter = when (world) {
            WorldId.EARTH_828 -> PlayableCharacter.DEADPOOL
            WorldId.EARTH_10005 -> PlayableCharacter.WOLVERINE
            WorldId.BATTLEWORLD -> PlayableCharacter.DR_DOOM
            else -> PlayableCharacter.SPIDER_MAN
        }
        selectedSkinIndex = 0
        resetWorld(GamePhase.FREE_ROAM)
        when (world) {
            WorldId.EARTH_1127 -> showBanner("TIERRA-1127 — SUBE AL COHETE O AL CIELO PARA IR AL ESPACIO", 3.8f)
            WorldId.EARTH_828 -> showBanner("TIERRA-828 — TORRE BAXTER, FANTASTICAR Y COHETE DISPONIBLES", 4.2f)
            WorldId.EARTH_616 -> showBanner("TIERRA-616 — TORRE NEW AVENGERS • ENTRA POR LA PUERTA PRINCIPAL", 4.2f)
            WorldId.EARTH_10005 -> showBanner("TIERRA-10005 — MANSIÓN X • VE AL BORDE PARA LA ZONA DE LOS CENTINELAS", 4.5f)
            WorldId.BATTLEWORLD -> showBanner("BATTLEWORLD — 41 DOMINIOS • MUNDO ABIERTO AISLADO DEL ESPACIO", 4.8f)
        }
    }

    fun startFreeRoam() {
        openWorldSelect()
    }

    fun returnToMenu() {
        activeWorld = WorldId.EARTH_1127
        activeZone = GameZone.EARTH_1127_CITY
        inBaxterInterior = false
        isFlyingFantasticar = false
        isPilotingRocket = false
        rocketLaunching = false
        characterSelectorOpen = false
        vehicleSelectorOpen = false
        isDrivingVehicle = false
        drivingSpeed = 0f
        drivingSteerTilt = 0f
        parkedVehicle = null
        parkedVehicleZone = null
        activeDrivenTrafficCar?.isPlayerParked = false
        activeDrivenTrafficCar = null
        nearbyVehicleToMount = null
        travelPickerOpen = false
        travelPickerMode = 0
        doomIntroActive = false
        dialogueActive = false; dialogueSpeaker = null; dialogueText = null; dialogueIndex = 0
        farewellDone = false
        reedAllyActive = false
        selectedCharacter = PlayableCharacter.SPIDER_MAN
        selectedSkinIndex = 0
        missionAct = 1
        storyStep = 0
        victoryIsDoomAct = false
        victoryIsAct3 = false
        victoryIsAct4 = false
        act4CutsceneActive = false
        act4CutsceneTimer = 0f
        transitionStartAct4Cutscene = false
        transitionStartAct4Victory = false
        avaPhaseTimer = 0f
        battleState = BattleMatchState.NONE
        battleFighters.clear()
        citizens.clear()
        citizensZoneSpawned = null
        carExplosions.clear()
        voidDissolves.clear()
        lockOnKind = 0; lockOnId = -1
        resetWorld(GamePhase.MENU)
    }

    // --- IN-GAME CHARACTER SELECTOR ---
    fun openCharacterSelector() {
        if (phase != GamePhase.PLAYING && phase != GamePhase.FREE_ROAM) return
        vehicleSelectorOpen = false
        characterSelectorOpen = true
        emitHud()
    }

    fun closeCharacterSelector() {
        characterSelectorOpen = false
        emitHud()
    }

    // --- IN-GAME VEHICLE SELECTOR & DRIVING ---
    fun openVehicleSelector() {
        if (phase != GamePhase.PLAYING && phase != GamePhase.FREE_ROAM) return
        characterSelectorOpen = false
        vehicleSelectorOpen = true
        emitHud()
    }

    fun closeVehicleSelector() {
        vehicleSelectorOpen = false
        emitHud()
    }

    fun selectAndSpawnVehicle(kind: VehicleKind, skinIndex: Int, mountNow: Boolean) {
        val clampedSkin = skinIndex.coerceIn(0, kind.skinLabels.lastIndex)
        selectedVehicleKind = kind
        selectedVehicleSkin = clampedSkin
        vehicleSelectorOpen = false

        if (phase != GamePhase.FREE_ROAM || activeZone == GameZone.SPACE) {
            showBanner("${kind.displayName.uppercase()} SELECCIONADO", 2.0f)
            emitHud()
            return
        }
        val spawnDist = if (mountNow) 0f else 4.6f
        val sx = playerX + Math3D.sinD(camYaw) * spawnDist
        val sz = playerZ + Math3D.cosD(camYaw) * spawnDist
        val baseY = if (activeZone == GameZone.LATVERIA_CITY) LatveriaLayout.getExteriorFloorY(sx, sz) else 0f
        val colHex = kind.skinColors[clampedSkin]
        val cr = ((colHex shr 16) and 0xFF) / 255f
        val cg = ((colHex shr 8) and 0xFF) / 255f
        val cb = (colHex and 0xFF) / 255f

        val created = TrafficCar(
            x = sx,
            y = baseY + 0.72f,
            z = sz,
            axisX = false,
            dir = 1f,
            speed = 0f,
            limit = 160f,
            flying = false,
            r = cr, g = cg, b = cb,
            width = if (kind == VehicleKind.TURBO_BIKE) 1.35f else 2.4f,
            height = if (kind == VehicleKind.TURBO_BIKE) 1.55f else 1.45f,
            length = if (kind == VehicleKind.TURBO_BIKE) 3.45f else 4.9f,
            vehicleKind = kind,
            skinIndex = clampedSkin,
            yawOverrideDeg = camYaw,
            isPlayerParked = true
        )
        parkedVehicle = created
        parkedVehicleZone = activeZone
        activeDrivenTrafficCar = null

        if (mountNow) {
            isFlyingFantasticar = false
            isSwinging = false; swingHeld = false; prevSwingHeld = false
            isDrivingVehicle = true
            drivingVehicleKind = kind
            drivingVehicleSkin = clampedSkin
            drivingSpeed = 0f
            playerX = sx; playerY = baseY; playerZ = sz
            playerYaw = camYaw
            velX = 0f; velY = 0f; velZ = 0f
            doorPrompt = null; promptActionAvailable = false; doorCooldown = 0.6f
            audio.playZip()
            spawnBurst(sx, baseY + 1.0f, sz, cr, cg, cb, 14, 6f)
            showBanner("${kind.displayName.uppercase()} • ${kind.skinLabels[clampedSkin].uppercase()}", 2.2f)
        } else {
            spawnBurst(sx, baseY + 1.0f, sz, cr, cg, cb, 12, 5f)
            showBanner("${kind.displayName.uppercase()} LISTO", 2.0f)
        }
        emitHud()
    }

    fun exitVehicle() {
        if (!isDrivingVehicle) return
        val baseY = if (activeZone == GameZone.LATVERIA_CITY) LatveriaLayout.getExteriorFloorY(playerX, playerZ) else playerY.coerceAtLeast(0f)
        val colHex = drivingVehicleKind.skinColors[drivingVehicleSkin.coerceIn(0, drivingVehicleKind.skinColors.lastIndex)]
        val cr = ((colHex shr 16) and 0xFF) / 255f
        val cg = ((colHex shr 8) and 0xFF) / 255f
        val cb = (colHex and 0xFF) / 255f
        val saved = activeDrivenTrafficCar ?: TrafficCar(
            x = playerX, y = baseY + 0.72f, z = playerZ,
            axisX = false, dir = 1f, speed = 0f, limit = 160f, flying = false,
            r = cr, g = cg, b = cb,
            width = if (drivingVehicleKind == VehicleKind.TURBO_BIKE) 1.35f else 2.4f,
            height = if (drivingVehicleKind == VehicleKind.TURBO_BIKE) 1.55f else 1.45f,
            length = if (drivingVehicleKind == VehicleKind.TURBO_BIKE) 3.45f else 4.9f,
            vehicleKind = drivingVehicleKind,
            skinIndex = drivingVehicleSkin,
            yawOverrideDeg = playerYaw,
            isPlayerParked = true
        )
        saved.x = playerX
        saved.y = baseY + 0.72f
        saved.z = playerZ
        saved.yawOverrideDeg = playerYaw
        saved.isPlayerParked = true
        parkedVehicle = saved
        parkedVehicleZone = activeZone
        activeDrivenTrafficCar = null
        isDrivingVehicle = false
        drivingSpeed = 0f
        drivingSteerTilt = 0f

        // Step off cleanly beside the left door
        val sideX = -Math3D.cosD(playerYaw) * 2.9f
        val sideZ = Math3D.sinD(playerYaw) * 2.9f
        playerX += sideX
        playerZ += sideZ
        playerY = baseY + 0.1f
        velX = 0f; velY = 0f; velZ = 0f
        grounded = true
        doorCooldown = 0.8f
        showBanner("BAJASTE DEL VEHÍCULO", 1.6f)
        emitHud()
    }

    private fun enterNearbyVehicle() {
        val v = nearbyVehicleToMount ?: return
        isFlyingFantasticar = false
        isSwinging = false; swingHeld = false; prevSwingHeld = false
        isDrivingVehicle = true
        drivingVehicleKind = v.vehicleKind
        drivingVehicleSkin = v.skinIndex.coerceIn(0, v.vehicleKind.skinLabels.lastIndex)
        selectedVehicleKind = v.vehicleKind
        selectedVehicleSkin = drivingVehicleSkin
        drivingSpeed = 0f
        drivingSteerTilt = 0f
        val vYaw = v.yawOverrideDeg ?: when {
            v.axisX && v.dir > 0f -> 90f
            v.axisX -> -90f
            v.dir > 0f -> 0f
            else -> 180f
        }
        playerX = v.x
        playerZ = v.z
        playerY = (v.y - 0.72f).coerceAtLeast(0f)
        playerYaw = vYaw
        velX = 0f; velY = 0f; velZ = 0f
        v.isPlayerParked = true
        v.yawOverrideDeg = vYaw
        if (v === parkedVehicle) {
            activeDrivenTrafficCar = v
        } else {
            parkedVehicle = v
            parkedVehicleZone = activeZone
            activeDrivenTrafficCar = v
        }
        doorPrompt = null; promptActionAvailable = false; doorCooldown = 0.6f
        audio.playZip()
        spawnBurst(playerX, playerY + 1.0f, playerZ, v.r, v.g, v.b, 12, 5f)
        showBanner("CONDUCIENDO ${v.vehicleKind.displayName.uppercase()}", 2.0f)
        emitHud()
    }

    fun selectCharacter(character: PlayableCharacter, skinIndex: Int) {
        userChangedCharacterManually = true
        releaseGrabbedCar()
        isFlameOn = false
        isInvisible = false
        forceShieldTimer = 0f
        specialCooldown = 0f
        isSwinging = false
        swingHeld = false
        prevSwingHeld = false
        previewAnchorValid = false
        shieldBoomerang.active = false
        selectedCharacter = character
        selectedSkinIndex = skinIndex.coerceIn(0, (character.skinLabels.size - 1).coerceAtLeast(0))
        isVoidForm = (character == PlayableCharacter.SENTRY && selectedSkinIndex == 1)
        isOdinPower = (character == PlayableCharacter.THOR && selectedSkinIndex == 1)
        isHulk100 = (character == PlayableCharacter.HULK || character == PlayableCharacter.RED_HULK || character == PlayableCharacter.HULK_MAESTRO) && selectedSkinIndex == 1
        isVenomSpeedBoost = false
        selectedInfinityStone = 0
        isLokiGolden = false
        isStrangeSupreme = false
        isStrangeShield = false
        isSpiderBoost = false
        isShuriSurge = false
        mystiqueDisguise = null
        showPortalMenu = false
        showMystiqueMenu = false
        swingReleaseCooldown = 0f
        swingDuration = 0f
        avaPhaseTimer = 0f
        cyclopsBeamTimer = 0f
        if (character != PlayableCharacter.CUSTOM_GLB && character != PlayableCharacter.ANT_MAN) {
            customSizeMode = 0
            customScaleCurrent = 1.0f
            customGlbBaseScale = 1.0f
        } else if (character == PlayableCharacter.ANT_MAN) {
            customSizeMode = if (selectedSkinIndex == 1) 1 else 0
            customScaleCurrent = if (selectedSkinIndex == 1) 2.2f else 1.0f
            customGlbBaseScale = 1.0f
        }
        if (character != PlayableCharacter.CUSTOM_GLB) {
            activeGlbId = null
            activeGlbFilePath = null
            pendingGlbLoadPath = null
            appContext?.let { ctx ->
                GlbStorage.saveLastSelection(ctx, character, selectedSkinIndex, null)
            }
        }
        characterSelectorOpen = false
        showBanner("${character.displayName.uppercase()} • ${character.skinLabels[selectedSkinIndex].uppercase()}", 2.2f)
        emitHud()
    }

    // --- CUSTOM GLB HERO PROFILES, PERSISTENCE & CONFIGURABLE POWERS ---
    /** Restore saved .glb skins and last selected hero/skin asynchronously off the main thread. */
    fun initializePersistence(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        Thread({
            val profiles = GlbStorage.loadProfiles(ctx)
            val saved = GlbStorage.loadLastSelection(ctx)
            customGlbProfiles = profiles
            if (!userChangedCharacterManually && saved != null) {
                val restoredChar = runCatching { PlayableCharacter.valueOf(saved.characterName) }.getOrNull()
                if (restoredChar == PlayableCharacter.CUSTOM_GLB && saved.activeGlbId != null) {
                    val activeProfile = profiles.firstOrNull { it.id == saved.activeGlbId }
                    if (activeProfile != null) {
                        activeGlbId = activeProfile.id
                        activeGlbFilePath = activeProfile.filePath
                        pendingGlbLoadPath = activeProfile.filePath
                        customPowers = activeProfile.powers.take(3)
                        customGlbBaseScale = activeProfile.baseScale
                        customGlbRigMode = activeProfile.rigMode
                        customSizeMode = 0
                        customScaleCurrent = 1.0f
                        selectedCharacter = PlayableCharacter.CUSTOM_GLB
                        selectedSkinIndex = 0
                    } else {
                        selectedCharacter = PlayableCharacter.SPIDER_MAN
                        selectedSkinIndex = 0
                        GlbStorage.saveLastSelection(ctx, PlayableCharacter.SPIDER_MAN, 0, null)
                    }
                } else if (restoredChar != null && restoredChar != PlayableCharacter.CUSTOM_GLB) {
                    val clampedSkin = saved.skinIndex.coerceIn(0, (restoredChar.skinLabels.size - 1).coerceAtLeast(0))
                    selectedCharacter = restoredChar
                    selectedSkinIndex = clampedSkin
                    isVoidForm = (restoredChar == PlayableCharacter.SENTRY && clampedSkin == 1)
                    isOdinPower = (restoredChar == PlayableCharacter.THOR && clampedSkin == 1)
                    if (restoredChar == PlayableCharacter.ANT_MAN) {
                        customSizeMode = if (clampedSkin == 1) 1 else 0
                        customScaleCurrent = if (clampedSkin == 1) 2.2f else 1.0f
                    }
                }
            }
            emitHud()
        }, "GlbPersistenceInit").apply { isDaemon = true }.start()
    }

    fun pollGlbEvictPath(): String? = pendingGlbEvictPaths.poll()

    fun setCustomGlbProfiles(list: List<CustomGlbProfile>) {
        customGlbProfiles = list
        if (activeGlbId != null && list.none { it.id == activeGlbId }) {
            activeGlbId = list.firstOrNull()?.id
        }
        emitHud()
    }

    fun selectCustomGlb(profile: CustomGlbProfile, updatedList: List<CustomGlbProfile>? = null) {
        userChangedCharacterManually = true
        if (updatedList != null) customGlbProfiles = updatedList
        activeGlbId = profile.id
        activeGlbFilePath = profile.filePath
        pendingGlbLoadPath = profile.filePath
        customPowers = profile.powers.take(3)
        customGlbBaseScale = profile.baseScale.coerceIn(0.5f, 1.8f)
        customGlbRigMode = profile.rigMode
        customSizeMode = 0
        customScaleCurrent = 1.0f
        releaseGrabbedCar()
        isFlameOn = false
        isInvisible = false
        forceShieldTimer = 0f
        specialCooldown = 0f
        isSwinging = false
        swingHeld = false
        prevSwingHeld = false
        previewAnchorValid = false
        shieldBoomerang.active = false
        selectedCharacter = PlayableCharacter.CUSTOM_GLB
        selectedSkinIndex = 0
        isHulk100 = false
        isVenomSpeedBoost = false
        selectedInfinityStone = 0
        isLokiGolden = false
        isStrangeSupreme = false
        isStrangeShield = false
        isSpiderBoost = false
        isShuriSurge = false
        mystiqueDisguise = null
        showPortalMenu = false
        showMystiqueMenu = false
        swingReleaseCooldown = 0f
        swingDuration = 0f
        characterSelectorOpen = false
        appContext?.let { ctx ->
            GlbStorage.saveLastSelection(ctx, PlayableCharacter.CUSTOM_GLB, 0, profile.id)
        }
        showBanner("${profile.name.uppercase()} • GLB LISTO", 2.6f)
        emitHud()
    }

    fun updateCustomGlbPowersLocal(profileId: String, powers: List<CustomPower>, list: List<CustomGlbProfile>) {
        customGlbProfiles = list
        if (activeGlbId == profileId) {
            customPowers = powers.take(3)
        }
        emitHud()
    }

    fun updateCustomGlbConfigLocal(profileId: String, baseScale: Float?, rigMode: String?, list: List<CustomGlbProfile>) {
        customGlbProfiles = list
        if (activeGlbId == profileId) {
            if (baseScale != null) customGlbBaseScale = baseScale.coerceIn(0.5f, 1.8f)
            if (rigMode != null) customGlbRigMode = rigMode
        }
        emitHud()
    }

    /** Deletes a saved GLB profile, schedules GPU cache eviction, and falls back to Spider-Man if active. */
    fun deleteCustomGlb(context: Context, id: String): List<CustomGlbProfile> {
        val (kept, deletedPath) = GlbStorage.deleteProfile(context, id)
        if (!deletedPath.isNullOrEmpty()) {
            pendingGlbEvictPaths.add(deletedPath)
        }
        customGlbProfiles = kept
        val wasActive = selectedCharacter == PlayableCharacter.CUSTOM_GLB && activeGlbId == id
        if (wasActive) {
            activeGlbId = null
            activeGlbFilePath = null
            pendingGlbLoadPath = null
            selectedCharacter = PlayableCharacter.SPIDER_MAN
            selectedSkinIndex = 0
            isVoidForm = false
            isOdinPower = false
            isHulk100 = false
            isVenomSpeedBoost = false
            selectedInfinityStone = 0
            isLokiGolden = false
            isStrangeSupreme = false
            isStrangeShield = false
            isSpiderBoost = false
            isShuriSurge = false
            mystiqueDisguise = null
            showPortalMenu = false
            showMystiqueMenu = false
            swingReleaseCooldown = 0f
            swingDuration = 0f
            cyclopsBeamTimer = 0f
            customSizeMode = 0
            customScaleCurrent = 1.0f
            customGlbBaseScale = 1.0f
            GlbStorage.saveLastSelection(context.applicationContext, PlayableCharacter.SPIDER_MAN, 0, null)
            showBanner("SKIN ELIMINADA • SPIDER-MAN ACTIVO", 2.2f)
        } else if (activeGlbId == id) {
            activeGlbId = null
            activeGlbFilePath = null
            pendingGlbLoadPath = null
        }
        emitHud()
        return kept
    }

    fun cycleCustomSizeMode() {
        customSizeMode = when (customSizeMode) {
            0 -> -1 // Shrink to ~1cm tiny!
            -1 -> 1 // Grow to +3m giant!
            else -> 0 // Normal height
        }
        val msg = when (customSizeMode) {
            -1 -> "ENCOGER • 1 CM"
            1 -> "CRECER • +3 METROS"
            else -> "TAMAÑO NORMAL"
        }
        spawnBurst(playerX, playerY + 0.6f, playerZ, 0.92f, 0.32f, 1.0f, 14, 7f)
        audio.playZip()
        showBanner(msg, 1.8f)
        emitHud()
    }

    private fun hasCustomPower(p: CustomPower): Boolean =
        selectedCharacter == PlayableCharacter.CUSTOM_GLB && customPowers.contains(p)

    private fun canPlayerSwingNow(): Boolean {
        val eff = effectiveChar()
        return (isSpiderHero(eff) || hasCustomPower(CustomPower.WEB_SWING)) &&
            !inBaxterInterior &&
            activeZone != GameZone.BAXTER_GARAGE &&
            activeZone != GameZone.DOOM_CASTLE_INTERIOR &&
            activeZone != GameZone.AVENGERS_INTERIOR &&
            activeZone != GameZone.X_MANSION_INTERIOR &&
            activeZone != GameZone.STEVE_HOUSE_INTERIOR &&
            activeZone != GameZone.BIG_SHIP_INTERIOR
    }

    // --- MULTIVERSE PORTALS (LOKI TVA & DR. STRANGE SLING-RING) ---
    fun spawnMultiversePortal(isTvaYellow: Boolean) {
        val fwdX = Math3D.sinD(camYaw)
        val fwdZ = Math3D.cosD(camYaw)
        val px = playerX + fwdX * 5.2f
        val pz = playerZ + fwdZ * 5.2f
        val py = when (activeZone) {
            GameZone.BATTLEWORLD_SURFACE -> maxOf(BattleworldLayout.getGroundHeight(px, pz), BattleworldLayout.WATER_Y)
            GameZone.LATVERIA_CITY -> LatveriaLayout.getExteriorFloorY(px, pz)
            else -> playerY
        }
        activePortal = PortalInstance(
            x = px,
            y = py,
            z = pz,
            yawDeg = Math3D.normalizeAngleDeg(camYaw + 180f),
            isTvaYellow = isTvaYellow,
            life = 28f
        )
        portalIgnoreTimer = 0.8f
        audio.playZip()
        val pr = if (isTvaYellow) 1.0f else 1.0f
        val pg = if (isTvaYellow) 0.82f else if (isStrangeSupreme) 0.30f else 0.56f
        val pb = if (isTvaYellow) 0.16f else if (isStrangeSupreme) 1.0f else 0.12f
        spawnBurst(px, py + 1.8f, pz, pr, pg, pb, 24, 9f)
        showBanner(if (isTvaYellow) "PORTAL TVA ABIERTO — CRÚZALO" else "PORTAL MÍSTICO ABIERTO — CRÚZALO", 2.2f)
        emitHud()
    }

    fun openPortalTravelMenu() {
        if (transitionState != 0) return
        showPortalMenu = true
        emitHud()
    }

    fun dismissPortalTravelMenu() {
        showPortalMenu = false
        portalIgnoreTimer = 1.6f
        emitHud()
    }

    /** Unrestricted multiverse travel via Loki's TVA portal or Dr. Strange's sling-ring portal. */
    fun teleportViaPortal(target: GameZone) {
        showPortalMenu = false
        activePortal = null
        portalIgnoreTimer = 1.5f
        val banner = when (target) {
            GameZone.EARTH_828_CITY -> "PORTAL • TIERRA-828 — TORRE BAXTER"
            GameZone.LATVERIA_CITY -> "PORTAL • LATVERIA — CASTILLO DE DOOM"
            GameZone.BAXTER_GARAGE -> "PORTAL • TORRE BAXTER — GARAJE"
            GameZone.EARTH_616_CITY -> "PORTAL • TIERRA-616 — NUEVA YORK"
            GameZone.EARTH_10005_MANSION -> "PORTAL • TIERRA-10005 — MANSIÓN X"
            GameZone.SENTINEL_ZONE -> "PORTAL • ZONA DE LOS CENTINELAS"
            GameZone.EARTH_1127_CITY -> "PORTAL • TIERRA-1127"
            GameZone.BATTLEWORLD_SURFACE -> "PORTAL • BATTLEWORLD"
            else -> "PORTAL MULTIVERSAL"
        }
        startZoneTransition(target, fly = false, banner = banner, fromSpace = false, enterRocket = false)
        emitHud()
    }

    // --- MYSTIQUE DISGUISE SYSTEM ---
    fun openMystiqueMenu() {
        if (selectedCharacter != PlayableCharacter.MYSTIQUE) return
        showMystiqueMenu = true
        emitHud()
    }

    fun dismissMystiqueMenu() {
        showMystiqueMenu = false
        emitHud()
    }

    fun applyMystiqueDisguise(target: PlayableCharacter?) {
        showMystiqueMenu = false
        isSwinging = false
        swingHeld = false
        prevSwingHeld = false
        isLokiGolden = false
        isStrangeSupreme = false
        isStrangeShield = false
        isSpiderBoost = false
        isShuriSurge = false
        isFlameOn = false
        isInvisible = false
        isHulk100 = false
        isVenomSpeedBoost = false
        mystiqueDisguise = if (target == PlayableCharacter.MYSTIQUE || target == PlayableCharacter.CUSTOM_GLB) null else target
        audio.playZip()
        spawnBurst(playerX, playerY + 1.2f, playerZ, 0.25f, 0.58f, 1.0f, 22, 8f)
        val label = mystiqueDisguise?.displayName?.uppercase() ?: "MISTIC ORIGINAL"
        showBanner("DISFRAZ: $label", 2.0f)
        emitHud()
    }

    // --- FREE ROAM WORLD-EDGE TRAVEL PICKER ---
    fun closeTravelPicker() {
        travelPickerOpen = false
        // Nudge slightly inward so the picker doesn't instantly re-open
        playerX = playerX.coerceIn(-104f, 104f)
        playerZ = playerZ.coerceIn(-104f, 104f)
        emitHud()
    }

    fun travelToZone(target: GameZone) {
        travelPickerOpen = false
        // STRICT WORLD ISOLATION: Mansión X / Centinelas ONLY in Tierra-10005; Latveria / Baxter ONLY in Tierra-828!
        val in10005 = activeWorld == WorldId.EARTH_10005 ||
            activeZone == GameZone.EARTH_10005_MANSION ||
            activeZone == GameZone.X_MANSION_INTERIOR ||
            activeZone == GameZone.SENTINEL_ZONE
        val in828 = activeWorld == WorldId.EARTH_828 ||
            activeZone == GameZone.EARTH_828_CITY ||
            activeZone == GameZone.LATVERIA_CITY ||
            activeZone == GameZone.BAXTER_GARAGE ||
            activeZone == GameZone.BAXTER_PENTHOUSE ||
            activeZone == GameZone.DOOM_CASTLE_INTERIOR ||
            activeZone == GameZone.STEVE_HOUSE_INTERIOR
        val targetIs10005 = target == GameZone.EARTH_10005_MANSION || target == GameZone.X_MANSION_INTERIOR || target == GameZone.SENTINEL_ZONE
        val targetIs828 = target == GameZone.EARTH_828_CITY || target == GameZone.LATVERIA_CITY || target == GameZone.BAXTER_GARAGE || target == GameZone.BAXTER_PENTHOUSE || target == GameZone.DOOM_CASTLE_INTERIOR || target == GameZone.STEVE_HOUSE_INTERIOR
        if ((in10005 && !targetIs10005) || (in828 && !targetIs828)) {
            emitHud()
            return
        }
        travelPickerMode = if (targetIs10005) 1 else 0
        val fly = isFlyingFantasticar && (target == GameZone.EARTH_828_CITY || target == GameZone.LATVERIA_CITY)
        val banner = when (target) {
            GameZone.EARTH_828_CITY -> "TORRE BAXTER • TIERRA-828"
            GameZone.LATVERIA_CITY -> "LATVERIA • CASTILLO DE DR. DOOM"
            GameZone.BAXTER_GARAGE -> "TORRE BAXTER • GARAJE"
            GameZone.EARTH_10005_MANSION -> "MANSIÓN X • TIERRA-10005"
            GameZone.SENTINEL_ZONE -> "ZONA DE LOS CENTINELAS"
            GameZone.AVENGERS_INTERIOR -> "TORRE NEW AVENGERS • INTERIOR"
            GameZone.X_MANSION_INTERIOR -> "MANSIÓN X • INTERIOR DESTRUIDO"
            GameZone.STEVE_HOUSE_INTERIOR -> "CASA DE STEVE ROGERS"
            else -> null
        }
        startZoneTransition(target, fly = fly, banner = banner)
    }

    /** Triggered when player taps the contextual prompt button (or auto-enters doorway) */
    fun interactWithPrompt() {
        if (transitionState != 0 || travelPickerOpen || characterSelectorOpen || vehicleSelectorOpen || dialogueActive) return
        when (promptTargetAction) {
            1 -> startZoneTransition(GameZone.EARTH_828_CITY, fly = true, banner = "DIRÍGETE A LATVERIA")
            2 -> startZoneTransition(GameZone.BAXTER_PENTHOUSE, fly = false, banner = "TORRE BAXTER • SALÓN PRINCIPAL")
            3 -> startZoneTransition(GameZone.BAXTER_GARAGE, fly = false, banner = "TORRE BAXTER • GARAJE")
            4 -> startZoneTransition(GameZone.EARTH_828_CITY, fly = false, banner = "TIERRA-828")
            5 -> {
                if (phase == GamePhase.PLAYING && missionAct == 2) {
                    activeIntroSlot = IntroSlot.CASTLE_DOOM_INTRO
                    doomIntroActive = true
                    phase = GamePhase.INTRO_VIDEO
                    isFlyingFantasticar = false
                    emitHud()
                } else {
                    startZoneTransition(GameZone.DOOM_CASTLE_INTERIOR, fly = false, banner = "CASTILLO DE DR. DOOM • SALÓN DEL TRONO")
                }
            }
            6 -> startZoneTransition(GameZone.LATVERIA_CITY, fly = false, banner = "LATVERIA")
            7 -> triggerRocketLaunch()
            8 -> boardOutsideFantasticar()
            9 -> startZoneTransition(GameZone.AVENGERS_INTERIOR, fly = false, banner = "TORRE NEW AVENGERS • INTERIOR")
            10 -> startZoneTransition(GameZone.EARTH_616_CITY, fly = false, banner = "TIERRA-616 • MANHATTAN")
            11 -> startZoneTransition(GameZone.X_MANSION_INTERIOR, fly = false, banner = "MANSIÓN X • INTERIOR DESTRUIDO")
            12 -> startZoneTransition(GameZone.EARTH_10005_MANSION, fly = false, banner = "MANSIÓN X • EXTERIOR")
            13 -> startZoneTransition(GameZone.SENTINEL_ZONE, fly = false, banner = "ZONA DE LOS CENTINELAS")
            14 -> enterNearbyVehicle()
            15 -> {
                if (missionAct == 3 && storyStep == 1) {
                    completeDoomLabEvent()
                }
            }
            16 -> startZoneTransition(GameZone.STEVE_HOUSE_INTERIOR, fly = false, banner = "CASA DE STEVE ROGERS")
            17 -> startZoneTransition(GameZone.EARTH_828_CITY, fly = false, banner = "TIERRA-828")
            18 -> triggerAct3SpaceTakeoff()
            19 -> startZoneTransition(GameZone.BIG_SHIP_INTERIOR, fly = false, banner = "NAVE ESTELAR • ¡LA MOLE!")
            20 -> startZoneTransition(GameZone.EARTH_616_CITY, fly = false, banner = "TIERRA-616 • MANHATTAN")
        }
    }

    /** Transitions smoothly via fade-to-black into Act 4 ("Algo se acerca") outside New Avengers Tower as Thor */
    private fun beginAct4Earth616() {
        if (transitionState != 0) return
        missionAct = 4
        storyStep = 1
        activeWorld = WorldId.EARTH_616
        selectedCharacter = PlayableCharacter.THOR
        selectedSkinIndex = 0
        isOdinPower = false
        isVoidForm = false
        isFlyingFantasticar = false
        isPilotingRocket = false
        isDrivingVehicle = false
        isInvisible = false
        avaPhaseTimer = 0f
        customSizeMode = 0
        customScaleCurrent = 1.0f
        act4CutsceneActive = false
        act4CutsceneTimer = 0f
        victoryIsAct3 = false
        victoryIsDoomAct = false
        victoryIsAct4 = false
        score += 3000
        audio.playVictory()
        startZoneTransition(
            target = GameZone.EARTH_616_CITY,
            fly = false,
            banner = "ACTO 4: ALGO SE ACERCA • ABORDA LA NAVE"
        )
    }

    fun finishAct4Cutscene() {
        if (!act4CutsceneActive || transitionState != 0) return
        transitionStartAct4Victory = true
        transitionState = 1
        transitionHoldTimer = 0.25f
        doorPrompt = null; promptActionAvailable = false
    }

    private fun completeDoomLabEvent() {
        if (transitionState != 0) return
        score += 800
        audio.playVictory()
        reedAllyActive = false
        storyStep = 3
        selectedCharacter = PlayableCharacter.REED_RICHARDS
        selectedSkinIndex = 0
        startZoneTransition(
            target = GameZone.BAXTER_GARAGE,
            fly = false,
            banner = "REÚNETE CON EL EQUIPO EN EL GARAJE"
        )
    }

    private fun triggerAct3SpaceTakeoff() {
        if (transitionState != 0) return
        score += 1000
        isFlyingFantasticar = false
        isDrivingVehicle = false
        isSwinging = false; swingHeld = false; prevSwingHeld = false
        spaceOriginWorld = WorldId.EARTH_828
        audio.playBossDefeated()
        startZoneTransition(
            target = GameZone.SPACE,
            fly = false,
            banner = "ESPACIO • SIGUE LAS FLECHAS HACIA TIERRA-616",
            fromSpace = false,
            enterRocket = true
        )
    }

    fun triggerRocketLaunch() {
        if (transitionState != 0 || rocketLaunching) return
        val pad = SpaceLayout.rocketPads[activeZone] ?: return
        isSwinging = false; swingHeld = false; prevSwingHeld = false
        isFlyingFantasticar = false
        isPilotingRocket = true
        rocketLaunching = true
        rocketLaunchTimer = 1.15f
        playerX = pad.x; playerY = 0f; playerZ = pad.z
        velX = 0f; velY = 0f; velZ = 0f
        doorPrompt = null; promptActionAvailable = false
        camShake = 0.45f
        audio.playBossDefeated()
        spawnBurst(pad.x, 1.0f, pad.z, 1.0f, 0.56f, 0.14f, 24, 12f)
        showBanner("DESPEGANDO AL ESPACIO...", 2.2f)
        emitHud()
    }

    fun boardOutsideFantasticar() {
        if (activeZone != GameZone.EARTH_828_CITY || isFlyingFantasticar || transitionState != 0) return
        isSwinging = false; swingHeld = false; prevSwingHeld = false
        isFlyingFantasticar = true
        playerX = parkedFantasticarX
        playerY = (playerY).coerceAtLeast(3.0f)
        playerZ = parkedFantasticarZ
        velX = 0f; velY = 10f; velZ = 0f
        doorPrompt = null; promptActionAvailable = false; doorCooldown = 0.8f
        audio.playZip()
        spawnBurst(playerX, playerY, playerZ, 0.24f, 0.86f, 1.0f, 16, 7f)
        showBanner("FANTASTICAR • SUBIR / BAJAR / TURBO", 2.6f)
        emitHud()
    }

    fun exitOutsideFantasticar() {
        if (!isFlyingFantasticar || activeZone != GameZone.EARTH_828_CITY) return
        isFlyingFantasticar = false
        parkedFantasticarX = playerX.coerceIn(-114f, 114f)
        parkedFantasticarZ = playerZ.coerceIn(-114f, 114f)
        playerX = (parkedFantasticarX + 3.8f).coerceIn(-116f, 116f)
        playerY = 0.2f
        velX = 0f; velY = 2f; velZ = 0f
        grounded = true
        doorCooldown = 1.0f
        showBanner("BAJASTE DEL FANTASTICAR", 1.8f)
        emitHud()
    }

    private fun enterSpaceFromZone(withRocket: Boolean) {
        if (transitionState != 0 || activeZone == GameZone.BATTLEWORLD_SURFACE) return
        spaceOriginWorld = when (activeZone) {
            GameZone.EARTH_828_CITY, GameZone.LATVERIA_CITY -> WorldId.EARTH_828
            GameZone.EARTH_616_CITY -> WorldId.EARTH_616
            else -> WorldId.EARTH_1127
        }
        startZoneTransition(
            target = GameZone.SPACE,
            fly = false,
            banner = "ESPACIO • VIAJA HACIA LOS PLANETAS",
            fromSpace = false,
            enterRocket = withRocket
        )
    }

    private fun startZoneTransition(
        target: GameZone,
        fly: Boolean,
        banner: String?,
        fromSpace: Boolean = false,
        enterRocket: Boolean = isPilotingRocket
    ) {
        transitionTargetZone = target
        transitionTargetFly = fly
        transitionTargetBanner = banner
        transitionFromSpace = fromSpace
        transitionEnterRocket = enterRocket
        transitionState = 1
        doorPrompt = null
        promptActionAvailable = false
    }

    fun togglePause() {
        phase = when (phase) {
            GamePhase.PLAYING, GamePhase.FREE_ROAM -> GamePhase.PAUSED
            GamePhase.PAUSED -> lastPlayMode
            else -> phase
        }
        emitHud()
    }

    fun resumeGame() {
        if (phase == GamePhase.PAUSED) {
            phase = lastPlayMode
            emitHud()
        }
    }

    fun restartCurrentMode() {
        if (lastPlayMode == GamePhase.FREE_ROAM) selectFreeRoamWorld(activeWorld) else startMission()
    }

    fun cycleQuality() {
        quality = quality.next()
        emitHud()
    }

    fun setQualityPreset(preset: QualityPreset) {
        quality = preset
        emitHud()
    }

    fun toggleMute() {
        audio.muted = !audio.muted
        emitHud()
    }

    fun togglePlanetView() {
        planetViewActive = !planetViewActive
        emitHud()
    }

    fun requestJump() { pendingJump = true }
    fun requestWebShot() { pendingWebShot = true }
    fun requestPunch() { pendingPunch = true }
    fun requestZip() { pendingZip = true }
    fun requestSpecial() { pendingSpecial = true }

    private fun releaseGrabbedCar() {
        val cars = activeTrafficCars()
        if (grabbedCarIndex in cars.indices) {
            cars[grabbedCarIndex].grabbed = false
        }
        if (grabbedCarIndex in trafficCars.indices) trafficCars[grabbedCarIndex].grabbed = false
        if (grabbedCarIndex in trafficCars616.indices) trafficCars616[grabbedCarIndex].grabbed = false
        grabbedCarIndex = -1
    }

    private fun isFlyingHeroActive(): Boolean {
        val eff = effectiveChar()
        return !isFlyingFantasticar && !inBaxterInterior &&
            activeZone != GameZone.BAXTER_GARAGE && activeZone != GameZone.DOOM_CASTLE_INTERIOR &&
            activeZone != GameZone.AVENGERS_INTERIOR && activeZone != GameZone.X_MANSION_INTERIOR &&
            activeZone != GameZone.STEVE_HOUSE_INTERIOR && activeZone != GameZone.BIG_SHIP_INTERIOR && (
            activeZone == GameZone.SPACE ||
                (eff == PlayableCharacter.JOHNNY_STORM && isFlameOn) ||
                eff == PlayableCharacter.MAGNETO ||
                eff == PlayableCharacter.SENTRY ||
                eff == PlayableCharacter.THOR ||
                eff == PlayableCharacter.STEVE_ROGERS ||
                eff == PlayableCharacter.SAM_WILSON ||
                eff == PlayableCharacter.PROFESSOR_X ||
                eff == PlayableCharacter.LOKI ||
                eff == PlayableCharacter.MOON_KNIGHT ||
                eff == PlayableCharacter.DR_STRANGE ||
                eff == PlayableCharacter.KANG ||
                hasCustomPower(CustomPower.FLIGHT) ||
                hasCustomPower(CustomPower.SPEED_GLIDE)
            )
    }

    fun addCameraDrag(dxPx: Float, dyPx: Float) {
        camDeltaYaw -= dxPx * 0.25f
        camDeltaPitch += dyPx * 0.22f
    }

    private fun resetWorld(newPhase: GamePhase) {
        phase = newPhase
        if (newPhase == GamePhase.PLAYING || newPhase == GamePhase.FREE_ROAM) {
            lastPlayMode = newPhase
        }
        when (activeWorld) {
            WorldId.EARTH_828 -> {
                playerX = 0f
                playerY = 0f
                playerZ = 34f
                playerYaw = 180f
                camYaw = 180f; camPitch = 12f
            }
            WorldId.EARTH_616 -> {
                playerX = Earth616Layout.SPAWN_X
                playerY = Earth616Layout.SPAWN_Y
                playerZ = Earth616Layout.SPAWN_Z
                playerYaw = Earth616Layout.SPAWN_YAW
                camYaw = Earth616Layout.SPAWN_YAW; camPitch = 10f
            }
            WorldId.EARTH_10005 -> {
                playerX = Earth10005Layout.SPAWN_X
                playerY = 0f
                playerZ = Earth10005Layout.SPAWN_Z
                playerYaw = Earth10005Layout.SPAWN_YAW
                camYaw = Earth10005Layout.SPAWN_YAW; camPitch = 10f
            }
            WorldId.BATTLEWORLD -> {
                playerX = BattleworldLayout.SPAWN_X
                playerY = BattleworldLayout.getGroundHeight(BattleworldLayout.SPAWN_X, BattleworldLayout.SPAWN_Z)
                playerZ = BattleworldLayout.SPAWN_Z
                playerYaw = BattleworldLayout.SPAWN_YAW
                camYaw = BattleworldLayout.SPAWN_YAW; camPitch = 12f
                camFov = 49f
            }
            else -> {
                playerX = 0f
                playerY = 0f
                playerZ = 20f
                playerYaw = 180f
                camYaw = 180f; camPitch = 14f
            }
        }
        isSwimming = false
        swimSplashAccum = 0f
        currentBattleworldDomain = if (activeZone == GameZone.BATTLEWORLD_SURFACE) BattleworldLayout.getCurrentDomain(playerX, playerZ).name else null
        transitionAlpha = 0f; transitionState = 0; transitionHoldTimer = 0f; doorCooldown = 1.0f; doorPrompt = null; promptActionAvailable = false; promptTargetAction = 0
        velX = 0f; velY = 0f; velZ = 0f
        grounded = true
        onAlternatePlanet = false
        jumpsLeft = 2
        isSwinging = false
        swingHeld = false
        prevSwingHeld = false
        isDrivingVehicle = false
        drivingSpeed = 0f
        drivingSteerTilt = 0f
        vehicleSelectorOpen = false
        parkedVehicle = null
        parkedVehicleZone = null
        activeDrivenTrafficCar?.isPlayerParked = false
        activeDrivenTrafficCar = null
        nearbyVehicleToMount = null
        planetViewActive = false
        hitFlash = 0f; hurtInvuln = 0f; flipTimer = 0f; landingCrouch = 0f
        zipCooldown = 0f; zipVisualTimer = 0f; webCooldown = 0f
        punchCooldown = 0f; punchTimer = 0f; punchComboStep = 0; punchComboReset = 0f
        isFlameOn = false; isInvisible = false; forceShieldTimer = 0f
        isVoidForm = (selectedCharacter == PlayableCharacter.SENTRY && selectedSkinIndex == 1)
        isOdinPower = (selectedCharacter == PlayableCharacter.THOR && selectedSkinIndex == 1)
        voidTrailPatches.clear(); lightningStrikes.clear()
        forceDome.active = false; shieldBoomerang.active = false; tsunamiWave.active = false
        voidTrailAccum = 0f
        isPilotingRocket = false; rocketLaunching = false; rocketLaunchTimer = 0f
        specialCooldown = 0f; timeSinceHurt = 99f; regenAccum = 0f; flameTrailAccum = 0f; regenActiveNow = false
        releaseGrabbedCar()
        squashY = 1f; squashVelY = 0f; headBobY = 0f
        camShake = 0f; camFov = 58f
        missionTime = 0f
        incursionProgress = 0.28f
        health = maxHealth
        score = 0; combo = 0; comboTimer = 0f
        bossStage = 1
        bombPhaseActive = false
        bombSensorProximity = 0f
        bombRiseProgress = 0f
        bombX = 0f
        bombY = 12.5f
        bombZ = -22f
        bossTransitionTimer = 0f
        deadpoolEntered = false

        wolverine.apply {
            x = 0f; y = 0f; z = 0f
            vx = 0f; vy = 0f; vz = 0f
            yawDeg = 0f
            health = maxHealth
            active = (newPhase == GamePhase.PLAYING)
            defeated = false
            hitFlash = 0f; stunTimer = 0f
            attackTimer = 1.6f; telegraphTimer = 0f; lungeTimer = 0f
            attackSwingAnim = 0f; runCycle = 0f
            bodyPitchDeg = 8f; bodyRollDeg = 0f; headBobY = 0f; squashY = 1f; squashVelY = 0f
            leftArmPitch = -20f; rightArmPitch = -16f; leftArmRoll = 18f; rightArmRoll = -18f
            leftLegPitch = -10f; rightLegPitch = 10f
        }
        deadpool.apply {
            x = 0f; y = 0f; z = -22f
            vx = 0f; vy = 0f; vz = 0f
            yawDeg = 0f
            health = maxHealth
            active = false
            defeated = false
            hitFlash = 0f; stunTimer = 0f
            attackTimer = 1.1f; telegraphTimer = 0f; lungeTimer = 0f
            dashCooldown = 2.4f; attackSwingAnim = 0f; comboStep = 0; runCycle = 0f
            bodyPitchDeg = 6f; bodyRollDeg = 0f; headBobY = 0f; squashY = 1f; squashVelY = 0f
            leftArmPitch = -16f; rightArmPitch = -14f; leftArmRoll = 18f; rightArmRoll = -18f
            leftLegPitch = -8f; rightLegPitch = 8f
        }
        thingBoss.apply {
            x = 0f; y = 0f; z = -7.5f
            vx = 0f; vy = 0f; vz = 0f
            yawDeg = 0f
            health = maxHealth
            active = false
            defeated = false
            hitFlash = 0f; stunTimer = 0f
            attackTimer = 1.4f; telegraphTimer = 0f; lungeTimer = 0f
            dashCooldown = 3.0f; attackSwingAnim = 0f; comboStep = 0; runCycle = 0f
            bodyPitchDeg = 4f; bodyRollDeg = 0f; headBobY = 0f; squashY = 1f; squashVelY = 0f
            leftArmPitch = -18f; rightArmPitch = -18f; leftArmRoll = 22f; rightArmRoll = -22f
            leftLegPitch = -6f; rightLegPitch = 6f
        }
        avaPhaseTimer = 0f
        act4CutsceneActive = false; act4CutsceneTimer = 0f
        transitionStartAct4Cutscene = false; transitionStartAct4Victory = false

        for (p in projectiles) p.active = false
        for (pt in particles) pt.active = false
        carExplosions.clear()
        voidDissolves.clear()
        lockOnKind = 0; lockOnId = -1
        if (newPhase == GamePhase.FREE_ROAM && battleState != BattleMatchState.FIGHTING) {
            spawnCitizensForZone(activeZone)
        } else if (newPhase != GamePhase.FREE_ROAM) {
            citizens.clear()
            citizensZoneSpawned = null
        }
        eventBanner = null; eventBannerTimer = 0f
        updateCameraInstant()
        updatePose(0.016f)
        emitHud()
    }

    private fun showBanner(text: String, duration: Float = 2.8f) {
        eventBanner = text
        eventBannerTimer = duration
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        timeSeconds += dt

        fpsAccum += rawDt
        fpsFrames++
        if (fpsAccum >= 0.45f) {
            currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 144)
            fpsAccum = 0f
            fpsFrames = 0
        }

        if (eventBannerTimer > 0f) {
            eventBannerTimer -= dt
            if (eventBannerTimer <= 0f) eventBanner = null
        }

        if (phase == GamePhase.PAUSED || phase == GamePhase.INTRO_VIDEO || phase == GamePhase.BOMB_CUTSCENE) return

        // Battle Mode Setup: freeze gameplay physics and show crisp rotating close-up 3D hero beside the left menu!
        if (battleState == BattleMatchState.SETUP) {
            selectedCharacter = battlePlayerChar
            selectedSkinIndex = battlePlayerSkin
            battleShowcaseAngle += dt * 30f
            updateParticles(dt)
            val heroY = playerY + 1.15f
            val dist = if (isBigFigChar(battlePlayerChar)) 5.0f else 3.45f
            camPosX = playerX - 1.15f
            camPosY = heroY + 0.45f
            camPosZ = playerZ + dist
            camTargetX = playerX - 1.05f
            camTargetY = heroY + 0.12f
            camTargetZ = playerZ
            camFov = Math3D.damp(camFov, 44f, 6f, dt)
            updateShowcasePose(battleShowcaseAngle)
            hudEmitAccum += dt
            if (hudEmitAccum >= 0.18f) {
                hudEmitAccum = 0f; emitHud()
            }
            return
        }

        // Freeze gameplay physics cleanly while Character/Vehicle Selector or Travel Picker is open
        if (characterSelectorOpen || vehicleSelectorOpen || travelPickerOpen) {
            updateParticles(dt)
            updateCamera(dt)
            updatePose(dt)
            return
        }

        if (phase == GamePhase.MENU || phase == GamePhase.WORLD_SELECT || phase == GamePhase.VICTORY || phase == GamePhase.DEFEAT) {
            updateParticles(dt)
            val orbitAngle = 180f + sin(timeSeconds * 0.22f) * 26f
            val dist = 5.2f
            camPosX = playerX - Math3D.sinD(orbitAngle) * dist
            camPosY = playerY + 1.85f + sin(timeSeconds * 0.35f) * 0.20f
            camPosZ = playerZ - Math3D.cosD(orbitAngle) * dist
            camTargetX = playerX - 0.9f
            camTargetY = playerY + 4.0f
            camTargetZ = playerZ - 14f
            camFov = Math3D.damp(camFov, 60f, 4f, dt)
            updateMenuPose()
            hudEmitAccum += dt
            if (hudEmitAccum >= 0.2f) {
                hudEmitAccum = 0f; emitHud()
            }
            return
        }

        // Full free 360° camera rotation (vertical pitch up to ±84° so player can look anywhere safely!)
        val dyaw = camDeltaYaw; val dpitch = camDeltaPitch
        camDeltaYaw = 0f; camDeltaPitch = 0f
        if (abs(dyaw) > 0.01f || abs(dpitch) > 0.01f) {
            if (planetViewActive) planetViewActive = false
            camYaw = Math3D.normalizeAngleDeg(camYaw + dyaw)
            camPitch = Math3D.clamp(camPitch + dpitch, -84f, 84f)
        }

        missionTime += dt
        incursionProgress = when {
            bombPhaseActive -> 0.72f + 0.08f * sin(timeSeconds * 1.4f)
            phase == GamePhase.PLAYING -> Math3D.clamp(0.24f + bossStage * 0.16f + missionTime * 0.0012f, 0.24f, 0.78f)
            else -> 0.32f + 0.06f * sin(timeSeconds * 0.14f)
        }

        if (comboTimer > 0f) {
            comboTimer -= dt; if (comboTimer <= 0f) combo = 0
        }
        if (hitFlash > 0f) hitFlash = (hitFlash - dt * 4f).coerceAtLeast(0f)
        if (hurtInvuln > 0f) hurtInvuln = (hurtInvuln - dt).coerceAtLeast(0f)
        if (zipCooldown > 0f) zipCooldown = (zipCooldown - dt).coerceAtLeast(0f)
        if (zipVisualTimer > 0f) zipVisualTimer = (zipVisualTimer - dt).coerceAtLeast(0f)
        if (webCooldown > 0f) webCooldown = (webCooldown - dt).coerceAtLeast(0f)
        if (punchCooldown > 0f) punchCooldown = (punchCooldown - dt).coerceAtLeast(0f)
        if (punchTimer > 0f) punchTimer = (punchTimer - dt).coerceAtLeast(0f)
        if (punchComboReset > 0f) {
            punchComboReset -= dt; if (punchComboReset <= 0f) punchComboStep = 0
        }
        if (flipTimer > 0f) flipTimer = (flipTimer - dt).coerceAtLeast(0f)
        if (landingCrouch > 0f) landingCrouch = (landingCrouch - dt * 3.5f).coerceAtLeast(0f)
        if (camShake > 0f) camShake = (camShake - dt * 2.8f).coerceAtLeast(0f)
        if (specialCooldown > 0f) specialCooldown = (specialCooldown - dt).coerceAtLeast(0f)
        if (swingReleaseCooldown > 0f) swingReleaseCooldown = (swingReleaseCooldown - dt).coerceAtLeast(0f)
        if (portalIgnoreTimer > 0f) portalIgnoreTimer = (portalIgnoreTimer - dt).coerceAtLeast(0f)
        if (avaPhaseTimer > 0f) {
            avaPhaseTimer = (avaPhaseTimer - dt).coerceAtLeast(0f)
            if (avaPhaseTimer <= 0f && selectedCharacter == PlayableCharacter.AVA_STARR) {
                isInvisible = false
                spawnBurst(playerX, playerY + 1.1f, playerZ, 0.88f, 0.92f, 0.98f, 8, 5f)
            }
        }
        if (cyclopsBeamTimer > 0f) {
            cyclopsBeamTimer = (cyclopsBeamTimer - dt).coerceAtLeast(0f)
            val bLen = 28f
            val bx = cyclopsBeamDirX; val bz = cyclopsBeamDirZ
            // Spawn continuous crimson sparks along Cyclops's optic beam
            val sparkD = 2f + ((timeSeconds * 34f) % 20f)
            spawnBurst(playerX + bx * sparkD, playerY + 1.52f, playerZ + bz * sparkD, 1.0f, 0.16f, 0.14f, 1, 3.5f)
            val boss = activeBoss()
            if (boss != null) {
                val tx = boss.x - playerX; val tz = boss.z - playerZ
                val proj = tx * bx + tz * bz
                val perp = abs(tx * (-bz) + tz * bx)
                if (proj in 0f..bLen && perp < 3.2f) {
                    damageBoss(boss, 38f * dt, bx, bz, knockback = 12f * dt)
                }
            }
            for (c in activeTrafficCars()) {
                if (c.grabbed || c.exploded) continue
                val tx = c.x - playerX; val tz = c.z - playerZ
                val proj = tx * bx + tz * bz
                val perp = abs(tx * (-bz) + tz * bx)
                if (proj in 0f..bLen && perp < 3.6f) {
                    damageTrafficCar(c, 95f * dt, bx, bz, 26f)
                }
            }
            for (bf in battleFighters) {
                if (bf.defeated) continue
                val tx = bf.x - playerX; val tz = bf.z - playerZ
                val proj = tx * bx + tz * bz
                val perp = abs(tx * (-bz) + tz * bx)
                if (proj in 0f..bLen && perp < 2.8f) {
                    damageBattleFighter(bf, 44f * dt, bx, bz, 12f * dt)
                }
            }
            for (npc in citizens) {
                if (npc.defeated) continue
                val tx = npc.x - playerX; val tz = npc.z - playerZ
                val proj = tx * bx + tz * bz
                val perp = abs(tx * (-bz) + tz * bx)
                if (proj in 0f..bLen && perp < 2.6f) {
                    damageCitizen(npc, 40f * dt, bx, bz)
                }
            }
        }
        if (forceShieldTimer > 0f) {
            forceShieldTimer = (forceShieldTimer - dt).coerceAtLeast(0f)
            // Sue Storm's cyan force field pushes nearby cars & enemies safely away
            for (c in activeTrafficCars()) {
                if (c.grabbed || c.exploded) continue
                val d = Math3D.dist(playerX, playerY + 1f, playerZ, c.x, c.y, c.z)
                if (d < 6.5f && d > 0.05f) {
                    val nx = (c.x - playerX) / d; val nz = (c.z - playerZ) / d
                    c.thrownVx = nx * 16f; c.thrownVy = 4.5f; c.thrownVz = nz * 16f; c.thrownTimer = 1.4f
                }
            }
        }
        timeSinceHurt += dt
        // Balanced, non-broken Free Roam healing factor for Wolverine & Deadpool (~2.6 HP/sec after 2.5s delay)
        val canRegen = phase == GamePhase.FREE_ROAM &&
            (selectedCharacter == PlayableCharacter.WOLVERINE || selectedCharacter == PlayableCharacter.DEADPOOL) &&
            health < maxHealth && timeSinceHurt >= 2.5f
        regenActiveNow = canRegen
        if (canRegen) {
            regenAccum += 2.6f * dt
            if (regenAccum >= 1f) {
                val tick = regenAccum.toInt()
                regenAccum -= tick
                health = (health + tick).coerceAtMost(maxHealth)
                if (rng.nextFloat() < 0.35f) {
                    spawnBurst(playerX, playerY + 1.2f, playerZ, 0.24f, 0.96f, 0.56f, 2, 1.8f)
                }
            }
        } else {
            regenAccum = 0f
        }

        // Transition: Wolverine defeated -> Deadpool enters!
        if (phase == GamePhase.PLAYING && wolverine.defeated && !deadpoolEntered) {
            bossTransitionTimer -= dt
            if (bossTransitionTimer <= 0f) {
                deadpoolEntered = true
                bossStage = 2
                deadpool.active = true
                deadpool.x = 0f; deadpool.y = 14f; deadpool.z = -16f; deadpool.vy = -8f
                health = (health + 45).coerceAtMost(maxHealth)
                camShake = 0.45f
                audio.playBossDefeated()
                spawnBurst(deadpool.x, 2f, deadpool.z, 0.96f, 0.22f, 0.26f, 22, 10f)
                showBanner("DEADPOOL: «¡SIN ARMAS, MANO A MANO!»", 3.6f)
                emitHud()
            }
        }

        // Transition: Deadpool defeated -> Magneto hovers beside colliding planet & Hexagonal Bomb begins rising toward him!
        if (phase == GamePhase.PLAYING && deadpool.defeated && !bombPhaseActive) {
            bossTransitionTimer -= dt
            if (bossTransitionTimer <= 0f) {
                bossStage = 3
                bombPhaseActive = true
                bombRiseProgress = 0f
                bombX = 0f; bombY = 13.5f; bombZ = -22f
                health = (health + 50).coerceAtMost(maxHealth)
                camShake = 0.55f
                audio.playBossDefeated()
                showBanner("¡PERSIGUE LA BOMBA HEXAGONAL HACIA MAGNETO!", 4.5f)
                emitHud()
            }
        }

        if (doorCooldown > 0f) doorCooldown -= dt
        updateTransitionFade(dt)
        if (activeZone == GameZone.EARTH_828_CITY || activeZone == GameZone.EARTH_616_CITY) updateTrafficCars(dt)

        updateSwingCandidate()
        if (rocketLaunching && transitionState == 0) {
            rocketLaunchTimer -= dt
            playerY += 46f * dt
            velY = 46f
            spawnBurst(playerX, playerY - 1.2f, playerZ, 1.0f, 0.56f, 0.14f, 4, 8f)
            if (rocketLaunchTimer <= 0f) {
                rocketLaunching = false
                enterSpaceFromZone(withRocket = true)
            }
        } else if (act4CutsceneActive) {
            velX = 0f; velY = 0f; velZ = 0f
            act4CutsceneTimer -= dt
            if (act4CutsceneTimer <= 0f && transitionState == 0) {
                finishAct4Cutscene()
            }
        } else if (transitionState != 1 && transitionState != 2) {
            if (activeZone == GameZone.SPACE) {
                stepSpaceFlight(dt)
            } else if (isFlyingFantasticar) {
                stepFantasticarFlight(dt)
            } else if (isDrivingVehicle) {
                stepDrivingVehicle(dt)
            } else {
                stepPlayerPhysics(dt)
            }
            updateDoorTriggers()
        }
        if ((activeZone == GameZone.EARTH_1127_CITY && phase == GamePhase.PLAYING && missionAct == 1) ||
            (activeZone == GameZone.BIG_SHIP_INTERIOR && phase == GamePhase.PLAYING && thingBoss.active)) {
            updateBosses(dt)
            if (missionAct == 1) updateBombSensor(dt)
        }
        if (reedAllyActive && activeZone == GameZone.DOOM_CASTLE_INTERIOR && missionAct == 3 && storyStep == 1) {
            updateReedAllyFollow(dt)
        }
        // Projectiles, hero powers, citizens, Battle Mode AI & explosion FX run cleanly!
        updateProjectiles(dt)
        updateHeroPowerEntities(dt)
        if (battleState == BattleMatchState.FIGHTING) {
            updateBattleFighters(dt)
        } else if (phase == GamePhase.FREE_ROAM) {
            updateCitizens(dt)
        }
        updateExplosionsAndVoidFx(dt)
        updateParticles(dt)
        updateCamera(dt)
        updatePose(dt)

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.055f) {
            hudEmitAccum = 0f
            emitHud()
        }
    }

    private fun updateBombSensor(dt: Float) {
        if (!bombPhaseActive || phase != GamePhase.PLAYING) {
            bombSensorProximity = 0f
            return
        }
        // Bomb ascends slowly from the collapsed overpass up toward Magneto near the colliding Earth (~50s ascent)
        bombRiseProgress = (bombRiseProgress + dt / 50f).coerceIn(0f, 1f)
        val ease = bombRiseProgress
        bombX = Math3D.lerp(0f, WorldLayout.BOMB_X, ease)
        bombY = Math3D.lerp(13.5f, WorldLayout.BOMB_Y, ease)
        bombZ = Math3D.lerp(-22f, WorldLayout.BOMB_Z, ease)

        val dist = Math3D.dist(playerX, playerY + 1.2f, playerZ, bombX, bombY, bombZ)
        bombSensorProximity = Math3D.clamp(1f - (dist - WorldLayout.BOMB_SENSOR_RADIUS) / 28f, 0f, 1f)
        if (dist <= WorldLayout.BOMB_SENSOR_RADIUS) {
            // Hexagonal bomb sensor detects Spider-Man -> play the ending cutscene video!
            activeIntroSlot = IntroSlot.BOMB_ENDING
            phase = GamePhase.BOMB_CUTSCENE
            score += 1500
            camShake = 0.7f
            audio.playBossDefeated()
            spawnBurst(bombX, bombY, bombZ, 1.0f, 0.25f, 0.22f, 28, 12f)
            emitHud()
        }
    }

    private fun stepFantasticarFlight(dt: Float) {
        val mx = inputMoveX.coerceIn(-1f, 1f)
        val my = inputMoveY.coerceIn(-1f, 1f)
        val fwdX = Math3D.sinD(camYaw)
        val fwdZ = Math3D.cosD(camYaw)
        val rightX = -Math3D.cosD(camYaw)
        val rightZ = Math3D.sinD(camYaw)

        val moveDirX = fwdX * (-my) + rightX * mx
        val moveDirZ = fwdZ * (-my) + rightZ * mx
        val moveMag = sqrt(moveDirX * moveDirX + moveDirZ * moveDirZ).coerceAtMost(1f)
        val normX = if (moveMag > 0.05f) moveDirX / moveMag else 0f
        val normZ = if (moveMag > 0.05f) moveDirZ / moveMag else 0f

        var boost = 1f
        if (pendingZip) {
            pendingZip = false
            zipCooldown = 0.8f; zipVisualTimer = 0.45f; camShake = 0.22f
            audio.playZip()
            spawnBurst(playerX, playerY, playerZ, 0.24f, 0.88f, 1.0f, 12, 8f)
        }
        if (zipVisualTimer > 0f) boost = 1.9f

        var climb = 0f
        if (pendingJump) { pendingJump = false; climb = 14f; velY = 12f }
        if (pendingPunch) { pendingPunch = false; climb = -12f; velY = -10f }
        if (swingHeld) climb = 10f

        val speed = 42f * moveMag * boost
        velX = Math3D.damp(velX, normX * speed, 6.5f, dt)
        velZ = Math3D.damp(velZ, normZ * speed, 6.5f, dt)
        velY = Math3D.damp(velY, climb, 5.5f, dt)

        playerX += velX * dt
        val maxFlyY = if (phase == GamePhase.FREE_ROAM) 128f else 88f
        playerY = (playerY + velY * dt).coerceIn(10f, maxFlyY)
        playerZ += velZ * dt
        grounded = false

        if (moveMag > 0.08f) {
            playerYaw = Math3D.lerpAngleDeg(playerYaw, Math3D.yawFromDir(normX, normZ), dt * 6f)
        }
        if (activeZone == GameZone.EARTH_828_CITY && abs(playerX) < 18f && playerZ in -72f..-48f && playerY < 62f) {
            // Keep Fantasticar safely clear of Baxter Building tower shaft
            if (playerX < 0f) playerX = -18f else playerX = 18f
        }
        // Check Free-Roam sky exit into Space while piloting the Fantasticar (NEVER triggers during Act 2 Latveria mission!)
        if (phase == GamePhase.FREE_ROAM && doorCooldown <= 0f && transitionState == 0) {
            val exitH = if (activeZone == GameZone.LATVERIA_CITY) SpaceLayout.EXIT_HEIGHT_LATVERIA else SpaceLayout.EXIT_HEIGHT_828
            if (playerY >= exitH) {
                isFlyingFantasticar = false
                enterSpaceFromZone(withRocket = false)
            }
        }
    }

    /** Crisp ground driving physics for Auto Clásico & Moto Turbo in Free Roam */
    private fun stepDrivingVehicle(dt: Float) {
        val mx = inputMoveX.coerceIn(-1f, 1f)
        val my = inputMoveY.coerceIn(-1f, 1f)
        val fwdX = Math3D.sinD(camYaw)
        val fwdZ = Math3D.cosD(camYaw)
        val rightX = -Math3D.cosD(camYaw)
        val rightZ = Math3D.sinD(camYaw)
        val moveX = fwdX * (-my) + rightX * mx
        val moveZ = fwdZ * (-my) + rightZ * mx
        val moveMag = sqrt(moveX * moveX + moveZ * moveZ).coerceAtMost(1f)

        var boost = 1f
        if (pendingZip || pendingPunch) {
            pendingZip = false; pendingPunch = false
            zipCooldown = 0.9f; zipVisualTimer = 0.6f; camShake = 0.14f
            audio.playZip()
            val ex = playerX - Math3D.sinD(playerYaw) * 2.2f
            val ez = playerZ - Math3D.cosD(playerYaw) * 2.2f
            spawnBurst(ex, playerY + 0.55f, ez, 1.0f, 0.58f, 0.16f, 10, 5.5f)
        }
        if (zipVisualTimer > 0f) boost = 1.65f
        if (pendingJump) { pendingJump = false }

        val maxSpeed = (if (drivingVehicleKind == VehicleKind.TURBO_BIKE) 34f else 28f) * boost
        val targetSpeed = maxSpeed * moveMag
        drivingSpeed = Math3D.damp(drivingSpeed, targetSpeed, if (moveMag > 0.08f) 4.8f else 6.0f, dt)

        if (moveMag > 0.08f) {
            val targetYaw = Math3D.yawFromDir(moveX, moveZ)
            val diff = Math3D.normalizeAngleDeg(targetYaw - playerYaw)
            playerYaw = Math3D.lerpAngleDeg(playerYaw, targetYaw, dt * (if (drivingVehicleKind == VehicleKind.TURBO_BIKE) 8.5f else 6.2f))
            drivingSteerTilt = Math3D.damp(drivingSteerTilt, (diff / 35f).coerceIn(-1f, 1f), 7f, dt)
        } else {
            drivingSteerTilt = Math3D.damp(drivingSteerTilt, 0f, 8f, dt)
        }

        val dirX = Math3D.sinD(playerYaw)
        val dirZ = Math3D.cosD(playerYaw)
        velX = dirX * drivingSpeed
        velZ = dirZ * drivingSpeed
        playerX += velX * dt
        playerZ += velZ * dt
        wheelSpinDeg = (wheelSpinDeg + drivingSpeed * dt * 115f) % 360f

        val arenaHalf = when (activeZone) {
            GameZone.EARTH_616_CITY -> Earth616Layout.ARENA_HALF - 4f
            GameZone.EARTH_828_CITY -> Earth828Layout.ARENA_HALF - 4f
            GameZone.LATVERIA_CITY -> LatveriaLayout.ARENA_HALF - 4f
            GameZone.EARTH_10005_MANSION -> Earth10005Layout.MANSION_ARENA_HALF - 4f
            GameZone.SENTINEL_ZONE -> Earth10005Layout.SENTINEL_ARENA_HALF - 4f
            GameZone.BATTLEWORLD_SURFACE -> BattleworldLayout.HALF_X - 18f
            else -> 110f
        }
        val arenaHalfZ = if (activeZone == GameZone.BATTLEWORLD_SURFACE) BattleworldLayout.HALF_Z - 18f else arenaHalf
        playerX = playerX.coerceIn(-arenaHalf, arenaHalf)
        playerZ = playerZ.coerceIn(-arenaHalfZ, arenaHalfZ)

        velY -= 26f * dt
        playerY += velY * dt
        resolvePlayerCollisions()

        activeDrivenTrafficCar?.let { c ->
            c.x = playerX; c.y = playerY + 0.72f; c.z = playerZ
            c.yawOverrideDeg = playerYaw
        }
        parkedVehicle?.takeIf { it === activeDrivenTrafficCar }?.let { c ->
            c.x = playerX; c.y = playerY + 0.72f; c.z = playerZ
            c.yawOverrideDeg = playerYaw
        }
    }

    /** Full 3D spaceflight (pilot rocket OR free-flying hero) between Tierra-1127, Tierra-10005, Tierra-828 & Tierra-616! */
    private fun stepSpaceFlight(dt: Float) {
        val mx = inputMoveX.coerceIn(-1f, 1f)
        val my = inputMoveY.coerceIn(-1f, 1f)
        val cosP = Math3D.cosD(camPitch)
        val sinP = Math3D.sinD(camPitch)
        val fwdX = Math3D.sinD(camYaw) * cosP
        val fwdY = -sinP
        val fwdZ = Math3D.cosD(camYaw) * cosP
        val rightX = -Math3D.cosD(camYaw)
        val rightZ = Math3D.sinD(camYaw)

        val moveX = fwdX * (-my) + rightX * mx
        val moveY = fwdY * (-my)
        val moveZ = fwdZ * (-my) + rightZ * mx
        val moveMag = sqrt(moveX * moveX + moveY * moveY + moveZ * moveZ).coerceAtMost(1f)
        val nx = if (moveMag > 0.05f) moveX / moveMag else 0f
        val ny = if (moveMag > 0.05f) moveY / moveMag else 0f
        val nz = if (moveMag > 0.05f) moveZ / moveMag else 0f

        var boost = 1f
        if (pendingZip || (pendingPunch && isPilotingRocket)) {
            pendingZip = false
            if (isPilotingRocket) pendingPunch = false
            zipCooldown = 0.7f; zipVisualTimer = 0.55f; camShake = 0.18f
            audio.playZip()
            spawnBurst(playerX, playerY, playerZ, 0.28f, 0.86f, 1.0f, 14, 10f)
        }
        if (zipVisualTimer > 0f) boost = SpaceLayout.SPACE_BOOST_SPEED / SpaceLayout.SPACE_CRUISE_SPEED

        var vertical = 0f
        if (swingHeld) vertical += 48f
        if (pendingJump) {
            pendingJump = false
            vertical = if (isPilotingRocket) -44f else 38f
        }

        val speed = (if (isPilotingRocket) SpaceLayout.SPACE_CRUISE_SPEED else 66f) * moveMag * boost
        velX = Math3D.damp(velX, nx * speed, 4.6f, dt)
        velY = Math3D.damp(velY, ny * speed + vertical, 4.6f, dt)
        velZ = Math3D.damp(velZ, nz * speed, 4.6f, dt)

        playerX = (playerX + velX * dt).coerceIn(-SpaceLayout.SPACE_BOUNDS, SpaceLayout.SPACE_BOUNDS)
        playerY = (playerY + velY * dt).coerceIn(-900f, 900f)
        playerZ = (playerZ + velZ * dt).coerceIn(-SpaceLayout.SPACE_BOUNDS, SpaceLayout.SPACE_BOUNDS)
        grounded = false

        if (moveMag > 0.08f) {
            playerYaw = Math3D.lerpAngleDeg(playerYaw, Math3D.yawFromDir(nx, nz), dt * 6f)
        }
        if (isPilotingRocket && (moveMag > 0.1f || zipVisualTimer > 0f)) {
            flameTrailAccum += dt
            if (flameTrailAccum >= 0.045f) {
                flameTrailAccum = 0f
                spawnBurst(
                    playerX - nx * 2.2f, playerY - ny * 2.2f, playerZ - nz * 2.2f,
                    1.0f, 0.56f, 0.16f, 2, 4.2f
                )
            }
        } else if (selectedCharacter == PlayableCharacter.JOHNNY_STORM && isFlameOn) {
            flameTrailAccum += dt
            if (flameTrailAccum >= 0.05f) {
                flameTrailAccum = 0f
                spawnBurst(playerX, playerY + 0.8f, playerZ, 1.0f, 0.58f, 0.14f, 2, 3.0f)
            }
        }

        // Solid Moon collisions for ALL planets (players can land & bounce on every planet's moon!)
        for (pl in SpaceLayout.planets) {
            val mdx = playerX - pl.moonX
            val mdy = playerY - pl.moonY
            val mdz = playerZ - pl.moonZ
            val mDist = sqrt(mdx * mdx + mdy * mdy + mdz * mdz).coerceAtLeast(0.01f)
            val minMoonR = pl.moonRadius + (if (isPilotingRocket) 2.8f else 1.4f)
            if (mDist < minMoonR) {
                val mxn = mdx / mDist; val myn = mdy / mDist; val mzn = mdz / mDist
                playerX = pl.moonX + mxn * minMoonR
                playerY = pl.moonY + myn * minMoonR
                playerZ = pl.moonZ + mzn * minMoonR
                val vn = velX * mxn + velY * myn + velZ * mzn
                if (vn < 0f) {
                    velX -= vn * mxn * 1.15f; velY -= vn * myn * 1.15f; velZ -= vn * mzn * 1.15f
                }
                if (myn > 0.25f) grounded = true
            }

            // Planet atmosphere entry or solid bounce (Tierra-10005 coming soon)
            val pdx = playerX - pl.x
            val pdy = playerY - pl.y
            val pdz = playerZ - pl.z
            val pDist = sqrt(pdx * pdx + pdy * pdy + pdz * pdz).coerceAtLeast(0.01f)
            if (pDist < pl.entryRadius && doorCooldown <= 0f && transitionState == 0) {
                // Act 3 final objective: arriving at Tierra-616 seamlessly transitions to Act 4 ("Algo se acerca")!
                if (phase == GamePhase.PLAYING && missionAct == 3 && storyStep == 6 && pl.id == WorldId.EARTH_616) {
                    beginAct4Earth616()
                    return
                }
                val targetZone = pl.enterZone
                if (targetZone != null) {
                    activeWorld = pl.id
                    travelPickerMode = if (pl.id == WorldId.EARTH_10005) 1 else 0
                    val entryBanner = if (isPilotingRocket) {
                        "ATERRIZANDO EN ${pl.label}..."
                    } else {
                        "ENTRANDO A ${pl.label} • ¡CAYENDO DEL CIELO!"
                    }
                    startZoneTransition(
                        target = targetZone,
                        fly = false,
                        banner = entryBanner,
                        fromSpace = true,
                        enterRocket = isPilotingRocket
                    )
                    return
                } else {
                    // Bounce safely off X-Men Earth atmospheric shield
                    val pxn = pdx / pDist; val pyn = pdy / pDist; val pzn = pdz / pDist
                    playerX = pl.x + pxn * (pl.entryRadius + 8f)
                    playerY = pl.y + pyn * (pl.entryRadius + 8f)
                    playerZ = pl.z + pzn * (pl.entryRadius + 8f)
                    velX = pxn * 38f; velY = pyn * 24f; velZ = pzn * 38f
                    showBanner("TIERRA-10005 • PRÓXIMAMENTE", 2.2f)
                }
            }
        }

        // Solid Asteroid / Space Rock deflection collisions
        for (ast in SpaceLayout.asteroids) {
            val dx = playerX - ast.x; val dy = playerY - ast.y; val dz = playerZ - ast.z
            val minR = ast.radius + (if (isPilotingRocket) 2.5f else 1.2f)
            val dSq = dx * dx + dy * dy + dz * dz
            if (dSq < minR * minR) {
                val d = sqrt(dSq).coerceAtLeast(0.01f)
                val ax = dx / d; val ay = dy / d; val az = dz / d
                playerX = ast.x + ax * minR
                playerY = ast.y + ay * minR
                playerZ = ast.z + az * minR
                val vn = velX * ax + velY * ay + velZ * az
                if (vn < 0f) {
                    velX -= vn * ax * 1.4f; velY -= vn * ay * 1.4f; velZ -= vn * az * 1.4f
                }
                camShake = 0.22f
                spawnBurst(playerX, playerY, playerZ, 0.72f, 0.68f, 0.64f, 6, 6f)
            }
        }
    }

    private fun updateTrafficCars(dt: Float) {
        if (activeZone != GameZone.EARTH_828_CITY && activeZone != GameZone.EARTH_616_CITY) return
        val cars = activeTrafficCars()
        val arenaBound = if (activeZone == GameZone.EARTH_616_CITY) Earth616Layout.ARENA_HALF - 4f else Earth828Layout.ARENA_HALF - 4f
        val holdX = playerX + Math3D.sinD(playerYaw) * 9.5f
        val holdY = (playerY + 3.4f + sin(timeSeconds * 3.5f) * 0.45f).coerceAtLeast(2.6f)
        val holdZ = playerZ + Math3D.cosD(playerYaw) * 9.5f
        for (i in cars.indices) {
            val c = cars[i]
            if (c.exploded) {
                c.respawnTimer -= dt
                if (c.respawnTimer <= 0f) {
                    c.exploded = false
                    c.damage = 0f
                    c.y = c.baseY
                    c.thrownVx = 0f; c.thrownVy = 0f; c.thrownVz = 0f; c.thrownTimer = 0f
                    c.grabbed = false
                    if (c.axisX) c.x = -c.dir * (c.limit * 0.85f) else c.z = -c.dir * (c.limit * 0.85f)
                }
                continue
            }
            if (c.isPlayerParked) continue
            if (c.grabbed) {
                if (selectedCharacter != PlayableCharacter.MAGNETO) {
                    c.grabbed = false
                    if (grabbedCarIndex == i) grabbedCarIndex = -1
                    continue
                }
                c.x = Math3D.damp(c.x, holdX, 8f, dt)
                c.y = Math3D.damp(c.y, holdY, 8f, dt)
                c.z = Math3D.damp(c.z, holdZ, 8f, dt)
                continue
            }
            if (c.thrownTimer > 0f) {
                c.thrownTimer -= dt
                c.thrownVy += -22f * dt
                c.x += c.thrownVx * dt
                c.y += c.thrownVy * dt
                c.z += c.thrownVz * dt
                if (c.y < 0.72f) {
                    c.y = 0.72f
                    c.thrownVy = abs(c.thrownVy) * 0.35f
                    c.thrownVx *= 0.72f
                    c.thrownVz *= 0.72f
                    spawnBurst(c.x, 0.4f, c.z, 1.0f, 0.65f, 0.20f, 6, 5f)
                }
                c.x = c.x.coerceIn(-arenaBound, arenaBound)
                c.z = c.z.coerceIn(-arenaBound, arenaBound)
                if (c.thrownTimer <= 0f) {
                    c.y = c.baseY
                    c.thrownVx = 0f; c.thrownVy = 0f; c.thrownVz = 0f
                }
                continue
            }
            if (c.axisX) {
                c.x += c.dir * c.speed * dt
                if (c.x > c.limit) c.x = -c.limit
                else if (c.x < -c.limit) c.x = c.limit
            } else {
                c.z += c.dir * c.speed * dt
                if (c.z > c.limit) c.z = -c.limit
                else if (c.z < -c.limit) c.z = c.limit
            }
        }
    }

    private fun updateTransitionFade(dt: Float) {
        when (transitionState) {
            1 -> { // Fade to black
                transitionAlpha = (transitionAlpha + dt * 2.5f).coerceAtMost(1f)
                if (transitionAlpha >= 1f) {
                    transitionState = 2
                    transitionHoldTimer = 0.22f
                    if (transitionStartAct4Victory) {
                        transitionStartAct4Victory = false
                        act4CutsceneActive = false
                        victoryIsAct4 = true
                        victoryIsAct3 = false
                        victoryIsDoomAct = false
                        phase = GamePhase.VICTORY
                        audio.playVictory()
                        emitHud()
                        return
                    }
                    if (transitionStartAct4Cutscene) {
                        transitionStartAct4Cutscene = false
                        act4CutsceneActive = true
                        act4CutsceneTimer = 9.5f
                        thingBoss.active = false
                        playerX = 0f; playerY = 0f; playerZ = 2.0f
                        playerYaw = 0f; camYaw = 180f; camPitch = 4f
                        selectedCharacter = PlayableCharacter.THOR
                        velX = 0f; velY = 0f; velZ = 0f
                        updateCameraInstant()
                        emitHud()
                        return
                    }
                    activeZone = transitionTargetZone
                    inBaxterInterior = (transitionTargetZone == GameZone.BAXTER_PENTHOUSE)
                    isFlyingFantasticar = transitionTargetFly
                    isPilotingRocket = transitionEnterRocket && (transitionTargetZone == GameZone.SPACE)
                    rocketLaunching = false
                    isSwinging = false; swingHeld = false; prevSwingHeld = false
                    velX = 0f; velY = 0f; velZ = 0f
                    val dropFromSky = transitionFromSpace && !transitionEnterRocket
                    when (transitionTargetZone) {
                        GameZone.BATTLEWORLD_SURFACE -> {
                            activeWorld = WorldId.BATTLEWORLD
                            playerX = BattleworldLayout.SPAWN_X
                            playerY = BattleworldLayout.getGroundHeight(BattleworldLayout.SPAWN_X, BattleworldLayout.SPAWN_Z)
                            playerZ = BattleworldLayout.SPAWN_Z
                            playerYaw = BattleworldLayout.SPAWN_YAW
                            camYaw = BattleworldLayout.SPAWN_YAW; camPitch = 12f
                            camFov = 49f
                        }
                        GameZone.SPACE -> {
                            // Spawn directly in front of the planet we launched from, with Magneto visible between T-1127 & T-10005!
                            when (spaceOriginWorld) {
                                WorldId.EARTH_1127 -> {
                                    // Directly between Earth-1127 and Earth-10005 facing Magneto!
                                    playerX = -95f; playerY = 14f; playerZ = 95f
                                    playerYaw = 142f; camYaw = 142f; camPitch = 0f
                                }
                                WorldId.EARTH_10005 -> {
                                    playerX = 95f; playerY = 14f; playerZ = 95f
                                    playerYaw = 218f; camYaw = 218f; camPitch = 0f
                                }
                                WorldId.EARTH_828 -> {
                                    playerX = 0f; playerY = 220f; playerZ = -2050f
                                    playerYaw = 0f; camYaw = 0f; camPitch = 4f
                                }
                                WorldId.EARTH_616 -> {
                                    playerX = 0f; playerY = -170f; playerZ = 2050f
                                    playerYaw = 180f; camYaw = 180f; camPitch = 4f
                                }
                                else -> {
                                    playerX = 0f; playerY = 14f; playerZ = 180f
                                    playerYaw = 180f; camYaw = 180f; camPitch = 0f
                                }
                            }
                            grounded = false
                        }
                        GameZone.BAXTER_PENTHOUSE -> {
                            playerX = Earth828Layout.INT_SPAWN_X
                            playerY = Earth828Layout.INT_SPAWN_Y
                            playerZ = Earth828Layout.INT_SPAWN_Z
                            playerYaw = 180f; camYaw = 180f; camPitch = 10f
                        }
                        GameZone.BAXTER_GARAGE -> {
                            playerX = LatveriaLayout.GARAGE_SPAWN_X
                            playerY = 0f
                            playerZ = LatveriaLayout.GARAGE_SPAWN_Z
                            playerYaw = 128f; camYaw = 128f; camPitch = 10f
                        }
                        GameZone.EARTH_828_CITY -> {
                            activeWorld = WorldId.EARTH_828
                            travelPickerMode = 0
                            val pad = SpaceLayout.rocketPads[GameZone.EARTH_828_CITY]!!
                            if (dropFromSky) {
                                playerX = 0f; playerY = 92f; playerZ = 30f; velY = -6f; grounded = false
                                playerYaw = 180f; camYaw = 180f; camPitch = 28f
                            } else if (transitionFromSpace && transitionEnterRocket) {
                                playerX = pad.x + 4.2f; playerY = 0f; playerZ = pad.z
                                playerYaw = 180f; camYaw = 180f; camPitch = 12f
                            } else if (isFlyingFantasticar) {
                                playerX = 0f; playerY = 34f; playerZ = -22f
                                playerYaw = 0f; camYaw = 0f; camPitch = 14f
                            } else if (missionAct == 3 && storyStep == 4) {
                                playerX = Earth828Layout.OUTSIDE_SPAWN_X
                                playerY = Earth828Layout.OUTSIDE_SPAWN_Y
                                playerZ = Earth828Layout.OUTSIDE_SPAWN_Z
                                parkedFantasticarX = 8.5f
                                parkedFantasticarZ = -26.5f
                                playerYaw = 225f; camYaw = 225f; camPitch = 12f
                            } else if (missionAct == 3 && storyStep == 6) {
                                playerX = -2.2f; playerY = 0f; playerZ = -18.0f
                                parkedFantasticarX = 0f; parkedFantasticarZ = -24.5f
                                playerYaw = 180f; camYaw = 180f; camPitch = 12f
                            } else {
                                playerX = Earth828Layout.OUTSIDE_SPAWN_X
                                playerY = Earth828Layout.OUTSIDE_SPAWN_Y
                                playerZ = Earth828Layout.OUTSIDE_SPAWN_Z
                                playerYaw = 0f; camYaw = 0f; camPitch = 12f
                            }
                        }
                        GameZone.STEVE_HOUSE_INTERIOR -> {
                            travelPickerMode = 0
                            playerX = Earth828Layout.STEVE_INT_SPAWN_X
                            playerY = 0f
                            playerZ = Earth828Layout.STEVE_INT_SPAWN_Z
                            playerYaw = 180f; camYaw = 180f; camPitch = 8f
                            if (missionAct == 3 && storyStep == 5 && !farewellDone) {
                                dialogueActive = true
                                dialogueIndex = 0
                                dialogueSpeaker = "PEGGY CARTER"
                                dialogueText = "Así que el multiverso te vuelve a llamar... Prométeme que cuidarás al equipo."
                            }
                        }
                        GameZone.LATVERIA_CITY -> {
                            activeWorld = WorldId.EARTH_828
                            travelPickerMode = 0
                            if (isFlyingFantasticar) {
                                playerX = LatveriaLayout.LAT_FLY_SPAWN_X
                                playerY = LatveriaLayout.LAT_FLY_SPAWN_Y
                                playerZ = LatveriaLayout.LAT_FLY_SPAWN_Z
                                playerYaw = 180f; camYaw = 180f; camPitch = 12f
                            } else {
                                playerX = LatveriaLayout.LAT_SPAWN_X
                                playerY = 0f
                                playerZ = LatveriaLayout.LAT_SPAWN_Z
                                playerYaw = 180f; camYaw = 180f; camPitch = 12f
                            }
                        }
                        GameZone.DOOM_CASTLE_INTERIOR -> {
                            travelPickerMode = 0
                            if (missionAct == 3 && storyStep == 1) {
                                playerX = 6.5f; playerY = 0f; playerZ = -2.0f
                                playerYaw = 90f; camYaw = 90f; camPitch = 10f
                                reedAllyX = 2.6f; reedAllyY = 0f; reedAllyZ = -2.2f; reedAllyYaw = 90f
                                reedAllyActive = true
                            } else {
                                playerX = LatveriaLayout.DOOM_INT_SPAWN_X
                                playerY = 0f
                                playerZ = LatveriaLayout.DOOM_INT_SPAWN_Z
                                playerYaw = 180f; camYaw = 180f; camPitch = 8f
                            }
                        }
                        GameZone.EARTH_1127_CITY -> {
                            activeWorld = WorldId.EARTH_1127
                            val pad = SpaceLayout.rocketPads[GameZone.EARTH_1127_CITY]!!
                            if (dropFromSky) {
                                playerX = 0f; playerY = 74f; playerZ = 18f; velY = -6f; grounded = false
                                playerYaw = 180f; camYaw = 180f; camPitch = 28f
                            } else if (transitionFromSpace && transitionEnterRocket) {
                                playerX = pad.x + 4.2f; playerY = 0f; playerZ = pad.z
                                playerYaw = 180f; camYaw = 180f; camPitch = 12f
                            } else {
                                playerX = 0f; playerY = 0f; playerZ = 20f
                                playerYaw = 180f; camYaw = 180f; camPitch = 14f
                            }
                        }
                        GameZone.EARTH_616_CITY -> {
                            activeWorld = WorldId.EARTH_616
                            val pad = SpaceLayout.rocketPads[GameZone.EARTH_616_CITY]!!
                            if (dropFromSky) {
                                playerX = Earth616Layout.SPAWN_X; playerY = 98f; playerZ = Earth616Layout.SPAWN_Z; velY = -6f; grounded = false
                                playerYaw = Earth616Layout.SPAWN_YAW; camYaw = Earth616Layout.SPAWN_YAW; camPitch = 28f
                            } else if (transitionFromSpace && transitionEnterRocket) {
                                playerX = pad.x - 4.2f; playerY = 0f; playerZ = pad.z
                                playerYaw = Earth616Layout.SPAWN_YAW; camYaw = Earth616Layout.SPAWN_YAW; camPitch = 12f
                            } else {
                                playerX = Earth616Layout.SPAWN_X; playerY = 0f; playerZ = Earth616Layout.SPAWN_Z
                                playerYaw = Earth616Layout.SPAWN_YAW; camYaw = Earth616Layout.SPAWN_YAW; camPitch = 10f
                            }
                        }
                        GameZone.AVENGERS_INTERIOR -> {
                            activeWorld = WorldId.EARTH_616
                            playerX = AvengersInteriorLayout.SPAWN_X
                            playerY = 0f
                            playerZ = AvengersInteriorLayout.SPAWN_Z
                            playerYaw = AvengersInteriorLayout.SPAWN_YAW
                            camYaw = AvengersInteriorLayout.SPAWN_YAW; camPitch = 8f
                        }
                        GameZone.EARTH_10005_MANSION -> {
                            activeWorld = WorldId.EARTH_10005
                            travelPickerMode = 1
                            val pad = SpaceLayout.rocketPads[GameZone.EARTH_10005_MANSION]!!
                            if (dropFromSky) {
                                playerX = Earth10005Layout.SPAWN_X; playerY = 68f; playerZ = Earth10005Layout.SPAWN_Z; velY = -6f; grounded = false
                                playerYaw = Earth10005Layout.SPAWN_YAW; camYaw = Earth10005Layout.SPAWN_YAW; camPitch = 28f
                            } else if (transitionFromSpace && transitionEnterRocket) {
                                playerX = pad.x - 4.2f; playerY = 0f; playerZ = pad.z
                                playerYaw = Earth10005Layout.SPAWN_YAW; camYaw = Earth10005Layout.SPAWN_YAW; camPitch = 12f
                            } else {
                                playerX = Earth10005Layout.SPAWN_X
                                playerY = 0f
                                playerZ = Earth10005Layout.SPAWN_Z
                                playerYaw = Earth10005Layout.SPAWN_YAW
                                camYaw = Earth10005Layout.SPAWN_YAW; camPitch = 10f
                            }
                        }
                        GameZone.X_MANSION_INTERIOR -> {
                            travelPickerMode = 1
                            playerX = 0f
                            playerY = 0f
                            playerZ = Earth10005Layout.INT_SPAWN_Z
                            playerYaw = 180f; camYaw = 180f; camPitch = 8f
                        }
                        GameZone.SENTINEL_ZONE -> {
                            travelPickerMode = 1
                            playerX = Earth10005Layout.SENTINEL_SPAWN_X
                            playerY = 0f
                            playerZ = Earth10005Layout.SENTINEL_SPAWN_Z
                            playerYaw = 180f; camYaw = 180f; camPitch = 10f
                        }
                        GameZone.BIG_SHIP_INTERIOR -> {
                            playerX = Earth616Layout.SHIP_INT_SPAWN_X
                            playerY = 0f
                            playerZ = Earth616Layout.SHIP_INT_SPAWN_Z
                            playerYaw = 180f; camYaw = 180f; camPitch = 8f
                            act4CutsceneActive = false
                            if (phase == GamePhase.PLAYING && missionAct == 4 && !thingBoss.defeated) {
                                thingBoss.active = true
                                thingBoss.x = 0f; thingBoss.y = 0f; thingBoss.z = -7.5f
                                thingBoss.health = thingBoss.maxHealth
                                thingBoss.vx = 0f; thingBoss.vy = 0f; thingBoss.vz = 0f
                                thingBoss.stunTimer = 0f; thingBoss.telegraphTimer = 0f; thingBoss.lungeTimer = 0f
                                thingBoss.attackTimer = 1.4f
                            } else {
                                thingBoss.active = false
                            }
                        }
                    }
                    transitionFromSpace = false
                    transitionTargetBanner?.let { showBanner(it, 3.6f) }
                    doorCooldown = 1.6f
                    lockOnKind = 0; lockOnId = -1
                    if (phase == GamePhase.FREE_ROAM && battleState != BattleMatchState.FIGHTING) {
                        spawnCitizensForZone(transitionTargetZone)
                    } else if (battleState != BattleMatchState.FIGHTING) {
                        citizens.clear()
                        citizensZoneSpawned = null
                    }
                    updateCameraInstant()
                    updatePose(0.016f)
                    emitHud()
                }
            }
            2 -> {
                transitionHoldTimer -= dt
                if (transitionHoldTimer <= 0f) transitionState = 3
            }
            3 -> { // Fade back to normal
                transitionAlpha = (transitionAlpha - dt * 2.3f).coerceAtLeast(0f)
                if (transitionAlpha <= 0f) {
                    transitionState = 0
                }
            }
        }
    }

    private fun updateDoorTriggers() {
        if (transitionState != 0 || travelPickerOpen || characterSelectorOpen || vehicleSelectorOpen || activeZone == GameZone.SPACE || activeZone == GameZone.BATTLEWORLD_SURFACE || rocketLaunching) {
            doorPrompt = null; promptActionAvailable = false; promptTargetAction = 0
            return
        }
        doorPrompt = null; promptActionAvailable = false; promptTargetAction = 0
        nearbyVehicleToMount = null

        // Free-Roam sky exit upward into Space (disabled in Missions so Act 1 Magneto & Act 2 Latveria work smoothly!)
        if (phase == GamePhase.FREE_ROAM && doorCooldown <= 0f) {
            val exitH = when (activeZone) {
                GameZone.EARTH_1127_CITY -> SpaceLayout.EXIT_HEIGHT_1127
                GameZone.EARTH_828_CITY -> SpaceLayout.EXIT_HEIGHT_828
                GameZone.EARTH_616_CITY -> SpaceLayout.EXIT_HEIGHT_616
                GameZone.LATVERIA_CITY -> SpaceLayout.EXIT_HEIGHT_LATVERIA
                GameZone.EARTH_10005_MANSION -> SpaceLayout.EXIT_HEIGHT_10005
                GameZone.SENTINEL_ZONE -> SpaceLayout.EXIT_HEIGHT_SENTINEL
                else -> Float.MAX_VALUE
            }
            if (playerY >= exitH) {
                isDrivingVehicle = false
                enterSpaceFromZone(withRocket = false)
                return
            }
        }

        // Rocket Launch Pad proximity check across outdoor zones (Free Roam only)
        if (phase == GamePhase.FREE_ROAM && !isFlyingFantasticar && !isDrivingVehicle) {
            SpaceLayout.rocketPads[activeZone]?.let { pad ->
                val dPad = Math3D.dist(playerX, playerY, playerZ, pad.x, 1.5f, pad.z)
                if (dPad < 8.0f && playerY < 8f) {
                    doorPrompt = "DESPEGAR COHETE AL ESPACIO"; promptActionAvailable = true; promptTargetAction = 7
                }
            }
            // Mountable street car or motorcycle proximity check (spawned vehicle OR any ambient ground traffic vehicle!)
            var bestV: TrafficCar? = null
            var bestD = 5.8f
            val pv = parkedVehicle
            if (pv != null && parkedVehicleZone == activeZone) {
                val dp = Math3D.dist(playerX, 0f, playerZ, pv.x, 0f, pv.z)
                if (dp < bestD && playerY < 4.5f) { bestD = dp; bestV = pv }
            }
            if (activeZone == GameZone.EARTH_828_CITY || activeZone == GameZone.EARTH_616_CITY) {
                for (c in activeTrafficCars()) {
                    if (c.flying || c.grabbed) continue
                    val dc = Math3D.dist(playerX, 0f, playerZ, c.x, 0f, c.z)
                    if (dc < bestD && playerY < 4.5f) { bestD = dc; bestV = c }
                }
            }
            if (bestV != null) {
                nearbyVehicleToMount = bestV
                val label = if (bestV.vehicleKind == VehicleKind.TURBO_BIKE) "MONTARSE EN MOTO" else "MONTARSE EN AUTO"
                doorPrompt = label; promptActionAvailable = true; promptTargetAction = 14
            }
        }

        when (activeZone) {
            GameZone.BATTLEWORLD_SURFACE -> return
            GameZone.EARTH_828_CITY -> {
                if (isFlyingFantasticar) {
                    // Ground/Mission border strictly routes to Latveria (never conflicts with high-altitude Space exit!)
                    if (doorCooldown <= 0f && (abs(playerX) >= 120f || abs(playerZ) >= 120f)) {
                        if (phase == GamePhase.PLAYING && missionAct == 2) {
                            startZoneTransition(GameZone.LATVERIA_CITY, fly = true, banner = "LATVERIA • ACÉRCATE AL CASTILLO DE DR. DOOM")
                        } else if (phase == GamePhase.FREE_ROAM && playerY < SpaceLayout.EXIT_HEIGHT_828 - 10f) {
                            travelPickerMode = 0
                            travelPickerOpen = true
                            emitHud()
                        }
                    }
                    return
                }
                // Act 3 Step 6: 6-hero boarding group at the Fantasticar launches directly to SPACE!
                if (phase == GamePhase.PLAYING && missionAct == 3 && storyStep == 6) {
                    val dShip = Math3D.dist(playerX, 0f, playerZ, parkedFantasticarX, 0f, parkedFantasticarZ)
                    if (dShip < 8.0f) {
                        doorPrompt = "DESPEGAR HACIA TIERRA-616"; promptActionAvailable = true; promptTargetAction = 18
                    }
                    if (doorCooldown <= 0f && dShip < 4.5f) {
                        triggerAct3SpaceTakeoff()
                        return
                    }
                }
                // Steve Rogers' house doorway (accessible in Act 3 Step 4 AND Free Roam!)
                val sdx = abs(playerX - Earth828Layout.STEVE_HOUSE_DOOR_X)
                val sdz = abs(playerZ - Earth828Layout.STEVE_HOUSE_DOOR_Z)
                if (sdx < 6.0f && sdz < 6.0f && playerY < 5f) {
                    doorPrompt = "ENTRAR A CASA DE STEVE"; promptActionAvailable = true; promptTargetAction = 16
                }
                if (doorCooldown <= 0f && sdx < 2.6f && sdz < 2.4f && playerY < 4f) {
                    if (missionAct == 3 && storyStep == 4) storyStep = 5
                    startZoneTransition(GameZone.STEVE_HOUSE_INTERIOR, fly = false, banner = "CASA DE STEVE ROGERS")
                    return
                }
                // Parked drivable Fantasticar right outside the Baxter Building!
                if (!(phase == GamePhase.PLAYING && missionAct == 3 && storyStep == 6)) {
                    val dCar = Math3D.dist(playerX, playerY, playerZ, parkedFantasticarX, 0.8f, parkedFantasticarZ)
                    if (dCar < 6.8f && playerY < 5f && promptTargetAction == 0) {
                        doorPrompt = "SUBIR AL FANTASTICAR"; promptActionAvailable = true; promptTargetAction = 8
                    }
                }
                val dx = abs(playerX - Earth828Layout.DOOR_X)
                val dz = abs(playerZ - Earth828Layout.DOOR_Z)
                if (dx < 8.5f && dz < 9.0f && playerY < 8f && promptTargetAction == 0) {
                    doorPrompt = "TORRE BAXTER • ENTRADA"; promptActionAvailable = true; promptTargetAction = 2
                }
                if (doorCooldown <= 0f && dx < Earth828Layout.BAXTER_DOOR_HALF_W - 0.3f && dz < 3.4f && playerY < Earth828Layout.BAXTER_DOOR_H && !(missionAct == 3 && storyStep == 6)) {
                    startZoneTransition(GameZone.BAXTER_PENTHOUSE, fly = false, banner = "TORRE BAXTER • SALÓN PRINCIPAL")
                    return
                }
                // Ground-level border in Free Roam goes directly to Latveria/Baxter picker!
                if (phase == GamePhase.FREE_ROAM && doorCooldown <= 0f && playerY < 26f && (abs(playerX) >= 122f || abs(playerZ) >= 122f)) {
                    travelPickerMode = 0
                    travelPickerOpen = true
                    emitHud()
                }
            }
            GameZone.STEVE_HOUSE_INTERIOR -> {
                if (dialogueActive) return
                val ex = abs(playerX - Earth828Layout.STEVE_INT_EXIT_X)
                val ez = abs(playerZ - Earth828Layout.STEVE_INT_EXIT_Z)
                if (ex < 4.2f && ez < 3.6f) {
                    doorPrompt = "SALIR A TIERRA-828"; promptActionAvailable = true; promptTargetAction = 17
                }
                if (doorCooldown <= 0f && ex < 2.2f && ez < 1.6f) {
                    startZoneTransition(GameZone.EARTH_828_CITY, fly = false, banner = "TIERRA-828")
                }
            }
            GameZone.BAXTER_PENTHOUSE -> {
                val dx = abs(playerX - Earth828Layout.INT_EXIT_X)
                val dz = abs(playerZ - Earth828Layout.INT_EXIT_Z)
                if (dx < 4.5f && dz < 4.5f) {
                    doorPrompt = "SALIR A LA CIUDAD"; promptActionAvailable = true; promptTargetAction = 4
                }
                if (doorCooldown <= 0f && dx < 2.6f && dz < 1.9f && playerY < 4f) {
                    startZoneTransition(GameZone.EARTH_828_CITY, fly = false, banner = "TIERRA-828")
                    return
                }
                val ex = abs(playerX - LatveriaLayout.PENTHOUSE_ELEVATOR_X)
                val ez = abs(playerZ - LatveriaLayout.PENTHOUSE_ELEVATOR_Z)
                if (ex < 4.5f && ez < 3.6f) {
                    doorPrompt = "IR AL GARAJE (FANTASTICAR)"; promptActionAvailable = true; promptTargetAction = 3
                }
                if (doorCooldown <= 0f && ex < 2.6f && ez < 2.0f) {
                    startZoneTransition(GameZone.BAXTER_GARAGE, fly = false, banner = "TORRE BAXTER • GARAJE")
                }
            }
            GameZone.BAXTER_GARAGE -> {
                // Act 3 Step 3: Approaching the gathered team (Sue, La Mole, Johnny, Doom) fades out to outside Baxter!
                if (phase == GamePhase.PLAYING && missionAct == 3 && storyStep == 3) {
                    val dMeet = Math3D.dist(playerX, 0f, playerZ, LatveriaLayout.ACT3_MEET_X, 0f, LatveriaLayout.ACT3_MEET_Z)
                    if (doorCooldown <= 0f && dMeet < 5.0f) {
                        storyStep = 4
                        startZoneTransition(
                            target = GameZone.EARTH_828_CITY,
                            fly = false,
                            banner = "VE A LA CASA DE STEVE ROGERS (A LA IZQUIERDA)"
                        )
                        return
                    }
                    return
                }
                val distCar = Math3D.dist(playerX, 0f, playerZ, LatveriaLayout.FANTASTICAR_X, 0f, LatveriaLayout.FANTASTICAR_Z)
                if (distCar < 7.8f) {
                    doorPrompt = "SUBIR AL FANTASTICAR"; promptActionAvailable = true; promptTargetAction = 1
                }
                if (doorCooldown <= 0f && distCar < 4.2f) {
                    startZoneTransition(GameZone.EARTH_828_CITY, fly = true, banner = "DIRÍGETE A LATVERIA")
                    return
                }
                val ex = abs(playerX - LatveriaLayout.GARAGE_EXIT_X)
                val ez = abs(playerZ - LatveriaLayout.GARAGE_EXIT_Z)
                if (ex < 4.2f && ez < 4.2f && phase == GamePhase.FREE_ROAM) {
                    doorPrompt = "SUBIR AL SALÓN"; promptActionAvailable = true; promptTargetAction = 2
                }
                if (phase == GamePhase.FREE_ROAM && doorCooldown <= 0f && ex < 2.2f && ez < 2.2f) {
                    startZoneTransition(GameZone.BAXTER_PENTHOUSE, fly = false, banner = "TORRE BAXTER • SALÓN PRINCIPAL")
                }
            }
            GameZone.LATVERIA_CITY -> {
                val distGate = Math3D.dist(playerX, playerY, playerZ, LatveriaLayout.DOOM_GATE_X, LatveriaLayout.DOOM_GATE_Y + 6f, LatveriaLayout.DOOM_GATE_Z)
                if (distGate < 26f) {
                    doorPrompt = "ENTRAR AL CASTILLO DE DR. DOOM"; promptActionAvailable = true; promptTargetAction = 5
                }
                if (doorCooldown <= 0f && distGate < LatveriaLayout.DOOM_GATE_RADIUS + (if (isFlyingFantasticar) 10f else 2f)) {
                    if (phase == GamePhase.PLAYING && missionAct == 2) {
                        activeIntroSlot = IntroSlot.CASTLE_DOOM_INTRO
                        doomIntroActive = true
                        phase = GamePhase.INTRO_VIDEO
                        isFlyingFantasticar = false
                        emitHud()
                    } else {
                        startZoneTransition(GameZone.DOOM_CASTLE_INTERIOR, fly = false, banner = "CASTILLO DE DR. DOOM • SALÓN DEL TRONO")
                    }
                    return
                }
                // Ground-level border in Latveria opens Baxter/Latveria picker cleanly!
                if (phase == GamePhase.FREE_ROAM && doorCooldown <= 0f && playerY < 32f && (abs(playerX) >= 184f || abs(playerZ) >= 184f)) {
                    travelPickerMode = 0
                    travelPickerOpen = true
                    emitHud()
                }
            }
            GameZone.DOOM_CASTLE_INTERIOR -> {
                val distThrone = Math3D.dist(playerX, playerY, playerZ, LatveriaLayout.THRONE_X, LatveriaLayout.THRONE_Y, LatveriaLayout.THRONE_Z)
                if (phase == GamePhase.PLAYING && missionAct == 2 && distThrone < 6.4f) {
                    // Transition seamlessly into Act 3 Step 1 (Doctor Doom playable + Reed Richards AI ally -> Doom Lab!)
                    beginAct3Step1DoomLab()
                    return
                }
                if (phase == GamePhase.PLAYING && missionAct == 3 && storyStep == 1) {
                    val dLab = Math3D.dist(playerX, 0f, playerZ, LatveriaLayout.LAB_CONSOLE_X, 0f, LatveriaLayout.LAB_CONSOLE_Z)
                    if (dLab < 6.2f) {
                        doorPrompt = "ACTIVAR LABORATORIO"; promptActionAvailable = true; promptTargetAction = 15
                    }
                    if (doorCooldown <= 0f && dLab < 3.6f) {
                        completeDoomLabEvent()
                        return
                    }
                }
                if (phase == GamePhase.FREE_ROAM) {
                    val ex = abs(playerX - LatveriaLayout.DOOM_INT_EXIT_X)
                    val ez = abs(playerZ - LatveriaLayout.DOOM_INT_EXIT_Z)
                    if (ex < 4.5f && ez < 4.0f) {
                        doorPrompt = "SALIR A LATVERIA"; promptActionAvailable = true; promptTargetAction = 6
                    }
                    if (doorCooldown <= 0f && ex < 2.6f && ez < 1.8f) {
                        startZoneTransition(GameZone.LATVERIA_CITY, fly = false, banner = "LATVERIA")
                    }
                }
            }
            GameZone.EARTH_616_CITY -> {
                val dx = abs(playerX - AvengersInteriorLayout.EXT_DOOR_X)
                val dz = abs(playerZ - AvengersInteriorLayout.EXT_DOOR_Z)
                if (dx < 8.5f && dz < 8.5f && playerY < 8f) {
                    doorPrompt = "TORRE NEW AVENGERS • ENTRAR"; promptActionAvailable = true; promptTargetAction = 9
                }
                if (doorCooldown <= 0f && dx < 3.6f && dz < 3.2f && playerY < 5.5f) {
                    startZoneTransition(GameZone.AVENGERS_INTERIOR, fly = false, banner = "TORRE NEW AVENGERS • INTERIOR")
                }
                // Act 4 big spaceship boarding (either flying close to ship in sky OR stepping into beacon below!)
                val shipDist = Math3D.dist(playerX, playerY, playerZ, Earth616Layout.BIG_SHIP_X, Earth616Layout.BIG_SHIP_Y, Earth616Layout.BIG_SHIP_Z)
                val beaconDist = sqrt((playerX - Earth616Layout.BIG_SHIP_BEACON_X) * (playerX - Earth616Layout.BIG_SHIP_BEACON_X) + (playerZ - Earth616Layout.BIG_SHIP_BEACON_Z) * (playerZ - Earth616Layout.BIG_SHIP_BEACON_Z))
                if (shipDist < Earth616Layout.BIG_SHIP_BOARD_DIST || (beaconDist < 6.8f && playerY < 6f)) {
                    doorPrompt = "ABORDAR NAVE GRANDE"; promptActionAvailable = true; promptTargetAction = 19
                    if (doorCooldown <= 0f && (shipDist < 9.5f || (beaconDist < 2.2f && playerY < 3f))) {
                        startZoneTransition(GameZone.BIG_SHIP_INTERIOR, fly = false, banner = "NAVE ESTELAR • ¡LA MOLE!")
                    }
                }
            }
            GameZone.BIG_SHIP_INTERIOR -> {
                if (!thingBoss.active && !act4CutsceneActive) {
                    val dx = abs(playerX - Earth616Layout.SHIP_INT_EXIT_X)
                    val dz = abs(playerZ - Earth616Layout.SHIP_INT_EXIT_Z)
                    if (dx < 4.5f && dz < 4.0f) {
                        doorPrompt = "VOLVER A TIERRA-616"; promptActionAvailable = true; promptTargetAction = 20
                    }
                }
            }
            GameZone.AVENGERS_INTERIOR -> {
                val dx = abs(playerX - AvengersInteriorLayout.EXIT_X)
                val dz = abs(playerZ - AvengersInteriorLayout.EXIT_Z)
                if (dx < 5.0f && dz < 4.5f) {
                    doorPrompt = "SALIR A MANHATTAN"; promptActionAvailable = true; promptTargetAction = 10
                }
                if (doorCooldown <= 0f && dx < 2.8f && dz < 2.0f) {
                    startZoneTransition(GameZone.EARTH_616_CITY, fly = false, banner = "TIERRA-616 • MANHATTAN")
                }
            }
            GameZone.EARTH_10005_MANSION -> {
                val dx = abs(playerX - Earth10005Layout.DOOR_X)
                val dz = abs(playerZ - Earth10005Layout.DOOR_Z)
                if (dx < 8.0f && dz < 8.0f && playerY < 8f) {
                    doorPrompt = "MANSIÓN X • ENTRAR"; promptActionAvailable = true; promptTargetAction = 11
                }
                if (doorCooldown <= 0f && dx < 3.4f && dz < 3.2f && playerY < 5.5f) {
                    startZoneTransition(GameZone.X_MANSION_INTERIOR, fly = false, banner = "MANSIÓN X • INTERIOR DESTRUIDO")
                    return
                }
                // Edge of X-Mansion grounds opens Travel Picker (Mansión X ↔ Zona de los Centinelas)
                if (doorCooldown <= 0f && playerY < 26f && (abs(playerX) >= 112f || abs(playerZ) >= 112f)) {
                    travelPickerMode = 1
                    travelPickerOpen = true
                    emitHud()
                }
            }
            GameZone.X_MANSION_INTERIOR -> {
                val dx = abs(playerX - Earth10005Layout.INT_EXIT_X)
                val dz = abs(playerZ - Earth10005Layout.INT_EXIT_Z)
                if (dx < 5.0f && dz < 4.2f) {
                    doorPrompt = "SALIR A MANSIÓN X"; promptActionAvailable = true; promptTargetAction = 12
                }
                if (doorCooldown <= 0f && dx < 2.8f && dz < 2.0f) {
                    startZoneTransition(GameZone.EARTH_10005_MANSION, fly = false, banner = "MANSIÓN X • EXTERIOR")
                }
            }
            GameZone.SENTINEL_ZONE -> {
                if (doorCooldown <= 0f && playerY < 28f && (abs(playerX) >= 104f || abs(playerZ) >= 104f)) {
                    travelPickerMode = 1
                    travelPickerOpen = true
                    emitHud()
                }
            }
            GameZone.EARTH_1127_CITY, GameZone.SPACE -> Unit
        }
    }

    private fun updateSwingCandidate() {
        if (!canPlayerSwingNow() || isFlyingFantasticar) {
            previewAnchorValid = false
            return
        }
        val activeAnchors = when (activeZone) {
            GameZone.EARTH_828_CITY -> Earth828Layout.anchors
            GameZone.EARTH_616_CITY -> Earth616Layout.anchors
            GameZone.LATVERIA_CITY -> LatveriaLayout.anchors
            GameZone.EARTH_10005_MANSION -> Earth10005Layout.mansionAnchors
            GameZone.SENTINEL_ZONE -> Earth10005Layout.sentinelAnchors
            GameZone.BATTLEWORLD_SURFACE -> emptyList()
            else -> WorldLayout.anchors
        }
        val arenaHalfX = when (activeZone) {
            GameZone.EARTH_616_CITY -> Earth616Layout.ARENA_HALF
            GameZone.LATVERIA_CITY -> LatveriaLayout.ARENA_HALF
            GameZone.EARTH_10005_MANSION -> Earth10005Layout.MANSION_ARENA_HALF
            GameZone.SENTINEL_ZONE -> Earth10005Layout.SENTINEL_ARENA_HALF
            GameZone.BATTLEWORLD_SURFACE -> BattleworldLayout.HALF_X - 24f
            else -> Earth828Layout.ARENA_HALF
        }
        val arenaHalfZ = when (activeZone) {
            GameZone.BATTLEWORLD_SURFACE -> BattleworldLayout.HALF_Z - 24f
            else -> arenaHalfX
        }
        val fwdX = Math3D.sinD(camYaw)
        val fwdZ = Math3D.cosD(camYaw)
        var bestScore = Float.NEGATIVE_INFINITY
        var found: SwingAnchor? = null

        for (a in activeAnchors) {
            val dx = a.x - playerX; val dy = a.y - playerY; val dz = a.z - playerZ
            val distSq = dx * dx + dy * dy + dz * dz
            if (distSq < 30f || distSq > 64f * 64f || dy < 2.5f) continue
            val dist = sqrt(distSq)
            val forwardDot = (dx * fwdX + dz * fwdZ) / dist
            val sc = forwardDot * 2.1f - dist * 0.022f + (dy * 0.03f)
            if (sc > bestScore) {
                bestScore = sc; found = a
            }
        }
        if (found != null) {
            previewAnchorValid = true
            previewAnchorX = found.x; previewAnchorY = found.y; previewAnchorZ = found.z
        } else {
            previewAnchorValid = true
            previewAnchorX = Math3D.clamp(playerX + fwdX * 14f, -arenaHalfX + 8f, arenaHalfX - 8f)
            previewAnchorY = (playerY + 20f).coerceAtMost(60f)
            previewAnchorZ = Math3D.clamp(playerZ + fwdZ * 14f, -arenaHalfZ + 8f, arenaHalfZ - 8f)
        }
    }

    private fun stepPlayerPhysics(dt: Float) {
        val mx = inputMoveX.coerceIn(-1f, 1f)
        val my = inputMoveY.coerceIn(-1f, 1f)
        val fwdX = Math3D.sinD(camYaw)
        val fwdZ = Math3D.cosD(camYaw)
        val rightX = -Math3D.cosD(camYaw)
        val rightZ = Math3D.sinD(camYaw)

        val moveDirX = fwdX * (-my) + rightX * mx
        val moveDirZ = fwdZ * (-my) + rightZ * mx
        val moveMag = sqrt(moveDirX * moveDirX + moveDirZ * moveDirZ).coerceAtMost(1f)
        val normMoveX = if (moveMag > 0.05f) moveDirX / moveMag else 0f
        val normMoveZ = if (moveMag > 0.05f) moveDirZ / moveMag else 0f

        val heroFlies = isFlyingHeroActive()
        if (pendingSpecial) {
            pendingSpecial = false
            handleSpecialPower(fwdX, fwdZ)
        }

        if (heroFlies) {
            isSwinging = false
            // Smooth 3D flight for flying heroes (Johnny Flame-On, Magneto, Sentry/Void, Thor, Steve Rogers, Sam Wilson, Professor X hoverchair)!
            var flyClimb = 0f
            if (swingHeld) flyClimb = if (selectedCharacter == PlayableCharacter.PROFESSOR_X) 9.5f else 13.5f
            if (pendingJump) {
                pendingJump = false
                flyClimb = if (selectedCharacter == PlayableCharacter.PROFESSOR_X) 11f else 17f
                velY = if (selectedCharacter == PlayableCharacter.PROFESSOR_X) 9f else 14f
                val (pr, pg, pb) = when {
                    selectedCharacter == PlayableCharacter.JOHNNY_STORM -> Triple(1.0f, 0.52f, 0.08f)
                    selectedCharacter == PlayableCharacter.SENTRY && isVoidForm -> Triple(0.08f, 0.05f, 0.14f)
                    selectedCharacter == PlayableCharacter.SENTRY -> Triple(1.0f, 0.84f, 0.22f)
                    selectedCharacter == PlayableCharacter.THOR && isOdinPower -> Triple(1.0f, 0.84f, 0.18f)
                    selectedCharacter == PlayableCharacter.THOR || selectedCharacter == PlayableCharacter.STEVE_ROGERS -> Triple(0.28f, 0.82f, 1.0f)
                    selectedCharacter == PlayableCharacter.PROFESSOR_X -> Triple(0.95f, 0.86f, 0.22f)
                    selectedCharacter == PlayableCharacter.SAM_WILSON -> Triple(0.82f, 0.88f, 0.96f)
                    else -> Triple(0.72f, 0.24f, 0.96f)
                }
                spawnBurst(playerX, playerY + 0.5f, playerZ, pr, pg, pb, 7, 5f)
            }
            if (!grounded && !swingHeld) flyClimb = if (selectedCharacter == PlayableCharacter.PROFESSOR_X) 0f else -1.2f
            val effFly = effectiveChar()
            val flySpeed = when (effFly) {
                PlayableCharacter.SENTRY -> if (isVoidForm) 33f else 31f
                PlayableCharacter.JOHNNY_STORM -> 29f
                PlayableCharacter.THOR -> if (isOdinPower) 32f else 28f
                PlayableCharacter.DR_STRANGE -> if (isStrangeSupreme) 33f else 28f
                PlayableCharacter.LOKI -> if (isLokiGolden) 32f else 26f
                PlayableCharacter.MOON_KNIGHT -> 27f
                PlayableCharacter.KANG -> 29f
                PlayableCharacter.SAM_WILSON -> 28f
                PlayableCharacter.STEVE_ROGERS -> 25f
                PlayableCharacter.PROFESSOR_X -> 17.5f
                else -> 24f
            }
            velX = Math3D.damp(velX, normMoveX * flySpeed * moveMag, 6.2f, dt)
            velZ = Math3D.damp(velZ, normMoveZ * flySpeed * moveMag, 6.2f, dt)
            velY = Math3D.damp(velY, flyClimb, 5.5f, dt)
            playerX += velX * dt
            val maxFlyY = if (activeZone == GameZone.BATTLEWORLD_SURFACE) BattleworldLayout.MAX_SKY_Y else 500f
            val minFlyY = when {
                activeZone == GameZone.BATTLEWORLD_SURFACE -> maxOf(BattleworldLayout.getGroundHeight(playerX, playerZ), BattleworldLayout.WATER_Y) + 0.15f
                selectedCharacter == PlayableCharacter.PROFESSOR_X -> 0.55f
                else -> 0.0f
            }
            playerY = (playerY + velY * dt).coerceIn(minFlyY, maxFlyY)
            playerZ += velZ * dt
            isSwimming = false
            if (playerY > minFlyY + 0.35f) grounded = false
            if (moveMag > 0.08f && punchTimer <= 0f) {
                playerYaw = Math3D.lerpAngleDeg(playerYaw, Math3D.yawFromDir(normMoveX, normMoveZ), dt * 11f)
            }
            // Fiery aura trail for Human Torch!
            if (selectedCharacter == PlayableCharacter.JOHNNY_STORM && isFlameOn) {
                flameTrailAccum += dt
                if (flameTrailAccum >= 0.045f) {
                    flameTrailAccum = 0f
                    spawnBurst(playerX, playerY + 0.9f, playerZ, 1.0f, 0.58f, 0.12f, 2, 2.2f)
                }
            }
        } else {
            // Fixed web-swing for ALL 4 Spider-Men + GLB WEB_SWING:
            // - Uses swingReleaseCooldown so tapping/spamming can NEVER fly
            // - Tracks swingDuration and only grants modest upward arc release after a real swing
            val effSwing = effectiveChar()
            val isMiles = effSwing == PlayableCharacter.SPIDER_MILES
            if (canPlayerSwingNow() && swingHeld && !prevSwingHeld && swingReleaseCooldown <= 0f) {
                isSwinging = true
                swingDuration = 0f
                swingAnchorX = previewAnchorX; swingAnchorY = previewAnchorY; swingAnchorZ = previewAnchorZ
                val d = Math3D.dist(playerX, playerY + 1.2f, playerZ, swingAnchorX, swingAnchorY, swingAnchorZ)
                swingRopeLen = Math3D.clamp(d * 0.90f, 8.5f, 34f)
                if (grounded) { grounded = false; velY = 5.5f }
                val boostDirX = if (moveMag > 0.1f) normMoveX else fwdX
                val boostDirZ = if (moveMag > 0.1f) normMoveZ else fwdZ
                val initImpulse = if (isMiles) 11.5f else 7.2f
                velX += boostDirX * initImpulse; velZ += boostDirZ * initImpulse
                squashY = 1.12f; squashVelY = 0.4f
                audio.playThwip()
                spawnBurst(playerX, playerY + 1.4f, playerZ, 0.88f, 0.93f, 1f, 7, 4.5f)
            } else if (!swingHeld && prevSwingHeld && isSwinging) {
                isSwinging = false
                swingReleaseCooldown = 0.42f
                val horizSp = sqrt(velX * velX + velZ * velZ)
                if (swingDuration >= 0.24f && horizSp >= 7.0f) {
                    velY = velY.coerceIn(2.0f, 8.5f)
                    val mult = if (isMiles) 1.16f else 1.08f
                    velX *= mult; velZ *= mult
                    flipTimer = 0.55f
                    audio.playJump()
                } else {
                    velY = velY.coerceAtMost(4.5f)
                }
                swingDuration = 0f
                jumpsLeft = 1
                squashY = 1.14f; squashVelY = 0.45f
            } else if (effSwing == PlayableCharacter.DR_DOOM && swingHeld && !grounded && velY < -2.2f) {
                // Dr. Doom mystic cape glide!
                velY = -2.2f
            } else if (!canPlayerSwingNow()) {
                isSwinging = false
            }

            if (pendingJump) {
                pendingJump = false
                val hasSuperJump = hasCustomPower(CustomPower.SUPER_JUMP) ||
                    ((selectedCharacter == PlayableCharacter.CUSTOM_GLB || selectedCharacter == PlayableCharacter.ANT_MAN) && customSizeMode == 1)
                val effJump = effectiveChar()
                val baseJump = when {
                    hasSuperJump -> 23.5f
                    effJump == PlayableCharacter.HULK_MAESTRO -> if (isHulk100) 32.5f else 27.0f
                    effJump == PlayableCharacter.HULK -> if (isHulk100) 30.8f else 25.5f
                    effJump == PlayableCharacter.RED_HULK -> if (isHulk100) 28.4f else 23.5f
                    effJump == PlayableCharacter.VENOM -> 25.0f
                    effJump == PlayableCharacter.THANOS -> 23.0f
                    effJump == PlayableCharacter.BEAST -> 23.8f
                    effJump == PlayableCharacter.SHANG_CHI -> 22.8f
                    effJump == PlayableCharacter.SHURI -> if (isShuriSurge) 22.5f else 18.8f
                    effJump == PlayableCharacter.NIGHTCRAWLER -> 20.4f
                    effJump == PlayableCharacter.SPIDER_ANDREW -> if (isSpiderBoost) 21.5f else 18.2f
                    effJump == PlayableCharacter.SPIDER_TOM || effJump == PlayableCharacter.SPIDER_MILES -> if (isSpiderBoost) 20.5f else 17.6f
                    effJump == PlayableCharacter.MYSTIQUE -> 17.8f
                    effJump == PlayableCharacter.YELENA -> 18.6f
                    effJump == PlayableCharacter.BEN_GRIMM -> 19.2f // Moderate super-jump for The Thing
                    effJump == PlayableCharacter.RED_GUARDIAN || effJump == PlayableCharacter.BUCKY -> 16.5f // Super-soldier leap
                    effJump == PlayableCharacter.REED_RICHARDS -> 16.8f // Bouncy elastic leap
                    else -> 14.2f
                }
                val doubleJumpImpulse = when {
                    hasSuperJump -> 21.0f
                    selectedCharacter == PlayableCharacter.HULK_MAESTRO -> if (isHulk100) 28.5f else 24.0f
                    selectedCharacter == PlayableCharacter.HULK -> if (isHulk100) 26.8f else 22.8f
                    selectedCharacter == PlayableCharacter.RED_HULK -> if (isHulk100) 24.6f else 21.0f
                    selectedCharacter == PlayableCharacter.VENOM -> 22.4f
                    selectedCharacter == PlayableCharacter.THANOS -> 20.5f
                    selectedCharacter == PlayableCharacter.BEAST -> 21.2f
                    selectedCharacter == PlayableCharacter.SHANG_CHI -> 20.5f
                    selectedCharacter == PlayableCharacter.YELENA -> 17.6f
                    selectedCharacter == PlayableCharacter.BEN_GRIMM -> 17.5f
                    selectedCharacter == PlayableCharacter.RED_GUARDIAN || selectedCharacter == PlayableCharacter.BUCKY -> 15.8f
                    selectedCharacter == PlayableCharacter.REED_RICHARDS -> 16.2f
                    else -> 15.5f
                }
                if (isSwinging) {
                    isSwinging = false
                    velY = baseJump + 2.2f; velX *= 1.2f; velZ *= 1.2f
                    flipTimer = 0.72f; jumpsLeft = 1
                    squashY = 1.19f; squashVelY = 0.65f
                    audio.playJump()
                    spawnBurst(playerX, playerY + 0.8f, playerZ, 0.9f, 0.95f, 1f, 8, 5f)
                } else if (grounded || jumpsLeft > 0) {
                    val doubleJump = !grounded
                    grounded = false
                    velY = if (doubleJump) doubleJumpImpulse else baseJump
                    if (doubleJump) flipTimer = 0.60f
                    squashY = if (doubleJump) 1.20f else 1.17f
                    squashVelY = 0.55f
                    jumpsLeft = (jumpsLeft - 1).coerceAtLeast(0)
                    audio.playJump()
                    spawnBurst(playerX, playerY + 0.15f, playerZ, 0.78f, 0.76f, 0.72f, 6, 3.8f)
                }
            }
        }
        prevSwingHeld = swingHeld

        if (pendingPunch) {
            pendingPunch = false
            if (punchCooldown <= 0f) performPunch(fwdX, fwdZ)
        }

        // Web-Zip / Lightning Sky Strike / Multiverse Portals (Loki & Strange) / Quick Dash
        if (pendingZip) {
            pendingZip = false
            val effZip = effectiveChar()
            if (effZip == PlayableCharacter.LOKI) {
                if (zipCooldown <= 0f) {
                    zipCooldown = 1.1f
                    spawnMultiversePortal(isTvaYellow = true)
                }
            } else if (effZip == PlayableCharacter.DR_STRANGE) {
                if (zipCooldown <= 0f) {
                    zipCooldown = 0.9f
                    isStrangeShield = !isStrangeShield
                    spawnMultiversePortal(isTvaYellow = false)
                }
            } else if (effZip == PlayableCharacter.THOR || effZip == PlayableCharacter.STEVE_ROGERS) {
                if (zipCooldown <= 0f) {
                    zipCooldown = 1.0f
                    val isGold = (effZip == PlayableCharacter.THOR && isOdinPower)
                    val boss = activeBoss()
                    val tx: Float; val tz: Float; val ty: Float
                    if (boss != null && distPlayer(boss.x, boss.y, boss.z) < 42f) {
                        tx = boss.x; ty = boss.y; tz = boss.z
                        boss.stunTimer = (boss.stunTimer + 0.95f).coerceAtMost(2.2f)
                        damageBoss(boss, if (isGold) 32f else 22f, fwdX, fwdZ, knockback = 12f)
                    } else {
                        tx = playerX + fwdX * 12f; ty = 0f; tz = playerZ + fwdZ * 12f
                    }
                    summonSkyLightning(tx, ty, tz, isGold)
                }
            } else if (zipCooldown <= 0f) {
                zipCooldown = 1.2f
                zipVisualTimer = 0.28f
                isSwinging = false; grounded = false
                val targetBoss = activeBoss()
                val tx: Float; val ty: Float; val tz: Float
                when {
                    targetBoss != null && distPlayer(targetBoss.x, targetBoss.y + 1.1f, targetBoss.z) < 38f -> {
                        tx = targetBoss.x; ty = targetBoss.y + 1.5f; tz = targetBoss.z
                    }
                    bombPhaseActive || (onAlternatePlanet && playerZ < -50f) -> {
                        tx = bombX; ty = bombY + 1.8f; tz = bombZ
                    }
                    playerY > 8f && fwdZ < -0.25f -> {
                        tx = playerX + fwdX * 16f
                        ty = playerY + 14f
                        tz = playerZ + fwdZ * 16f
                    }
                    else -> {
                        tx = playerX + fwdX * 18f
                        ty = (playerY + 5.5f).coerceAtLeast(4f)
                        tz = playerZ + fwdZ * 18f
                    }
                }
                zipTargetX = tx; zipTargetY = ty; zipTargetZ = tz
                val dx = tx - playerX; val dy = ty - playerY; val dz = tz - playerZ
                val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1f)
                velX = (dx / len) * 32f
                velY = ((dy / len) * 26f).coerceAtLeast(7.5f)
                velZ = (dz / len) * 32f
                playerYaw = Math3D.yawFromDir(dx, dz)
                flipTimer = 0.35f; camShake = 0.20f
                squashY = 1.20f; squashVelY = 0.5f
                audio.playZip()
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.90f, 0.96f, 1f, 10, 6f)
            }
        }

        if (pendingWebShot) {
            pendingWebShot = false
            if (selectedCharacter == PlayableCharacter.SAM_WILSON) {
                launchOrRecallShield(fwdX, fwdZ)
            } else if (webCooldown <= 0f) {
                webCooldown = when (selectedCharacter) {
                    PlayableCharacter.DEADPOOL, PlayableCharacter.RED_GUARDIAN, PlayableCharacter.BUCKY -> 0.16f
                    PlayableCharacter.AVA_STARR -> 0.22f
                    PlayableCharacter.YELENA -> 0.20f
                    PlayableCharacter.JOHNNY_STORM -> 0.24f
                    PlayableCharacter.SUE_STORM -> 0.30f
                    PlayableCharacter.THOR, PlayableCharacter.STEVE_ROGERS -> 0.26f
                    PlayableCharacter.PROFESSOR_X -> 0.32f
                    PlayableCharacter.SENTRY -> if (isVoidForm) 0.20f else 0.26f
                    PlayableCharacter.SHANG_CHI -> 0.24f
                    PlayableCharacter.NAMOR -> 0.22f
                    PlayableCharacter.CYCLOPS -> 0.18f
                    else -> 0.26f
                }
                firePlayerWebShot(fwdX, fwdZ)
            }
        }

        if (!heroFlies) {
            if (isSwinging) {
                swingDuration += dt
                val isMilesSwing = effectiveChar() == PlayableCharacter.SPIDER_MILES
                velY += -23f * dt
                val tx = if (moveMag > 0.1f) normMoveX else fwdX * 0.65f
                val tz = if (moveMag > 0.1f) normMoveZ else fwdZ * 0.65f
                val push = if (isMilesSwing) 27f else 20f
                velX += tx * push * dt; velZ += tz * push * dt
                playerX += velX * dt; playerY += velY * dt; playerZ += velZ * dt

                val rx = playerX - swingAnchorX; val ry = playerY + 1.4f - swingAnchorY; val rz = playerZ - swingAnchorZ
                val dist = sqrt(rx * rx + ry * ry + rz * rz).coerceAtLeast(0.01f)
                if (dist > swingRopeLen) {
                    val nx = rx / dist; val ny = ry / dist; val nz = rz / dist
                    playerX = swingAnchorX + nx * swingRopeLen
                    playerY = swingAnchorY + ny * swingRopeLen - 1.4f
                    playerZ = swingAnchorZ + nz * swingRopeLen
                    val vDotN = velX * nx + velY * ny + velZ * nz
                    if (vDotN > 0f) { velX -= vDotN * nx; velY -= vDotN * ny; velZ -= vDotN * nz }
                }
                if (playerY < 2.2f && swingRopeLen > 7f) {
                    swingRopeLen -= dt * 6f
                    if (velY < 3f) velY += 16f * dt
                }
                val maxSwingSp = if (isMilesSwing) 42f else 33f
                val sp = sqrt(velX * velX + velY * velY + velZ * velZ)
                if (sp > maxSwingSp) {
                    val s = maxSwingSp / sp; velX *= s; velY *= s; velZ *= s
                }
                if (sp > 2.5f) playerYaw = Math3D.lerpAngleDeg(playerYaw, Math3D.yawFromDir(velX, velZ), dt * 9f)
            } else {
                val effSpd = effectiveChar()
                val baseSpeed = when (effSpd) {
                    PlayableCharacter.VENOM -> if (isVenomSpeedBoost) 25.5f else 19.6f
                    PlayableCharacter.HULK_MAESTRO -> if (isHulk100) 22.4f else 16.8f
                    PlayableCharacter.HULK -> if (isHulk100) 21.2f else 16.0f
                    PlayableCharacter.RED_HULK -> if (isHulk100) 20.2f else 15.4f
                    PlayableCharacter.THANOS -> 16.0f
                    PlayableCharacter.NIGHTCRAWLER -> 22.8f
                    PlayableCharacter.SHURI -> if (isShuriSurge) 23.4f else 18.8f
                    PlayableCharacter.SPIDER_MILES -> if (isSpiderBoost) 21.4f else 17.8f
                    PlayableCharacter.SPIDER_ANDREW -> if (isSpiderBoost) 22.0f else 17.4f
                    PlayableCharacter.SPIDER_TOM -> if (isSpiderBoost) 20.0f else 16.6f
                    PlayableCharacter.MYSTIQUE -> 17.6f
                    PlayableCharacter.GHOST_RIDER -> 17.2f
                    PlayableCharacter.YELENA -> 17.6f
                    PlayableCharacter.AVA_STARR -> if (isInvisible) 17.2f else 15.8f
                    PlayableCharacter.BUCKY -> 15.8f
                    PlayableCharacter.ANT_MAN -> if (customSizeMode > 0) 17.0f else if (customSizeMode < 0) 11.5f else 15.2f
                    PlayableCharacter.CYCLOPS -> 16.0f
                    PlayableCharacter.CUSTOM_GLB -> if (hasCustomPower(CustomPower.SYMBIOTE_SPEED) && isVenomSpeedBoost) 24.5f else 15.2f
                    else -> 15.2f
                }
                val targetSpeed = (if (isSwimming) baseSpeed * 0.72f else baseSpeed) * moveMag
                val accel = when {
                    isSwimming -> 7.2f
                    grounded -> 14f
                    else -> 5.8f
                }
                velX = Math3D.damp(velX, normMoveX * targetSpeed, accel, dt)
                velZ = Math3D.damp(velZ, normMoveZ * targetSpeed, accel, dt)
                if (isSwimming) {
                    val swimSurfaceY = BattleworldLayout.WATER_Y - 0.52f
                    if (pendingJump) {
                        pendingJump = false
                        velY = 12.8f
                        isSwimming = false
                        spawnBurst(playerX, BattleworldLayout.WATER_Y + 0.1f, playerZ, 0.58f, 0.88f, 1.0f, 12, 6.5f)
                    } else {
                        velY = Math3D.damp(velY, (swimSurfaceY - playerY) * 6.5f, 8.0f, dt)
                    }
                    if (moveMag > 0.12f) {
                        swimCycle += dt * 7.8f
                        swimSplashAccum += dt
                        if (swimSplashAccum >= 0.14f) {
                            swimSplashAccum = 0f
                            spawnBurst(playerX, BattleworldLayout.WATER_Y + 0.08f, playerZ, 0.72f, 0.94f, 1.0f, 3, 2.2f)
                        }
                    } else {
                        swimCycle += dt * 2.6f
                    }
                } else if (!grounded) {
                    velY += -27f * dt
                }
                playerX += velX * dt; playerY += velY * dt; playerZ += velZ * dt
                if (moveMag > 0.08f && punchTimer <= 0f) {
                    playerYaw = Math3D.lerpAngleDeg(playerYaw, Math3D.yawFromDir(normMoveX, normMoveZ), dt * (if (isSwimming) 8f else 13f))
                }
            }
        }

        // World bounds per active zone
        when (activeZone) {
            GameZone.BAXTER_PENTHOUSE -> {
                val bx = Earth828Layout.INT_HALF_W - 0.9f; val bz = Earth828Layout.INT_HALF_D - 0.9f
                if (playerX < -bx) { playerX = -bx; velX = 0f }
                if (playerX > bx) { playerX = bx; velX = 0f }
                if (playerZ < -bz) { playerZ = -bz; velZ = 0f }
                if (playerZ > bz) { playerZ = bz; velZ = 0f }
            }
            GameZone.BAXTER_GARAGE -> {
                val bx = LatveriaLayout.GARAGE_HALF_W - 0.9f; val bz = LatveriaLayout.GARAGE_HALF_D - 0.9f
                if (playerX < -bx) { playerX = -bx; velX = 0f }
                if (playerX > bx) { playerX = bx; velX = 0f }
                if (playerZ < -bz) { playerZ = -bz; velZ = 0f }
                if (playerZ > bz) { playerZ = bz; velZ = 0f }
            }
            GameZone.STEVE_HOUSE_INTERIOR -> {
                val bx = Earth828Layout.STEVE_INT_HALF_W - 0.9f; val bz = Earth828Layout.STEVE_INT_HALF_D - 0.9f
                if (playerX < -bx) { playerX = -bx; velX = 0f }
                if (playerX > bx) { playerX = bx; velX = 0f }
                if (playerZ < -bz) { playerZ = -bz; velZ = 0f }
                if (playerZ > bz) { playerZ = bz; velZ = 0f }
            }
            GameZone.DOOM_CASTLE_INTERIOR -> {
                val inLabOpening = playerZ in (LatveriaLayout.LAB_DOOR_MIN_Z + 0.5f)..(LatveriaLayout.LAB_DOOR_MAX_Z - 0.5f)
                val maxX = if (playerX >= LatveriaLayout.LAB_DOOR_X - 0.8f || inLabOpening) LatveriaLayout.LAB_MAX_X - 1.0f else LatveriaLayout.DOOM_INT_HALF_W - 1.0f
                val bx = LatveriaLayout.DOOM_INT_HALF_W - 1.0f
                val minZ = if (playerX >= LatveriaLayout.LAB_DOOR_X - 0.2f) LatveriaLayout.LAB_MIN_Z + 0.9f else -LatveriaLayout.DOOM_INT_HALF_D + 1.0f
                val maxZ = if (playerX >= LatveriaLayout.LAB_DOOR_X - 0.2f) LatveriaLayout.LAB_MAX_Z - 0.9f else LatveriaLayout.DOOM_INT_HALF_D - 1.0f
                if (playerX < -bx) { playerX = -bx; velX = 0f }
                if (playerX > maxX) { playerX = maxX; velX = 0f }
                if (playerZ < minZ) { playerZ = minZ; velZ = 0f }
                if (playerZ > maxZ) { playerZ = maxZ; velZ = 0f }
            }
            GameZone.EARTH_828_CITY -> {
                val bound = Earth828Layout.ARENA_HALF - 4f
                if (playerX < -bound) { playerX = -bound; velX = abs(velX) * 0.3f }
                if (playerX > bound) { playerX = bound; velX = -abs(velX) * 0.3f }
                if (playerZ < -bound) { playerZ = -bound; velZ = abs(velZ) * 0.3f }
                if (playerZ > bound) { playerZ = bound; velZ = -abs(velZ) * 0.3f }
            }
            GameZone.LATVERIA_CITY -> {
                val bound = LatveriaLayout.ARENA_HALF - 4f
                if (playerX < -bound) { playerX = -bound; velX = abs(velX) * 0.3f }
                if (playerX > bound) { playerX = bound; velX = -abs(velX) * 0.3f }
                if (playerZ < -bound) { playerZ = -bound; velZ = abs(velZ) * 0.3f }
                if (playerZ > bound) { playerZ = bound; velZ = -abs(velZ) * 0.3f }
            }
            GameZone.BATTLEWORLD_SURFACE -> {
                val ex = playerX / (BattleworldLayout.HALF_X - 24f)
                val ez = playerZ / (BattleworldLayout.HALF_Z - 24f)
                val d2 = ex * ex + ez * ez
                if (d2 > 1f) {
                    val s = 1f / sqrt(d2)
                    playerX *= s; playerZ *= s
                    velX *= 0.25f; velZ *= 0.25f
                }
                if (playerY > BattleworldLayout.MAX_SKY_Y) {
                    playerY = BattleworldLayout.MAX_SKY_Y
                    if (velY > 0f) velY = 0f
                }
                currentBattleworldDomain = BattleworldLayout.getCurrentDomain(playerX, playerZ).name
            }
            GameZone.EARTH_616_CITY -> {
                val bound = Earth616Layout.ARENA_HALF - 4f
                if (playerX < -bound) { playerX = -bound; velX = abs(velX) * 0.3f }
                if (playerX > bound) { playerX = bound; velX = -abs(velX) * 0.3f }
                if (playerZ < -bound) { playerZ = -bound; velZ = abs(velZ) * 0.3f }
                if (playerZ > bound) { playerZ = bound; velZ = -abs(velZ) * 0.3f }
            }
            GameZone.AVENGERS_INTERIOR -> {
                val bx = AvengersInteriorLayout.HALF_W - 1.0f; val bz = AvengersInteriorLayout.HALF_D - 1.0f
                if (playerX < -bx) { playerX = -bx; velX = 0f }
                if (playerX > bx) { playerX = bx; velX = 0f }
                if (playerZ < -bz) { playerZ = -bz; velZ = 0f }
                if (playerZ > bz) { playerZ = bz; velZ = 0f }
            }
            GameZone.EARTH_10005_MANSION -> {
                val bound = Earth10005Layout.MANSION_ARENA_HALF - 4f
                if (playerX < -bound) { playerX = -bound; velX = abs(velX) * 0.3f }
                if (playerX > bound) { playerX = bound; velX = -abs(velX) * 0.3f }
                if (playerZ < -bound) { playerZ = -bound; velZ = abs(velZ) * 0.3f }
                if (playerZ > bound) { playerZ = bound; velZ = -abs(velZ) * 0.3f }
            }
            GameZone.X_MANSION_INTERIOR -> {
                val bx = Earth10005Layout.INT_HALF_W - 1.0f; val bz = Earth10005Layout.INT_HALF_D - 1.0f
                if (playerX < -bx) { playerX = -bx; velX = 0f }
                if (playerX > bx) { playerX = bx; velX = 0f }
                if (playerZ < -bz) { playerZ = -bz; velZ = 0f }
                if (playerZ > bz) { playerZ = bz; velZ = 0f }
            }
            GameZone.SENTINEL_ZONE -> {
                val bound = Earth10005Layout.SENTINEL_ARENA_HALF - 4f
                if (playerX < -bound) { playerX = -bound; velX = abs(velX) * 0.3f }
                if (playerX > bound) { playerX = bound; velX = -abs(velX) * 0.3f }
                if (playerZ < -bound) { playerZ = -bound; velZ = abs(velZ) * 0.3f }
                if (playerZ > bound) { playerZ = bound; velZ = -abs(velZ) * 0.3f }
            }
            GameZone.EARTH_1127_CITY -> {
                val boundX = WorldLayout.ARENA_HALF - 4f
                if (playerX < -boundX) { playerX = -boundX; velX = abs(velX) * 0.4f }
                if (playerX > boundX) { playerX = boundX; velX = -abs(velX) * 0.4f }
                if (playerZ < -230f) { playerZ = -230f; velZ = abs(velZ) * 0.4f }
                if (playerZ > boundX) { playerZ = boundX; velZ = -abs(velZ) * 0.4f }
            }
            GameZone.BIG_SHIP_INTERIOR -> {
                val bx = Earth616Layout.SHIP_INT_HALF_W - 0.9f; val bz = Earth616Layout.SHIP_INT_HALF_D - 0.9f
                if (playerX < -bx) { playerX = -bx; velX = 0f }
                if (playerX > bx) { playerX = bx; velX = 0f }
                if (playerZ < -bz) { playerZ = -bz; velZ = 0f }
                if (playerZ > bz) { playerZ = bz; velZ = 0f }
            }
            GameZone.SPACE -> Unit
        }
        // Smoothly animate Ant-Man / Custom GLB size scale (-1 = ~1cm tiny, 0 = normal, +1 = +3m giant)
        val targetScale = when {
            selectedCharacter != PlayableCharacter.CUSTOM_GLB && selectedCharacter != PlayableCharacter.ANT_MAN -> 1.0f
            customSizeMode < 0 -> 0.14f
            customSizeMode > 0 -> 2.45f
            else -> 1.0f
        }
        customScaleCurrent += (targetScale - customScaleCurrent) * (dt * 6.5f).coerceAtMost(1f)

        val wasGrounded = grounded
        val fallSpeed = velY
        resolvePlayerCollisions()
        if (!wasGrounded && grounded) {
            jumpsLeft = 2
            if (fallSpeed < -4f) {
                val impact = (-fallSpeed * 0.015f).coerceIn(0.05f, 0.24f)
                squashY = 1f - impact
                squashVelY = -impact * 4.2f
            }
            if (fallSpeed < -14f) {
                landingCrouch = 1f
                camShake = (camShake + 0.3f).coerceAtMost(0.65f)
                spawnBurst(playerX, playerY + 0.1f, playerZ, 0.72f, 0.68f, 0.64f, 12, 6.2f)
                val isHeavyHulk = selectedCharacter == PlayableCharacter.HULK ||
                    selectedCharacter == PlayableCharacter.RED_HULK ||
                    selectedCharacter == PlayableCharacter.HULK_MAESTRO ||
                    (selectedCharacter == PlayableCharacter.CUSTOM_GLB && (hasCustomPower(CustomPower.GAMMA_100) || hasCustomPower(CustomPower.RED_GAMMA_100)))
                if (isHeavyHulk && activeZone != GameZone.SPACE) {
                    val isRed = selectedCharacter == PlayableCharacter.RED_HULK ||
                        (selectedCharacter == PlayableCharacter.CUSTOM_GLB && hasCustomPower(CustomPower.RED_GAMMA_100))
                    val rad = if (isHulk100) 4.4f else 2.8f
                    groundCrackPatches.add(GroundCrackPatch(playerX, playerY + 0.05f, playerZ, rad, rng.nextFloat() * 360f, isRed, 11.0f, 11.0f))
                    if (groundCrackPatches.size > 44) groundCrackPatches.removeAt(0)
                    camShake = (camShake + if (isHulk100) 0.45f else 0.25f).coerceAtMost(0.85f)
                    if (isRed) spawnBurst(playerX, playerY + 0.2f, playerZ, 1.0f, 0.20f, 0.12f, 16, 8f)
                    else spawnBurst(playerX, playerY + 0.2f, playerZ, 0.22f, 1.0f, 0.34f, 16, 8f)
                }
            }
        }
        if (grounded && sqrt(velX * velX + velZ * velZ) > 0.6f) {
            runCycle += dt * sqrt(velX * velX + velZ * velZ) * 1.15f
        }
    }

    private fun handleSpecialPower(fwdX: Float, fwdZ: Float) {
        when (selectedCharacter) {
            PlayableCharacter.JOHNNY_STORM -> {
                isFlameOn = !isFlameOn
                if (isFlameOn) {
                    if (grounded) { grounded = false; velY = 8.5f }
                    camShake = 0.25f
                    spawnBurst(playerX, playerY + 1.2f, playerZ, 1.0f, 0.56f, 0.08f, 22, 10f)
                    showBanner("¡LLAMAS A MÍ!", 1.8f)
                } else {
                    showBanner("FORMA HUMANA", 1.4f)
                }
                audio.playZip()
                emitHud()
            }
            PlayableCharacter.SUE_STORM -> {
                isInvisible = !isInvisible
                forceShieldTimer = 5.5f
                // Also project a large translucent cyan containment dome ahead (or around nearest boss) to trap enemies!
                val boss = activeBoss()
                if (boss != null && distPlayer(boss.x, boss.y, boss.z) < 34f) {
                    forceDome.x = boss.x; forceDome.y = boss.y; forceDome.z = boss.z
                } else {
                    forceDome.x = playerX + fwdX * 8.0f; forceDome.y = playerY; forceDome.z = playerZ + fwdZ * 8.0f
                }
                forceDome.radius = 6.8f
                forceDome.maxLife = 6.0f
                forceDome.life = forceDome.maxLife
                forceDome.active = true
                camShake = 0.22f
                spawnBurst(forceDome.x, forceDome.y + 1.6f, forceDome.z, 0.38f, 0.92f, 1.0f, 22, 9f)
                showBanner(if (isInvisible) "CAMPO DE ENERGÍA + INVIS." else "CAMPO DE ENERGÍA ACTIVO", 1.9f)
                audio.playZip()
                emitHud()
            }
            PlayableCharacter.SENTRY -> {
                isVoidForm = !isVoidForm
                selectedSkinIndex = if (isVoidForm) 1 else 0
                camShake = 0.42f
                if (isVoidForm) {
                    spawnBurst(playerX, playerY + 1.2f, playerZ, 0.08f, 0.06f, 0.14f, 26, 11f)
                    voidTrailPatches.add(VoidShadowPatch(playerX, 0.06f, playerZ, 4.2f, 10f, 10f))
                    showBanner("EL VACÍO DESPERTADO", 2.0f)
                } else {
                    spawnBurst(playerX, playerY + 1.2f, playerZ, 1.0f, 0.85f, 0.20f, 22, 10f)
                    showBanner("SENTRY • LUZ DORADA", 1.8f)
                }
                audio.playBossDefeated()
                emitHud()
            }
            PlayableCharacter.THOR -> {
                // Odin Force toggle: keeps Thor's exact skin, switches lightning between BLUE and GOLDEN YELLOW!
                isOdinPower = !isOdinPower
                camShake = 0.40f
                summonSkyLightning(playerX, playerY, playerZ, isOdinPower)
                showBanner(if (isOdinPower) "PODER DE ODÍN • RAYOS DORADOS" else "TRUENO DE ASGARD • RAYOS AZULES", 2.1f)
                emitHud()
            }
            PlayableCharacter.PROFESSOR_X -> {
                if (specialCooldown > 0f) return
                specialCooldown = 2.0f
                camShake = 0.32f
                audio.playZip()
                spawnBurst(playerX, playerY + 1.6f, playerZ, 0.96f, 0.88f, 0.28f, 26, 13f)
                spawnBurst(playerX, playerY + 1.6f, playerZ, 0.38f, 0.92f, 1.0f, 18, 10f)
                // Psychic pulse stuns nearby bosses & shoves traffic cars back!
                val boss = activeBoss()
                if (boss != null && distPlayer(boss.x, boss.y + 1f, boss.z) < 20f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    boss.stunTimer = (boss.stunTimer + 2.0f).coerceAtMost(2.8f)
                    damageBoss(boss, 18f, dx / d, dz / d, knockback = 14f)
                }
                for (c in activeTrafficCars()) {
                    if (c.grabbed) continue
                    val d = Math3D.dist(playerX, playerY + 1f, playerZ, c.x, c.y, c.z)
                    if (d < 18f && d > 0.05f) {
                        val nx = (c.x - playerX) / d; val nz = (c.z - playerZ) / d
                        c.thrownVx = nx * 24f; c.thrownVy = 9f; c.thrownVz = nz * 24f; c.thrownTimer = 2.0f
                    }
                }
                showBanner("PULSO PSÍQUICO", 1.6f)
                emitHud()
            }
            PlayableCharacter.SAM_WILSON -> {
                if (specialCooldown > 0f) return
                specialCooldown = 1.6f
                camShake = 0.26f
                audio.playZip()
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.85f, 0.92f, 1.0f, 22, 12f)
                val boss = activeBoss()
                if (boss != null && distPlayer(boss.x, boss.y + 1f, boss.z) < 12f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    damageBoss(boss, 20f, dx / d, dz / d, knockback = 18f)
                }
                for (c in activeTrafficCars()) {
                    if (c.grabbed) continue
                    val d = Math3D.dist(playerX, playerY + 1f, playerZ, c.x, c.y, c.z)
                    if (d < 14f && d > 0.05f) {
                        val nx = (c.x - playerX) / d; val nz = (c.z - playerZ) / d
                        c.thrownVx = nx * 22f; c.thrownVy = 8f; c.thrownVz = nz * 22f; c.thrownTimer = 1.8f
                    }
                }
                showBanner("ONDA DE ALAS", 1.4f)
                emitHud()
            }
            PlayableCharacter.MAGNETO -> {
                val cars = activeTrafficCars()
                if (grabbedCarIndex in cars.indices) {
                    val car = cars[grabbedCarIndex]
                    car.grabbed = false
                    car.thrownVx = fwdX * 42f
                    car.thrownVy = 12f
                    car.thrownVz = fwdZ * 42f
                    car.thrownTimer = 2.6f
                    grabbedCarIndex = -1
                    camShake = 0.36f
                    audio.playBossDefeated()
                    spawnBurst(car.x, car.y, car.z, 0.72f, 0.24f, 0.96f, 18, 10f)
                    showBanner("¡AUTO LANZADO!", 1.2f)
                } else {
                    var bestIdx = -1
                    var bestDist = 34f
                    for (i in cars.indices) {
                        val c = cars[i]
                        if (c.grabbed) continue
                        val d = Math3D.dist(playerX, playerY + 1.2f, playerZ, c.x, c.y, c.z)
                        if (d < bestDist) { bestDist = d; bestIdx = i }
                    }
                    if (bestIdx >= 0) {
                        grabbedCarIndex = bestIdx
                        val car = cars[bestIdx]
                        car.grabbed = true
                        car.thrownTimer = 0f
                        camShake = 0.22f
                        audio.playZip()
                        spawnBurst(car.x, car.y, car.z, 0.72f, 0.24f, 0.96f, 14, 7f)
                        showBanner("¡OBJETO MAGNETIZADO!", 1.4f)
                    } else {
                        firePlayerWebShot(fwdX, fwdZ)
                        showBanner("SIN AUTOS CERCA", 1.2f)
                    }
                }
                emitHud()
            }
            PlayableCharacter.BEN_GRIMM, PlayableCharacter.RED_GUARDIAN, PlayableCharacter.BUCKY, PlayableCharacter.BEAST -> {
                if (specialCooldown > 0f) return
                specialCooldown = 2.0f
                camShake = 0.56f
                audio.playBossDefeated()
                val isThingChar = selectedCharacter == PlayableCharacter.BEN_GRIMM
                val isBeastChar = selectedCharacter == PlayableCharacter.BEAST
                val isBuckyChar = selectedCharacter == PlayableCharacter.BUCKY
                val br = if (isBeastChar) 0.22f else if (isBuckyChar) 0.72f else if (isThingChar) 0.96f else 0.88f
                val bg = if (isBeastChar) 0.56f else if (isBuckyChar) 0.78f else if (isThingChar) 0.62f else 0.22f
                val bb = if (isBeastChar) 1.0f else if (isBuckyChar) 0.86f else 0.22f
                spawnBurst(playerX, playerY + 0.3f, playerZ, br, bg, bb, 26, 13f)
                for (c in activeTrafficCars()) {
                    if (c.grabbed) continue
                    val d = Math3D.dist(playerX, playerY, playerZ, c.x, c.y, c.z)
                    if (d < 19f && d > 0.05f) {
                        val nx = (c.x - playerX) / d; val nz = (c.z - playerZ) / d
                        c.thrownVx = nx * 32f; c.thrownVy = 16f; c.thrownVz = nz * 32f; c.thrownTimer = 2.5f
                    }
                }
                val boss = activeBoss()
                if (boss != null && distPlayer(boss.x, boss.y + 1f, boss.z) < 11.5f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    damageBoss(boss, if (isBeastChar) 30f else if (isThingChar) 28f else 22f, dx / d, dz / d, knockback = 22f)
                }
                showBanner(
                    when {
                        isBeastChar -> "¡GOLPE DE BESTIA!"
                        isThingChar -> "¡ES HORA DE PELEAR!"
                        isBuckyChar -> "¡IMPACTO DE BRAZO DE VIBRANIUM!"
                        else -> "¡GOLPE DE GUARDIÁN ROJO!"
                    },
                    1.6f
                )
                emitHud()
            }
            PlayableCharacter.ANT_MAN -> {
                cycleCustomSizeMode()
            }
            PlayableCharacter.AVA_STARR -> {
                if (specialCooldown > 0f) return
                specialCooldown = 2.0f
                isInvisible = true
                avaPhaseTimer = 4.5f
                hurtInvuln = 1.6f
                camShake = 0.16f
                audio.playZip()
                spawnBurst(playerX, playerY + 1.1f, playerZ, 0.90f, 0.24f, 0.28f, 18, 9f)
                spawnBurst(playerX, playerY + 1.1f, playerZ, 0.88f, 0.94f, 1.0f, 14, 7f)
                showBanner("FASE CUÁNTICA • INVISIBLE", 2.0f)
                emitHud()
            }
            PlayableCharacter.YELENA -> {
                if (specialCooldown > 0f) return
                specialCooldown = 1.1f
                performPunch(fwdX, fwdZ)
                performPunch(fwdX, fwdZ)
                spawnBurst(playerX + fwdX * 1.4f, playerY + 1.25f, playerZ + fwdZ * 1.4f, 1.0f, 0.86f, 0.36f, 14, 8f)
                showBanner("¡COMBO RELÁMPAGO!", 1.2f)
                emitHud()
            }
            PlayableCharacter.SHANG_CHI -> {
                if (specialCooldown > 0f) return
                specialCooldown = 1.6f
                camShake = 0.42f
                audio.playBossDefeated()
                val baseYaw = Math3D.yawFromDir(fwdX, fwdZ) * Math3D.DEG_TO_RAD
                for (i in -2..2) {
                    val slot = projectiles.firstOrNull { !it.active } ?: break
                    val ang = baseYaw + i * 0.14f
                    val dx = sin(ang); val dz = cos(ang)
                    slot.x = playerX + dx * 0.9f
                    slot.y = playerY + 1.45f
                    slot.z = playerZ + dz * 0.9f
                    slot.vx = dx * 60f; slot.vy = 1.5f; slot.vz = dz * 60f
                    slot.life = 1.25f; slot.isEnemy = false; slot.kind = 10; slot.active = true
                }
                spawnBurst(playerX + fwdX * 1.1f, playerY + 1.45f, playerZ + fwdZ * 1.1f, 1.0f, 0.80f, 0.18f, 22, 10f)
                showBanner("¡RÁFAGA DE LOS DIEZ ANILLOS!", 1.8f)
                emitHud()
            }
            PlayableCharacter.NAMOR -> {
                if (specialCooldown > 0f) return
                specialCooldown = 2.2f
                camShake = 0.50f
                audio.playBossDefeated()
                val len = sqrt(fwdX * fwdX + fwdZ * fwdZ).coerceAtLeast(0.01f)
                val nx = fwdX / len; val nz = fwdZ / len
                val waveY = if (activeZone == GameZone.LATVERIA_CITY) LatveriaLayout.getExteriorFloorY(playerX, playerZ) else 0f
                tsunamiWave.apply {
                    active = true
                    x = playerX + nx * 3.5f
                    y = waveY
                    z = playerZ + nz * 3.5f
                    dirX = nx
                    dirZ = nz
                    speed = 26f
                    width = 13f
                    height = 5.0f
                    maxLife = 1.9f
                    life = maxLife
                    hitBoss = false
                }
                spawnBurst(tsunamiWave.x, waveY + 1.6f, tsunamiWave.z, 0.24f, 0.86f, 1.0f, 26, 12f)
                showBanner("¡TSUNAMI DE TALOKAN!", 1.9f)
                emitHud()
            }
            PlayableCharacter.DR_DOOM -> {
                if (specialCooldown > 0f) return
                specialCooldown = 1.6f
                camShake = 0.28f
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.16f, 0.96f, 0.44f, 18, 9f)
                firePlayerWebShot(fwdX, fwdZ)
                emitHud()
            }
            PlayableCharacter.CYCLOPS -> {
                if (specialCooldown > 0f) return
                specialCooldown = 1.9f
                cyclopsBeamTimer = 0.85f
                cyclopsBeamDirX = fwdX; cyclopsBeamDirZ = fwdZ
                playerYaw = Math3D.yawFromDir(fwdX, fwdZ)
                camShake = 0.48f
                audio.playBossDefeated()
                spawnBurst(playerX + fwdX * 1.4f, playerY + 1.54f, playerZ + fwdZ * 1.4f, 1.0f, 0.18f, 0.16f, 22, 11f)
                showBanner("¡RÁFAGA ÓPTICA MÁXIMA!", 1.5f)
                emitHud()
            }
            PlayableCharacter.HULK, PlayableCharacter.RED_HULK, PlayableCharacter.HULK_MAESTRO -> {
                isHulk100 = !isHulk100
                selectedSkinIndex = if (isHulk100) 1 else 0
                val isRed = selectedCharacter == PlayableCharacter.RED_HULK
                camShake = if (isHulk100) 0.72f else 0.25f
                audio.playBossDefeated()
                if (isHulk100) {
                    val cr = if (isRed) 1.0f else 0.24f
                    val cg = if (isRed) 0.20f else 1.0f
                    val cb = if (isRed) 0.12f else 0.32f
                    spawnBurst(playerX, playerY + 1.4f, playerZ, cr, cg, cb, 30, 14f)
                    if (activeZone != GameZone.SPACE) {
                        groundCrackPatches.add(GroundCrackPatch(playerX, playerY + 0.05f, playerZ, 4.8f, rng.nextFloat() * 360f, isRed, 13f, 13f))
                        if (groundCrackPatches.size > 44) groundCrackPatches.removeAt(0)
                    }
                    showBanner(
                        when (selectedCharacter) {
                            PlayableCharacter.RED_HULK -> "¡100% FURIA ROJA!"
                            PlayableCharacter.HULK_MAESTRO -> "¡100% MAESTRO SUPREMO!"
                            else -> "¡100% PODER GAMMA!"
                        },
                        2.1f
                    )
                } else {
                    showBanner("MODO NORMAL", 1.3f)
                }
                emitHud()
            }
            PlayableCharacter.VENOM -> {
                isVenomSpeedBoost = !isVenomSpeedBoost
                audio.playZip()
                spawnBurst(playerX, playerY + 1.3f, playerZ, 0.12f, 0.12f, 0.16f, 18, 9f)
                spawnBurst(playerX, playerY + 1.3f, playerZ, 0.92f, 0.95f, 1.0f, 12, 8f)
                showBanner(if (isVenomSpeedBoost) "¡CARRERA SIMBIONTE ACTIVA!" else "VELOCIDAD NORMAL", 1.7f)
                emitHud()
            }
            PlayableCharacter.THANOS -> {
                activateInfinityStone(selectedInfinityStone)
            }
            PlayableCharacter.LOKI -> {
                isLokiGolden = !isLokiGolden
                audio.playBossDefeated()
                spawnBurst(playerX, playerY + 1.3f, playerZ, if (isLokiGolden) 1.0f else 0.16f, if (isLokiGolden) 0.84f else 0.96f, if (isLokiGolden) 0.18f else 0.40f, 26, 11f)
                showBanner(if (isLokiGolden) "¡LOKI DORADO — INMORTAL!" else "MODO DIOS DEL ENGAÑO", 2.1f)
                emitHud()
            }
            PlayableCharacter.GHOST_RIDER -> {
                if (specialCooldown > 0f) return
                specialCooldown = 2.0f
                camShake = 0.50f
                audio.playBossDefeated()
                val dirX = Math3D.sinD(camYaw)
                val dirZ = Math3D.cosD(camYaw)
                fireTornadoes.add(FireTornado(playerX + dirX * 4.5f, playerY, playerZ + dirZ * 4.5f, dirX * 15f, dirZ * 15f, life = 5.5f, radius = 8.5f))
                if (fireTornadoes.size > 4) fireTornadoes.removeAt(0)
                spawnBurst(playerX + dirX * 3f, playerY + 1.2f, playerZ + dirZ * 3f, 1.0f, 0.48f, 0.08f, 26, 11f)
                showBanner("¡REMOLINO DE FUEGO!", 1.8f)
                emitHud()
            }
            PlayableCharacter.MOON_KNIGHT -> {
                if (specialCooldown > 0f) return
                specialCooldown = 1.6f
                camShake = 0.42f
                audio.playBossDefeated()
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.92f, 0.96f, 1.0f, 28, 12f)
                val boss = activeBoss()
                if (boss != null && distPlayer(boss.x, boss.y, boss.z) < 16f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    damageBoss(boss, 30f, dx / d, dz / d, knockback = 14f)
                }
                showBanner("¡BENDICIÓN DE KHONSHU!", 1.8f)
                emitHud()
            }
            PlayableCharacter.SPIDER_TOM, PlayableCharacter.SPIDER_ANDREW -> {
                isSpiderBoost = !isSpiderBoost
                audio.playZip()
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.96f, 0.24f, 0.24f, 20, 8f)
                showBanner(
                    if (isSpiderBoost) {
                        if (selectedCharacter == PlayableCharacter.SPIDER_ANDREW) "¡AGILIDAD Y FUERZA MÁXIMA!" else "¡MODO STARK — FUERZA ACTIVA!"
                    } else "MODO NORMAL",
                    1.8f
                )
                emitHud()
            }
            PlayableCharacter.SPIDER_MILES -> {
                if (specialCooldown > 0f) return
                specialCooldown = 1.6f
                camShake = 0.46f
                audio.playBossDefeated()
                spawnBurst(playerX, playerY + 1.2f, playerZ, 1.0f, 0.78f, 0.14f, 26, 12f)
                spawnBurst(playerX, playerY + 1.2f, playerZ, 1.0f, 0.20f, 0.16f, 14, 9f)
                val boss = activeBoss()
                if (boss != null && distPlayer(boss.x, boss.y, boss.z) < 14f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    damageBoss(boss, 34f, dx / d, dz / d, knockback = 16f)
                    boss.stunTimer = (boss.stunTimer + 1.0f).coerceAtMost(2.2f)
                }
                showBanner("¡GOLPE VENOM ELÉCTRICO!", 1.8f)
                emitHud()
            }
            PlayableCharacter.DR_STRANGE -> {
                isStrangeSupreme = !isStrangeSupreme
                audio.playBossDefeated()
                val cr = if (isStrangeSupreme) 0.68f else 1.0f
                val cg = if (isStrangeSupreme) 0.22f else 0.56f
                val cb = if (isStrangeSupreme) 1.0f else 0.14f
                spawnBurst(playerX, playerY + 1.3f, playerZ, cr, cg, cb, 28, 12f)
                showBanner(if (isStrangeSupreme) "¡DOCTOR STRANGE SUPREMO!" else "MODO HECHICERO", 2.0f)
                emitHud()
            }
            PlayableCharacter.KANG -> {
                if (specialCooldown > 0f) return
                specialCooldown = 2.0f
                camShake = 0.36f
                audio.playZip()
                spawnBurst(playerX, playerY + 1.3f, playerZ, 0.36f, 0.92f, 1.0f, 24, 11f)
                val boss = activeBoss()
                if (boss != null && distPlayer(boss.x, boss.y, boss.z) < 28f) {
                    boss.stunTimer = (boss.stunTimer + 2.4f).coerceAtMost(3.5f)
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    damageBoss(boss, 24f, dx / d, dz / d, knockback = 8f)
                }
                velX = fwdX * 26f; velZ = fwdZ * 26f
                showBanner("¡CONGELACIÓN TEMPORAL!", 1.8f)
                emitHud()
            }
            PlayableCharacter.NIGHTCRAWLER -> {
                if (specialCooldown > 0f) return
                specialCooldown = 0.85f
                spawnBurst(playerX, playerY + 1.1f, playerZ, 0.62f, 0.18f, 0.88f, 22, 9f)
                playerX += fwdX * 14f
                playerZ += fwdZ * 14f
                if (activeZone == GameZone.BATTLEWORLD_SURFACE) {
                    playerX = playerX.coerceIn(-(BattleworldLayout.HALF_X - 24f), BattleworldLayout.HALF_X - 24f)
                    playerZ = playerZ.coerceIn(-(BattleworldLayout.HALF_Z - 24f), BattleworldLayout.HALF_Z - 24f)
                    playerY = maxOf(BattleworldLayout.getGroundHeight(playerX, playerZ), BattleworldLayout.WATER_Y) + 0.1f
                }
                audio.playZip()
                spawnBurst(playerX, playerY + 1.1f, playerZ, 0.62f, 0.18f, 0.88f, 24, 10f)
                showBanner("¡BAMF!", 1.1f)
                emitHud()
            }
            PlayableCharacter.MYSTIQUE -> {
                openMystiqueMenu()
            }
            PlayableCharacter.SHURI -> {
                isShuriSurge = !isShuriSurge
                audio.playBossDefeated()
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.72f, 0.24f, 1.0f, 24, 11f)
                spawnBurst(playerX, playerY + 1.2f, playerZ, 1.0f, 0.82f, 0.20f, 14, 9f)
                showBanner(if (isShuriSurge) "¡SURGE DE VIBRANIO!" else "MODO PANTERA", 1.8f)
                emitHud()
            }
            PlayableCharacter.CUSTOM_GLB -> {
                when {
                    hasCustomPower(CustomPower.SIZE_SHIFT) -> cycleCustomSizeMode()
                    hasCustomPower(CustomPower.OPTIC_MEGA) -> {
                        if (specialCooldown > 0f) return
                        specialCooldown = 1.8f; cyclopsBeamTimer = 0.85f
                        cyclopsBeamDirX = fwdX; cyclopsBeamDirZ = fwdZ
                        playerYaw = Math3D.yawFromDir(fwdX, fwdZ)
                        camShake = 0.45f; audio.playBossDefeated()
                        spawnBurst(playerX + fwdX * 1.4f, playerY + 1.54f, playerZ + fwdZ * 1.4f, 1.0f, 0.18f, 0.16f, 22, 11f)
                        showBanner("¡RÁFAGA ÓPTICA MÁXIMA!", 1.4f); emitHud()
                    }
                    hasCustomPower(CustomPower.FLAME_ON) -> {
                        isFlameOn = !isFlameOn; audio.playZip()
                        spawnBurst(playerX, playerY + 1.2f, playerZ, 1.0f, 0.52f, 0.08f, 18, 9f)
                        showBanner(if (isFlameOn) "¡LLAMAS!" else "NORMAL", 1.2f); emitHud()
                    }
                    hasCustomPower(CustomPower.ODIN_FORCE) -> {
                        isOdinPower = !isOdinPower; audio.playBossDefeated()
                        spawnBurst(playerX, playerY + 1.3f, playerZ, 1.0f, 0.86f, 0.22f, 22, 11f)
                        showBanner(if (isOdinPower) "¡FUERZA DE ODÍN!" else "TRUENO", 1.4f); emitHud()
                    }
                    hasCustomPower(CustomPower.TSUNAMI) -> {
                        if (specialCooldown > 0f) return
                        specialCooldown = 2.0f; camShake = 0.48f; audio.playBossDefeated()
                        val len = sqrt(fwdX * fwdX + fwdZ * fwdZ).coerceAtLeast(0.01f)
                        val nx = fwdX / len; val nz = fwdZ / len
                        tsunamiWave.apply {
                            active = true; x = playerX + nx * 3.5f; y = playerY; z = playerZ + nz * 3.5f
                            dirX = nx; dirZ = nz; speed = 26f; width = 13f; height = 5.0f; maxLife = 1.9f; life = maxLife; hitBoss = false
                        }
                        spawnBurst(tsunamiWave.x, playerY + 1.6f, tsunamiWave.z, 0.24f, 0.86f, 1.0f, 24, 12f)
                        showBanner("¡TSUNAMI!", 1.6f); emitHud()
                    }
                    hasCustomPower(CustomPower.TEN_RINGS) -> {
                        if (specialCooldown > 0f) return
                        specialCooldown = 1.5f; camShake = 0.38f; audio.playBossDefeated()
                        val baseYaw = Math3D.yawFromDir(fwdX, fwdZ) * Math3D.DEG_TO_RAD
                        for (i in -2..2) {
                            val slot = projectiles.firstOrNull { !it.active } ?: break
                            val ang = baseYaw + i * 0.14f
                            val dx = sin(ang); val dz = cos(ang)
                            slot.x = playerX + dx * 0.9f; slot.y = playerY + 1.45f; slot.z = playerZ + dz * 0.9f
                            slot.vx = dx * 60f; slot.vy = 1.5f; slot.vz = dz * 60f
                            slot.life = 1.25f; slot.isEnemy = false; slot.kind = 10; slot.active = true
                        }
                        showBanner("¡DIEZ ANILLOS!", 1.4f); emitHud()
                    }
                    hasCustomPower(CustomPower.PHASE_SHIFT) -> {
                        isInvisible = !isInvisible; avaPhaseTimer = if (isInvisible) 4.5f else 0f; hurtInvuln = 1.4f
                        audio.playZip(); spawnBurst(playerX, playerY + 1.1f, playerZ, 0.90f, 0.24f, 0.28f, 18, 9f)
                        showBanner(if (isInvisible) "FASE CUÁNTICA" else "NORMAL", 1.4f); emitHud()
                    }
                    hasCustomPower(CustomPower.RAPID_COMBO) -> {
                        if (specialCooldown > 0f) return
                        specialCooldown = 1.0f; performPunch(fwdX, fwdZ); performPunch(fwdX, fwdZ)
                        spawnBurst(playerX + fwdX * 1.4f, playerY + 1.2f, playerZ + fwdZ * 1.4f, 1.0f, 0.86f, 0.36f, 14, 8f)
                        showBanner("¡COMBO RELÁMPAGO!", 1.2f); emitHud()
                    }
                    hasCustomPower(CustomPower.CLAW_DASH) -> {
                        if (specialCooldown > 0f) return
                        specialCooldown = 1.1f; velX = fwdX * 26f; velZ = fwdZ * 26f; velY = 8f; grounded = false
                        performPunch(fwdX, fwdZ)
                        showBanner("¡SALTO BESTIAL!", 1.1f); emitHud()
                    }
                    hasCustomPower(CustomPower.STRETCH_STRIKE) -> {
                        if (specialCooldown > 0f) return
                        specialCooldown = 1.1f; performPunch(fwdX, fwdZ)
                        spawnBurst(playerX + fwdX * 3.5f, playerY + 1.2f, playerZ + fwdZ * 3.5f, 0.30f, 0.68f, 1.0f, 14, 8f)
                        showBanner("¡GOLPE ELÁSTICO!", 1.1f); emitHud()
                    }
                    hasCustomPower(CustomPower.INVIS_DOME) -> {
                        isInvisible = !isInvisible
                        forceShieldTimer = 5.5f
                        forceDome.x = playerX + fwdX * 7f; forceDome.y = playerY; forceDome.z = playerZ + fwdZ * 7f
                        forceDome.radius = 6.8f; forceDome.maxLife = 5.5f; forceDome.life = 5.5f; forceDome.active = true
                        audio.playZip(); emitHud()
                    }
                    hasCustomPower(CustomPower.SUPER_PUNCH) -> {
                        if (specialCooldown > 0f) return
                        specialCooldown = 1.8f; camShake = 0.56f; audio.playBossDefeated()
                        spawnBurst(playerX, playerY + 0.4f, playerZ, 1.0f, 0.58f, 0.18f, 26, 13f)
                        for (c in activeTrafficCars()) {
                            if (c.grabbed) continue
                            val d = Math3D.dist(playerX, playerY, playerZ, c.x, c.y, c.z)
                            if (d < 18f && d > 0.05f) {
                                val nx = (c.x - playerX) / d; val nz = (c.z - playerZ) / d
                                c.thrownVx = nx * 30f; c.thrownVy = 15f; c.thrownVz = nz * 30f; c.thrownTimer = 2.5f
                            }
                        }
                        emitHud()
                    }
                    hasCustomPower(CustomPower.LIGHTNING) -> {
                        if (specialCooldown > 0f) return
                        specialCooldown = 1.4f
                        summonSkyLightning(playerX + fwdX * 14f, playerY, playerZ + fwdZ * 14f, isGold = false)
                        emitHud()
                    }
                    hasCustomPower(CustomPower.VOID_SHADOW) -> {
                        isVoidForm = !isVoidForm; audio.playZip(); emitHud()
                    }
                    hasCustomPower(CustomPower.GAMMA_100) || hasCustomPower(CustomPower.RED_GAMMA_100) -> {
                        isHulk100 = !isHulk100
                        val isRed = hasCustomPower(CustomPower.RED_GAMMA_100)
                        camShake = if (isHulk100) 0.65f else 0.22f
                        audio.playBossDefeated()
                        spawnBurst(playerX, playerY + 1.4f, playerZ, if (isRed) 1f else 0.24f, if (isRed) 0.2f else 1f, if (isRed) 0.12f else 0.32f, 26, 13f)
                        showBanner(if (isHulk100) "¡100% ACTIVADO!" else "MODO NORMAL", 1.8f)
                        emitHud()
                    }
                    hasCustomPower(CustomPower.TIME_REWIND) -> {
                        activateInfinityStone(4)
                    }
                    hasCustomPower(CustomPower.INFINITY_GAUNTLET) -> {
                        selectedInfinityStone = (selectedInfinityStone + 1) % 6
                        activateInfinityStone(selectedInfinityStone)
                    }
                    hasCustomPower(CustomPower.SYMBIOTE_SPEED) -> {
                        isVenomSpeedBoost = !isVenomSpeedBoost
                        audio.playZip()
                        showBanner(if (isVenomSpeedBoost) "¡CARRERA SIMBIONTE!" else "VELOCIDAD NORMAL", 1.5f)
                        emitHud()
                    }
                    else -> firePlayerWebShot(fwdX, fwdZ)
                }
            }
            else -> {
                pendingZip = true
            }
        }
    }

    private fun performPunch(fwdX: Float, fwdZ: Float) {
        isSwinging = false
        val isYelena = selectedCharacter == PlayableCharacter.YELENA
        punchCooldown = when {
            isYelena -> 0.14f
            selectedCharacter == PlayableCharacter.BEN_GRIMM || selectedCharacter == PlayableCharacter.BEAST -> 0.32f
            else -> 0.28f
        }
        punchTimer = if (isYelena) 0.16f else 0.24f
        punchComboStep = (punchComboStep % 3) + 1
        punchComboReset = 0.85f
        squashY = 1.09f; squashVelY = 0.45f
        audio.playPunch()

        val effP = effectiveChar()
        val isBigHitter = effP == PlayableCharacter.BEN_GRIMM ||
            effP == PlayableCharacter.RED_GUARDIAN ||
            effP == PlayableCharacter.BUCKY ||
            effP == PlayableCharacter.BEAST ||
            effP == PlayableCharacter.HULK ||
            effP == PlayableCharacter.RED_HULK ||
            effP == PlayableCharacter.HULK_MAESTRO ||
            effP == PlayableCharacter.THANOS ||
            effP == PlayableCharacter.VENOM ||
            effP == PlayableCharacter.GHOST_RIDER ||
            (effP == PlayableCharacter.DR_STRANGE && isStrangeSupreme) ||
            (effP == PlayableCharacter.SHURI && isShuriSurge) ||
            ((effP == PlayableCharacter.SPIDER_TOM || effP == PlayableCharacter.SPIDER_ANDREW) && isSpiderBoost)
        val isShangChi = effP == PlayableCharacter.SHANG_CHI
        val isReed = effP == PlayableCharacter.REED_RICHARDS
        val boss = activeBoss()
        val locked = resolveLockOnTarget()
        val lungeDirX: Float; val lungeDirZ: Float
        if (locked != null && distPlayer(locked.x, locked.y, locked.z) < (if (isReed) 14f else 11.5f)) {
            val dx = locked.x - playerX; val dz = locked.z - playerZ
            val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            lungeDirX = dx / d; lungeDirZ = dz / d
            playerYaw = Math3D.yawFromDir(dx, dz)
        } else if (boss != null && distPlayer(boss.x, boss.y + 1.1f, boss.z) < (if (isReed) 12f else 9.2f)) {
            val dx = boss.x - playerX; val dz = boss.z - playerZ
            val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            lungeDirX = dx / d; lungeDirZ = dz / d
            playerYaw = Math3D.yawFromDir(dx, dz)
        } else {
            lungeDirX = fwdX; lungeDirZ = fwdZ
        }
        val lungeSpd = if (isReed) 16f else if (isBigHitter) 14.5f else 11f
        velX = lungeDirX * lungeSpd; velZ = lungeDirZ * lungeSpd

        // Super strength knocks & damages/explodes cars even on basic punches!
        if ((isBigHitter || selectedCharacter == PlayableCharacter.SENTRY || selectedCharacter == PlayableCharacter.THOR) &&
            (activeZone == GameZone.EARTH_828_CITY || activeZone == GameZone.EARTH_616_CITY || activeZone == GameZone.EARTH_1127_CITY)
        ) {
            val knockRadius = if (isHulk100) 11.5f else 8.8f
            val knockSpd = if (isHulk100) 36f else 26f
            for (c in activeTrafficCars()) {
                if (c.grabbed || c.exploded) continue
                val d = Math3D.dist(playerX + lungeDirX * 2.0f, playerY + 1f, playerZ + lungeDirZ * 2.0f, c.x, c.y, c.z)
                if (d < knockRadius) {
                    damageTrafficCar(c, if (isHulk100) 115f else 62f, lungeDirX, lungeDirZ, knockSpd)
                    camShake = 0.50f
                }
            }
        }

        val hitRange = when {
            isReed -> 7.2f
            isBigHitter -> if (isHulk100) 8.4f else 7.2f
            isShangChi -> 5.4f
            else -> 4.9f
        }
        val baseDmg = when {
            selectedCharacter == PlayableCharacter.HULK_MAESTRO -> if (isHulk100) 60f else 40f
            selectedCharacter == PlayableCharacter.HULK -> if (isHulk100) 52f else 34f
            selectedCharacter == PlayableCharacter.RED_HULK -> if (isHulk100) 40f else 26f
            selectedCharacter == PlayableCharacter.THANOS -> 36f
            selectedCharacter == PlayableCharacter.VENOM -> 30f
            selectedCharacter == PlayableCharacter.BEAST -> 25f
            isBigHitter -> 22f
            selectedCharacter == PlayableCharacter.YELENA -> if (punchComboStep == 3) 23f else 15f
            isShangChi -> if (punchComboStep == 3) 26f else 18f
            selectedCharacter == PlayableCharacter.ANT_MAN && customSizeMode > 0 -> 26f
            punchComboStep == 3 -> 18f
            else -> 11f
        }
        val kb = when {
            isHulk100 -> 28f
            isBigHitter -> 20f
            selectedCharacter == PlayableCharacter.YELENA -> if (punchComboStep == 3) 14f else 8f
            isShangChi -> 14f
            punchComboStep == 3 -> 13f
            else -> 6f
        }

        // Hit Battle Mode opponents!
        if (battleState == BattleMatchState.FIGHTING) {
            var hitAny = false
            for (bf in battleFighters) {
                if (bf.defeated) continue
                val d = Math3D.dist(playerX + lungeDirX * 1.4f, playerY + 1.2f, playerZ + lungeDirZ * 1.4f, bf.x, bf.y + 1.1f, bf.z)
                if (d < hitRange) {
                    damageBattleFighter(bf, baseDmg, lungeDirX, lungeDirZ, kb)
                    spawnBurst(bf.x, bf.y + 1.4f, bf.z, 1.0f, 0.84f, 0.28f, 12, 8.5f)
                    hitAny = true
                }
            }
            if (hitAny) {
                audio.playHit()
                camShake = if (isHulk100) 0.65f else if (isBigHitter) 0.48f else 0.28f
                return
            }
        }

        // Hit free-roam LEGO citizen NPCs (30% retaliation chance)!
        if (citizens.isNotEmpty()) {
            var hitNpc = false
            for (npc in citizens) {
                if (npc.defeated) continue
                val d = Math3D.dist(playerX + lungeDirX * 1.3f, playerY + 1.1f, playerZ + lungeDirZ * 1.3f, npc.x, npc.y + 1.0f, npc.z)
                if (d < hitRange) {
                    damageCitizen(npc, baseDmg, lungeDirX, lungeDirZ)
                    hitNpc = true
                }
            }
            if (hitNpc) {
                audio.playHit()
                camShake = 0.22f
                return
            }
        }

        if (boss != null) {
            val dist = Math3D.dist(playerX + lungeDirX * 1.4f, playerY + 1.2f, playerZ + lungeDirZ * 1.4f, boss.x, boss.y + 1.1f, boss.z)
            if (dist < hitRange) {
                damageBoss(boss, baseDmg, lungeDirX, lungeDirZ, knockback = kb)
                spawnBurst(boss.x, boss.y + 1.4f, boss.z, 1.0f, 0.84f, 0.28f, if (isBigHitter || isShangChi || punchComboStep == 3) 16 else 9, 8.5f)
                audio.playHit()
                camShake = if (isHulk100) 0.65f else if (isBigHitter) 0.48f else if (isShangChi || punchComboStep == 3) 0.38f else 0.22f
                return
            }
        }
        spawnBurst(playerX + lungeDirX * 1.6f, playerY + 1.3f, playerZ + lungeDirZ * 1.6f, 0.92f, 0.94f, 0.98f, 4, 3f)
    }

    private fun damageBoss(boss: BossFighter, dmg: Float, dirX: Float, dirZ: Float, knockback: Float) {
        if (!boss.active || boss.defeated) return
        boss.health = (boss.health - dmg).coerceAtLeast(0f)
        boss.hitFlash = 1f
        boss.vx += dirX * knockback; boss.vz += dirZ * knockback
        boss.squashY = 0.80f; boss.squashVelY = -1.4f
        combo++; comboTimer = 3.5f
        score += (dmg * 10f).toInt() + combo * 15

        if (boss.health <= 0f) {
            boss.active = false; boss.defeated = true
            score += 1000; camShake = 0.6f
            audio.playBossDefeated()
            spawnBurst(boss.x, boss.y + 1.3f, boss.z, 1.0f, 0.72f, 0.18f, 28, 12f)
            bossTransitionTimer = 1.9f
            if (boss.kind == BossKind.WOLVERINE) {
                showBanner("¡WOLVERINE DERROTADO! DEADPOOL SE ACERCA…", 3.2f)
            } else if (boss.kind == BossKind.THING) {
                bossTransitionTimer = 0f
                showBanner("¡LA MOLE DERROTADA!", 2.4f)
                transitionStartAct4Cutscene = true
                transitionState = 1
                transitionHoldTimer = 0.28f
            } else {
                showBanner("¡DEADPOOL DERROTADO! MAGNETO ESTÁ EN EL CIELO CON LA BOMBA…", 3.6f)
            }
            emitHud()
        }
    }

    private fun resolvePlayerCollisions() {
        val r = 0.75f; val h = 1.95f
        var floorY = 0f
        onAlternatePlanet = false

        // --- BAXTER GARAGE INTERIOR ---
        if (activeZone == GameZone.BAXTER_GARAGE) {
            resolveSolidList(LatveriaLayout.garageSolids, r, h, floorY, LatveriaLayout.GARAGE_CEIL_H)
            return
        }

        // --- STEVE ROGERS' HOUSE INTERIOR ---
        if (activeZone == GameZone.STEVE_HOUSE_INTERIOR) {
            resolveSolidList(Earth828Layout.steveInteriorSolids, r, h, floorY, Earth828Layout.STEVE_INT_CEIL_H)
            return
        }

        // --- BIG SPACESHIP INTERIOR (Act 4 battle bay) ---
        if (activeZone == GameZone.BIG_SHIP_INTERIOR) {
            val hw = Earth616Layout.SHIP_INT_HALF_W - r
            val hd = Earth616Layout.SHIP_INT_HALF_D - r
            if (playerX < -hw) { playerX = -hw; if (velX < 0f) velX = 0f }
            if (playerX > hw) { playerX = hw; if (velX > 0f) velX = 0f }
            if (playerZ < -hd) { playerZ = -hd; if (velZ < 0f) velZ = 0f }
            if (playerZ > hd) { playerZ = hd; if (velZ > 0f) velZ = 0f }
            if (playerY <= 0f) { playerY = 0f; velY = 0f; grounded = true } else grounded = false
            if (playerY > Earth616Layout.SHIP_INT_HEIGHT - 2.0f) { playerY = Earth616Layout.SHIP_INT_HEIGHT - 2.0f; velY = 0f }
            return
        }

        // --- CASTLE DOOM THRONE ROOM + SIDE LABORATORY ---
        if (activeZone == GameZone.DOOM_CASTLE_INTERIOR) {
            val baseY = LatveriaLayout.getDoomInteriorFloorY(playerX, playerZ)
            val ceil = if (playerX >= LatveriaLayout.LAB_DOOR_X - 0.2f) LatveriaLayout.LAB_CEIL_H else LatveriaLayout.DOOM_INT_CEIL_H
            resolveSolidList(LatveriaLayout.doomInteriorSolids, r, h, baseY, ceil)
            return
        }

        // --- NEW AVENGERS TOWER INTERIOR (ALL props solid!) ---
        if (activeZone == GameZone.AVENGERS_INTERIOR) {
            val hw = AvengersInteriorLayout.HALF_W - r
            val hd = AvengersInteriorLayout.HALF_D - r
            if (playerX < -hw) { playerX = -hw; if (velX < 0f) velX = 0f }
            if (playerX > hw) { playerX = hw; if (velX > 0f) velX = 0f }
            if (playerZ < -hd) { playerZ = -hd; if (velZ < 0f) velZ = 0f }
            if (playerZ > hd) { playerZ = hd; if (velZ > 0f) velZ = 0f }
            // Raised dark platform on right beneath amber tower & stairs
            floorY = resolveBoxFloor(13.5f, -11.5f, 13.0f, 9.0f, 0.48f, r, floorY)
            // Amber backlit tower core + curved stone monolith
            floorY = resolveSolidBox(7.2f, -12.8f, 3.2f, 2.2f, 0f, 12.5f, r, h, floorY, solidTop = false)
            floorY = resolveSolidBox(2.2f, -11.4f, 1.9f, 1.4f, 0f, 9.2f, r, h, floorY, solidTop = false)
            // Floating illuminated staircase treads (walkable!)
            for (st in 0..10) {
                val sx = 11.2f + st * 0.95f
                val sy = 0.75f + st * 0.68f
                val sz = -8.5f - st * 0.62f
                floorY = resolveSolidBox(sx, sz, 1.2f, 0.55f, sy - 0.15f, sy + 0.1f, r, h, floorY, solidTop = true)
            }
            // Potted barrel trees
            resolveSolidCircle(-17f, -16f, 0.9f, 4.2f, r, h)
            resolveSolidCircle(20f, -16f, 0.9f, 4.6f, r, h)
            if (playerY <= floorY) { playerY = floorY; velY = 0f; grounded = true } else grounded = false
            if (playerY > AvengersInteriorLayout.HEIGHT - 2.2f) { playerY = AvengersInteriorLayout.HEIGHT - 2.2f; velY = 0f }
            return
        }

        // --- DESTROYED X-MANSION INTERIOR (ALL columns, table, stairs, debris & beams solid!) ---
        if (activeZone == GameZone.X_MANSION_INTERIOR) {
            val hw = Earth10005Layout.INT_HALF_W - r
            val hd = Earth10005Layout.INT_HALF_D - r
            if (playerX < -hw) { playerX = -hw; if (velX < 0f) velX = 0f }
            if (playerX > hw) { playerX = hw; if (velX > 0f) velX = 0f }
            if (playerZ < -hd) { playerZ = -hd; if (velZ < 0f) velZ = 0f }
            if (playerZ > hd) { playerZ = hd; if (velZ > 0f) velZ = 0f }
            // Grand center stairs & landing (walkable!)
            var mFloor = if (playerZ < -7.5f && abs(playerX) < 5.2f) {
                ((-7.5f - playerZ) / 9.0f).coerceIn(0f, 1f) * 3.8f
            } else 0f
            mFloor = resolveSolidBox(0f, -16.2f, 4.2f, 2.1f, 0f, 4.8f, r, h, mFloor, solidTop = true)
            // Split upper balconies
            mFloor = resolveSolidBox(-hw + 2.8f, -2f, 3.1f, hd * 0.8f, 6.8f, 7.6f, r, h, mFloor, solidTop = true)
            mFloor = resolveSolidBox(hw - 2.8f, -2f, 3.1f, hd * 0.8f, 6.8f, 7.6f, r, h, mFloor, solidTop = true)
            // 4 marble columns + plinths
            for (cx in floatArrayOf(-14.5f, 14.5f)) {
                for (cz in floatArrayOf(-7.5f, 8.5f)) {
                    mFloor = resolveSolidBox(cx, cz, 1.15f, 1.15f, 0f, 13.0f, r, h, mFloor, solidTop = false)
                }
            }
            // Broken tilted mahogany center table + pedestal
            mFloor = resolveSolidBox(-0.6f, 1.2f, 2.4f, 1.7f, 0f, 1.6f, r, h, mFloor, solidTop = true)
            // Crashed chandelier on floor
            resolveSolidCircle(7.6f, 4.8f, 1.9f, 1.6f, r, h)
            // Fallen rubble chunks inside foyer
            for (rb in Earth10005Layout.mansionRubble) {
                mFloor = resolveSolidBox(rb.x * 0.72f, rb.z * 0.55f + 2f, rb.sx * 0.34f, rb.sz * 0.34f, 0f, rb.sy * 0.75f, r, h, mFloor, solidTop = true)
            }
            // Withered barrel tree
            resolveSolidCircle(-10.5f, -2.5f, 0.85f, 3.8f, r, h)
            if (playerY <= mFloor) { playerY = mFloor; velY = 0f; grounded = true } else grounded = false
            if (playerY > Earth10005Layout.INT_HEIGHT - 2.2f) { playerY = Earth10005Layout.INT_HEIGHT - 2.2f; velY = 0f }
            return
        }

        // --- X-MANSION EXTERIOR & SENTINEL ZONE (ALL buildings, steps, lamps, trunks, rubble, fountain & trees solid!) ---
        if (activeZone == GameZone.EARTH_10005_MANSION || activeZone == GameZone.SENTINEL_ZONE) {
            val isMansion = activeZone == GameZone.EARTH_10005_MANSION
            val list = if (isMansion) Earth10005Layout.mansionBuildings else Earth10005Layout.sentinelBuildings
            for (b in list) {
                floorY = resolveSolidBox(b.x, b.z, b.halfW, b.halfD, 0f, b.height, r, h, floorY, solidTop = b.solidTop)
            }
            if (isMansion) {
                // Connecting corridors & front steps
                floorY = resolveSolidBox(-13f, -30.5f, 4.0f, 7.0f, 0f, 10.4f, r, h, floorY, solidTop = true)
                floorY = resolveSolidBox(13f, -30.5f, 4.0f, 7.0f, 0f, 10.4f, r, h, floorY, solidTop = true)
                floorY = resolveSolidBox(0f, -16.8f, 4.1f, 1.6f, 0f, 0.56f, r, h, floorY, solidTop = true)
                // Side glass conservatories
                floorY = resolveSolidBox(-24f, -18.6f, 2.9f, 1.7f, 0f, 4.6f, r, h, floorY, solidTop = true)
                floorY = resolveSolidBox(24f, -18.6f, 2.9f, 1.7f, 0f, 4.6f, r, h, floorY, solidTop = true)
                // Fallen trunks
                floorY = resolveSolidBox(-16f, 14f, 3.6f, 0.65f, 0f, 0.9f, r, h, floorY, solidTop = true)
                floorY = resolveSolidBox(17f, 2f, 2.8f, 0.65f, 0f, 0.9f, r, h, floorY, solidTop = true)
                // Driveway lamp posts
                for (side in floatArrayOf(-1f, 1f)) {
                    for ((li, lpz) in floatArrayOf(4f, 16f, 28f).withIndex()) {
                        resolveSolidCircle(side * (8.5f + li * 8.5f), lpz, 0.35f, 5.2f, r, h)
                    }
                }
                for (rb in Earth10005Layout.mansionRubble) {
                    floorY = resolveSolidBox(rb.x, rb.z, rb.sx * 0.48f, rb.sz * 0.48f, 0f, rb.y + rb.sy * 0.45f, r, h, floorY, solidTop = true)
                }
                for (tr in Earth10005Layout.mansionTrees) {
                    resolveSolidCircle(tr.x, tr.z, if (tr.inBarrel) 0.72f else 0.55f * tr.scale, 6.5f * tr.scale, r, h)
                }
            } else {
                // Sentinel Zone: cantilevered ruined ledge, gothic fountain, rubble & withered trees
                floorY = resolveSolidBox(-44f, -49f, 12f, 11f, 24.4f, 27.6f, r, h, floorY, solidTop = true)
                resolveSolidCircle(22f, 4f, 6.0f, 3.2f, r, h)
                for (rb in Earth10005Layout.sentinelRubble) {
                    floorY = resolveSolidBox(rb.x, rb.z, rb.sx * 0.48f, rb.sz * 0.48f, 0f, rb.y + rb.sy * 0.45f, r, h, floorY, solidTop = true)
                }
                for (tr in Earth10005Layout.sentinelTrees) {
                    resolveSolidCircle(tr.x, tr.z, if (tr.inBarrel) 0.72f else 0.55f * tr.scale, 6.5f * tr.scale, r, h)
                }
            }
            // Rocket pad pedestal collision (skip if currently driving past far edge)
            if (phase == GamePhase.FREE_ROAM) {
                SpaceLayout.rocketPads[activeZone]?.let { pad ->
                    floorY = resolveBoxFloor(pad.x, pad.z, 3.6f, 3.6f, 0.35f, r, floorY)
                }
            }
            if (playerY <= floorY) { playerY = floorY; velY = 0f; grounded = true } else grounded = false
            return
        }

        // --- LATVERIA EXTERIOR CITY & CASTLE DOOM (solid houses, cliff, bridge deck, castle walls, trees & lamps!) ---
        if (activeZone == GameZone.LATVERIA_CITY) {
            var latFloor = LatveriaLayout.getExteriorFloorY(playerX, playerZ)
            // Keep player off the river surface unless standing solidly on the bridge deck
            if (playerZ in LatveriaLayout.RIVER_MIN_Z..LatveriaLayout.RIVER_MAX_Z && abs(playerX) > LatveriaLayout.BRIDGE_HALF_W - 0.1f && playerY < 1.1f) {
                if (playerZ < (LatveriaLayout.RIVER_MIN_Z + LatveriaLayout.RIVER_MAX_Z) * 0.5f) playerZ = LatveriaLayout.RIVER_MIN_Z - 0.25f else playerZ = LatveriaLayout.RIVER_MAX_Z + 0.25f
                velZ = 0f
            }
            for (vh in LatveriaLayout.villageHouses) {
                val topY = vh.height + vh.roofH * 0.65f
                latFloor = resolveSolidBox(vh.x, vh.z, vh.width * 0.5f, vh.depth * 0.5f, 0f, topY, r, h, latFloor, solidTop = true)
            }
            for (tr in LatveriaLayout.trees) {
                resolveSolidCircle(tr.x, tr.z, (tr.radius * 0.25f).coerceIn(0.45f, 0.95f), tr.y + tr.height, r, h)
            }
            for (lm in LatveriaLayout.streetLamps) {
                resolveSolidCircle(lm.x, lm.z, 0.32f, 4.8f, r, h)
            }
            resolveSolidList(LatveriaLayout.solidObstacles, r, h, latFloor, 200f)
            return
        }

        // --- BATTLEWORLD (Full 41-domain terrain + exact sculpted mountains/volcanoes + bridges + The Shield + ocean swimming!) ---
        if (activeZone == GameZone.BATTLEWORLD_SURFACE) {
            var bwFloor = BattleworldLayout.getGroundHeight(playerX, playerZ)
            // Nearby solid landmark boxes, bridges & The Shield wall (distance-filtered for crisp FPS)
            for (sb in BattleworldLayout.solidBoxes) {
                if (abs(playerX - sb.cx) > sb.hw + r + 4f || abs(playerZ - sb.cz) > sb.hd + r + 4f) continue
                bwFloor = resolveSolidBox(sb.cx, sb.cz, sb.hw, sb.hd, sb.minY, sb.maxY, r, h, bwFloor, sb.solidTop)
            }
            for (sc in BattleworldLayout.solidCyls) {
                if (abs(playerX - sc.cx) > sc.radius + r + 4f || abs(playerZ - sc.cz) > sc.radius + r + 4f) continue
                if (sc.solidTop && playerY >= sc.maxY - 1.1f && velY <= 0f) {
                    val d = hypot(playerX - sc.cx, playerZ - sc.cz)
                    if (d <= sc.radius + r && sc.maxY > bwFloor) bwFloor = sc.maxY
                } else if (playerY < sc.maxY - 0.1f && playerY + h > sc.minY) {
                    resolveSolidCircle(sc.cx, sc.cz, sc.radius, sc.maxY, r, h)
                }
            }
            // Re-evaluate exact sculpted mountain/volcano height after horizontal pushback so hero never clips into rock!
            val postTerrain = BattleworldLayout.getGroundHeight(playerX, playerZ)
            if (postTerrain > bwFloor) bwFloor = postTerrain
            // Functional ocean & rift water buoyancy / swimming state!
            val inWater = bwFloor < BattleworldLayout.WATER_Y - 0.18f && !isFlyingHeroActive()
            if (inWater && playerY <= BattleworldLayout.WATER_Y + 0.12f) {
                if (!isSwimming) {
                    spawnBurst(playerX, BattleworldLayout.WATER_Y + 0.1f, playerZ, 0.72f, 0.94f, 1.0f, 14, 5.5f)
                }
                isSwimming = true
                grounded = false
                if (playerY < BattleworldLayout.SEAFLOOR_Y) {
                    playerY = BattleworldLayout.SEAFLOOR_Y
                    velY = 0f
                }
            } else {
                isSwimming = false
                if (playerY <= bwFloor + 0.04f) {
                    playerY = bwFloor; velY = 0f; grounded = !isFlyingHeroActive()
                } else {
                    grounded = false
                }
            }
            return
        }

        // --- TIERRA-828: BAXTER BUILDING PENTHOUSE INTERIOR ---
        if (activeZone == GameZone.BAXTER_PENTHOUSE) {
            val inPitX = abs(playerX) < Earth828Layout.INT_PIT_HALF_W
            val inPitZ = abs(playerZ) < Earth828Layout.INT_PIT_HALF_D
            floorY = if (inPitX && inPitZ) 0f else Earth828Layout.INT_UPPER_Y
            resolveSolidList(Earth828Layout.interiorSolids, r, h, floorY, Earth828Layout.INT_CEIL_H)
            return
        }

        // --- TIERRA-828: RETRO-FUTURISTIC CITY (zero pass-through buildings + street & flying car collisions!) ---
        if (activeWorld == WorldId.EARTH_828) {
            for (b in Earth828Layout.buildings) {
                val minX = b.minX - r; val maxX = b.maxX + r
                val minZ = b.minZ - r; val maxZ = b.maxZ + r
                if (playerX in minX..maxX && playerZ in minZ..maxZ) {
                    if (b.solidTop && playerY >= b.height - 1.35f && velY <= 0f) {
                        if (b.height > floorY) floorY = b.height
                    } else if (playerY < b.height - 0.4f && playerY + h > 0f) {
                        val dl = abs(playerX - minX); val dr = abs(maxX - playerX)
                        val db = abs(playerZ - minZ); val df = abs(maxZ - playerZ)
                        when (minOf(dl, dr, db, df)) {
                            dl -> { playerX = minX; if (velX > 0f) velX = 0f }
                            dr -> { playerX = maxX; if (velX < 0f) velX = 0f }
                            db -> { playerZ = minZ; if (velZ > 0f) velZ = 0f }
                            else -> { playerZ = maxZ; if (velZ < 0f) velZ = 0f }
                        }
                    }
                }
            }
            // Steve Rogers' suburban house solid shell (porch deck walkable!)
            for (s in Earth828Layout.steveHouseSolids) {
                val minX = s.minX - r; val maxX = s.maxX + r
                val minZ = s.minZ - r; val maxZ = s.maxZ + r
                if (playerX in minX..maxX && playerZ in minZ..maxZ) {
                    if (s.solidTop && playerY >= s.maxY - 0.85f && velY <= 0f) {
                        if (s.maxY > floorY) floorY = s.maxY
                    } else if (playerY < s.maxY - 0.25f && playerY + h > s.minY) {
                        val dl = abs(playerX - minX); val dr = abs(maxX - playerX)
                        val db = abs(playerZ - minZ); val df = abs(maxZ - playerZ)
                        when (minOf(dl, dr, db, df)) {
                            dl -> { playerX = minX; if (velX > 0f) velX = 0f }
                            dr -> { playerX = maxX; if (velX < 0f) velX = 0f }
                            db -> { playerZ = minZ; if (velZ > 0f) velZ = 0f }
                            else -> { playerZ = maxZ; if (velZ < 0f) velZ = 0f }
                        }
                    }
                }
            }
            // Planter boxes along the Baxter promenade
            for (pr in Earth828Layout.planters) {
                val hw = pr.sx * 0.5f + r; val hd = pr.sz * 0.5f + r
                if (playerX in (pr.x - hw)..(pr.x + hw) && playerZ in (pr.z - hd)..(pr.z + hd)) {
                    val topY = pr.y + pr.sy * 0.5f
                    if (playerY >= topY - 0.55f && velY <= 0f) {
                        if (topY > floorY) floorY = topY
                    } else if (playerY < topY - 0.1f) {
                        val dl = abs(playerX - (pr.x - hw)); val dr = abs((pr.x + hw) - playerX)
                        val db = abs(playerZ - (pr.z - hd)); val df = abs((pr.z + hd) - playerZ)
                        when (minOf(dl, dr, db, df)) {
                            dl -> { playerX = pr.x - hw; velX = 0f }
                            dr -> { playerX = pr.x + hw; velX = 0f }
                            db -> { playerZ = pr.z - hd; velZ = 0f }
                            else -> { playerZ = pr.z + hd; velZ = 0f }
                        }
                    }
                }
            }
            // SOLID street cars & flying cars collision (can stand/surf on roof or bump cleanly off sides!)
            for (c in trafficCars) {
                if (c === activeDrivenTrafficCar && isDrivingVehicle) continue
                val hw = (if (c.axisX) c.length else c.width) * 0.5f + r
                val hd = (if (c.axisX) c.width else c.length) * 0.5f + r
                val topY = c.y + c.height * 0.5f
                val botY = c.y - c.height * 0.5f
                if (playerX in (c.x - hw)..(c.x + hw) && playerZ in (c.z - hd)..(c.z + hd)) {
                    if (playerY >= topY - 0.85f && playerY <= topY + 0.65f && velY <= 0f) {
                        if (topY > floorY) floorY = topY
                    } else if (playerY < topY - 0.25f && playerY + h > botY) {
                        val dl = abs(playerX - (c.x - hw)); val dr = abs((c.x + hw) - playerX)
                        val db = abs(playerZ - (c.z - hd)); val df = abs((c.z + hd) - playerZ)
                        when (minOf(dl, dr, db, df)) {
                            dl -> { playerX = c.x - hw; velX = -6f }
                            dr -> { playerX = c.x + hw; velX = 6f }
                            db -> { playerZ = c.z - hd; velZ = -6f }
                            else -> { playerZ = c.z + hd; velZ = 6f }
                        }
                    }
                }
            }
            for (lm in Earth828Layout.lamps) {
                resolveSolidCircle(lm.x, lm.z, 0.34f, 5.2f, r, h)
            }
            if (playerY <= floorY) {
                playerY = floorY; velY = 0f; grounded = true
            } else {
                grounded = false
            }
            return
        }

        // --- TIERRA-616: MIDTOWN MANHATTAN (solid skyscrapers, landmarks, planters, lamps & NYC street traffic!) ---
        if (activeZone == GameZone.EARTH_616_CITY) {
            for (b in Earth616Layout.buildings) {
                floorY = resolveSolidBox(b.x, b.z, b.halfW, b.halfD, 0f, b.height, r, h, floorY, solidTop = b.solidTop)
            }
            for (pr in Earth616Layout.planters) {
                floorY = resolveSolidBox(pr.x, pr.z, pr.sx * 0.5f, pr.sz * 0.5f, 0f, pr.y + pr.sy * 0.5f, r, h, floorY, solidTop = true)
            }
            for (lm in Earth616Layout.lamps) {
                resolveSolidCircle(lm.x, lm.z, 0.34f, 5.2f, r, h)
            }
            for (c in trafficCars616) {
                if (c === activeDrivenTrafficCar && isDrivingVehicle) continue
                val hw = (if (c.axisX) c.length else c.width) * 0.5f + r
                val hd = (if (c.axisX) c.width else c.length) * 0.5f + r
                val topY = c.y + c.height * 0.5f
                val botY = c.y - c.height * 0.5f
                if (playerX in (c.x - hw)..(c.x + hw) && playerZ in (c.z - hd)..(c.z + hd)) {
                    if (playerY >= topY - 0.85f && playerY <= topY + 0.65f && velY <= 0f) {
                        if (topY > floorY) floorY = topY
                    } else if (playerY < topY - 0.25f && playerY + h > botY) {
                        val dl = abs(playerX - (c.x - hw)); val dr = abs((c.x + hw) - playerX)
                        val db = abs(playerZ - (c.z - hd)); val df = abs((c.z + hd) - playerZ)
                        when (minOf(dl, dr, db, df)) {
                            dl -> { playerX = c.x - hw; velX = -6f }
                            dr -> { playerX = c.x + hw; velX = 6f }
                            db -> { playerZ = c.z - hd; velZ = -6f }
                            else -> { playerZ = c.z + hd; velZ = 6f }
                        }
                    }
                }
            }
            if (playerY <= floorY) {
                playerY = floorY; velY = 0f; grounded = true
            } else {
                grounded = false
            }
            return
        }

        if (activeZone == GameZone.EARTH_1127_CITY) {

        // --- TIERRA-1127 (SPIDER-MAN / DOOMSDAY) ---
        for (b in WorldLayout.buildings) {
            val minX = b.minX - r; val maxX = b.maxX + r
            val minZ = b.minZ - r; val maxZ = b.maxZ + r
            if (playerX in minX..maxX && playerZ in minZ..maxZ) {
                if (b.solidTop && playerY >= b.height - 1.35f && velY <= 0f) {
                    if (b.height > floorY) floorY = b.height
                } else if (playerY < b.height - 0.5f && playerY + h > 0f) {
                    val dl = abs(playerX - minX); val dr = abs(maxX - playerX)
                    val db = abs(playerZ - minZ); val df = abs(maxZ - playerZ)
                    when (minOf(dl, dr, db, df)) {
                        dl -> { playerX = minX; if (velX > 0f) velX = 0f }
                        dr -> { playerX = maxX; if (velX < 0f) velX = 0f }
                        db -> { playerZ = minZ; if (velZ > 0f) velZ = 0f }
                        else -> { playerZ = maxZ; if (velZ < 0f) velZ = 0f }
                    }
                }
            }
        }

        // 2. Overpass & floating magnetic iron skyway platforms
        for (br in WorldLayout.bridges) {
            val minX = br.x - br.width * 0.5f - 0.5f; val maxX = br.x + br.width * 0.5f + 0.5f
            val minZ = br.z - br.depth * 0.5f - 0.5f; val maxZ = br.z + br.depth * 0.5f + 0.5f
            val topY = br.y + br.thickness * 0.5f
            if (playerX in minX..maxX && playerZ in minZ..maxZ && playerY >= topY - 1.6f && velY <= 0f && topY > floorY) {
                floorY = topY
            }
        }

        var standingOnPlanet = false
        // 3. SOLID WALKABLE COLLIDING EARTH SPHERE — Spider-Man can step & walk on it, NEVER pass through!
        val pdx = playerX - WorldLayout.PLANET_X
        val pdy = playerY - WorldLayout.PLANET_Y
        val pdz = playerZ - WorldLayout.PLANET_Z
        val pDist = sqrt(pdx * pdx + pdy * pdy + pdz * pdz).coerceAtLeast(0.01f)
        val solidR = WorldLayout.PLANET_RADIUS + 0.95f
        if (pDist < solidR) {
            val nx = pdx / pDist; val ny = pdy / pDist; val nz = pdz / pDist
            playerX = WorldLayout.PLANET_X + nx * solidR
            playerY = WorldLayout.PLANET_Y + ny * solidR
            playerZ = WorldLayout.PLANET_Z + nz * solidR
            val vDotN = velX * nx + velY * ny + velZ * nz
            if (vDotN < 0f) {
                velX -= vDotN * nx; velY -= vDotN * ny; velZ -= vDotN * nz
            }
            if (ny > 0.28f) {
                standingOnPlanet = true
                onAlternatePlanet = true
                grounded = true
                jumpsLeft = 2
            }
        }

        if (!standingOnPlanet) {
            if (playerY <= floorY) {
                playerY = floorY; velY = 0f; grounded = true
            } else {
                grounded = false
            }
        }
        }
    }

    private fun firePlayerWebShot(fwdX: Float, fwdZ: Float) {
        val slot = projectiles.firstOrNull { !it.active } ?: return
        val startX = playerX; val startY = playerY + 1.45f; val startZ = playerZ
        val boss = activeBoss()
        val locked = resolveLockOnTarget()
        var dx = fwdX; var dy = 0.04f; var dz = fwdZ
        if (locked != null && distPlayer(locked.x, locked.y, locked.z) < 52f) {
            dx = locked.x - startX; dy = (locked.y + 0.15f) - startY; dz = locked.z - startZ
        } else if (boss != null && distPlayer(boss.x, boss.y + 1.2f, boss.z) < 42f) {
            dx = boss.x - startX; dy = (boss.y + 1.25f) - startY; dz = boss.z - startZ
        }
        val effShot = effectiveChar()
        val kind = when (effShot) {
            PlayableCharacter.JOHNNY_STORM -> 1 // Blazing fireball
            PlayableCharacter.GHOST_RIDER -> 1  // Hellfire bolt
            PlayableCharacter.DEADPOOL, PlayableCharacter.RED_GUARDIAN, PlayableCharacter.BUCKY, PlayableCharacter.YELENA -> 2 // Tracer bullet
            PlayableCharacter.SUE_STORM, PlayableCharacter.AVA_STARR -> 3    // Cyan/phase force blast
            PlayableCharacter.KANG -> 3         // Quantum plasma beam
            PlayableCharacter.MAGNETO -> 4      // Violet magnetic pulse
            PlayableCharacter.DR_DOOM -> 5      // Emerald mystic energy bolt
            PlayableCharacter.LOKI -> if (isLokiGolden) 8 else 5 // Golden god beam OR green mystic bolt
            PlayableCharacter.SENTRY -> if (isVoidForm) 6 else 8 // Void shadow orb OR golden blast
            PlayableCharacter.THOR -> if (isOdinPower) 8 else 7  // Odin golden lightning OR Asgard blue lightning
            PlayableCharacter.STEVE_ROGERS -> 7 // Blue lightning ONLY
            PlayableCharacter.DR_STRANGE -> if (isStrangeSupreme) 4 else 8 // Purple-blue supreme OR orange mystic bolt
            PlayableCharacter.MOON_KNIGHT -> 0  // Crescent moon dart
            PlayableCharacter.SHURI -> 4        // Sonic vibranium blast
            PlayableCharacter.PROFESSOR_X -> 9  // Psychic energy ring
            PlayableCharacter.SHANG_CHI -> 10   // Golden Ten Ring (massive damage!)
            PlayableCharacter.NAMOR -> 11       // High-pressure hydro water blast
            PlayableCharacter.CYCLOPS -> 12     // Ruby quartz optic beam!
            PlayableCharacter.THANOS -> when (selectedInfinityStone) {
                0 -> 4   // Power stone purple blast
                1 -> 3   // Space stone blue pulse
                2 -> 12  // Reality stone crimson beam
                3 -> 8   // Soul stone orange/gold pulse
                4 -> 5   // Time stone green pulse
                else -> 9 // Mind stone yellow ring
            }
            PlayableCharacter.HULK, PlayableCharacter.HULK_MAESTRO -> 5
            PlayableCharacter.RED_HULK -> 1
            PlayableCharacter.VENOM -> 6
            PlayableCharacter.CUSTOM_GLB -> when {
                hasCustomPower(CustomPower.OPTIC_BLAST) || hasCustomPower(CustomPower.OPTIC_MEGA) -> 12
                hasCustomPower(CustomPower.FIRE_BLAST) || hasCustomPower(CustomPower.FLAME_ON) || hasCustomPower(CustomPower.RED_GAMMA_100) -> 1
                hasCustomPower(CustomPower.TRACER_GUNS) || hasCustomPower(CustomPower.RAPID_COMBO) -> 2
                hasCustomPower(CustomPower.INVIS_DOME) || hasCustomPower(CustomPower.PHASE_SHIFT) -> 3
                hasCustomPower(CustomPower.MAGNETISM) || hasCustomPower(CustomPower.INFINITY_GAUNTLET) -> 4
                hasCustomPower(CustomPower.DOOM_ENERGY) || hasCustomPower(CustomPower.GAMMA_100) || hasCustomPower(CustomPower.TIME_REWIND) -> 5
                hasCustomPower(CustomPower.VOID_SHADOW) || hasCustomPower(CustomPower.SYMBIOTE_SPEED) -> 6
                hasCustomPower(CustomPower.ODIN_FORCE) -> 8
                hasCustomPower(CustomPower.LIGHTNING) -> 7
                hasCustomPower(CustomPower.PSYCHIC) -> 9
                hasCustomPower(CustomPower.TEN_RINGS) -> 10
                hasCustomPower(CustomPower.WATER_BLAST) || hasCustomPower(CustomPower.TSUNAMI) -> 11
                hasCustomPower(CustomPower.SHIELD_THROW) -> {
                    launchOrRecallShield(fwdX, fwdZ)
                    return
                }
                else -> 0
            }
            else -> 0                           // Classic Spider-Man web shot
        }
        val speed = when (kind) {
            12 -> 88f
            2 -> 74f
            7, 8 -> 68f
            10 -> 62f
            11 -> 54f
            1 -> 52f
            9 -> 44f
            else -> 48f
        }
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        slot.x = startX; slot.y = startY; slot.z = startZ
        slot.vx = (dx / len) * speed; slot.vy = (dy / len) * speed; slot.vz = (dz / len) * speed
        slot.life = if (kind == 2) 0.9f else 1.25f
        slot.isEnemy = false; slot.kind = kind; slot.active = true
        playerYaw = Math3D.yawFromDir(dx, dz)
        audio.playThwip()
        val (br, bg, bb) = when (kind) {
            1 -> Triple(1.0f, 0.56f, 0.12f)
            2 -> Triple(1.0f, 0.88f, 0.34f)
            3 -> Triple(0.36f, 0.90f, 1.0f)
            4 -> Triple(0.76f, 0.24f, 0.98f)
            5 -> Triple(0.16f, 0.96f, 0.44f)
            6 -> Triple(0.08f, 0.04f, 0.14f)
            7 -> Triple(0.28f, 0.82f, 1.0f)
            8 -> Triple(1.0f, 0.86f, 0.18f)
            9 -> Triple(0.95f, 0.82f, 0.30f)
            10 -> Triple(1.0f, 0.80f, 0.16f)
            11 -> Triple(0.18f, 0.84f, 1.0f)
            else -> Triple(0.92f, 0.96f, 1.0f)
        }
        spawnBurst(startX + dx / len * 0.9f, startY, startZ + dz / len * 0.9f, br, bg, bb, 5, 3.6f)
    }

    private fun summonSkyLightning(tx: Float, ty: Float, tz: Float, isGold: Boolean) {
        lightningStrikes.add(LightningStrike(tx, ty, tz, isGold, 0.48f, 0.48f))
        if (lightningStrikes.size > 10) lightningStrikes.removeAt(0)
        camShake = 0.48f
        audio.playBossDefeated()
        if (isGold) {
            spawnBurst(tx, ty + 1.0f, tz, 1.0f, 0.86f, 0.18f, 22, 11f)
        } else {
            spawnBurst(tx, ty + 1.0f, tz, 0.28f, 0.84f, 1.0f, 22, 11f)
        }
        for (c in activeTrafficCars()) {
            if (c.grabbed || c.exploded) continue
            val d = Math3D.dist(tx, ty, tz, c.x, c.y, c.z)
            if (d < 13f && d > 0.05f) {
                val nx = (c.x - tx) / d; val nz = (c.z - tz) / d
                damageTrafficCar(c, 120f, nx, nz, 26f)
            }
        }
        for (bf in battleFighters) {
            if (bf.defeated) continue
            val d = Math3D.dist(tx, ty, tz, bf.x, bf.y, bf.z)
            if (d < 11f && d > 0.05f) {
                damageBattleFighter(bf, 36f, (bf.x - tx) / d, (bf.z - tz) / d, 18f)
            }
        }
        for (npc in citizens) {
            if (npc.defeated) continue
            val d = Math3D.dist(tx, ty, tz, npc.x, npc.y, npc.z)
            if (d < 11f && d > 0.05f) {
                damageCitizen(npc, 45f, (npc.x - tx) / d, (npc.z - tz) / d)
            }
        }
    }

    private fun launchOrRecallShield(fwdX: Float, fwdZ: Float) {
        if (shieldBoomerang.active) {
            shieldBoomerang.returning = true
            return
        }
        val boss = activeBoss()
        var dx = fwdX; var dy = 0.02f; var dz = fwdZ
        if (boss != null && distPlayer(boss.x, boss.y + 1.1f, boss.z) < 40f) {
            dx = boss.x - playerX; dy = (boss.y + 1.15f) - (playerY + 1.25f); dz = boss.z - playerZ
        }
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        shieldBoomerang.apply {
            active = true
            returning = false
            x = playerX + (dx / len) * 1.1f
            y = playerY + 1.25f
            z = playerZ + (dz / len) * 1.1f
            vx = (dx / len) * 44f
            vy = (dy / len) * 44f
            vz = (dz / len) * 44f
            spinDeg = 0f
            life = 0.56f
        }
        audio.playZip()
        spawnBurst(shieldBoomerang.x, shieldBoomerang.y, shieldBoomerang.z, 0.92f, 0.24f, 0.26f, 6, 4f)
    }

    /** Activates one of Thanos's 6 Infinity Stones (0=Power, 1=Space, 2=Reality, 3=Soul, 4=Time, 5=Mind). */
    fun activateInfinityStone(index: Int) {
        val stone = index.coerceIn(0, 5)
        selectedInfinityStone = stone
        val yawRad = playerYaw * Math3D.DEG_TO_RAD
        val fwdX = sin(yawRad); val fwdZ = cos(yawRad)
        val boss = activeBoss()
        when (stone) {
            0 -> {
                // POWER STONE (Purple): Massive shockwave smash & launches cars!
                camShake = 0.72f
                audio.playBossDefeated()
                spawnBurst(playerX, playerY + 1.3f, playerZ, 0.76f, 0.18f, 1.0f, 32, 16f)
                for (c in activeTrafficCars()) {
                    if (c.grabbed || c.exploded) continue
                    val d = Math3D.dist(playerX, playerY, playerZ, c.x, c.y, c.z)
                    if (d < 24f && d > 0.05f) {
                        val nx = (c.x - playerX) / d; val nz = (c.z - playerZ) / d
                        damageTrafficCar(c, 150f, nx, nz, 38f)
                    }
                }
                for (bf in battleFighters) {
                    if (bf.defeated) continue
                    val d = distPlayer(bf.x, bf.y + 1f, bf.z)
                    if (d < 16f && d > 0.05f) {
                        damageBattleFighter(bf, 48f, (bf.x - playerX) / d, (bf.z - playerZ) / d, 28f)
                    }
                }
                for (npc in citizens) {
                    if (npc.defeated) continue
                    val d = distPlayer(npc.x, npc.y + 1f, npc.z)
                    if (d < 16f && d > 0.05f) {
                        damageCitizen(npc, 50f, (npc.x - playerX) / d, (npc.z - playerZ) / d)
                    }
                }
                if (boss != null && distPlayer(boss.x, boss.y + 1f, boss.z) < 15f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    damageBoss(boss, 46f, dx / d, dz / d, knockback = 28f)
                }
                showBanner("GEMA DEL PODER • ¡CHOQUE PÚRPURA!", 1.9f)
            }
            1 -> {
                // SPACE STONE (Blue): Instant short teleport dash forward!
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.14f, 0.56f, 1.0f, 22, 10f)
                playerX += fwdX * 16f
                playerZ += fwdZ * 16f
                velX = fwdX * 10f; velZ = fwdZ * 10f
                resolvePlayerCollisions()
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.24f, 0.80f, 1.0f, 22, 10f)
                audio.playZip()
                camShake = 0.24f
                showBanner("GEMA DEL ESPACIO • ¡TELETRANSPORTE!", 1.8f)
            }
            2 -> {
                // REALITY STONE (Red): Crimson reality burst + car levitation/scatter
                camShake = 0.52f
                audio.playBossDefeated()
                spawnBurst(playerX, playerY + 1.4f, playerZ, 1.0f, 0.14f, 0.22f, 28, 13f)
                firePlayerWebShot(fwdX, fwdZ)
                if (boss != null && distPlayer(boss.x, boss.y + 1f, boss.z) < 18f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    boss.stunTimer = (boss.stunTimer + 1.6f).coerceAtMost(3.0f)
                    damageBoss(boss, 28f, dx / d, dz / d, knockback = 12f)
                }
                showBanner("GEMA DE LA REALIDAD • ¡DISTORSIÓN!", 1.8f)
            }
            3 -> {
                // SOUL STONE (Orange): Restore +45 HP + radiant amber pulse!
                health = (health + 45).coerceAtMost(maxHealth)
                spawnBurst(playerX, playerY + 1.4f, playerZ, 1.0f, 0.58f, 0.08f, 26, 11f)
                audio.playZip()
                camShake = 0.26f
                showBanner("GEMA DEL ALMA • +45 SALUD", 1.9f)
            }
            4 -> {
                // TIME STONE (Green): Rewind player backward to recent saved position!
                if (timeHistory.size >= 4) {
                    val targetIdx = (timeHistory.size - 15).coerceAtLeast(0)
                    val sample = timeHistory[targetIdx]
                    spawnBurst(playerX, playerY + 1.3f, playerZ, 0.14f, 1.0f, 0.44f, 26, 11f)
                    playerX = sample.x
                    playerY = sample.y.coerceAtLeast(0f)
                    playerZ = sample.z
                    playerYaw = sample.yawDeg
                    velX = 0f; velY = 0f; velZ = 0f
                    resolvePlayerCollisions()
                    spawnBurst(playerX, playerY + 1.3f, playerZ, 0.20f, 1.0f, 0.52f, 28, 12f)
                    audio.playZip()
                    camShake = 0.30f
                    showBanner("GEMA DEL TIEMPO • ¡RETROCESO!", 2.0f)
                } else {
                    playerX -= fwdX * 12f
                    playerZ -= fwdZ * 12f
                    resolvePlayerCollisions()
                    spawnBurst(playerX, playerY + 1.3f, playerZ, 0.20f, 1.0f, 0.52f, 22, 10f)
                    audio.playZip()
                    showBanner("GEMA DEL TIEMPO • ¡RETROCESO!", 1.8f)
                }
            }
            else -> {
                // MIND STONE (Yellow): Psychic yellow beam & heavy boss stun!
                camShake = 0.42f
                audio.playBossDefeated()
                spawnBurst(playerX + fwdX * 2f, playerY + 1.5f, playerZ + fwdZ * 2f, 1.0f, 0.90f, 0.16f, 26, 13f)
                firePlayerWebShot(fwdX, fwdZ)
                if (boss != null && distPlayer(boss.x, boss.y + 1f, boss.z) < 28f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    boss.stunTimer = (boss.stunTimer + 2.8f).coerceAtMost(4.0f)
                    damageBoss(boss, 32f, dx / d, dz / d, knockback = 14f)
                }
                showBanner("GEMA DE LA MENTE • ¡ATURDIMIENTO!", 1.8f)
            }
        }
        emitHud()
    }

    private fun updateHeroPowerEntities(dt: Float) {
        // 1. Void Shadow Trail left everywhere The Void passes!
        if (selectedCharacter == PlayableCharacter.SENTRY && isVoidForm && activeZone != GameZone.SPACE) {
            voidTrailAccum += dt
            if (voidTrailAccum >= 0.22f) {
                voidTrailAccum = 0f
                val groundY = if (activeZone == GameZone.LATVERIA_CITY) LatveriaLayout.getExteriorFloorY(playerX, playerZ) else 0f
                voidTrailPatches.add(VoidShadowPatch(playerX, groundY + 0.06f, playerZ, 3.0f + rng.nextFloat() * 1.2f, 9.5f, 9.5f))
                if (voidTrailPatches.size > 34) voidTrailPatches.removeAt(0)
            }
        }
        val pit = voidTrailPatches.iterator()
        while (pit.hasNext()) {
            val p = pit.next()
            p.life -= dt
            if (p.life <= 0f) {
                pit.remove()
                continue
            }
            // Any citizen NPC touching Sentry's Void black shadow IMMEDIATELY disappears!
            if (citizens.isNotEmpty()) {
                val rSq = (p.radius + 0.85f) * (p.radius + 0.85f)
                val nit = citizens.iterator()
                while (nit.hasNext()) {
                    val npc = nit.next()
                    if (npc.defeated) continue
                    val dx = npc.x - p.x; val dz = npc.z - p.z
                    if (dx * dx + dz * dz <= rSq) {
                        voidDissolves.add(VoidDissolveFx(npc.x, npc.y + 1.0f, npc.z, 1.15f, 1.15f))
                        if (voidDissolves.size > 24) voidDissolves.removeAt(0)
                        spawnBurst(npc.x, npc.y + 1.1f, npc.z, 0.06f, 0.03f, 0.10f, 14, 6.5f)
                        if (lockOnKind == 3 && lockOnId == npc.id) { lockOnKind = 0; lockOnId = -1 }
                        npc.defeated = true
                        npc.hostile = false
                        npc.respawnTimer = 20f
                    }
                }
            }
        }

        // 1b. Hulk / Red Hulk / Maestro 100% walking ground cracks!
        val isAnyHulk100 = isHulk100 && (
            selectedCharacter == PlayableCharacter.HULK ||
                selectedCharacter == PlayableCharacter.RED_HULK ||
                selectedCharacter == PlayableCharacter.HULK_MAESTRO ||
                (selectedCharacter == PlayableCharacter.CUSTOM_GLB && (hasCustomPower(CustomPower.GAMMA_100) || hasCustomPower(CustomPower.RED_GAMMA_100)))
            )
        val horizSpeed = sqrt(velX * velX + velZ * velZ)
        if (isAnyHulk100 && grounded && horizSpeed > 1.2f && activeZone != GameZone.SPACE) {
            groundCrackAccum += dt
            if (groundCrackAccum >= 0.24f) {
                groundCrackAccum = 0f
                val isRed = selectedCharacter == PlayableCharacter.RED_HULK ||
                    (selectedCharacter == PlayableCharacter.CUSTOM_GLB && hasCustomPower(CustomPower.RED_GAMMA_100))
                val rad = if (selectedCharacter == PlayableCharacter.HULK_MAESTRO) 3.4f else if (isRed) 2.5f else 3.0f
                groundCrackPatches.add(
                    GroundCrackPatch(playerX, playerY + 0.05f, playerZ, rad + rng.nextFloat() * 0.7f, rng.nextFloat() * 360f, isRed, 10.5f, 10.5f)
                )
                if (groundCrackPatches.size > 44) groundCrackPatches.removeAt(0)
            }
        }
        val cit = groundCrackPatches.iterator()
        while (cit.hasNext()) {
            val c = cit.next()
            c.life -= dt
            if (c.life <= 0f) cit.remove()
        }

        // 1b2. Ghost Rider fire trail left on the ground wherever he walks!
        if (effectiveChar() == PlayableCharacter.GHOST_RIDER && grounded && horizSpeed > 0.8f && activeZone != GameZone.SPACE) {
            ghostFireTrailAccum += dt
            if (ghostFireTrailAccum >= 0.14f) {
                ghostFireTrailAccum = 0f
                val fy = when (activeZone) {
                    GameZone.BATTLEWORLD_SURFACE -> maxOf(BattleworldLayout.getGroundHeight(playerX, playerZ), BattleworldLayout.WATER_Y) + 0.06f
                    GameZone.LATVERIA_CITY -> LatveriaLayout.getExteriorFloorY(playerX, playerZ) + 0.06f
                    else -> playerY + 0.06f
                }
                fireTrailPatches.add(FireTrailPatch(playerX, fy, playerZ, life = 3.2f, maxLife = 3.2f, scale = 0.9f + rng.nextFloat() * 0.45f))
                if (fireTrailPatches.size > 44) fireTrailPatches.removeAt(0)
            }
        }
        val fit = fireTrailPatches.iterator()
        while (fit.hasNext()) {
            val f = fit.next()
            f.life -= dt
            if (f.life <= 0f) fit.remove()
        }

        // 1b3. Ghost Rider spinning Fire Tornadoes pulling/dragging cars, motorcycles & enemies!
        val tnit = fireTornadoes.iterator()
        while (tnit.hasNext()) {
            val t = tnit.next()
            t.life -= dt
            if (t.life <= 0f) {
                tnit.remove()
                continue
            }
            t.x += t.vx * dt
            t.z += t.vz * dt
            t.y = when (activeZone) {
                GameZone.BATTLEWORLD_SURFACE -> maxOf(BattleworldLayout.getGroundHeight(t.x, t.z), BattleworldLayout.WATER_Y)
                GameZone.LATVERIA_CITY -> LatveriaLayout.getExteriorFloorY(t.x, t.z)
                else -> 0f
            }
            for (c in activeTrafficCars()) {
                if (c.grabbed || c.exploded) continue
                val dx = t.x - c.x
                val dz = t.z - c.z
                val d = sqrt(dx * dx + dz * dz)
                if (d < t.radius + 5f && d > 0.2f) {
                    // Tangential swirl + strong inward pull + fire damage that can explode cars!
                    val nx = dx / d; val nz = dz / d
                    val tangX = -nz; val tangZ = nx
                    c.thrownVx = nx * 16f + tangX * 14f
                    c.thrownVz = nz * 16f + tangZ * 14f
                    c.thrownVy = 8.5f
                    c.thrownTimer = 0.6f
                    damageTrafficCar(c, 50f * dt, nx, nz, 12f)
                }
            }
            for (bf in battleFighters) {
                if (bf.defeated) continue
                val dx = t.x - bf.x; val dz = t.z - bf.z
                val d = sqrt(dx * dx + dz * dz)
                if (d < t.radius + 1.5f && d > 0.2f) {
                    damageBattleFighter(bf, 22f * dt, dx / d, dz / d, 8f * dt)
                }
            }
            for (npc in citizens) {
                if (npc.defeated) continue
                val dx = t.x - npc.x; val dz = t.z - npc.z
                val d = sqrt(dx * dx + dz * dz)
                if (d < t.radius + 1.5f && d > 0.2f) {
                    damageCitizen(npc, 26f * dt, dx / d, dz / d)
                }
            }
            val boss = activeBoss()
            if (boss != null) {
                val dx = t.x - boss.x; val dz = t.z - boss.z
                val d = sqrt(dx * dx + dz * dz)
                if (d < t.radius && d > 0.2f) {
                    val nx = dx / d; val nz = dz / d
                    damageBoss(boss, 18f * dt, nx, nz, knockback = 4f)
                    boss.vx += (nx * 14f - nz * 10f) * dt
                    boss.vz += (nz * 14f + nx * 10f) * dt
                }
            }
        }

        // 1b4. Loki TVA & Dr. Strange Sling-Ring multiverse portals!
        val portal = activePortal
        if (portal != null) {
            portal.life -= dt
            if (portal.life <= 0f) {
                activePortal = null
            } else if (portalIgnoreTimer <= 0f && !showPortalMenu && transitionState == 0) {
                val d = Math3D.dist(playerX, playerY, playerZ, portal.x, portal.y, portal.z)
                if (d < 2.6f) {
                    showPortalMenu = true
                    emitHud()
                }
            }
        }

        // 1c. Record player position ring buffer for Thanos Time Stone rewind!
        timeSampleAccum += dt
        if (timeSampleAccum >= 0.16f) {
            timeSampleAccum = 0f
            timeHistory.add(TimeRewindSample(playerX, playerY, playerZ, playerYaw))
            if (timeHistory.size > 24) timeHistory.removeAt(0)
        }

        // 2. Sky-to-ground lightning bolts
        val lit = lightningStrikes.iterator()
        while (lit.hasNext()) {
            val l = lit.next()
            l.life -= dt
            if (l.life <= 0f) lit.remove()
        }

        // 3. Sue Storm's giant containment Force Dome traps & slows bosses inside!
        if (forceDome.active) {
            forceDome.life -= dt
            if (forceDome.life <= 0f) {
                forceDome.active = false
            } else {
                val boss = activeBoss()
                if (boss != null) {
                    val dx = boss.x - forceDome.x; val dz = boss.z - forceDome.z
                    val d = sqrt(dx * dx + dz * dz)
                    val innerR = forceDome.radius - 1.1f
                    if (d < forceDome.radius + 1.5f) {
                        // Trap enemy inside dome perimeter!
                        if (d > innerR && d > 0.01f) {
                            boss.x = forceDome.x + (dx / d) * innerR
                            boss.z = forceDome.z + (dz / d) * innerR
                        }
                        boss.vx *= 0.68f
                        boss.vz *= 0.68f
                        boss.stunTimer = boss.stunTimer.coerceAtLeast(0.18f)
                    }
                }
            }
        }

        // 4. Sam Wilson's detachable boomerang shield flying out & returning to his hand!
        if (shieldBoomerang.active) {
            shieldBoomerang.spinDeg += dt * 1120f
            val boss = activeBoss()
            if (!shieldBoomerang.returning) {
                shieldBoomerang.x += shieldBoomerang.vx * dt
                shieldBoomerang.y += shieldBoomerang.vy * dt
                shieldBoomerang.z += shieldBoomerang.vz * dt
                shieldBoomerang.life -= dt
                if (boss != null && Math3D.distSq(shieldBoomerang.x, shieldBoomerang.y, shieldBoomerang.z, boss.x, boss.y + 1.2f, boss.z) < 2.6f * 2.6f) {
                    damageBoss(boss, 15f, shieldBoomerang.vx * 0.02f, shieldBoomerang.vz * 0.02f, knockback = 10f)
                    boss.stunTimer = (boss.stunTimer + 0.55f).coerceAtMost(1.8f)
                    audio.playHit()
                    spawnBurst(shieldBoomerang.x, shieldBoomerang.y, shieldBoomerang.z, 0.96f, 0.96f, 1.0f, 10, 6f)
                    shieldBoomerang.returning = true
                }
                for (c in activeTrafficCars()) {
                    if (c.grabbed || c.exploded) continue
                    if (Math3D.distSq(shieldBoomerang.x, shieldBoomerang.y, shieldBoomerang.z, c.x, c.y, c.z) < 3.2f * 3.2f) {
                        val l = sqrt(shieldBoomerang.vx * shieldBoomerang.vx + shieldBoomerang.vz * shieldBoomerang.vz).coerceAtLeast(1f)
                        damageTrafficCar(c, 55f, shieldBoomerang.vx / l, shieldBoomerang.vz / l, 20f)
                        spawnBurst(shieldBoomerang.x, shieldBoomerang.y, shieldBoomerang.z, 0.96f, 0.28f, 0.28f, 8, 5f)
                        shieldBoomerang.returning = true
                        break
                    }
                }
                for (bf in battleFighters) {
                    if (bf.defeated) continue
                    if (Math3D.distSq(shieldBoomerang.x, shieldBoomerang.y, shieldBoomerang.z, bf.x, bf.y + 1.2f, bf.z) < 2.6f * 2.6f) {
                        val l = sqrt(shieldBoomerang.vx * shieldBoomerang.vx + shieldBoomerang.vz * shieldBoomerang.vz).coerceAtLeast(1f)
                        damageBattleFighter(bf, 22f, shieldBoomerang.vx / l, shieldBoomerang.vz / l, 12f)
                        audio.playHit()
                        shieldBoomerang.returning = true
                        break
                    }
                }
                if (shieldBoomerang.life <= 0f) shieldBoomerang.returning = true
            } else {
                val tx = playerX; val ty = playerY + 1.2f; val tz = playerZ
                val dx = tx - shieldBoomerang.x; val dy = ty - shieldBoomerang.y; val dz = tz - shieldBoomerang.z
                val d = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
                if (d < 2.0f) {
                    shieldBoomerang.active = false
                    audio.playPunch()
                    spawnBurst(tx, ty, tz, 0.22f, 0.62f, 1.0f, 5, 3f)
                } else {
                    val spd = 48f
                    shieldBoomerang.x += (dx / d) * spd * dt
                    shieldBoomerang.y += (dy / d) * spd * dt
                    shieldBoomerang.z += (dz / d) * spd * dt
                }
            }
        }

        // 5. Namor's sweeping ocean Tsunami wave!
        if (tsunamiWave.active) {
            val w = tsunamiWave
            w.life -= dt
            w.x += w.dirX * w.speed * dt
            w.z += w.dirZ * w.speed * dt
            if (activeZone == GameZone.LATVERIA_CITY) {
                w.y = LatveriaLayout.getExteriorFloorY(w.x, w.z)
            }
            tsunamiSprayAccum += dt
            if (tsunamiSprayAccum >= 0.06f) {
                tsunamiSprayAccum = 0f
                val perpX = -w.dirZ
                val perpZ = w.dirX
                val off = (rng.nextFloat() - 0.5f) * w.width * 0.9f
                spawnBurst(w.x + perpX * off, w.y + w.height * 0.65f, w.z + perpZ * off, 0.72f, 0.95f, 1.0f, 3, 5.5f)
            }
            val boss = activeBoss()
            if (boss != null && !w.hitBoss) {
                val dx = boss.x - w.x; val dz = boss.z - w.z
                val along = dx * w.dirX + dz * w.dirZ
                val across = abs(-dx * w.dirZ + dz * w.dirX)
                if (abs(along) < 3.4f && across < w.width * 0.58f) {
                    w.hitBoss = true
                    boss.stunTimer = (boss.stunTimer + 1.0f).coerceAtMost(2.2f)
                    damageBoss(boss, 30f, w.dirX, w.dirZ, knockback = 24f)
                    spawnBurst(boss.x, boss.y + 1.8f, boss.z, 0.45f, 0.92f, 1.0f, 18, 10f)
                    audio.playHit()
                }
            }
            for (c in activeTrafficCars()) {
                if (c.grabbed) continue
                val dx = c.x - w.x; val dz = c.z - w.z
                val along = dx * w.dirX + dz * w.dirZ
                val across = abs(-dx * w.dirZ + dz * w.dirX)
                if (abs(along) < 3.6f && across < w.width * 0.60f && c.thrownTimer < 1.2f) {
                    c.thrownVx = w.dirX * 28f
                    c.thrownVy = 12f
                    c.thrownVz = w.dirZ * 28f
                    c.thrownTimer = 2.0f
                }
            }
            if (w.life <= 0f) w.active = false
        }
    }

    private fun updateBosses(dt: Float) {
        val boss = activeBoss() ?: return
        if (boss.hitFlash > 0f) boss.hitFlash = (boss.hitFlash - dt * 4f).coerceAtLeast(0f)
        if (boss.stunTimer > 0f) boss.stunTimer = (boss.stunTimer - dt).coerceAtLeast(0f)
        if (boss.attackSwingAnim > 0f) boss.attackSwingAnim = (boss.attackSwingAnim - dt * 4.0f).coerceAtLeast(0f)

        val dx = playerX - boss.x; val dz = playerZ - boss.z
        val distXZ = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
        val dirX = dx / distXZ; val dirZ = dz / distXZ
        boss.yawDeg = Math3D.lerpAngleDeg(boss.yawDeg, Math3D.yawFromDir(dx, dz), dt * 10f)

        if (boss.y > 0f || boss.vy > 0f) {
            boss.vy += -26f * dt; boss.y += boss.vy * dt
            if (boss.y <= 0f) {
                if (boss.vy < -3f) {
                    boss.squashY = (1f - (-boss.vy * 0.015f)).coerceIn(0.76f, 0.94f)
                    boss.squashVelY = -0.8f
                }
                boss.y = 0f; boss.vy = 0f
                spawnBurst(boss.x, 0.2f, boss.z, 0.72f, 0.68f, 0.64f, 8, 5f)
            }
        }

        if (boss.stunTimer > 0f) {
            boss.vx = Math3D.damp(boss.vx, 0f, 8f, dt)
            boss.vz = Math3D.damp(boss.vz, 0f, 8f, dt)
            boss.telegraphTimer = 0f; boss.lungeTimer = 0f
        } else if (boss.kind == BossKind.WOLVERINE) {
            updateWolverineAI(boss, dt, dirX, dirZ, distXZ)
        } else if (boss.kind == BossKind.THING) {
            updateThingBossAI(boss, dt, dirX, dirZ, distXZ)
        } else {
            updateDeadpoolMeleeAI(boss, dt, dirX, dirZ, distXZ)
        }

        boss.x += boss.vx * dt; boss.z += boss.vz * dt
        if (activeZone == GameZone.BIG_SHIP_INTERIOR) {
            val bx = Earth616Layout.SHIP_INT_HALF_W - 1.6f
            val bz = Earth616Layout.SHIP_INT_HALF_D - 1.6f
            boss.x = Math3D.clamp(boss.x, -bx, bx)
            boss.z = Math3D.clamp(boss.z, -bz, bz)
        } else {
            val bound = WorldLayout.ARENA_HALF - 10f
            boss.x = Math3D.clamp(boss.x, -bound, bound)
            boss.z = Math3D.clamp(boss.z, -bound, bound)
            for (b in WorldLayout.buildings) {
                val minX = b.minX - 1.0f; val maxX = b.maxX + 1.0f
                val minZ = b.minZ - 1.0f; val maxZ = b.maxZ + 1.0f
                if (boss.x in minX..maxX && boss.z in minZ..maxZ) {
                    val dl = abs(boss.x - minX); val dr = abs(maxX - boss.x)
                    val db = abs(boss.z - minZ); val df = abs(maxZ - boss.z)
                    when (minOf(dl, dr, db, df)) {
                        dl -> boss.x = minX; dr -> boss.x = maxX; db -> boss.z = minZ; else -> boss.z = maxZ
                    }
                }
            }
        }

        val sp = sqrt(boss.vx * boss.vx + boss.vz * boss.vz)
        if (sp > 0.8f && boss.y <= 0.05f) boss.runCycle += dt * sp * 1.15f
        updateBossPose(boss, sp, dt)
    }

    private fun updateWolverineAI(boss: BossFighter, dt: Float, dirX: Float, dirZ: Float, distXZ: Float) {
        if (boss.telegraphTimer > 0f) {
            boss.vx = Math3D.damp(boss.vx, 0f, 10f, dt); boss.vz = Math3D.damp(boss.vz, 0f, 10f, dt)
            boss.telegraphTimer -= dt
            if (boss.telegraphTimer <= 0f) {
                boss.lungeTimer = 0.42f; boss.attackSwingAnim = 1f
                boss.vx = dirX * 21f; boss.vz = dirZ * 21f; boss.vy = 6.2f
                boss.squashY = 1.20f; boss.squashVelY = 0.65f
                spawnBurst(boss.x, boss.y + 1.2f, boss.z, 1.0f, 0.82f, 0.22f, 10, 6.5f)
            }
            return
        }
        if (boss.lungeTimer > 0f) {
            boss.lungeTimer -= dt
            if (Math3D.dist(boss.x, boss.y + 1f, boss.z, playerX, playerY + 1f, playerZ) < 2.8f) {
                hurtPlayer(14, dirX, dirZ); boss.lungeTimer = 0f
            }
            return
        }
        boss.attackTimer -= dt
        if (distXZ > 3.2f) {
            boss.vx = Math3D.damp(boss.vx, dirX * 9.8f, 7f, dt)
            boss.vz = Math3D.damp(boss.vz, dirZ * 9.8f, 7f, dt)
        } else {
            boss.vx = Math3D.damp(boss.vx, 0f, 9f, dt); boss.vz = Math3D.damp(boss.vz, 0f, 9f, dt)
            if (boss.attackTimer <= 0f) {
                boss.attackTimer = 1.35f; boss.attackSwingAnim = 1f
                hurtPlayer(12, dirX, dirZ)
            }
        }
        if (distXZ in 7f..24f && boss.attackTimer <= 0f) {
            boss.telegraphTimer = 0.52f; boss.attackTimer = 3.2f
        }
    }

    /** PURE hand-to-hand melee Deadpool: agile flank dashes + rapid spinning punch/katana combos, ZERO shooting! */
    private fun updateDeadpoolMeleeAI(boss: BossFighter, dt: Float, dirX: Float, dirZ: Float, distXZ: Float) {
        boss.strafeTimer -= dt
        if (boss.strafeTimer <= 0f) {
            boss.strafeTimer = 1.1f + rng.nextFloat() * 0.9f
            boss.strafeDir = if (rng.nextBoolean()) 1f else -1f
        }

        // Agile flanking lunge dash straight into melee range
        boss.dashCooldown -= dt
        if (boss.dashCooldown <= 0f && distXZ in 6f..24f) {
            boss.dashCooldown = 2.6f
            boss.telegraphTimer = 0.34f
        }
        if (boss.telegraphTimer > 0f) {
            boss.telegraphTimer -= dt
            boss.vx = Math3D.damp(boss.vx, 0f, 10f, dt); boss.vz = Math3D.damp(boss.vz, 0f, 10f, dt)
            if (boss.telegraphTimer <= 0f) {
                boss.lungeTimer = 0.34f; boss.attackSwingAnim = 1f
                boss.vx = dirX * 23f; boss.vz = dirZ * 23f; boss.vy = 5.4f
                boss.squashY = 1.19f; boss.squashVelY = 0.65f
                spawnBurst(boss.x, boss.y + 1.1f, boss.z, 0.96f, 0.22f, 0.26f, 9, 6f)
            }
            return
        }
        if (boss.lungeTimer > 0f) {
            boss.lungeTimer -= dt
            if (Math3D.dist(boss.x, boss.y + 1f, boss.z, playerX, playerY + 1f, playerZ) < 2.9f) {
                hurtPlayer(12, dirX, dirZ); boss.lungeTimer = 0f
            }
            return
        }

        // Rapid hand-to-hand pursuit & weaving side-steps
        val rightX = -dirZ * boss.strafeDir; val rightZ = dirX * boss.strafeDir
        if (distXZ > 3.1f) {
            val moveX = dirX * 0.92f + rightX * 0.45f
            val moveZ = dirZ * 0.92f + rightZ * 0.45f
            boss.vx = Math3D.damp(boss.vx, moveX * 11.4f, 8f, dt)
            boss.vz = Math3D.damp(boss.vz, moveZ * 11.4f, 8f, dt)
        } else {
            boss.vx = Math3D.damp(boss.vx, rightX * 3.2f, 8f, dt)
            boss.vz = Math3D.damp(boss.vz, rightZ * 3.2f, 8f, dt)
            boss.attackTimer -= dt
            if (boss.attackTimer <= 0f) {
                boss.comboStep = (boss.comboStep % 3) + 1
                boss.attackTimer = if (boss.comboStep < 3) 0.52f else 1.45f
                boss.attackSwingAnim = 1f
                hurtPlayer(if (boss.comboStep == 3) 14 else 9, dirX, dirZ)
            }
        }
    }

    /** Heavy rock boss AI for La Mole inside the Act 4 big starship bay */
    private fun updateThingBossAI(boss: BossFighter, dt: Float, dirX: Float, dirZ: Float, distXZ: Float) {
        if (boss.telegraphTimer > 0f) {
            boss.vx = Math3D.damp(boss.vx, 0f, 10f, dt); boss.vz = Math3D.damp(boss.vz, 0f, 10f, dt)
            boss.telegraphTimer -= dt
            if (boss.telegraphTimer <= 0f) {
                boss.lungeTimer = 0.48f; boss.attackSwingAnim = 1f
                boss.vx = dirX * 18f; boss.vz = dirZ * 18f; boss.vy = 8.2f
                boss.squashY = 1.18f; boss.squashVelY = 0.6f
                spawnBurst(boss.x, boss.y + 0.6f, boss.z, 0.94f, 0.56f, 0.18f, 14, 7.5f)
            }
            return
        }
        if (boss.lungeTimer > 0f) {
            boss.lungeTimer -= dt
            if (Math3D.dist(boss.x, boss.y + 1.1f, boss.z, playerX, playerY + 1f, playerZ) < 3.4f) {
                hurtPlayer(16, dirX, dirZ); boss.lungeTimer = 0f
                camShake = 0.42f
                spawnBurst(boss.x, boss.y + 0.4f, boss.z, 0.98f, 0.64f, 0.22f, 12, 8f)
            }
            return
        }
        boss.attackTimer -= dt
        if (distXZ > 3.6f) {
            boss.vx = Math3D.damp(boss.vx, dirX * 8.2f, 6.5f, dt)
            boss.vz = Math3D.damp(boss.vz, dirZ * 8.2f, 6.5f, dt)
        } else {
            boss.vx = Math3D.damp(boss.vx, 0f, 8f, dt); boss.vz = Math3D.damp(boss.vz, 0f, 8f, dt)
            if (boss.attackTimer <= 0f) {
                boss.attackTimer = 1.45f; boss.attackSwingAnim = 1f
                hurtPlayer(14, dirX, dirZ)
                spawnBurst(boss.x + dirX * 1.4f, 1.0f, boss.z + dirZ * 1.4f, 0.98f, 0.60f, 0.18f, 10, 6f)
            }
        }
        if (distXZ in 6.5f..20f && boss.attackTimer <= 0f) {
            boss.telegraphTimer = 0.60f; boss.attackTimer = 3.0f
        }
    }

    private fun hurtPlayer(dmg: Int, pushX: Float, pushZ: Float, fromCitizen: Boolean = false) {
        val eff = effectiveChar()
        val canTake = phase == GamePhase.PLAYING ||
            battleState == BattleMatchState.FIGHTING ||
            (fromCitizen && phase == GamePhase.FREE_ROAM)
        if (hurtInvuln > 0f || !canTake ||
            (eff == PlayableCharacter.AVA_STARR && isInvisible) ||
            (eff == PlayableCharacter.LOKI && isLokiGolden) ||
            eff == PlayableCharacter.MOON_KNIGHT ||
            (eff == PlayableCharacter.DR_STRANGE && isStrangeShield)
        ) return
        val dmgMult = when {
            forceShieldTimer > 0f -> 0.30f
            isSpiderHero(eff) -> 0.55f // High resistance for ALL 4 Spider-Men!
            eff == PlayableCharacter.SHURI && isShuriSurge -> 0.50f
            else -> 1.0f
        }
        val finalDmg = if (fromCitizen) dmg.coerceAtLeast(1) else (dmg * dmgMult).toInt().coerceAtLeast(1)
        health = (health - finalDmg).coerceAtLeast(0)
        timeSinceHurt = 0f
        regenAccum = 0f
        hitFlash = 1f; hurtInvuln = if (fromCitizen) 0.55f else 0.85f; camShake = if (fromCitizen) 0.16f else 0.45f; combo = 0
        squashY = 0.82f; squashVelY = -1.2f
        velX += pushX * (if (fromCitizen) 3.5f else 9f); velZ += pushZ * (if (fromCitizen) 3.5f else 9f)
        audio.playHurt()
        spawnBurst(playerX, playerY + 1.2f, playerZ, 0.96f, 0.22f, 0.26f, if (fromCitizen) 5 else 10, 5.8f)
        if (health <= 0) {
            if (battleState == BattleMatchState.FIGHTING) {
                battleState = BattleMatchState.DEFEAT
                showBanner("DERROTA EN BATALLA", 4.0f)
                emitHud()
            } else if (phase == GamePhase.FREE_ROAM) {
                health = maxHealth
                showBanner("RECUPERADO", 2.0f)
            } else {
                phase = GamePhase.DEFEAT
                showBanner("DERROTA — INTÉNTALO DE NUEVO", 4.0f)
                emitHud()
            }
        }
    }

    private fun updateBossPose(boss: BossFighter, sp: Float, dt: Float) {
        val isWolv = boss.kind == BossKind.WOLVERINE
        // Lightweight spring-damper squash & stretch physics for both minifigure bosses
        val springForce = (1f - boss.squashY) * 150f - boss.squashVelY * 14f
        boss.squashVelY += springForce * dt
        boss.squashY = (boss.squashY + boss.squashVelY * dt).coerceIn(0.74f, 1.24f)

        val targetBob: Float
        when {
            boss.stunTimer > 0f -> {
                targetBob = -0.01f
                boss.bodyPitchDeg = Math3D.damp(boss.bodyPitchDeg, -8f, 10f, dt)
                boss.bodyRollDeg = Math3D.damp(boss.bodyRollDeg, sin(timeSeconds * 16f) * 6f, 14f, dt)
                boss.leftArmPitch = -32f; boss.rightArmPitch = -32f
                boss.leftArmRoll = 36f; boss.rightArmRoll = -36f
                boss.leftLegPitch = -8f; boss.rightLegPitch = 8f
            }
            boss.telegraphTimer > 0f -> {
                targetBob = -0.025f
                boss.bodyPitchDeg = Math3D.damp(boss.bodyPitchDeg, if (isWolv) 26f else 20f, 12f, dt)
                boss.bodyRollDeg = Math3D.damp(boss.bodyRollDeg, if (isWolv) 0f else boss.strafeDir * 10f, 10f, dt)
                boss.leftArmPitch = if (isWolv) 36f else 24f; boss.rightArmPitch = if (isWolv) 36f else -28f
                boss.leftArmRoll = 30f; boss.rightArmRoll = -30f
                boss.leftLegPitch = -22f; boss.rightLegPitch = 20f
            }
            boss.attackSwingAnim > 0.05f -> {
                val swing = sin(boss.attackSwingAnim * 3.14f)
                targetBob = 0.018f * swing
                boss.bodyPitchDeg = (if (isWolv) 22f else 20f) * swing
                if (!isWolv && boss.comboStep == 1) {
                    boss.bodyRollDeg = -18f * swing
                    boss.rightArmPitch = -124f * swing; boss.leftArmPitch = -22f
                    boss.leftLegPitch = -28f * swing; boss.rightLegPitch = 28f * swing
                } else if (!isWolv && boss.comboStep == 2) {
                    boss.bodyRollDeg = 18f * swing
                    boss.leftArmPitch = -124f * swing; boss.rightArmPitch = -22f
                    boss.leftLegPitch = 28f * swing; boss.rightLegPitch = -28f * swing
                } else {
                    boss.bodyRollDeg = sin(boss.attackSwingAnim * 6.28f) * 14f
                    boss.rightArmPitch = -118f * swing; boss.leftArmPitch = -98f * swing
                    boss.leftLegPitch = -26f * swing; boss.rightLegPitch = 26f * swing
                }
                boss.rightArmRoll = -24f; boss.leftArmRoll = 24f
            }
            sp > 0.9f -> {
                val s = sin(boss.runCycle)
                targetBob = abs(s) * 0.025f
                boss.bodyPitchDeg = Math3D.damp(boss.bodyPitchDeg, if (isWolv) 18f else 13f, 11f, dt)
                boss.bodyRollDeg = Math3D.damp(boss.bodyRollDeg, s * (if (isWolv) 7.5f else 9f), 14f, dt)
                boss.leftArmPitch = s * 58f - 14f; boss.rightArmPitch = -s * 58f - 14f
                boss.leftArmRoll = 18f; boss.rightArmRoll = -18f
                boss.leftLegPitch = -s * 52f; boss.rightLegPitch = s * 52f
            }
            else -> {
                val breathe = sin(timeSeconds * (if (isWolv) 2.6f else 3.1f))
                targetBob = breathe * 0.008f
                boss.bodyPitchDeg = Math3D.damp(boss.bodyPitchDeg, (if (isWolv) 8f else 5f) + breathe * 2f, 8f, dt)
                boss.bodyRollDeg = Math3D.damp(boss.bodyRollDeg, 0f, 8f, dt)
                boss.leftArmPitch = -18f + breathe * 3f; boss.rightArmPitch = -14f - breathe * 3f
                boss.leftArmRoll = 18f; boss.rightArmRoll = -18f
                boss.leftLegPitch = -10f; boss.rightLegPitch = 10f
            }
        }
        boss.leftKneePitch = 0f; boss.rightKneePitch = 0f
        boss.headBobY = Math3D.damp(boss.headBobY, targetBob, 16f, dt)
    }

    private fun updateProjectiles(dt: Float) {
        val boss = activeBoss()
        for (p in projectiles) {
            if (!p.active) continue
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt
            p.life -= dt
            if (p.life <= 0f || p.y < 0f) { p.active = false; continue }
            if (p.isEnemy) {
                if (Math3D.distSq(p.x, p.y, p.z, playerX, playerY + 1.1f, playerZ) < 1.85f * 1.85f) {
                    p.active = false
                    val l = sqrt(p.vx * p.vx + p.vz * p.vz).coerceAtLeast(1f)
                    hurtPlayer(8, p.vx / l, p.vz / l)
                }
                continue
            }
            if (!p.isEnemy && boss != null && Math3D.distSq(p.x, p.y, p.z, boss.x, boss.y + 1.2f, boss.z) < 2.3f * 2.3f) {
                p.active = false
                val l = sqrt(p.vx * p.vx + p.vz * p.vz).coerceAtLeast(1f)
                val (dmg, stun, kb) = when (p.kind) {
                    1 -> Triple(9f, 0.3f, 6f)
                    2 -> Triple(6f, 0.1f, 3.5f)
                    3 -> Triple(7f, 0.7f, 10f)
                    4 -> Triple(8f, 0.4f, 8f)
                    5 -> Triple(10f, 0.35f, 7f)
                    6 -> Triple(13f, 0.65f, 9f)
                    7 -> Triple(11f, 0.55f, 8f)
                    8 -> Triple(16f, 0.75f, 12f)
                    9 -> Triple(9f, 1.15f, 10f)
                    10 -> Triple(34f, 0.85f, 18f) // Shang-Chi Ten Rings massive damage!
                    11 -> Triple(11f, 0.60f, 14f) // Namor hydro water blast
                    12 -> Triple(24f, 0.45f, 12f) // Cyclops optic beam!
                    else -> Triple(5f, 0.65f, 2.5f)
                }
                boss.stunTimer = (boss.stunTimer + stun).coerceAtMost(1.8f)
                damageBoss(boss, dmg, p.vx / l, p.vz / l, knockback = kb)
                audio.playHit()
                spawnBurst(boss.x, boss.y + 1.2f, boss.z, 1.0f, 0.78f, 0.32f, 10, 6f)
                continue
            }
            // Hit Battle Mode opponents!
            if (!p.isEnemy && battleState == BattleMatchState.FIGHTING) {
                var hitBf = false
                for (bf in battleFighters) {
                    if (bf.defeated) continue
                    if (Math3D.distSq(p.x, p.y, p.z, bf.x, bf.y + 1.2f, bf.z) < 2.25f * 2.25f) {
                        p.active = false
                        val l = sqrt(p.vx * p.vx + p.vz * p.vz).coerceAtLeast(1f)
                        val dmg = when (p.kind) {
                            10 -> 34f; 12 -> 24f; 8 -> 18f; 6 -> 15f; 7 -> 14f; 1 -> 13f; 5 -> 13f; 4 -> 12f; 11 -> 13f; 9 -> 11f; 2 -> 9f; 3 -> 10f; else -> 8f
                        }
                        bf.stunTimer = (bf.stunTimer + 0.35f).coerceAtMost(1.5f)
                        damageBattleFighter(bf, dmg, p.vx / l, p.vz / l, 9f)
                        audio.playHit()
                        spawnBurst(bf.x, bf.y + 1.2f, bf.z, 1.0f, 0.78f, 0.32f, 9, 6f)
                        hitBf = true
                        break
                    }
                }
                if (hitBf) continue
            }
            // Hit free-roam LEGO citizen NPCs (30% retaliation chance)!
            if (!p.isEnemy && citizens.isNotEmpty()) {
                var hitNpc = false
                for (npc in citizens) {
                    if (npc.defeated) continue
                    if (Math3D.distSq(p.x, p.y, p.z, npc.x, npc.y + 1.05f, npc.z) < 1.85f * 1.85f) {
                        p.active = false
                        val l = sqrt(p.vx * p.vx + p.vz * p.vz).coerceAtLeast(1f)
                        val dmg = when (p.kind) {
                            10 -> 32f; 12 -> 28f; 8 -> 20f; 6 -> 18f; 7 -> 16f; 1 -> 16f; 5 -> 15f; else -> 10f
                        }
                        damageCitizen(npc, dmg, p.vx / l, p.vz / l)
                        audio.playHit()
                        hitNpc = true
                        break
                    }
                }
                if (hitNpc) continue
            }
            // Earth-828 & Earth-616 street/flying car impact: powers damage & EXPLODE cars!
            if (!p.isEnemy && (activeZone == GameZone.EARTH_828_CITY || activeZone == GameZone.EARTH_616_CITY) && p.kind != 0) {
                for (c in activeTrafficCars()) {
                    if (c.grabbed || c.exploded) continue
                    if (Math3D.distSq(p.x, p.y, p.z, c.x, c.y, c.z) < 3.6f * 3.6f) {
                        p.active = false
                        val l = sqrt(p.vx * p.vx + p.vz * p.vz).coerceAtLeast(1f)
                        val carDmg = when (p.kind) {
                            10, 12, 8 -> 110f
                            1, 4, 5, 6, 7 -> 65f
                            else -> 42f
                        }
                        damageTrafficCar(c, carDmg, p.vx / l, p.vz / l, if (p.kind != 2) 20f else 6f)
                        spawnBurst(p.x, p.y, p.z, 1.0f, 0.68f, 0.22f, 8, 6.5f)
                        break
                    }
                }
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (pt in particles) {
            if (!pt.active) continue
            pt.life -= dt
            if (pt.life <= 0f) { pt.active = false; continue }
            pt.vy += pt.gravity * dt
            pt.x += pt.vx * dt; pt.y += pt.vy * dt; pt.z += pt.vz * dt
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int, speed: Float) {
        val maxP = quality.maxParticles
        var spawned = 0
        for (i in 0 until maxP) {
            val pt = particles[i]
            if (pt.active) continue
            val theta = rng.nextFloat() * 6.283f
            val phi = (rng.nextFloat() - 0.25f) * 2.4f
            val spd = speed * (0.35f + rng.nextFloat() * 0.75f)
            pt.x = x; pt.y = y; pt.z = z
            pt.vx = cos(theta) * spd; pt.vy = sin(phi) * spd + 1.5f; pt.vz = sin(theta) * spd
            pt.r = r; pt.g = g; pt.b = b
            pt.size = 0.22f + rng.nextFloat() * 0.34f
            pt.maxLife = 0.35f + rng.nextFloat() * 0.45f; pt.life = pt.maxLife; pt.gravity = -6.5f
            pt.active = true
            spawned++
            if (spawned >= count) break
        }
    }

    private fun cameraSizeScale(): Float {
        if (selectedCharacter != PlayableCharacter.ANT_MAN && selectedCharacter != PlayableCharacter.CUSTOM_GLB) return 1.0f
        return customScaleCurrent.coerceIn(0.24f, 2.55f)
    }

    private fun updateCameraInstant() {
        val camScale = cameraSizeScale()
        val dist = 4.8f * camScale
        camTargetX = playerX; camTargetY = playerY + (1.95f * camScale).coerceAtLeast(0.42f); camTargetZ = playerZ
        camPosX = camTargetX - Math3D.sinD(camYaw) * Math3D.cosD(camPitch) * dist
        camPosY = (camTargetY + Math3D.sinD(camPitch) * dist + 0.85f * camScale).coerceAtLeast(0.32f)
        camPosZ = camTargetZ - Math3D.cosD(camYaw) * Math3D.cosD(camPitch) * dist
    }

    private fun updateCamera(dt: Float) {
        // Act 4 close-up cinematic camera locked directly in front of Thor during his speech!
        if (act4CutsceneActive) {
            camFov = Math3D.damp(camFov, 42f, 5f, dt)
            val tx = playerX + sin(timeSeconds * 0.38f) * 0.28f
            val ty = playerY + 1.56f
            val tz = playerZ + 2.65f
            camPosX = Math3D.damp(camPosX, tx, 6.5f, dt)
            camPosY = Math3D.damp(camPosY, ty, 6.5f, dt)
            camPosZ = Math3D.damp(camPosZ, tz, 6.5f, dt)
            camTargetX = Math3D.damp(camTargetX, playerX, 8f, dt)
            camTargetY = Math3D.damp(camTargetY, playerY + 1.48f, 8f, dt)
            camTargetZ = Math3D.damp(camTargetZ, playerZ, 8f, dt)
            return
        }
        val camScale = cameraSizeScale()
        val speed = sqrt(velX * velX + velZ * velZ)
        val targetDist = when {
            planetViewActive -> 6.6f
            isSwinging -> 7.4f + (speed * 0.08f).coerceAtMost(2.0f)
            else -> (4.8f + (speed * 0.06f).coerceAtMost(1.3f)) * camScale
        }
        val targetFov = when {
            planetViewActive -> 66f
            activeZone == GameZone.BATTLEWORLD_SURFACE && isSwinging -> 54f + (speed * 0.16f).coerceAtMost(4f)
            activeZone == GameZone.BATTLEWORLD_SURFACE -> 49f + (speed * 0.14f).coerceAtMost(4f) // Moderate FOV trim for massive Battleworld FPS!
            isSwinging -> 65f + (speed * 0.24f).coerceAtMost(7f)
            zipVisualTimer > 0f -> 69f
            else -> 56f + (speed * 0.18f).coerceAtMost(4f)
        }
        camFov = Math3D.damp(camFov, targetFov, 5.5f, dt)

        val effectivePitch = if (planetViewActive) -22f else camPitch
        if (planetViewActive) {
            camYaw = Math3D.lerpAngleDeg(camYaw, 188f, dt * 4.5f)
            camPitch = Math3D.damp(camPitch, -22f, 4.5f, dt)
        } else if (lockOnKind != 0) {
            val lt = resolveLockOnTarget()
            if (lt != null && distPlayer(lt.x, lt.y, lt.z) < 58f) {
                val desiredYaw = atan2(lt.x - playerX, lt.z - playerZ) * Math3D.RAD_TO_DEG
                camYaw = Math3D.lerpAngleDeg(camYaw, desiredYaw, (dt * 4.2f).coerceAtMost(1f))
            } else {
                lockOnKind = 0; lockOnId = -1
            }
        }
        val focusOffsetY = if (planetViewActive) 2.3f else (1.85f * camScale).coerceAtLeast(0.38f)
        val focusX = playerX; val focusY = playerY + focusOffsetY; val focusZ = playerZ
        val offX = -Math3D.sinD(camYaw) * Math3D.cosD(effectivePitch) * targetDist
        val offY = Math3D.sinD(effectivePitch) * targetDist + (if (planetViewActive) -0.7f else 0.78f * camScale)
        val offZ = -Math3D.cosD(camYaw) * Math3D.cosD(effectivePitch) * targetDist

        var hitT = 1f
        if (activeZone == GameZone.EARTH_828_CITY || activeZone == GameZone.EARTH_616_CITY || activeZone == GameZone.EARTH_1127_CITY) {
            val activeBuildings = when (activeZone) {
                GameZone.EARTH_828_CITY -> Earth828Layout.buildings
                GameZone.EARTH_616_CITY -> Earth616Layout.buildings
                else -> WorldLayout.buildings
            }
            for (b in activeBuildings) {
                val t = Math3D.rayAabbHitT(
                    focusX, focusY, focusZ, offX, offY, offZ,
                    b.minX - 0.5f, 0f, b.minZ - 0.5f, b.maxX + 0.5f, b.height + 0.5f, b.maxZ + 0.5f
                )
                if (t < hitT) hitT = t
            }
        }
        val extraFlyDist = if (isFlyingFantasticar) 4.6f else if (activeZone == GameZone.SPACE && isPilotingRocket) 5.8f else if (activeZone == GameZone.SPACE) 2.2f else 0f
        val ct = hitT.coerceIn(0.28f, 1f)
        val distScale = if (isFlyingFantasticar) 1.65f else if (activeZone == GameZone.SPACE && isPilotingRocket) 1.75f else 1f
        var targetCamX = focusX + offX * ct * distScale
        var targetCamY = focusY + offY * ct + extraFlyDist * 0.35f
        if (activeZone != GameZone.SPACE) {
            targetCamY = targetCamY.coerceAtLeast((0.65f * camScale).coerceAtLeast(0.28f))
        }
        var targetCamZ = focusZ + offZ * ct * distScale

        // Clamp camera inside indoor walls when in Penthouse, Garage, or Castle Doom Throne Room
        when (activeZone) {
            GameZone.BAXTER_PENTHOUSE -> {
                targetCamX = targetCamX.coerceIn(-Earth828Layout.INT_HALF_W + 1.0f, Earth828Layout.INT_HALF_W - 1.0f)
                targetCamY = targetCamY.coerceIn(1.1f, Earth828Layout.INT_CEIL_H - 0.8f)
                targetCamZ = targetCamZ.coerceIn(-Earth828Layout.INT_HALF_D + 1.0f, Earth828Layout.INT_HALF_D - 1.0f)
            }
            GameZone.BAXTER_GARAGE -> {
                targetCamX = targetCamX.coerceIn(-LatveriaLayout.GARAGE_HALF_W + 1.0f, LatveriaLayout.GARAGE_HALF_W - 1.0f)
                targetCamY = targetCamY.coerceIn(1.1f, LatveriaLayout.GARAGE_CEIL_H - 0.8f)
                targetCamZ = targetCamZ.coerceIn(-LatveriaLayout.GARAGE_HALF_D + 1.0f, LatveriaLayout.GARAGE_HALF_D - 1.0f)
            }
            GameZone.STEVE_HOUSE_INTERIOR -> {
                targetCamX = targetCamX.coerceIn(-Earth828Layout.STEVE_INT_HALF_W + 0.8f, Earth828Layout.STEVE_INT_HALF_W - 0.8f)
                targetCamY = targetCamY.coerceIn(1.1f, Earth828Layout.STEVE_INT_CEIL_H - 0.7f)
                targetCamZ = targetCamZ.coerceIn(-Earth828Layout.STEVE_INT_HALF_D + 0.8f, Earth828Layout.STEVE_INT_HALF_D - 0.8f)
            }
            GameZone.DOOM_CASTLE_INTERIOR -> {
                val maxCamX = if (playerX >= LatveriaLayout.LAB_DOOR_X - 1.5f) LatveriaLayout.LAB_MAX_X - 0.9f else LatveriaLayout.DOOM_INT_HALF_W - 1.0f
                val maxCamY = if (playerX >= LatveriaLayout.LAB_DOOR_X - 0.5f) LatveriaLayout.LAB_CEIL_H - 0.8f else LatveriaLayout.DOOM_INT_CEIL_H - 0.9f
                val minCamZ = if (playerX >= LatveriaLayout.LAB_DOOR_X - 0.5f) LatveriaLayout.LAB_MIN_Z + 0.8f else -LatveriaLayout.DOOM_INT_HALF_D + 1.0f
                val maxCamZ = if (playerX >= LatveriaLayout.LAB_DOOR_X - 0.5f) LatveriaLayout.LAB_MAX_Z - 0.8f else LatveriaLayout.DOOM_INT_HALF_D - 1.0f
                targetCamX = targetCamX.coerceIn(-LatveriaLayout.DOOM_INT_HALF_W + 1.0f, maxCamX)
                targetCamY = targetCamY.coerceIn(1.2f, maxCamY)
                targetCamZ = targetCamZ.coerceIn(minCamZ, maxCamZ)
            }
            GameZone.AVENGERS_INTERIOR -> {
                targetCamX = targetCamX.coerceIn(-AvengersInteriorLayout.HALF_W + 1.0f, AvengersInteriorLayout.HALF_W - 1.0f)
                targetCamY = targetCamY.coerceIn(1.2f, AvengersInteriorLayout.HEIGHT - 0.9f)
                targetCamZ = targetCamZ.coerceIn(-AvengersInteriorLayout.HALF_D + 1.0f, AvengersInteriorLayout.HALF_D - 1.0f)
            }
            GameZone.BIG_SHIP_INTERIOR -> {
                targetCamX = targetCamX.coerceIn(-Earth616Layout.SHIP_INT_HALF_W + 1.0f, Earth616Layout.SHIP_INT_HALF_W - 1.0f)
                targetCamY = targetCamY.coerceIn(1.2f, Earth616Layout.SHIP_INT_HEIGHT - 0.9f)
                targetCamZ = targetCamZ.coerceIn(-Earth616Layout.SHIP_INT_HALF_D + 1.0f, Earth616Layout.SHIP_INT_HALF_D - 1.0f)
            }
            GameZone.X_MANSION_INTERIOR -> {
                targetCamX = targetCamX.coerceIn(-Earth10005Layout.INT_HALF_W + 1.0f, Earth10005Layout.INT_HALF_W - 1.0f)
                targetCamY = targetCamY.coerceIn(1.2f, Earth10005Layout.INT_HEIGHT - 0.9f)
                targetCamZ = targetCamZ.coerceIn(-Earth10005Layout.INT_HALF_D + 1.0f, Earth10005Layout.INT_HALF_D - 1.0f)
            }
            GameZone.EARTH_1127_CITY -> {
                val cdx = targetCamX - WorldLayout.PLANET_X
                val cdy = targetCamY - WorldLayout.PLANET_Y
                val cdz = targetCamZ - WorldLayout.PLANET_Z
                val cDist = sqrt(cdx * cdx + cdy * cdy + cdz * cdz).coerceAtLeast(0.01f)
                val minCamR = WorldLayout.PLANET_RADIUS + 2.4f
                if (cDist < minCamR) {
                    val s = minCamR / cDist
                    targetCamX = WorldLayout.PLANET_X + cdx * s
                    targetCamY = WorldLayout.PLANET_Y + cdy * s
                    targetCamZ = WorldLayout.PLANET_Z + cdz * s
                }
            }
            else -> Unit
        }

        camPosX = Math3D.damp(camPosX, targetCamX, 11f, dt)
        camPosY = Math3D.damp(camPosY, targetCamY, 11f, dt)
        camPosZ = Math3D.damp(camPosZ, targetCamZ, 11f, dt)
        if (camShake > 0.01f) {
            camPosX += (rng.nextFloat() - 0.5f) * camShake * 0.9f
            camPosY += (rng.nextFloat() - 0.5f) * camShake * 0.9f
        }
        val lookAheadY = if (planetViewActive) 10.5f else 0f
        val lookAheadZ = if (planetViewActive) -12f else 0f
        val lookAheadX = if (planetViewActive) -3f else 0f
        camTargetX = Math3D.damp(camTargetX, focusX + lookAheadX, 14f, dt)
        camTargetY = Math3D.damp(camTargetY, focusY + lookAheadY, 14f, dt)
        camTargetZ = Math3D.damp(camTargetZ, focusZ + lookAheadZ, 14f, dt)
    }

    private fun updateMenuPose() {
        pose.x = playerX; pose.y = playerY; pose.z = playerZ
        pose.yawDeg = 180f
        val breathe = sin(timeSeconds * 2.1f)
        pose.bodyPitchDeg = 8f + breathe * 1.8f; pose.bodyRollDeg = 0f
        pose.headPitchDeg = -10f + breathe * 1.5f; pose.headYawDeg = sin(timeSeconds * 0.55f) * 16f
        pose.leftArmPitch = -24f + breathe * 3f; pose.leftArmRoll = 18f
        pose.rightArmPitch = -12f - breathe * 3f; pose.rightArmRoll = -18f
        pose.leftLegPitch = -12f; pose.rightLegPitch = 10f
        pose.leftKneePitch = 0f; pose.rightKneePitch = 0f
        pose.squashY = 1f + breathe * 0.015f
        pose.headBobY = breathe * 0.006f
        pose.shadowY = 0.04f; pose.shadowScale = 1.0f
        pose.isSwinging = false; pose.zipWebActive = false; pose.previewAnchorValid = false
        pose.hitFlash = 0f; pose.punchTimer = 0f
        // Keep Wolverine idling heroically on the menu background with gentle breathing
        val wBreathe = sin(timeSeconds * 2.4f + 0.8f)
        wolverine.bodyPitchDeg = 8f + wBreathe * 1.8f
        wolverine.bodyRollDeg = 0f
        wolverine.leftArmPitch = -20f + wBreathe * 3f
        wolverine.rightArmPitch = -16f - wBreathe * 3f
        wolverine.leftArmRoll = 18f
        wolverine.rightArmRoll = -18f
        wolverine.leftLegPitch = -10f
        wolverine.rightLegPitch = 10f
        wolverine.squashY = 1f + wBreathe * 0.014f
        wolverine.headBobY = wBreathe * 0.006f
    }

    private fun updatePose(dt: Float) {
        val hSpeed = sqrt(velX * velX + velZ * velZ)
        pose.x = playerX; pose.y = playerY; pose.z = playerZ; pose.yawDeg = playerYaw
        pose.hitFlash = hitFlash; pose.punchTimer = punchTimer; pose.punchComboStep = punchComboStep
        pose.isSwinging = isSwinging
        pose.swingAnchorX = swingAnchorX; pose.swingAnchorY = swingAnchorY; pose.swingAnchorZ = swingAnchorZ
        pose.zipWebActive = zipVisualTimer > 0f
        pose.zipTargetX = zipTargetX; pose.zipTargetY = zipTargetY; pose.zipTargetZ = zipTargetZ
        pose.previewAnchorValid = !isSwinging && previewAnchorValid
        pose.previewAnchorX = previewAnchorX; pose.previewAnchorY = previewAnchorY; pose.previewAnchorZ = previewAnchorZ

        // Lightweight damped-spring squash & stretch physics (zero GC, ~4 floats/frame)
        val springForce = (1f - squashY) * 145f - squashVelY * 14.5f
        squashVelY += springForce * dt
        squashY = (squashY + squashVelY * dt).coerceIn(0.74f, 1.24f)
        pose.squashY = squashY

        var shadowY = when (activeZone) {
            GameZone.BAXTER_PENTHOUSE -> {
                if (abs(playerX) < Earth828Layout.INT_PIT_HALF_W && abs(playerZ) < Earth828Layout.INT_PIT_HALF_D) 0.03f else Earth828Layout.INT_UPPER_Y + 0.03f
            }
            GameZone.BAXTER_GARAGE, GameZone.STEVE_HOUSE_INTERIOR -> 0.03f
            GameZone.DOOM_CASTLE_INTERIOR -> LatveriaLayout.getDoomInteriorFloorY(playerX, playerZ) + 0.03f
            GameZone.AVENGERS_INTERIOR, GameZone.BIG_SHIP_INTERIOR -> 0.03f
            GameZone.X_MANSION_INTERIOR -> if (playerZ < -7.5f && abs(playerX) < 5.2f) ((-7.5f - playerZ) / 9.0f).coerceIn(0f, 1f) * 3.8f + 0.03f else 0.03f
            GameZone.LATVERIA_CITY -> LatveriaLayout.getExteriorFloorY(playerX, playerZ) + 0.04f
            GameZone.BATTLEWORLD_SURFACE -> maxOf(BattleworldLayout.getGroundHeight(playerX, playerZ), BattleworldLayout.WATER_Y) + 0.05f
            GameZone.SPACE -> playerY - 12f
            else -> if (onAlternatePlanet) playerY - 0.1f else 0.04f
        }
        if (activeZone == GameZone.EARTH_828_CITY && !isFlyingFantasticar) {
            for (b in Earth828Layout.buildings) {
                if (playerX in b.minX..b.maxX && playerZ in b.minZ..b.maxZ && playerY >= b.height - 0.5f && b.height + 0.04f > shadowY) {
                    shadowY = b.height + 0.04f
                }
            }
        } else if (activeZone == GameZone.EARTH_616_CITY) {
            for (b in Earth616Layout.buildings) {
                if (playerX in b.minX..b.maxX && playerZ in b.minZ..b.maxZ && playerY >= b.height - 0.5f && b.height + 0.04f > shadowY) {
                    shadowY = b.height + 0.04f
                }
            }
        } else if (activeZone == GameZone.EARTH_1127_CITY && !onAlternatePlanet) {
            for (b in WorldLayout.buildings) {
                if (playerX in b.minX..b.maxX && playerZ in b.minZ..b.maxZ && playerY >= b.height - 0.5f && b.height + 0.04f > shadowY) {
                    shadowY = b.height + 0.04f
                }
            }
            for (br in WorldLayout.bridges) {
                if (playerX in (br.x - br.width * 0.5f)..(br.x + br.width * 0.5f) &&
                    playerZ in (br.z - br.depth * 0.5f)..(br.z + br.depth * 0.5f) &&
                    playerY >= br.y + br.thickness * 0.5f - 0.4f
                ) {
                    val top = br.y + br.thickness * 0.5f + 0.04f
                    if (top > shadowY) shadowY = top
                }
            }
        }
        pose.shadowY = shadowY
        pose.shadowScale = (1.10f - (playerY - shadowY).coerceAtLeast(0f) * 0.032f).coerceIn(0.35f, 1.10f)

        // Snappy, expressive minifigure motion (rigid hip-hinged legs + bent arm swings + lively head bob)
        val targetHeadBob: Float
        if (punchTimer > 0f) {
            val swing = sin((punchTimer / 0.24f).coerceIn(0f, 1f) * 3.14f)
            targetHeadBob = -0.015f * swing
            pose.headYawDeg = Math3D.damp(pose.headYawDeg, if (punchComboStep == 1) -14f else if (punchComboStep == 2) 14f else 0f, 18f, dt)
            when (punchComboStep) {
                1 -> {
                    pose.bodyPitchDeg = 22f * swing; pose.bodyRollDeg = -16f * swing
                    pose.rightArmPitch = -112f * swing; pose.rightArmRoll = -22f
                    pose.leftArmPitch = -24f; pose.leftArmRoll = 22f
                    pose.leftLegPitch = -28f * swing; pose.rightLegPitch = 28f * swing
                }
                2 -> {
                    pose.bodyPitchDeg = 24f * swing; pose.bodyRollDeg = 16f * swing
                    pose.leftArmPitch = -116f * swing; pose.leftArmRoll = 22f
                    pose.rightArmPitch = -24f; pose.rightArmRoll = -22f
                    pose.leftLegPitch = 28f * swing; pose.rightLegPitch = -28f * swing
                }
                else -> {
                    pose.bodyPitchDeg = 26f * swing; pose.bodyRollDeg = 0f
                    pose.leftArmPitch = -126f * swing; pose.rightArmPitch = -126f * swing
                    pose.leftArmRoll = 18f; pose.rightArmRoll = -18f
                    pose.rightLegPitch = -68f * swing; pose.leftLegPitch = 30f * swing
                }
            }
        } else if (isSwinging) {
            targetHeadBob = 0.012f
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, 36f, 9f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, -inputMoveX * 24f, 8f, dt)
            pose.headPitchDeg = -24f
            pose.headYawDeg = Math3D.damp(pose.headYawDeg, -inputMoveX * 18f, 10f, dt)
            pose.rightArmPitch = -142f; pose.rightArmRoll = -12f
            pose.leftArmPitch = -28f; pose.leftArmRoll = 34f
            pose.leftLegPitch = -32f; pose.rightLegPitch = 26f
        } else if (flipTimer > 0f) {
            targetHeadBob = 0f
            pose.bodyPitchDeg = (1f - (flipTimer / 0.65f).coerceIn(0f, 1f)) * 360f
            pose.bodyRollDeg = 0f; pose.headPitchDeg = -10f; pose.headYawDeg = 0f
            pose.leftArmPitch = -58f; pose.rightArmPitch = -58f
            pose.leftArmRoll = 20f; pose.rightArmRoll = -20f
            pose.leftLegPitch = -48f; pose.rightLegPitch = -36f
        } else if (isSwimming) {
            // Full freestyle swimming animation applied to ALL characters!
            val moving = hSpeed > 0.6f
            val stroke = sin(swimCycle)
            val strokeCos = cos(swimCycle)
            targetHeadBob = stroke * 0.045f
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, if (moving) 72f else 12f, 10f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, if (moving) stroke * 18f else 0f, 10f, dt)
            pose.headPitchDeg = if (moving) -56f + strokeCos * 6f else -8f
            pose.headYawDeg = Math3D.damp(pose.headYawDeg, if (moving) strokeCos * 14f else 0f, 10f, dt)
            pose.leftArmPitch = if (moving) -(swimCycle * 57.3f % 360f) else -45f + stroke * 18f
            pose.rightArmPitch = if (moving) -((swimCycle * 57.3f + 180f) % 360f) else -45f - stroke * 18f
            pose.leftArmRoll = if (moving) 22f else 38f
            pose.rightArmRoll = if (moving) -22f else -38f
            val kick = sin(swimCycle * 2.2f) * (if (moving) 38f else 22f)
            pose.leftLegPitch = kick
            pose.rightLegPitch = -kick
        } else if (!grounded) {
            val dive = if (velY < -3f) 28f else -10f
            targetHeadBob = if (velY > 0f) 0.016f else -0.01f
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, dive, 8f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, -inputMoveX * 12f, 8f, dt)
            pose.headPitchDeg = -dive * 0.5f
            pose.headYawDeg = Math3D.damp(pose.headYawDeg, 0f, 10f, dt)
            pose.leftArmPitch = -46f; pose.leftArmRoll = 28f
            pose.rightArmPitch = -22f; pose.rightArmRoll = -28f
            pose.leftLegPitch = -38f; pose.rightLegPitch = 28f
        } else if (hSpeed > 0.7f) {
            val s = sin(runCycle)
            val bob = abs(s) * 0.024f
            targetHeadBob = bob
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, 12f + (hSpeed / 15f) * 10f, 12f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, s * 6.5f, 14f, dt)
            pose.headPitchDeg = -10f - abs(s) * 4f
            pose.headYawDeg = Math3D.damp(pose.headYawDeg, -s * 7f, 14f, dt)
            pose.leftArmPitch = s * 62f; pose.rightArmPitch = -s * 62f
            pose.leftArmRoll = 17f; pose.rightArmRoll = -17f
            pose.leftLegPitch = -s * 54f; pose.rightLegPitch = s * 54f
        } else {
            val crouch = landingCrouch * 26f; val breathe = sin(timeSeconds * 2.4f)
            targetHeadBob = breathe * 0.007f - landingCrouch * 0.022f
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, 4f + crouch, 10f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, 0f, 10f, dt)
            pose.headPitchDeg = -4f + breathe * 2f
            pose.headYawDeg = Math3D.damp(pose.headYawDeg, sin(timeSeconds * 0.65f) * 6f, 6f, dt)
            pose.leftArmPitch = -10f - crouch * 0.5f + breathe * 2.5f
            pose.rightArmPitch = -6f - crouch * 0.4f - breathe * 2.5f
            pose.leftArmRoll = 16f; pose.rightArmRoll = -16f
            pose.leftLegPitch = -crouch * 0.55f; pose.rightLegPitch = crouch * 0.35f
        }
        pose.leftKneePitch = 0f; pose.rightKneePitch = 0f
        headBobY = Math3D.damp(headBobY, targetHeadBob, 16f, dt)
        pose.headBobY = headBobY
    }

    private fun resolveBoxFloor(cx: Float, cz: Float, hw: Float, hd: Float, topY: Float, r: Float, curFloor: Float): Float {
        return if (playerX in (cx - hw - r)..(cx + hw + r) && playerZ in (cz - hd - r)..(cz + hd + r) && playerY >= topY - 0.7f && topY > curFloor) topY else curFloor
    }

    private fun resolveSolidBox(
        cx: Float, cz: Float, hw: Float, hd: Float, minY: Float, maxY: Float,
        r: Float, h: Float, curFloor: Float, solidTop: Boolean
    ): Float {
        var outFloor = curFloor
        val minX = cx - hw - r; val maxX = cx + hw + r
        val minZ = cz - hd - r; val maxZ = cz + hd + r
        if (playerX in minX..maxX && playerZ in minZ..maxZ) {
            if (solidTop && playerY >= maxY - 1.1f && velY <= 0f) {
                if (maxY > outFloor) outFloor = maxY
            } else if (playerY < maxY - 0.25f && playerY + h > minY) {
                val dl = abs(playerX - minX); val dr = abs(maxX - playerX)
                val db = abs(playerZ - minZ); val df = abs(maxZ - playerZ)
                when (minOf(dl, dr, db, df)) {
                    dl -> { playerX = minX; if (velX > 0f) velX = 0f }
                    dr -> { playerX = maxX; if (velX < 0f) velX = 0f }
                    db -> { playerZ = minZ; if (velZ > 0f) velZ = 0f }
                    else -> { playerZ = maxZ; if (velZ < 0f) velZ = 0f }
                }
            }
        }
        return outFloor
    }

    private fun resolveSolidCircle(cx: Float, cz: Float, radius: Float, topY: Float, r: Float, h: Float) {
        if (playerY >= topY - 0.2f || playerY + h < 0f) return
        val dx = playerX - cx
        val dz = playerZ - cz
        val minD = radius + r
        val d2 = dx * dx + dz * dz
        if (d2 < minD * minD && d2 > 0.0001f) {
            val d = sqrt(d2)
            val push = minD - d
            playerX += (dx / d) * push
            playerZ += (dz / d) * push
        }
    }

    private fun resolveSolidList(solids: List<Earth828Layout.SolidBox>, r: Float, h: Float, baseFloorY: Float, ceilH: Float) {
        var floorY = baseFloorY
        for (s in solids) {
            val minX = s.minX - r; val maxX = s.maxX + r
            val minZ = s.minZ - r; val maxZ = s.maxZ + r
            if (playerX in minX..maxX && playerZ in minZ..maxZ) {
                if (s.solidTop && playerY >= s.maxY - 0.65f && velY <= 0f) {
                    if (s.maxY > floorY) floorY = s.maxY
                } else if (playerY < s.maxY - 0.25f && playerY + h > s.minY) {
                    val dl = abs(playerX - minX); val dr = abs(maxX - playerX)
                    val db = abs(playerZ - minZ); val df = abs(maxZ - playerZ)
                    when (minOf(dl, dr, db, df)) {
                        dl -> { playerX = minX; if (velX > 0f) velX = 0f }
                        dr -> { playerX = maxX; if (velX < 0f) velX = 0f }
                        db -> { playerZ = minZ; if (velZ > 0f) velZ = 0f }
                        else -> { playerZ = maxZ; if (velZ < 0f) velZ = 0f }
                    }
                }
            }
        }
        if (playerY + h > ceilH - 0.35f) {
            playerY = ceilH - 0.35f - h
            if (velY > 0f) velY = 0f
        }
        if (playerY <= floorY) {
            playerY = floorY; velY = 0f; grounded = true
        } else {
            grounded = false
        }
    }

    private fun distPlayer(x: Float, y: Float, z: Float): Float =
        Math3D.dist(playerX, playerY + 1.2f, playerZ, x, y, z)

    private fun updateReedAllyFollow(dt: Float) {
        val dx = playerX - reedAllyX
        val dz = playerZ - reedAllyZ
        val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
        if (dist > 2.8f) {
            val speed = (dist * 2.2f).coerceIn(4.5f, 12.5f)
            reedAllyX += (dx / dist) * speed * dt
            reedAllyZ += (dz / dist) * speed * dt
            reedAllyYaw = Math3D.lerpAngleDeg(reedAllyYaw, Math3D.yawFromDir(dx, dz), dt * 10f)
            reedAllyWalkPhase += dt * 11f
        }
        // Keep Reed cleanly aligned through the lab doorway if Doom walks inside
        if (playerX > LatveriaLayout.LAB_DOOR_X - 0.5f && reedAllyX < LatveriaLayout.LAB_DOOR_X + 0.4f) {
            reedAllyZ = Math3D.damp(reedAllyZ, LatveriaLayout.LAB_DOOR_Z, 8f, dt)
        }
        reedAllyY = Math3D.damp(reedAllyY, LatveriaLayout.getDoomInteriorFloorY(reedAllyX, reedAllyZ), 12f, dt)
    }

    private fun computeMissionObjective(): String? = when {
        phase != GamePhase.PLAYING -> null
        missionAct == 2 && activeZone == GameZone.BAXTER_GARAGE -> "SUBE AL FANTASTICAR"
        missionAct == 2 && activeZone == GameZone.EARTH_828_CITY && isFlyingFantasticar -> "DIRÍGETE A LATVERIA"
        missionAct == 2 && activeZone == GameZone.LATVERIA_CITY -> "ACÉRCATE AL CASTILLO DE DR. DOOM"
        missionAct == 2 && activeZone == GameZone.DOOM_CASTLE_INTERIOR -> "ACÉRCATE AL TRONO DE DR. DOOM"
        missionAct == 3 && storyStep == 1 -> "ENTRA AL LABORATORIO CON REED RICHARDS"
        missionAct == 3 && storyStep == 3 -> "ACÉRCATE AL EQUIPO EN EL GARAJE"
        missionAct == 3 && storyStep == 4 -> "VE A LA CASA DE STEVE ROGERS (A PIE O EN NAVE)"
        missionAct == 3 && storyStep == 5 -> "DESPÍDETE DE PEGGY CARTER"
        missionAct == 3 && storyStep == 6 && activeZone == GameZone.EARTH_828_CITY -> "REÚNE A LOS 6 HÉROES Y DESPEGA"
        missionAct == 3 && storyStep == 6 && activeZone == GameZone.SPACE -> "SIGUE LAS FLECHAS HACIA TIERRA-616"
        missionAct == 4 && activeZone == GameZone.EARTH_616_CITY -> "ALGO SE ACERCA • ABORDA LA NAVE GRANDE"
        missionAct == 4 && activeZone == GameZone.BIG_SHIP_INTERIOR && thingBoss.active -> "DERROTA A LA MOLE"
        else -> null
    }

    private fun emitHud() {
        val boss = activeBoss()
        val tx: Float; val tz: Float; val td: Float
        var showGuideArrow = false
        var spaceGuide616 = false
        when {
            missionAct == 3 && storyStep == 1 && activeZone == GameZone.DOOM_CASTLE_INTERIOR -> {
                tx = LatveriaLayout.LAB_CONSOLE_X; tz = LatveriaLayout.LAB_CONSOLE_Z
                td = distPlayer(tx, 1f, tz)
                showGuideArrow = true
            }
            missionAct == 3 && storyStep == 3 && activeZone == GameZone.BAXTER_GARAGE -> {
                tx = LatveriaLayout.ACT3_MEET_X; tz = LatveriaLayout.ACT3_MEET_Z
                td = distPlayer(tx, 1f, tz)
                showGuideArrow = true
            }
            missionAct == 3 && storyStep == 4 && activeZone == GameZone.EARTH_828_CITY -> {
                tx = Earth828Layout.STEVE_HOUSE_DOOR_X; tz = Earth828Layout.STEVE_HOUSE_DOOR_Z
                td = distPlayer(tx, 1f, tz)
                showGuideArrow = true
            }
            missionAct == 3 && storyStep == 6 && activeZone == GameZone.EARTH_828_CITY -> {
                tx = parkedFantasticarX; tz = parkedFantasticarZ
                td = distPlayer(tx, 1f, tz)
                showGuideArrow = true
            }
            missionAct == 3 && storyStep == 6 && activeZone == GameZone.SPACE -> {
                val p616 = SpaceLayout.planets.firstOrNull { it.id == WorldId.EARTH_616 }
                tx = p616?.x ?: 0f; tz = p616?.z ?: 0f
                td = if (p616 != null) Math3D.dist(playerX, playerY, playerZ, p616.x, p616.y, p616.z) else 0f
                showGuideArrow = true
                spaceGuide616 = true
            }
            missionAct == 4 && activeZone == GameZone.EARTH_616_CITY -> {
                tx = Earth616Layout.BIG_SHIP_BEACON_X; tz = Earth616Layout.BIG_SHIP_BEACON_Z
                td = distPlayer(tx, 1f, tz)
                showGuideArrow = true
            }
            missionAct == 2 && activeZone == GameZone.LATVERIA_CITY -> {
                tx = LatveriaLayout.DOOM_GATE_X; tz = LatveriaLayout.DOOM_GATE_Z
                td = distPlayer(tx, LatveriaLayout.DOOM_GATE_Y, tz)
            }
            missionAct == 2 && activeZone == GameZone.DOOM_CASTLE_INTERIOR -> {
                tx = LatveriaLayout.THRONE_X; tz = LatveriaLayout.THRONE_Z
                td = distPlayer(tx, LatveriaLayout.THRONE_Y, tz)
            }
            missionAct == 2 && activeZone == GameZone.BAXTER_GARAGE -> {
                tx = LatveriaLayout.FANTASTICAR_X; tz = LatveriaLayout.FANTASTICAR_Z
                td = distPlayer(tx, 1f, tz)
            }
            missionAct == 2 && activeZone == GameZone.EARTH_828_CITY && isFlyingFantasticar -> {
                tx = 0f; tz = -126f
                td = (126f + playerZ).coerceAtLeast(0f)
            }
            bombPhaseActive -> {
                tx = bombX; tz = bombZ
                td = distPlayer(bombX, bombY, bombZ)
            }
            boss != null -> {
                tx = boss.x; tz = boss.z; td = distPlayer(boss.x, boss.y + 1.1f, boss.z)
            }
            else -> {
                tx = WorldLayout.BOMB_X; tz = WorldLayout.BOMB_Z; td = 0f
            }
        }
        val targetAngle = if (td > 0.1f) Math3D.normalizeAngleDeg(atan2(tx - playerX, tz - playerZ) * Math3D.RAD_TO_DEG - camYaw) else 0f

        val speedMs = sqrt(velX * velX + velY * velY + velZ * velZ)
        _hudState.value = GameHudState(
            phase = phase,
            activeWorld = activeWorld,
            activeZone = activeZone,
            inBaxterInterior = inBaxterInterior,
            isPlayerDeadpool = isPlayerDeadpool,
            selectedCharacter = selectedCharacter,
            selectedSkinIndex = selectedSkinIndex,
            characterSelectorOpen = characterSelectorOpen,
            travelPickerOpen = travelPickerOpen,
            isFlyingFantasticar = isFlyingFantasticar,
            missionAct = missionAct,
            storyStep = storyStep,
            missionObjective = computeMissionObjective(),
            doomIntroActive = doomIntroActive,
            victoryIsDoomAct = victoryIsDoomAct,
            victoryIsAct3 = victoryIsAct3,
            victoryIsAct4 = victoryIsAct4,
            act4CutsceneActive = act4CutsceneActive,
            act4CutsceneText = if (act4CutsceneActive) "No sé qué hace la mitad de ustedes, ni siquiera sé quiénes son la mitad de ustedes. Dejen de lado sus peleas mezquinas. Llegó el momento. Únanse y permanezcan juntos" else null,
            dialogueActive = dialogueActive,
            dialogueSpeaker = dialogueSpeaker,
            dialogueText = dialogueText,
            transitionAlpha = transitionAlpha,
            doorPrompt = doorPrompt,
            promptActionAvailable = promptActionAvailable,
            activeIntroSlot = activeIntroSlot,
            health = health,
            maxHealth = maxHealth,
            score = score,
            combo = combo,
            bossStage = bossStage,
            totalBosses = 3,
            activeBossName = if (bombPhaseActive) "MAGNETO • BOMBA" else boss?.kind?.displayName ?: if (wolverine.defeated && !deadpoolEntered) "DEADPOOL" else "WOLVERINE",
            activeBossHealth = (boss?.health ?: 0f).toInt(),
            activeBossMaxHealth = (boss?.maxHealth ?: 130f).toInt(),
            activeBossIsWolverine = (boss?.kind ?: BossKind.WOLVERINE) == BossKind.WOLVERINE,
            activeBossActive = (activeZone == GameZone.EARTH_1127_CITY && (boss != null || bombPhaseActive)) || (activeZone == GameZone.BIG_SHIP_INTERIOR && thingBoss.active) || (missionAct >= 2 && td > 0.1f),
            activeBossTelegraph = (boss?.telegraphTimer ?: 0f) > 0f,
            activeBossStunned = (boss?.stunTimer ?: 0f) > 0f,
            bombPhaseActive = bombPhaseActive,
            bombSensorProximity = bombSensorProximity,
            onAlternatePlanet = onAlternatePlanet,
            incursionProgress = incursionProgress,
            elapsedSeconds = missionTime.toInt(),
            fps = currentFps,
            speedKmh = (speedMs * 3.6f).toInt(),
            isSwinging = isSwinging,
            isAirborne = !grounded,
            nearestTargetAngleDeg = targetAngle,
            nearestTargetDistM = td.toInt(),
            quality = quality,
            muted = audio.muted,
            planetViewActive = planetViewActive,
            zipCooldownFraction = (zipCooldown / 1.2f).coerceIn(0f, 1f),
            specialCooldownFraction = (specialCooldown / 2.2f).coerceIn(0f, 1f),
            isFlameOn = isFlameOn,
            isInvisible = isInvisible,
            forceShieldActive = forceShieldTimer > 0f,
            hasGrabbedCar = grabbedCarIndex in activeTrafficCars().indices,
            isFlyingHero = isFlyingHeroActive(),
            isVoidForm = isVoidForm,
            isOdinPower = isOdinPower,
            isShieldOut = shieldBoomerang.active,
            hasActiveDome = forceDome.active,
            canSwing = canPlayerSwingNow(),
            regenActive = regenActiveNow,
            isInSpace = activeZone == GameZone.SPACE,
            isPilotingRocket = isPilotingRocket,
            rocketLaunching = rocketLaunching,
            canExitFantasticar = activeZone == GameZone.EARTH_828_CITY && isFlyingFantasticar,
            vehicleSelectorOpen = vehicleSelectorOpen,
            selectedVehicleKind = selectedVehicleKind,
            selectedVehicleSkin = selectedVehicleSkin,
            isDrivingVehicle = isDrivingVehicle,
            canExitVehicle = isDrivingVehicle,
            isTsunamiActive = tsunamiWave.active,
            spaceGuideTargetEarth616 = spaceGuide616,
            guideArrowAngleDeg = targetAngle,
            guideArrowDistM = td.toInt(),
            showGuideArrow = showGuideArrow,
            spacePlanetDistances = if (activeZone == GameZone.SPACE) {
                buildList {
                    for (pl in SpaceLayout.planets) {
                        val d = Math3D.dist(playerX, playerY, playerZ, pl.x, pl.y, pl.z).toInt()
                        val ang = Math3D.normalizeAngleDeg(atan2(pl.x - playerX, pl.z - playerZ) * Math3D.RAD_TO_DEG - camYaw)
                        val hex = when (pl.id) {
                            WorldId.EARTH_1127 -> 0xFFFF6E4A
                            WorldId.EARTH_10005 -> 0xFF16F29E
                            WorldId.EARTH_828 -> 0xFF39A8E8
                            WorldId.EARTH_616 -> 0xFFFFC145
                            else -> 0xFFFFFFFF
                        }
                        add(SpaceMarker(pl.label.replace("TIERRA-", "T-"), d, ang, hex))
                    }
                    val dm = Math3D.dist(playerX, playerY, playerZ, SpaceLayout.SPACE_MAGNETO_X, SpaceLayout.SPACE_MAGNETO_Y, SpaceLayout.SPACE_MAGNETO_Z).toInt()
                    val am = Math3D.normalizeAngleDeg(atan2(SpaceLayout.SPACE_MAGNETO_X - playerX, SpaceLayout.SPACE_MAGNETO_Z - playerZ) * Math3D.RAD_TO_DEG - camYaw)
                    add(SpaceMarker("MAGNETO", dm, am, 0xFFC06CFF))
                }
            } else emptyList(),
            eventBanner = eventBanner,
            customGlbProfiles = customGlbProfiles,
            activeGlbId = activeGlbId,
            customSizeMode = customSizeMode,
            customPowers = customPowers,
            travelPickerMode = travelPickerMode,
            isSwimming = isSwimming,
            battleworldDomain = currentBattleworldDomain,
            cyclopsBeamActive = cyclopsBeamTimer > 0f,
            isHulk100 = isHulk100,
            selectedInfinityStone = selectedInfinityStone,
            isVenomSpeedBoost = isVenomSpeedBoost,
            isLokiGolden = isLokiGolden,
            isStrangeSupreme = isStrangeSupreme,
            isStrangeShield = isStrangeShield,
            isSpiderBoost = isSpiderBoost,
            isShuriSurge = isShuriSurge,
            mystiqueDisguise = mystiqueDisguise,
            showPortalMenu = showPortalMenu,
            showMystiqueMenu = showMystiqueMenu,
            hasActivePortal = activePortal != null,
            battleState = battleState,
            battleSetupStep = battleSetupStep,
            battlePlayerChar = battlePlayerChar,
            battlePlayerSkin = battlePlayerSkin,
            battleOpponentPool = battleOpponentPool,
            battleOpponentCount = battleOpponentCount,
            battleWorld = battleWorld,
            battleAliveCount = battleFighters.count { !it.defeated },
            battleTotalCount = battleFighters.size,
            hasLockOnTarget = lockOnTargetResolved != null,
            lockTargetName = lockOnTargetResolved?.name,
            lockTargetHp = lockOnTargetResolved?.hp ?: 0f,
            lockTargetMaxHp = lockOnTargetResolved?.maxHp ?: 100f,
            activeCitizenCount = citizens.count { !it.defeated }
        )
    }

    // --- BATTLE MODE, LOCK-ON, CITIZEN NPCs & EXPLOSION SYSTEMS ---

    data class LockTargetInfo(
        val x: Float,
        val y: Float,
        val z: Float,
        val name: String,
        val hp: Float,
        val maxHp: Float
    )

    private var lockOnTargetResolved: LockTargetInfo? = null

    private fun isBigFigChar(c: PlayableCharacter): Boolean =
        c == PlayableCharacter.HULK ||
            c == PlayableCharacter.RED_HULK ||
            c == PlayableCharacter.HULK_MAESTRO ||
            c == PlayableCharacter.THANOS ||
            c == PlayableCharacter.VENOM ||
            c == PlayableCharacter.BEAST ||
            c == PlayableCharacter.BEN_GRIMM

    fun zoneGroundY(x: Float, z: Float): Float = when (activeZone) {
        GameZone.LATVERIA_CITY -> LatveriaLayout.getExteriorFloorY(x, z)
        GameZone.BATTLEWORLD_SURFACE -> maxOf(BattleworldLayout.getGroundHeight(x, z), BattleworldLayout.WATER_Y)
        else -> 0f
    }

    private fun updateShowcasePose(yawDeg: Float) {
        pose.x = playerX; pose.y = playerY; pose.z = playerZ
        pose.yawDeg = yawDeg
        val breathe = sin(timeSeconds * 2.4f)
        pose.bodyPitchDeg = 3f + breathe * 1.4f; pose.bodyRollDeg = 0f
        pose.headPitchDeg = -2f + breathe * 1.2f; pose.headYawDeg = sin(timeSeconds * 0.9f) * 12f
        pose.leftArmPitch = -14f + breathe * 4f; pose.leftArmRoll = 16f
        pose.rightArmPitch = -10f - breathe * 4f; pose.rightArmRoll = -16f
        pose.leftLegPitch = -4f; pose.rightLegPitch = 4f
        pose.leftKneePitch = 0f; pose.rightKneePitch = 0f
        pose.squashY = 1f + breathe * 0.015f
        pose.headBobY = breathe * 0.008f
        pose.shadowY = playerY + 0.04f
        pose.shadowScale = 1.0f
    }

    fun openBattleSetup() {
        battlePrevWorld = activeWorld
        battlePrevZone = activeZone
        battlePrevChar = selectedCharacter
        battlePrevSkin = selectedSkinIndex
        characterSelectorOpen = false
        vehicleSelectorOpen = false
        travelPickerOpen = false
        battleState = BattleMatchState.SETUP
        battleSetupStep = BattleSetupStep.SELECT_PLAYER
        battlePlayerChar = if (selectedCharacter == PlayableCharacter.CUSTOM_GLB) PlayableCharacter.SPIDER_MAN else selectedCharacter
        battlePlayerSkin = selectedSkinIndex
        if (battleOpponentPool.isEmpty()) battleOpponentPool = listOf(PlayableCharacter.DR_DOOM)
        if (battleWorld == WorldId.BATTLEWORLD) battleWorld = WorldId.EARTH_616
        selectedCharacter = battlePlayerChar
        selectedSkinIndex = battlePlayerSkin
        battleShowcaseAngle = 180f
        emitHud()
    }

    fun closeBattleSetup() {
        battleState = BattleMatchState.NONE
        selectedCharacter = battlePrevChar
        selectedSkinIndex = battlePrevSkin
        emitHud()
    }

    fun setBattleSetupStep(step: BattleSetupStep) {
        battleSetupStep = step
        emitHud()
    }

    fun selectBattlePlayer(char: PlayableCharacter, skin: Int) {
        if (char == PlayableCharacter.CUSTOM_GLB) return
        battlePlayerChar = char
        battlePlayerSkin = skin.coerceIn(0, char.skinLabels.lastIndex)
        selectedCharacter = battlePlayerChar
        selectedSkinIndex = battlePlayerSkin
        emitHud()
    }

    fun toggleBattleOpponent(char: PlayableCharacter) {
        if (char == PlayableCharacter.CUSTOM_GLB) return
        val mutable = battleOpponentPool.toMutableList()
        if (mutable.contains(char)) {
            if (mutable.size > 1) mutable.remove(char)
        } else {
            if (mutable.size >= 6) mutable.removeAt(0)
            mutable.add(char)
        }
        battleOpponentPool = mutable
        emitHud()
    }

    fun setBattleOpponentCount(count: Int) {
        battleOpponentCount = count.coerceIn(1, 6)
        emitHud()
    }

    fun selectBattleWorld(world: WorldId) {
        // Battle Mode currently supports ONLY the 4 Earths (no Battleworld)
        if (world == WorldId.BATTLEWORLD) return
        battleWorld = world
        emitHud()
    }

    fun startBattleMatch() {
        val world = if (battleWorld == WorldId.BATTLEWORLD) WorldId.EARTH_616 else battleWorld
        activeWorld = world
        activeZone = when (world) {
            WorldId.EARTH_1127 -> GameZone.EARTH_1127_CITY
            WorldId.EARTH_828 -> GameZone.EARTH_828_CITY
            WorldId.EARTH_616 -> GameZone.EARTH_616_CITY
            WorldId.EARTH_10005 -> GameZone.EARTH_10005_MANSION
            else -> GameZone.EARTH_616_CITY
        }
        selectedCharacter = battlePlayerChar
        selectedSkinIndex = battlePlayerSkin
        battleState = BattleMatchState.FIGHTING
        citizens.clear()
        citizensZoneSpawned = null
        resetWorld(GamePhase.FREE_ROAM)
        battleFighters.clear()
        val pool = battleOpponentPool.ifEmpty { listOf(PlayableCharacter.DR_DOOM) }
        val count = battleOpponentCount.coerceIn(1, 6)
        for (i in 0 until count) {
            val ch = pool[i % pool.size]
            val ang = (i.toFloat() / count.toFloat()) * 140f - 70f
            val rad = (16f + (i % 2) * 5f)
            val fx = playerX + Math3D.sinD(playerYaw + ang) * rad
            val fz = playerZ + Math3D.cosD(playerYaw + ang) * rad
            val fy = zoneGroundY(fx, fz)
            val hp = when {
                isBigFigChar(ch) -> 210f
                ch == PlayableCharacter.DR_DOOM || ch == PlayableCharacter.MAGNETO || ch == PlayableCharacter.THOR -> 180f
                else -> 150f
            }
            battleFighters.add(
                BattleFighter(
                    id = nextBattleFighterId++,
                    character = ch,
                    skinIndex = 0,
                    x = fx,
                    y = fy,
                    z = fz,
                    yaw = Math3D.yawFromDir(playerX - fx, playerZ - fz),
                    maxHealth = hp,
                    health = hp
                )
            )
        }
        // Automatically lock on to the first opponent so fighting feels instant!
        battleFighters.firstOrNull()?.let {
            lockOnKind = 2; lockOnId = it.id
        }
        showBanner("¡BATALLA EN ${world.title.uppercase()} • $count OPONENTE${if (count > 1) "S" else ""}!", 3.2f)
        emitHud()
    }

    fun rematchBattle() {
        startBattleMatch()
    }

    fun exitBattleMode() {
        battleState = BattleMatchState.NONE
        battleFighters.clear()
        lockOnKind = 0; lockOnId = -1
        activeWorld = battlePrevWorld
        activeZone = battlePrevZone
        selectedCharacter = battlePrevChar
        selectedSkinIndex = battlePrevSkin
        resetWorld(GamePhase.MENU)
    }

    fun toggleLockOnTarget() {
        if (lockOnKind != 0) {
            // Cycle to next valid target or unlock
            val next = findNearestLockTarget(excludeKind = lockOnKind, excludeId = lockOnId)
            if (next != null && (next.first != lockOnKind || next.second != lockOnId)) {
                lockOnKind = next.first; lockOnId = next.second
                emitHud()
                return
            }
            lockOnKind = 0; lockOnId = -1
            showBanner("ENFOQUE DESACTIVADO", 1.4f)
            emitHud()
            return
        }
        val best = findNearestLockTarget(excludeKind = -1, excludeId = -1)
        if (best != null) {
            lockOnKind = best.first; lockOnId = best.second
            resolveLockOnTarget()?.let { showBanner("ENFOCADO: ${it.name.uppercase()}", 1.6f) }
        } else {
            showBanner("SIN OBJETIVO CERCA", 1.4f)
        }
        emitHud()
    }

    private fun findNearestLockTarget(excludeKind: Int, excludeId: Int): Pair<Int, Int>? {
        var bestDist = 56f
        var best: Pair<Int, Int>? = null
        val boss = activeBoss()
        if (boss != null && !(excludeKind == 1 && excludeId == 0)) {
            val d = distPlayer(boss.x, boss.y + 1.1f, boss.z)
            if (d < bestDist) { bestDist = d; best = 1 to 0 }
        }
        for (bf in battleFighters) {
            if (bf.defeated || (excludeKind == 2 && excludeId == bf.id)) continue
            val d = distPlayer(bf.x, bf.y + 1.1f, bf.z)
            if (d < bestDist) { bestDist = d; best = 2 to bf.id }
        }
        if (battleState != BattleMatchState.FIGHTING) {
            for (npc in citizens) {
                if (npc.defeated || (excludeKind == 3 && excludeId == npc.id)) continue
                val d = distPlayer(npc.x, npc.y + 1.0f, npc.z)
                // Prefer hostile citizens slightly
                val scoreDist = if (npc.hostile) d * 0.55f else d
                if (scoreDist < bestDist && d < 40f) { bestDist = scoreDist; best = 3 to npc.id }
            }
        }
        return best
    }

    fun resolveLockOnTarget(): LockTargetInfo? {
        val info: LockTargetInfo? = when (lockOnKind) {
            1 -> activeBoss()?.let { LockTargetInfo(it.x, it.y + 1.2f, it.z, it.kind.displayName, it.health, it.maxHealth) }
            2 -> battleFighters.firstOrNull { it.id == lockOnId && !it.defeated }?.let {
                LockTargetInfo(it.x, it.y + 1.25f, it.z, it.character.displayName, it.health, it.maxHealth)
            }
            3 -> citizens.firstOrNull { it.id == lockOnId && !it.defeated }?.let {
                val nm = when (it.kind) {
                    CitizenKind.RAGLAN_GUY -> "Ciudadano"
                    CitizenKind.YELLOW_CAP_GIRL -> "Ciudadana"
                    CitizenKind.POLICE_OFFICER -> "Policía"
                }
                LockTargetInfo(it.x, it.y + 1.1f, it.z, nm, it.health, it.maxHealth)
            }
            else -> null
        }
        lockOnTargetResolved = info
        return info
    }

    private fun spawnCitizensForZone(zone: GameZone) {
        if (citizensZoneSpawned == zone && citizens.isNotEmpty()) return
        citizens.clear()
        citizensZoneSpawned = zone
        val kinds = CitizenKind.entries
        when (zone) {
            // Explicitly EXCLUDE Spider-Man (EARTH_1127) and X-Men (EARTH_10005 / SENTINEL_ZONE)
            GameZone.EARTH_1127_CITY,
            GameZone.EARTH_10005_MANSION,
            GameZone.SENTINEL_ZONE,
            GameZone.SPACE,
            GameZone.BAXTER_PENTHOUSE,
            GameZone.BAXTER_GARAGE,
            GameZone.DOOM_CASTLE_INTERIOR,
            GameZone.AVENGERS_INTERIOR,
            GameZone.X_MANSION_INTERIOR,
            GameZone.STEVE_HOUSE_INTERIOR,
            GameZone.BIG_SHIP_INTERIOR -> return
            GameZone.EARTH_828_CITY -> {
                for (i in 0 until 18) {
                    val ang = (i.toFloat() / 18f) * 6.283f
                    val rad = 18f + (i % 4) * 18f
                    val cx = cos(ang) * rad
                    val cz = sin(ang) * rad
                    citizens.add(createCitizen(kinds[i % kinds.size], cx, cz, 26f))
                }
            }
            GameZone.EARTH_616_CITY -> {
                for (i in 0 until 18) {
                    val ang = (i.toFloat() / 18f) * 6.283f
                    val rad = 18f + (i % 4) * 18f
                    val cx = cos(ang) * rad
                    val cz = sin(ang) * rad
                    citizens.add(createCitizen(kinds[i % kinds.size], cx, cz, 26f))
                }
            }
            GameZone.LATVERIA_CITY -> {
                // Extra high density in Latveria as requested!
                for (i in 0 until 32) {
                    val row = i / 8
                    val col = i % 8
                    val cx = (col - 3.5f) * 14f + (rng.nextFloat() - 0.5f) * 5f
                    val cz = 42f + row * 19f + (rng.nextFloat() - 0.5f) * 6f
                    citizens.add(createCitizen(kinds[i % kinds.size], cx, cz, 22f))
                }
            }
            GameZone.BATTLEWORLD_SURFACE -> {
                // Spawn in Doomstadt, Manhattan & Technopolis city hubs!
                val hubs = arrayOf(
                    floatArrayOf(118f, -102f),
                    floatArrayOf(125f, -155f),
                    floatArrayOf(15f, -210f),
                    floatArrayOf(145f, 45f),
                    floatArrayOf(-55f, 275f),
                    floatArrayOf(-700f, 20f)
                )
                for (i in 0 until 24) {
                    val h = hubs[i % hubs.size]
                    val ang = rng.nextFloat() * 6.283f
                    val rad = 8f + rng.nextFloat() * 26f
                    citizens.add(createCitizen(kinds[i % kinds.size], h[0] + cos(ang) * rad, h[1] + sin(ang) * rad, 24f))
                }
            }
        }
    }

    private fun createCitizen(kind: CitizenKind, x: Float, z: Float, patrolR: Float): CitizenNpc {
        val y = zoneGroundY(x, z)
        return CitizenNpc(
            id = nextCitizenId++,
            kind = kind,
            x = x,
            y = y,
            z = z,
            yaw = rng.nextFloat() * 360f,
            homeX = x,
            homeZ = z,
            patrolRadius = patrolR,
            targetX = x + (rng.nextFloat() - 0.5f) * 18f,
            targetZ = z + (rng.nextFloat() - 0.5f) * 18f,
            speed = 2.6f + rng.nextFloat() * 1.1f,
            walkPhase = rng.nextFloat() * 6.28f
        )
    }

    private fun updateCitizens(dt: Float) {
        for (npc in citizens) {
            if (npc.defeated) {
                npc.respawnTimer -= dt
                if (npc.respawnTimer <= 0f) {
                    npc.defeated = false
                    npc.health = npc.maxHealth
                    npc.hostile = false
                    npc.x = npc.homeX; npc.z = npc.homeZ
                    npc.y = zoneGroundY(npc.x, npc.z)
                    npc.vx = 0f; npc.vz = 0f
                }
                continue
            }
            if (npc.hitFlash > 0f) npc.hitFlash = (npc.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (npc.attackCooldown > 0f) npc.attackCooldown = (npc.attackCooldown - dt).coerceAtLeast(0f)
            if (npc.attackSwingAnim > 0f) npc.attackSwingAnim = (npc.attackSwingAnim - dt * 4.5f).coerceAtLeast(0f)

            // Knockback decay
            npc.x += npc.vx * dt; npc.z += npc.vz * dt
            npc.vx *= (1f - (dt * 6f).coerceAtMost(0.85f))
            npc.vz *= (1f - (dt * 6f).coerceAtMost(0.85f))

            var moving = false
            if (npc.hostile) {
                val dx = playerX - npc.x; val dz = playerZ - npc.z
                val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                if (d > 42f) {
                    npc.hostile = false
                } else {
                    npc.yaw = Math3D.lerpAngleDeg(npc.yaw, Math3D.yawFromDir(dx, dz), (dt * 8f).coerceAtMost(1f))
                    if (d > 2.2f) {
                        val sp = npc.speed * 1.45f
                        npc.x += (dx / d) * sp * dt
                        npc.z += (dz / d) * sp * dt
                        moving = true
                    } else if (npc.attackCooldown <= 0f) {
                        npc.attackCooldown = 1.35f
                        npc.attackSwingAnim = 1.0f
                        // Small retaliation punch damage (2-3 HP)
                        hurtPlayer(2 + rng.nextInt(2), dx / d, dz / d, fromCitizen = true)
                    }
                }
            } else {
                if (npc.waitTimer > 0f) {
                    npc.waitTimer -= dt
                } else {
                    val dx = npc.targetX - npc.x; val dz = npc.targetZ - npc.z
                    val d = sqrt(dx * dx + dz * dz)
                    if (d < 1.2f) {
                        npc.waitTimer = 1.0f + rng.nextFloat() * 2.2f
                        val ang = rng.nextFloat() * 6.283f
                        val rad = 6f + rng.nextFloat() * npc.patrolRadius
                        npc.targetX = npc.homeX + cos(ang) * rad
                        npc.targetZ = npc.homeZ + sin(ang) * rad
                    } else {
                        npc.yaw = Math3D.lerpAngleDeg(npc.yaw, Math3D.yawFromDir(dx, dz), (dt * 6f).coerceAtMost(1f))
                        npc.x += (dx / d) * npc.speed * dt
                        npc.z += (dz / d) * npc.speed * dt
                        moving = true
                    }
                }
            }
            npc.y = zoneGroundY(npc.x, npc.z)

            // Smooth programmed LEGO walking animation!
            if (moving) {
                npc.walkPhase += dt * (if (npc.hostile) 11f else 7.2f)
                val sw = sin(npc.walkPhase)
                npc.pose.leftLegPitch = sw * 30f
                npc.pose.rightLegPitch = -sw * 30f
                npc.pose.leftArmPitch = if (npc.attackSwingAnim > 0f) -95f else -sw * 24f
                npc.pose.rightArmPitch = if (npc.attackSwingAnim > 0f) -105f * npc.attackSwingAnim else sw * 24f
                npc.pose.headBobY = abs(sw) * 0.045f
            } else {
                npc.pose.leftLegPitch = Math3D.damp(npc.pose.leftLegPitch, 0f, 10f, dt)
                npc.pose.rightLegPitch = Math3D.damp(npc.pose.rightLegPitch, 0f, 10f, dt)
                npc.pose.leftArmPitch = Math3D.damp(npc.pose.leftArmPitch, -6f, 10f, dt)
                npc.pose.rightArmPitch = Math3D.damp(
                    npc.pose.rightArmPitch,
                    if (npc.attackSwingAnim > 0f) -105f * npc.attackSwingAnim else -6f,
                    12f,
                    dt
                )
                npc.pose.headBobY = sin(timeSeconds * 2.5f + npc.id) * 0.01f
            }
            npc.pose.x = npc.x; npc.pose.y = npc.y; npc.pose.z = npc.z
            npc.pose.yawDeg = npc.yaw
            npc.pose.hitFlash = npc.hitFlash
            npc.pose.shadowY = npc.y + 0.04f
        }
    }

    private fun damageCitizen(npc: CitizenNpc, dmg: Float, dirX: Float, dirZ: Float) {
        if (npc.defeated) return
        npc.health = (npc.health - dmg).coerceAtLeast(0f)
        npc.hitFlash = 1f
        npc.vx += dirX * 9f; npc.vz += dirZ * 9f
        spawnBurst(npc.x, npc.y + 1.1f, npc.z, 1.0f, 0.86f, 0.42f, 6, 5f)
        // Exact 30/100% chance to retaliate with weak punches!
        if (!npc.hostile && rng.nextFloat() < 0.30f) {
            npc.hostile = true
            npc.attackCooldown = 0.45f
            showBanner("¡UN CIUDADANO SE DEFIENDE!", 1.5f)
        }
        if (npc.health <= 0f) {
            npc.defeated = true
            npc.hostile = false
            npc.respawnTimer = 18f
            score += 50
            if (lockOnKind == 3 && lockOnId == npc.id) { lockOnKind = 0; lockOnId = -1 }
            spawnBurst(npc.x, npc.y + 1.0f, npc.z, 0.92f, 0.92f, 0.96f, 12, 7f)
        }
    }

    private fun updateBattleFighters(dt: Float) {
        var aliveCount = 0
        for (bf in battleFighters) {
            if (bf.defeated) continue
            aliveCount++
            if (bf.hitFlash > 0f) bf.hitFlash = (bf.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (bf.stunTimer > 0f) bf.stunTimer = (bf.stunTimer - dt).coerceAtLeast(0f)
            if (bf.attackCooldown > 0f) bf.attackCooldown = (bf.attackCooldown - dt).coerceAtLeast(0f)
            if (bf.specialCooldown > 0f) bf.specialCooldown = (bf.specialCooldown - dt).coerceAtLeast(0f)
            if (bf.attackSwingAnim > 0f) bf.attackSwingAnim = (bf.attackSwingAnim - dt * 4.5f).coerceAtLeast(0f)

            val dx = playerX - bf.x; val dz = playerZ - bf.z
            val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            val nx = dx / d; val nz = dz / d

            if (bf.stunTimer <= 0f) {
                bf.yaw = Math3D.lerpAngleDeg(bf.yaw, Math3D.yawFromDir(dx, dz), (dt * 7.5f).coerceAtMost(1f))
                val moveSpd = if (isBigFigChar(bf.character)) 7.2f else 9.0f
                if (d > 3.2f) {
                    bf.vx = Math3D.damp(bf.vx, nx * moveSpd, 4.5f, dt)
                    bf.vz = Math3D.damp(bf.vz, nz * moveSpd, 4.5f, dt)
                } else {
                    bf.vx *= 0.85f; bf.vz *= 0.85f
                    if (bf.attackCooldown <= 0f) {
                        bf.attackCooldown = 1.15f + rng.nextFloat() * 0.45f
                        bf.attackSwingAnim = 1.0f
                        val punchDmg = if (isBigFigChar(bf.character)) 11 else 8
                        hurtPlayer(punchDmg, nx, nz)
                    }
                }
                // Ranged energy attack for medium distance!
                if (d in 8f..32f && bf.specialCooldown <= 0f) {
                    bf.specialCooldown = 2.6f + rng.nextFloat() * 1.4f
                    val slot = projectiles.firstOrNull { !it.active }
                    if (slot != null) {
                        slot.x = bf.x; slot.y = bf.y + 1.4f; slot.z = bf.z
                        val dy = (playerY + 1.2f) - slot.y
                        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
                        slot.vx = (dx / len) * 34f; slot.vy = (dy / len) * 34f; slot.vz = (dz / len) * 34f
                        slot.life = 1.6f; slot.isEnemy = true
                        slot.kind = when (bf.character) {
                            PlayableCharacter.DR_DOOM -> 5
                            PlayableCharacter.MAGNETO -> 4
                            PlayableCharacter.CYCLOPS -> 12
                            PlayableCharacter.THOR -> 7
                            PlayableCharacter.GHOST_RIDER, PlayableCharacter.JOHNNY_STORM -> 1
                            else -> 3
                        }
                        slot.active = true
                    }
                }
            } else {
                bf.vx *= 0.90f; bf.vz *= 0.90f
            }

            bf.x += bf.vx * dt; bf.z += bf.vz * dt
            val gy = zoneGroundY(bf.x, bf.z)
            bf.y = gy

            val spd = sqrt(bf.vx * bf.vx + bf.vz * bf.vz)
            if (spd > 0.6f) {
                bf.walkPhase += dt * (spd * 1.15f)
                val sw = sin(bf.walkPhase)
                bf.pose.leftLegPitch = sw * 32f
                bf.pose.rightLegPitch = -sw * 32f
                bf.pose.leftArmPitch = -sw * 28f
                bf.pose.rightArmPitch = if (bf.attackSwingAnim > 0f) -105f * bf.attackSwingAnim else sw * 28f
                bf.pose.headBobY = abs(sw) * 0.06f
            } else {
                bf.pose.leftLegPitch = Math3D.damp(bf.pose.leftLegPitch, 0f, 10f, dt)
                bf.pose.rightLegPitch = Math3D.damp(bf.pose.rightLegPitch, 0f, 10f, dt)
                bf.pose.leftArmPitch = -14f
                bf.pose.rightArmPitch = if (bf.attackSwingAnim > 0f) -105f * bf.attackSwingAnim else -14f
                bf.pose.headBobY = sin(timeSeconds * 2.5f + bf.id) * 0.015f
            }
            bf.pose.x = bf.x; bf.pose.y = bf.y; bf.pose.z = bf.z
            bf.pose.yawDeg = bf.yaw
            bf.pose.hitFlash = bf.hitFlash
            bf.pose.shadowY = bf.y + 0.04f
            bf.pose.squashY = bf.squashY
        }
        if (aliveCount == 0 && battleFighters.isNotEmpty() && battleState == BattleMatchState.FIGHTING) {
            battleState = BattleMatchState.VICTORY
            audio.playVictory()
            showBanner("¡VICTORIA EN BATALLA!", 4.0f)
            emitHud()
        }
    }

    private fun damageBattleFighter(bf: BattleFighter, dmg: Float, dirX: Float, dirZ: Float, kb: Float) {
        if (bf.defeated) return
        bf.health = (bf.health - dmg).coerceAtLeast(0f)
        bf.hitFlash = 1f
        bf.vx += dirX * kb; bf.vz += dirZ * kb
        combo++; comboTimer = 3.5f
        score += (dmg * 12f).toInt()
        if (bf.health <= 0f) {
            bf.defeated = true
            score += 600
            camShake = 0.45f
            audio.playBossDefeated()
            spawnBurst(bf.x, bf.y + 1.3f, bf.z, 1.0f, 0.72f, 0.18f, 24, 12f)
            if (lockOnKind == 2 && lockOnId == bf.id) {
                val next = battleFighters.firstOrNull { !it.defeated }
                if (next != null) { lockOnKind = 2; lockOnId = next.id } else { lockOnKind = 0; lockOnId = -1 }
            }
            showBanner("¡${bf.character.displayName.uppercase()} DERROTADO!", 2.2f)
            emitHud()
        }
    }

    private fun damageTrafficCar(car: TrafficCar, dmg: Float, dirX: Float, dirZ: Float, launchSpd: Float = 18f) {
        if (car.exploded || car.grabbed) return
        car.damage += dmg
        if (launchSpd > 0.5f) {
            car.thrownVx = dirX * launchSpd + (rng.nextFloat() - 0.5f) * 4f
            car.thrownVy = (launchSpd * 0.35f).coerceIn(4f, 15f)
            car.thrownVz = dirZ * launchSpd + (rng.nextFloat() - 0.5f) * 4f
            car.thrownTimer = 1.6f
        }
        if (car.damage >= 40f) {
            explodeTrafficCar(car)
        }
    }

    private fun explodeTrafficCar(car: TrafficCar) {
        if (car.exploded) return
        car.exploded = true
        car.respawnTimer = 14f
        car.thrownTimer = 0f
        car.grabbed = false
        car.isPlayerParked = false
        if (activeDrivenTrafficCar === car) activeDrivenTrafficCar = null
        carExplosions.add(CarExplosionFx(car.x, car.y + 0.6f, car.z, 0.95f, 0.95f, 11.5f))
        if (carExplosions.size > 14) carExplosions.removeAt(0)
        spawnBurst(car.x, car.y + 1.1f, car.z, 1.0f, 0.52f, 0.10f, 28, 16f)
        spawnBurst(car.x, car.y + 1.5f, car.z, 1.0f, 0.92f, 0.28f, 16, 11f)
        camShake = 0.62f
        audio.playBossDefeated()
        score += 120
        // Splash damage to nearby NPCs, BattleFighters, and Boss!
        for (bf in battleFighters) {
            if (bf.defeated) continue
            val d = Math3D.dist(car.x, car.y, car.z, bf.x, bf.y, bf.z)
            if (d < 11f && d > 0.05f) damageBattleFighter(bf, 32f, (bf.x - car.x) / d, (bf.z - car.z) / d, 18f)
        }
        for (npc in citizens) {
            if (npc.defeated) continue
            val d = Math3D.dist(car.x, car.y, car.z, npc.x, npc.y, npc.z)
            if (d < 10f && d > 0.05f) damageCitizen(npc, 45f, (npc.x - car.x) / d, (npc.z - car.z) / d)
        }
    }

    private fun updateExplosionsAndVoidFx(dt: Float) {
        val eit = carExplosions.iterator()
        while (eit.hasNext()) {
            val e = eit.next()
            e.life -= dt
            if (e.life <= 0f) eit.remove()
        }
        val vit = voidDissolves.iterator()
        while (vit.hasNext()) {
            val v = vit.next()
            v.life -= dt
            if (v.life <= 0f) vit.remove()
        }
    }
}
