package com.example.game

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import java.io.File
import java.util.concurrent.Executors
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
    private lateinit var minifigArmL: GlMesh
    private lateinit var minifigArmR: GlMesh
    private lateinit var minifigWavyHair: GlMesh
    private lateinit var minifigClassicHair: GlMesh
    private lateinit var minifigLokiHair: GlMesh
    private lateinit var minifigLokiHornL: GlMesh
    private lateinit var minifigLokiHornR: GlMesh
    private lateinit var minifigHood: GlMesh
    private lateinit var minifigFlameInner: GlMesh
    private lateinit var minifigFlameOuter: GlMesh
    private lateinit var minifigKangHelmet: GlMesh
    private lateinit var minifigHighCollar: GlMesh
    private lateinit var minifigCape: GlMesh
    private lateinit var minifigMoonCrescent: GlMesh
    private lateinit var minifigBackwardCap: GlMesh
    private lateinit var minifigBraidsL: GlMesh
    private lateinit var minifigBraidsR: GlMesh
    private lateinit var wolvHairMesh: GlMesh
    private lateinit var wolvClawMesh: GlMesh
    private lateinit var magHairMesh: GlMesh
    private lateinit var magCapeMesh: GlMesh
    private val newHeroHeadMat = FloatArray(16)
    private val newHeroArmMat = FloatArray(16)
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
    // Realistic sculpted open-world Battleworld meshes
    private lateinit var mountainGreenMesh: GlMesh
    private lateinit var mountainDesertMesh: GlMesh
    private lateinit var mountainSnowMesh: GlMesh
    private lateinit var hillMesh: GlMesh
    private lateinit var rockMesh: GlMesh
    private lateinit var islandMesh: GlMesh
    private lateinit var smoothCylMesh: GlMesh
    // Exact orthographic-turnaround sculpted LEGO BigFig base meshes
    private lateinit var bigFigTorsoMesh: GlMesh
    private lateinit var bigFigPelvisMesh: GlMesh
    private lateinit var bigFigLegShortsL: GlMesh
    private lateinit var bigFigLegShortsR: GlMesh
    private lateinit var bigFigLegLowerL: GlMesh
    private lateinit var bigFigLegLowerR: GlMesh
    private lateinit var bigFigArmL: GlMesh
    private lateinit var bigFigArmR: GlMesh
    private lateinit var bigFigHandL: GlMesh
    private lateinit var bigFigHandR: GlMesh
    private lateinit var bigFigHeadMesh: GlMesh
    private lateinit var bigFigHairMesh: GlMesh
    private val bigFigLeftHandMat = FloatArray(16)
    private val bigFigRightHandMat = FloatArray(16)
    private val bigFigHeadMat = FloatArray(16)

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
    // New organic trees, rusted barrel, Earth-10005 X-Mansion, Sentinel Zone & Avengers Tower Interior textures
    private var texLeafGreen = 0
    private var texLeafWithered = 0
    private var texBark = 0
    private var texRustyBarrel = 0
    private var texRedBrick = 0
    private var texPersianRug = 0
    private var texDarkWood = 0
    private var texDarkConcrete = 0
    private var texAmberGrid = 0
    private var texRuinedStone = 0
    // Detailed brick-built car & motorcycle textures
    private var texStudPlate = 0
    private var texCarGrille = 0
    private var texTireTread = 0
    private var texTechnicBeam = 0
    private var texShangChiTorso = 0
    private var texShangChiFace = 0
    private var texShangChiLegs = 0
    private var texNamorTorso = 0
    private var texNamorFace = 0
    private var texNamorLegsTalokan = 0
    private var texNamorLegsClassic = 0
    private var texBeastFur = 0
    private var texBeastFace = 0
    private var texBeastFaceGlasses = 0
    // Peggy Carter NPC textures (strictly NPC, NOT playable!)
    private var texPeggyFace = 0
    private var texPeggyTorso = 0
    private var texPeggyLegs = 0
    // Act 4 new heroes & John Walker NPC textures
    private var texAntManTorso = 0
    private var texAntManFace = 0
    private var texAntManLegs = 0
    private var texBuckyTorso = 0
    private var texBuckyFace = 0
    private var texAvaTorso = 0
    private var texAvaFace = 0
    private var texYelenaTorso = 0
    private var texYelenaFace = 0
    private var texJohnWalkerTorso = 0
    // Cyclops (90s Jim Lee LEGO) textures
    private var texCyclopsFace = 0
    private var texCyclopsTorso = 0
    private var texCyclopsLegs = 0
    // New authentic LEGO Marvel Super Heroes BigFig textures
    private var texThanosFace = 0
    private var texThanosArmor = 0
    private var texThanosShorts = 0
    // 11 new classic LEGO minifigure textures
    private var texLokiFace = 0; private var texLokiBody = 0; private var texLokiLegs = 0
    private var texGhostFace = 0; private var texGhostBody = 0; private var texGhostLegs = 0
    private var texMoonFace = 0; private var texMoonBody = 0; private var texMoonLegs = 0
    private var texTomFace = 0; private var texTomBody = 0; private var texTomLegs = 0
    private var texAndrewFace = 0; private var texAndrewBody = 0; private var texAndrewLegs = 0
    private var texMilesFace = 0; private var texMilesBody = 0; private var texMilesLegs = 0
    private var texStrangeFace = 0; private var texStrangeBody = 0; private var texStrangeLegs = 0
    private var texKangFace = 0; private var texKangBody = 0; private var texKangLegs = 0
    private var texNightFace = 0; private var texNightBody = 0; private var texNightLegs = 0
    private var texMystiqueFace = 0; private var texMystiqueBody = 0; private var texMystiqueLegs = 0
    private var texShuriFace = 0; private var texShuriBody = 0; private var texShuriLegs = 0
    private var texHulkFace = 0
    private var texHulkChest = 0
    private var texHulkShorts = 0
    private var texRedHulkFace = 0
    private var texRedHulkChest = 0
    private var texMaestroFace = 0
    private var texMaestroChest = 0
    private var texMaestroShorts = 0
    private var texVenomFace = 0
    private var texVenomChest = 0
    private var texThingBigFace = 0
    private var texThingBigChest = 0
    private var texThingBigShorts = 0
    private var texBeastBigFace = 0
    private var texBeastBigFaceGlasses = 0
    private var texBeastBigChest = 0
    private var texBeastBigShorts = 0
    private var texGroundCrack = 0
    // 3 Custom LEGO Citizen NPC procedural textures
    private var texCitGuyFace = 0
    private var texCitGuyBody = 0
    private var texCitGuyLegs = 0
    private var texCitGirlFace = 0
    private var texCitGirlBody = 0
    private var texCitGirlLegs = 0
    private var texCitCopFace = 0
    private var texCitCopBody = 0
    private var texCitCopLegs = 0
    // Battleworld high-res procedural textures
    private var texBwWater = 0
    private var texBwStone = 0
    private var texBwSand = 0
    private var texBwCyber = 0
    private var texBwSymbiote = 0
    private var texBwGround = 0
    private var texBwLava = 0
    private var texBwSpiderWeb = 0
    private var texBwShield = 0
    private var texBwLeafRealistic = 0
    private var texBwMountain = 0
    private var texBwRuins = 0
    private var texBwMtnGreen = 0
    private var texBwMtnDesert = 0
    private var texBwMtnSnow = 0
    private var texBwMtnVolcanic = 0
    private var texBwRoofSlate = 0
    private var texBwGrassLush = 0
    private var texBwDesertSand = 0
    private var texBwStoneCity = 0
    private var texBwSnowGround = 0
    private var texBwVolcanicGround = 0
    private var texBwDeadlandsGround = 0
    // Bounded LRU cache of custom GLB models + async background loader (zero GL-thread stutter)
    private val glbCache = LinkedHashMap<String, GlbGpuModel>(4, 0.75f, true)
    private val glbAnimator = GlbAnimator()
    private val glbBgExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "GlbLoaderIO").apply { isDaemon = true }
    }
    @Volatile private var loadingGlbPath: String? = null
    @Volatile private var readyGlbCpu: Pair<String, GlbCpuModel>? = null
    @Volatile private var failedGlbPath: String? = null
    private var glbFrameCounter = 0L
    private var lastRenderedGlbPath: String? = null
    private var lastRenderedRigMode: String? = null

    // Pre-allocated matrices (zero GC pressure!)
    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val playerMat = FloatArray(16)
    private val torsoMat = FloatArray(16)
    private val tempMat = FloatArray(16)
    private val glbDrawMat = FloatArray(16)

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
            figTorsoMesh = MinifigMeshes.buildTorso()
            figHeadMesh = MinifigMeshes.buildHead()
            figHandMesh = MinifigMeshes.buildHand()
            figLegMesh = MinifigMeshes.buildLeg()
            minifigArmL = MinifigMeshes.buildArm(-1f)
            minifigArmR = MinifigMeshes.buildArm(1f)
            minifigWavyHair = MinifigMeshes.buildWavyHair()
            minifigClassicHair = MinifigMeshes.buildClassicHair()
            minifigLokiHair = MinifigMeshes.buildLokiHair()
            minifigLokiHornL = MinifigMeshes.buildLokiHorn(-1f)
            minifigLokiHornR = MinifigMeshes.buildLokiHorn(1f)
            minifigHood = MinifigMeshes.buildHood()
            minifigFlameInner = MinifigMeshes.buildGhostRiderFlamesInner()
            minifigFlameOuter = MinifigMeshes.buildGhostRiderFlamesOuter()
            minifigKangHelmet = MinifigMeshes.buildKangHelmet()
            minifigHighCollar = MinifigMeshes.buildHighCollar()
            minifigCape = MinifigMeshes.buildCape()
            minifigMoonCrescent = MinifigMeshes.buildCrescent()
            minifigBackwardCap = MinifigMeshes.buildBackwardCap()
            minifigBraidsL = MinifigMeshes.buildBraidedPigtail(-1f)
            minifigBraidsR = MinifigMeshes.buildBraidedPigtail(1f)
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
            coneMesh = MeshBuilders.buildCone(slices = 24)
            gableRoofMesh = MeshBuilders.buildGableRoof()
            horizonRing = MeshBuilders.buildHorizonCylinder(slices = 32)
            mountainGreenMesh = MeshBuilders.buildSculptedMountain(rings = 22, slices = 40, variant = 0)
            mountainDesertMesh = MeshBuilders.buildSculptedMountain(rings = 22, slices = 40, variant = 1)
            mountainSnowMesh = MeshBuilders.buildSculptedMountain(rings = 22, slices = 40, variant = 2)
            hillMesh = MeshBuilders.buildSculptedHill(rings = 14, slices = 28)
            rockMesh = MeshBuilders.buildSculptedRock(stacks = 10, slices = 18, seed = 3)
            islandMesh = MeshBuilders.buildOrganicIsland(slices = 44)
            smoothCylMesh = MeshBuilders.buildSmoothCylinder(slices = 28)
            bigFigTorsoMesh = BigFigMeshes.buildTorso()
            bigFigPelvisMesh = BigFigMeshes.buildPelvis()
            bigFigLegShortsL = BigFigMeshes.buildLegShorts(-1f)
            bigFigLegShortsR = BigFigMeshes.buildLegShorts(1f)
            bigFigLegLowerL = BigFigMeshes.buildLegLowerAndFoot(-1f)
            bigFigLegLowerR = BigFigMeshes.buildLegLowerAndFoot(1f)
            bigFigArmL = BigFigMeshes.buildArm(-1f)
            bigFigArmR = BigFigMeshes.buildArm(1f)
            bigFigHandL = BigFigMeshes.buildHand(-1f)
            bigFigHandR = BigFigMeshes.buildHand(1f)
            bigFigHeadMesh = BigFigMeshes.buildHead()
            bigFigHairMesh = BigFigMeshes.buildHair()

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
            texLeafGreen = ProceduralTextures.createLeafClusterTexture(withered = false)
            texLeafWithered = ProceduralTextures.createLeafClusterTexture(withered = true)
            texBark = ProceduralTextures.createBarkTexture()
            texRustyBarrel = ProceduralTextures.createRustyBarrelTexture()
            texRedBrick = ProceduralTextures.createRedBrickTexture()
            texPersianRug = ProceduralTextures.createPersianRugTexture()
            texDarkWood = ProceduralTextures.createDarkWoodFloorTexture()
            texDarkConcrete = ProceduralTextures.createDarkConcreteFloorTexture()
            texAmberGrid = ProceduralTextures.createAmberGridTexture()
            texRuinedStone = ProceduralTextures.createRuinedStoneTexture()
            texStudPlate = ProceduralTextures.createStudPlateTexture()
            texCarGrille = ProceduralTextures.createCarGrilleTexture()
            texTireTread = ProceduralTextures.createTireTreadTexture()
            texTechnicBeam = ProceduralTextures.createTechnicBeamTexture()
            texShangChiTorso = ProceduralTextures.createShangChiTorsoTexture()
            texShangChiFace = ProceduralTextures.createShangChiFaceTexture()
            texShangChiLegs = ProceduralTextures.createShangChiLegAtlasTexture()
            texNamorTorso = ProceduralTextures.createNamorTorsoTexture()
            texNamorFace = ProceduralTextures.createNamorFaceTexture()
            texNamorLegsTalokan = ProceduralTextures.createNamorLegAtlasTexture(classicGreen = false)
            texNamorLegsClassic = ProceduralTextures.createNamorLegAtlasTexture(classicGreen = true)
            texBeastFur = ProceduralTextures.createBeastFurTexture()
            texBeastFace = ProceduralTextures.createBeastFaceTexture(withGlasses = false)
            texBeastFaceGlasses = ProceduralTextures.createBeastFaceTexture(withGlasses = true)
            texPeggyFace = ProceduralTextures.createPeggyFaceTexture()
            texPeggyTorso = ProceduralTextures.createPeggyTorsoTexture()
            texPeggyLegs = ProceduralTextures.createPeggyLegAtlasTexture()
            texAntManTorso = ProceduralTextures.createAntManTorsoTexture()
            texAntManFace = ProceduralTextures.createAntManHelmetFaceTexture()
            texAntManLegs = ProceduralTextures.createAntManLegAtlasTexture()
            texBuckyTorso = ProceduralTextures.createBuckyTorsoTexture()
            texBuckyFace = ProceduralTextures.createBuckyFaceTexture()
            texAvaTorso = ProceduralTextures.createAvaStarrTorsoTexture()
            texAvaFace = ProceduralTextures.createAvaStarrFaceTexture()
            texYelenaTorso = ProceduralTextures.createYelenaTorsoTexture()
            texYelenaFace = ProceduralTextures.createYelenaFaceTexture()
            texJohnWalkerTorso = ProceduralTextures.createJohnWalkerTorsoTexture()
            texCyclopsFace = ProceduralTextures.createCyclopsFaceTexture()
            texCyclopsTorso = ProceduralTextures.createCyclopsTorsoTexture()
            texCyclopsLegs = ProceduralTextures.createCyclopsLegAtlasTexture()
            texThanosFace = BigFigTextures.createThanosFaceTexture()
            texThanosArmor = BigFigTextures.createThanosArmorTexture()
            texThanosShorts = BigFigTextures.createThanosShortsTexture()
            texHulkFace = BigFigTextures.createHulkFaceTexture()
            texHulkChest = BigFigTextures.createHulkChestTexture()
            texHulkShorts = BigFigTextures.createHulkShortsTexture()
            texRedHulkFace = BigFigTextures.createRedHulkFaceTexture()
            texRedHulkChest = BigFigTextures.createRedHulkChestTexture()
            texMaestroFace = BigFigTextures.createMaestroFaceTexture()
            texMaestroChest = BigFigTextures.createMaestroChestTexture()
            texMaestroShorts = BigFigTextures.createMaestroShortsTexture()
            texVenomFace = BigFigTextures.createVenomFaceTexture()
            texVenomChest = BigFigTextures.createVenomChestTexture()
            texThingBigFace = BigFigTextures.createThingFaceTexture()
            texThingBigChest = BigFigTextures.createThingChestTexture()
            texThingBigShorts = BigFigTextures.createThingShortsTexture()
            texBeastBigFace = BigFigTextures.createBeastFaceTexture(glasses = false)
            texBeastBigFaceGlasses = BigFigTextures.createBeastFaceTexture(glasses = true)
            texBeastBigChest = BigFigTextures.createBeastChestTexture()
            texBeastBigShorts = BigFigTextures.createBeastShortsTexture()
            texGroundCrack = BigFigTextures.createGroundCrackTexture()
            texLokiFace = NewHeroesTextures.createLokiFace()
            texLokiBody = NewHeroesTextures.createLokiBody()
            texLokiLegs = NewHeroesTextures.createLokiLegs()
            texGhostFace = NewHeroesTextures.createGhostRiderFace()
            texGhostBody = NewHeroesTextures.createGhostRiderBody()
            texGhostLegs = NewHeroesTextures.createGhostRiderLegs()
            texMoonFace = NewHeroesTextures.createMoonKnightFace()
            texMoonBody = NewHeroesTextures.createMoonKnightBody()
            texMoonLegs = NewHeroesTextures.createMoonKnightLegs()
            texTomFace = NewHeroesTextures.createTomSpiderFace()
            texTomBody = NewHeroesTextures.createTomSpiderBody()
            texTomLegs = NewHeroesTextures.createTomSpiderLegs()
            texAndrewFace = NewHeroesTextures.createAndrewSpiderFace()
            texAndrewBody = NewHeroesTextures.createAndrewSpiderBody()
            texAndrewLegs = NewHeroesTextures.createAndrewSpiderLegs()
            texMilesFace = NewHeroesTextures.createMilesSpiderFace()
            texMilesBody = NewHeroesTextures.createMilesSpiderBody()
            texMilesLegs = NewHeroesTextures.createMilesSpiderLegs()
            texStrangeFace = NewHeroesTextures.createStrangeFace()
            texStrangeBody = NewHeroesTextures.createStrangeBody()
            texStrangeLegs = NewHeroesTextures.createStrangeLegs()
            texKangFace = NewHeroesTextures.createKangFace()
            texKangBody = NewHeroesTextures.createKangBody()
            texKangLegs = NewHeroesTextures.createKangLegs()
            texNightFace = NewHeroesTextures.createNightcrawlerFace()
            texNightBody = NewHeroesTextures.createNightcrawlerBody()
            texNightLegs = NewHeroesTextures.createNightcrawlerLegs()
            texMystiqueFace = NewHeroesTextures.createMystiqueFace()
            texMystiqueBody = NewHeroesTextures.createMystiqueBody()
            texMystiqueLegs = NewHeroesTextures.createMystiqueLegs()
            texShuriFace = NewHeroesTextures.createShuriFace()
            texShuriBody = NewHeroesTextures.createShuriBody()
            texShuriLegs = NewHeroesTextures.createShuriLegs()
            texCitGuyFace = CitizenTextures.createRaglanGuyFace()
            texCitGuyBody = CitizenTextures.createRaglanGuyBody()
            texCitGuyLegs = CitizenTextures.createRaglanGuyLegs()
            texCitGirlFace = CitizenTextures.createYellowCapGirlFace()
            texCitGirlBody = CitizenTextures.createYellowCapGirlBody()
            texCitGirlLegs = CitizenTextures.createYellowCapGirlLegs()
            texCitCopFace = CitizenTextures.createPoliceFace()
            texCitCopBody = CitizenTextures.createPoliceBody()
            texCitCopLegs = CitizenTextures.createPoliceLegs()
            texBwWater = BattleworldTextures.createWaterTexture()
            texBwStone = BattleworldTextures.createStoneCastleTexture()
            texBwSand = BattleworldTextures.createSandstonePyramidTexture()
            texBwCyber = BattleworldTextures.createCyberNeonTowerTexture()
            texBwSymbiote = BattleworldTextures.createSymbioteTendrilTexture()
            texBwGround = BattleworldTextures.createGroundBiomeTexture()
            texBwLava = BattleworldTextures.createLavaFlowTexture()
            texBwSpiderWeb = BattleworldTextures.createSpiderWebFacadeTexture()
            texBwShield = BattleworldTextures.createShieldWallTexture()
            texBwLeafRealistic = BattleworldTextures.createRealisticTreeLeafTexture()
            texBwMountain = BattleworldTextures.createMountainRockTexture()
            texBwRuins = BattleworldTextures.createRuinedFacadeTexture()
            texBwMtnGreen = BattleworldTextures.createMountainGreenTexture()
            texBwMtnDesert = BattleworldTextures.createMountainDesertTexture()
            texBwMtnSnow = BattleworldTextures.createMountainAlpineSnowTexture()
            texBwMtnVolcanic = BattleworldTextures.createMountainVolcanicTexture()
            texBwRoofSlate = BattleworldTextures.createRoofSlateTexture()
            texBwGrassLush = BattleworldTextures.createBiomeGrassTexture()
            texBwDesertSand = BattleworldTextures.createBiomeDesertTexture()
            texBwStoneCity = BattleworldTextures.createBiomeStoneCityTexture()
            texBwSnowGround = BattleworldTextures.createBiomeSnowTexture()
            texBwVolcanicGround = BattleworldTextures.createBiomeVolcanicTexture()
            texBwDeadlandsGround = BattleworldTextures.createBiomeDeadlandsTexture()
            // Clear stale GPU GLB handles after EGL context recreation
            glbCache.clear()
            loadingGlbPath = null
            readyGlbCpu = null
            failedGlbPath = null
            lastRenderedGlbPath = null
            lastRenderedRigMode = null
            glbAnimator.resetThrottle()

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

            glbFrameCounter++
            // 1. Evict any deleted custom GLB models cleanly on the GL thread
            var evictPath = engine.pollGlbEvictPath()
            while (evictPath != null) {
                glbCache.remove(evictPath)?.release()
                if (readyGlbCpu?.first == evictPath) readyGlbCpu = null
                if (loadingGlbPath == evictPath) loadingGlbPath = null
                if (failedGlbPath == evictPath) failedGlbPath = null
                if (lastRenderedGlbPath == evictPath) lastRenderedGlbPath = null
                evictPath = engine.pollGlbEvictPath()
            }

            // 2. Upload asynchronously parsed GLB CPU payload to GPU on the GL thread
            val ready = readyGlbCpu
            if (ready != null) {
                readyGlbCpu = null
                val (rPath, rCpu) = ready
                if (File(rPath).exists()) {
                    val prev = glbCache.remove(rPath)
                    prev?.release()
                    val uploaded = GlbLoader.uploadToGpu(rCpu, rPath)
                    uploaded.lastUsedFrame = glbFrameCounter
                    glbCache[rPath] = uploaded
                    while (glbCache.size > 3) {
                        val oldestKey = glbCache.keys.firstOrNull() ?: break
                        if (oldestKey == engine.activeGlbFilePath) break
                        glbCache.remove(oldestKey)?.release()
                    }
                    glbAnimator.resetThrottle()
                    lastRenderedGlbPath = null
                }
                if (engine.pendingGlbLoadPath == rPath) {
                    engine.pendingGlbLoadPath = null
                }
            }

            // 3. Dispatch non-blocking background CPU parse when a GLB is requested or restored
            val pendingGlb = engine.pendingGlbLoadPath
            if (pendingGlb != null) failedGlbPath = null
            val wantGlb = pendingGlb ?: if (engine.selectedCharacter == PlayableCharacter.CUSTOM_GLB) {
                engine.activeGlbFilePath
            } else null
            if (wantGlb != null) {
                val cached = glbCache[wantGlb]
                if (cached != null) {
                    cached.lastUsedFrame = glbFrameCounter
                    if (engine.pendingGlbLoadPath == wantGlb) engine.pendingGlbLoadPath = null
                } else if (loadingGlbPath != wantGlb && failedGlbPath != wantGlb) {
                    loadingGlbPath = wantGlb
                    val pathCopy = wantGlb
                    glbBgExecutor.execute {
                        val f = File(pathCopy)
                        val cpu = if (f.exists()) GlbLoader.loadFromFile(f, f.nameWithoutExtension) else null
                        if (cpu != null) {
                            readyGlbCpu = pathCopy to cpu
                        } else {
                            failedGlbPath = pathCopy
                        }
                        if (loadingGlbPath == pathCopy) loadingGlbPath = null
                    }
                }
            }

            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

            val aspect = viewWidth.toFloat() / viewHeight.toFloat()
            val farPlane = when (engine.activeZone) {
                GameZone.SPACE -> 6500f
                GameZone.BATTLEWORLD_SURFACE -> 4200f
                else -> 1200f
            }
            val nearPlane = if (engine.activeZone == GameZone.BATTLEWORLD_SURFACE) 0.85f else 0.5f
            Matrix.perspectiveM(projMat, 0, engine.camFov, aspect, nearPlane, farPlane)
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
                GameZone.AVENGERS_INTERIOR -> {
                    drawAvengersInterior()
                    drawAvengersInteriorEffects()
                }
                GameZone.EARTH_10005_MANSION -> {
                    drawSkyDome(skyMode = 0f)
                    drawHorizonBackdrop(texHorizonLatveria, radius = 385f, height = 152f, yBase = -26f, tr = 0.72f, tg = 0.68f, tb = 0.74f, alpha = 0.92f)
                    drawXMansionSkyPlanet()
                    drawXMansionExterior()
                    drawXMansionEffects()
                }
                GameZone.X_MANSION_INTERIOR -> {
                    drawXMansionInteriorDestroyed()
                    drawXMansionInteriorEffects()
                }
                GameZone.SENTINEL_ZONE -> {
                    drawSkyDome(skyMode = 2f)
                    drawHorizonBackdrop(texHorizonLatveria, radius = 385f, height = 165f, yBase = -26f, tr = 0.56f, tg = 0.50f, tb = 0.46f, alpha = 0.95f)
                    drawSentinelZone()
                    drawSentinelEffects()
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
                GameZone.STEVE_HOUSE_INTERIOR -> {
                    drawSteveHouseInterior()
                    drawSteveHouseEffects()
                }
                GameZone.BIG_SHIP_INTERIOR -> {
                    drawBigShipInterior()
                    drawBigShipEffects()
                }
                GameZone.BATTLEWORLD_SURFACE -> {
                    val bwSky = if (engine.playerZ > BattleworldLayout.SHIELD_Z + 18f) 6f else 5f
                    drawSkyDome(skyMode = bwSky)
                    drawBattleworldWorld()
                    drawBattleworldEffects()
                }
                GameZone.EARTH_1127_CITY -> {
                    drawSkyDome(skyMode = 0f)
                    drawHorizonBackdrop(texHorizon1127, radius = 395f, height = 165f, yBase = -32f, tr = 0.96f, tg = 0.84f, tb = 0.82f, alpha = 0.92f)
                    drawCollidingPlanet()
                    drawWorldLit()
                    drawTransparentEffects()
                }
            }
            drawCitizensAndBattleFighters()
        } catch (t: Throwable) {
            Log.e("GameRenderer", "onDrawFrame error", t)
        }
    }

    private fun drawSkyDome(skyMode: Float) {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        skyShader.use()
        val skyScale = if (skyMode > 4.5f) 3600f else if (skyMode > 3.5f) 5200f else 860f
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

        // 8. Launching Rocket, Driven/Parked Vehicle OR Selected playable character minifigure
        drawParkedVehicleIfExternal(GameZone.EARTH_1127_CITY)
        if (engine.rocketLaunching) {
            drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
        } else if (engine.isDrivingVehicle) {
            drawDrivenPlayerVehicle()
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
        for ((idx, pr) in Earth828Layout.planters.withIndex()) {
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, pr.r, pr.g, pr.b)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pr.x, pr.y, pr.z)
            Matrix.scaleM(modelMat, 0, pr.sx, pr.sy, pr.sz)
            uploadWorldAndDraw(boxMesh)
            // Organic layered branching tree with alpha-cutout leaf cluster cards
            drawOrganicTree(pr.x, pr.y + pr.sy * 0.45f, pr.z, scale = 0.95f + (idx % 3) * 0.14f, yawDeg = (idx * 57f) % 360f, withered = false, inBarrel = false)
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

        // 3b. Steve Rogers' cozy suburban house to the LEFT (-X) of Baxter Building!
        drawSteveRogersHouseExterior()

        // 5b. Parked drivable Fantasticar outside the Baxter Building + Rocket Launch Pad in Free Roam!
        if (!engine.isFlyingFantasticar) {
            drawFantasticar(engine.parkedFantasticarX, 1.0f, engine.parkedFantasticarZ, yawDeg = 152f, flying = false)
        }
        // Act 3 Step 6: All 6 team members gathered beside the Fantasticar for takeoff to Tierra-616!
        if (engine.phase == GamePhase.PLAYING && engine.missionAct == 3 && engine.storyStep == 6 && !engine.isFlyingFantasticar) {
            val bob = sin(engine.timeSeconds * 2.2f) * 0.02f
            val sx = engine.parkedFantasticarX
            val sz = engine.parkedFantasticarZ
            val teamOffsets = listOf(
                Triple(PlayableCharacter.DR_DOOM, sx - 4.4f, sz + 1.8f),
                Triple(PlayableCharacter.BEN_GRIMM, sx - 5.8f, sz - 0.8f),
                Triple(PlayableCharacter.SUE_STORM, sx + 4.0f, sz + 1.6f),
                Triple(PlayableCharacter.JOHNNY_STORM, sx + 5.6f, sz - 0.8f),
                Triple(PlayableCharacter.STEVE_ROGERS, sx + 2.4f, sz + 4.0f),
                Triple(PlayableCharacter.REED_RICHARDS, sx - 1.8f, sz + 4.1f)
            )
            for ((hero, hx, hz) in teamOffsets) {
                if (hero == engine.selectedCharacter) continue
                val yaw = atan2(engine.playerX - hx, engine.playerZ - hz) * Math3D.RAD_TO_DEG
                drawNpcMinifig(hero, 0, hx, 0f, hz, yaw, bob)
            }
        }
        if (engine.phase == GamePhase.FREE_ROAM) {
            SpaceLayout.rocketPads[GameZone.EARTH_828_CITY]?.let { pad ->
                drawRocketPad(pad.x, pad.z, showRocket = !engine.rocketLaunching)
            }
        }

        // 6. Launching Rocket, soaring Fantasticar, Driven/Parked Vehicle, OR selected playable minifigure
        drawParkedVehicleIfExternal(GameZone.EARTH_828_CITY)
        when {
            engine.rocketLaunching -> {
                drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
            }
            engine.isFlyingFantasticar -> {
                drawFantasticar(engine.playerX, engine.playerY, engine.playerZ, engine.playerYaw, flying = true)
            }
            engine.isDrivingVehicle -> {
                drawDrivenPlayerVehicle()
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
        val spin = (engine.timeSeconds * 210f) % 360f
        for (c in cars) {
            if (c.exploded) continue
            if (engine.isDrivingVehicle && c === engine.parkedVehicle) continue
            val bob = if (c.flying) sin(engine.timeSeconds * 2.8f + c.bobPhase) * 0.28f else 0f
            val yaw = c.yawOverrideDeg ?: when {
                c.axisX && c.dir > 0f -> 90f
                c.axisX -> -90f
                c.dir > 0f -> 0f
                else -> 180f
            }
            val wheelSpin = if (c.isPlayerParked || c.speed == 0f) 0f else spin
            if (c.vehicleKind == VehicleKind.TURBO_BIKE && !c.flying) {
                val col = c.vehicleKind.skinColors[c.skinIndex.coerceIn(0, c.vehicleKind.skinColors.lastIndex)]
                val br = ((col shr 16) and 0xFF) / 255f
                val bg = ((col shr 8) and 0xFF) / 255f
                val bb = (col and 0xFF) / 255f
                drawDetailedTurboBike(c.x, c.y - 0.72f + bob, c.z, yaw, br, bg, bb, wheelSpin, 0f, withDriver = false)
            } else {
                val useLavenderSkin = c.isPlayerParked || (c.skinIndex == 0 && !modernStyle)
                val br = if (c.isPlayerParked) c.r else if (useLavenderSkin) 0.87f else c.r
                val bg = if (c.isPlayerParked) c.g else if (useLavenderSkin) 0.78f else c.g
                val bb = if (c.isPlayerParked) c.b else if (useLavenderSkin) 0.92f else c.b
                drawDetailedClassicCar(
                    c.x, c.y - 0.72f + bob, c.z, yaw,
                    br, bg, bb,
                    wheelSpinDeg = if (c.flying) 0f else wheelSpin,
                    flying = c.flying,
                    withDriver = false
                )
            }
        }
    }

    private fun drawParkedVehicleIfExternal(zone: GameZone) {
        val pv = engine.parkedVehicle ?: return
        if (engine.parkedVehicleZone != zone) return
        if (engine.isDrivingVehicle) return
        // Avoid double-drawing if this exact instance lives inside trafficCars or trafficCars616
        if (zone == GameZone.EARTH_828_CITY && engine.trafficCars.any { it === pv }) return
        if (zone == GameZone.EARTH_616_CITY && engine.trafficCars616.any { it === pv }) return
        val yaw = pv.yawOverrideDeg ?: 0f
        if (pv.vehicleKind == VehicleKind.TURBO_BIKE) {
            drawDetailedTurboBike(pv.x, pv.y - 0.72f, pv.z, yaw, pv.r, pv.g, pv.b, 0f, 0f, withDriver = false)
        } else {
            drawDetailedClassicCar(pv.x, pv.y - 0.72f, pv.z, yaw, pv.r, pv.g, pv.b, 0f, flying = false, withDriver = false)
        }
    }

    private fun drawDrivenPlayerVehicle() {
        val kind = engine.drivingVehicleKind
        val skinHex = kind.skinColors[engine.drivingVehicleSkin.coerceIn(0, kind.skinColors.lastIndex)]
        val br = ((skinHex shr 16) and 0xFF) / 255f
        val bg = ((skinHex shr 8) and 0xFF) / 255f
        val bb = (skinHex and 0xFF) / 255f
        if (kind == VehicleKind.TURBO_BIKE) {
            drawDetailedTurboBike(
                engine.playerX, engine.playerY, engine.playerZ,
                engine.playerYaw, br, bg, bb,
                engine.wheelSpinDeg, engine.drivingSteerTilt,
                withDriver = true
            )
        } else {
            drawDetailedClassicCar(
                engine.playerX, engine.playerY, engine.playerZ,
                engine.playerYaw, br, bg, bb,
                engine.wheelSpinDeg, flying = false,
                withDriver = true
            )
        }
    }

    /** Helper to draw a box in local vehicle frame (playerMat = vehicle world matrix) */
    private fun drawLocalBox(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float) {
        Matrix.translateM(tempMat, 0, playerMat, 0, lx, ly, lz)
        Matrix.scaleM(modelMat, 0, tempMat, 0, sx, sy, sz)
        uploadWorldAndDraw(boxMesh)
    }

    private fun drawLocalCylX(lx: Float, ly: Float, lz: Float, radius: Float, width: Float, rotDeg: Float = 0f) {
        Matrix.translateM(tempMat, 0, playerMat, 0, lx, ly, lz)
        Matrix.rotateM(tempMat, 0, 90f, 0f, 0f, 1f)
        if (rotDeg != 0f) Matrix.rotateM(tempMat, 0, rotDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, radius * 2f, width, radius * 2f)
        uploadWorldAndDraw(limbMesh)
    }

    private fun drawLocalWheel(lx: Float, ly: Float, lz: Float, tireR: Float, tireW: Float, spinDeg: Float, hubColorYellow: Boolean = false, hubPinRed: Boolean = false) {
        // Outer grooved black rubber tire
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texTireTread)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 2f, 1f)
        GLES20.glUniform3f(wColor, 0.90f, 0.90f, 0.94f)
        GLES20.glUniform1f(wSpecStr, 0.22f)
        GLES20.glUniform1f(wSpecPow, 12f)
        drawLocalCylX(lx, ly, lz, tireR, tireW, spinDeg)

        // Multi-spoke metallic silver rim face
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.92f)
        GLES20.glUniform1f(wSpecPow, 56f)
        GLES20.glUniform3f(wColor, 0.84f, 0.87f, 0.90f)
        drawLocalCylX(lx, ly, lz, tireR * 0.62f, tireW * 1.04f, spinDeg)

        // Recessed inner rim & axle spokes
        GLES20.glUniform3f(wColor, 0.22f, 0.24f, 0.28f)
        drawLocalCylX(lx, ly, lz, tireR * 0.44f, tireW * 1.07f, spinDeg)
        GLES20.glUniform3f(wColor, 0.86f, 0.88f, 0.92f)
        for (sp in 0 until 3) {
            Matrix.translateM(tempMat, 0, playerMat, 0, lx, ly, lz)
            Matrix.rotateM(tempMat, 0, spinDeg + sp * 60f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tireW * 1.09f, tireR * 1.04f, tireR * 0.14f)
            uploadWorldAndDraw(boxMesh)
        }
        // Center axle hub / Technic pin accent
        when {
            hubColorYellow -> GLES20.glUniform3f(wColor, 0.96f, 0.82f, 0.12f)
            hubPinRed -> GLES20.glUniform3f(wColor, 0.86f, 0.16f, 0.16f)
            else -> GLES20.glUniform3f(wColor, 0.16f, 0.18f, 0.22f)
        }
        drawLocalCylX(lx, ly, lz, tireR * 0.20f, tireW * 1.14f, spinDeg)
    }

    /**
     * Ultra-detailed brick-built Auto Clásico matching all 6 user screenshots:
     * Pastel lavender (or selected skin) studded body, gray skirt/bumpers, split 2x2 louvered silver grille,
     * round translucent white headlights, black ball-tipped radio antenna, sculpted doors with handles,
     * wing mirrors on gray brackets, smoked amber wrap-around glass, visible interior seats/steering wheel/shifter,
     * white studded roof frame, tall red vertical rear taillights, black Technic underside rails & axle blocks,
     * and 4 grooved rubber tires with multi-spoke silver rims.
     */
    private fun drawDetailedClassicCar(
        x: Float, y: Float, z: Float, yawDeg: Float,
        bodyR: Float, bodyG: Float, bodyB: Float,
        wheelSpinDeg: Float, flying: Boolean, withDriver: Boolean
    ) {
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, x, y, z)
        Matrix.rotateM(playerMat, 0, yawDeg, 0f, 1f, 0f)

        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1f(wSpecStr, 0.65f)
        GLES20.glUniform1f(wSpecPow, 42f)

        // 1. Underside black Technic parallel chassis rails + axle blocks (matching bottom screenshot!)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texTechnicBeam)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1.5f, 1f)
        GLES20.glUniform3f(wColor, 0.90f, 0.90f, 0.94f)
        drawLocalBox(-0.62f, 0.34f, -1.12f, 0.24f, 0.16f, 2.0f)
        drawLocalBox( 0.62f, 0.34f, -1.12f, 0.24f, 0.16f, 2.0f)
        drawLocalBox(-0.62f, 0.34f,  1.12f, 0.24f, 0.16f, 2.0f)
        drawLocalBox( 0.62f, 0.34f,  1.12f, 0.24f, 0.16f, 2.0f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.10f, 0.11f, 0.13f)
        drawLocalBox(0f, 0.36f, -1.42f, 1.15f, 0.20f, 0.56f)
        drawLocalBox(0f, 0.36f,  1.42f, 1.15f, 0.20f, 0.56f)

        // 2. Continuous light-gray lower floor pan, side skirts & thick front/rear bumpers
        GLES20.glUniform3f(wColor, 0.78f, 0.80f, 0.82f)
        drawLocalBox(0f, 0.44f, 0f, 2.18f, 0.18f, 4.42f)
        drawLocalBox(0f, 0.56f,  2.42f, 2.38f, 0.34f, 0.36f) // Front bumper
        drawLocalBox(0f, 0.56f, -2.42f, 2.38f, 0.34f, 0.36f) // Rear bumper

        // 3. Main brick body shell (sides, doors, fenders)
        GLES20.glUniform3f(wColor, bodyR, bodyG, bodyB)
        drawLocalBox(0f, 0.88f,  1.62f, 2.24f, 0.72f, 1.56f) // Front hood block
        drawLocalBox(0f, 0.88f, -1.62f, 2.24f, 0.72f, 1.56f) // Rear trunk block
        // Sculpted side doors leaving open cabin interior
        drawLocalBox(-1.02f, 0.86f, 0f, 0.24f, 0.68f, 1.88f)
        drawLocalBox( 1.02f, 0.86f, 0f, 0.24f, 0.68f, 1.88f)
        // Subtle raised fender slope strips along hood flanks
        drawLocalBox(-0.98f, 1.24f, 1.66f, 0.28f, 0.18f, 1.46f)
        drawLocalBox( 0.98f, 1.24f, 1.66f, 0.28f, 0.18f, 1.46f)

        // Studded top plates on hood & rear trunk decklid (matching top screenshot!)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texStudPlate)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, (bodyR * 1.05f).coerceAtMost(1f), (bodyG * 1.05f).coerceAtMost(1f), (bodyB * 1.05f).coerceAtMost(1f))
        drawLocalBox(0f, 1.26f, 1.58f, 1.72f, 0.08f, 1.38f)
        // Rear decklid studded white plate + gray hinge bar
        GLES20.glUniform3f(wColor, 0.95f, 0.96f, 0.98f)
        drawLocalBox(0f, 1.26f, -1.80f, 1.52f, 0.09f, 0.96f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.72f, 0.74f, 0.78f)
        drawLocalBox(0f, 1.27f, -1.26f, 1.24f, 0.10f, 0.18f)

        // 4. Sculpted door handles & wing mirrors on gray brackets
        GLES20.glUniform3f(wColor, bodyR * 0.88f, bodyG * 0.88f, bodyB * 0.88f)
        drawLocalBox(-1.16f, 0.90f, -0.05f, 0.06f, 0.22f, 0.10f)
        drawLocalBox( 1.16f, 0.90f, -0.05f, 0.06f, 0.22f, 0.10f)
        // Wing mirrors on gray stalks
        GLES20.glUniform3f(wColor, 0.74f, 0.76f, 0.78f)
        drawLocalBox(-1.22f, 1.24f, 0.74f, 0.28f, 0.14f, 0.14f)
        drawLocalBox( 1.22f, 1.24f, 0.74f, 0.28f, 0.14f, 0.14f)
        GLES20.glUniform3f(wColor, 0.94f, 0.95f, 0.98f)
        drawLocalBox(-1.34f, 1.32f, 0.74f, 0.14f, 0.22f, 0.18f)
        drawLocalBox( 1.34f, 1.32f, 0.74f, 0.14f, 0.22f, 0.18f)

        // 5. Iconic black ball-tipped radio antenna on front-right cowl!
        GLES20.glUniform3f(wColor, 0.78f, 0.80f, 0.84f)
        drawLocalBox(0.84f, 1.34f, 0.96f, 0.16f, 0.16f, 0.16f)
        GLES20.glUniform3f(wColor, 0.08f, 0.09f, 0.11f)
        drawLocalBox(0.84f, 1.66f, 0.96f, 0.055f, 0.62f, 0.055f)
        Matrix.translateM(tempMat, 0, playerMat, 0, 0.84f, 1.98f, 0.96f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.13f, 0.13f, 0.13f)
        uploadWorldAndDraw(sphereLo)

        // 6. Front fascia: iconic split 2x2 louvered silver grille + round translucent headlights!
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCarGrille)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, 0.96f, 0.96f, 0.94f)
        drawLocalBox(0f, 0.92f, 2.42f, 1.38f, 0.56f, 0.12f)
        // Twin round headlights with chrome bezels
        GLES20.glUniform1f(wUseTex, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            GLES20.glUniform3f(wColor, 0.82f, 0.84f, 0.86f)
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.92f, 0.86f, 2.43f)
            Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.44f, 0.12f, 0.44f)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 1.0f, 0.98f, 0.90f)
            GLES20.glUniform3f(wEmissive, 0.65f, 0.62f, 0.48f)
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.92f, 0.86f, 2.46f)
            Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.34f, 0.10f, 0.34f)
            uploadWorldAndDraw(limbMesh)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 7. Rear fascia: studded trunk panel + 4 exposed round rear studs + tall vertical translucent red taillights!
        GLES20.glUniform3f(wColor, bodyR * 0.94f, bodyG * 0.94f, bodyB * 0.94f)
        drawLocalBox(0f, 0.92f, -2.41f, 1.62f, 0.46f, 0.12f)
        for (sx in floatArrayOf(-0.56f, -0.19f, 0.19f, 0.56f)) {
            Matrix.translateM(tempMat, 0, playerMat, 0, sx, 0.92f, -2.49f)
            Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.22f, 0.08f, 0.22f)
            uploadWorldAndDraw(limbMesh)
        }
        GLES20.glUniform3f(wColor, 0.96f, 0.16f, 0.16f)
        GLES20.glUniform3f(wEmissive, 0.72f, 0.08f, 0.08f)
        drawLocalBox(-0.98f, 0.98f, -2.42f, 0.26f, 0.62f, 0.18f)
        drawLocalBox( 0.98f, 0.98f, -2.42f, 0.26f, 0.62f, 0.18f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 8. Interior cabin: seats, dark steering wheel & center gear shift
        GLES20.glUniform3f(wColor, 0.36f, 0.30f, 0.28f)
        drawLocalBox(0f, 0.68f, -0.35f, 1.68f, 0.32f, 0.68f) // Rear bench
        GLES20.glUniform3f(wColor, 0.22f, 0.18f, 0.16f)
        Matrix.translateM(tempMat, 0, playerMat, 0, -0.45f, 1.18f, 0.54f)
        Matrix.rotateM(tempMat, 0, 62f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.34f, 0.34f, 0.34f)
        uploadWorldAndDraw(torusRingMesh)
        // Center gear lever
        GLES20.glUniform3f(wColor, 0.10f, 0.11f, 0.13f)
        drawLocalBox(0f, 1.05f, 0.30f, 0.08f, 0.36f, 0.08f)

        // 9. White studded roof frame with corner studs & center bar
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texStudPlate)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 0.5f)
        GLES20.glUniform3f(wColor, 0.96f, 0.96f, 0.98f)
        drawLocalBox(0f, 2.02f, -0.58f, 2.02f, 0.14f, 0.38f)
        drawLocalBox(0f, 2.02f,  0.42f, 2.02f, 0.14f, 0.34f)
        drawLocalBox(-0.88f, 2.02f, -0.08f, 0.26f, 0.14f, 1.18f)
        drawLocalBox( 0.88f, 2.02f, -0.08f, 0.26f, 0.14f, 1.18f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, bodyR, bodyG, bodyB)
        drawLocalBox(-0.88f, 1.88f, -0.08f, 0.16f, 0.16f, 0.96f)
        drawLocalBox( 0.88f, 1.88f, -0.08f, 0.16f, 0.16f, 0.96f)

        // Optional seated hero inside cabin when player is driving!
        if (withDriver) {
            val driverPose = PlayerRenderPose(
                x = x, y = y + 0.12f, z = z,
                yawDeg = yawDeg,
                leftArmPitch = -58f, rightArmPitch = -58f,
                leftLegPitch = 82f, rightLegPitch = 82f
            )
            drawPlayableHero(driverPose, engine.selectedCharacter, engine.selectedSkinIndex)
            // Restore vehicle matrix (drawPlayableHero mutates shared playerMat)
            Matrix.setIdentityM(playerMat, 0)
            Matrix.translateM(playerMat, 0, x, y, z)
            Matrix.rotateM(playerMat, 0, yawDeg, 0f, 1f, 0f)
        }

        // 10. Translucent smoked amber/brown wrap-around windshield, rear window & roof panel
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wAlpha, 0.56f)
        GLES20.glUniform3f(wColor, 0.38f, 0.26f, 0.14f)
        // Sloped front windshield
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.60f, 0.68f)
        Matrix.rotateM(tempMat, 0, -24f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 1.92f, 0.82f, 0.10f)
        uploadWorldAndDraw(boxMesh)
        // Sloped rear window
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.60f, -0.84f)
        Matrix.rotateM(tempMat, 0, 24f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 1.92f, 0.82f, 0.10f)
        uploadWorldAndDraw(boxMesh)
        // Smoked sunroof glass
        drawLocalBox(0f, 2.02f, -0.08f, 1.48f, 0.08f, 0.68f)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUniform1f(wAlpha, 1f)

        // 11. 4 Grooved rubber tires with multi-spoke silver rims (or glowing hover pods if flying!)
        if (!flying) {
            drawLocalWheel(-1.12f, 0.44f,  1.42f, 0.44f, 0.36f, wheelSpinDeg)
            drawLocalWheel( 1.12f, 0.44f,  1.42f, 0.44f, 0.36f, wheelSpinDeg)
            drawLocalWheel(-1.12f, 0.44f, -1.42f, 0.44f, 0.36f, wheelSpinDeg)
            drawLocalWheel( 1.12f, 0.44f, -1.42f, 0.44f, 0.36f, wheelSpinDeg)
        } else {
            GLES20.glUniform3f(wColor, 0.24f, 0.90f, 1.0f)
            GLES20.glUniform3f(wEmissive, 0.18f, 0.72f, 1.0f)
            for (hx in floatArrayOf(-0.98f, 0.98f)) {
                for (hz in floatArrayOf(-1.35f, 1.35f)) {
                    drawLocalBox(hx, 0.30f, hz, 0.46f, 0.14f, 0.54f)
                }
            }
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        }
    }

    /**
     * Ultra-detailed brick-built Moto Turbo matching all 6 user screenshots:
     * Bright orange (or selected skin) studded side fairing & upturned pointed rear tail cowl,
     * angled clear smoked windscreen, twin round side-by-side silver headlights, wide horizontal black handlebar,
     * twin yellow/gold telescopic front suspension forks, exposed silver/gray engine block with louver vent,
     * elongated black Technic rear swingarm with red/blue/yellow axle pins, dual angled silver rocket-style mufflers,
     * twin round translucent red taillights, and chunky grooved front/rear rubber tires with multi-spoke silver rims!
     */
    private fun drawDetailedTurboBike(
        x: Float, y: Float, z: Float, yawDeg: Float,
        bodyR: Float, bodyG: Float, bodyB: Float,
        wheelSpinDeg: Float, steerTilt: Float, withDriver: Boolean
    ) {
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, x, y, z)
        Matrix.rotateM(playerMat, 0, yawDeg, 0f, 1f, 0f)
        if (steerTilt != 0f) Matrix.rotateM(playerMat, 0, -steerTilt * 16f, 0f, 0f, 1f)

        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1f(wSpecStr, 0.72f)
        GLES20.glUniform1f(wSpecPow, 48f)

        // 1. Chunky grooved front & rear rubber tires with multi-spoke silver rims + yellow/red axle pins
        drawLocalWheel(0f, 0.56f,  1.24f, 0.56f, 0.44f, wheelSpinDeg, hubColorYellow = true)
        drawLocalWheel(0f, 0.56f, -1.16f, 0.56f, 0.50f, wheelSpinDeg, hubPinRed = true)

        // 2. Elongated black Technic rear swingarm with visible colored axle pins!
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texTechnicBeam)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1.2f, 1f)
        GLES20.glUniform3f(wColor, 0.90f, 0.92f, 0.96f)
        drawLocalBox(-0.34f, 0.56f, -0.72f, 0.14f, 0.20f, 1.16f)
        drawLocalBox( 0.34f, 0.56f, -0.72f, 0.14f, 0.20f, 1.16f)
        GLES20.glUniform1f(wUseTex, 0f)
        // Iconic colored Technic pins along swingarm & rear vertical tower
        GLES20.glUniform3f(wColor, 0.94f, 0.80f, 0.10f)
        drawLocalBox(-0.42f, 0.56f, -0.22f, 0.08f, 0.14f, 0.14f)
        drawLocalBox( 0.42f, 0.56f, -0.22f, 0.08f, 0.14f, 0.14f)
        drawLocalBox(-0.38f, 0.84f, -0.22f, 0.12f, 0.62f, 0.16f)
        drawLocalBox( 0.38f, 0.84f, -0.22f, 0.12f, 0.62f, 0.16f)
        GLES20.glUniform3f(wColor, 0.18f, 0.48f, 0.92f)
        drawLocalBox(-0.42f, 0.56f, -0.44f, 0.08f, 0.13f, 0.13f)
        drawLocalBox( 0.42f, 0.56f, -0.44f, 0.08f, 0.13f, 0.13f)
        drawLocalBox(-0.42f, 1.02f, -0.22f, 0.08f, 0.12f, 0.12f)
        GLES20.glUniform3f(wColor, 0.88f, 0.16f, 0.16f)
        drawLocalBox(-0.42f, 0.56f, -0.72f, 0.08f, 0.12f, 0.12f)
        drawLocalBox( 0.42f, 0.56f, -0.72f, 0.08f, 0.12f, 0.12f)

        // 3. Twin yellow/gold telescopic front suspension forks!
        GLES20.glUniform3f(wColor, 0.96f, 0.80f, 0.14f)
        for (side in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.32f, 0.92f, 1.02f)
            Matrix.rotateM(tempMat, 0, -24f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.14f, 0.86f, 0.14f)
            uploadWorldAndDraw(limbMesh)
            // Upper black clamp collar
            GLES20.glUniform3f(wColor, 0.12f, 0.14f, 0.17f)
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.32f, 1.24f, 0.88f)
            Matrix.rotateM(tempMat, 0, -24f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.20f, 0.22f, 0.20f)
            uploadWorldAndDraw(boxMesh)
            GLES20.glUniform3f(wColor, 0.96f, 0.80f, 0.14f)
        }

        // 4. Exposed silver/gray cylinder engine block + crank cover + orange lower louver bezel + belly skid plate
        GLES20.glUniform3f(wColor, 0.64f, 0.67f, 0.72f)
        drawLocalBox(0f, 0.92f, 0.06f, 0.68f, 0.66f, 0.82f)
        GLES20.glUniform3f(wColor, 0.84f, 0.86f, 0.90f)
        drawLocalCylX(0f, 0.94f, 0.06f, 0.22f, 0.78f, 0f)
        // Lower dark radiator louver framed in fairing color
        GLES20.glUniform3f(wColor, bodyR, bodyG, bodyB)
        drawLocalBox(0f, 0.56f, 0.12f, 0.74f, 0.22f, 0.52f)
        GLES20.glUniform3f(wColor, 0.16f, 0.18f, 0.21f)
        drawLocalBox(0f, 0.56f, 0.12f, 0.78f, 0.12f, 0.38f)

        // 5. Studded orange/skin-tinted front side fairings & angled nose cowl!
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texStudPlate)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, bodyR, bodyG, bodyB)
        drawLocalBox(-0.46f, 1.18f, 0.64f, 0.18f, 0.62f, 0.82f)
        drawLocalBox( 0.46f, 1.18f, 0.64f, 0.18f, 0.62f, 0.82f)
        GLES20.glUniform1f(wUseTex, 0f)
        // Nose cowl angled forward
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.38f, 1.24f)
        Matrix.rotateM(tempMat, 0, 18f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.76f, 0.28f, 0.74f)
        uploadWorldAndDraw(boxMesh)

        // 6. Iconic twin side-by-side round silver headlights!
        for (side in floatArrayOf(-1f, 1f)) {
            GLES20.glUniform3f(wColor, 0.76f, 0.80f, 0.84f)
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.16f, 1.36f, 1.56f)
            Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.28f, 0.12f, 0.28f)
            uploadWorldAndDraw(limbMesh)
            GLES20.glUniform3f(wColor, 0.96f, 0.98f, 1.0f)
            GLES20.glUniform3f(wEmissive, 0.72f, 0.74f, 0.68f)
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.16f, 1.36f, 1.60f)
            Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.20f, 0.08f, 0.20f)
            uploadWorldAndDraw(limbMesh)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 7. Wide horizontal black handlebar with studded grip ends & levers
        GLES20.glUniform3f(wColor, 0.12f, 0.13f, 0.16f)
        drawLocalBox(0f, 1.66f, 0.76f, 1.52f, 0.12f, 0.14f)
        drawLocalBox(-0.78f, 1.66f, 0.72f, 0.26f, 0.18f, 0.18f)
        drawLocalBox( 0.78f, 1.66f, 0.72f, 0.26f, 0.18f, 0.18f)

        // 8. Fuel tank slope (dark gray + white circular filler cap) & black stepped saddle
        GLES20.glUniform3f(wColor, 0.28f, 0.30f, 0.34f)
        drawLocalBox(0f, 1.48f, 0.22f, 0.66f, 0.28f, 0.76f)
        GLES20.glUniform3f(wColor, 0.96f, 0.96f, 0.98f)
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.64f, 0.26f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.20f, 0.06f, 0.20f)
        uploadWorldAndDraw(limbMesh)
        GLES20.glUniform3f(wColor, 0.14f, 0.15f, 0.18f)
        drawLocalBox(0f, 1.32f, -0.34f, 0.56f, 0.16f, 0.64f)

        // 9. Dual angled silver metallic rocket-style twin exhaust mufflers!
        for (side in floatArrayOf(-1f, 1f)) {
            GLES20.glUniform3f(wColor, 0.80f, 0.84f, 0.88f)
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.42f, 1.24f, -0.86f)
            Matrix.rotateM(tempMat, 0, -76f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.32f, 0.82f, 0.32f)
            uploadWorldAndDraw(limbMesh)
            // Flared nozzle tip
            GLES20.glUniform3f(wColor, 0.56f, 0.60f, 0.66f)
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.42f, 1.33f, -1.24f)
            Matrix.rotateM(tempMat, 0, -76f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.40f, 0.22f, 0.40f)
            uploadWorldAndDraw(limbMesh)
        }

        // 10. Upturned pointed orange/skin-tinted tail cowl + twin round translucent red taillights!
        GLES20.glUniform3f(wColor, bodyR, bodyG, bodyB)
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.54f, -1.04f)
        Matrix.rotateM(tempMat, 0, -18f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.68f, 0.22f, 0.96f)
        uploadWorldAndDraw(boxMesh)
        // Twin round red taillights under upturned tail tip
        GLES20.glUniform3f(wColor, 0.98f, 0.16f, 0.16f)
        GLES20.glUniform3f(wEmissive, 0.85f, 0.12f, 0.12f)
        for (side in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.14f, 1.60f, -1.52f)
            Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.22f, 0.10f, 0.22f)
            uploadWorldAndDraw(limbMesh)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 11. Angled smoked transparent front windscreen
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glUniform1f(wAlpha, 0.48f)
        GLES20.glUniform3f(wColor, 0.72f, 0.78f, 0.84f)
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.66f, 1.12f)
        Matrix.rotateM(tempMat, 0, -48f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.62f, 0.64f, 0.08f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUniform1f(wAlpha, 1f)

        // Optional rider seated astride the motorcycle when player drives!
        if (withDriver) {
            val riderPose = PlayerRenderPose(
                x = x, y = y + 0.66f, z = z - 0.12f,
                yawDeg = yawDeg,
                bodyPitchDeg = 22f,
                bodyRollDeg = -steerTilt * 14f,
                leftArmPitch = -68f, rightArmPitch = -68f,
                leftLegPitch = 52f, rightLegPitch = 52f
            )
            drawPlayableHero(riderPose, engine.selectedCharacter, engine.selectedSkinIndex)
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

        // 7. Team NPCs standing beside the Fantasticar!
        val sueBob = sin(engine.timeSeconds * 2.2f) * 0.02f
        if (engine.phase == GamePhase.PLAYING && engine.missionAct == 3 && engine.storyStep == 3) {
            // Act 3 Step 3: Sue Storm, La Mole, Johnny Storm & Dr. Doom gathered together!
            val group = listOf(
                Triple(PlayableCharacter.SUE_STORM, LatveriaLayout.ACT3_SUE_X, LatveriaLayout.ACT3_SUE_Z),
                Triple(PlayableCharacter.BEN_GRIMM, LatveriaLayout.ACT3_BEN_X, LatveriaLayout.ACT3_BEN_Z),
                Triple(PlayableCharacter.JOHNNY_STORM, LatveriaLayout.ACT3_JOHNNY_X, LatveriaLayout.ACT3_JOHNNY_Z),
                Triple(PlayableCharacter.DR_DOOM, LatveriaLayout.ACT3_DOOM_X, LatveriaLayout.ACT3_DOOM_Z)
            )
            for ((chNpc, nx, nz) in group) {
                val nYaw = atan2(engine.playerX - nx, engine.playerZ - nz) * Math3D.RAD_TO_DEG
                drawNpcMinifig(chNpc, 0, nx, 0f, nz, nYaw, sueBob)
            }
        } else {
            val sueYaw = atan2(engine.playerX - LatveriaLayout.SUE_X, engine.playerZ - LatveriaLayout.SUE_Z) * Math3D.RAD_TO_DEG
            drawNpcMinifig(PlayableCharacter.SUE_STORM, 0, LatveriaLayout.SUE_X, 0f, LatveriaLayout.SUE_Z, sueYaw, sueBob)
        }

        // 8. Selected playable hero (Reed Richards in Mission Act 2 & Act 3 Step 3!)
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

        // 4. Organic textured branching trees (replaces blocky cone silhouettes!)
        for ((ti, t) in LatveriaLayout.trees.withIndex()) {
            val sc = (t.height / 5.4f).coerceIn(0.85f, 1.85f)
            drawOrganicTree(
                x = t.x, y = t.y, z = t.z,
                scale = sc,
                yawDeg = (ti * 47f) % 360f,
                withered = (ti % 4 == 0),
                inBarrel = false
            )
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

        // 8. Launching Rocket, soaring Fantasticar, Driven/Parked Vehicle OR selected playable hero
        drawParkedVehicleIfExternal(GameZone.LATVERIA_CITY)
        when {
            engine.rocketLaunching -> {
                drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
            }
            engine.isFlyingFantasticar -> {
                drawFantasticar(engine.playerX, engine.playerY, engine.playerZ, engine.playerYaw, flying = true)
            }
            engine.isDrivingVehicle -> {
                drawDrivenPlayerVehicle()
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
        // East wall split cleanly around the open archway leading into Doctor Doom's Laboratory!
        val northSegD = LatveriaLayout.LAB_DOOR_MIN_Z - (-hd)
        drawRoomBox(hw, ch * 0.5f, -hd + northSegD * 0.5f, 0.8f, ch, northSegD)
        val southSegD = hd - LatveriaLayout.LAB_DOOR_MAX_Z
        drawRoomBox(hw, ch * 0.5f, LatveriaLayout.LAB_DOOR_MAX_Z + southSegD * 0.5f, 0.8f, ch, southSegD)
        drawRoomBox(hw, 10.6f, LatveriaLayout.LAB_DOOR_Z, 0.9f, 7.8f, LatveriaLayout.LAB_DOOR_MAX_Z - LatveriaLayout.LAB_DOOR_MIN_Z + 0.4f)
        GLES20.glUniform3f(wColor, 0.28f, 0.30f, 0.34f)
        drawRoomBox(0f, ch + 0.2f, 0f, hw * 2.1f, 0.5f, hd * 2.1f)

        // 2b. Connected small DOCTOR DOOM LABORATORY on the east (+X) side of Throne Room!
        val labMinX = LatveriaLayout.LAB_DOOR_X
        val labMaxX = LatveriaLayout.LAB_MAX_X
        val labW = labMaxX - labMinX
        val labCx = (labMinX + labMaxX) * 0.5f
        val labMinZ = LatveriaLayout.LAB_MIN_Z
        val labMaxZ = LatveriaLayout.LAB_MAX_Z
        val labD = labMaxZ - labMinZ
        val labCz = (labMinZ + labMaxZ) * 0.5f
        val labCh = LatveriaLayout.LAB_CEIL_H
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texGarageFloor)
        GLES20.glUniform2f(wUvScale, 4f, 3f)
        GLES20.glUniform3f(wColor, 0.56f, 0.64f, 0.60f)
        drawRoomBox(labCx, -0.05f, labCz, labW + 0.8f, 0.14f, labD + 0.4f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCastleStone)
        GLES20.glUniform2f(wUvScale, 3f, 2f)
        GLES20.glUniform3f(wColor, 0.46f, 0.50f, 0.52f)
        drawRoomBox(labMaxX, labCh * 0.5f, labCz, 0.6f, labCh, labD)
        drawRoomBox(labCx, labCh * 0.5f, labMinZ, labW, labCh, 0.6f)
        drawRoomBox(labCx, labCh * 0.5f, labMaxZ, labW, labCh, 0.6f)
        GLES20.glUniform3f(wColor, 0.20f, 0.24f, 0.26f)
        drawRoomBox(labCx, labCh + 0.2f, labCz, labW + 0.8f, 0.4f, labD + 0.8f)
        // Glowing emerald lab console, holographic screen & energy containment cylinders
        val labPulse = 0.78f + 0.22f * sin(engine.timeSeconds * 3.1f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.18f, 0.22f, 0.26f)
        drawRoomBox(28.8f, 1.0f, LatveriaLayout.LAB_DOOR_Z, 1.8f, 2.0f, 4.8f) // main terminal
        drawRoomBox(22.8f, 0.75f, labMinZ + 1.15f, 4.4f, 1.5f, 1.6f) // side workbench
        GLES20.glUniform3f(wColor, 0.16f, 0.96f, 0.48f)
        GLES20.glUniform3f(wEmissive, 0.12f * labPulse, 0.78f * labPulse, 0.34f * labPulse)
        drawRoomBox(29.3f, 2.85f, LatveriaLayout.LAB_DOOR_Z, 0.25f, 2.0f, 4.2f) // giant green screen
        // Doorway emerald frame beacon
        drawRoomBox(labMinX + 0.15f, 6.45f, LatveriaLayout.LAB_DOOR_Z, 0.35f, 0.42f, 5.8f)
        // Containment energy canister on south lab wall
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 22.1f, 2.0f, labMaxZ - 1.15f)
        Matrix.scaleM(modelMat, 0, 1.15f, 3.2f, 1.15f)
        uploadWorldAndDraw(limbMesh)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wUseTex, 1f)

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
        // Dr. Doom standing regally right in front of his throne (hidden during Act 3 Step 1 when Doom is playable!)
        if (!(engine.missionAct == 3 && engine.storyStep == 1)) {
            val doomBob = sin(engine.timeSeconds * 1.9f) * 0.02f
            drawNpcMinifig(PlayableCharacter.DR_DOOM, 0, tx, ty, tz + 2.0f, 0f, doomBob)
        }
        // Reed Richards AI ally following Doctor Doom smoothly into the laboratory!
        if (engine.reedAllyActive && engine.missionAct == 3 && engine.storyStep == 1) {
            val swing = sin(engine.reedAllyWalkPhase) * 24f
            val rPose = PlayerRenderPose(
                x = engine.reedAllyX, y = engine.reedAllyY, z = engine.reedAllyZ,
                yawDeg = engine.reedAllyYaw,
                leftLegPitch = swing, rightLegPitch = -swing,
                leftArmPitch = -swing * 0.65f, rightArmPitch = swing * 0.65f,
                headBobY = sin(engine.timeSeconds * 2.4f) * 0.02f
            )
            drawFantasticFourMinifig(rPose, PlayableCharacter.REED_RICHARDS, 0)
        }

        // 9. Glowing exit portal behind player on south (+Z) wall
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.16f, 0.88f, 0.44f)
        GLES20.glUniform3f(wEmissive, 0.12f * gPulse, 0.58f * gPulse, 0.28f * gPulse)
        drawRoomBox(LatveriaLayout.DOOM_INT_EXIT_X, 2.2f, hd - 0.55f, 3.8f, 4.4f, 0.35f)

        // 10. Selected playable hero entering the throne room!
        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    /** Steve Rogers' cozy suburban clapboard house to the LEFT of Baxter Building (images__7__80825f84.jpeg) */
    private fun drawSteveRogersHouseExterior() {
        val hx = Earth828Layout.STEVE_HOUSE_X
        val hz = Earth828Layout.STEVE_HOUSE_Z
        val hw = Earth828Layout.STEVE_HOUSE_W
        val hd = Earth828Layout.STEVE_HOUSE_D
        val hh = Earth828Layout.STEVE_HOUSE_H
        val frontZ = hz + hd * 0.5f
        val porchD = Earth828Layout.STEVE_PORCH_D
        val porchY = Earth828Layout.STEVE_PORCH_Y
        val porchFrontZ = frontZ + porchD

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wSpecStr, 0.16f)
        GLES20.glUniform1f(wSpecPow, 16f)

        // Lush green grass front yard lot connecting cleanly beside Baxter plaza (zero street overlap!)
        GLES20.glUniform3f(wColor, 0.34f, 0.54f, 0.28f)
        drawRoomBox(hx, 0.03f, hz + 2.8f, 16.4f, 0.06f, 16.4f)
        // Front stone walkway path leading south toward sidewalk + east path to Baxter plaza
        GLES20.glUniform3f(wColor, 0.72f, 0.68f, 0.62f)
        drawRoomBox(hx, 0.055f, porchFrontZ + 3.4f, 2.5f, 0.05f, 6.2f)
        drawRoomBox(hx + 6.8f, 0.055f, porchFrontZ + 2.8f, 8.2f, 0.05f, 2.1f)

        // Warm cream/beige clapboard house body
        GLES20.glUniform3f(wColor, 0.88f, 0.81f, 0.68f)
        drawRoomBox(hx, hh * 0.5f + 0.3f, hz, hw, hh, hd)

        // Raised front porch deck + dark foundation skirt
        GLES20.glUniform3f(wColor, 0.52f, 0.48f, 0.44f)
        drawRoomBox(hx, porchY * 0.5f, frontZ + porchD * 0.5f, hw + 0.2f, porchY, porchD)
        // Wide concrete front steps
        for (st in 0..3) {
            val f = (st + 1) / 4f
            drawRoomBox(hx, porchY * (1f - f * 0.22f) * 0.5f, porchFrontZ + st * 0.52f + 0.25f, 3.0f, porchY * (1f - f * 0.20f), 0.55f)
        }
        // Porch roof overhang beam
        GLES20.glUniform3f(wColor, 0.94f, 0.92f, 0.88f)
        drawRoomBox(hx, 3.85f, frontZ + porchD * 0.5f, hw + 0.8f, 0.38f, porchD + 0.6f)
        // 4 white classical porch columns
        for (cx in floatArrayOf(hx - 6.0f, hx - 1.85f, hx + 1.85f, hx + 6.0f)) {
            drawRoomBox(cx, 2.25f, porchFrontZ - 0.25f, 0.34f, 3.1f, 0.34f)
        }
        // White porch railings (left & right of stairs)
        for (rx in floatArrayOf(hx - 3.92f, hx + 3.92f)) {
            drawRoomBox(rx, 1.55f, porchFrontZ - 0.25f, 3.8f, 0.14f, 0.18f)
            drawRoomBox(rx, 0.96f, porchFrontZ - 0.25f, 3.8f, 0.12f, 0.18f)
            for (bIdx in -3..3) {
                drawRoomBox(rx + bIdx * 0.48f, 1.25f, porchFrontZ - 0.25f, 0.10f, 0.58f, 0.10f)
            }
        }

        // Warm brown pitched shingled main roof
        GLES20.glUniform3f(wColor, 0.44f, 0.32f, 0.24f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, hx, hh + 1.4f, hz - 0.4f)
        Matrix.scaleM(modelMat, 0, hw * 0.72f, 2.5f, hd * 0.72f)
        uploadWorldAndDraw(coneMesh)
        // Right cream gable triangle pediment + small square attic window
        GLES20.glUniform3f(wColor, 0.88f, 0.81f, 0.68f)
        drawRoomBox(hx + 3.2f, 5.2f, frontZ - 0.05f, 5.2f, 2.2f, 0.3f)
        GLES20.glUniform3f(wColor, 0.42f, 0.30f, 0.22f)
        drawRoomBox(hx + 3.2f, 6.4f, frontZ + 0.1f, 5.8f, 0.42f, 0.8f)
        GLES20.glUniform3f(wColor, 0.54f, 0.70f, 0.80f)
        drawRoomBox(hx + 3.2f, 5.2f, frontZ + 0.16f, 1.1f, 1.1f, 0.12f)
        // Red brick chimney rising cleanly behind roof peak
        GLES20.glUniform3f(wColor, 0.64f, 0.28f, 0.22f)
        drawRoomBox(hx + 0.9f, hh + 2.6f, hz - 1.4f, 1.15f, 3.0f, 1.15f)

        // Dark wooden glass-pane front door (glowing softly when mission guides here!)
        val dGlow = if (engine.missionAct == 3 && engine.storyStep == 4) 0.48f + 0.22f * sin(engine.timeSeconds * 3.8f) else 0.12f
        GLES20.glUniform3f(wColor, 0.26f, 0.16f, 0.12f)
        drawRoomBox(hx, 2.05f, frontZ + 0.08f, 1.85f, 2.65f, 0.24f)
        GLES20.glUniform3f(wColor, 0.98f, 0.86f, 0.54f)
        GLES20.glUniform3f(wEmissive, 0.85f * dGlow, 0.66f * dGlow, 0.28f * dGlow)
        drawRoomBox(hx, 2.25f, frontZ + 0.20f, 1.15f, 1.65f, 0.08f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // Flanking porch windows
        for (wx in floatArrayOf(hx - 3.6f, hx + 3.8f)) {
            GLES20.glUniform3f(wColor, 0.94f, 0.92f, 0.86f)
            drawRoomBox(wx, 2.25f, frontZ + 0.08f, 1.8f, 1.9f, 0.16f)
            GLES20.glUniform3f(wColor, 0.34f, 0.48f, 0.56f)
            drawRoomBox(wx, 2.25f, frontZ + 0.16f, 1.45f, 1.55f, 0.08f)
        }

        // Lush green front bushes & flanking trees matching reference yard!
        GLES20.glUniform3f(wColor, 0.22f, 0.46f, 0.18f)
        for ((bx, bz, bs) in listOf(
            Triple(hx - 4.4f, porchFrontZ + 1.0f, 1.45f),
            Triple(hx - 2.6f, porchFrontZ + 0.8f, 1.1f),
            Triple(hx + 2.7f, porchFrontZ + 0.9f, 1.25f),
            Triple(hx + 4.8f, porchFrontZ + 1.1f, 1.35f)
        )) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bx, bs * 0.55f, bz)
            Matrix.scaleM(modelMat, 0, bs * 1.1f, bs * 0.85f, bs)
            uploadWorldAndDraw(sphereLo)
        }
        drawOrganicTree(hx - 7.1f, 0.05f, hz + 5.6f, scale = 1.0f, yawDeg = 35f, withered = false, inBarrel = false)
        drawOrganicTree(hx + 7.2f, 0.05f, hz - 3.6f, scale = 0.95f, yawDeg = 140f, withered = false, inBarrel = false)
    }

    /** Cozy interior of Steve Rogers' house with Peggy Carter (faithful minifigure NPC!) and Steve Rogers */
    private fun drawSteveHouseInterior() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.22f, 0.88f, 0.45f)
        GLES20.glUniform3f(wSunColor, 1.0f, 0.92f, 0.78f)
        GLES20.glUniform3f(wRimColor, 0.98f, 0.84f, 0.62f)
        GLES20.glUniform3f(wSkyAmb, 0.58f, 0.52f, 0.44f)
        GLES20.glUniform3f(wGroundAmb, 0.34f, 0.26f, 0.20f)
        GLES20.glUniform3f(wFogColor, 0.26f, 0.20f, 0.16f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.008f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        val hw = Earth828Layout.STEVE_INT_HALF_W
        val hd = Earth828Layout.STEVE_INT_HALF_D
        val ch = Earth828Layout.STEVE_INT_CEIL_H

        // Warm hardwood plank floor + vintage Persian rug
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDarkWood)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 4f, 4f)
        GLES20.glUniform3f(wColor, 0.94f, 0.82f, 0.68f)
        GLES20.glUniform1f(wSpecStr, 0.28f)
        GLES20.glUniform1f(wSpecPow, 24f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, hw * 2.1f, 1f, hd * 2.1f)
        uploadWorldAndDraw(groundMesh)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPersianRug)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, 0.96f, 0.90f, 0.84f)
        drawRoomBox(0f, 0.04f, -0.8f, 8.6f, 0.05f, 6.2f)

        // Cream clapboard walls & wooden wainscoting
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.92f, 0.86f, 0.74f)
        drawRoomBox(0f, ch * 0.5f, -hd, hw * 2f, ch, 0.5f)
        drawRoomBox(0f, ch * 0.5f,  hd, hw * 2f, ch, 0.5f)
        drawRoomBox(-hw, ch * 0.5f, 0f, 0.5f, ch, hd * 2f)
        drawRoomBox( hw, ch * 0.5f, 0f, 0.5f, ch, hd * 2f)
        GLES20.glUniform3f(wColor, 0.56f, 0.38f, 0.24f)
        drawRoomBox(0f, 0.65f, -hd + 0.3f, hw * 2f, 1.3f, 0.14f)
        drawRoomBox(-hw + 0.3f, 0.65f, 0f, 0.14f, 1.3f, hd * 2f)
        drawRoomBox( hw - 0.3f, 0.65f, 0f, 0.14f, 1.3f, hd * 2f)
        // Warm white ceiling + recessed hanging light
        GLES20.glUniform3f(wColor, 0.94f, 0.92f, 0.88f)
        drawRoomBox(0f, ch + 0.15f, 0f, hw * 2.1f, 0.35f, hd * 2.1f)
        GLES20.glUniform3f(wColor, 1.0f, 0.94f, 0.76f)
        GLES20.glUniform3f(wEmissive, 0.80f, 0.68f, 0.42f)
        drawRoomBox(0f, ch - 0.15f, -0.8f, 1.8f, 0.22f, 1.8f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // Cozy furniture: sofa, coffee table, fireplace mantel, armchair & sunlit window
        GLES20.glUniform3f(wColor, 0.46f, 0.24f, 0.20f)
        drawRoomBox(-6.1f, 0.52f, -0.8f, 2.2f, 1.04f, 4.8f) // sofa
        GLES20.glUniform3f(wColor, 0.44f, 0.28f, 0.16f)
        drawRoomBox(-2.7f, 0.32f, 0.35f, 1.6f, 0.64f, 1.5f) // coffee table
        drawRoomBox(0f, 1.35f, -hd + 0.85f, 5.8f, 2.7f, 1.1f) // brick mantel
        GLES20.glUniform3f(wColor, 0.24f, 0.38f, 0.44f)
        drawRoomBox(6.1f, 0.52f, -1.1f, 2.2f, 1.04f, 3.0f) // armchair
        // Glowing sunlit window on west & east walls
        GLES20.glUniform3f(wColor, 0.86f, 0.94f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.42f, 0.50f, 0.56f)
        drawRoomBox(-hw + 0.35f, 2.8f, 3.2f, 0.15f, 2.1f, 2.8f)
        drawRoomBox( hw - 0.35f, 2.8f, 3.2f, 0.15f, 2.1f, 2.8f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // Front wooden exit door behind player
        GLES20.glUniform3f(wColor, 0.36f, 0.22f, 0.14f)
        drawRoomBox(Earth828Layout.STEVE_INT_EXIT_X, 1.7f, hd - 0.38f, 2.6f, 3.4f, 0.26f)

        // Peggy Carter NPC (faithful minifigure!) & Steve Rogers waiting beside her
        val bob = sin(engine.timeSeconds * 2.1f) * 0.018f
        val pYaw = atan2(engine.playerX - Earth828Layout.PEGGY_X, engine.playerZ - Earth828Layout.PEGGY_Z) * Math3D.RAD_TO_DEG
        val sYaw = atan2(engine.playerX - Earth828Layout.STEVE_NPC_X, engine.playerZ - Earth828Layout.STEVE_NPC_Z) * Math3D.RAD_TO_DEG
        drawPeggyCarterNpc(Earth828Layout.PEGGY_X, 0f, Earth828Layout.PEGGY_Z, pYaw, bob)
        drawNpcMinifig(PlayableCharacter.STEVE_ROGERS, 0, Earth828Layout.STEVE_NPC_X, 0f, Earth828Layout.STEVE_NPC_Z, sYaw, bob)

        // Active playable character inside the house
        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    private fun drawSteveHouseEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawShadow(engine.pose.x, 0.03f, engine.pose.z, 2.0f, 0.35f)
        drawShadow(Earth828Layout.PEGGY_X, 0.03f, Earth828Layout.PEGGY_Z, 1.8f, 0.32f)
        drawShadow(Earth828Layout.STEVE_NPC_X, 0.03f, Earth828Layout.STEVE_NPC_Z, 1.9f, 0.34f)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        drawBillboard(0f, 4.6f, -0.8f, 5.2f, 1.0f, 0.86f, 0.56f, 0.22f, 1f)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    /** Faithful Peggy Carter LEGO minifigure NPC (strictly NPC, matching Screenshot_20261221-114454_c386bbc7.jpg) */
    private fun drawPeggyCarterNpc(x: Float, y: Float, z: Float, yawDeg: Float, bobY: Float) {
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, x, y, z)
        Matrix.rotateM(playerMat, 0, yawDeg, 0f, 1f, 0f)

        // Emerald/navy plaid pleated skirt waist & legs over bare peach shins & black heels
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPeggyLegs)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.58f, 0.16f, 0.26f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        // Khaki/tan officer jacket torso with white shirt, olive tie, gold cord & star badge
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPeggyTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        // Warm peach face with eyelashes & crimson lipstick smile
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPeggyFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + bobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        // Sculpted 1940s wavy dark-brown retro bob hairpiece (crown wave + flaring side curls + back bob)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.27f, 0.18f, 0.11f)
        // Main crown dome
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.79f + bobY, -0.02f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.30f, 0.52f)
        uploadWorldAndDraw(sphereLo)
        // Rolled victory pompadour wave over right crown
        Matrix.translateM(torsoMat, 0, playerMat, 0, -0.14f, 1.85f + bobY, 0.14f)
        Matrix.rotateM(torsoMat, 0, -24f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.28f, 0.16f, 0.20f)
        uploadWorldAndDraw(sphereLo)
        // Flaring left & right retro bob curls
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.27f, 1.50f + bobY, -0.03f)
            Matrix.rotateM(torsoMat, 0, s * -16f, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.16f, 0.36f, 0.28f)
            uploadWorldAndDraw(sphereLo)
        }
        // Back bob fullness
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.52f + bobY, -0.22f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.54f, 0.44f, 0.22f)
        uploadWorldAndDraw(sphereLo)
        // Khaki/tan officer sleeves + warm peach hands
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, -8f, -8f, 0.76f, 0.66f, 0.49f, 0.95f, 0.81f, 0.70f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, -8f,  8f, 0.76f, 0.66f, 0.49f, 0.95f, 0.81f, 0.70f)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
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
            PlayableCharacter.SENTRY -> drawSentryMinifig(pose, skin)
            PlayableCharacter.THOR -> drawThorMinifig(pose)
            PlayableCharacter.PROFESSOR_X -> drawProfessorXMinifig(pose)
            PlayableCharacter.STEVE_ROGERS -> drawSteveRogersMinifig(pose)
            PlayableCharacter.SAM_WILSON -> drawSamWilsonMinifig(pose, skin)
            PlayableCharacter.RED_GUARDIAN -> drawRedGuardianMinifig(pose, skin)
            PlayableCharacter.SHANG_CHI -> drawShangChiMinifig(pose, skin)
            PlayableCharacter.NAMOR -> drawNamorMinifig(pose, skin)
            PlayableCharacter.BEAST -> drawBeastBigFig(pose, skin)
            PlayableCharacter.ANT_MAN -> drawAntManMinifig(pose, skin)
            PlayableCharacter.BUCKY -> drawBuckyMinifig(pose, skin)
            PlayableCharacter.AVA_STARR -> drawAvaStarrMinifig(pose, skin)
            PlayableCharacter.YELENA -> drawYelenaMinifig(pose, skin)
            PlayableCharacter.CYCLOPS -> drawCyclopsMinifig(pose, skin)
            PlayableCharacter.THANOS -> drawThanosBigFig(pose, skin)
            PlayableCharacter.HULK -> drawHulkBigFig(pose, skin, variant = 0)
            PlayableCharacter.RED_HULK -> drawHulkBigFig(pose, skin, variant = 1)
            PlayableCharacter.HULK_MAESTRO -> drawHulkBigFig(pose, skin, variant = 2)
            PlayableCharacter.VENOM -> drawVenomBigFig(pose, skin)
            PlayableCharacter.LOKI,
            PlayableCharacter.GHOST_RIDER,
            PlayableCharacter.MOON_KNIGHT,
            PlayableCharacter.SPIDER_TOM,
            PlayableCharacter.SPIDER_ANDREW,
            PlayableCharacter.SPIDER_MILES,
            PlayableCharacter.DR_STRANGE,
            PlayableCharacter.KANG,
            PlayableCharacter.NIGHTCRAWLER,
            PlayableCharacter.SHURI -> drawNewMinifigHero(pose, character)
            PlayableCharacter.MYSTIQUE -> {
                val disg = if (pose === engine.pose) engine.mystiqueDisguise else null
                if (disg != null) {
                    drawPlayableHero(pose, disg, 0)
                } else {
                    drawNewMinifigHero(pose, PlayableCharacter.MYSTIQUE)
                }
            }
            PlayableCharacter.CUSTOM_GLB -> drawCustomGlbHero(pose)
        }
    }

    /** Shared chunky silver Mjolnir hammer attached cleanly to Thor / Steve Rogers' right hand */
    private fun drawMjolnir(root: FloatArray, ox: Float, oy: Float, oz: Float, glowGold: Boolean, glowBlue: Boolean) {
        GLES20.glUniform1f(wUseTex, 0f)
        // Handle
        GLES20.glUniform3f(wColor, 0.56f, 0.42f, 0.28f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, oz)
        Matrix.rotateM(torsoMat, 0, -52f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.06f, 0.48f, 0.06f)
        uploadWorldAndDraw(limbMesh)
        // Silver beveled head block
        GLES20.glUniform3f(wColor, 0.78f, 0.81f, 0.85f)
        if (glowGold) {
            GLES20.glUniform3f(wEmissive, 0.88f, 0.68f, 0.08f)
        } else if (glowBlue) {
            GLES20.glUniform3f(wEmissive, 0.14f, 0.56f, 0.92f)
        }
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.26f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.24f, 0.24f, 0.36f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
    }

    /** Concentric Red-White-Blue Star Shield (reused on Sam Wilson's arm AND spinning mid-air boomerang!) */
    private fun drawCapShield(x: Float, y: Float, z: Float, yawDeg: Float, pitchDeg: Float, spinDeg: Float, scale: Float = 1f) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.94f)
        GLES20.glUniform1f(wSpecPow, 60f)
        GLES20.glUniform3f(wEmissive, 0.06f, 0.04f, 0.08f)
        Matrix.setIdentityM(tempMat, 0)
        Matrix.translateM(tempMat, 0, x, y, z)
        Matrix.rotateM(tempMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(tempMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(tempMat, 0, spinDeg, 0f, 0f, 1f)
        // Outer red ring disc
        GLES20.glUniform3f(wColor, 0.86f, 0.14f, 0.16f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.72f * scale, 0.72f * scale, 0.10f * scale)
        uploadWorldAndDraw(sphereLo)
        // White ring
        GLES20.glUniform3f(wColor, 0.95f, 0.96f, 0.98f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.56f * scale, 0.56f * scale, 0.115f * scale)
        uploadWorldAndDraw(sphereLo)
        // Inner red ring
        GLES20.glUniform3f(wColor, 0.86f, 0.14f, 0.16f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.41f * scale, 0.41f * scale, 0.13f * scale)
        uploadWorldAndDraw(sphereLo)
        // Royal blue core + bright white center star dot
        GLES20.glUniform3f(wColor, 0.10f, 0.24f, 0.56f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.26f * scale, 0.26f * scale, 0.145f * scale)
        uploadWorldAndDraw(sphereLo)
        GLES20.glUniform3f(wColor, 0.98f, 0.98f, 1.0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.12f * scale, 0.12f * scale, 0.16f * scale)
        uploadWorldAndDraw(sphereLo)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
    }

    /** Sentry (golden suit + dark navy cape) / The Void (pitch-black figure + pinpoint white eyes!) */
    private fun drawSentryMinifig(pose: PlayerRenderPose, skin: Int) {
        val isVoid = skin == 1 || engine.isVoidForm
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, if (isVoid) 0.98f else 0.84f)
        GLES20.glUniform1f(wSpecPow, if (isVoid) 72f else 44f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.8f, pose.hitFlash * 0.1f, pose.hitFlash * 0.1f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        val suitR = if (isVoid) 0.03f else 0.96f
        val suitG = if (isVoid) 0.03f else 0.80f
        val suitB = if (isVoid) 0.045f else 0.14f
        val navyR = if (isVoid) 0.02f else 0.11f
        val navyG = if (isVoid) 0.02f else 0.15f
        val navyB = if (isVoid) 0.035f else 0.28f

        // Pelvis & legs
        GLES20.glUniform3f(wColor, suitR, suitG, suitB)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
            if (!isVoid) {
                GLES20.glUniform3f(wColor, navyR, navyG, navyB)
                Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.54f, 0.04f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.25f, 0.16f, 0.34f)
                uploadWorldAndDraw(boxMesh)
                GLES20.glUniform3f(wColor, suitR, suitG, suitB)
            }
        }
        // Torso + Sentry navy belt/chest trim
        GLES20.glUniform3f(wColor, suitR, suitG, suitB)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        if (!isVoid) {
            GLES20.glUniform3f(wColor, navyR, navyG, navyB)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.22f, 0.135f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.56f, 0.11f, 0.05f)
            uploadWorldAndDraw(boxMesh)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.16f, 0.135f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.24f, 0.16f, 0.05f)
            uploadWorldAndDraw(boxMesh)
        }
        // Head
        GLES20.glUniform3f(wColor, if (isVoid) 0.03f else 0.94f, if (isVoid) 0.03f else 0.78f, if (isVoid) 0.04f else 0.66f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        // Pinpoint glowing white Void eyes OR determined Sentry eyes
        GLES20.glUniform3f(wColor, if (isVoid) 1.0f else 0.12f, if (isVoid) 1.0f else 0.12f, if (isVoid) 1.0f else 0.14f)
        GLES20.glUniform3f(wEmissive, if (isVoid) 1.0f else 0f, if (isVoid) 1.0f else 0f, if (isVoid) 1.0f else 0f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.095f, 0.02f, 0.225f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, if (isVoid) 0.045f else 0.05f, if (isVoid) 0.045f else 0.05f, 0.04f)
            uploadWorldAndDraw(sphereLo)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // Wavy medium-long hair (blonde Sentry / glossy black Void)
        GLES20.glUniform3f(wColor, if (isVoid) 0.04f else 0.93f, if (isVoid) 0.04f else 0.87f, if (isVoid) 0.06f else 0.62f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.03f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 1.15f, 1.10f, 1.14f)
        uploadWorldAndDraw(magHairMesh)
        // Flowing billowing cape (dark navy Sentry / pure black Void)
        GLES20.glUniform3f(wColor, navyR, navyG, navyB)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.32f, 0f)
        Matrix.rotateM(torsoMat, 0, 6f + sin(engine.timeSeconds * 2.2f) * 4f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.08f, 1.02f, 1.05f)
        uploadWorldAndDraw(magCapeMesh)
        // Arms & hands
        val hr = if (isVoid) 0.03f else 0.94f
        val hg = if (isVoid) 0.03f else 0.78f
        val hb = if (isVoid) 0.04f else 0.66f
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, suitR, suitG, suitB, hr, hg, hb)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, suitR, suitG, suitB, hr, hg, hb)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Thor minifigure matching user reference: blonde long hair, beard, dark navy/charcoal armor, red cape, silver Mjolnir! */
    private fun drawThorMinifig(pose: PlayerRenderPose) {
        val odin = engine.isOdinPower
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.90f)
        GLES20.glUniform1f(wSpecPow, 52f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.2f, pose.hitFlash * 0.2f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // Dark navy legs & pelvis
        GLES20.glUniform3f(wColor, 0.08f, 0.14f, 0.30f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        // Dark armored torso with 6 silver circular Asgard discs!
        GLES20.glUniform3f(wColor, 0.16f, 0.18f, 0.24f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        GLES20.glUniform3f(wColor, 0.78f, 0.82f, 0.86f)
        for (sx in floatArrayOf(-0.18f, 0.18f)) {
            for (sy in floatArrayOf(-0.12f, 0.06f, 0.22f)) {
                Matrix.translateM(tempMat, 0, torsoMat, 0, sx, sy, 0.145f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.095f, 0.095f, 0.04f)
                uploadWorldAndDraw(sphereLo)
            }
        }
        // Head + brown beard + eyes
        GLES20.glUniform3f(wColor, 0.94f, 0.78f, 0.66f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        GLES20.glUniform3f(wColor, 0.58f, 0.40f, 0.22f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.14f, 0.17f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.34f, 0.14f, 0.14f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wColor, if (odin) 1.0f else 0.14f, if (odin) 0.92f else 0.14f, if (odin) 0.28f else 0.16f)
        GLES20.glUniform3f(wEmissive, if (odin) 0.85f else 0f, if (odin) 0.68f else 0f, 0f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.095f, 0.03f, 0.225f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.045f, 0.045f, 0.04f)
            uploadWorldAndDraw(sphereLo)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // Bright blonde medium-long flowing hair!
        GLES20.glUniform3f(wColor, 0.96f, 0.90f, 0.36f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.03f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 1.15f, 1.12f, 1.15f)
        uploadWorldAndDraw(magHairMesh)
        // Vibrant crimson red cape!
        GLES20.glUniform3f(wColor, 0.90f, 0.12f, 0.14f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.32f, 0f)
        Matrix.rotateM(torsoMat, 0, 6f + sin(engine.timeSeconds * 2.2f) * 4f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.10f, 1.04f, 1.06f)
        uploadWorldAndDraw(magCapeMesh)
        // Dark charcoal arms + flesh hands + silver Mjolnir glowing blue (or GOLD in Odin Force!)
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, 0.18f, 0.18f, 0.22f, 0.94f, 0.78f, 0.66f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch - 32f, -pose.rightArmRoll, 0.18f, 0.18f, 0.22f, 0.94f, 0.78f, 0.66f)
        drawMjolnir(playerMat, 0.34f, 1.02f, 0.38f, glowGold = odin, glowBlue = !odin)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Profesor X (Dr. X) bald in dark green suit seated inside his chunky yellow floating hoverchair! */
    private fun drawProfessorXMinifig(pose: PlayerRenderPose) {
        val hoverBob = sin(engine.timeSeconds * 3.4f) * 0.08f
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.8f, pose.hitFlash * 0.2f, pose.hitFlash * 0.2f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y + 0.15f + hoverBob, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg * 0.4f, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg * 0.4f, 1f, 0f, 0f)

        // Chunky bright yellow floating hoverchair base & side pods!
        GLES20.glUniform3f(wColor, 0.96f, 0.84f, 0.14f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.42f, 0.05f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.32f, 0.34f, 1.48f)
        uploadWorldAndDraw(boxMesh)
        // High rounded yellow backrest shell
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.08f, -0.44f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.36f, 1.18f, 0.30f)
        uploadWorldAndDraw(boxMesh)
        // Side yellow armrests & thruster pods
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.60f, 0.72f, 0.06f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.24f, 0.36f, 1.10f)
            uploadWorldAndDraw(boxMesh)
            // Side hover thruster pod
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.76f, 0.38f, -0.10f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.22f, 0.32f, 0.66f)
            uploadWorldAndDraw(boxMesh)
        }
        // Yellow front leg shield
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.56f, 0.64f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.82f, 0.62f, 0.22f)
        uploadWorldAndDraw(boxMesh)
        // Dark navy inner backrest cushion
        GLES20.glUniform3f(wColor, 0.12f, 0.18f, 0.32f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.06f, -0.27f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.84f, 0.82f, 0.08f)
        uploadWorldAndDraw(boxMesh)
        // Glowing hover-repulsor cyan disc underneath chair
        GLES20.glUniform3f(wColor, 0.36f, 0.90f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.24f, 0.76f, 1.0f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.20f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.90f, 0.08f, 0.90f)
        uploadWorldAndDraw(sphereLo)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // Seated Charles Xavier: dark forest-green jacket, white shirt, blue tie, bald flesh head!
        GLES20.glUniform3f(wColor, 0.12f, 0.36f, 0.22f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.92f, 0.0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.96f, 0.92f, 0.94f)
        uploadWorldAndDraw(figTorsoMesh)
        // White shirt V & blue tie
        GLES20.glUniform3f(wColor, 0.94f, 0.96f, 0.98f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.06f, 0.145f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.22f, 0.42f, 0.04f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wColor, 0.12f, 0.32f, 0.76f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.04f, 0.16f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.08f, 0.38f, 0.04f)
        uploadWorldAndDraw(boxMesh)
        // Bald flesh head + stern eyes
        GLES20.glUniform3f(wColor, 0.94f, 0.78f, 0.66f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.44f + pose.headBobY, 0.02f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.06f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        GLES20.glUniform3f(wColor, 0.12f, 0.12f, 0.14f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.095f, 0.02f, 0.225f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.045f, 0.045f, 0.04f)
            uploadWorldAndDraw(sphereLo)
        }
        drawSolidMinifigArm(playerMat, -0.275f, 1.12f, -34f + pose.leftArmPitch * 0.35f, -pose.leftArmRoll, 0.12f, 0.36f, 0.22f, 0.94f, 0.78f, 0.66f)
        drawSolidMinifigArm(playerMat,  0.275f, 1.12f, -34f + pose.rightArmPitch * 0.35f, -pose.rightArmRoll, 0.12f, 0.36f, 0.22f, 0.94f, 0.78f, 0.66f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Steve Rogers (dark shirt, khaki pants, brown tousled hair & beard, holding Mjolnir with blue lightning!) */
    private fun drawSteveRogersMinifig(pose: PlayerRenderPose) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.78f)
        GLES20.glUniform1f(wSpecPow, 40f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.2f, pose.hitFlash * 0.2f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // Khaki / olive-tan pants
        GLES20.glUniform3f(wColor, 0.56f, 0.50f, 0.34f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        // Dark tactical charcoal shirt
        GLES20.glUniform3f(wColor, 0.12f, 0.13f, 0.16f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        // Head + brown beard + brown hair
        GLES20.glUniform3f(wColor, 0.94f, 0.78f, 0.66f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        GLES20.glUniform3f(wColor, 0.34f, 0.20f, 0.12f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.14f, 0.17f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.34f, 0.14f, 0.14f)
        uploadWorldAndDraw(boxMesh)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.04f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 1.08f, 1.06f, 1.08f)
        uploadWorldAndDraw(magHairMesh)
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, 0.12f, 0.13f, 0.16f, 0.94f, 0.78f, 0.66f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch - 30f, -pose.rightArmRoll, 0.12f, 0.13f, 0.16f, 0.94f, 0.78f, 0.66f)
        drawMjolnir(playerMat, 0.34f, 1.02f, 0.38f, glowGold = false, glowBlue = true)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Sam Wilson (Capitán América) with red goggles, white-blue-red suit, flight wings, and detachable shield! */
    private fun drawSamWilsonMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.90f)
        GLES20.glUniform1f(wSpecPow, 52f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.2f, pose.hitFlash * 0.2f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // Blue legs with red boots
        GLES20.glUniform3f(wColor, 0.12f, 0.34f, 0.78f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            GLES20.glUniform3f(wColor, 0.12f, 0.34f, 0.78f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
            GLES20.glUniform3f(wColor, 0.86f, 0.16f, 0.16f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.52f, 0.04f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.25f, 0.22f, 0.34f)
            uploadWorldAndDraw(boxMesh)
        }
        // White torso with blue star-spangled chest & red waist stripes
        GLES20.glUniform3f(wColor, 0.94f, 0.95f, 0.98f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        GLES20.glUniform3f(wColor, 0.12f, 0.34f, 0.78f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.08f, 0.145f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.48f, 0.28f, 0.04f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wColor, 0.98f, 0.98f, 1.0f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.09f, 0.168f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.12f, 0.12f, 0.03f)
        uploadWorldAndDraw(sphereLo)
        GLES20.glUniform3f(wColor, 0.86f, 0.16f, 0.16f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.18f, 0.145f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.54f, 0.14f, 0.04f)
        uploadWorldAndDraw(boxMesh)

        // Brown face head, white mask rim, iconic RED goggles, black hair
        GLES20.glUniform3f(wColor, 0.42f, 0.25f, 0.16f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        GLES20.glUniform3f(wColor, 0.88f, 0.14f, 0.16f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.10f, 0.02f, 0.22f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.085f, 0.085f, 0.05f)
            uploadWorldAndDraw(sphereLo)
        }
        GLES20.glUniform3f(wColor, 0.10f, 0.11f, 0.14f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.05f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 1.08f, 1.05f, 1.08f)
        uploadWorldAndDraw(magHairMesh)

        // Iconic metallic silver-white wings unfolding wide when airborne/flying!
        val wingSpread = if (skin == 1 || pose.y > 0.5f) 1.0f else 0.35f
        GLES20.glUniform3f(wColor, 0.78f, 0.82f, 0.88f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * (0.45f + 0.85f * wingSpread), 1.24f, -0.24f)
            Matrix.rotateM(torsoMat, 0, s * (16f + 12f * wingSpread), 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.80f + 1.15f * wingSpread, 0.54f, 0.08f)
            uploadWorldAndDraw(boxMesh)
        }
        // Blue arms with red gloves!
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, 0.12f, 0.34f, 0.78f, 0.86f, 0.16f, 0.16f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, 0.12f, 0.34f, 0.78f, 0.86f, 0.16f, 0.16f)
        // Shield stays on his arm ONLY when NOT thrown!
        if (!engine.shieldBoomerang.active) {
            val sx = pose.x + cos(Math.toRadians(pose.yawDeg.toDouble())).toFloat() * 0.48f
            val sz = pose.z - sin(Math.toRadians(pose.yawDeg.toDouble())).toFloat() * 0.48f
            drawCapShield(sx, pose.y + 1.12f, sz, pose.yawDeg + 20f, 12f, 0f, 0.85f)
        }
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Guardián Rojo (dark crimson helmet w/ white star & bearded mouth, burgundy armor, gold belt pouches!) */
    private fun drawRedGuardianMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        val crimsonR = if (skin == 1) 0.48f else 0.58f
        val crimsonG = if (skin == 1) 0.08f else 0.11f
        val crimsonB = if (skin == 1) 0.10f else 0.13f

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.86f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.2f, pose.hitFlash * 0.2f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.08f * sqXZ, 1.08f * sqY, 1.08f * sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // Crimson legs + brown tactical knee pads
        GLES20.glUniform3f(wColor, crimsonR, crimsonG, crimsonB)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            GLES20.glUniform3f(wColor, crimsonR, crimsonG, crimsonB)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
            GLES20.glUniform3f(wColor, 0.30f, 0.16f, 0.10f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.24f, 0.14f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.22f, 0.20f, 0.06f)
            uploadWorldAndDraw(boxMesh)
        }
        // Burgundy armor torso + gold utility belt pouches + silver "A" chest emblem
        GLES20.glUniform3f(wColor, crimsonR, crimsonG, crimsonB)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        GLES20.glUniform3f(wColor, 0.84f, 0.72f, 0.42f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.18f, 0.145f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.56f, 0.14f, 0.06f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wColor, 0.88f, 0.90f, 0.94f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.10f, 0.155f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.14f, 0.14f, 0.04f)
        uploadWorldAndDraw(sphereLo)
        // Head + dark beard + crimson helmet with white star!
        GLES20.glUniform3f(wColor, 0.94f, 0.78f, 0.66f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        GLES20.glUniform3f(wColor, 0.22f, 0.14f, 0.09f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.14f, 0.18f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.34f, 0.14f, 0.14f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wColor, crimsonR, crimsonG, crimsonB)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.12f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.46f, 0.28f, 0.46f)
        uploadWorldAndDraw(boxMesh)
        // White star on forehead
        GLES20.glUniform3f(wColor, 0.96f, 0.98f, 1.0f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.14f, 0.23f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.095f, 0.095f, 0.04f)
        uploadWorldAndDraw(sphereLo)
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, crimsonR, crimsonG, crimsonB, crimsonR, crimsonG, crimsonB)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, crimsonR, crimsonG, crimsonB, crimsonR, crimsonG, crimsonB)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Shang-Chi minifigure faithfully matching uploaded reference: crimson tunic, wavy silver-striped black legs, swept hair & twin glowing golden Ten Rings! */
    private fun drawShangChiMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        val master = skin == 1

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wColor, if (master) 1.0f else 1f, if (master) 0.90f else 1f, if (master) 0.78f else 1f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.2f, pose.hitFlash * 0.2f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.08f * sqXZ, 1.08f * sqY, 1.08f * sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // Black waist block + striped black legs
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBlackSolid)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texShangChiLegs)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        // Crimson armored martial-arts tunic
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texShangChiTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        // Determined peach face
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texShangChiFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        // Swept-back textured black hairpiece
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.09f, 0.09f, 0.11f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.19f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.45f, 0.22f, 0.46f)
        uploadWorldAndDraw(boxMesh)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.28f, -0.05f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.40f, 0.14f, 0.40f)
        uploadWorldAndDraw(sphereLo)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.21f, 0.06f, -0.04f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.09f, 0.26f, 0.34f)
            uploadWorldAndDraw(boxMesh)
        }
        // Red sleeves + light tan hands
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, 0.72f, 0.10f, 0.12f, 0.92f, 0.76f, 0.66f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, 0.72f, 0.10f, 0.12f, 0.92f, 0.76f, 0.66f)

        // Iconic twin glowing GOLDEN Ten Rings held in both hands!
        GLES20.glUniform3f(wColor, 1.0f, 0.76f, 0.14f)
        GLES20.glUniform3f(wEmissive, if (master) 0.92f else 0.56f, if (master) 0.68f else 0.38f, 0.05f)
        val spin = engine.timeSeconds * 160f
        for (s in floatArrayOf(-1f, 1f)) {
            val pitch = if (s < 0) pose.leftArmPitch else pose.rightArmPitch
            val roll = if (s < 0) pose.leftArmRoll else pose.rightArmRoll
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.29f, 1.22f, 0f)
            Matrix.rotateM(torsoMat, 0, pitch, 1f, 0f, 0f)
            Matrix.rotateM(torsoMat, 0, -roll, 0f, 0f, 1f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.05f, -0.45f, 0.08f)
            Matrix.rotateM(tempMat, 0, 90f, 0f, 1f, 0f)
            if (master) Matrix.rotateM(tempMat, 0, spin, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.20f, 0.20f, 0.14f)
            uploadWorldAndDraw(torusRingMesh)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Namor minifigure faithfully matching reference: bronze bare torso w/ gold collar & belt, teal chevron trunks, pointed ears w/ teal fins & white ankle wings! */
    private fun drawNamorMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        val classic = skin == 1

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.85f)
        GLES20.glUniform1f(wSpecPow, 42f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.2f, pose.hitFlash * 0.2f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.08f * sqXZ, 1.08f * sqY, 1.08f * sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        val legTex = if (classic) texNamorLegsClassic else texNamorLegsTalokan
        // Trunks waist + bare bronze legs with chevron shorts
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, legTex)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, legTex)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
            // Iconic tiny WHITE feathered ankle wings + gold cuff on outer lower leg!
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.94f, 0.78f, 0.22f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.12f, -0.44f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.05f, 0.12f, 0.14f)
            uploadWorldAndDraw(boxMesh)
            GLES20.glUniform3f(wColor, 0.96f, 0.98f, 1.0f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.17f, -0.42f, -0.08f)
            Matrix.rotateM(tempMat, 0, s * -16f, 0f, 1f, 0f)
            Matrix.rotateM(tempMat, 0, -24f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.04f, 0.22f, 0.18f)
            uploadWorldAndDraw(boxMesh)
        }
        // Bare bronze torso with ornate golden collar necklace & belt
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texNamorTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        // Intense bronze face
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texNamorFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)

        // Slicked-back black hairpiece + pointed bronze/teal ears!
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.08f, 0.09f, 0.11f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.19f, -0.04f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.44f, 0.22f, 0.46f)
        uploadWorldAndDraw(boxMesh)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.06f, -0.18f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.40f, 0.30f, 0.16f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            GLES20.glUniform3f(wColor, 0.77f, 0.45f, 0.23f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.24f, 0.02f, -0.02f)
            Matrix.rotateM(tempMat, 0, s * -18f, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.11f, 0.12f, 0.14f)
            uploadWorldAndDraw(boxMesh)
            // Teal Talokanil ear ornament accent
            GLES20.glUniform3f(wColor, 0.12f, 0.68f, 0.66f)
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.26f, 0.06f, -0.05f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.06f, 0.09f, 0.09f)
            uploadWorldAndDraw(boxMesh)
        }
        // Bare bronze arms/hands
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, 0.77f, 0.45f, 0.23f, 0.77f, 0.45f, 0.23f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, 0.77f, 0.45f, 0.23f, 0.77f, 0.45f, 0.23f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /**
     * Shared sculpted LEGO Marvel Super Heroes BigFig body matching authentic 7cm vs 4cm proportions:
     * wide barrel chest, cylindrical shoulder drums, thick rounded muscular arms, real C-grip LEGO hands,
     * sculpted shorts/pelvis, and wide flat-footed straight hip-hinged legs (NO bent knees!).
     */
    private fun drawLegoBigFigBody(
        pose: PlayerRenderPose,
        skinR: Float, skinG: Float, skinB: Float,
        legTex: Int,
        chestTex: Int,
        faceTex: Int,
        shortsTex: Int,
        shortsR: Float, shortsG: Float, shortsB: Float,
        armR: Float = skinR, armG: Float = skinG, armB: Float = skinB,
        handR: Float = skinR, handG: Float = skinG, handB: Float = skinB,
        specStr: Float = 0.85f,
        specPow: Float = 44f,
        scaleX: Float = 1.56f,
        scaleY: Float = 1.56f,
        scaleZ: Float = 1.56f,
        isArmorLegs: Boolean = false,
        drawBracers: Boolean = false,
        toeLineColor: Triple<Float, Float, Float>? = null,
        onExtraProps: ((FloatArray, FloatArray) -> Unit)? = null
    ) {
        val isPlayerSelf = pose === engine.pose
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, specStr)
        GLES20.glUniform1f(wSpecPow, specPow)
        val em = if (isPlayerSelf && engine.isHulk100 && (
                engine.selectedCharacter == PlayableCharacter.HULK ||
                    engine.selectedCharacter == PlayableCharacter.RED_HULK ||
                    engine.selectedCharacter == PlayableCharacter.HULK_MAESTRO
                )
        ) 0.22f else 0f
        val emRed = engine.selectedCharacter == PlayableCharacter.RED_HULK
        GLES20.glUniform3f(
            wEmissive,
            pose.hitFlash * 0.9f + if (emRed) em else 0f,
            pose.hitFlash * 0.18f + if (!emRed) em else 0f,
            pose.hitFlash * 0.12f
        )

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, scaleX, scaleY, scaleZ)

        // 1. Sculpted BigFig pelvis / shorts block (exact rounded rear glute curve + front fold!)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        if (shortsTex != 0) {
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform3f(wColor, 1f, 1f, 1f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shortsTex)
        } else {
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, shortsR, shortsG, shortsB)
        }
        System.arraycopy(playerMat, 0, modelMat, 0, 16)
        uploadWorldAndDraw(bigFigPelvisMesh)

        // 2. Sculpted crouched-stance rigid hip-hinged legs + torn cuffs + huge 5-toed flat feet!
        for (s in floatArrayOf(-1f, 1f)) {
            val isLeft = s < 0f
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.23f, 0.68f, -0.03f)
            Matrix.rotateM(torsoMat, 0, if (isLeft) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            System.arraycopy(torsoMat, 0, modelMat, 0, 16)

            // Upper shorts thigh with sculpted jagged torn cuff lip
            if (shortsTex != 0) {
                GLES20.glUniform1f(wUseTex, 1f)
                GLES20.glUniform3f(wColor, 1f, 1f, 1f)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shortsTex)
            } else {
                GLES20.glUniform1f(wUseTex, 0f)
                GLES20.glUniform3f(wColor, shortsR, shortsG, shortsB)
            }
            uploadWorldAndDraw(if (isLeft) bigFigLegShortsL else bigFigLegShortsR)

            // Lower bare muscular knee/calf sweeping back + huge flat square-front 5-toed foot (sole at y=0.0!)
            if (isArmorLegs && legTex != 0) {
                GLES20.glUniform1f(wUseTex, 1f)
                GLES20.glUniform3f(wColor, 1f, 1f, 1f)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, legTex)
            } else {
                GLES20.glUniform1f(wUseTex, 0f)
                GLES20.glUniform3f(wColor, skinR, skinG, skinB)
            }
            uploadWorldAndDraw(if (isLeft) bigFigLegLowerL else bigFigLegLowerR)
        }

        // 3. Massive hunched V-tapered BigFig torso (pec slabs, 6-pack abs, spine trench, scapula blades!)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, chestTex)
        System.arraycopy(playerMat, 0, modelMat, 0, 16)
        uploadWorldAndDraw(bigFigTorsoMesh)

        // 4. Squat recessed rounded-cylinder BigFig head nestled between the trapezius collars!
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, faceTex)
        Matrix.translateM(bigFigHeadMat, 0, playerMat, 0, 0f, 1.59f + pose.headBobY, 0.14f)
        Matrix.rotateM(bigFigHeadMat, 0, pose.headYawDeg.coerceIn(-28f, 28f), 0f, 1f, 0f)
        System.arraycopy(bigFigHeadMat, 0, modelMat, 0, 16)
        uploadWorldAndDraw(bigFigHeadMesh)

        // 5. Huge curved muscular BigFig arms (flat shoulder pin seam!) + chunky octagonal C-grip hands!
        for (s in floatArrayOf(-1f, 1f)) {
            val isLeft = s < 0f
            val armPitch = if (isLeft) pose.leftArmPitch else pose.rightArmPitch
            val armRoll = if (isLeft) pose.leftArmRoll else pose.rightArmRoll
            Matrix.translateM(tempMat, 0, playerMat, 0, s * 0.50f, 1.38f, -0.04f)
            Matrix.rotateM(tempMat, 0, armPitch, 1f, 0f, 0f)
            Matrix.rotateM(tempMat, 0, s * (armRoll * 0.25f), 0f, 0f, 1f)

            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, armR, armG, armB)
            System.arraycopy(tempMat, 0, modelMat, 0, 16)
            uploadWorldAndDraw(if (isLeft) bigFigArmL else bigFigArmR)

            // Maestro gold double-ridged arm bracer cuff around thick forearm
            if (drawBracers) {
                GLES20.glUniform3f(wColor, 0.86f, 0.68f, 0.24f)
                Matrix.translateM(modelMat, 0, tempMat, 0, s * 0.23f, -0.62f, 0.15f)
                Matrix.rotateM(modelMat, 0, -24f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, 0.21f, 0.085f, 0.22f)
                uploadWorldAndDraw(smoothCylMesh)
            }

            // Chunky octagonal beveled LEGO BigFig C-grip hand attached cleanly at wrist seam!
            val targetHandMat = if (isLeft) bigFigLeftHandMat else bigFigRightHandMat
            Matrix.translateM(targetHandMat, 0, tempMat, 0, s * 0.23f, -0.74f, 0.22f)
            Matrix.rotateM(targetHandMat, 0, -20f, 1f, 0f, 0f)
            Matrix.rotateM(targetHandMat, 0, s * -14f, 0f, 1f, 0f)
            GLES20.glUniform3f(wColor, handR, handG, handB)
            System.arraycopy(targetHandMat, 0, modelMat, 0, 16)
            uploadWorldAndDraw(if (isLeft) bigFigHandL else bigFigHandR)
        }

        // 6. Character-specific sculpted hair, helmet, beard, tongue, Gauntlet, sword, & aura!
        onExtraProps?.invoke(playerMat, bigFigHeadMat)

        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wUseTex, 1f)
    }

    /** Pulsing translucent glowing aura shell + rising spinning rings for 100% Hulk/Red Hulk/Maestro mode! */
    private fun drawBigFigAura(root: FloatArray, isRed: Boolean) {
        val t = engine.timeSeconds
        val ar = if (isRed) 1.0f else 0.18f
        val ag = if (isRed) 0.16f else 1.0f
        val ab = if (isRed) 0.08f else 0.28f
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, ar, ag, ab)
        GLES20.glUniform3f(wEmissive, ar * 1.4f, ag * 1.4f, ab * 1.4f)
        GLES20.glUniform1f(wAlpha, 0.36f + 0.14f * sin(t * 7.5f))
        // Two rising swirling gamma/heat energy rings
        for (i in 0..2) {
            val phase = ((t * 1.4f + i * 0.33f) % 1f)
            val ry = 0.22f + phase * 1.95f
            val rScale = 0.85f + sin(phase * 3.14f) * 0.32f
            Matrix.translateM(modelMat, 0, root, 0, 0f, ry, 0f)
            Matrix.rotateM(modelMat, 0, t * 140f + i * 60f, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, rScale, rScale, 0.14f)
            uploadWorldAndDraw(torusRingMesh)
        }
        // Subtle glowing flame aura halo around shoulders/back
        GLES20.glUniform1f(wAlpha, 0.16f + 0.07f * sin(t * 11f))
        Matrix.translateM(modelMat, 0, root, 0, 0f, 1.10f, 0f)
        val hs = 1.04f + 0.05f * sin(t * 9f)
        Matrix.scaleM(modelMat, 0, hs * 0.88f, hs * 1.18f, hs * 0.72f)
        uploadWorldAndDraw(sphereLo)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glDepthMask(true)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
    }

    /** Authentic LEGO Marvel BigFig THANOS: golden striped helmet, pauldrons, 6-stone red-gold Gauntlet & double-bladed sword! */
    private fun drawThanosBigFig(pose: PlayerRenderPose, skin: Int) {
        drawLegoBigFigBody(
            pose = pose,
            skinR = 0.48f, skinG = 0.24f, skinB = 0.65f,
            legTex = texThanosShorts,
            chestTex = texThanosArmor,
            faceTex = texThanosFace,
            shortsTex = texThanosShorts,
            shortsR = 0.14f, shortsG = 0.17f, shortsB = 0.27f,
            armR = 0.48f, armG = 0.24f, armB = 0.65f,
            handR = 0.78f, handG = 0.14f, handB = 0.12f, // Red-gold Infinity Gauntlet!
            specStr = 0.94f, specPow = 60f,
            scaleX = 1.60f, scaleY = 1.60f, scaleZ = 1.60f,
            isArmorLegs = true
        ) { root, headMat ->
            GLES20.glUniform1f(wUseTex, 0f)
            // Gold armored dome helmet with 3 dark navy vertical bands seated cleanly over bigFigHeadMesh
            GLES20.glUniform3f(wColor, 0.88f, 0.70f, 0.18f)
            Matrix.translateM(tempMat, 0, headMat, 0, 0f, 0.16f, -0.02f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.265f, 0.185f, 0.265f)
            uploadWorldAndDraw(sphereLo)
            GLES20.glUniform3f(wColor, 0.14f, 0.18f, 0.30f)
            for (i in -1..1) {
                Matrix.translateM(tempMat, 0, headMat, 0, i * 0.105f, 0.20f, -0.01f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.052f, 0.175f, 0.29f)
                uploadWorldAndDraw(boxMesh)
            }
            // Broad gold shoulder pauldrons hugging the flat BigFig shoulders
            GLES20.glUniform3f(wColor, 0.88f, 0.70f, 0.18f)
            for (s in floatArrayOf(-1f, 1f)) {
                Matrix.translateM(tempMat, 0, root, 0, s * 0.56f, 1.50f, -0.04f)
                Matrix.rotateM(tempMat, 0, s * -16f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.30f, 0.12f, 0.42f)
                uploadWorldAndDraw(boxMesh)
            }
            // Gold armored collar plates wrapping the upper trapezius back
            Matrix.translateM(tempMat, 0, root, 0, 0f, 1.44f, -0.22f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.46f, 0.16f, 0.20f)
            uploadWorldAndDraw(sphereLo)

            // RIGHT HAND: Red-Gold Nano/Infinity Gauntlet LOCKED directly onto moving bigFigRightHandMat!
            val stoneColors = arrayOf(
                Triple(0.76f, 0.18f, 1.0f), // Power (purple)
                Triple(0.14f, 0.58f, 1.0f), // Space (blue)
                Triple(1.0f, 0.14f, 0.20f), // Reality (red)
                Triple(1.0f, 0.58f, 0.08f), // Soul (orange)
                Triple(0.14f, 1.0f, 0.42f), // Time (green)
                Triple(1.0f, 0.90f, 0.16f)  // Mind (yellow)
            )
            // Gold wrist cuff rim on gauntlet
            GLES20.glUniform3f(wColor, 0.90f, 0.72f, 0.20f)
            Matrix.translateM(modelMat, 0, bigFigRightHandMat, 0, 0f, -0.03f, 0f)
            Matrix.scaleM(modelMat, 0, 0.19f, 0.09f, 0.20f)
            uploadWorldAndDraw(smoothCylMesh)
            // Glowing 6 Infinity Stones across back knuckles of gauntlet!
            for (gi in 0 until 6) {
                val sc = stoneColors[gi]
                val selected = engine.selectedInfinityStone == gi
                GLES20.glUniform3f(wColor, sc.first, sc.second, sc.third)
                GLES20.glUniform3f(
                    wEmissive,
                    sc.first * if (selected) 1.6f else 1.0f,
                    sc.second * if (selected) 1.6f else 1.0f,
                    sc.third * if (selected) 1.6f else 1.0f
                )
                val gz = if (gi == 5) 0f else ((gi - 2f) * 0.068f)
                val gy = if (gi == 5) -0.17f else -0.26f
                val gx = if (gi == 5) 0.20f else 0.23f
                Matrix.translateM(modelMat, 0, bigFigRightHandMat, 0, gx, gy, gz)
                val sr = if (gi == 5) 0.056f else 0.038f
                Matrix.scaleM(modelMat, 0, sr, sr, sr)
                uploadWorldAndDraw(sphereLo)
            }
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

            // LEFT HAND: Giant Thanos Double-Bladed Sword LOCKED inside bigFigLeftHandMat C-grip cavity!
            Matrix.translateM(tempMat, 0, bigFigLeftHandMat, 0, -0.01f, -0.23f, 0.0f)
            Matrix.rotateM(tempMat, 0, 12f, 1f, 0f, 0f)
            Matrix.rotateM(tempMat, 0, -10f, 0f, 0f, 1f)
            // Gold hilt grip inside C-claw
            GLES20.glUniform3f(wColor, 0.88f, 0.70f, 0.18f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.055f, 0.36f, 0.055f)
            uploadWorldAndDraw(smoothCylMesh)
            // Top & bottom giant silver blades
            GLES20.glUniform3f(wColor, 0.78f, 0.80f, 0.84f)
            for (dir in floatArrayOf(-1f, 1f)) {
                Matrix.translateM(modelMat, 0, tempMat, 0, 0f, dir * 0.68f, 0f)
                Matrix.scaleM(modelMat, 0, 0.04f, 0.96f, 0.22f)
                uploadWorldAndDraw(boxMesh)
            }
        }
    }

    /**
     * Authentic LEGO Marvel BigFig Hulks matching the exact 4-view turnaround + uploaded photos:
     * variant 0 = HULK (olive green, shaggy black sculpted hair, purple Avengers shorts)
     * variant 1 = RED_HULK (crimson red, shaggy black sculpted hair, glowing yellow eyes, black shorts)
     * variant 2 = HULK_MAESTRO (darker sage green, white sculpted hair & beard, gold necklace, gold arm bracers, torn dark shorts)
     */
    private fun drawHulkBigFig(pose: PlayerRenderPose, skin: Int, variant: Int) {
        val isRed = variant == 1
        val isMaestro = variant == 2
        val sr = if (isRed) 0.86f else if (isMaestro) 0.35f else 0.50f
        val sg = if (isRed) 0.13f else if (isMaestro) 0.56f else 0.59f
        val sb = if (isRed) 0.10f else if (isMaestro) 0.29f else 0.23f
        val faceTex = if (isRed) texRedHulkFace else if (isMaestro) texMaestroFace else texHulkFace
        val chestTex = if (isRed) texRedHulkChest else if (isMaestro) texMaestroChest else texHulkChest
        val shortsTex = if (isRed) 0 else if (isMaestro) texMaestroShorts else texHulkShorts
        val power100 = (pose === engine.pose && engine.isHulk100) || skin == 1

        drawLegoBigFigBody(
            pose = pose,
            skinR = sr, skinG = sg, skinB = sb,
            legTex = 0,
            chestTex = chestTex,
            faceTex = faceTex,
            shortsTex = shortsTex,
            shortsR = 0.09f, shortsG = 0.09f, shortsB = 0.11f,
            specStr = if (isRed) 0.90f else 0.78f,
            specPow = if (isRed) 48f else 36f,
            scaleX = if (isMaestro) 1.60f else 1.56f,
            scaleY = if (isMaestro) 1.60f else 1.56f,
            scaleZ = if (isMaestro) 1.60f else 1.56f,
            drawBracers = isMaestro
        ) { root, headMat ->
            GLES20.glUniform1f(wUseTex, 0f)
            if (isMaestro) {
                // Exact sculpted turnaround hair cap + full puffy beard & flowing mustache in snow white!
                GLES20.glUniform3f(wColor, 0.93f, 0.94f, 0.96f)
                Matrix.translateM(modelMat, 0, headMat, 0, 0f, 0.02f, 0f)
                uploadWorldAndDraw(bigFigHairMesh)
                // Main full sculpted chest beard puff
                Matrix.translateM(tempMat, 0, headMat, 0, 0f, -0.22f, 0.20f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.30f, 0.24f, 0.20f)
                uploadWorldAndDraw(sphereLo)
                // Flowing mustache side wings
                for (s in floatArrayOf(-1f, 1f)) {
                    Matrix.translateM(tempMat, 0, headMat, 0, s * 0.20f, -0.10f, 0.16f)
                    Matrix.rotateM(tempMat, 0, s * -20f, 0f, 0f, 1f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, 0.14f, 0.19f, 0.15f)
                    uploadWorldAndDraw(sphereLo)
                }
                // Gold medallion collar ring draped across upper sculpted pecs
                GLES20.glUniform3f(wColor, 0.94f, 0.78f, 0.24f)
                Matrix.translateM(tempMat, 0, root, 0, 0f, 1.44f, 0.18f)
                Matrix.rotateM(tempMat, 0, 68f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.34f, 0.32f, 0.12f)
                uploadWorldAndDraw(torusRingMesh)
            } else {
                // EXACT sculpted shaggy layered hair cap from the 4-view turnaround!
                GLES20.glUniform3f(wColor, 0.08f, 0.08f, 0.10f)
                Matrix.translateM(modelMat, 0, headMat, 0, 0f, 0.02f, 0f)
                uploadWorldAndDraw(bigFigHairMesh)
            }
            // Pulsing glowing GREEN or RED 100% power aura!
            if (power100) {
                drawBigFigAura(root, isRed = isRed)
            }
        }
    }

    /** Authentic glossy jet-black LEGO Marvel BigFig VENOM on the sculpted turnaround base! */
    private fun drawVenomBigFig(pose: PlayerRenderPose, skin: Int) {
        drawLegoBigFigBody(
            pose = pose,
            skinR = 0.07f, skinG = 0.075f, skinB = 0.095f,
            legTex = 0,
            chestTex = texVenomChest,
            faceTex = texVenomFace,
            shortsTex = 0,
            shortsR = 0.06f, shortsG = 0.065f, shortsB = 0.085f,
            specStr = 1.0f, specPow = 86f,
            scaleX = 1.56f, scaleY = 1.56f, scaleZ = 1.56f
        ) { _, headMat ->
            GLES20.glUniform1f(wUseTex, 0f)
            // Rounded glossy symbiote dome top (no flat LEGO stud!)
            GLES20.glUniform3f(wColor, 0.07f, 0.075f, 0.095f)
            Matrix.translateM(tempMat, 0, headMat, 0, 0f, 0.16f, -0.01f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.24f, 0.16f, 0.24f)
            uploadWorldAndDraw(sphereLo)
            // Iconic curling pink symbiote tongue hanging out of jaws!
            GLES20.glUniform3f(wColor, 0.94f, 0.44f, 0.54f)
            Matrix.translateM(tempMat, 0, headMat, 0, 0.03f, -0.14f, 0.25f)
            Matrix.rotateM(tempMat, 0, 28f, 1f, 0f, 0f)
            Matrix.rotateM(tempMat, 0, -14f, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.07f, 0.23f, 0.045f)
            uploadWorldAndDraw(sphereLo)
        }
    }

    /** Redesigned authentic LEGO Marvel BigFig BESTIA (Beast) on the sculpted turnaround base! */
    private fun drawBeastBigFig(pose: PlayerRenderPose, skin: Int) {
        val withGlasses = skin == 1
        drawLegoBigFigBody(
            pose = pose,
            skinR = 0.13f, skinG = 0.38f, skinB = 0.74f,
            legTex = 0,
            chestTex = texBeastBigChest,
            faceTex = if (withGlasses) texBeastBigFaceGlasses else texBeastBigFace,
            shortsTex = texBeastBigShorts,
            shortsR = 0.95f, shortsG = 0.82f, shortsB = 0.16f,
            specStr = 0.72f, specPow = 32f,
            scaleX = 1.54f, scaleY = 1.54f, scaleZ = 1.54f
        ) { _, headMat ->
            GLES20.glUniform1f(wUseTex, 0f)
            // Sculpted wild royal-blue Beast mane using the exact BigFig hairpiece + horned ear tufts!
            GLES20.glUniform3f(wColor, 0.13f, 0.39f, 0.76f)
            Matrix.translateM(modelMat, 0, headMat, 0, 0f, 0.02f, 0f)
            uploadWorldAndDraw(bigFigHairMesh)
            for (s in floatArrayOf(-1f, 1f)) {
                Matrix.translateM(tempMat, 0, headMat, 0, s * 0.22f, 0.24f, -0.02f)
                Matrix.rotateM(tempMat, 0, s * -28f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.11f, 0.19f, 0.11f)
                uploadWorldAndDraw(coneMesh)
                // Dark charcoal sideburns
                GLES20.glUniform3f(wColor, 0.18f, 0.21f, 0.28f)
                Matrix.translateM(tempMat, 0, headMat, 0, s * 0.23f, -0.04f, 0.03f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.095f, 0.18f, 0.13f)
                uploadWorldAndDraw(sphereLo)
                GLES20.glUniform3f(wColor, 0.13f, 0.39f, 0.76f)
            }
        }
    }

    /** Shared classic 4-view LEGO minifigure renderer for all 11 new heroes with flush sculpted accessories. */
    private fun drawNewMinifigHero(pose: PlayerRenderPose, c: PlayableCharacter) {
        val isSelf = (pose === engine.pose)
        val lokiGold = isSelf && engine.isLokiGolden && c == PlayableCharacter.LOKI
        val strangeSup = isSelf && engine.isStrangeSupreme && c == PlayableCharacter.DR_STRANGE
        val strangeShield = isSelf && engine.isStrangeShield && c == PlayableCharacter.DR_STRANGE
        val spiderBoost = isSelf && engine.isSpiderBoost && (c == PlayableCharacter.SPIDER_TOM || c == PlayableCharacter.SPIDER_ANDREW)
        val shuriSurge = isSelf && engine.isShuriSurge && c == PlayableCharacter.SHURI

        val faceTex: Int; val bodyTex: Int; val legTex: Int
        val armR: Float; val armG: Float; val armB: Float
        val handR: Float; val handG: Float; val handB: Float
        val waistR: Float; val waistG: Float; val waistB: Float
        val hipR: Float; val hipG: Float; val hipB: Float
        when (c) {
            PlayableCharacter.LOKI -> {
                faceTex = texLokiFace; bodyTex = texLokiBody; legTex = texLokiLegs
                armR = 0.09f; armG = 0.26f; armB = 0.15f
                handR = 0.92f; handG = 0.76f; handB = 0.62f
                waistR = 0.08f; waistG = 0.22f; waistB = 0.13f
                hipR = 0.08f; hipG = 0.22f; hipB = 0.13f
            }
            PlayableCharacter.GHOST_RIDER -> {
                faceTex = texGhostFace; bodyTex = texGhostBody; legTex = texGhostLegs
                armR = 0.08f; armG = 0.08f; armB = 0.10f
                handR = 0.09f; handG = 0.09f; handB = 0.11f
                waistR = 0.08f; waistG = 0.08f; waistB = 0.10f
                hipR = 0.08f; hipG = 0.08f; hipB = 0.10f
            }
            PlayableCharacter.MOON_KNIGHT -> {
                faceTex = texMoonFace; bodyTex = texMoonBody; legTex = texMoonLegs
                armR = 0.96f; armG = 0.97f; armB = 0.99f
                handR = 0.97f; handG = 0.97f; handB = 0.99f
                waistR = 0.94f; waistG = 0.95f; waistB = 0.98f
                hipR = 0.92f; hipG = 0.93f; hipB = 0.96f
            }
            PlayableCharacter.SPIDER_TOM -> {
                faceTex = texTomFace; bodyTex = texTomBody; legTex = texTomLegs
                armR = 0.84f; armG = 0.12f; armB = 0.12f
                handR = 0.84f; handG = 0.12f; handB = 0.12f
                waistR = 0.08f; waistG = 0.17f; waistB = 0.42f
                hipR = 0.08f; hipG = 0.17f; hipB = 0.42f
            }
            PlayableCharacter.SPIDER_ANDREW -> {
                faceTex = texAndrewFace; bodyTex = texAndrewBody; legTex = texAndrewLegs
                armR = 0.07f; armG = 0.15f; armB = 0.34f
                handR = 0.78f; handG = 0.11f; handB = 0.12f
                waistR = 0.07f; waistG = 0.15f; waistB = 0.34f
                hipR = 0.07f; hipG = 0.15f; hipB = 0.34f
            }
            PlayableCharacter.SPIDER_MILES -> {
                faceTex = texMilesFace; bodyTex = texMilesBody; legTex = texMilesLegs
                armR = 0.08f; armG = 0.08f; armB = 0.10f
                handR = 0.84f; handG = 0.13f; handB = 0.13f
                waistR = 0.08f; waistG = 0.08f; waistB = 0.10f
                hipR = 0.08f; hipG = 0.08f; hipB = 0.10f
            }
            PlayableCharacter.DR_STRANGE -> {
                faceTex = texStrangeFace; bodyTex = texStrangeBody; legTex = texStrangeLegs
                armR = 0.08f; armG = 0.22f; armB = 0.44f
                handR = 0.92f; handG = 0.76f; handB = 0.62f
                waistR = 0.07f; waistG = 0.18f; waistB = 0.38f
                hipR = 0.07f; hipG = 0.18f; hipB = 0.38f
            }
            PlayableCharacter.KANG -> {
                faceTex = texKangFace; bodyTex = texKangBody; legTex = texKangLegs
                armR = 0.11f; armG = 0.66f; armB = 0.22f
                handR = 0.66f; handG = 0.15f; handB = 0.52f
                waistR = 0.11f; waistG = 0.66f; waistB = 0.22f
                hipR = 0.11f; hipG = 0.66f; hipB = 0.22f
            }
            PlayableCharacter.NIGHTCRAWLER -> {
                faceTex = texNightFace; bodyTex = texNightBody; legTex = texNightLegs
                armR = 0.08f; armG = 0.09f; armB = 0.11f
                handR = 0.09f; handG = 0.10f; handB = 0.12f
                waistR = 0.09f; waistG = 0.42f; waistB = 0.82f
                hipR = 0.08f; hipG = 0.09f; hipB = 0.11f
            }
            PlayableCharacter.MYSTIQUE -> {
                faceTex = texMystiqueFace; bodyTex = texMystiqueBody; legTex = texMystiqueLegs
                armR = 0.95f; armG = 0.96f; armB = 0.98f
                handR = 0.09f; handG = 0.42f; handB = 0.82f
                waistR = 0.92f; waistG = 0.94f; waistB = 0.97f
                hipR = 0.92f; hipG = 0.94f; hipB = 0.97f
            }
            else -> { // SHURI
                faceTex = texShuriFace; bodyTex = texShuriBody; legTex = texShuriLegs
                armR = 0.08f; armG = 0.09f; armB = 0.11f
                handR = 0.09f; handG = 0.10f; handB = 0.12f
                waistR = 0.08f; waistG = 0.09f; waistB = 0.11f
                hipR = 0.08f; hipG = 0.09f; hipB = 0.11f
            }
        }

        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        val emR = when {
            pose.hitFlash > 0.05f -> pose.hitFlash * 0.9f
            lokiGold -> 0.62f
            strangeSup -> 0.34f
            shuriSurge -> 0.36f
            spiderBoost -> 0.22f
            else -> 0f
        }
        val emG = when {
            pose.hitFlash > 0.05f -> pose.hitFlash * 0.15f
            lokiGold -> 0.46f
            strangeSup -> 0.10f
            shuriSurge -> 0.08f
            spiderBoost -> 0.05f
            else -> 0f
        }
        val emB = when {
            pose.hitFlash > 0.05f -> pose.hitFlash * 0.15f
            lokiGold -> 0.06f
            strangeSup -> 0.58f
            shuriSurge -> 0.54f
            spiderBoost -> 0.08f
            else -> 0f
        }

        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1f(wSpecStr, if (lokiGold) 1.0f else 0.90f)
        GLES20.glUniform1f(wSpecPow, if (lokiGold) 76f else 52f)
        GLES20.glUniform3f(wEmissive, emR, emG, emB)
        GLES20.glUniform2f(wUvScale, 1f, 1f)

        // Exact proven vertical stacking matching drawSpiderMan / drawCyclopsMinifig (feet flush at y = 0!)
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // 1. Flat pelvis / waist block & center hip divider
        GLES20.glUniform1f(wUseTex, 0f)
        if (lokiGold) {
            GLES20.glUniform3f(wColor, 0.96f, 0.76f, 0.18f)
        } else {
            GLES20.glUniform3f(wColor, waistR, waistG, waistB)
        }
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.58f, 0.14f, 0.26f)
        uploadWorldAndDraw(boxMesh)
        if (!lokiGold) GLES20.glUniform3f(wColor, hipR, hipG, hipB)
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 0.56f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.048f, 0.20f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        // 2. Classic LEGO legs (rounded hip pivot at y=0.62, flat soles flush at y=0.00!)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, legTex)
        GLES20.glUniform1f(wUseTex, 1f)
        if (lokiGold) GLES20.glUniform3f(wColor, 1.0f, 0.84f, 0.28f) else GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        for (side in floatArrayOf(-1f, 1f)) {
            val pitch = if (side < 0f) pose.leftLegPitch else pose.rightLegPitch
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.148f, 0.62f, 0f)
            Matrix.rotateM(tempMat, 0, pitch, 1f, 0f, 0f)
            System.arraycopy(tempMat, 0, modelMat, 0, 16)
            uploadWorldAndDraw(figLegMesh)
        }

        // 3. Beveled trapezoid torso (centered at y=1.03, bottom=0.76 flush on pelvis, top=1.30)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bodyTex)
        GLES20.glUniform1f(wUseTex, 1f)
        if (lokiGold) GLES20.glUniform3f(wColor, 1.0f, 0.84f, 0.26f) else GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        System.arraycopy(torsoMat, 0, modelMat, 0, 16)
        uploadWorldAndDraw(figTorsoMesh)

        // 4. Smooth tubular bent LEGO arms pinned cleanly inside shoulders + wrist pins + solid C-grip hands
        GLES20.glUniform1f(wUseTex, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            val pitch = if (side < 0f) pose.leftArmPitch else pose.rightArmPitch
            val rawRoll = if (side < 0f) pose.leftArmRoll else pose.rightArmRoll
            // Negate roll so positive leftArmRoll flares OUTWARD (-X), never clipping inside chest!
            val roll = (-rawRoll * 0.58f).coerceIn(if (side < 0f) -40f else -8f, if (side < 0f) 8f else 40f)
            Matrix.translateM(newHeroArmMat, 0, playerMat, 0, side * 0.252f, 1.225f, 0f)
            Matrix.rotateM(newHeroArmMat, 0, roll, 0f, 0f, 1f)
            Matrix.rotateM(newHeroArmMat, 0, pitch, 1f, 0f, 0f)
            if (lokiGold) GLES20.glUniform3f(wColor, 0.98f, 0.78f, 0.18f) else GLES20.glUniform3f(wColor, armR, armG, armB)
            System.arraycopy(newHeroArmMat, 0, modelMat, 0, 16)
            uploadWorldAndDraw(if (side < 0f) minifigArmL else minifigArmR)

            // Wrist cuff pin & solid C-grip hand attached cleanly at buildArm's exact wrist end (side*0.098, -0.43, 0.075)
            if (lokiGold) GLES20.glUniform3f(wColor, 1.0f, 0.84f, 0.24f) else GLES20.glUniform3f(wColor, handR, handG, handB)
            Matrix.translateM(tempMat, 0, newHeroArmMat, 0, side * 0.098f, -0.445f, 0.078f)
            Matrix.rotateM(tempMat, 0, -18f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.088f, 0.095f, 0.088f)
            uploadWorldAndDraw(limbMesh)

            Matrix.translateM(tempMat, 0, newHeroArmMat, 0, side * 0.098f, -0.525f, 0.115f)
            Matrix.rotateM(tempMat, 0, -22f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.96f, 0.96f, 0.96f)
            uploadWorldAndDraw(figHandMesh)
        }

        // 5. Smooth cylindrical LEGO head seated flush on torso neck deck (y=1.545, neck bottom=1.29)
        Matrix.translateM(newHeroHeadMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.rotateM(newHeroHeadMat, 0, pose.headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(newHeroHeadMat, 0, pose.headPitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(newHeroHeadMat, 0, 1.05f, 1.04f, 1.05f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, faceTex)
        GLES20.glUniform1f(wUseTex, 1f)
        if (lokiGold) GLES20.glUniform3f(wColor, 1.0f, 0.86f, 0.32f) else GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
        uploadWorldAndDraw(figHeadMesh)

        // 6. Character-specific sculpted accessories — double-sided where open shells are visible!
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        when (c) {
            PlayableCharacter.LOKI -> {
                // Dark green draped cloak + thick wrapped scarf stole matching HL-0113
                if (lokiGold) GLES20.glUniform3f(wColor, 0.96f, 0.74f, 0.14f) else GLES20.glUniform3f(wColor, 0.08f, 0.25f, 0.14f)
                Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.29f, -0.14f)
                System.arraycopy(tempMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigCape)
                // Wrapped neck scarf cowl resting flush on torso shoulders
                Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.30f, 0f)
                Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.31f, 0.25f, 0.45f)
                uploadWorldAndDraw(torusRingMesh)
                // Flowing shoulder-length black hair hugging head seamlessly
                if (lokiGold) GLES20.glUniform3f(wColor, 0.98f, 0.80f, 0.18f) else GLES20.glUniform3f(wColor, 0.07f, 0.07f, 0.09f)
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigLokiHair)
                // Dark metallic headband + sleek curved tapering horns attached flush to temples
                if (lokiGold) GLES20.glUniform3f(wColor, 1.0f, 0.84f, 0.16f) else GLES20.glUniform3f(wColor, 0.10f, 0.11f, 0.12f)
                Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, 0f, 0.145f, 0.02f)
                Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.27f, 0.26f, 0.30f)
                uploadWorldAndDraw(torusRingMesh)
                for (s in floatArrayOf(-1f, 1f)) {
                    Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, s * 0.195f, 0.145f, 0.08f)
                    Matrix.rotateM(tempMat, 0, 16f, 1f, 0f, 0f)
                    System.arraycopy(tempMat, 0, modelMat, 0, 16)
                    uploadWorldAndDraw(if (s < 0f) minifigLokiHornL else minifigLokiHornR)
                }
            }
            PlayableCharacter.GHOST_RIDER -> {
                // Full blazing flame head wrapping ENTIRE crown, back & sides down to jawline (matches sh267.original.jpeg!)
                val flicker = sin(engine.timeSeconds * 14f)
                val pulseY = 1.0f + flicker * 0.045f
                val pulseXZ = 1.0f + sin(engine.timeSeconds * 11f) * 0.025f
                val swayYaw = sin(engine.timeSeconds * 8.5f) * 2.5f

                // 1. Hot solid glowing golden-yellow inner flame core hugging skull tightly
                GLES20.glUniform1f(wAlpha, 1f)
                GLES20.glUniform3f(wColor, 1.0f, 0.86f, 0.16f)
                GLES20.glUniform3f(wEmissive, 1.0f, 0.72f, 0.10f)
                Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, 0f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, swayYaw * 0.5f, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, pulseXZ, pulseY, pulseXZ)
                uploadWorldAndDraw(minifigFlameInner)

                // 2. Sculpted translucent bright fiery orange outer flame mane enveloping whole top/sides/back
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glDepthMask(false)
                GLES20.glUniform1f(wAlpha, 0.72f)
                GLES20.glUniform3f(wColor, 1.0f, 0.42f, 0.03f)
                GLES20.glUniform3f(wEmissive, 1.0f, 0.44f, 0.05f)
                Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, 0f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, -swayYaw, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 1.01f + flicker * 0.03f, 1.02f - flicker * 0.04f, 1.01f)
                uploadWorldAndDraw(minifigFlameOuter)

                GLES20.glUniform1f(wAlpha, 1f)
                GLES20.glDepthMask(true)
                GLES20.glDisable(GLES20.GL_BLEND)
                GLES20.glUniform3f(wEmissive, emR, emG, emB)
            }
            PlayableCharacter.MOON_KNIGHT -> {
                // Smooth white sculpted hood + silver crescent forehead emblem + flowing cape
                GLES20.glUniform3f(wColor, 0.96f, 0.97f, 0.99f)
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigHood)
                // True sculpted silver crescent moon crest embossed onto brow of hood
                GLES20.glUniform3f(wColor, 0.56f, 0.60f, 0.68f)
                Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, 0f, 0.195f, 0.258f)
                Matrix.rotateM(tempMat, 0, -24f, 1f, 0f, 0f)
                System.arraycopy(tempMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigMoonCrescent)
                // Flowing pure white cape behind shoulders
                GLES20.glUniform3f(wColor, 0.95f, 0.96f, 0.99f)
                Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.29f, -0.14f)
                System.arraycopy(tempMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigCape)
            }
            PlayableCharacter.DR_STRANGE -> {
                // Sleek swept black hair + crisp silver-grey temple streaks matching MultiverseDrStrange.PNG
                GLES20.glUniform3f(wColor, 0.08f, 0.08f, 0.10f)
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigClassicHair)
                GLES20.glUniform3f(wColor, 0.74f, 0.76f, 0.80f)
                for (s in floatArrayOf(-1f, 1f)) {
                    Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, s * 0.232f, 0.095f, 0.055f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, 0.038f, 0.088f, 0.11f)
                    uploadWorldAndDraw(boxMesh)
                }
                // Cloak of Levitation: iconic flared crimson high collar + curved flowing red cape
                GLES20.glUniform3f(wColor, 0.78f, 0.09f, 0.11f)
                Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.27f, -0.02f)
                System.arraycopy(tempMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigHighCollar)
                Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.28f, -0.15f)
                System.arraycopy(tempMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigCape)
                // Magic Shield mandala ring when active
                if (strangeShield) {
                    GLES20.glEnable(GLES20.GL_BLEND)
                    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                    GLES20.glDepthMask(false)
                    GLES20.glUniform1f(wAlpha, 0.56f)
                    if (strangeSup) {
                        GLES20.glUniform3f(wColor, 0.62f, 0.24f, 1.0f)
                        GLES20.glUniform3f(wEmissive, 0.52f, 0.20f, 1.0f)
                    } else {
                        GLES20.glUniform3f(wColor, 1.0f, 0.64f, 0.14f)
                        GLES20.glUniform3f(wEmissive, 1.0f, 0.48f, 0.08f)
                    }
                    Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.12f, 0.62f)
                    Matrix.rotateM(tempMat, 0, engine.timeSeconds * 110f, 0f, 0f, 1f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, 0.85f, 0.85f, 0.06f)
                    uploadWorldAndDraw(torusRingMesh)
                    GLES20.glUniform1f(wAlpha, 1f)
                    GLES20.glDepthMask(true)
                    GLES20.glDisable(GLES20.GL_BLEND)
                    GLES20.glUniform3f(wEmissive, emR, emG, emB)
                }
            }
            PlayableCharacter.KANG -> {
                // Rounded magenta helmet shell tightly framing blue face + ear nodes + top stud
                GLES20.glUniform3f(wColor, 0.66f, 0.15f, 0.54f)
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigKangHelmet)
                for (s in floatArrayOf(-1f, 1f)) {
                    Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, s * 0.255f, 0.02f, -0.02f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, 0.055f, 0.13f, 0.11f)
                    uploadWorldAndDraw(boxMesh)
                }
                Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, 0f, 0.24f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.22f, 0.14f, 0.22f)
                uploadWorldAndDraw(limbMesh)
                // Glowing cyan temporal orbit ring around torso
                GLES20.glUniform3f(wEmissive, 0.18f, 0.85f, 1.0f)
                GLES20.glUniform3f(wColor, 0.30f, 0.92f, 1.0f)
                Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.02f, 0f)
                Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, engine.timeSeconds * 65f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.72f, 0.72f, 0.06f)
                uploadWorldAndDraw(torusRingMesh)
                GLES20.glUniform3f(wEmissive, emR, emG, emB)
            }
            PlayableCharacter.NIGHTCRAWLER -> {
                // Dark grey swept hair + pointed blue elf ears flush on head + curved tail from waist
                GLES20.glUniform3f(wColor, 0.36f, 0.38f, 0.42f)
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigClassicHair)
                GLES20.glUniform3f(wColor, 0.09f, 0.42f, 0.82f)
                for (s in floatArrayOf(-1f, 1f)) {
                    Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, s * 0.205f, 0.02f, 0.0f)
                    Matrix.rotateM(tempMat, 0, s * -72f, 0f, 0f, 1f)
                    Matrix.rotateM(tempMat, 0, -14f, 1f, 0f, 0f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, 0.105f, 0.155f, 0.088f)
                    uploadWorldAndDraw(coneMesh)
                }
                // Connected curved blue tail emerging cleanly from back of waist with spade arrow tip
                Matrix.translateM(tempMat, 0, playerMat, 0, 0.0f, 0.70f, -0.28f)
                Matrix.rotateM(tempMat, 0, -72f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.060f, 0.38f, 0.060f)
                uploadWorldAndDraw(limbMesh)
                Matrix.translateM(tempMat, 0, playerMat, 0, 0.04f, 0.85f, -0.52f)
                Matrix.rotateM(tempMat, 0, -34f, 1f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, -16f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.052f, 0.32f, 0.052f)
                uploadWorldAndDraw(limbMesh)
                Matrix.translateM(tempMat, 0, playerMat, 0, 0.09f, 0.98f, -0.60f)
                Matrix.rotateM(tempMat, 0, -24f, 1f, 0f, 0f)
                Matrix.rotateM(tempMat, 0, -18f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.11f, 0.18f, 0.06f)
                uploadWorldAndDraw(coneMesh)
            }
            PlayableCharacter.MYSTIQUE -> {
                // Flowing wavy auburn hair framing blue spotted face & skull tiara
                GLES20.glUniform3f(wColor, 0.78f, 0.24f, 0.08f)
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigWavyHair)
            }
            PlayableCharacter.SHURI -> {
                // Sleek Black Panther helmet ears seated flush into crown dome
                GLES20.glUniform3f(wColor, 0.07f, 0.08f, 0.10f)
                for (s in floatArrayOf(-1f, 1f)) {
                    Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, s * 0.135f, 0.155f, 0.0f)
                    Matrix.rotateM(tempMat, 0, s * -16f, 0f, 0f, 1f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, 0.145f, 0.165f, 0.125f)
                    uploadWorldAndDraw(coneMesh)
                }
                if (shuriSurge) {
                    GLES20.glEnable(GLES20.GL_BLEND)
                    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                    GLES20.glDepthMask(false)
                    GLES20.glUniform1f(wAlpha, 0.38f)
                    GLES20.glUniform3f(wColor, 0.74f, 0.26f, 1.0f)
                    GLES20.glUniform3f(wEmissive, 0.65f, 0.20f, 1.0f)
                    Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 1.05f, 0f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, 0.78f, 1.05f, 0.66f)
                    uploadWorldAndDraw(sphereLo)
                    GLES20.glUniform1f(wAlpha, 1f)
                    GLES20.glDepthMask(true)
                    GLES20.glDisable(GLES20.GL_BLEND)
                    GLES20.glUniform3f(wEmissive, emR, emG, emB)
                }
            }
            else -> Unit
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
    }

    private fun drawNpcMinifig(character: PlayableCharacter, skin: Int, x: Float, y: Float, z: Float, yaw: Float, bobY: Float) {
        val npcPose = PlayerRenderPose(
            x = x, y = y, z = z, yawDeg = yaw, headBobY = bobY,
            leftArmPitch = -8f, rightArmPitch = -8f, leftArmRoll = 8f, rightArmRoll = 8f
        )
        drawPlayableHero(npcPose, character, skin)
    }

    /** Ant-Man (Scott Lang) LEGO minifigure — scales dynamically with Pym size-shift when playable! */
    private fun drawAntManMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        val dynScale = if (pose === engine.pose) engine.customScaleCurrent.coerceIn(0.14f, 2.55f) else 1.0f
        GLES20.glUniform1f(wSpecStr, 0.90f)
        GLES20.glUniform1f(wSpecPow, 52f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.15f, pose.hitFlash * 0.15f)
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, dynScale * sqXZ, dynScale * sqY, dynScale * sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        // Hips & legs
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texAntManLegs)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        // Torso
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texAntManTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        // Metallic helmet head + red crest + antennae
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texAntManFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.06f, 1.04f, 1.06f)
        uploadWorldAndDraw(figHeadMesh)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.76f, 0.12f, 0.14f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.20f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.18f, 0.14f, 0.44f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wColor, 0.76f, 0.80f, 0.84f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.25f, 0.08f, 0.05f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.05f, 0.30f, 0.05f)
            uploadWorldAndDraw(boxMesh)
        }
        val rSuit = if (skin == 1) 0.86f else 0.78f
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, rSuit, 0.11f, 0.13f, 0.14f, 0.15f, 0.18f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, rSuit, 0.11f, 0.13f, 0.14f, 0.15f, 0.18f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Bucky (Winter Soldier) — dark tactical jacket, long brown hair & iconic metallic silver left arm with red star! */
    private fun drawBuckyMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 54f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.15f, pose.hitFlash * 0.15f)
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.04f * sqXZ, 1.04f * sqY, 1.04f * sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.11f, 0.13f, 0.18f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBuckyTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBuckyFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.04f, 1.04f, 1.04f)
        uploadWorldAndDraw(figHeadMesh)
        // Long dark brown hair sweeping past shoulders
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.20f, 0.13f, 0.09f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.14f, -0.05f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.46f, 0.26f, 0.46f)
        uploadWorldAndDraw(boxMesh)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.06f, -0.22f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.46f, 0.42f, 0.14f)
        uploadWorldAndDraw(boxMesh)
        // Iconic metallic silver vibranium left arm (skin 1 = darker gunmetal shimmer)
        val armR = if (skin == 1) 0.56f else 0.78f
        val armG = if (skin == 1) 0.60f else 0.82f
        val armB = if (skin == 1) 0.66f else 0.86f
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, armR, armG, armB, 0.22f, 0.24f, 0.28f)
        // Red star shoulder accent
        GLES20.glUniform3f(wColor, 0.88f, 0.12f, 0.14f)
        Matrix.translateM(tempMat, 0, playerMat, 0, -0.34f, 1.24f, 0.06f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.07f, 0.07f, 0.07f)
        uploadWorldAndDraw(sphereLo)
        // Dark right arm
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, 0.12f, 0.15f, 0.20f, 0.12f, 0.13f, 0.16f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Ava Starr (Ghost) — white/silver stealth suit, glowing red goggles, semi-transparent phase shimmer when invisible! */
    private fun drawAvaStarrMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        val phasing = (pose === engine.pose && engine.isInvisible)
        GLES20.glUniform1f(wSpecStr, 0.90f)
        GLES20.glUniform1f(wSpecPow, 56f)
        if (phasing) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glUniform1f(wAlpha, 0.36f + 0.12f * sin(engine.timeSeconds * 16f))
            GLES20.glUniform3f(wEmissive, 0.42f, 0.10f, 0.14f)
        } else {
            GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.15f, pose.hitFlash * 0.15f)
        }
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        GLES20.glUniform1f(wUseTex, 0f)
        val baseW = if (skin == 1) 0.72f else 0.88f
        GLES20.glUniform3f(wColor, baseW, baseW + 0.02f, baseW + 0.05f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texAvaTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texAvaFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.05f, 1.04f, 1.05f)
        uploadWorldAndDraw(figHeadMesh)
        // White stealth hood over helmet
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, baseW, baseW + 0.02f, baseW + 0.05f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.12f, -0.04f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.48f, 0.30f, 0.48f)
        uploadWorldAndDraw(boxMesh)
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, baseW, baseW, baseW + 0.03f, 0.24f, 0.26f, 0.30f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, baseW, baseW, baseW + 0.03f, 0.24f, 0.26f, 0.30f)
        if (phasing) {
            GLES20.glUniform1f(wAlpha, 1f)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Yelena Belova — olive-green tactical vest, blonde swept bob hair & twin glowing Widow batons! */
    private fun drawYelenaMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        val suitR = if (skin == 1) 0.90f else 0.12f
        val suitG = if (skin == 1) 0.92f else 0.13f
        val suitB = if (skin == 1) 0.94f else 0.16f
        GLES20.glUniform1f(wSpecStr, 0.86f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.15f, pose.hitFlash * 0.15f)
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, suitR, suitG, suitB)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texYelenaTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texYelenaFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.04f, 1.04f, 1.04f)
        uploadWorldAndDraw(figHeadMesh)
        // Golden blonde bob hair
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.90f, 0.78f, 0.44f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.14f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.47f, 0.24f, 0.46f)
        uploadWorldAndDraw(boxMesh)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -0.02f, -0.18f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.46f, 0.34f, 0.18f)
        uploadWorldAndDraw(boxMesh)
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, suitR, suitG, suitB, 0.96f, 0.82f, 0.72f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, suitR, suitG, suitB, 0.96f, 0.82f, 0.72f)
        // Twin glowing blue Widow batons
        GLES20.glUniform3f(wColor, 0.22f, 0.86f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.14f, 0.56f, 0.88f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, playerMat, 0, s * 0.34f, 0.92f, 0.28f)
            Matrix.rotateM(tempMat, 0, 68f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.06f, 0.42f, 0.06f)
            uploadWorldAndDraw(boxMesh)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Cyclops (Scott Summers) — 90s Jim Lee blue & yellow suit, ginger tousled hair & glowing ruby visor! */
    private fun drawCyclopsMinifig(pose: PlayerRenderPose, skin: Int) {
        val sqY = pose.squashY.coerceIn(0.74f, 1.24f)
        val sqXZ = 1f / sqrt(sqY)
        val suitR = 0.11f; val suitG = 0.43f; val suitB = 0.88f
        val yelR = 0.98f; val yelG = 0.84f; val yelB = 0.16f
        val hairR = 0.78f; val hairG = 0.41f; val hairB = 0.12f
        val beaming = engine.cyclopsBeamTimer > 0f
        val visorGlow = if (beaming) 1.0f else if (skin == 1) 0.88f else 0.56f

        GLES20.glUniform1f(wSpecStr, 0.86f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wEmissive, pose.hitFlash * 0.9f, pose.hitFlash * 0.15f, pose.hitFlash * 0.15f)
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, sqXZ, sqY, sqXZ)
        Matrix.translateM(playerMat, 0, 0f, 0.78f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)
        Matrix.translateM(playerMat, 0, 0f, -0.78f, 0f)

        // Yellow pelvis block (90s Jim Lee trunks!)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, yelR, yelG, yelB)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        // Legs with yellow thigh trim, shin pouches & yellow boots atlas
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCyclopsLegs)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.rotateM(torsoMat, 0, if (s < 0) pose.leftLegPitch else pose.rightLegPitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }

        // Blue torso w/ yellow diagonal harness, red X medallion & pouch belt
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCyclopsTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)

        // Blue cowl head w/ peach jaw & printed visor base
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texCyclopsFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.rotateM(torsoMat, 0, pose.headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(torsoMat, 0, pose.headPitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.04f, 1.04f, 1.04f)
        uploadWorldAndDraw(figHeadMesh)

        // 3D golden-yellow wrap-around visor + side ear nodes + glowing ruby optic slit
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, yelR, yelG, yelB)
        GLES20.glUniform3f(wEmissive, if (beaming) 0.30f else 0f, 0f, 0f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.05f, 0.145f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.44f, 0.115f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.235f, 0.05f, 0.04f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.075f, 0.125f, 0.15f)
            uploadWorldAndDraw(boxMesh)
        }
        // Emissive ruby-crimson optic lens slit
        GLES20.glUniform3f(wColor, 1.0f, 0.10f, 0.08f)
        GLES20.glUniform3f(wEmissive, visorGlow, 0.06f * visorGlow, 0.05f * visorGlow)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.05f, 0.268f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.37f, 0.052f, 0.03f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // Swept ginger-brown tousled hair (left/right bangs, crown & back volume)
        GLES20.glUniform3f(wColor, hairR, hairG, hairB)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.185f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.49f, 0.19f, 0.48f)
        uploadWorldAndDraw(boxMesh)
        // Tousled front-right swept fringe
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0.09f, 0.14f, 0.19f)
        Matrix.rotateM(tempMat, 0, -14f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.26f, 0.11f, 0.14f)
        uploadWorldAndDraw(boxMesh)
        // Side-left hair tuft
        Matrix.translateM(tempMat, 0, torsoMat, 0, -0.15f, 0.13f, 0.16f)
        Matrix.rotateM(tempMat, 0, 18f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.18f, 0.10f, 0.14f)
        uploadWorldAndDraw(boxMesh)
        // Back & side hair locks hugging cowl
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.03f, -0.19f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.48f, 0.28f, 0.16f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, torsoMat, 0, s * 0.24f, 0.08f, -0.06f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.07f, 0.22f, 0.26f)
            uploadWorldAndDraw(boxMesh)
        }

        // Classic blue arms with bright yellow minifigure hands
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, pose.leftArmPitch, -pose.leftArmRoll, suitR, suitG, suitB, yelR, yelG, yelB)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, pose.rightArmPitch, -pose.rightArmRoll, suitR, suitG, suitB, yelR, yelG, yelB)

        // Wide sustained crimson optic mega-beam when special power fires!
        if (beaming) {
            drawCyclopsOpticBeam(pose, originY = 1.56f + pose.headBobY, scale = 1.0f)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
    }

    /** Shared blazing sustained ruby optic beam for Cyclops & custom GLB heroes */
    private fun drawCyclopsOpticBeam(pose: PlayerRenderPose, originY: Float, scale: Float) {
        val pulse = 0.88f + 0.16f * sin(engine.timeSeconds * 42f)
        val beamLen = 28f * scale.coerceAtLeast(0.45f)
        val beamThick = (0.34f + 0.08f * pulse) * scale.coerceIn(0.35f, 2.2f)
        val beamYaw = if (engine.cyclopsBeamDirX != 0f || engine.cyclopsBeamDirZ != 0f) {
            atan2(engine.cyclopsBeamDirX, engine.cyclopsBeamDirZ) * Math3D.RAD_TO_DEG
        } else {
            pose.yawDeg
        }
        GLES20.glUniform1f(wUseTex, 0f)
        Matrix.setIdentityM(tempMat, 0)
        Matrix.translateM(tempMat, 0, pose.x, pose.y + originY, pose.z)
        Matrix.rotateM(tempMat, 0, beamYaw, 0f, 1f, 0f)

        // Outer blazing ruby aura
        GLES20.glUniform3f(wColor, 1.0f, 0.08f, 0.08f)
        GLES20.glUniform3f(wEmissive, 1.0f, 0.14f, 0.10f)
        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, 0f, beamLen * 0.5f + 0.25f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, beamThick * 1.45f, beamThick * 0.92f, beamLen)
        uploadWorldAndDraw(boxMesh)

        // White-hot inner optic core
        GLES20.glUniform3f(wColor, 1.0f, 0.92f, 0.88f)
        GLES20.glUniform3f(wEmissive, 1.0f, 0.72f, 0.68f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, beamThick * 0.56f, beamThick * 0.42f, beamLen)
        uploadWorldAndDraw(boxMesh)

        // Bright visor muzzle flare
        GLES20.glUniform3f(wColor, 1.0f, 0.26f, 0.20f)
        GLES20.glUniform3f(wEmissive, 1.0f, 0.22f, 0.14f)
        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, 0f, 0.30f * scale.coerceAtLeast(0.4f))
        Matrix.scaleM(modelMat, 0, torsoMat, 0, beamThick * 1.8f, beamThick * 1.25f, beamThick * 1.2f)
        uploadWorldAndDraw(sphereLo)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
    }

    /** John Walker (US Agent) — strictly NPC inside New Avengers Tower lobby! */
    private fun drawJohnWalkerNpc(x: Float, y: Float, z: Float, yaw: Float, bobY: Float) {
        GLES20.glUniform1f(wSpecStr, 0.84f)
        GLES20.glUniform1f(wSpecPow, 48f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, x, y, z)
        Matrix.rotateM(playerMat, 0, yaw, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.05f, 1.05f, 1.05f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.10f, 0.14f, 0.24f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.70f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.56f, 0.14f, 0.24f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.148f, 0.62f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
            uploadWorldAndDraw(figLegMesh)
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texJohnWalkerTorso)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1f, 1f, 1f)
        uploadWorldAndDraw(figTorsoMesh)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBuckyFace)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.545f + bobY, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 1.04f, 1.04f, 1.04f)
        uploadWorldAndDraw(figHeadMesh)
        // Dark-navy helmet with white 'A' accent
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.10f, 0.14f, 0.24f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.12f, -0.02f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.46f, 0.26f, 0.46f)
        uploadWorldAndDraw(boxMesh)
        GLES20.glUniform3f(wColor, 0.94f, 0.96f, 1.0f)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, 0.14f, 0.23f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.08f, 0.08f, 0.04f)
        uploadWorldAndDraw(sphereLo)
        drawSolidMinifigArm(playerMat, -0.285f, 1.22f, -8f, 8f, 0.10f, 0.14f, 0.24f, 0.20f, 0.16f, 0.14f)
        drawSolidMinifigArm(playerMat,  0.285f, 1.22f, -8f, -8f, 0.10f, 0.14f, 0.24f, 0.20f, 0.16f, 0.14f)
        // Dark US Agent shield on arm
        drawCapShield(x + 0.48f, y + 1.12f, z, yaw + 20f, 10f, 0f, 0.80f)
        GLES20.glUniform1f(wUseTex, 1f); GLES20.glUniform3f(wColor, 1f, 1f, 1f)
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

    /** Redesigned authentic LEGO Marvel BigFig LA MOLE (Thing): sculpted orange rock plates, heavy brow & FF blue trunks! */
    private fun drawThingBigFig(pose: PlayerRenderPose, skin: Int) {
        val sr = if (skin == 1) 0.90f else 0.94f
        val sg = if (skin == 1) 0.40f else 0.50f
        val sb = if (skin == 1) 0.12f else 0.15f
        drawLegoBigFigBody(
            pose = pose,
            skinR = sr, skinG = sg, skinB = sb,
            legTex = 0,
            chestTex = texThingBigChest,
            faceTex = texThingBigFace,
            shortsTex = texThingBigShorts,
            shortsR = 0.09f, shortsG = 0.36f, shortsB = 0.75f,
            specStr = 0.80f, specPow = 36f,
            scaleX = 1.56f, scaleY = 1.56f, scaleZ = 1.56f
        ) { root, headMat ->
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, sr * 0.95f, sg * 0.92f, sb * 0.90f)
            // Signature overhanging sculpted rocky brow ridge hugging bigFigHeadMesh!
            Matrix.translateM(tempMat, 0, headMat, 0, 0f, 0.10f, 0.21f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.34f, 0.085f, 0.11f)
            uploadWorldAndDraw(boxMesh)
            // Subtle rocky shoulder plates hugging flat shoulders
            for (s in floatArrayOf(-1f, 1f)) {
                Matrix.translateM(tempMat, 0, root, 0, s * 0.54f, 1.48f, -0.04f)
                Matrix.rotateM(tempMat, 0, s * -16f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.24f, 0.10f, 0.32f)
                uploadWorldAndDraw(sphereLo)
            }
        }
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
        // Soft emerald guidance glow inside Doctor Doom's east-side Laboratory
        drawBillboard(LatveriaLayout.LAB_CONSOLE_X, 2.8f, LatveriaLayout.LAB_CONSOLE_Z, 8.2f * fp, 0.14f, 0.96f, 0.48f, 0.28f, 1f)
        if (engine.reedAllyActive) {
            drawShadow(engine.reedAllyX, engine.reedAllyY + 0.04f, engine.reedAllyZ, 1.9f, 0.34f)
        }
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
                6 -> { // The Void dark shadow orb
                    GLES20.glUniform3f(wColor, 0.04f, 0.03f, 0.07f)
                    GLES20.glUniform3f(wEmissive, 0.06f, 0.02f, 0.10f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.scaleM(modelMat, 0, 0.62f, 0.62f, 0.62f)
                    uploadWorldAndDraw(sphereLo)
                }
                7 -> { // Electric BLUE lightning bolt (Thor / Steve Rogers)
                    val yaw = atan2(p.vx, p.vz) * Math3D.RAD_TO_DEG
                    GLES20.glUniform3f(wColor, 0.34f, 0.88f, 1.0f)
                    GLES20.glUniform3f(wEmissive, 0.24f, 0.78f, 1.0f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, 0.24f, 0.24f, 2.2f)
                    uploadWorldAndDraw(boxMesh)
                }
                8 -> { // Golden YELLOW Odin lightning bolt (Thor Odin Force / Sentry)
                    val yaw = atan2(p.vx, p.vz) * Math3D.RAD_TO_DEG
                    GLES20.glUniform3f(wColor, 1.0f, 0.88f, 0.18f)
                    GLES20.glUniform3f(wEmissive, 1.0f, 0.76f, 0.10f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, 0.28f, 0.28f, 2.4f)
                    uploadWorldAndDraw(boxMesh)
                }
                9 -> { // Professor X golden-cyan psychic shockwave ring
                    val yaw = atan2(p.vx, p.vz) * Math3D.RAD_TO_DEG
                    GLES20.glUniform3f(wColor, 0.96f, 0.88f, 0.26f)
                    GLES20.glUniform3f(wEmissive, 0.85f, 0.72f, 0.18f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, 0.92f, 0.92f, 0.28f)
                    uploadWorldAndDraw(torusRingMesh)
                }
                10 -> { // Shang-Chi blazing GOLDEN Ten Ring (high damage!)
                    val spin = engine.timeSeconds * 780f
                    GLES20.glUniform3f(wColor, 1.0f, 0.80f, 0.14f)
                    GLES20.glUniform3f(wEmissive, 1.0f, 0.68f, 0.08f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMat, 0, spin, 0f, 1f, 0f)
                    Matrix.rotateM(modelMat, 0, 90f, 1f, 0f, 0f)
                    Matrix.scaleM(modelMat, 0, 0.82f, 0.82f, 0.34f)
                    uploadWorldAndDraw(torusRingMesh)
                }
                11 -> { // Namor pressurized turquoise-white water blast
                    GLES20.glUniform3f(wColor, 0.18f, 0.84f, 1.0f)
                    GLES20.glUniform3f(wEmissive, 0.12f, 0.66f, 0.96f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.scaleM(modelMat, 0, 0.62f, 0.56f, 0.62f)
                    uploadWorldAndDraw(sphereLo)
                    GLES20.glUniform3f(wColor, 0.86f, 0.98f, 1.0f)
                    Matrix.scaleM(modelMat, 0, 0.52f, 0.52f, 0.52f)
                    uploadWorldAndDraw(sphereLo)
                }
                12 -> { // Cyclops blazing ruby-crimson Optic Blast bolt!
                    val yaw = atan2(p.vx, p.vz) * Math3D.RAD_TO_DEG
                    GLES20.glUniform3f(wColor, 1.0f, 0.12f, 0.10f)
                    GLES20.glUniform3f(wEmissive, 1.0f, 0.18f, 0.12f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, 0.34f, 0.24f, 3.2f)
                    uploadWorldAndDraw(boxMesh)
                    GLES20.glUniform3f(wColor, 1.0f, 0.92f, 0.88f)
                    GLES20.glUniform3f(wEmissive, 1.0f, 0.72f, 0.66f)
                    Matrix.scaleM(modelMat, 0, 0.45f, 0.48f, 0.96f)
                    uploadWorldAndDraw(boxMesh)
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
        // Also draw Sam Wilson's detachable spinning red-white-blue boomerang shield mid-flight!
        if (engine.shieldBoomerang.active) {
            val sh = engine.shieldBoomerang
            drawCapShield(sh.x, sh.y, sh.z, 0f, 90f, sh.spinDeg, 1.15f)
        }
        // Draw solid black Void shadow ground patches left wherever The Void passes!
        if (engine.voidTrailPatches.isNotEmpty()) {
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.02f, 0.015f, 0.03f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            for (vp in engine.voidTrailPatches) {
                val frac = (vp.life / vp.maxLife).coerceIn(0f, 1f)
                val r = vp.radius * (0.45f + 0.55f * frac)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, vp.x, vp.y, vp.z)
                Matrix.scaleM(modelMat, 0, r, 0.04f, r)
                uploadWorldAndDraw(sphereLo)
            }
        }
        // Draw Hulk / Red Hulk / Maestro 100% glowing radial ground cracks!
        if (engine.groundCrackPatches.isNotEmpty() && texGroundCrack != 0) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texGroundCrack)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, 1f, 1f)
            for (cp in engine.groundCrackPatches) {
                val fade = (cp.life / cp.maxLife).coerceIn(0f, 1f)
                val sz = cp.radius * 2f
                if (cp.isRed) {
                    GLES20.glUniform3f(wColor, 1.0f, 0.24f, 0.14f)
                    GLES20.glUniform3f(wEmissive, 0.85f * fade, 0.14f * fade, 0.06f * fade)
                } else {
                    GLES20.glUniform3f(wColor, 0.24f, 1.0f, 0.34f)
                    GLES20.glUniform3f(wEmissive, 0.16f * fade, 0.90f * fade, 0.22f * fade)
                }
                GLES20.glUniform1f(wAlpha, fade * 0.92f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, cp.x, cp.y, cp.z)
                Matrix.rotateM(modelMat, 0, cp.yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, sz, 1f, sz)
                uploadWorldAndDraw(groundMesh)
            }
            GLES20.glUniform1f(wAlpha, 1f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
        // Draw Ghost Rider ground fire trail patches!
        if (engine.fireTrailPatches.isNotEmpty()) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glUniform1f(wUseTex, 0f)
            for (fp in engine.fireTrailPatches) {
                val fade = (fp.life / fp.maxLife).coerceIn(0f, 1f)
                val s = fp.scale * (0.7f + 0.5f * fade)
                GLES20.glUniform1f(wAlpha, fade * 0.76f)
                GLES20.glUniform3f(wColor, 1.0f, 0.44f + 0.28f * fade, 0.06f)
                GLES20.glUniform3f(wEmissive, 1.0f * fade, 0.38f * fade, 0.04f)
                Matrix.setIdentityM(tempMat, 0)
                Matrix.translateM(tempMat, 0, fp.x, fp.y, fp.z)
                Matrix.scaleM(modelMat, 0, tempMat, 0, s * 1.4f, 0.12f, s * 1.4f)
                uploadWorldAndDraw(sphereLo)
            }
            GLES20.glUniform1f(wAlpha, 1f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
        // Draw Ghost Rider spinning Fire Tornadoes!
        if (engine.fireTornadoes.isNotEmpty()) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glUniform1f(wUseTex, 0f)
            val tSec = engine.timeSeconds
            for (tn in engine.fireTornadoes) {
                val fade = (tn.life / 5.5f).coerceIn(0.2f, 1f)
                GLES20.glUniform1f(wAlpha, fade * 0.62f)
                for (i in 0..7) {
                    val f = i / 7f
                    val r = 1.4f + f * 4.4f
                    val h = 0.6f + f * 10.5f
                    val wobX = sin(tSec * 12f + i * 1.1f) * 0.45f
                    val wobZ = cos(tSec * 12f + i * 1.1f) * 0.45f
                    GLES20.glUniform3f(wColor, 1.0f, 0.28f + f * 0.56f, 0.06f)
                    GLES20.glUniform3f(wEmissive, 1.0f, 0.36f + f * 0.42f, 0.08f)
                    Matrix.setIdentityM(tempMat, 0)
                    Matrix.translateM(tempMat, 0, tn.x + wobX, tn.y + h, tn.z + wobZ)
                    Matrix.rotateM(tempMat, 0, 90f, 1f, 0f, 0f)
                    Matrix.rotateM(tempMat, 0, tSec * (260f + i * 40f), 0f, 0f, 1f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, r, r, 0.55f)
                    uploadWorldAndDraw(torusRingMesh)
                }
            }
            GLES20.glUniform1f(wAlpha, 1f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
        // Draw active Multiverse Portal (Loki yellow rectangular TVA door OR Dr. Strange orange/purple circular Sling-Ring!)
        val ap = engine.activePortal
        if (ap != null) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            GLES20.glUniform1f(wUseTex, 0f)
            Matrix.setIdentityM(tempMat, 0)
            Matrix.translateM(tempMat, 0, ap.x, ap.y + 2.2f, ap.z)
            Matrix.rotateM(tempMat, 0, ap.yawDeg, 0f, 1f, 0f)
            if (ap.isTvaYellow) {
                // Standing bright yellow-amber TVA rectangular doorway
                GLES20.glUniform1f(wAlpha, 0.72f)
                GLES20.glUniform3f(wColor, 1.0f, 0.76f, 0.14f)
                GLES20.glUniform3f(wEmissive, 1.0f, 0.68f, 0.10f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 2.4f, 4.2f, 0.14f)
                uploadWorldAndDraw(boxMesh)
                // Bright golden doorway border
                GLES20.glUniform1f(wAlpha, 0.96f)
                GLES20.glUniform3f(wColor, 1.0f, 0.92f, 0.34f)
                GLES20.glUniform3f(wEmissive, 1.0f, 0.88f, 0.24f)
                for (s in floatArrayOf(-1f, 1f)) {
                    Matrix.translateM(torsoMat, 0, tempMat, 0, s * 1.24f, 0f, 0f)
                    Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.18f, 4.4f, 0.22f)
                    uploadWorldAndDraw(boxMesh)
                }
                Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, 2.15f, 0f)
                Matrix.scaleM(modelMat, 0, torsoMat, 0, 2.66f, 0.18f, 0.22f)
                uploadWorldAndDraw(boxMesh)
            } else {
                // Dr. Strange spinning circular Sling-Ring portal (purple-blue in Supreme mode!)
                val sup = engine.isStrangeSupreme
                GLES20.glUniform1f(wAlpha, 0.56f)
                if (sup) {
                    GLES20.glUniform3f(wColor, 0.52f, 0.22f, 1.0f)
                    GLES20.glUniform3f(wEmissive, 0.42f, 0.16f, 1.0f)
                } else {
                    GLES20.glUniform3f(wColor, 1.0f, 0.56f, 0.10f)
                    GLES20.glUniform3f(wEmissive, 1.0f, 0.48f, 0.08f)
                }
                Matrix.scaleM(modelMat, 0, tempMat, 0, 2.2f, 2.2f, 0.12f)
                uploadWorldAndDraw(sphereLo)
                GLES20.glUniform1f(wAlpha, 0.95f)
                GLES20.glUniform3f(wColor, if (sup) 0.72f else 1.0f, if (sup) 0.50f else 0.78f, if (sup) 1.0f else 0.22f)
                Matrix.rotateM(tempMat, 0, engine.timeSeconds * 160f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 2.55f, 2.55f, 0.22f)
                uploadWorldAndDraw(torusRingMesh)
            }
            GLES20.glUniform1f(wAlpha, 1f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
        // Draw Namor's massive sweeping 3D ocean Tsunami wave!
        if (engine.tsunamiWave.active) {
            val w = engine.tsunamiWave
            val t = engine.timeSeconds
            val fade = (w.life / w.maxLife).coerceIn(0.20f, 1f)
            val yaw = atan2(w.dirX, w.dirZ) * Math3D.RAD_TO_DEG
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wEmissive, 0.08f, 0.44f, 0.78f)
            // Deep ocean base wall
            GLES20.glUniform3f(wColor, 0.08f, 0.48f, 0.86f)
            Matrix.setIdentityM(tempMat, 0)
            Matrix.translateM(tempMat, 0, w.x, w.y, w.z)
            Matrix.rotateM(tempMat, 0, yaw, 0f, 1f, 0f)
            val baseH = w.height * 0.68f * fade + 0.8f
            Matrix.translateM(modelMat, 0, tempMat, 0, 0f, baseH * 0.5f, 0f)
            Matrix.scaleM(modelMat, 0, w.width, baseH, 2.6f)
            uploadWorldAndDraw(boxMesh)
            // Curling bright turquoise upper lip
            GLES20.glUniform3f(wColor, 0.18f, 0.80f, 0.98f)
            Matrix.translateM(modelMat, 0, tempMat, 0, 0f, w.height * 0.78f * fade + 0.6f, 1.15f)
            Matrix.rotateM(modelMat, 0, 28f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, w.width * 1.02f, w.height * 0.34f * fade + 0.4f, 2.2f)
            uploadWorldAndDraw(boxMesh)
            // Frothy rolling white seafoam crest across wave front!
            GLES20.glUniform3f(wColor, 0.92f, 0.98f, 1.0f)
            GLES20.glUniform3f(wEmissive, 0.35f, 0.65f, 0.85f)
            val foamCount = 7
            for (i in 0 until foamCount) {
                val fx = (i - (foamCount - 1) * 0.5f) * (w.width / foamCount)
                val bob = sin(t * 14f + i * 1.3f) * 0.35f
                Matrix.translateM(modelMat, 0, tempMat, 0, fx, w.height * 0.86f * fade + 0.7f + bob, 1.65f)
                Matrix.scaleM(modelMat, 0, 1.55f, 1.05f, 1.35f)
                uploadWorldAndDraw(sphereLo)
            }
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        }
    }

    /** Additive hero power auras: Johnny's flame aura, Sue's shield/invisibility shimmer, Magneto's flight aura & car tether */
    private fun drawHeroPowerEffects() {
        val px = engine.pose.x; val py = engine.pose.y; val pz = engine.pose.z
        val t = engine.timeSeconds
        // Car explosion fireballs & expanding fiery shockwaves!
        for (i in 0 until engine.carExplosions.size) {
            val ex = engine.carExplosions[i]
            val p = 1f - (ex.life / ex.maxLife).coerceIn(0f, 1f)
            val rad = ex.maxRadius * (0.35f + p * 0.95f)
            val alpha = (1f - p).coerceIn(0f, 1f)
            drawBillboard(ex.x, ex.y + 1.0f + p * 2.2f, ex.z, rad * 1.45f, 1.0f, 0.42f, 0.08f, alpha * 0.85f, 1f)
            drawBillboard(ex.x, ex.y + 1.3f + p * 1.6f, ex.z, rad * 0.95f, 1.0f, 0.90f, 0.28f, alpha * 0.92f, 1f)
            drawBillboard(ex.x, ex.y + 0.55f, ex.z, rad * 1.95f, 1.0f, 0.65f, 0.16f, alpha * 0.62f, 2f)
        }
        // Sentry Void shadow dissolve puffs when an NPC vanishes!
        for (i in 0 until engine.voidDissolves.size) {
            val vd = engine.voidDissolves[i]
            val p = 1f - (vd.life / vd.maxLife).coerceIn(0f, 1f)
            val alpha = (1f - p).coerceIn(0f, 1f)
            drawBillboard(vd.x, vd.y + p * 1.4f, vd.z, (2.2f + p * 3.8f), 0.05f, 0.02f, 0.10f, alpha * 0.88f, 1f)
            drawBillboard(vd.x, vd.y + 0.3f + p * 1.1f, vd.z, (2.8f + p * 2.6f), 0.34f, 0.12f, 0.52f, alpha * 0.55f, 2f)
        }
        // Target Lock-On glowing reticle ring around focused enemy!
        val lt = engine.resolveLockOnTarget()
        if (lt != null) {
            val pulse = 1.0f + 0.12f * sin(t * 10f)
            drawBillboard(lt.x, lt.y + 0.15f, lt.z, 3.3f * pulse, 1.0f, 0.24f, 0.24f, 0.90f, 2f)
            drawBillboard(lt.x, lt.y + 0.15f, lt.z, 1.8f * pulse, 1.0f, 0.92f, 0.28f, 0.72f, 2f)
        }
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
        // Sentry golden aura / Void dark crackling aura
        if (engine.selectedCharacter == PlayableCharacter.SENTRY) {
            val sp = 0.92f + 0.12f * sin(t * 9f)
            if (engine.isVoidForm) {
                drawBillboard(px, py + 1.1f, pz, 4.4f * sp, 0.08f, 0.06f, 0.16f, 0.55f, 1f)
            } else {
                drawBillboard(px, py + 1.15f, pz, 3.8f * sp, 1.0f, 0.84f, 0.18f, 0.42f, 1f)
            }
        }
        // Thor blue thunder aura OR GOLDEN Odin Force aura (same skin!)
        if (engine.selectedCharacter == PlayableCharacter.THOR) {
            val tp = 0.88f + 0.18f * sin(t * 14f)
            if (engine.isOdinPower) {
                drawBillboard(px, py + 1.25f, pz, 4.2f * tp, 1.0f, 0.86f, 0.16f, 0.52f, 1f)
                drawBillboard(px, py + 1.25f, pz, 3.2f * tp, 1.0f, 0.96f, 0.54f, 0.28f, 2f)
            } else {
                drawBillboard(px, py + 1.25f, pz, 3.2f * tp, 0.26f, 0.82f, 1.0f, 0.32f, 1f)
            }
        }
        // Steve Rogers subtle blue Mjolnir aura
        if (engine.selectedCharacter == PlayableCharacter.STEVE_ROGERS) {
            val cp = 0.90f + 0.14f * sin(t * 11f)
            drawBillboard(px, py + 1.2f, pz, 2.8f * cp, 0.26f, 0.82f, 1.0f, 0.26f, 1f)
        }
        // Professor X subtle golden psychic ring aura
        if (engine.selectedCharacter == PlayableCharacter.PROFESSOR_X) {
            val xp = 0.92f + 0.10f * sin(t * 6f)
            drawBillboard(px, py + 1.7f, pz, 2.8f * xp, 0.98f, 0.88f, 0.24f, 0.26f, 2f)
        }
        // Shang-Chi golden Ten Rings wrist energy aura
        if (engine.selectedCharacter == PlayableCharacter.SHANG_CHI) {
            val sp = 0.90f + 0.12f * sin(t * 10f)
            drawBillboard(px, py + 1.15f, pz, 3.0f * sp, 1.0f, 0.78f, 0.16f, 0.28f, 1f)
        }
        // Namor subtle ocean hydro shimmer aura
        if (engine.selectedCharacter == PlayableCharacter.NAMOR) {
            val np = 0.92f + 0.10f * sin(t * 8f)
            drawBillboard(px, py + 1.10f, pz, 2.9f * np, 0.16f, 0.82f, 1.0f, 0.26f, 2f)
        }
        // Ava Starr quantum phase shimmer aura when invisible
        if (engine.selectedCharacter == PlayableCharacter.AVA_STARR && engine.isInvisible) {
            val ap = 0.88f + 0.16f * sin(t * 16f)
            drawBillboard(px, py + 1.15f, pz, 3.2f * ap, 0.96f, 0.24f, 0.28f, 0.36f, 2f)
            drawBillboard(px, py + 1.15f, pz, 2.6f * ap, 0.90f, 0.94f, 1.0f, 0.28f, 1f)
        }
        // Namor's translucent mist spray billboards along sweeping Tsunami front!
        if (engine.tsunamiWave.active) {
            val w = engine.tsunamiWave
            val fade = (w.life / w.maxLife).coerceIn(0.20f, 1f)
            val perpX = -w.dirZ; val perpZ = w.dirX
            for (s in floatArrayOf(-4.2f, 0f, 4.2f)) {
                drawBillboard(w.x + perpX * s, w.y + 2.2f * fade, w.z + perpZ * s, 6.8f, 0.28f, 0.86f, 1.0f, 0.38f * fade, 1f)
            }
        }
        // Sue Storm's giant translucent cyan containment Force Dome trapping enemies inside!
        if (engine.forceDome.active) {
            val dm = engine.forceDome
            val fade = (dm.life / dm.maxLife).coerceIn(0.15f, 1f)
            val dp = 0.96f + 0.04f * sin(t * 8f)
            drawBillboard(dm.x, dm.y + 2.4f, dm.z, dm.radius * 2.2f * dp, 0.26f, 0.90f, 1.0f, 0.34f * fade, 2f)
            drawBillboard(dm.x, dm.y + 2.4f, dm.z, dm.radius * 2.0f * dp, 0.18f, 0.82f, 1.0f, 0.18f * fade, 1f)
            drawBillboard(dm.x, dm.y + 0.25f, dm.z, dm.radius * 1.95f * dp, 0.36f, 0.96f, 1.0f, 0.42f * fade, 2f)
        }
        // Sky-to-ground lightning bolts summoned by Thor (gold/blue) & Steve Rogers (blue only)!
        for (l in engine.lightningStrikes) {
            val a = (l.life / l.maxLife).coerceIn(0f, 1f)
            val lr = if (l.isGold) 1.0f else 0.28f
            val lg = if (l.isGold) 0.88f else 0.86f
            val lb = if (l.isGold) 0.16f else 1.0f
            drawWebLine(l.x, l.y, l.z, l.x + 1.2f, l.y + 42f, l.z - 0.8f, 0.42f * a + 0.12f, lr, lg, lb, 0.96f * a)
            drawWebLine(l.x + 0.6f, l.y + 18f, l.z, l.x - 1.4f, l.y + 62f, l.z + 1.0f, 0.30f * a + 0.08f, 1.0f, 1.0f, 0.92f, 0.90f * a)
            drawBillboard(l.x, l.y + 1.2f, l.z, 8.5f * a + 2.5f, lr, lg, lb, 0.72f * a, 2f)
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
        // Distant left upper corner planet (pushed back to match Space proportions)
        val lx = -310f; val ly = 240f; val lz = -560f; val lr = 36f
        // Distant right upper corner planet
        val rx = 320f; val ry = 250f; val rz = -560f; val rr = 38f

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
        for ((idx, pr) in Earth616Layout.planters.withIndex()) {
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, pr.r, pr.g, pr.b)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            drawRoomBox(pr.x, pr.y, pr.z, pr.sx, pr.sy, pr.sz)
            drawOrganicTree(pr.x, pr.y + pr.sy * 0.45f, pr.z, scale = 0.95f + (idx % 3) * 0.14f, yawDeg = (idx * 63f) % 360f, withered = false, inBarrel = (idx % 5 == 0))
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

        // 5c. Large Star Cruiser hovering in Tierra-616 sky (Act 4 — distinct from Fantasticar!)
        drawBigSpaceShipExterior()

        // 6. Launching Rocket, Driven/Parked Vehicle OR Selected hero minifigure + active projectiles
        drawParkedVehicleIfExternal(GameZone.EARTH_616_CITY)
        if (engine.rocketLaunching) {
            drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
        } else if (engine.isDrivingVehicle) {
            drawDrivenPlayerVehicle()
        } else {
            drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        }
        drawActiveProjectiles()
    }

    /** Sleek dark-steel starship hovering above the New Avengers plaza in Tierra-616 (distinct from Fantasticar!) */
    private fun drawBigSpaceShipExterior() {
        val sx = Earth616Layout.BIG_SHIP_X
        val sy = Earth616Layout.BIG_SHIP_Y + sin(engine.timeSeconds * 1.1f) * 0.75f
        val sz = Earth616Layout.BIG_SHIP_Z

        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.88f)
        GLES20.glUniform1f(wSpecPow, 56f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // Main armored dark-steel fuselage
        GLES20.glUniform3f(wColor, 0.22f, 0.25f, 0.30f)
        drawRoomBox(sx, sy, sz, 9.5f, 4.2f, 22f)
        // Tapered upper command bridge deck
        GLES20.glUniform3f(wColor, 0.32f, 0.36f, 0.42f)
        drawRoomBox(sx, sy + 2.8f, sz - 2.0f, 6.2f, 2.2f, 10.5f)
        // Forward pointed bow nosecone
        GLES20.glUniform3f(wColor, 0.16f, 0.19f, 0.24f)
        drawRoomBox(sx, sy - 0.3f, sz - 12.8f, 6.0f, 2.6f, 4.4f)
        // Glowing cyan panoramic bridge viewport window
        GLES20.glUniform3f(wColor, 0.44f, 0.88f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.22f, 0.64f, 0.92f)
        drawRoomBox(sx, sy + 2.9f, sz - 7.35f, 4.8f, 1.0f, 0.35f)
        // Broad swept delta wings
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform3f(wColor, 0.26f, 0.29f, 0.35f)
        for (side in floatArrayOf(-1f, 1f)) {
            drawRoomBox(sx + side * 9.8f, sy - 0.4f, sz + 2.2f, 11.0f, 1.0f, 8.8f)
            // Twin heavy engine nacelles on wingtips
            GLES20.glUniform3f(wColor, 0.18f, 0.21f, 0.26f)
            drawRoomBox(sx + side * 14.8f, sy - 0.2f, sz + 2.6f, 3.4f, 2.8f, 12.5f)
            // Thruster cores glowing bright cyan!
            GLES20.glUniform3f(wColor, 0.56f, 0.96f, 1.0f)
            GLES20.glUniform3f(wEmissive, 0.32f, 0.82f, 1.0f)
            drawRoomBox(sx + side * 14.8f, sy - 0.2f, sz + 9.0f, 2.2f, 1.8f, 0.45f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            GLES20.glUniform3f(wColor, 0.26f, 0.29f, 0.35f)
        }
        // Subtle hull red accent stripe
        GLES20.glUniform3f(wColor, 0.78f, 0.18f, 0.20f)
        drawRoomBox(sx, sy + 0.8f, sz, 9.75f, 0.45f, 18f)
        // Ground boarding ring pad directly below ship
        val p = 0.78f + 0.22f * sin(engine.timeSeconds * 3.4f)
        GLES20.glUniform3f(wColor, 0.24f, 0.86f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.18f * p, 0.68f * p, 0.92f * p)
        drawRoomBox(Earth616Layout.BIG_SHIP_BEACON_X, 0.08f, Earth616Layout.BIG_SHIP_BEACON_Z, 4.8f, 0.16f, 4.8f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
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

        // Glowing warm-amber lobby entrance doorway facing south toward the player!
        val dPulse = 0.80f + 0.20f * sin(engine.timeSeconds * 2.4f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.98f, 0.72f, 0.24f)
        GLES20.glUniform3f(wEmissive, 0.65f * dPulse, 0.40f * dPulse, 0.08f * dPulse)
        drawRoomBox(AvengersInteriorLayout.EXT_DOOR_X, 2.5f, AvengersInteriorLayout.EXT_DOOR_Z, 5.4f, 5.0f, 0.9f)
        GLES20.glUniform3f(wColor, 0.22f, 0.24f, 0.28f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(AvengersInteriorLayout.EXT_DOOR_X, 5.25f, AvengersInteriorLayout.EXT_DOOR_Z + 0.2f, 6.2f, 0.5f, 1.4f)
        drawRoomBox(AvengersInteriorLayout.EXT_DOOR_X - 2.95f, 2.5f, AvengersInteriorLayout.EXT_DOOR_Z + 0.15f, 0.55f, 5.0f, 1.2f)
        drawRoomBox(AvengersInteriorLayout.EXT_DOOR_X + 2.95f, 2.5f, AvengersInteriorLayout.EXT_DOOR_Z + 0.15f, 0.55f, 5.0f, 1.2f)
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
        // Cyan tractor boarding beam descending from the Act 4 starship to the plaza
        val bp = 0.75f + 0.25f * sin(engine.timeSeconds * 3.2f)
        drawBillboard(Earth616Layout.BIG_SHIP_BEACON_X, 12.5f, Earth616Layout.BIG_SHIP_BEACON_Z, 12f * bp, 0.26f, 0.86f, 1.0f, 0.18f, 1f)
        drawBillboard(Earth616Layout.BIG_SHIP_BEACON_X, 1.6f, Earth616Layout.BIG_SHIP_BEACON_Z, 6.4f * bp, 0.36f, 0.92f, 1.0f, 0.34f, 1f)
        drawBillboard(Earth616Layout.BIG_SHIP_X - 14.8f, Earth616Layout.BIG_SHIP_Y, Earth616Layout.BIG_SHIP_Z + 10.2f, 8.5f, 0.36f, 0.92f, 1.0f, 0.45f, 1f)
        drawBillboard(Earth616Layout.BIG_SHIP_X + 14.8f, Earth616Layout.BIG_SHIP_Y, Earth616Layout.BIG_SHIP_Z + 10.2f, 8.5f, 0.36f, 0.92f, 1.0f, 0.45f, 1f)
        drawPlayerWebEffects()
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    /** Distant Earth planets hovering far across the golden-hour sky of Tierra-616 (Space proportions) */
    private fun drawEarth616IncomingPlanets() {
        val t = engine.timeSeconds
        val lx = -360f; val ly = 245f; val lz = -620f; val lr = 38f
        val rx =  370f; val ry = 255f; val rz = -625f; val rr = 40f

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

        // Player piloting the Fantasticar (Act 3 Space mission!), Rocket, OR free-flying minifigure in Space!
        if (engine.missionAct == 3 && engine.storyStep == 6) {
            drawFantasticar(engine.playerX, engine.playerY, engine.playerZ, engine.playerYaw, flying = true)
        } else if (engine.isPilotingRocket) {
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

    // -------------------------------------------------------------------------
    // ORGANIC LAYERED BRANCHING TREES & RUSTED-BARREL PLANTERS (alpha-cutout leaf cards)
    // -------------------------------------------------------------------------
    private fun drawOrganicTree(
        x: Float, y: Float, z: Float,
        scale: Float, yawDeg: Float,
        withered: Boolean,
        inBarrel: Boolean
    ) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wSpecStr, 0.08f)
        GLES20.glUniform1f(wSpecPow, 10f)

        var trunkBaseY = y
        if (inBarrel) {
            // Industrial gravel pad + rusty steel drum + exposed dark roots
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.28f, 0.26f, 0.24f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, x, y + 0.04f, z)
            Matrix.scaleM(modelMat, 0, 1.55f * scale, 0.08f, 1.55f * scale)
            uploadWorldAndDraw(limbMesh)

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texRustyBarrel)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, 1f, 1f)
            GLES20.glUniform3f(wColor, 0.92f, 0.88f, 0.84f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, x, y + 0.56f * scale, z)
            Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, 1.18f * scale, 1.05f * scale, 1.18f * scale)
            uploadWorldAndDraw(limbMesh)

            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.16f, 0.11f, 0.08f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, x, y + 1.08f * scale, z)
            Matrix.scaleM(modelMat, 0, 1.02f * scale, 0.08f, 1.02f * scale)
            uploadWorldAndDraw(limbMesh)
            trunkBaseY = y + 1.04f * scale
        }

        // Tapered fissured bark trunk
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBark)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 2f)
        GLES20.glUniform3f(wColor, if (withered) 0.72f else 0.90f, if (withered) 0.66f else 0.86f, if (withered) 0.62f else 0.82f)
        val trunkH = (if (inBarrel) 2.25f else 3.4f) * scale
        val trunkR = (if (inBarrel) 0.24f else 0.42f) * scale
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, trunkBaseY + trunkH * 0.46f, z)
        Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, trunkR, trunkH, trunkR)
        uploadWorldAndDraw(limbMesh)

        // 3 angled secondary branches fanning out naturally
        val bTopY = trunkBaseY + trunkH * 0.72f
        val bOffsets = floatArrayOf(0f, 122f, 246f)
        for (bi in bOffsets.indices) {
            val ang = yawDeg + bOffsets[bi]
            val tilt = if (bi == 0) 32f else if (bi == 1) 38f else 28f
            val bLen = trunkH * (0.48f + bi * 0.05f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, x, bTopY, z)
            Matrix.rotateM(modelMat, 0, ang, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, tilt, 1f, 0f, 0f)
            Matrix.translateM(modelMat, 0, 0f, bLen * 0.44f, 0f)
            Matrix.scaleM(modelMat, 0, trunkR * 0.48f, bLen, trunkR * 0.48f)
            uploadWorldAndDraw(limbMesh)
        }

        // Intersecting alpha-cutout leafy cluster cards (uUseTex = 2f discards alpha < 0.32!)
        val leafTex = if (withered) texLeafWithered else texLeafGreen
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, leafTex)
        GLES20.glUniform1f(wUseTex, 2f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        val canopyY = trunkBaseY + trunkH * 0.96f
        val cardW = (if (inBarrel) 2.65f else 4.25f) * scale
        val cardH = (if (inBarrel) 2.35f else 3.70f) * scale
        val rotAngles = floatArrayOf(0f, 60f, 120f)
        for (a in rotAngles) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, x, canopyY, z)
            Matrix.rotateM(modelMat, 0, yawDeg + a, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, cardW, cardH, 1f)
            uploadWorldAndDraw(billMesh)
        }
        // Horizontal-tilted upper crown card for full overhead/aerial volume
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, canopyY + cardH * 0.16f, z)
        Matrix.rotateM(modelMat, 0, yawDeg + 25f, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, -68f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, cardW * 0.92f, cardH * 0.92f, 1f)
        uploadWorldAndDraw(billMesh)
        // Secondary side offset tuft for asymmetric organic silhouette
        val rad = (yawDeg + 35f) * (PI / 180.0).toFloat()
        val ox = x + sin(rad) * cardW * 0.24f
        val oz = z + cos(rad) * cardW * 0.24f
        for (a in floatArrayOf(30f, 115f)) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, ox, canopyY - cardH * 0.10f, oz)
            Matrix.rotateM(modelMat, 0, yawDeg + a, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, cardW * 0.72f, cardH * 0.68f, 1f)
            uploadWorldAndDraw(billMesh)
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform1f(wUseTex, 0f)
    }

    // -------------------------------------------------------------------------
    // CUSTOM IMPORTED GLB HERO RENDERER (15-bone full-body animation + auto-rig + rigid fallback!)
    // -------------------------------------------------------------------------
    private fun drawCustomGlbHero(pose: PlayerRenderPose) {
        val activePath = engine.activeGlbFilePath
        val model = if (activePath != null) glbCache[activePath] else null
        val s = (engine.customScaleCurrent * engine.customGlbBaseScale).coerceIn(0.05f, 4.5f)
        // Strict rigid LEGO scale: no rubbery squash & stretch on imported LEGO .glb models!
        val flash = if (pose.hitFlash > 0.05f) 0.5f else 0f
        val t = engine.timeSeconds

        // Derive live locomotion/combat state for rigid LEGO animation
        val horizSpeed = kotlin.math.hypot(engine.velX, engine.velZ)
        val moveAmt = (horizSpeed / 14f).coerceIn(0f, 1.25f)
        val isAirborne = (pose.y - pose.shadowY) > 0.42f && !engine.isSwimming
        val isFlightPose = isAirborne && !pose.isSwinging && (
            engine.isFlameOn || engine.isOdinPower ||
                engine.customPowers.contains(CustomPower.FLIGHT) ||
                engine.customPowers.contains(CustomPower.SPEED_GLIDE)
            )
        val punchActive = pose.punchTimer > 0f
        val swimLiftY = if (engine.isSwimming) 0.52f * s else 0f

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(
            playerMat, 0,
            pose.x,
            pose.y + swimLiftY,
            pose.z
        )
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, s, s, s)

        GLES20.glUniform1f(wSpecStr, 0.44f)
        GLES20.glUniform1f(wSpecPow, 28f)
        GLES20.glUniform3f(wEmissive, flash, flash * 0.2f, flash * 0.2f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)

        if (model != null && model.subMeshes.isNotEmpty()) {
            model.lastUsedFrame = glbFrameCounter
            val rigMode = engine.customGlbRigMode
            val useSkinned = model.hasSkinnedMeshes && rigMode != "PARTS"
            val modelChanged = lastRenderedGlbPath != activePath || lastRenderedRigMode != rigMode
            if (modelChanged) {
                glbAnimator.resetThrottle()
                lastRenderedGlbPath = activePath
                lastRenderedRigMode = rigMode
            }

            // Always solve smooth damped bone poses every frame (near-zero cost for rigid parts!)
            glbAnimator.solvePose(
                rig = model.rig,
                timeSeconds = t,
                runCycle = pose.runCycle,
                moveAmt = moveAmt,
                isAirborne = isAirborne,
                velY = engine.velY,
                isFlight = isFlightPose,
                isSwimming = engine.isSwimming,
                isSwinging = pose.isSwinging,
                punchTimer = pose.punchTimer,
                punchStep = pose.punchComboStep,
                headYawDeg = pose.headYawDeg,
                headPitchDeg = pose.headPitchDeg
            )
            // Throttle CPU vertex-buffer skinning refreshes (~50Hz) only when using dynamic skinning
            if (useSkinned && (modelChanged || glbAnimator.shouldUpdate(
                    timeSeconds = t,
                    moveAmt = moveAmt,
                    isAirborne = isAirborne,
                    isSwimming = engine.isSwimming,
                    isAttacking = punchActive,
                    isSwinging = pose.isSwinging
                ))
            ) {
                for (sm in model.subMeshes) {
                    val rv = sm.restVerts
                    val wt = sm.weights
                    val wv = sm.workVerts
                    val wb = sm.workBuffer
                    if (rv != null && wt != null && wv != null && wb != null) {
                        glbAnimator.skinSubMesh(rv, wt, wv, wb)
                        sm.mesh.updateVertices(wb, rv.size)
                    }
                }
            }

            GLES20.glDisable(GLES20.GL_CULL_FACE) // custom GLBs often have mixed winding
            for (sm in model.subMeshes) {
                if (sm.textureId != 0) {
                    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, sm.textureId)
                    GLES20.glUniform1f(wUseTex, 1f)
                    GLES20.glUniform3f(wColor, 1f, 1f, 1f)
                } else {
                    GLES20.glUniform1f(wUseTex, 0f)
                    GLES20.glUniform3f(wColor, sm.colorR, sm.colorG, sm.colorB)
                }

                val drawMat = if (useSkinned && sm.isSkinned) {
                    // Already deformed in full 15-bone hierarchy in local space
                    playerMat
                } else {
                    // Hierarchical bone/part fallback for rigid multi-part or high-poly GLBs
                    val roleIdx = if (sm.partRole in 0 until GlbBoneRole.COUNT) {
                        sm.partRole
                    } else {
                        GlbBoneRole.ROOT_HIPS.ordinal
                    }
                    Matrix.multiplyMM(glbDrawMat, 0, playerMat, 0, glbAnimator.skinMat, roleIdx * 16)
                    glbDrawMat
                }

                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, drawMat, 0)
                GLES20.glUniformMatrix4fv(wMVP, 1, false, mvpMat, 0)
                GLES20.glUniformMatrix4fv(wModel, 1, false, drawMat, 0)
                sm.mesh.drawLit(wAPos, wANorm, wAUv)
            }
            GLES20.glEnable(GLES20.GL_CULL_FACE)
        } else {
            // Fallback glowing emerald-gold silhouette while waiting or if no GLB selected yet
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.14f, 0.86f, 0.68f)
            GLES20.glUniform3f(wEmissive, 0.08f, 0.36f, 0.28f)
            Matrix.translateM(modelMat, 0, playerMat, 0, 0f, 0.95f, 0f)
            Matrix.scaleM(modelMat, 0, 0.85f, 1.85f, 0.65f)
            uploadWorldAndDraw(sphereLo)
            GLES20.glUniform3f(wColor, 1.0f, 0.85f, 0.30f)
            Matrix.translateM(modelMat, 0, playerMat, 0, 0f, 2.05f, 0f)
            Matrix.scaleM(modelMat, 0, 0.52f, 0.52f, 0.52f)
            uploadWorldAndDraw(sphereLo)
        }

        // Sustained Cyclops-style ruby optic beam for custom GLB heroes with OPTIC_MEGA!
        if (engine.cyclopsBeamTimer > 0f) {
            drawCyclopsOpticBeam(pose, originY = (1.56f + pose.headBobY * 0.35f) * s, scale = s.coerceIn(0.4f, 2.2f))
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wUseTex, 0f)
    }

    // -------------------------------------------------------------------------
    // NEW AVENGERS TOWER INTERIOR (Tierra-616) — guided by images__6__...jpeg
    // -------------------------------------------------------------------------
    private fun drawAvengersInterior() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, -0.30f, 0.82f, -0.45f)
        GLES20.glUniform3f(wSunColor, 0.96f, 0.92f, 0.84f)
        GLES20.glUniform3f(wRimColor, 0.98f, 0.68f, 0.26f)
        GLES20.glUniform3f(wSkyAmb, 0.44f, 0.46f, 0.50f)
        GLES20.glUniform3f(wGroundAmb, 0.28f, 0.24f, 0.20f)
        GLES20.glUniform3f(wFogColor, 0.16f, 0.18f, 0.22f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.005f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        val hw = AvengersInteriorLayout.HALF_W
        val hd = AvengersInteriorLayout.HALF_D
        val ch = AvengersInteriorLayout.HEIGHT

        // 1. Vast dark polished reflective concrete floor
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDarkConcrete)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 5f, 4f)
        GLES20.glUniform3f(wColor, 0.88f, 0.90f, 0.94f)
        GLES20.glUniform1f(wSpecStr, 0.72f)
        GLES20.glUniform1f(wSpecPow, 48f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, hw * 2.1f, 1f, hd * 2.1f)
        uploadWorldAndDraw(groundMesh)

        // Elevated matte dark platform on right side beneath amber tower & staircase
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.18f, 0.19f, 0.22f)
        drawRoomBox(13.5f, 0.24f, -11.5f, 26f, 0.48f, 18f)

        // 2. Industrial ceiling deck + dark steel ceiling trusses
        GLES20.glUniform1f(wSpecStr, 0.16f)
        GLES20.glUniform3f(wColor, 0.72f, 0.70f, 0.66f)
        drawRoomBox(0f, ch + 0.3f, 0f, hw * 2.1f, 0.6f, hd * 2.1f)
        // Exposed dark truss bay overhead
        GLES20.glUniform3f(wColor, 0.11f, 0.12f, 0.15f)
        drawRoomBox(-3f, ch - 0.55f, 2f, 22f, 0.9f, 16f)
        for (tz in -5..9 step 3) {
            drawRoomBox(-3f, ch - 1.15f, tz.toFloat(), 21f, 0.32f, 0.38f)
        }
        // Dual angled linear bright white studio light banks (signature look!)
        GLES20.glUniform3f(wColor, 0.96f, 0.98f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.85f, 0.90f, 0.98f)
        for (side in floatArrayOf(-1f, 1f)) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, -3f + side * 9.5f, ch - 1.65f, 1.5f)
            Matrix.rotateM(modelMat, 0, side * 14f, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, 1.6f, 0.45f, 15.5f)
            uploadWorldAndDraw(boxMesh)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 3. Perimeter walls + panoramic skyline north glass curtain wall
        GLES20.glUniform3f(wColor, 0.78f, 0.75f, 0.70f)
        drawRoomBox(-hw, ch * 0.5f, 0f, 0.8f, ch, hd * 2f)
        drawRoomBox( hw, ch * 0.5f, 0f, 0.8f, ch, hd * 2f)
        drawRoomBox(0f, ch * 0.5f, hd, hw * 2f, ch, 0.8f)
        // Wide panoramic window wall showing blue-hour Manhattan horizon backdrop!
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texHorizon616)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 2.2f, 1f)
        GLES20.glUniform3f(wColor, 0.76f, 0.84f, 0.96f)
        GLES20.glUniform3f(wEmissive, 0.24f, 0.28f, 0.36f)
        drawRoomBox(0f, ch * 0.52f, -hd, hw * 1.98f, ch * 0.92f, 0.4f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        // Crisp dark window mullions framing the panoramic glass
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.14f, 0.16f, 0.20f)
        for (mx in -22..22 step 6) {
            drawRoomBox(mx.toFloat(), ch * 0.5f, -hd + 0.42f, 0.35f, ch, 0.45f)
        }
        drawRoomBox(0f, 5.2f, -hd + 0.42f, hw * 2f, 0.32f, 0.45f)

        // 4. Iconic glowing WARM AMBER BACKLIT GRID CORE TOWER + pale sculpted curved stone wall!
        val aPulse = 0.88f + 0.12f * sin(engine.timeSeconds * 1.7f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texAmberGrid)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 2f)
        GLES20.glUniform3f(wColor, 1.0f, 0.92f, 0.76f)
        GLES20.glUniform3f(wEmissive, 0.72f * aPulse, 0.42f * aPulse, 0.10f * aPulse)
        drawRoomBox(7.2f, 6.4f, -12.8f, 6.4f, 12.2f, 4.4f)
        // Glowing left secondary recessed corridor doorway
        drawRoomBox(-8.5f, 3.0f, -19.8f, 3.6f, 6.0f, 0.6f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // Pale sculpted curved stone monolith right beside the amber tower
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.76f, 0.77f, 0.78f)
        drawRoomBox(2.2f, 3.6f, -11.4f, 3.8f, 7.2f, 2.8f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 2.2f, 7.6f, -11.4f)
        Matrix.scaleM(modelMat, 0, 3.8f, 2.2f, 2.8f)
        uploadWorldAndDraw(sphereLo)
        // Horizontal architectural fireplace / console slot
        GLES20.glUniform3f(wColor, 0.16f, 0.18f, 0.20f)
        drawRoomBox(2.2f, 3.0f, -9.9f, 2.4f, 0.65f, 0.35f)

        // 5. Sleek cantilevered floating staircase with illuminated LED treads!
        for (st in 0..10) {
            val sx = 11.2f + st * 0.95f
            val sy = 0.75f + st * 0.68f
            val sz = -8.5f - st * 0.62f
            GLES20.glUniform3f(wColor, 0.94f, 0.95f, 0.98f)
            GLES20.glUniform3f(wEmissive, 0.58f, 0.60f, 0.56f)
            drawRoomBox(sx, sy, sz, 2.4f, 0.18f, 1.05f)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // Potted minimalist tree beside the panoramic window
        drawOrganicTree(-17f, 0f, -16f, scale = 1.05f, yawDeg = 35f, withered = false, inBarrel = true)
        drawOrganicTree( 20f, 0.48f, -16f, scale = 1.0f, yawDeg = 190f, withered = false, inBarrel = true)

        // 6. Glowing exit portal at south wall returning to Midtown Tierra-616
        val ePulse = 0.78f + 0.22f * sin(engine.timeSeconds * 2.5f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.98f, 0.76f, 0.24f)
        GLES20.glUniform3f(wEmissive, 0.62f * ePulse, 0.42f * ePulse, 0.10f * ePulse)
        drawRoomBox(AvengersInteriorLayout.EXIT_X, 2.2f, hd - 0.55f, 4.4f, 4.4f, 0.35f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 6b. ALL 12 requested NPCs assembled inside New Avengers Tower!
        val nb = sin(engine.timeSeconds * 2.3f) * 0.012f
        // Left group: Fantastic Four
        drawNpcMinifig(PlayableCharacter.REED_RICHARDS, 0, -12.5f, 0f, -2.5f, 118f, nb)
        drawNpcMinifig(PlayableCharacter.JOHNNY_STORM, 0, -9.8f, 0f, -5.2f, 132f, -nb)
        drawNpcMinifig(PlayableCharacter.BEN_GRIMM, 0, -15.2f, 0f, -5.4f, 108f, nb)
        drawNpcMinifig(PlayableCharacter.SUE_STORM, 0, -10.4f, 0f, -0.5f, 112f, -nb)
        // Center hero lineup: Steve Rogers, Sam Wilson, Ant-Man, Shang-Chi
        drawNpcMinifig(PlayableCharacter.STEVE_ROGERS, 0, -4.8f, 0f, -3.5f, 158f, nb)
        drawNpcMinifig(PlayableCharacter.SAM_WILSON, 0, -1.8f, 0f, -5.5f, 172f, -nb)
        drawNpcMinifig(PlayableCharacter.ANT_MAN, 0, 2.2f, 0f, -4.8f, 188f, nb)
        drawNpcMinifig(PlayableCharacter.SHANG_CHI, 0, 5.2f, 0f, -2.2f, 204f, -nb)
        // Right tactical group: Bucky, Ava Starr, Yelena & John Walker (NPC only!)
        drawNpcMinifig(PlayableCharacter.BUCKY, 0, 8.8f, 0f, 1.5f, 224f, nb)
        drawNpcMinifig(PlayableCharacter.AVA_STARR, 0, 11.4f, 0f, -1.2f, 232f, -nb)
        drawNpcMinifig(PlayableCharacter.YELENA, 0, 6.6f, 0f, 3.8f, 212f, nb)
        drawJohnWalkerNpc(12.2f, 0f, 2.6f, 240f, -nb)

        // 7. Playable hero + projectiles
        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    private fun drawAvengersInteriorEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        drawBillboard(7.2f, 6.2f, -10.0f, 16f, 1.0f, 0.68f, 0.22f, 0.18f, 1f)
        drawBillboard(-8.5f, 3.0f, -18.5f, 8.5f, 1.0f, 0.72f, 0.28f, 0.16f, 1f)
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    // -------------------------------------------------------------------------
    // ACT 4: BIG STARSHIP INTERIOR BAY (battle vs La Mole + Thor speech close-up!)
    // -------------------------------------------------------------------------
    private fun drawBigShipInterior() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.0f, 0.90f, 0.35f)
        GLES20.glUniform3f(wSunColor, 0.88f, 0.94f, 1.0f)
        GLES20.glUniform3f(wRimColor, 0.36f, 0.84f, 1.0f)
        GLES20.glUniform3f(wSkyAmb, 0.30f, 0.36f, 0.44f)
        GLES20.glUniform3f(wGroundAmb, 0.16f, 0.18f, 0.22f)
        GLES20.glUniform3f(wFogColor, 0.08f, 0.11f, 0.16f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.008f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        val hw = Earth616Layout.SHIP_INT_HALF_W
        val hd = Earth616Layout.SHIP_INT_HALF_D
        val ch = Earth616Layout.SHIP_INT_HEIGHT

        // Metallic grated floor deck
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDarkConcrete)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 5f, 4f)
        GLES20.glUniform3f(wColor, 0.46f, 0.50f, 0.56f)
        GLES20.glUniform1f(wSpecStr, 0.84f)
        GLES20.glUniform1f(wSpecPow, 52f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, hw * 2.1f, 1f, hd * 2.1f)
        uploadWorldAndDraw(groundMesh)

        // Armored hull walls & ribs
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.18f, 0.21f, 0.27f)
        drawRoomBox(-hw, ch * 0.5f, 0f, 0.8f, ch, hd * 2f)
        drawRoomBox( hw, ch * 0.5f, 0f, 0.8f, ch, hd * 2f)
        drawRoomBox(0f, ch * 0.5f, hd, hw * 2f, ch, 0.8f)
        drawRoomBox(0f, ch * 0.5f, -hd, hw * 2f, ch, 0.8f)
        drawRoomBox(0f, ch + 0.3f, 0f, hw * 2.1f, 0.6f, hd * 2.1f)
        // Heavy bulkhead ribs
        GLES20.glUniform3f(wColor, 0.26f, 0.30f, 0.37f)
        for (rz in -10..10 step 5) {
            drawRoomBox(-hw + 0.7f, ch * 0.5f, rz.toFloat(), 0.9f, ch, 0.8f)
            drawRoomBox( hw - 0.7f, ch * 0.5f, rz.toFloat(), 0.9f, ch, 0.8f)
            drawRoomBox(0f, ch - 0.4f, rz.toFloat(), hw * 2f, 0.6f, 0.8f)
        }
        // Overhead glowing cyan strip lights
        GLES20.glUniform3f(wColor, 0.76f, 0.95f, 1.0f)
        GLES20.glUniform3f(wEmissive, 0.38f, 0.78f, 0.98f)
        for (lx in floatArrayOf(-9f, 0f, 9f)) {
            drawRoomBox(lx, ch - 0.8f, 0f, 0.65f, 0.25f, hd * 1.65f)
        }
        // Wide starfield forward viewport window on north wall
        GLES20.glUniform3f(wColor, 0.08f, 0.14f, 0.26f)
        GLES20.glUniform3f(wEmissive, 0.08f, 0.26f, 0.48f)
        drawRoomBox(0f, ch * 0.56f, -hd + 0.46f, hw * 1.55f, ch * 0.52f, 0.25f)
        // Exit hatch glowing amber/cyan once battle finishes
        if (!engine.thingBoss.active && !engine.act4CutsceneActive) {
            GLES20.glUniform3f(wColor, 0.28f, 0.88f, 1.0f)
            GLES20.glUniform3f(wEmissive, 0.22f, 0.72f, 0.96f)
            drawRoomBox(Earth616Layout.SHIP_INT_EXIT_X, 2.2f, hd - 0.55f, 4.4f, 4.4f, 0.35f)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // La Mole boss during Act 4 fight!
        if (engine.thingBoss.active) {
            val b = engine.thingBoss
            val thingPose = PlayerRenderPose(
                x = b.x, y = b.y, z = b.z, yawDeg = b.yawDeg,
                hitFlash = b.hitFlash, squashY = b.squashY,
                bodyPitchDeg = b.bodyPitchDeg, bodyRollDeg = b.bodyRollDeg, headBobY = b.headBobY,
                leftArmPitch = b.leftArmPitch, leftArmRoll = b.leftArmRoll,
                rightArmPitch = b.rightArmPitch, rightArmRoll = b.rightArmRoll,
                leftLegPitch = b.leftLegPitch, rightLegPitch = b.rightLegPitch
            )
            drawThingBigFig(thingPose, 0)
        }
        // Standing heroes gathered behind Thor during the Act 4 close-up speech cinematic!
        if (engine.act4CutsceneActive) {
            val nb = sin(engine.timeSeconds * 2.0f) * 0.01f
            drawNpcMinifig(PlayableCharacter.BEN_GRIMM, 0, -2.6f, 0f, -1.8f, 18f, nb)
            drawNpcMinifig(PlayableCharacter.REED_RICHARDS, 0, -1.1f, 0f, -2.4f, 10f, -nb)
            drawNpcMinifig(PlayableCharacter.STEVE_ROGERS, 0, 1.2f, 0f, -2.3f, -12f, nb)
            drawNpcMinifig(PlayableCharacter.BUCKY, 0, 2.6f, 0f, -1.7f, -22f, -nb)
        }

        // Playable hero + projectiles
        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    private fun drawBigShipEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        drawBillboard(0f, 5.5f, -13.5f, 14f, 0.28f, 0.78f, 1.0f, 0.22f, 1f)
        if (engine.thingBoss.active) {
            val b = engine.thingBoss
            drawBillboard(b.x, b.y + 1.4f, b.z, if (b.telegraphTimer > 0f) 5.2f else 3.4f, 1.0f, 0.56f, 0.14f, if (b.telegraphTimer > 0f) 0.42f else 0.16f, 1f)
        }
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    // -------------------------------------------------------------------------
    // TIERRA-10005: MANSIÓN X EXTERIOR (Xmansion_6f6e4133.jpg) — destroyed nature + close Earth-1127!
    // -------------------------------------------------------------------------
    private fun drawXMansionSkyPlanet() {
        val px = Earth10005Layout.SKY_PLANET_X
        val py = Earth10005Layout.SKY_PLANET_Y
        val pz = Earth10005Layout.SKY_PLANET_Z
        val pr = Earth10005Layout.SKY_PLANET_RADIUS

        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        glowShader.use()
        drawBillboard(px, py, pz, pr * 2.85f, 0.96f, 0.36f, 0.24f, 0.26f, 1f)
        drawBillboard(px, py, pz, pr * 2.30f, 0.18f, 0.88f, 0.56f, 0.20f, 2f)
        GLES20.glDisable(GLES20.GL_BLEND)

        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        planetShader.use()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPlanet)
        GLES20.glUniform1i(pTex, 0)
        GLES20.glUniform3f(pCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform3f(pSunDir, 0.45f, 0.48f, 0.72f)
        GLES20.glUniform1f(pTime, engine.timeSeconds)
        GLES20.glUniform1f(pProx, 0.62f)

        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, px, py, pz)
        Matrix.rotateM(modelMat, 0, -14f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, engine.timeSeconds * 0.9f + 42f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, pr, pr, pr)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(pMVP, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(pModel, 1, false, modelMat, 0)
        sphereHi.drawLit(pAPos, pANorm, pAUv)
    }

    private fun drawXMansionExterior() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.36f, 0.68f, 0.62f)
        GLES20.glUniform3f(wSunColor, 0.96f, 0.78f, 0.68f)
        GLES20.glUniform3f(wRimColor, 0.24f, 0.88f, 0.56f)
        GLES20.glUniform3f(wSkyAmb, 0.42f, 0.40f, 0.48f)
        GLES20.glUniform3f(wGroundAmb, 0.24f, 0.22f, 0.20f)
        GLES20.glUniform3f(wFogColor, 0.26f, 0.24f, 0.28f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.0042f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 1. Wide ruined estate lawn ground
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.06f)
        GLES20.glUniform1f(wSpecPow, 8f)
        GLES20.glUniform3f(wColor, 0.24f, 0.30f, 0.19f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, Earth10005Layout.MANSION_ARENA_HALF * 2.5f, 1f, Earth10005Layout.MANSION_ARENA_HALF * 2.5f)
        uploadWorldAndDraw(groundMesh)

        // 2. Curved gravel driveway & entry apron matching Xmansion_6f6e4133.jpg
        GLES20.glUniform3f(wColor, 0.60f, 0.57f, 0.52f)
        drawRoomBox(0f, 0.04f, -4f, 18f, 0.08f, 24f)
        drawRoomBox(0f, 0.04f, 10f, 26f, 0.08f, 10f)
        // Curved east/west approach arcs
        for (side in floatArrayOf(-1f, 1f)) {
            for (seg in 0..5) {
                val frac = seg / 5f
                val dx = side * (12f + frac * 34f)
                val dz = 12f + frac * frac * 22f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, dx, 0.04f, dz)
                Matrix.rotateM(modelMat, 0, -side * frac * 32f, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, 10.5f, 0.08f, 6.2f)
                uploadWorldAndDraw(boxMesh)
            }
            // Side stone walkways framing main block
            drawRoomBox(side * 12.2f, 0.045f, -16f, 3.6f, 0.08f, 16f)
        }

        // 3. Symmetrical Red-Brick X-Mansion (central hall + flanking wings + slate roofs + glowing windows!)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texRedBrick)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 3f, 2f)
        GLES20.glUniform3f(wColor, 0.94f, 0.86f, 0.84f)
        GLES20.glUniform1f(wSpecStr, 0.14f)
        // Central manor block
        drawRoomBox(0f, 7.6f, -30f, 22f, 15.2f, 22f)
        // Flanking left & right wings
        drawRoomBox(-24f, 5.8f, -29f, 22f, 11.6f, 18f)
        drawRoomBox( 24f, 5.8f, -29f, 22f, 11.6f, 18f)
        // Recessed connecting corridors
        drawRoomBox(-13f, 5.2f, -30.5f, 8f, 10.4f, 14f)
        drawRoomBox( 13f, 5.2f, -30.5f, 8f, 10.4f, 14f)
        // Brick chimneys
        drawRoomBox(-7f, 17.5f, -24f, 1.8f, 6.5f, 1.8f)
        drawRoomBox( 7f, 17.5f, -24f, 1.8f, 6.5f, 1.8f)
        drawRoomBox(-28f, 13.8f, -25f, 1.8f, 5.5f, 1.8f)
        drawRoomBox( 28f, 13.8f, -25f, 1.8f, 5.5f, 1.8f)

        // Dark blue-slate pitched gable roofs
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.24f, 0.27f, 0.34f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 15.2f, -30f)
        Matrix.rotateM(modelMat, 0, 90f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, 23.6f, 7.6f, 24.4f)
        uploadWorldAndDraw(gableRoofMesh)
        for (side in floatArrayOf(-1f, 1f)) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, side * 24f, 11.6f, -29f)
            Matrix.scaleM(modelMat, 0, 23.2f, 5.8f, 19.6f)
            uploadWorldAndDraw(gableRoofMesh)
        }
        // Central roof cupola lantern
        GLES20.glUniform3f(wColor, 0.42f, 0.32f, 0.26f)
        drawRoomBox(0f, 20.6f, -29f, 3.0f, 3.4f, 3.0f)
        GLES20.glUniform3f(wColor, 0.20f, 0.22f, 0.28f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 23.2f, -29f)
        Matrix.scaleM(modelMat, 0, 3.6f, 3.2f, 3.6f)
        uploadWorldAndDraw(coneMesh)

        // Warm glowing mullioned windows across manor & wings + side glass conservatories
        GLES20.glUniform3f(wColor, 1.0f, 0.88f, 0.56f)
        GLES20.glUniform3f(wEmissive, 0.58f, 0.44f, 0.16f)
        for (wy in floatArrayOf(4.2f, 9.2f)) {
            for (wx in floatArrayOf(-6.8f, 0f, 6.8f)) {
                drawRoomBox(wx, wy, -18.85f, 3.8f, 2.5f, 0.3f)
            }
            for (side in floatArrayOf(-1f, 1f)) {
                drawRoomBox(side * 24f, wy - 0.6f, -19.85f, 4.2f, 2.2f, 0.3f)
                drawRoomBox(side * 30.2f, wy - 0.6f, -19.85f, 2.6f, 2.2f, 0.3f)
                drawRoomBox(side * 17.8f, wy - 0.6f, -19.85f, 2.6f, 2.2f, 0.3f)
            }
        }
        // Central attic arch window
        drawRoomBox(0f, 16.5f, -18.9f, 5.2f, 2.4f, 0.35f)
        // Side glass conservatories glowing warmly
        for (side in floatArrayOf(-1f, 1f)) {
            drawRoomBox(side * 24f, 2.5f, -18.6f, 5.8f, 4.2f, 3.4f)
        }
        // Rear pool terrace behind the mansion
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform3f(wColor, 0.52f, 0.52f, 0.56f)
        drawRoomBox(0f, 0.12f, -49f, 28f, 0.24f, 16f)
        GLES20.glUniform3f(wColor, 0.22f, 0.36f, 0.44f)
        drawRoomBox(0f, 0.18f, -48.5f, 18f, 0.24f, 10f)

        // Glowing front entrance doorway portal into Destroyed X-Mansion Interior!
        val dPulse = 0.80f + 0.20f * sin(engine.timeSeconds * 2.6f)
        GLES20.glUniform3f(wColor, 1.0f, 0.78f, 0.30f)
        GLES20.glUniform3f(wEmissive, 0.65f * dPulse, 0.44f * dPulse, 0.12f * dPulse)
        drawRoomBox(Earth10005Layout.DOOR_X, 2.4f, Earth10005Layout.DOOR_Z, 4.6f, 4.8f, 0.65f)
        // Front granite steps
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform3f(wColor, 0.46f, 0.44f, 0.42f)
        drawRoomBox(0f, 0.28f, -16.8f, 8.2f, 0.56f, 3.2f)

        // 4. Iron driveway lamp posts (some crooked/broken for destroyed atmosphere!)
        for (side in floatArrayOf(-1f, 1f)) {
            for ((li, lpz) in floatArrayOf(4f, 16f, 28f).withIndex()) {
                val lpx = side * (8.5f + li * 8.5f)
                val lean = if (li == 1 && side < 0f) 16f else if (li == 2 && side > 0f) -12f else 0f
                GLES20.glUniform3f(wColor, 0.16f, 0.18f, 0.20f)
                GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, lpx, 2.4f, lpz)
                Matrix.rotateM(modelMat, 0, lean, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, 0.28f, 4.8f, 0.28f)
                uploadWorldAndDraw(limbMesh)
                if (li != 1 || side > 0f) {
                    GLES20.glUniform3f(wColor, 1.0f, 0.88f, 0.52f)
                    GLES20.glUniform3f(wEmissive, 0.72f, 0.56f, 0.22f)
                    drawRoomBox(lpx, 4.9f, lpz, 0.65f, 0.72f, 0.65f)
                }
            }
        }

        // 5. Destroyed nature: fallen bark trunks, scattered stone rubble & organic/barrel trees!
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBark)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 2f)
        GLES20.glUniform3f(wColor, 0.68f, 0.60f, 0.54f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, -16f, 0.42f, 14f)
        Matrix.rotateM(modelMat, 0, 28f, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, 86f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, 0.65f, 8.2f, 0.65f)
        uploadWorldAndDraw(limbMesh)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 17f, 0.38f, 2f)
        Matrix.rotateM(modelMat, 0, -40f, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, 85f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, 0.58f, 7.0f, 0.58f)
        uploadWorldAndDraw(limbMesh)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texRuinedStone)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, 0.78f, 0.74f, 0.72f)
        for (rb in Earth10005Layout.mansionRubble) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, rb.x, rb.y, rb.z)
            Matrix.rotateM(modelMat, 0, rb.rotY, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, rb.rotZ, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, rb.sx, rb.sy, rb.sz)
            uploadWorldAndDraw(boxMesh)
        }

        for (tr in Earth10005Layout.mansionTrees) {
            drawOrganicTree(tr.x, 0f, tr.z, tr.scale, tr.yawDeg, tr.withered, tr.inBarrel)
        }

        // 6. Space launch pad
        if (engine.phase == GamePhase.FREE_ROAM) {
            SpaceLayout.rocketPads[GameZone.EARTH_10005_MANSION]?.let { pad ->
                drawRocketPad(pad.x, pad.z, showRocket = !engine.rocketLaunching)
            }
        }

        // 7. Hero, Driven/Parked Vehicle or Rocket
        drawParkedVehicleIfExternal(GameZone.EARTH_10005_MANSION)
        if (engine.rocketLaunching) {
            drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
        } else if (engine.isDrivingVehicle) {
            drawDrivenPlayerVehicle()
        } else {
            drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        }
        drawActiveProjectiles()
    }

    private fun drawXMansionEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        drawBillboard(Earth10005Layout.DOOR_X, 2.5f, Earth10005Layout.DOOR_Z + 1.0f, 8.2f, 1.0f, 0.78f, 0.30f, 0.24f, 1f)
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    // -------------------------------------------------------------------------
    // MANSIÓN X INTERIOR — DESTROYED! (guided by f4ad8a89...jpg)
    // -------------------------------------------------------------------------
    private fun drawXMansionInteriorDestroyed() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.0f, 0.72f, -0.68f)
        GLES20.glUniform3f(wSunColor, 0.90f, 0.86f, 0.78f)
        GLES20.glUniform3f(wRimColor, 0.92f, 0.62f, 0.32f)
        GLES20.glUniform3f(wSkyAmb, 0.40f, 0.38f, 0.42f)
        GLES20.glUniform3f(wGroundAmb, 0.24f, 0.18f, 0.14f)
        GLES20.glUniform3f(wFogColor, 0.18f, 0.15f, 0.16f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.009f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        val hw = Earth10005Layout.INT_HALF_W
        val hd = Earth10005Layout.INT_HALF_D
        val ch = Earth10005Layout.INT_HEIGHT

        // 1. Dark mahogany wood floor + ornate Persian rug!
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDarkWood)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 6f, 5f)
        GLES20.glUniform3f(wColor, 0.86f, 0.76f, 0.70f)
        GLES20.glUniform1f(wSpecStr, 0.35f)
        GLES20.glUniform1f(wSpecPow, 24f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, hw * 2.1f, 1f, hd * 2.1f)
        uploadWorldAndDraw(groundMesh)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texPersianRug)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, 0.90f, 0.84f, 0.80f)
        drawRoomBox(-0.8f, 0.05f, 2.0f, 15.5f, 0.08f, 12.5f)

        // 2. Paneled wood walls, ceiling beams & upper mezzanine gallery
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texDarkWood)
        GLES20.glUniform2f(wUvScale, 4f, 2f)
        GLES20.glUniform3f(wColor, 0.70f, 0.56f, 0.46f)
        drawRoomBox(0f, ch * 0.5f, -hd, hw * 2f, ch, 0.8f)
        drawRoomBox(0f, ch * 0.5f,  hd, hw * 2f, ch, 0.8f)
        drawRoomBox(-hw, ch * 0.5f, 0f, 0.8f, ch, hd * 2f)
        drawRoomBox( hw, ch * 0.5f, 0f, 0.8f, ch, hd * 2f)
        // Upper plaster ceiling + exposed mahogany coffers
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.72f, 0.68f, 0.62f)
        drawRoomBox(0f, ch + 0.25f, 0f, hw * 2.1f, 0.5f, hd * 2.1f)
        GLES20.glUniform3f(wColor, 0.28f, 0.16f, 0.10f)
        for (bx in -18..18 step 9) {
            drawRoomBox(bx.toFloat(), ch - 0.35f, 0f, 0.9f, 0.7f, hd * 2f)
        }
        // Fallen broken ceiling beam leaning dramatically across the east corner!
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 11.5f, 3.8f, -1.5f)
        Matrix.rotateM(modelMat, 0, 32f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, 18f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, 0.85f, 9.8f, 0.85f)
        uploadWorldAndDraw(boxMesh)

        // Mezzanine wood balcony galleries along west & east walls
        GLES20.glUniform3f(wColor, 0.36f, 0.22f, 0.14f)
        drawRoomBox(-hw + 3.2f, 7.2f, -2f, 6.2f, 0.75f, hd * 1.6f)
        drawRoomBox( hw - 3.2f, 7.2f, -2f, 6.2f, 0.75f, hd * 1.6f)
        // Dark arched doorway openings on left/right walls
        GLES20.glUniform3f(wColor, 0.12f, 0.08f, 0.06f)
        drawRoomBox(-hw + 0.65f, 3.2f, -1.5f, 0.6f, 6.4f, 6.8f)
        drawRoomBox( hw - 0.65f, 3.2f, -1.5f, 0.6f, 6.4f, 6.8f)

        // 3. Dark fluted marble foyer columns on cream stone plinths (signature f4ad8a89...jpg look)
        for (cx in floatArrayOf(-14.5f, 14.5f)) {
            for (cz in floatArrayOf(-7.5f, 8.5f)) {
                GLES20.glUniform3f(wColor, 0.72f, 0.68f, 0.62f)
                drawRoomBox(cx, 1.0f, cz, 2.2f, 2.0f, 2.2f)
                GLES20.glUniform3f(wColor, 0.12f, 0.13f, 0.15f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, cx, 7.4f, cz)
                Matrix.scaleM(modelMat, 0, 1.45f, 11.2f, 1.45f)
                uploadWorldAndDraw(limbMesh)
            }
        }

        // 4. Sweeping split grand staircase leading to huge bright arched shattered window!
        GLES20.glUniform3f(wColor, 0.42f, 0.25f, 0.15f)
        for (st in 0..7) {
            val y = 0.35f + st * 0.56f
            val z = -8.5f - st * 0.95f
            drawRoomBox(0f, y * 0.5f, z, 6.2f, y, 1.0f)
        }
        // Central landing + split upper stair flights left & right
        drawRoomBox(0f, 4.4f, -16.2f, 8.4f, 0.8f, 4.2f)
        for (side in floatArrayOf(-1f, 1f)) {
            for (st in 0..5) {
                val sx = side * (4.8f + st * 1.4f)
                val sy = 4.6f + st * 0.52f
                drawRoomBox(sx, sy, -15.5f, 1.6f, 0.6f, 3.2f)
            }
        }
        // Huge glowing arched shattered window behind grand staircase
        GLES20.glUniform3f(wColor, 0.88f, 0.92f, 0.98f)
        GLES20.glUniform3f(wEmissive, 0.65f, 0.68f, 0.72f)
        drawRoomBox(0f, 9.2f, -hd + 0.55f, 7.6f, 7.2f, 0.4f)
        // Dark window mullion crossbars (slightly tilted/broken!)
        GLES20.glUniform3f(wColor, 0.22f, 0.18f, 0.16f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        drawRoomBox(0f, 9.2f, -hd + 0.78f, 0.28f, 7.2f, 0.25f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 1.6f, 9.5f, -hd + 0.78f)
        Matrix.rotateM(modelMat, 0, -14f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, 0.28f, 6.2f, 0.25f)
        uploadWorldAndDraw(boxMesh)

        // 5. Tilted/broken round mahogany table centerpiece right over the Persian rug!
        GLES20.glUniform3f(wColor, 0.36f, 0.20f, 0.11f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, -0.6f, 1.48f, 1.2f)
        Matrix.rotateM(modelMat, 0, -14f, 0f, 0f, 1f)
        Matrix.rotateM(modelMat, 0, 9f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, 5.2f, 0.28f, 3.6f)
        uploadWorldAndDraw(limbMesh)
        // Broken pedestal base
        drawRoomBox(-0.6f, 0.72f, 1.2f, 1.4f, 1.35f, 1.4f)

        // 6. Crooked & fallen ornate gold chandeliers
        GLES20.glUniform3f(wColor, 0.88f, 0.70f, 0.26f)
        GLES20.glUniform3f(wEmissive, 0.38f, 0.26f, 0.06f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 0f, 11.4f, 1.0f)
        Matrix.rotateM(modelMat, 0, 18f, 0f, 0f, 1f)
        Matrix.scaleM(modelMat, 0, 2.4f, 2.4f, 2.4f)
        uploadWorldAndDraw(torusRingMesh)
        // Second chandelier crashed onto the floor!
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 7.6f, 0.55f, 4.8f)
        Matrix.rotateM(modelMat, 0, 76f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, 1.8f, 1.8f, 1.8f)
        uploadWorldAndDraw(torusRingMesh)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 7. Scattered stone/plaster rubble debris & withered barrel planter
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texRuinedStone)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform3f(wColor, 0.72f, 0.66f, 0.62f)
        for (rb in Earth10005Layout.mansionRubble) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, rb.x * 0.72f, rb.y * 0.7f, rb.z * 0.55f + 2f)
            Matrix.rotateM(modelMat, 0, rb.rotY, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, rb.rotZ, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, rb.sx * 0.68f, rb.sy * 0.68f, rb.sz * 0.68f)
            uploadWorldAndDraw(boxMesh)
        }
        drawOrganicTree(-10.5f, 0f, -2.5f, scale = 0.90f, yawDeg = 42f, withered = true, inBarrel = true)

        // 8. South glowing exit doorway back to X-Mansion exterior grounds
        val ePulse = 0.80f + 0.20f * sin(engine.timeSeconds * 2.5f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.24f, 0.88f, 0.52f)
        GLES20.glUniform3f(wEmissive, 0.16f * ePulse, 0.58f * ePulse, 0.34f * ePulse)
        drawRoomBox(Earth10005Layout.INT_EXIT_X, 2.2f, hd - 0.55f, 4.2f, 4.4f, 0.35f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    private fun drawXMansionInteriorEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        drawBillboard(0f, 9.2f, -Earth10005Layout.INT_HALF_D + 2.0f, 15f, 0.92f, 0.88f, 0.78f, 0.22f, 1f)
        drawBillboard(0f, 11.4f, 1.0f, 6.2f, 1.0f, 0.80f, 0.38f, 0.20f, 1f)
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    // -------------------------------------------------------------------------
    // ZONA DE LOS CENTINELAS (guided by images__5__...jpeg)
    // -------------------------------------------------------------------------
    private fun drawSentinelZone() {
        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.25f, 0.55f, -0.80f)
        GLES20.glUniform3f(wSunColor, 0.88f, 0.72f, 0.54f)
        GLES20.glUniform3f(wRimColor, 0.96f, 0.44f, 0.16f)
        GLES20.glUniform3f(wSkyAmb, 0.34f, 0.32f, 0.30f)
        GLES20.glUniform3f(wGroundAmb, 0.18f, 0.15f, 0.13f)
        GLES20.glUniform3f(wFogColor, 0.28f, 0.24f, 0.22f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, 0.0068f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 1. Dark ruined ash & stone battlefield ground
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texRuinedStone)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 14f, 14f)
        GLES20.glUniform3f(wColor, 0.62f, 0.58f, 0.54f)
        GLES20.glUniform1f(wSpecStr, 0.08f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.scaleM(modelMat, 0, Earth10005Layout.SENTINEL_ARENA_HALF * 2.5f, 1f, Earth10005Layout.SENTINEL_ARENA_HALF * 2.5f)
        uploadWorldAndDraw(groundMesh)

        // 2. Jagged ruined skyscraper spire looming on the left (signature images__5__...jpeg!)
        GLES20.glUniform2f(wUvScale, 2.5f, 6f)
        GLES20.glUniform3f(wColor, 0.54f, 0.52f, 0.50f)
        drawRoomBox(-46f, 24f, -54f, 17f, 48f, 17f)
        drawRoomBox(-48f, 52f, -55f, 11f, 20f, 12f)
        drawRoomBox(-42f, 48f, -52f, 6.5f, 16f, 8f)
        // Wide mid-height cantilevered ruins ledge
        drawRoomBox(-44f, 26f, -49f, 24f, 3.2f, 22f)

        // 3. Gothic weathered fountain on right foreground + broken statue pedestal mid-ground!
        GLES20.glUniform2f(wUvScale, 2f, 2f)
        GLES20.glUniform3f(wColor, 0.46f, 0.44f, 0.42f)
        // Fountain basin & scalloped pedestal
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 22f, 1.4f, 4f)
        Matrix.scaleM(modelMat, 0, 12f, 2.8f, 12f)
        uploadWorldAndDraw(limbMesh)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 22f, 5.2f, 4f)
        Matrix.scaleM(modelMat, 0, 4.2f, 7.6f, 4.2f)
        uploadWorldAndDraw(limbMesh)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 22f, 8.8f, 4f)
        Matrix.scaleM(modelMat, 0, 8.5f, 1.6f, 8.5f)
        uploadWorldAndDraw(limbMesh)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, 22f, 11.4f, 4f)
        Matrix.scaleM(modelMat, 0, 2.8f, 4.4f, 2.8f)
        uploadWorldAndDraw(coneMesh)

        // Broken statue pedestal mid-right
        drawRoomBox(18f, 3.2f, -28f, 6.8f, 6.4f, 6.8f)
        drawRoomBox(18f, 7.8f, -28f, 3.4f, 4.8f, 3.2f)
        // Cloaked statue silhouette remnant
        GLES20.glUniform3f(wColor, 0.24f, 0.24f, 0.26f)
        drawRoomBox(18f, 11.8f, -28f, 2.2f, 4.2f, 1.8f)

        // 4. Scattered rubble slabs across battlefield
        GLES20.glUniform3f(wColor, 0.66f, 0.60f, 0.56f)
        for (rb in Earth10005Layout.sentinelRubble) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, rb.x, rb.y, rb.z)
            Matrix.rotateM(modelMat, 0, rb.rotY, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, rb.rotZ, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, rb.sx, rb.sy, rb.sz)
            uploadWorldAndDraw(boxMesh)
        }

        // 5. Glowing ember lava fissures across the cracked ground
        val fPulse = 0.78f + 0.22f * sin(engine.timeSeconds * 3.1f)
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 1.0f, 0.42f, 0.12f)
        GLES20.glUniform3f(wEmissive, 0.90f * fPulse, 0.34f * fPulse, 0.08f * fPulse)
        drawRoomBox(-8f, 0.05f, -4f, 11f, 0.08f, 0.9f)
        drawRoomBox(10f, 0.05f, -14f, 0.9f, 0.08f, 12f)
        drawRoomBox(-22f, 0.05f, -26f, 14f, 0.08f, 1.1f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 6. Withered organic branching trees & rusted barrel planters
        for (tr in Earth10005Layout.sentinelTrees) {
            drawOrganicTree(tr.x, 0f, tr.z, tr.scale, tr.yawDeg, tr.withered, tr.inBarrel)
        }

        // 7. Return portal marker to Mansión X + Space launch pad
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.24f, 0.88f, 0.56f)
        GLES20.glUniform3f(wEmissive, 0.14f, 0.52f, 0.32f)
        drawRoomBox(Earth10005Layout.SENTINEL_RETURN_X, 0.18f, Earth10005Layout.SENTINEL_RETURN_Z, 5.2f, 0.32f, 5.2f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        if (engine.phase == GamePhase.FREE_ROAM) {
            SpaceLayout.rocketPads[GameZone.SENTINEL_ZONE]?.let { pad ->
                drawRocketPad(pad.x, pad.z, showRocket = !engine.rocketLaunching)
            }
        }

        // 8. Hero, Driven/Parked Vehicle or Rocket
        drawParkedVehicleIfExternal(GameZone.SENTINEL_ZONE)
        if (engine.rocketLaunching) {
            drawRocketCraft(engine.playerX, engine.playerY + 2.2f, engine.playerZ, yawDeg = 0f, pitchDeg = 0f, thrusting = true)
        } else if (engine.isDrivingVehicle) {
            drawDrivenPlayerVehicle()
        } else {
            drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        }
        drawActiveProjectiles()
    }

    private fun drawSentinelEffects() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        drawBillboard(-8f, 0.9f, -4f, 9f, 1.0f, 0.45f, 0.14f, 0.22f, 1f)
        drawBillboard(-22f, 1.2f, -26f, 12f, 1.0f, 0.42f, 0.14f, 0.20f, 1f)
        drawBillboard(10f, 1.0f, -14f, 8.5f, 1.0f, 0.48f, 0.18f, 0.18f, 1f)
        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    // ------------------------------------------------------------------
    // BATTLEWORLD — 41 Comic Domains Open World (isolated, zero enemies)
    // ------------------------------------------------------------------
    private fun drawBattleworldWorld() {
        val t = engine.timeSeconds
        val camX = engine.camPosX
        val camZ = engine.camPosZ
        // Enforce solid opaque depth & CCW backface culling so nothing ever renders see-through
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glFrontFace(GLES20.GL_CCW)
        // Vivid sunlit azure daylight atmosphere matching mountain references; stormy green mist south of The Shield
        val inDeadlands = engine.playerZ > BattleworldLayout.SHIELD_Z + 18f
        worldShader.use()
        GLES20.glUniform3f(wSunDir, -0.56f, 0.56f, -0.60f)
        if (inDeadlands) {
            GLES20.glUniform3f(wSunColor, 0.78f, 0.94f, 0.78f)
            GLES20.glUniform3f(wRimColor, 0.28f, 0.88f, 0.46f)
            GLES20.glUniform3f(wSkyAmb, 0.20f, 0.30f, 0.22f)
            GLES20.glUniform3f(wGroundAmb, 0.14f, 0.20f, 0.15f)
            GLES20.glUniform3f(wFogColor, 0.16f, 0.28f, 0.20f)
            GLES20.glUniform1f(wFogDens, 0.0028f)
        } else {
            GLES20.glUniform3f(wSunColor, 1.30f, 1.18f, 1.00f)
            GLES20.glUniform3f(wRimColor, 0.50f, 0.78f, 1.00f)
            GLES20.glUniform3f(wSkyAmb, 0.46f, 0.56f, 0.70f)
            GLES20.glUniform3f(wGroundAmb, 0.28f, 0.26f, 0.23f)
            GLES20.glUniform3f(wFogColor, 0.70f, 0.84f, 0.94f)
            GLES20.glUniform1f(wFogDens, 0.00050f)
        }
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        // 1. Massive sapphire ocean basin extending cleanly to the horizon from high sky
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwWater)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 46f, 34f)
        GLES20.glUniform3f(wColor, 0.82f, 0.94f, 1.02f)
        GLES20.glUniform3f(wEmissive, 0.03f, 0.08f, 0.14f)
        GLES20.glUniform1f(wSpecStr, 0.72f)
        GLES20.glUniform1f(wSpecPow, 64f)
        val driftX = sin(t * 0.16f) * 6f
        val driftZ = cos(t * 0.13f) * 6f
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, driftX, BattleworldLayout.WATER_Y, driftZ)
        Matrix.scaleM(modelMat, 0, BattleworldLayout.HALF_X * 3.4f, 1f, BattleworldLayout.HALF_Z * 3.4f)
        uploadWorldAndDraw(groundMesh)

        // 2. All 41 sculpted organic domain islands with dedicated photographic biome textures (zero culling from sky!)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform1f(wSpecStr, 0.07f)
        GLES20.glUniform1f(wSpecPow, 10f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        for (dom in BattleworldLayout.domains) {
            if (dom.id == 41) continue

            val domTex: Int
            val tr: Float; val tg: Float; val tb: Float
            val shelfScale: Float
            when (dom.biome) {
                BattleworldLayout.Biome.LUSH,
                BattleworldLayout.Biome.MEDIEVAL,
                BattleworldLayout.Biome.ASIAN_TEMPLE -> {
                    domTex = texBwGrassLush
                    tr = 0.96f; tg = 1.02f; tb = 0.94f
                    shelfScale = 0.56f
                }
                BattleworldLayout.Biome.EGYPTIA -> {
                    domTex = texBwDesertSand
                    tr = 1.02f; tg = 0.96f; tb = 0.88f
                    shelfScale = 0.62f
                }
                BattleworldLayout.Biome.WASTELAND -> {
                    domTex = texBwDesertSand
                    tr = 0.90f; tg = 0.72f; tb = 0.56f
                    shelfScale = 0.54f
                }
                BattleworldLayout.Biome.SNOW_PEAK -> {
                    domTex = texBwSnowGround
                    tr = 0.98f; tg = 1.0f; tb = 1.04f
                    shelfScale = 0.64f
                }
                BattleworldLayout.Biome.VALLEY_OF_FLAME -> {
                    domTex = texBwVolcanicGround
                    tr = 0.98f; tg = 0.92f; tb = 0.88f
                    shelfScale = 0.52f
                }
                BattleworldLayout.Biome.DEADLANDS -> {
                    domTex = texBwDeadlandsGround
                    tr = 0.96f; tg = 1.02f; tb = 0.92f
                    shelfScale = 0.50f
                }
                BattleworldLayout.Biome.DOOMSTADT,
                BattleworldLayout.Biome.TECH_NEON,
                BattleworldLayout.Biome.SPIDER_ISLAND,
                BattleworldLayout.Biome.MANHATTAN_MULTI,
                BattleworldLayout.Biome.ARENA_STEEL -> {
                    domTex = texBwStoneCity
                    tr = (0.72f + dom.r * 0.42f).coerceIn(0.45f, 1.05f)
                    tg = (0.72f + dom.g * 0.42f).coerceIn(0.45f, 1.05f)
                    tb = (0.74f + dom.b * 0.42f).coerceIn(0.45f, 1.08f)
                    shelfScale = 0.58f
                }
                else -> {
                    domTex = texBwGround
                    tr = (dom.r * 1.28f).coerceIn(0.28f, 1.0f)
                    tg = (dom.g * 1.28f).coerceIn(0.28f, 1.0f)
                    tb = (dom.b * 1.28f).coerceIn(0.28f, 1.0f)
                    shelfScale = 0.58f
                }
            }

            val domTopY = BattleworldLayout.domainTopY(dom)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, domTex)
            // Coastal submerged sandy/rocky shelf skirt
            GLES20.glUniform2f(wUvScale, dom.rx * 0.06f, dom.rz * 0.06f)
            GLES20.glUniform3f(wColor, tr * shelfScale, tg * shelfScale, tb * shelfScale)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, dom.cx, BattleworldLayout.SEAFLOOR_Y + (domTopY - BattleworldLayout.SEAFLOOR_Y) * 0.45f, dom.cz)
            Matrix.scaleM(modelMat, 0, dom.rx * 2.12f, (domTopY - BattleworldLayout.SEAFLOOR_Y) * 0.90f, dom.rz * 2.12f)
            uploadWorldAndDraw(islandMesh)

            // Main walkable biome organic top plateau (staggered Y via domainTopY eliminates coastal z-fighting!)
            GLES20.glUniform3f(wColor, tr, tg, tb)
            when (dom.biome) {
                BattleworldLayout.Biome.VALLEY_OF_FLAME -> GLES20.glUniform3f(wEmissive, 0.08f, 0.03f, 0.01f)
                BattleworldLayout.Biome.WEIRDWORLD -> GLES20.glUniform3f(wEmissive, 0.06f, 0.02f, 0.10f)
                else -> GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            }
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, dom.cx, domTopY - 0.55f, dom.cz)
            Matrix.scaleM(modelMat, 0, dom.rx * 1.98f, 1.1f, dom.rz * 1.98f)
            uploadWorldAndDraw(islandMesh)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // Hills removed per user request — only solid sculpted mountains populate Battleworld terrain!

        // 2c. Photorealistic sculpted mountain ranges (ALL peaks rendered solid with outward CCW normals!)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform1f(wSpecStr, 0.08f)
        GLES20.glUniform1f(wSpecPow, 10f)
        GLES20.glUniform2f(wUvScale, 1.0f, 1.0f)
        for (mt in BattleworldLayout.mountains) {
            val isDesert = !mt.snowCap && mt.r > mt.g * 1.18f && mt.r > 0.44f
            val isVolcanic = !mt.snowCap && (mt.r + mt.g + mt.b) < 0.90f
            val mMesh: GlMesh
            val mTex: Int
            when {
                mt.snowCap -> {
                    mMesh = mountainSnowMesh
                    mTex = texBwMtnSnow
                    GLES20.glUniform3f(wColor, 1.0f, 1.0f, 1.02f)
                }
                isDesert -> {
                    mMesh = mountainDesertMesh
                    mTex = texBwMtnDesert
                    GLES20.glUniform3f(wColor, 1.04f, 0.98f, 0.92f)
                }
                isVolcanic -> {
                    mMesh = mountainSnowMesh
                    mTex = texBwMtnVolcanic
                    GLES20.glUniform3f(wColor, 0.95f, 0.92f, 0.90f)
                }
                else -> {
                    mMesh = mountainGreenMesh
                    mTex = texBwMtnGreen
                    GLES20.glUniform3f(wColor, 0.98f, 1.02f, 0.96f)
                }
            }
            val yaw = ((mt.x * 13f + mt.z * 7f) % 360f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTex)
            GLES20.glUniform2f(wUvScale, 1.0f, 1.0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, mt.x, mt.baseY - 1.1f, mt.z)
            Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, mt.radius * 1.28f, mt.height, mt.radius * 1.28f)
            uploadWorldAndDraw(mMesh)
        }

        // Glowing lava river cutting through Valley of Flame!
        val lavaDx = 215f - camX; val lavaDz = 325f - camZ
        if (lavaDx * lavaDx + lavaDz * lavaDz < 1800f * 1800f) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwLava)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, 3.5f, 8f)
            val lPulse = 0.72f + 0.28f * sin(t * 2.6f)
            GLES20.glUniform3f(wColor, 1f, 0.85f, 0.65f)
            GLES20.glUniform3f(wEmissive, 0.85f * lPulse, 0.30f * lPulse, 0.06f * lPulse)
            drawRoomBox(200f, 1.15f, 326f, 14f, 0.18f, 118f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            // Sculpted volcanic basalt peaks with glowing magma veins!
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwMtnVolcanic)
            GLES20.glUniform3f(wColor, 0.96f, 0.90f, 0.88f)
            GLES20.glUniform2f(wUvScale, 1.0f, 1.0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, 165f, 0.4f, 315f)
            Matrix.scaleM(modelMat, 0, 86f, 48f, 86f)
            uploadWorldAndDraw(mountainSnowMesh)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, 275f, 0.4f, 345f)
            Matrix.rotateM(modelMat, 0, 115f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, 56f, 30f, 56f)
            uploadWorldAndDraw(mountainSnowMesh)
            // Smooth circular glowing magma crater discs nestled cleanly inside volcano summits
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwLava)
            GLES20.glUniform3f(wEmissive, 1.0f * lPulse, 0.42f * lPulse, 0.08f * lPulse)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, 165f, 44.8f, 315f)
            Matrix.scaleM(modelMat, 0, 15.6f, 1.8f, 15.6f)
            uploadWorldAndDraw(smoothCylMesh)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, 275f, 27.6f, 345f)
            Matrix.scaleM(modelMat, 0, 10.6f, 1.4f, 10.6f)
            uploadWorldAndDraw(smoothCylMesh)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        }

        // 3. The Shield (Colossal stone wall separating Deadlands from the rest of Battleworld!)
        if (kotlin.math.abs(camZ - BattleworldLayout.SHIELD_Z) < 1800f) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwShield)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform3f(wColor, 0.88f, 0.86f, 0.80f)
            GLES20.glUniform1f(wSpecStr, 0.14f)
            val segs = arrayOf(
                floatArrayOf(-1080f, -584f),
                floatArrayOf(-536f, -24f),
                floatArrayOf(24f, 556f),
                floatArrayOf(604f, 1080f)
            )
            for (seg in segs) {
                val len = seg[1] - seg[0]
                val mid = (seg[0] + seg[1]) * 0.5f
                GLES20.glUniform2f(wUvScale, len * 0.045f, 2.0f)
                drawRoomBox(mid, BattleworldLayout.SHIELD_HEIGHT * 0.5f - 2f, BattleworldLayout.SHIELD_Z, len, BattleworldLayout.SHIELD_HEIGHT, BattleworldLayout.SHIELD_THICK)
            }
            // Watchtowers spaced along The Shield
            for (wx in -960..960 step 160) {
                if (kotlin.math.abs(wx - camX) > 1800f) continue
                GLES20.glUniform2f(wUvScale, 2.0f, 2.6f)
                GLES20.glUniform3f(wColor, 0.82f, 0.80f, 0.74f)
                drawRoomBox(wx.toFloat(), (BattleworldLayout.SHIELD_HEIGHT + 16f) * 0.5f - 2f, BattleworldLayout.SHIELD_Z, 22f, BattleworldLayout.SHIELD_HEIGHT + 16f, 22f)
                GLES20.glUniform3f(wColor, 0.62f, 0.58f, 0.52f)
                drawRoomBox(wx.toFloat(), BattleworldLayout.SHIELD_HEIGHT + 14.5f, BattleworldLayout.SHIELD_Z, 26f, 3.2f, 26f)
            }
        }

        // 4. Bridges across oceans, cosmic rift & neon cyber skyways!
        for (br in BattleworldLayout.bridges) {
            val mx = (br.x1 + br.x2) * 0.5f; val mz = (br.z1 + br.z2) * 0.5f
            if ((mx - camX) * (mx - camX) + (mz - camZ) * (mz - camZ) > 1600f * 1600f) continue
            val vx = br.x2 - br.x1; val vz = br.z2 - br.z1
            val len = kotlin.math.hypot(vx, vz)
            val yaw = atan2(vx, vz) * Math3D.RAD_TO_DEG
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, when (br.style) { 2 -> texBwCyber; 3 -> texBwSymbiote; else -> texBwStone })
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, 1.5f, len * 0.08f)
            when (br.style) {
                1 -> { GLES20.glUniform3f(wColor, 0.86f, 0.24f, 0.22f); GLES20.glUniform3f(wEmissive, 0f, 0f, 0f) }
                2 -> { GLES20.glUniform3f(wColor, 0.34f, 0.86f, 1.0f); GLES20.glUniform3f(wEmissive, 0.14f, 0.38f, 0.56f) }
                3 -> { GLES20.glUniform3f(wColor, 0.38f, 0.24f, 0.54f); GLES20.glUniform3f(wEmissive, 0.10f, 0.04f, 0.16f) }
                else -> { GLES20.glUniform3f(wColor, 0.72f, 0.70f, 0.66f); GLES20.glUniform3f(wEmissive, 0f, 0f, 0f) }
            }
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, mx, br.deckY - 0.6f, mz)
            Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, br.width, 1.2f, len)
            uploadWorldAndDraw(boxMesh)
            if (br.style == 1) {
                GLES20.glUniform3f(wColor, 0.82f, 0.18f, 0.16f)
                for (frac in floatArrayOf(0.24f, 0.76f)) {
                    val tx = br.x1 + vx * frac; val tz = br.z1 + vz * frac
                    drawRoomBox(tx, br.deckY + 18f, tz, 4.2f, 38f, 4.2f)
                }
            }
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 5. All landmark architecture, expanded cities, castles & ruined districts (far aerial visibility!)
        for (lm in BattleworldLayout.landmarks) {
            val dx = lm.x - camX; val dz = lm.z - camZ
            if (dx * dx + dz * dz > 1800f * 1800f) continue
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, (lm.w / 14f).coerceAtLeast(1f), (lm.h / 18f).coerceAtLeast(1f))
            if (lm.ruined || lm.style == 8) {
                // Scorched, shattered battle-scarred skyscraper tilting into rubble!
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwRuins)
                GLES20.glUniform3f(wColor, lm.r, lm.g, lm.b)
                GLES20.glUniform1f(wSpecStr, 0.08f)
                val warmSeed = ((kotlin.math.abs(lm.x.toInt()) + kotlin.math.abs(lm.z.toInt())) % 7) == 0
                if (warmSeed) GLES20.glUniform3f(wEmissive, 0.16f, 0.05f, 0.01f) else GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, lm.x, lm.baseY + lm.h * 0.42f, lm.z)
                Matrix.rotateM(modelMat, 0, lm.tiltX, 1f, 0f, 0f)
                Matrix.rotateM(modelMat, 0, lm.tiltZ, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, lm.w, lm.h, lm.d)
                uploadWorldAndDraw(boxMesh)
                GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
                continue
            }

            when (lm.style) {
                4 -> {
                    // Egyptia great stepped golden pyramids (high-res sandstone + gleaming gold capstone!)
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwSand)
                    GLES20.glUniform3f(wColor, lm.r, lm.g, lm.b)
                    GLES20.glUniform1f(wSpecStr, 0.20f)
                    if (lm.w >= 40f) {
                        val tiers = 7
                        for (ti in 0 until tiers) {
                            val frac = ti.toFloat() / tiers
                            val tw = lm.w * (1f - frac * 0.84f)
                            val th = lm.h / tiers
                            drawRoomBox(lm.x, lm.baseY + (ti + 0.5f) * th, lm.z, tw, th + 0.1f, tw)
                        }
                        GLES20.glUniform1f(wUseTex, 0f)
                        GLES20.glUniform3f(wColor, 1.0f, 0.84f, 0.28f)
                        GLES20.glUniform3f(wEmissive, 0.22f, 0.16f, 0.04f)
                        drawRoomBox(lm.x, lm.baseY + lm.h + 2.2f, lm.z, 6.2f, 4.4f, 6.2f)
                        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
                    } else {
                        drawRoomBox(lm.x, lm.baseY + lm.h * 0.5f, lm.z, lm.w, lm.h, lm.d)
                    }
                }
                1 -> {
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwCyber)
                    GLES20.glUniform3f(wColor, 0.88f, 0.94f, 1.00f)
                    GLES20.glUniform3f(wEmissive, 0.04f, 0.10f, 0.16f)
                    GLES20.glUniform1f(wSpecStr, 0.42f)
                    drawRoomBox(lm.x, lm.baseY + lm.h * 0.5f - 0.3f, lm.z, lm.w, lm.h + 0.6f, lm.d)
                    GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
                }
                2 -> {
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwSpiderWeb)
                    GLES20.glUniform3f(wColor, lm.r, lm.g, lm.b)
                    GLES20.glUniform1f(wSpecStr, 0.20f)
                    drawRoomBox(lm.x, lm.baseY + lm.h * 0.5f - 0.3f, lm.z, lm.w, lm.h + 0.6f, lm.d)
                }
                5 -> {
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwSymbiote)
                    GLES20.glUniform3f(wColor, 0.86f, 0.78f, 0.96f)
                    GLES20.glUniform3f(wEmissive, 0.08f, 0.03f, 0.14f)
                    GLES20.glUniform1f(wSpecStr, 0.26f)
                    drawRoomBox(lm.x, lm.baseY + lm.h * 0.5f - 0.3f, lm.z, lm.w, lm.h + 0.6f, lm.d)
                    GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
                }
                else -> {
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwStone)
                    GLES20.glUniform3f(wColor, lm.r, lm.g, lm.b)
                    GLES20.glUniform1f(wSpecStr, 0.12f)
                    if (lm.roundRoof && (lm.style == 0 || lm.style == 3 || lm.style == 7)) {
                        // Smooth 28-slice round castle turret tower (solid outward normals!)
                        Matrix.setIdentityM(modelMat, 0)
                        Matrix.translateM(modelMat, 0, lm.x, lm.baseY - 0.4f, lm.z)
                        Matrix.scaleM(modelMat, 0, lm.w, lm.h + 0.4f, lm.d)
                        uploadWorldAndDraw(smoothCylMesh)
                    } else {
                        drawRoomBox(lm.x, lm.baseY + lm.h * 0.5f - 0.3f, lm.z, lm.w, lm.h + 0.6f, lm.d)
                    }
                }
            }

            if (lm.hasSpire) {
                // Dark carved stone battlement/cornice collar flush on top of wall to eliminate roof seams!
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwStone)
                GLES20.glUniform1f(wUseTex, 1f)
                GLES20.glUniform2f(wUvScale, 2f, 0.45f)
                GLES20.glUniform3f(wColor, (lm.r * 0.68f).coerceAtLeast(0.18f), (lm.g * 0.68f).coerceAtLeast(0.18f), (lm.b * 0.68f).coerceAtLeast(0.18f))
                if (lm.roundRoof && (lm.style == 0 || lm.style == 3 || lm.style == 7)) {
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, lm.x, lm.baseY + lm.h - 0.9f, lm.z)
                    Matrix.scaleM(modelMat, 0, lm.w * 1.12f, 1.4f, lm.d * 1.12f)
                    uploadWorldAndDraw(smoothCylMesh)
                } else {
                    drawRoomBox(lm.x, lm.baseY + lm.h - 0.3f, lm.z, lm.w * 1.10f, 1.5f, lm.d * 1.10f)
                }

                // Weathered medieval slate shingle roof texture instead of flat solid color!
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwRoofSlate)
                GLES20.glUniform1f(wUseTex, 1f)
                GLES20.glUniform2f(wUvScale, 2.5f, 2.0f)
                when (lm.style) {
                    0 -> GLES20.glUniform3f(wColor, 0.24f, 0.62f, 0.38f) // Doomstadt emerald slate
                    2 -> GLES20.glUniform3f(wColor, 0.88f, 0.20f, 0.22f) // Crimson Spider Spire
                    3 -> GLES20.glUniform3f(wColor, 0.48f, 0.34f, 0.28f) // Medieval shingle
                    5 -> GLES20.glUniform3f(wColor, 0.42f, 0.18f, 0.56f) // Symbiote fang spire
                    7 -> GLES20.glUniform3f(wColor, 0.94f, 0.72f, 0.26f) // Pagoda gold finial
                    else -> GLES20.glUniform3f(wColor, lm.r * 0.90f, lm.g * 0.90f, lm.b * 0.96f)
                }

                if (!lm.roundRoof && (lm.style == 0 || lm.style == 3 || lm.style == 7)) {
                    // Square keeps & halls: pitched gable roof seated directly on the cornice (base y=0!)
                    val roofH = (minOf(lm.w, lm.d) * 0.56f).coerceIn(6f, 22f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, lm.x, lm.baseY + lm.h - 0.25f, lm.z)
                    if (lm.d > lm.w) {
                        Matrix.rotateM(modelMat, 0, 90f, 0f, 1f, 0f)
                        Matrix.scaleM(modelMat, 0, lm.d * 1.04f, roofH, lm.w * 1.04f)
                    } else {
                        Matrix.scaleM(modelMat, 0, lm.w * 1.04f, roofH, lm.d * 1.04f)
                    }
                    uploadWorldAndDraw(gableRoofMesh)
                } else {
                    // Smooth conical tower roofs & spires seated flush into cornice (solid outward normals!)
                    val isModernSpire = lm.style == 1 || lm.style == 2 || lm.style == 5
                    val roofW = if (isModernSpire) lm.w * 0.72f else lm.w * 1.24f
                    val roofD = if (isModernSpire) lm.d * 0.72f else lm.d * 1.24f
                    val roofH = if (isModernSpire) maxOf(14f, minOf(lm.w, lm.d) * 1.45f) else maxOf(11f, minOf(lm.w, lm.d) * 1.12f)
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, lm.x, lm.baseY + lm.h - 0.35f, lm.z)
                    Matrix.scaleM(modelMat, 0, roofW, roofH, roofD)
                    uploadWorldAndDraw(coneMesh)
                    if (lm.style == 0) {
                        GLES20.glUniform1f(wUseTex, 0f)
                        GLES20.glUniform3f(wColor, 0.88f, 0.76f, 0.34f)
                        drawRoomBox(lm.x, lm.baseY + lm.h + roofH + 0.6f, lm.z, 0.9f, 2.2f, 0.9f)
                    }
                }
            }
        }

        // 5b. Scattered sculpted rubble boulders around ruined cities (1:1 solid collision!)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwRuins)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1.5f, 1.2f)
        GLES20.glUniform1f(wSpecStr, 0.06f)
        for (rb in BattleworldLayout.rubblePiles) {
            val dx = rb.x - camX; val dz = rb.z - camZ
            if (dx * dx + dz * dz > 1100f * 1100f) continue
            GLES20.glUniform3f(wColor, rb.r, rb.g, rb.b)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, rb.x, rb.y - rb.sy * 0.35f, rb.z)
            Matrix.rotateM(modelMat, 0, rb.yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, rb.sx * 1.15f, rb.sy * 1.05f, rb.sz * 1.15f)
            uploadWorldAndDraw(rockMesh)
        }

        // 5c. Foothill weathered boulders (exact 1:1 solid collision cylinders!)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1.6f, 1.4f)
        GLES20.glUniform1f(wSpecStr, 0.08f)
        for (bd in BattleworldLayout.boulders) {
            val dx = bd.x - camX; val dz = bd.z - camZ
            if (dx * dx + dz * dz > 980f * 980f) continue
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (bd.desert) texBwMtnDesert else texBwMountain)
            GLES20.glUniform3f(wColor, bd.r, bd.g, bd.b)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, bd.x, bd.y - 0.35f, bd.z)
            Matrix.rotateM(modelMat, 0, bd.yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, bd.sx, bd.sy, bd.sz)
            uploadWorldAndDraw(rockMesh)
        }

        // Doomstadt emerald banners & 4 giant stone guardian statues flanking spawn plaza
        val dDx = 125f - camX; val dDz = -155f - camZ
        if (dDx * dDx + dDz * dDz < 1100f * 1100f) {
            GLES20.glUniform1f(wUseTex, 0f)
            GLES20.glUniform3f(wColor, 0.12f, 0.72f, 0.32f)
            GLES20.glUniform3f(wEmissive, 0.04f, 0.22f, 0.08f)
            drawRoomBox(125f - 10f, 36f, -172f, 4.5f, 26f, 0.8f)
            drawRoomBox(125f + 10f, 36f, -172f, 4.5f, 26f, 0.8f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwStone)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform3f(wColor, 0.56f, 0.58f, 0.56f)
            val statPos = arrayOf(floatArrayOf(101f, -159f), floatArrayOf(149f, -159f), floatArrayOf(87f, -131f), floatArrayOf(163f, -131f))
            for (sp in statPos) {
                drawRoomBox(sp[0], 5.5f, sp[1], 7.5f, 9f, 7.5f)
                drawRoomBox(sp[0], 14.5f, sp[1], 5.4f, 9.5f, 4.4f)
                drawRoomBox(sp[0], 21.5f, sp[1], 3.8f, 4.2f, 3.8f)
            }
        }

        // 6. Weirdworld floating islands & Attilan floating terrace (organic rounded plateau + sculpted rocky spire underside!)
        for (fi in BattleworldLayout.floatingIslands) {
            val dx = fi.cx - camX; val dz = fi.cz - camZ
            if (dx * dx + dz * dz > 2000f * 2000f) continue
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwGrassLush)
            GLES20.glUniform1f(wUseTex, 1f)
            GLES20.glUniform2f(wUvScale, 3f, 3f)
            if (fi.cz > 0f) {
                GLES20.glUniform3f(wColor, 0.62f, 0.42f, 0.88f)
                GLES20.glUniform3f(wEmissive, 0.12f, 0.05f, 0.22f)
            } else {
                GLES20.glUniform3f(wColor, 0.88f, 0.90f, 0.94f)
                GLES20.glUniform3f(wEmissive, 0.05f, 0.07f, 0.10f)
            }
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, fi.cx, fi.y - 1.2f, fi.cz)
            Matrix.scaleM(modelMat, 0, fi.radius * 2f, 2.4f, fi.radius * 2f)
            uploadWorldAndDraw(islandMesh)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwMountain)
            GLES20.glUniform3f(wColor, 0.34f, 0.28f, 0.40f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, fi.cx, fi.y - 1.8f, fi.cz)
            Matrix.rotateM(modelMat, 0, 180f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, fi.radius * 1.85f, fi.depth, fi.radius * 1.85f)
            uploadWorldAndDraw(mountainSnowMesh)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        }

        // 7. Realistic multi-branch trees matching user's olive-green tree references (vast aerial view distance!)
        for (tr in BattleworldLayout.trees) {
            val dx = tr.x - camX; val dz = tr.z - camZ
            val dist2 = dx * dx + dz * dz
            if (dist2 > 1000f * 1000f) continue
            drawBattleworldTree(tr, dist2 < 230f * 230f)
        }

        // 7b. Lush forest undergrowth shrubs (1:1 solid collision!)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwLeafRealistic)
        GLES20.glUniform1f(wUseTex, 2f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.04f)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        for (sh in BattleworldLayout.shrubs) {
            val dx = sh.x - camX; val dz = sh.z - camZ
            if (dx * dx + dz * dz > 520f * 520f) continue
            when (sh.style) {
                1 -> { GLES20.glUniform3f(wColor, 0.78f, 0.74f, 0.48f); GLES20.glUniform3f(wEmissive, 0f, 0f, 0f) }
                2 -> { GLES20.glUniform3f(wColor, 0.88f, 0.48f, 0.96f); GLES20.glUniform3f(wEmissive, 0.14f, 0.04f, 0.22f) }
                3 -> { GLES20.glUniform3f(wColor, 0.80f, 0.92f, 0.94f); GLES20.glUniform3f(wEmissive, 0f, 0f, 0f) }
                else -> { GLES20.glUniform3f(wColor, 0.72f, 0.96f, 0.56f); GLES20.glUniform3f(wEmissive, 0f, 0f, 0f) }
            }
            val sw = 3.2f * sh.scale
            val shH = 2.1f * sh.scale
            for (ang in floatArrayOf(0f, 88f)) {
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, sh.x, sh.y + shH * 0.44f, sh.z)
                Matrix.rotateM(modelMat, 0, sh.yawDeg + ang, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, sw, shH, 1f)
                uploadWorldAndDraw(billMesh)
            }
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 7c. Ambient street lanterns & warm castle braziers (solid post collision!)
        GLES20.glUniform1f(wUseTex, 0f)
        for (lt in BattleworldLayout.lanterns) {
            val dx = lt.x - camX; val dz = lt.z - camZ
            if (dx * dx + dz * dz > 680f * 680f) continue
            // Dark iron lamppost
            GLES20.glUniform3f(wColor, 0.16f, 0.17f, 0.19f)
            GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, lt.x, lt.y + 2.3f, lt.z)
            Matrix.scaleM(modelMat, 0, 0.30f, 4.6f, 0.30f)
            uploadWorldAndDraw(limbMesh)
            // Glowing lantern head
            GLES20.glUniform3f(wColor, lt.r, lt.g, lt.b)
            GLES20.glUniform3f(wEmissive, lt.r * 0.95f, lt.g * 0.95f, lt.b * 0.95f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, lt.x, lt.y + 4.9f, lt.z)
            Matrix.scaleM(modelMat, 0, 0.56f, 0.68f, 0.56f)
            uploadWorldAndDraw(sphereLo)
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 7d. Animated soaring bird flocks gliding across Battleworld skies!
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, 0.18f, 0.20f, 0.24f)
        GLES20.glUniform3f(wEmissive, 0.04f, 0.05f, 0.06f)
        for (fl in BattleworldLayout.birdFlocks) {
            val baseAng = t * fl.speed + fl.seed
            for (bi in 0 until fl.count) {
                val bOff = bi * 0.28f
                val radOff = fl.radius + (bi % 3 - 1) * 7.5f
                val bx = fl.cx + cos(baseAng + bOff) * radOff
                val bz = fl.cz + sin(baseAng + bOff) * radOff
                val by = fl.cy + sin(t * 0.9f + fl.seed + bi) * 3.8f
                val yaw = -(baseAng + bOff) * Math3D.RAD_TO_DEG
                val flap = sin(t * 7.2f + bi * 1.4f + fl.seed) * 0.85f
                // Left wing
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, bx, by + flap * 0.35f, bz)
                Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, flap * 26f, 0f, 0f, 1f)
                Matrix.translateM(modelMat, 0, -1.1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, 2.2f, 0.16f, 0.65f)
                uploadWorldAndDraw(boxMesh)
                // Right wing
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, bx, by + flap * 0.35f, bz)
                Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, -flap * 26f, 0f, 0f, 1f)
                Matrix.translateM(modelMat, 0, 1.1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, 2.2f, 0.16f, 0.65f)
                uploadWorldAndDraw(boxMesh)
            }
        }
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)

        // 8. Valley of Flame Dinosaurs (red T-Rex, brachiosaurs & soaring pterodactyls!)
        for (dn in BattleworldLayout.dinos) {
            val dx = dn.x - camX; val dz = dn.z - camZ
            if (dx * dx + dz * dz > 900f * 900f) continue
            drawBattleworldDino(dn, t)
        }

        // 9. Playable Hero (with full swimming animation inside ocean/rift!) + shadow + active projectiles
        if (engine.pose.shadowY > BattleworldLayout.SEAFLOOR_Y) {
            drawShadow(engine.pose.x, engine.pose.shadowY, engine.pose.z, engine.pose.shadowScale, 0.36f)
        }
        drawPlayableHero(engine.pose, engine.selectedCharacter, engine.selectedSkinIndex)
        drawActiveProjectiles()
    }

    private fun drawBattleworldTree(tr: BattleworldLayout.TreeProp, highDetail: Boolean) {
        val sc = tr.scale
        val yaw = tr.yawDeg
        val baseY = tr.y - 0.1f
        val trunkH = (if (tr.style == 1) 7.4f else if (tr.style == 4) 8.2f else 5.8f) * sc
        val trunkR = (if (tr.style == 1) 0.56f else 0.72f) * sc

        GLES20.glUniform1i(wTex, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wSpecStr, 0.06f)
        GLES20.glUniform1f(wSpecPow, 8f)

        // Gnarled fissured dark bark trunk (limbMesh flipped 180f so wider 0.5 radius sits at the flared roots!)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBark)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 2.2f)
        if (tr.style == 2) {
            GLES20.glUniform3f(wColor, 0.42f, 0.34f, 0.28f)
        } else {
            GLES20.glUniform3f(wColor, 0.72f, 0.64f, 0.56f)
        }
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, tr.x, baseY + trunkH * 0.46f, tr.z)
        Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, 180f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, trunkR, trunkH, trunkR)
        uploadWorldAndDraw(limbMesh)

        if (highDetail && tr.style != 1) {
            // Flared buttress root base matching gnarled Sketchfab tree reference
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, tr.x, baseY + 0.55f * sc, tr.z)
            Matrix.rotateM(modelMat, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, 180f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, trunkR * 1.65f, 1.35f * sc, trunkR * 1.65f)
            uploadWorldAndDraw(limbMesh)

            // Spreading primary limbs including the iconic low sweeping side branch!
            val branchDefs = if (tr.style == 2) {
                arrayOf(
                    floatArrayOf(0f, 52f, 0.58f, 0.64f, 0.44f),
                    floatArrayOf(110f, 44f, 0.52f, 0.68f, 0.40f),
                    floatArrayOf(225f, 56f, 0.60f, 0.58f, 0.38f),
                    floatArrayOf(310f, 32f, 0.46f, 0.78f, 0.34f)
                )
            } else {
                arrayOf(
                    floatArrayOf(18f, 62f, 0.72f, 0.50f, 0.38f),   // Sweeping low side branch!
                    floatArrayOf(128f, 38f, 0.62f, 0.66f, 0.40f),
                    floatArrayOf(232f, 42f, 0.58f, 0.68f, 0.38f),
                    floatArrayOf(305f, 26f, 0.56f, 0.76f, 0.34f),
                    floatArrayOf(72f, 20f, 0.50f, 0.80f, 0.30f)
                )
            }
            for (bd in branchDefs) {
                val bLen = trunkH * bd[2]
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, tr.x, baseY + trunkH * bd[3], tr.z)
                Matrix.rotateM(modelMat, 0, yaw + bd[0], 0f, 1f, 0f)
                Matrix.rotateM(modelMat, 0, bd[1], 1f, 0f, 0f)
                Matrix.translateM(modelMat, 0, 0f, bLen * 0.44f, 0f)
                Matrix.scaleM(modelMat, 0, trunkR * bd[4], bLen, trunkR * bd[4])
                uploadWorldAndDraw(limbMesh)
            }
        }

        // Alpha-cutout serrated leaf-frond cards (uUseTex = 2f discards transparent pixels!)
        if (tr.style == 2) {
            if (highDetail) {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texLeafWithered)
                GLES20.glUniform1f(wUseTex, 2f)
                GLES20.glUniform2f(wUvScale, 1f, 1f)
                GLES20.glUniform3f(wColor, 0.74f, 0.66f, 0.56f)
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, tr.x, baseY + trunkH * 0.92f, tr.z)
                Matrix.rotateM(modelMat, 0, yaw + 25f, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, 4.4f * sc, 3.6f * sc, 1f)
                uploadWorldAndDraw(billMesh)
                GLES20.glEnable(GLES20.GL_CULL_FACE)
            }
            GLES20.glUniform1f(wUseTex, 0f)
            return
        }

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texBwLeafRealistic)
        GLES20.glUniform1f(wUseTex, 2f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        when (tr.style) {
            1 -> GLES20.glUniform3f(wColor, 0.84f, 0.96f, 0.64f) // Warm sunlit Egyptia palm fronds
            3 -> {
                GLES20.glUniform3f(wColor, 0.96f, 0.56f, 1.0f)   // Weirdworld bioluminescent canopy
                GLES20.glUniform3f(wEmissive, 0.24f, 0.08f, 0.34f)
            }
            4 -> GLES20.glUniform3f(wColor, 0.78f, 0.92f, 0.88f) // Frosted alpine pine
            5 -> GLES20.glUniform3f(wColor, 0.68f, 0.94f, 0.60f) // Deep lush jungle
            else -> GLES20.glUniform3f(wColor, 0.96f, 1.0f, 0.86f) // True olive-green Sketchfab foliage!
        }

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        val canopyY = baseY + trunkH * (if (tr.style == 1) 1.02f else 0.98f)
        val cardW = (if (tr.style == 1) 7.4f else if (tr.style == 4) 6.2f else 8.8f) * sc
        val cardH = (if (tr.style == 1) 5.2f else if (tr.style == 4) 9.4f else 8.2f) * sc

        // Core 3 intersecting upright frond cards (always drawn for full silhouette at all distances)
        val coreAngles = floatArrayOf(0f, 58f, 118f)
        for (a in coreAngles) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, tr.x, canopyY + (if (tr.style == 4) 0.4f * sc else 0f), tr.z)
            Matrix.rotateM(modelMat, 0, yaw + a, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, cardW, cardH, 1f)
            uploadWorldAndDraw(billMesh)
        }

        if (highDetail) {
            // Sweeping horizontal-tilted crown cap for lush overhead depth
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, tr.x, canopyY + cardH * 0.16f, tr.z)
            Matrix.rotateM(modelMat, 0, yaw + 32f, 0f, 1f, 0f)
            Matrix.rotateM(modelMat, 0, -64f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, cardW * 0.94f, cardW * 0.88f, 1f)
            uploadWorldAndDraw(billMesh)

            if (tr.style == 4) {
                // Upper frosted pine whorl
                for (a in floatArrayOf(28f, 112f)) {
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, tr.x, canopyY + cardH * 0.34f, tr.z)
                    Matrix.rotateM(modelMat, 0, yaw + a, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, cardW * 0.62f, cardH * 0.64f, 1f)
                    uploadWorldAndDraw(billMesh)
                }
            } else {
                // Low sweeping branch foliage tuft (matches iconic asymmetric right-side bough!)
                val bRad = (yaw + 18f) * (PI / 180.0).toFloat()
                val bx = tr.x + sin(bRad) * cardW * 0.32f
                val bz = tr.z + cos(bRad) * cardW * 0.32f
                for (a in floatArrayOf(24f, 108f)) {
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, bx, canopyY - cardH * 0.18f, bz)
                    Matrix.rotateM(modelMat, 0, yaw + a, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, cardW * 0.68f, cardH * 0.60f, 1f)
                    uploadWorldAndDraw(billMesh)
                }
                // Opposite upper crown tuft
                val ox = tr.x - sin(bRad) * cardW * 0.22f
                val oz = tr.z - cos(bRad) * cardW * 0.22f
                for (a in floatArrayOf(46f, 134f)) {
                    Matrix.setIdentityM(modelMat, 0)
                    Matrix.translateM(modelMat, 0, ox, canopyY + cardH * 0.12f, oz)
                    Matrix.rotateM(modelMat, 0, yaw + a, 0f, 1f, 0f)
                    Matrix.scaleM(modelMat, 0, cardW * 0.64f, cardH * 0.62f, 1f)
                    uploadWorldAndDraw(billMesh)
                }
            }
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        GLES20.glUniform1f(wUseTex, 0f)
    }

    private fun drawBattleworldDino(dn: BattleworldLayout.DinoProp, t: Float) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        when (dn.kind) {
            0 -> {
                // Iconic crimson brick-built T-Rex (Image 3 bottom-left!)
                GLES20.glUniform3f(wColor, 0.78f, 0.18f, 0.16f)
                val breath = sin(t * 2.2f) * 0.25f
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, dn.x, dn.y + 4.8f + breath, dn.z)
                Matrix.rotateM(modelMat, 0, dn.yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, 3.6f, 4.2f, 7.6f)
                uploadWorldAndDraw(boxMesh)
                // Head & jaw
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, dn.x + sin(dn.yawDeg * 0.0174f) * 4.5f, dn.y + 7.4f + breath, dn.z + cos(dn.yawDeg * 0.0174f) * 4.5f)
                Matrix.rotateM(modelMat, 0, dn.yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMat, 0, 2.8f, 2.8f, 4.4f)
                uploadWorldAndDraw(boxMesh)
                // Legs
                GLES20.glUniform3f(wColor, 0.62f, 0.14f, 0.12f)
                drawRoomBox(dn.x - 1.5f, dn.y + 2.0f, dn.z, 1.4f, 4.0f, 2.0f)
                drawRoomBox(dn.x + 1.5f, dn.y + 2.0f, dn.z, 1.4f, 4.0f, 2.0f)
            }
            1 -> {
                // Gentle towering Brachiosaur
                GLES20.glUniform3f(wColor, 0.42f, 0.56f, 0.36f)
                drawRoomBox(dn.x, dn.y + 4.5f, dn.z, 4.2f, 4.2f, 7.8f)
                drawRoomBox(dn.x, dn.y + 10.5f, dn.z + 3.2f, 2.0f, 10.5f, 2.0f)
                drawRoomBox(dn.x, dn.y + 16.0f, dn.z + 4.2f, 2.2f, 1.8f, 3.2f)
                drawRoomBox(dn.x - 1.4f, dn.y + 2.0f, dn.z + 2.2f, 1.3f, 4.2f, 1.3f)
                drawRoomBox(dn.x + 1.4f, dn.y + 2.0f, dn.z + 2.2f, 1.3f, 4.2f, 1.3f)
                drawRoomBox(dn.x - 1.4f, dn.y + 2.0f, dn.z - 2.2f, 1.3f, 4.2f, 1.3f)
                drawRoomBox(dn.x + 1.4f, dn.y + 2.0f, dn.z - 2.2f, 1.3f, 4.2f, 1.3f)
            }
            else -> {
                // Animated soaring Pterodactyl circling Valley of Flame volcano!
                val ang = t * 0.55f + dn.yawDeg * 0.02f
                val px = dn.x + cos(ang) * 28f
                val pz = dn.z + sin(ang) * 28f
                val flap = sin(t * 7.5f + dn.x) * 1.4f
                GLES20.glUniform3f(wColor, 0.58f, 0.36f, 0.24f)
                drawRoomBox(px, dn.y, pz, 1.8f, 1.0f, 4.8f)
                drawRoomBox(px - 4.4f, dn.y + flap * 0.5f, pz, 7.2f, 0.35f, 2.2f)
                drawRoomBox(px + 4.4f, dn.y + flap * 0.5f, pz, 7.2f, 0.35f, 2.2f)
            }
        }
    }

    private fun drawBattleworldEffects() {
        val t = engine.timeSeconds
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        glowShader.use()
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)

        // Glowing violet-cyan cosmic rift between Spider-Island & Symbiote/Limbo Island
        val rPulse = 0.65f + 0.35f * sin(t * 3.8f)
        for (i in 0..7) {
            val rx = -555f + (i - 3.5f) * 28f
            val rz = -40f + (i - 3.5f) * 48f
            if ((rx - engine.camPosX) * (rx - engine.camPosX) + (rz - engine.camPosZ) * (rz - engine.camPosZ) > 1400f * 1400f) continue
            drawBillboard(rx, BattleworldLayout.WATER_Y + 2.5f, rz, 34f, 0.66f, 0.32f, 1.0f, 0.36f * rPulse, 1f)
            drawBillboard(rx, BattleworldLayout.WATER_Y + 12f, rz, 18f, 0.32f, 0.88f, 1.0f, 0.24f * rPulse, 1f)
        }

        // Translucent waterfalls plunging off Weirdworld's floating islands!
        for (fi in BattleworldLayout.floatingIslands) {
            if (!fi.hasWaterfall) continue
            if ((fi.cx - engine.camPosX) * (fi.cx - engine.camPosX) + (fi.cz - engine.camPosZ) * (fi.cz - engine.camPosZ) > 1400f * 1400f) continue
            drawBillboard(fi.cx + fi.radius * 0.6f, fi.y * 0.5f, fi.cz, fi.y * 0.9f, 0.34f, 0.88f, 1.0f, 0.32f, 1f)
        }

        // Warm glowing halos around Doomstadt & castle street lanterns
        val lFlick = 0.88f + 0.12f * sin(t * 6.5f)
        for (lt in BattleworldLayout.lanterns) {
            val dx = lt.x - engine.camPosX; val dz = lt.z - engine.camPosZ
            if (dx * dx + dz * dz > 340f * 340f) continue
            drawBillboard(lt.x, lt.y + 4.9f, lt.z, 5.2f * lFlick, lt.r, lt.g, lt.b, 0.32f, 1f)
        }

        // Valley of Flame volcanic ember glow (additive)
        val vCenters = arrayOf(floatArrayOf(165f, 46f, 315f, 30f), floatArrayOf(275f, 29f, 345f, 20f))
        for (vc in vCenters) {
            val dx = vc[0] - engine.camPosX; val dz = vc[2] - engine.camPosZ
            if (dx * dx + dz * dz > 1700f * 1700f) continue
            drawBillboard(vc[0], vc[1] + 5f + sin(t * 2f) * 3f, vc[2], vc[3], 1.0f, 0.46f, 0.12f, 0.42f, 1f)
        }

        // Standard alpha blending for soft volumetric volcanic smoke plumes & sunlit valley mist wisps
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        for (vc in vCenters) {
            val dx = vc[0] - engine.camPosX; val dz = vc[2] - engine.camPosZ
            if (dx * dx + dz * dz > 1700f * 1700f) continue
            for (si in 0..4) {
                val ph = ((t * 0.18f + si * 0.2f) % 1f)
                val sx = vc[0] + sin(t * 0.7f + si * 1.9f) * (8f + ph * 26f) + ph * 22f
                val sy = vc[1] + 8f + ph * 86f
                val sz = vc[2] + cos(t * 0.5f + si * 2.1f) * (6f + ph * 18f)
                val alpha = (1f - ph) * 0.34f
                drawBillboard(sx, sy, sz, vc[3] * (0.85f + ph * 2.1f), 0.24f, 0.20f, 0.19f, alpha, 1f)
            }
        }
        for (mi in 0..11) {
            val mt = BattleworldLayout.mountains.getOrNull(mi * 3) ?: break
            val dx = mt.x - engine.camPosX; val dz = mt.z - engine.camPosZ
            if (dx * dx + dz * dz > 1650f * 1650f) continue
            val drift = sin(t * 0.14f + mi * 1.7f) * 32f
            drawBillboard(mt.x + drift, mt.baseY + mt.height * 0.22f, mt.z + cos(t * 0.11f + mi) * 20f, mt.radius * 0.96f, 0.88f, 0.94f, 0.99f, 0.14f, 1f)
        }
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)

        // Gentle golden sunlit atmospheric pollen/dust motes floating around the camera!
        if (engine.playerZ <= BattleworldLayout.SHIELD_Z + 18f) {
            for (di in 0..13) {
                val seed = di * 2.37f
                val px = engine.camPosX + sin(seed * 3.1f + t * 0.25f) * 24f
                val py = engine.camPosY + cos(seed * 1.7f + t * 0.38f) * 10f - 1.5f
                val pz = engine.camPosZ + cos(seed * 2.9f + t * 0.22f) * 24f
                drawBillboard(px, py, pz, 0.42f, 1.0f, 0.94f, 0.72f, 0.32f, 1f)
            }
        }

        // Dynamic cyan foam ripple halo right around player while swimming in the ocean!
        if (engine.isSwimming) {
            val rip = 1.6f + (t * 2.2f % 1.8f)
            drawBillboard(engine.playerX, BattleworldLayout.WATER_Y + 0.14f, engine.playerZ, rip * 2.2f, 0.62f, 0.92f, 1.0f, 0.45f, 2f)
        }

        drawHeroPowerEffects()
        drawActiveParticles()
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawCitizensAndBattleFighters() {
        val hasCitizens = engine.citizens.isNotEmpty()
        val hasFighters = engine.battleState == BattleMatchState.FIGHTING && engine.battleFighters.isNotEmpty()
        if (!hasCitizens && !hasFighters) return

        worldShader.use()
        GLES20.glUniform3f(wSunDir, 0.45f, 0.74f, 0.48f)
        GLES20.glUniform3f(wSunColor, 1.0f, 0.96f, 0.90f)
        GLES20.glUniform3f(wRimColor, 0.56f, 0.68f, 0.92f)
        GLES20.glUniform3f(wSkyAmb, 0.42f, 0.46f, 0.56f)
        GLES20.glUniform3f(wGroundAmb, 0.26f, 0.24f, 0.22f)
        GLES20.glUniform3f(wFogColor, 0.36f, 0.40f, 0.50f)
        GLES20.glUniform3f(wCamPos, engine.camPosX, engine.camPosY, engine.camPosZ)
        GLES20.glUniform1f(wFogDens, if (engine.activeZone == GameZone.BATTLEWORLD_SURFACE) 0.00055f else 0.0018f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wAlpha, 1f)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        if (hasFighters) {
            for (i in 0 until engine.battleFighters.size) {
                val bf = engine.battleFighters[i]
                if (bf.defeated) continue
                drawPlayableHero(bf.pose, bf.character, bf.skinIndex)
            }
        }
        if (hasCitizens) {
            val cx = engine.camPosX; val cz = engine.camPosZ
            for (i in 0 until engine.citizens.size) {
                val npc = engine.citizens[i]
                if (npc.defeated) continue
                val dx = npc.x - cx; val dz = npc.z - cz
                if (dx * dx + dz * dz > 145f * 145f) continue
                drawCitizenMinifig(npc)
            }
        }
    }

    private fun drawCitizenMinifig(npc: CitizenNpc) {
        val pose = npc.pose
        val faceTex: Int; val bodyTex: Int; val legTex: Int
        val hipR: Float; val hipG: Float; val hipB: Float
        val armR: Float; val armG: Float; val armB: Float
        val handR: Float; val handG: Float; val handB: Float
        when (npc.kind) {
            CitizenKind.RAGLAN_GUY -> {
                faceTex = texCitGuyFace; bodyTex = texCitGuyBody; legTex = texCitGuyLegs
                hipR = 0.09f; hipG = 0.14f; hipB = 0.28f
                armR = 0.16f; armG = 0.34f; armB = 0.68f // Royal blue raglan sleeves
                handR = 0.92f; handG = 0.77f; handB = 0.63f // Flesh hands
            }
            CitizenKind.YELLOW_CAP_GIRL -> {
                faceTex = texCitGirlFace; bodyTex = texCitGirlBody; legTex = texCitGirlLegs
                hipR = 0.10f; hipG = 0.11f; hipB = 0.13f
                armR = 0.92f; armG = 0.76f; armB = 0.61f // Bare flesh arms
                handR = 0.11f; handG = 0.11f; handB = 0.13f // Black gloves matching photo!
            }
            CitizenKind.POLICE_OFFICER -> {
                faceTex = texCitCopFace; bodyTex = texCitCopBody; legTex = texCitCopLegs
                hipR = 0.08f; hipG = 0.09f; hipB = 0.11f
                armR = 0.38f; armG = 0.61f; armB = 0.87f // Sky-blue police shirt sleeves
                handR = 0.99f; handG = 0.84f; handB = 0.14f // Classic yellow LEGO hands
            }
        }

        val flash = npc.hitFlash * 0.55f
        val hostileGlow = if (npc.hostile) 0.18f else 0f
        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.0f, 1.0f, 1.0f)

        GLES20.glUniform1f(wSpecStr, 0.78f)
        GLES20.glUniform1f(wSpecPow, 42f)
        GLES20.glUniform3f(wEmissive, flash + hostileGlow, flash * 0.45f, flash * 0.25f)

        // 1. Pelvis / hip bar
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, hipR, hipG, hipB)
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 0.72f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.50f, 0.16f, 0.27f)
        uploadWorldAndDraw(boxMesh)
        Matrix.translateM(tempMat, 0, playerMat, 0, 0f, 0.56f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, 0.048f, 0.20f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        // 2. Classic LEGO legs with animated walking cycle
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, legTex)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        for (side in floatArrayOf(-1f, 1f)) {
            val pitch = if (side < 0f) pose.leftLegPitch else pose.rightLegPitch
            Matrix.translateM(tempMat, 0, playerMat, 0, side * 0.148f, 0.62f, 0f)
            Matrix.rotateM(tempMat, 0, pitch, 1f, 0f, 0f)
            System.arraycopy(tempMat, 0, modelMat, 0, 16)
            uploadWorldAndDraw(figLegMesh)
        }

        // 3. Beveled trapezoid torso
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 1.03f, 0f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bodyTex)
        GLES20.glUniform1f(wUseTex, 1f)
        System.arraycopy(torsoMat, 0, modelMat, 0, 16)
        uploadWorldAndDraw(figTorsoMesh)

        // 4. Bent tubular LEGO arms & C-grip hands
        GLES20.glUniform1f(wUseTex, 0f)
        for (side in floatArrayOf(-1f, 1f)) {
            val pitch = if (side < 0f) pose.leftArmPitch else pose.rightArmPitch
            Matrix.translateM(newHeroArmMat, 0, playerMat, 0, side * 0.252f, 1.225f, 0f)
            Matrix.rotateM(newHeroArmMat, 0, side * 10f, 0f, 0f, 1f)
            Matrix.rotateM(newHeroArmMat, 0, pitch, 1f, 0f, 0f)
            GLES20.glUniform3f(wColor, armR, armG, armB)
            System.arraycopy(newHeroArmMat, 0, modelMat, 0, 16)
            uploadWorldAndDraw(if (side < 0f) minifigArmL else minifigArmR)

            GLES20.glUniform3f(wColor, handR, handG, handB)
            Matrix.translateM(tempMat, 0, newHeroArmMat, 0, side * 0.098f, -0.445f, 0.078f)
            Matrix.rotateM(tempMat, 0, -18f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.088f, 0.095f, 0.088f)
            uploadWorldAndDraw(limbMesh)

            Matrix.translateM(tempMat, 0, newHeroArmMat, 0, side * 0.098f, -0.525f, 0.115f)
            Matrix.rotateM(tempMat, 0, -22f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.96f, 0.96f, 0.96f)
            uploadWorldAndDraw(figHandMesh)
        }

        // 5. Cylindrical LEGO head
        Matrix.translateM(newHeroHeadMat, 0, playerMat, 0, 0f, 1.545f + pose.headBobY, 0f)
        Matrix.scaleM(newHeroHeadMat, 0, 1.05f, 1.04f, 1.05f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, faceTex)
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
        uploadWorldAndDraw(figHeadMesh)

        // 6. Hair / cap / braids matching all 3 uploaded citizen photos!
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        when (npc.kind) {
            CitizenKind.RAGLAN_GUY -> {
                GLES20.glUniform3f(wColor, 0.36f, 0.22f, 0.13f) // Warm brown messy hair
                Matrix.translateM(tempMat, 0, newHeroHeadMat, 0, 0f, 0.0f, 0f)
                System.arraycopy(tempMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigWavyHair)
            }
            CitizenKind.YELLOW_CAP_GIRL -> {
                // Backwards yellow baseball cap
                GLES20.glUniform3f(wColor, 0.98f, 0.78f, 0.12f)
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigBackwardCap)
                // Warm chestnut brown twin braided pigtails draping over shoulders
                GLES20.glUniform3f(wColor, 0.56f, 0.28f, 0.11f)
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigBraidsL)
                uploadWorldAndDraw(minifigBraidsR)
            }
            CitizenKind.POLICE_OFFICER -> {
                GLES20.glUniform3f(wColor, 0.54f, 0.42f, 0.26f) // Tan-brown swept hair
                System.arraycopy(newHeroHeadMat, 0, modelMat, 0, 16)
                uploadWorldAndDraw(minifigClassicHair)
            }
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
    }
}

