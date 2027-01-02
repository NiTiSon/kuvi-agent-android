package nitis.kuvi.agent.ui.assistant

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nitis.kuvi.agent.R
import nitis.kuvi.agent.data.AppSettings
import nitis.kuvi.agent.ui.components.KuviButton
import nitis.kuvi.agent.ui.components.KuviButtonStyle
import nitis.kuvi.agent.ui.components.KuviOrb
import nitis.kuvi.agent.ui.components.glassCard
import nitis.kuvi.agent.ui.theme.KuviTheme
import nitis.kuvi.agent.ui.theme.KuviType
import nitis.kuvi.agent.ui.theme.LocalKuviColors
import nitis.kuvi.agent.ui.theme.LocalReduceMotion

@Composable
fun AssistantOverlay(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KuviTheme(
        accent = settings.accent,
        mode = settings.themeMode,
        visualEffects = settings.visualEffects,
        reduceMotion = settings.reduceMotion,
    ) {
        AssistantOverlayContent(
            onDismiss = onDismiss,
            onExpand = onExpand,
            modifier = modifier,
        )
    }
}

@Composable
private fun AssistantOverlayContent(
    onDismiss: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reduceMotion) 0 else 280,
                easing = FastOutSlowInEasing,
            ),
        )
    }

    val dismiss: () -> Unit = {
        if (!dismissing) {
            dismissing = true
            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (reduceMotion) 0 else 200,
                        easing = FastOutLinearInEasing,
                    ),
                )
                onDismiss()
            }
        }
    }

    if (LocalOnBackPressedDispatcherOwner.current != null) {
        BackHandler(onBack = dismiss)
    }

    val scrimInteraction = remember { MutableInteractionSource() }
    val sheetShape = RoundedCornerShape(28.dp)
    val scrimAlpha = if (colors.isDark) 0.56f else 0.34f

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = progress.value }
                .background(scheme.scrim.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClickLabel = stringResource(R.string.assist_close),
                    onClick = dismiss,
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = progress.value
                        translationY = (1f - progress.value) * 72.dp.toPx()
                    }
                    .glassCard(
                        shape = sheetShape,
                        fill = colors.sheetGlass,
                        elevation = 24.dp,
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(scheme.onSurfaceVariant.copy(alpha = 0.45f)),
                )
                Spacer(Modifier.height(14.dp))
                KuviOrb(size = 96.dp)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.assist_title),
                    style = KuviType.title,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.assist_stub_message),
                    style = KuviType.secondary,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KuviButton(
                        text = stringResource(R.string.assist_close),
                        onClick = dismiss,
                        style = KuviButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    KuviButton(
                        text = stringResource(R.string.assist_open_app),
                        onClick = onExpand,
                        style = KuviButtonStyle.Primary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
