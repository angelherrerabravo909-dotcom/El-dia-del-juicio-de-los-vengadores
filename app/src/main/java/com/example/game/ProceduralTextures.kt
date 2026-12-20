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
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        bitmap.recycle()
        return id
    }

    fun loadPlanetTexture(context: Context): Int {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val raw = BitmapFactory.decodeResource(context.resources, R.drawable.img_incursion_planet_1797732193290, opts)
        // Resize cleanly to 1024x512 power-of-two for fast Mali-G76 mipmaps and crisp quality
        val scaled = Bitmap.createScaledBitmap(raw, 1024, 512, true)
        if (scaled !== raw) raw.recycle()
        return loadTexture(scaled, repeat = true)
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

    /** Tobey Maguire classic Spider-Man crimson suit with raised metallic silver webbing & sharp spider emblem */
    fun createSpiderSuitRedTexture(): Int {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        // Deep iconic Raimi-era crimson fabric
        c.drawColor(Color.rgb(178, 22, 30))

        // Subtle honeycomb micro-texture shading
        val weave = Paint().apply { color = Color.argb(38, 95, 8, 14) }
        for (y in 0 until size step 8) {
            for (x in 0 until size step 8) {
                if (((x / 8) + (y / 8)) % 2 == 0) {
                    c.drawRect(x.toFloat(), y.toFloat(), (x + 4).toFloat(), (y + 4).toFloat(), weave)
                }
            }
        }

        // Raised silver webbing: dark drop shadow first, then bright metallic gunmetal-silver highlight
        val webShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 36, 12, 16)
            strokeWidth = 7f
            style = Paint.Style.STROKE
        }
        val webSilver = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(214, 222, 232)
            strokeWidth = 3.2f
            style = Paint.Style.STROKE
        }

        val cx = size * 0.5f
        val cy = size * 0.42f
        // Vertical / radial ribs
        val verticals = 10
        for (i in 0..verticals) {
            val tx = i * (size.toFloat() / verticals)
            c.drawLine(tx, 0f, cx + (tx - cx) * 0.85f, size.toFloat(), webShadow)
            c.drawLine(tx - 1f, 0f, cx + (tx - cx) * 0.85f - 1f, size.toFloat(), webSilver)
        }
        // Horizontal scalloped web arcs
        for (row in 1..9) {
            val y = row * (size.toFloat() / 10f)
            val p = Path()
            p.moveTo(0f, y)
            var x = 0f
            val step = size.toFloat() / verticals
            while (x < size) {
                p.quadTo(x + step * 0.5f, y + 11f, x + step, y)
                x += step
            }
            c.drawPath(p, webShadow)
            p.offset(-1f, -1f)
            c.drawPath(p, webSilver)
        }

        // Sharp iconic Raimi pointed black/silver chest spider emblem
        drawSpiderEmblem(c, cx, cy, 86f)
        return loadTexture(bmp, repeat = false)
    }

    /** Deep midnight navy textured panels for Tobey Spider-Man suit */
    fun createSpiderSuitBlueTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(20, 42, 86))
        val cell = Paint().apply {
            color = Color.argb(42, 10, 18, 42)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        for (y in 0 until size step 12) {
            for (x in 0 until size step 12) {
                c.drawCircle(x.toFloat(), y.toFloat(), 5f, cell)
            }
        }
        return loadTexture(bmp, repeat = true)
    }

    /** Tobey Maguire mask texture: radial silver webbing & iconic sharp triangular white-silver lenses */
    fun createSpiderMaskTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(184, 24, 32))

        val cx = w * 0.5f
        val cy = h * 0.44f

        val webShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 32, 10, 14)
            strokeWidth = 5.5f
            style = Paint.Style.STROKE
        }
        val webSilver = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(218, 226, 236)
            strokeWidth = 2.6f
            style = Paint.Style.STROKE
        }

        // Radial mask webs converging between brow
        val rays = 16
        for (i in 0 until rays) {
            val angle = i * (2.0 * Math.PI / rays)
            val ex = cx + Math.cos(angle).toFloat() * 300f
            val ey = cy + Math.sin(angle).toFloat() * 200f
            c.drawLine(cx, cy, ex, ey, webShadow)
            c.drawLine(cx - 1f, cy - 1f, ex - 1f, ey - 1f, webSilver)
        }
        for (r in 1..6) {
            val rad = r * 36f
            c.drawCircle(cx, cy, rad, webShadow)
            c.drawCircle(cx - 1f, cy - 1f, rad, webSilver)
        }

        // Sharp angular Tobey Maguire triangular lenses with metallic gunmetal rims
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(38, 44, 56)
            style = Paint.Style.FILL
        }
        val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(232, 240, 248)
            style = Paint.Style.FILL
        }

        // Left lens
        val leftFrame = Path().apply {
            moveTo(cx - 12f, cy + 12f)
            lineTo(cx - 86f, cy - 26f)
            quadTo(cx - 64f, cy + 28f, cx - 12f, cy + 12f)
            close()
        }
        val leftLens = Path().apply {
            moveTo(cx - 19f, cy + 8f)
            lineTo(cx - 75f, cy - 17f)
            quadTo(cx - 56f, cy + 20f, cx - 19f, cy + 8f)
            close()
        }
        // Right lens
        val rightFrame = Path().apply {
            moveTo(cx + 12f, cy + 12f)
            lineTo(cx + 86f, cy - 26f)
            quadTo(cx + 64f, cy + 28f, cx + 12f, cy + 12f)
            close()
        }
        val rightLens = Path().apply {
            moveTo(cx + 19f, cy + 8f)
            lineTo(cx + 75f, cy - 17f)
            quadTo(cx + 56f, cy + 20f, cx + 19f, cy + 8f)
            close()
        }
        c.drawPath(leftFrame, framePaint)
        c.drawPath(rightFrame, framePaint)
        c.drawPath(leftLens, lensPaint)
        c.drawPath(rightLens, lensPaint)

        return loadTexture(bmp, repeat = false)
    }

    /** Classic yellow & navy-blue Wolverine suit texture with black tiger stripes and X-belt */
    fun createWolverineBodyTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Bright iconic comic yellow
        c.drawColor(Color.rgb(240, 192, 24))
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 22, 32) }
        val navy = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 52, 108) }

        // Bold side navy panels & shoulder blocks
        c.drawRect(0f, 0f, 42f, size.toFloat(), navy)
        c.drawRect(size - 42f, 0f, size.toFloat(), size.toFloat(), navy)
        c.drawRect(0f, 0f, size.toFloat(), 28f, navy)

        // Iconic tapered black tiger stripes across ribs
        for (i in 0 until 3) {
            val y = 62f + i * 42f
            val lp = Path().apply {
                moveTo(30f, y); lineTo(106f, y + 12f); lineTo(30f, y + 26f); close()
            }
            val rp = Path().apply {
                moveTo(size - 30f, y); lineTo(size - 106f, y + 12f); lineTo(size - 30f, y + 26f); close()
            }
            c.drawPath(lp, black)
            c.drawPath(rp, black)
        }

        // Red/black X-belt buckle stripe at bottom
        c.drawRect(0f, size - 36f, size.toFloat(), size.toFloat(), Color.rgb(178, 28, 32).let { col -> Paint().apply { color = col } })
        c.drawCircle(size * 0.5f, size - 18f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(235, 185, 25) })
        c.drawLine(size * 0.5f - 10f, size - 28f, size * 0.5f + 10f, size - 8f, black.apply { strokeWidth = 4f })
        c.drawLine(size * 0.5f + 10f, size - 28f, size * 0.5f - 10f, size - 8f, black)

        return loadTexture(bmp, repeat = false)
    }

    /** Wolverine masked cowl texture with bold black pointed wings and fierce white eyes */
    fun createWolverineMaskTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(240, 192, 24))
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(16, 18, 26) }
        val skin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 174, 140) }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(242, 246, 252) }

        val cx = w * 0.5f
        val cy = h * 0.48f
        // Lower jaw opening
        val jaw = Path().apply {
            moveTo(cx - 56f, cy + 16f)
            lineTo(cx + 56f, cy + 16f)
            lineTo(cx + 46f, cy + 92f)
            lineTo(cx - 46f, cy + 92f)
            close()
        }
        c.drawPath(jaw, skin)
        // Stubbled grimace line
        c.drawRect(cx - 26f, cy + 56f, cx + 26f, cy + 63f, Paint().apply { color = Color.rgb(65, 42, 34) })

        // Iconic flared black mask wings
        val leftWing = Path().apply {
            moveTo(cx - 6f, cy + 8f)
            lineTo(cx - 98f, cy - 58f)
            lineTo(cx - 72f, cy + 28f)
            close()
        }
        val rightWing = Path().apply {
            moveTo(cx + 6f, cy + 8f)
            lineTo(cx + 98f, cy - 58f)
            lineTo(cx + 72f, cy + 28f)
            close()
        }
        c.drawPath(leftWing, black)
        c.drawPath(rightWing, black)

        // Fierce white triangular eyes
        val lEye = Path().apply {
            moveTo(cx - 18f, cy + 4f); lineTo(cx - 66f, cy - 18f); lineTo(cx - 54f, cy + 8f); close()
        }
        val rEye = Path().apply {
            moveTo(cx + 18f, cy + 4f); lineTo(cx + 66f, cy - 18f); lineTo(cx + 54f, cy + 8f); close()
        }
        c.drawPath(lEye, white)
        c.drawPath(rEye, white)
        return loadTexture(bmp, repeat = false)
    }

    /** Classic Deadpool crimson & black tactical body texture with chest harness & utility pouches */
    fun createDeadpoolBodyTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(184, 24, 30))
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 22, 26) }
        val leather = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 40, 28) }
        val metal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(198, 204, 214) }

        // Black shoulder & rib tactical plates
        c.drawRect(0f, 0f, size.toFloat(), 36f, black)
        c.drawRect(0f, 52f, 58f, size.toFloat(), black)
        c.drawRect(size - 58f, 52f, size.toFloat(), size.toFloat(), black)

        // Diagonal leather chest strap
        val strap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(58, 36, 26)
            strokeWidth = 22f
        }
        c.drawLine(36f, 20f, size - 36f, size - 48f, strap)

        // Utility belt & pouches
        c.drawRect(0f, size - 42f, size.toFloat(), size.toFloat(), leather)
        for (i in 0..4) {
            val px = 14f + i * 48f
            c.drawRect(px, size - 38f, px + 34f, size - 8f, Paint().apply { color = Color.rgb(86, 52, 34) })
            c.drawRect(px + 10f, size - 28f, px + 24f, size - 22f, metal)
        }
        // Deadpool round red/black buckle
        c.drawCircle(size * 0.5f, size - 22f, 16f, black)
        c.drawCircle(size * 0.5f, size - 22f, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(195, 28, 34) })
        c.drawLine(size * 0.5f, size - 35f, size * 0.5f, size - 9f, black.apply { strokeWidth = 4f })
        return loadTexture(bmp, repeat = false)
    }

    /** Iconic Deadpool crimson mask with bold black teardrop eye patches and expressive white eyes */
    fun createDeadpoolMaskTexture(): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(186, 24, 30))
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(16, 16, 20) }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(244, 246, 250) }
        val seam = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 42, 8, 12)
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }

        val cx = w * 0.5f
        val cy = h * 0.46f
        // Subtle vertical center seam on hood
        c.drawLine(cx, 0f, cx, h.toFloat(), seam)

        // Iconic oval teardrop black patches
        val lp = Path().apply {
            moveTo(cx - 12f, cy + 8f)
            quadTo(cx - 32f, cy - 58f, cx - 78f, cy - 42f)
            quadTo(cx - 94f, cy + 28f, cx - 52f, cy + 44f)
            quadTo(cx - 22f, cy + 42f, cx - 12f, cy + 8f)
            close()
        }
        val rp = Path().apply {
            moveTo(cx + 12f, cy + 8f)
            quadTo(cx + 32f, cy - 58f, cx + 78f, cy - 42f)
            quadTo(cx + 94f, cy + 28f, cx + 52f, cy + 44f)
            quadTo(cx + 22f, cy + 42f, cx + 12f, cy + 8f)
            close()
        }
        c.drawPath(lp, black)
        c.drawPath(rp, black)

        // Expressive slightly-squinting white Deadpool eyes
        c.drawOval(cx - 68f, cy - 14f, cx - 28f, cy + 6f, white)
        c.drawOval(cx + 28f, cy - 14f, cx + 68f, cy + 6f, white)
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
}
