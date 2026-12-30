package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ControlMode
import com.example.data.FpsTarget
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.SwipeSensitivity
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.HudPillBackground
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroOrange
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PowerCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateSurface

@Composable
fun SettingsOverlay(
    settings: GameSettings,
    onToggleMusic: () -> Unit,
    onMusicVolume: (Float) -> Unit,
    onToggleSfx: () -> Unit,
    onSfxVolume: (Float) -> Unit,
    onToggleHaptics: () -> Unit,
    onGraphicsQuality: (GraphicsQuality) -> Unit,
    onFpsTarget: (FpsTarget) -> Unit,
    onSwipeSensitivity: (SwipeSensitivity) -> Unit,
    onControlMode: (ControlMode) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateInk.copy(alpha = 0.90f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .background(HudPillBackground, CircleShape)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = CrispWhite
                    )
                }

                Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = CrispWhite)
                Spacer(Modifier.widthIn(min = 48.dp))
            }

            // === AUDIO SECTION ===
            SettingsSectionCard(title = "AUDIO") {
                ToggleRow(
                    icon = Icons.Rounded.MusicNote,
                    label = "Music",
                    checked = settings.musicEnabled,
                    tag = "toggle_music",
                    onCheckedChange = { onToggleMusic() }
                )
                VolumeSliderRow(
                    label = "Music Volume",
                    value = settings.musicVolume,
                    enabled = settings.musicEnabled,
                    accent = PowerCyan,
                    onValueChange = onMusicVolume
                )

                ToggleRow(
                    icon = Icons.Rounded.VolumeUp,
                    label = "Sound Effects",
                    checked = settings.sfxEnabled,
                    tag = "toggle_sfx",
                    onCheckedChange = { onToggleSfx() }
                )
                VolumeSliderRow(
                    label = "SFX Volume",
                    value = settings.sfxVolume,
                    enabled = settings.sfxEnabled,
                    accent = CoinGold,
                    onValueChange = onSfxVolume
                )

                ToggleRow(
                    icon = Icons.Rounded.Vibration,
                    label = "Haptic Feedback",
                    checked = settings.hapticsEnabled,
                    tag = "toggle_haptics",
                    onCheckedChange = { onToggleHaptics() }
                )
            }

            // === GRAPHICS & FPS SECTION ===
            SettingsSectionCard(title = "GRAPHICS & PERFORMANCE") {
                ChipGroupRow(
                    icon = Icons.Rounded.GraphicEq,
                    label = "Graphics Quality",
                    options = GraphicsQuality.values().toList(),
                    selected = settings.graphicsQuality,
                    optionLabel = { it.label },
                    onSelect = onGraphicsQuality
                )

                ChipGroupRow(
                    icon = Icons.Rounded.Speed,
                    label = "Frame Rate Target",
                    options = FpsTarget.values().toList(),
                    selected = settings.fpsTarget,
                    optionLabel = { it.label },
                    onSelect = onFpsTarget
                )
            }

            // === CONTROLS SECTION ===
            SettingsSectionCard(title = "CONTROLS") {
                ChipGroupRow(
                    icon = Icons.Rounded.TouchApp,
                    label = "Swipe Sensitivity",
                    options = SwipeSensitivity.values().toList(),
                    selected = settings.swipeSensitivity,
                    optionLabel = { it.label },
                    onSelect = onSwipeSensitivity
                )

                ChipGroupRow(
                    icon = Icons.Rounded.TouchApp,
                    label = "Control Scheme",
                    options = ControlMode.values().toList(),
                    selected = settings.controlMode,
                    optionLabel = { it.label },
                    onSelect = onControlMode
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MetroOrange)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = label, tint = PowerCyan)
            Text(label, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CrispWhite,
                checkedTrackColor = MetroEmerald
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    enabled: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MutedSilver)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            )
        )
    }
}

@Composable
private fun <T> ChipGroupRow(
    icon: ImageVector,
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = CoinGold)
            Text(label, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    label = {
                        Text(
                            text = optionLabel(option),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PowerCyan,
                        selectedLabelColor = SlateInk
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
            }
        }
    }
}
