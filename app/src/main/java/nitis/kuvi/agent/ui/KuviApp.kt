package nitis.kuvi.agent.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import nitis.kuvi.agent.KuviViewModel
import nitis.kuvi.agent.R
import nitis.kuvi.agent.data.Accent
import nitis.kuvi.agent.data.AppLanguage
import nitis.kuvi.agent.data.AppSettings
import nitis.kuvi.agent.data.ThemeMode
import nitis.kuvi.agent.ui.assistant.AssistantScreen
import nitis.kuvi.agent.ui.components.ambientBackground
import nitis.kuvi.agent.ui.components.glassHazeStyle
import nitis.kuvi.agent.ui.components.liquidGlass
import nitis.kuvi.agent.ui.settings.SettingsScreen
import nitis.kuvi.agent.ui.theme.*

@Composable
fun KuviApp(viewModel: KuviViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    KuviTheme(
        accent = settings.accent,
        mode = settings.themeMode,
        visualEffects = settings.visualEffects,
        reduceMotion = settings.reduceMotion,
    ) {
        val context = LocalContext.current
        val hostActivity = remember(context) { context.findActivity() }

        var appliedLanguage by remember { mutableStateOf(settings.language) }
        LaunchedEffect(settings.language) {
            if (settings.language != appliedLanguage) {
                appliedLanguage = settings.language
                hostActivity?.recreate()
            }
        }

        MainContent(
            settings = settings,
            onAccentChange = viewModel::setAccent,
            onModeChange = viewModel::setThemeMode,
            onVisualEffectsChange = viewModel::setVisualEffects,
            onLanguageChange = viewModel::setLanguage,
            onReduceMotionChange = viewModel::setReduceMotion,
        )
    }
}

private enum class AppTab {
    Assistant,
    Devices,
    Settings
}

@Composable
private fun AppTab.label(): String = stringResource(
    when (this) {
        AppTab.Assistant -> R.string.tab_assistant
        AppTab.Devices -> R.string.tab_devices
        AppTab.Settings -> R.string.tab_settings
    },
)

/**
 * TODO: Device-family icons are the same for filled and outlined style
 */
private fun AppTab.icon(selected: Boolean): ImageVector = when (this) {
    AppTab.Assistant -> if (selected) Icons.Filled.Mic else Icons.Outlined.MicNone
    AppTab.Devices -> if (selected) Icons.Filled.Lan else Icons.Outlined.Lan
    AppTab.Settings -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

@Composable
private fun MainContent(
    settings: AppSettings,
    onAccentChange: (Accent) -> Unit,
    onModeChange: (ThemeMode) -> Unit,
    onVisualEffectsChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
) {
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    val tier = LocalGlassTier.current
    val reduceMotion = LocalReduceMotion.current
    val configuration = LocalConfiguration.current
    val fontScale = LocalDensity.current.fontScale
    val expandedNav = fontScale >= 1.2f
    val useRail = configuration.screenWidthDp >= 600
    val railWidth = if (expandedNav) 116.dp else 96.dp
    val contentStartInset = if (useRail) railWidth + 18.dp else 0.dp
    val sidePadding = if (useRail) 24.dp else 20.dp
    val bottomPadding = when {
        useRail -> 36.dp
        expandedNav -> 184.dp
        else -> 120.dp
    }
    val hazeState = rememberHazeState(blurEnabled = tier.hasBackdropBlur)
    val hazeStyle = glassHazeStyle(colors, tier)
    val sourceModifier = if (tier.hasBackdropBlur) Modifier.hazeSource(hazeState) else Modifier

    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Assistant) }
    val pagerState = rememberPagerState(
        initialPage = selectedTab.ordinal,
        pageCount = { AppTab.entries.size },
    )
    val scope = rememberCoroutineScope()
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .collect { (page, scrolling) ->
                if (!scrolling) selectedTab = AppTab.entries[page]
            }
    }
    val selectTab: (AppTab) -> Unit = { tab ->
        if (selectedTab != tab) {
            selectedTab = tab
            scope.launch {
                if (reduceMotion) {
                    pagerState.scrollToPage(tab.ordinal)
                } else {
                    pagerState.animateScrollToPage(tab.ordinal)
                }
            }
        }
    }

    val screenModifier = if (useRail) {
        Modifier.padding(start = contentStartInset)
    } else {
        Modifier
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // One shared Haze source behind the app content; floating chrome samples it.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(sourceModifier),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .ambientBackground(scheme.background, colors, tier),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        when (AppTab.entries[page]) {
                            AppTab.Assistant -> AssistantScreen(modifier = screenModifier)

                            AppTab.Devices -> Box(
                                modifier = screenModifier.fillMaxSize(),
                            )

                            AppTab.Settings -> SettingsScreen(
                                settings = settings,
                                onAccentChange = onAccentChange,
                                onModeChange = onModeChange,
                                onVisualEffectsChange = onVisualEffectsChange,
                                onLanguageChange = onLanguageChange,
                                onReduceMotionChange = onReduceMotionChange,
                                modifier = screenModifier,
                                sidePadding = sidePadding,
                                bottomPadding = bottomPadding,
                            )
                        }
                    }
                }
            }
        }

        if (useRail) {
            Rail(
                selected = selectedTab,
                onSelect = selectTab,
                hazeState = hazeState,
                hazeStyle = hazeStyle,
                expanded = expandedNav,
                width = railWidth,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp),
            )
        } else {
            BottomBar(
                selected = selectedTab,
                onSelect = selectTab,
                hazeState = hazeState,
                hazeStyle = hazeStyle,
                expanded = expandedNav,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun BottomBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    hazeState: HazeState,
    hazeStyle: HazeStyle,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuviColors.current
    val tier = LocalGlassTier.current
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(
                horizontal = if (expanded) 8.dp else 20.dp,
                vertical = 12.dp,
            ),
    ) {
        val widthModifier = if (expanded) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        }
        Row(
            modifier = widthModifier
                .heightIn(min = 64.dp)
                .liquidGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    style = hazeStyle,
                    tier = tier,
                    fill = colors.chromeGlass,
                    elevation = 18.dp,
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                NavBarItem(
                    tab = tab,
                    selected = tab == selected,
                    expanded = expanded,
                    onClick = { onSelect(tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NavBarItem(
    tab: AppTab,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val animationSpec: AnimationSpec<Color> =
        if (reduceMotion) snap() else spring(dampingRatio = 0.7f, stiffness = 500f)
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else Color.Transparent,
        animationSpec = animationSpec,
        label = "navContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = animationSpec,
        label = "navContent",
    )
    val shape = CircleShape
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(container, shape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
            )
            .padding(horizontal = 4.dp, vertical = if (expanded) 8.dp else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TabIcon(
            tab = tab,
            selected = selected,
            tint = content,
            reduceMotion = reduceMotion,
        )
        Spacer(Modifier.height(if (expanded) 4.dp else 2.dp))
        Text(
            text = tab.label(),
            style = KuviType.tabChip,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 9.sp,
                maxFontSize = 13.sp,
                stepSize = 0.5.sp,
            ),
        )
    }
}

@Composable
private fun Rail(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    hazeState: HazeState,
    hazeStyle: HazeStyle,
    expanded: Boolean,
    width: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuviColors.current
    val tier = LocalGlassTier.current
    val shape = RoundedCornerShape(32.dp)
    Column(
        modifier = modifier
            .width(width)
            .liquidGlass(
                hazeState = hazeState,
                shape = shape,
                style = hazeStyle,
                tier = tier,
                fill = colors.chromeGlass,
                elevation = 18.dp,
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AppTab.entries.forEach { tab ->
            RailItem(
                tab = tab,
                selected = tab == selected,
                expanded = expanded,
                onClick = { onSelect(tab) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RailItem(
    tab: AppTab,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val animationSpec: AnimationSpec<Color> =
        if (reduceMotion) snap() else spring(dampingRatio = 0.7f, stiffness = 500f)
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else Color.Transparent,
        animationSpec = animationSpec,
        label = "railContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = animationSpec,
        label = "railContent",
    )
    val itemShape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .heightIn(min = if (expanded) 60.dp else 72.dp)
            .clip(itemShape)
            .background(container, itemShape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
            )
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TabIcon(
            tab = tab,
            selected = selected,
            tint = content,
            reduceMotion = reduceMotion,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tab.label(),
            style = KuviType.tabChip,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 9.sp,
                maxFontSize = 13.sp,
                stepSize = 0.5.sp,
            ),
        )
    }
}

@Composable
private fun TabIcon(
    tab: AppTab,
    selected: Boolean,
    tint: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val iconSpec: FiniteAnimationSpec<Float> =
        if (reduceMotion) snap() else tween(durationMillis = 350)
    Crossfade(
        targetState = selected,
        animationSpec = iconSpec,
        label = "tabIcon",
        modifier = modifier,
    ) { isSelected ->
        Icon(
            imageVector = tab.icon(isSelected),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
