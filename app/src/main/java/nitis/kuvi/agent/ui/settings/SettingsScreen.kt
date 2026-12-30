package nitis.kuvi.agent.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nitis.kuvi.agent.R
import nitis.kuvi.agent.data.*
import nitis.kuvi.agent.ui.components.*
import nitis.kuvi.agent.ui.theme.KuviType
import nitis.kuvi.agent.ui.theme.LocalKuviColors

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onAccentChange: (Accent) -> Unit,
    onModeChange: (ThemeMode) -> Unit,
    onVisualEffectsChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sidePadding: Dp = 20.dp,
    bottomPadding: Dp = 120.dp,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = sidePadding,
            end = sidePadding,
            top = 16.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = stringResource(R.string.settings_appearance_section))
                AppearanceCard(
                    settings = settings,
                    onAccentChange = onAccentChange,
                    onModeChange = onModeChange,
                    onVisualEffectsChange = onVisualEffectsChange,
                    onReduceMotionChange = onReduceMotionChange,
                )
            }
        }

        item(key = "language") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = stringResource(R.string.settings_language_section))
                LanguageCard(
                    selected = settings.language,
                    onLanguageChange = onLanguageChange,
                )
            }
        }
    }
}

@Composable
private fun AppearanceCard(
    settings: AppSettings,
    onAccentChange: (Accent) -> Unit,
    onModeChange: (ThemeMode) -> Unit,
    onVisualEffectsChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
) {
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        fill = colors.cardGlass,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_accent),
                style = KuviType.subtitle,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Accent.entries.forEach { accent ->
                    KuviChip(
                        text = accent.label(),
                        onClick = { onAccentChange(accent) },
                        selected = settings.accent == accent,
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (accent == Accent.Orange) {
                                            Color(0xFFB54708)
                                        } else {
                                            Color(0xFFB3261E)
                                        },
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                            )
                        },
                    )
                }
            }

            SettingsDivider()

            Text(
                text = stringResource(R.string.settings_mode),
                style = KuviType.subtitle,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    val icon = when (mode) {
                        ThemeMode.System -> Icons.Rounded.BrightnessAuto
                        ThemeMode.Light -> Icons.Rounded.LightMode
                        ThemeMode.Dark -> Icons.Rounded.DarkMode
                    }
                    KuviChip(
                        text = mode.label(),
                        onClick = { onModeChange(mode) },
                        selected = settings.themeMode == mode,
                        leadingIcon = icon,
                    )
                }
            }

            SettingsDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .toggleable(
                        value = settings.visualEffects,
                        role = Role.Switch,
                        onValueChange = onVisualEffectsChange,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_effects),
                        style = KuviType.subtitle,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_effects_desc),
                        style = KuviType.secondary,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = settings.visualEffects,
                    onCheckedChange = null,
                )
            }

            SettingsDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .toggleable(
                        value = settings.reduceMotion,
                        role = Role.Switch,
                        onValueChange = onReduceMotionChange,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_reduced_motion),
                        style = KuviType.subtitle,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_reduced_motion_desc),
                        style = KuviType.secondary,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = settings.reduceMotion,
                    onCheckedChange = null,
                )
            }
        }
    }
}

@Composable
private fun LanguageCard(
    selected: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
) {
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        fill = colors.cardGlass,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Column {
            AppLanguage.entries.forEachIndexed { index, language ->
                LanguageRow(
                    language = language,
                    selected = selected == language,
                    onClick = { onLanguageChange(language) },
                )
                if (index < AppLanguage.entries.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 48.dp, end = 8.dp)
                            .height(1.dp)
                            .background(scheme.outlineVariant.copy(alpha = 0.5f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val title = when (language) {
        AppLanguage.System -> stringResource(R.string.language_system)
        AppLanguage.English -> stringResource(R.string.language_english_native)
        AppLanguage.Russian -> stringResource(R.string.language_russian_native)
        AppLanguage.Ukrainian -> stringResource(R.string.language_ukrainian_native)
    }
    val description = if (language == AppLanguage.System) {
        stringResource(R.string.language_system_desc)
    } else {
        null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Language,
            contentDescription = null,
            tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KuviType.body,
                color = scheme.onSurface,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = KuviType.secondary,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) scheme.primary else scheme.outline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                )
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    )
}
