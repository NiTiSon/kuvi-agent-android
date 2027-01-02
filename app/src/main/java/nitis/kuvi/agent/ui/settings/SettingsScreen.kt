package nitis.kuvi.agent.ui.settings

import android.Manifest
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nitis.kuvi.agent.R
import nitis.kuvi.agent.assist.AssistantAccess
import nitis.kuvi.agent.data.*
import nitis.kuvi.agent.ui.components.*
import nitis.kuvi.agent.ui.theme.KuviType
import nitis.kuvi.agent.ui.theme.LocalKuviColors
import nitis.kuvi.agent.wakeword.WakeWordRuntime
import nitis.kuvi.agent.wakeword.WakeWordService
import nitis.kuvi.agent.wakeword.WakeWordStatus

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

        item(key = "assistant") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = stringResource(R.string.settings_assistant_section))
                AssistantCard()
                WakeWordCard()
            }
        }
    }
}

@Composable
private fun WakeWordCard() {
    val context = LocalContext.current
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    val status by WakeWordRuntime.status.collectAsStateWithLifecycle()
    val isActive = status == WakeWordStatus.Listening || status == WakeWordStatus.Starting

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val audioGranted = results[Manifest.permission.RECORD_AUDIO]
            ?: (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED)
        if (audioGranted) {
            WakeWordService.start(context)
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        fill = colors.cardGlass,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_wake_word),
                        style = KuviType.subtitle,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_wake_word_desc),
                        style = KuviType.secondary,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = isActive,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            val audioGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (audioGranted) {
                                WakeWordService.start(context)
                            } else {
                                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            }
                        } else {
                            WakeWordService.stop(context)
                        }
                    },
                )
            }
            Text(
                text = stringResource(
                    when (status) {
                        WakeWordStatus.Stopped -> R.string.settings_wake_word_status_off
                        WakeWordStatus.Starting -> R.string.settings_wake_word_status_starting
                        WakeWordStatus.Listening -> R.string.settings_wake_word_status_listening
                        WakeWordStatus.Error -> R.string.settings_wake_word_status_error
                    },
                ),
                style = KuviType.secondary,
                color = if (status == WakeWordStatus.Error) scheme.error else scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AssistantCard() {
    val context = LocalContext.current
    val colors = LocalKuviColors.current
    val scheme = MaterialTheme.colorScheme
    val lifecycleOwner = LocalLifecycleOwner.current
    var isDefaultAssistant by remember { mutableStateOf(AssistantAccess.isDefaultAssistant(context)) }
    var canDrawOverlays by remember { mutableStateOf(AssistantAccess.canDrawOverlays(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultAssistant = AssistantAccess.isDefaultAssistant(context)
                canDrawOverlays = AssistantAccess.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        fill = colors.cardGlass,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.settings_default_assistant),
                style = KuviType.subtitle,
                color = scheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_default_assistant_desc),
                style = KuviType.secondary,
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    if (isDefaultAssistant) {
                        R.string.settings_default_assistant_selected
                    } else {
                        R.string.settings_default_assistant_not_selected
                    },
                ),
                style = KuviType.secondary,
                color = if (isDefaultAssistant) scheme.primary else scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Button(onClick = { openAssistantSettings(context) }) {
                Text(stringResource(R.string.settings_open_assistant_settings))
            }

            SettingsDivider()

            Text(
                text = stringResource(R.string.settings_overlay_permission),
                style = KuviType.subtitle,
                color = scheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_overlay_permission_desc),
                style = KuviType.secondary,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            if (canDrawOverlays) {
                Text(
                    text = stringResource(R.string.settings_overlay_permission_granted),
                    style = KuviType.secondary,
                    color = scheme.primary,
                )
            } else {
                Button(onClick = { openOverlayPermissionSettings(context) }) {
                    Text(stringResource(R.string.settings_overlay_permission_grant))
                }
            }
        }
    }
}

private fun openOverlayPermissionSettings(context: Context) {
    try {
        context.startActivity(AssistantAccess.overlayPermissionIntent(context))
        return
    } catch (_: ActivityNotFoundException) {
        // Fall through to the app details screen.
    }

    try {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ),
        )
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

private fun openAssistantSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager?.isRoleAvailable(RoleManager.ROLE_ASSISTANT) == true) {
            try {
                context.startActivity(
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT),
                )
                return
            } catch (_: ActivityNotFoundException) {
                // Fall through to the system voice input settings.
            }
        }
    }

    try {
        context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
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
