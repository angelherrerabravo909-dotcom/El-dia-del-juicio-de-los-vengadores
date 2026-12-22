package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-resolution (512x512) procedural PBR-inspired textures for Battleworld's 41 comic domains.
 * Keeps graphics crisp, layered, and richly detailed with zero flat low-quality polygons.
 */
object BattleworldTextures {

    fun createWaterTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val swell = periodicFbm(fx, fy * 1.4f, 6f, 501)
                val ripple = periodicFbm(fx * 1.6f, fy * 2.2f, 16f, 502)
                val glint = periodicFbm(fx, fy * 2.5f, 32f, 503)
                val foam = smoothstep(0.24f, 0.44f, swell * 0.55f + ripple * 0.65f)
                val waveShade = (0.76f + swell * 0.42f + ripple * 0.24f + glint * 0.14f).coerceIn(0.45f, 1.25f)
                var r = mix(14f, 44f, waveShade * 0.72f)
                var g = mix(64f, 146f, waveShade * 0.76f)
                var b = mix(118f, 206f, waveShade * 0.80f)
                // Crisp sunlit crest shimmer & faint whitecap glints
                r = mix(r, 210f, foam * 0.48f)
                g = mix(g, 240f, foam * 0.48f)
                b = mix(b, 252f, foam * 0.48f)
                pixels[py * s + px] = Color.rgb(
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    fun createStoneCastleTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        val rows = 14
        val rowH = s.toFloat() / rows
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            val row = (py / rowH).toInt().coerceAtMost(rows - 1)
            val rowLocal = (py - row * rowH) / rowH
            val rowShift = if (row % 2 == 0) 0f else 0.5f
            val cols = 7
            val colW = s.toFloat() / cols
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val sx = (px + rowShift * colW) % s
                val col = (sx / colW).toInt().coerceAtMost(cols - 1)
                val colLocal = (sx - col * colW) / colW
                val blockVar = (hashTile(col, row, 712) - 0.5f) * 0.18f
                val grain = periodicFbm(fx, fy, 18f, 713) * 0.22f + periodicFbm(fx, fy, 40f, 714) * 0.12f
                val isMortar = rowLocal < 0.06f || rowLocal > 0.96f || colLocal < 0.035f || colLocal > 0.97f
                val bevel = if (rowLocal in 0.06f..0.14f) 0.10f else if (rowLocal in 0.88f..0.96f) -0.12f else 0f
                var lum = if (isMortar) 0.34f + grain * 0.2f else (0.68f + blockVar + grain + bevel).coerceIn(0.32f, 1.0f)
                var r = lum * 198f
                var g = lum * 196f
                var b = lum * 188f
                // Subtle realistic mossy weathering near bottom courses
                val moss = smoothstep(0.60f, 0.98f, fy + periodicFbm(fx, fy, 8f, 715) * 0.24f) * (if (isMortar) 0.65f else 0.28f)
                r = mix(r, 64f, moss)
                g = mix(g, 98f, moss)
                b = mix(b, 56f, moss)
                pixels[py * s + px] = Color.rgb(
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    fun createSandstonePyramidTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        val rows = 18
        val rowH = s.toFloat() / rows
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            val row = (py / rowH).toInt().coerceAtMost(rows - 1)
            val rowLocal = (py - row * rowH) / rowH
            val rowShift = if (row % 2 == 0) 0f else 0.5f
            val cols = 9
            val colW = s.toFloat() / cols
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val sx = (px + rowShift * colW) % s
                val col = (sx / colW).toInt().coerceAtMost(cols - 1)
                val colLocal = (sx - col * colW) / colW
                val blockVar = (hashTile(col, row, 728) - 0.5f) * 0.14f
                val wind = periodicFbm(fx * 0.6f, fy * 2.4f, 12f, 729) * 0.20f
                val grain = periodicFbm(fx, fy, 32f, 730) * 0.10f
                val mortar = if (rowLocal < 0.07f || colLocal < 0.03f) -0.22f else 0f
                val shade = (0.86f + blockVar + wind + grain + mortar - fy * 0.16f).coerceIn(0.38f, 1.15f)
                pixels[py * s + px] = Color.rgb(
                    (230f * shade).toInt().coerceIn(0, 255),
                    (184f * shade).toInt().coerceIn(0, 255),
                    (112f * shade).toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    fun createCyberNeonTowerTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Sleek dark architectural glass curtain wall
        p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(), Color.rgb(34, 48, 72), Color.rgb(16, 24, 40), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        p.shader = null
        val rng = Random(704)
        val cols = 8
        val rows = 14
        val cw = s / cols.toFloat()
        val ch = s / rows.toFloat()
        for (r in 0 until rows) {
            // Solid horizontal spandrel floor slab
            p.color = Color.rgb(22, 32, 48)
            c.drawRect(0f, r * ch, s.toFloat(), r * ch + 6f, p)
            for (col in 0 until cols) {
                val st = rng.nextFloat()
                p.color = when {
                    st < 0.16f -> Color.rgb(92, 198, 232)   // cool crisp sky-lit office window
                    st < 0.24f -> Color.rgb(198, 224, 240)  // soft interior white light
                    st < 0.30f -> Color.rgb(112, 102, 186)  // subtle violet reflection
                    st < 0.68f -> Color.rgb(42, 62, 88)     // dark reflective glass
                    else -> Color.rgb(26, 38, 56)           // unlit office bay
                }
                c.drawRect(col * cw + 5f, r * ch + 8f, (col + 1) * cw - 5f, (r + 1) * ch - 3f, p)
                // Crisp subtle sky reflection strip along top of pane
                p.color = Color.argb(38, 200, 232, 255)
                c.drawRect(col * cw + 5f, r * ch + 8f, (col + 1) * cw - 5f, r * ch + 13f, p)
            }
            if (r % 5 == 0) {
                p.color = Color.argb(150, 74, 204, 240)
                c.drawRect(0f, r * ch, s.toFloat(), r * ch + 3f, p)
            }
        }
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    fun createSymbioteTendrilTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Deep solid volcanic obsidian-indigo stone base
        c.drawColor(Color.rgb(34, 24, 46))
        val rng = Random(705)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        for (i in 0 until 26) {
            val path = Path()
            var x = rng.nextFloat() * s
            path.moveTo(x, 0f)
            for (st in 1..6) {
                x += (rng.nextFloat() - 0.5f) * 60f
                path.lineTo(x, st * s / 6f)
            }
            p.strokeWidth = 5f + rng.nextFloat() * 10f
            p.color = if (i % 4 == 0) Color.argb(120, 128, 62, 184) else Color.argb(175, 22, 15, 34)
            c.drawPath(path, p)
        }
        // Subtle bioluminescent hive nodes
        p.style = Paint.Style.FILL
        for (i in 0 until 10) {
            val cx = rng.nextFloat() * s
            val cy = rng.nextFloat() * s
            val r = 10f + rng.nextFloat() * 16f
            p.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(Color.argb(150, 178, 108, 224), Color.argb(65, 76, 28, 118), Color.argb(0, 26, 18, 36)),
                null, Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, r, p)
        }
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    fun createGroundBiomeTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                // Seamless periodic multi-octave organic noise (zero studs, zero grid seams!)
                val n1 = periodicFbm(fx, fy, 4f, 101)
                val n2 = periodicFbm(fx, fy, 12f, 202)
                val n3 = periodicFbm(fx, fy, 28f, 303)
                val grain = (hashTile(px, py, 404) - 0.5f) * 0.08f
                val lum = (0.62f + n1 * 0.24f + n2 * 0.16f + n3 * 0.09f + grain).coerceIn(0.45f, 1.0f)
                val r = (lum * 250f).toInt().coerceIn(0, 255)
                val g = (lum * 252f).toInt().coerceIn(0, 255)
                val b = (lum * 242f).toInt().coerceIn(0, 255)
                pixels[py * s + px] = Color.rgb(r, g, b)
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    fun createLavaFlowTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(66, 22, 14))
        val rng = Random(707)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 85) {
            val cx = rng.nextFloat() * s
            val cy = rng.nextFloat() * s
            val r = 20f + rng.nextFloat() * 52f
            p.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(Color.rgb(255, 228, 72), Color.rgb(248, 92, 18), Color.argb(0, 72, 18, 12)),
                null, Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, r, p)
        }
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    fun createSpiderWebFacadeTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(168, 166, 174))
        val rng = Random(708)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Warm city windows
        val cols = 8; val rows = 12
        val cw = s / cols.toFloat(); val ch = s / rows.toFloat()
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                p.color = if (rng.nextFloat() < 0.24f) Color.rgb(252, 214, 124) else Color.rgb(42, 48, 62)
                c.drawRect(col * cw + 6f, r * ch + 6f, (col + 1) * cw - 6f, (r + 1) * ch - 6f, p)
            }
        }
        // Iconic dense white Spider-Island webbing draped over skyscrapers!
        val webP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 245, 248, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val cx = s * 0.5f; val cy = s * 0.28f
        for (i in 0 until 14) {
            val a = i * (Math.PI.toFloat() * 2f / 14f)
            c.drawLine(cx, cy, cx + cos(a) * 320f, cy + sin(a) * 360f, webP)
        }
        for (rad in 42..260 step 38) {
            c.drawCircle(cx, cy, rad.toFloat(), webP)
        }
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    fun createShieldWallTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(156, 152, 138))
        val rng = Random(709)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (r in 0 until 12) {
            val y = r * (s / 12f)
            p.color = Color.argb(85, 62, 58, 48)
            c.drawRect(0f, y, s.toFloat(), y + 4f, p)
            for (col in 0 until 6) {
                val x = col * (s / 6f) + (if (r % 2 == 0) 0f else 28f)
                val shade = rng.nextInt(26) - 13
                p.color = Color.rgb(148 + shade, 144 + shade, 132 + shade)
                c.drawRect(x + 2f, y + 4f, x + s / 6f - 2f, y + s / 12f - 1f, p)
            }
        }
        // Subtle green moss creeping up from the Deadlands base
        p.shader = LinearGradient(0f, s * 0.55f, 0f, s.toFloat(), Color.argb(0, 48, 86, 48), Color.argb(140, 38, 76, 42), Shader.TileMode.CLAMP)
        c.drawRect(0f, s * 0.55f, s.toFloat(), s.toFloat(), p)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Realistic multi-layered olive-green serrated leaf-frond branch alpha-cutout matching user's Sketchfab tree reference */
    fun createRealisticTreeLeafTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)
        val c = Canvas(bmp)
        val rng = Random(721)
        val twigP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(66, 52, 34)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val leafP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        // Draw radiating dark woody stems from bottom center upward
        for (b in 0 until 11) {
            val baseAng = -155f + b * 13f + (rng.nextFloat() - 0.5f) * 8f
            val rad = Math.toRadians(baseAng.toDouble())
            val len = 165f + rng.nextFloat() * 195f
            val sx = s * 0.5f + (rng.nextFloat() - 0.5f) * 32f
            val sy = s * 0.88f
            val ex = (sx + cos(rad) * len).toFloat()
            val ey = (sy + sin(rad) * len).toFloat()
            twigP.strokeWidth = 5f + rng.nextFloat() * 4f
            c.drawLine(sx, sy, ex, ey, twigP)

            // Populate each stem with realistic overlapping pointed olive-green leaflets!
            val clusters = 10 + rng.nextInt(7)
            for (k in 0 until clusters) {
                val frac = 0.22f + (k.toFloat() / clusters) * 0.82f
                val bx = sx + (ex - sx) * frac
                val by = sy + (ey - sy) * frac
                for (side in -1..1 step 2) {
                    val leafAng = baseAng + side * (36f + rng.nextFloat() * 34f)
                    val lLen = 24f + rng.nextFloat() * 32f
                    val lWid = 9f + rng.nextFloat() * 9f
                    c.save()
                    c.translate(bx, by)
                    c.rotate(leafAng)
                    val shade = rng.nextFloat()
                    leafP.color = when {
                        shade < 0.28f -> Color.rgb(64, 92, 22)   // deep canopy shadow olive
                        shade < 0.65f -> Color.rgb(108, 138, 34) // rich mid olive green
                        shade < 0.90f -> Color.rgb(142, 174, 42) // sunlit fresh green
                        else -> Color.rgb(168, 196, 56)          // bright golden-green tip
                    }
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        quadTo(lLen * 0.45f, -lWid, lLen, 0f)
                        quadTo(lLen * 0.45f, lWid, 0f, 0f)
                        close()
                    }
                    c.drawPath(path, leafP)
                    c.restore()
                }
            }
        }
        return ProceduralTextures.loadTexture(bmp, repeat = false)
    }

    /** Realistic stratified mountain granite & scree texture (neutral grey-brown so biome tint blends beautifully) */
    fun createMountainRockTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(722)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(), Color.rgb(212, 212, 216), Color.rgb(98, 96, 94), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        p.shader = null
        // Diagonal geological rock strata & rugged crevices
        for (i in 0 until 75) {
            val y = rng.nextFloat() * s
            val h = 10f + rng.nextFloat() * 34f
            val v = 90 + rng.nextInt(108)
            p.color = Color.argb(95, v, v - rng.nextInt(8), v - rng.nextInt(12))
            val path = Path().apply {
                moveTo(0f, y)
                lineTo(s * 0.35f, y + (rng.nextFloat() - 0.5f) * 32f)
                lineTo(s * 0.7f, y + (rng.nextFloat() - 0.5f) * 32f)
                lineTo(s.toFloat(), y + (rng.nextFloat() - 0.5f) * 28f)
                lineTo(s.toFloat(), y + h)
                lineTo(0f, y + h)
                close()
            }
            c.drawPath(path, p)
        }
        // Dark vertical cliff shadow fissures
        p.style = Paint.Style.STROKE
        for (i in 0 until 32) {
            p.strokeWidth = 2f + rng.nextFloat() * 5f
            p.color = Color.argb(90, 28, 28, 32)
            val x = rng.nextFloat() * s
            c.drawLine(x, rng.nextFloat() * s * 0.5f, x + (rng.nextFloat() - 0.5f) * 44f, s.toFloat(), p)
        }
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Scorched battle-damaged ruined skyscraper & concrete facade for destroyed zones */
    fun createRuinedFacadeTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(66, 62, 60))
        val rng = Random(723)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cols = 6; val rows = 10
        val cw = s / cols.toFloat(); val ch = s / rows.toFloat()
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val st = rng.nextFloat()
                p.color = when {
                    st < 0.48f -> Color.rgb(18, 16, 18)     // shattered dark cavity
                    st < 0.62f -> Color.rgb(186, 86, 28)    // faint fire/ember interior
                    else -> Color.rgb(52, 56, 62)           // dusty broken glass
                }
                c.drawRect(col * cw + 8f, r * ch + 9f, (col + 1) * cw - 8f, (r + 1) * ch - 9f, p)
            }
        }
        // Jagged black blast soot & diagonal structural cracks
        for (i in 0 until 18) {
            val cx = rng.nextFloat() * s; val cy = rng.nextFloat() * s
            val rad = 36f + rng.nextFloat() * 78f
            p.shader = RadialGradient(cx, cy, rad, Color.argb(165, 16, 14, 14), Color.argb(0, 16, 14, 14), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, rad, p)
        }
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    // --- Fast deterministic noise helpers for photorealistic procedural mountain & terrain textures ---
    private fun hashTile(x: Int, y: Int, seed: Int): Float {
        var h = (x * 374761393 + y * 668265263 + seed * 2147483647) xor (x * 1274126177)
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0x7fffffff).toFloat() / 2147483647f
    }

    private fun periodicNoise(fx: Float, fy: Float, period: Float, seed: Int): Float {
        val px = fx * period
        val py = fy * period
        val ix = kotlin.math.floor(px).toInt()
        val iy = kotlin.math.floor(py).toInt()
        val tx = px - ix
        val ty = py - iy
        val ux = tx * tx * (3f - 2f * tx)
        val uy = ty * ty * (3f - 2f * ty)
        val p = period.toInt().coerceAtLeast(1)
        val x0 = ((ix % p) + p) % p
        val y0 = ((iy % p) + p) % p
        val x1 = (x0 + 1) % p
        val y1 = (y0 + 1) % p
        val v00 = hashTile(x0, y0, seed)
        val v10 = hashTile(x1, y0, seed)
        val v01 = hashTile(x0, y1, seed)
        val v11 = hashTile(x1, y1, seed)
        val a = v00 + (v10 - v00) * ux
        val b = v01 + (v11 - v01) * ux
        return a + (b - a) * uy
    }

    private fun periodicFbm(fx: Float, fy: Float, baseFreq: Float, seed: Int): Float {
        var sum = 0f
        var amp = 0.5f
        var freq = baseFreq
        var norm = 0f
        for (o in 0 until 4) {
            sum += periodicNoise(fx, fy, freq, seed + o * 31) * amp
            norm += amp
            freq *= 2f
            amp *= 0.5f
        }
        return (sum / norm) - 0.5f // centered around 0
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /** Lush green alpine mountain texture (matching user's Image 1: emerald meadow base -> mossy ridges -> rugged slate crags!) */
    fun createMountainGreenTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val v = py.toFloat() / s // 0 = summit peak, 1 = meadow foothill apron
            for (px in 0 until s) {
                val u = px.toFloat() / s
                val ridge = periodicFbm(u, v, 6f, 811)
                val strata = periodicFbm(u * 1.4f, v * 0.7f, 14f, 822)
                val detail = periodicFbm(u, v, 32f, 833)
                val crack = 1f - kotlin.math.abs(periodicFbm(u + v * 0.3f, v, 10f, 844) * 2.8f).coerceIn(0f, 1f)

                // Altitude + noise blend: grass rises high on gentle ridges, slate rock breaks through on upper gullies
                val alt = v + ridge * 0.24f + strata * 0.08f
                val rockMask = (1f - smoothstep(0.28f, 0.62f, alt)) + smoothstep(0.58f, 0.88f, crack) * (1f - v * 0.5f) * 0.68f
                val rm = rockMask.coerceIn(0f, 1f)

                // Lush meadow green base colors
                val grassShade = (0.78f + ridge * 0.35f + detail * 0.24f).coerceIn(0.42f, 1.25f)
                val gR = mix(42f, 108f, grassShade * 0.72f)
                val gG = mix(84f, 178f, grassShade * 0.82f)
                val gB = mix(34f, 52f, grassShade * 0.60f)

                // Rugged cool slate-grey rock bands & crevices
                val rockShade = (0.74f + strata * 0.44f + detail * 0.22f - crack * 0.28f).coerceIn(0.32f, 1.18f)
                val rR = 96f * rockShade
                val rG = 104f * rockShade
                val rB = 108f * rockShade

                // Dark shadowed alpine scrub bands around mid-foothills
                val scrubMask = smoothstep(0.52f, 0.70f, v) * smoothstep(0.95f, 0.75f, v) * smoothstep(0.02f, 0.22f, ridge + 0.1f) * 0.35f
                val outR = mix(mix(gR, rR, rm), 32f, scrubMask)
                val outG = mix(mix(gG, rG, rm), 64f, scrubMask)
                val outB = mix(mix(gB, rB, rm), 26f, scrubMask)
                pixels[py * s + px] = Color.rgb(
                    outR.toInt().coerceIn(0, 255),
                    outG.toInt().coerceIn(0, 255),
                    outB.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Desert Spitzkoppe granite mountain texture (matching user's Image 2: warm golden-terracotta slabs & diagonal fissures!) */
    fun createMountainDesertTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val v = py.toFloat() / s // 0 = sunlit dome peak, 1 = dusty savannah base
            for (px in 0 until s) {
                val u = px.toFloat() / s
                val nLarge = periodicFbm(u, v, 5f, 901)
                val nDiag = periodicFbm(u * 1.2f + v * 0.65f, v * 0.9f, 9f, 902)
                val fissure = 1f - kotlin.math.abs(periodicFbm(u + v * 0.48f, v * 0.85f, 12f, 903) * 3.1f).coerceIn(0f, 1f)
                val crack2 = 1f - kotlin.math.abs(periodicFbm(u - v * 0.25f, v * 1.2f, 20f, 904) * 3.3f).coerceIn(0f, 1f)
                val micro = periodicFbm(u, v, 36f, 905)

                val groove = (smoothstep(0.62f, 0.94f, fissure) * 0.72f + smoothstep(0.72f, 0.96f, crack2) * 0.42f).coerceIn(0f, 0.88f)
                val baseShade = (0.90f + nLarge * 0.34f + nDiag * 0.22f + micro * 0.16f - groove * 0.56f).coerceIn(0.28f, 1.22f)

                // Sunlit warm golden-orange granite slabs shifting gently into dusty ochre sand at base
                val baseApron = smoothstep(0.76f, 0.98f, v + nLarge * 0.10f)
                var outR = 224f * baseShade
                var outG = 138f * baseShade
                var outB = 78f * baseShade
                // Deep reddish-umber shadows inside deep granite cracks
                outR = mix(outR, 94f, groove * 0.58f)
                outG = mix(outG, 44f, groove * 0.62f)
                outB = mix(outB, 28f, groove * 0.65f)
                // Warm pale desert grass scree at the foot apron
                outR = mix(outR, 212f * (0.85f + micro * 0.22f), baseApron * 0.65f)
                outG = mix(outG, 182f * (0.85f + micro * 0.22f), baseApron * 0.65f)
                outB = mix(outB, 118f * (0.85f + micro * 0.22f), baseApron * 0.65f)

                pixels[py * s + px] = Color.rgb(
                    outR.toInt().coerceIn(0, 255),
                    outG.toInt().coerceIn(0, 255),
                    outB.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Jagged snow-capped alpine massif texture (smooth organic wind-drifted snow clinging to dark granite ridges!) */
    fun createMountainAlpineSnowTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val v = py.toFloat() / s // 0 = summit snow, 1 = rocky pine foothill
            for (px in 0 until s) {
                val u = px.toFloat() / s
                val ridge = periodicFbm(u, v, 7f, 951)
                val strata = periodicFbm(u, v * 0.8f, 15f, 952)
                val micro = periodicFbm(u, v, 32f, 953)
                val crack = 1f - kotlin.math.abs(periodicFbm(u + v * 0.35f, v, 11f, 954) * 3.0f).coerceIn(0f, 1f)

                // Dark rugged granite cliffs
                val rockShade = (0.76f + strata * 0.42f + micro * 0.18f - crack * 0.32f).coerceIn(0.28f, 1.16f)
                var outR = 98f * rockShade
                var outG = 104f * rockShade
                var outB = 114f * rockShade

                // Subtle deep alpine forest/moss skirt at very bottom
                val mossMask = smoothstep(0.68f, 0.96f, v + ridge * 0.16f) * (1f - crack * 0.45f)
                outR = mix(outR, 44f + micro * 24f, mossMask * 0.72f)
                outG = mix(outG, 72f + micro * 30f, mossMask * 0.72f)
                outB = mix(outB, 42f + micro * 16f, mossMask * 0.72f)

                // Organic wind-drifted snow descending asymmetrically down couloirs (zero flat ring!)
                val snowLine = 0.34f + ridge * 0.28f + strata * 0.12f - crack * 0.14f
                val snowMask = 1f - smoothstep(snowLine - 0.08f, snowLine + 0.09f, v)
                val snowShade = (0.92f + micro * 0.12f).coerceIn(0.84f, 1.0f)
                outR = mix(outR, 234f * snowShade, snowMask)
                outG = mix(outG, 240f * snowShade, snowMask)
                outB = mix(outB, 250f * snowShade, snowMask)

                pixels[py * s + px] = Color.rgb(
                    outR.toInt().coerceIn(0, 255),
                    outG.toInt().coerceIn(0, 255),
                    outB.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Realistic weathered dark basalt volcanic mountain with subtle ember glow strictly near summit caldera */
    fun createMountainVolcanicTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val v = py.toFloat() / s // 0 = caldera summit, 1 = ash foothill base
            for (px in 0 until s) {
                val u = px.toFloat() / s
                val ridge = periodicFbm(u, v, 6f, 971)
                val strata = periodicFbm(u * 1.1f, v * 0.85f, 14f, 972)
                val crack = 1f - kotlin.math.abs(periodicFbm(u + v * 0.22f, v, 10f, 974) * 3.2f).coerceIn(0f, 1f)
                val micro = periodicFbm(u, v, 32f, 973)

                // Deep natural charcoal-basalt rock shifting to dusty warm slate/ash near foothills
                val rockShade = (0.72f + ridge * 0.36f + strata * 0.26f + micro * 0.16f - crack * 0.22f).coerceIn(0.32f, 1.14f)
                var r = 92f * rockShade
                var g = 80f * rockShade
                var b = 76f * rockShade
                val ashBase = smoothstep(0.68f, 0.98f, v + ridge * 0.12f)
                r = mix(r, 104f * rockShade, ashBase * 0.55f)
                g = mix(g, 92f * rockShade, ashBase * 0.55f)
                b = mix(b, 82f * rockShade, ashBase * 0.55f)

                // Subtle glowing magma fissures restricted strictly near the volcanic summit (never tiger-striped flanks!)
                val summitMask = (1f - smoothstep(0.08f, 0.38f, v + ridge * 0.08f))
                val lavaMask = smoothstep(0.76f, 0.96f, crack) * summitMask * 0.85f
                r = mix(r, 245f, lavaMask)
                g = mix(g, 96f, lavaMask)
                b = mix(b, 26f, lavaMask)
                pixels[py * s + px] = Color.rgb(
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Weathered overlapping medieval slate roof shingle texture (neutral grey-white so shader tint styles each kingdom!) */
    fun createRoofSlateTexture(): Int {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(168, 174, 178))
        val rng = Random(725)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rows = 18
        val rh = s / rows.toFloat()
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else 18f
            var x = -offset
            while (x < s) {
                val w = 28f + rng.nextFloat() * 14f
                val v = 138 + rng.nextInt(76)
                p.color = Color.rgb(v, v + rng.nextInt(8), v + rng.nextInt(12))
                c.drawRect(x + 1f, r * rh + 1f, x + w - 1f, (r + 1) * rh - 2f, p)
                // Dark overlap shadow under every shingle row
                p.color = Color.argb(120, 28, 32, 36)
                c.drawRect(x, (r + 1) * rh - 3f, x + w, (r + 1) * rh, p)
                // Top sunlit rim highlight
                p.color = Color.argb(45, 255, 255, 255)
                c.drawRect(x + 1f, r * rh + 1f, x + w - 1f, r * rh + 3f, p)
                x += w
            }
        }
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Vivid sunlit emerald meadow grass with clover patches, mossy shadows & dirt streaks (gorgeous from ground & sky!) */
    fun createBiomeGrassTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val patch = periodicFbm(fx, fy, 4f, 1101)
                val tuft = periodicFbm(fx, fy, 14f, 1102)
                val blade = periodicFbm(fx, fy, 36f, 1103)
                val speck = (hashTile(px, py, 1104) - 0.5f) * 0.08f
                val sun = (0.76f + patch * 0.44f + tuft * 0.24f + blade * 0.16f + speck).coerceIn(0.45f, 1.24f)
                var r = mix(54f, 128f, sun * 0.72f)
                var g = mix(106f, 196f, sun * 0.78f)
                var b = mix(36f, 68f, sun * 0.62f)
                // Warm golden meadow earth mottling
                val dirt = smoothstep(0.18f, 0.42f, patch * 0.85f + tuft * 0.35f) * 0.38f
                r = mix(r, 134f, dirt)
                g = mix(g, 118f, dirt)
                b = mix(b, 70f, dirt)
                pixels[py * s + px] = Color.rgb(
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Golden wind-rippled desert sand & warm savannah grass flats matching user's Spitzkoppe photo! */
    fun createBiomeDesertTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val dune = sin(fx * 18.84f + periodicFbm(fx, fy, 4f, 1201) * 5.2f) * 0.5f + 0.5f
                val patch = periodicFbm(fx, fy, 8f, 1202)
                val grain = periodicFbm(fx, fy, 34f, 1203)
                val shade = (0.78f + dune * 0.18f + patch * 0.24f + grain * 0.16f).coerceIn(0.48f, 1.22f)
                var r = 216f * shade
                var g = 178f * shade
                var b = 108f * shade
                val scrub = smoothstep(0.14f, 0.36f, patch) * 0.28f
                r = mix(r, 148f, scrub)
                g = mix(g, 134f, scrub)
                b = mix(b, 68f, scrub)
                pixels[py * s + px] = Color.rgb(
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Crisp European cobblestone city plaza & granite avenue texture */
    fun createBiomeStoneCityTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        val tiles = 16
        val tw = s.toFloat() / tiles
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            val rIdx = (py / tw).toInt().coerceAtMost(tiles - 1)
            val rLoc = (py - rIdx * tw) / tw
            val shift = if (rIdx % 2 == 0) 0f else tw * 0.5f
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val sx = (px + shift) % s
                val cIdx = (sx / tw).toInt().coerceAtMost(tiles - 1)
                val cLoc = (sx - cIdx * tw) / tw
                val varC = (hashTile(cIdx, rIdx, 1301) - 0.5f) * 0.16f
                val gr = periodicFbm(fx, fy, 20f, 1302) * 0.18f
                val mortar = rLoc < 0.08f || rLoc > 0.94f || cLoc < 0.08f || cLoc > 0.94f
                val shade = if (mortar) 0.34f else (0.72f + varC + gr).coerceIn(0.42f, 0.98f)
                pixels[py * s + px] = Color.rgb(
                    (shade * 184f).toInt().coerceIn(0, 255),
                    (shade * 188f).toInt().coerceIn(0, 255),
                    (shade * 190f).toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Crisp alpine snowdrifts with soft glacial blue shadow hollows and dark stone peeks */
    fun createBiomeSnowTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val drift = periodicFbm(fx, fy, 6f, 1401)
                val micro = periodicFbm(fx, fy, 28f, 1402)
                val rock = smoothstep(0.24f, 0.44f, drift) * 0.48f
                var r = mix(212f, 248f, (0.5f + drift + micro * 0.4f).coerceIn(0f, 1f))
                var g = mix(226f, 250f, (0.5f + drift + micro * 0.4f).coerceIn(0f, 1f))
                var b = mix(244f, 255f, (0.5f + drift + micro * 0.4f).coerceIn(0f, 1f))
                r = mix(r, 98f, rock)
                g = mix(g, 108f, rock)
                b = mix(b, 120f, rock)
                pixels[py * s + px] = Color.rgb(
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Charred dark basalt lava crust with subtle warm ember seams */
    fun createBiomeVolcanicTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val n = periodicFbm(fx, fy, 8f, 1501)
                val vein = 1f - kotlin.math.abs(periodicFbm(fx, fy, 11f, 1502) * 3.5f).coerceIn(0f, 1f)
                val shade = (0.58f + n * 0.34f).coerceIn(0.26f, 0.96f)
                var r = 68f * shade
                var g = 58f * shade
                var b = 52f * shade
                val glow = smoothstep(0.68f, 0.95f, vein)
                r = mix(r, 255f, glow)
                g = mix(g, 98f, glow)
                b = mix(b, 22f, glow)
                pixels[py * s + px] = Color.rgb(
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }

    /** Murky Deadlands ash soil & sickly moss patches */
    fun createBiomeDeadlandsTexture(): Int {
        val s = 512
        val pixels = IntArray(s * s)
        for (py in 0 until s) {
            val fy = py.toFloat() / s
            for (px in 0 until s) {
                val fx = px.toFloat() / s
                val n = periodicFbm(fx, fy, 7f, 1601)
                val m = periodicFbm(fx, fy, 22f, 1602)
                val shade = (0.56f + n * 0.36f + m * 0.22f).coerceIn(0.24f, 0.98f)
                val moss = smoothstep(0.08f, 0.32f, n) * 0.55f
                var r = 82f * shade
                var g = 86f * shade
                var b = 70f * shade
                r = mix(r, 56f, moss)
                g = mix(g, 114f, moss)
                b = mix(b, 62f, moss)
                pixels[py * s + px] = Color.rgb(
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255)
                )
            }
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return ProceduralTextures.loadTexture(bmp, repeat = true)
    }
}
