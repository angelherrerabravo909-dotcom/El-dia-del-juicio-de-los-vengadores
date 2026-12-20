package com.example.game

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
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
 * floating anti-gravity rubble, web strands, particles, and articulated Tobey Maguire Spider-Man.
 */
class GameRenderer(
    private val context: Context,
    private val engine: GameEngine
) : GLSurfaceView.Renderer {

    private lateinit var worldShader: ShaderProgram
    private lateinit var planetShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var glowShader: ShaderProgram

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

    private var sMVP = 0; private var sTime = 0; private var sProx = 0; private var sAPos = 0

    private var gMVP = 0; private var gColor = 0; private var gMode = 0
    private var gAPos = 0; private var gAUv = 0

    // Reusable VBO meshes
    private lateinit var boxMesh: GlMesh
    private lateinit var groundMesh: GlMesh
    private lateinit var billMesh: GlMesh
    private lateinit var sphereHi: GlMesh
    private lateinit var sphereLo: GlMesh
    private lateinit var skyDome: GlMesh
    private lateinit var limbMesh: GlMesh
    private lateinit var hexMesh: GlMesh

    // Textures
    private var texPlanet = 0
    private var texBuildingConcrete = 0
    private var texBuildingGlass = 0
    private var texStreet = 0
    private var texSpiderRed = 0
    private var texSpiderBlue = 0
    private var texSpiderMask = 0
    private var texWolverineBody = 0
    private var texWolverineMask = 0
    private var texDeadpoolBody = 0
    private var texDeadpoolMask = 0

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

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.06f, 0.05f, 0.10f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        worldShader = ShaderProgram(Shaders.WORLD_VERT, Shaders.WORLD_FRAG)
        planetShader = ShaderProgram(Shaders.PLANET_VERT, Shaders.PLANET_FRAG)
        skyShader = ShaderProgram(Shaders.SKY_VERT, Shaders.SKY_FRAG)
        glowShader = ShaderProgram(Shaders.GLOW_VERT, Shaders.GLOW_FRAG)
        cacheUniforms()

        boxMesh = MeshBuilders.buildBox()
        groundMesh = MeshBuilders.buildGroundQuad()
        billMesh = MeshBuilders.buildBillboardQuad()
        sphereHi = MeshBuilders.buildSphere(stacks = 26, slices = 38)
        sphereLo = MeshBuilders.buildSphere(stacks = 12, slices = 16)
        skyDome = MeshBuilders.buildSphere(stacks = 14, slices = 24, invertNormals = true)
        limbMesh = MeshBuilders.buildCylinder(slices = 10, topRadius = 0.5f, bottomRadius = 0.40f)
        hexMesh = MeshBuilders.buildHexPrism()

        texPlanet = ProceduralTextures.loadPlanetTexture(context)
        texBuildingConcrete = ProceduralTextures.createBuildingTexture(0)
        texBuildingGlass = ProceduralTextures.createBuildingTexture(1)
        texStreet = ProceduralTextures.createStreetTexture()
        texSpiderRed = ProceduralTextures.createSpiderSuitRedTexture()
        texSpiderBlue = ProceduralTextures.createSpiderSuitBlueTexture()
        texSpiderMask = ProceduralTextures.createSpiderMaskTexture()
        texWolverineBody = ProceduralTextures.createWolverineBodyTexture()
        texWolverineMask = ProceduralTextures.createWolverineMaskTexture()
        texDeadpoolBody = ProceduralTextures.createDeadpoolBodyTexture()
        texDeadpoolMask = ProceduralTextures.createDeadpoolMaskTexture()

        lastNs = System.nanoTime()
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

        sMVP = skyShader.uni("uMVP"); sTime = skyShader.uni("uTime"); sProx = skyShader.uni("uProximity"); sAPos = skyShader.attr("aPos")

        gMVP = glowShader.uni("uMVP"); gColor = glowShader.uni("uColor"); gMode = glowShader.uni("uMode")
        gAPos = glowShader.attr("aPos"); gAUv = glowShader.attr("aUv")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastNs = now

        engine.update(dt)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        Matrix.perspectiveM(projMat, 0, engine.camFov, aspect, 0.5f, 650f)
        Matrix.setLookAtM(
            viewMat, 0,
            engine.camPosX, engine.camPosY, engine.camPosZ,
            engine.camTargetX, engine.camTargetY, engine.camTargetZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        drawSkyDome()
        drawCollidingPlanet()
        drawWorldLit()
        drawTransparentEffects()
    }

    private fun drawSkyDome() {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        skyShader.use()
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, engine.camPosX, engine.camPosY, engine.camPosZ)
        Matrix.scaleM(modelMat, 0, 420f, 420f, 420f)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(sMVP, 1, false, mvpMat, 0)
        GLES20.glUniform1f(sTime, engine.timeSeconds)
        GLES20.glUniform1f(sProx, engine.incursionProgress)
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

        // 1. Soft atmospheric incursion bloom halo behind the planet
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        glowShader.use()
        drawBillboard(planetX, planetY, planetZ, radius * 2.95f, 0.08f, 0.92f, 0.58f, 0.28f + prox * 0.14f, 1f)
        drawBillboard(planetX, planetY, planetZ, radius * 2.36f, 0.96f, 0.72f, 0.22f, 0.24f + prox * 0.12f, 2f)
        GLES20.glDisable(GLES20.GL_BLEND)

        // 2. Textured rotating 3D colliding Earth sphere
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

        // 3. Incursion energy ring around the colliding horizon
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

        // 7. Sequential Boss Enemies (1: Wolverine, 2: Deadpool)
        if (engine.phase == GamePhase.MENU) {
            drawBoss(engine.wolverine)
        } else {
            engine.activeBoss()?.let { drawBoss(it) }
        }

        // 7b. Magneto floating statically near the colliding planet + Hexagonal Bomb + drifting iron debris!
        drawMagnetoAndBomb()

        // 8. Articulated Tobey Maguire-inspired Spider-Man!
        drawSpiderMan(engine.pose)

        // 9. Active Web-Shot Bolts
        GLES20.glUniform1f(wUseTex, 0f)
        for (p in engine.projectiles) {
            if (!p.active) continue
            GLES20.glUniform3f(wColor, 0.96f, 0.98f, 1.0f)
            GLES20.glUniform3f(wEmissive, 0.65f, 0.72f, 0.82f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMat, 0, 0.30f, 0.30f, 0.30f)
            uploadWorldAndDraw(sphereLo)
        }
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

        // 2. Magneto hovering statically looking toward the city & Spider-Man
        val hoverBob = sin(engine.timeSeconds * 1.35f) * 0.35f
        val yawToPlayer = atan2(engine.playerX - mx, engine.playerZ - mz) * Math3D.RAD_TO_DEG
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform1f(wSpecStr, 0.65f)
        GLES20.glUniform1f(wSpecPow, 40f)
        GLES20.glUniform3f(wEmissive, 0.16f, 0.02f, 0.22f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, mx, my + hoverBob, mz)
        Matrix.rotateM(playerMat, 0, yawToPlayer, 0f, 1f, 0f)
        Matrix.scaleM(playerMat, 0, 1.35f, 1.35f, 1.35f) // heroic imposing silhouette from afar!

        // Royal crimson armor torso
        GLES20.glUniform3f(wColor, 0.64f, 0.09f, 0.14f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.30f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.50f, 0.60f, 0.30f)
        uploadWorldAndDraw(boxMesh)

        // Deep purple waist & boots
        GLES20.glUniform3f(wColor, 0.32f, 0.09f, 0.42f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, -0.06f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.40f, 0.24f, 0.26f)
        uploadWorldAndDraw(boxMesh)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.14f, -0.46f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.16f, 0.72f, 0.16f)
            uploadWorldAndDraw(limbMesh)
        }

        // Majestic billowing purple cape
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.06f, -0.26f)
        Matrix.rotateM(torsoMat, 0, 14f + sin(engine.timeSeconds * 1.8f) * 5f, 1f, 0f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.96f, 1.38f, 0.08f)
        uploadWorldAndDraw(boxMesh)

        // Outstretched magnetic arms
        GLES20.glUniform3f(wColor, 0.64f, 0.09f, 0.14f)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.42f, 0.42f, 0.18f)
            Matrix.rotateM(torsoMat, 0, s * -58f, 0f, 0f, 1f)
            Matrix.rotateM(torsoMat, 0, -48f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.14f, 0.56f, 0.14f)
            uploadWorldAndDraw(limbMesh)
        }

        // Iconic crimson-purple Magneto helmet
        GLES20.glUniform3f(wColor, 0.58f, 0.08f, 0.18f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.80f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.24f, 0.26f, 0.25f)
        uploadWorldAndDraw(sphereLo)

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
     * Renders Wolverine (yellow/navy suit, black tiger stripes, winged mask fins, 3 gleaming adamantium claws/hand)
     * or Deadpool (crimson/black tactical suit, teardrop eyes, crossed twin katana sheaths & drawn blades).
     */
    private fun drawBoss(boss: BossFighter) {
        val isWolv = boss.kind == BossKind.WOLVERINE
        val flash = boss.hitFlash
        val tele = if (boss.telegraphTimer > 0f) 0.45f else 0f
        val stunned = if (boss.stunTimer > 0f) 0.28f else 0f

        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, if (isWolv) 0.55f else 0.48f)
        GLES20.glUniform1f(wSpecPow, 32f)
        GLES20.glUniform3f(
            wEmissive,
            flash * 0.95f + tele * 1.0f + stunned * 0.65f,
            flash * 0.25f + tele * 0.45f + stunned * 0.72f,
            flash * 0.12f + stunned * 0.82f
        )

        val scaleH = if (isWolv) 1.02f else 1.08f
        val widthMult = if (isWolv) 1.18f else 1.02f
        val bodyTex = if (isWolv) texWolverineBody else texDeadpoolBody
        val maskTex = if (isWolv) texWolverineMask else texDeadpoolMask

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, boss.x, boss.y + 1.05f * scaleH, boss.z)
        Matrix.rotateM(playerMat, 0, boss.yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(playerMat, 0, boss.bodyPitchDeg, 1f, 0f, 0f)

        // Waist / hips
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bodyTex)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, -0.04f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.40f * widthMult, 0.25f, 0.26f)
        uploadWorldAndDraw(boxMesh)

        // Muscular Torso
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.34f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.52f * widthMult, 0.58f, 0.31f)
        uploadWorldAndDraw(boxMesh)

        // Head / Mask
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, maskTex)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.80f, 0.02f)
        Matrix.rotateM(torsoMat, 0, 180f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.22f, 0.24f, 0.23f)
        uploadWorldAndDraw(sphereLo)

        // Iconic character silhouette accessories!
        GLES20.glUniform1f(wUseTex, 0f)
        if (isWolv) {
            // Wolverine flared black cowl fin wings
            GLES20.glUniform3f(wColor, 0.09f, 0.11f, 0.15f)
            for (s in floatArrayOf(-1f, 1f)) {
                Matrix.translateM(torsoMat, 0, playerMat, 0, s * 0.20f, 0.90f, -0.01f)
                Matrix.rotateM(torsoMat, 0, s * -38f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.08f, 0.32f, 0.14f)
                uploadWorldAndDraw(boxMesh)
            }
        } else {
            // Deadpool iconic crossed twin katana sheaths on his back!
            GLES20.glUniform3f(wColor, 0.14f, 0.14f, 0.16f)
            for (s in floatArrayOf(-1f, 1f)) {
                Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.38f, -0.20f)
                Matrix.rotateM(torsoMat, 0, s * 36f, 0f, 0f, 1f)
                Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.07f, 1.15f, 0.06f)
                uploadWorldAndDraw(boxMesh)
            }
            // Gold pommels
            GLES20.glUniform3f(wColor, 0.88f, 0.72f, 0.22f)
            for (s in floatArrayOf(-1f, 1f)) {
                Matrix.translateM(torsoMat, 0, playerMat, 0, s * -0.32f, 0.88f, -0.20f)
                Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.09f, 0.14f, 0.09f)
                uploadWorldAndDraw(boxMesh)
            }
        }

        // Boss Arms + Weapons (Adamantium Claws OR Drawn Katana Blades!)
        val upperR = if (isWolv) 0.11f else 0.12f
        val upperG = if (isWolv) 0.24f else 0.12f
        val upperB = if (isWolv) 0.50f else 0.14f
        val lowerR = if (isWolv) 0.11f else 0.74f
        val lowerG = if (isWolv) 0.24f else 0.10f
        val lowerB = if (isWolv) 0.50f else 0.12f
        drawBossLimb(playerMat, -0.34f * widthMult, 0.53f, 0f, boss.leftArmPitch, boss.leftArmRoll, 0.15f, 0.34f, 0.13f, 0.32f, -24f, upperR, upperG, upperB, lowerR, lowerG, lowerB, isWolv, isArm = true)
        drawBossLimb(playerMat,  0.34f * widthMult, 0.53f, 0f, boss.rightArmPitch, boss.rightArmRoll, 0.15f, 0.34f, 0.13f, 0.32f, -24f, upperR, upperG, upperB, lowerR, lowerG, lowerB, isWolv, isArm = true)

        // Boss Legs
        val legUpperR = if (isWolv) 0.94f else 0.74f
        val legUpperG = if (isWolv) 0.75f else 0.10f
        val legUpperB = if (isWolv) 0.10f else 0.12f
        drawBossLimb(playerMat, -0.14f * widthMult, -0.12f, 0f, boss.leftLegPitch, -4f, 0.18f, 0.46f, 0.15f, 0.46f, boss.leftKneePitch, legUpperR, legUpperG, legUpperB, 0.12f, 0.22f, 0.46f, isWolv, isArm = false)
        drawBossLimb(playerMat,  0.14f * widthMult, -0.12f, 0f, boss.rightLegPitch,  4f, 0.18f, 0.46f, 0.15f, 0.46f, boss.rightKneePitch, legUpperR, legUpperG, legUpperB, 0.12f, 0.22f, 0.46f, isWolv, isArm = false)
    }

    private fun drawBossLimb(
        root: FloatArray,
        ox: Float, oy: Float, oz: Float,
        pitchDeg: Float, rollDeg: Float,
        upperRad: Float, upperLen: Float,
        lowerRad: Float, lowerLen: Float,
        kneeBendDeg: Float,
        uR: Float, uG: Float, uB: Float,
        lR: Float, lG: Float, lB: Float,
        isWolv: Boolean,
        isArm: Boolean
    ) {
        GLES20.glUniform1f(wUseTex, 0f)
        GLES20.glUniform3f(wColor, uR, uG, uB)
        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, oz)
        Matrix.rotateM(torsoMat, 0, rollDeg, 0f, 0f, 1f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)

        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -upperLen * 0.5f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, upperRad, upperLen, upperRad)
        uploadWorldAndDraw(limbMesh)

        GLES20.glUniform3f(wColor, lR, lG, lB)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -upperLen, 0f)
        Matrix.rotateM(tempMat, 0, kneeBendDeg, 1f, 0f, 0f)
        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -lowerLen * 0.5f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, lowerRad, lowerLen, lowerRad)
        uploadWorldAndDraw(limbMesh)

        if (isArm) {
            if (isWolv) {
                // 3 Gleaming Adamantium Claws projecting straight off the knuckles!
                GLES20.glUniform3f(wColor, 0.88f, 0.93f, 0.98f)
                GLES20.glUniform1f(wSpecStr, 0.95f)
                GLES20.glUniform1f(wSpecPow, 64f)
                for (cOff in floatArrayOf(-0.048f, 0f, 0.048f)) {
                    Matrix.translateM(tempMat, 0, torsoMat, 0, cOff, -lowerLen * 0.92f, 0.05f)
                    Matrix.scaleM(modelMat, 0, tempMat, 0, 0.022f, 0.48f, 0.04f)
                    uploadWorldAndDraw(boxMesh)
                }
            } else {
                // Drawn Deadpool steel katana blade!
                GLES20.glUniform3f(wColor, 0.85f, 0.90f, 0.95f)
                Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -lowerLen * 0.72f, 0.36f)
                Matrix.rotateM(tempMat, 0, 75f, 1f, 0f, 0f)
                Matrix.scaleM(modelMat, 0, tempMat, 0, 0.03f, 0.95f, 0.055f)
                uploadWorldAndDraw(boxMesh)
            }
        }
    }

    /**
     * Hierarchical Tobey Maguire classic suit Spider-Man renderer:
     * Crimson raised-silver-webbing chest/back/mask + midnight navy waist/side panels + sharp white lenses.
     */
    private fun drawSpiderMan(pose: PlayerRenderPose) {
        val flash = pose.hitFlash
        GLES20.glUniform1f(wUseTex, 1f)
        GLES20.glUniform2f(wUvScale, 1f, 1f)
        GLES20.glUniform1f(wSpecStr, 0.72f)
        GLES20.glUniform1f(wSpecPow, 36f)
        GLES20.glUniform3f(wEmissive, flash * 0.9f, flash * 0.12f, flash * 0.12f)

        Matrix.setIdentityM(playerMat, 0)
        Matrix.translateM(playerMat, 0, pose.x, pose.y + 1.02f, pose.z)
        Matrix.rotateM(playerMat, 0, pose.yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(playerMat, 0, pose.bodyRollDeg, 0f, 0f, 1f)
        Matrix.rotateM(playerMat, 0, pose.bodyPitchDeg, 1f, 0f, 0f)

        // Hips / Waist
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderBlue)
        GLES20.glUniform3f(wColor, 1f, 1f, 1f)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, -0.04f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.38f, 0.24f, 0.24f)
        uploadWorldAndDraw(boxMesh)

        // Broad Athletic Torso
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderRed)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.32f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.48f, 0.56f, 0.28f)
        uploadWorldAndDraw(boxMesh)

        // Navy side ribs
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderBlue)
        for (s in floatArrayOf(-1f, 1f)) {
            Matrix.translateM(tempMat, 0, playerMat, 0, s * 0.22f, 0.24f, 0f)
            Matrix.scaleM(modelMat, 0, tempMat, 0, 0.09f, 0.46f, 0.24f)
            uploadWorldAndDraw(boxMesh)
        }

        // Head / Mask facing forward (+Z)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderMask)
        Matrix.translateM(torsoMat, 0, playerMat, 0, 0f, 0.78f, 0.02f)
        Matrix.rotateM(torsoMat, 0, pose.headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(torsoMat, 0, pose.headPitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(torsoMat, 0, 180f, 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, 0.20f, 0.23f, 0.22f)
        uploadWorldAndDraw(sphereLo)

        drawLimb(playerMat, -0.32f, 0.52f, 0f, pose.leftArmPitch, pose.leftArmRoll, 0.13f, 0.32f, 0.11f, 0.30f, -22f, isArm = true)
        drawLimb(playerMat,  0.32f, 0.52f, 0f, pose.rightArmPitch, pose.rightArmRoll, 0.13f, 0.32f, 0.11f, 0.30f, -22f, isArm = true)

        drawLimb(playerMat, -0.13f, -0.12f, 0f, pose.leftLegPitch, -4f, 0.16f, 0.46f, 0.14f, 0.46f, pose.leftKneePitch, isArm = false)
        drawLimb(playerMat,  0.13f, -0.12f, 0f, pose.rightLegPitch,  4f, 0.16f, 0.46f, 0.14f, 0.46f, pose.rightKneePitch, isArm = false)
    }

    private fun drawLimb(
        root: FloatArray,
        ox: Float, oy: Float, oz: Float,
        pitchDeg: Float, rollDeg: Float,
        upperRad: Float, upperLen: Float,
        lowerRad: Float, lowerLen: Float,
        kneeBendDeg: Float,
        isArm: Boolean
    ) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderBlue)
        Matrix.translateM(torsoMat, 0, root, 0, ox, oy, oz)
        Matrix.rotateM(torsoMat, 0, rollDeg, 0f, 0f, 1f)
        Matrix.rotateM(torsoMat, 0, pitchDeg, 1f, 0f, 0f)

        if (isArm) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderRed)
            Matrix.scaleM(modelMat, 0, torsoMat, 0, upperRad * 0.95f, upperRad * 0.95f, upperRad * 0.95f)
            uploadWorldAndDraw(sphereLo)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderBlue)
        }

        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -upperLen * 0.5f, 0f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, upperRad, upperLen, upperRad)
        uploadWorldAndDraw(limbMesh)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texSpiderRed)
        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -upperLen, 0f)
        Matrix.rotateM(tempMat, 0, kneeBendDeg, 1f, 0f, 0f)
        Matrix.translateM(torsoMat, 0, tempMat, 0, 0f, -lowerLen * 0.5f, 0f)
        Matrix.scaleM(modelMat, 0, torsoMat, 0, lowerRad, lowerLen, lowerRad)
        uploadWorldAndDraw(limbMesh)

        Matrix.translateM(tempMat, 0, torsoMat, 0, 0f, -lowerLen * 0.52f, if (isArm) 0f else 0.05f)
        Matrix.scaleM(modelMat, 0, tempMat, 0, lowerRad * 0.85f, lowerRad * (if (isArm) 0.9f else 0.55f), lowerRad * (if (isArm) 0.85f else 1.45f))
        uploadWorldAndDraw(boxMesh)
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
                engine.pose.x, engine.pose.y + 1.9f, engine.pose.z,
                engine.pose.swingAnchorX, engine.pose.swingAnchorY, engine.pose.swingAnchorZ,
                0.085f, 0.96f, 0.98f, 1.0f, 0.94f
            )
            drawBillboard(engine.pose.swingAnchorX, engine.pose.swingAnchorY, engine.pose.swingAnchorZ, 1.4f, 0.9f, 0.96f, 1f, 0.65f, 1f)
        } else if (engine.pose.zipWebActive) {
            drawWebLine(
                engine.pose.x, engine.pose.y + 1.5f, engine.pose.z,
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

        // 4. Particles (sparks, dust, punches, embers)
        val maxP = engine.quality.maxParticles
        for (i in 0 until maxP) {
            val pt = engine.particles[i]
            if (!pt.active) continue
            val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawBillboard(pt.x, pt.y, pt.z, pt.size * (0.6f + a * 0.8f), pt.r, pt.g, pt.b, a * 0.9f, 1f)
        }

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
}
