package com.example.game

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation OpenGL ES 2.0 renderer tailored for Tecno Camon 17 Pro (Mali-G76 MC4).
 * Draws apocalyptic sky dome, giant rotating colliding Earth with emerald/gold fissures,
 * atmospheric halo, detailed ruined skyline, glowing ground fissures, rifts, sentinel drones,
 * floating anti-gravity rubble, web strands, particles, and glossy minifigure Spider-Man.
 */
class GameRenderer(
    private val context: Context,
    private val engine: GameEngine
) : GLSurfaceView.Renderer {

    private lateinit var worldShader: ShaderProgram
    private lateinit var planetShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var glowShader: ShaderProgram
    private lateinit var horizonShader: ShaderProgram

    // Cached attribute/uniform locations (avoids GL string lookups inside frame loop)
    private var wMVP = 0; private var wModel = 0; private var wUvScale = 0
    private var wColor = 0; private var wEmissive = 0; private var wSunDir = 0
    private var wSunColor = 0; private var wRimColor = 0; private var wSkyAmb = 0
    private var wGroundAmb = 0; private var wFogColor = 0; private var wCamPos = 0
    private var wFogDens = 0; private var wSpecStr = 0; private var wSpecPow = 0
    private var wUseTex = 0; private var wAlpha = 0; private var wTex = 0
    private var wAPos = 0; private var wANorm = 0; private var wAUv = 0

    private var pMVP = 0; private var pModel = 0; private var pTex = 0
    private var pCamPos = 0; private var pSunDir = 0; private var pTime = 0; private var pProx = 0
    private var pAPos = 0; private var pANorm = 0; private var pAUv = 0

    private var sMVP = 0; private var sTime = 0; private var sProx = 0; private var sBright = 0; private var sAPos = 0

    private var gMVP = 0; private var gColor = 0; private var gMode = 0
    private var gAPos = 0; private var gAUv = 0

    private var hMVP = 0; private var hTex = 0; private var hTint = 0; private var hAlpha = 0
    private var hAPos = 0; private var hAUv = 0

    // Reusable VBO meshes
    private lateinit var boxMesh: GlMesh
    private lateinit var groundMesh: GlMesh
    private lateinit var billMesh: GlMesh
    private lateinit var sphereHi: GlMesh
    private lateinit var sphereLo: GlMesh
    private lateinit var skyDome: GlMesh
    private lateinit var limbMesh: GlMesh
    private lateinit var hexMesh: GlMesh
    private lateinit var figTorsoMesh: GlMesh
    private lateinit var figHeadMesh: GlMesh
    private lateinit var figHandMesh: GlMesh
    private lateinit var figLegMesh: GlMesh
    private lateinit var wolvHairMesh: GlMesh
    private lateinit var wolvClawMesh: GlMesh
    private lateinit var magHairMesh: GlMesh
    private lateinit var magCapeMesh: GlMesh
    // Tierra-828 & Baxter Building meshes
    private lateinit var baxterLowerMesh: GlMesh
    private lateinit var baxterUpperMesh: GlMesh
    private lateinit var baxterFinMesh: GlMesh
    private lateinit var torusRingMesh: GlMesh
    private lateinit var funnelHoodMesh: GlMesh
    private lateinit var sofaArcMesh: GlMesh
    // Latveria & Castle Doom meshes
    private lateinit var coneMesh: GlMesh
    private lateinit var gableRoofMesh: GlMesh
    private lateinit var horizonRing: GlMesh

    // Textures
    private var texPlanet = 0
    private var texBuildingConcrete = 0
    private var texBuildingGlass = 0
    private var texStreet = 0
    private var texSpiderRed = 0
    private var texSpiderBlue = 0
    private var texSpiderMask = 0
    private var texSpiderArm = 0
    private var texSpiderLegAtlas = 0
    private var texWolverineBody = 0
    private var texWolverineMask = 0
    private var texWolverineLegAtlas = 0
    private var texWolverineYellow = 0
    private var texDeadpoolBody = 0
    private var texDeadpoolMask = 0
    private var texDeadpoolLegAtlas = 0
    private var texDeadpoolRed = 0
    private var texMagnetoTorso = 0
    private var texMagnetoFace = 0
    private var texMagnetoRed = 0
    private var texMagnetoPurple = 0
    // Tierra-828 & Baxter Interior textures
    private var texBaxterFacade = 0
    private var texE828Street = 0
    private var texE828Cream = 0
    private var texE828Teal = 0
    private var texWalnut = 0
    private var texCarpet = 0
    private var texFrostedGlass = 0
    // Fantastic Four, Dr. Doom, Garage, Latveria & Throne Room textures
    private var texFfMaleBlue = 0
    private var texFfFemaleBlue = 0
    private var texFfMaleWhite = 0
    private var texFfFemaleWhite = 0
    private var texReedFace = 0
    private var texSueFace = 0
    private var texJohnnyFace = 0
    private var texThingFace = 0
    private var texThingRock = 0
    private var texThingShorts = 0
    private var texDoomTorso = 0
    private var texDoomMask = 0
    private var texDoomLegAtlas = 0
    private var texDoomGreen = 0
    private var texLatGround = 0
    private var texLatHouse = 0
    private var texCastleStone = 0
    private var texThroneFloor = 0
    private var texStainedRose = 0
    private var texStainedLancet = 0
    private var texGarageFloor = 0
    private var texBlueSolid = 0
    private var texWhiteSolid = 0
    private var texBlackSolid = 0
    private var texSilverSolid = 0
    // Panoramic horizon backdrops & Earth-616 textures
    private var texHorizon1127 = 0
    private var texHorizon828 = 0
    private var texHorizonLatveria = 0
    private var texHorizon616 = 0
    private var texE616Deco = 0
    private var texE616Glass = 0

    // Pre-allocated matrices (zero GC pressure!)
    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val playerMat = FloatArray(16)
    private val torsoMat = FloatArray(16)
    private val tempMat = FloatArray(16)

    private var viewWidth = 1280
    private var viewHeight = 720
    private var lastNs = 0L
    @Volatile private var surfaceReady = false

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        surfaceReady = false
        try {
            GLES20.glClearColor(0.06f, 0.05f, 0.10f, 1f)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glCullFace(GLES20.GL_BACK)

            worldShader = ShaderProgram(Shaders.WORLD_VERT, Shaders.WORLD_FRAG)
            planetShader = ShaderProgram(Shaders.PLANET_VERT, Shaders.PLANET_FRAG)
            skyShader = ShaderProgram(Shaders.SKY_VERT, Shaders.SKY_FRAG)
            glowShader = ShaderProgram(Shaders.GLOW_VERT, Shaders.GLOW_FRAG)
            horizonShader = ShaderProgram(Shaders.HORIZON_VERT, Shaders.HORIZON_FRAG)
            cacheUniforms()

            boxMesh = MeshBuilders.buildBox()
            groundMesh = MeshBuilders.buildGroundQuad()
            billMesh = MeshBuilders.buildBillboardQuad()
            sphereHi = MeshBuilders.buildSphere(stacks = 26, slices = 38)
            sphereLo = MeshBuilders.buildSphere(stacks = 12, slices = 16)
            skyDome = MeshBuilders.buildSphere(stacks = 14, slices = 24, invertNormals = true)
            limbMesh = MeshBuilders.buildCylinder(slices = 10, topRadius = 0.5f, bottomRadius = 0.40f)
            hexMesh = MeshBuilders.buildHexPrism()
            figTorsoMesh = MeshBuilders.buildMinifigTorso()
            figHeadMesh = MeshBuilders.buildMinifigHead()
            figHandMesh = MeshBuilders.buildMinifigHand()
            figLegMesh = MeshBuilders.buildMinifigLeg()
            wolvHairMesh = MeshBuilders.buildWolverineHair()
            wolvClawMesh = MeshBuilders.buildWolverineClaw()
            magHairMesh = MeshBuilders.buildMagnetoHair()
            magCapeMesh = MeshBuilders.buildMagnetoCape()

            // Hyperbolic concave profile matching Baxter Building (Image 2)
            val baxterHalfW: (Float) -> Float = { t ->
                val u = 1f - t
                0.088f + 0.086f * u * u * (0.45f + 0.55f * u)
            }
            val baxterHalfD: (Float) -> Float = { t ->
                val u = 1f - t
                0.048f + 0.036f * u * u
            }
            baxterLowerMesh = MeshBuilders.buildBaxterSection(0.08f, 0.62f, baxterHalfW, baxterHalfD, segs = 12)
            baxterUpperMesh = MeshBuilders.buildBaxterSection(0.68f, 0.99f, baxterHalfW, baxterHalfD, segs = 7)
            baxterFinMesh = MeshBuilders.buildBaxterSideFin(baxterHalfW, baxterHalfD, segs = 18)
            torusRingMesh = MeshBuilders.buildTorusRing(majorR = 0.88f, minorR = 0.105f, majorSegs = 24, minorSegs = 10)
            funnelHoodMesh = MeshBuilders.buildFunnelFireplace(slices = 24, stacks = 10)
            sofaArcMesh = MeshBuilders.buildCurvedWallArc(innerR = 4.3f, outerR = 6.0f, startDeg = -45f, endDeg = 135f, height = 1.05f, segs = 18)
            coneMesh = MeshBuilders.buildCone(slices = 14)
            gableRoofMesh = MeshBuilders.buildGableRoof()
            horizonRing = MeshBuilders.buildHorizonCylinder(slices = 32)

            texPlanet = ProceduralTextures.loadPlanetTexture(context)
            texBuildingConcrete = ProceduralTextures.createBuildingTexture(0)
            texBuildingGlass = ProceduralTextures.createBuildingTexture(1)
            texStreet = ProceduralTextures.createStreetTexture()
            texSpiderRed = ProceduralTextures.createSpiderSuitRedTexture()
            texSpiderBlue = ProceduralTextures.createSpiderSuitBlueTexture()
            texSpiderMask = ProceduralTextures.createSpiderMaskTexture()
            texSpiderArm = ProceduralTextures.createMinifigArmTexture()
            texSpiderLegAtlas = ProceduralTextures.createMinifigLegAtlasTexture()
            texWolverineBody = ProceduralTextures.createWolverineBodyTexture()
            texWolverineMask = ProceduralTextures.createWolverineMaskTexture()
            texWolverineLegAtlas = ProceduralTextures.createWolverineLegAtlasTexture()
            texWolverineYellow = ProceduralTextures.createWolverineYellowTexture()
            texDeadpoolBody = ProceduralTextures.createDeadpoolBodyTexture()
            texDeadpoolMask = ProceduralTextures.createDeadpoolMaskTexture()
            texDeadpoolLegAtlas = ProceduralTextures.createDeadpoolLegAtlasTexture()
            texDeadpoolRed = ProceduralTextures.createSolidColorTexture(190, 24, 30)
            texMagnetoTorso = ProceduralTextures.createMagnetoTorsoTexture()
            texMagnetoFace = ProceduralTextures.createMagnetoFaceTexture()
            texMagnetoRed = ProceduralTextures.createSolidColorTexture(186, 26, 36)
            texMagnetoPurple = ProceduralTextures.createSolidColorTexture(74, 42, 134)
            texBaxterFacade = ProceduralTextures.createBaxterFacadeTexture()
            texE828Street = ProceduralTextures.createEarth828StreetTexture()
            texE828Cream = ProceduralTextures.createEarth828BuildingTexture(0)
            texE828Teal = ProceduralTextures.createEarth828BuildingTexture(1)
            texWalnut = ProceduralTextures.createWalnutWoodTexture()
            texCarpet = ProceduralTextures.createCarpetTexture()
            texFrostedGlass = ProceduralTextures.createFrostedGlassTexture()
            // New textures for FF, Thing, Dr. Doom, Garage, Latveria & Throne Room
            texFfMaleBlue = ProceduralTextures.createFantasticFourTorsoTexture(whiteSuit = false, female = false)
            texFfFemaleBlue = ProceduralTextures.createFantasticFourTorsoTexture(whiteSuit = false, female = true)
            texFfMaleWhite = ProceduralTextures.createFantasticFourTorsoTexture(whiteSuit = true, female = false)
            texFfFemaleWhite = ProceduralTextures.createFantasticFourTorsoTexture(whiteSuit = true, female = true)
            texReedFace = ProceduralTextures.createFfFaceTexture(0)
            texSueFace = ProceduralTextures.createFfFaceTexture(1)
            texJohnnyFace = ProceduralTextures.createFfFaceTexture(2)
            texThingFace = ProceduralTextures.createFfFaceTexture(3)
            texThingRock = ProceduralTextures.createThingRockTexture()
            texThingShorts = ProceduralTextures.createSolidColorTexture(18, 76, 174)
            texDoomTorso = ProceduralTextures.createDoomTorsoTexture()
            texDoomMask = ProceduralTextures.createDoomMaskTexture()
            texDoomLegAtlas = ProceduralTextures.createDoomLegAtlasTexture()
            texDoomGreen = ProceduralTextures.createSolidColorTexture(20, 146, 46)
            texLatGround = ProceduralTextures.createLatveriaGroundTexture()
            texLatHouse = ProceduralTextures.createLatveriaHouseTexture()
            texCastleStone = ProceduralTextures.createCastleStoneTexture()
            texThroneFloor = ProceduralTextures.createThroneFloorTexture()
            texStainedRose = ProceduralTextures.createStainedGlassTexture(isRose = true)
            texStainedLancet = ProceduralTextures.createStainedGlassTexture(isRose = false)
            texGarageFloor = ProceduralTextures.createGarageFloorTexture()
            texBlueSolid = ProceduralTextures.createSolidColorTexture(20, 88, 192)
            texWhiteSolid = ProceduralTextures.createSolidColorTexture(232, 240, 248)
            texBlackSolid = ProceduralTextures.createSolidColorTexture(30, 32, 38)
            texSilverSolid = ProceduralTextures.createSolidColorTexture(196, 204, 212)
            texHorizon1127 = ProceduralTextures.loadHorizonTexture(context, com.example.R.drawable.img_horizon_earth1127_1797807027349, 78, 42, 40)
            texHorizon828 = ProceduralTextures.loadHorizonTexture(context, com.example.R.drawable.img_horizon_earth828_1797807026750, 146, 198, 216)
            texHorizonLatveria = ProceduralTextures.loadHorizonTexture(context, com.example.R.drawable.img_horizon_latveria_1797807027745, 118, 124, 134)
            texHorizon616 = ProceduralTextures.loadHorizonTexture(context, com.example.R.drawable.img_horizon_earth616_1797807026865, 218, 148, 118)
            texE616Deco = ProceduralTextures.createEarth616BuildingTexture(0)
            texE616Glass = ProceduralTextures.createEarth616BuildingTexture(1)

            lastNs = System.nanoTime()
            surfaceReady = true
        } catch (t: Throwable) {
            Log.e("GameRenderer", "onSurfaceCreated failed", t)
        }
    }

    private fun cacheUniforms() {
        wMVP = worldShader.uni("uMVP"); wModel = worldShader.uni("uModel"); wUvScale = worldShader.uni("uUvScale")
        wColor = worldShader.uni("uColor"); wEmissive = worldShader.uni("uEmissive"); wSunDir = worldShader.uni("uSunDir")
        wSunColor = worldShader.uni("uSunColor"); wRimColor = worldShader.uni("uRimColor"); wSkyAmb = worldShader.uni("uSkyAmbient")
        wGroundAmb = worldShader.uni("uGroundAmbient"); wFogColor = worldShader.uni("uFogColor"); wCamPos = worldShader.uni("uCamPos")
        wFogDens = worldShader.uni("uFogDensity"); wSpecStr = worldShader.uni("uSpecStrength"); wSpecPow = worldShader.uni("uSpecPower")
        wUseTex = worldShader.uni("uUseTex"); wAlpha = worldShader.uni("uAlpha"); wTex = worldShader.uni("uTex")
        wAPos = worldShader.attr("aPos"); wANorm = worldShader.attr("aNormal"); wAUv = worldShader.attr("aUv")

        pMVP = planetShader.uni("uMVP"); pModel = planetShader.uni("uModel"); pTex = planetShader.uni("uTex")
        pCamPos = planetShader.uni("uCamPos"); pSunDir = planetShader.uni("uSunDir"); pTime = planetShader.uni("uTime"); pProx = planetShader.uni("uProximity")
        pAPos = planetShader.attr("aPos"); pANorm = planetShader.attr("aNormal"); pAUv = planetShader.attr("aUv")

        sMVP = skyShader.uni("uMVP"); sTime = skyShader.uni("uTime"); sProx = skyShader.uni("uProximity"); sBright = skyShader.uni("uBright"); sAPos = skyShader.attr("aPos")

        gMVP = glowShader.uni("uMVP"); gColor = glowShader.uni("uColor"); gMode = glowShader.uni("uMode")
        gAPos = glowShader.attr("aPos"); gAUv = glowShader.attr("aUv")

        hMVP = horizonShader.uni("uMVP"); hTex = horizonShader.uni("uTex")
        hTint = horizonShader.uni("uTint"); hAlpha = horizonShader.uni("uAlpha")
        hAPos = horizonShader.attr("aPos"); hAUv = horizonShader.attr("aUv")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!surfaceReady) return
        try {
            val now = System.nanoTime()
            val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNs = now

            engine.update(dt)

            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

            val aspect = viewWidth.toFloat() / viewHeight.toFloat()
            val farPlane = if (engine.activeZone == GameZone.SPACE) 6500f else 1200f
            Matrix.perspectiveM(projMat, 0, engine.camFov, aspect, 0.5f, farPlane)
            Matrix.setLookAtM(
                viewMat, 0,
                engine.camPosX, engine.camPosY, engine.camPosZ,
                engine.camTargetX, engine.camTargetY, engine.camTargetZ,
                0f, 1f, 0f
            )
            Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

            when (engine.activeZone) {
                GameZone.SPACE -> {
                    drawSkyDome(skyMode = 4f)
                    drawSpaceWorld()
                    drawSpaceEffects()
                }
                GameZone.BAXTER_PENTHOUSE -> {
                    drawBaxterInterior()
                    drawInteriorEffects()
                }
                GameZone.BAXTER_GARAGE -> {
                    drawBaxterGarage()
                    drawGarageEffects()
                }
                GameZone.EARTH_828_CITY -> {
                    drawSkyDome(skyMode = 1f)
                    drawHorizonBackdrop(texHorizon828, radius = 385f, height = 152f, yBase = -32f, tr = 0.96f, tg = 0.99f, tb = 1.0f, alpha = 0.92f)
                    drawEarth828IncomingPlanets()
                    drawEarth828World()
                    drawEarth828Effects()
                }
                GameZone.EARTH_616_CITY -> {
                    drawSkyDome(skyMode = 3f)
                    drawHorizonBackdrop(texHorizon616, radius = 415f, height = 178f, yBase = -36f, tr = 1.0f, tg = 0.92f, tb = 0.86f, alpha = 0.95f)
                    drawEarth616IncomingPlanets()
                    drawEarth616World()
                    drawEarth616Effects()
                }
                GameZone.LATVERIA_CITY -> {
                    drawSkyDome(skyMode = 2f)
                    drawHorizonBackdrop(texHorizonLatveria, radius = 395f, height = 168f, yBase = -28f, tr = 0.92f, tg = 0.93f, tb = 0.98f, alpha = 0.96f)
                    drawLatveriaWorld()
                    drawLatveriaEffects()
                }
                GameZone.DOOM_CASTLE_INTERIOR -> {
                    drawDoomCastleInterior()
                    drawDoomInteriorEffects()
                }
                GameZone.EARTH_1127_CITY -> {
                    drawSkyDome(skyMode = 0f)
                    drawHorizonBackdrop(texHorizon1127, radius = 395f, height = 165f, yBase = -32f, tr = 0.96f, tg = 0.84f, tb = 0.82f, alpha = 0.92f)
                    drawCollidingPlanet()
                    drawWorldLit()
                    drawTransparentEffects()
                }
            }
        } catch (t: Throwable) {
            Log.e("GameRenderer", "onDrawFrame error", t)
        }
    }

    private fun drawSkyDome(skyMode: Float) {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        skyShader.use()
        val skyScale = if (skyMode > 3.5f) 5200f else 860f
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, engine.camPosX, engine.camPosY, engine.camPosZ)
        Matrix.scaleM(modelMat, 0, skyScale, skyScale, skyScale)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(sMVP, 1, false, mvpMat, 0)
        GLES20.glUniform1f(sTime, engine.timeSeconds)
        GLES20.glUniform1f(sProx, engine.incursionProgress)
        GLES20.glUniform1f(sBright, skyMode)
        skyDome.drawPosUv(sAPos, -1)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    private fun drawCollidingPlanet() {
        // Exact shared coordinates so Spider-Man can literally land & walk on top of this planet!
        val prox = engine.incursionProgress
        val planetX = WorldLayout.PLANET_X
        val planetY = WorldLayout.PLANET_Y
        val planetZ = WorldLayout.PLANET_Z
        val radius = WorldLayout.PLANET_RADIUS

        // 1. Soft atmospheric incursion bloom halo behind the planet (no depth write)
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        glowShader.use()
        drawBillboard(planetX, planetY, planetZ, radius * 2.95f, 0.08f, 0.92f, 0.58f, 0.28f + prox * 0.14f, 1f)
        drawBillboard(planetX, planetY, planetZ, radius * 2.36f, 0.96f, 0.72f, 0.22f, 0.24f + prox * 0.12f, 2f)
        GLES20.glDisable(GLES20.GL_BLEND)

        // 2. SOLID OPAQUE rotating 3D colliding Earth sphere — MUST write depth so city NEVER bleeds through!
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        planetShader.use()
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, planetX, planetY, planetZ)
        Matrix.rotateM(modelMat, 0, -24f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, engine.timeSeconds * 1.15f + 42f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, radius, radius, radius)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)

        GLES20.glUniformMatrix4fv(pMVP, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(pModel, 1, false, modelMat, 0)
        GLES20.glUniform3f(pCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform3f(pSunDir, 0.58f, 0.42f, 0.69f)
        GLES20.glUniform1f(pTime, engine.timeSeconds)
        GLES20.glUniform1f(pProx, prox)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPlanet)
        GLES20.glUniform1i(pTex, 0)
        sphereHi.drawLit(pAPos, pANorm, pAUv)

        // 3. Translucent incursion energy ring around the colliding horizon
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glowShader.use()
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, planetX, planetY - radius * 0.40f, planetZ + radius * 0.45f)
        Matrix.rotateM(modelMat, 0, 76f, 1f, 0f, 0f)
        Matrix.rotateM(modelMat, 0, -14f + sin(engine.timeSeconds * 0.4f) * 3f, 0f, 1f, 0f)
        val ringScale = radius * (2.60f + 0.08f * sin(engine.timeSeconds * 1.8f))
        Matrix.scaleM(modelMat, 0, ringScale, ringScale, 1f)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(gMVP, 1, false, mvpMat, 0)
        GLES20.glUniform4f(gColor, 0.14f, 0.96f, 0.64f, 0.34f + prox * 0.16f)
        GLES20.glUniform1f(gMode, 2f)
        billMesh.drawPosUv(gAPos, gAUv)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
    }

    private fun drawWorldLit() {
        val prox = engine.incursionProgress
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.48f, 0.62f, 0.62f)
        GLES20.glUniform3f(wSunColor, 1.05f, 0.72f, 0.50f)
        GLES20.glUniform3f(wRimColor, 0.16f, 0.94f, 0.62f)
        GLES20.glUniform3f(wSkyAmb, 0.28f, 0.26f, 0.34f)
        GLES20.glUniform3f(wGroundAmb, 0.20f, 0.14f, 0.15f)
        GLES20.glUniform3f(wFogColor, 0.34f + prox * 0.08f, 0.17f, 0.17f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.0052f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)

        // 1. Cracked desolated avenue ground plane
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texStreet)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 10f, 10f)
        GLES20.glUniform3f(wColor, 0.88f, 0.82f, 0.82f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wSpecStr, 0.18f)
        GLES20.glUniform1f(wSpecPow, 16f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, 220f, 1f, 220f)
        uploadWorldAndDraw(groundMesh)

        // 2. Ruined skyscrapers & stepped towers
        GLES20.glUniform1f(wSpecStr, 0.26f)
        GLES20.glUniform1f(wSpecPow, 24f)
        for (b in WorldLayout.buildings) {
            val tex = if (b.style == 1) texBuildingGlass else texBuildingConcrete
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, (b.width / 12f).coerceAtLeast(1f), (b.height / 14f).coerceAtLeast(1f))
            GLES20.glUniform3f(wColor, b.tintR, b.tintG, b.tintB)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, b.x, b.height * 0.5f, b.z)
            Matrix.scaleM(modelMat, 0, b.width, b.height, b.depth)
            uploadWorldAndDraw(boxMesh)

            if (b.hasUpperTier) {
                GLES20.glUniform2f(wUvScale, 1.4f, 1f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, b.x, b.height + b.upperHeight * 0.5f, b.z)
                Matrix.scaleM(modelMat, 0, b.width * b.upperWidthFactor, b.upperHeight, b.depth * b.upperDepthFactor)
                uploadWorldAndDraw(boxMesh)
            }

            if (b.hasBrokenCap) {
                GLES20.glUniform1f(wUseTex, 0f)
                GLES20.glUniform3f(wColor, b.tintR * 0.55f, b.tintG * 0.52f, b.tintB * 0.52f)
                Matrix.setIdentityM(modelMat, 0)
                val capY = b.height + (if (b.hasUpperTier) b.upperHeight else 0f)
                Matrix.translateM(modelMat, 0, b.x, capY + 1.0f, b.z)
                Matrix.rotateM(modelMat, 0, b.topTiltX, 1f, 0f, 0f)
                Matrix.rotateM(modelMat, 0, b.topTiltZ, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, b.width * 0.85f, 2.2f, b.depth * 0.85f)
                uploadWorldAndDraw(boxMesh)
            }

            if (b.hasAntenna) {
                GLES20.glUniform1f(wUseTex, 0f)
                GLES20.glUniform3f(wColor, 0.25f, 0.26f, 0.30f)
                val antY = b.height + (if (b.hasUpperTier) b.upperHeight else 0f) + 5.5f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, b.x, antY, b.z)
                Matrix.scaleM(modelMat, 0, 0.45f, 11f, 0.45f)
                uploadWorldAndDraw(limbMesh)
            }
        }

        // 3. Collapsed highway overpass bridges
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.14f)
        for (br in WorldLayout.bridges) {
            GLES20.glUniform3f(wColor, 0.36f, 0.35f, 0.37f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, br.x, br.y, br.z)
            Matrix.scaleM(modelMat, 0, br.width, br.thickness, br.depth)
            uploadWorldAndDraw(boxMesh)

            // Side concrete parapets
            GLES20.glUniform3f(wColor, 0.46f, 0.44f, 0.45f)
            for (s in floatArrayOf(-1f, 1f)) {
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, br.x, br.y + br.thickness * 0.5f + 0.45f, br.z + s * (br.depth * 0.5f - 0.3f))
                Matrix.scaleM(modelMat, 0, br.width, 0.9f, 0.55f)
                uploadWorldAndDraw(boxMesh)
            }
        }

        // 4. Street storytelling props (cars, barriers, pillars, girders, lamps)
        for (pr in WorldLayout.props) {
            GLES20.glUniform3f(wColor, pr.r, pr.g, pr.b)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pr.x, pr.y, pr.z)
            Matrix.rotateM(modelMat, 0, pr.yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, pr.tiltZ, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, pr.sx, pr.sy, pr.sz)
            uploadWorldAndDraw(if (pr.kind == 4) limbMesh else boxMesh)

            if (pr.kind == 0) {
                // Car cabin top silhouette
                GLES20.glUniform3f(wColor, pr.r * 0.85f, pr.g * 0.85f, pr.b * 0.85f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, pr.x, pr.y + 0.72f, pr.z)
                Matrix.rotateM(modelMat, 0, pr.yawDeg, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, pr.tiltZ, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, pr.sx * 0.84f, pr.sy * 0.55f, pr.sz * 0.52f)
                uploadWorldAndDraw(boxMesh)
            }
        }

        // 5. Floating anti-gravity debris chunks pulled upward by the invading Earth!
        val debrisCount = engine.quality.maxDebris.coerceAtMost(WorldLayout.floatingDebris.size)
        GLES20.glUniform3f(wColor, 0.36f, 0.33f, 0.34f)
        for (i in 0 until debrisCount) {
            val f = WorldLayout.floatingDebris[i]
            val y = f.baseY + ((engine.timeSeconds * f.speedY + f.phase * 4f) % f.heightSpan)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, f.x, y, f.z)
            Matrix.rotateM(modelMat, 0, engine.timeSeconds * f.rotSpeedX + f.phase * 25f, 1f, 0f, 0f)
            Matrix.rotateM(modelMat, 0, engine.timeSeconds * f.rotSpeedY, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, f.sx, f.sy, f.sz)
            uploadWorldAndDraw(boxMesh)
        }

        // 6. Glowing Doomsday ground fissures
        for (f in WorldLayout.fissures) {
            val pulse = 0.7f + 0.3f * sin(engine.timeSeconds * 3.1f + f.x)
            GLES20.glUniform3f(wColor, 0.08f, 0.25f, 0.16f)
            GLES20.glUniform3f(wEmissive, 0.10f * pulse, 0.92f * pulse, 0.56f * pulse)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, f.x, 0.06f, f.z)
            Matrix.rotateM(modelMat, 0, f.yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, f.width, 0.06f, f.length)
            uploadWorldAndDraw(boxMesh)
        }

        // 7. Sequential Boss Enemies (1: Minifigure Wolverine, 2: Minifigure Deadpool)
        if (engine.phase == GamePhase.MENU) {
            drawWolverineMinifig(engine.wolverine)
        } else {
            engine.activeBoss()?.let { boss ->
                if (boss.kind == BossKind.WOLVERINE) drawWolverineMinifig(boss) else drawDeadpoolMinifig(boss)
            }
        }

        // 7b. Magneto floating statically near the colliding planet + Hexagonal Bomb + drifting iron debris!
        drawMagnetoAndBomb()

        // 7c. Rocket launch pad in Free Roam for non-flying heroes!
        if (engine.phase == GamePhase.FREE_ROAM) {
            SpaceLayout.rocketPads[GameZone.EARTH_1127_CITY]?.let { pad ->
                drawRocketPad(pad.x, pad.z, showRocket = !engine.rocketLaunching)
            }
        }

        // 8. Launching Rocket OR Selected playable character minifigure
        if (engine.rocketLaunching) {
            drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
        } else {
            drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        }

        // 9. Active Projectile Bolts (Web, Fire, Bullets, Force, Magnetic, Doom Energy)
        drawActiveProjectiles()
    }

    /**
     * Magneto hovering completely statically near the colliding Earth with billowing purple cape,
     * crimson/purple armor, iconic horned helmet, slowly spiraling metallic iron debris,
     * and the Hexagonal Doomsday Bomb resting on the walkable planet surface.
     */
    private fun drawMagnetoAndBomb() {
        val mx = WorldLayout.MAGNETO_X
        val my = WorldLayout.MAGNETO_Y
        val mz = WorldLayout.MAGNETO_Z

        // 1. Slowly floating iron beams & scrap shards drifting toward Magneto!
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.75f)
        GLES20.glUniform1f(wSpecPow, 44f)
        GLES20.glUniform3f(wEmissive, 0.04f, 0.06f, 0.12f)
        for (sh in WorldLayout.magneticIronShards) {
            val cycle = (engine.timeSeconds * sh.speed + sh.phase) % 1f
            val r = sh.baseRadius * (1.25f - cycle * 0.85f)
            val ang = sh.angleOffset + engine.timeSeconds * 0.32f + cycle * 1.4f
            val sx = mx + cos(ang) * r
            val sy = my + sh.verticalOffset * (1f - cycle * 0.92f)
            val sz = mz + sin(ang) * r
            val fadeCol = 0.28f + 0.22f * (1f - cycle)
            GLES20.glUniform3f(wColor, fadeCol, fadeCol + 0.02f, fadeCol + 0.07f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, sx, sy, sz)
            Matrix.rotateM(modelMat, 0, engine.timeSeconds * sh.rotSpeed + sh.phase * 40f, 1f, 0.5f, 0f)
            Matrix.scaleM(modelMat, 0, sh.sx, sh.sy, sh.sz)
            uploadWorldAndDraw(boxMesh)
        }

        // 2. Minifigure Magneto hovering statically looking toward Spider-Man near the colliding Earth
        val hoverBob = sin(engine.timeSeconds * 1.45f) * 0.36f
        val yawToPlayer = atan2(engine.playerX - mx, engine.playerZ - mz) * Math3D.RAD_TO_DEG
        drawMagnetoMinifig(mx, my + hoverBob, mz, yawToPlayer)

        // 3. HEXAGONAL DOOMSDAY BOMB slowly ascending toward Magneto during Phase 3!
        if (engine.bombPhaseActive || engine.phase == GamePhase.BOMB_CUTSCENE || engine.phase == GamePhase.VICTORY) {
            val bx = engine.bombX
            val by = engine.bombY
            val bz = engine.bombZ
            val prox = engine.bombSensorProximity
            val pulse = 0.65f + 0.35f * sin(engine.timeSeconds * (3.2f + prox * 12f))

            // Outer metallic hexagonal housing
            GLES20.glUniform3f(wColor, 0.18f, 0.20f, 0.24f)
            GLES20.glUniform3f(wEmissive, 0.85f * pulse * (0.35f + prox * 0.65f), 0.12f * pulse, 0.08f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx, by, bz)
            Matrix.rotateM(modelMat, 0, 28f, 1f, 0f, 0f)
            Matrix.rotateM(modelMat, 0, engine.timeSeconds * 18f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, 4.4f, 2.2f, 4.4f)
            uploadWorldAndDraw(hexMesh)

            // Glowing inner hexagonal core ring reacting to Spider-Man's proximity sensor!
            GLES20.glUniform3f(wColor, 1.0f, 0.22f + (1f - prox) * 0.45f, 0.14f)
            GLES20.glUniform3f(wEmissive, 1.0f * pulse, 0.28f * (1f - prox) * pulse, 0.14f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx, by + 0.35f, bz)
            Matrix.rotateM(modelMat, 0, 28f, 1f, 0f, 0f)
            Matrix.rotateM(modelMat, 0, -engine.timeSeconds * 30f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, 2.6f, 2.65f, 2.6f)
            uploadWorldAndDraw(hexMesh)
        }
    }

    /**
     * Glossy toy-brick minifigure Wolverine renderer matching the 4-angle reference:
     * Golden-yellow torso atlas with navy flanking stripes, tiger wedges & red/black X-belt,
     * unmasked peach head with scowl/stubble/sideburns & sculpted jet-black winged hairpiece,
     * bare peach bent arms, metallic navy-blue C-hands with triple curved adamantium claws,
     * and golden-yellow legs with outer diagonal navy triangles & recessed rear sockets.
     */
    private fun drawWolverineMinifig(boss: BossFighter) {
        val flash = boss.hitFlash
        val tele = if (boss.telegraphTimer > 0f) 0.45f else 0f
        val stunned = if (boss.stunTimer > 0f) 0.28f else 0f
        val sqY = boss.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.90f)
        GLES20.glUniform1f(wSpecPow, 50f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(
            wEmissive,
            flash * 0.95f + tele * 1.0f + stunned * 0.65f,
            flash * 0.25f + tele * 0.45f + stunned * 0.72f,
            flash * 0.12f + stunned * 0.82f
        )

        // Anchor squash-and-stretch cleanly at feet (y = 0) with slightly broader iconic Wolverine presence
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, boss.x, boss.y, boss.z)
        Matrix.rotateM(playerMat, 0, boss.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.06f * sqXZ, 1.04f * sqY, 1.06f * sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, boss.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, boss.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // 1. Flat glossy golden-yellow pelvis / waist block & center hip divider
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWolverineYellow)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.56f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.044f, 0.20f, 0.23f)
        uploadWorldAndDraw(boxMesh)

        // 2. Articulated golden-yellow legs (mirrored X on right leg so navy triangles stay on outer edges!)
        drawWolverineLeg(playerMat, -0.148f, 0.62f, boss.leftLegPitch, mirrorX = false)
        drawWolverineLeg(playerMat,  0.148f, 0.62f, boss.rightLegPitch, mirrorX = true)

        // 3. Golden-yellow trapezoidal torso with navy stripes, tiger slashes & red/black X-belt
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWolverineBody)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)

        // 4. Unmasked peach cylindrical head (+Z front) + sculpted jet-black winged Wolverine hairpiece
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWolverineMask)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + boss.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.04f, 0.04f, 0.06f)
        GLES20.glUniform1f(wSpecStr, 0.94f)
        GLES20.glUniform1f(wSpecPow, 56f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.03f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 1.07f, 1.07f, 1.07f)
        uploadWorldAndDraw(wolvHairMesh)

        // 5. Bare peach bent arms + metallic navy-blue C-hands + triple curved silver adamantium claws
        drawWolverineArm(playerMat, -0.285f, 1.22f, boss.leftArmPitch, -boss.leftArmRoll, side = -1f)
        drawWolverineArm(playerMat,  0.285f, 1.22f, boss.rightArmPitch, -boss.rightArmRoll, side = 1f)

        // Restore defaults for subsequent draws
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    private fun drawWolverineLeg(root: FloatArray, ox: Float, oy: Float, pitchDeg: Float, mirrorX: Boolean) {
        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, 0f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)

        // Rounded golden-yellow hip dome
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWolverineYellow)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.01f, 0.01f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.126f, 0.140f, 0.138f)
        uploadWorldAndDraw(sphereLo)

        // Textured leg atlas (outer diagonal navy triangle + recessed rear circular sockets)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWolverineLegAtlas)
        if (mirrorX) {
            GLES20.glFrontFace(GLES20.GL_CW)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, -1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
            GLES20.glFrontFace(GLES20.GL_CCW)
        } else {
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
    }

    private fun drawWolverineArm(
        root: FloatArray,
        ox: Float,
        oy: Float,
        pitchDeg: Float,
        rollDeg: Float,
        side: Float
    ) {
        // Bare glossy peach/skin-tone arms matching reference screenshots
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.93f, 0.76f, 0.66f)
        GLES20.glUniform1f(wSpecStr, 0.78f)
        GLES20.glUniform1f(wSpecPow, 38f)

        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, 0f)
        Matrix.rotateM(torsoMat, 0, rollDeg, 0f, 0f, 1f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)

        // Shoulder joint
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.095f, 0.095f, 0.095f)
        uploadWorldAndDraw(sphereLo)

        // Upper arm
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.13f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.175f, 0.26f, 0.175f)
        uploadWorldAndDraw(limbMesh)

        // Elbow hinge ball
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.084f, 0.084f, 0.084f)
        uploadWorldAndDraw(sphereLo)

        // Bent forearm
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
        Matrix.rotateM(tempMat, 0, -38f, 1f, 0f, 0f)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.12f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.165f, 0.24f, 0.165f)
        uploadWorldAndDraw(limbMesh)

        // Glossy metallic navy-blue glove cuff, wrist pin & C-shaped hand
        GLES20.glUniform3f(wColor, 0.06f, 0.20f, 0.44f)
        GLES20.glUniform1f(wSpecStr, 0.96f)
        GLES20.glUniform1f(wSpecPow, 64f)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.26f, 0.01f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.105f, 0.10f, 0.105f)
        uploadWorldAndDraw(limbMesh)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.335f, 0.045f)
        Matrix.rotateM(torsoMat, 0, -18f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.12f, 1.12f, 1.12f)
        uploadWorldAndDraw(figHandMesh)

        // Metallic silver knuckle bridge + 3 chunky curved adamantium claws fanning cleanly outward!
        GLES20.glUniform3f(wColor, 0.78f, 0.82f, 0.87f)
        GLES20.glUniform1f(wSpecStr, 1.0f)
        GLES20.glUniform1f(wSpecPow, 72f)

        Matrix.translateM(torsoMat, 0, tempMat, 0, side * 0.062f, -0.31f, 0.095f)
        Matrix.rotateM(torsoMat, 0, -16f, 1f, 0f, 0f)
        // Outer silver collar bar uniting the 3 blades over the knuckles
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.045f, 0.08f, 0.18f)
        uploadWorldAndDraw(boxMesh)

        for (i in -1..1) {
            Matrix.translateM(modelMat, 0, torsoMat, 0, side * (0.018f + (i + 1) * 0.014f), 0.025f - i * 0.028f, i * 0.044f)
            Matrix.rotateM(modelMat, 0, i * 11f, 1f, 0f, 0f)
            Matrix.rotateM(modelMat, 0, side * (9f + i * 3f), 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, 0.92f, 1.04f, 1.08f)
            uploadWorldAndDraw(wolvClawMesh)
        }
    }

    /**
     * Glossy toy-brick minifigure Deadpool renderer matching the 4-angle reference:
     * Crimson front/back torso atlas (tactical side straps, pouch belt & Deadpool buckle),
     * matte-black bent arms with crimson C-hands, crimson legs with outer black wedges & silver pouch straps,
     * teardrop black/white masked head, and iconic giant crossed black katanas strapped to his back!
     */
    private fun drawDeadpoolMinifig(boss: BossFighter) {
        val flash = boss.hitFlash
        val tele = if (boss.telegraphTimer > 0f) 0.45f else 0f
        val stunned = if (boss.stunTimer > 0f) 0.28f else 0f
        val sqY = boss.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.86f)
        GLES20.glUniform1f(wSpecPow, 46f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(
            wEmissive,
            flash * 0.95f + tele * 1.0f + stunned * 0.65f,
            flash * 0.25f + tele * 0.45f + stunned * 0.72f,
            flash * 0.12f + stunned * 0.82f
        )

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, boss.x, boss.y, boss.z)
        Matrix.rotateM(playerMat, 0, boss.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.04f * sqXZ, 1.05f * sqY, 1.04f * sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, boss.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, boss.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // 1. Flat glossy crimson pelvis / waist block & center hip divider
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDeadpoolRed)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.56f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.044f, 0.20f, 0.23f)
        uploadWorldAndDraw(boxMesh)

        // 2. Crimson legs (outer black thigh wedge + silver thigh pouch strap mirrored cleanly on right leg!)
        drawDeadpoolLeg(playerMat, -0.148f, 0.62f, boss.leftLegPitch, mirrorX = false)
        drawDeadpoolLeg(playerMat,  0.148f, 0.62f, boss.rightLegPitch, mirrorX = true)

        // 3. Trapezoidal crimson/black tactical torso
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDeadpoolBody)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)

        // 4. Cylindrical crimson masked head with teardrop black patches & slanted white eyes
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDeadpoolMask)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + boss.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        // 5. Giant iconic crossed matte-black katanas strapped across his back (hand-to-hand only!)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.09f, 0.09f, 0.11f)
        GLES20.glUniform1f(wSpecStr, 0.48f)
        GLES20.glUniform1f(wSpecPow, 24f)
        for (i in 0..1) {
            val s = if (i == 0) 1f else -1f
            Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.02f, -0.20f - i * 0.032f)
            Matrix.rotateM(torsoMat, 0, s * 40f, 0f, 0f, 1f)
            // Long flat black sheath extending past hip
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.02f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.085f, 1.24f, 0.042f)
            uploadWorldAndDraw(boxMesh)
            // Wide flat crossguard (tsuba) at shoulder height
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.56f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.19f, 0.055f, 0.075f)
            uploadWorldAndDraw(boxMesh)
            // Ribbed katana hilt poking up behind head
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.78f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.070f, 0.40f, 0.052f)
            uploadWorldAndDraw(boxMesh)
            for (g in -1..1) {
                Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.76f + g * 0.095f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.088f, 0.032f, 0.068f)
                uploadWorldAndDraw(boxMesh)
            }
        }

        // 6. Matte-black bent arms with glossy crimson-red wrist pins & C-shaped gripping hands
        drawDeadpoolArm(playerMat, -0.285f, 1.22f, boss.leftArmPitch, -boss.leftArmRoll)
        drawDeadpoolArm(playerMat,  0.285f, 1.22f, boss.rightArmPitch, -boss.rightArmRoll)

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    private fun drawDeadpoolLeg(root: FloatArray, ox: Float, oy: Float, pitchDeg: Float, mirrorX: Boolean) {
        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, 0f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDeadpoolRed)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.01f, 0.01f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.126f, 0.140f, 0.138f)
        uploadWorldAndDraw(sphereLo)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDeadpoolLegAtlas)
        if (mirrorX) {
            GLES20.glFrontFace(GLES20.GL_CW)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, -1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
            GLES20.glFrontFace(GLES20.GL_CCW)
        } else {
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
    }

    private fun drawDeadpoolArm(
        root: FloatArray,
        ox: Float,
        oy: Float,
        pitchDeg: Float,
        rollDeg: Float
    ) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.11f, 0.11f, 0.13f)
        GLES20.glUniform1f(wSpecStr, 0.65f)
        GLES20.glUniform1f(wSpecPow, 32f)

        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, 0f)
        Matrix.rotateM(torsoMat, 0, rollDeg, 0f, 0f, 1f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)

        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.095f, 0.095f, 0.095f)
        uploadWorldAndDraw(sphereLo)

        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.13f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.175f, 0.26f, 0.175f)
        uploadWorldAndDraw(limbMesh)

        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.084f, 0.084f, 0.084f)
        uploadWorldAndDraw(sphereLo)

        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
        Matrix.rotateM(tempMat, 0, -38f, 1f, 0f, 0f)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.12f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.165f, 0.24f, 0.165f)
        uploadWorldAndDraw(limbMesh)

        // Glossy crimson-red wrist pin & C-shaped gripping hand
        GLES20.glUniform3f(wColor, 0.74f, 0.09f, 0.12f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 48f)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.26f, 0.01f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.085f, 0.08f, 0.085f)
        uploadWorldAndDraw(limbMesh)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.335f, 0.045f)
        Matrix.rotateM(torsoMat, 0, -18f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.12f, 1.12f, 1.12f)
        uploadWorldAndDraw(figHandMesh)
    }

    /**
     * Glossy toy-brick minifigure Magneto hovering statically near the colliding planet:
     * Matte-black armored chest plate, royal-purple waist/hips & indigo-blue C-hands,
     * crimson arms & legs, stern older face with wrinkles & sculpted swept-back silver-white hair,
     * and dramatic flared bell-shaped crimson cape with gentle magnetic billow.
     */
    private fun drawMagnetoMinifig(mx: Float, my: Float, mz: Float, yawDeg: Float) {
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.84f)
        GLES20.glUniform1f(wSpecPow, 44f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, 0.14f, 0.02f, 0.18f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, mx, my, mz)
        Matrix.rotateM(playerMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.48f, 1.48f, 1.48f) // imposing hovering silhouette near the planet!

        // 1. Royal purple waist/pelvis block & center crotch divider wedge
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texMagnetoPurple)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.56f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.068f, 0.20f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        // 2. Crimson-red articulated minifigure legs (slightly floating stride!)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texMagnetoRed)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, s * 4f + sin(engine.timeSeconds * 1.4f) * 3f, 1f, 0f, 0f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.01f, 0.01f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.126f, 0.140f, 0.138f)
            uploadWorldAndDraw(sphereLo)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }

        // 3. Matte-charcoal front armored torso / crimson back
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texMagnetoTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)

        // 4. Unmasked stern older peach head + sculpted swept-back silver-white hairpiece
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texMagnetoFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.86f, 0.88f, 0.92f)
        GLES20.glUniform1f(wSpecStr, 0.78f)
        GLES20.glUniform1f(wSpecPow, 40f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.025f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 1.07f, 1.08f, 1.07f)
        uploadWorldAndDraw(magHairMesh)

        // 5. Sweeping wide flared crimson-red fabric cape billowing gently in the incursion wind!
        GLES20.glUniform3f(wColor, 0.70f, 0.09f, 0.14f)
        GLES20.glUniform1f(wSpecStr, 0.36f)
        GLES20.glUniform1f(wSpecPow, 18f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.32f, 0f)
        Matrix.rotateM(torsoMat, 0, 6f + sin(engine.timeSeconds * 1.9f) * 4.5f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.04f, 1.0f, 1.04f)
        uploadWorldAndDraw(magCapeMesh)

        // 6. Crimson bent arms poised with magnetic authority + royal indigo-blue C-shaped hands
        val armFloat = sin(engine.timeSeconds * 1.8f) * 5f
        for (s in floatArrayOf(-1f, 1f)) {
            GLES20.glUniform3f(wColor, 0.74f, 0.10f, 0.14f)
            GLES20.glUniform1f(wSpecStr, 0.86f)
            GLES20.glUniform1f(wSpecPow, 46f)
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.285f, 1.22f, 0f)
            Matrix.rotateM(torsoMat, 0, s * 22f, 0f, 0f, 1f)
            Matrix.rotateM(torsoMat, 0, -24f + s * armFloat, 1f, 0f, 0f)

            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.095f, 0.095f, 0.095f)
            uploadWorldAndDraw(sphereLo)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.13f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.175f, 0.26f, 0.175f)
            uploadWorldAndDraw(limbMesh)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.084f, 0.084f, 0.084f)
            uploadWorldAndDraw(sphereLo)

            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
            Matrix.rotateM(tempMat, 0, -38f, 1f, 0f, 0f)
            Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.12f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.165f, 0.24f, 0.165f)
            uploadWorldAndDraw(limbMesh)

            // Royal blue-indigo C-shaped glove hand matching Screenshot_20261220-133230
            GLES20.glUniform3f(wColor, 0.20f, 0.26f, 0.68f)
            GLES20.glUniform1f(wSpecStr, 0.90f)
            GLES20.glUniform1f(wSpecPow, 50f)
            Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.26f, 0.01f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.085f, 0.08f, 0.085f)
            uploadWorldAndDraw(limbMesh)
            Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.335f, 0.045f)
            Matrix.rotateM(torsoMat, 0, -18f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.12f, 1.12f, 1.12f)
            uploadWorldAndDraw(figHandMesh)
        }

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /**
     * Glossy toy-brick minifigure Spider-Man renderer matching the 4-angle reference:
     * Trapezoidal front/back atlas torso, cylindrical webbed head with top stud,
     * dark navy waist + rounded hips + L-shaped legs with rear sockets,
     * and bent webbed arms with navy wrist cuffs & crimson-magenta C-shaped gripping hands.
     */
    private fun drawSpiderMan(pose: PlayerRenderPose) {
        val flash = pose.hitFlash
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, flash * 0.9f, flash * 0.12f, flash * 0.12f)

        // Anchor squash-and-stretch cleanly at feet (y = 0) and pivot flips/leans around waist/torso center
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // 1. Flat dark navy pelvis / waist block & center hip divider
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderBlue)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.56f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.044f, 0.20f, 0.23f)
        uploadWorldAndDraw(boxMesh)

        // 2. Articulated L-shaped legs with rounded dark-navy hip joints & back sockets
        drawMinifigLeg(playerMat, -0.148f, 0.62f, pose.leftLegPitch)
        drawMinifigLeg(playerMat,  0.148f, 0.62f, pose.rightLegPitch)

        // 3. Trapezoidal torso (front crimson webbed V + black spider; back navy + big red spider)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderRed)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)

        // 4. Cylindrical webbed head with chamfered edges, neck ring & top stud (+Z directly forward!)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderMask)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.rotateM(torsoMat, 0, pose.headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(torsoMat, 0, pose.headPitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        // 5. Bent webbed arms with wrist cuffs & glossy crimson-magenta C-shaped gripping hands
        drawMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll)
        drawMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll)
    }

    private fun drawMinifigLeg(root: FloatArray, ox: Float, oy: Float, pitchDeg: Float) {
        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, 0f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)

        // Rounded navy hip dome so the side profile matches the smooth curved minifigure leg top
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderBlue)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.01f, 0.01f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.126f, 0.140f, 0.138f)
        uploadWorldAndDraw(sphereLo)

        // Textured leg atlas (front thigh/knee trim/boot + back circular sockets & heel cavities)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderLegAtlas)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figLegMesh)
    }

    private fun drawMinifigArm(
        root: FloatArray,
        ox: Float,
        oy: Float,
        pitchDeg: Float,
        rollDeg: Float
    ) {
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderArm)

        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, 0f)
        Matrix.rotateM(torsoMat, 0, rollDeg, 0f, 0f, 1f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)

        // Rounded shoulder joint
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.095f, 0.095f, 0.095f)
        uploadWorldAndDraw(sphereLo)

        // Upper arm (webbed crimson sleeve)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.13f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.175f, 0.26f, 0.175f)
        uploadWorldAndDraw(limbMesh)

        // Elbow hinge ball
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.084f, 0.084f, 0.084f)
        uploadWorldAndDraw(sphereLo)

        // Forward-bent forearm with dark navy/black wrist cuff & red trim stripe
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
        Matrix.rotateM(tempMat, 0, -38f, 1f, 0f, 0f)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.12f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.165f, 0.24f, 0.165f)
        uploadWorldAndDraw(limbMesh)

        // Glossy crimson-magenta wrist pin & iconic C-shaped gripping claw opening forward
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.88f, 0.05f, 0.30f)
        GLES20.glUniform1f(wSpecStr, 0.96f)
        GLES20.glUniform1f(wSpecPow, 58f)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.26f, 0.01f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.085f, 0.08f, 0.085f)
        uploadWorldAndDraw(limbMesh)

        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.335f, 0.045f)
        Matrix.rotateM(torsoMat, 0, -18f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.12f, 1.12f, 1.12f)
        uploadWorldAndDraw(figHandMesh)

        // Restore defaults for subsequent textured calls
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    private fun drawTransparentEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()

        // 1. Soft dark ground shadow under Spider-Man & active boss
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawShadow(engine.pose.x, engine.pose.shadowY, engine.pose.z, 2.2f * engine.pose.shadowScale, 0.56f * engine.pose.shadowScale)
        val shownBoss = if (engine.phase == GamePhase.MENU) engine.wolverine else engine.activeBoss()
        if (shownBoss != null) {
            drawShadow(shownBoss.x, 0.04f, shownBoss.z, 2.4f, 0.55f)
        }

        // 2. Active Web-Swing strand & Web-Zip lines
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        if (engine.pose.isSwinging) {
            drawWebLine(
                engine.pose.x, engine.pose.y + 1.55f, engine.pose.z,
                engine.pose.swingAnchorX, engine.pose.swingAnchorY, engine.pose.swingAnchorZ,
                0.085f, 0.96f, 0.98f, 1.0f, 0.94f
            )
            drawBillboard(engine.pose.swingAnchorX, engine.pose.swingAnchorY, engine.pose.swingAnchorZ, 1.4f, 0.9f, 0.96f, 1f, 0.65f, 1f)
        } else if (engine.pose.zipWebActive) {
            drawWebLine(
                engine.pose.x, engine.pose.y + 1.32f, engine.pose.z,
                engine.pose.zipTargetX, engine.pose.zipTargetY, engine.pose.zipTargetZ,
                0.11f, 0.92f, 0.98f, 1.0f, 0.85f
            )
        } else if (engine.pose.previewAnchorValid && (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.FREE_ROAM)) {
            drawBillboard(engine.pose.previewAnchorX, engine.pose.previewAnchorY, engine.pose.previewAnchorZ, 2.3f, 0.92f, 0.96f, 1.0f, 0.42f, 2f)
        }

        // 3. Boss attack telegraph / web-stun glow ring
        if (shownBoss != null && (shownBoss.telegraphTimer > 0f || shownBoss.stunTimer > 0f)) {
            val isStun = shownBoss.stunTimer > 0f
            drawBillboard(
                shownBoss.x, shownBoss.y + 1.3f, shownBoss.z,
                if (isStun) 3.4f else 4.2f,
                if (isStun) 0.92f else 1.0f,
                if (isStun) 0.96f else 0.72f,
                if (isStun) 1.0f else 0.16f,
                0.55f, 2f
            )
        }

        // 3b. Hexagonal Bomb proximity sensor ring + Magneto violet magnetic field & tether
        drawBillboard(WorldLayout.MAGNETO_X, WorldLayout.MAGNETO_Y + 0.4f, WorldLayout.MAGNETO_Z, 9.5f, 0.65f, 0.18f, 0.92f, 0.26f, 1f)
        if (engine.bombPhaseActive || engine.phase == GamePhase.BOMB_CUTSCENE || engine.phase == GamePhase.VICTORY) {
            val bProx = engine.bombSensorProximity
            val bPulse = 0.82f + 0.18f * sin(engine.timeSeconds * (4.0f + bProx * 12f))
            drawBillboard(
                engine.bombX, engine.bombY, engine.bombZ,
                14f * bPulse, 1.0f, 0.24f, 0.18f,
                0.48f + bProx * 0.42f, 2f
            )
            // Soft outer proximity sensor aura so players clearly read the detection zone
            drawBillboard(
                engine.bombX, engine.bombY, engine.bombZ,
                WorldLayout.BOMB_SENSOR_RADIUS * 2.1f, 1.0f, 0.18f, 0.14f,
                0.14f + bProx * 0.25f, 1f
            )
            // Faint violet magnetic tractor line pulling the bomb slowly up toward Magneto
            drawWebLine(
                engine.bombX, engine.bombY + 1.2f, engine.bombZ,
                WorldLayout.MAGNETO_X, WorldLayout.MAGNETO_Y - 0.5f, WorldLayout.MAGNETO_Z,
                0.16f, 0.72f, 0.22f, 0.96f, 0.36f
            )
        }

        // 4. Active Hero Power Auras & Particles (sparks, flames, dust, heal ticks, embers)
        drawHeroPowerEffects()
        drawActiveParticles()

        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawShadow(x: Float, y: Float, z: Float, scale: Float, alpha: Float) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, y, z)
        Matrix.scaleM(modelMat, 0, scale, 1f, scale)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(gMVP, 1, false, mvpMat, 0)
        GLES20.glUniform4f(gColor, 0.02f, 0.02f, 0.05f, alpha)
        GLES20.glUniform1f(gMode, 1f)
        groundMesh.drawPosUv(gAPos, gAUv)
    }

    private fun drawWebLine(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        thickness: Float, r: Float, g: Float, b: Float, a: Float
    ) {
        val dx = x2 - x1; val dy = y2 - y1; val dz = z2 - z1
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        val mx = (x1 + x2) * 0.5f
        val my = (y1 + y2) * 0.5f
        val mz = (z1 + z2) * 0.5f

        val yaw = atan2(dx, dz) * Math3D.RAD_TO_DEG
        val horiz = sqrt(dx * dx + dz * dz)
        val pitch = atan2(horiz, dy) * Math3D.RAD_TO_DEG

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, mx, my, mz)
        Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, pitch, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, thickness, len, thickness)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)

        GLES20.glUniformMatrix4fv(gMVP, 1, false, mvpMat, 0)
        GLES20.glUniform4f(gColor, r, g, b, a)
        GLES20.glUniform1f(gMode, 0f)
        limbMesh.drawPosUv(gAPos, gAUv)
    }

    private fun drawBillboard(
        x: Float, y: Float, z: Float,
        size: Float, r: Float, g: Float, b: Float, a: Float, mode: Float
    ) {
        // Align billboard to camera using transposed upper 3x3 of viewMat
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, y, z)
        modelMat[0] = viewMat[0] * size; modelMat[1] = viewMat[4] * size; modelMat[2] = viewMat[8] * size
        modelMat[4] = viewMat[1] * size; modelMat[5] = viewMat[5] * size; modelMat[6] = viewMat[9] * size
        modelMat[8] = viewMat[2] * size; modelMat[9] = viewMat[6] * size; modelMat[10] = viewMat[10] * size
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)

        GLES20.glUniformMatrix4fv(gMVP, 1, false, mvpMat, 0)
        GLES20.glUniform4f(gColor, r, g, b, a)
        GLES20.glUniform1f(gMode, mode)
        billMesh.drawPosUv(gAPos, gAUv)
    }

    private fun uploadWorldAndDraw(mesh: GlMesh) {
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(wMVP, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(wModel, 1, false, modelMat, 0)
        mesh.drawLit(wAPos, wANorm, wAUv)
    }

    /** Playable Deadpool minifigure renderer (reusing Deadpool textures, crossed katanas & limbs) for Tierra-828 test mode! */
    private fun drawPlayerDeadpool(pose: PlayerRenderPose) {
        val flash = pose.hitFlash
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.86f)
        GLES20.glUniform1f(wSpecPow, 46f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, flash * 0.9f, flash * 0.12f, flash * 0.12f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.04f * sqXZ, 1.05f * sqY, 1.04f * sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDeadpoolRed)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.56f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.044f, 0.20f, 0.23f)
        uploadWorldAndDraw(boxMesh)

        drawDeadpoolLeg(playerMat, -0.148f, 0.62f, pose.leftLegPitch, mirrorX = false)
        drawDeadpoolLeg(playerMat,  0.148f, 0.62f, pose.rightLegPitch, mirrorX = true)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDeadpoolBody)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDeadpoolMask)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.rotateM(torsoMat, 0, pose.headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(torsoMat, 0, pose.headPitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.09f, 0.09f, 0.11f)
        GLES20.glUniform1f(wSpecStr, 0.48f)
        GLES20.glUniform1f(wSpecPow, 24f)
        for (i in 0..1) {
            val s = if (i == 0) 1f else -1f
            Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.02f, -0.20f - i * 0.032f)
            Matrix.rotateM(torsoMat, 0, s * 40f, 0f, 0f, 1f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.02f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.085f, 1.24f, 0.042f)
            uploadWorldAndDraw(boxMesh)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.56f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.19f, 0.055f, 0.075f)
            uploadWorldAndDraw(boxMesh)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.78f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.070f, 0.40f, 0.052f)
            uploadWorldAndDraw(boxMesh)
        }

        drawDeadpoolArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll)
        drawDeadpoolArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /**
     * Bright sunlit retro-futuristic Tierra-828 ("Tierra Fantástica") exterior:
     * Clean avenues, optimistic mid-century skyline, iconic curved Baxter Building (Image 2),
     * glowing ground entrance portal, planters, globe lamps, street cars, flying cars & Deadpool!
     */
    private fun drawEarth828World() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.48f, 0.68f, 0.55f)
        GLES20.glUniform3f(wSunColor, 1.05f, 0.98f, 0.88f)
        GLES20.glUniform3f(wRimColor, 0.36f, 0.84f, 0.96f)
        GLES20.glUniform3f(wSkyAmb, 0.46f, 0.58f, 0.68f)
        GLES20.glUniform3f(wGroundAmb, 0.32f, 0.36f, 0.40f)
        GLES20.glUniform3f(wFogColor, 0.76f, 0.89f, 0.94f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.0022f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 1. Clean travertine city base plaza (NO mismatched repeating street tile!)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.72f, 0.79f, 0.82f)
        GLES20.glUniform1f(wSpecStr, 0.10f)
        GLES20.glUniform1f(wSpecPow, 12f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, 290f, 1f, 290f)
        uploadWorldAndDraw(groundMesh)

        // 1b. Explicit connected retro-futuristic avenues, dashed centerlines, crosswalks & curbed sidewalks!
        drawConnectedRoadNetwork(
            roads = Earth828Layout.roads,
            crosswalks = Earth828Layout.crosswalks,
            sidewalks = Earth828Layout.sidewalkPads,
            asphaltR = 0.24f, asphaltG = 0.29f, asphaltB = 0.34f,
            lineR = 0.90f, lineG = 0.94f, lineB = 0.96f,
            sidewalkR = 0.82f, sidewalkG = 0.88f, sidewalkB = 0.90f,
            curbR = 0.56f, curbG = 0.72f, curbB = 0.78f
        )

        // 2. Retro-futuristic mid-century city skyscrapers with crisp rooftop AC units & sky crowns!
        GLES20.glUniform1f(wSpecStr, 0.44f)
        GLES20.glUniform1f(wSpecPow, 34f)
        for ((idx, b) in Earth828Layout.buildings.withIndex()) {
            if (b.x == Earth828Layout.BAXTER_X && b.z == Earth828Layout.BAXTER_Z && b.height > 100f) continue
            val tex = if (b.style == 3) texE828Teal else texE828Cream
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, (b.width / 12f).coerceAtLeast(1f), (b.height / 16f).coerceAtLeast(1f))
            GLES20.glUniform3f(wColor, b.tintR, b.tintG, b.tintB)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, b.x, b.height * 0.5f, b.z)
            Matrix.scaleM(modelMat, 0, b.width, b.height, b.depth)
            uploadWorldAndDraw(boxMesh)

            // Crisp architectural cornice lip around building top
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.88f, 0.93f, 0.96f)
            drawRoomBox(b.x, b.height + 0.35f, b.z, b.width + 0.8f, 0.7f, b.depth + 0.8f)

            if (b.hasUpperTier) {
                GLES20.glUniform1f(wUseTex, 1f)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
                GLES20.glUniform2f(wUvScale, 1.6f, 1.2f)
                GLES20.glUniform3f(wColor, b.tintR, b.tintG, b.tintB)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, b.x, b.height + b.upperHeight * 0.5f, b.z)
                Matrix.scaleM(modelMat, 0, b.width * b.upperWidthFactor, b.upperHeight, b.depth * b.upperDepthFactor)
                uploadWorldAndDraw(boxMesh)
            } else if (idx % 2 == 0) {
                // Rooftop mechanical housing / helipad accent
                GLES20.glUniform1f(wUseTex, 0f)
                GLES20.glUniform3f(wColor, 0.64f, 0.72f, 0.78f)
                drawRoomBox(b.x - b.width * 0.16f, b.height + 1.5f, b.z, 3.8f, 2.2f, 3.4f)
            }
            if (b.hasAntenna) {
                GLES20.glUniform1f(wUseTex, 0f)
                GLES20.glUniform3f(wColor, 0.80f, 0.86f, 0.90f)
                val antY = b.height + (if (b.hasUpperTier) b.upperHeight else 0f) + 6f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, b.x, antY, b.z)
                Matrix.scaleM(modelMat, 0, 0.40f, 12f, 0.40f)
                uploadWorldAndDraw(limbMesh)
            }
        }

        // 2b. Defined grand boulevard sidewalks split cleanly around the central street (z=-4) so avenues connect!
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.86f, 0.89f, 0.92f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // North fountain plaza (z = -33..-11.5) & South spawn promenade (z = +3.5..+41)
        drawRoomBox(0f, 0.08f, -22.2f, 26f, 0.16f, 21.5f)
        drawRoomBox(0f, 0.08f,  22.2f, 26f, 0.16f, 37.5f)
        // Golden brass inlay stripes framing both promenade segments
        GLES20.glUniform3f(wColor, 0.84f, 0.70f, 0.34f)
        drawRoomBox(-12.6f, 0.10f, -22.2f, 0.45f, 0.14f, 21.5f)
        drawRoomBox( 12.6f, 0.10f, -22.2f, 0.45f, 0.14f, 21.5f)
        drawRoomBox(-12.6f, 0.10f,  22.2f, 0.45f, 0.14f, 37.5f)
        drawRoomBox( 12.6f, 0.10f,  22.2f, 0.45f, 0.14f, 37.5f)
        // Pedestrian crosswalk across z = -4 connecting both halves of the Baxter promenade
        GLES20.glUniform3f(wColor, 0.92f, 0.96f, 0.98f)
        for (cx in -9..9 step 3) {
            drawRoomBox(cx.toFloat(), 0.048f, -4f, 1.3f, 0.02f, 12.5f)
        }
        // Iconic circular retro fountain centered at z = -18 in front of Baxter Building
        GLES20.glUniform3f(wColor, 0.88f, 0.92f, 0.95f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 0.50f, -18f)
        Matrix.scaleM(modelMat, 0, 9.2f, 0.92f, 9.2f)
        uploadWorldAndDraw(limbMesh)
        val wPulse = 0.82f + 0.18f * sin(engine.timeSeconds * 3.0f)
        GLES20.glUniform3f(wColor, 0.16f, 0.78f, 0.96f)
        GLES20.glUniform3f(wEmissive, 0.08f * wPulse, 0.34f * wPulse, 0.52f * wPulse)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 0.92f, -18f)
        Matrix.scaleM(modelMat, 0, 7.8f, 0.14f, 7.8f)
        uploadWorldAndDraw(limbMesh)
        // Sculpted chrome mid-century spire in fountain center
        GLES20.glUniform3f(wColor, 0.82f, 0.90f, 0.96f)
        GLES20.glUniform3f(wEmissive, 0.06f, 0.14f, 0.20f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 2.8f, -18f)
        Matrix.scaleM(modelMat, 0, 1.4f, 4.2f, 1.4f)
        uploadWorldAndDraw(coneMesh)

        // 3. ICONIC BAXTER BUILDING (Hyperbolic curved silhouette + open sky deck + twin silver fins + circular "4" emblem!)
        drawBaxterTowerExterior()

        // 4. Boulevard planters with lush mid-century foliage, decorative trees & globe street lamps
        GLES20.glUniform1f(wUseTex, 0f)
        for (pr in Earth828Layout.planters) {
            GLES20.glUniform3f(wColor, pr.r, pr.g, pr.b)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pr.x, pr.y, pr.z)
            Matrix.scaleM(modelMat, 0, pr.sx, pr.sy, pr.sz)
            uploadWorldAndDraw(boxMesh)
            // Tree trunk + double-layered lush mid-century canopy
            GLES20.glUniform3f(wColor, 0.36f, 0.24f, 0.16f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pr.x, pr.y + 1.15f, pr.z)
            Matrix.scaleM(modelMat, 0, 0.38f, 1.8f, 0.38f)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 0.16f, 0.58f, 0.34f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pr.x, pr.y + 2.35f, pr.z)
            Matrix.scaleM(modelMat, 0, 1.55f, 1.25f, 1.55f)
            uploadWorldAndDraw(sphereLo)
            GLES20.glUniform3f(wColor, 0.22f, 0.68f, 0.40f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pr.x + 0.5f, pr.y + 3.0f, pr.z - 0.3f)
            Matrix.scaleM(modelMat, 0, 1.0f, 0.85f, 1.0f)
            uploadWorldAndDraw(sphereLo)
        }
        for (lm in Earth828Layout.lamps) {
            GLES20.glUniform3f(wColor, 0.78f, 0.84f, 0.88f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, lm.x, lm.y, lm.z)
            Matrix.scaleM(modelMat, 0, lm.sx, lm.sy, lm.sz)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 1.0f, 0.96f, 0.82f)
            GLES20.glUniform3f(wEmissive, 0.48f, 0.44f, 0.30f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, lm.x, lm.y * 2f + 0.25f, lm.z)
            Matrix.scaleM(modelMat, 0, 0.52f, 0.52f, 0.52f)
            uploadWorldAndDraw(sphereLo)
        }

        // 5. Sleek retro-futuristic street cars AND flying cars hovering across aerial lanes!
        drawTrafficCars()

        // 5b. Parked drivable Fantasticar outside the Baxter Building + Rocket Launch Pad in Free Roam!
        if (!engine.isFlyingFantasticar) {
            drawFantasticar(engine.parkedFantasticarX, 1.0f, engine.parkedFantasticarZ, yawDeg = 152f, flying = false)
        }
        if (engine.phase == GamePhase.FREE_ROAM) {
            SpaceLayout.rocketPads[GameZone.EARTH_828_CITY]?.let { pad ->
                drawRocketPad(pad.x, pad.z, showRocket = !engine.rocketLaunching)
            }
        }

        // 6. Launching Rocket, soaring Fantasticar (with Reed & Sue seated!), OR selected playable minifigure
        when {
            engine.rocketLaunching -> {
                drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
            }
            engine.isFlyingFantasticar -> {
                drawFantasticar(engine.playerX, engine.playerY, engine.playerZ, engine.playerYaw, flying = true)
            }
            else -> {
                drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
            }
        }
        drawActiveProjectiles()
    }

    /** Renders the iconic Baxter Building guided strictly by Image 2 (images_976f887c.jpeg) */
    private fun drawBaxterTowerExterior() {
        val bx = Earth828Layout.BAXTER_X
        val bz = Earth828Layout.BAXTER_Z
        val h = Earth828Layout.BAXTER_HEIGHT

        // Ground-level lobby entrance canopy & glowing teal portal doorframe at the bottom center!
        val doorZ = bz + Earth828Layout.BAXTER_PODIUM_D * 0.5f
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.86f, 0.92f, 0.96f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // Sleek cantilevered awning canopy above entrance
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, bx, Earth828Layout.BAXTER_DOOR_H + 0.6f, doorZ + 2.2f)
        Matrix.scaleM(modelMat, 0, 15.2f, 0.85f, 5.2f)
        uploadWorldAndDraw(boxMesh)
        // Glowing retro turquoise glass entrance doorway portal
        val pulse = 0.78f + 0.22f * sin(engine.timeSeconds * 2.6f)
        GLES20.glUniform3f(wColor, 0.14f, 0.82f, 0.96f)
        GLES20.glUniform3f(wEmissive, 0.12f * pulse, 0.58f * pulse, 0.86f * pulse)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, bx, Earth828Layout.BAXTER_DOOR_H * 0.5f, doorZ - 3.6f)
        Matrix.scaleM(modelMat, 0, Earth828Layout.BAXTER_DOOR_HALF_W * 1.9f, Earth828Layout.BAXTER_DOOR_H, 0.6f)
        uploadWorldAndDraw(boxMesh)
        // Warm brass side pillars framing the entrance arch
        GLES20.glUniform3f(wColor, 0.78f, 0.64f, 0.36f)
        GLES20.glUniform3f(wEmissive, 0.10f, 0.08f, 0.02f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx + s * (Earth828Layout.BAXTER_DOOR_HALF_W + 0.45f), Earth828Layout.BAXTER_DOOR_H * 0.5f, doorZ + 0.2f)
            Matrix.scaleM(modelMat, 0, 0.9f, Earth828Layout.BAXTER_DOOR_H, 1.4f)
            uploadWorldAndDraw(boxMesh)
        }

        // Concave hyperbolic cerulean-blue glass shaft (lower shaft + upper crown leaving real sky-deck gap!)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBaxterFacade)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1.6f, 3.2f)
        GLES20.glUniform3f(wColor, 0.94f, 0.98f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.02f, 0.06f, 0.10f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 52f)

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, bx, 0f, bz)
        Matrix.scaleM(modelMat, 0, h, h, h)
        uploadWorldAndDraw(baxterLowerMesh)
        uploadWorldAndDraw(baxterUpperMesh)

        // 3 dark arched sky-deck bridge supports right above the open horizontal gap (Image 2!)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.18f, 0.24f, 0.28f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, bx, h * 0.65f, bz)
        Matrix.scaleM(modelMat, 0, 21f, 0.8f, 9.5f)
        uploadWorldAndDraw(boxMesh)
        for (px in floatArrayOf(-8.2f, 0f, 8.2f)) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx + px, h * 0.65f, bz)
            Matrix.scaleM(modelMat, 0, 1.6f, 7.6f, 10.6f)
            uploadWorldAndDraw(boxMesh)
        }

        // Twin gleaming metallic silver-gray curved tapering side buttress fins flaring into crown tips!
        GLES20.glUniform3f(wColor, 0.72f, 0.78f, 0.84f)
        GLES20.glUniform1f(wSpecStr, 0.92f)
        GLES20.glUniform1f(wSpecPow, 60f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, bx, 0f, bz)
        Matrix.scaleM(modelMat, 0, h, h, h)
        uploadWorldAndDraw(baxterFinMesh)

        GLES20.glFrontFace(GLES20.GL_CW)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, bx, 0f, bz)
        Matrix.scaleM(modelMat, 0, -h, h, h)
        uploadWorldAndDraw(baxterFinMesh)
        GLES20.glFrontFace(GLES20.GL_CCW)

        // Giant raised brushed-silver circular "4" emblem centered on BOTH front (+Z) and back (-Z) upper crown!
        val logoY = h * 0.84f
        val logoR = 7.4f
        for (side in floatArrayOf(1f, -1f)) {
            val lz = bz + side * 6.5f
            GLES20.glUniform3f(wColor, 0.76f, 0.86f, 0.92f)
            GLES20.glUniform3f(wEmissive, 0.06f, 0.14f, 0.22f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx, logoY, lz)
            Matrix.scaleM(modelMat, 0, logoR, logoR, 4.8f)
            uploadWorldAndDraw(torusRingMesh)

            // Crisp sculpted "4" bars inside the ring (mirrored correctly on back face)
            val mx = if (side > 0f) 1f else -1f
            // Vertical stem
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx + mx * 1.6f, logoY + 0.0f, lz + side * 0.2f)
            Matrix.scaleM(modelMat, 0, 1.35f, 8.2f, 0.95f)
            uploadWorldAndDraw(boxMesh)
            // Horizontal crossbar
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx + mx * 0.1f, logoY - 1.3f, lz + side * 0.2f)
            Matrix.scaleM(modelMat, 0, 7.2f, 1.25f, 0.95f)
            uploadWorldAndDraw(boxMesh)
            // Diagonal left slash of the "4"
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx - mx * 0.9f, logoY + 1.1f, lz + side * 0.2f)
            Matrix.rotateM(modelMat, 0, mx * -32f, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, 1.25f, 6.2f, 0.95f)
            uploadWorldAndDraw(boxMesh)
        }
    }

    private fun drawTrafficCars(cars: List<TrafficCar> = engine.trafficCars, modernStyle: Boolean = false) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.85f)
        GLES20.glUniform1f(wSpecPow, 48f)
        for (c in cars) {
            val bob = if (c.flying) sin(engine.timeSeconds * 2.8f + c.bobPhase) * 0.28f else 0f
            val yaw = when {
                c.axisX && c.dir > 0f -> 90f
                c.axisX -> -90f
                c.dir > 0f -> 0f
                else -> 180f
            }
            // Main sleek body
            GLES20.glUniform3f(wColor, c.r, c.g, c.b)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, c.x, c.y + bob, c.z)
            Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, c.width, c.height * 0.65f, c.length)
            uploadWorldAndDraw(boxMesh)

            // Glossy curved bubble canopy cabin (dark smoked tint for modern NYC sedans/cabs)
            if (modernStyle) {
                GLES20.glUniform3f(wColor, 0.14f, 0.18f, 0.24f)
            } else {
                GLES20.glUniform3f(wColor, 0.68f, 0.88f, 0.96f)
            }
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, c.x, c.y + bob + 0.62f, c.z)
            Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, c.width * 0.78f, c.height * 0.45f, c.length * (if (modernStyle) 0.56f else 0.48f))
            uploadWorldAndDraw(boxMesh)

            if (modernStyle && !c.flying) {
                // Dark rubber wheels so street cars sit authentically on Midtown asphalt
                GLES20.glUniform3f(wColor, 0.08f, 0.08f, 0.10f)
                for (ws in floatArrayOf(-1f, 1f)) {
                    for (wf in floatArrayOf(-1.5f, 1.5f)) {
                        val wx = if (c.axisX) c.x + wf else c.x + ws * 1.15f
                        val wz = if (c.axisX) c.z + ws * 1.15f else c.z + wf
                        drawRoomBox(wx, 0.34f, wz, 0.42f, 0.66f, 0.72f)
                    }
                }
                // Warm front headlights
                val headOffX = if (c.axisX) c.dir * c.length * 0.50f else 0f
                val headOffZ = if (c.axisX) 0f else c.dir * c.length * 0.50f
                GLES20.glUniform3f(wColor, 1.0f, 0.94f, 0.76f)
                GLES20.glUniform3f(wEmissive, 0.9f, 0.8f, 0.5f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, c.x + headOffX, c.y + 0.05f, c.z + headOffZ)
                Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, c.width * 0.78f, 0.20f, 0.18f)
                uploadWorldAndDraw(boxMesh)
            }

            // Glowing rear taillight bar
            val tailOffX = if (c.axisX) -c.dir * c.length * 0.50f else 0f
            val tailOffZ = if (c.axisX) 0f else -c.dir * c.length * 0.50f
            GLES20.glUniform3f(wColor, 1.0f, 0.28f, 0.20f)
            GLES20.glUniform3f(wEmissive, 0.8f, 0.16f, 0.10f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, c.x + tailOffX, c.y + bob + 0.05f, c.z + tailOffZ)
            Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, c.width * 0.82f, 0.22f, 0.22f)
            uploadWorldAndDraw(boxMesh)
        }
    }

    /**
     * Iconic retro-futuristic mid-century Baxter Building Penthouse Interior (Image 1: images__1__1a6634e0.jpeg)!
     * Features: sunken powder-blue conversation pit, wide stepped stairs, sweeping curved teal sectional sofa
     * with terracotta/turquoise pillows, round white tulip coffee table, warm walnut-base suspended white funnel
     * fireplace, golden brushed-brass cylindrical elevator, frosted glass curtains, red retro kitchen alcove,
     * golden lattice lounge wall, green potted indoor plants & Deadpool player!
     */
    private fun drawBaxterInterior() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.20f, 0.90f, 0.40f)
        GLES20.glUniform3f(wSunColor, 0.92f, 0.88f, 0.82f)
        GLES20.glUniform3f(wRimColor, 0.96f, 0.78f, 0.54f)
        GLES20.glUniform3f(wSkyAmb, 0.62f, 0.64f, 0.68f)
        GLES20.glUniform3f(wGroundAmb, 0.40f, 0.44f, 0.48f)
        GLES20.glUniform3f(wFogColor, 0.86f, 0.84f, 0.80f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.004f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        val hw = Earth828Layout.INT_HALF_W
        val hd = Earth828Layout.INT_HALF_D
        val ch = Earth828Layout.INT_CEIL_H
        val pitW = Earth828Layout.INT_PIT_HALF_W
        val pitD = Earth828Layout.INT_PIT_HALF_D
        val uy = Earth828Layout.INT_UPPER_Y

        // 1. Sunken powder-blue carpeted conversation pit floor (y=0) + upper perimeter deck (y=uy)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCarpet)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 6f, 6f)
        GLES20.glUniform3f(wColor, 0.96f, 0.98f, 1.0f)
        GLES20.glUniform1f(wSpecStr, 0.08f)
        GLES20.glUniform1f(wSpecPow, 10f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, hw * 2.1f, 1f, hd * 2.1f)
        uploadWorldAndDraw(groundMesh)

        // Upper deck slabs around all 4 sides of the sunken conversation pit + clean wide blue stairs
        GLES20.glUniform2f(wUvScale, 4f, 2f)
        // North upper landing (elevator & kitchen & right alcove)
        drawRoomBox(0f, uy * 0.5f, -(hd + pitD) * 0.5f, hw * 2f, uy, hd - pitD)
        // South upper landing (exit doorway)
        drawRoomBox(0f, uy * 0.5f, (hd + pitD) * 0.5f, hw * 2f, uy, hd - pitD)
        // West & East upper decks
        drawRoomBox(-(hw + pitW) * 0.5f, uy * 0.5f, 0f, hw - pitW, uy, pitD * 2f)
        drawRoomBox((hw + pitW) * 0.5f, uy * 0.5f, 0f, hw - pitW, uy, pitD * 2f)
        // Wide stepped light-blue stairs climbing from pit up to elevator landing
        for (st in 0..2) {
            val sh = (st + 1) * (uy / 3f)
            drawRoomBox(-0.6f, sh * 0.5f, -pitD + 1.0f - st * 0.55f, 6.2f, sh, 0.65f)
        }

        // 2. Warm vertical-slat walnut wood ceiling ring & vaulted sweeping outer arch walls (Image 1!)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWalnut)
        GLES20.glUniform2f(wUvScale, 6f, 2f)
        GLES20.glUniform3f(wColor, 0.96f, 0.92f, 0.88f)
        GLES20.glUniform1f(wSpecStr, 0.28f)
        GLES20.glUniform1f(wSpecPow, 24f)
        // Upper walnut band walls
        drawRoomBox(0f, ch - 1.4f, -hd, hw * 2f, 2.8f, 0.7f)
        drawRoomBox(0f, ch - 1.4f, hd, hw * 2f, 2.8f, 0.7f)
        drawRoomBox(-hw, ch - 1.4f, 0f, 0.7f, 2.8f, hd * 2f)
        drawRoomBox(hw, ch - 1.4f, 0f, 0.7f, 2.8f, hd * 2f)
        // Grand sculptural walnut arch columns framing the elevator, kitchen & right alcove!
        for (ax in floatArrayOf(-11.5f, -6.2f, 6.2f, 11.5f)) {
            drawRoomBox(ax, ch * 0.5f, -pitD - 1.6f, 1.5f, ch, 1.2f)
        }
        // Soft warm off-white plaster vaulted ceiling plane
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.94f, 0.92f, 0.89f)
        GLES20.glUniform3f(wEmissive, 0.16f, 0.14f, 0.12f)
        drawRoomBox(0f, ch + 0.2f, 0f, hw * 2.1f, 0.4f, hd * 2.1f)

        // 3. Back frosted white fluted glass curtain walls flanking the golden cylindrical elevator (Image 1!)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texFrostedGlass)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 4f, 2f)
        GLES20.glUniform3f(wColor, 0.98f, 0.99f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.24f, 0.26f, 0.30f)
        drawRoomBox(0f, 3.8f, -hd, hw * 2f, 6.6f, 0.4f)
        drawRoomBox(-hw, 3.8f, 0f, 0.4f, 6.6f, hd * 2f)
        drawRoomBox(hw, 3.8f, 0f, 0.4f, 6.6f, hd * 2f)
        // South wall behind exit doorway
        drawRoomBox(0f, 3.8f, hd, hw * 2f, 6.6f, 0.4f)

        // 4. Iconic central brushed GOLD/BRASS cylindrical elevator (Image 1!)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.84f, 0.68f, 0.36f)
        GLES20.glUniform3f(wEmissive, 0.12f, 0.09f, 0.03f)
        GLES20.glUniform1f(wSpecStr, 0.92f)
        GLES20.glUniform1f(wSpecPow, 60f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, uy + 2.3f, -hd + 1.8f)
        Matrix.scaleM(modelMat, 0, 4.4f, 4.6f, 3.2f)
        uploadWorldAndDraw(limbMesh)
        // Crisp center elevator door seam
        GLES20.glUniform3f(wColor, 0.42f, 0.32f, 0.16f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(0f, uy + 2.1f, -hd + 3.45f, 0.14f, 4.2f, 0.14f)

        // 5. Left retro kitchen alcove with bright glossy RED lower cabinets & white side panel (Image 1!)
        GLES20.glUniform3f(wColor, 0.86f, 0.14f, 0.12f)
        GLES20.glUniform3f(wEmissive, 0.08f, 0.01f, 0.01f)
        drawRoomBox(-12.2f, uy + 0.65f, -8.6f, 5.4f, 1.3f, 2.2f)
        GLES20.glUniform3f(wColor, 0.96f, 0.95f, 0.93f)
        GLES20.glUniform3f(wEmissive, 0.08f, 0.07f, 0.05f)
        drawRoomBox(-12.2f, uy + 1.35f, -8.6f, 5.6f, 0.16f, 2.4f) // clean white countertop
        drawRoomBox(-14.6f, uy + 0.65f, -7.8f, 1.0f, 1.3f, 1.8f) // white cabinet return

        // 6. Right lounge alcove with slim brass console table & lush potted green plants
        GLES20.glUniform3f(wColor, 0.82f, 0.66f, 0.30f)
        GLES20.glUniform3f(wEmissive, 0.04f, 0.03f, 0.01f)
        drawRoomBox(12.0f, uy + 0.98f, -9.6f, 5.2f, 0.14f, 1.3f)
        drawRoomBox(9.8f, uy + 0.48f, -9.6f, 0.16f, 0.96f, 1.1f)
        drawRoomBox(14.2f, uy + 0.48f, -9.6f, 0.16f, 0.96f, 1.1f)
        // Lush indoor green plants flanking the elevator & alcoves
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        for (px in floatArrayOf(-4.6f, 4.6f, -9.2f, 8.8f)) {
            GLES20.glUniform3f(wColor, 0.34f, 0.24f, 0.18f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, px, uy + 0.42f, -11.4f)
            Matrix.scaleM(modelMat, 0, 1.0f, 0.84f, 1.0f)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 0.16f, 0.48f, 0.22f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, px, uy + 1.35f, -11.4f)
            Matrix.scaleM(modelMat, 0, 1.1f, 1.15f, 1.1f)
            uploadWorldAndDraw(sphereLo)
        }

        // 7. ICONIC SUSPENDED WHITE FUNNEL FIREPLACE with curved walnut-wood drum base (Image 1!)
        val fz = -1.3f
        // White pedestal base
        GLES20.glUniform3f(wColor, 0.96f, 0.97f, 0.98f)
        GLES20.glUniform3f(wEmissive, 0.08f, 0.08f, 0.08f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 0.52f, fz)
        Matrix.scaleM(modelMat, 0, 2.2f, 1.04f, 2.2f)
        uploadWorldAndDraw(limbMesh)
        // Curved warm walnut-wood drum wrapping the hearth
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texWalnut)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 3f, 1f)
        GLES20.glUniform3f(wColor, 0.96f, 0.92f, 0.86f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 1.72f, fz)
        Matrix.scaleM(modelMat, 0, 5.4f, 1.38f, 4.1f)
        uploadWorldAndDraw(limbMesh)
        // Dark recessed firebox opening with soft flickering amber hearth glow
        val firePulse = 0.78f + 0.22f * sin(engine.timeSeconds * 6.5f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.14f, 0.12f, 0.12f)
        drawRoomBox(2.45f, 1.72f, fz + 0.1f, 0.65f, 0.92f, 1.55f)
        GLES20.glUniform3f(wColor, 1.0f, 0.58f, 0.18f)
        GLES20.glUniform3f(wEmissive, 0.95f * firePulse, 0.44f * firePulse, 0.10f)
        drawRoomBox(2.58f, 1.58f, fz + 0.1f, 0.25f, 0.44f, 0.85f)
        // Sleek flared white mid-century funnel hood rising cleanly to the ceiling!
        GLES20.glUniform3f(wColor, 0.97f, 0.97f, 0.96f)
        GLES20.glUniform3f(wEmissive, 0.12f, 0.12f, 0.12f)
        GLES20.glUniform1f(wSpecStr, 0.62f)
        GLES20.glUniform1f(wSpecPow, 36f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 2.38f, fz)
        Matrix.scaleM(modelMat, 0, 2.75f, ch - 2.35f, 2.15f)
        uploadWorldAndDraw(funnelHoodMesh)

        // 8. Giant sweeping curved teal/blue sectional sofa + warm terracotta & turquoise pillows (Image 1!)
        GLES20.glUniform3f(wColor, 0.18f, 0.36f, 0.48f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wSpecStr, 0.14f)
        GLES20.glUniform1f(wSpecPow, 12f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0.2f, 0f, 0.2f)
        uploadWorldAndDraw(sofaArcMesh)
        // Bright accent throw pillows along the curved sectional
        val pillowColors = arrayOf(
            floatArrayOf(0.88f, 0.38f, 0.20f), // terracotta orange
            floatArrayOf(0.24f, 0.62f, 0.68f), // turquoise pattern
            floatArrayOf(0.92f, 0.56f, 0.18f)  // warm amber
        )
        for (i in 0..4) {
            val ang = (-20f + i * 32f) * (PI.toFloat() / 180f)
            val px = 0.2f + cos(ang) * 5.05f
            val pz = 0.2f + sin(ang) * 5.05f
            val pc = pillowColors[i % pillowColors.size]
            GLES20.glUniform3f(wColor, pc[0], pc[1], pc[2])
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, px, 1.15f, pz)
            Matrix.rotateM(modelMat, 0, -i * 32f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, 0.55f, 0.48f, 0.22f)
            uploadWorldAndDraw(boxMesh)
        }

        // 9. Round white tulip coffee table, side tables & ochre-yellow stool inside conversation pit (Image 1!)
        GLES20.glUniform3f(wColor, 0.98f, 0.98f, 0.98f)
        GLES20.glUniform3f(wEmissive, 0.10f, 0.10f, 0.10f)
        // Main round coffee table
        drawTulipTable(0f, 2.7f, 2.95f, 0.58f, 0.98f, 0.98f, 0.98f)
        // Two smaller side tables
        drawTulipTable(3.1f, 1.4f, 1.15f, 0.78f, 0.98f, 0.98f, 0.98f)
        drawTulipTable(2.9f, -1.3f, 0.95f, 0.76f, 0.98f, 0.98f, 0.98f)
        // Iconic ochre-yellow stool cushion next to the tulip coffee table
        drawTulipTable(-1.9f, 1.6f, 1.05f, 0.72f, 0.88f, 0.62f, 0.16f)

        // 10. Glowing retro EXIT doorway on south (+Z) wall so player immediately sees how to go back outside!
        val exitPulse = 0.78f + 0.22f * sin(engine.timeSeconds * 3f)
        GLES20.glUniform3f(wColor, 0.14f, 0.82f, 0.96f)
        GLES20.glUniform3f(wEmissive, 0.14f * exitPulse, 0.58f * exitPulse, 0.88f * exitPulse)
        drawRoomBox(Earth828Layout.INT_EXIT_X, uy + 2.0f, hd - 0.35f, 3.8f, 4.0f, 0.3f)

        // 11. Playable hero minifigure inside the Baxter Penthouse!
        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    private fun drawTulipTable(tx: Float, tz: Float, diam: Float, h: Float, tr: Float, tg: Float, tb: Float) {
        GLES20.glUniform3f(wColor, 0.96f, 0.97f, 0.98f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, h * 0.5f, tz)
        Matrix.scaleM(modelMat, 0, 0.22f, h, 0.22f)
        uploadWorldAndDraw(limbMesh)
        GLES20.glUniform3f(wColor, tr, tg, tb)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, h, tz)
        Matrix.scaleM(modelMat, 0, diam, 0.12f, diam)
        uploadWorldAndDraw(limbMesh)
    }

    private fun drawRoomBox(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, y, z)
        Matrix.scaleM(modelMat, 0, sx, sy, sz)
        uploadWorldAndDraw(boxMesh)
    }

    /**
     * Retro-futuristic Baxter Building Garage / Launch Bay:
     * Reed Richards & Sue Storm meet right beside the parked Fantasticar!
     */
    private fun drawBaxterGarage() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.25f, 0.92f, 0.35f)
        GLES20.glUniform3f(wSunColor, 0.88f, 0.94f, 1.0f)
        GLES20.glUniform3f(wRimColor, 0.18f, 0.82f, 1.0f)
        GLES20.glUniform3f(wSkyAmb, 0.52f, 0.60f, 0.68f)
        GLES20.glUniform3f(wGroundAmb, 0.30f, 0.36f, 0.44f)
        GLES20.glUniform3f(wFogColor, 0.20f, 0.28f, 0.38f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.005f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        val hw = LatveriaLayout.GARAGE_HALF_W
        val hd = LatveriaLayout.GARAGE_HALF_D
        val ch = LatveriaLayout.GARAGE_CEIL_H

        // 1. High-tech hangar floor
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texGarageFloor)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 8f, 6f)
        GLES20.glUniform3f(wColor, 0.96f, 0.98f, 1.0f)
        GLES20.glUniform1f(wSpecStr, 0.38f)
        GLES20.glUniform1f(wSpecPow, 28f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, hw * 2.1f, 1f, hd * 2.1f)
        uploadWorldAndDraw(groundMesh)

        // 2. Hangar walls + brushed steel ribs + glowing cyan launch strip lights
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.78f, 0.84f, 0.90f)
        drawRoomBox(0f, ch * 0.5f, -hd, hw * 2f, ch, 0.6f)
        drawRoomBox(0f, ch * 0.5f,  hd, hw * 2f, ch, 0.6f)
        drawRoomBox(-hw, ch * 0.5f, 0f, 0.6f, ch, hd * 2f)
        drawRoomBox( hw, ch * 0.5f, 0f, 0.6f, ch, hd * 2f)
        // Ceiling panel
        GLES20.glUniform3f(wColor, 0.24f, 0.30f, 0.38f)
        GLES20.glUniform3f(wEmissive, 0.04f, 0.06f, 0.10f)
        drawRoomBox(0f, ch + 0.2f, 0f, hw * 2.1f, 0.4f, hd * 2.1f)
        // Wide sky-blue launch hangar bay gate directly ahead (-Z) behind the Fantasticar
        val pulse = 0.78f + 0.22f * sin(engine.timeSeconds * 2.5f)
        GLES20.glUniform3f(wColor, 0.16f, 0.74f, 0.96f)
        GLES20.glUniform3f(wEmissive, 0.14f * pulse, 0.52f * pulse, 0.80f * pulse)
        drawRoomBox(0f, 4.0f, -hd + 0.45f, 10.6f, 6.2f, 0.3f)
        // Glowing overhead ceiling light strips
        for (lx in floatArrayOf(-8f, 0f, 8f)) {
            GLES20.glUniform3f(wColor, 0.88f, 0.96f, 1.0f)
            GLES20.glUniform3f(wEmissive, 0.55f, 0.80f, 0.98f)
            drawRoomBox(lx, ch - 0.1f, 0f, 0.8f, 0.22f, hd * 1.45f)
        }

        // 3. Glowing circular "4" launch pad directly under the parked Fantasticar
        GLES20.glUniform3f(wColor, 0.18f, 0.82f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.16f * pulse, 0.58f * pulse, 0.90f * pulse)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, LatveriaLayout.FANTASTICAR_X, 0.08f, LatveriaLayout.FANTASTICAR_Z)
        Matrix.rotateM(modelMat, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, 5.2f, 5.2f, 0.8f)
        uploadWorldAndDraw(torusRingMesh)

        // 4. Rear diagnostic blue computer consoles & side workbench
        GLES20.glUniform3f(wColor, 0.26f, 0.32f, 0.40f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(-9.6f, 0.9f, -11.9f, 8.2f, 1.8f, 2.4f)
        drawRoomBox( 9.6f, 0.9f, -11.9f, 8.2f, 1.8f, 2.4f)
        drawRoomBox(16.2f, 0.75f, 0f, 2.2f, 1.5f, 9.6f)
        // Cyan holographic monitors
        GLES20.glUniform3f(wColor, 0.14f, 0.86f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.12f, 0.64f, 0.90f)
        drawRoomBox(-9.6f, 2.25f, -12.6f, 6.2f, 1.6f, 0.2f)
        drawRoomBox( 9.6f, 2.25f, -12.6f, 6.2f, 1.6f, 0.2f)

        // 5. Golden brushed-brass elevator door returning to Baxter Penthouse
        GLES20.glUniform3f(wColor, 0.84f, 0.68f, 0.36f)
        GLES20.glUniform3f(wEmissive, 0.14f, 0.10f, 0.03f)
        drawRoomBox(LatveriaLayout.GARAGE_EXIT_X, 2.1f, hd - 0.55f, 3.6f, 4.2f, 0.5f)

        // 6. Iconic parked FANTASTICAR!
        drawFantasticar(LatveriaLayout.FANTASTICAR_X, 0.85f, LatveriaLayout.FANTASTICAR_Z, yawDeg = 0f, flying = false)

        // 7. Sue Storm standing beside the Fantasticar waiting for Reed!
        val sueYaw = atan2(engine.playerX - LatveriaLayout.SUE_X, engine.playerZ - LatveriaLayout.SUE_Z) * Math3D.RAD_TO_DEG
        val sueBob = sin(engine.timeSeconds * 2.2f) * 0.02f
        drawNpcMinifig(PlayableCharacter.SUE_STORM, 0, LatveriaLayout.SUE_X, 0f, LatveriaLayout.SUE_Z, sueYaw, sueBob)

        // 8. Selected playable hero (Reed Richards in Mission Act 2!)
        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    /** Sleek retro-futuristic blue/white Fantasticar (parked OR soaring with Reed & Sue inside!) */
    private fun drawFantasticar(fx: Float, fy: Float, fz: Float, yawDeg: Float, flying: Boolean) {
        val bob = if (flying) sin(engine.timeSeconds * 3.4f) * 0.22f else sin(engine.timeSeconds * 1.6f) * 0.05f
        val bank = if (flying) (engine.inputMoveX * -14f).coerceIn(-18f, 18f) else 0f

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, fx, fy + bob, fz)
        Matrix.rotateM(playerMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(playerMat, 0, bank, 0f, 0f, 1f)

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.94f)
        GLES20.glUniform1f(wSpecPow, 56f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // Iconic sleek pearl-white fuselage body
        GLES20.glUniform3f(wColor, 0.92f, 0.95f, 0.98f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 3.8f, 0.85f, 6.2f)
        uploadWorldAndDraw(boxMesh)
        // Tapered nose cone & side retro blue fenders
        GLES20.glUniform3f(wColor, 0.09f, 0.42f, 0.86f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 2.1f, 0.08f, -0.35f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.95f, 0.62f, 5.2f)
            uploadWorldAndDraw(boxMesh)
            // Classic quad-duct turbine pod rings
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 2.0f, -0.18f, -2.1f)
            Matrix.rotateM(modelMat, 0, torsoMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, 0.72f, 0.72f, 1.2f)
            uploadWorldAndDraw(torusRingMesh)
        }
        // Tinted retro cyan bubble windshield wrapping cockpit
        GLES20.glUniform3f(wColor, 0.36f, 0.82f, 0.98f)
        GLES20.glUniform3f(wEmissive, 0.06f, 0.16f, 0.24f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.72f, 1.55f)
        Matrix.rotateM(torsoMat, 0, -28f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 2.9f, 0.65f, 1.2f)
        uploadWorldAndDraw(boxMesh)
        // Glowing blue "4" nose badge
        GLES20.glUniform3f(wColor, 0.18f, 0.88f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.22f, 0.72f, 1.0f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.45f, 2.4f)
        Matrix.rotateM(torsoMat, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.78f, 0.78f, 0.4f)
        uploadWorldAndDraw(torusRingMesh)
        // Twin glowing rear thruster jets
        val jetPulse = 0.8f + 0.25f * sin(engine.timeSeconds * 16f)
        GLES20.glUniform3f(wColor, 0.22f, 0.90f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.20f * jetPulse, 0.78f * jetPulse, 1.0f * jetPulse)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 1.1f, -0.05f, -3.22f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.65f, 0.42f, if (flying) 0.55f else 0.18f)
            uploadWorldAndDraw(boxMesh)
        }

        // Seated Reed & Sue heads visible inside cockpit while flying!
        if (flying) {
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform3f(wColor, 1f, 1f, 1f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            // Reed on left
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texReedFace)
            Matrix.translateM(torsoMat, 0, playerMat, 0, -0.78f, 0.92f, 0.15f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.86f, 0.86f, 0.86f)
            uploadWorldAndDraw(figHeadMesh)
            // Sue on right
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSueFace)
            Matrix.translateM(torsoMat, 0, playerMat, 0, 0.78f, 0.92f, 0.15f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.86f, 0.86f, 0.86f)
            uploadWorldAndDraw(figHeadMesh)
        }
    }

    /**
     * Expansive atmospheric Latveria Village & Castle Doom exterior (guided by images__2__4014b168.jpeg):
     * Misty slate river/moat, arched stone bridge, white timber-framed cottages with terracotta gable roofs,
     * tall cypress/pine trees, jagged cliff massif, and towering Castle Doom with twin conical spires!
     */
    private fun drawLatveriaWorld() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.42f, 0.54f, -0.68f)
        GLES20.glUniform3f(wSunColor, 0.96f, 0.82f, 0.70f)
        GLES20.glUniform3f(wRimColor, 0.42f, 0.68f, 0.60f)
        GLES20.glUniform3f(wSkyAmb, 0.46f, 0.48f, 0.52f)
        GLES20.glUniform3f(wGroundAmb, 0.28f, 0.26f, 0.26f)
        GLES20.glUniform3f(wFogColor, 0.66f, 0.64f, 0.66f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.0029f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 1. Cobblestone medieval ground plane
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texLatGround)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 26f, 26f)
        GLES20.glUniform3f(wColor, 0.94f, 0.94f, 0.92f)
        GLES20.glUniform1f(wSpecStr, 0.14f)
        GLES20.glUniform1f(wSpecPow, 14f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, 440f, 1f, 440f)
        uploadWorldAndDraw(groundMesh)

        // 2. Misty slate-teal river/moat spanning east-west + arched stone bridge deck & parapets
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.34f, 0.42f, 0.46f)
        GLES20.glUniform1f(wSpecStr, 0.62f)
        GLES20.glUniform1f(wSpecPow, 36f)
        drawRoomBox(0f, 0.08f, (LatveriaLayout.RIVER_MIN_Z + LatveriaLayout.RIVER_MAX_Z) * 0.5f, 440f, 0.16f, LatveriaLayout.RIVER_MAX_Z - LatveriaLayout.RIVER_MIN_Z)

        // Stone bridge roadway & twin parapets
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCastleStone)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 2f, 2f)
        GLES20.glUniform3f(wColor, 0.82f, 0.80f, 0.78f)
        drawRoomBox(0f, 0.38f, (LatveriaLayout.RIVER_MIN_Z + LatveriaLayout.RIVER_MAX_Z) * 0.5f, LatveriaLayout.BRIDGE_HALF_W * 2f, 0.76f, LatveriaLayout.RIVER_MAX_Z - LatveriaLayout.RIVER_MIN_Z + 4f)
        for (s in floatArrayOf(-1f, 1f)) {
            drawRoomBox(s * LatveriaLayout.BRIDGE_HALF_W, 1.55f, (LatveriaLayout.RIVER_MIN_Z + LatveriaLayout.RIVER_MAX_Z) * 0.5f, 1.0f, 2.2f, LatveriaLayout.RIVER_MAX_Z - LatveriaLayout.RIVER_MIN_Z + 4f)
        }

        // 3. Clustered European village houses with timber-frame walls, gable terracotta roofs & chimneys
        GLES20.glUniform1f(wSpecStr, 0.12f)
        GLES20.glUniform1f(wSpecPow, 12f)
        for (h in LatveriaLayout.villageHouses) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texLatHouse)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, (h.width / 8f).coerceAtLeast(1f), 1f)
            GLES20.glUniform3f(wColor, h.wallR, h.wallG, h.wallB)
            drawRoomBox(h.x, h.height * 0.5f, h.z, h.width, h.height, h.depth)

            // Pitched gable roof
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, h.roofR, h.roofG, h.roofB)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, h.x, h.height, h.z)
            if (!h.ridgeAlongX) Matrix.rotateM(modelMat, 0, 90f, 0f, 1f, 0f)
            val rw = if (h.ridgeAlongX) h.width * 1.08f else h.depth * 1.08f
            val rd = if (h.ridgeAlongX) h.depth * 1.12f else h.width * 1.12f
            Matrix.scaleM(modelMat, 0, rw, h.roofH, rd)
            uploadWorldAndDraw(gableRoofMesh)

            if (h.hasChimney) {
                GLES20.glUniform3f(wColor, 0.52f, 0.48f, 0.46f)
                drawRoomBox(h.x + h.width * 0.25f, h.height + h.roofH * 0.72f, h.z - h.depth * 0.18f, 0.9f, h.roofH * 0.85f, 0.9f)
            }
        }

        // 4. Lush, natural multi-tiered European pine & cypress trees (organic staggered crowns!)
        for ((ti, t) in LatveriaLayout.trees.withIndex()) {
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform1f(wSpecStr, 0.08f)
            GLES20.glUniform1f(wSpecPow, 10f)
            val leanX = if (ti % 2 == 0) 0.14f else -0.14f
            val leanZ = if (ti % 3 == 0) 0.12f else -0.10f
            // Tall textured dark bark trunk
            GLES20.glUniform3f(wColor, 0.27f, 0.18f, 0.12f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, t.x, t.y + t.height * 0.22f, t.z)
            Matrix.scaleM(modelMat, 0, (t.radius * 0.32f).coerceIn(0.45f, 0.85f), t.height * 0.44f, (t.radius * 0.32f).coerceIn(0.45f, 0.85f))
            uploadWorldAndDraw(limbMesh)

            // Tier 1 (broad lower boughs - deep forest pine)
            GLES20.glUniform3f(wColor, 0.11f, 0.24f, 0.15f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, t.x, t.y + t.height * 0.38f, t.z)
            Matrix.scaleM(modelMat, 0, t.radius * 2.35f, t.height * 0.38f, t.radius * 2.25f)
            uploadWorldAndDraw(coneMesh)

            // Tier 2 (rich moss green, subtle asymmetric offset)
            GLES20.glUniform3f(wColor, 0.15f, 0.31f, 0.19f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, t.x + leanX, t.y + t.height * 0.56f, t.z + leanZ * 0.6f)
            Matrix.scaleM(modelMat, 0, t.radius * 1.92f, t.height * 0.36f, t.radius * 1.88f)
            uploadWorldAndDraw(coneMesh)

            // Tier 3 (darker upper pine boughs)
            GLES20.glUniform3f(wColor, 0.13f, 0.27f, 0.17f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, t.x - leanX * 0.7f, t.y + t.height * 0.74f, t.z - leanZ * 0.5f)
            Matrix.scaleM(modelMat, 0, t.radius * 1.42f, t.height * 0.34f, t.radius * 1.38f)
            uploadWorldAndDraw(coneMesh)

            // Tier 4 (lit alpine-sage crown tip)
            GLES20.glUniform3f(wColor, 0.19f, 0.36f, 0.22f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, t.x + leanX * 0.3f, t.y + t.height * 0.90f, t.z + leanZ * 0.3f)
            Matrix.scaleM(modelMat, 0, t.radius * 0.90f, t.height * 0.28f, t.radius * 0.90f)
            uploadWorldAndDraw(coneMesh)
        }

        // 5. Gothic iron street lamps with warm flickering lanterns along main avenue & bridge
        val lPulse = 0.86f + 0.14f * sin(engine.timeSeconds * 4.2f)
        for (lm in LatveriaLayout.streetLamps) {
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.16f, 0.18f, 0.20f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, lm.x, lm.y, lm.z)
            Matrix.scaleM(modelMat, 0, lm.sx, lm.sy, lm.sz)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 1.0f, 0.78f, 0.36f)
            GLES20.glUniform3f(wEmissive, 0.72f * lPulse, 0.44f * lPulse, 0.14f * lPulse)
            drawRoomBox(lm.x, lm.y * 2f + 0.3f, lm.z, 0.58f, 0.72f, 0.58f)
        }

        // 6. Craggy cliff mountain massif & walkable central castle ramp!
        val cby = LatveriaLayout.CASTLE_BASE_Y
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCastleStone)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 6f, 4f)
        GLES20.glUniform3f(wColor, 0.54f, 0.50f, 0.48f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // Left & right steep rocky crag shoulders
        drawRoomBox(-62f, cby * 0.5f, -104f, 96f, cby, 100f)
        drawRoomBox( 62f, cby * 0.5f, -104f, 96f, cby, 100f)
        drawRoomBox(0f, cby * 0.5f, -116f, 28f, cby, 80f)
        // Fixed castle ascent ramp (+38.66° so z=-46 is at y=0 and z=-76 ascends smoothly to y=24!)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, cby * 0.5f - 0.85f, -61f)
        Matrix.rotateM(modelMat, 0, 38.66f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, 28f, 1.8f, 38.4f)
        uploadWorldAndDraw(boxMesh)
        // Crisp horizontal stone stair treads marching UP toward Castle Doom's gate
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.68f, 0.65f, 0.62f)
        val stepCount = 16
        for (i in 0 until stepCount) {
            val t = (i + 0.5f) / stepCount
            val sz = -46f - t * 30f
            val sy = t * cby
            drawRoomBox(0f, sy - 0.45f, sz, 27.6f, 0.9f, 2.2f)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCastleStone)
        GLES20.glUniform1f(wUseTex, 1f)

        // 7. Towering CASTLE DOOM perched majestically above the crag!
        GLES20.glUniform2f(wUvScale, 4f, 4f)
        GLES20.glUniform3f(wColor, 0.72f, 0.68f, 0.66f)
        // Main fortress keep wall bulk
        drawRoomBox(0f, cby + 16f, -108f, 78f, 32f, 42f)
        drawRoomBox(0f, cby + 28f, -116f, 42f, 26f, 26f)
        // Tall gothic central spire behind gatehouse
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, cby + 54f, -116f)
        Matrix.scaleM(modelMat, 0, 14f, 30f, 14f)
        uploadWorldAndDraw(coneMesh)

        // Twin cylindrical gatehouse towers flanking the castle entrance with conical slate roofs!
        for (s in floatArrayOf(-1f, 1f)) {
            val tx = s * 14f
            val tz = -79f
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCastleStone)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, 3f, 4f)
            GLES20.glUniform3f(wColor, 0.76f, 0.72f, 0.70f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, tx, cby + 20f, tz)
            Matrix.scaleM(modelMat, 0, 10.5f, 40f, 10.5f)
            uploadWorldAndDraw(limbMesh)

            // Conical aged slate/terracotta spire roof
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.42f, 0.24f, 0.22f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, tx, cby + 48f, tz)
            Matrix.scaleM(modelMat, 0, 12.6f, 18f, 12.6f)
            uploadWorldAndDraw(coneMesh)
        }
        // High stone archway bridge connecting the twin gate towers above the glowing Doom gate
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCastleStone)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 0.70f, 0.66f, 0.64f)
        drawRoomBox(0f, cby + 16f, -79f, 20f, 9f, 8f)
        // Dramatic glowing emerald arched castle gate portal inviting player approach!
        val gatePulse = 0.78f + 0.22f * sin(engine.timeSeconds * 2.8f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.12f, 0.86f, 0.42f)
        GLES20.glUniform3f(wEmissive, 0.10f * gatePulse, 0.62f * gatePulse, 0.28f * gatePulse)
        drawRoomBox(LatveriaLayout.DOOM_GATE_X, cby + 6.2f, -79f, 12.4f, 12.4f, 1.4f)

        // 7b. Rocket launch pad in Free Roam near Latveria outpost
        if (engine.phase == GamePhase.FREE_ROAM) {
            SpaceLayout.rocketPads[GameZone.LATVERIA_CITY]?.let { pad ->
                drawRocketPad(pad.x, pad.z, showRocket = !engine.rocketLaunching)
            }
        }

        // 8. Launching Rocket, soaring Fantasticar OR selected playable hero
        when {
            engine.rocketLaunching -> {
                drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
            }
            engine.isFlyingFantasticar -> {
                drawFantasticar(engine.playerX, engine.playerY, engine.playerZ, engine.playerYaw, flying = true)
            }
            else -> {
                drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
            }
        }
        drawActiveProjectiles()
    }

    /**
     * Iconic Castle Doom Throne Room Interior (guided strictly by GU9fzlgXgAAlupO_2c617349.jpg):
     * Hexagonal marble floor, green/bronze runner carpet, arched stained-glass lancet windows,
     * giant circular Doom rose window, curved flank stairs, bronze wolf statues, fire braziers,
     * green Doom banners, throne dais & Dr. Doom waiting!
     */
    private fun drawDoomCastleInterior() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.0f, 0.80f, -0.60f)
        GLES20.glUniform3f(wSunColor, 0.90f, 0.94f, 0.84f)
        GLES20.glUniform3f(wRimColor, 0.24f, 0.90f, 0.46f)
        GLES20.glUniform3f(wSkyAmb, 0.42f, 0.44f, 0.48f)
        GLES20.glUniform3f(wGroundAmb, 0.30f, 0.26f, 0.24f)
        GLES20.glUniform3f(wFogColor, 0.18f, 0.20f, 0.22f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.006f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        val hw = LatveriaLayout.DOOM_INT_HALF_W
        val hd = LatveriaLayout.DOOM_INT_HALF_D
        val ch = LatveriaLayout.DOOM_INT_CEIL_H

        // 1. Hexagonal cream/slate/rose marble floor
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texThroneFloor)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 5f, 5f)
        GLES20.glUniform3f(wColor, 0.98f, 0.96f, 0.96f)
        GLES20.glUniform1f(wSpecStr, 0.56f)
        GLES20.glUniform1f(wSpecPow, 42f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, hw * 2.1f, 1f, hd * 2.1f)
        uploadWorldAndDraw(groundMesh)

        // 2. Gothic grey brick walls & ceiling
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCastleStone)
        GLES20.glUniform2f(wUvScale, 5f, 3f)
        GLES20.glUniform3f(wColor, 0.62f, 0.64f, 0.68f)
        GLES20.glUniform1f(wSpecStr, 0.14f)
        drawRoomBox(0f, ch * 0.5f, -hd, hw * 2f, ch, 0.8f)
        drawRoomBox(0f, ch * 0.5f,  hd, hw * 2f, ch, 0.8f)
        drawRoomBox(-hw, ch * 0.5f, 0f, 0.8f, ch, hd * 2f)
        drawRoomBox( hw, ch * 0.5f, 0f, 0.8f, ch, hd * 2f)
        GLES20.glUniform3f(wColor, 0.28f, 0.30f, 0.34f)
        drawRoomBox(0f, ch + 0.2f, 0f, hw * 2.1f, 0.5f, hd * 2.1f)

        // 3. Elevated stone dais + central wide steps + curved flank stair balustrades
        GLES20.glUniform2f(wUvScale, 3f, 1f)
        GLES20.glUniform3f(wColor, 0.58f, 0.60f, 0.64f)
        drawRoomBox(0f, LatveriaLayout.THRONE_Y * 0.5f, (LatveriaLayout.DAIS_MIN_Z + LatveriaLayout.DAIS_MAX_Z) * 0.5f, hw * 2f, LatveriaLayout.THRONE_Y, LatveriaLayout.DAIS_MAX_Z - LatveriaLayout.DAIS_MIN_Z)
        for (st in 0..5) {
            val frac = (st + 1f) / 6f
            val sh = LatveriaLayout.THRONE_Y * frac
            val sz = LatveriaLayout.STAIR_MAX_Z - st * 1.15f
            drawRoomBox(0f, sh * 0.5f, sz, 11.4f - st * 0.3f, sh, 1.25f)
        }
        // Rich dark-green & bronze runner carpet from entrance right up to the throne!
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.08f, 0.34f, 0.16f)
        drawRoomBox(0f, 0.06f, 8.2f, 3.8f, 0.08f, 20.6f)
        drawRoomBox(0f, LatveriaLayout.THRONE_Y + 0.05f, -11.4f, 3.8f, 0.08f, 6.2f)
        // Carpet sloped over steps
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, LatveriaLayout.THRONE_Y * 0.5f + 0.08f, -5.6f)
        Matrix.rotateM(modelMat, 0, -25.2f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, 3.8f, 0.08f, 7.6f)
        uploadWorldAndDraw(boxMesh)
        // Bronze trim edges along runner carpet
        GLES20.glUniform3f(wColor, 0.44f, 0.30f, 0.22f)
        for (s in floatArrayOf(-1f, 1f)) {
            drawRoomBox(s * 2.05f, 0.07f, 8.2f, 0.35f, 0.08f, 20.6f)
        }

        // 4. Giant glowing circular DOOM ROSE WINDOW behind the throne!
        val gPulse = 0.85f + 0.15f * sin(engine.timeSeconds * 1.9f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texStainedRose)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, 0.24f * gPulse, 0.68f * gPulse, 0.36f * gPulse)
        drawRoomBox(0f, 9.6f, -hd + 0.55f, 6.8f, 6.8f, 0.2f)

        // 4 tall arched green/gold stained-glass lancet windows along the back walls
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texStainedLancet)
        GLES20.glUniform3f(wEmissive, 0.22f * gPulse, 0.56f * gPulse, 0.28f * gPulse)
        for (wx in floatArrayOf(-13.4f, -8.2f, 8.2f, 13.4f)) {
            drawRoomBox(wx, 8.6f, -hd + 0.60f, 2.8f, 8.6f, 0.2f)
        }

        // 5. Four tall gothic pillars & hanging emerald Doom banners
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCastleStone)
        GLES20.glUniform2f(wUvScale, 1.5f, 4f)
        GLES20.glUniform3f(wColor, 0.66f, 0.66f, 0.70f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        val pillars = listOf(Pair(-10.5f, -9.5f), Pair(10.5f, -9.5f), Pair(-13.0f, 2.8f), Pair(13.0f, 2.8f))
        for ((px, pz) in pillars) {
            drawRoomBox(px, ch * 0.5f, pz, 2.2f, ch, 2.2f)
            // Banner hanging on inner face
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.12f, 0.28f, 0.16f)
            drawRoomBox(px, 8.6f, pz + 1.25f, 1.55f, 4.6f, 0.12f)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform3f(wColor, 0.66f, 0.66f, 0.70f)
        }

        // 6. Twin sculpted BRONZE WOLF STATUES flanking the base of the stairs
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 48f)
        for (s in floatArrayOf(-1f, 1f)) {
            val wx = s * 6.6f
            val wz = -2.5f
            // Stone pedestal base
            GLES20.glUniform3f(wColor, 0.50f, 0.52f, 0.56f)
            drawRoomBox(wx, 0.65f, wz, 2.8f, 1.3f, 2.8f)
            // Bronze sitting wolf body & head silhouette
            GLES20.glUniform3f(wColor, 0.82f, 0.48f, 0.20f)
            drawRoomBox(wx, 2.0f, wz, 1.45f, 1.6f, 1.85f)
            drawRoomBox(wx, 3.05f, wz + 0.55f, 1.05f, 0.95f, 1.1f)
            // Pointed wolf ears
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, wx - 0.34f, 3.72f, wz + 0.55f)
            Matrix.scaleM(modelMat, 0, 0.35f, 0.65f, 0.35f)
            uploadWorldAndDraw(coneMesh)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, wx + 0.34f, 3.72f, wz + 0.55f)
            Matrix.scaleM(modelMat, 0, 0.35f, 0.65f, 0.35f)
            uploadWorldAndDraw(coneMesh)
        }

        // 7. Two iron tripod fire braziers with flickering flames
        val fireP = 0.82f + 0.22f * sin(engine.timeSeconds * 7.2f)
        for (s in floatArrayOf(-1f, 1f)) {
            val bx = s * 11.7f
            val bz = 0.5f
            GLES20.glUniform3f(wColor, 0.36f, 0.34f, 0.32f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx, 1.1f, bz)
            Matrix.scaleM(modelMat, 0, 0.42f, 2.2f, 0.42f)
            uploadWorldAndDraw(limbMesh)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx, 2.3f, bz)
            Matrix.scaleM(modelMat, 0, 1.35f, 0.42f, 1.35f)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 1.0f, 0.62f, 0.18f)
            GLES20.glUniform3f(wEmissive, 1.0f * fireP, 0.52f * fireP, 0.12f * fireP)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx, 2.85f, bz)
            Matrix.scaleM(modelMat, 0, 0.72f, 1.1f * fireP, 0.72f)
            uploadWorldAndDraw(coneMesh)
        }

        // 8. Ornate DR. DOOM THRONE & DR. DOOM standing majestically on the dais!
        val tx = LatveriaLayout.THRONE_X
        val ty = LatveriaLayout.THRONE_Y
        val tz = LatveriaLayout.THRONE_Z
        GLES20.glUniform3f(wColor, 0.68f, 0.44f, 0.24f)
        GLES20.glUniform3f(wEmissive, 0.08f, 0.04f, 0.01f)
        drawRoomBox(tx, ty + 0.65f, tz, 2.6f, 1.3f, 1.8f) // throne seat
        drawRoomBox(tx, ty + 2.3f, tz - 0.72f, 2.4f, 3.0f, 0.5f) // tall carved backrest
        GLES20.glUniform3f(wColor, 0.14f, 0.36f, 0.62f)
        drawRoomBox(tx, ty + 1.34f, tz + 0.05f, 1.9f, 0.18f, 1.3f) // cushion
        // Dr. Doom standing regally right in front of his throne!
        val doomBob = sin(engine.timeSeconds * 1.9f) * 0.02f
        drawNpcMinifig(PlayableCharacter.DR_DOOM, 0, tx, ty, tz + 2.0f, 0f, doomBob)

        // 9. Glowing exit portal behind player on south (+Z) wall
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.16f, 0.88f, 0.44f)
        GLES20.glUniform3f(wEmissive, 0.12f * gPulse, 0.58f * gPulse, 0.28f * gPulse)
        drawRoomBox(LatveriaLayout.DOOM_INT_EXIT_X, 2.2f, hd - 0.55f, 3.8f, 4.4f, 0.35f)

        // 10. Selected playable hero entering the throne room!
        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    /** Universal playable minifigure dispatcher supporting all 9 characters & skin variants! */
    private fun drawPlayableHero(pose: PlayerRenderPose, character: PlayableCharacter, skin: Int) {
        when (character) {
            PlayableCharacter.SPIDER_MAN -> {
                if (skin == 1) drawSpiderManBlackSuit(pose) else drawSpiderMan(pose)
            }
            PlayableCharacter.REED_RICHARDS,
            PlayableCharacter.SUE_STORM,
            PlayableCharacter.JOHNNY_STORM -> drawFantasticFourMinifig(pose, character, skin)
            PlayableCharacter.BEN_GRIMM -> drawThingBigFig(pose, skin)
            PlayableCharacter.DR_DOOM -> drawDoomMinifig(pose, skin)
            PlayableCharacter.WOLVERINE -> {
                val tmp = BossFighter(
                    BossKind.WOLVERINE, pose.x, pose.y, pose.z,
                    yawDeg = pose.yawDeg, hitFlash = pose.hitFlash, squashY = pose.squashY,
                    bodyPitchDeg = pose.bodyPitchDeg, bodyRollDeg = pose.bodyRollDeg, headBobY = pose.headBobY,
                    leftArmPitch = pose.leftArmPitch, leftArmRoll = pose.leftArmRoll,
                    rightArmPitch = pose.rightArmPitch, rightArmRoll = pose.rightArmRoll,
                    leftLegPitch = pose.leftLegPitch, rightLegPitch = pose.rightLegPitch
                )
                drawWolverineMinifig(tmp)
            }
            PlayableCharacter.DEADPOOL -> drawPlayerDeadpool(pose)
            PlayableCharacter.MAGNETO -> drawMagnetoMinifig(pose.x, pose.y, pose.z, pose.yawDeg)
        }
    }

    private fun drawNpcMinifig(character: PlayableCharacter, skin: Int, x: Float, y: Float, z: Float, yaw: Float, bobY: Float) {
        val npcPose = PlayerRenderPose(
            x = x, y = y, z = z, yawDeg = yaw, headBobY = bobY,
            leftArmPitch = -8f, rightArmPitch = -8f, leftArmRoll = 8f, rightArmRoll = 8f
        )
        drawPlayableHero(npcPose, character, skin)
    }

    private fun drawSpiderManBlackSuit(pose: PlayerRenderPose) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.96f)
        GLES20.glUniform1f(wSpecPow, 62f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.1f, pose.hitFlash * 0.1f)
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        GLES20.glUniform3f(wColor, 0.08f, 0.09f, 0.12f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        // White symbiote chest emblem bar
        GLES20.glUniform3f(wColor, 0.94f, 0.96f, 1.0f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.08f, 0.145f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.24f, 0.18f, 0.03f)
        uploadWorldAndDraw(boxMesh)
        // Masked black head with white eye patches
        GLES20.glUniform3f(wColor, 0.08f, 0.09f, 0.12f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        GLES20.glUniform3f(wColor, 0.98f, 0.99f, 1.0f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.095f, 1.56f + pose.headBobY, 0.19f)
            Matrix.rotateM(torsoMat, 0, s * 18f, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.11f, 0.065f, 0.04f)
            uploadWorldAndDraw(boxMesh)
        }
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, 0.08f, 0.09f, 0.12f, 0.94f, 0.96f, 1.0f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, 0.08f, 0.09f, 0.12f, 0.94f, 0.96f, 1.0f)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Fantastic Four minifigure renderer (Reed Richards, Sue Storm, Johnny Storm) matching user references! */
    private fun drawFantasticFourMinifig(pose: PlayerRenderPose, c: PlayableCharacter, skin: Int) {
        val isWhite = skin == 1 && c != PlayableCharacter.JOHNNY_STORM
        val isFlame = c == PlayableCharacter.JOHNNY_STORM && (skin == 1 || engine.isFlameOn)
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)

        GLES20.glUniform1f(wUseTex, if (isFlame) 0f else 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wColor, if (isFlame) 1.0f else 1f, if (isFlame) 0.56f else 1f, if (isFlame) 0.10f else 1f)
        GLES20.glUniform3f(
            wEmissive,
            pose.hitFlash * 0.9f + if (isFlame) 0.95f else 0f,
            pose.hitFlash * 0.12f + if (isFlame) 0.36f else 0f,
            pose.hitFlash * 0.12f + if (isFlame) 0.04f else 0f
        )

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        val suitTex = when {
            c == PlayableCharacter.SUE_STORM && isWhite -> texFfFemaleWhite
            c == PlayableCharacter.SUE_STORM -> texFfFemaleBlue
            isWhite -> texFfMaleWhite
            else -> texFfMaleBlue
        }
        val solidLegTex = if (isWhite) texWhiteSolid else texBlueSolid
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, solidLegTex)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }

        // Trapezoidal FF "4" torso
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, suitTex)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)

        // Face head
        if (!isFlame) {
            val faceTex = when (c) {
                PlayableCharacter.REED_RICHARDS -> texReedFace
                PlayableCharacter.SUE_STORM -> texSueFace
                else -> texJohnnyFace
            }
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, faceTex)
        }
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        // Distinct sculpted hairpiece (brown swept Reed, flowing blonde Sue, bright yellow spiky Johnny)
        GLES20.glUniform1f(wUseTex, 0f)
        when (c) {
            PlayableCharacter.REED_RICHARDS -> {
                GLES20.glUniform3f(wColor, 0.34f, 0.21f, 0.13f)
                Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.03f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 1.06f, 1.04f, 1.06f)
                uploadWorldAndDraw(magHairMesh)
            }
            PlayableCharacter.SUE_STORM -> {
                GLES20.glUniform3f(wColor, 0.96f, 0.85f, 0.24f)
                Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.04f, -0.02f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 1.12f, 1.02f, 1.12f)
                uploadWorldAndDraw(magHairMesh)
                // Side flowing blonde locks down shoulders (local space so they rotate with her!)
                Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.38f + pose.headBobY, -0.02f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.56f, 0.34f, 0.22f)
                uploadWorldAndDraw(boxMesh)
            }
            else -> {
                GLES20.glUniform3f(wColor, if (isFlame) 1.0f else 0.98f, if (isFlame) 0.92f else 0.88f, 0.16f)
                Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.04f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 1.05f, 1.10f, 1.05f)
                uploadWorldAndDraw(wolvHairMesh)
            }
        }

        val ar = if (isFlame) 1.0f else if (isWhite) 0.92f else 0.08f
        val ag = if (isFlame) 0.54f else if (isWhite) 0.95f else 0.36f
        val ab = if (isFlame) 0.08f else if (isWhite) 0.98f else 0.78f
        val hr = if (isFlame) 1.0f else 0.12f
        val hg = if (isFlame) 0.84f else 0.12f
        val hb = if (isFlame) 0.18f else 0.15f
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, ar, ag, ab, hr, hg, hb)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, ar, ag, ab, hr, hg, hb)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Chunky glossy orange rock big-fig Ben Grimm ("La Mole") matching the user reference! */
    private fun drawThingBigFig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.76f, 1.22f)
        val sqXZ = 1f / sqrt(sqY)
        val rTint = if (skin == 1) 1.0f else 0.98f
        val gTint = if (skin == 1) 0.74f else 0.88f
        val bTint = if (skin == 1) 0.58f else 0.80f

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.72f)
        GLES20.glUniform1f(wSpecPow, 30f)
        GLES20.glUniform3f(wColor, rTint, gTint, bTint)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.18f, pose.hitFlash * 0.12f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.38f * sqXZ, 1.28f * sqY, 1.34f * sqXZ)

        // Blue FF trunks waist
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texThingShorts)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.72f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.72f, 0.28f, 0.38f)
        uploadWorldAndDraw(boxMesh)
        // Wide rocky orange legs + blue shorts thighs
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.24f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texThingShorts)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.18f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.28f, 0.32f, 0.32f)
            uploadWorldAndDraw(boxMesh)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texThingRock)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.46f, 0.04f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.30f, 0.28f, 0.38f)
            uploadWorldAndDraw(boxMesh)
        }
        // Massive broad barrel rock torso
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texThingRock)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.18f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.96f, 0.76f, 0.54f)
        uploadWorldAndDraw(boxMesh)
        // Big rocky head with heavy brow & scowl
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texThingFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.72f + pose.headBobY, 0.08f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.16f, 1.08f, 1.16f)
        uploadWorldAndDraw(figHeadMesh)
        // Giant chunky rocky arms & fists!
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texThingRock)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.56f, 1.38f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftArmPitch else pose.rightArmPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.26f, 0.26f, 0.26f)
            uploadWorldAndDraw(sphereLo)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.34f, 0.05f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.34f, 0.68f, 0.34f)
            uploadWorldAndDraw(boxMesh)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.78f, 0.08f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.40f, 0.32f, 0.40f)
            uploadWorldAndDraw(boxMesh)
        }
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Faithful toy-brick Dr. Doom minifigure matching 6BF2C4C4-0204-4712-AA47-CD6ED1218C85.png! */
    private fun drawDoomMinifig(pose: PlayerRenderPose, skin: Int) {
        val infamous = skin == 1
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.90f)
        GLES20.glUniform1f(wSpecPow, 52f)
        GLES20.glUniform3f(wColor, if (infamous) 0.78f else 1f, if (infamous) 0.92f else 1f, if (infamous) 1.0f else 1f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.2f + 0.04f, pose.hitFlash * 0.1f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.08f * sqXZ, 1.08f * sqY, 1.08f * sqXZ)

        // 1. Emerald waist/pelvis block
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (infamous) texSilverSolid else texDoomGreen)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        // 2. Silver metallic legs with green armored knee/thigh skirt atlas
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (infamous) texSilverSolid else texDoomLegAtlas)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }

        // 3. Vibrant green tunic torso with gold clasp buttons, brown belt & buckle
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDoomTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)

        // 4. Scarred steel iron mask head + dark emerald hood framing face!
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDoomMask)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, if (infamous) 0.16f else 0.08f, if (infamous) 0.28f else 0.42f, if (infamous) 0.34f else 0.18f)
        // Hood arch top & back + framing sides leaving steel mask clearly visible
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.16f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.46f, 0.22f, 0.46f)
        uploadWorldAndDraw(boxMesh)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.02f, -0.18f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.46f, 0.42f, 0.18f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.21f, -0.02f, 0.0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.12f, 0.42f, 0.42f)
            uploadWorldAndDraw(boxMesh)
        }

        // 5. Dramatic flared dark forest-green fabric cape billowing behind him!
        GLES20.glUniform3f(wColor, 0.06f, 0.28f, 0.13f)
        GLES20.glUniform1f(wSpecStr, 0.34f)
        GLES20.glUniform1f(wSpecPow, 16f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.32f, 0f)
        Matrix.rotateM(torsoMat, 0, 5f + sin(engine.timeSeconds * 1.8f) * 3.5f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.02f, 1.04f)
        uploadWorldAndDraw(magCapeMesh)

        // 6. Silver metallic arms & gripping hands
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, 0.78f, 0.80f, 0.82f, 0.82f, 0.84f, 0.86f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, 0.78f, 0.80f, 0.82f, 0.82f, 0.84f, 0.86f)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    private fun drawSolidMinifigArm(
        root: FloatArray, ox: Float, oy: Float, pitchDeg: Float, rollDeg: Float,
        ar: Float, ag: Float, ab: Float, hr: Float, hg: Float, hb: Float
    ) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, ar, ag, ab)
        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, 0f)
        Matrix.rotateM(torsoMat, 0, rollDeg, 0f, 0f, 1f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.095f, 0.095f, 0.095f)
        uploadWorldAndDraw(sphereLo)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.13f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.175f, 0.26f, 0.175f)
        uploadWorldAndDraw(limbMesh)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.25f, 0f)
        Matrix.rotateM(tempMat, 0, -38f, 1f, 0f, 0f)
        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.12f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.165f, 0.24f, 0.165f)
        uploadWorldAndDraw(limbMesh)
        GLES20.glUniform3f(wColor, hr, hg, hb)
        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -0.335f, 0.045f)
        Matrix.rotateM(torsoMat, 0, -18f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.12f, 1.12f, 1.12f)
        uploadWorldAndDraw(figHandMesh)
    }

    private fun drawEarth828Effects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawShadow(engine.pose.x, engine.pose.shadowY, engine.pose.z, (if (engine.isFlyingFantasticar) 4.6f else 2.2f) * engine.pose.shadowScale, 0.42f * engine.pose.shadowScale)

        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        for (c in engine.trafficCars) {
            if (!c.flying) continue
            val bob = sin(engine.timeSeconds * 2.8f + c.bobPhase) * 0.28f
            drawBillboard(c.x, c.y + bob - 0.65f, c.z, 3.8f, 0.16f, 0.88f, 1.0f, 0.42f, 1f)
        }
        if (engine.isFlyingFantasticar) {
            drawBillboard(engine.playerX, engine.playerY - 0.7f, engine.playerZ, 6.2f, 0.18f, 0.88f, 1.0f, 0.48f, 1f)
        } else {
            drawPlayerWebEffects()
        }
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawGarageEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawShadow(engine.pose.x, 0.04f, engine.pose.z, 2.2f, 0.38f)
        drawShadow(LatveriaLayout.SUE_X, 0.04f, LatveriaLayout.SUE_Z, 2.2f, 0.38f)
        drawShadow(LatveriaLayout.FANTASTICAR_X, 0.04f, LatveriaLayout.FANTASTICAR_Z, 6.2f, 0.44f)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        drawBillboard(LatveriaLayout.FANTASTICAR_X, 0.35f, LatveriaLayout.FANTASTICAR_Z, 8.8f, 0.18f, 0.82f, 1.0f, 0.24f, 1f)
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawLatveriaEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawShadow(engine.pose.x, engine.pose.shadowY, engine.pose.z, (if (engine.isFlyingFantasticar) 4.6f else 2.2f) * engine.pose.shadowScale, 0.42f * engine.pose.shadowScale)
        // Soft ambient ground shadow rings beneath Latveria pines for lush depth
        for (t in LatveriaLayout.trees) {
            drawShadow(t.x, t.y + 0.04f, t.z, t.radius * 1.9f, 0.28f)
        }
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        val gp = 0.8f + 0.2f * sin(engine.timeSeconds * 3.0f)
        drawBillboard(LatveriaLayout.DOOM_GATE_X, LatveriaLayout.CASTLE_BASE_Y + 6.2f, -77f, 14f * gp, 0.14f, 0.90f, 0.44f, 0.32f, 2f)
        if (engine.isFlyingFantasticar) {
            drawBillboard(engine.playerX, engine.playerY - 0.7f, engine.playerZ, 6.2f, 0.18f, 0.88f, 1.0f, 0.48f, 1f)
        } else {
            drawPlayerWebEffects()
        }
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawDoomInteriorEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawShadow(engine.pose.x, engine.pose.shadowY, engine.pose.z, 2.2f, 0.38f)
        drawShadow(LatveriaLayout.THRONE_X, LatveriaLayout.THRONE_Y + 0.05f, LatveriaLayout.THRONE_Z + 2.0f, 2.4f, 0.42f)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        val fp = 0.82f + 0.22f * sin(engine.timeSeconds * 6.8f)
        drawBillboard(-11.7f, 3.0f, 0.5f, 3.8f * fp, 1.0f, 0.58f, 0.18f, 0.46f, 1f)
        drawBillboard( 11.7f, 3.0f, 0.5f, 3.8f * fp, 1.0f, 0.58f, 0.18f, 0.46f, 1f)
        // Soft emerald aura behind Dr. Doom's rose window & throne
        drawBillboard(0f, 9.6f, -LatveriaLayout.DOOM_INT_HALF_D + 1.2f, 9.6f, 0.20f, 0.88f, 0.46f, 0.24f, 1f)
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawInteriorEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawShadow(engine.pose.x, engine.pose.shadowY, engine.pose.z, 2.2f * engine.pose.shadowScale, 0.36f * engine.pose.shadowScale)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        val fp = 0.78f + 0.22f * sin(engine.timeSeconds * 5.8f)
        drawBillboard(2.75f, 1.65f, -1.2f, 2.6f * fp, 1.0f, 0.56f, 0.16f, 0.36f, 1f)
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    /** Renders color-coded projectiles for ALL playable heroes across every zone */
    private fun drawActiveProjectiles() {
        GLES20.glUniform1f(wUseTex, 0f)
        for (p in engine.projectiles) {
            if (!p.active) continue
            when (p.kind) {
                1 -> { // Johnny Storm fireball
                    GLES20.glUniform3f(wColor, 1.0f, 0.52f, 0.08f)
                    GLES20.glUniform3f(wEmissive, 1.0f, 0.44f, 0.05f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.scaleM(modelMat, 0, 0.52f, 0.52f, 0.52f)
                    uploadWorldAndDraw(sphereLo)
                }
                2 -> { // Deadpool tracer bullet
                    val yaw = atan2(p.vx, p.vz) * Math3D.RAD_TO_DEG
                    GLES20.glUniform3f(wColor, 1.0f, 0.90f, 0.36f)
                    GLES20.glUniform3f(wEmissive, 1.0f, 0.76f, 0.18f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, 0.12f, 0.12f, 0.95f)
                    uploadWorldAndDraw(boxMesh)
                }
                3 -> { // Sue Storm cyan force orb
                    GLES20.glUniform3f(wColor, 0.42f, 0.92f, 1.0f)
                    GLES20.glUniform3f(wEmissive, 0.24f, 0.78f, 1.0f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.scaleM(modelMat, 0, 0.46f, 0.46f, 0.46f)
                    uploadWorldAndDraw(sphereLo)
                }
                4 -> { // Magneto violet magnetic pulse
                    GLES20.glUniform3f(wColor, 0.78f, 0.26f, 1.0f)
                    GLES20.glUniform3f(wEmissive, 0.62f, 0.14f, 0.95f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.scaleM(modelMat, 0, 0.44f, 0.44f, 0.44f)
                    uploadWorldAndDraw(sphereLo)
                }
                5 -> { // Dr. Doom emerald mystic energy
                    GLES20.glUniform3f(wColor, 0.18f, 0.96f, 0.46f)
                    GLES20.glUniform3f(wEmissive, 0.12f, 0.88f, 0.34f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.scaleM(modelMat, 0, 0.46f, 0.46f, 0.46f)
                    uploadWorldAndDraw(sphereLo)
                }
                else -> { // Spider-Man white web-shot
                    GLES20.glUniform3f(wColor, 0.96f, 0.98f, 1.0f)
                    GLES20.glUniform3f(wEmissive, 0.65f, 0.72f, 0.82f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.scaleM(modelMat, 0, 0.30f, 0.30f, 0.30f)
                    uploadWorldAndDraw(sphereLo)
                }
            }
        }
    }

    /** Additive hero power auras: Johnny's flame aura, Sue's shield/invisibility shimmer, Magneto's flight aura & car tether */
    private fun drawHeroPowerEffects() {
        val px = engine.pose.x; val py = engine.pose.y; val pz = engine.pose.z
        val t = engine.timeSeconds
        if (engine.selectedCharacter == PlayableCharacter.JOHNNY_STORM && engine.isFlameOn) {
            val pulse = 0.88f + 0.18f * sin(t * 14f)
            drawBillboard(px, py + 1.15f, pz, 3.6f * pulse, 1.0f, 0.50f, 0.08f, 0.58f, 1f)
            drawBillboard(px, py + 1.55f, pz, 2.2f * pulse, 1.0f, 0.84f, 0.24f, 0.52f, 1f)
        }
        if (engine.selectedCharacter == PlayableCharacter.SUE_STORM) {
            if (engine.forceShieldTimer > 0f) {
                val p = 0.92f + 0.10f * sin(t * 6f)
                drawBillboard(px, py + 1.15f, pz, 4.9f * p, 0.36f, 0.90f, 1.0f, 0.50f, 2f)
                drawBillboard(px, py + 1.15f, pz, 4.2f * p, 0.24f, 0.82f, 1.0f, 0.22f, 1f)
            }
            if (engine.isInvisible) {
                drawBillboard(px, py + 1.15f, pz, 2.8f, 0.62f, 0.96f, 1.0f, 0.28f, 2f)
            }
        }
        if (engine.selectedCharacter == PlayableCharacter.MAGNETO) {
            val mp = 0.88f + 0.14f * sin(t * 7f)
            drawBillboard(px, py + 1.15f, pz, 3.0f * mp, 0.72f, 0.24f, 0.98f, 0.30f, 1f)
            val cars = if (engine.activeZone == GameZone.EARTH_616_CITY) engine.trafficCars616 else engine.trafficCars
            val gi = engine.grabbedCarIndex
            if (gi in cars.indices) {
                val car = cars[gi]
                drawWebLine(px, py + 1.45f, pz, car.x, car.y, car.z, 0.14f, 0.80f, 0.30f, 1.0f, 0.78f)
                drawBillboard(car.x, car.y, car.z, 5.8f * mp, 0.76f, 0.24f, 1.0f, 0.44f, 2f)
            }
        }
    }

    private fun drawActiveParticles() {
        val maxP = engine.quality.maxParticles
        for (i in 0 until maxP) {
            val pt = engine.particles[i]
            if (!pt.active) continue
            val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawBillboard(pt.x, pt.y, pt.z, pt.size * (0.6f + a * 0.8f), pt.r, pt.g, pt.b, a * 0.9f, 1f)
        }
    }

    private fun drawPlayerWebEffects() {
        if (engine.pose.isSwinging) {
            drawWebLine(
                engine.pose.x, engine.pose.y + 1.55f, engine.pose.z,
                engine.pose.swingAnchorX, engine.pose.swingAnchorY, engine.pose.swingAnchorZ,
                0.085f, 0.96f, 0.98f, 1.0f, 0.94f
            )
            drawBillboard(engine.pose.swingAnchorX, engine.pose.swingAnchorY, engine.pose.swingAnchorZ, 1.4f, 0.9f, 0.96f, 1f, 0.65f, 1f)
        } else if (engine.pose.zipWebActive) {
            drawWebLine(
                engine.pose.x, engine.pose.y + 1.32f, engine.pose.z,
                engine.pose.zipTargetX, engine.pose.zipTargetY, engine.pose.zipTargetZ,
                0.11f, 0.92f, 0.98f, 1.0f, 0.85f
            )
        } else if (engine.pose.previewAnchorValid && (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.FREE_ROAM)) {
            drawBillboard(engine.pose.previewAnchorX, engine.pose.previewAnchorY, engine.pose.previewAnchorZ, 2.3f, 0.92f, 0.96f, 1.0f, 0.42f, 2f)
        }
    }

    /** Renders a panoramic city skyline or Alpine mountain horizon ring blending smoothly into the sky dome */
    private fun drawHorizonBackdrop(
        texId: Int,
        radius: Float,
        height: Float,
        yBase: Float,
        tr: Float,
        tg: Float,
        tb: Float,
        alpha: Float
    ) {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        horizonShader.use()
        Matrix.setIdentityM(modelMat, 0)
        // Follow camera XZ softly so horizon always feels infinitely distant while retaining subtle parallax
        Matrix.translateM(modelMat, 0, engine.camPosX * 0.86f, yBase, engine.camPosZ * 0.86f)
        Matrix.scaleM(modelMat, 0, radius, height, radius)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(hMVP, 1, false, mvpMat, 0)
        GLES20.glUniform3f(hTint, tr, tg, tb)
        GLES20.glUniform1f(hAlpha, alpha)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(hTex, 0)
        horizonRing.drawPosUv(hAPos, hAUv)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    /**
     * Two imposing incoming Earth-like planets in Tierra-828's upper-left & upper-right sky corners
     * flanking the Baxter Building spire (implied triangular composition with ZERO drawn triangle lines).
     */
    private fun drawEarth828IncomingPlanets() {
        val t = engine.timeSeconds
        // Left upper corner planet
        val lx = -148f; val ly = 132f; val lz = -238f; val lr = 42f
        // Right upper corner planet
        val rx = 148f; val ry = 136f; val rz = -238f; val rr = 44f

        // 1. Subtle atmospheric halos behind both planets (additive, no depth write)
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        glowShader.use()
        drawBillboard(lx, ly, lz, lr * 2.75f, 0.96f, 0.62f, 0.24f, 0.22f, 1f)
        drawBillboard(lx, ly, lz, lr * 2.24f, 1.0f, 0.80f, 0.44f, 0.16f, 2f)
        drawBillboard(rx, ry, rz, rr * 2.75f, 0.18f, 0.82f, 0.96f, 0.24f, 1f)
        drawBillboard(rx, ry, rz, rr * 2.24f, 0.24f, 0.96f, 0.82f, 0.16f, 2f)
        GLES20.glDisable(GLES20.GL_BLEND)

        // 2. Solid opaque rotating planetary spheres (depth write ON so horizon/clouds never bleed through!)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        planetShader.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPlanet)
        GLES20.glUniform1i(pTex, 0)
        GLES20.glUniform3f(pCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform3f(pSunDir, 0.48f, 0.52f, 0.70f)
        GLES20.glUniform1f(pTime, t)
        GLES20.glUniform1f(pProx, 0.32f)

        // Left planet
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, lx, ly, lz)
        Matrix.rotateM(modelMat, 0, -18f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, t * 0.95f + 20f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, lr, lr, lr)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(pMVP, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(pModel, 1, false, modelMat, 0)
        sphereHi.drawLit(pAPos, pANorm, pAUv)

        // Right planet (distinct rotation angle so both worlds read independently)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, rx, ry, rz)
        Matrix.rotateM(modelMat, 0, 22f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -t * 0.85f + 160f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, rr, rr, rr)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(pMVP, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(pModel, 1, false, modelMat, 0)
        sphereHi.drawLit(pAPos, pANorm, pAUv)
    }

    /** Shared lightweight connected 3D road network (asphalt lanes, dashed centerlines, crosswalks & curbed sidewalks) */
    private fun drawConnectedRoadNetwork(
        roads: List<RoadSegment>,
        crosswalks: List<Pair<Float, Float>>,
        sidewalks: List<SidewalkPad>,
        asphaltR: Float, asphaltG: Float, asphaltB: Float,
        lineR: Float, lineG: Float, lineB: Float,
        sidewalkR: Float, sidewalkG: Float, sidewalkB: Float,
        curbR: Float, curbG: Float, curbB: Float
    ) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wSpecStr, 0.08f)
        GLES20.glUniform1f(wSpecPow, 10f)

        // 1. Raised sidewalk slabs & clean curb borders framing every block
        for (pad in sidewalks) {
            GLES20.glUniform3f(wColor, curbR, curbG, curbB)
            drawRoomBox(pad.x, 0.06f, pad.z, pad.w + 0.55f, 0.12f, pad.d + 0.55f)
            GLES20.glUniform3f(wColor, sidewalkR, sidewalkG, sidewalkB)
            drawRoomBox(pad.x, 0.085f, pad.z, pad.w, 0.11f, pad.d)
        }

        // 2. Dark asphalt avenue corridors (slightly raised above base ground to prevent z-fighting)
        GLES20.glUniform3f(wColor, asphaltR, asphaltG, asphaltB)
        for (r in roads) {
            drawRoomBox(r.x, 0.025f, r.z, r.w, 0.05f, r.d)
        }

        // 3. Dashed lane centerlines strictly along each connected avenue
        GLES20.glUniform3f(wColor, lineR, lineG, lineB)
        for (r in roads) {
            if (r.alongX) {
                var px = -r.w * 0.48f
                while (px < r.w * 0.48f) {
                    drawRoomBox(px, 0.055f, r.z, 3.6f, 0.014f, 0.36f)
                    px += 9.5f
                }
            } else {
                var pz = -r.d * 0.48f
                while (pz < r.d * 0.48f) {
                    drawRoomBox(r.x, 0.055f, pz, 0.36f, 0.014f, 3.6f)
                    pz += 9.5f
                }
            }
        }

        // 4. Crisp crosswalk bars at every real street intersection
        GLES20.glUniform3f(wColor, 0.90f, 0.92f, 0.94f)
        for ((ix, iz) in crosswalks) {
            for (stripe in -4..4 step 2) {
                drawRoomBox(ix + stripe.toFloat(), 0.058f, iz + 6.4f, 0.8f, 0.014f, 2.4f)
                drawRoomBox(ix + stripe.toFloat(), 0.058f, iz - 6.4f, 0.8f, 0.014f, 2.4f)
                drawRoomBox(ix + 6.4f, 0.058f, iz + stripe.toFloat(), 2.4f, 0.014f, 0.8f)
                drawRoomBox(ix - 6.4f, 0.058f, iz + stripe.toFloat(), 2.4f, 0.014f, 0.8f)
            }
        }
    }

    /** Golden-hour Midtown Manhattan for Tierra-616 ("Tierra de los Vengadores") */
    private fun drawEarth616World() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, -0.45f, 0.36f, -0.82f)
        GLES20.glUniform3f(wSunColor, 1.12f, 0.80f, 0.56f)
        GLES20.glUniform3f(wRimColor, 0.98f, 0.68f, 0.46f)
        GLES20.glUniform3f(wSkyAmb, 0.44f, 0.46f, 0.56f)
        GLES20.glUniform3f(wGroundAmb, 0.28f, 0.26f, 0.28f)
        GLES20.glUniform3f(wFogColor, 0.88f, 0.64f, 0.50f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.0020f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 1. Clean concrete Manhattan base ground
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.30f, 0.30f, 0.33f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, 380f, 1f, 380f)
        uploadWorldAndDraw(groundMesh)

        // 1b. Connected Midtown avenues, yellow NYC double centerlines, crosswalks & raised sidewalks!
        drawConnectedRoadNetwork(
            roads = Earth616Layout.roads,
            crosswalks = Earth616Layout.crosswalks,
            sidewalks = Earth616Layout.sidewalkPads,
            asphaltR = 0.16f, asphaltG = 0.17f, asphaltB = 0.20f,
            lineR = 0.94f, lineG = 0.76f, lineB = 0.22f,
            sidewalkR = 0.58f, sidewalkG = 0.56f, sidewalkB = 0.54f,
            curbR = 0.42f, curbG = 0.41f, curbB = 0.40f
        )

        // 1c. Grand Avengers Plaza paving & subtle crimson/gold emblem ring right in front of the spawn!
        GLES20.glUniform3f(wColor, 0.62f, 0.60f, 0.58f)
        drawRoomBox(0f, 0.08f, -44f, 48f, 0.14f, 48f)
        drawRoomBox(0f, 0.08f,  18f, 48f, 0.14f, 38f)
        GLES20.glUniform3f(wColor, 0.78f, 0.18f, 0.18f)
        drawRoomBox(0f, 0.105f, 18f, 42f, 0.12f, 0.7f)
        drawRoomBox(0f, 0.105f, -2f, 42f, 0.12f, 0.7f)
        GLES20.glUniform3f(wColor, 0.86f, 0.66f, 0.26f)
        drawRoomBox(-20.8f, 0.105f, 18f, 0.6f, 0.12f, 36f)
        drawRoomBox( 20.8f, 0.105f, 18f, 0.6f, 0.12f, 36f)

        // 2. Midtown skyscrapers filling each curbed block cleanly
        GLES20.glUniform1f(wSpecStr, 0.42f)
        GLES20.glUniform1f(wSpecPow, 32f)
        for ((idx, b) in Earth616Layout.buildings.withIndex()) {
            if (Earth616Layout.isLandmark(b)) continue
            val tex = if (b.style == 1) texE616Glass else texE616Deco
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, (b.width / 12f).coerceAtLeast(1f), (b.height / 18f).coerceAtLeast(1f))
            GLES20.glUniform3f(wColor, b.tintR, b.tintG, b.tintB)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, b.x, b.height * 0.5f, b.z)
            Matrix.scaleM(modelMat, 0, b.width, b.height, b.depth)
            uploadWorldAndDraw(boxMesh)

            // Crisp Art Deco / modern rooftop parapet ledge
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, b.tintR * 0.85f, b.tintG * 0.85f, b.tintB * 0.88f)
            drawRoomBox(b.x, b.height + 0.4f, b.z, b.width + 0.8f, 0.8f, b.depth + 0.8f)

            if (b.hasUpperTier) {
                GLES20.glUniform1f(wUseTex, 1f)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
                GLES20.glUniform2f(wUvScale, 1.4f, 1.2f)
                GLES20.glUniform3f(wColor, b.tintR, b.tintG, b.tintB)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, b.x, b.height + b.upperHeight * 0.5f, b.z)
                Matrix.scaleM(modelMat, 0, b.width * b.upperWidthFactor, b.upperHeight, b.depth * b.upperDepthFactor)
                uploadWorldAndDraw(boxMesh)
            }
            if (b.hasAntenna) {
                GLES20.glUniform1f(wUseTex, 0f)
                GLES20.glUniform3f(wColor, 0.72f, 0.74f, 0.78f)
                val antY = b.height + (if (b.hasUpperTier) b.upperHeight else 0f) + 7.5f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, b.x, antY, b.z)
                Matrix.scaleM(modelMat, 0, 0.42f, 15f, 0.42f)
                uploadWorldAndDraw(limbMesh)
            } else if (idx % 3 == 0) {
                // Classic NYC rooftop mechanical box
                GLES20.glUniform1f(wUseTex, 0f)
                GLES20.glUniform3f(wColor, 0.44f, 0.42f, 0.40f)
                drawRoomBox(b.x + 2f, b.height + 1.4f, b.z, 4.2f, 2.4f, 3.6f)
            }
        }

        // 3. Iconic New Avengers Tower + Midtown reference landmarks!
        drawAvengersWatchtower()
        drawEmpireStateLandmark()
        drawOneWtcLandmark()
        drawChryslerLandmark()

        // 4. Plaza planters, street trees & warm golden Midtown lamps
        GLES20.glUniform1f(wUseTex, 0f)
        for (pr in Earth616Layout.planters) {
            GLES20.glUniform3f(wColor, pr.r, pr.g, pr.b)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            drawRoomBox(pr.x, pr.y, pr.z, pr.sx, pr.sy, pr.sz)
            GLES20.glUniform3f(wColor, 0.34f, 0.24f, 0.16f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pr.x, pr.y + 1.15f, pr.z)
            Matrix.scaleM(modelMat, 0, 0.36f, 1.9f, 0.36f)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 0.20f, 0.44f, 0.24f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pr.x, pr.y + 2.5f, pr.z)
            Matrix.scaleM(modelMat, 0, 1.65f, 1.45f, 1.65f)
            uploadWorldAndDraw(sphereLo)
        }
        for (lm in Earth616Layout.lamps) {
            GLES20.glUniform3f(wColor, lm.r, lm.g, lm.b)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, lm.x, lm.y, lm.z)
            Matrix.scaleM(modelMat, 0, lm.sx, lm.sy, lm.sz)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 1.0f, 0.88f, 0.62f)
            GLES20.glUniform3f(wEmissive, 0.72f, 0.56f, 0.28f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, lm.x, lm.y * 2f + 0.2f, lm.z)
            Matrix.scaleM(modelMat, 0, 0.52f, 0.52f, 0.52f)
            uploadWorldAndDraw(sphereLo)
        }

        // 5. Ambient NYC cabs, sedans & vans strictly driving along connected avenues
        drawTrafficCars(engine.trafficCars616, modernStyle = true)

        // 5b. Rocket Launch Pad beside the Avengers Plaza for space travel!
        if (engine.phase == GamePhase.FREE_ROAM) {
            SpaceLayout.rocketPads[GameZone.EARTH_616_CITY]?.let { pad ->
                drawRocketPad(pad.x, pad.z, showRocket = !engine.rocketLaunching)
            }
        }

        // 6. Launching Rocket OR Selected hero minifigure + active projectiles
        if (engine.rocketLaunching) {
            drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
        } else {
            drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        }
        drawActiveProjectiles()
    }

    /**
     * Iconic New Avengers Tower (Watchtower) guided directly by Torre_de_Vigilancia_-_Perfil:
     * Sweeping dark glass & brushed-steel core, twin soaring tapered side fins, cantilevered upper
     * observation bridge & protruding landing helipad deck, warm glowing golden atrium wedge,
     * and bold red-backed metallic 'A' emblem facing south toward the spawn plaza!
     */
    private fun drawAvengersWatchtower() {
        val tx = Earth616Layout.TOWER_X
        val tz = Earth616Layout.TOWER_Z

        GLES20.glUniform1f(wSpecStr, 0.72f)
        GLES20.glUniform1f(wSpecPow, 48f)

        // 1. Dark granite & steel entrance podium with wide illuminated lobby doors
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.20f, 0.22f, 0.26f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(tx, 8f, tz, 30f, 16f, 24f)
        // Warm golden lobby glass entrance facing player spawn (+Z)
        GLES20.glUniform3f(wColor, 0.96f, 0.74f, 0.38f)
        GLES20.glUniform3f(wEmissive, 0.42f, 0.28f, 0.10f)
        drawRoomBox(tx, 4.2f, tz + 12.1f, 12.5f, 7.6f, 0.5f)
        // Brushed steel lobby awning canopy
        GLES20.glUniform3f(wColor, 0.52f, 0.56f, 0.62f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(tx, 8.6f, tz + 14.0f, 18f, 0.9f, 4.4f)

        // 2. Main soaring dark-glass curved tower shaft (using E616 glass texture)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texE616Glass)
        GLES20.glUniform2f(wUvScale, 2.2f, 6.5f)
        GLES20.glUniform3f(wColor, 0.36f, 0.44f, 0.54f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(tx, 54f, tz - 1.5f, 20f, 78f, 15f)
        // Slight upper setback core leading into the cantilevered bridge
        GLES20.glUniform2f(wUvScale, 1.8f, 2.2f)
        drawRoomBox(tx, 98f, tz - 1.0f, 16f, 18f, 13f)

        // 3. Twin soaring flanking steel/glass blade fins matching the Watchtower silhouette!
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.48f, 0.52f, 0.58f)
        for (side in floatArrayOf(-1f, 1f)) {
            val fx = tx + side * 12.2f
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, fx, 68f, tz - 0.8f)
            Matrix.rotateM(modelMat, 0, side * -3.5f, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, 2.4f, 108f, 10.5f)
            uploadWorldAndDraw(boxMesh)
            // Tapered blade crown rising skyward above the main roof!
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, fx - side * 1.4f, 122f, tz - 0.8f)
            Matrix.scaleM(modelMat, 0, 1.8f, 22f, 7.6f)
            uploadWorldAndDraw(coneMesh)
        }
        // Central dorsal fin spine soaring highest at the back crown
        GLES20.glUniform3f(wColor, 0.42f, 0.46f, 0.52f)
        drawRoomBox(tx, 124f, tz - 3.6f, 4.4f, 26f, 6.2f)

        // 4. Warm glowing golden-amber interior atrium window wedge right beneath the arch!
        val gPulse = 0.88f + 0.12f * sin(engine.timeSeconds * 1.6f)
        GLES20.glUniform3f(wColor, 0.98f, 0.72f, 0.24f)
        GLES20.glUniform3f(wEmissive, 0.55f * gPulse, 0.34f * gPulse, 0.08f * gPulse)
        drawRoomBox(tx, 64f, tz + 6.15f, 9.2f, 24f, 0.8f)
        // Dark steel horizontal floor louver ribs across the golden atrium
        GLES20.glUniform3f(wColor, 0.24f, 0.26f, 0.30f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        for (ry in 54..74 step 4) {
            drawRoomBox(tx, ry.toFloat(), tz + 6.6f, 10.0f, 0.55f, 0.5f)
        }

        // 5. Iconic cantilevered upper observation bridge & protruding Quinjet landing helipad deck!
        GLES20.glUniform3f(wColor, 0.56f, 0.60f, 0.66f)
        drawRoomBox(tx, 92f, tz + 6.5f, 21f, 8.5f, 18f)
        // Glowing blue-white upper command bridge wraparound glass
        GLES20.glUniform3f(wColor, 0.76f, 0.88f, 0.98f)
        GLES20.glUniform3f(wEmissive, 0.26f, 0.34f, 0.44f)
        drawRoomBox(tx, 92.8f, tz + 15.6f, 17f, 3.6f, 0.5f)
        // Protruding circular landing pad cantilever jutting south (+Z) straight over the plaza!
        GLES20.glUniform3f(wColor, 0.46f, 0.50f, 0.56f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, 85.5f, tz + 18.5f)
        Matrix.scaleM(modelMat, 0, 19f, 1.3f, 19f)
        uploadWorldAndDraw(limbMesh)
        // Soft illuminated edge beacon ring on helipad perimeter
        GLES20.glUniform3f(wColor, 0.96f, 0.62f, 0.24f)
        GLES20.glUniform3f(wEmissive, 0.6f, 0.36f, 0.12f)
        drawRoomBox(tx, 86.25f, tz + 26.8f, 6.2f, 0.3f, 0.5f)

        // 6. Iconic circular crimson-backed metallic 'A' Avengers emblem on lower-front facade!
        val az = tz + 7.2f
        val ay = 41.5f
        // Deep metallic backing ring
        GLES20.glUniform3f(wColor, 0.68f, 0.72f, 0.78f)
        GLES20.glUniform3f(wEmissive, 0.10f, 0.10f, 0.12f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, ay, az)
        Matrix.scaleM(modelMat, 0, 8.8f, 8.8f, 1.8f)
        uploadWorldAndDraw(torusRingMesh)
        // Rich crimson interior medallion disc
        GLES20.glUniform3f(wColor, 0.78f, 0.12f, 0.14f)
        GLES20.glUniform3f(wEmissive, 0.34f, 0.04f, 0.04f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx, ay, az - 0.15f)
        Matrix.rotateM(modelMat, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, 14.8f, 0.9f, 14.8f)
        uploadWorldAndDraw(limbMesh)
        // Bold sculpted silver metallic 'A' strokes tilted slightly for the heroic Avengers mark
        GLES20.glUniform3f(wColor, 0.92f, 0.94f, 0.98f)
        GLES20.glUniform3f(wEmissive, 0.24f, 0.26f, 0.30f)
        // Left slanted leg of 'A'
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx - 2.4f, ay - 0.2f, az + 0.85f)
        Matrix.rotateM(modelMat, 0, -21f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, 2.2f, 17.5f, 1.1f)
        uploadWorldAndDraw(boxMesh)
        // Right vertical-slightly-tilted leg of 'A'
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tx + 2.3f, ay - 0.5f, az + 0.85f)
        Matrix.rotateM(modelMat, 0, 4f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, 2.3f, 14.6f, 1.1f)
        uploadWorldAndDraw(boxMesh)
        // Horizontal crossbar arrow of 'A'
        drawRoomBox(tx + 0.3f, ay - 1.5f, az + 0.92f, 7.6f, 1.9f, 1.1f)
    }

    /** Stepped Art Deco Empire State Building centerpiece matching the user's sunset Manhattan photo (60485.jpg) */
    private fun drawEmpireStateLandmark() {
        val x = Earth616Layout.EMPIRE_X; val z = Earth616Layout.EMPIRE_Z
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texE616Deco)
        GLES20.glUniform2f(wUvScale, 2.2f, 6.0f)
        GLES20.glUniform3f(wColor, 0.86f, 0.76f, 0.68f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(x, 12f, z, 26f, 24f, 26f)
        drawRoomBox(x, 56f, z, 19f, 68f, 16f)
        drawRoomBox(x, 96f, z, 13f, 16f, 12f)
        drawRoomBox(x, 108f, z, 8.5f, 10f, 8.5f)
        // Iconic silver mooring mast & spire illuminated warmly at dusk
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.84f, 0.86f, 0.90f)
        GLES20.glUniform3f(wEmissive, 0.14f, 0.12f, 0.08f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, 120f, z)
        Matrix.scaleM(modelMat, 0, 5.2f, 14f, 5.2f)
        uploadWorldAndDraw(limbMesh)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, 138f, z)
        Matrix.scaleM(modelMat, 0, 1.4f, 24f, 1.4f)
        uploadWorldAndDraw(coneMesh)
    }

    /** Tapered reflective One WTC-style glass supertall framing the left Manhattan sunset skyline */
    private fun drawOneWtcLandmark() {
        val x = Earth616Layout.ONE_WTC_X; val z = Earth616Layout.ONE_WTC_Z
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texE616Glass)
        GLES20.glUniform2f(wUvScale, 2.0f, 6.0f)
        GLES20.glUniform3f(wColor, 0.72f, 0.84f, 0.94f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(x, 12f, z, 24f, 24f, 24f)
        drawRoomBox(x, 58f, z, 21f, 70f, 21f)
        drawRoomBox(x, 104f, z, 16f, 24f, 16f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.88f, 0.92f, 0.96f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, 130f, z)
        Matrix.scaleM(modelMat, 0, 1.6f, 28f, 1.6f)
        uploadWorldAndDraw(coneMesh)
    }

    /** Chrysler-style terraced Art Deco spire visible beside Avengers Tower */
    private fun drawChryslerLandmark() {
        val x = Earth616Layout.CHRYSLER_X; val z = Earth616Layout.CHRYSLER_Z
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texE616Deco)
        GLES20.glUniform2f(wUvScale, 1.8f, 5.0f)
        GLES20.glUniform3f(wColor, 0.88f, 0.80f, 0.72f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(x, 42f, z, 22f, 84f, 22f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.82f, 0.84f, 0.88f)
        drawRoomBox(x, 88f, z, 15f, 8f, 15f)
        drawRoomBox(x, 95f, z, 10f, 7f, 10f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, 108f, z)
        Matrix.scaleM(modelMat, 0, 7.6f, 18f, 7.6f)
        uploadWorldAndDraw(coneMesh)
    }

    private fun drawEarth616Effects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawShadow(engine.pose.x, engine.pose.shadowY, engine.pose.z, 2.2f * engine.pose.shadowScale, 0.42f * engine.pose.shadowScale)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        // Soft warm golden beacon glow atop the Empire State spire & Watchtower A emblem
        val ap = 0.85f + 0.15f * sin(engine.timeSeconds * 2.2f)
        drawBillboard(Earth616Layout.TOWER_X, 41.5f, Earth616Layout.TOWER_Z + 8.6f, 18f * ap, 0.96f, 0.24f, 0.20f, 0.18f, 1f)
        drawBillboard(Earth616Layout.EMPIRE_X, 150f, Earth616Layout.EMPIRE_Z, 8f * ap, 1.0f, 0.72f, 0.34f, 0.36f, 1f)
        drawPlayerWebEffects()
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    /** Two dramatic incoming Earth planets hovering visibly in the golden-hour sky of Tierra-616! */
    private fun drawEarth616IncomingPlanets() {
        val t = engine.timeSeconds
        val lx = -215f; val ly = 165f; val lz = -295f; val lr = 52f
        val rx =  220f; val ry = 172f; val rz = -300f; val rr = 54f

        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        glowShader.use()
        drawBillboard(lx, ly, lz, lr * 2.7f, 1.0f, 0.56f, 0.24f, 0.22f, 1f)
        drawBillboard(rx, ry, rz, rr * 2.7f, 0.16f, 0.94f, 0.62f, 0.22f, 1f)
        GLES20.glDisable(GLES20.GL_BLEND)

        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        planetShader.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPlanet)
        GLES20.glUniform1i(pTex, 0)
        GLES20.glUniform3f(pCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform3f(pSunDir, -0.42f, 0.36f, 0.82f)
        GLES20.glUniform1f(pTime, t)
        GLES20.glUniform1f(pProx, 0.36f)

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, lx, ly, lz)
        Matrix.rotateM(modelMat, 0, -20f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, t * 0.8f + 35f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, lr, lr, lr)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(pMVP, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(pModel, 1, false, modelMat, 0)
        sphereHi.drawLit(pAPos, pANorm, pAUv)

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, rx, ry, rz)
        Matrix.rotateM(modelMat, 0, 18f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, -t * 0.75f + 145f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, rr, rr, rr)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(pMVP, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(pModel, 1, false, modelMat, 0)
        sphereHi.drawLit(pAPos, pANorm, pAUv)
    }

    /** Sleek launch pad platform + standing spacecraft rocket for non-flying heroes */
    private fun drawRocketPad(px: Float, pz: Float, showRocket: Boolean) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.45f)
        GLES20.glUniform1f(wSpecPow, 24f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // Concrete octagonal/circular pad disc
        GLES20.glUniform3f(wColor, 0.34f, 0.38f, 0.44f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, px, 0.22f, pz)
        Matrix.scaleM(modelMat, 0, 8.2f, 0.44f, 8.2f)
        uploadWorldAndDraw(limbMesh)
        // Glowing launch beacon ring
        val bp = 0.76f + 0.24f * sin(engine.timeSeconds * 3.5f)
        GLES20.glUniform3f(wColor, 0.22f, 0.86f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.16f * bp, 0.56f * bp, 0.82f * bp)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, px, 0.46f, pz)
        Matrix.rotateM(modelMat, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, 3.6f, 3.6f, 0.35f)
        uploadWorldAndDraw(torusRingMesh)
        if (showRocket) {
            drawRocketCraft(px, 3.2f, pz, yawDeg = 0f, pitchDeg = 0f, thrusting = false)
        }
    }

    /** Retro-futuristic Stark/Baxter vertical-or-horizontal Rocket spacecraft */
    private fun drawRocketCraft(x: Float, y: Float, z: Float, yawDeg: Float, pitchDeg: Float, thrusting: Boolean) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.90f)
        GLES20.glUniform1f(wSpecPow, 52f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, x, y, z)
        Matrix.rotateM(playerMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(playerMat, 0, pitchDeg, 1f, 0f, 0f)

        // Silver-white sleek fuselage cylinder
        GLES20.glUniform3f(wColor, 0.90f, 0.93f, 0.96f)
        Matrix.scaleM(modelMat, 0, playerMat, 0, 2.2f, 5.2f, 2.2f)
        uploadWorldAndDraw(limbMesh)

        // Crimson nose cone cap
        GLES20.glUniform3f(wColor, 0.86f, 0.16f, 0.18f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 3.4f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 2.3f, 2.2f, 2.3f)
        uploadWorldAndDraw(coneMesh)

        // Tinted cyan cockpit porthole window
        GLES20.glUniform3f(wColor, 0.24f, 0.86f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.12f, 0.42f, 0.62f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.0f, 1.05f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.72f, 0.72f, 0.45f)
        uploadWorldAndDraw(sphereLo)

        // Three crimson stabilizer fins at base
        GLES20.glUniform3f(wColor, 0.80f, 0.14f, 0.16f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        for (i in 0..2) {
            val ang = i * 120f
            Matrix.rotateM(torsoMat, 0, playerMat, 0, ang, 0f, 1f, 0f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -1.75f, 1.35f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.28f, 2.2f, 1.5f)
            uploadWorldAndDraw(boxMesh)
        }

        // Nozzle & glowing thruster flame when launching or flying in Space!
        GLES20.glUniform3f(wColor, 0.22f, 0.24f, 0.28f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, -2.75f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.45f, 0.75f, 1.45f)
        uploadWorldAndDraw(limbMesh)
        if (thrusting) {
            val flicker = 0.85f + 0.28f * sin(engine.timeSeconds * 34f)
            GLES20.glUniform3f(wColor, 1.0f, 0.64f, 0.18f)
            GLES20.glUniform3f(wEmissive, 1.0f, 0.56f, 0.14f)
            Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, -4.1f * flicker, 0f)
            Matrix.rotateM(torsoMat, 0, 180f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.25f, 2.8f * flicker, 1.25f)
            uploadWorldAndDraw(coneMesh)
        }
    }

    /** Deep-space playable world: 4 distant planets, solid colliding moons, asteroids, Magneto & Rocket! */
    private fun drawSpaceWorld() {
        val t = engine.timeSeconds

        // 1. Atmospheric glow halos behind each of the 4 distant planets
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        glowShader.use()
        for (pl in SpaceLayout.planets) {
            drawBillboard(pl.x, pl.y, pl.z, pl.radius * 2.85f, pl.glowR, pl.glowG, pl.glowB, 0.24f, 1f)
            drawBillboard(pl.x, pl.y, pl.z, pl.radius * 2.30f, pl.glowR, pl.glowG, pl.glowB, 0.18f, 2f)
        }
        GLES20.glDisable(GLES20.GL_BLEND)

        // 2. Solid rotating planets (depth write ON so nothing bleeds through!)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        planetShader.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPlanet)
        GLES20.glUniform1i(pTex, 0)
        GLES20.glUniform3f(pCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform3f(pSunDir, 0.45f, 0.52f, 0.72f)
        GLES20.glUniform1f(pTime, t)
        GLES20.glUniform1f(pProx, 0.35f)
        for ((idx, pl) in SpaceLayout.planets.withIndex()) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pl.x, pl.y, pl.z)
            Matrix.rotateM(modelMat, 0, -16f + idx * 11f, 0f, 0f, 1f)
            Matrix.rotateM(modelMat, 0, t * (0.9f + idx * 0.15f) + idx * 65f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, pl.radius, pl.radius, pl.radius)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(pMVP, 1, false, mvpMat, 0)
            GLES20.glUniformMatrix4fv(pModel, 1, false, modelMat, 0)
            sphereHi.drawLit(pAPos, pANorm, pAUv)
        }

        // 3. Moons (solid colliding!), asteroids/space rocks, Magneto & player/rocket
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.48f, 0.52f, 0.70f)
        GLES20.glUniform3f(wSunColor, 1.05f, 1.0f, 0.94f)
        GLES20.glUniform3f(wRimColor, 0.38f, 0.54f, 0.92f)
        GLES20.glUniform3f(wSkyAmb, 0.32f, 0.36f, 0.46f)
        GLES20.glUniform3f(wGroundAmb, 0.14f, 0.14f, 0.18f)
        GLES20.glUniform3f(wFogColor, 0.02f, 0.02f, 0.04f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.00018f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wSpecStr, 0.14f)
        GLES20.glUniform1f(wSpecPow, 12f)

        // Solid Moon belonging to each planet
        for (pl in SpaceLayout.planets) {
            GLES20.glUniform3f(wColor, 0.74f, 0.74f, 0.76f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pl.moonX, pl.moonY, pl.moonZ)
            Matrix.rotateM(modelMat, 0, t * 2.5f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, pl.moonRadius, pl.moonRadius, pl.moonRadius)
            uploadWorldAndDraw(sphereHi)
        }

        // Tumbling low-poly space rocks / asteroids
        for (ast in SpaceLayout.asteroids) {
            GLES20.glUniform3f(wColor, ast.shade, ast.shade * 0.94f, ast.shade * 0.88f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, ast.x, ast.y, ast.z)
            Matrix.rotateM(modelMat, 0, t * ast.rotSpeedX + ast.phase * 30f, 1f, 0f, 0f)
            Matrix.rotateM(modelMat, 0, t * ast.rotSpeedY + ast.phase * 20f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, ast.radius * ast.sx, ast.radius * ast.sy, ast.radius * ast.sz)
            uploadWorldAndDraw(sphereLo)
        }

        // Magneto floating prominently between Tierra-1127 and Tierra-10005 with orbiting iron shards!
        val mx = SpaceLayout.SPACE_MAGNETO_X
        val my = SpaceLayout.SPACE_MAGNETO_Y
        val mz = SpaceLayout.SPACE_MAGNETO_Z
        drawMagnetoMinifig(mx, my, mz, yawDeg = 0f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.52f, 0.56f, 0.62f)
        GLES20.glUniform1f(wSpecStr, 0.82f)
        GLES20.glUniform1f(wSpecPow, 42f)
        for (sh in WorldLayout.magneticIronShards) {
            val ang = sh.angleOffset + t * sh.speed
            val r = sh.baseRadius * 1.45f
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, mx + cos(ang) * r, my + sh.verticalOffset * 0.35f + sin(t * 1.4f + sh.phase) * 2.2f, mz + sin(ang) * r)
            Matrix.rotateM(modelMat, 0, t * sh.rotSpeed, 1f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, sh.sx * 1.5f, sh.sy * 1.5f, sh.sz * 1.4f)
            uploadWorldAndDraw(boxMesh)
        }

        // Player piloting the Rocket OR free-flying minifigure in Space!
        if (engine.isPilotingRocket) {
            drawRocketCraft(
                engine.playerX, engine.playerY, engine.playerZ,
                yawDeg = engine.playerYaw,
                pitchDeg = 90f + engine.camPitch * 0.45f,
                thrusting = true
            )
        } else {
            drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        }
        drawActiveProjectiles()
    }

    private fun drawSpaceEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        // Magneto violet cosmic aura hovering between the two colliding Earths
        drawBillboard(SpaceLayout.SPACE_MAGNETO_X, SpaceLayout.SPACE_MAGNETO_Y + 0.8f, SpaceLayout.SPACE_MAGNETO_Z, 18f, 0.72f, 0.24f, 0.96f, 0.34f, 1f)
        drawBillboard(SpaceLayout.SPACE_MAGNETO_X, SpaceLayout.SPACE_MAGNETO_Y + 0.8f, SpaceLayout.SPACE_MAGNETO_Z, 28f, 0.56f, 0.16f, 0.88f, 0.20f, 2f)
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }
}
