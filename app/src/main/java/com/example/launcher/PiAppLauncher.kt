package com.example.launcher

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.model.CompanionStatus
import com.example.model.LaunchMode
import com.example.model.PiShortcut

sealed class LaunchOutcome {
    data class LaunchedNative(val appName: String) : LaunchOutcome()
    data class LaunchedPiBrowser(val appName: String) : LaunchOutcome()
    data class LaunchedExternalBrowser(val appName: String) : LaunchOutcome()
    data class OpenInAppPreview(val title: String, val url: String) : LaunchOutcome()
    data class CompanionMissing(val appName: String, val packageName: String, val fallbackUrl: String) : LaunchOutcome()
    data class Failed(val message: String) : LaunchOutcome()
}

class PiAppLauncher(private val context: Context) {

    fun checkCompanionStatus(): CompanionStatus {
        return CompanionStatus(
            piNetworkInstalled = isPackageInstalled(CompanionStatus.PI_NETWORK_PACKAGE),
            piBrowserInstalled = isPackageInstalled(CompanionStatus.PI_BROWSER_PACKAGE),
        )
    }

    fun isPackageInstalled(packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun launchShortcut(shortcut: PiShortcut, mode: LaunchMode): LaunchOutcome {
        // 1. Native Pi apps (Pi Network, Pi Browser)
        val pkg = shortcut.targetPackage
        if (pkg != null) {
            if (isPackageInstalled(pkg)) {
                val intent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (intent != null) {
                    return try {
                        context.startActivity(intent)
                        LaunchOutcome.LaunchedNative(shortcut.name)
                    } catch (_: ActivityNotFoundException) {
                        LaunchOutcome.Failed("Unable to launch ${shortcut.name}")
                    }
                }
            }
            return LaunchOutcome.CompanionMissing(
                appName = shortcut.name,
                packageName = pkg,
                fallbackUrl = shortcut.webUrl,
            )
        }

        // 2. PiNet / Pi ecosystem links
        return when (mode) {
            LaunchMode.IN_APP_PREVIEW -> {
                LaunchOutcome.OpenInAppPreview(title = shortcut.name, url = shortcut.webUrl)
            }

            LaunchMode.SYSTEM_BROWSER -> {
                openExternalUrl(shortcut.name, shortcut.webUrl)
            }

            LaunchMode.SMART_PI_BROWSER -> {
                val piBrowserInstalled = isPackageInstalled(CompanionStatus.PI_BROWSER_PACKAGE)
                if (piBrowserInstalled) {
                    val uriToOpen = shortcut.piDeepLink ?: shortcut.webUrl
                    val targetedIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriToOpen)).apply {
                        setPackage(CompanionStatus.PI_BROWSER_PACKAGE)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val handled = runCatching {
                        context.startActivity(targetedIntent)
                        true
                    }.getOrDefault(false)

                    if (handled) {
                        return LaunchOutcome.LaunchedPiBrowser(shortcut.name)
                    }
                }
                openExternalUrl(shortcut.name, shortcut.webUrl)
            }
        }
    }

    fun openExternalUrl(label: String, url: String): LaunchOutcome {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            LaunchOutcome.LaunchedExternalBrowser(label)
        } catch (_: ActivityNotFoundException) {
            // Fallback seamlessly to in-app preview if device has no external browser
            LaunchOutcome.OpenInAppPreview(title = label, url = url)
        }
    }

    fun openInPiBrowserOrFallback(shortcut: PiShortcut): LaunchOutcome {
        val uriToOpen = shortcut.piDeepLink ?: shortcut.webUrl
        if (isPackageInstalled(CompanionStatus.PI_BROWSER_PACKAGE)) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriToOpen)).apply {
                setPackage(CompanionStatus.PI_BROWSER_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val ok = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return LaunchOutcome.LaunchedPiBrowser(shortcut.name)
        }
        return LaunchOutcome.CompanionMissing(
            appName = "Pi Browser",
            packageName = CompanionStatus.PI_BROWSER_PACKAGE,
            fallbackUrl = shortcut.webUrl,
        )
    }

    fun openPlayStoreListing(packageName: String) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun copyUrl(label: String, url: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, url))
    }
}
