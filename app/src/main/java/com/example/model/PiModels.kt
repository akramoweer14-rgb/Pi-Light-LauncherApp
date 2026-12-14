package com.example.model

enum class PiAppCategory(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    CORE("Core"),
    FINANCE("Finance"),
    SOCIAL("Social"),
    BUILDERS("Builders"),
    CUSTOM("Custom"),
}

enum class LaunchMode(val title: String, val subtitle: String) {
    SMART_PI_BROWSER(
        title = "Pi Browser First",
        subtitle = "Open in Pi Browser if installed, otherwise web browser",
    ),
    SYSTEM_BROWSER(
        title = "System Browser",
        subtitle = "Always open PiNet links in your default browser",
    ),
    IN_APP_PREVIEW(
        title = "Quick In-App Preview",
        subtitle = "Load PiNet links inside PiDeck's lightweight viewer",
    ),
}

enum class LayoutMode {
    GRID,
    LIST,
}

enum class ThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Pearl Light"),
    SYSTEM("System"),
}

enum class ShortcutAccent {
    GOLD,
    AMETHYST,
    EMERALD,
    SKY,
    CORAL,
    LAVENDER,
}

enum class ShortcutIcon {
    PI_MINE,
    BROWSER,
    WALLET,
    FIRESIDE,
    KYC,
    CHATS,
    BRAINSTORM,
    DOMAINS,
    DEVELOP,
    EXPLORER,
    ECOSYSTEM,
    ROADMAP,
    CUSTOM_DAPP,
}

data class PiShortcut(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: PiAppCategory,
    val webUrl: String,
    val piDeepLink: String? = null,
    val targetPackage: String? = null,
    val icon: ShortcutIcon = ShortcutIcon.CUSTOM_DAPP,
    val accent: ShortcutAccent = ShortcutAccent.GOLD,
    val badgeLabel: String = "PiNet",
    val isCustom: Boolean = false,
)

data class CompanionStatus(
    val piNetworkInstalled: Boolean = false,
    val piBrowserInstalled: Boolean = false,
) {
    companion object {
        const val PI_NETWORK_PACKAGE = "com.blockchainvault"
        const val PI_BROWSER_PACKAGE = "pi.browser"
    }
}
