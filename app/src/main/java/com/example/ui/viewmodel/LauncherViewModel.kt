package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LauncherPreferences
import com.example.data.LauncherPreferencesRepository
import com.example.data.PiEcosystemCatalog
import com.example.launcher.LaunchOutcome
import com.example.launcher.PiAppLauncher
import com.example.model.CompanionStatus
import com.example.model.LaunchMode
import com.example.model.LayoutMode
import com.example.model.PiAppCategory
import com.example.model.PiShortcut
import com.example.model.ShortcutAccent
import com.example.model.ShortcutIcon
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class LauncherUiEvent {
    data class ShowMessage(val message: String) : LauncherUiEvent()
    data class PromptInstallApp(
        val appName: String,
        val packageName: String,
        val fallbackUrl: String,
    ) : LauncherUiEvent()
}

data class WebPreviewTarget(
    val title: String,
    val url: String,
)

data class LauncherUiState(
    val searchQuery: String = "",
    val selectedCategory: PiAppCategory = PiAppCategory.ALL,
    val allShortcuts: List<PiShortcut> = PiEcosystemCatalog.builtInShortcuts,
    val filteredShortcuts: List<PiShortcut> = PiEcosystemCatalog.builtInShortcuts,
    val pinnedShortcuts: List<PiShortcut> = emptyList(),
    val recentShortcuts: List<PiShortcut> = emptyList(),
    val pinnedIds: Set<String> = PiEcosystemCatalog.defaultPinnedIds,
    val companionStatus: CompanionStatus = CompanionStatus(),
    val launchMode: LaunchMode = LaunchMode.SMART_PI_BROWSER,
    val layoutMode: LayoutMode = LayoutMode.GRID,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val activePreview: WebPreviewTarget? = null,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LauncherPreferencesRepository(application.applicationContext)
    private val appLauncher = PiAppLauncher(application.applicationContext)

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedCategoryFlow = MutableStateFlow(PiAppCategory.ALL)
    private val companionStatusFlow = MutableStateFlow(appLauncher.checkCompanionStatus())
    private val activePreviewFlow = MutableStateFlow<WebPreviewTarget?>(null)

    private val _events = MutableSharedFlow<LauncherUiEvent>()
    val events: SharedFlow<LauncherUiEvent> = _events.asSharedFlow()

    val uiState: StateFlow<LauncherUiState> = combine(
        repository.preferencesFlow,
        searchQueryFlow,
        selectedCategoryFlow,
        companionStatusFlow,
        activePreviewFlow,
    ) { prefs: LauncherPreferences, query: String, category: PiAppCategory, companion: CompanionStatus, preview: WebPreviewTarget? ->
        val catalog = PiEcosystemCatalog.builtInShortcuts + prefs.customShortcuts
        val byId = catalog.associateBy { it.id }

        val pinnedList = catalog.filter { it.id in prefs.pinnedIds }
        val recentList = prefs.recentIds.mapNotNull { byId[it] }

        val trimmed = query.trim().lowercase()
        val filtered = catalog.filter { item ->
            val matchesCategory = when (category) {
                PiAppCategory.ALL -> true
                PiAppCategory.PINNED -> item.id in prefs.pinnedIds
                else -> item.category == category
            }
            val matchesQuery = if (trimmed.isEmpty()) {
                true
            } else {
                item.name.lowercase().contains(trimmed) ||
                    item.subtitle.lowercase().contains(trimmed) ||
                    item.webUrl.lowercase().contains(trimmed) ||
                    item.category.label.lowercase().contains(trimmed)
            }
            matchesCategory && matchesQuery
        }

        LauncherUiState(
            searchQuery = query,
            selectedCategory = category,
            allShortcuts = catalog,
            filteredShortcuts = filtered,
            pinnedShortcuts = pinnedList,
            recentShortcuts = recentList,
            pinnedIds = prefs.pinnedIds,
            companionStatus = companion,
            launchMode = prefs.launchMode,
            layoutMode = prefs.layoutMode,
            themeMode = prefs.themeMode,
            activePreview = preview,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LauncherUiState(companionStatus = appLauncher.checkCompanionStatus()),
    )

    fun refreshCompanionStatus() {
        companionStatusFlow.value = appLauncher.checkCompanionStatus()
    }

    fun onSearchQueryChanged(query: String) {
        searchQueryFlow.value = query
    }

    fun onCategorySelected(category: PiAppCategory) {
        selectedCategoryFlow.value = category
    }

    fun launchShortcut(shortcut: PiShortcut, overrideMode: LaunchMode? = null) {
        val mode = overrideMode ?: uiState.value.launchMode
        val outcome = appLauncher.launchShortcut(shortcut, mode)
        handleLaunchOutcome(shortcut, outcome)
    }

    fun launchInPiBrowser(shortcut: PiShortcut) {
        val outcome = appLauncher.openInPiBrowserOrFallback(shortcut)
        handleLaunchOutcome(shortcut, outcome)
    }

    fun openInAppPreview(shortcut: PiShortcut) {
        viewModelScope.launch {
            repository.recordRecentLaunch(shortcut.id)
        }
        activePreviewFlow.value = WebPreviewTarget(title = shortcut.name, url = shortcut.webUrl)
    }

    fun openExternalUrl(title: String, url: String) {
        val outcome = appLauncher.openExternalUrl(title, url)
        if (outcome is LaunchOutcome.OpenInAppPreview) {
            activePreviewFlow.value = WebPreviewTarget(title = outcome.title, url = outcome.url)
        }
    }

    fun closeWebPreview() {
        activePreviewFlow.value = null
    }

    fun openCompanionApp(packageName: String, fallbackLabel: String, fallbackUrl: String) {
        val shortcut = uiState.value.allShortcuts.firstOrNull { it.targetPackage == packageName }
            ?: PiShortcut(
                id = packageName,
                name = fallbackLabel,
                subtitle = "",
                category = PiAppCategory.CORE,
                webUrl = fallbackUrl,
                targetPackage = packageName,
            )
        launchShortcut(shortcut)
    }

    fun installCompanionApp(packageName: String) {
        appLauncher.openPlayStoreListing(packageName)
    }

    fun copyShortcutUrl(shortcut: PiShortcut) {
        appLauncher.copyUrl(shortcut.name, shortcut.webUrl)
        viewModelScope.launch {
            _events.emit(LauncherUiEvent.ShowMessage("Copied ${shortcut.webUrl}"))
        }
    }

    fun togglePin(shortcutId: String) {
        viewModelScope.launch {
            repository.togglePin(shortcutId)
        }
    }

    fun toggleLayoutMode() {
        val next = if (uiState.value.layoutMode == LayoutMode.GRID) LayoutMode.LIST else LayoutMode.GRID
        viewModelScope.launch {
            repository.setLayoutMode(next)
        }
    }

    fun setLaunchMode(mode: LaunchMode) {
        viewModelScope.launch {
            repository.setLaunchMode(mode)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun addCustomShortcut(
        name: String,
        subtitle: String,
        rawUrl: String,
        accent: ShortcutAccent,
    ) {
        val trimmedName = name.trim()
        val trimmedUrl = normalizeUrl(rawUrl)
        if (trimmedName.isEmpty() || trimmedUrl.isEmpty()) {
            viewModelScope.launch {
                _events.emit(LauncherUiEvent.ShowMessage("Enter a valid app name and URL"))
            }
            return
        }

        val host = runCatching { android.net.Uri.parse(trimmedUrl).host }.getOrNull()
        val piDeepLink = if (!host.isNullOrBlank()) "pi://$host" else null

        val shortcut = PiShortcut(
            id = "custom_${System.currentTimeMillis()}",
            name = trimmedName,
            subtitle = subtitle.trim().ifEmpty { host ?: "Custom PiNet dApp" },
            category = PiAppCategory.CUSTOM,
            webUrl = trimmedUrl,
            piDeepLink = piDeepLink,
            icon = ShortcutIcon.CUSTOM_DAPP,
            accent = accent,
            badgeLabel = "dApp",
            isCustom = true,
        )
        viewModelScope.launch {
            repository.addCustomShortcut(shortcut)
            _events.emit(LauncherUiEvent.ShowMessage("Pinned $trimmedName to PiDeck"))
        }
    }

    fun deleteCustomShortcut(shortcutId: String) {
        viewModelScope.launch {
            repository.deleteCustomShortcut(shortcutId)
            _events.emit(LauncherUiEvent.ShowMessage("Shortcut removed"))
        }
    }

    fun clearRecentHistory() {
        viewModelScope.launch {
            repository.clearRecents()
            _events.emit(LauncherUiEvent.ShowMessage("Recent launches cleared"))
        }
    }

    fun resetDefaults() {
        viewModelScope.launch {
            repository.resetDefaults()
            _events.emit(LauncherUiEvent.ShowMessage("Launcher reset to defaults"))
        }
    }

    private fun handleLaunchOutcome(shortcut: PiShortcut, outcome: LaunchOutcome) {
        viewModelScope.launch {
            when (outcome) {
                is LaunchOutcome.LaunchedNative,
                is LaunchOutcome.LaunchedPiBrowser,
                is LaunchOutcome.LaunchedExternalBrowser -> {
                    repository.recordRecentLaunch(shortcut.id)
                }

                is LaunchOutcome.OpenInAppPreview -> {
                    repository.recordRecentLaunch(shortcut.id)
                    activePreviewFlow.value = WebPreviewTarget(
                        title = outcome.title,
                        url = outcome.url,
                    )
                }

                is LaunchOutcome.CompanionMissing -> {
                    _events.emit(
                        LauncherUiEvent.PromptInstallApp(
                            appName = outcome.appName,
                            packageName = outcome.packageName,
                            fallbackUrl = outcome.fallbackUrl,
                        )
                    )
                }

                is LaunchOutcome.Failed -> {
                    _events.emit(LauncherUiEvent.ShowMessage(outcome.message))
                }
            }
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            trimmed.startsWith("pi://", ignoreCase = true) -> {
                "https://" + trimmed.removePrefix("pi://")
            }
            else -> "https://$trimmed"
        }
    }
}
