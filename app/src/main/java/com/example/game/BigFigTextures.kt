package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-resolution procedural LEGO Marvel Super Heroes BigFig textures
 * matching the uploaded Thanos, Venom, Hulk, Red Hulk, and Hulk Maestro figures
 * plus upgraded authentic LEGO BigFig designs for La Mole (Thing) and Bestia (Beast).
 */
object BigFigTextures {

    private fun bmpPaint(smooth: Boolean = true): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = smooth
    }

    private fun createTex(size: Int = 256, repeat: Boolean = false, draw: (Canvas, Float) -> Unit): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        draw(c, size.toFloat())
        return ProceduralTextures.loadTexture(bmp, repeat = repeat)
    }

    // -------------------------------------------------------------------------
    // THANOS — Gold/Navy Armor, Striped Helmet, Purple Chin Lines, Yellow Eyes
    // -------------------------------------------------------------------------
    fun createThanosFaceTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        // Base purple Titan skin
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(122, 62, 166), Color.rgb(88, 42, 128), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        // Subtle gold cheek framing from helmet
        p.color = Color.rgb(218, 174, 46)
        c.drawRect(0f, 0f, s * 0.14f, s, p)
        c.drawRect(s * 0.86f, 0f, s, s, p)
        c.drawRect(0f, 0f, s, s * 0.16f, p)
        p.color = Color.rgb(38, 46, 74)
        c.drawRect(s * 0.14f, 0f, s * 0.18f, s, p)
        c.drawRect(s * 0.82f, 0f, s * 0.86f, s, p)

        // Vertical Thanos chin grooves
        p.color = Color.rgb(54, 22, 82)
        p.strokeWidth = s * 0.018f
        p.strokeCap = Paint.Cap.ROUND
        for (i in -3..3) {
            val gx = s * 0.5f + i * s * 0.052f
            c.drawLine(gx, s * 0.72f, gx * 0.99f + s * 0.005f, s * 0.95f, p)
        }

        // Angry furrowed purple brow
        p.style = Paint.Style.FILL
        p.color = Color.rgb(74, 30, 108)
        val brow = Path().apply {
            moveTo(s * 0.20f, s * 0.26f)
            lineTo(s * 0.50f, s * 0.42f)
            lineTo(s * 0.80f, s * 0.26f)
            lineTo(s * 0.76f, s * 0.36f)
            lineTo(s * 0.50f, s * 0.48f)
            lineTo(s * 0.24f, s * 0.36f)
            close()
        }
        c.drawPath(brow, p)

        // Glowing fierce yellow eyes with dark sockets
        p.color = Color.rgb(30, 12, 42)
        c.drawOval(RectF(s * 0.24f, s * 0.36f, s * 0.45f, s * 0.49f), p)
        c.drawOval(RectF(s * 0.55f, s * 0.36f, s * 0.76f, s * 0.49f), p)
        p.color = Color.rgb(255, 222, 54)
        c.drawOval(RectF(s * 0.28f, s * 0.39f, s * 0.43f, s * 0.47f), p)
        c.drawOval(RectF(s * 0.57f, s * 0.39f, s * 0.72f, s * 0.47f), p)

        // Fierce grimacing white clenched teeth
        val mouthRect = RectF(s * 0.29f, s * 0.56f, s * 0.71f, s * 0.72f)
        p.color = Color.rgb(38, 18, 52)
        c.drawRoundRect(mouthRect, s * 0.05f, s * 0.05f, p)
        p.color = Color.rgb(245, 244, 248)
        c.drawRoundRect(RectF(s * 0.32f, s * 0.58f, s * 0.68f, s * 0.695f), s * 0.03f, s * 0.03f, p)
        p.color = Color.rgb(65, 55, 75)
        p.strokeWidth = s * 0.012f
        c.drawLine(s * 0.32f, s * 0.638f, s * 0.68f, s * 0.638f, p)
        for (i in 1..4) {
            val tx = s * 0.32f + i * (s * 0.36f / 5f)
            c.drawLine(tx, s * 0.58f, tx, s * 0.695f, p)
        }
    }

    fun createThanosArmorTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        // Metallic dark navy undersuit base
        p.color = Color.rgb(35, 44, 68)
        c.drawRect(0f, 0f, s, s, p)

        // Bright brushed gold chest armor plates
        p.shader = LinearGradient(0f, 0f, s, s, Color.rgb(236, 198, 66), Color.rgb(176, 134, 24), Shader.TileMode.CLAMP)
        val chestV = Path().apply {
            moveTo(0f, 0f); lineTo(s, 0f); lineTo(s, s * 0.44f)
            lineTo(s * 0.80f, s * 0.60f); lineTo(s * 0.72f, s)
            lineTo(s * 0.28f, s); lineTo(s * 0.20f, s * 0.60f); lineTo(0f, s * 0.44f)
            close()
        }
        c.drawPath(chestV, p)
        p.shader = null

        // Dark navy armor recesses across chest & ribs
        p.color = Color.rgb(34, 42, 66)
        val leftRib = Path().apply {
            moveTo(s * 0.08f, s * 0.30f); lineTo(s * 0.40f, s * 0.46f)
            lineTo(s * 0.34f, s * 0.56f); lineTo(s * 0.12f, s * 0.46f); close()
        }
        val rightRib = Path().apply {
            moveTo(s * 0.92f, s * 0.30f); lineTo(s * 0.60f, s * 0.46f)
            lineTo(s * 0.66f, s * 0.56f); lineTo(s * 0.88f, s * 0.46f); close()
        }
        c.drawPath(leftRib, p)
        c.drawPath(rightRib, p)

        // Gold chevron center lines & ab segments
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.022f
        p.color = Color.rgb(122, 88, 18)
        c.drawLine(s * 0.10f, s * 0.12f, s * 0.50f, s * 0.36f, p)
        c.drawLine(s * 0.90f, s * 0.12f, s * 0.50f, s * 0.36f, p)
        for (i in 0..3) {
            val y = s * (0.58f + i * 0.105f)
            c.drawLine(s * 0.32f, y, s * 0.68f, y, p)
        }
        // Bright gold center highlight
        p.strokeWidth = s * 0.015f
        p.color = Color.rgb(255, 232, 118)
        c.drawLine(s * 0.50f, s * 0.36f, s * 0.50f, s * 0.96f, p)
        // Neck navy collar triangle
        p.style = Paint.Style.FILL
        p.color = Color.rgb(34, 42, 66)
        c.drawPath(Path().apply {
            moveTo(s * 0.34f, 0f); lineTo(s * 0.66f, 0f); lineTo(s * 0.50f, s * 0.22f); close()
        }, p)
    }

    fun createThanosShortsTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.color = Color.rgb(35, 44, 68)
        c.drawRect(0f, 0f, s, s, p)
        // Gold armored hip plates
        p.color = Color.rgb(218, 174, 46)
        c.drawRect(0f, 0f, s, s * 0.20f, p)
        c.drawRect(0f, s * 0.24f, s * 0.28f, s, p)
        c.drawRect(s * 0.72f, s * 0.24f, s, s, p)
        // Center tasset gold outline
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.025f
        p.color = Color.rgb(235, 198, 72)
        c.drawRect(s * 0.32f, s * 0.24f, s * 0.68f, s * 0.94f, p)
        c.drawLine(s * 0.44f, s * 0.24f, s * 0.44f, s * 0.94f, p)
        c.drawLine(s * 0.56f, s * 0.24f, s * 0.56f, s * 0.94f, p)
    }

    // -------------------------------------------------------------------------
    // HULK — Olive Green BigFig, Purple Shorts w/ Red Stripes & Avengers "A"
    // -------------------------------------------------------------------------
    fun createHulkFaceTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(138, 158, 66), Color.rgb(112, 132, 48), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        // Subtle brow shadow
        p.color = Color.rgb(86, 102, 34)
        c.drawRect(s * 0.14f, s * 0.18f, s * 0.86f, s * 0.32f, p)

        // Fierce black scowling brows
        p.color = Color.rgb(22, 24, 18)
        p.strokeWidth = s * 0.044f
        p.strokeCap = Paint.Cap.ROUND
        c.drawLine(s * 0.24f, s * 0.30f, s * 0.46f, s * 0.38f, p)
        c.drawLine(s * 0.76f, s * 0.30f, s * 0.54f, s * 0.38f, p)

        // Round black eyes with sharp white highlight dot
        p.style = Paint.Style.FILL
        c.drawCircle(s * 0.36f, s * 0.44f, s * 0.068f, p)
        c.drawCircle(s * 0.64f, s * 0.44f, s * 0.068f, p)
        p.color = Color.WHITE
        c.drawCircle(s * 0.38f, s * 0.42f, s * 0.025f, p)
        c.drawCircle(s * 0.66f, s * 0.42f, s * 0.025f, p)

        // Angry crease between eyes + cheek lines
        p.color = Color.rgb(52, 64, 20)
        p.strokeWidth = s * 0.018f
        c.drawLine(s * 0.48f, s * 0.29f, s * 0.52f, s * 0.36f, p)
        c.drawLine(s * 0.22f, s * 0.52f, s * 0.18f, s * 0.66f, p)
        c.drawLine(s * 0.78f, s * 0.52f, s * 0.82f, s * 0.66f, p)

        // Wide clenched white teeth grin
        p.color = Color.rgb(26, 26, 24)
        c.drawRoundRect(RectF(s * 0.26f, s * 0.60f, s * 0.74f, s * 0.78f), s * 0.05f, s * 0.05f, p)
        p.color = Color.WHITE
        c.drawRoundRect(RectF(s * 0.285f, s * 0.625f, s * 0.715f, s * 0.755f), s * 0.03f, s * 0.03f, p)
        p.color = Color.rgb(42, 42, 40)
        p.strokeWidth = s * 0.014f
        c.drawLine(s * 0.285f, s * 0.69f, s * 0.715f, s * 0.69f, p)
        for (i in 1..5) {
            val tx = s * 0.285f + i * (s * 0.43f / 6f)
            c.drawLine(tx, s * 0.625f, tx, s * 0.755f, p)
        }
    }

    fun createHulkChestTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(138, 158, 66), Color.rgb(112, 132, 48), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null
        drawBigFigMuscleLines(c, s, Color.rgb(72, 88, 28), Color.rgb(162, 182, 86))
    }

    fun createHulkShortsTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        // Vivid purple Avengers Hulk shorts
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(98, 52, 156), Color.rgb(72, 34, 124), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        // Red & black tech stripes along both sides (matching reference photo!)
        p.color = Color.rgb(206, 44, 34)
        val lStripe = Path().apply {
            moveTo(s * 0.14f, 0f); lineTo(s * 0.24f, 0f); lineTo(s * 0.18f, s); lineTo(s * 0.08f, s); close()
        }
        val rStripe = Path().apply {
            moveTo(s * 0.86f, 0f); lineTo(s * 0.76f, 0f); lineTo(s * 0.82f, s); lineTo(s * 0.92f, s); close()
        }
        c.drawPath(lStripe, p)
        c.drawPath(rStripe, p)

        p.style = Paint.Style.STROKE
        p.color = Color.rgb(22, 18, 28)
        p.strokeWidth = s * 0.024f
        c.drawPath(lStripe, p)
        c.drawPath(rStripe, p)
        c.drawLine(s * 0.29f, 0f, s * 0.22f, s, p)
        c.drawLine(s * 0.71f, 0f, s * 0.78f, s, p)

        // Small Avengers "A" circle logo on right thigh
        p.color = Color.rgb(24, 16, 28)
        p.strokeWidth = s * 0.022f
        c.drawCircle(s * 0.16f, s * 0.44f, s * 0.075f, p)
        p.color = Color.rgb(222, 46, 36)
        p.strokeWidth = s * 0.018f
        c.drawLine(s * 0.125f, s * 0.50f, s * 0.165f, s * 0.37f, p)
        c.drawLine(s * 0.165f, s * 0.37f, s * 0.205f, s * 0.50f, p)
        c.drawLine(s * 0.135f, s * 0.46f, s * 0.195f, s * 0.46f, p)
    }

    // -------------------------------------------------------------------------
    // RED HULK — Crimson BigFig, Glowing Yellow Eyes, Matte Black Shorts
    // -------------------------------------------------------------------------
    fun createRedHulkFaceTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(226, 34, 24), Color.rgb(174, 18, 16), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        p.color = Color.rgb(138, 10, 12)
        c.drawRect(s * 0.14f, s * 0.18f, s * 0.86f, s * 0.32f, p)

        // Fierce black scowling brows
        p.color = Color.rgb(22, 12, 12)
        p.strokeWidth = s * 0.048f
        p.strokeCap = Paint.Cap.ROUND
        c.drawLine(s * 0.24f, s * 0.30f, s * 0.46f, s * 0.38f, p)
        c.drawLine(s * 0.76f, s * 0.30f, s * 0.54f, s * 0.38f, p)

        // Glowing bright yellow eyes inside black rims!
        p.style = Paint.Style.FILL
        c.drawOval(RectF(s * 0.26f, s * 0.37f, s * 0.46f, s * 0.50f), p)
        c.drawOval(RectF(s * 0.54f, s * 0.37f, s * 0.74f, s * 0.50f), p)
        p.color = Color.rgb(255, 232, 36)
        c.drawOval(RectF(s * 0.295f, s * 0.40f, s * 0.425f, s * 0.475f), p)
        c.drawOval(RectF(s * 0.575f, s * 0.40f, s * 0.705f, s * 0.475f), p)

        // Wide clenched white teeth
        p.color = Color.rgb(20, 12, 12)
        c.drawRoundRect(RectF(s * 0.25f, s * 0.60f, s * 0.75f, s * 0.78f), s * 0.05f, s * 0.05f, p)
        p.color = Color.WHITE
        c.drawRoundRect(RectF(s * 0.28f, s * 0.625f, s * 0.72f, s * 0.755f), s * 0.03f, s * 0.03f, p)
        p.color = Color.rgb(40, 28, 28)
        p.strokeWidth = s * 0.015f
        c.drawLine(s * 0.28f, s * 0.69f, s * 0.72f, s * 0.69f, p)
        for (i in 1..5) {
            val tx = s * 0.28f + i * (s * 0.44f / 6f)
            c.drawLine(tx, s * 0.625f, tx, s * 0.755f, p)
        }
    }

    fun createRedHulkChestTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(228, 34, 24), Color.rgb(172, 16, 14), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null
        drawBigFigMuscleLines(c, s, Color.rgb(120, 10, 12), Color.rgb(255, 86, 62))
    }

    // -------------------------------------------------------------------------
    // HULK MAESTRO — Darker Sage Green, White Beard, Gold Medallions, Torn Shorts
    // -------------------------------------------------------------------------
    fun createMaestroFaceTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(94, 146, 78), Color.rgb(66, 108, 54), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        // Heavy sculpted green brow line
        p.color = Color.rgb(52, 86, 40)
        p.strokeWidth = s * 0.046f
        p.strokeCap = Paint.Cap.ROUND
        c.drawLine(s * 0.20f, s * 0.26f, s * 0.49f, s * 0.37f, p)
        c.drawLine(s * 0.80f, s * 0.26f, s * 0.51f, s * 0.37f, p)

        // Deep dark-green shadowed eyes with crisp white pupils (matching Maestro photo!)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(24, 54, 26)
        c.drawOval(RectF(s * 0.24f, s * 0.34f, s * 0.46f, s * 0.50f), p)
        c.drawOval(RectF(s * 0.54f, s * 0.34f, s * 0.76f, s * 0.50f), p)
        p.color = Color.rgb(14, 20, 14)
        c.drawCircle(s * 0.37f, s * 0.425f, s * 0.056f, p)
        c.drawCircle(s * 0.63f, s * 0.425f, s * 0.056f, p)
        p.color = Color.WHITE
        c.drawCircle(s * 0.39f, s * 0.405f, s * 0.022f, p)
        c.drawCircle(s * 0.65f, s * 0.405f, s * 0.022f, p)

        // Puffy white beard base around lower cheeks & mouth
        p.color = Color.rgb(236, 239, 244)
        c.drawRoundRect(RectF(s * 0.12f, s * 0.52f, s * 0.88f, s * 1.0f), s * 0.14f, s * 0.14f, p)
        // Dark snarling mouth with white teeth peeking inside mustache
        p.color = Color.rgb(22, 18, 18)
        c.drawOval(RectF(s * 0.30f, s * 0.58f, s * 0.70f, s * 0.76f), p)
        p.color = Color.WHITE
        c.drawRect(s * 0.35f, s * 0.605f, s * 0.65f, s * 0.655f, p)
        c.drawRect(s * 0.37f, s * 0.695f, s * 0.63f, s * 0.73f, p)
    }

    fun createMaestroChestTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(92, 144, 76), Color.rgb(66, 108, 54), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null
        drawBigFigMuscleLines(c, s, Color.rgb(42, 74, 34), Color.rgb(120, 174, 100))

        // Subtle dark green veins across chest/shoulders
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(34, 68, 28)
        p.strokeWidth = s * 0.012f
        c.drawLine(s * 0.14f, s * 0.22f, s * 0.28f, s * 0.32f, p)
        c.drawLine(s * 0.86f, s * 0.22f, s * 0.72f, s * 0.32f, p)
        c.drawLine(s * 0.20f, s * 0.34f, s * 0.32f, s * 0.38f, p)
        c.drawLine(s * 0.80f, s * 0.34f, s * 0.68f, s * 0.38f, p)

        // Gold scalloped coin medallion necklace draped around collar!
        p.style = Paint.Style.FILL
        val coins = 9
        for (i in 0 until coins) {
            val t = i / (coins - 1).toFloat()
            val angle = PI * (0.12 + t * 0.76)
            val cx = s * 0.5f - cos(angle).toFloat() * s * 0.34f
            val cy = s * 0.04f + sin(angle).toFloat() * s * 0.23f
            p.color = Color.rgb(86, 62, 16)
            c.drawCircle(cx, cy, s * 0.056f, p)
            p.color = Color.rgb(242, 200, 62)
            c.drawCircle(cx, cy, s * 0.045f, p)
            p.color = Color.rgb(255, 232, 130)
            c.drawCircle(cx - s * 0.012f, cy - s * 0.012f, s * 0.018f, p)
        }
    }

    fun createMaestroShortsTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        // Dark brown-charcoal tattered shorts
        p.color = Color.rgb(52, 42, 38)
        c.drawRect(0f, 0f, s, s, p)
        // Belt loops & dark center clasp
        p.color = Color.rgb(34, 28, 26)
        for (i in 0..5) {
            val bx = s * (0.08f + i * 0.16f)
            c.drawRect(bx, s * 0.02f, bx + s * 0.05f, s * 0.18f, p)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.018f
        p.color = Color.rgb(92, 78, 70)
        c.drawLine(0f, s * 0.18f, s, s * 0.18f, p)
        c.drawCircle(s * 0.50f, s * 0.10f, s * 0.05f, p)

        // Rip holes revealing green Maestro skin beneath
        p.style = Paint.Style.FILL
        p.color = Color.rgb(82, 128, 66)
        val rip1 = Path().apply {
            moveTo(s * 0.18f, s * 0.50f); lineTo(s * 0.28f, s * 0.45f)
            lineTo(s * 0.34f, s * 0.58f); lineTo(s * 0.22f, s * 0.62f); close()
        }
        val rip2 = Path().apply {
            moveTo(s * 0.66f, s * 0.46f); lineTo(s * 0.78f, s * 0.54f)
            lineTo(s * 0.72f, s * 0.66f); lineTo(s * 0.60f, s * 0.56f); close()
        }
        c.drawPath(rip1, p)
        c.drawPath(rip2, p)

        // Jagged torn green bottom edge
        val jag = Path().apply {
            moveTo(0f, s)
            lineTo(0f, s * 0.80f); lineTo(s * 0.12f, s * 0.90f); lineTo(s * 0.22f, s * 0.76f)
            lineTo(s * 0.38f, s * 0.92f); lineTo(s * 0.50f, s * 0.78f); lineTo(s * 0.64f, s * 0.92f)
            lineTo(s * 0.78f, s * 0.76f); lineTo(s * 0.90f, s * 0.90f); lineTo(s, s * 0.80f)
            lineTo(s, s); close()
        }
        c.drawPath(jag, p)
    }

    // -------------------------------------------------------------------------
    // VENOM — Glossy Jet Black, Huge White Eyes, Fangs, Red Gums, White Spider
    // -------------------------------------------------------------------------
    fun createVenomFaceTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = RadialGradient(s * 0.44f, s * 0.24f, s * 0.75f, Color.rgb(48, 52, 62), Color.rgb(12, 12, 16), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        // Huge jagged curved white Venom eyes!
        p.color = Color.WHITE
        val lEye = Path().apply {
            moveTo(s * 0.18f, s * 0.18f)
            cubicTo(s * 0.38f, s * 0.22f, s * 0.46f, s * 0.36f, s * 0.44f, s * 0.48f)
            cubicTo(s * 0.30f, s * 0.46f, s * 0.18f, s * 0.36f, s * 0.18f, s * 0.18f)
            close()
        }
        val rEye = Path().apply {
            moveTo(s * 0.82f, s * 0.18f)
            cubicTo(s * 0.62f, s * 0.22f, s * 0.54f, s * 0.36f, s * 0.56f, s * 0.48f)
            cubicTo(s * 0.70f, s * 0.46f, s * 0.82f, s * 0.36f, s * 0.82f, s * 0.18f)
            close()
        }
        c.drawPath(lEye, p)
        c.drawPath(rEye, p)

        // Gaping red-gummed symbiote mouth
        p.color = Color.rgb(168, 22, 26)
        val mouth = Path().apply {
            moveTo(s * 0.16f, s * 0.50f)
            quadTo(s * 0.50f, s * 0.62f, s * 0.84f, s * 0.50f)
            quadTo(s * 0.82f, s * 0.90f, s * 0.50f, s * 0.92f)
            quadTo(s * 0.18f, s * 0.90f, s * 0.16f, s * 0.50f)
            close()
        }
        c.drawPath(mouth, p)
        // Deep dark throat interior
        p.color = Color.rgb(42, 6, 8)
        c.drawOval(RectF(s * 0.26f, s * 0.58f, s * 0.74f, s * 0.84f), p)

        // Sharp jagged white fangs (top & bottom)
        p.color = Color.WHITE
        val topTeeth = 8
        for (i in 0 until topTeeth) {
            val t0 = s * (0.20f + i * 0.075f)
            val t1 = t0 + s * 0.068f
            val fangLen = if (i == 1 || i == 6) s * 0.16f else s * 0.11f
            c.drawPath(Path().apply {
                moveTo(t0, s * 0.54f); lineTo(t1, s * 0.54f)
                lineTo((t0 + t1) * 0.5f, s * 0.54f + fangLen); close()
            }, p)
        }
        for (i in 0 until 7) {
            val t0 = s * (0.24f + i * 0.075f)
            val t1 = t0 + s * 0.065f
            c.drawPath(Path().apply {
                moveTo(t0, s * 0.84f); lineTo(t1, s * 0.84f)
                lineTo((t0 + t1) * 0.5f, s * 0.74f); close()
            }, p)
        }

        // Specular forehead shine
        p.color = Color.argb(95, 225, 235, 255)
        c.drawOval(RectF(s * 0.36f, s * 0.07f, s * 0.62f, s * 0.18f), p)
    }

    fun createVenomChestTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(34, 38, 46), Color.rgb(12, 12, 16), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null
        drawBigFigMuscleLines(c, s, Color.rgb(6, 6, 8), Color.rgb(80, 88, 102))

        // Iconic huge bold white Venom spider emblem wrapping across black chest!
        p.color = Color.WHITE
        p.style = Paint.Style.FILL
        // Center body
        c.drawPath(Path().apply {
            moveTo(s * 0.50f, s * 0.24f); lineTo(s * 0.58f, s * 0.42f)
            lineTo(s * 0.50f, s * 0.74f); lineTo(s * 0.42f, s * 0.42f); close()
        }, p)
        // 4 sweeping sharp legs each side
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = s * 0.044f
        val legs = listOf(
            floatArrayOf(0.46f, 0.32f, 0.28f, 0.16f, 0.12f, 0.30f),
            floatArrayOf(0.45f, 0.38f, 0.22f, 0.30f, 0.08f, 0.50f),
            floatArrayOf(0.44f, 0.46f, 0.20f, 0.46f, 0.10f, 0.68f),
            floatArrayOf(0.45f, 0.54f, 0.24f, 0.62f, 0.18f, 0.84f)
        )
        for (l in legs) {
            c.drawPath(Path().apply {
                moveTo(s * l[0], s * l[1]); lineTo(s * l[2], s * l[3]); lineTo(s * l[4], s * l[5])
            }, p)
            c.drawPath(Path().apply {
                moveTo(s * (1f - l[0]), s * l[1]); lineTo(s * (1f - l[2]), s * l[3]); lineTo(s * (1f - l[4]), s * l[5])
            }, p)
        }
        // Subtle symbiote veins across upper shoulders
        p.strokeWidth = s * 0.010f
        p.color = Color.argb(115, 225, 232, 245)
        c.drawLine(s * 0.06f, s * 0.14f, s * 0.24f, s * 0.22f, p)
        c.drawLine(s * 0.94f, s * 0.14f, s * 0.76f, s * 0.22f, p)
    }

    // -------------------------------------------------------------------------
    // LA MOLE (Thing) — Authentic LEGO Marvel BigFig Orange Cobblestone
    // -------------------------------------------------------------------------
    fun createThingFaceTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(242, 134, 38), Color.rgb(206, 98, 22), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        // Chunky rock mortar plates
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(122, 54, 10)
        p.strokeWidth = s * 0.024f
        c.drawLine(0f, s * 0.26f, s, s * 0.26f, p)
        c.drawLine(s * 0.30f, 0f, s * 0.34f, s * 0.26f, p)
        c.drawLine(s * 0.70f, 0f, s * 0.66f, s * 0.26f, p)
        c.drawLine(s * 0.14f, s * 0.56f, s * 0.26f, s * 0.88f, p)
        c.drawLine(s * 0.86f, s * 0.56f, s * 0.74f, s * 0.88f, p)

        // Heavy overhanging rocky brow ridge
        p.style = Paint.Style.FILL
        p.color = Color.rgb(198, 92, 18)
        c.drawPath(Path().apply {
            moveTo(s * 0.16f, s * 0.24f); lineTo(s * 0.50f, s * 0.38f)
            lineTo(s * 0.84f, s * 0.24f); lineTo(s * 0.80f, s * 0.36f)
            lineTo(s * 0.50f, s * 0.45f); lineTo(s * 0.20f, s * 0.36f); close()
        }, p)

        // Expressive LEGO blue eyes
        p.color = Color.rgb(22, 22, 28)
        c.drawCircle(s * 0.35f, s * 0.45f, s * 0.072f, p)
        c.drawCircle(s * 0.65f, s * 0.45f, s * 0.072f, p)
        p.color = Color.rgb(52, 152, 240)
        c.drawCircle(s * 0.35f, s * 0.45f, s * 0.048f, p)
        c.drawCircle(s * 0.65f, s * 0.45f, s * 0.048f, p)
        p.color = Color.rgb(14, 18, 28)
        c.drawCircle(s * 0.35f, s * 0.45f, s * 0.025f, p)
        c.drawCircle(s * 0.65f, s * 0.45f, s * 0.025f, p)
        p.color = Color.WHITE
        c.drawCircle(s * 0.37f, s * 0.425f, s * 0.018f, p)
        c.drawCircle(s * 0.67f, s * 0.425f, s * 0.018f, p)

        // Heroic Thing clenched teeth grin
        p.color = Color.rgb(66, 28, 10)
        c.drawRoundRect(RectF(s * 0.25f, s * 0.62f, s * 0.75f, s * 0.80f), s * 0.05f, s * 0.05f, p)
        p.color = Color.WHITE
        c.drawRoundRect(RectF(s * 0.28f, s * 0.645f, s * 0.72f, s * 0.775f), s * 0.03f, s * 0.03f, p)
        p.color = Color.rgb(100, 62, 34)
        p.strokeWidth = s * 0.014f
        c.drawLine(s * 0.28f, s * 0.71f, s * 0.72f, s * 0.71f, p)
        for (i in 1..4) {
            val tx = s * 0.28f + i * (s * 0.44f / 5f)
            c.drawLine(tx, s * 0.645f, tx, s * 0.775f, p)
        }
    }

    fun createThingChestTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(242, 134, 38), Color.rgb(202, 92, 18), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null
        drawBigFigMuscleLines(c, s, Color.rgb(122, 52, 10), Color.rgb(255, 178, 88))
        // Bold brick-like rock fissures across chest
        val rnd = Random(77)
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(112, 46, 10)
        p.strokeWidth = s * 0.020f
        for (i in 0 until 12) {
            val x0 = rnd.nextFloat() * s
            val y0 = rnd.nextFloat() * s
            val x1 = (x0 + (rnd.nextFloat() - 0.5f) * s * 0.36f).coerceIn(0f, s)
            val y1 = (y0 + (rnd.nextFloat() - 0.5f) * s * 0.28f).coerceIn(0f, s)
            c.drawLine(x0, y0, x1, y1, p)
        }
    }

    fun createThingShortsTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        // Classic Fantastic Four blue trunks with black/white belt
        p.color = Color.rgb(24, 92, 192)
        c.drawRect(0f, 0f, s, s, p)
        p.color = Color.rgb(20, 26, 40)
        c.drawRect(0f, 0f, s, s * 0.16f, p)
        p.color = Color.rgb(235, 244, 255)
        c.drawRect(0f, s * 0.16f, s, s * 0.22f, p)
        c.drawCircle(s * 0.50f, s * 0.12f, s * 0.085f, p)
        p.color = Color.rgb(24, 92, 192)
        p.strokeWidth = s * 0.025f
        p.style = Paint.Style.STROKE
        c.drawCircle(s * 0.50f, s * 0.12f, s * 0.068f, p)
    }

    // -------------------------------------------------------------------------
    // BESTIA (Beast) — Authentic LEGO Marvel BigFig Blue Fur + Yellow/Black Trunks
    // -------------------------------------------------------------------------
    fun createBeastFaceTexture(glasses: Boolean): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(34, 96, 186), Color.rgb(18, 62, 134), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null

        // Darker blue swept fur cheek tufts
        p.color = Color.rgb(16, 48, 108)
        c.drawPath(Path().apply {
            moveTo(0f, s * 0.25f); lineTo(s * 0.22f, s * 0.45f)
            lineTo(s * 0.14f, s * 0.72f); lineTo(0f, s * 0.85f); close()
        }, p)
        c.drawPath(Path().apply {
            moveTo(s, s * 0.25f); lineTo(s * 0.78f, s * 0.45f)
            lineTo(s * 0.86f, s * 0.72f); lineTo(s, s * 0.85f); close()
        }, p)

        // Heroic dark blue brow + bright eyes
        p.color = Color.rgb(14, 24, 48)
        p.strokeWidth = s * 0.042f
        p.strokeCap = Paint.Cap.ROUND
        c.drawLine(s * 0.24f, s * 0.30f, s * 0.45f, s * 0.36f, p)
        c.drawLine(s * 0.76f, s * 0.30f, s * 0.55f, s * 0.36f, p)
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        c.drawCircle(s * 0.36f, s * 0.44f, s * 0.068f, p)
        c.drawCircle(s * 0.64f, s * 0.44f, s * 0.068f, p)
        p.color = Color.rgb(20, 24, 34)
        c.drawCircle(s * 0.37f, s * 0.44f, s * 0.036f, p)
        c.drawCircle(s * 0.63f, s * 0.44f, s * 0.036f, p)

        if (glasses) {
            p.style = Paint.Style.STROKE
            p.color = Color.rgb(244, 212, 62)
            p.strokeWidth = s * 0.024f
            c.drawCircle(s * 0.36f, s * 0.44f, s * 0.092f, p)
            c.drawCircle(s * 0.64f, s * 0.44f, s * 0.092f, p)
            c.drawLine(s * 0.45f, s * 0.44f, s * 0.55f, s * 0.44f, p)
            p.style = Paint.Style.FILL
        }

        // Fanged grin
        p.color = Color.rgb(28, 14, 22)
        c.drawRoundRect(RectF(s * 0.27f, s * 0.62f, s * 0.73f, s * 0.79f), s * 0.05f, s * 0.05f, p)
        p.color = Color.WHITE
        c.drawRect(s * 0.30f, s * 0.64f, s * 0.70f, s * 0.71f, p)
        c.drawPath(Path().apply { moveTo(s * 0.30f, s * 0.64f); lineTo(s * 0.35f, s * 0.78f); lineTo(s * 0.39f, s * 0.64f); close() }, p)
        c.drawPath(Path().apply { moveTo(s * 0.61f, s * 0.64f); lineTo(s * 0.65f, s * 0.78f); lineTo(s * 0.70f, s * 0.64f); close() }, p)
    }

    fun createBeastChestTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        p.shader = LinearGradient(0f, 0f, 0f, s, Color.rgb(34, 96, 186), Color.rgb(18, 58, 128), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p)
        p.shader = null
        drawBigFigMuscleLines(c, s, Color.rgb(12, 34, 82), Color.rgb(74, 140, 228))
        // Subtle blue fur tuft strokes across pecs
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(16, 46, 110)
        p.strokeWidth = s * 0.015f
        for (i in 0..8) {
            val x = s * (0.14f + i * 0.09f)
            c.drawLine(x, s * 0.24f, x + s * 0.02f, s * 0.36f, p)
        }
    }

    fun createBeastShortsTexture(): Int = createTex(256) { c, s ->
        val p = bmpPaint()
        // Classic X-Men bright yellow/gold trunks with black belt & red "X" emblem
        p.color = Color.rgb(242, 206, 42)
        c.drawRect(0f, 0f, s, s, p)
        p.color = Color.rgb(22, 26, 36)
        c.drawRect(0f, 0f, s, s * 0.22f, p)
        p.color = Color.rgb(224, 34, 34)
        c.drawCircle(s * 0.50f, s * 0.12f, s * 0.088f, p)
        p.color = Color.rgb(20, 20, 24)
        p.strokeWidth = s * 0.026f
        p.style = Paint.Style.STROKE
        c.drawLine(s * 0.44f, s * 0.06f, s * 0.56f, s * 0.18f, p)
        c.drawLine(s * 0.56f, s * 0.06f, s * 0.44f, s * 0.18f, p)
    }

    // -------------------------------------------------------------------------
    // GROUND CRACK DECAL — Crisp radial branching fissures for Hulk 100% walk!
    // -------------------------------------------------------------------------
    fun createGroundCrackTexture(): Int = createTex(256) { c, s ->
        c.drawColor(Color.TRANSPARENT)
        val cx = s * 0.5f
        val cy = s * 0.5f
        val p = bmpPaint()

        // Soft glowing inner crater dust
        p.shader = RadialGradient(cx, cy, s * 0.46f, Color.argb(175, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, s * 0.46f, p)
        p.shader = null

        val rnd = Random(314)
        val rays = 8
        for (i in 0 until rays) {
            val baseAngle = (i * 2.0 * PI / rays) + (rnd.nextDouble() - 0.5) * 0.4
            var px = cx
            var py = cy
            val segs = 4
            for (seg in 1..segs) {
                val r = s * (0.09f + seg * 0.095f)
                val a = baseAngle + (rnd.nextDouble() - 0.5) * 0.35
                val nx = cx + cos(a).toFloat() * r
                val ny = cy + sin(a).toFloat() * r
                // Dark jagged crack shadow
                p.style = Paint.Style.STROKE
                p.strokeCap = Paint.Cap.ROUND
                p.strokeWidth = s * (0.036f - seg * 0.006f)
                p.color = Color.argb(235, 18, 18, 22)
                c.drawLine(px, py, nx, ny, p)
                // Bright tintable glowing core vein
                p.strokeWidth = s * (0.015f - seg * 0.002f).coerceAtLeast(0.006f)
                p.color = Color.argb(255, 255, 255, 255)
                c.drawLine(px, py, nx, ny, p)
                // Forked side crack
                if (seg == 2) {
                    val fa = a + if (i % 2 == 0) 0.55 else -0.55
                    val fx = nx + cos(fa).toFloat() * s * 0.14f
                    val fy = ny + sin(fa).toFloat() * s * 0.14f
                    p.strokeWidth = s * 0.018f
                    p.color = Color.argb(215, 20, 20, 24)
                    c.drawLine(nx, ny, fx, fy, p)
                    p.strokeWidth = s * 0.008f
                    p.color = Color.argb(240, 255, 255, 255)
                    c.drawLine(nx, ny, fx, fy, p)
                }
                px = nx; py = ny
            }
        }
    }

    /** Shared sculpted LEGO BigFig pectoral & 6-pack abs decal shading */
    private fun drawBigFigMuscleLines(c: Canvas, s: Float, shadowColor: Int, highlightColor: Int) {
        val p = bmpPaint()
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        // Specular pectoral top highlights
        p.color = highlightColor
        p.strokeWidth = s * 0.024f
        c.drawLine(s * 0.18f, s * 0.28f, s * 0.44f, s * 0.30f, p)
        c.drawLine(s * 0.82f, s * 0.28f, s * 0.56f, s * 0.30f, p)

        // Deep pectoral groove + vertical sternum
        p.color = shadowColor
        p.strokeWidth = s * 0.026f
        c.drawLine(s * 0.12f, s * 0.46f, s * 0.48f, s * 0.50f, p)
        c.drawLine(s * 0.88f, s * 0.46f, s * 0.52f, s * 0.50f, p)
        c.drawLine(s * 0.50f, s * 0.28f, s * 0.50f, s * 0.94f, p)

        // Sculpted 6-pack ab outlines
        p.strokeWidth = s * 0.020f
        for (i in 0..2) {
            val y = s * (0.60f + i * 0.125f)
            c.drawLine(s * 0.30f, y, s * 0.70f, y, p)
        }
        c.drawLine(s * 0.30f, s * 0.56f, s * 0.32f, s * 0.92f, p)
        c.drawLine(s * 0.70f, s * 0.56f, s * 0.68f, s * 0.92f, p)
    }
}
