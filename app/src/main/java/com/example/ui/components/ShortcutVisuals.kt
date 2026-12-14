package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.ShortcutAccent
import com.example.model.ShortcutIcon
import com.example.ui.theme.LocalPiDeckColors

fun ShortcutIcon.toVector(): ImageVector = when (this) {
    ShortcutIcon.PI_MINE -> Icons.Rounded.Bolt
    ShortcutIcon.BROWSER -> Icons.Rounded.Language
    ShortcutIcon.WALLET -> Icons.Rounded.AccountBalanceWallet
    ShortcutIcon.FIRESIDE -> Icons.Rounded.LocalFireDepartment
    ShortcutIcon.KYC -> Icons.Rounded.VerifiedUser
    ShortcutIcon.CHATS -> Icons.Rounded.Forum
    ShortcutIcon.BRAINSTORM -> Icons.Rounded.Lightbulb
    ShortcutIcon.DOMAINS -> Icons.Rounded.Domain
    ShortcutIcon.DEVELOP -> Icons.Rounded.Code
    ShortcutIcon.EXPLORER -> Icons.Rounded.Hub
    ShortcutIcon.ECOSYSTEM -> Icons.Rounded.Explore
    ShortcutIcon.ROADMAP -> Icons.Rounded.Map
    ShortcutIcon.CUSTOM_DAPP -> Icons.Rounded.Apps
}

@Composable
fun ShortcutAccent.resolveColor(): Color = LocalPiDeckColors.current.accentFor(this)
