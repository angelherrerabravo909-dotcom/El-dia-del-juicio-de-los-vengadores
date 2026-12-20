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
    @Volatile var activeIntroSlot: IntroSlot = IntroSlot.WOLVERINE_INTRO
    @Volatile var quality: QualityPreset = QualityPreset.MEDIUM

    // Thread-safe input from Compose UI
    @Volatile var inputMoveX: Float = 0f
    @Volatile var inputMoveY: Float = 0f
    @Volatile var swingHeld: Boolean = false
    @Volatile var planetViewActive: Boolean = false
    @Volatile private var pendingJump: Boolean = false
    @Volatile private var pendingWebShot: Boolean = false
    @Volatile private var pendingPunch: Boolean = false
    @Volatile private var pendingZip: Boolean = false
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
    private var bombCutsceneTimer = 0f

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

    /** Starts mission by playing the Wolverine intro video first! */
    fun startMission() {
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
        }
        emitHud()
    }

    fun startFreeRoam() {
        resetWorld(GamePhase.FREE_ROAM)
        showBanner("MODO LIBRE — PUEDES SUBIR AL PLANETA EN INCURSIÓN", 3.4f)
    }

    fun returnToMenu() {
        resetWorld(GamePhase.MENU)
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
        if (lastPlayMode == GamePhase.FREE_ROAM) startFreeRoam() else startMission()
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

    fun addCameraDrag(dxPx: Float, dyPx: Float) {
        camDeltaYaw -= dxPx * 0.22f
        camDeltaPitch += dyPx * 0.16f
    }

    private fun resetWorld(newPhase: GamePhase) {
        phase = newPhase
        if (newPhase == GamePhase.PLAYING || newPhase == GamePhase.FREE_ROAM) {
            lastPlayMode = newPhase
        }
        playerX = 0f
        playerY = 0f
        playerZ = 20f
        velX = 0f; velY = 0f; velZ = 0f
        playerYaw = 180f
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
        camYaw = 180f; camPitch = 14f; camShake = 0f; camFov = 58f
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
        bombCutsceneTimer = 0f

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

        if (phase == GamePhase.PAUSED || phase == GamePhase.INTRO_VIDEO) return

        // Dramatic cliffhanger cut-to-black when hexagonal bomb sensor detects Spider-Man!
        if (phase == GamePhase.BOMB_CUTSCENE) {
            bombCutsceneTimer -= dt
            if (bombCutsceneTimer <= 0f) {
                phase = GamePhase.VICTORY
                audio.playVictory()
                emitHud()
            }
            return
        }

        if (phase == GamePhase.MENU || phase == GamePhase.VICTORY || phase == GamePhase.DEFEAT) {
            updateParticles(dt)
            val orbitAngle = 180f + sin(timeSeconds * 0.22f) * 26f
            val dist = 7.8f
            camPosX = playerX - Math3D.sinD(orbitAngle) * dist
            camPosY = playerY + 2.0f + sin(timeSeconds * 0.35f) * 0.22f
            camPosZ = playerZ - Math3D.cosD(orbitAngle) * dist
            camTargetX = playerX - 1.2f
            camTargetY = playerY + 5.2f
            camTargetZ = playerZ - 16f
            camFov = Math3D.damp(camFov, 64f, 4f, dt)
            updateMenuPose()
            hudEmitAccum += dt
            if (hudEmitAccum >= 0.2f) {
                hudEmitAccum = 0f; emitHud()
            }
            return
        }

        // Camera drag input
        val dyaw = camDeltaYaw; val dpitch = camDeltaPitch
        camDeltaYaw = 0f; camDeltaPitch = 0f
        if (abs(dyaw) > 0.01f || abs(dpitch) > 0.01f) {
            if (planetViewActive) planetViewActive = false
            camYaw = Math3D.normalizeAngleDeg(camYaw + dyaw)
            camPitch = Math3D.clamp(camPitch + dpitch, -48f, 52f)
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

        updateSwingCandidate()
        stepPlayerPhysics(dt)
        updateBosses(dt)
        updateProjectiles(dt)
        updateBombSensor(dt)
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
            // Hexagonal bomb sensor detects Spider-Man -> instant dramatic cliffhanger cut!
            phase = GamePhase.BOMB_CUTSCENE
            bombCutsceneTimer = 2.0f
            score += 1500
            camShake = 0.7f
            audio.playBossDefeated()
            spawnBurst(bombX, bombY, bombZ, 1.0f, 0.25f, 0.22f, 28, 12f)
            emitHud()
        }
    }

    private fun updateSwingCandidate() {
        val fwdX = Math3D.sinD(camYaw)
        val fwdZ = Math3D.cosD(camYaw)
        var bestScore = Float.NEGATIVE_INFINITY
        var found: SwingAnchor? = null

        for (a in WorldLayout.anchors) {
            val dx = a.x - playerX; val dy = a.y - playerY; val dz = a.z - playerZ
            val distSq = dx * dx + dy * dy + dz * dz
            if (distSq < 30f || distSq > 56f * 56f || dy < 2.5f) continue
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
            previewAnchorX = Math3D.clamp(playerX + fwdX * 14f, -WorldLayout.ARENA_HALF + 8f, WorldLayout.ARENA_HALF - 8f)
            previewAnchorY = playerY + 22f
            previewAnchorZ = Math3D.clamp(playerZ + fwdZ * 14f, -WorldLayout.ARENA_HALF + 8f, WorldLayout.ARENA_HALF - 8f)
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

        if (swingHeld && !prevSwingHeld) {
            isSwinging = true
            swingAnchorX = previewAnchorX; swingAnchorY = previewAnchorY; swingAnchorZ = previewAnchorZ
            val d = Math3D.dist(playerX, playerY + 1.2f, playerZ, swingAnchorX, swingAnchorY, swingAnchorZ)
            swingRopeLen = Math3D.clamp(d * 0.90f, 8.5f, 38f)
            if (grounded) { grounded = false; velY = 10.5f }
            val boostDirX = if (moveMag > 0.1f) normMoveX else fwdX
            val boostDirZ = if (moveMag > 0.1f) normMoveZ else fwdZ
            velX += boostDirX * 8.0f; velZ += boostDirZ * 8.0f
            audio.playThwip()
            spawnBurst(playerX, playerY + 1.4f, playerZ, 0.88f, 0.93f, 1f, 7, 4.5f)
        } else if (!swingHeld && prevSwingHeld && isSwinging) {
            isSwinging = false
            velY = (velY + 9.0f).coerceAtLeast(11.5f)
            velX *= 1.14f; velZ *= 1.14f
            flipTimer = 0.65f; jumpsLeft = 1
            audio.playJump()
        }
        prevSwingHeld = swingHeld

        if (pendingJump) {
            pendingJump = false
            if (isSwinging) {
                isSwinging = false
                velY = 16.5f; velX *= 1.2f; velZ *= 1.2f
                flipTimer = 0.72f; jumpsLeft = 1
                audio.playJump()
                spawnBurst(playerX, playerY + 0.8f, playerZ, 0.9f, 0.95f, 1f, 8, 5f)
            } else if (grounded || jumpsLeft > 0) {
                val doubleJump = !grounded
                grounded = false
                velY = if (doubleJump) 15.5f else 14.2f
                if (doubleJump) flipTimer = 0.60f
                jumpsLeft = (jumpsLeft - 1).coerceAtLeast(0)
                audio.playJump()
                spawnBurst(playerX, playerY + 0.15f, playerZ, 0.78f, 0.76f, 0.72f, 6, 3.8f)
            }
        }

        if (pendingPunch) {
            pendingPunch = false
            if (punchCooldown <= 0f) performPunch(fwdX, fwdZ)
        }

        // Web-Zip pulls cleanly toward active boss, OR toward the Hexagonal Bomb/colliding planet when climbing!
        if (pendingZip) {
            pendingZip = false
            if (zipCooldown <= 0f) {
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
                        // Zip upward smoothly toward the rising Hexagonal Bomb!
                        tx = bombX; ty = bombY + 1.8f; tz = bombZ
                    }
                    playerY > 8f && fwdZ < -0.25f -> {
                        // Easy ascending zip toward the next magnetic iron platform!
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
                audio.playZip()
                spawnBurst(playerX, playerY + 1.2f, playerZ, 0.90f, 0.96f, 1f, 10, 6f)
            }
        }

        if (pendingWebShot) {
            pendingWebShot = false
            if (webCooldown <= 0f) {
                webCooldown = 0.26f
                firePlayerWebShot(fwdX, fwdZ)
            }
        }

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

        // Spacious arena bounds (allow flying far north onto the colliding planet!)
        val boundX = WorldLayout.ARENA_HALF - 4f
        if (playerX < -boundX) { playerX = -boundX; velX = abs(velX) * 0.4f }
        if (playerX > boundX) { playerX = boundX; velX = -abs(velX) * 0.4f }
        if (playerZ < -165f) { playerZ = -165f; velZ = abs(velZ) * 0.4f }
        if (playerZ > boundX) { playerZ = boundX; velZ = -abs(velZ) * 0.4f }

        val wasGrounded = grounded
        val fallSpeed = velY
        resolvePlayerCollisions()
        if (!wasGrounded && grounded) {
            jumpsLeft = 2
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

    private fun performPunch(fwdX: Float, fwdZ: Float) {
        isSwinging = false
        punchCooldown = 0.28f; punchTimer = 0.24f
        punchComboStep = (punchComboStep % 3) + 1
        punchComboReset = 0.85f
        audio.playPunch()

        val boss = activeBoss()
        val lungeDirX: Float; val lungeDirZ: Float
        if (boss != null && distPlayer(boss.x, boss.y + 1.1f, boss.z) < 8.5f) {
            val dx = boss.x - playerX; val dz = boss.z - playerZ
            val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            lungeDirX = dx / d; lungeDirZ = dz / d
            playerYaw = Math3D.yawFromDir(dx, dz)
        } else {
            lungeDirX = fwdX; lungeDirZ = fwdZ
        }
        velX = lungeDirX * 11f; velZ = lungeDirZ * 11f

        if (boss != null) {
            val dist = Math3D.dist(playerX + lungeDirX * 1.4f, playerY + 1.2f, playerZ + lungeDirZ * 1.4f, boss.x, boss.y + 1.1f, boss.z)
            if (dist < 4.7f) {
                val dmg = if (punchComboStep == 3) 18f else 11f
                damageBoss(boss, dmg, lungeDirX, lungeDirZ, knockback = if (punchComboStep == 3) 13f else 6f)
                spawnBurst(boss.x, boss.y + 1.4f, boss.z, 1.0f, 0.84f, 0.28f, if (punchComboStep == 3) 16 else 9, 8.5f)
                audio.playHit()
                camShake = if (punchComboStep == 3) 0.38f else 0.22f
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

        // 1. Building AABB collision & rooftop standing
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
            // Clamp radially OUTSIDE the colliding planet surface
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

    private fun firePlayerWebShot(fwdX: Float, fwdZ: Float) {
        val slot = projectiles.firstOrNull { !it.active } ?: return
        val startX = playerX; val startY = playerY + 1.45f; val startZ = playerZ
        val boss = activeBoss()
        var dx = fwdX; var dy = 0.08f; var dz = fwdZ
        if (boss != null && distPlayer(boss.x, boss.y + 1.2f, boss.z) < 38f) {
            dx = boss.x - startX; dy = (boss.y + 1.25f) - startY; dz = boss.z - startZ
        }
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        slot.x = startX; slot.y = startY; slot.z = startZ
        slot.vx = (dx / len) * 46f; slot.vy = (dy / len) * 46f; slot.vz = (dz / len) * 46f
        slot.life = 1.1f; slot.isEnemy = false; slot.active = true
        playerYaw = Math3D.yawFromDir(dx, dz)
        audio.playThwip()
        spawnBurst(startX + dx / len * 0.8f, startY, startZ + dz / len * 0.8f, 0.92f, 0.96f, 1f, 4, 2.8f)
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
        health = (health - dmg).coerceAtLeast(0)
        hitFlash = 1f; hurtInvuln = 0.85f; camShake = 0.45f; combo = 0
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
        if (boss.stunTimer > 0f) {
            boss.bodyPitchDeg = -10f; boss.leftArmPitch = -30f; boss.rightArmPitch = -30f
            boss.leftArmRoll = 42f; boss.rightArmRoll = -42f
            return
        }
        if (boss.attackSwingAnim > 0.05f) {
            val swing = sin(boss.attackSwingAnim * 3.14f)
            boss.bodyPitchDeg = 24f * swing
            if (boss.kind == BossKind.DEADPOOL && boss.comboStep == 1) {
                boss.rightArmPitch = -125f * swing; boss.leftArmPitch = -25f
            } else if (boss.kind == BossKind.DEADPOOL && boss.comboStep == 2) {
                boss.leftArmPitch = -125f * swing; boss.rightArmPitch = -25f
            } else {
                boss.rightArmPitch = -115f * swing; boss.leftArmPitch = -95f * swing
            }
            boss.rightArmRoll = -18f; boss.leftArmRoll = 18f
        } else if (sp > 0.9f) {
            val s = sin(boss.runCycle)
            boss.bodyPitchDeg = Math3D.damp(boss.bodyPitchDeg, if (boss.kind == BossKind.WOLVERINE) 22f else 14f, 10f, dt)
            boss.leftArmPitch = s * 54f; boss.rightArmPitch = -s * 54f
            boss.leftArmRoll = 14f; boss.rightArmRoll = -14f
            boss.leftLegPitch = -s * 48f; boss.rightLegPitch = s * 48f
            boss.leftKneePitch = (if (s < 0f) -s else 0.1f) * 54f
            boss.rightKneePitch = (if (s > 0f) s else 0.1f) * 54f
        } else {
            val breathe = sin(timeSeconds * 3f)
            boss.bodyPitchDeg = Math3D.damp(boss.bodyPitchDeg, if (boss.kind == BossKind.WOLVERINE) 14f else 6f, 8f, dt)
            boss.leftArmPitch = -22f + breathe * 4f; boss.rightArmPitch = -18f - breathe * 4f
            boss.leftArmRoll = 18f; boss.rightArmRoll = -18f
            boss.leftLegPitch = -10f; boss.rightLegPitch = 10f
            boss.leftKneePitch = 18f; boss.rightKneePitch = 18f
        }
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
                boss.stunTimer = (boss.stunTimer + 0.65f).coerceAtMost(1.8f)
                damageBoss(boss, 5f, p.vx / l, p.vz / l, knockback = 2.5f)
                audio.playHit()
                spawnBurst(boss.x, boss.y + 1.2f, boss.z, 0.92f, 0.96f, 1.0f, 10, 6f)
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
        val dist = 8.0f
        camTargetX = playerX; camTargetY = playerY + 2.2f; camTargetZ = playerZ
        camPosX = camTargetX - Math3D.sinD(camYaw) * Math3D.cosD(camPitch) * dist
        camPosY = camTargetY + Math3D.sinD(camPitch) * dist + 1.2f
        camPosZ = camTargetZ - Math3D.cosD(camYaw) * Math3D.cosD(camPitch) * dist
    }

    private fun updateCamera(dt: Float) {
        val speed = sqrt(velX * velX + velZ * velZ)
        val targetDist = when {
            planetViewActive -> 9.0f
            isSwinging -> 10.6f + (speed * 0.10f).coerceAtMost(2.5f)
            else -> 7.8f + (speed * 0.08f).coerceAtMost(1.8f)
        }
        val targetFov = when {
            planetViewActive -> 68f
            isSwinging -> 68f + (speed * 0.28f).coerceAtMost(8f)
            zipVisualTimer > 0f -> 72f
            else -> 58f + (speed * 0.20f).coerceAtMost(5f)
        }
        camFov = Math3D.damp(camFov, targetFov, 5.5f, dt)

        val effectivePitch = if (planetViewActive) -22f else camPitch
        if (planetViewActive) {
            camYaw = Math3D.lerpAngleDeg(camYaw, 188f, dt * 4.5f)
            camPitch = Math3D.damp(camPitch, -22f, 4.5f, dt)
        }
        val focusX = playerX; val focusY = playerY + (if (planetViewActive) 2.5f else 2.2f); val focusZ = playerZ
        val offX = -Math3D.sinD(camYaw) * Math3D.cosD(effectivePitch) * targetDist
        val offY = Math3D.sinD(effectivePitch) * targetDist + (if (planetViewActive) -0.8f else 1.2f)
        val offZ = -Math3D.cosD(camYaw) * Math3D.cosD(effectivePitch) * targetDist

        var hitT = 1f
        for (b in WorldLayout.buildings) {
            val t = Math3D.rayAabbHitT(
                focusX, focusY, focusZ, offX, offY, offZ,
                b.minX - 0.5f, 0f, b.minZ - 0.5f, b.maxX + 0.5f, b.height + 0.5f, b.maxZ + 0.5f
            )
            if (t < hitT) hitT = t
        }
        val ct = hitT.coerceIn(0.28f, 1f)
        camPosX = Math3D.damp(camPosX, focusX + offX * ct, 11f, dt)
        camPosY = Math3D.damp(camPosY, (focusY + offY * ct).coerceAtLeast(1.0f), 11f, dt)
        camPosZ = Math3D.damp(camPosZ, focusZ + offZ * ct, 11f, dt)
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
        pose.bodyPitchDeg = 22f + breathe * 2f; pose.bodyRollDeg = 0f
        pose.headPitchDeg = -28f; pose.headYawDeg = sin(timeSeconds * 0.5f) * 14f
        pose.leftArmPitch = -35f; pose.leftArmRoll = 22f; pose.rightArmPitch = -22f; pose.rightArmRoll = -24f
        pose.leftLegPitch = -38f; pose.rightLegPitch = 18f; pose.leftKneePitch = 52f; pose.rightKneePitch = 28f
        pose.shadowY = 0.04f; pose.shadowScale = 1.05f
        pose.isSwinging = false; pose.zipWebActive = false; pose.previewAnchorValid = false
        pose.hitFlash = 0f; pose.punchTimer = 0f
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

        var shadowY = if (onAlternatePlanet) playerY - 0.1f else 0.04f
        if (!onAlternatePlanet) {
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
        pose.shadowScale = (1.15f - (playerY - shadowY).coerceAtLeast(0f) * 0.032f).coerceIn(0.35f, 1.15f)

        if (punchTimer > 0f) {
            val swing = sin((punchTimer / 0.24f).coerceIn(0f, 1f) * 3.14f)
            when (punchComboStep) {
                1 -> { pose.bodyPitchDeg = 20f * swing; pose.bodyRollDeg = -14f * swing; pose.rightArmPitch = -115f * swing; pose.leftArmPitch = -35f }
                2 -> { pose.bodyPitchDeg = 24f * swing; pose.bodyRollDeg = 16f * swing; pose.leftArmPitch = -120f * swing; pose.rightArmPitch = -30f }
                else -> { pose.bodyPitchDeg = 28f * swing; pose.bodyRollDeg = 0f; pose.leftArmPitch = -135f * swing; pose.rightArmPitch = -135f * swing; pose.rightLegPitch = -85f * swing; pose.rightKneePitch = 20f }
            }
        } else if (isSwinging) {
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, 38f, 9f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, -inputMoveX * 22f, 8f, dt)
            pose.headPitchDeg = -20f
            pose.rightArmPitch = -148f; pose.rightArmRoll = -8f; pose.leftArmPitch = -35f; pose.leftArmRoll = 36f
            pose.leftLegPitch = -48f; pose.leftKneePitch = 68f; pose.rightLegPitch = -14f; pose.rightKneePitch = 28f
        } else if (flipTimer > 0f) {
            pose.bodyPitchDeg = (1f - (flipTimer / 0.65f).coerceIn(0f, 1f)) * 360f
            pose.bodyRollDeg = 0f; pose.headPitchDeg = 0f
            pose.leftArmPitch = -65f; pose.rightArmPitch = -65f
            pose.leftLegPitch = -85f; pose.rightLegPitch = -75f
            pose.leftKneePitch = 105f; pose.rightKneePitch = 95f
        } else if (!grounded) {
            val dive = if (velY < -3f) 32f else -12f
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, dive, 7f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, 0f, 8f, dt)
            pose.headPitchDeg = -dive * 0.45f
            pose.leftArmPitch = -48f; pose.leftArmRoll = 30f; pose.rightArmPitch = -24f; pose.rightArmRoll = -28f
            pose.leftLegPitch = -36f; pose.leftKneePitch = 52f; pose.rightLegPitch = 22f; pose.rightKneePitch = 30f
        } else if (hSpeed > 0.7f) {
            val s = sin(runCycle)
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, 16f + (hSpeed / 15f) * 10f, 10f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, 0f, 10f, dt)
            pose.headPitchDeg = -14f
            pose.leftArmPitch = s * 58f; pose.rightArmPitch = -s * 58f
            pose.leftArmRoll = 10f; pose.rightArmRoll = -10f
            pose.leftLegPitch = -s * 54f; pose.rightLegPitch = s * 54f
            pose.leftKneePitch = (if (s < 0f) -s else 0.1f) * 60f
            pose.rightKneePitch = (if (s > 0f) s else 0.1f) * 60f
        } else {
            val crouch = landingCrouch * 32f; val breathe = sin(timeSeconds * 2.4f)
            pose.bodyPitchDeg = Math3D.damp(pose.bodyPitchDeg, 8f + crouch, 10f, dt)
            pose.bodyRollDeg = Math3D.damp(pose.bodyRollDeg, 0f, 10f, dt)
            pose.headPitchDeg = -6f + breathe * 2f
            pose.leftArmPitch = -14f - crouch * 0.6f; pose.rightArmPitch = -10f - crouch * 0.5f
            pose.leftArmRoll = 14f; pose.rightArmRoll = -14f
            pose.leftLegPitch = -crouch * 0.9f; pose.rightLegPitch = -crouch * 0.4f
            pose.leftKneePitch = crouch * 1.4f; pose.rightKneePitch = crouch * 1.1f
        }
    }

    private fun distPlayer(x: Float, y: Float, z: Float): Float =
        Math3D.dist(playerX, playerY + 1.2f, playerZ, x, y, z)

    private fun emitHud() {
        val boss = activeBoss()
        val tx: Float; val tz: Float; val td: Float
        when {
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
            activeBossActive = boss != null || bombPhaseActive,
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
            eventBanner = eventBanner
        )
    }
}
