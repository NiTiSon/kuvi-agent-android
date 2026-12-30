package nitis.kuvi.agent.data

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import nitis.kuvi.agent.R

enum class Accent {
    Orange,
    Red
}

enum class ThemeMode {
    System,
    Light,
    Dark
}

@Composable
fun Accent.label(): String = stringResource(
    when (this) {
        Accent.Orange -> R.string.accent_orange
        Accent.Red -> R.string.accent_red
    },
)

@Composable
fun ThemeMode.label(): String = stringResource(
    when (this) {
        ThemeMode.System -> R.string.mode_system
        ThemeMode.Light -> R.string.mode_light
        ThemeMode.Dark -> R.string.mode_dark
    },
)