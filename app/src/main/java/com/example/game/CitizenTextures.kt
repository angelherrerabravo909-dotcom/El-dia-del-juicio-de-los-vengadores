package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * Procedural LEGO minifigure textures for the 3 uploaded citizen NPC reference photos:
 *  1. Citizen_3a2adc94.webp — Chico Raglan (white tee, royal blue sleeves, jeans)
 *  2. fort024.jpg — Chica Gorra Amarilla (braids, yellow backwards cap, grey/red tank, yellow-toe boots)
 *  3. i_37238_14d84ecc.png — Policía LEGO (yellow head, sky-blue shirt, grey tactical vest, star badge)
 */
object CitizenTextures {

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

    private fun dualLegs(upperColor: Int, bootColor: Int, splitFrac: Float = 0.72f, draw: ((Canvas, Float, Float) -> Unit)? = null): Int =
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

    // -------------------------------------------------------------------------
    // 1. CHICO RAGLAN (Citizen_3a2adc94.webp)
    // -------------------------------------------------------------------------
    fun createRaglanGuyFace(): Int = face(Color.rgb(236, 198, 162)) { c, _, h, cx ->
        val paint = p()
        for (s in floatArrayOf(-1f, 1f)) {
            val ex = cx + s * 20f
            paint.color = Color.rgb(20, 20, 24)
            c.drawCircle(ex, h * 0.48f, 8.8f, paint)
            paint.color = Color.WHITE
            c.drawCircle(ex - 2.2f, h * 0.48f - 2.2f, 2.8f, paint)
            paint.color = Color.rgb(86, 54, 34)
            paint.strokeWidth = 3.8f; paint.strokeCap = Paint.Cap.ROUND
            c.drawLine(ex - s * 10f, h * 0.36f, ex + s * 10f, h * 0.35f, paint)
        }
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.4f; paint.color = Color.rgb(42, 28, 22)
        c.drawLine(cx - 14f, h * 0.65f, cx + 14f, h * 0.64f, paint)
    }

    fun createRaglanGuyBody(): Int = dualBody(
        Color.rgb(242, 244, 248),
        drawFront = { c, w, h ->
            val paint = p()
            // Royal blue raglan shoulder panels + collar band
            paint.color = Color.rgb(34, 86, 168)
            c.drawPath(Path().apply { moveTo(0f, 0f); lineTo(w * 0.28f, 0f); lineTo(0f, h * 0.36f); close() }, paint)
            c.drawPath(Path().apply { moveTo(w, 0f); lineTo(w * 0.72f, 0f); lineTo(w, h * 0.36f); close() }, paint)
            c.drawArc(RectF(w * 0.22f, -32f, w * 0.78f, 36f), 0f, 180f, true, paint)
            paint.color = Color.rgb(242, 244, 248)
            c.drawArc(RectF(w * 0.28f, -32f, w * 0.72f, 22f), 0f, 180f, true, paint)
            // Subtle shirt fabric crease lines
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.0f; paint.color = Color.rgb(168, 174, 188)
            c.drawArc(RectF(w * 0.18f, h * 0.56f, w * 0.78f, h * 0.86f), 15f, 130f, false, paint)
            c.drawLine(w * 0.12f, h * 0.82f, w * 0.88f, h * 0.82f, paint)
        }
    )

    fun createRaglanGuyLegs(): Int = dualLegs(Color.rgb(34, 62, 118), Color.rgb(24, 44, 88), 0.78f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(28, 30, 36) }
        c.drawRect(0f, 0f, w, h * 0.14f, paint)
        paint.color = Color.rgb(184, 192, 206)
        c.drawRect(w * 0.44f, h * 0.02f, w * 0.56f, h * 0.12f, paint)
    }

    // -------------------------------------------------------------------------
    // 2. CHICA GORRA AMARILLA (fort024.jpg)
    // -------------------------------------------------------------------------
    fun createYellowCapGirlFace(): Int = face(Color.rgb(236, 194, 158)) { c, _, h, cx ->
        val paint = p()
        for (s in floatArrayOf(-1f, 1f)) {
            val ex = cx + s * 20f
            // Purple eyeshadow & lashes
            paint.color = Color.rgb(142, 72, 182)
            c.drawArc(RectF(ex - 13f, h * 0.37f, ex + 13f, h * 0.51f), 180f, 180f, false, paint)
            paint.color = Color.rgb(18, 18, 22)
            c.drawCircle(ex, h * 0.48f, 9.2f, paint)
            paint.color = Color.WHITE
            c.drawCircle(ex - 2.4f, h * 0.47f - 2f, 2.9f, paint)
            // Tiny black teardrop cheek marks
            paint.color = Color.rgb(22, 22, 26)
            c.drawCircle(ex + s * 11f, h * 0.60f, 3.0f, paint)
        }
        // Cheerful red lipstick smile
        paint.color = Color.rgb(212, 32, 38)
        c.drawArc(RectF(cx - 20f, h * 0.58f, cx + 20f, h * 0.72f), 10f, 160f, true, paint)
        paint.color = Color.WHITE
        c.drawRect(cx - 11f, h * 0.64f, cx + 11f, h * 0.675f, paint)
    }

    fun createYellowCapGirlBody(): Int = dualBody(
        Color.rgb(174, 178, 186),
        drawFront = { c, w, h ->
            val paint = p()
            // Ribbed vertical sweater stripes
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.6f; paint.color = Color.rgb(92, 96, 108)
            for (i in 1..11) {
                val x = w * (i / 12f)
                c.drawLine(x, 0f, x, h * 0.78f, paint)
            }
            // Bold crimson horizontal chest stripe
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(212, 32, 34)
            c.drawRect(0f, h * 0.34f, w, h * 0.52f, paint)
            // Gold chunky chain necklace
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 6.5f; paint.color = Color.rgb(228, 174, 34)
            c.drawArc(RectF(w * 0.16f, -18f, w * 0.84f, h * 0.30f), 10f, 160f, false, paint)
            // Black waist belt
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(28, 30, 36)
            c.drawRect(0f, h * 0.78f, w, h, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.rgb(138, 144, 156)
            c.drawCircle(w * 0.50f, h * 0.89f, 10f, paint)
        }
    )

    fun createYellowCapGirlLegs(): Int = dualLegs(Color.rgb(24, 26, 30), Color.rgb(242, 184, 32), 0.84f) { c, w, h ->
        val paint = p().apply { color = Color.rgb(174, 180, 192); strokeWidth = 3f; style = Paint.Style.STROKE }
        // Pocket seams & ripped-knee marks
        c.drawArc(RectF(-16f, 0f, w * 0.28f, h * 0.24f), 0f, 90f, false, paint)
        c.drawArc(RectF(w * 0.72f, 0f, w + 16f, h * 0.24f), 90f, 90f, false, paint)
        for (i in 0..2) {
            c.drawLine(w * 0.18f, h * (0.48f + i * 0.04f), w * 0.44f, h * (0.46f + i * 0.04f), paint)
            c.drawLine(w * 0.56f, h * (0.48f + i * 0.04f), w * 0.82f, h * (0.46f + i * 0.04f), paint)
        }
    }

    // -------------------------------------------------------------------------
    // 3. POLICÍA LEGO (i_37238_14d84ecc.png)
    // -------------------------------------------------------------------------
    fun createPoliceFace(): Int = face(Color.rgb(252, 214, 34)) { c, _, h, cx ->
        val paint = p()
        for (s in floatArrayOf(-1f, 1f)) {
            val ex = cx + s * 20f
            paint.color = Color.rgb(16, 16, 20)
            c.drawCircle(ex, h * 0.46f, 9.5f, paint)
            paint.color = Color.WHITE
            c.drawCircle(ex - 2.4f, h * 0.45f - 2f, 3.0f, paint)
            paint.color = Color.rgb(22, 20, 20)
            paint.strokeWidth = 3.8f; paint.strokeCap = Paint.Cap.ROUND
            c.drawLine(ex - s * 10f, h * 0.34f, ex + s * 10f, h * 0.33f, paint)
        }
        // Friendly big open grin
        paint.style = Paint.Style.FILL; paint.color = Color.rgb(18, 16, 18)
        c.drawArc(RectF(cx - 22f, h * 0.56f, cx + 22f, h * 0.72f), 5f, 170f, true, paint)
        paint.color = Color.WHITE
        c.drawRect(cx - 14f, h * 0.62f, cx + 14f, h * 0.66f, paint)
        paint.color = Color.rgb(216, 48, 46)
        c.drawOval(RectF(cx - 8f, h * 0.665f, cx + 8f, h * 0.71f), paint)
    }

    fun createPoliceBody(): Int = dualBody(
        Color.rgb(86, 146, 212),
        drawFront = { c, w, h ->
            val paint = p()
            // Dark grey tactical vest over sky-blue uniform shirt
            paint.color = Color.rgb(92, 98, 108)
            c.drawRect(w * 0.14f, h * 0.08f, w * 0.86f, h * 0.82f, paint)
            paint.color = Color.rgb(86, 146, 212)
            c.drawPath(Path().apply { moveTo(w * 0.30f, 0f); lineTo(w * 0.70f, 0f); lineTo(w * 0.50f, h * 0.28f); close() }, paint)
            // Gold star police badge on left chest
            paint.color = Color.rgb(242, 186, 52)
            c.drawCircle(w * 0.68f, h * 0.32f, 20f, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = Color.rgb(74, 52, 16)
            c.drawCircle(w * 0.68f, h * 0.32f, 14f, paint)
            // Radio zipper pocket & MOLLE pouches
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.0f; paint.color = Color.rgb(34, 38, 44)
            c.drawRect(w * 0.24f, h * 0.18f, w * 0.42f, h * 0.56f, paint)
            c.drawRect(w * 0.56f, h * 0.50f, w * 0.80f, h * 0.74f, paint)
            // Brown utility belt with silver buckle
            paint.style = Paint.Style.FILL; paint.color = Color.rgb(104, 62, 32)
            c.drawRect(0f, h * 0.80f, w, h * 0.96f, paint)
            paint.color = Color.rgb(194, 202, 214)
            c.drawRect(w * 0.42f, h * 0.82f, w * 0.58f, h * 0.94f, paint)
        },
        drawBack = { c, w, h ->
            val paint = p().apply { color = Color.rgb(86, 92, 102) }
            c.drawRect(w * 0.14f, h * 0.08f, w * 0.86f, h * 0.82f, paint)
            paint.color = Color.rgb(104, 62, 32)
            c.drawRect(0f, h * 0.80f, w, h * 0.96f, paint)
        }
    )

    fun createPoliceLegs(): Int = dualLegs(Color.rgb(20, 22, 28), Color.rgb(14, 16, 20), 0.72f)
}
