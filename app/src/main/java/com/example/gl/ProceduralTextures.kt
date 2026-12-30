package com.example.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

/**
 * Generates crisp painted procedural textures once on GL context creation and manages
 * dynamic upload of user-imported Photo Picker images for custom badges & billboards.
 */
class ProceduralTextures {
    val trackBed: Int = uploadBitmap(createTrackBedBitmap(golden = false), repeat = true)
    val goldenTrackBed: Int = uploadBitmap(createTrackBedBitmap(golden = true), repeat = true)
    val graffitiWall: Int = uploadBitmap(createGraffitiWallBitmap(), repeat = true)
    val pastelWall: Int = uploadBitmap(createPastelWallBitmap(), repeat = true)
    val tunnelWall: Int = uploadBitmap(createTunnelWallBitmap(), repeat = true)
    val buildingFacade: Int = uploadBitmap(createBuildingFacadeBitmap(), repeat = true)
    val barrierLow: Int = uploadBitmap(createBarrierStripeBitmap(false), repeat = false)
    val barrierHigh: Int = uploadBitmap(createBarrierStripeBitmap(true), repeat = false)
    val coinFace: Int = uploadBitmap(createCoinFaceBitmap(), repeat = false)
    val mysteryBoxFace: Int = uploadBitmap(createMysteryBoxBitmap(), repeat = false)
    val hoverboardStripe: Int = uploadBitmap(createHoverboardStripeBitmap(), repeat = false)
    val rampStripes: Int = uploadBitmap(createRampBitmap(), repeat = false)
    val shadowBlob: Int = uploadBitmap(createShadowBlobBitmap(), repeat = false)
    val trainSides: IntArray = intArrayOf(
        uploadBitmap(createTrainSideBitmap(0xFF1D63B8.toInt(), 0xFFFFD60A.toInt(), 0xFFE2E8F0.toInt()), repeat = false),
        uploadBitmap(createTrainSideBitmap(0xFFD63447.toInt(), 0xFFFDE047.toInt(), 0xFFF8FAFC.toInt()), repeat = false),
        uploadBitmap(createTrainSideBitmap(0xFF0E9F6E.toInt(), 0xFFFFFFFF.toInt(), 0xFFE2E8F0.toInt()), repeat = false),
        uploadBitmap(createTrainSideBitmap(0xFFF59E0B.toInt(), 0xFF0F172A.toInt(), 0xFFFEF3C7.toInt()), repeat = false),
    )
    val trainFronts: IntArray = intArrayOf(
        uploadBitmap(createTrainFrontBitmap(0xFF1D63B8.toInt(), 0xFFFFD60A.toInt()), repeat = false),
        uploadBitmap(createTrainFrontBitmap(0xFFD63447.toInt(), 0xFFFDE047.toInt()), repeat = false),
        uploadBitmap(createTrainFrontBitmap(0xFF0E9F6E.toInt(), 0xFFFFFFFF.toInt()), repeat = false),
        uploadBitmap(createTrainFrontBitmap(0xFFF59E0B.toInt(), 0xFF1E293B.toInt()), repeat = false),
    )
    val defaultBillboard: Int = uploadBitmap(createDefaultBillboardBitmap(), repeat = false)
    var customPhotoTexture: Int = 0
        private set

    fun setCustomPhotoBitmap(bitmap: Bitmap?) {
        if (customPhotoTexture != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(customPhotoTexture), 0)
            customPhotoTexture = 0
        }
        if (bitmap != null && !bitmap.isRecycled) {
            customPhotoTexture = uploadBitmap(bitmap, repeat = false)
        }
    }

    private fun uploadBitmap(bitmap: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        return id
    }

    private fun createTrackBedBitmap(golden: Boolean): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        c.drawColor(Color.parseColor(if (golden) "#C89B5B" else "#B88A7E"))
        val rng = Random(if (golden) 77 else 42)
        for (i in 0 until 2200) {
            val shade = rng.nextInt(-18, 22)
            p.color = if (golden) {
                Color.rgb((196 + shade).coerceIn(0, 255), (150 + shade).coerceIn(0, 255), (86 + shade).coerceIn(0, 255))
            } else {
                Color.rgb((176 + shade).coerceIn(0, 255), (132 + shade).coerceIn(0, 255), (122 + shade).coerceIn(0, 255))
            }
            val rx = rng.nextFloat() * w
            val ry = rng.nextFloat() * h
            c.drawRect(rx, ry, rx + rng.nextFloat() * 5f + 2f, ry + rng.nextFloat() * 4f + 2f, p)
        }

        // Subtle stone divider strips between lanes
        p.color = Color.parseColor(if (golden) "#9A7440" else "#8E6D66")
        c.drawRect(w / 3f - 5f, 0f, w / 3f + 5f, h.toFloat(), p)
        c.drawRect(2f * w / 3f - 5f, 0f, 2f * w / 3f + 5f, h.toFloat(), p)

        // 3 lanes: sleepers + shiny steel rails matching photo style
        val laneW = w / 3f
        for (lane in 0 until 3) {
            val cx = lane * laneW + laneW * 0.5f
            for (row in 0 until 4) {
                val y = row * (h / 4f) + 12f
                p.color = Color.parseColor("#6E4427")
                c.drawRect(cx - laneW * 0.37f, y, cx + laneW * 0.37f, y + 20f, p)
                p.color = Color.parseColor("#8F5D3A")
                c.drawRect(cx - laneW * 0.35f, y + 2f, cx + laneW * 0.35f, y + 8f, p)
            }
            for (side in floatArrayOf(-1f, 1f)) {
                val rx = cx + side * (laneW * 0.23f)
                p.color = Color.parseColor("#2B4C6F")
                c.drawRect(rx - 9f, 0f, rx + 9f, h.toFloat(), p)
                p.color = Color.parseColor("#93C5FD")
                c.drawRect(rx - 5f, 0f, rx + 5f, h.toFloat(), p)
                p.color = Color.parseColor("#F8FAFC")
                c.drawRect(rx - 1.5f, 0f, rx + 1.5f, h.toFloat(), p)
            }
        }
        return bmp
    }

    private fun createPastelWallBitmap(): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Warm pastel Mediterranean wall panels inspired by first screenshot
        val panels = intArrayOf(0xFFFBC2B5.toInt(), 0xFFFDE68A.toInt(), 0xFF99F6E4.toInt(), 0xFFFDBA74.toInt())
        val pw = w / panels.size
        for (i in panels.indices) {
            p.color = panels[i]
            c.drawRect(i * pw.toFloat(), 0f, (i + 1) * pw.toFloat(), h.toFloat(), p)
            // Pastel cornice top
            p.color = Color.parseColor("#F8FAFC")
            c.drawRect(i * pw.toFloat(), 0f, (i + 1) * pw.toFloat(), 20f, p)
            // Shutters + windows
            p.color = Color.parseColor("#0F766E")
            c.drawRoundRect(RectF(i * pw + 26f, 52f, i * pw + 98f, 154f), 8f, 8f, p)
            p.color = Color.parseColor("#7DD3FC")
            c.drawRoundRect(RectF(i * pw + 36f, 60f, i * pw + 88f, 146f), 5f, 5f, p)
            // Awning / arch trim
            p.color = Color.parseColor(if (i % 2 == 0) "#EF4444" else "#0E9F6E")
            c.drawRoundRect(RectF(i * pw + 18f, 174f, i * pw + 106f, 198f), 10f, 10f, p)
        }
        p.color = Color.parseColor("#64748B")
        c.drawRect(0f, 224f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun createTunnelWallBitmap(): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#2A303C"))
        for (row in 0 until 16) {
            val y = row * 16f
            val offset = if (row % 2 == 0) 0f else 24f
            for (col in -1 until 12) {
                val x = col * 48f + offset
                val tint = (row * 13 + col * 19) and 15
                p.color = Color.rgb(48 + tint, 54 + tint, 66 + tint)
                c.drawRect(x + 2f, y + 2f, x + 46f, y + 14f, p)
            }
        }
        // Subtle safety yellow horizontal conduit line
        p.color = Color.parseColor("#F59E0B")
        c.drawRect(0f, 122f, w.toFloat(), 134f, p)
        p.color = Color.parseColor("#111827")
        c.drawRect(0f, 210f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun createGraffitiWallBitmap(): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        c.drawColor(Color.parseColor("#D97757"))
        for (row in 0 until 16) {
            val y = row * 16f
            val offset = if (row % 2 == 0) 0f else 24f
            for (col in -1 until 12) {
                val x = col * 48f + offset
                val tint = (row * 17 + col * 31) and 15
                p.color = Color.rgb(198 + tint, 114 + tint / 2, 86 + tint / 2)
                c.drawRect(x + 2f, y + 2f, x + 46f, y + 14f, p)
            }
        }

        p.color = Color.parseColor("#E2E8F0")
        c.drawRect(0f, 0f, w.toFloat(), 26f, p)
        p.color = Color.parseColor("#00D4FF")
        c.drawRoundRect(RectF(28f, 70f, 175f, 195f), 26f, 26f, p)
        p.color = Color.parseColor("#FF6B00")
        c.drawCircle(245f, 138f, 62f, p)
        p.color = Color.parseColor("#FFD60A")
        val star = Path().apply {
            moveTo(245f, 88f); lineTo(260f, 126f); lineTo(298f, 130f)
            lineTo(268f, 154f); lineTo(276f, 192f); lineTo(245f, 170f)
            lineTo(214f, 192f); lineTo(222f, 154f); lineTo(192f, 130f)
            lineTo(230f, 126f); close()
        }
        c.drawPath(star, p)
        p.color = Color.parseColor("#10B981")
        c.drawRoundRect(RectF(330f, 80f, 478f, 200f), 20f, 20f, p)
        p.color = Color.parseColor("#475569")
        c.drawRect(0f, 0f, 16f, h.toFloat(), p)
        c.drawRect(w - 16f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = LinearGradient(0f, 210f, 0f, h.toFloat(), Color.TRANSPARENT, Color.parseColor("#773B2314"), Shader.TileMode.CLAMP)
        c.drawRect(0f, 210f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        return bmp
    }

    private fun createBuildingFacadeBitmap(): Bitmap {
        val w = 256
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#F8FAFC"))
        val cols = 4
        val rows = 10
        val padX = 16f
        val padY = 14f
        val cellW = w.toFloat() / cols
        val cellH = h.toFloat() / rows
        val rng = Random(9)
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val lit = rng.nextFloat() < 0.35f
                p.color = if (lit) Color.parseColor("#FEF08A") else Color.parseColor("#38BDF8")
                c.drawRoundRect(
                    RectF(col * cellW + padX * 0.5f, r * cellH + padY * 0.5f, (col + 1) * cellW - padX * 0.5f, (r + 1) * cellH - padY * 0.5f),
                    5f, 5f, p
                )
            }
        }
        return bmp
    }

    private fun createTrainSideBitmap(bodyColor: Int, stripeColor: Int, upperColor: Int): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        p.color = bodyColor
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.color = upperColor
        c.drawRect(0f, 0f, w.toFloat(), 44f, p)
        p.color = stripeColor
        c.drawRect(0f, 152f, w.toFloat(), 178f, p)
        p.color = Color.parseColor("#0F172A")
        c.drawRect(0f, 226f, w.toFloat(), h.toFloat(), p)

        val windowXs = floatArrayOf(28f, 108f, 214f, 298f, 404f)
        for (wx in windowXs) {
            p.color = Color.parseColor("#1E293B")
            c.drawRoundRect(RectF(wx, 64f, wx + 66f, 134f), 10f, 10f, p)
            p.color = Color.parseColor("#7DD3FC")
            c.drawRoundRect(RectF(wx + 5f, 69f, wx + 61f, 129f), 7f, 7f, p)
            p.color = Color.parseColor("#88FFFFFF")
            c.drawLine(wx + 14f, 124f, wx + 38f, 74f, Paint(p).apply { strokeWidth = 8f })
        }

        p.color = Color.parseColor("#334155")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        c.drawRect(182f, 52f, 206f, 222f, p)
        c.drawRect(372f, 52f, 396f, 222f, p)
        p.style = Paint.Style.FILL
        return bmp
    }

    private fun createTrainFrontBitmap(bodyColor: Int, stripeColor: Int): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(bodyColor)

        p.color = Color.parseColor("#E2E8F0")
        c.drawRect(0f, 0f, w.toFloat(), 36f, p)
        p.color = stripeColor
        c.drawRect(0f, 148f, w.toFloat(), 172f, p)

        p.color = Color.parseColor("#0F172A")
        c.drawRoundRect(RectF(56f, 18f, 200f, 48f), 8f, 8f, p)
        p.color = Color.parseColor("#FFD60A")
        c.drawRoundRect(RectF(72f, 28f, 184f, 38f), 4f, 4f, p)

        p.color = Color.parseColor("#0F172A")
        c.drawRoundRect(RectF(22f, 60f, 234f, 138f), 14f, 14f, p)
        p.color = Color.parseColor("#7DD3FC")
        c.drawRoundRect(RectF(30f, 68f, 122f, 130f), 8f, 8f, p)
        c.drawRoundRect(RectF(134f, 68f, 226f, 130f), 8f, 8f, p)
        p.color = Color.parseColor("#99FFFFFF")
        p.strokeWidth = 10f
        c.drawLine(46f, 126f, 88f, 72f, p)
        c.drawLine(152f, 126f, 194f, 72f, p)

        // Red-white hazard front bumper inspired by first photo!
        p.color = Color.parseColor("#FFFFFF")
        c.drawRect(0f, 182f, w.toFloat(), 238f, p)
        p.color = Color.parseColor("#EF4444")
        for (i in -2..8) {
            val x = i * 42f
            val stripe = Path().apply {
                moveTo(x, 182f); lineTo(x + 20f, 182f)
                lineTo(x + 2f, 238f); lineTo(x - 18f, 238f); close()
            }
            c.drawPath(stripe, p)
        }

        p.color = Color.parseColor("#FEF08A")
        c.drawCircle(44f, 200f, 19f, p)
        c.drawCircle(212f, 200f, 19f, p)
        p.color = Color.WHITE
        c.drawCircle(44f, 200f, 10f, p)
        c.drawCircle(212f, 200f, 10f, p)
        return bmp
    }

    private fun createBarrierStripeBitmap(isHigh: Boolean): Bitmap {
        val w = 256
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(if (isHigh) Color.parseColor("#F59E0B") else Color.parseColor("#EF4444"))
        p.color = Color.parseColor("#F8FAFC")
        val stripe = 44f
        for (i in -3..9) {
            val x = i * stripe
            val path = Path().apply {
                moveTo(x, 0f); lineTo(x + stripe * 0.5f, 0f)
                lineTo(x + stripe * 0.5f - h * 0.65f, h.toFloat())
                lineTo(x - h * 0.65f, h.toFloat()); close()
            }
            c.drawPath(path, p)
        }
        p.color = Color.parseColor("#0F172A")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        c.drawRect(5f, 5f, w - 5f, h - 5f, p)
        return bmp
    }

    private fun createMysteryBoxBitmap(): Bitmap {
        val s = 256
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Bright gold frame matching uploaded Mystery Box asset
        p.color = Color.parseColor("#FACC15")
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        p.color = Color.parseColor("#EA580C")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 14f
        c.drawRect(10f, 10f, s - 10f, s - 10f, p)
        p.style = Paint.Style.FILL
        // Royal blue center panel
        p.color = Color.parseColor("#0284C7")
        c.drawRoundRect(RectF(28f, 28f, s - 28f, s - 28f), 16f, 16f, p)
        // Crisp white oval
        p.color = Color.WHITE
        c.drawOval(RectF(50f, 44f, s - 50f, s - 44f), p)
        // Bold "?"
        p.color = Color.parseColor("#0284C7")
        p.textSize = 140f
        p.textAlign = Paint.Align.CENTER
        p.isFakeBoldText = true
        c.drawText("?", s * 0.5f, s * 0.68f, p)
        return bmp
    }

    private fun createHoverboardStripeBitmap(): Bitmap {
        val w = 128
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.parseColor("#FACC15")
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        for (y in 20 until h - 20 step 22) {
            p.color = if (((y / 22) % 2) == 0) Color.parseColor("#DC2626") else Color.parseColor("#991B1B")
            c.drawRect(14f, y.toFloat(), w - 14f, (y + 22).toFloat(), p)
        }
        return bmp
    }

    private fun createRampBitmap(): Bitmap {
        val w = 256
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#334155"))
        p.color = Color.parseColor("#FFD60A")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 24f
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        for (i in 0 until 4) {
            val y = 90f + i * 115f
            val path = Path().apply {
                moveTo(52f, y + 48f)
                lineTo(128f, y)
                lineTo(204f, y + 48f)
            }
            c.drawPath(path, p)
        }
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#FF6B00")
        c.drawRect(0f, 0f, 18f, h.toFloat(), p)
        c.drawRect(w - 18f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun createCoinFaceBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            size * 0.4f, size * 0.35f, size * 0.6f,
            Color.parseColor("#FFF59D"),
            Color.parseColor("#F59E0B"),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        p.shader = null
        p.color = Color.parseColor("#D97706")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 9f
        c.drawCircle(size / 2f, size / 2f, size * 0.38f, p)
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#FEF08A")
        c.drawCircle(64f, 70f, 18f, p)
        c.drawCircle(44f, 48f, 8f, p)
        c.drawCircle(64f, 40f, 8f, p)
        c.drawCircle(84f, 48f, 8f, p)
        return bmp
    }

    private fun createDefaultBillboardBitmap(): Bitmap {
        val w = 256
        val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor("#1D63B8"), Color.parseColor("#00D4FF"), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        p.color = Color.parseColor("#FF6B00")
        c.drawCircle(w * 0.5f, h * 0.5f, 46f, p)
        p.color = Color.parseColor("#FFD60A")
        p.textSize = 40f
        p.textAlign = Paint.Align.CENTER
        p.isFakeBoldText = true
        c.drawText("MEOW", w * 0.5f, h * 0.58f, p)
        return bmp
    }

    private fun createShadowBlobBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            size / 2f, size / 2f, size / 2f,
            intArrayOf(Color.argb(170, 12, 18, 30), Color.argb(90, 12, 18, 30), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        return bmp
    }
}
