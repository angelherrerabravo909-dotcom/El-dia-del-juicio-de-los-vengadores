package com.example.game

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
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
    @Volatile var victoryIsDoomAct: Boolean = false
    @Volatile var doomIntroActive: Boolean = false
    @Volatile var transitionAlpha: Float = 0f
    @Volatile var doorPrompt: String? = null
    @Volatile var promptActionAvailable: Boolean = false
    @Volatile var activeIntroSlot: IntroSlot = IntroSlot.WOLVERINE_INTRO
    @Volatile var quality: QualityPreset = QualityPreset.MEDIUM

    val isPlayerDeadpool: Boolean get() = selectedCharacter == PlayableCharacter.DEADPOOL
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
    private var promptTargetAction: Int = 0 // 0=none, 1=boardGarageCar, 2=toPenthouse, 3=toGarage, 4=toExterior, 5=toDoomInterior, 6=toLatveria, 7=launchRocket, 8=boardOutsideFantasticar

    val trafficCars: ArrayList<TrafficCar> = ArrayList<TrafficCar>(Earth828Layout.baseTraffic.size).apply {
        for (c in Earth828Layout.baseTraffic) {
            add(TrafficCar(c.x, c.y, c.z, c.axisX, c.dir, c.speed, c.limit, c.flying, c.r, c.g, c.b, c.width, c.height, c.length, c.bobPhase))
        }
    }

    val trafficCars616: ArrayList<TrafficCar> = ArrayList<TrafficCar>(Earth616Layout.baseTraffic.size).apply {
        for (c in Earth616Layout.baseTraffic) {
            add(TrafficCar(c.x, c.y, c.z, c.axisX, c.dir, c.speed, c.limit, c.flying, c.r, c.g, c.b, c.width, c.height, c.length, c.bobPhase))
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
    val voidTrailPatches = ArrayList<VoidShadowPatch>(40)
    val lightningStrikes = ArrayList<LightningStrike>(12)
    val forceDome = ForceDome()
    val shieldBoomerang = ShieldBoomerang()
    private var voidTrailAccum = 0f
    private var timeSinceHurt = 99f
    private var regenAccum = 0f
    private var flameTrailAccum = 0f
    private var regenActiveNow = false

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

    // Sequential phases: 1) Wolverine, 2) Deadpool (hand-to-hand!), 3) Magneto + Hexagonal Bomb
    val wolverine = BossFighter(kind = BossKind.WOLVERINE, maxHealth = 130f, health = 130f)
    val deadpool = BossFighter(kind = BossKind.DEADPOOL, maxHealth = 150f, health = 150f)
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

    val pose = PlayerRenderPose()
    private val rng = Random(42)
    private var prevSwingHeld = false
    private var lastPlayMode: GamePhase = GamePhase.PLAYING

    init {
        resetWorld(GamePhase.MENU)
    }

    fun activeBoss(): BossFighter? = when {
        phase == GamePhase.FREE_ROAM -> null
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
        victoryIsDoomAct = false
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
        victoryIsDoomAct = false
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
        selectedCharacter = when (world) {
            WorldId.EARTH_828 -> PlayableCharacter.DEADPOOL
            else -> PlayableCharacter.SPIDER_MAN
        }
        selectedSkinIndex = 0
        resetWorld(GamePhase.FREE_ROAM)
        when (world) {
            WorldId.EARTH_1127 -> showBanner("TIERRA-1127 — SUBE AL COHETE O AL CIELO PARA IR AL ESPACIO", 3.8f)
            WorldId.EARTH_828 -> showBanner("TIERRA-828 — TORRE BAXTER, FANTASTICAR Y COHETE DISPONIBLES", 4.2f)
            WorldId.EARTH_616 -> showBanner("TIERRA-616 — TORRE NEW AVENGERS • MANHATTAN", 4.0f)
            else -> Unit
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
        travelPickerOpen = false
        doomIntroActive = false
        selectedCharacter = PlayableCharacter.SPIDER_MAN
        selectedSkinIndex = 0
        missionAct = 1
        victoryIsDoomAct = false
        resetWorld(GamePhase.MENU)
    }

    // --- IN-GAME CHARACTER SELECTOR ---
    fun openCharacterSelector() {
        if (phase != GamePhase.PLAYING && phase != GamePhase.FREE_ROAM) return
        characterSelectorOpen = true
        emitHud()
    }

    fun closeCharacterSelector() {
        characterSelectorOpen = false
        emitHud()
    }

    fun selectCharacter(character: PlayableCharacter, skinIndex: Int) {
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
        characterSelectorOpen = false
        showBanner("${character.displayName.uppercase()} • ${character.skinLabels[selectedSkinIndex].uppercase()}", 2.2f)
        emitHud()
    }

    // --- FREE ROAM WORLD-EDGE TRAVEL PICKER ---
    fun closeTravelPicker() {
        travelPickerOpen = false
        // Nudge slightly inward so the picker doesn't instantly re-open
        playerX = playerX.coerceIn(-106f, 106f)
        playerZ = playerZ.coerceIn(-106f, 106f)
        emitHud()
    }

    fun travelToZone(target: GameZone) {
        travelPickerOpen = false
        val fly = isFlyingFantasticar && (target == GameZone.EARTH_828_CITY || target == GameZone.LATVERIA_CITY)
        val banner = when (target) {
            GameZone.EARTH_828_CITY -> "TORRE BAXTER • TIERRA-828"
            GameZone.LATVERIA_CITY -> "LATVERIA • CASTILLO DE DR. DOOM"
            GameZone.BAXTER_GARAGE -> "TORRE BAXTER • GARAJE"
            else -> null
        }
        startZoneTransition(target, fly = fly, banner = banner)
    }

    /** Triggered when player taps the contextual prompt button (or auto-enters doorway) */
    fun interactWithPrompt() {
        if (transitionState != 0 || travelPickerOpen || characterSelectorOpen) return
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
        }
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
        if (transitionState != 0) return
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

    private fun isFlyingHeroActive(): Boolean = !isFlyingFantasticar && !inBaxterInterior &&
        activeZone != GameZone.BAXTER_GARAGE && activeZone != GameZone.DOOM_CASTLE_INTERIOR && (
        activeZone == GameZone.SPACE ||
            (selectedCharacter == PlayableCharacter.JOHNNY_STORM && isFlameOn) ||
            selectedCharacter == PlayableCharacter.MAGNETO ||
            selectedCharacter == PlayableCharacter.SENTRY ||
            selectedCharacter == PlayableCharacter.THOR ||
            selectedCharacter == PlayableCharacter.STEVE_ROGERS ||
            selectedCharacter == PlayableCharacter.SAM_WILSON ||
            selectedCharacter == PlayableCharacter.PROFESSOR_X
        )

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
            else -> {
                playerX = 0f
                playerY = 0f
                playerZ = 20f
                playerYaw = 180f
                camYaw = 180f; camPitch = 14f
            }
        }
        transitionAlpha = 0f; transitionState = 0; transitionHoldTimer = 0f; doorCooldown = 1.0f; doorPrompt = null; promptActionAvailable = false; promptTargetAction = 0
        velX = 0f; velY = 0f; velZ = 0f
        grounded = true
        onAlternatePlanet = false
        jumpsLeft = 2
        isSwinging = false
        swingHeld = false
        prevSwingHeld = false
        planetViewActive = false
        hitFlash = 0f; hurtInvuln = 0f; flipTimer = 0f; landingCrouch = 0f
        zipCooldown = 0f; zipVisualTimer = 0f; webCooldown = 0f
        punchCooldown = 0f; punchTimer = 0f; punchComboStep = 0; punchComboReset = 0f
        isFlameOn = false; isInvisible = false; forceShieldTimer = 0f
        isVoidForm = (selectedCharacter == PlayableCharacter.SENTRY && selectedSkinIndex == 1)
        isOdinPower = (selectedCharacter == PlayableCharacter.THOR && selectedSkinIndex == 1)
        voidTrailPatches.clear(); lightningStrikes.clear()
        forceDome.active = false; shieldBoomerang.active = false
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

        for (p in projectiles) p.active = false
        for (pt in particles) pt.active = false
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

        // Freeze gameplay physics cleanly while Character Selector or Free-Roam Travel Picker is open
        if (characterSelectorOpen || travelPickerOpen) {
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
        if (forceShieldTimer > 0f) {
            forceShieldTimer = (forceShieldTimer - dt).coerceAtLeast(0f)
            // Sue Storm's cyan force field pushes nearby cars & enemies safely away
            for (c in activeTrafficCars()) {
                if (c.grabbed) continue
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
        } else if (transitionState != 1 && transitionState != 2) {
            if (activeZone == GameZone.SPACE) {
                stepSpaceFlight(dt)
            } else if (isFlyingFantasticar) {
                stepFantasticarFlight(dt)
            } else {
                stepPlayerPhysics(dt)
            }
            updateDoorTriggers()
        }
        if (activeZone == GameZone.EARTH_1127_CITY && phase == GamePhase.PLAYING && missionAct == 1) {
            updateBosses(dt)
            updateBombSensor(dt)
        }
        // Projectiles & hero powers run everywhere across ALL zones!
        updateProjectiles(dt)
        updateHeroPowerEntities(dt)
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
                val targetZone = pl.enterZone
                if (targetZone != null) {
                    activeWorld = pl.id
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
                    transitionHoldTimer = 0.18f
                    activeZone = transitionTargetZone
                    inBaxterInterior = (transitionTargetZone == GameZone.BAXTER_PENTHOUSE)
                    isFlyingFantasticar = transitionTargetFly
                    isPilotingRocket = transitionEnterRocket && (transitionTargetZone == GameZone.SPACE)
                    rocketLaunching = false
                    isSwinging = false; swingHeld = false; prevSwingHeld = false
                    velX = 0f; velY = 0f; velZ = 0f
                    val dropFromSky = transitionFromSpace && !transitionEnterRocket
                    when (transitionTargetZone) {
                        GameZone.SPACE -> {
                            // Spawn directly in front of the planet we launched from, with Magneto visible between T-1127 & T-10005!
                            when (spaceOriginWorld) {
                                WorldId.EARTH_1127 -> {
                                    // Directly between Earth-1127 and Earth-10005 facing Magneto!
                                    playerX = -120f; playerY = 14f; playerZ = 120f
                                    playerYaw = 152f; camYaw = 152f; camPitch = 0f
                                }
                                WorldId.EARTH_828 -> {
                                    playerX = 0f; playerY = 210f; playerZ = -1720f
                                    playerYaw = 0f; camYaw = 0f; camPitch = 4f
                                }
                                WorldId.EARTH_616 -> {
                                    playerX = 0f; playerY = -160f; playerZ = 1720f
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
                            } else {
                                playerX = Earth828Layout.OUTSIDE_SPAWN_X
                                playerY = Earth828Layout.OUTSIDE_SPAWN_Y
                                playerZ = Earth828Layout.OUTSIDE_SPAWN_Z
                                playerYaw = 0f; camYaw = 0f; camPitch = 12f
                            }
                        }
                        GameZone.LATVERIA_CITY -> {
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
                            playerX = LatveriaLayout.DOOM_INT_SPAWN_X
                            playerY = 0f
                            playerZ = LatveriaLayout.DOOM_INT_SPAWN_Z
                            playerYaw = 180f; camYaw = 180f; camPitch = 8f
                        }
                        GameZone.EARTH_1127_CITY -> {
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
                    }
                    transitionFromSpace = false
                    transitionTargetBanner?.let { showBanner(it, 3.6f) }
                    doorCooldown = 1.6f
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
        if (transitionState != 0 || travelPickerOpen || characterSelectorOpen || activeZone == GameZone.SPACE || rocketLaunching) {
            doorPrompt = null; promptActionAvailable = false; promptTargetAction = 0
            return
        }
        doorPrompt = null; promptActionAvailable = false; promptTargetAction = 0

        // Free-Roam sky exit upward into Space (disabled in Missions so Act 1 Magneto & Act 2 Latveria work smoothly!)
        if (phase == GamePhase.FREE_ROAM && doorCooldown <= 0f) {
            val exitH = when (activeZone) {
                GameZone.EARTH_1127_CITY -> SpaceLayout.EXIT_HEIGHT_1127
                GameZone.EARTH_828_CITY -> SpaceLayout.EXIT_HEIGHT_828
                GameZone.EARTH_616_CITY -> SpaceLayout.EXIT_HEIGHT_616
                GameZone.LATVERIA_CITY -> SpaceLayout.EXIT_HEIGHT_LATVERIA
                else -> Float.MAX_VALUE
            }
            if (playerY >= exitH) {
                enterSpaceFromZone(withRocket = false)
                return
            }
        }

        // Rocket Launch Pad proximity check across ALL 4 outdoor zones (Free Roam only)
        if (phase == GamePhase.FREE_ROAM && !isFlyingFantasticar) {
            SpaceLayout.rocketPads[activeZone]?.let { pad ->
                val dPad = Math3D.dist(playerX, playerY, playerZ, pad.x, 1.5f, pad.z)
                if (dPad < 8.0f && playerY < 8f) {
                    doorPrompt = "DESPEGAR COHETE AL ESPACIO"; promptActionAvailable = true; promptTargetAction = 7
                }
            }
        }

        when (activeZone) {
            GameZone.EARTH_828_CITY -> {
                if (isFlyingFantasticar) {
                    // Ground/Mission border strictly routes to Latveria (never conflicts with high-altitude Space exit!)
                    if (doorCooldown <= 0f && (abs(playerX) >= 120f || abs(playerZ) >= 120f)) {
                        if (phase == GamePhase.PLAYING && missionAct == 2) {
                            startZoneTransition(GameZone.LATVERIA_CITY, fly = true, banner = "LATVERIA • ACÉRCATE AL CASTILLO DE DR. DOOM")
                        } else if (playerY < SpaceLayout.EXIT_HEIGHT_828 - 10f) {
                            travelPickerOpen = true
                            emitHud()
                        }
                    }
                    return
                }
                // Parked drivable Fantasticar right outside the Baxter Building!
                val dCar = Math3D.dist(playerX, playerY, playerZ, parkedFantasticarX, 0.8f, parkedFantasticarZ)
                if (dCar < 6.8f && playerY < 5f) {
                    doorPrompt = "SUBIR AL FANTASTICAR"; promptActionAvailable = true; promptTargetAction = 8
                }
                val dx = abs(playerX - Earth828Layout.DOOR_X)
                val dz = abs(playerZ - Earth828Layout.DOOR_Z)
                if (dx < 8.5f && dz < 9.0f && playerY < 8f) {
                    doorPrompt = "TORRE BAXTER • ENTRADA"; promptActionAvailable = true; promptTargetAction = 2
                }
                if (doorCooldown <= 0f && dx < Earth828Layout.BAXTER_DOOR_HALF_W - 0.3f && dz < 3.4f && playerY < Earth828Layout.BAXTER_DOOR_H) {
                    startZoneTransition(GameZone.BAXTER_PENTHOUSE, fly = false, banner = "TORRE BAXTER • SALÓN PRINCIPAL")
                    return
                }
                // Ground-level border in Free Roam goes directly to Latveria/Baxter picker!
                if (phase == GamePhase.FREE_ROAM && doorCooldown <= 0f && playerY < 26f && (abs(playerX) >= 122f || abs(playerZ) >= 122f)) {
                    travelPickerOpen = true
                    emitHud()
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
                    travelPickerOpen = true
                    emitHud()
                }
            }
            GameZone.DOOM_CASTLE_INTERIOR -> {
                val distThrone = Math3D.dist(playerX, playerY, playerZ, LatveriaLayout.THRONE_X, LatveriaLayout.THRONE_Y, LatveriaLayout.THRONE_Z)
                if (phase == GamePhase.PLAYING && missionAct == 2 && distThrone < 6.4f) {
                    victoryIsDoomAct = true
                    score += 2000
                    phase = GamePhase.VICTORY
                    audio.playVictory()
                    showBanner("¡LLEGASTE AL TRONO DE DR. DOOM!", 4.5f)
                    emitHud()
                    return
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
            GameZone.EARTH_1127_CITY, GameZone.EARTH_616_CITY, GameZone.SPACE -> Unit
        }
    }

    private fun updateSwingCandidate() {
        if (selectedCharacter != PlayableCharacter.SPIDER_MAN ||
            isFlyingFantasticar || activeZone == GameZone.BAXTER_PENTHOUSE ||
            activeZone == GameZone.BAXTER_GARAGE || activeZone == GameZone.DOOM_CASTLE_INTERIOR
        ) {
            previewAnchorValid = false
            return
        }
        val activeAnchors = when (activeZone) {
            GameZone.EARTH_828_CITY -> Earth828Layout.anchors
            GameZone.EARTH_616_CITY -> Earth616Layout.anchors
            GameZone.LATVERIA_CITY -> LatveriaLayout.anchors
            else -> WorldLayout.anchors
        }
        val arenaHalf = if (activeZone == GameZone.EARTH_616_CITY) Earth616Layout.ARENA_HALF else Earth828Layout.ARENA_HALF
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
            previewAnchorX = Math3D.clamp(playerX + fwdX * 14f, -arenaHalf + 8f, arenaHalf - 8f)
            previewAnchorY = playerY + 22f
            previewAnchorZ = Math3D.clamp(playerZ + fwdZ * 14f, -arenaHalf + 8f, arenaHalf - 8f)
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
            val flySpeed = when (selectedCharacter) {
                PlayableCharacter.SENTRY -> if (isVoidForm) 33f else 31f
                PlayableCharacter.JOHNNY_STORM -> 29f
                PlayableCharacter.THOR -> if (isOdinPower) 32f else 28f
                PlayableCharacter.SAM_WILSON -> 28f
                PlayableCharacter.STEVE_ROGERS -> 25f
                PlayableCharacter.PROFESSOR_X -> 17.5f
                else -> 24f
            }
            velX = Math3D.damp(velX, normMoveX * flySpeed * moveMag, 6.2f, dt)
            velZ = Math3D.damp(velZ, normMoveZ * flySpeed * moveMag, 6.2f, dt)
            velY = Math3D.damp(velY, flyClimb, 5.5f, dt)
            playerX += velX * dt
            playerY = (playerY + velY * dt).coerceAtLeast(if (selectedCharacter == PlayableCharacter.PROFESSOR_X) 0.55f else 0f)
            playerZ += velZ * dt
            if (playerY > 0.4f) grounded = false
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
            // ONLY Spider-Man can web-swing!
            if (selectedCharacter == PlayableCharacter.SPIDER_MAN && swingHeld && !prevSwingHeld && !inBaxterInterior) {
                isSwinging = true
                swingAnchorX = previewAnchorX; swingAnchorY = previewAnchorY; swingAnchorZ = previewAnchorZ
                val d = Math3D.dist(playerX, playerY + 1.2f, playerZ, swingAnchorX, swingAnchorY, swingAnchorZ)
                swingRopeLen = Math3D.clamp(d * 0.90f, 8.5f, 38f)
                if (grounded) { grounded = false; velY = 10.5f }
                val boostDirX = if (moveMag > 0.1f) normMoveX else fwdX
                val boostDirZ = if (moveMag > 0.1f) normMoveZ else fwdZ
                velX += boostDirX * 8.0f; velZ += boostDirZ * 8.0f
                squashY = 1.12f; squashVelY = 0.4f
                audio.playThwip()
                spawnBurst(playerX, playerY + 1.4f, playerZ, 0.88f, 0.93f, 1f, 7, 4.5f)
            } else if (!swingHeld && prevSwingHeld && isSwinging) {
                isSwinging = false
                velY = (velY + 9.0f).coerceAtLeast(11.5f)
                velX *= 1.14f; velZ *= 1.14f
                flipTimer = 0.65f; jumpsLeft = 1
                squashY = 1.18f; squashVelY = 0.6f
                audio.playJump()
            } else if (selectedCharacter == PlayableCharacter.DR_DOOM && swingHeld && !grounded && velY < -2.2f) {
                // Dr. Doom mystic cape glide!
                velY = -2.2f
            } else if (selectedCharacter != PlayableCharacter.SPIDER_MAN) {
                isSwinging = false
            }

            if (pendingJump) {
                pendingJump = false
                val baseJump = when (selectedCharacter) {
                    PlayableCharacter.BEN_GRIMM -> 19.2f // Moderate super-jump for The Thing
                    PlayableCharacter.RED_GUARDIAN -> 16.5f // Super-soldier leap
                    PlayableCharacter.REED_RICHARDS -> 16.8f // Bouncy elastic leap
                    else -> 14.2f
                }
                val doubleJumpImpulse = when (selectedCharacter) {
                    PlayableCharacter.BEN_GRIMM -> 17.5f
                    PlayableCharacter.RED_GUARDIAN -> 15.8f
                    PlayableCharacter.REED_RICHARDS -> 16.2f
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

        // Web-Zip / Lightning Sky Strike (for Thor & Steve Rogers!) / Quick Dash
        if (pendingZip) {
            pendingZip = false
            if (selectedCharacter == PlayableCharacter.THOR || selectedCharacter == PlayableCharacter.STEVE_ROGERS) {
                if (zipCooldown <= 0f) {
                    zipCooldown = 1.0f
                    val isGold = (selectedCharacter == PlayableCharacter.THOR && isOdinPower)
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
                    PlayableCharacter.DEADPOOL, PlayableCharacter.RED_GUARDIAN -> 0.16f
                    PlayableCharacter.JOHNNY_STORM -> 0.24f
                    PlayableCharacter.SUE_STORM -> 0.30f
                    PlayableCharacter.THOR, PlayableCharacter.STEVE_ROGERS -> 0.26f
                    PlayableCharacter.PROFESSOR_X -> 0.32f
                    PlayableCharacter.SENTRY -> if (isVoidForm) 0.20f else 0.26f
                    else -> 0.26f
                }
                firePlayerWebShot(fwdX, fwdZ)
            }
        }

        if (!heroFlies) {
            if (isSwinging) {
                velY += -22f * dt
                val tx = if (moveMag > 0.1f) normMoveX else fwdX * 0.65f
                val tz = if (moveMag > 0.1f) normMoveZ else fwdZ * 0.65f
                velX += tx * 20f * dt; velZ += tz * 20f * dt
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
                    if (velY < 3f) velY += 18f * dt
                }
                val sp = sqrt(velX * velX + velY * velY + velZ * velZ)
                if (sp > 34f) {
                    val s = 34f / sp; velX *= s; velY *= s; velZ *= s
                }
                if (sp > 2.5f) playerYaw = Math3D.lerpAngleDeg(playerYaw, Math3D.yawFromDir(velX, velZ), dt * 9f)
            } else {
                val targetSpeed = 15.2f * moveMag
                val accel = if (grounded) 14f else 5.8f
                velX = Math3D.damp(velX, normMoveX * targetSpeed, accel, dt)
                velZ = Math3D.damp(velZ, normMoveZ * targetSpeed, accel, dt)
                if (!grounded) velY += -27f * dt
                playerX += velX * dt; playerY += velY * dt; playerZ += velZ * dt
                if (moveMag > 0.08f && punchTimer <= 0f) {
                    playerYaw = Math3D.lerpAngleDeg(playerYaw, Math3D.yawFromDir(normMoveX, normMoveZ), dt * 13f)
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
            GameZone.DOOM_CASTLE_INTERIOR -> {
                val bx = LatveriaLayout.DOOM_INT_HALF_W - 1.0f; val bz = LatveriaLayout.DOOM_INT_HALF_D - 1.0f
                if (playerX < -bx) { playerX = -bx; velX = 0f }
                if (playerX > bx) { playerX = bx; velX = 0f }
                if (playerZ < -bz) { playerZ = -bz; velZ = 0f }
                if (playerZ > bz) { playerZ = bz; velZ = 0f }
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
            GameZone.EARTH_616_CITY -> {
                val bound = Earth616Layout.ARENA_HALF - 4f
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
            GameZone.SPACE -> Unit
        }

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
            PlayableCharacter.BEN_GRIMM, PlayableCharacter.RED_GUARDIAN -> {
                if (specialCooldown > 0f) return
                specialCooldown = 2.0f
                camShake = 0.56f
                audio.playBossDefeated()
                val isThingChar = selectedCharacter == PlayableCharacter.BEN_GRIMM
                spawnBurst(playerX, playerY + 0.3f, playerZ, if (isThingChar) 0.96f else 0.88f, if (isThingChar) 0.62f else 0.22f, 0.22f, 26, 13f)
                for (c in activeTrafficCars()) {
                    if (c.grabbed) continue
                    val d = Math3D.dist(playerX, playerY, playerZ, c.x, c.y, c.z)
                    if (d < 18f && d > 0.05f) {
                        val nx = (c.x - playerX) / d; val nz = (c.z - playerZ) / d
                        c.thrownVx = nx * 30f; c.thrownVy = 15f; c.thrownVz = nz * 30f; c.thrownTimer = 2.5f
                    }
                }
                val boss = activeBoss()
                if (boss != null && distPlayer(boss.x, boss.y + 1f, boss.z) < 11f) {
                    val dx = boss.x - playerX; val dz = boss.z - playerZ
                    val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                    damageBoss(boss, if (isThingChar) 28f else 22f, dx / d, dz / d, knockback = 20f)
                }
                showBanner(if (isThingChar) "¡ES HORA DE PELEAR!" else "¡GOLPE DE GUARDIÁN ROJO!", 1.6f)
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
            else -> {
                pendingZip = true
            }
        }
    }

    private fun performPunch(fwdX: Float, fwdZ: Float) {
        isSwinging = false
        punchCooldown = if (selectedCharacter == PlayableCharacter.BEN_GRIMM) 0.34f else 0.28f
        punchTimer = 0.24f
        punchComboStep = (punchComboStep % 3) + 1
        punchComboReset = 0.85f
        squashY = 1.09f; squashVelY = 0.45f
        audio.playPunch()

        val isThing = selectedCharacter == PlayableCharacter.BEN_GRIMM || selectedCharacter == PlayableCharacter.RED_GUARDIAN
        val isReed = selectedCharacter == PlayableCharacter.REED_RICHARDS
        val boss = activeBoss()
        val lungeDirX: Float; val lungeDirZ: Float
        if (boss != null && distPlayer(boss.x, boss.y + 1.1f, boss.z) < (if (isReed) 12f else 8.5f)) {
            val dx = boss.x - playerX; val dz = boss.z - playerZ
            val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            lungeDirX = dx / d; lungeDirZ = dz / d
            playerYaw = Math3D.yawFromDir(dx, dz)
        } else {
            lungeDirX = fwdX; lungeDirZ = fwdZ
        }
        val lungeSpd = if (isReed) 16f else if (isThing) 13f else 11f
        velX = lungeDirX * lungeSpd; velZ = lungeDirZ * lungeSpd

        // Super strength knocks cars flying even on basic punches!
        if ((isThing || selectedCharacter == PlayableCharacter.SENTRY || selectedCharacter == PlayableCharacter.THOR) &&
            (activeZone == GameZone.EARTH_828_CITY || activeZone == GameZone.EARTH_616_CITY)
        ) {
            for (c in activeTrafficCars()) {
                if (c.grabbed) continue
                val d = Math3D.dist(playerX + lungeDirX * 2.0f, playerY + 1f, playerZ + lungeDirZ * 2.0f, c.x, c.y, c.z)
                if (d < 8.5f) {
                    c.thrownVx = lungeDirX * 26f + (rng.nextFloat() - 0.5f) * 6f
                    c.thrownVy = 11f
                    c.thrownVz = lungeDirZ * 26f + (rng.nextFloat() - 0.5f) * 6f
                    c.thrownTimer = 2.2f
                    camShake = 0.46f
                    spawnBurst(c.x, c.y, c.z, 1.0f, 0.72f, 0.24f, 12, 8f)
                }
            }
        }

        if (boss != null) {
            val hitRange = when {
                isReed -> 7.2f
                isThing -> 6.6f
                else -> 4.7f
            }
            val dist = Math3D.dist(playerX + lungeDirX * 1.4f, playerY + 1.2f, playerZ + lungeDirZ * 1.4f, boss.x, boss.y + 1.1f, boss.z)
            if (dist < hitRange) {
                val baseDmg = if (isThing) 22f else if (punchComboStep == 3) 18f else 11f
                val kb = if (isThing) 18f else if (punchComboStep == 3) 13f else 6f
                damageBoss(boss, baseDmg, lungeDirX, lungeDirZ, knockback = kb)
                spawnBurst(boss.x, boss.y + 1.4f, boss.z, 1.0f, 0.84f, 0.28f, if (isThing || punchComboStep == 3) 16 else 9, 8.5f)
                audio.playHit()
                camShake = if (isThing) 0.48f else if (punchComboStep == 3) 0.38f else 0.22f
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

        // --- CASTLE DOOM THRONE ROOM INTERIOR ---
        if (activeZone == GameZone.DOOM_CASTLE_INTERIOR) {
            val baseY = LatveriaLayout.getDoomInteriorFloorY(playerX, playerZ)
            resolveSolidList(LatveriaLayout.doomInteriorSolids, r, h, baseY, LatveriaLayout.DOOM_INT_CEIL_H)
            return
        }

        // --- LATVERIA EXTERIOR CITY & CASTLE DOOM (solid houses, cliff, bridge deck, castle walls!) ---
        if (activeZone == GameZone.LATVERIA_CITY) {
            var latFloor = LatveriaLayout.getExteriorFloorY(playerX, playerZ)
            // Keep player off the river surface unless standing solidly on the bridge deck
            if (playerZ in LatveriaLayout.RIVER_MIN_Z..LatveriaLayout.RIVER_MAX_Z && abs(playerX) > LatveriaLayout.BRIDGE_HALF_W - 0.1f && playerY < 1.1f) {
                if (playerZ < (LatveriaLayout.RIVER_MIN_Z + LatveriaLayout.RIVER_MAX_Z) * 0.5f) playerZ = LatveriaLayout.RIVER_MIN_Z - 0.25f else playerZ = LatveriaLayout.RIVER_MAX_Z + 0.25f
                velZ = 0f
            }
            for (vh in LatveriaLayout.villageHouses) {
                val minX = vh.minX - r; val maxX = vh.maxX + r
                val minZ = vh.minZ - r; val maxZ = vh.maxZ + r
                if (playerX in minX..maxX && playerZ in minZ..maxZ) {
                    val topY = vh.height + vh.roofH * 0.65f
                    if (playerY >= topY - 1.2f && velY <= 0f) {
                        if (topY > latFloor) latFloor = topY
                    } else if (playerY < topY - 0.25f) {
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
            resolveSolidList(LatveriaLayout.solidObstacles, r, h, latFloor, 200f)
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

        // --- TIERRA-616: MIDTOWN MANHATTAN (solid skyscrapers, landmarks, planters & NYC street traffic!) ---
        if (activeZone == GameZone.EARTH_616_CITY) {
            for (b in Earth616Layout.buildings) {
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
            for (pr in Earth616Layout.planters) {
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
            for (c in trafficCars616) {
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
        var dx = fwdX; var dy = 0.04f; var dz = fwdZ
        if (boss != null && distPlayer(boss.x, boss.y + 1.2f, boss.z) < 42f) {
            dx = boss.x - startX; dy = (boss.y + 1.25f) - startY; dz = boss.z - startZ
        }
        val kind = when (selectedCharacter) {
            PlayableCharacter.JOHNNY_STORM -> 1 // Blazing fireball
            PlayableCharacter.DEADPOOL, PlayableCharacter.RED_GUARDIAN -> 2 // Tracer bullet
            PlayableCharacter.SUE_STORM -> 3    // Cyan force blast
            PlayableCharacter.MAGNETO -> 4      // Violet magnetic pulse
            PlayableCharacter.DR_DOOM -> 5      // Emerald mystic energy bolt
            PlayableCharacter.SENTRY -> if (isVoidForm) 6 else 8 // Void shadow orb OR golden blast
            PlayableCharacter.THOR -> if (isOdinPower) 8 else 7  // Odin golden lightning OR Asgard blue lightning
            PlayableCharacter.STEVE_ROGERS -> 7 // Blue lightning ONLY
            PlayableCharacter.PROFESSOR_X -> 9  // Psychic energy ring
            else -> 0                           // Classic Spider-Man web shot
        }
        val speed = when (kind) {
            2 -> 74f
            7, 8 -> 68f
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
            if (c.grabbed) continue
            val d = Math3D.dist(tx, ty, tz, c.x, c.y, c.z)
            if (d < 13f && d > 0.05f) {
                val nx = (c.x - tx) / d; val nz = (c.z - tz) / d
                c.thrownVx = nx * 24f; c.thrownVy = 12f; c.thrownVz = nz * 24f; c.thrownTimer = 2.0f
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
            if (p.life <= 0f) pit.remove()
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
                    if (c.grabbed) continue
                    if (Math3D.distSq(shieldBoomerang.x, shieldBoomerang.y, shieldBoomerang.z, c.x, c.y, c.z) < 3.2f * 3.2f) {
                        c.thrownVx = shieldBoomerang.vx * 0.45f
                        c.thrownVy = 7f
                        c.thrownVz = shieldBoomerang.vz * 0.45f
                        c.thrownTimer = 1.6f
                        spawnBurst(shieldBoomerang.x, shieldBoomerang.y, shieldBoomerang.z, 0.96f, 0.28f, 0.28f, 8, 5f)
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
        } else {
            updateDeadpoolMeleeAI(boss, dt, dirX, dirZ, distXZ)
        }

        boss.x += boss.vx * dt; boss.z += boss.vz * dt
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

    private fun hurtPlayer(dmg: Int, pushX: Float, pushZ: Float) {
        if (hurtInvuln > 0f || phase != GamePhase.PLAYING) return
        val finalDmg = if (forceShieldTimer > 0f) (dmg * 0.30f).toInt().coerceAtLeast(1) else dmg
        health = (health - finalDmg).coerceAtLeast(0)
        timeSinceHurt = 0f
        regenAccum = 0f
        hitFlash = 1f; hurtInvuln = 0.85f; camShake = 0.45f; combo = 0
        squashY = 0.82f; squashVelY = -1.2f
        velX += pushX * 9f; velZ += pushZ * 9f
        audio.playHurt()
        spawnBurst(playerX, playerY + 1.2f, playerZ, 0.96f, 0.22f, 0.26f, 10, 5.8f)
        if (health <= 0) {
            phase = GamePhase.DEFEAT
            showBanner("DERROTA — INTÉNTALO DE NUEVO", 4.0f)
            emitHud()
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
                    else -> Triple(5f, 0.65f, 2.5f)
                }
                boss.stunTimer = (boss.stunTimer + stun).coerceAtMost(1.8f)
                damageBoss(boss, dmg, p.vx / l, p.vz / l, knockback = kb)
                audio.playHit()
                spawnBurst(boss.x, boss.y + 1.2f, boss.z, 1.0f, 0.78f, 0.32f, 10, 6f)
                continue
            }
            // Earth-828 & Earth-616 street/flying car impact feedback (fireballs, bullets, force blasts, magnetic pulses!)
            if (!p.isEnemy && (activeZone == GameZone.EARTH_828_CITY || activeZone == GameZone.EARTH_616_CITY) && p.kind != 0) {
                for (c in activeTrafficCars()) {
                    if (c.grabbed) continue
                    if (Math3D.distSq(p.x, p.y, p.z, c.x, c.y, c.z) < 3.4f * 3.4f) {
                        p.active = false
                        val l = sqrt(p.vx * p.vx + p.vz * p.vz).coerceAtLeast(1f)
                        if (p.kind != 2) {
                            c.thrownVx = (p.vx / l) * 18f
                            c.thrownVy = 6.5f
                            c.thrownVz = (p.vz / l) * 18f
                            c.thrownTimer = 1.6f
                        }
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

    private fun updateCameraInstant() {
        val dist = 4.8f
        camTargetX = playerX; camTargetY = playerY + 1.95f; camTargetZ = playerZ
        camPosX = camTargetX - Math3D.sinD(camYaw) * Math3D.cosD(camPitch) * dist
        camPosY = camTargetY + Math3D.sinD(camPitch) * dist + 0.85f
        camPosZ = camTargetZ - Math3D.cosD(camYaw) * Math3D.cosD(camPitch) * dist
    }

    private fun updateCamera(dt: Float) {
        val speed = sqrt(velX * velX + velZ * velZ)
        val targetDist = when {
            planetViewActive -> 6.6f
            isSwinging -> 7.4f + (speed * 0.08f).coerceAtMost(2.0f)
            else -> 4.8f + (speed * 0.06f).coerceAtMost(1.3f)
        }
        val targetFov = when {
            planetViewActive -> 66f
            isSwinging -> 65f + (speed * 0.24f).coerceAtMost(7f)
            zipVisualTimer > 0f -> 69f
            else -> 56f + (speed * 0.18f).coerceAtMost(4f)
        }
        camFov = Math3D.damp(camFov, targetFov, 5.5f, dt)

        val effectivePitch = if (planetViewActive) -22f else camPitch
        if (planetViewActive) {
            camYaw = Math3D.lerpAngleDeg(camYaw, 188f, dt * 4.5f)
            camPitch = Math3D.damp(camPitch, -22f, 4.5f, dt)
        }
        val focusX = playerX; val focusY = playerY + (if (planetViewActive) 2.3f else 1.85f); val focusZ = playerZ
        val offX = -Math3D.sinD(camYaw) * Math3D.cosD(effectivePitch) * targetDist
        val offY = Math3D.sinD(effectivePitch) * targetDist + (if (planetViewActive) -0.7f else 0.78f)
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
            targetCamY = targetCamY.coerceAtLeast(0.65f)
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
            GameZone.DOOM_CASTLE_INTERIOR -> {
                targetCamX = targetCamX.coerceIn(-LatveriaLayout.DOOM_INT_HALF_W + 1.0f, LatveriaLayout.DOOM_INT_HALF_W - 1.0f)
                targetCamY = targetCamY.coerceIn(1.2f, LatveriaLayout.DOOM_INT_CEIL_H - 0.9f)
                targetCamZ = targetCamZ.coerceIn(-LatveriaLayout.DOOM_INT_HALF_D + 1.0f, LatveriaLayout.DOOM_INT_HALF_D - 1.0f)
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
            GameZone.BAXTER_GARAGE -> 0.03f
            GameZone.DOOM_CASTLE_INTERIOR -> LatveriaLayout.getDoomInteriorFloorY(playerX, playerZ) + 0.03f
            GameZone.LATVERIA_CITY -> LatveriaLayout.getExteriorFloorY(playerX, playerZ) + 0.04f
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

    private fun computeMissionObjective(): String? = when {
        phase != GamePhase.PLAYING || missionAct != 2 -> null
        activeZone == GameZone.BAXTER_GARAGE -> "SUBE AL FANTASTICAR"
        activeZone == GameZone.EARTH_828_CITY && isFlyingFantasticar -> "DIRÍGETE A LATVERIA"
        activeZone == GameZone.LATVERIA_CITY -> "ACÉRCATE AL CASTILLO DE DR. DOOM"
        activeZone == GameZone.DOOM_CASTLE_INTERIOR -> "ACÉRCATE AL TRONO DE DR. DOOM"
        else -> null
    }

    private fun emitHud() {
        val boss = activeBoss()
        val tx: Float; val tz: Float; val td: Float
        when {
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
            missionObjective = computeMissionObjective(),
            doomIntroActive = doomIntroActive,
            victoryIsDoomAct = victoryIsDoomAct,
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
            activeBossActive = (activeZone == GameZone.EARTH_1127_CITY && (boss != null || bombPhaseActive)) || (missionAct == 2 && td > 0.1f),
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
            canSwing = selectedCharacter == PlayableCharacter.SPIDER_MAN && !inBaxterInterior,
            regenActive = regenActiveNow,
            isInSpace = activeZone == GameZone.SPACE,
            isPilotingRocket = isPilotingRocket,
            rocketLaunching = rocketLaunching,
            canExitFantasticar = activeZone == GameZone.EARTH_828_CITY && isFlyingFantasticar,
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
            eventBanner = eventBanner
        )
    }
}
