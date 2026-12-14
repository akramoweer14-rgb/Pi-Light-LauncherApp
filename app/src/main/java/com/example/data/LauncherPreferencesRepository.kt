package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LaunchMode
import com.example.model.LayoutMode
import com.example.model.PiAppCategory
import com.example.model.PiShortcut
import com.example.model.ShortcutAccent
import com.example.model.ShortcutIcon
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pideck_preferences")

data class LauncherPreferences(
    val pinnedIds: Set<String> = PiEcosystemCatalog.defaultPinnedIds,
    val recentIds: List<String> = emptyList(),
    val customShortcuts: List<PiShortcut> = emptyList(),
    val launchMode: LaunchMode = LaunchMode.SMART_PI_BROWSER,
    val layoutMode: LayoutMode = LayoutMode.GRID,
    val themeMode: ThemeMode = ThemeMode.DARK,
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val PINNED_IDS = stringSetPreferencesKey("pinned_ids")
        val PINNED_INITIALIZED = stringPreferencesKey("pinned_initialized")
        val RECENT_IDS = stringPreferencesKey("recent_ids")
        val CUSTOM_SHORTCUTS = stringPreferencesKey("custom_shortcuts_json")
        val LAUNCH_MODE = stringPreferencesKey("launch_mode")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<LauncherPreferences> = context.dataStore.data.map { prefs ->
        val isInitialized = prefs[Keys.PINNED_INITIALIZED] == "true"
        val pinned = if (isInitialized) {
            prefs[Keys.PINNED_IDS] ?: emptySet()
        } else {
            PiEcosystemCatalog.defaultPinnedIds
        }

        val recent = prefs[Keys.RECENT_IDS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        val customList = decodeCustomShortcuts(prefs[Keys.CUSTOM_SHORTCUTS])

        val launchMode = prefs[Keys.LAUNCH_MODE]
            ?.let { runCatching { LaunchMode.valueOf(it) }.getOrNull() }
            ?: LaunchMode.SMART_PI_BROWSER

        val layoutMode = prefs[Keys.LAYOUT_MODE]
            ?.let { runCatching { LayoutMode.valueOf(it) }.getOrNull() }
            ?: LayoutMode.GRID

        val themeMode = prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.DARK

        LauncherPreferences(
            pinnedIds = pinned,
            recentIds = recent,
            customShortcuts = customList,
            launchMode = launchMode,
            layoutMode = layoutMode,
            themeMode = themeMode,
        )
    }

    suspend fun togglePin(shortcutId: String) {
        context.dataStore.edit { prefs ->
            val initialized = prefs[Keys.PINNED_INITIALIZED] == "true"
            val current = if (initialized) {
                prefs[Keys.PINNED_IDS] ?: emptySet()
            } else {
                PiEcosystemCatalog.defaultPinnedIds
            }
            val updated = if (shortcutId in current) current - shortcutId else current + shortcutId
            prefs[Keys.PINNED_INITIALIZED] = "true"
            prefs[Keys.PINNED_IDS] = updated
        }
    }

    suspend fun recordRecentLaunch(shortcutId: String) {
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.RECENT_IDS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it != shortcutId }
                ?: emptyList()
            val updated = (listOf(shortcutId) + existing).take(6)
            prefs[Keys.RECENT_IDS] = updated.joinToString(",")
        }
    }

    suspend fun clearRecents() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_IDS)
        }
    }

    suspend fun addCustomShortcut(shortcut: PiShortcut) {
        context.dataStore.edit { prefs ->
            val existing = decodeCustomShortcuts(prefs[Keys.CUSTOM_SHORTCUTS])
            val updated = existing + shortcut
            prefs[Keys.CUSTOM_SHORTCUTS] = encodeCustomShortcuts(updated)
            val initialized = prefs[Keys.PINNED_INITIALIZED] == "true"
            val currentPinned = if (initialized) {
                prefs[Keys.PINNED_IDS] ?: emptySet()
            } else {
                PiEcosystemCatalog.defaultPinnedIds
            }
            prefs[Keys.PINNED_INITIALIZED] = "true"
            prefs[Keys.PINNED_IDS] = currentPinned + shortcut.id
        }
    }

    suspend fun deleteCustomShortcut(shortcutId: String) {
        context.dataStore.edit { prefs ->
            val existing = decodeCustomShortcuts(prefs[Keys.CUSTOM_SHORTCUTS])
            val updated = existing.filterNot { it.id == shortcutId }
            prefs[Keys.CUSTOM_SHORTCUTS] = encodeCustomShortcuts(updated)
            val currentPinned = prefs[Keys.PINNED_IDS] ?: PiEcosystemCatalog.defaultPinnedIds
            prefs[Keys.PINNED_IDS] = currentPinned - shortcutId
        }
    }

    suspend fun setLaunchMode(mode: LaunchMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAUNCH_MODE] = mode.name
        }
    }

    suspend fun setLayoutMode(mode: LayoutMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAYOUT_MODE] = mode.name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun resetDefaults() {
        context.dataStore.edit { prefs ->
            prefs[Keys.PINNED_INITIALIZED] = "true"
            prefs[Keys.PINNED_IDS] = PiEcosystemCatalog.defaultPinnedIds
            prefs.remove(Keys.RECENT_IDS)
            prefs[Keys.LAUNCH_MODE] = LaunchMode.SMART_PI_BROWSER.name
            prefs[Keys.LAYOUT_MODE] = LayoutMode.GRID.name
        }
    }

    private fun encodeCustomShortcuts(shortcuts: List<PiShortcut>): String {
        val array = JSONArray()
        shortcuts.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("subtitle", item.subtitle)
                put("webUrl", item.webUrl)
                put("piDeepLink", item.piDeepLink ?: "")
                put("accent", item.accent.name)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeCustomShortcuts(raw: String?): List<PiShortcut> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val accent = runCatching {
                        ShortcutAccent.valueOf(obj.optString("accent", ShortcutAccent.GOLD.name))
                    }.getOrDefault(ShortcutAccent.GOLD)
                    val deepLink = obj.optString("piDeepLink").takeIf { it.isNotBlank() }
                    add(
                        PiShortcut(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            subtitle = obj.optString("subtitle", "Custom PiNet dApp"),
                            category = PiAppCategory.CUSTOM,
                            webUrl = obj.getString("webUrl"),
                            piDeepLink = deepLink,
                            icon = ShortcutIcon.CUSTOM_DAPP,
                            accent = accent,
                            badgeLabel = "dApp",
                            isCustom = true,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
