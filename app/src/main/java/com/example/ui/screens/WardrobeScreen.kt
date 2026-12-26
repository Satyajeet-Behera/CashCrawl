package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.customization.ArenaThemeCatalogItem
import com.example.customization.ArenaThemeDefinition
import com.example.customization.SkinCatalogItem
import com.example.customization.SkinDefinition
import com.example.customization.SkinUnlockMethod
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.MoneyPatternBackground
import com.example.ui.components.WormIllustration
import com.example.ui.theme.BerryViolet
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
import com.example.ui.theme.TextSecondaryLight

@Composable
fun WardrobeScreen(
    viewModel: WardrobeViewModel,
    onBackClick: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth >= maxHeight
        val isCompactHeight = maxHeight < 420.dp

        MoneyPatternBackground(showBannerArt = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
            ) {
                // Header with Section Switcher + Coin Balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("wardrobe_back_button"),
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
                        Column {
                            Text(
                                text = stringResource(R.string.wardrobe_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = GoldHighlight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.wardrobe_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Category Switcher: Worm Skins vs Arena Backgrounds
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionTabChip(
                            label = stringResource(R.string.wardrobe_tab_skins),
                            selected = uiState.activeSection == WardrobeSection.WORM_SKINS,
                            icon = Icons.Rounded.Pets,
                            onClick = { viewModel.selectSection(WardrobeSection.WORM_SKINS) },
                            testTag = "wardrobe_tab_skins",
                        )
                        SectionTabChip(
                            label = stringResource(R.string.wardrobe_tab_arenas),
                            selected = uiState.activeSection == WardrobeSection.ARENA_BACKGROUNDS,
                            icon = Icons.Rounded.Palette,
                            onClick = { viewModel.selectSection(WardrobeSection.ARENA_BACKGROUNDS) },
                            testTag = "wardrobe_tab_arenas",
                        )
                        CoinBalancePill(coins = uiState.goldCoins)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (uiState.activeSection) {
                    WardrobeSection.WORM_SKINS -> {
                        WormSkinsSectionContent(
                            uiState = uiState,
                            isLandscape = isLandscape,
                            isCompactHeight = isCompactHeight,
                            onInspectSkin = viewModel::inspectSkin,
                            onSelectFilter = viewModel::selectFilter,
                            onPrimarySkinAction = viewModel::onPrimarySkinAction,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                    WardrobeSection.ARENA_BACKGROUNDS -> {
                        ArenaBackgroundsSectionContent(
                            uiState = uiState,
                            isLandscape = isLandscape,
                            onSelectAndApplyTheme = viewModel::selectAndApplyArenaTheme,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    when (val dialog = uiState.dialogState) {
        WardrobeDialogState.None -> Unit
        WardrobeDialogState.PremiumComingSoon -> {
            AlertDialog(
                onDismissRequest = viewModel::dismissDialog,
                containerColor = NavyElevated,
                title = {
                    Text(
                        text = stringResource(R.string.wardrobe_premium_dialog_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldHighlight,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.wardrobe_premium_dialog_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryLight,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::dismissDialog,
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
        is WardrobeDialogState.InsufficientCoins -> {
            AlertDialog(
                onDismissRequest = viewModel::dismissDialog,
                containerColor = NavyElevated,
                title = {
                    Text(
                        text = stringResource(R.string.wardrobe_insufficient_coins_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldHighlight,
                    )
                },
                text = {
                    Text(
                        text = stringResource(
                            R.string.wardrobe_insufficient_coins_body,
                            dialog.skinName,
                            dialog.coinCost,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryLight,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::dismissDialog,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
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
private fun SectionTabChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        },
        modifier = Modifier.testTag(testTag),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = GoldPrimary,
            selectedLabelColor = NavyAbyss,
            selectedLeadingIconColor = NavyAbyss,
            containerColor = NavySurface,
            labelColor = TextSecondaryLight,
            iconColor = SkyBluePrimary,
        ),
    )
}

@Composable
private fun WormSkinsSectionContent(
    uiState: WardrobeUiState,
    isLandscape: Boolean,
    isCompactHeight: Boolean,
    onInspectSkin: (String) -> Unit,
    onSelectFilter: (WardrobeFilter) -> Unit,
    onPrimarySkinAction: (SkinCatalogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inspectedItem = uiState.inspectedItem
    val placeholderSlots = (7..10).toList()

    if (isLandscape) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight(),
                shape = MaterialTheme.shapes.large,
                color = NavySurface.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.5.dp,
                    uiState.inspectedSkin.primaryColor.copy(alpha = 0.7f),
                ),
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    WormIllustration(
                        skin = uiState.inspectedSkin,
                        size = if (isCompactHeight) 108.dp else 136.dp,
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = uiState.inspectedSkin.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldHighlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.inspectedSkin.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.wardrobe_cosmetic_notice),
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyBluePrimary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (inspectedItem != null) {
                        SkinActionButton(
                            item = inspectedItem,
                            onClick = { onPrimarySkinAction(inspectedItem) },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight(),
            ) {
                FilterRow(
                    selectedFilter = uiState.selectedFilter,
                    onSelectFilter = onSelectFilter,
                )
                Spacer(modifier = Modifier.height(8.dp))
                SkinCatalogGrid(
                    filteredItems = uiState.filteredItems,
                    inspectedSkinId = uiState.inspectedSkin.id,
                    showRoadmap = uiState.selectedFilter == WardrobeFilter.ALL,
                    placeholderSlots = placeholderSlots,
                    columns = 2,
                    onInspectSkin = onInspectSkin,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }
    } else {
        Column(modifier = modifier) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = NavySurface.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.5.dp,
                    uiState.inspectedSkin.primaryColor.copy(alpha = 0.7f),
                ),
                tonalElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    WormIllustration(
                        skin = uiState.inspectedSkin,
                        size = 112.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.inspectedSkin.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldHighlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = uiState.inspectedSkin.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.wardrobe_cosmetic_notice),
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyBluePrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (inspectedItem != null) {
                            SkinActionButton(
                                item = inspectedItem,
                                onClick = { onPrimarySkinAction(inspectedItem) },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            FilterRow(
                selectedFilter = uiState.selectedFilter,
                onSelectFilter = onSelectFilter,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SkinCatalogGrid(
                filteredItems = uiState.filteredItems,
                inspectedSkinId = uiState.inspectedSkin.id,
                showRoadmap = uiState.selectedFilter == WardrobeFilter.ALL,
                placeholderSlots = placeholderSlots,
                columns = 2,
                onInspectSkin = onInspectSkin,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ArenaBackgroundsSectionContent(
    uiState: WardrobeUiState,
    isLandscape: Boolean,
    onSelectAndApplyTheme: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inspectedTheme = uiState.inspectedArenaTheme
    val isApplied = uiState.inspectedArenaItem?.isSelected == true

    if (isLandscape) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Left Pane: Live Arena Theme Preview with Worm Contrast Verification
            ArenaPreviewCard(
                theme = inspectedTheme,
                skin = uiState.inspectedSkin,
                isApplied = isApplied,
                onApplyClick = { onSelectAndApplyTheme(inspectedTheme.id) },
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxHeight(),
            )

            // Right Pane: Grid of 8 Arena Themes
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight()
                    .testTag("wardrobe_arena_grid"),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = uiState.arenaThemeItems,
                    key = { it.theme.id },
                ) { item ->
                    ArenaThemeGridCard(
                        item = item,
                        onClick = { onSelectAndApplyTheme(item.theme.id) },
                    )
                }
            }
        }
    } else {
        Column(modifier = modifier) {
            ArenaPreviewCard(
                theme = inspectedTheme,
                skin = uiState.inspectedSkin,
                isApplied = isApplied,
                onApplyClick = { onSelectAndApplyTheme(inspectedTheme.id) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("wardrobe_arena_grid"),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = uiState.arenaThemeItems,
                    key = { it.theme.id },
                ) { item ->
                    ArenaThemeGridCard(
                        item = item,
                        onClick = { onSelectAndApplyTheme(item.theme.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaPreviewCard(
    theme: ArenaThemeDefinition,
    skin: SkinDefinition,
    isApplied: Boolean,
    onApplyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.testTag("arena_preview_card"),
        shape = MaterialTheme.shapes.large,
        color = NavySurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, Color(theme.accentRingPrimaryArgb).copy(alpha = 0.75f)),
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Live miniature arena canvas + worm contrast check
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center,
            ) {
                ArenaSwatchCanvas(
                    theme = theme,
                    modifier = Modifier.fillMaxSize(),
                )
                WormIllustration(
                    skin = skin,
                    animateIdle = false,
                    size = 92.dp,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = theme.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldHighlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = theme.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryLight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.wardrobe_arena_free_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onApplyClick,
                enabled = !isApplied,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("arena_apply_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = NavyAbyss,
                    disabledContainerColor = NavyElevated,
                    disabledContentColor = EmeraldBright,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isApplied) {
                        stringResource(R.string.wardrobe_arena_applied)
                    } else {
                        stringResource(R.string.wardrobe_arena_apply)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun ArenaSwatchCanvas(
    theme: ArenaThemeDefinition,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(theme.backgroundTopArgb),
                    Color(theme.backgroundBottomArgb),
                ),
            ),
        )

        val step = 28.dp.toPx()
        val gridColor = Color(theme.gridMajorColorArgb).copy(alpha = theme.gridOpacity)
        var x = step
        while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
            x += step
        }
        var y = step
        while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            y += step
        }

        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = Color(theme.accentRingSecondaryArgb).copy(alpha = 0.55f),
            radius = size.minDimension * 0.42f,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = Color(theme.accentRingPrimaryArgb).copy(alpha = 0.78f),
            radius = size.minDimension * 0.28f,
            center = center,
            style = Stroke(width = 2.5.dp.toPx()),
        )
        drawRect(
            color = Color(theme.boundaryColorArgb).copy(alpha = 0.85f),
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

@Composable
private fun ArenaThemeGridCard(
    item: ArenaThemeCatalogItem,
    onClick: () -> Unit,
) {
    val theme = item.theme
    val borderColor = if (item.isSelected) EmeraldBright else NavyBorder

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("arena_card_${theme.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = NavySurface.copy(alpha = 0.92f),
        border = BorderStroke(if (item.isSelected) 2.dp else 1.dp, borderColor),
        tonalElevation = if (item.isSelected) 6.dp else 2.dp,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(MaterialTheme.shapes.small),
            ) {
                ArenaSwatchCanvas(
                    theme = theme,
                    modifier = Modifier.fillMaxSize(),
                )
                if (item.isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.wardrobe_arena_applied),
                        tint = EmeraldBright,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = theme.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (item.isSelected) GoldHighlight else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (item.isSelected) stringResource(R.string.wardrobe_arena_applied) else "Free",
                style = MaterialTheme.typography.labelSmall,
                color = if (item.isSelected) EmeraldBright else SkyBluePrimary,
            )
        }
    }
}

@Composable
private fun FilterRow(
    selectedFilter: WardrobeFilter,
    onSelectFilter: (WardrobeFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WardrobeFilter.entries.forEach { filter ->
            val selected = selectedFilter == filter
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                modifier = Modifier.testTag("wardrobe_filter_${filter.name.lowercase()}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary,
                    selectedLabelColor = NavyAbyss,
                    containerColor = NavySurface,
                    labelColor = TextSecondaryLight,
                ),
            )
        }
    }
}

@Composable
private fun SkinCatalogGrid(
    filteredItems: List<SkinCatalogItem>,
    inspectedSkinId: String,
    showRoadmap: Boolean,
    placeholderSlots: List<Int>,
    columns: Int,
    onInspectSkin: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.testTag("wardrobe_skin_grid"),
        contentPadding = PaddingValues(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            items = filteredItems,
            key = { it.skin.id },
        ) { item ->
            SkinGridCard(
                item = item,
                isInspected = item.skin.id == inspectedSkinId,
                onClick = { onInspectSkin(item.skin.id) },
            )
        }

        if (showRoadmap) {
            item(span = { GridItemSpan(columns) }) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = NavyElevated.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, NavyBorder),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.wardrobe_catalog_progress_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldHighlight,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.wardrobe_catalog_progress_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryLight,
                        )
                    }
                }
            }

            items(placeholderSlots) { slotNumber ->
                UpcomingSkinSlotCard(slotNumber = slotNumber)
            }
        }
    }
}

@Composable
private fun SkinActionButton(
    item: SkinCatalogItem,
    onClick: () -> Unit,
) {
    val (label, containerColor, contentColor) = when {
        item.isEquipped -> Triple(
            stringResource(R.string.wardrobe_action_equipped),
            NavyElevated,
            EmeraldBright,
        )
        item.isUnlocked -> Triple(
            stringResource(R.string.wardrobe_action_equip),
            EmeraldPrimary,
            NavyAbyss,
        )
        item.skin.unlockMethod == SkinUnlockMethod.GOLD_COINS -> Triple(
            stringResource(R.string.wardrobe_action_unlock_coins, item.skin.coinCost),
            GoldPrimary,
            NavyAbyss,
        )
        else -> Triple(
            stringResource(
                R.string.wardrobe_action_buy_premium,
                item.skin.premiumPriceLabel ?: "$1.99",
            ),
            BerryViolet,
            NavyAbyss,
        )
    }

    Button(
        onClick = onClick,
        enabled = !item.isEquipped,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("skin_primary_action_button"),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = NavyElevated,
            disabledContentColor = EmeraldBright,
        ),
    ) {
        val icon = when {
            item.isEquipped -> Icons.Rounded.CheckCircle
            item.isUnlocked -> Icons.Rounded.AutoAwesome
            item.skin.unlockMethod == SkinUnlockMethod.GOLD_COINS -> Icons.Rounded.MonetizationOn
            else -> Icons.Rounded.ShoppingBag
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SkinGridCard(
    item: SkinCatalogItem,
    isInspected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = when {
        isInspected -> GoldHighlight
        item.isEquipped -> EmeraldPrimary
        else -> NavyBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("skin_card_${item.skin.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = NavySurface.copy(alpha = 0.92f),
        border = BorderStroke(if (isInspected) 2.dp else 1.dp, borderColor),
        tonalElevation = if (isInspected) 6.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NavyElevated,
                ) {
                    Text(
                        text = item.skin.category.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyBluePrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (item.isEquipped) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.wardrobe_equipped_badge),
                        tint = EmeraldBright,
                        modifier = Modifier.size(18.dp),
                    )
                } else if (!item.isUnlocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = GoldHighlight,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            WormIllustration(
                skin = item.skin,
                animateIdle = false,
                size = 74.dp,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = item.skin.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(2.dp))

            val priceText = when {
                item.isEquipped -> stringResource(R.string.wardrobe_equipped_badge)
                item.isUnlocked -> "Unlocked"
                item.skin.unlockMethod == SkinUnlockMethod.GOLD_COINS -> "${item.skin.coinCost} Coins"
                else -> item.skin.premiumPriceLabel ?: "Premium"
            }
            val priceColor = when {
                item.isEquipped -> EmeraldBright
                item.isUnlocked -> SkyBluePrimary
                item.skin.unlockMethod == SkinUnlockMethod.GOLD_COINS -> GoldHighlight
                else -> BerryViolet
            }
            Text(
                text = priceText,
                style = MaterialTheme.typography.labelMedium,
                color = priceColor,
            )
        }
    }
}

@Composable
private fun UpcomingSkinSlotCard(slotNumber: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = NavySurface.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(NavyElevated.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = TextMutedLight,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.wardrobe_slot_locked_label, slotNumber),
                style = MaterialTheme.typography.labelMedium,
                color = TextMutedLight,
            )
        }
    }
}
