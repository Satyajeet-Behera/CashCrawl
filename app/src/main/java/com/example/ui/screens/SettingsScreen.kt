package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.GraphicsQuality
import com.example.ui.components.MoneyPatternBackground
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.NavyAbyss
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.TextSecondaryLight

private enum class SettingsDialogType {
    NONE,
    PRIVACY_POLICY,
    ABOUT,
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
) {
    val prefs by viewModel.preferencesState.collectAsStateWithLifecycle()
    var activeDialog by remember { mutableStateOf(SettingsDialogType.NONE) }

    Box(modifier = Modifier.fillMaxSize()) {
        MoneyPatternBackground(showBannerArt = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 740.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("settings_back_button"),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = NavySurface,
                            contentColor = SkyBluePrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_button),
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldHighlight,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Audio & Feedback Section
                SectionHeader(text = stringResource(R.string.settings_audio_section))
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = NavySurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, NavyBorder),
                ) {
                    Column {
                        SettingsToggleRow(
                            icon = Icons.Rounded.MusicNote,
                            title = stringResource(R.string.settings_music_title),
                            description = stringResource(R.string.settings_music_desc),
                            checked = prefs.musicEnabled,
                            onCheckedChange = viewModel::setMusicEnabled,
                            testTag = "music_switch",
                        )
                        HorizontalDivider(color = NavyBorder.copy(alpha = 0.55f))
                        SettingsToggleRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = stringResource(R.string.settings_sfx_title),
                            description = stringResource(R.string.settings_sfx_desc),
                            checked = prefs.sfxEnabled,
                            onCheckedChange = viewModel::setSfxEnabled,
                            testTag = "sfx_switch",
                        )
                        HorizontalDivider(color = NavyBorder.copy(alpha = 0.55f))
                        SettingsToggleRow(
                            icon = Icons.Rounded.Vibration,
                            title = stringResource(R.string.settings_haptics_title),
                            description = stringResource(R.string.settings_haptics_desc),
                            checked = prefs.hapticsEnabled,
                            onCheckedChange = viewModel::setHapticsEnabled,
                            testTag = "haptics_switch",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Graphics & Performance Section
                SectionHeader(text = stringResource(R.string.settings_graphics_section))
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = NavySurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, NavyBorder),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = SkyBluePrimary,
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_graphics_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.settings_graphics_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondaryLight,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GraphicsQuality.entries.forEach { quality ->
                                val selected = prefs.graphicsQuality == quality
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setGraphicsQuality(quality) },
                                    label = {
                                        Text(
                                            text = quality.label,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quality_${quality.name.lowercase()}_chip"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary,
                                        selectedLabelColor = NavyAbyss,
                                        containerColor = NavyElevated,
                                        labelColor = TextSecondaryLight,
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Legal & Info Section
                SectionHeader(text = stringResource(R.string.settings_info_section))
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = NavySurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, NavyBorder),
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.Policy,
                            title = stringResource(R.string.settings_privacy_title),
                            description = stringResource(R.string.settings_privacy_desc),
                            onClick = { activeDialog = SettingsDialogType.PRIVACY_POLICY },
                            testTag = "privacy_policy_item",
                        )
                        HorizontalDivider(color = NavyBorder.copy(alpha = 0.55f))
                        SettingsActionRow(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.settings_about_title),
                            description = stringResource(R.string.settings_about_desc),
                            onClick = { activeDialog = SettingsDialogType.ABOUT },
                            testTag = "about_item",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onBackClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("settings_return_home_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyElevated,
                        contentColor = GoldHighlight,
                    ),
                    border = BorderStroke(1.dp, GoldHighlight.copy(alpha = 0.5f)),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_back_home),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    when (activeDialog) {
        SettingsDialogType.NONE -> Unit
        SettingsDialogType.PRIVACY_POLICY -> {
            AlertDialog(
                onDismissRequest = { activeDialog = SettingsDialogType.NONE },
                containerColor = NavyElevated,
                title = {
                    Text(
                        text = stringResource(R.string.settings_privacy_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldHighlight,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.settings_privacy_dialog_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryLight,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { activeDialog = SettingsDialogType.NONE },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = NavyAbyss,
                        ),
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                },
            )
        }
        SettingsDialogType.ABOUT -> {
            AlertDialog(
                onDismissRequest = { activeDialog = SettingsDialogType.NONE },
                containerColor = NavyElevated,
                title = {
                    Text(
                        text = stringResource(R.string.settings_about_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldHighlight,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.settings_about_dialog_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryLight,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { activeDialog = SettingsDialogType.NONE },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = NavyAbyss,
                        ),
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                },
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = EmeraldBright,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GoldHighlight,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryLight,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = NavyAbyss,
                checkedTrackColor = EmeraldPrimary,
                uncheckedThumbColor = TextSecondaryLight,
                uncheckedTrackColor = NavyElevated,
            ),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SkyBluePrimary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryLight,
            )
        }
    }
}
