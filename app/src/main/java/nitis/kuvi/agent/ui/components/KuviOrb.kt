package nitis.kuvi.agent.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nitis.kuvi.agent.ui.theme.GlassTier
import nitis.kuvi.agent.ui.theme.LocalGlassTier
import nitis.kuvi.agent.ui.theme.LocalKuviColors
import nitis.kuvi.agent.ui.theme.LocalReduceMotion

@Composable
fun KuviOrb(
    modifier: Modifier = Modifier,
    size: Dp = 168.dp,
) {
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    val tier = LocalGlassTier.current
    val reduceMotion = LocalReduceMotion.current
    val animated = !reduceMotion

    val sheenPhase = if (animated) {
        val transition = rememberInfiniteTransition(label = "orbSheen")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.2832f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orbSheenPhase",
        )
        value
    } else {
        0.65f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (animated) {
            OrbPulse(active = true, color = scheme.primary, modifier = Modifier.fillMaxSize())
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (tier == GlassTier.Off) 4.dp else 16.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = scheme.primary.copy(alpha = 0.42f),
                    spotColor = scheme.primary.copy(alpha = 0.42f),
                )
                .clip(CircleShape)
                .background(
                    if (tier == GlassTier.Off) {
                        scheme.surfaceContainerHigh
                    } else {
                        colors.softGlass
                    },
                    CircleShape,
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(colors.glassHighlight, colors.glassBorder, colors.glassBorder),
                    ),
                    shape = CircleShape,
                ),
        )

        // Inner accent sphere.
        val innerSize = size * 0.80f
        val innerPx = with(LocalDensity.current) { innerSize.toPx() }
        Box(
            modifier = Modifier
                .size(innerSize)
                .shadow(
                    elevation = if (tier == GlassTier.Off) 0.dp else 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = scheme.primary,
                    spotColor = scheme.primary,
                )
                .clip(CircleShape)
                .background(scheme.primary, CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.28f),
                            Color.Transparent,
                            Color.Black.copy(alpha = if (colors.isDark) 0.24f else 0.18f),
                        ),
                        center = Offset(innerPx * 0.32f, innerPx * 0.26f),
                        radius = innerPx * 0.78f,
                    ),
                    shape = CircleShape,
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.12f),
                        ),
                    ),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Specular sweep on the inner sphere.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val center = Offset(this.size.width * 0.30f, this.size.height * 0.24f)
                        val radius = this.size.minDimension * 0.44f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (colors.isDark) 0.42f else 0.50f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = radius,
                            ),
                            radius = radius,
                            center = center,
                        )
                    },
            )

            OrbShaderSheen(
                isFullTier = tier == GlassTier.Full,
                phase = sheenPhase,
                modifier = Modifier.fillMaxSize(),
            )

            ListeningBars(
                color = scheme.onPrimary,
                barHeight = size * 0.19f,
                barWidth = (size * 0.026f).coerceAtLeast(2.dp),
            )
        }
    }
}

@Composable
private fun OrbPulse(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    if (!active || reduceMotion) return
    val transition = rememberInfiniteTransition(label = "orbPulse")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbPulseProgress",
    )
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val minRadius = size.minDimension * 0.42f
        val maxRadius = size.minDimension * 0.50f
        repeat(2) { index ->
            val t = (progress + index * 0.5f) % 1f
            val radius = minRadius + (maxRadius - minRadius) * t
            drawCircle(
                color = color.copy(alpha = (1f - t) * 0.34f),
                radius = radius,
                center = center,
            )
        }
    }
}

@Composable
private fun ListeningBars(
    color: Color,
    barHeight: Dp,
    barWidth: Dp,
) {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        Row(
            modifier = Modifier.fillMaxHeight(0.65f),
            horizontalArrangement = Arrangement.spacedBy(barWidth),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(5) { index ->
                val fraction = listOf(0.45f, 0.8f, 1f, 0.72f, 0.5f)[index]
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .fillMaxHeight(fraction)
                        .clip(RoundedCornerShape(50))
                        .background(color),
                )
            }
        }
        return
    }
    Row(
        modifier = Modifier.height(barHeight),
        horizontalArrangement = Arrangement.spacedBy(barWidth),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(5) { index ->
            val transition = rememberInfiniteTransition(label = "bar$index")
            val fraction by transition.animateFloat(
                initialValue = 0.28f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 430 + index * 70,
                        easing = FastOutSlowInEasing,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "barFraction$index",
            )
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}
