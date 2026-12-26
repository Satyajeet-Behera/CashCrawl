package com.example.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.customization.ArenaThemeCatalogItem
import com.example.customization.ArenaThemeDefinition
import com.example.customization.ArenaThemeManager
import com.example.customization.SkinCatalogItem
import com.example.customization.SkinCategory
import com.example.customization.SkinDefinition
import com.example.customization.SkinManager
import com.example.customization.SkinUnlockMethod
import com.example.customization.WardrobeCatalogSummary
import com.example.data.PlayerPreferences
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WardrobeSection(val label: String) {
    WORM_SKINS("Worm Skins"),
    ARENA_BACKGROUNDS("Arena Backgrounds"),
}

enum class WardrobeFilter(val label: String) {
    ALL("All"),
    STARTER("Starter"),
    GOLD_VAULT("Gold Vault"),
    PREMIUM_ELITE("Premium"),
}

sealed interface WardrobeDialogState {
    data object None : WardrobeDialogState
    data object PremiumComingSoon : WardrobeDialogState
    data class InsufficientCoins(val skinName: String, val coinCost: Int) : WardrobeDialogState
}

data class WardrobeUiState(
    val goldCoins: Int = PlayerPreferences.DEFAULT_GOLD_COINS,
    val activeSection: WardrobeSection = WardrobeSection.WORM_SKINS,
    val selectedFilter: WardrobeFilter = WardrobeFilter.ALL,
    val inspectedSkin: SkinDefinition,
    val items: List<SkinCatalogItem> = emptyList(),
    val inspectedArenaTheme: ArenaThemeDefinition,
    val arenaThemeItems: List<ArenaThemeCatalogItem> = emptyList(),
    val catalogSummary: WardrobeCatalogSummary = WardrobeCatalogSummary(),
    val dialogState: WardrobeDialogState = WardrobeDialogState.None,
) {
    val filteredItems: List<SkinCatalogItem>
        get() = when (selectedFilter) {
            WardrobeFilter.ALL -> items
            WardrobeFilter.STARTER -> items.filter { it.skin.category == SkinCategory.STARTER }
            WardrobeFilter.GOLD_VAULT -> items.filter { it.skin.category == SkinCategory.GOLD_VAULT }
            WardrobeFilter.PREMIUM_ELITE -> items.filter { it.skin.category == SkinCategory.PREMIUM_ELITE }
        }

    val inspectedItem: SkinCatalogItem?
        get() = items.firstOrNull { it.skin.id == inspectedSkin.id }

    val inspectedArenaItem: ArenaThemeCatalogItem?
        get() = arenaThemeItems.firstOrNull { it.theme.id == inspectedArenaTheme.id }
}

class WardrobeViewModel(
    private val settingsRepository: SettingsRepository,
    private val skinManager: SkinManager,
    private val arenaThemeManager: ArenaThemeManager,
) : ViewModel() {

    private val sectionFlow = MutableStateFlow(WardrobeSection.WORM_SKINS)
    private val filterFlow = MutableStateFlow(WardrobeFilter.ALL)
    private val inspectedSkinIdFlow = MutableStateFlow<String?>(null)
    private val inspectedArenaIdFlow = MutableStateFlow<String?>(null)
    private val dialogFlow = MutableStateFlow<WardrobeDialogState>(WardrobeDialogState.None)

    private val selectionStateFlow = combine(
        sectionFlow,
        filterFlow,
        inspectedSkinIdFlow,
        inspectedArenaIdFlow,
        dialogFlow,
    ) { section, filter, skinId, arenaId, dialog ->
        SelectionState(section, filter, skinId, arenaId, dialog)
    }

    val uiState: StateFlow<WardrobeUiState> = combine(
        settingsRepository.preferencesFlow,
        skinManager.catalogItemsFlow,
        arenaThemeManager.catalogItemsFlow,
        selectionStateFlow,
    ) { prefs, skinItems, arenaItems, sel ->
        val resolvedSkinId = sel.inspectedSkinId ?: prefs.selectedSkinId
        val resolvedArenaId = sel.inspectedArenaId ?: prefs.selectedArenaThemeId
        WardrobeUiState(
            goldCoins = prefs.goldCoins,
            activeSection = sel.section,
            selectedFilter = sel.filter,
            inspectedSkin = skinManager.getSkinById(resolvedSkinId),
            items = skinItems,
            inspectedArenaTheme = arenaThemeManager.getThemeById(resolvedArenaId),
            arenaThemeItems = arenaItems,
            catalogSummary = skinManager.catalogSummary,
            dialogState = sel.dialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WardrobeUiState(
            inspectedSkin = skinManager.previewSkins.first(),
            inspectedArenaTheme = arenaThemeManager.themes.first(),
        ),
    )

    fun selectSection(section: WardrobeSection) {
        sectionFlow.value = section
    }

    fun selectFilter(filter: WardrobeFilter) {
        filterFlow.value = filter
    }

    fun inspectSkin(skinId: String) {
        inspectedSkinIdFlow.value = skinId
    }

    fun selectAndApplyArenaTheme(themeId: String) {
        inspectedArenaIdFlow.value = themeId
        viewModelScope.launch {
            arenaThemeManager.selectTheme(themeId)
        }
    }

    fun onPrimarySkinAction(item: SkinCatalogItem) {
        if (item.isUnlocked) {
            viewModelScope.launch {
                skinManager.equipSkin(item.skin.id)
            }
            return
        }

        when (item.skin.unlockMethod) {
            SkinUnlockMethod.FREE_STARTER -> {
                viewModelScope.launch {
                    skinManager.equipSkin(item.skin.id)
                }
            }
            SkinUnlockMethod.GOLD_COINS -> {
                viewModelScope.launch {
                    val unlocked = skinManager.unlockCoinSkin(item.skin)
                    if (!unlocked) {
                        dialogFlow.value = WardrobeDialogState.InsufficientCoins(
                            skinName = item.skin.name,
                            coinCost = item.skin.coinCost,
                        )
                    }
                }
            }
            SkinUnlockMethod.REAL_MONEY_IAP -> {
                dialogFlow.value = WardrobeDialogState.PremiumComingSoon
            }
        }
    }

    fun dismissDialog() {
        dialogFlow.value = WardrobeDialogState.None
    }

    private data class SelectionState(
        val section: WardrobeSection,
        val filter: WardrobeFilter,
        val inspectedSkinId: String?,
        val inspectedArenaId: String?,
        val dialog: WardrobeDialogState,
    )

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val skinManager: SkinManager,
        private val arenaThemeManager: ArenaThemeManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            WardrobeViewModel(settingsRepository, skinManager, arenaThemeManager) as T
    }
}
