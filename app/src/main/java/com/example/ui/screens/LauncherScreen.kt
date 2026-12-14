package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExploreOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CompanionStatus
import com.example.model.LayoutMode
import com.example.model.PiAppCategory
import com.example.model.PiShortcut
import com.example.ui.components.AddCustomShortcutSheet
import com.example.ui.components.CompanionInstallDialog
import com.example.ui.components.HeroCommandHeader
import com.example.ui.components.LauncherSettingsSheet
import com.example.ui.components.PiShortcutGridTile
import com.example.ui.components.PiShortcutListRow
import com.example.ui.components.PinnedDockRow
import com.example.ui.components.RecentLaunchesStrip
import com.example.ui.components.ShortcutActionsSheet
import com.example.ui.viewmodel.LauncherUiEvent
import com.example.ui.viewmodel.LauncherUiState
import com.example.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun LauncherScreen(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedShortcutForSheet by remember { mutableStateOf<PiShortcut?>(null) }
    var showAddShortcutSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var missingCompanionPrompt by remember { mutableStateOf<LauncherUiEvent.PromptInstallApp?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is LauncherUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }

                is LauncherUiEvent.PromptInstallApp -> {
                    missingCompanionPrompt = event
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddShortcutSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                    )
                },
                text = { Text(stringResource(R.string.add_custom_shortcut)) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("fab_add_dapp"),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
            ) {
                val columnCount = when {
                    maxWidth >= 780.dp -> 4
                    maxWidth >= 540.dp -> 3
                    else -> 2
                }

                val chunkedShortcuts = remember(uiState.filteredShortcuts, columnCount) {
                    uiState.filteredShortcuts.chunked(columnCount)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "hero_header") {
                        HeroCommandHeader(
                            companionStatus = uiState.companionStatus,
                            layoutMode = uiState.layoutMode,
                            onPiNetworkClick = {
                                viewModel.openCompanionApp(
                                    packageName = CompanionStatus.PI_NETWORK_PACKAGE,
                                    fallbackLabel = "Pi Network",
                                    fallbackUrl = "https://minepi.com",
                                )
                            },
                            onPiBrowserClick = {
                                viewModel.openCompanionApp(
                                    packageName = CompanionStatus.PI_BROWSER_PACKAGE,
                                    fallbackLabel = "Pi Browser",
                                    fallbackUrl = "https://minepi.com/pi-browser",
                                )
                            },
                            onToggleLayout = { viewModel.toggleLayoutMode() },
                            onAddCustomClick = { showAddShortcutSheet = true },
                            onSettingsClick = { showSettingsSheet = true },
                        )
                    }

                    item(key = "search_and_filters") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = viewModel::onSearchQueryChanged,
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.search_placeholder),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { viewModel.onSearchQueryChanged("") },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("clear_search_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.cd_search_clear),
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .testTag("search_input"),
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(PiAppCategory.entries, key = { "cat_${it.name}" }) { category ->
                                    val selected = category == uiState.selectedCategory
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.onCategorySelected(category) },
                                        label = {
                                            Text(
                                                text = category.label,
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("category_chip_${category.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.searchQuery.isBlank() &&
                        uiState.selectedCategory == PiAppCategory.ALL &&
                        uiState.pinnedShortcuts.isNotEmpty()
                    ) {
                        item(key = "pinned_dock") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = stringResource(R.string.pinned_dock_title),
                                    badge = "${uiState.pinnedShortcuts.size}",
                                )
                                PinnedDockRow(
                                    pinnedShortcuts = uiState.pinnedShortcuts,
                                    onLaunch = { viewModel.launchShortcut(it) },
                                    onOptions = { selectedShortcutForSheet = it },
                                )
                            }
                        }
                    }

                    if (uiState.searchQuery.isBlank() &&
                        uiState.selectedCategory == PiAppCategory.ALL &&
                        uiState.recentShortcuts.isNotEmpty()
                    ) {
                        item(key = "recent_launches") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = stringResource(R.string.recent_launches_title),
                                    badge = "${uiState.recentShortcuts.size}",
                                )
                                RecentLaunchesStrip(
                                    recents = uiState.recentShortcuts,
                                    onLaunch = { viewModel.launchShortcut(it) },
                                )
                            }
                        }
                    }

                    item(key = "catalog_header") {
                        SectionHeader(
                            title = if (uiState.selectedCategory == PiAppCategory.ALL) {
                                stringResource(R.string.all_apps_title)
                            } else {
                                "${uiState.selectedCategory.label} Apps"
                            },
                            badge = "${uiState.filteredShortcuts.size}",
                        )
                    }

                    if (uiState.filteredShortcuts.isEmpty()) {
                        item(key = "empty_state") {
                            EmptyCatalogState(
                                onAddCustomClick = { showAddShortcutSheet = true },
                            )
                        }
                    } else if (uiState.layoutMode == LayoutMode.GRID) {
                        items(
                            items = chunkedShortcuts,
                            key = { row -> row.joinToString("_") { it.id } },
                        ) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowItems.forEach { shortcut ->
                                    PiShortcutGridTile(
                                        shortcut = shortcut,
                                        isPinned = shortcut.id in uiState.pinnedIds,
                                        onClick = { viewModel.launchShortcut(shortcut) },
                                        onOptions = { selectedShortcutForSheet = shortcut },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columnCount - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.filteredShortcuts,
                            key = { "list_${it.id}" },
                        ) { shortcut ->
                            PiShortcutListRow(
                                shortcut = shortcut,
                                isPinned = shortcut.id in uiState.pinnedIds,
                                onClick = { viewModel.launchShortcut(shortcut) },
                                onOptions = { selectedShortcutForSheet = shortcut },
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    selectedShortcutForSheet?.let { shortcut ->
        ShortcutActionsSheet(
            shortcut = shortcut,
            isPinned = shortcut.id in uiState.pinnedIds,
            onDismiss = { selectedShortcutForSheet = null },
            onLaunchDefault = { viewModel.launchShortcut(shortcut) },
            onLaunchInPiBrowser = { viewModel.launchInPiBrowser(shortcut) },
            onOpenInAppPreview = { viewModel.openInAppPreview(shortcut) },
            onTogglePin = { viewModel.togglePin(shortcut.id) },
            onCopyUrl = { viewModel.copyShortcutUrl(shortcut) },
            onDeleteCustom = { viewModel.deleteCustomShortcut(shortcut.id) },
        )
    }

    if (showAddShortcutSheet) {
        AddCustomShortcutSheet(
            onDismiss = { showAddShortcutSheet = false },
            onSave = { name, subtitle, url, accent ->
                viewModel.addCustomShortcut(name, subtitle, url, accent)
            },
        )
    }

    if (showSettingsSheet) {
        LauncherSettingsSheet(
            currentLaunchMode = uiState.launchMode,
            currentThemeMode = uiState.themeMode,
            onSelectLaunchMode = viewModel::setLaunchMode,
            onSelectThemeMode = viewModel::setThemeMode,
            onClearRecents = viewModel::clearRecentHistory,
            onResetDefaults = viewModel::resetDefaults,
            onDismiss = { showSettingsSheet = false },
        )
    }

    missingCompanionPrompt?.let { prompt ->
        CompanionInstallDialog(
            appName = prompt.appName,
            packageName = prompt.packageName,
            onInstallClick = { viewModel.installCompanionApp(prompt.packageName) },
            onOpenWebFallback = { viewModel.openExternalUrl(prompt.appName, prompt.fallbackUrl) },
            onDismiss = { missingCompanionPrompt = null },
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    badge: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun EmptyCatalogState(
    onAddCustomClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onAddCustomClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("empty_state_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ExploreOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(R.string.empty_search_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_search_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "+ Tap to pin a custom PiNet dApp",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
