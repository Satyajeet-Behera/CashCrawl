package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.CashCrawlLogo
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.MoneyPatternBackground
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.WormIllustration
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyAbyss
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SkyBluePrimary

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onPlayClick: () -> Unit,
    onWardrobeClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth >= maxHeight
        val isCompactHeight = maxHeight < 420.dp

        MoneyPatternBackground()

        if (isLandscape) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = if (isCompactHeight) 10.dp else 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top Player Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 900.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerAvatarBadge(
                        playerName = uiState.playerName,
                        subtitle = stringResource(R.string.home_player_title),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    CoinBalancePill(coins = uiState.goldCoins)
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 14.dp))

                // Horizontal Two-Pane Arcade Menu
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 900.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left Pane: Hero Worm Character Showcase
                    Surface(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = NavySurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, NavyBorder),
                        tonalElevation = 6.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            WormIllustration(
                                skin = uiState.equippedSkin,
                                size = if (isCompactHeight) 150.dp else 196.dp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NavyElevated,
                                border = BorderStroke(
                                    1.dp,
                                    uiState.equippedSkin.primaryColor.copy(alpha = 0.6f),
                                ),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.home_equipped_skin_prefix)} ${uiState.equippedSkin.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldHighlight,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    // Right Pane: Brand Logo + Action Controls
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CashCrawlLogo()

                        Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 20.dp))

                        PlayActionButton(
                            height = if (isCompactHeight) 58.dp else 66.dp,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPlayClick()
                            },
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        SecondaryActionsRow(
                            height = if (isCompactHeight) 48.dp else 54.dp,
                            onWardrobeClick = onWardrobeClick,
                            onSettingsClick = onSettingsClick,
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "v1.0 • Native SurfaceView & DataStore Ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBright.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        } else {
            // Portrait fallback layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerAvatarBadge(
                            playerName = uiState.playerName,
                            subtitle = stringResource(R.string.home_player_title),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.weight(0.01f))
                        CoinBalancePill(coins = uiState.goldCoins)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    CashCrawlLogo()
                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = NavySurface.copy(alpha = 0.86f),
                        border = BorderStroke(1.5.dp, NavyBorder),
                        tonalElevation = 6.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WormIllustration(
                                skin = uiState.equippedSkin,
                                size = 164.dp,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NavyElevated,
                                border = BorderStroke(
                                    1.dp,
                                    uiState.equippedSkin.primaryColor.copy(alpha = 0.6f),
                                ),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.home_equipped_skin_prefix)} ${uiState.equippedSkin.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldHighlight,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    PlayActionButton(
                        height = 64.dp,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPlayClick()
                        },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SecondaryActionsRow(
                        height = 54.dp,
                        onWardrobeClick = onWardrobeClick,
                        onSettingsClick = onSettingsClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayActionButton(
    height: Dp,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .testTag("play_button"),
        shape = MaterialTheme.shapes.large,
        colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldPrimary,
            contentColor = NavyAbyss,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 8.dp,
            pressedElevation = 2.dp,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = stringResource(R.string.home_play_button),
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                color = NavyAbyss,
            )
            Text(
                text = stringResource(R.string.home_play_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = NavyAbyss.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun SecondaryActionsRow(
    height: Dp,
    onWardrobeClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onWardrobeClick,
            modifier = Modifier
                .weight(1f)
                .height(height)
                .testTag("wardrobe_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = GoldPrimary,
                contentColor = NavyAbyss,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Checkroom,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.home_wardrobe_button),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Button(
            onClick = onSettingsClick,
            modifier = Modifier
                .weight(1f)
                .height(height)
                .testTag("settings_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = NavyElevated,
                contentColor = SkyBluePrimary,
            ),
            border = BorderStroke(1.5.dp, SkyBluePrimary.copy(alpha = 0.55f)),
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.home_settings_button),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
