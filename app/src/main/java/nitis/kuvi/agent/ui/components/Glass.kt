package nitis.kuvi.agent.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import nitis.kuvi.agent.ui.theme.*

/**
 * Warm ambient wallpaper drawn behind the whole app.
 * TODO: Make it animated; maybe move blobs a little when switching between screens
 */
fun Modifier.ambientBackground(
    background: Color,
    colors: KuviColors,
    tier: GlassTier,
): Modifier = drawBehind {
    drawRect(background)
    val alphaScale = if (tier == GlassTier.Off) 0.5f else 1f
    val w = size.width
    val h = size.height
    fun blob(cx: Float, cy: Float, radius: Float, color: Color) {
        val faded = color.copy(alpha = color.alpha * alphaScale)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(faded, faded.copy(alpha = 0f)),
                center = Offset(cx, cy),
                radius = radius,
            ),
            radius = radius,
            center = Offset(cx, cy),
        )
    }
    blob(w * 0.08f, h * 0.08f, w * 0.82f, colors.blobs[0])
    blob(w * 0.98f, h * 0.40f, w * 0.72f, colors.blobs[1])
    blob(w * 0.20f, h * 0.98f, w * 0.70f, colors.blobs[2])
}

fun glassHazeStyle(colors: KuviColors, tier: GlassTier): HazeStyle = HazeStyle(
    backgroundColor = Color.Transparent,
    tint = HazeTint(colors.hazeTint),
    blurRadius = if (tier == GlassTier.Full) 24.dp else 18.dp,
    noiseFactor = 0.04f,
    fallbackTint = HazeTint(colors.hazeFallback),
)

/**
 * Floating chrome that samples the screen behind it with Haze on capable devices.
 * Lite and Off tiers use the same silhouette with a tinted or opaque surface.
 */
@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState?,
    shape: Shape,
    style: HazeStyle,
    tier: GlassTier = LocalGlassTier.current,
    fill: Color = LocalKuviColors.current.chromeGlass,
    elevation: Dp = 18.dp,
): Modifier {
    val colors = LocalKuviColors.current
    val base = this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = colors.glassShadow,
            spotColor = colors.glassShadow,
        )
        .clip(shape)
    val borderBrush = Brush.linearGradient(
        colors = listOf(colors.glassHighlight, colors.glassBorder, colors.glassBorder),
    )
    return when {
        hazeState != null && tier.hasBackdropBlur -> base
            .hazeEffect(state = hazeState, style = style) {
                blurEnabled = true
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape)

        tier == GlassTier.Off -> base
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)

        else -> {
            val tint = if (colors.isDark) colors.hazeFallback else colors.hazeFallback
            base
                .background(
                    Brush.verticalGradient(
                        listOf(
                            tint.copy(alpha = (tint.alpha + 0.05f).coerceAtMost(1f)),
                            tint,
                        ),
                    ),
                    shape,
                )
                .border(width = 1.dp, brush = borderBrush, shape = shape)
        }
    }
}

@Composable
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(24.dp),
    fill: Color = LocalKuviColors.current.cardGlass,
    elevation: Dp = 6.dp,
    tier: GlassTier = LocalGlassTier.current,
): Modifier {
    val colors = LocalKuviColors.current
    val actualFill = if (tier == GlassTier.Off) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        fill
    }
    val fillBrush: Brush = if (tier == GlassTier.Off) {
        SolidColor(actualFill)
    } else {
        Brush.linearGradient(
            listOf(
                actualFill.copy(alpha = (actualFill.alpha + 0.06f).coerceAtMost(1f)),
                actualFill,
            ),
        )
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(colors.glassHighlight, colors.glassBorder, colors.glassBorder),
    )
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = colors.glassShadow,
            spotColor = colors.glassShadow,
        )
        .clip(shape)
        .background(fillBrush, shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    fill: Color = LocalKuviColors.current.cardGlass,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable () -> Unit,
) {
    val base = modifier.glassCard(shape = shape, fill = fill)
    val withClick = if (onClick != null) {
        base.clickable(
            onClick = onClick,
            role = Role.Button,
            onClickLabel = onClickLabel,
        )
    } else {
        base
    }
    Box(modifier = withClick.padding(contentPadding)) {
        content()
    }
}

enum class KuviButtonStyle { Primary, Secondary, Tonal, Ghost, Danger }

@Composable
fun KuviButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: KuviButtonStyle = KuviButtonStyle.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    loading: Boolean = false,
    minHeight: Dp? = null,
) {
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 650f),
        label = "buttonScale",
    )
    val container: Color
    val contentColor: Color
    val borderColor: Color?
    when {
        !enabled -> {
            container = scheme.surfaceContainerHighest
            contentColor = scheme.onSurfaceVariant
            borderColor = colors.glassBorder
        }

        style == KuviButtonStyle.Primary -> {
            container = scheme.primary
            contentColor = scheme.onPrimary
            borderColor = null
        }

        style == KuviButtonStyle.Tonal -> {
            container = scheme.primaryContainer
            contentColor = scheme.onPrimaryContainer
            borderColor = null
        }

        style == KuviButtonStyle.Danger -> {
            container = scheme.error
            contentColor = scheme.onError
            borderColor = null
        }

        style == KuviButtonStyle.Ghost -> {
            container = Color.Transparent
            contentColor = scheme.primary
            borderColor = null
        }

        else -> {
            container = scheme.surfaceContainerHighest
            contentColor = scheme.onSurface
            borderColor = colors.glassBorder
        }
    }

    val height = minHeight ?: if (style == KuviButtonStyle.Primary) 52.dp else 48.dp
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = height)
            .clip(CircleShape)
            .background(container, CircleShape)
            .then(
                if (borderColor != null) Modifier.border(
                    1.dp,
                    borderColor,
                    CircleShape
                ) else Modifier,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
            Box(Modifier.size(8.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Box(Modifier.size(8.dp))
        }
        Text(
            text = text,
            style = KuviType.label.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun KuviChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    val tier = LocalGlassTier.current
    val container = when {
        selected -> scheme.primaryContainer
        tier == GlassTier.Off -> scheme.surfaceContainerHigh
        else -> colors.softGlass
    }
    val content = if (selected) scheme.onPrimaryContainer else scheme.onSurface
    val border = if (selected) scheme.primary else colors.glassBorder
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(CircleShape)
                .background(container, CircleShape)
                .border(1.dp, border, CircleShape)
                .indication(interaction, ripple())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(16.dp),
                )
                Box(Modifier.size(6.dp))
            }
            if (leadingContent != null) {
                leadingContent()
                Box(Modifier.size(8.dp))
            }
            Text(
                text = text,
                style = KuviType.tabChip,
                color = content,
            )
        }
    }
}

@Composable
fun KuviIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    filled: Boolean = true,
    enabled: Boolean = true,
) {
    val colors = LocalKuviColors.current
    val tier = LocalGlassTier.current
    val scheme = MaterialTheme.colorScheme
    val background = when {
        !filled -> Color.Transparent
        tier == GlassTier.Off -> scheme.surfaceContainerHigh
        else -> colors.softGlass
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(background, CircleShape)
            .then(
                if (filled) Modifier.border(1.dp, colors.glassBorder, CircleShape) else Modifier,
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else scheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Box(Modifier.size(6.dp))
        Text(
            text = text,
            style = KuviType.caption.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = KuviType.title,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
fun KuviDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(vertical = 2.dp)
            .heightIn(min = 1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    )
}

@Composable
fun ProvideGlassContentColor(
    color: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides color, content = content)
}

@Composable
fun PendingSpinner(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    CircularProgressIndicator(
        modifier = modifier.size(20.dp),
        color = color,
        strokeWidth = 2.dp,
    )
}

@Composable
fun ActionRow(
    icon: ImageVector,
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Box(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KuviType.body,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = KuviType.secondary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Box(Modifier.size(8.dp))
            trailing()
        }
    }
}
