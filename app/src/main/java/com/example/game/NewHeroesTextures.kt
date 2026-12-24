package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader

/**
 * High-resolution procedural LEGO minifigure print textures matching all 11 uploaded photos:
 * Loki, Ghost Rider, Moon Knight, Spider-Man (Tom Holland, Andrew Garfield, Miles Morales),
 * Doctor Strange, Kang, Nightcrawler, Mystique, and Shuri.
 *
 * Conventions matching MinifigMeshes:
 *  - Head (256x256): face centered at x = 0.50 (u = 0.5 -> +Z front).
 *  - Torso / Body (512x256): left half [0..256] front (+Z), right half [256..512] back (-Z).
 *  - Leg Atlas (512x256): left half [0..256] front (+Z), right half [256..512] back (-Z),
 *    with (0.02, 0.04) upper thigh color and (0.02, 0.96) boot/toe color.
 */
object NewHeroesTextures {

    private fun p(): Paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun tex(w: Int, h: Int, draw: (Canvas, Float, Float) -> Unit): Int {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        draw(Canvas(bmp), w.toFloat(), h.toFloat())
        return ProceduralTextures.loadTexture(bmp, repeat = false)
    }

    private fun face(bg: Int, draw: (Canvas, Float, Float, Float) -> Unit): Int =
        tex(256, 256) { c, w, h ->
            c.drawColor(bg)
            draw(c, w, h, w * 0.5f)
        }

    private fun dualBody(bg: Int, drawFront: (Canvas, Float, Float) -> Unit, drawBack: ((Canvas, Float, Float) -> Unit)? = null): Int =
        tex(512, 256) { c, w, h ->
            c.drawColor(bg)
            c.save(); c.clipRect(0f, 0f, w * 0.5f, h); drawFront(c, w * 0.5f, h); c.restore()
            c.save(); c.translate(w * 0.5f, 0f); c.clipRect(0f, 0f, w * 0.5f, h)
            (drawBack ?: drawFront)(c, w * 0.5f, h)
            c.restore()
        }

    private fun dualLegs(upperColor: Int, bootColor: Int, splitFrac: Float = 0.58f, draw: ((Canvas, Float, Float) -> Unit)? = null): Int =
        tex(512, 256) { c, w, h ->
            val paint = p()
            paint.color = upperColor
            c.drawRect(0f, 0f, w, h * splitFrac, paint)
            paint.color = bootColor
            c.drawRect(0f, h * splitFrac, w, h, paint)
            if (draw != null) {
                c.save(); c.clipRect(0f, 0f, w * 0.5f, h); draw(c, w * 0.5f, h); c.restore()
                c.save(); c.translate(w * 0.5f, 0f); c.clipRect(0f, 0f, w * 0.5f, h); draw(c, w * 0.5f, h); c.restore()
            }
        }

    private fun drawClassicMinifigEyes(c: Canvas, cx: Float, h: Float, pupilColor: Int = Color.rgb(18, 18, 22), brows: Boolean = true, browColor: Int = Color.rgb(22, 20, 24)) {
        val paint = p()
        for (s in floatArrayOf(-1f, 1f)) {
            val ex = cx + s * 22f
            val ey = h * 0.48f
            paint.color = pupilColor
            c.drawCircle(ex, ey, 9.5f, paint)
            paint.color = Color.WHITE
            c.drawCircle(ex - 2.5f, ey - 2.5f, 3.2f, paint)
            if (brows) {
                paint.color = browColor
                paint.strokeWidth = 4.6f
                paint.strokeCap = Paint.Cap.ROUND
                c.drawLine(ex - s * 11f, ey - 16f, ex + s * 12f, ey - 19f, paint)
            }
        }
    }

    // -------------------------------------------------------------------------
    // 1. LOKI — Dark green TVA/God of Stories robes, stole & smirk
    // -------------------------------------------------------------------------
    fun createLokiFace(): Int = face(Color.rgb(236, 196, 158)) { c, _, h, cx ->
        drawClassicMinifigEyes(c, cx, h, browColor = Color.rgb(20, 20, 24))
        val paint = p().apply {
            style = Paint.Style.STROKE; strokeWidth = 3.5f; color = Color.rgb(34, 24, 20); strokeCap = Paint.Cap.ROUND
        }
        // Subtle smirk + cheekbone lines
        c.drawArc(RectF(cx - 22f, h * 0.58f, cx + 22f, h * 0.69f), 20f, 140f, false, paint)
        paint.strokeWidth = 2.0f; paint.color = Color.rgb(185, 138, 102)
        c.drawLine(cx - 34f, h * 0.56f, cx - 28f, h * 0.64f, paint)
        c.drawLine(cx + 34f, h * 0.56f, cx + 28f, h * 0.64f, paint)
    }

    fun createLokiBody(): Int = dualBody(
        Color.rgb(22, 66, 38),
        drawFront = { c, w, h ->
            val paint = p()
            // Darker diagonal wrapped robes
            paint.color = Color.rgb(14, 46, 26)
            c.drawPath(Path().apply { moveTo(w * 0.14f, 0f); lineTo(w * 0.86f, h * 0.72f); lineTo(w * 0.72f, h); lineTo(0f, h * 0.28f); close() }, paint)
            // Sculpted forest green shoulder stole strips draping down both sides
            paint.color = Color.rgb(34, 92, 52)
            c.drawPath(Path().apply { moveTo(w * 0.14f, 0f); lineTo(w * 0.34f, 0f); lineTo(w * 0.26f, h); lineTo(w * 0.08f, h); close() }, paint)
            c.drawPath(Path().apply { moveTo(w * 0.86f, 0f); lineTo(w * 0.66f, 0f); lineTo(w * 0.74f, h); lineTo(w * 0.92f, h); close() }, paint)
            // Waist sash & crisp dark folds
            paint.color = Color.rgb(10, 32, 18)
            c.drawRect(0f, h * 0.78f, w, h * 0.90f, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.2f
            c.drawLine(w * 0.34f, 0f, w * 0.26f, h, paint)
            c.drawLine(w * 0.66f, 0f, w * 0.74f, h, paint)
            c.drawLine(w * 0.28f, h * 0.30f, w * 0.72f, h * 0.60f, paint)
        },
        drawBack = { c, w, h ->
            val paint = p().apply { color = Color.rgb(14, 48, 26) }
            c.drawRect(w * 0.18f, 0f, w * 0.82f, h, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.0f; paint.color = Color.rgb(38, 98, 56)
            c.drawLine(w * 0.34f, 0f, w * 0.34f, h, paint)
            c.drawLine(w * 0.66f, 0f, w * 0.66f, h, paint)
        }
    )

    fun createLokiLegs(): Int = dualLegs(Color.rgb(22, 66, 38), Color.rgb(14, 44, 24), 0.72f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(12, 36, 20) }
        c.drawRect(w * 0.12f, 0f, w * 0.32f, h, paint)
        c.drawRect(w * 0.68f, 0f, w * 0.88f, h, paint)
    }

    // -------------------------------------------------------------------------
    // 2. GHOST RIDER — Crisp white skull, yellow pupils, leather jacket & chains
    // -------------------------------------------------------------------------
    fun createGhostRiderFace(): Int = face(Color.rgb(248, 248, 250)) { c, w, h, cx ->
        val paint = p()
        // Subtle warm orange hellfire glow tint on the outer back/top hairline so zero bald white shows past the flame shell
        paint.color = Color.rgb(255, 128, 16)
        c.drawRect(0f, 0f, w, h * 0.22f, paint)
        c.drawRect(0f, 0f, w * 0.26f, h, paint)
        c.drawRect(w * 0.74f, 0f, w, h, paint)
        paint.color = Color.rgb(255, 206, 36)
        c.drawRect(w * 0.24f, 0f, w * 0.29f, h * 0.88f, paint)
        c.drawRect(w * 0.71f, 0f, w * 0.76f, h * 0.88f, paint)
        c.drawRect(w * 0.24f, h * 0.18f, w * 0.76f, h * 0.24f, paint)
        // Sharp grey angry brow arches matching sh267.original.jpeg
        paint.color = Color.rgb(122, 128, 138)
        paint.strokeWidth = 4.4f; paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
        c.drawLine(cx - 30f, h * 0.34f, cx - 7f, h * 0.40f, paint)
        c.drawLine(cx + 30f, h * 0.34f, cx + 7f, h * 0.40f, paint)
        // Bold black skull eye sockets + glowing bright yellow pupils
        paint.style = Paint.Style.FILL; paint.color = Color.rgb(14, 14, 18)
        c.drawOval(RectF(cx - 30f, h * 0.40f, cx - 6f, h * 0.57f), paint)
        c.drawOval(RectF(cx + 6f, h * 0.40f, cx + 30f, h * 0.57f), paint)
        paint.color = Color.rgb(255, 224, 34)
        c.drawCircle(cx - 17f, h * 0.485f, 6.8f, paint)
        c.drawCircle(cx + 17f, h * 0.485f, 6.8f, paint)
        paint.color = Color.rgb(255, 252, 190)
        c.drawCircle(cx - 18f, h * 0.475f, 2.8f, paint)
        c.drawCircle(cx + 16f, h * 0.475f, 2.8f, paint)
        // Triangular skull nose cavity
        paint.color = Color.rgb(16, 16, 20)
        c.drawPath(Path().apply { moveTo(cx, h * 0.54f); lineTo(cx - 7.5f, h * 0.645f); lineTo(cx + 7.5f, h * 0.645f); close() }, paint)
        // Crisp stitched bony skeleton grin
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 4.0f
        c.drawArc(RectF(cx - 32f, h * 0.61f, cx + 32f, h * 0.75f), 14f, 152f, false, paint)
        paint.strokeWidth = 3.2f
        for (i in -3..3) {
            val tx = cx + i * 8.2f
            c.drawLine(tx, h * 0.675f, tx, h * 0.765f, paint)
        }
    }

    fun createGhostRiderBody(): Int = dualBody(
        Color.rgb(18, 19, 22),
        drawFront = { c, w, h ->
            val paint = p()
            // Glowing orange hellfire chest triangle under collar
            paint.color = Color.rgb(255, 134, 18)
            c.drawPath(Path().apply { moveTo(w * 0.32f, 0f); lineTo(w * 0.68f, 0f); lineTo(w * 0.50f, h * 0.24f); close() }, paint)
            paint.color = Color.rgb(255, 222, 48)
            c.drawCircle(w * 0.50f, h * 0.08f, 12f, paint)
            // Silver motorcycle chains diagonally crisscrossing jacket
            paint.color = Color.rgb(156, 164, 174); paint.strokeWidth = 6.5f; paint.style = Paint.Style.STROKE
            c.drawLine(w * 0.14f, h * 0.04f, w * 0.88f, h * 0.72f, paint)
            c.drawLine(w * 0.26f, h * 0.02f, w * 0.90f, h * 0.56f, paint)
            c.drawLine(0f, h * 0.86f, w, h * 0.86f, paint)
            // Jacket fiery crack seams
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(255, 118, 14)
            c.drawPath(Path().apply { moveTo(w * 0.16f, h * 0.54f); lineTo(w * 0.30f, h * 0.62f); lineTo(w * 0.20f, h * 0.68f); close() }, paint)
            c.drawPath(Path().apply { moveTo(w * 0.84f, h * 0.42f); lineTo(w * 0.68f, h * 0.50f); lineTo(w * 0.80f, h * 0.56f); close() }, paint)
            c.drawPath(Path().apply { moveTo(w * 0.62f, h * 0.72f); lineTo(w * 0.76f, h * 0.68f); lineTo(w * 0.72f, h * 0.80f); close() }, paint)
        },
        drawBack = { c, w, h ->
            val paint = p().apply { color = Color.rgb(156, 164, 174); strokeWidth = 6f; style = Paint.Style.STROKE }
            c.drawLine(w * 0.86f, h * 0.06f, w * 0.14f, h * 0.76f, paint)
            c.drawLine(0f, h * 0.86f, w, h * 0.86f, paint)
        }
    )

    fun createGhostRiderLegs(): Int = dualLegs(Color.rgb(18, 19, 22), Color.rgb(14, 14, 16))

    // -------------------------------------------------------------------------
    // 3. MOON KNIGHT — Pure white mummy wraps, silver-gold crescent moon
    // -------------------------------------------------------------------------
    fun createMoonKnightFace(): Int = face(Color.rgb(246, 248, 250)) { c, w, h, cx ->
        val paint = p().apply { color = Color.rgb(176, 182, 192); strokeWidth = 2.6f; style = Paint.Style.STROKE }
        // Criss-crossing mummy bandage lines
        for (i in 0..8) {
            val y = h * (0.18f + i * 0.08f)
            c.drawLine(0f, y, w, y + (if (i % 2 == 0) 14f else -14f), paint)
        }
        // Dark sculpted mask eye recess + fierce glowing white crescent eyes
        paint.style = Paint.Style.FILL; paint.color = Color.rgb(42, 46, 56)
        c.drawRoundRect(RectF(cx - 38f, h * 0.37f, cx + 38f, h * 0.56f), 10f, 10f, paint)
        paint.color = Color.WHITE
        c.drawPath(Path().apply { moveTo(cx - 32f, h * 0.42f); lineTo(cx - 5f, h * 0.47f); lineTo(cx - 28f, h * 0.53f); close() }, paint)
        c.drawPath(Path().apply { moveTo(cx + 32f, h * 0.42f); lineTo(cx + 5f, h * 0.47f); lineTo(cx + 28f, h * 0.53f); close() }, paint)
    }

    fun createMoonKnightBody(): Int = dualBody(
        Color.rgb(244, 246, 250),
        drawFront = { c, w, h ->
            val paint = p().apply { color = Color.rgb(168, 174, 186); strokeWidth = 2.5f; style = Paint.Style.STROKE }
            for (i in 1..6) {
                val y = h * (i * 0.14f)
                c.drawLine(0f, y, w, y + if (i % 2 == 0) 12f else -12f, paint)
            }
            // Gold-rimmed crescent moon chest emblem
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(198, 162, 72)
            c.drawCircle(w * 0.50f, h * 0.32f, 38f, paint)
            paint.color = Color.rgb(244, 246, 250)
            c.drawCircle(w * 0.50f, h * 0.25f, 31f, paint)
            paint.style = Paint.Style.STROKE; paint.color = Color.rgb(66, 72, 86); paint.strokeWidth = 3.5f
            c.drawCircle(w * 0.50f, h * 0.32f, 38f, paint)
            // Gold waist belt & buckle
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(198, 162, 72)
            c.drawRect(0f, h * 0.80f, w, h * 0.90f, paint)
            c.drawCircle(w * 0.50f, h * 0.85f, 16f, paint)
            paint.style = Paint.Style.STROKE; paint.color = Color.rgb(66, 72, 86); paint.strokeWidth = 3f
            c.drawCircle(w * 0.50f, h * 0.85f, 16f, paint)
        }
    )

    fun createMoonKnightLegs(): Int = dualLegs(Color.rgb(244, 246, 250), Color.rgb(168, 174, 184), 0.62f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(142, 148, 160); strokeWidth = 3f; style = Paint.Style.STROKE }
        for (i in 1..4) c.drawLine(0f, h * (i * 0.13f), w, h * (i * 0.13f) + 6f, paint)
        c.drawLine(0f, h * 0.62f, w, h * 0.62f, paint)
    }

    // -------------------------------------------------------------------------
    // 4. SPIDER-MAN (TOM HOLLAND) — Homecoming red/navy tech suit
    // -------------------------------------------------------------------------
    private fun drawWebGrid(c: Canvas, w: Float, h: Float, lineColor: Int, strokeW: Float = 2.0f) {
        val paint = p().apply { color = lineColor; strokeWidth = strokeW; style = Paint.Style.STROKE }
        for (i in 0..8) {
            c.drawLine(w * (i / 8f), 0f, w * (i / 8f), h, paint)
            c.drawLine(0f, h * (i / 8f), w, h * (i / 8f), paint)
        }
    }

    fun createTomSpiderFace(): Int = face(Color.rgb(214, 30, 28)) { c, w, h, cx ->
        drawWebGrid(c, w, h, Color.rgb(24, 18, 22), 2.4f)
        val paint = p()
        // Iconic squinted black-rimmed white expressive eyes
        for (s in floatArrayOf(-1f, 1f)) {
            val eye = Path().apply {
                moveTo(cx + s * 6f, h * 0.56f)
                lineTo(cx + s * 39f, h * 0.34f)
                quadTo(cx + s * 42f, h * 0.58f, cx + s * 6f, h * 0.56f)
                close()
            }
            paint.style = Paint.Style.FILL; paint.color = Color.WHITE; c.drawPath(eye, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 6.5f; paint.color = Color.rgb(18, 18, 22); c.drawPath(eye, paint)
        }
    }

    fun createTomSpiderBody(): Int = dualBody(
        Color.rgb(214, 30, 28),
        drawFront = { c, w, h ->
            val paint = p()
            // Navy blue side panels starting below red shoulder corners so UV(0.02,0.02) stays crisp red
            paint.color = Color.rgb(20, 44, 108)
            c.drawPath(Path().apply { moveTo(0f, h * 0.24f); lineTo(w * 0.24f, h * 0.42f); lineTo(w * 0.16f, h); lineTo(0f, h); close() }, paint)
            c.drawPath(Path().apply { moveTo(w, h * 0.24f); lineTo(w * 0.76f, h * 0.42f); lineTo(w * 0.84f, h); lineTo(w, h); close() }, paint)
            // Center web grid
            c.save()
            c.clipRect(w * 0.20f, 0f, w * 0.80f, h)
            drawWebGrid(c, w, h, Color.rgb(24, 18, 22), 2.4f)
            c.restore()
            // Black Stark-tech shoulder/waist stripes
            paint.color = Color.rgb(18, 20, 26); paint.style = Paint.Style.STROKE; paint.strokeWidth = 6f
            c.drawLine(w * 0.24f, 0f, w * 0.24f, h, paint)
            c.drawLine(w * 0.76f, 0f, w * 0.76f, h, paint)
            // Small bold black chest spider
            paint.style = Paint.Style.FILL
            c.drawCircle(w * 0.50f, h * 0.36f, 13f, paint)
            c.drawCircle(w * 0.50f, h * 0.26f, 7f, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f
            for (dy in floatArrayOf(-12f, -3f, 6f, 15f)) {
                c.drawLine(w * 0.50f, h * 0.35f, w * 0.38f, h * 0.34f + dy * 1.4f, paint)
                c.drawLine(w * 0.50f, h * 0.35f, w * 0.62f, h * 0.34f + dy * 1.4f, paint)
            }
        }
    )

    fun createTomSpiderLegs(): Int = dualLegs(Color.rgb(20, 44, 108), Color.rgb(214, 30, 28), 0.54f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(18, 18, 22); strokeWidth = 4f; style = Paint.Style.STROKE }
        c.drawLine(0f, h * 0.54f, w, h * 0.54f, paint)
        c.drawLine(0f, h * 0.80f, w, h * 0.80f, paint)
    }

    // -------------------------------------------------------------------------
    // 5. SPIDER-MAN (ANDREW GARFIELD) — TASM2 crimson/navy, big white eyes, silver spider
    // -------------------------------------------------------------------------
    fun createAndrewSpiderFace(): Int = face(Color.rgb(196, 26, 28)) { c, w, h, cx ->
        drawWebGrid(c, w, h, Color.rgb(42, 14, 16), 2.0f)
        val paint = p()
        // Huge iconic TASM2 rounded-teardrop white eyes with thin black rim
        for (s in floatArrayOf(-1f, 1f)) {
            val eye = Path().apply {
                moveTo(cx + s * 6f, h * 0.58f)
                quadTo(cx + s * 28f, h * 0.24f, cx + s * 42f, h * 0.36f)
                quadTo(cx + s * 44f, h * 0.64f, cx + s * 6f, h * 0.58f)
                close()
            }
            paint.style = Paint.Style.FILL; paint.color = Color.WHITE; c.drawPath(eye, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 4.6f; paint.color = Color.rgb(16, 16, 20); c.drawPath(eye, paint)
        }
    }

    fun createAndrewSpiderBody(): Int = dualBody(
        Color.rgb(196, 26, 28),
        drawFront = { c, w, h ->
            val paint = p()
            // Deep navy side torso panels
            paint.color = Color.rgb(16, 36, 78)
            c.drawPath(Path().apply { moveTo(0f, 0f); lineTo(w * 0.28f, h * 0.36f); lineTo(w * 0.20f, h); lineTo(0f, h); close() }, paint)
            c.drawPath(Path().apply { moveTo(w, 0f); lineTo(w * 0.72f, h * 0.36f); lineTo(w * 0.80f, h); lineTo(w, h); close() }, paint)
            // Long sleek silver-white TASM2 spider emblem
            paint.color = Color.rgb(228, 232, 238); paint.style = Paint.Style.FILL
            c.drawPath(Path().apply {
                moveTo(w * 0.50f, h * 0.16f); lineTo(w * 0.57f, h * 0.34f)
                lineTo(w * 0.50f, h * 0.68f); lineTo(w * 0.43f, h * 0.34f); close()
            }, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.8f
            for (s in floatArrayOf(-1f, 1f)) {
                c.drawLine(w * 0.50f, h * 0.28f, w * (0.50f + s * 0.16f), h * 0.14f, paint)
                c.drawLine(w * 0.50f, h * 0.34f, w * (0.50f + s * 0.22f), h * 0.24f, paint)
                c.drawLine(w * 0.50f, h * 0.40f, w * (0.50f + s * 0.20f), h * 0.62f, paint)
                c.drawLine(w * 0.50f, h * 0.46f, w * (0.50f + s * 0.14f), h * 0.80f, paint)
            }
        }
    )

    fun createAndrewSpiderLegs(): Int = dualLegs(Color.rgb(16, 36, 78), Color.rgb(196, 26, 28), 0.56f) { c, w, h ->
        val paint = p().apply { color = Color.argb(95, 190, 210, 235); strokeWidth = 1.6f; style = Paint.Style.STROKE }
        for (i in -4..8) {
            c.drawLine(i * 32f, 0f, i * 32f + 120f, h * 0.56f, paint)
            c.drawLine(i * 32f + 120f, 0f, i * 32f, h * 0.56f, paint)
        }
    }

    // -------------------------------------------------------------------------
    // 6. SPIDER-MAN (MILES MORALES) — Glossy black suit, red spider & red eyes
    // -------------------------------------------------------------------------
    fun createMilesSpiderFace(): Int = face(Color.rgb(18, 19, 24)) { c, w, h, cx ->
        drawWebGrid(c, w, h, Color.rgb(88, 92, 102), 2.0f)
        val paint = p()
        for (s in floatArrayOf(-1f, 1f)) {
            val eye = Path().apply {
                moveTo(cx + s * 6f, h * 0.56f)
                quadTo(cx + s * 28f, h * 0.26f, cx + s * 40f, h * 0.36f)
                quadTo(cx + s * 42f, h * 0.62f, cx + s * 6f, h * 0.56f)
                close()
            }
            paint.style = Paint.Style.FILL; paint.color = Color.WHITE; c.drawPath(eye, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 6.2f; paint.color = Color.rgb(218, 32, 32); c.drawPath(eye, paint)
        }
    }

    fun createMilesSpiderBody(): Int = dualBody(
        Color.rgb(18, 19, 24),
        drawFront = { c, w, h ->
            val paint = p()
            // Bold crimson shoulder collar V framing center red spider
            paint.color = Color.rgb(214, 34, 30)
            c.drawPath(Path().apply { moveTo(w * 0.08f, 0f); lineTo(w * 0.32f, 0f); lineTo(w * 0.24f, h * 0.36f); lineTo(w * 0.06f, h * 0.22f); close() }, paint)
            c.drawPath(Path().apply { moveTo(w * 0.92f, 0f); lineTo(w * 0.68f, 0f); lineTo(w * 0.76f, h * 0.36f); lineTo(w * 0.94f, h * 0.22f); close() }, paint)
            // Center bold red spider
            c.drawPath(Path().apply { moveTo(w * 0.50f, h * 0.22f); lineTo(w * 0.58f, h * 0.40f); lineTo(w * 0.50f, h * 0.66f); lineTo(w * 0.42f, h * 0.40f); close() }, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 5f
            for (s in floatArrayOf(-1f, 1f)) {
                c.drawLine(w * 0.50f, h * 0.34f, w * (0.50f + s * 0.16f), h * 0.20f, paint)
                c.drawLine(w * 0.50f, h * 0.40f, w * (0.50f + s * 0.20f), h * 0.36f, paint)
                c.drawLine(w * 0.50f, h * 0.46f, w * (0.50f + s * 0.18f), h * 0.60f, paint)
            }
            // Subtle silver web trim edges
            paint.strokeWidth = 2.6f; paint.color = Color.rgb(122, 128, 140)
            c.drawLine(w * 0.24f, h * 0.36f, w * 0.50f, h * 0.90f, paint)
            c.drawLine(w * 0.76f, h * 0.36f, w * 0.50f, h * 0.90f, paint)
        }
    )

    fun createMilesSpiderLegs(): Int = dualLegs(Color.rgb(18, 19, 24), Color.rgb(16, 17, 22))

    // -------------------------------------------------------------------------
    // 7. DOCTOR STRANGE — Navy tunic, red trim, Eye of Agamotto & goatee
    // -------------------------------------------------------------------------
    fun createStrangeFace(): Int = face(Color.rgb(234, 194, 158)) { c, _, h, cx ->
        drawClassicMinifigEyes(c, cx, h)
        val paint = p().apply { color = Color.rgb(24, 24, 28) }
        // Iconic neat goatee & mustache
        c.drawRect(cx - 20f, h * 0.61f, cx + 20f, h * 0.66f, paint)
        c.drawPath(Path().apply { moveTo(cx - 22f, h * 0.66f); lineTo(cx + 22f, h * 0.66f); lineTo(cx + 16f, h * 0.81f); lineTo(cx - 16f, h * 0.81f); close() }, paint)
        paint.color = Color.rgb(245, 246, 248); paint.strokeWidth = 4f; paint.style = Paint.Style.STROKE
        c.drawLine(cx - 11f, h * 0.69f, cx + 11f, h * 0.69f, paint)
    }

    fun createStrangeBody(): Int = dualBody(
        Color.rgb(16, 48, 96),
        drawFront = { c, w, h ->
            val paint = p()
            // Lighter blue layered tunic folds + crimson edging
            paint.color = Color.rgb(24, 88, 166)
            c.drawPath(Path().apply { moveTo(w * 0.24f, 0f); lineTo(w * 0.76f, 0f); lineTo(w * 0.86f, h * 0.72f); lineTo(w * 0.14f, h * 0.72f); close() }, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 4.8f; paint.color = Color.rgb(186, 36, 32)
            c.drawLine(w * 0.26f, 0f, w * 0.68f, h * 0.70f, paint)
            c.drawLine(w * 0.74f, 0f, w * 0.32f, h * 0.70f, paint)
            // Golden Eye of Agamotto medallion
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(232, 186, 38)
            c.drawCircle(w * 0.50f, h * 0.22f, 22f, paint)
            paint.color = Color.rgb(14, 178, 86)
            c.drawCircle(w * 0.50f, h * 0.22f, 8f, paint)
            // Brown mystic sash belt + gold Sling Ring buckle
            paint.color = Color.rgb(102, 56, 26)
            c.drawRect(0f, h * 0.68f, w, h * 0.88f, paint)
            paint.color = Color.rgb(232, 186, 38)
            c.drawCircle(w * 0.28f, h * 0.78f, 12f, paint)
            c.drawCircle(w * 0.68f, h * 0.78f, 11f, paint)
        }
    )

    fun createStrangeLegs(): Int = dualLegs(Color.rgb(16, 48, 96), Color.rgb(18, 22, 30), 0.66f)

    // -------------------------------------------------------------------------
    // 8. KANG — Blue face, magenta helmet, emerald zigzag tunic & purple boots
    // -------------------------------------------------------------------------
    fun createKangFace(): Int = face(Color.rgb(52, 134, 188)) { c, w, h, cx ->
        val paint = p()
        // Outer magenta helmet cheek frame framing blue rectangular face opening
        paint.color = Color.rgb(166, 36, 132)
        c.drawRect(0f, 0f, w * 0.28f, h, paint)
        c.drawRect(w * 0.72f, 0f, w, h, paint)
        c.drawRect(0f, 0f, w, h * 0.22f, paint)
        c.drawRect(0f, h * 0.84f, w, h, paint)
        // Intense glowing pinkish-white eyes & black brows
        for (s in floatArrayOf(-1f, 1f)) {
            val ex = cx + s * 20f
            paint.color = Color.rgb(16, 18, 28); c.drawCircle(ex, h * 0.48f, 10f, paint)
            paint.color = Color.rgb(255, 198, 226); c.drawCircle(ex, h * 0.48f, 6.2f, paint)
            paint.strokeWidth = 4.2f; paint.style = Paint.Style.STROKE; paint.color = Color.rgb(18, 22, 34)
            c.drawLine(ex - s * 10f, h * 0.36f, ex + s * 10f, h * 0.41f, paint)
            paint.style = Paint.Style.FILL
        }
        // Subtle smirk line
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.2f; paint.color = Color.rgb(18, 24, 42)
        c.drawArc(RectF(cx - 18f, h * 0.58f, cx + 18f, h * 0.68f), 15f, 150f, false, paint)
    }

    fun createKangBody(): Int = dualBody(
        Color.rgb(28, 168, 56),
        drawFront = { c, w, h ->
            val paint = p().apply { color = Color.rgb(16, 118, 38); strokeWidth = 3.6f; style = Paint.Style.STROKE }
            // Clean emerald zigzag chevron tunic pattern keeping (0.02, 0.02) solid emerald
            for (r in 1..7) {
                val y = r * (h / 8f)
                val zz = Path().apply {
                    moveTo(0f, y)
                    var x = 0f
                    var up = true
                    while (x <= w) {
                        x += 18f
                        lineTo(x, y + if (up) -7f else 7f)
                        up = !up
                    }
                }
                c.drawPath(zz, paint)
            }
            // Iconic magenta-purple chest collar, center stripe & tech belt
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(168, 38, 134)
            c.drawArc(RectF(w * 0.16f, -38f, w * 0.84f, 56f), 0f, 180f, true, paint)
            c.drawRect(w * 0.39f, 0f, w * 0.61f, h, paint)
            c.drawRect(0f, h * 0.66f, w, h * 0.86f, paint)
            paint.style = Paint.Style.STROKE; paint.color = Color.rgb(66, 14, 54); paint.strokeWidth = 3f
            c.drawRect(w * 0.39f, 0f, w * 0.61f, h * 0.66f, paint)
            c.drawRect(0f, h * 0.66f, w, h * 0.86f, paint)
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(42, 54, 78)
            c.drawRect(w * 0.42f, h * 0.70f, w * 0.58f, h * 0.82f, paint)
        }
    )

    fun createKangLegs(): Int = dualLegs(Color.rgb(22, 166, 56), Color.rgb(168, 38, 134), 0.50f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(92, 14, 72); strokeWidth = 3f; style = Paint.Style.STROKE }
        for (i in 1..7) c.drawLine(w * (i / 8f), h * 0.52f, w * (i / 8f), h, paint)
    }

    // -------------------------------------------------------------------------
    // 9. NIGHTCRAWLER — Blue tribal face, yellow eyes, black/red X-Men suit
    // -------------------------------------------------------------------------
    fun createNightcrawlerFace(): Int = face(Color.rgb(22, 108, 206)) { c, _, h, cx ->
        val paint = p().apply { color = Color.rgb(10, 44, 108); strokeWidth = 3.2f; style = Paint.Style.STROKE }
        // Delicate blue tribal swirls across cheeks & brow
        c.drawArc(RectF(cx - 42f, h * 0.30f, cx - 14f, h * 0.64f), 90f, 180f, false, paint)
        c.drawArc(RectF(cx + 14f, h * 0.30f, cx + 42f, h * 0.64f), -90f, 180f, false, paint)
        c.drawLine(cx - 10f, h * 0.24f, cx + 10f, h * 0.24f, paint)
        // Bright glowing round yellow eyes
        paint.style = Paint.Style.FILL; paint.color = Color.rgb(12, 14, 20)
        c.drawCircle(cx - 20f, h * 0.48f, 11f, paint); c.drawCircle(cx + 20f, h * 0.48f, 11f, paint)
        paint.color = Color.rgb(255, 224, 38)
        c.drawCircle(cx - 20f, h * 0.48f, 7.6f, paint); c.drawCircle(cx + 20f, h * 0.48f, 7.6f, paint)
        // Friendly smirk
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.4f; paint.color = Color.rgb(14, 18, 26)
        c.drawArc(RectF(cx - 20f, h * 0.58f, cx + 20f, h * 0.70f), 15f, 150f, false, paint)
    }

    fun createNightcrawlerBody(): Int = dualBody(
        Color.rgb(18, 20, 24),
        drawFront = { c, w, h ->
            val paint = p().apply { style = Paint.Style.STROKE; strokeWidth = 5f; color = Color.rgb(192, 198, 208) }
            // Silver jacket lapel V lines
            c.drawLine(w * 0.24f, 0f, w * 0.50f, h * 0.44f, paint)
            c.drawLine(w * 0.76f, 0f, w * 0.50f, h * 0.44f, paint)
            c.drawLine(w * 0.50f, h * 0.44f, w * 0.50f, h, paint)
            // Crisp crimson side chevrons
            paint.color = Color.rgb(220, 32, 32); paint.strokeWidth = 6f
            c.drawLine(0f, h * 0.26f, w * 0.26f, h * 0.52f, paint)
            c.drawLine(w * 0.26f, h * 0.52f, 0f, h * 0.78f, paint)
            c.drawLine(w, h * 0.26f, w * 0.74f, h * 0.52f, paint)
            c.drawLine(w * 0.74f, h * 0.52f, w, h * 0.78f, paint)
            // Red X accent near bottom zipper
            paint.style = Paint.Style.FILL
            c.drawPath(Path().apply { moveTo(w * 0.42f, h * 0.88f); lineTo(w * 0.58f, h * 0.88f); lineTo(w * 0.50f, h * 0.74f); close() }, paint)
        }
    )

    fun createNightcrawlerLegs(): Int = dualLegs(Color.rgb(18, 20, 24), Color.rgb(14, 15, 18), 0.70f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(126, 62, 24) }
        c.drawRect(w * 0.36f, 0f, w * 0.64f, h * 0.56f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.rgb(176, 182, 192)
        c.drawLine(0f, h * 0.70f, w, h * 0.70f, paint)
    }

    // -------------------------------------------------------------------------
    // 10. MYSTIQUE (MISTIC) — Cobalt spotted skin, skull tiara, sleek white suit
    // -------------------------------------------------------------------------
    fun createMystiqueFace(): Int = face(Color.rgb(22, 108, 202)) { c, _, h, cx ->
        val paint = p()
        // Cheek scale dots
        paint.color = Color.rgb(10, 46, 106)
        for (i in 0..7) {
            val ox = (if (i % 2 == 0) 26f else 34f)
            val oy = h * (0.44f + (i / 2) * 0.08f)
            c.drawCircle(cx - ox, oy, 4.0f, paint)
            c.drawCircle(cx + ox, oy, 4.0f, paint)
        }
        // Iconic white forehead skull tiara band seated cleanly below auburn hairline
        paint.color = Color.WHITE
        c.drawRect(cx - 32f, h * 0.28f, cx + 32f, h * 0.33f, paint)
        c.drawCircle(cx, h * 0.305f, 10.5f, paint)
        paint.color = Color.rgb(16, 18, 24)
        c.drawCircle(cx - 3.5f, h * 0.295f, 2.6f, paint)
        c.drawCircle(cx + 3.5f, h * 0.295f, 2.6f, paint)
        // Bright yellow eyes
        c.drawCircle(cx - 20f, h * 0.48f, 10.5f, paint); c.drawCircle(cx + 20f, h * 0.48f, 10.5f, paint)
        paint.color = Color.rgb(255, 224, 38)
        c.drawCircle(cx - 20f, h * 0.48f, 7.2f, paint); c.drawCircle(cx + 20f, h * 0.48f, 7.2f, paint)
        // Dark blue lips smirk
        paint.color = Color.rgb(14, 36, 72)
        c.drawArc(RectF(cx - 18f, h * 0.60f, cx + 18f, h * 0.71f), 10f, 160f, false, paint)
    }

    fun createMystiqueBody(): Int = dualBody(
        Color.rgb(244, 246, 250),
        drawFront = { c, w, h ->
            val paint = p()
            // Subtle silver-grey bodysuit contour lines
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.rgb(162, 170, 182)
            c.drawLine(w * 0.22f, 0f, w * 0.40f, h * 0.72f, paint)
            c.drawLine(w * 0.78f, 0f, w * 0.60f, h * 0.72f, paint)
            // Purple chest diamond jewel
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(112, 42, 182)
            c.drawPath(Path().apply { moveTo(w * 0.50f, h * 0.08f); lineTo(w * 0.61f, h * 0.22f); lineTo(w * 0.50f, h * 0.36f); lineTo(w * 0.39f, h * 0.22f); close() }, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f; paint.color = Color.rgb(20, 22, 30)
            c.drawPath(Path().apply { moveTo(w * 0.50f, h * 0.08f); lineTo(w * 0.61f, h * 0.22f); lineTo(w * 0.50f, h * 0.36f); lineTo(w * 0.39f, h * 0.22f); close() }, paint)
            // Dark grey belt with red X emblem buckle
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(74, 80, 92)
            c.drawRect(0f, h * 0.76f, w, h * 0.92f, paint)
            paint.color = Color.rgb(220, 32, 38)
            c.drawCircle(w * 0.50f, h * 0.84f, 18f, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 4.5f; paint.color = Color.rgb(18, 20, 26)
            c.drawLine(w * 0.42f, h * 0.76f, w * 0.58f, h * 0.92f, paint)
            c.drawLine(w * 0.58f, h * 0.76f, w * 0.42f, h * 0.92f, paint)
        }
    )

    fun createMystiqueLegs(): Int = dualLegs(Color.rgb(244, 246, 250), Color.rgb(232, 236, 242), 0.70f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(156, 164, 176); strokeWidth = 3f; style = Paint.Style.STROKE }
        c.drawLine(w * 0.32f, 0f, w * 0.32f, h * 0.72f, paint)
        c.drawLine(w * 0.68f, 0f, w * 0.68f, h * 0.72f, paint)
    }

    // -------------------------------------------------------------------------
    // 11. SHURI — Black Panther vibranium black/silver/gold suit
    // -------------------------------------------------------------------------
    fun createShuriFace(): Int = face(Color.rgb(18, 19, 24)) { c, _, h, cx ->
        val paint = p().apply { color = Color.rgb(218, 182, 72); strokeWidth = 3.2f; style = Paint.Style.STROKE }
        // Gold-silver tribal panther helmet markings
        c.drawPath(Path().apply { moveTo(cx, h * 0.22f); lineTo(cx - 28f, h * 0.38f); lineTo(cx - 24f, h * 0.68f); lineTo(cx, h * 0.80f); lineTo(cx + 24f, h * 0.68f); lineTo(cx + 28f, h * 0.38f); close() }, paint)
        // Glowing fierce white-silver panther eye slits
        paint.style = Paint.Style.FILL; paint.color = Color.rgb(240, 246, 255)
        for (s in floatArrayOf(-1f, 1f)) {
            c.drawPath(Path().apply {
                moveTo(cx + s * 6f, h * 0.50f)
                lineTo(cx + s * 31f, h * 0.42f)
                lineTo(cx + s * 28f, h * 0.53f)
                close()
            }, paint)
        }
        // Subtle silver snout lines
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.6f; paint.color = Color.rgb(164, 172, 188)
        c.drawLine(cx - 12f, h * 0.68f, cx + 12f, h * 0.68f, paint)
    }

    fun createShuriBody(): Int = dualBody(
        Color.rgb(18, 19, 24),
        drawFront = { c, w, h ->
            val paint = p().apply { style = Paint.Style.STROKE; strokeWidth = 5f }
            // Intricate metallic gold & silver vibranium claw necklace
            paint.color = Color.rgb(218, 182, 72)
            c.drawArc(RectF(w * 0.14f, -20f, w * 0.86f, h * 0.56f), 15f, 150f, false, paint)
            paint.color = Color.rgb(182, 190, 204); paint.strokeWidth = 3.5f
            c.drawArc(RectF(w * 0.22f, 0f, w * 0.78f, h * 0.46f), 15f, 150f, false, paint)
            // Gold geometric chest & waist lines
            paint.color = Color.rgb(218, 182, 72)
            c.drawLine(w * 0.50f, h * 0.36f, w * 0.50f, h * 0.90f, paint)
            c.drawLine(w * 0.24f, h * 0.60f, w * 0.48f, h * 0.78f, paint)
            c.drawLine(w * 0.76f, h * 0.60f, w * 0.52f, h * 0.78f, paint)
        }
    )

    fun createShuriLegs(): Int = dualLegs(Color.rgb(18, 19, 24), Color.rgb(14, 15, 18), 0.70f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(218, 182, 72); strokeWidth = 3.2f; style = Paint.Style.STROKE }
        c.drawLine(w * 0.28f, h * 0.20f, w * 0.18f, h * 0.80f, paint)
        c.drawLine(w * 0.72f, h * 0.20f, w * 0.82f, h * 0.80f, paint)
    }
}
