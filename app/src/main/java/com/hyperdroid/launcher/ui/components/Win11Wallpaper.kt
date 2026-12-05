package com.hyperdroid.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import com.hyperdroid.launcher.data.WallpaperPreset

/**
 * Smooth, high-definition layered radial & folded-ribbon Windows 11 Bloom wallpaper
 * rendered natively at display resolution (2560x1600) with zero harsh banding.
 */
@Composable
fun Win11Wallpaper(
    preset: WallpaperPreset,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (preset) {
            WallpaperPreset.WIN11_BLOOM_DARK -> {
                // Deep midnight indigo-cobalt canvas
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF030712),
                            Color(0xFF071126),
                            Color(0xFF0A1633),
                            Color(0xFF040917)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )

                // Soft wide atmospheric indigo/blue backdrop halo
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x663B82F6),
                            0.35f to Color(0x441D4ED8),
                            0.65f to Color(0x1F312E81),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.48f),
                        radius = w * 0.62f
                    )
                )

                // Secondary cyan-blue glow upper-right
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x5238BDF8),
                            0.40f to Color(0x280284C7),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(w * 0.60f, h * 0.36f),
                        radius = w * 0.42f
                    )
                )

                // Soft indigo depth glow lower-left
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x474F46E5),
                            0.45f to Color(0x201E3A8A),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(w * 0.36f, h * 0.60f),
                        radius = w * 0.44f
                    )
                )

                // Layered translucent folded Bloom ribbons (feathered with radial/linear gradients)
                drawSilkyBloomLayer(
                    center = Offset(w * 0.52f, h * 0.46f),
                    width = w * 0.52f,
                    height = h * 0.62f,
                    rotationDeg = -18f,
                    coreColor = Color(0x6E38BDF8),
                    midColor = Color(0x402563EB),
                    outerColor = Color(0x001E3A8A)
                )

                drawSilkyBloomLayer(
                    center = Offset(w * 0.45f, h * 0.54f),
                    width = w * 0.44f,
                    height = h * 0.56f,
                    rotationDeg = 22f,
                    coreColor = Color(0x6660CDFF),
                    midColor = Color(0x3B1D4ED8),
                    outerColor = Color(0x000F172A)
                )

                drawSilkyBloomLayer(
                    center = Offset(w * 0.57f, h * 0.56f),
                    width = w * 0.38f,
                    height = h * 0.48f,
                    rotationDeg = -42f,
                    coreColor = Color(0x5C6366F1),
                    midColor = Color(0x333B82F6),
                    outerColor = Color(0x0009132A)
                )

                // Crisp central luminous bloom accent fold
                drawFoldedRibbon(
                    w = w,
                    h = h,
                    colors = listOf(
                        Color(0x000EA5E9),
                        Color(0x4D38BDF8),
                        Color(0x7060CDFF),
                        Color(0x384F46E5),
                        Color(0x001E1B4B)
                    )
                )

                // Subtle edge vignette for crisp desktop icon legibility
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.55f to Color.Transparent,
                            1.0f to Color(0x6602050D)
                        ),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.72f
                    )
                )
            }

            WallpaperPreset.WIN11_BLOOM_TWILIGHT -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF0A0718), Color(0xFF171033), Color(0xFF0B132B)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x66A855F7),
                            0.42f to Color(0x386366F1),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(w * 0.52f, h * 0.48f),
                        radius = w * 0.56f
                    )
                )
                drawSilkyBloomLayer(
                    center = Offset(w * 0.48f, h * 0.50f),
                    width = w * 0.48f,
                    height = h * 0.58f,
                    rotationDeg = -20f,
                    coreColor = Color(0x66EC4899),
                    midColor = Color(0x3D8B5CF6),
                    outerColor = Color.Transparent
                )
                drawSilkyBloomLayer(
                    center = Offset(w * 0.56f, h * 0.52f),
                    width = w * 0.42f,
                    height = h * 0.50f,
                    rotationDeg = 28f,
                    coreColor = Color(0x5C38BDF8),
                    midColor = Color(0x336366F1),
                    outerColor = Color.Transparent
                )
            }

            WallpaperPreset.FLUENT_EMERALD -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF041514), Color(0xFF082624), Color(0xFF05121B)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x5E10B981),
                            0.45f to Color(0x300D9488),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.48f),
                        radius = w * 0.56f
                    )
                )
                drawSilkyBloomLayer(
                    center = Offset(w * 0.52f, h * 0.50f),
                    width = w * 0.48f,
                    height = h * 0.58f,
                    rotationDeg = -16f,
                    coreColor = Color(0x6634D399),
                    midColor = Color(0x3306B6D4),
                    outerColor = Color.Transparent
                )
            }

            WallpaperPreset.CARBON_MINIMAL -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF10131A), Color(0xFF181D27), Color(0xFF0E1117)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x2E60CDFF),
                            0.45f to Color(0x143B82F6),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.46f),
                        radius = w * 0.52f
                    )
                )
            }
        }
    }
}

private fun DrawScope.drawSilkyBloomLayer(
    center: Offset,
    width: Float,
    height: Float,
    rotationDeg: Float,
    coreColor: Color,
    midColor: Color,
    outerColor: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val topLeft = Offset(center.x - width / 2f, center.y - height / 2f)
        drawOval(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to coreColor,
                    0.48f to midColor,
                    0.82f to outerColor,
                    1.0f to Color.Transparent
                ),
                center = center,
                radius = maxOf(width, height) * 0.52f
            ),
            topLeft = topLeft,
            size = Size(width, height)
        )
    }
}

private fun DrawScope.drawFoldedRibbon(
    w: Float,
    h: Float,
    colors: List<Color>
) {
    val path = Path().apply {
        moveTo(w * 0.25f, h * 0.62f)
        cubicTo(w * 0.36f, h * 0.22f, w * 0.60f, h * 0.18f, w * 0.75f, h * 0.48f)
        cubicTo(w * 0.62f, h * 0.44f, w * 0.48f, h * 0.54f, w * 0.42f, h * 0.72f)
        cubicTo(w * 0.34f, h * 0.72f, w * 0.28f, h * 0.68f, w * 0.25f, h * 0.62f)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = colors,
            start = Offset(w * 0.25f, h * 0.65f),
            end = Offset(w * 0.75f, h * 0.32f)
        )
    )
}
