package com.famispace.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
fun Modifier.famiSpaceBackground(): Modifier {
    return if (LocalIsDarkTheme.current) {
        this.background(Color.Transparent)
    } else {
        this.background(MaterialTheme.colorScheme.background)
    }
}
