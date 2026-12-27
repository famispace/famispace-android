package com.famispace.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

val LocalIsDarkTheme = compositionLocalOf { false }

private data class StarSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val alpha: Float,
    val tint: Color,
    val isSparkle: Boolean
)

@Composable
fun StarryNightBackground(modifier: Modifier = Modifier) {
    val stars = remember {
        val rng = Random(20261225)
        val palette = listOf(
            Color(0xFFFFFFFF),
            Color(0xFFFFF7D6),
            Color(0xFFCFE8FF)
        )
        List(78) { idx ->
            val sparkle = idx % 13 == 0
            StarSpec(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusDp = if (sparkle) 1.5f + rng.nextFloat() * 0.7f else 0.7f + rng.nextFloat() * 1.1f,
                alpha = if (sparkle) 0.7f + rng.nextFloat() * 0.22f else 0.28f + rng.nextFloat() * 0.5f,
                tint = palette[rng.nextInt(palette.size)],
                isSparkle = sparkle
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF070D1D),
                        Color(0xFF0F172A),
                        Color(0xFF14213D)
                    )
                )
            )
    ) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x334361EE), Color.Transparent),
                center = Offset(size.width * 0.2f, size.height * 0.08f),
                radius = size.maxDimension * 0.55f
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * 0.2f, size.height * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x226366F1), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.18f),
                radius = size.maxDimension * 0.45f
            ),
            radius = size.maxDimension * 0.45f,
            center = Offset(size.width * 0.85f, size.height * 0.18f)
        )

        // Soft glowing crescent moon peeking from the top-left sky (dark-mode counterpart to the sun)
        val moonCenter = Offset(x = size.minDimension * 0.08f, y = size.minDimension * 0.09f)
        val moonRadius = size.minDimension * 0.17f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x45FFF3C4),
                    Color(0x1ACFE8FF),
                    Color.Transparent
                ),
                center = moonCenter,
                radius = moonRadius * 2.8f
            ),
            radius = moonRadius * 2.8f,
            center = moonCenter
        )

        val outerMoon = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = moonCenter.x - moonRadius,
                    top = moonCenter.y - moonRadius,
                    right = moonCenter.x + moonRadius,
                    bottom = moonCenter.y + moonRadius
                )
            )
        }
        val cutoutCenter = Offset(
            x = moonCenter.x + moonRadius * 0.42f,
            y = moonCenter.y - moonRadius * 0.30f
        )
        val cutoutRadius = moonRadius * 0.86f
        val innerCutout = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cutoutCenter.x - cutoutRadius,
                    top = cutoutCenter.y - cutoutRadius,
                    right = cutoutCenter.x + cutoutRadius,
                    bottom = cutoutCenter.y + cutoutRadius
                )
            )
        }
        val crescent = Path().apply {
            op(outerMoon, innerCutout, PathOperation.Difference)
        }
        drawPath(
            path = crescent,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFBEB),
                    Color(0xFFFDE68A),
                    Color(0xFFF5D06A)
                ),
                center = Offset(moonCenter.x - moonRadius * 0.2f, moonCenter.y + moonRadius * 0.2f),
                radius = moonRadius * 1.4f
            )
        )

        stars.forEach { star ->
            val cx = star.xFraction * size.width
            val cy = star.yFraction * size.height
            val r = star.radiusDp * density
            val color = star.tint.copy(alpha = star.alpha)
            drawCircle(color = color, radius = r, center = Offset(cx, cy))
            if (star.isSparkle) {
                val arm = r * 2.8f
                val stroke = (0.8f * density).coerceAtLeast(1f)
                drawLine(
                    color = color.copy(alpha = star.alpha * 0.55f),
                    start = Offset(cx - arm, cy),
                    end = Offset(cx + arm, cy),
                    strokeWidth = stroke
                )
                drawLine(
                    color = color.copy(alpha = star.alpha * 0.55f),
                    start = Offset(cx, cy - arm),
                    end = Offset(cx, cy + arm),
                    strokeWidth = stroke
                )
            }
        }
    }
}

@Composable
fun SunnySkyBackground(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFBF0),
                        Color(0xFFF8FAFC),
                        Color(0xFFF1F6FD)
                    )
                )
            )
    ) {
        val sunCenter = Offset(x = -size.minDimension * 0.04f, y = -size.minDimension * 0.04f)
        val sunRadius = size.minDimension * 0.22f

        // Soft ambient warmth radiating from the top-left corner
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x4DFFDF73),
                    Color(0x1FFFD166),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = sunRadius * 2.8f
            ),
            radius = sunRadius * 2.8f,
            center = sunCenter
        )

        // Gentle sun rays peeking out into the top-left quadrant
        val rayCount = 9
        val rayStroke = (6f * density).coerceAtLeast(4f)
        for (i in 0 until rayCount) {
            val angleDeg = 5f + (i * 80f / (rayCount - 1))
            val angleRad = angleDeg * (PI / 180.0)
            val startDist = sunRadius * 1.15f
            val endDist = sunRadius * if (i % 2 == 0) 1.62f else 1.44f
            drawLine(
                color = Color(0x55FFB703),
                start = Offset(
                    x = sunCenter.x + (cos(angleRad) * startDist).toFloat(),
                    y = sunCenter.y + (sin(angleRad) * startDist).toFloat()
                ),
                end = Offset(
                    x = sunCenter.x + (cos(angleRad) * endDist).toFloat(),
                    y = sunCenter.y + (sin(angleRad) * endDist).toFloat()
                ),
                strokeWidth = rayStroke,
                cap = StrokeCap.Round
            )
        }

        // Warm golden sun disc peeking from the corner
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE58C),
                    Color(0xFFFFD166),
                    Color(0xFFFFB703)
                ),
                center = Offset(sunCenter.x + sunRadius * 0.35f, sunCenter.y + sunRadius * 0.35f),
                radius = sunRadius * 1.1f
            ),
            radius = sunRadius,
            center = sunCenter
        )
    }
}

@Composable
fun Modifier.famiSpaceBackground(): Modifier {
    return this.background(Color.Transparent)
}
