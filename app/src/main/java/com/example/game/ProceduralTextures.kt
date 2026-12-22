package com.example.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.R
import kotlin.random.Random

object ProceduralTextures {

    fun loadTexture(bitmap: Bitmap, repeat: Boolean = true): Int {
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        val id = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        if (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
        return id
    }

    fun loadPlanetTexture(context: Context): Int {
        return try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            val raw = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.img_incursion_planet_1797732193290,
                opts
            )
            if (raw != null) {
                val scaled = Bitmap.createScaledBitmap(raw, 1024, 512, true)
                if (scaled !== raw) raw.recycle()
                loadTexture(scaled, repeat = true)
            } else {
                createFallbackPlanetTexture()
            }
        } catch (_: Throwable) {
            createFallbackPlanetTexture()
        }
    }

    private fun createFallbackPlanetTexture(): Int {
        val bmp = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(20, 48, 62))
        val crack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 214, 148)
            strokeWidth = 6f
            style = Paint.Style.STROKE
        }
        c.drawLine(0f, 128f, 512f, 110f, crack)
        c.drawLine(140f, 0f, 220f, 256f, crack)
        return loadTexture(bmp, repeat = true)
    }

    /** Desolated cracked skyscraper facade with soot, shattered windows, and sparse emergency glow */
    fun createBuildingTexture(style: Int): Int {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(101 + style * 37)

        val baseTop = if (style == 1) Color.rgb(36, 44, 56) else Color.rgb(86, 82, 80)
        val baseBot = if (style == 1) Color.rgb(22, 26, 34) else Color.rgb(52, 48, 46)
        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, size.toFloat(), baseTop, baseBot, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Subtle concrete horizontal slabs & weathering
        val slabPaint = Paint().apply { color = Color.argb(65, 20, 18, 18) }
        val cols = if (style == 1) 8 else 6
        val rows = 10
        val cellW = size.toFloat() / cols
        val cellH = size.toFloat() / rows

        val winPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (r in 0 until rows) {
            c.drawRect(0f, r * cellH, size.toFloat(), r * cellH + 4f, slabPaint)
            for (col in 0 until cols) {
                val padX = if (style == 1) 5f else 10f
                val padY = if (style == 1) 7f else 11f
                val left = col * cellW + padX
                val top = r * cellH + padY
                val right = (col + 1) * cellW - padX
                val bottom = (r + 1) * cellH - padY

                val state = rng.nextFloat()
                winPaint.color = when {
                    state < 0.10f -> Color.rgb(235, 165, 72) // emergency amber light
                    state < 0.14f -> Color.rgb(42, 204, 152) // eerie incursion reflection
                    state < 0.42f -> Color.rgb(18, 22, 28)   // shattered black void
                    else -> if (style == 1) Color.rgb(52, 74, 96) else Color.rgb(58, 66, 76)
                }
                c.drawRect(left, top, right, bottom, winPaint)

                // Diagonal crack / reflection on intact panes
                if (state >= 0.42f) {
                    val streak = Paint().apply {
                        color = Color.argb(45, 210, 225, 240)
                        strokeWidth = 2f
                    }
                    c.drawLine(left + 3f, bottom - 3f, right - 6f, top + 4f, streak)
                }
            }
        }

        // Scorch/dust streaks and cracks
        val crackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 14, 12, 12)
            strokeWidth = 3f
            this.style = Paint.Style.STROKE
        }
        repeat(10) {
            val sx = rng.nextFloat() * size
            val sy = rng.nextFloat() * size
            val p = Path().apply {
                moveTo(sx, sy)
                var cx = sx; var cy = sy
                repeat(4) {
                    cx += (rng.nextFloat() - 0.5f) * 48f
                    cy += rng.nextFloat() * 55f
                    lineTo(cx, cy)
                }
            }
            c.drawPath(p, crackPaint)
        }
        val dirtPaint = Paint().apply { color = Color.argb(55, 26, 18, 16) }
        repeat(18) {
            val dx = rng.nextFloat() * size
            val dw = 20f + rng.nextFloat() * 55f
            c.drawRect(dx, 0f, dx + dw, 80f + rng.nextFloat() * 220f, dirtPaint)
        }

        return loadTexture(bmp, repeat = true)
    }

    /** Cracked destroyed asphalt city avenue texture */
    fun createStreetTexture(): Int {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(77)

        c.drawColor(Color.rgb(42, 42, 46))
        val grain = Paint()
        repeat(900) {
            val v = 28 + rng.nextInt(46)
            grain.color = Color.argb(95, v + rng.nextInt(8), v, v + rng.nextInt(6))
            val rx = rng.nextFloat() * size
            val ry = rng.nextFloat() * size
            val rr = 2f + rng.nextFloat() * 8f
            c.drawRect(rx, ry, rx + rr, ry + rr, grain)
        }

        // Dust / ash drifts across the asphalt
        val dust = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(24) {
            dust.color = Color.argb(40, 128, 102, 88)
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, 24f + rng.nextFloat() * 64f, dust)
        }

        // Worn faded yellow center lines
        val lane = Paint().apply { color = Color.argb(145, 198, 158, 56) }
        for (i in 0 until 4) {
            val y = i * 128f + 16f
            c.drawRect(246f, y, 266f, y + 68f, lane)
        }

        // Sidewalk curb lines
        val curb = Paint().apply { color = Color.argb(115, 126, 128, 134) }
        c.drawRect(0f, 0f, 18f, size.toFloat(), curb)
        c.drawRect(size - 18f, 0f, size.toFloat(), size.toFloat(), curb)

        // Asphalt cracks
        val crack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 16, 15, 18)
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        repeat(16) {
            val p = Path()
            var cx = rng.nextFloat() * size
            var cy = rng.nextFloat() * size
            p.moveTo(cx, cy)
            repeat(5) {
                cx += (rng.nextFloat() - 0.5f) * 70f
                cy += (rng.nextFloat() - 0.5f) * 70f
                p.lineTo(cx, cy)
            }
            c.drawPath(p, crack)
        }

        return loadTexture(bmp, repeat = true)
    }

    /**
     * Minifigure Spider-Man 1024x512 Torso Atlas matching the exact 4-angle reference:
     * Left half [0..512]: Front crimson webbed V-panel, small sharp black chest spider, navy side panels & belt trim.
     * Right half [512..1024]: Back deep midnight navy panel, crimson collar/waist webbing & big red geometric spider.
     */
    fun createSpiderSuitRedTexture(): Int {
        val w = 1024
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val crimson = Color.rgb(198, 18, 34)
        val darkCrimson = Color.rgb(142, 12, 26)
        val navy = Color.rgb(16, 30, 62)
        val black = Color.rgb(14, 14, 18)

        // Base fill: glossy crimson (ensures corner [0.02,0.02] used by torso sides is pure crimson!)
        c.drawColor(crimson)

        val blackLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = black
            strokeWidth = 5.5f
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
        }
        val boldBlack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = black
            strokeWidth = 10f
            style = Paint.Style.STROKE
        }
        val navyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navy; style = Paint.Style.FILL }
        val redFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; style = Paint.Style.FILL }
        val darkRedFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkCrimson; style = Paint.Style.FILL }

        // --- LEFT HALF: FRONT CHEST (x = 0..512) ---
        val fcx = 256f
        // Deep navy side armor panels flanking the crimson V-chest
        val leftNavy = Path().apply {
            moveTo(0f, 118f); lineTo(148f, 118f); lineTo(205f, 360f)
            lineTo(256f, 446f); lineTo(0f, 512f); close()
        }
        val rightNavy = Path().apply {
            moveTo(512f, 118f); lineTo(364f, 118f); lineTo(307f, 360f)
            lineTo(256f, 446f); lineTo(512f, 512f); close()
        }
        c.drawPath(leftNavy, navyFill)
        c.drawPath(rightNavy, navyFill)

        // Thin crimson piping stripes along navy flanks
        val redPipe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimson
            strokeWidth = 8f
            style = Paint.Style.STROKE
        }
        c.drawLine(36f, 512f, 134f, 150f, redPipe)
        c.drawLine(476f, 512f, 378f, 150f, redPipe)
        c.drawLine(98f, 452f, 200f, 392f, redPipe)
        c.drawLine(414f, 452f, 312f, 392f, redPipe)

        // Crimson center chest V-panel on top
        val chestV = Path().apply {
            moveTo(106f, 0f); lineTo(406f, 0f); lineTo(368f, 224f)
            lineTo(256f, 446f); lineTo(144f, 224f); close()
        }
        c.drawPath(chestV, redFill)
        c.drawPath(chestV, boldBlack)

        // Crisp black webbing clipped to front crimson chest V
        c.save()
        c.clipPath(chestV)
        for (i in -4..4) {
            c.drawLine(fcx, 20f, fcx + i * 52f, 460f, blackLine)
        }
        for (row in 1..6) {
            val ry = row * 68f
            c.drawArc(fcx - row * 48f, ry - 40f, fcx + row * 48f, ry + 54f, 10f, 160f, false, blackLine)
        }
        c.restore()

        // Bold angled black/crimson belt hash accents near waist
        for (side in intArrayOf(-1, 1)) {
            c.drawLine(fcx + side * 14f, 434f, fcx + side * 224f, 312f, boldBlack)
            for (k in 0..4) {
                val t = k * 0.2f
                val bx = fcx + side * (22f + t * 185f)
                val by = 426f - t * 108f
                c.drawLine(bx, by - 16f, bx + side * 12f, by + 22f, blackLine)
            }
        }
        // Bottom waist shadow band
        c.drawRect(0f, 476f, 512f, 512f, Paint().apply { color = black })

        // Sharp iconic small black front chest spider emblem
        drawMinifigFrontSpider(c, fcx, 205f, 56f)

        // --- RIGHT HALF: BACK PANEL (x = 512..1024) ---
        val bcx = 768f
        c.drawRect(512f, 0f, 1024f, 512f, navyFill)

        // Crimson upper collar yoke on back
        val backTop = Path().apply {
            moveTo(512f, 0f); lineTo(1024f, 0f); lineTo(1024f, 122f)
            lineTo(bcx, 42f); lineTo(512f, 122f); close()
        }
        c.drawPath(backTop, redFill)
        c.drawPath(backTop, boldBlack)
        c.save()
        c.clipPath(backTop)
        for (i in -5..5) {
            c.drawLine(bcx + i * 48f, 0f, bcx + i * 56f, 140f, blackLine)
        }
        c.drawLine(512f, 44f, 1024f, 44f, blackLine)
        c.drawLine(512f, 82f, 1024f, 82f, blackLine)
        c.restore()

        // Thin crimson piping borders along back edges
        c.drawRect(512f, 0f, 534f, 512f, redFill)
        c.drawRect(1002f, 0f, 1024f, 512f, redFill)
        // Navy shoulder seam chevrons
        val chevron = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; strokeWidth = 10f; style = Paint.Style.STROKE }
        c.drawLine(534f, 185f, bcx, 96f, chevron)
        c.drawLine(1002f, 185f, bcx, 96f, chevron)
        c.drawLine(534f, 200f, bcx, 112f, boldBlack)
        c.drawLine(1002f, 200f, bcx, 112f, boldBlack)

        // Lower crimson webbed waistband on back
        c.drawRect(512f, 412f, 1024f, 492f, darkRedFill)
        c.drawRect(512f, 412f, 1024f, 422f, Paint().apply { color = black })
        c.drawLine(512f, 452f, 1024f, 452f, blackLine)
        for (i in 0..8) {
            val wx = 512f + i * 64f
            c.drawLine(wx, 412f, wx, 492f, blackLine)
        }
        c.drawRect(512f, 488f, 1024f, 512f, Paint().apply { color = black })

        // Iconic large geometric red spider emblem on back!
        drawMinifigBackSpider(c, bcx, 266f, 108f)

        return loadTexture(bmp, repeat = false)
    }

    /** Deep midnight navy textured panels (kept for compatibility with other parts) */
    fun createSpiderSuitBlueTexture(): Int {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(16, 30, 62))
        return loadTexture(bmp, repeat = true)
    }

    /** Minifigure arm texture: glossy crimson upper arm with black webbing & black/navy lower cuff + red band */
    fun createMinifigArmTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(198, 18, 34))
        val web = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 16, 20)
            strokeWidth = 5f
            style = Paint.Style.STROKE
        }
        for (i in 0..6) {
            val x = i * (size / 6f)
            c.drawLine(x, 0f, x, size * 0.72f, web)
        }
        for (j in 1..4) {
            val y = j * 42f
            c.drawLine(0f, y, size.toFloat(), y, web)
        }
        // Navy/black forearm cuff trim with thin red ring
        c.drawRect(0f, size * 0.68f, size.toFloat(), size.toFloat(), Paint().apply { color = Color.rgb(16, 28, 56) })
        c.drawRect(0f, size * 0.76f, size.toFloat(), size * 0.83f, Paint().apply { color = Color.rgb(204, 22, 38) })
        c.drawRect(0f, size * 0.66f, size.toFloat(), size * 0.70f, Paint().apply { color = Color.rgb(12, 12, 16) })
        return loadTexture(bmp, repeat = true)
    }

    /**
     * 512x256 Minifigure Leg Atlas matching exact front/back reference:
     * Left half [0..256]: Front navy thigh, crisp black/red knee trim, glossy crimson boot.
     * Right half [256..512]: Back navy thigh with 2 recessed circular sockets, red heel with cavity.
     */
    fun createMinifigLegAtlasTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val navy = Color.rgb(16, 30, 62)
        val crimson = Color.rgb(190, 14, 28)
        val black = Color.rgb(14, 14, 18)

        // Upper navy thighs (ensure corner [0.02,0.04] is pure navy!)
        c.drawColor(navy)
        // Lower crimson boots (ensure corner [0.02,0.96] is pure crimson!)
        c.drawRect(0f, h * 0.58f, w.toFloat(), h.toFloat(), Paint().apply { color = crimson })

        // --- FRONT HALF (x = 0..256) ---
        val fTrim = Paint().apply { color = black }
        val rTrim = Paint().apply { color = crimson }
        // Crisp thigh/belt crease line
        c.drawRect(0f, 36f, 256f, 44f, fTrim)
        // Angled knee tactical lines matching screenshot 1
        val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(42, 74, 126); strokeWidth = 4f }
        c.drawLine(18f, 92f, 238f, 70f, lineP)
        c.drawRect(0f, h * 0.50f, 256f, h * 0.59f, fTrim)
        c.drawRect(0f, h * 0.55f, 256f, h * 0.59f, rTrim)
        c.drawRect(0f, h * 0.58f, 256f, h * 0.62f, fTrim)

        // --- BACK HALF (x = 256..512) ---
        // Recessed dark circular thigh socket pin hole (matching screenshot 3!)
        val holeOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(10, 14, 24) }
        val holeInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 48, 78); style = Paint.Style.STROKE; strokeWidth = 5f }
        c.drawCircle(384f, 66f, 38f, holeOuter)
        c.drawCircle(384f, 66f, 32f, holeInner)
        c.drawRect(366f, 48f, 402f, 84f, Paint().apply { color = Color.rgb(6, 10, 18) })
        // Black band above heel
        c.drawRect(256f, h * 0.52f, 512f, h * 0.59f, fTrim)
        // Recessed circular cavity on back of red heel
        val heelDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(138, 10, 20) }
        val heelRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(102, 6, 14); style = Paint.Style.STROKE; strokeWidth = 6f }
        c.drawCircle(384f, 204f, 44f, heelDark)
        c.drawCircle(384f, 204f, 44f, heelRing)

        return loadTexture(bmp, repeat = false)
    }

    /** Minifigure head mask texture: 360-degree black webbing + sharp white-blue lenses on front (+Z, u=0.5) */
    fun createSpiderMaskTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Glossy metallic crimson base
        c.drawColor(Color.rgb(202, 22, 38))

        val cx = w * 0.5f
        val cy = h * 0.45f

        val webBlack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 14, 18)
            strokeWidth = 3.8f
            style = Paint.Style.STROKE
        }

        // Clean horizontal wrapping web rings across back & sides
        for (row in 1..4) {
            val ry = 46f + row * 38f
            c.drawLine(0f, ry, w.toFloat(), ry, webBlack)
        }
        // Clean vertical wrapping web ribs on back & sides
        for (i in 0..12) {
            val vx = i * (w.toFloat() / 12f)
            c.drawLine(vx, 34f, vx, h - 18f, webBlack)
        }

        // Radial front face webs converging between the brow
        val faceMask = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(202, 22, 38) }
        c.drawCircle(cx, cy, 88f, faceMask)
        val rays = 14
        for (i in 0 until rays) {
            val angle = i * (2.0 * Math.PI / rays)
            val ex = cx + Math.cos(angle).toFloat() * 102f
            val ey = cy + Math.sin(angle).toFloat() * 88f
            c.drawLine(cx, cy, ex, ey, webBlack)
        }
        for (r in 1..4) {
            c.drawCircle(cx, cy, r * 24f, webBlack)
        }

        // Expressive sharp angled minifigure white-blue lenses with bold black outlines
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 14, 18)
            style = Paint.Style.FILL
        }
        val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(218, 240, 255)
            style = Paint.Style.FILL
        }

        val leftFrame = Path().apply {
            moveTo(cx - 10f, cy + 12f)
            lineTo(cx - 58f, cy - 16f)
            quadTo(cx - 46f, cy + 22f, cx - 10f, cy + 12f)
            close()
        }
        val leftLens = Path().apply {
            moveTo(cx - 16f, cy + 7f)
            lineTo(cx - 48f, cy - 8f)
            quadTo(cx - 39f, cy + 14f, cx - 16f, cy + 7f)
            close()
        }
        val rightFrame = Path().apply {
            moveTo(cx + 10f, cy + 12f)
            lineTo(cx + 58f, cy - 16f)
            quadTo(cx + 46f, cy + 22f, cx + 10f, cy + 12f)
            close()
        }
        val rightLens = Path().apply {
            moveTo(cx + 16f, cy + 7f)
            lineTo(cx + 48f, cy - 8f)
            quadTo(cx + 39f, cy + 14f, cx + 16f, cy + 7f)
            close()
        }
        c.drawPath(leftFrame, framePaint)
        c.drawPath(rightFrame, framePaint)
        c.drawPath(leftLens, lensPaint)
        c.drawPath(rightLens, lensPaint)

        // Subtle neck collar shading & top stud darkening
        c.drawRect(0f, 0f, w.toFloat(), 26f, Paint().apply { color = Color.rgb(176, 20, 38) })
        c.drawRect(0f, h - 24f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.rgb(162, 16, 30) })

        return loadTexture(bmp, repeat = false)
    }

    private fun drawMinifigFrontSpider(c: Canvas, cx: Float, cy: Float, s: Float) {
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 12, 16); style = Paint.Style.FILL }
        val leg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 12, 16)
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        c.drawOval(cx - s * 0.22f, cy - s * 0.26f, cx + s * 0.22f, cy - s * 0.02f, black)
        c.drawOval(cx - s * 0.28f, cy - s * 0.04f, cx + s * 0.28f, cy + s * 0.44f, black)
        for (dir in intArrayOf(-1, 1)) {
            val d = dir.toFloat()
            val legs = listOf(
                floatArrayOf(cx + d * 10f, cy - 10f, cx + d * 34f, cy - 30f, cx + d * 30f, cy - 58f),
                floatArrayOf(cx + d * 12f, cy - 2f, cx + d * 42f, cy - 16f, cx + d * 44f, cy - 38f),
                floatArrayOf(cx + d * 12f, cy + 8f, cx + d * 44f, cy + 14f, cx + d * 42f, cy + 40f),
                floatArrayOf(cx + d * 10f, cy + 16f, cx + d * 34f, cy + 32f, cx + d * 28f, cy + 58f)
            )
            for (l in legs) {
                val p = Path().apply { moveTo(l[0], l[1]); lineTo(l[2], l[3]); lineTo(l[4], l[5]) }
                c.drawPath(p, leg)
            }
        }
    }

    private fun drawMinifigBackSpider(c: Canvas, cx: Float, cy: Float, s: Float) {
        val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(208, 20, 32); style = Paint.Style.FILL }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 12, 16); strokeWidth = 10f; style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND
        }
        val legRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(208, 20, 32); strokeWidth = 16f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; style = Paint.Style.STROKE
        }
        val legBlk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 12, 16); strokeWidth = 24f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; style = Paint.Style.STROKE
        }
        for (dir in intArrayOf(-1, 1)) {
            val d = dir.toFloat()
            val legs = listOf(
                floatArrayOf(cx + d * 26f, cy - 22f, cx + d * 88f, cy - 52f, cx + d * 68f, cy - 96f),
                floatArrayOf(cx + d * 30f, cy - 6f, cx + d * 112f, cy - 24f, cx + d * 108f, cy - 56f),
                floatArrayOf(cx + d * 30f, cy + 12f, cx + d * 110f, cy + 28f, cx + d * 98f, cy + 62f),
                floatArrayOf(cx + d * 26f, cy + 28f, cx + d * 82f, cy + 62f, cx + d * 62f, cy + 98f)
            )
            for (l in legs) {
                val p = Path().apply { moveTo(l[0], l[1]); lineTo(l[2], l[3]); lineTo(l[4], l[5]) }
                c.drawPath(p, legBlk)
                c.drawPath(p, legRed)
            }
        }
        // Plump iconic rounded back spider body
        c.drawOval(cx - s * 0.36f, cy - s * 0.44f, cx + s * 0.36f, cy + s * 0.44f, outline)
        c.drawOval(cx - s * 0.36f, cy - s * 0.44f, cx + s * 0.36f, cy + s * 0.44f, red)
    }

    /**
     * Minifigure Wolverine 1024x512 Torso Atlas matching the exact 4-angle reference:
     * Identical golden-yellow suit with navy flanking stripes, muscular chest/abs linework,
     * 3 curved black tiger wedges per side, segmented dark utility belt & red/black X-buckle on front and back.
     * Corner (0.02, 0.02) stays solid golden-yellow so torso sides/top/bottom match cleanly!
     */
    fun createWolverineBodyTexture(): Int {
        val w = 1024
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val yellow = Color.rgb(232, 166, 12)
        c.drawColor(yellow)

        drawWolverineTorsoPanel(c, 0f, 512f, h.toFloat())
        drawWolverineTorsoPanel(c, 512f, 512f, h.toFloat())

        return loadTexture(bmp, repeat = false)
    }

    private fun drawWolverineTorsoPanel(c: Canvas, ox: Float, pw: Float, ph: Float) {
        val cx = ox + pw * 0.5f
        val navy = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 42, 68); style = Paint.Style.FILL }
        val yellowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(232, 166, 12); style = Paint.Style.FILL }
        val blackFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(16, 18, 22); style = Paint.Style.FILL }
        val blackStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 16, 20)
            strokeWidth = 6.5f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val thinBlack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 16, 20)
            strokeWidth = 4.5f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }

        // Bold dark navy flanking stripes angling slightly inward from shoulders to belt
        for (dir in intArrayOf(-1, 1)) {
            val d = dir.toFloat()
            val stripe = Path().apply {
                moveTo(cx + d * 88f, 16f)
                lineTo(cx + d * 194f, 16f)
                lineTo(cx + d * 224f, 366f)
                lineTo(cx + d * 94f, 366f)
                close()
            }
            c.drawPath(stripe, navy)
            c.drawPath(stripe, thinBlack)

            // Yellow pointed shoulder chevron wedge tucked inside top outer corner
            val spike = Path().apply {
                moveTo(cx + d * 136f, 14f)
                lineTo(cx + d * 184f, 14f)
                lineTo(cx + d * 172f, 92f)
                close()
            }
            c.drawPath(spike, yellowFill)
            c.drawPath(spike, thinBlack)

            // 3 iconic curved black-outlined yellow/black rib tiger slashes angling inward
            for (k in 0..2) {
                val yy = 196f + k * 42f
                val reach = if (k == 0) 92f else if (k == 1) 76f else 62f
                val slash = Path().apply {
                    moveTo(cx + d * 204f, yy - 8f)
                    lineTo(cx + d * (204f - reach), yy + 10f)
                    lineTo(cx + d * 208f, yy + 28f)
                    close()
                }
                c.drawPath(slash, yellowFill)
                c.drawPath(slash, blackStroke)
            }
            // Inner navy curved wedge accents right between ribs
            for (k in 0..1) {
                val yy = 212f + k * 40f
                val innerDash = Path().apply {
                    moveTo(cx + d * 116f, yy)
                    lineTo(cx + d * 86f, yy + 14f)
                    lineTo(cx + d * 112f, yy + 22f)
                    close()
                }
                c.drawPath(innerDash, navy)
            }
        }

        // Bold muscular chest / collar / abs linework matching the minifigure print
        val collar = Path().apply {
            moveTo(cx - 52f, 14f)
            quadTo(cx, 54f, cx + 52f, 14f)
        }
        c.drawPath(collar, blackStroke)
        val pec = Path().apply {
            moveTo(cx - 108f, 178f)
            quadTo(cx - 52f, 206f, cx, 184f)
            quadTo(cx + 52f, 206f, cx + 108f, 178f)
        }
        c.drawPath(pec, blackStroke)
        // Sternum & ab grid
        c.drawLine(cx, 126f, cx, 326f, blackStroke)
        c.drawLine(cx - 64f, 242f, cx + 64f, 242f, blackStroke)
        c.drawLine(cx - 56f, 294f, cx + 56f, 294f, blackStroke)
        val abLeft = Path().apply {
            moveTo(cx - 58f, 202f); quadTo(cx - 72f, 266f, cx - 50f, 336f)
        }
        val abRight = Path().apply {
            moveTo(cx + 58f, 202f); quadTo(cx + 72f, 266f, cx + 50f, 336f)
        }
        c.drawPath(abLeft, blackStroke)
        c.drawPath(abRight, blackStroke)

        // Detailed segmented charcoal utility belt with red/black X-Men buckle
        val beltTop = 342f
        val beltBot = 414f
        c.drawRect(ox + 18f, beltTop, ox + pw - 18f, beltBot, Paint().apply { color = Color.rgb(38, 42, 46) })
        c.drawRect(ox + 18f, beltTop, ox + pw - 18f, beltBot, blackStroke)
        val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 14, 18); strokeWidth = 5f }
        var tx = ox + 36f
        while (tx < ox + pw - 34f) {
            c.drawLine(tx, beltTop + 6f, tx, beltBot - 6f, tick)
            tx += 20f
        }
        // Circular silver/gray X-buckle housing
        val bcx = cx
        val bcy = (beltTop + beltBot) * 0.5f
        c.drawCircle(bcx, bcy, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 78, 84) })
        c.drawCircle(bcx, bcy, 44f, blackStroke)
        c.drawCircle(bcx, bcy, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(196, 22, 28) })
        c.drawCircle(bcx, bcy, 30f, thinBlack)
        val xPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 14, 18)
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(bcx - 19f, bcy - 19f, bcx + 19f, bcy + 19f, xPaint)
        c.drawLine(bcx + 19f, bcy - 19f, bcx - 19f, bcy + 19f, xPaint)

        // Two horizontal dark navy lower waist accents below the belt
        c.drawRect(ox + 34f, 440f, ox + 172f, 488f, navy)
        c.drawRect(ox + pw - 172f, 440f, ox + pw - 34f, 488f, navy)
        c.drawRect(ox + 18f, 434f, ox + pw - 18f, 494f, thinBlack)
    }

    /**
     * Unmasked Wolverine minifigure cylindrical head texture (u=0.5 faces +Z directly forward):
     * Warm peach skin, fierce scowling black eyebrows, eyes with white glints, cheek creases,
     * dotted black stubble goatee with grimacing frown, and wide black sideburns connecting to hairpiece.
     */
    fun createWolverineMaskTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val skin = Color.rgb(238, 194, 168)
        c.drawColor(skin)

        val blackFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 14, 18); style = Paint.Style.FILL }
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 250, 252); style = Paint.Style.FILL }
        val browPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 14, 18)
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(198, 140, 112)
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }

        val cx = w * 0.5f
        val cy = h * 0.50f

        // Wide black sideburns wrapping around both cheeks under the hairpiece
        for (dir in intArrayOf(-1, 1)) {
            val d = dir.toFloat()
            val sideburn = Path().apply {
                moveTo(cx + d * 48f, cy + 44f)
                lineTo(cx + d * 78f, cy - 58f)
                lineTo(cx + d * 124f, cy - 58f)
                lineTo(cx + d * 116f, cy + 50f)
                lineTo(cx + d * 56f, cy + 68f)
                close()
            }
            c.drawPath(sideburn, blackFill)
        }

        // Intense scowling black eyebrows angled down toward bridge of nose
        val lb = Path().apply {
            moveTo(cx - 42f, cy - 28f)
            lineTo(cx - 28f, cy - 36f)
            lineTo(cx - 8f, cy - 16f)
        }
        val rb = Path().apply {
            moveTo(cx + 42f, cy - 28f)
            lineTo(cx + 28f, cy - 36f)
            lineTo(cx + 8f, cy - 16f)
        }
        c.drawPath(lb, browPaint)
        c.drawPath(rb, browPaint)

        // Sharp round minifigure eyes with white highlight glint
        c.drawCircle(cx - 24f, cy - 11f, 8.5f, blackFill)
        c.drawCircle(cx + 24f, cy - 11f, 8.5f, blackFill)
        c.drawCircle(cx - 21.5f, cy - 13.5f, 2.8f, whiteFill)
        c.drawCircle(cx + 26.5f, cy - 13.5f, 2.8f, whiteFill)

        // Subtle cheekbone/scowl contour lines
        c.drawLine(cx - 44f, cy + 8f, cx - 34f, cy + 16f, linePaint)
        c.drawLine(cx + 44f, cy + 8f, cx + 34f, cy + 16f, linePaint)
        c.drawLine(cx - 10f, cy - 2f, cx + 10f, cy - 2f, linePaint)

        // Dotted black stubble goatee around mouth & chin
        val rng = Random(303)
        for (i in 0..85) {
            val sx = cx + (rng.nextFloat() - 0.5f) * 66f
            val sy = cy + 20f + rng.nextFloat() * 44f
            // Leave tiny center clean around teeth grin line
            if (kotlin.math.abs(sx - cx) < 20f && sy in (cy + 30f)..(cy + 40f)) continue
            c.drawCircle(sx, sy, 1.8f + rng.nextFloat() * 1.1f, blackFill)
        }

        // Determined grimacing frown mouth
        val mouth = Path().apply {
            moveTo(cx - 22f, cy + 37f)
            quadTo(cx, cy + 28f, cx + 22f, cy + 37f)
        }
        c.drawPath(mouth, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 14, 14)
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        })

        // Darken top neck band subtly
        c.drawRect(0f, 0f, w.toFloat(), 32f, blackFill)
        return loadTexture(bmp, repeat = false)
    }

    /**
     * Golden-yellow Wolverine minifigure 512x256 Leg Atlas:
     * Left half [0..256]: Front face with diagonal dark navy outer thigh triangle (mirrored cleanly for right leg).
     * Right half [256..512]: Back face with authentic recessed circular hip socket & heel cavity.
     */
    fun createWolverineLegAtlasTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val yellow = Color.rgb(232, 166, 12)
        val deepYellow = Color.rgb(198, 134, 8)
        val darkShadow = Color.rgb(142, 92, 6)
        val navy = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 42, 68); style = Paint.Style.FILL }
        val thinBlack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 18, 24)
            strokeWidth = 4f
            style = Paint.Style.STROKE
        }

        // Pure golden-yellow base (ensures corner samples stay yellow for sides, top, toe & sole!)
        c.drawColor(yellow)

        // --- LEFT HALF: FRONT LEG (x = 0..256) ---
        // Outer diagonal pointed dark-navy thigh wing (drawn on left edge; mirrored for right leg)
        val thighWing = Path().apply {
            moveTo(0f, 0f)
            lineTo(106f, 0f)
            lineTo(0f, 118f)
            close()
        }
        c.drawPath(thighWing, navy)
        c.drawPath(thighWing, thinBlack)

        // Subtle plastic bevel highlight along shin
        c.drawRect(14f, 188f, 242f, 200f, Paint().apply { color = Color.rgb(248, 194, 48) })
        c.drawRect(0f, 240f, 256f, 256f, Paint().apply { color = deepYellow })

        // --- RIGHT HALF: BACK LEG (x = 256..512) ---
        val bcx = 384f
        val socketRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepYellow; style = Paint.Style.FILL }
        val socketDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkShadow; style = Paint.Style.FILL }
        val socketStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(112, 72, 4); strokeWidth = 5f; style = Paint.Style.STROKE
        }

        // Recessed upper circular hip socket hole
        c.drawCircle(bcx, 54f, 44f, socketRing)
        c.drawCircle(bcx, 54f, 36f, socketDark)
        c.drawCircle(bcx, 54f, 44f, socketStroke)
        c.drawRect(bcx - 16f, 36f, bcx + 16f, 72f, Paint().apply { color = Color.rgb(218, 154, 14) })

        // Recessed lower circular heel cavity
        c.drawCircle(bcx, 184f, 46f, socketRing)
        c.drawCircle(bcx, 184f, 38f, Paint().apply { color = Color.rgb(176, 114, 8) })
        c.drawCircle(bcx, 184f, 46f, socketStroke)

        return loadTexture(bmp, repeat = false)
    }

    /** Solid glossy golden-yellow plastic swatch for Wolverine waist & hip domes */
    fun createWolverineYellowTexture(): Int {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(232, 166, 12))
        return loadTexture(bmp, repeat = false)
    }

    /**
     * Minifigure Deadpool 1024x512 Torso Atlas matching the 4-angle reference:
     * Left half [0..512]: Front crimson suit with dark muscular contours, black diagonal tactical side plates
     * with silver strap buckles, detailed pouch belt & round red/black Deadpool emblem buckle.
     * Right half [512..1024]: Clean glossy crimson-red back!
     * Corner (0.02, 0.02) stays pure crimson so torso sides/top/bottom match seamlessly.
     */
    fun createDeadpoolBodyTexture(): Int {
        val w = 1024
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val crimson = Color.rgb(190, 24, 30)
        val darkRed = Color.rgb(154, 16, 22)
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 20, 24); style = Paint.Style.FILL }
        val silver = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(186, 190, 198); strokeWidth = 6f; style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND
        }
        val blackStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 16, 20); strokeWidth = 5.5f; style = Paint.Style.STROKE
        }
        val redFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson; style = Paint.Style.FILL }
        val darkRedStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkRed; strokeWidth = 6f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        }

        // Solid crimson base (right half back stays clean solid crimson just like the reference!)
        c.drawColor(crimson)

        val cx = 256f
        // Subtle muscular chest contours on crimson center panel
        val pec = Path().apply {
            moveTo(cx - 102f, 194f); quadTo(cx - 46f, 224f, cx, 204f); quadTo(cx + 46f, 224f, cx + 102f, 194f)
        }
        c.drawPath(pec, darkRedStroke)
        c.drawLine(cx, 206f, cx, 368f, darkRedStroke)
        c.drawLine(cx - 56f, 266f, cx + 56f, 266f, darkRedStroke)
        c.drawLine(cx - 48f, 326f, cx + 48f, 326f, darkRedStroke)

        // Iconic diagonal black tactical side flank armor & silver rib straps
        for (dir in intArrayOf(-1, 1)) {
            val d = dir.toFloat()
            val flank = Path().apply {
                moveTo(cx + d * 246f, 92f)
                lineTo(cx + d * 176f, 96f)
                lineTo(cx + d * 108f, 250f)
                lineTo(cx + d * 138f, 386f)
                lineTo(cx + d * 252f, 386f)
                close()
            }
            c.drawPath(flank, black)

            // Crisp angled red notch cut on upper black panel for the authentic silhouette
            val notch = Path().apply {
                moveTo(cx + d * 196f, 96f)
                lineTo(cx + d * 158f, 184f)
                lineTo(cx + d * 224f, 186f)
                close()
            }
            c.drawPath(notch, redFill)

            // Diagonal light-gray/silver tactical harness straps & buckles along waist flanks
            c.drawLine(cx + d * 150f, 244f, cx + d * 240f, 276f, silver)
            c.drawLine(cx + d * 144f, 286f, cx + d * 242f, 318f, silver)
            c.drawLine(cx + d * 148f, 332f, cx + d * 242f, 354f, silver)
            c.drawRect(cx + d * 184f - 10f, 268f, cx + d * 184f + 10f, 298f, Paint().apply { color = Color.rgb(176, 180, 188) })
        }

        // Utility belt packed with red-outlined double pouches & silver rivets
        val beltTop = 382f
        val beltBot = 482f
        c.drawRect(14f, beltTop + 14f, 498f, beltBot - 14f, black)
        val pouchCoords = floatArrayOf(28f, 84f, 144f, 314f, 374f, 430f)
        for (px in pouchCoords) {
            // Double vertical tactical pouch
            c.drawRect(px, beltTop, px + 50f, beltBot, black)
            c.drawRect(px + 6f, beltTop + 8f, px + 44f, beltBot - 8f, Paint().apply { color = Color.rgb(154, 18, 24) })
            c.drawRect(px + 6f, beltTop + 8f, px + 44f, beltBot - 8f, blackStroke)
            c.drawLine(px + 25f, beltTop + 8f, px + 25f, beltBot - 8f, blackStroke)
            // Upper pouch flap & silver button
            c.drawRect(px + 4f, beltTop + 6f, px + 46f, beltTop + 42f, black)
            c.drawCircle(px + 25f, beltTop + 26f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(178, 28, 34) })
            c.drawCircle(px + 25f, beltTop + 26f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 22, 26) })
        }

        // Ribbed metallic gray belt bands beside center buckle
        for (bx in floatArrayOf(198f, 206f, 296f, 304f)) {
            c.drawRect(bx, beltTop + 24f, bx + 5f, beltBot - 24f, Paint().apply { color = Color.rgb(156, 160, 168) })
        }

        // Iconic round red/black/white Deadpool logo buckle dead center!
        val bcy = (beltTop + beltBot) * 0.5f
        c.drawCircle(cx, bcy, 40f, black)
        c.drawCircle(cx, bcy, 33f, redFill)
        c.drawCircle(cx, bcy, 28f, blackStroke)
        c.drawRect(cx - 5f, bcy - 28f, cx + 5f, bcy + 28f, black)
        // Left & right tiny white buckle eyes
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 248, 250) }
        c.drawOval(cx - 21f, bcy - 10f, cx - 9f, bcy + 6f, white)
        c.drawOval(cx + 9f, bcy - 10f, cx + 21f, bcy + 6f, white)

        return loadTexture(bmp, repeat = false)
    }

    /**
     * Minifigure Deadpool cylindrical head texture (u=0.5 faces +Z directly forward):
     * Glossy crimson hood, large angled oval matte-black teardrop patches, crisp expressive white eyes.
     */
    fun createDeadpoolMaskTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(190, 24, 30))
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 14, 18); style = Paint.Style.FILL }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 250, 252); style = Paint.Style.FILL }

        val cx = w * 0.5f
        val cy = h * 0.48f

        // Large bold teardrop eye patches angled heroically outward like the reference screenshots
        val lp = Path().apply {
            moveTo(cx - 10f, cy + 4f)
            quadTo(cx - 22f, cy - 60f, cx - 64f, cy - 46f)
            quadTo(cx - 82f, cy + 28f, cx - 44f, cy + 48f)
            quadTo(cx - 18f, cy + 44f, cx - 10f, cy + 4f)
            close()
        }
        val rp = Path().apply {
            moveTo(cx + 10f, cy + 4f)
            quadTo(cx + 22f, cy - 60f, cx + 64f, cy - 46f)
            quadTo(cx + 82f, cy + 28f, cx + 44f, cy + 48f)
            quadTo(cx + 18f, cy + 44f, cx + 10f, cy + 4f)
            close()
        }
        c.drawPath(lp, black)
        c.drawPath(rp, black)

        // Sharp expressive slanted white eyes inside each patch
        val lEye = Path().apply {
            moveTo(cx - 22f, cy + 4f)
            lineTo(cx - 52f, cy - 12f)
            quadTo(cx - 48f, cy + 16f, cx - 22f, cy + 4f)
            close()
        }
        val rEye = Path().apply {
            moveTo(cx + 22f, cy + 4f)
            lineTo(cx + 52f, cy - 12f)
            quadTo(cx + 48f, cy + 16f, cx + 22f, cy + 4f)
            close()
        }
        c.drawPath(lEye, white)
        c.drawPath(rEye, white)

        // Subtle rim shade at neck & stud top
        c.drawRect(0f, 0f, w.toFloat(), 20f, Paint().apply { color = Color.rgb(168, 18, 24) })
        c.drawRect(0f, h - 20f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.rgb(160, 16, 22) })
        return loadTexture(bmp, repeat = false)
    }

    /**
     * Minifigure Deadpool 512x256 Leg Atlas:
     * Left half [0..256]: Front crimson leg with outer diagonal black thigh wedge + ribbed silver pouch strap!
     * Right half [256..512]: Clean glossy crimson back matching Screenshot_20261220-133026.
     */
    fun createDeadpoolLegAtlasTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val crimson = Color.rgb(190, 24, 30)
        val deepRed = Color.rgb(154, 16, 22)
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 18, 22); style = Paint.Style.FILL }
        val silver = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(176, 180, 188); style = Paint.Style.FILL }
        val blackStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 14, 18); strokeWidth = 4f; style = Paint.Style.STROKE
        }

        // Pure crimson base (keeps side/top/toe/sole/back clean crimson)
        c.drawColor(crimson)

        // --- LEFT HALF: FRONT LEG (x = 0..256) ---
        // Top black waist-band stripe
        c.drawRect(0f, 0f, 256f, 20f, black)
        // Outer black angular tactical hip wedge (mirrored cleanly on right leg!)
        val wedge = Path().apply {
            moveTo(0f, 0f); lineTo(106f, 0f); lineTo(74f, 66f); lineTo(0f, 66f); close()
        }
        c.drawPath(wedge, black)

        // Iconic silver ribbed thigh pouch strap wrapping across the mid thigh
        val pyTop = 94f; val pyBot = 148f
        c.drawRect(0f, pyTop + 10f, 256f, pyBot - 10f, Paint().apply { color = Color.rgb(34, 34, 38) })
        val pxList = floatArrayOf(12f, 64f, 134f, 186f)
        for (px in pxList) {
            c.drawRect(px, pyTop, px + 44f, pyBot, silver)
            c.drawRect(px, pyTop, px + 44f, pyBot, blackStroke)
            c.drawLine(px + 22f, pyTop, px + 22f, pyBot, blackStroke)
            c.drawRect(px, pyTop, px + 44f, pyTop + 18f, Paint().apply { color = Color.rgb(138, 142, 150) })
            c.drawRect(px, pyTop, px + 44f, pyTop + 18f, blackStroke)
        }
        // Center tiny silver clasp
        c.drawRect(112f, pyTop + 12f, 130f, pyBot - 12f, silver)
        c.drawRect(112f, pyTop + 12f, 130f, pyBot - 12f, blackStroke)

        // Subtle dark bevel shading at very bottom of boot
        c.drawRect(0f, 240f, 256f, 256f, Paint().apply { color = deepRed })
        // Back subtle seam line on right half
        c.drawRect(256f, 240f, 512f, 256f, Paint().apply { color = deepRed })
        return loadTexture(bmp, repeat = false)
    }

    /**
     * Minifigure Magneto 1024x512 Torso Atlas matching Screenshot_20261220-133230 & 133305:
     * Left half [0..512]: Matte-charcoal/near-black front armor chest plate with subtle crimson lower flank edges.
     * Right half [512..1024]: Deep crimson-red back!
     */
    fun createMagnetoTorsoTexture(): Int {
        val w = 1024
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val crimson = Color.rgb(186, 26, 36)
        c.drawColor(crimson) // Sides & back default cleanly to crimson!

        // Deep matte-black armored front chest plate covering left half [0..512]
        val charcoal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(26, 26, 30); style = Paint.Style.FILL }
        c.drawRect(0f, 0f, 512f, 512f, charcoal)

        // Subtle curved dark-crimson flank trim ticks near bottom corners just like Screenshot_20261220-133230
        val trim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimson; strokeWidth = 10f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        }
        val lTrim = Path().apply { moveTo(42f, 444f); lineTo(68f, 382f) }
        val rTrim = Path().apply { moveTo(470f, 444f); lineTo(444f, 382f) }
        c.drawPath(lTrim, trim)
        c.drawPath(rTrim, trim)

        // Subtle crisp chest bevel edge highlight
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(44, 44, 50); strokeWidth = 8f; style = Paint.Style.STROKE
        }
        c.drawLine(36f, 22f, 476f, 22f, sheen)
        return loadTexture(bmp, repeat = false)
    }

    /**
     * Unmasked stern Magneto minifigure cylindrical head texture (u=0.5 faces +Z directly forward):
     * Warm peach skin, intense brow & forehead wrinkles, stern brown-amber ringed eyes with white glints,
     * cheekbone age lines, and tight determined straight frown mouth matching Screenshot_20261220-133230.
     */
    fun createMagnetoFaceTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        c.drawColor(Color.rgb(232, 198, 174))

        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 18, 22); style = Paint.Style.FILL }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 252, 252); style = Paint.Style.FILL }
        val amber = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(168, 120, 78); strokeWidth = 5f; style = Paint.Style.STROKE
        }
        val wrinkle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(154, 108, 78); strokeWidth = 3.2f; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE
        }
        val brow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(66, 48, 36); strokeWidth = 7f; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE
        }

        val cx = w * 0.5f
        val cy = h * 0.52f

        // Forehead horizontal stern frown lines
        c.drawLine(cx - 28f, cy - 44f, cx + 28f, cy - 44f, wrinkle)
        c.drawLine(cx - 38f, cy - 34f, cx + 38f, cy - 34f, wrinkle)

        // Stern slightly furrowed eyebrows
        c.drawLine(cx - 40f, cy - 22f, cx - 10f, cy - 16f, brow)
        c.drawLine(cx + 40f, cy - 22f, cx + 10f, cy - 16f, brow)

        // Under-eye mature amber/brown rings & stern eyes with white glints
        c.drawCircle(cx - 24f, cy - 8f, 12f, amber)
        c.drawCircle(cx + 24f, cy - 8f, 12f, amber)
        c.drawCircle(cx - 24f, cy - 9f, 7.8f, dark)
        c.drawCircle(cx + 24f, cy - 9f, 7.8f, dark)
        c.drawCircle(cx - 21.5f, cy - 11.5f, 2.5f, white)
        c.drawCircle(cx + 26.5f, cy - 11.5f, 2.5f, white)

        // Iconic cheekbone age/command crease lines on both sides
        val lCheek = Path().apply { moveTo(cx - 38f, cy + 4f); quadTo(cx - 46f, cy + 18f, cx - 34f, cy + 32f) }
        val rCheek = Path().apply { moveTo(cx + 38f, cy + 4f); quadTo(cx + 46f, cy + 18f, cx + 34f, cy + 32f) }
        c.drawPath(lCheek, wrinkle)
        c.drawPath(rCheek, wrinkle)
        c.drawLine(cx - 50f, cy + 4f, cx - 38f, cy + 8f, wrinkle)
        c.drawLine(cx + 50f, cy + 4f, cx + 38f, cy + 8f, wrinkle)

        // Tight stern frown mouth
        val mouth = Path().apply {
            moveTo(cx - 22f, cy + 30f); quadTo(cx, cy + 25f, cx + 22f, cy + 30f)
        }
        c.drawPath(mouth, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 18, 20); strokeWidth = 5.2f; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE
        })

        // Light silver-gray crown band underneath hairpiece
        c.drawRect(0f, 0f, w.toFloat(), 28f, Paint().apply { color = Color.rgb(218, 222, 228) })
        return loadTexture(bmp, repeat = false)
    }

    /** Tiny solid glossy color swatch for minifigure waists, hips & accents */
    fun createSolidColorTexture(r: Int, g: Int, b: Int): Int {
        val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(r, g, b))
        return loadTexture(bmp, repeat = false)
    }

    private fun drawSpiderEmblem(c: Canvas, cx: Float, cy: Float, scale: Float) {
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 18, 22)
            style = Paint.Style.FILL
        }
        val silverOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(218, 226, 236)
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        val body = Path().apply {
            moveTo(cx, cy - scale * 0.42f)
            lineTo(cx + scale * 0.14f, cy - scale * 0.16f)
            lineTo(cx + scale * 0.11f, cy + scale * 0.08f)
            lineTo(cx + scale * 0.17f, cy + scale * 0.34f)
            lineTo(cx, cy + scale * 0.56f)
            lineTo(cx - scale * 0.17f, cy + scale * 0.34f)
            lineTo(cx - scale * 0.11f, cy + scale * 0.08f)
            lineTo(cx - scale * 0.14f, cy - scale * 0.16f)
            close()
        }
        c.drawPath(body, black)
        c.drawPath(body, silverOutline)

        val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 18, 22)
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.MITER
            style = Paint.Style.STROKE
        }
        for (dir in intArrayOf(-1, 1)) {
            val s = dir.toFloat()
            val legs = listOf(
                floatArrayOf(cx + s * 10f, cy - 10f, cx + s * 40f, cy - 36f, cx + s * 32f, cy - 78f),
                floatArrayOf(cx + s * 10f, cy - 2f, cx + s * 56f, cy - 22f, cx + s * 62f, cy - 58f),
                floatArrayOf(cx + s * 10f, cy + 6f, cx + s * 54f, cy + 12f, cx + s * 62f, cy + 58f),
                floatArrayOf(cx + s * 10f, cy + 14f, cx + s * 38f, cy + 34f, cx + s * 30f, cy + 80f)
            )
            for (l in legs) {
                val p = Path().apply {
                    moveTo(l[0], l[1]); lineTo(l[2], l[3]); lineTo(l[4], l[5])
                }
                c.drawPath(p, legPaint)
            }
        }
    }

    /** Crisp cerulean/teal-blue mid-century grid glass curtain wall for the Baxter Building (Image 2) */
    fun createBaxterFacadeTexture(): Int {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(16, 102, 138))

        val paneA = Paint().apply { color = Color.rgb(22, 128, 168) }
        val paneB = Paint().apply { color = Color.rgb(44, 160, 194) }
        val paneC = Paint().apply { color = Color.rgb(12, 84, 118) }
        val mullion = Paint().apply { color = Color.rgb(142, 206, 224); strokeWidth = 3f }
        val spandrel = Paint().apply { color = Color.rgb(10, 68, 96) }

        val rng = Random(828)
        val rows = 16; val cols = 12
        val cw = w.toFloat() / cols; val rh = h.toFloat() / rows
        for (r in 0 until rows) {
            c.drawRect(0f, r * rh, w.toFloat(), r * rh + 6f, spandrel)
            for (col in 0 until cols) {
                val pick = rng.nextFloat()
                val p = when {
                    pick > 0.72f -> paneB
                    pick > 0.35f -> paneA
                    else -> paneC
                }
                c.drawRect(col * cw + 3f, r * rh + 7f, (col + 1) * cw - 2f, (r + 1) * rh - 2f, p)
                // Bright horizontal retro glass highlight glint
                if (pick > 0.60f) {
                    c.drawRect(col * cw + 5f, r * rh + 10f, (col + 1) * cw - 5f, r * rh + 16f, Paint().apply { color = Color.argb(90, 210, 245, 255) })
                }
            }
        }
        for (col in 0..cols) {
            c.drawLine(col * cw, 0f, col * cw, h.toFloat(), mullion)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Crisp, high-definition sunlit retro-futuristic avenue & sidewalk grid texture for Tierra-828 */
    fun createEarth828StreetTexture(): Int {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Raised light terrazzo sidewalks around block interiors
        c.drawColor(Color.rgb(202, 214, 220))

        // Crisp dark-slate asphalt roadway bands crossing along center
        val asphalt = Paint().apply { color = Color.rgb(66, 76, 86) }
        val asphaltShade = Paint().apply { color = Color.rgb(58, 67, 76) }
        val curb = Paint().apply { color = Color.rgb(232, 238, 242) }
        val curbEdge = Paint().apply { color = Color.rgb(142, 156, 166) }
        val whiteDash = Paint().apply { color = Color.rgb(246, 250, 252); strokeWidth = 6f }
        val tealLane = Paint().apply { color = Color.rgb(42, 182, 216); strokeWidth = 5f }
        val yellowLine = Paint().apply { color = Color.rgb(240, 200, 74); strokeWidth = 4f }
        val sidewalkGrid = Paint().apply { color = Color.rgb(180, 194, 202); strokeWidth = 2f }

        // Subtle stone tile grid on sidewalks
        for (i in 0..16) {
            val p = i * 32f
            c.drawLine(p, 0f, p, h.toFloat(), sidewalkGrid)
            c.drawLine(0f, p, w.toFloat(), p, sidewalkGrid)
        }

        // Crisp cross avenues (160px wide roadways)
        c.drawRect(176f, 0f, 336f, h.toFloat(), asphalt)
        c.drawRect(0f, 176f, w.toFloat(), 336f, asphalt)
        // Subtle inner tire lane shading
        c.drawRect(194f, 0f, 246f, h.toFloat(), asphaltShade)
        c.drawRect(266f, 0f, 318f, h.toFloat(), asphaltShade)
        c.drawRect(0f, 194f, w.toFloat(), 246f, asphaltShade)
        c.drawRect(0f, 266f, w.toFloat(), 318f, asphaltShade)

        // Crisp bright stone curbs flanking every street
        for (xy in floatArrayOf(168f, 336f)) {
            c.drawRect(xy, 0f, xy + 8f, h.toFloat(), curb)
            c.drawRect(0f, xy, w.toFloat(), xy + 8f, curb)
        }
        c.drawRect(166f, 0f, 169f, h.toFloat(), curbEdge)
        c.drawRect(344f, 0f, 347f, h.toFloat(), curbEdge)

        // Retro-futuristic glowing cyan guide strips along road shoulders
        c.drawLine(184f, 0f, 184f, h.toFloat(), tealLane)
        c.drawLine(328f, 0f, 328f, h.toFloat(), tealLane)
        c.drawLine(0f, 184f, w.toFloat(), 184f, tealLane)
        c.drawLine(0f, 328f, w.toFloat(), 328f, tealLane)

        // Crisp double yellow center divider lines outside intersection box
        c.drawLine(253f, 0f, 253f, 146f, yellowLine); c.drawLine(259f, 0f, 259f, 146f, yellowLine)
        c.drawLine(253f, 366f, 253f, h.toFloat(), yellowLine); c.drawLine(259f, 366f, 259f, h.toFloat(), yellowLine)
        c.drawLine(0f, 253f, 146f, 253f, yellowLine); c.drawLine(0f, 259f, 146f, 259f, yellowLine)
        c.drawLine(366f, 253f, w.toFloat(), 253f, yellowLine); c.drawLine(366f, 259f, w.toFloat(), 259f, yellowLine)

        // High-contrast zebra crosswalk stripes on all 4 intersection approaches!
        val zebra = Paint().apply { color = Color.rgb(244, 248, 252) }
        for (i in 0 until 7) {
            val o = 190f + i * 20f
            c.drawRect(o, 152f, o + 12f, 174f, zebra)
            c.drawRect(o, 338f, o + 12f, 360f, zebra)
            c.drawRect(152f, o, 174f, o + 12f, zebra)
            c.drawRect(338f, o, 360f, o + 12f, zebra)
        }
        // Subtle dashed outer lane guides
        for (i in 0 until 3) {
            val d = i * 48f + 12f
            c.drawLine(218f, d, 218f, d + 24f, whiteDash)
            c.drawLine(294f, d, 294f, d + 24f, whiteDash)
            c.drawLine(218f, 378f + d, 218f, 402f + d, whiteDash)
            c.drawLine(294f, 378f + d, 294f, 402f + d, whiteDash)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Clean optimistic mid-century skyscraper facade (style 0 = cream stone w/ aqua windows, style 1 = teal glass) */
    fun createEarth828BuildingTexture(style: Int): Int {
        val w = 256; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (style == 0) {
            c.drawColor(Color.rgb(218, 224, 218))
            val win = Paint().apply { color = Color.rgb(66, 158, 188) }
            val winHi = Paint().apply { color = Color.rgb(138, 214, 232) }
            val trim = Paint().apply { color = Color.rgb(184, 198, 202) }
            for (r in 0 until 14) {
                val y = r * 36f + 6f
                c.drawRect(0f, y - 4f, w.toFloat(), y, trim)
                for (col in 0 until 5) {
                    val x = col * 48f + 12f
                    c.drawRect(x, y, x + 36f, y + 22f, if ((r + col) % 3 == 0) winHi else win)
                }
            }
        } else {
            c.drawColor(Color.rgb(42, 132, 162))
            val stripe = Paint().apply { color = Color.rgb(184, 226, 236) }
            val glass = Paint().apply { color = Color.rgb(82, 186, 212) }
            for (r in 0 until 16) {
                val y = r * 32f
                c.drawRect(0f, y, w.toFloat(), y + 5f, stripe)
                for (col in 0 until 6) {
                    val x = col * 42f + 4f
                    c.drawRect(x, y + 7f, x + 34f, y + 28f, glass)
                }
            }
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Warm vertical-slat walnut-wood texture matching the Baxter Penthouse arches & fireplace drum (Image 1) */
    fun createWalnutWoodTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(122, 66, 30))
        val slatA = Paint().apply { color = Color.rgb(144, 82, 38) }
        val slatB = Paint().apply { color = Color.rgb(98, 52, 22) }
        val groove = Paint().apply { color = Color.rgb(68, 34, 14); strokeWidth = 2.5f }
        for (x in 0 until w step 16) {
            c.drawRect(x.toFloat(), 0f, (x + 14).toFloat(), h.toFloat(), if ((x / 16) % 2 == 0) slatA else slatB)
            c.drawLine((x + 15).toFloat(), 0f, (x + 15).toFloat(), h.toFloat(), groove)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Soft powder-blue plush mid-century carpet texture for the Baxter conversation pit (Image 1) */
    fun createCarpetTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(176, 210, 224))
        val rng = Random(404)
        val p = Paint()
        for (i in 0 until 900) {
            val shade = 166 + rng.nextInt(32)
            p.color = Color.rgb(shade, (shade + 32).coerceAtMost(242), (shade + 46).coerceAtMost(250))
            val x = rng.nextFloat() * w; val y = rng.nextFloat() * h
            c.drawRect(x, y, x + 5f, y + 3f, p)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Frosted vertical fluted white glass curtain walls flanking the golden Baxter elevator (Image 1) */
    fun createFrostedGlassTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(220, 232, 240))
        val rib = Paint().apply { color = Color.rgb(178, 198, 214) }
        val sheen = Paint().apply { color = Color.rgb(244, 248, 252) }
        for (x in 0 until w step 12) {
            c.drawRect(x.toFloat(), 0f, (x + 4).toFloat(), h.toFloat(), rib)
            c.drawRect((x + 6).toFloat(), 0f, (x + 10).toFloat(), h.toFloat(), sheen)
        }
        return loadTexture(bmp, repeat = true)
    }

    // ==================== FANTASTIC FOUR & DR. DOOM MINIFIGURE TEXTURES ====================

    /** Royal-blue (or Future-white) Fantastic Four torso atlas with black belt & circular "4" chest badge */
    fun createFantasticFourTorsoTexture(whiteSuit: Boolean, female: Boolean): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val suit = if (whiteSuit) Color.rgb(232, 238, 244) else Color.rgb(20, 88, 192)
        val lineCol = if (whiteSuit) Color.rgb(34, 108, 196) else Color.rgb(12, 34, 72)
        c.drawColor(suit)

        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lineCol; strokeWidth = 7f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 20, 24); style = Paint.Style.FILL }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 250, 254); style = Paint.Style.FILL }
        val blueBadge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 118, 218); style = Paint.Style.FILL }
        val cx = 256f

        if (female) {
            // Sleek female hourglass contour matching Sue Storm minifigure
            val lC = Path().apply { moveTo(0f, 512f); lineTo(58f, 512f); quadTo(106f, 340f, 20f, 160f); lineTo(0f, 160f); close() }
            val rC = Path().apply { moveTo(512f, 512f); lineTo(454f, 512f); quadTo(406f, 340f, 492f, 160f); lineTo(512f, 160f); close() }
            c.drawPath(lC, black); c.drawPath(rC, black)
            c.drawLine(cx - 115f, 240f, cx - 55f, 275f, dark)
            c.drawLine(cx + 115f, 240f, cx + 55f, 275f, dark)
        } else {
            // Muscular male pectoral & ab contours matching Reed & Johnny minifigures
            val pec = Path().apply { moveTo(cx - 120f, 210f); quadTo(cx - 55f, 248f, cx, 224f); quadTo(cx + 55f, 248f, cx + 120f, 210f) }
            c.drawPath(pec, dark)
            c.drawLine(cx, 228f, cx, 396f, dark)
            c.drawLine(cx - 72f, 286f, cx + 72f, 286f, dark)
            c.drawLine(cx - 64f, 344f, cx + 64f, 344f, dark)
            c.drawLine(cx - 126f, 216f, cx - 104f, 388f, dark)
            c.drawLine(cx + 126f, 216f, cx + 104f, 388f, dark)
        }
        // Black FF utility belt
        c.drawRect(0f, 410f, 512f, 480f, black)
        // Right half (back) belt & subtle shoulder lines
        c.drawRect(512f, 410f, 1024f, 480f, black)
        c.drawLine(768f, 120f, 768f, 390f, dark)
        c.drawLine(678f, 150f, 728f, 290f, dark)
        c.drawLine(858f, 150f, 808f, 290f, dark)

        // Iconic circular white/black-rimmed "4" emblem dead center on chest
        val ey = 148f
        c.drawCircle(cx, ey, 58f, black)
        c.drawCircle(cx, ey, 49f, white)
        val fourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 20, 26); textSize = 84f; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        }
        c.drawText("4", cx, ey + 30f, fourPaint)
        // Blue inner tint ring
        c.drawCircle(cx, ey, 49f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 118, 218); style = Paint.Style.STROKE; strokeWidth = 5f })
        // Back small belt buckle hint
        c.drawCircle(768f, 445f, 16f, blueBadge)
        return loadTexture(bmp, repeat = false)
    }

    /** Crisp LEGO-style face textures for Reed Richards, Sue Storm, Johnny Storm & Ben Grimm (The Thing) */
    fun createFfFaceTexture(kind: Int): Int {
        // 0 = Reed, 1 = Sue, 2 = Johnny, 3 = Ben Grimm (orange cracked rock grin)
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = w * 0.5f; val cy = h * 0.52f
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 18, 22); style = Paint.Style.FILL }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 252, 254); style = Paint.Style.FILL }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(26, 20, 18); strokeWidth = 5.5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }

        if (kind == 3) {
            // Ben Grimm / La Mole orange cracked rocky head with wide toothy fierce grin
            c.drawColor(Color.rgb(232, 116, 26))
            val crack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(176, 72, 12); strokeWidth = 4.5f; style = Paint.Style.STROKE }
            val rng = Random(444)
            for (i in 0 until 26) {
                val x = rng.nextFloat() * w; val y = rng.nextFloat() * h
                c.drawLine(x, y, x + rng.nextFloat() * 54f - 27f, y + rng.nextFloat() * 38f - 19f, crack)
            }
            // Heavy rocky brow
            c.drawLine(cx - 56f, cy - 34f, cx - 10f, cy - 18f, crack)
            c.drawLine(cx + 56f, cy - 34f, cx + 10f, cy - 18f, crack)
            c.drawCircle(cx - 26f, cy - 12f, 10f, black)
            c.drawCircle(cx + 26f, cy - 12f, 10f, black)
            c.drawCircle(cx - 24f, cy - 15f, 3f, white)
            c.drawCircle(cx + 28f, cy - 15f, 3f, white)
            // Wide fierce white-toothed grin
            c.drawRoundRect(cx - 46f, cy + 16f, cx + 46f, cy + 44f, 8f, 8f, black)
            c.drawRoundRect(cx - 39f, cy + 21f, cx + 39f, cy + 39f, 5f, 5f, white)
            for (tx in listOf(-18f, 0f, 18f)) c.drawLine(cx + tx, cy + 21f, cx + tx, cy + 39f, line)
            return loadTexture(bmp, repeat = false)
        }

        // Warm peach skin for Reed / Sue / Johnny
        c.drawColor(Color.rgb(240, 206, 182))
        val browCol = when (kind) {
            1, 2 -> Color.rgb(176, 140, 48) // blonde eyebrows
            else -> Color.rgb(86, 54, 34)   // brown eyebrows
        }
        val brow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = browCol; strokeWidth = 6.5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }

        when (kind) {
            0 -> { // Reed Richards: confident determined expression
                c.drawLine(cx - 40f, cy - 22f, cx - 12f, cy - 18f, brow)
                c.drawLine(cx + 40f, cy - 22f, cx + 12f, cy - 18f, brow)
                c.drawCircle(cx - 24f, cy - 6f, 9f, black); c.drawCircle(cx + 24f, cy - 6f, 9f, black)
                c.drawCircle(cx - 21f, cy - 9f, 3f, white); c.drawCircle(cx + 27f, cy - 9f, 3f, white)
                c.drawLine(cx - 18f, cy + 28f, cx + 18f, cy + 28f, line)
            }
            1 -> { // Sue Storm: warm smile with crimson lips & arched eyelashes
                c.drawLine(cx - 38f, cy - 20f, cx - 14f, cy - 24f, brow)
                c.drawLine(cx + 38f, cy - 20f, cx + 14f, cy - 24f, brow)
                c.drawCircle(cx - 24f, cy - 6f, 8.5f, black); c.drawCircle(cx + 24f, cy - 6f, 8.5f, black)
                c.drawCircle(cx - 21f, cy - 9f, 2.8f, white); c.drawCircle(cx + 27f, cy - 9f, 2.8f, white)
                val lip = Path().apply { moveTo(cx - 20f, cy + 24f); quadTo(cx, cy + 40f, cx + 20f, cy + 24f) }
                c.drawPath(lip, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(186, 48, 56); strokeWidth = 7f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND })
            }
            else -> { // Johnny Storm: cocky smirk
                c.drawLine(cx - 42f, cy - 18f, cx - 12f, cy - 24f, brow)
                c.drawLine(cx + 42f, cy - 24f, cx + 12f, cy - 18f, brow)
                c.drawCircle(cx - 24f, cy - 6f, 9f, black); c.drawCircle(cx + 24f, cy - 6f, 9f, black)
                c.drawCircle(cx - 21f, cy - 9f, 3f, white); c.drawCircle(cx + 27f, cy - 9f, 3f, white)
                val smirk = Path().apply { moveTo(cx - 20f, cy + 26f); quadTo(cx + 4f, cy + 36f, cx + 26f, cy + 18f) }
                c.drawPath(smirk, line)
            }
        }
        return loadTexture(bmp, repeat = false)
    }

    /** Cracked orange rocky skin texture for La Mole / Ben Grimm big-fig body */
    fun createThingRockTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(234, 118, 28))
        val darkCrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(172, 68, 12); strokeWidth = 4.5f; style = Paint.Style.STROKE }
        val hiStone = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 148, 54); strokeWidth = 3f; style = Paint.Style.STROKE }
        val rng = Random(99)
        for (i in 0 until 36) {
            val x = rng.nextFloat() * w; val y = rng.nextFloat() * h
            val dx = rng.nextFloat() * 58f - 29f; val dy = rng.nextFloat() * 44f - 22f
            c.drawLine(x, y, x + dx, y + dy, darkCrack)
            c.drawLine(x + 2f, y + 2f, x + dx + 2f, y + dy + 2f, hiStone)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Doctor Doom emerald-green tunic torso atlas matching 6BF2C4C4...png! */
    fun createDoomTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val green = Color.rgb(20, 142, 42)
        val darkGreen = Color.rgb(14, 96, 30)
        c.drawColor(green)

        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkGreen; strokeWidth = 7f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(196, 174, 58); style = Paint.Style.FILL }
        val leather = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 44, 24); style = Paint.Style.FILL }
        val blackStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 18, 22); strokeWidth = 5f; style = Paint.Style.STROKE }
        val cx = 256f

        // Metallic silver collar & twin gold cape clasps at top chest
        c.drawRect(cx - 110f, 0f, cx + 110f, 68f, Paint().apply { color = Color.rgb(196, 200, 204) })
        c.drawCircle(cx - 116f, 74f, 34f, gold); c.drawCircle(cx - 116f, 74f, 34f, blackStroke)
        c.drawCircle(cx + 116f, 74f, 34f, gold); c.drawCircle(cx + 116f, 74f, 34f, blackStroke)

        // Subtle emerald tunic folds
        val pec = Path().apply { moveTo(cx - 116f, 212f); quadTo(cx - 48f, 246f, cx, 222f); quadTo(cx + 48f, 246f, cx + 116f, 212f) }
        c.drawPath(pec, line)
        c.drawLine(cx - 90f, 316f, cx + 110f, 290f, line)

        // Dark leather belt with square gold buckle
        c.drawRect(0f, 392f, 512f, 466f, leather)
        c.drawRect(0f, 392f, 512f, 466f, blackStroke)
        c.drawRect(cx - 48f, 384f, cx + 48f, 474f, gold)
        c.drawRect(cx - 48f, 384f, cx + 48f, 474f, blackStroke)
        c.drawRect(cx - 24f, 408f, cx + 24f, 450f, leather)
        c.drawRect(cx - 24f, 408f, cx + 24f, 450f, blackStroke)
        // Back belt
        c.drawRect(512f, 392f, 1024f, 466f, leather)
        return loadTexture(bmp, repeat = false)
    }

    /** Doctor Doom metallic scarred iron mask face texture matching 6BF2C4C4...png! */
    fun createDoomMaskTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(204, 208, 212))
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(16, 18, 20); style = Paint.Style.FILL }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 250, 252); style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 20, 22); strokeWidth = 6f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val cx = w * 0.5f; val cy = h * 0.50f

        // Fierce angular mask eye sockets with menacing glaring pupils
        val lSock = Path().apply { moveTo(cx - 56f, cy - 26f); lineTo(cx - 8f, cy - 8f); lineTo(cx - 12f, cy + 12f); lineTo(cx - 54f, cy + 8f); close() }
        val rSock = Path().apply { moveTo(cx + 56f, cy - 26f); lineTo(cx + 8f, cy - 8f); lineTo(cx + 12f, cy + 12f); lineTo(cx + 54f, cy + 8f); close() }
        c.drawPath(lSock, black); c.drawPath(rSock, black)
        c.drawCircle(cx - 32f, cy - 4f, 11f, white); c.drawCircle(cx + 32f, cy - 4f, 11f, white)
        c.drawCircle(cx - 30f, cy - 4f, 6.5f, black); c.drawCircle(cx + 30f, cy - 4f, 6.5f, black)

        // Jagged iron scar across forehead into right eye
        val scar = Path().apply { moveTo(cx - 26f, cy - 58f); lineTo(cx - 14f, cy - 40f); lineTo(cx - 22f, cy - 26f); lineTo(cx - 16f, cy - 12f) }
        c.drawPath(scar, stroke)

        // Iconic metal jaw mouth plate & side rivets
        c.drawLine(cx - 46f, cy + 32f, cx + 46f, cy + 32f, stroke)
        c.drawLine(cx - 46f, cy + 32f, cx - 54f, cy + 56f, stroke)
        c.drawLine(cx + 46f, cy + 32f, cx + 54f, cy + 56f, stroke)
        for (ry in listOf(cy + 20f, cy + 44f)) {
            c.drawCircle(cx - 58f, ry, 4f, black)
            c.drawCircle(cx + 58f, ry, 4f, black)
        }
        return loadTexture(bmp, repeat = false)
    }

    /** Doctor Doom silver armored legs with emerald-green front tunic skirts matching 6BF2C4C4...png! */
    fun createDoomLegAtlasTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(198, 202, 206))
        val green = Paint().apply { color = Color.rgb(20, 142, 42) }
        val stroke = Paint().apply { color = Color.rgb(18, 20, 22); strokeWidth = 5f; style = Paint.Style.STROKE }
        c.drawRect(0f, 0f, 256f, 168f, green)
        c.drawRect(0f, 0f, 256f, 168f, stroke)
        c.drawRect(0f, 110f, 256f, 168f, Paint().apply { color = Color.rgb(16, 116, 34) })
        c.drawRect(0f, 110f, 256f, 168f, stroke)
        return loadTexture(bmp, repeat = false)
    }

    // ==================== LATVERIA, CASTLE DOOM & BAXTER GARAGE TEXTURES ====================

    /** Crisp European cobblestone street & moss ground texture for Latveria */
    fun createLatveriaGroundTexture(): Int {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(86, 84, 78))
        val rng = Random(616)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rows = 16; val cols = 16
        val cw = w.toFloat() / cols; val rh = h.toFloat() / rows
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else cw * 0.5f
            for (col in -1..cols) {
                val shade = 92 + rng.nextInt(38)
                p.color = Color.rgb(shade + 6, shade + 2, shade - 4)
                val x = col * cw + offset
                val y = r * rh
                c.drawRoundRect(x + 2f, y + 2f, x + cw - 2f, y + rh - 2f, 5f, 5f, p)
            }
        }
        return loadTexture(bmp, repeat = true)
    }

    /** White/cream European plaster house wall with dark timber framing & warm glowing mullioned windows */
    fun createLatveriaHouseTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(228, 220, 206))
        val timber = Paint().apply { color = Color.rgb(74, 52, 38); strokeWidth = 10f }
        val winGlow = Paint().apply { color = Color.rgb(246, 206, 118) }
        val winDark = Paint().apply { color = Color.rgb(52, 44, 38) }
        // Cross timber beams
        c.drawLine(0f, 128f, w.toFloat(), 128f, timber)
        c.drawLine(128f, 0f, 128f, h.toFloat(), timber)
        c.drawLine(0f, 0f, 0f, h.toFloat(), timber)
        c.drawLine(w.toFloat(), 0f, w.toFloat(), h.toFloat(), timber)
        // Glowing arched upper & lower windows
        for (wx in floatArrayOf(42f, 170f)) {
            for (wy in floatArrayOf(38f, 162f)) {
                c.drawRect(wx - 4f, wy - 4f, wx + 46f, wy + 58f, winDark)
                c.drawRect(wx, wy, wx + 42f, wy + 54f, if ((wx.toInt() + wy.toInt()) % 2 == 0) winGlow else winDark)
                c.drawLine(wx + 21f, wy, wx + 21f, wy + 54f, winDark)
                c.drawLine(wx, wy + 27f, wx + 42f, wy + 27f, winDark)
            }
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Cool dressed grey medieval ashlar stone blocks for Castle Doom exterior & Throne Room walls */
    fun createCastleStoneTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(74, 80, 88))
        val rng = Random(777)
        val p = Paint()
        val rows = 8; val cols = 4
        val rh = h.toFloat() / rows; val cw = w.toFloat() / cols
        for (r in 0 until rows) {
            val ox = if (r % 2 == 0) 0f else cw * 0.5f
            for (col in -1..cols) {
                val s = 96 + rng.nextInt(32)
                p.color = Color.rgb(s, s + 6, s + 12)
                c.drawRect(col * cw + ox + 2f, r * rh + 2f, (col + 1) * cw + ox - 2f, (r + 1) * rh - 2f, p)
            }
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Polished hexagonal cream, slate-grey & dusty-rose marble floor matching Doom's Throne Room (GU9fzlgXgAAlupO) */
    fun createThroneFloorTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(184, 174, 162))
        val tiles = arrayOf(
            Color.rgb(212, 204, 194),
            Color.rgb(142, 148, 158),
            Color.rgb(186, 152, 142)
        )
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(104, 98, 94); strokeWidth = 3f; style = Paint.Style.STROKE }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val rad = 36f
        val dx = rad * 1.5f
        val dy = (rad * 1.732f)
        for (row in -1..6) {
            for (col in -1..6) {
                val cx = col * dx
                val cy = row * dy + if (col % 2 == 0) 0f else dy * 0.5f
                val path = Path()
                for (k in 0 until 6) {
                    val a = (k * 60.0) * Math.PI / 180.0
                    val px = cx + kotlin.math.cos(a).toFloat() * rad
                    val py = cy + kotlin.math.sin(a).toFloat() * rad
                    if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                fill.color = tiles[(row * 7 + col * 3 + 99) % tiles.size]
                c.drawPath(path, fill)
                c.drawPath(path, stroke)
            }
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Emerald-green & gold gothic stained-glass texture (rose window or arched tall window!) */
    fun createStainedGlassTexture(isRose: Boolean): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(24, 96, 56))
        val lead = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 26, 22); strokeWidth = 6f; style = Paint.Style.STROKE }
        val em = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(42, 198, 108); style = Paint.Style.FILL }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(228, 196, 98); style = Paint.Style.FILL }
        val mint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(122, 232, 168); style = Paint.Style.FILL }
        if (isRose) {
            c.drawCircle(128f, 128f, 118f, em)
            c.drawCircle(128f, 128f, 118f, lead)
            // Iconic angular Doom mask silhouette in luminous pale gold/green glass!
            val lEye = Path().apply { moveTo(52f, 88f); lineTo(118f, 118f); lineTo(106f, 162f); lineTo(58f, 146f); close() }
            val rEye = Path().apply { moveTo(204f, 88f); lineTo(138f, 118f); lineTo(150f, 162f); lineTo(198f, 146f); close() }
            c.drawPath(lEye, gold); c.drawPath(lEye, lead)
            c.drawPath(rEye, gold); c.drawPath(rEye, lead)
            for (k in 0 until 8) {
                val a = k * 45.0 * Math.PI / 180.0
                c.drawLine(128f, 128f, 128f + kotlin.math.cos(a).toFloat() * 118f, 128f + kotlin.math.sin(a).toFloat() * 118f, lead)
            }
            c.drawCircle(128f, 128f, 76f, lead)
        } else {
            // Tall lancet arched stained glass with radiant emerald-gold core
            for (r in 0..7) {
                c.drawRect(0f, r * 32f, 256f, (r + 1) * 32f, if (r % 2 == 0) em else mint)
                c.drawLine(0f, r * 32f, 256f, r * 32f, lead)
            }
            c.drawOval(64f, 28f, 192f, 224f, gold)
            c.drawOval(84f, 64f, 172f, 196f, em)
            c.drawLine(128f, 0f, 128f, 256f, lead)
            c.drawLine(64f, 0f, 64f, 256f, lead)
            c.drawLine(192f, 0f, 192f, 256f, lead)
        }
        return loadTexture(bmp, repeat = false)
    }

    /** Sleek retro-futuristic brushed hangar deck texture for the Baxter Building Garage */
    fun createGarageFloorTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(206, 218, 226))
        val panel = Paint().apply { color = Color.rgb(168, 184, 196); strokeWidth = 4f; style = Paint.Style.STROKE }
        val cyan = Paint().apply { color = Color.rgb(42, 188, 226); strokeWidth = 6f }
        for (i in 0..4) {
            val p = i * 64f
            c.drawLine(p, 0f, p, h.toFloat(), panel)
            c.drawLine(0f, p, w.toFloat(), p, panel)
        }
        c.drawLine(128f, 0f, 128f, h.toFloat(), cyan)
        c.drawLine(0f, 128f, w.toFloat(), 128f, cyan)
        return loadTexture(bmp, repeat = true)
    }

    /** Loads a panoramic horizon skyline/mountain backdrop drawable safely (clamped edges, lightweight 1024x512). */
    fun loadHorizonTexture(context: Context, resId: Int, fallbackR: Int, fallbackG: Int, fallbackB: Int): Int {
        return try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
                inScaled = false
            }
            val raw = BitmapFactory.decodeResource(context.resources, resId, opts)
            if (raw != null) {
                val scaled = Bitmap.createScaledBitmap(raw, 1024, 512, true)
                if (scaled !== raw) raw.recycle()
                loadTexture(scaled, repeat = false)
            } else {
                createSolidColorTexture(fallbackR, fallbackG, fallbackB)
            }
        } catch (_: Throwable) {
            createSolidColorTexture(fallbackR, fallbackG, fallbackB)
        }
    }

    /** Golden-hour Midtown Manhattan skyscraper facade texture (0=Art Deco limestone/brick, 1=reflective steel/glass) */
    fun createEarth616BuildingTexture(style: Int): Int {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(616 + style * 29)

        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, size.toFloat(),
                if (style == 1) Color.rgb(66, 86, 112) else Color.rgb(184, 166, 148),
                if (style == 1) Color.rgb(34, 46, 66) else Color.rgb(122, 108, 96),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bg)

        val cols = if (style == 1) 10 else 8
        val rows = 12
        val cw = size.toFloat() / cols
        val ch = size.toFloat() / rows
        val win = Paint(Paint.ANTI_ALIAS_FLAG)
        val mullion = Paint().apply { color = if (style == 1) Color.rgb(42, 54, 70) else Color.rgb(102, 90, 82) }
        for (r in 0 until rows) {
            c.drawRect(0f, r * ch, size.toFloat(), r * ch + 4f, mullion)
            for (col in 0 until cols) {
                val padX = if (style == 1) 4f else 8f
                val padY = if (style == 1) 6f else 8f
                val v = rng.nextFloat()
                win.color = when {
                    v < 0.16f -> Color.rgb(252, 206, 134) // warm golden sunset window glint
                    v < 0.34f -> Color.rgb(236, 178, 128) // coral sky reflection
                    style == 1 -> Color.rgb(82, 118, 152)
                    else -> Color.rgb(58, 70, 86)
                }
                c.drawRect(col * cw + padX, r * ch + padY, (col + 1) * cw - padX, (r + 1) * ch - padY, win)
            }
        }
        // Subtle vertical Art Deco limestone pilasters for style 0
        if (style == 0) {
            val rib = Paint().apply { color = Color.argb(90, 232, 214, 194) }
            for (col in 0..cols step 2) {
                c.drawRect(col * cw - 4f, 0f, col * cw + 4f, size.toFloat(), rib)
            }
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Organic alpha-cutout branch & dense leaf cluster matching the Sketchfab tree references */
    fun createLeafClusterTexture(withered: Boolean = false): Int {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)
        val c = Canvas(bmp)
        val rng = Random(if (withered) 9012 else 4512)

        // Fine branching twigs radiating outward from bottom center
        val twig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (withered) Color.rgb(66, 52, 42) else Color.rgb(74, 58, 38)
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        twig.strokeWidth = 6f
        c.drawLine(s * 0.5f, s * 0.96f, s * 0.5f, s * 0.24f, twig)
        twig.strokeWidth = 4f
        val branches = listOf(
            floatArrayOf(0.50f, 0.78f, 0.16f, 0.44f),
            floatArrayOf(0.50f, 0.74f, 0.84f, 0.42f),
            floatArrayOf(0.50f, 0.58f, 0.20f, 0.26f),
            floatArrayOf(0.50f, 0.56f, 0.82f, 0.24f),
            floatArrayOf(0.50f, 0.42f, 0.30f, 0.14f),
            floatArrayOf(0.50f, 0.40f, 0.72f, 0.14f)
        )
        for (b in branches) {
            c.drawLine(b[0] * s, b[1] * s, b[2] * s, b[3] * s, twig)
        }

        // Dense individual pointed leaves layered with sunlit highlights & deep inner shadows
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val count = if (withered) 115 else 195
        for (i in 0 until count) {
            val angle = rng.nextFloat() * Math.PI.toFloat() * 2f
            val rad = (rng.nextFloat() * 0.86f + 0.14f) * s * 0.42f
            val lx = s * 0.5f + kotlin.math.cos(angle) * rad * 1.05f
            val ly = s * 0.46f + kotlin.math.sin(angle) * rad * 0.92f
            val lw = (9f + rng.nextFloat() * 14f)
            val lh = (4.5f + rng.nextFloat() * 6.5f)
            val rot = rng.nextFloat() * 360f
            val shade = rng.nextFloat()
            leafPaint.color = if (withered) {
                when {
                    shade < 0.35f -> Color.rgb(78, 66, 38)
                    shade < 0.68f -> Color.rgb(104, 82, 42)
                    else -> Color.rgb(66, 76, 36)
                }
            } else {
                when {
                    shade < 0.28f -> Color.rgb(38, 72, 22)
                    shade < 0.58f -> Color.rgb(66, 112, 28)
                    shade < 0.84f -> Color.rgb(98, 146, 34)
                    else -> Color.rgb(128, 174, 44)
                }
            }
            c.save()
            c.translate(lx, ly)
            c.rotate(rot)
            val p = Path().apply {
                moveTo(-lw, 0f)
                quadTo(0f, -lh * 1.45f, lw, 0f)
                quadTo(0f, lh * 1.45f, -lw, 0f)
                close()
            }
            c.drawPath(p, leafPaint)
            c.restore()
        }
        return loadTexture(bmp, repeat = false)
    }

    /** Deeply fissured organic tree bark texture */
    fun createBarkTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(78, 62, 46))
        val rng = Random(3131)
        val furrow = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 120) {
            val x = rng.nextFloat() * w
            val y = rng.nextFloat() * h
            val len = 30f + rng.nextFloat() * 90f
            val thick = 2f + rng.nextFloat() * 5f
            val v = rng.nextInt(40)
            furrow.color = Color.argb(175, 42 + v, 34 + v / 2, 24 + v / 2)
            furrow.strokeWidth = thick
            c.drawLine(x, y, x + (rng.nextFloat() - 0.5f) * 8f, y + len, furrow)
        }
        val moss = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(72, 68, 92, 42) }
        repeat(16) {
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, 10f + rng.nextFloat() * 22f, moss)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Weathered rusted steel drum texture matching the "Árbol en lata" Sketchfab reference */
    fun createRustyBarrelTexture(): Int {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(92, 72, 62))
        val rng = Random(8801)
        val rust = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(160) {
            val tone = rng.nextFloat()
            rust.color = when {
                tone < 0.45f -> Color.argb(120, 128, 72, 44)
                tone < 0.78f -> Color.argb(110, 68, 60, 56)
                else -> Color.argb(100, 154, 96, 56)
            }
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, 6f + rng.nextFloat() * 20f, rust)
        }
        val seam = Paint().apply { color = Color.argb(150, 38, 28, 24); strokeWidth = 4f }
        c.drawLine(0f, 12f, w.toFloat(), 12f, seam)
        c.drawLine(0f, h - 12f, w.toFloat(), h - 12f, seam)
        return loadTexture(bmp, repeat = true)
    }

    /** Stately weathered red-brick masonry texture for X-Mansion exterior */
    fun createRedBrickTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(164, 154, 146)) // mortar
        val rng = Random(10005)
        val brick = Paint()
        val rows = 16; val cols = 6
        val bh = h.toFloat() / rows; val bw = w.toFloat() / cols
        for (r in 0 until rows) {
            val off = if (r % 2 == 0) 0f else bw * 0.5f
            for (col in -1..cols) {
                val x0 = col * bw + off + 1.5f
                val y0 = r * bh + 1.5f
                val d = rng.nextInt(34) - 17
                brick.color = Color.rgb((138 + d).coerceIn(90, 185), (68 + d / 2).coerceIn(40, 100), (62 + d / 2).coerceIn(36, 94))
                c.drawRect(x0, y0, x0 + bw - 3f, y0 + bh - 3f, brick)
            }
        }
        // Subtle soot/damage streaks for ruined X-Mansion mood
        val soot = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(10) {
            soot.color = Color.argb(45, 24, 20, 18)
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, 18f + rng.nextFloat() * 34f, soot)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Ornate crimson, cream, navy & gold Persian foyer rug matching the X-Mansion interior photo */
    fun createPersianRugTexture(): Int {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(112, 34, 30))
        val borderCream = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(206, 184, 144); style = Paint.Style.STROKE; strokeWidth = 24f }
        val borderNavy = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 42, 62); style = Paint.Style.STROKE; strokeWidth = 10f }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(194, 152, 74); style = Paint.Style.STROKE; strokeWidth = 6f }
        val creamFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(196, 174, 134); style = Paint.Style.FILL }
        c.drawRect(22f, 22f, w - 22f, h - 22f, borderCream)
        c.drawRect(44f, 44f, w - 44f, h - 44f, borderNavy)
        c.drawRect(66f, 66f, w - 66f, h - 66f, gold)
        // Central medallion
        val med = Path().apply {
            moveTo(256f, 118f); lineTo(368f, 256f); lineTo(256f, 394f); lineTo(144f, 256f); close()
        }
        c.drawPath(med, creamFill)
        c.drawPath(med, borderNavy)
        c.drawCircle(256f, 256f, 68f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(98, 28, 24) })
        c.drawCircle(256f, 256f, 68f, gold)
        c.drawCircle(256f, 256f, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(204, 168, 96) })
        // Weathered dust/ash scorch patches for destroyed X-Mansion mood
        val rng = Random(7741)
        val ash = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(18) {
            ash.color = Color.argb(46, 36, 30, 26)
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, 18f + rng.nextFloat() * 44f, ash)
        }
        return loadTexture(bmp, repeat = false)
    }

    /** Dark warm mahogany hardwood plank floor for X-Mansion foyer */
    fun createDarkWoodFloorTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(84, 52, 32))
        val rng = Random(5150)
        val plank = Paint()
        val line = Paint().apply { color = Color.rgb(38, 22, 12); strokeWidth = 2.5f }
        for (row in 0 until 8) {
            val y = row * 32f
            val d = rng.nextInt(26) - 13
            plank.color = Color.rgb((88 + d).coerceIn(50, 125), (54 + d / 2).coerceIn(30, 82), (32 + d / 2).coerceIn(18, 55))
            c.drawRect(0f, y, w.toFloat(), y + 32f, plank)
            c.drawLine(0f, y, w.toFloat(), y, line)
            val seamX = ((row * 97) % 256).toFloat()
            c.drawLine(seamX, y, seamX, y + 32f, line)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Sleek dark reflective concrete floor texture matching the New Avengers Tower interior photo */
    fun createDarkConcreteFloorTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(54, 58, 64))
        val rng = Random(6169)
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(60) {
            val bright = rng.nextInt(32) - 14
            sheen.color = Color.argb(45, (64 + bright).coerceIn(30, 118), (68 + bright).coerceIn(34, 122), (74 + bright).coerceIn(38, 128))
            c.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, 14f + rng.nextFloat() * 44f, sheen)
        }
        val joint = Paint().apply { color = Color.argb(95, 28, 30, 34); strokeWidth = 2f }
        for (i in 0..4) {
            val p = i * 64f
            c.drawLine(p, 0f, p, h.toFloat(), joint)
            c.drawLine(0f, p, w.toFloat(), p, joint)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Warm backlit amber-orange glass grid column matching the New Avengers Tower interior photo */
    fun createAmberGridTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val grad = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(252, 168, 42), Color.rgb(218, 98, 16), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), grad)
        val cell = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(6167)
        for (r in 0 until 8) {
            for (col in 0 until 4) {
                val glow = rng.nextInt(40) - 12
                cell.color = Color.rgb((248 + glow).coerceIn(195, 255), (156 + glow).coerceIn(92, 212), (42 + glow / 2).coerceIn(18, 90))
                c.drawRect(col * 64f + 4f, r * 32f + 3f, (col + 1) * 64f - 4f, (r + 1) * 32f - 3f, cell)
            }
        }
        val bar = Paint().apply { color = Color.rgb(38, 28, 20); strokeWidth = 4f }
        for (r in 0..8) c.drawLine(0f, r * 32f, w.toFloat(), r * 32f, bar)
        for (col in 0..4) c.drawLine(col * 64f, 0f, col * 64f, h.toFloat(), bar)
        return loadTexture(bmp, repeat = true)
    }

    /** Weathered ruined rubble stone texture for Sentinel Zone battlefield */
    fun createRuinedStoneTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(58, 62, 64))
        val rng = Random(1999)
        val patch = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(180) {
            val d = rng.nextInt(40) - 20
            patch.color = Color.argb(120, (62 + d).coerceIn(24, 110), (66 + d).coerceIn(28, 112), (66 + d).coerceIn(28, 114))
            c.drawRect(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * w, rng.nextFloat() * h, patch)
        }
        val crack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 24, 24); strokeWidth = 3.5f; style = Paint.Style.STROKE }
        repeat(14) {
            val p = Path()
            var x = rng.nextFloat() * w; var y = rng.nextFloat() * h
            p.moveTo(x, y)
            repeat(4) {
                x += (rng.nextFloat() - 0.5f) * 56f
                y += (rng.nextFloat() - 0.5f) * 56f
                p.lineTo(x, y)
            }
            c.drawPath(p, crack)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Authentic brick-stud top surface texture (white base so it tints cleanly to lavender, white, orange, etc.) */
    fun createStudPlateTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(242, 242, 246))
        val cell = 64f
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(58, 40, 40, 56) }
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 255, 255) }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(228, 228, 234) }
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(72, 110, 110, 128)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        for (ry in 0 until 4) {
            for (rx in 0 until 4) {
                val cx = rx * cell + cell * 0.5f
                val cy = ry * cell + cell * 0.5f
                c.drawCircle(cx + 2.5f, cy + 3.5f, 19.5f, shadow)
                c.drawCircle(cx, cy, 19f, rim)
                c.drawCircle(cx, cy, 15f, inner)
                c.drawCircle(cx, cy, 19f, ring)
            }
        }
        val seam = Paint().apply { color = Color.argb(26, 50, 50, 68); strokeWidth = 2f }
        c.drawLine(0f, 128f, w.toFloat(), 128f, seam)
        return loadTexture(bmp, repeat = true)
    }

    /** Split 2x2 louvered metallic silver vertical-bar grille matching the classic brick car front screenshot */
    fun createCarGrilleTexture(): Int {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(168, 166, 162))
        val slotDark = Paint().apply { color = Color.rgb(52, 50, 50) }
        val bezel = Paint().apply {
            color = Color.rgb(206, 204, 198)
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val frameDark = Paint().apply {
            color = Color.rgb(98, 96, 92)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        for (row in 0..1) {
            for (col in 0..1) {
                val x0 = col * 128f + 10f
                val y0 = row * 64f + 8f
                val x1 = (col + 1) * 128f - 10f
                val y1 = (row + 1) * 64f - 8f
                c.drawRect(x0, y0, x1, y1, Paint().apply { color = Color.rgb(142, 140, 136) })
                // 4 crisp vertical dark louver slots inside each bay
                for (s in 0..3) {
                    val sx = x0 + 14f + s * 22f
                    c.drawRect(sx, y0 + 8f, sx + 10f, y1 - 8f, slotDark)
                }
                c.drawRect(x0, y0, x1, y1, bezel)
                c.drawRect(x0 - 2f, y0 - 2f, x1 + 2f, y1 + 2f, frameDark)
            }
        }
        return loadTexture(bmp, repeat = false)
    }

    /** Deep chevron grooved black rubber tire tread texture matching both car & motorcycle wheels */
    fun createTireTreadTexture(): Int {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(22, 23, 26))
        val groove = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(6, 6, 8)
            strokeWidth = 6f
            style = Paint.Style.STROKE
        }
        val lug = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(42, 44, 48)
            strokeWidth = 4f
            style = Paint.Style.STROKE
        }
        var y = 0f
        while (y < h) {
            c.drawLine(0f, y, 64f, y + 12f, groove)
            c.drawLine(64f, y + 12f, 128f, y, groove)
            c.drawLine(0f, y + 8f, 64f, y + 20f, lug)
            c.drawLine(64f, y + 20f, 128f, y + 8f, lug)
            y += 22f
        }
        c.drawLine(64f, 0f, 64f, h.toFloat(), groove)
        return loadTexture(bmp, repeat = true)
    }

    /** Dark Technic chassis beam texture with evenly spaced recessed circular pin holes */
    fun createTechnicBeamTexture(): Int {
        val w = 256; val h = 64
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(26, 28, 32))
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(58, 60, 68); style = Paint.Style.STROKE; strokeWidth = 3f }
        val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(8, 9, 11) }
        for (i in 0 until 6) {
            val cx = 22f + i * 42f
            c.drawCircle(cx, 32f, 15f, hole)
            c.drawCircle(cx, 32f, 15f, rim)
        }
        return loadTexture(bmp, repeat = true)
    }

    // ==================== SHANG-CHI, NAMOR & BEAST TEXTURES ====================

    /** Red armored martial-arts tunic torso matching Shang-Chi minifigure reference */
    fun createShangChiTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(176, 22, 26))
        val darkRed = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(122, 14, 18); style = Paint.Style.FILL }
        val seam = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(28, 22, 24); strokeWidth = 9f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val thinSeam = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 26, 28); strokeWidth = 5f; style = Paint.Style.STROKE }
        val trimGrey = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 62, 64); style = Paint.Style.FILL }
        val cx = 256f

        // Shaded inner chest V & darker waist armor panels
        val vChest = Path().apply { moveTo(cx - 110f, 90f); lineTo(cx + 110f, 90f); lineTo(cx, 250f); close() }
        c.drawPath(vChest, darkRed)
        c.drawRect(0f, 360f, 82f, 512f, trimGrey)
        c.drawRect(430f, 360f, 512f, 512f, trimGrey)
        // Crossed diagonal martial-arts straps across chest
        for (o in listOf(-32f, 0f, 32f, 64f)) {
            c.drawLine(cx - 190f, 130f + o, cx + 60f, 440f + o * 0.4f, seam)
            c.drawLine(cx + 190f, 130f + o, cx - 60f, 440f + o * 0.4f, seam)
        }
        // Central placket & geometric rib stitching
        c.drawLine(cx, 120f, cx, 500f, seam)
        c.drawLine(cx - 18f, 220f, cx - 18f, 500f, thinSeam)
        c.drawLine(cx + 18f, 220f, cx + 18f, 500f, thinSeam)
        // Horizontal dark waist armor tabs
        for (y in listOf(388f, 424f, 460f)) {
            c.drawLine(14f, y, 76f, y, thinSeam)
            c.drawLine(436f, y, 498f, y, thinSeam)
        }
        // Back tunic panel lines
        val bx = 768f
        c.drawLine(bx, 60f, bx, 500f, seam)
        c.drawLine(bx - 165f, 140f, bx, 310f, seam)
        c.drawLine(bx + 165f, 140f, bx, 310f, seam)
        c.drawRect(512f, 420f, 1024f, 466f, trimGrey)
        return loadTexture(bmp, repeat = false)
    }

    /** Serious peach minifigure face matching Shang-Chi reference */
    fun createShangChiFaceTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(236, 196, 170))
        val cx = w * 0.5f; val cy = h * 0.52f
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 18, 22); style = Paint.Style.FILL }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 252, 254); style = Paint.Style.FILL }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 24, 20); strokeWidth = 6f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val cheek = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(168, 114, 88); strokeWidth = 4f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        // Determined eyebrows angled slightly inward
        c.drawLine(cx - 50f, cy - 26f, cx - 12f, cy - 18f, line)
        c.drawLine(cx + 50f, cy - 26f, cx + 12f, cy - 18f, line)
        c.drawLine(cx - 4f, cy - 22f, cx + 4f, cy - 22f, cheek)
        // Sharp black eyes with crisp white glint
        c.drawCircle(cx - 24f, cy - 6f, 10f, black)
        c.drawCircle(cx + 24f, cy - 6f, 10f, black)
        c.drawCircle(cx - 21f, cy - 9f, 3.2f, white)
        c.drawCircle(cx + 27f, cy - 9f, 3.2f, white)
        // Sculpted cheek lines & downturned serious mouth
        c.drawLine(cx - 56f, cy + 12f, cx - 44f, cy + 32f, cheek)
        c.drawLine(cx + 56f, cy + 12f, cx + 44f, cy + 32f, cheek)
        val mouth = Path().apply { moveTo(cx - 20f, cy + 34f); quadTo(cx, cy + 26f, cx + 20f, cy + 34f) }
        c.drawPath(mouth, line)
        return loadTexture(bmp, repeat = false)
    }

    /** Jet-black legs with vertical wavy silver-white stripe & subtle dark red/grey toe caps */
    fun createShangChiLegAtlasTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(20, 22, 26))
        val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 226, 232); strokeWidth = 9f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val seam = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(122, 128, 136); strokeWidth = 4f; style = Paint.Style.STROKE }
        val wave = Path().apply {
            moveTo(w * 0.50f, 10f)
            quadTo(w * 0.42f, 54f, w * 0.54f, 96f)
            quadTo(w * 0.62f, 138f, w * 0.46f, 180f)
            quadTo(w * 0.40f, 206f, w * 0.52f, 224f)
        }
        c.drawPath(wave, stripe)
        c.drawLine(w * 0.22f, 14f, w * 0.22f, 185f, seam)
        // Subtle red & charcoal shoe toe cap trim at bottom
        c.drawRect(12f, 226f, w - 12f, 240f, Paint().apply { color = Color.rgb(52, 54, 60) })
        c.drawRect(12f, 240f, w - 12f, 250f, Paint().apply { color = Color.rgb(146, 24, 28) })
        return loadTexture(bmp, repeat = false)
    }

    /** Bare muscular bronze torso with ornate golden Talokanil collar necklace & Mesoamerican belt */
    fun createNamorTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(196, 114, 58))
        val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(148, 76, 34); strokeWidth = 7f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(242, 194, 46); style = Paint.Style.FILL }
        val goldDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(156, 98, 20); strokeWidth = 5f; style = Paint.Style.STROKE }
        val redBead = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(138, 34, 24); style = Paint.Style.FILL }
        val whiteBead = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(246, 242, 226); style = Paint.Style.FILL }
        val teal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 178, 168); style = Paint.Style.FILL }
        val cx = 256f

        // Muscular bronze pectoral & abs shading
        val pec = Path().apply { moveTo(cx - 126f, 232f); quadTo(cx - 56f, 272f, cx, 244f); quadTo(cx + 56f, 272f, cx + 126f, 232f) }
        c.drawPath(pec, shade)
        c.drawLine(cx, 248f, cx, 398f, shade)
        c.drawLine(cx - 64f, 304f, cx + 64f, 304f, shade)
        c.drawLine(cx - 56f, 356f, cx + 56f, 356f, shade)

        // Ornate multi-row golden collar necklace on upper chest
        c.drawArc(cx - 196f, -158f, cx + 196f, 184f, 0f, 180f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(138, 34, 24); strokeWidth = 76f; style = Paint.Style.STROKE
        })
        c.drawArc(cx - 188f, -150f, cx + 188f, 176f, 0f, 180f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(242, 194, 46); strokeWidth = 42f; style = Paint.Style.STROKE
        })
        for (i in 0..14) {
            val ang = Math.toRadians(14.0 + i * 10.8)
            val rx = cx + (Math.cos(ang) * 182.0).toFloat()
            val ry = 14f + (Math.sin(ang) * 172.0).toFloat()
            c.drawCircle(rx, ry, 9f, whiteBead)
            c.drawCircle(rx, ry - 18f, 6f, redBead)
            c.drawCircle(rx, ry + 18f, 7f, gold)
        }
        // Ornate Mesoamerican gold belt with central carved emblem
        c.drawRect(0f, 404f, 512f, 492f, gold)
        c.drawRect(0f, 404f, 512f, 418f, redBead)
        c.drawRect(0f, 478f, 512f, 492f, teal)
        for (x in 16 until 500 step 42) {
            c.drawRect(x.toFloat(), 426f, (x + 26).toFloat(), 470f, goldDark)
        }
        // Central carved gold medallion buckle
        c.drawRoundRect(cx - 56f, 386f, cx + 56f, 496f, 20f, 20f, gold)
        c.drawRoundRect(cx - 56f, 386f, cx + 56f, 496f, 20f, 20f, goldDark)
        c.drawCircle(cx, 441f, 24f, goldDark)
        c.drawCircle(cx, 441f, 12f, teal)

        // Back shading & golden belt continuation
        val bx = 768f
        c.drawLine(bx, 120f, bx, 396f, shade)
        c.drawLine(bx - 96f, 148f, bx - 44f, 272f, shade)
        c.drawLine(bx + 96f, 148f, bx + 44f, 272f, shade)
        c.drawRect(512f, 404f, 1024f, 492f, gold)
        c.drawRect(512f, 404f, 1024f, 418f, redBead)
        c.drawRect(512f, 478f, 1024f, 492f, teal)
        return loadTexture(bmp, repeat = false)
    }

    /** Intense bronze minifigure face matching Namor reference */
    fun createNamorFaceTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(196, 114, 58))
        val cx = w * 0.5f; val cy = h * 0.52f
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 16, 18); style = Paint.Style.FILL }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 252, 254); style = Paint.Style.FILL }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(28, 18, 14); strokeWidth = 6.5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val cheek = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(138, 68, 28); strokeWidth = 4f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        // Fierce sharply angled brows
        val lBrow = Path().apply { moveTo(cx - 56f, cy - 18f); lineTo(cx - 34f, cy - 30f); lineTo(cx - 10f, cy - 16f) }
        val rBrow = Path().apply { moveTo(cx + 56f, cy - 18f); lineTo(cx + 34f, cy - 30f); lineTo(cx + 10f, cy - 16f) }
        c.drawPath(lBrow, line); c.drawPath(rBrow, line)
        // Glossy eyes
        c.drawCircle(cx - 24f, cy - 6f, 10f, black); c.drawCircle(cx + 24f, cy - 6f, 10f, black)
        c.drawCircle(cx - 21f, cy - 9f, 3.2f, white); c.drawCircle(cx + 27f, cy - 9f, 3.2f, white)
        c.drawLine(cx - 58f, cy + 12f, cx - 44f, cy + 32f, cheek)
        c.drawLine(cx + 58f, cy + 12f, cx + 44f, cy + 32f, cheek)
        // Stern flat mouth
        c.drawLine(cx - 24f, cy + 30f, cx + 24f, cy + 30f, line)
        return loadTexture(bmp, repeat = false)
    }

    /** Bare bronze legs topped with turquoise-teal & gold Aztec/Talokanil chevron trunks */
    fun createNamorLegAtlasTexture(classicGreen: Boolean): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(196, 114, 58))
        val trunksBase = if (classicGreen) Color.rgb(20, 112, 68) else Color.rgb(28, 178, 168)
        c.drawRect(0f, 0f, w.toFloat(), 96f, Paint().apply { color = trunksBase })
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(242, 198, 48); strokeWidth = 9f; style = Paint.Style.STROKE }
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 88, 92); strokeWidth = 5f; style = Paint.Style.STROKE }
        // Diagonal geometric chevron pattern matching reference shorts
        for (x in -32 until w + 48 step 36) {
            c.drawLine(x.toFloat(), 0f, (x + 48).toFloat(), 92f, gold)
            c.drawLine((x + 18).toFloat(), 0f, (x - 30).toFloat(), 92f, dark)
        }
        c.drawRect(0f, 84f, w.toFloat(), 98f, Paint().apply { color = Color.rgb(242, 194, 46) })
        return loadTexture(bmp, repeat = false)
    }

    /** Royal cobalt-blue furry body texture with dark navy fur tufts matching Beast BigFig reference */
    fun createBeastFurTexture(): Int {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(26, 86, 162))
        val darkFur = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 42, 88); strokeWidth = 4.5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val hiFur = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(52, 118, 200); strokeWidth = 3f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val rng = Random(10005)
        for (i in 0 until 72) {
            val x = rng.nextFloat() * w
            val y = rng.nextFloat() * h
            val p = Path().apply {
                moveTo(x, y)
                lineTo(x + 7f, y + 12f)
                lineTo(x + 14f, y + 2f)
                lineTo(x + 21f, y + 15f)
            }
            c.drawPath(p, if (i % 4 == 0) hiFur else darkFur)
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Beast cobalt-blue fanged face texture (with optional round black scientist glasses matching inset!) */
    fun createBeastFaceTexture(withGlasses: Boolean): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(28, 90, 168))
        val cx = w * 0.5f; val cy = h * 0.52f
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 16, 22); style = Paint.Style.FILL }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 252, 255); style = Paint.Style.FILL }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(10, 26, 52); strokeWidth = 7f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val darkFur = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 46, 94); strokeWidth = 5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }

        // Bushy dark furrowed brows
        c.drawLine(cx - 56f, cy - 30f, cx - 10f, cy - 16f, black)
        c.drawLine(cx + 56f, cy - 30f, cx + 10f, cy - 16f, black)
        c.drawLine(cx - 56f, cy - 30f, cx - 10f, cy - 16f, line)
        c.drawLine(cx + 56f, cy - 30f, cx + 10f, cy - 16f, line)
        // Cheek fur creases
        c.drawLine(cx - 64f, cy + 6f, cx - 44f, cy + 22f, darkFur)
        c.drawLine(cx + 64f, cy + 6f, cx + 44f, cy + 22f, darkFur)
        // Expressive eyes
        c.drawCircle(cx - 26f, cy - 4f, 11f, black)
        c.drawCircle(cx + 26f, cy - 4f, 11f, black)
        c.drawCircle(cx - 23f, cy - 7f, 3.8f, white)
        c.drawCircle(cx + 29f, cy - 7f, 3.8f, white)
        // Broad blue nose bridge hint
        c.drawLine(cx - 10f, cy + 12f, cx + 10f, cy + 12f, darkFur)
        // Scowl mouth with two crisp white lower fangs!
        val mouth = Path().apply { moveTo(cx - 32f, cy + 32f); quadTo(cx, cy + 26f, cx + 32f, cy + 32f) }
        c.drawPath(mouth, line)
        val fL = Path().apply { moveTo(cx - 22f, cy + 31f); lineTo(cx - 17f, cy + 19f); lineTo(cx - 12f, cy + 30f); close() }
        val fR = Path().apply { moveTo(cx + 12f, cy + 30f); lineTo(cx + 17f, cy + 19f); lineTo(cx + 22f, cy + 31f); close() }
        c.drawPath(fL, white); c.drawPath(fR, white)

        if (withGlasses) {
            // Iconic round black-rimmed glasses with bright diagonal glass reflection!
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(16, 18, 22); strokeWidth = 6.5f; style = Paint.Style.STROKE }
            val glare = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(130, 240, 248, 255); strokeWidth = 5f; style = Paint.Style.STROKE }
            c.drawCircle(cx - 26f, cy - 4f, 20f, rim)
            c.drawCircle(cx + 26f, cy - 4f, 20f, rim)
            c.drawLine(cx - 6f, cy - 4f, cx + 6f, cy - 4f, rim)
            c.drawLine(cx - 46f, cy - 6f, cx - 78f, cy - 10f, rim)
            c.drawLine(cx + 46f, cy - 6f, cx + 78f, cy - 10f, rim)
            c.drawLine(cx - 35f, cy + 4f, cx - 18f, cy - 14f, glare)
            c.drawLine(cx + 17f, cy + 4f, cx + 34f, cy - 14f, glare)
        }
        return loadTexture(bmp, repeat = false)
    }

    /** Peggy Carter LEGO-style face matching reference: warm peach skin, arched brows, eyelashes & crimson smile */
    fun createPeggyFaceTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(242, 206, 178))
        val cx = w * 0.5f; val cy = h * 0.54f
        val darkBrown = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(66, 38, 22); strokeWidth = 6f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        }
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 16, 18); style = Paint.Style.FILL }
        val lash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 16, 18); strokeWidth = 4.5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 252, 254); style = Paint.Style.FILL }
        // Arched dark brows
        val lBrow = Path().apply { moveTo(cx - 42f, cy - 26f); quadTo(cx - 26f, cy - 36f, cx - 10f, cy - 28f) }
        val rBrow = Path().apply { moveTo(cx + 10f, cy - 28f); quadTo(cx + 26f, cy - 36f, cx + 42f, cy - 26f) }
        c.drawPath(lBrow, darkBrown); c.drawPath(rBrow, darkBrown)
        // Glossy eyes with crisp catchlights & 1940s winged eyelashes
        c.drawCircle(cx - 24f, cy - 8f, 9.5f, black)
        c.drawCircle(cx + 24f, cy - 8f, 9.5f, black)
        c.drawCircle(cx - 21f, cy - 11f, 3.2f, white)
        c.drawCircle(cx + 27f, cy - 11f, 3.2f, white)
        c.drawLine(cx - 32f, cy - 14f, cx - 40f, cy - 20f, lash)
        c.drawLine(cx + 32f, cy - 14f, cx + 40f, cy - 20f, lash)
        // Cheerful crimson-red lipstick smile
        val mouthDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 14, 16); strokeWidth = 5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        }
        val lipFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(196, 36, 30); strokeWidth = 10f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        }
        val smile = Path().apply { moveTo(cx - 24f, cy + 24f); quadTo(cx - 2f, cy + 44f, cx + 24f, cy + 22f) }
        c.drawPath(smile, lipFill)
        c.drawPath(smile, mouthDark)
        return loadTexture(bmp, repeat = false)
    }

    /** Peggy Carter khaki/tan SSR military officer jacket torso matching reference photo */
    fun createPeggyTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Tan / khaki uniform base
        c.drawColor(Color.rgb(194, 168, 126))
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 24, 16); strokeWidth = 6f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 20, 18); style = Paint.Style.FILL }
        val shirtWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(246, 246, 242); style = Paint.Style.FILL }
        val oliveTie = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(156, 174, 108); style = Paint.Style.FILL }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(206, 152, 52); style = Paint.Style.FILL }
        val goldShade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(142, 98, 24); strokeWidth = 4f; style = Paint.Style.STROKE }
        val beltBrown = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(112, 76, 52); style = Paint.Style.FILL }
        val buckleSilver = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(164, 150, 132); style = Paint.Style.FILL }
        val cx = 256f

        // Subtle curved feminine waist shadows
        val lW = Path().apply { moveTo(0f, 512f); lineTo(56f, 512f); quadTo(100f, 360f, 24f, 190f); lineTo(0f, 190f); close() }
        val rW = Path().apply { moveTo(512f, 512f); lineTo(456f, 512f); quadTo(412f, 360f, 488f, 190f); lineTo(512f, 190f); close() }
        c.drawPath(lW, black); c.drawPath(rW, black)

        // Crisp white shirt V-opening at collar
        val vShirt = Path().apply { moveTo(cx - 102f, 0f); lineTo(cx + 102f, 0f); lineTo(cx, 195f); close() }
        c.drawPath(vShirt, shirtWhite)
        c.drawPath(vShirt, outline)
        // Olive-green necktie
        val tieKnot = Path().apply { moveTo(cx - 26f, 26f); lineTo(cx + 26f, 26f); lineTo(cx + 18f, 70f); lineTo(cx - 18f, 70f); close() }
        val tieBody = Path().apply { moveTo(cx - 18f, 70f); lineTo(cx + 18f, 70f); lineTo(cx + 38f, 148f); lineTo(cx, 188f); lineTo(cx - 38f, 148f); close() }
        c.drawPath(tieBody, oliveTie); c.drawPath(tieBody, outline)
        c.drawPath(tieKnot, oliveTie); c.drawPath(tieKnot, outline)
        // White shirt collar flaps
        val colL = Path().apply { moveTo(cx - 106f, 0f); lineTo(cx - 24f, 10f); lineTo(cx - 60f, 92f); close() }
        val colR = Path().apply { moveTo(cx + 106f, 0f); lineTo(cx + 24f, 10f); lineTo(cx + 60f, 92f); close() }
        c.drawPath(colL, shirtWhite); c.drawPath(colL, outline)
        c.drawPath(colR, shirtWhite); c.drawPath(colR, outline)

        // Center jacket placket & small gold buttons
        c.drawLine(cx - 18f, 196f, cx - 18f, 404f, outline)
        c.drawLine(cx + 18f, 196f, cx + 18f, 404f, outline)
        for (by in listOf(228f, 286f, 344f)) {
            c.drawCircle(cx, by, 7f, outline)
        }
        // Two buttoned chest flap pockets
        c.drawRoundRect(cx - 154f, 210f, cx - 50f, 332f, 10f, 10f, outline)
        c.drawLine(cx - 154f, 248f, cx - 102f, 266f, outline); c.drawLine(cx - 50f, 248f, cx - 102f, 266f, outline)
        c.drawCircle(cx - 102f, 248f, 6f, outline)
        c.drawRoundRect(cx + 50f, 210f, cx + 154f, 332f, 10f, 10f, outline)
        c.drawLine(cx + 50f, 248f, cx + 102f, 266f, outline); c.drawLine(cx + 154f, 248f, cx + 102f, 266f, outline)
        c.drawCircle(cx + 102f, 248f, 6f, outline)

        // Braided golden aiguillette shoulder cord on Peggy's right (viewer left)
        for (i in 0..6) {
            val ax = cx - 122f - i * 10f
            val ay = 98f + i * 32f
            c.drawOval(ax - 12f, ay - 22f, ax + 12f, ay + 22f, gold)
            c.drawOval(ax - 12f, ay - 22f, ax + 12f, ay + 22f, goldShade)
        }
        // Shoulder rank pins
        c.drawRect(cx - 146f, 34f, cx - 110f, 64f, gold); c.drawRect(cx - 146f, 34f, cx - 110f, 64f, outline)
        c.drawRect(cx + 110f, 34f, cx + 146f, 64f, gold); c.drawRect(cx + 110f, 34f, cx + 146f, 64f, outline)

        // Golden shield-star officer badge on viewer right chest
        val bx = cx + 124f; val by = 212f
        val shield = Path().apply {
            moveTo(bx, by - 58f); lineTo(bx + 44f, by - 40f); lineTo(bx + 48f, by + 16f)
            quadTo(bx + 32f, by + 56f, bx, by + 68f)
            quadTo(bx - 32f, by + 56f, bx - 48f, by + 16f); lineTo(bx - 44f, by - 40f); close()
        }
        c.drawPath(shield, gold); c.drawPath(shield, outline)
        c.drawCircle(bx, by + 4f, 30f, goldShade)
        val star = Path().apply {
            for (k in 0..9) {
                val r = if (k % 2 == 0) 22f else 9f
                val ang = Math.toRadians((k * 36 - 90).toDouble())
                val sx = bx + (kotlin.math.cos(ang) * r).toFloat()
                val sy = by + 4f + (kotlin.math.sin(ang) * r).toFloat()
                if (k == 0) moveTo(sx, sy) else lineTo(sx, sy)
            }
            close()
        }
        c.drawPath(star, outline)

        // Dark-brown leather belt with rectangular silver buckle & side eyelets
        c.drawRect(36f, 404f, 476f, 478f, beltBrown)
        c.drawRect(36f, 404f, 476f, 478f, outline)
        c.drawRect(cx - 42f, 396f, cx + 42f, 486f, buckleSilver)
        c.drawRect(cx - 42f, 396f, cx + 42f, 486f, outline)
        for (ex in listOf(cx + 88f, cx + 112f)) {
            c.drawCircle(ex, 424f, 6f, outline); c.drawCircle(ex, 456f, 6f, outline)
        }
        // Back panel belt & jacket seam
        c.drawRect(512f, 404f, 1024f, 478f, beltBrown)
        c.drawLine(768f, 60f, 768f, 404f, outline)
        return loadTexture(bmp, repeat = false)
    }

    /** Peggy Carter emerald/navy plaid pleated skirt over bare peach legs & glossy black heels */
    fun createPeggyLegAtlasTexture(): Int {
        val w = 256; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Upper 62% = dark emerald/navy tartan pleated skirt
        c.drawColor(Color.rgb(22, 62, 56))
        val navy = Paint().apply { color = Color.rgb(16, 36, 56) }
        val teal = Paint().apply { color = Color.rgb(34, 88, 82) }
        val pleat = Paint().apply { color = Color.rgb(10, 24, 24); strokeWidth = 5f }
        // Tartan vertical/horizontal checks
        for (x in 0 until w step 48) {
            c.drawRect(x.toFloat(), 0f, (x + 18).toFloat(), 320f, navy)
            c.drawRect((x + 28).toFloat(), 0f, (x + 36).toFloat(), 320f, teal)
        }
        for (y in 0 until 320 step 56) {
            c.drawRect(0f, y.toFloat(), w.toFloat(), (y + 18).toFloat(), navy)
            c.drawRect(0f, (y + 30).toFloat(), w.toFloat(), (y + 38).toFloat(), teal)
        }
        for (px in listOf(64f, 128f, 192f)) c.drawLine(px, 0f, px, 320f, pleat)
        // Bare peach shins below skirt hem
        c.drawRect(0f, 316f, w.toFloat(), 436f, Paint().apply { color = Color.rgb(242, 206, 178) })
        // Dark hem line
        c.drawRect(0f, 310f, w.toFloat(), 326f, Paint().apply { color = Color.rgb(14, 22, 24) })
        // Glossy black shoes / heels at bottom
        c.drawRect(0f, 434f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.rgb(20, 22, 26) })
        return loadTexture(bmp, repeat = false)
    }

    // ==================== ACT 4 ROSTER & NPC TEXTURES ====================

    /** Ant-Man classic crimson/black/silver LEGO suit torso with chest Pym regulator dial & belt */
    fun createAntManTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(26, 28, 34))
        val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(198, 28, 34) }
        val redDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(140, 18, 24) }
        val silver = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(198, 206, 214) }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(12, 12, 16); strokeWidth = 5f; style = Paint.Style.STROKE }
        val cx = 256f
        // Iconic red chest V-panels
        val vPanel = Path().apply {
            moveTo(cx - 170f, 24f); lineTo(cx + 170f, 24f); lineTo(cx + 112f, 360f); lineTo(cx, 392f); lineTo(cx - 112f, 360f); close()
        }
        c.drawPath(vPanel, red); c.drawPath(vPanel, outline)
        // Silver ribs & seams
        c.drawRect(cx - 46f, 24f, cx + 46f, 118f, silver); c.drawRect(cx - 46f, 24f, cx + 46f, 118f, outline)
        c.drawRect(cx - 118f, 178f, cx - 32f, 204f, silver)
        c.drawRect(cx + 32f, 178f, cx + 118f, 204f, silver)
        c.drawRect(cx - 88f, 260f, cx + 88f, 286f, redDark)
        // Circular silver chest regulator button
        c.drawCircle(cx, 152f, 34f, silver); c.drawCircle(cx, 152f, 34f, outline)
        c.drawCircle(cx, 152f, 16f, Paint().apply { color = Color.rgb(220, 46, 46) })
        // Silver & red utility belt
        c.drawRect(0f, 396f, 512f, 472f, Paint().apply { color = Color.rgb(44, 48, 56) })
        c.drawRect(cx - 48f, 390f, cx + 48f, 478f, silver); c.drawRect(cx - 48f, 390f, cx + 48f, 478f, outline)
        // Back panel
        c.drawRect(590f, 40f, 946f, 370f, red)
        c.drawRect(744f, 40f, 792f, 370f, silver)
        c.drawRect(512f, 396f, 1024f, 472f, Paint().apply { color = Color.rgb(44, 48, 56) })
        return loadTexture(bmp, repeat = false)
    }

    /** Ant-Man metallic silver & crimson helmet face with translucent red visor eyes & respirator */
    fun createAntManHelmetFaceTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(186, 194, 204))
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 24, 30) }
        val redVisor = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(224, 42, 46) }
        val visorGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 130, 120) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(26, 28, 34); strokeWidth = 5f; style = Paint.Style.STROKE }
        val cx = w * 0.5f; val cy = h * 0.5f
        // Red forehead crest
        c.drawRect(cx - 95f, 0f, cx + 95f, 52f, Paint().apply { color = Color.rgb(188, 28, 34) })
        // Dark goggle frame + red insectoid lenses
        c.drawRoundRect(cx - 104f, cy - 42f, cx - 10f, cy + 20f, 22f, 22f, dark)
        c.drawRoundRect(cx + 10f, cy - 42f, cx + 104f, cy + 20f, 22f, 22f, dark)
        c.drawRoundRect(cx - 94f, cy - 32f, cx - 20f, cy + 10f, 16f, 16f, redVisor)
        c.drawRoundRect(cx + 20f, cy - 32f, cx + 94f, cy + 10f, 16f, 16f, redVisor)
        c.drawOval(cx - 80f, cy - 26f, cx - 44f, cy - 8f, visorGlow)
        c.drawOval(cx + 44f, cy - 26f, cx + 80f, cy - 8f, visorGlow)
        // Lower silver respirator grille
        c.drawRoundRect(cx - 56f, cy + 26f, cx + 56f, cy + 84f, 12f, 12f, dark)
        for (gx in listOf(cx - 32f, cx, cx + 32f)) {
            c.drawLine(gx, cy + 36f, gx, cy + 74f, Paint().apply { color = Color.rgb(186, 194, 204); strokeWidth = 5f })
        }
        c.drawRoundRect(cx - 56f, cy + 26f, cx + 56f, cy + 84f, 12f, 12f, stroke)
        return loadTexture(bmp, repeat = false)
    }

    /** Ant-Man crimson & charcoal leg atlas */
    fun createAntManLegAtlasTexture(): Int {
        val w = 256; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(26, 28, 34))
        val red = Paint().apply { color = Color.rgb(196, 28, 34) }
        val silver = Paint().apply { color = Color.rgb(186, 194, 204) }
        c.drawRect(0f, 40f, w.toFloat(), 210f, red)
        c.drawRect(24f, 204f, w - 24f, 240f, silver)
        c.drawRect(0f, 340f, w.toFloat(), h.toFloat(), red)
        c.drawRect(0f, 440f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.rgb(20, 22, 26) })
        return loadTexture(bmp, repeat = false)
    }

    /** Bucky (Winter Soldier) dark navy/black tactical jacket torso with chest straps & ammo belt */
    fun createBuckyTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(30, 36, 48))
        val leather = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 20, 26) }
        val silver = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(182, 190, 202) }
        val strap = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(68, 76, 92); strokeWidth = 24f }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(10, 12, 16); strokeWidth = 5f; style = Paint.Style.STROKE }
        val cx = 256f
        // Diagonal tactical chest harness & silver buckles
        c.drawLine(cx - 170f, 20f, cx + 120f, 400f, strap)
        c.drawRect(cx - 48f, 180f, cx + 22f, 226f, silver)
        c.drawRect(cx - 48f, 180f, cx + 22f, 226f, outline)
        // Armored collar & seam lines
        c.drawRect(cx - 88f, 10f, cx + 88f, 64f, leather)
        c.drawLine(cx + 36f, 64f, cx + 36f, 400f, outline)
        // Tactical waist belt & pouches
        c.drawRect(0f, 396f, 512f, 474f, leather)
        for (px in listOf(cx - 140f, cx - 72f, cx + 72f, cx + 140f)) {
            c.drawRect(px - 22f, 408f, px + 22f, 462f, Paint().apply { color = Color.rgb(54, 58, 66) })
            c.drawRect(px - 22f, 408f, px + 22f, 462f, outline)
        }
        c.drawRect(cx - 32f, 402f, cx + 32f, 468f, silver)
        // Back panel
        c.drawRect(512f, 396f, 1024f, 474f, leather)
        c.drawLine(640f, 20f, 896f, 396f, strap)
        return loadTexture(bmp, repeat = false)
    }

    /** Bucky stern face with brown beard stubble */
    fun createBuckyFaceTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(240, 202, 174))
        val beard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 48, 36) }
        val eye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 18, 22) }
        val brow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(48, 34, 24); strokeWidth = 9f; strokeCap = Paint.Cap.ROUND }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cx = w * 0.5f; val cy = h * 0.5f
        // Stubble jaw
        c.drawRoundRect(cx - 72f, cy + 16f, cx + 72f, cy + 78f, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 72, 52, 38) })
        c.drawLine(cx - 64f, cy - 34f, cx - 20f, cy - 22f, brow)
        c.drawLine(cx + 64f, cy - 34f, cx + 20f, cy - 22f, brow)
        c.drawCircle(cx - 38f, cy - 4f, 13f, eye); c.drawCircle(cx + 38f, cy - 4f, 13f, eye)
        c.drawCircle(cx - 42f, cy - 9f, 4f, white); c.drawCircle(cx + 34f, cy - 9f, 4f, white)
        c.drawLine(cx - 32f, cy + 36f, cx + 32f, cy + 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(52, 34, 28); strokeWidth = 7f })
        c.drawRect(cx - 56f, cy + 56f, cx + 56f, cy + 72f, beard)
        return loadTexture(bmp, repeat = false)
    }

    /** Ava Starr (Ghost) white/silver phased stealth suit torso with dark grey panel lines & chest core */
    fun createAvaStarrTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(220, 226, 234))
        val grey = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(72, 78, 88) }
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 38, 46) }
        val redGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(230, 42, 48) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(52, 58, 66); strokeWidth = 6f; style = Paint.Style.STROKE }
        val cx = 256f
        // Stealth ribbing panels
        c.drawRect(cx - 172f, 24f, cx - 90f, 380f, grey)
        c.drawRect(cx + 90f, 24f, cx + 172f, 380f, grey)
        c.drawCircle(cx, 162f, 46f, dark); c.drawCircle(cx, 162f, 26f, redGlow)
        c.drawCircle(cx, 162f, 46f, stroke)
        for (ry in listOf(254f, 304f, 354f)) {
            c.drawLine(cx - 86f, ry, cx + 86f, ry, stroke)
        }
        c.drawRect(0f, 398f, 512f, 472f, dark)
        c.drawRect(cx - 38f, 408f, cx + 38f, 460f, grey)
        // Back panel
        c.drawRect(732f, 36f, 804f, 370f, grey)
        c.drawCircle(768f, 160f, 30f, dark); c.drawCircle(768f, 160f, 14f, redGlow)
        c.drawRect(512f, 398f, 1024f, 472f, dark)
        return loadTexture(bmp, repeat = false)
    }

    /** Ava Starr white masked helmet face with glowing multi-red tactical goggles */
    fun createAvaStarrFaceTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(226, 232, 238))
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(26, 30, 38) }
        val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(235, 36, 42) }
        val hot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 160, 150) }
        val cx = w * 0.5f; val cy = h * 0.5f
        // Full dark face visor band
        c.drawRoundRect(cx - 118f, cy - 52f, cx + 118f, cy + 44f, 32f, 32f, dark)
        // Signature asymmetric glowing red optic lenses
        c.drawCircle(cx - 48f, cy - 6f, 26f, red); c.drawCircle(cx - 48f, cy - 6f, 10f, hot)
        c.drawCircle(cx + 42f, cy - 12f, 20f, red); c.drawCircle(cx + 42f, cy - 12f, 8f, hot)
        c.drawCircle(cx + 76f, cy + 12f, 11f, red)
        c.drawCircle(cx - 12f, cy + 16f, 10f, red)
        return loadTexture(bmp, repeat = false)
    }

    /** Yelena Belova olive-green tactical vest over crisp black/white stealth suit with golden belt pouches */
    fun createYelenaTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(26, 28, 34))
        val olive = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(86, 104, 62) }
        val oliveDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(58, 72, 42) }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(228, 194, 96) }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(232, 236, 240) }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(16, 18, 22); strokeWidth = 5f; style = Paint.Style.STROKE }
        val cx = 256f
        // White inner undershirt collar V
        c.drawRect(cx - 44f, 0f, cx + 44f, 148f, white)
        // Iconic olive-green tactical vest with pockets ("lots of pockets!")
        c.drawRect(cx - 148f, 34f, cx - 24f, 386f, olive); c.drawRect(cx - 148f, 34f, cx - 24f, 386f, outline)
        c.drawRect(cx + 24f, 34f, cx + 148f, 386f, olive); c.drawRect(cx + 24f, 34f, cx + 148f, 386f, outline)
        for (px in listOf(cx - 128f, cx + 44f)) {
            for (py in listOf(130f, 250f)) {
                c.drawRect(px, py, px + 84f, py + 76f, oliveDark)
                c.drawRect(px, py, px + 84f, py + 76f, outline)
            }
        }
        // Golden utility belt
        c.drawRect(0f, 398f, 512f, 474f, Paint().apply { color = Color.rgb(42, 44, 48) })
        c.drawRect(cx - 38f, 394f, cx + 38f, 478f, gold); c.drawRect(cx - 38f, 394f, cx + 38f, 478f, outline)
        // Back vest
        c.drawRect(610f, 34f, 926f, 386f, olive); c.drawRect(610f, 34f, 926f, 386f, outline)
        c.drawRect(512f, 398f, 1024f, 474f, Paint().apply { color = Color.rgb(42, 44, 48) })
        return loadTexture(bmp, repeat = false)
    }

    /** Yelena fierce blonde-browed minifigure face */
    fun createYelenaFaceTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(246, 210, 184))
        val eye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 18, 22) }
        val lash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 18, 22); strokeWidth = 6f; strokeCap = Paint.Cap.ROUND }
        val brow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(168, 134, 72); strokeWidth = 8f; strokeCap = Paint.Cap.ROUND }
        val lips = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(196, 98, 92); strokeWidth = 7f; strokeCap = Paint.Cap.ROUND }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cx = w * 0.5f; val cy = h * 0.5f
        c.drawLine(cx - 64f, cy - 34f, cx - 22f, cy - 26f, brow)
        c.drawLine(cx + 64f, cy - 34f, cx + 22f, cy - 26f, brow)
        c.drawCircle(cx - 38f, cy - 4f, 13f, eye); c.drawCircle(cx + 38f, cy - 4f, 13f, eye)
        c.drawLine(cx - 52f, cy - 12f, cx - 60f, cy - 20f, lash)
        c.drawLine(cx + 52f, cy - 12f, cx + 60f, cy - 20f, lash)
        c.drawCircle(cx - 42f, cy - 9f, 4f, white); c.drawCircle(cx + 34f, cy - 9f, 4f, white)
        c.drawLine(cx - 28f, cy + 34f, cx + 28f, cy + 28f, lips)
        return loadTexture(bmp, repeat = false)
    }

    /** John Walker (NPC inside Avengers Tower) dark-navy US Agent tactical torso with red/white chest stripes */
    fun createJohnWalkerTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(22, 30, 48))
        val red = Paint().apply { color = Color.rgb(176, 28, 34) }
        val white = Paint().apply { color = Color.rgb(228, 232, 238) }
        val silver = Paint().apply { color = Color.rgb(196, 202, 210) }
        val cx = 256f
        // Iconic dark tactical red & white stripes across torso
        c.drawRect(cx - 110f, 226f, cx - 62f, 396f, red)
        c.drawRect(cx - 50f, 226f, cx - 12f, 396f, white)
        c.drawRect(cx + 12f, 226f, cx + 50f, 396f, white)
        c.drawRect(cx + 62f, 226f, cx + 110f, 396f, red)
        // Silver chest star emblem
        c.drawCircle(cx, 134f, 38f, silver)
        c.drawRect(0f, 396f, 512f, 474f, Paint().apply { color = Color.rgb(42, 30, 26) })
        c.drawRect(cx - 34f, 404f, cx + 34f, 466f, silver)
        c.drawRect(512f, 396f, 1024f, 474f, Paint().apply { color = Color.rgb(42, 30, 26) })
        return loadTexture(bmp, repeat = false)
    }

    /** Classic 90s LEGO Cyclops face: medium-blue cowl, peach jaw, golden-yellow wrap-around visor & glowing red optic slit */
    fun createCyclopsFaceTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Base royal-medium blue cowl
        c.drawColor(Color.rgb(29, 110, 224))
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(16, 20, 32); strokeWidth = 5f; style = Paint.Style.STROKE }
        val peach = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(246, 208, 178) }
        val yellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 214, 40) }
        val darkRed = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(185, 16, 22) }
        val brightRed = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 36, 36) }
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 150, 140) }
        val frown = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 18, 18); strokeWidth = 6f; strokeCap = Paint.Cap.ROUND }

        val cx = w * 0.5f; val cy = h * 0.5f
        // Peach lower-face opening inside cowl (mouth & chin)
        val jaw = Path().apply {
            moveTo(cx - 72f, cy - 2f)
            lineTo(cx + 72f, cy - 2f)
            lineTo(cx + 66f, cy + 56f)
            lineTo(cx + 28f, cy + 72f)
            lineTo(cx - 28f, cy + 72f)
            lineTo(cx - 66f, cy + 56f)
            close()
        }
        c.drawPath(jaw, peach)
        c.drawPath(jaw, outline)

        // Stern determined frown
        c.drawLine(cx - 26f, cy + 32f, cx + 26f, cy + 28f, frown)
        c.drawLine(cx - 26f, cy + 32f, cx - 32f, cy + 37f, frown)

        // Iconic golden-yellow wrap-around ruby-quartz visor band
        val visor = android.graphics.RectF(cx - 108f, cy - 44f, cx + 108f, cy + 12f)
        c.drawRoundRect(visor, 18f, 18f, yellow)
        c.drawRoundRect(visor, 18f, 18f, outline)
        // Side temple straps extending toward back
        c.drawRect(cx - 165f, cy - 26f, cx - 102f, cy + 4f, yellow)
        c.drawRect(cx + 102f, cy - 26f, cx + 165f, cy + 4f, yellow)
        // Crimson glowing optic slit
        val slit = android.graphics.RectF(cx - 86f, cy - 28f, cx + 86f, cy - 4f)
        c.drawRoundRect(slit, 10f, 10f, darkRed)
        val core = android.graphics.RectF(cx - 78f, cy - 23f, cx + 78f, cy - 9f)
        c.drawRoundRect(core, 7f, 7f, brightRed)
        c.drawLine(cx - 56f, cy - 18f, cx + 48f, cy - 18f, sheen.apply { strokeWidth = 4f; strokeCap = Paint.Cap.ROUND })
        return loadTexture(bmp, repeat = false)
    }

    /** Classic 90s LEGO Cyclops torso: royal blue suit, yellow diagonal & vertical harness, red X medallion & pouch belt */
    fun createCyclopsTorsoTexture(): Int {
        val w = 1024; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(29, 110, 224))
        val yellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 214, 40) }
        val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(218, 28, 34) }
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 22, 32) }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 22, 32); strokeWidth = 6f; style = Paint.Style.STROKE }
        val muscle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 42, 92); strokeWidth = 5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }

        // Front panel [0..512]
        val cx = 256f
        // Subtle blue musculature contour lines matching reference
        c.drawLine(cx - 108f, 168f, cx - 12f, 176f, muscle)
        c.drawLine(cx + 108f, 168f, cx + 12f, 176f, muscle)
        c.drawLine(cx - 72f, 232f, cx + 52f, 232f, muscle)
        c.drawLine(cx - 64f, 294f, cx + 48f, 294f, muscle)
        c.drawLine(cx - 48f, 354f, cx + 42f, 354f, muscle)
        c.drawLine(cx, 176f, cx, 382f, muscle)

        // Vertical golden-yellow chest strap running up from belt to left shoulder (viewer's right)
        c.drawRect(cx + 26f, 0f, cx + 82f, 406f, yellow)
        c.drawRect(cx + 26f, 0f, cx + 82f, 406f, outline)
        // Strap pouch segment lines
        for (sy in listOf(210f, 270f, 330f)) {
            c.drawLine(cx + 26f, sy, cx + 82f, sy, outline)
        }

        // Diagonal golden-yellow cross-chest strap from right shoulder down to X medallion
        val diag = Path().apply {
            moveTo(cx - 144f, 12f)
            lineTo(cx - 98f, 0f)
            lineTo(cx + 68f, 92f)
            lineTo(cx + 38f, 134f)
            close()
        }
        c.drawPath(diag, yellow)
        c.drawPath(diag, outline)
        // Segmented hash marks along diagonal bandolier
        for (k in 1..4) {
            val t = k / 5f
            val x1 = (cx - 144f) + (cx + 38f - (cx - 144f)) * t
            val y1 = 12f + (134f - 12f) * t
            val x2 = (cx - 98f) + (cx + 68f - (cx - 98f)) * t
            val y2 = 0f + (92f - 0f) * t
            c.drawLine(x1, y1, x2, y2, outline)
        }

        // Iconic round X-Men chest medallion (yellow rim, black inner ring, red X)
        val mx = cx + 54f; val my = 112f
        c.drawCircle(mx, my, 48f, yellow); c.drawCircle(mx, my, 48f, outline)
        c.drawCircle(mx, my, 36f, black)
        val xPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(228, 34, 38); strokeWidth = 14f; strokeCap = Paint.Cap.ROUND }
        c.drawLine(mx - 20f, my - 20f, mx + 20f, my + 20f, xPaint)
        c.drawLine(mx + 20f, my - 20f, mx - 20f, my + 20f, xPaint)

        // Yellow utility pouch belt at waist + red X buckle
        c.drawRect(0f, 396f, 512f, 482f, yellow)
        c.drawRect(0f, 396f, 512f, 482f, outline)
        for (px in listOf(58f, 118f, 178f, 334f, 394f, 454f)) {
            c.drawLine(px, 396f, px, 482f, outline)
        }
        // Center red-and-black X buckle
        c.drawRect(cx - 46f, 394f, cx + 46f, 484f, black)
        c.drawRect(cx - 46f, 394f, cx + 46f, 484f, outline)
        c.drawLine(cx - 28f, 412f, cx + 28f, 466f, xPaint)
        c.drawLine(cx + 28f, 412f, cx - 28f, 466f, xPaint)

        // Back panel [512..1024]
        val bx = 768f
        c.drawRect(bx + 26f, 0f, bx + 82f, 406f, yellow); c.drawRect(bx + 26f, 0f, bx + 82f, 406f, outline)
        val diagB = Path().apply {
            moveTo(bx - 138f, 16f); lineTo(bx - 92f, 0f); lineTo(bx + 68f, 108f); lineTo(bx + 36f, 148f); close()
        }
        c.drawPath(diagB, yellow); c.drawPath(diagB, outline)
        c.drawRect(512f, 396f, 1024f, 482f, yellow); c.drawRect(512f, 396f, 1024f, 482f, outline)
        return loadTexture(bmp, repeat = false)
    }

    /** Classic 90s LEGO Cyclops leg atlas: blue legs, yellow thigh accents, yellow shin straps/pouches & yellow boots */
    fun createCyclopsLegAtlasTexture(): Int {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(29, 110, 224))
        val yellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 214, 40) }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 22, 32); strokeWidth = 4f; style = Paint.Style.STROKE }
        for (panelX in listOf(0f, 256f)) {
            // Yellow upper thigh trunks trim
            val trunk = Path().apply {
                moveTo(panelX + 24f, 0f)
                lineTo(panelX + 232f, 0f)
                lineTo(panelX + 160f, 54f)
                lineTo(panelX + 42f, 44f)
                close()
            }
            c.drawPath(trunk, yellow); c.drawPath(trunk, outline)
            // Yellow strapped knee/shin tactical pouch band
            c.drawRect(panelX + 14f, 88f, panelX + 242f, 132f, yellow)
            c.drawRect(panelX + 14f, 88f, panelX + 242f, 132f, outline)
            for (sx in listOf(panelX + 68f, panelX + 128f, panelX + 188f)) {
                c.drawLine(sx, 88f, sx, 132f, outline)
            }
            c.drawCircle(panelX + 98f, 110f, 6f, outline)
            c.drawCircle(panelX + 158f, 110f, 6f, outline)
            // Classic yellow folded cuff boots at bottom!
            c.drawRect(panelX, 178f, panelX + 256f, 256f, yellow)
            c.drawLine(panelX, 178f, panelX + 256f, 178f, outline)
        }
        return loadTexture(bmp, repeat = false)
    }
}
