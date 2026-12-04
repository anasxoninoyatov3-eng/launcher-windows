package com.anasxon.win11launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WallpaperRenderer {

    suspend fun renderBloomWallpaper(width: Int, height: Int, variant: Int): Bitmap =
        withContext(Dispatchers.Default) {
            val w = width.coerceAtLeast(1280)
            val h = height.coerceAtLeast(800)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            if (variant == 1) {
                drawLightBloom(canvas, w.toFloat(), h.toFloat())
            } else {
                drawDarkBloom(canvas, w.toFloat(), h.toFloat())
            }
            bmp
        }

    private fun drawDarkBloom(canvas: Canvas, w: Float, h: Float) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(
                    Color.parseColor("#030816"),
                    Color.parseColor("#081736"),
                    Color.parseColor("#040B1C")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val cx = w * 0.50f
        val cy = h * 0.48f
        val base = minOf(w, h)

        // Ambient soft blue aura
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, base * 0.72f,
                intArrayOf(
                    Color.parseColor("#661E88E5"),
                    Color.parseColor("#220D47A1"),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, base * 0.72f, auraPaint)

        // Petal 1 (back left cobalt ribbon)
        drawSilkPetal(
            canvas,
            cx - base * 0.08f, cy + base * 0.04f,
            base * 0.44f, base * 0.28f, -28f,
            Color.parseColor("#D90D47A1"),
            Color.parseColor("#E62979FF"),
            Color.parseColor("#6600B0FF")
        )

        // Petal 2 (back right indigo-blue ribbon)
        drawSilkPetal(
            canvas,
            cx + base * 0.14f, cy - base * 0.04f,
            base * 0.42f, base * 0.25f, 22f,
            Color.parseColor("#CC1565C0"),
            Color.parseColor("#EE40C4FF"),
            Color.parseColor("#5500E5FF")
        )

        // Petal 3 (front center folded cyan-blue bloom)
        drawSilkPetal(
            canvas,
            cx, cy - base * 0.06f,
            base * 0.36f, base * 0.22f, -6f,
            Color.parseColor("#E61976D2"),
            Color.parseColor("#F560CDFF"),
            Color.parseColor("#880288D1")
        )

        // Petal 4 (inner glowing crest)
        drawSilkPetal(
            canvas,
            cx + base * 0.03f, cy + base * 0.09f,
            base * 0.28f, base * 0.17f, 14f,
            Color.parseColor("#CC0277BD"),
            Color.parseColor("#F280D8FF"),
            Color.parseColor("#4401579B")
        )
    }

    private fun drawLightBloom(canvas: Canvas, w: Float, h: Float) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(
                    Color.parseColor("#C6E4FF"),
                    Color.parseColor("#DCEEFF"),
                    Color.parseColor("#B5D8FA")
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val cx = w * 0.50f
        val cy = h * 0.48f
        val base = minOf(w, h)

        drawSilkPetal(
            canvas,
            cx - base * 0.08f, cy + base * 0.04f,
            base * 0.44f, base * 0.28f, -25f,
            Color.parseColor("#CC005FB8"),
            Color.parseColor("#EE38BDF8"),
            Color.parseColor("#887DD3FC")
        )
        drawSilkPetal(
            canvas,
            cx + base * 0.12f, cy - base * 0.04f,
            base * 0.40f, base * 0.24f, 20f,
            Color.parseColor("#CC0284C7"),
            Color.parseColor("#F260A5FA"),
            Color.parseColor("#88BAE6FD")
        )
        drawSilkPetal(
            canvas,
            cx, cy - base * 0.04f,
            base * 0.34f, base * 0.21f, -5f,
            Color.parseColor("#E62563EB"),
            Color.parseColor("#F593C5FD"),
            Color.parseColor("#AA38BDF8")
        )
    }

    private fun drawSilkPetal(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        angleDeg: Float,
        cStart: Int,
        cMid: Int,
        cEnd: Int
    ) {
        canvas.save()
        canvas.rotate(angleDeg, cx, cy)

        val path = Path().apply {
            moveTo(cx - rx, cy)
            cubicTo(
                cx - rx * 0.55f, cy - ry * 1.35f,
                cx + rx * 0.45f, cy - ry * 1.15f,
                cx + rx, cy
            )
            cubicTo(
                cx + rx * 0.55f, cy + ry * 1.25f,
                cx - rx * 0.45f, cy + ry * 1.05f,
                cx - rx, cy
            )
            close()
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - rx, cy - ry, cx + rx, cy + ry,
                intArrayOf(cStart, cMid, cEnd),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(path, paint)

        // Subtle specular ridge
        val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.parseColor("#44FFFFFF")
        }
        canvas.drawPath(path, edgePaint)
        canvas.restore()
    }
}
