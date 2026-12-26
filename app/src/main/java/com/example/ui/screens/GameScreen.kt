package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.game.rendering.GameSurfaceView
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyAbyss
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onExitToHome: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var surfaceViewRef by remember { mutableStateOf<GameSurfaceView?>(null) }
    var showDevGrowthTools by remember { mutableStateOf(false) }

    val stats = uiState.matchStats
    val animatedWeight by animateIntAsState(
        targetValue = stats.currentWeight.toInt(),
        animationSpec = tween(durationMillis = 160),
        label = "hud_weight_anim",
    )
    val animatedCash by animateIntAsState(
        targetValue = stats.totalCashCollected.toInt(),
        animationSpec = tween(durationMillis = 160),
        label = "hud_cash_anim",
    )

    BackHandler {
        if (stats.isMatchOver) {
            onExitToHome()
        } else {
            val nextPaused = !uiState.isPaused
            viewModel.setPaused(nextPaused)
            surfaceViewRef?.setPaused(nextPaused)
        }
    }

    DisposableEffect(lifecycleOwner, surfaceViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (!uiState.matchStats.isMatchOver) {
                        viewModel.setPaused(true)
                        surfaceViewRef?.onPauseSimulation()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!uiState.isPaused && !uiState.matchStats.isMatchOver) {
                        surfaceViewRef?.onResumeSimulation()
                    }
                }
                Lifecycle.Event.ON_DESTROY -> surfaceViewRef?.onDestroySurface()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            surfaceViewRef?.onPauseSimulation()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen touch-sensitive SurfaceView (handles 1-finger steering + 2-finger boost)
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_surface_view"),
            factory = { context ->
                GameSurfaceView(context).also { view ->
                    view.setSkinResolver(viewModel::resolveSkin)
                    view.setOnMatchStatisticsUpdatedListener { updated ->
                        viewModel.onMatchStatisticsUpdated(updated)
                    }
                    view.updateVisualState(
                        config = uiState.config,
                        arenaTheme = uiState.arenaTheme,
                        playerSkin = uiState.playerSkin,
                        sfxEnabled = uiState.sfxEnabled,
                    )
                    view.setPaused(uiState.isPaused)
                    surfaceViewRef = view
                }
            },
            update = { view ->
                surfaceViewRef = view
                view.setSkinResolver(viewModel::resolveSkin)
                view.updateVisualState(
                    config = uiState.config,
                    arenaTheme = uiState.arenaTheme,
                    playerSkin = uiState.playerSkin,
                    sfxEnabled = uiState.sfxEnabled,
                )
                view.setPaused(uiState.isPaused)
            },
            onRelease = { view ->
                view.releaseResources()
                if (surfaceViewRef === view) {
                    surfaceViewRef = null
                }
            },
        )

        // Open Landscape HUD inside safe drawing insets (zero touch obstruction in lower screen)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            // Top-Left: Pause button + compact weight / cash / eliminations badge
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = {
                        if (!stats.isMatchOver) {
                            viewModel.setPaused(true)
                            surfaceViewRef?.setPaused(true)
                        }
                    },
                    modifier = Modifier.testTag("pause_button"),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = NavySurface.copy(alpha = 0.86f),
                        contentColor = GoldHighlight,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.game_pause_button),
                        modifier = Modifier.size(22.dp),
                    )
                }

                Surface(
                    modifier = Modifier.testTag("hud_weight_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = NavySurface.copy(alpha = 0.76f),
                    border = BorderStroke(
                        1.dp,
                        if (stats.isBoostActive) GoldHighlight.copy(alpha = 0.85f) else NavyBorder.copy(alpha = 0.8f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.game_hud_weight_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryLight,
                            )
                            Text(
                                text = animatedWeight.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldHighlight,
                                modifier = Modifier.testTag("hud_weight_value"),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.game_hud_cash_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryLight,
                            )
                            Text(
                                text = "$$animatedCash",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldBright,
                                modifier = Modifier.testTag("hud_cash_value"),
                            )
                        }
                        if (stats.npcsEliminated > 0) {
                            Column {
                                Text(
                                    text = stringResource(R.string.game_hud_kos_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryLight,
                                )
                                Text(
                                    text = stats.npcsEliminated.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CoralDanger,
                                    modifier = Modifier.testTag("hud_kills_value"),
                                )
                            }
                        }
                        if (stats.isBoostActive) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = stringResource(R.string.game_hud_boosting_cd),
                                tint = GoldHighlight,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Top-Right: Compact Live Leaderboard (sorted descending by live weight, player highlighted)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .widthIn(min = 178.dp, max = 224.dp)
                    .testTag("leaderboard_card"),
                shape = RoundedCornerShape(14.dp),
                color = NavySurface.copy(alpha = 0.76f),
                border = BorderStroke(1.dp, GoldHighlight.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Leaderboard,
                            contentDescription = null,
                            tint = GoldHighlight,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.game_leaderboard_preview_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldHighlight,
                        )
                    }
                    stats.leaderboard.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (entry.isPlayer) {
                                        EmeraldPrimary.copy(alpha = 0.22f)
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                )
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                .testTag(
                                    if (entry.isPlayer) "leaderboard_player_row"
                                    else "leaderboard_npc_row_${entry.ownerId}",
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "#${entry.rank} ${entry.name}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (entry.isPlayer) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (entry.isPlayer) EmeraldBright else TextPrimaryLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = entry.weight.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (entry.isPlayer) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                color = if (entry.isPlayer) GoldHighlight else SkyBluePrimary,
                            )
                        }
                    }
                }
            }

            // First-time dismissible tutorial banner at top center (does not block playfield touches)
            AnimatedVisibility(
                visible = !uiState.controlsTutorialDismissed && !stats.isMatchOver && !uiState.isPaused,
                enter = fadeIn(animationSpec = tween(220)),
                exit = fadeOut(animationSpec = tween(180)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
            ) {
                Surface(
                    modifier = Modifier.testTag("controls_tutorial_banner"),
                    shape = RoundedCornerShape(50),
                    color = NavyElevated.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, GoldHighlight.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.game_controls_tutorial_text),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimaryLight,
                        )
                        IconButton(
                            onClick = { viewModel.dismissControlsTutorial() },
                            modifier = Modifier.testTag("dismiss_tutorial_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = GoldHighlight,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // Pause Overlay (when alive and paused)
    if (uiState.isPaused && !stats.isMatchOver) {
        Dialog(
            onDismissRequest = {
                viewModel.setPaused(false)
                surfaceViewRef?.setPaused(false)
            },
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("pause_overlay"),
                shape = MaterialTheme.shapes.extraLarge,
                color = NavyElevated,
                border = BorderStroke(1.5.dp, NavyBorder),
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.game_pause_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldHighlight,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.game_pause_session_summary,
                            stats.currentWeight,
                            stats.totalCashCollected,
                            stats.collectedObjectCount,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryLight,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            viewModel.setPaused(false)
                            surfaceViewRef?.setPaused(false)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("resume_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = NavyAbyss,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.game_resume_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.setDeveloperGrowthFactor(0f)
                                viewModel.resetMatchStats()
                                viewModel.setPaused(false)
                                surfaceViewRef?.restartMatch()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("restart_button"),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, SkyBluePrimary.copy(alpha = 0.6f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = SkyBluePrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.game_restart_button),
                                style = MaterialTheme.typography.labelLarge,
                                color = SkyBluePrimary,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.setPaused(false)
                                onExitToHome()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exit_home_button"),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, NavyBorder),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.game_exit_home_button),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    if (BuildConfig.DEBUG) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { showDevGrowthTools = !showDevGrowthTools },
                            modifier = Modifier.testTag("dev_growth_toggle_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.game_dev_tools_toggle),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedLight,
                            )
                        }

                        if (showDevGrowthTools) {
                            val presets = listOf(
                                "Small" to 0f,
                                "Medium" to 0.5f,
                                "Large" to 1.0f,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                presets.forEach { (label, factor) ->
                                    val selected = kotlin.math.abs(uiState.developerGrowthFactor - factor) < 0.05f
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            viewModel.setDeveloperGrowthFactor(factor)
                                            surfaceViewRef?.setDeveloperGrowthFactor(factor)
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dev_growth_${label.lowercase()}_chip"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldPrimary,
                                            selectedLabelColor = NavyAbyss,
                                            containerColor = NavySurface,
                                            labelColor = TextSecondaryLight,
                                        ),
                                    )
                                }
                            }
                            Text(
                                text = "Target Zoom: ${"%.2fx".format(uiState.simulatedZoomPreview)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldHighlight,
                            )
                        }
                    }
                }
            }
        }
    }

    // Match End / Game Over Screen
    if (stats.isMatchOver) {
        Dialog(onDismissRequest = { /* Require explicit Restart or Return Home */ }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("game_over_screen"),
                shape = MaterialTheme.shapes.extraLarge,
                color = NavyElevated,
                border = BorderStroke(2.dp, GoldHighlight.copy(alpha = 0.7f)),
                tonalElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = GoldHighlight,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = stringResource(R.string.game_over_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CoralDanger,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.game_over_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryLight,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Two-row compact landscape stats grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GameOverStatTile(
                            label = stringResource(R.string.game_over_weight_label),
                            value = stats.currentWeight.toString(),
                            valueColor = GoldHighlight,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gameover_weight"),
                        )
                        GameOverStatTile(
                            label = stringResource(R.string.game_over_cash_label),
                            value = "$${stats.totalCashCollected}",
                            valueColor = EmeraldBright,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gameover_cash"),
                        )
                        GameOverStatTile(
                            label = stringResource(R.string.game_over_pickups_label),
                            value = stats.collectedObjectCount.toString(),
                            valueColor = SkyBluePrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gameover_pickups"),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GameOverStatTile(
                            label = stringResource(R.string.game_over_time_label),
                            value = formatSurvivalDuration(stats.timeSurvivedSeconds),
                            valueColor = TextPrimaryLight,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gameover_time"),
                        )
                        GameOverStatTile(
                            label = stringResource(R.string.game_over_eliminations_label),
                            value = stats.npcsEliminated.toString(),
                            valueColor = CoralDanger,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gameover_eliminations"),
                        )
                        GameOverStatTile(
                            label = stringResource(R.string.game_over_rank_label),
                            value = "#${stats.currentRank}/${stats.totalContenders}",
                            valueColor = GoldPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gameover_rank"),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                viewModel.setDeveloperGrowthFactor(0f)
                                viewModel.resetMatchStats()
                                viewModel.setPaused(false)
                                surfaceViewRef?.restartMatch()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("gameover_restart_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = NavyAbyss,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.game_restart_button),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.setPaused(false)
                                onExitToHome()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("gameover_home_button"),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, GoldHighlight.copy(alpha = 0.55f)),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = GoldHighlight,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.game_exit_home_button),
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldHighlight,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameOverStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryLight,
                maxLines = 1,
            )
        }
    }
}

private fun formatSurvivalDuration(totalSeconds: Float): String {
    val secs = totalSeconds.toInt().coerceAtLeast(0)
    val mins = secs / 60
    val rem = secs % 60
    return "%d:%02d".format(mins, rem)
}
