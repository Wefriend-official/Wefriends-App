package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

sealed interface WeFriendRoute {
    @Serializable data object Explore : WeFriendRoute
    @Serializable data object Groups : WeFriendRoute
    @Serializable data class GroupChat(val groupId: String) : WeFriendRoute
    @Serializable data object Chats : WeFriendRoute
    @Serializable data class PrivateChat(val chatId: String) : WeFriendRoute
    @Serializable data object Plans : WeFriendRoute
    @Serializable data object Family : WeFriendRoute
    @Serializable data object Companion : WeFriendRoute
    @Serializable data object Profile : WeFriendRoute
    @Serializable data object Privacy : WeFriendRoute
    @Serializable data object Requests : WeFriendRoute
}

enum class BottomNavTab(
    val route: WeFriendRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    EXPLORE(
        route = WeFriendRoute.Explore,
        label = "Explore",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    GROUPS(
        route = WeFriendRoute.Groups,
        label = "Groups",
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups
    ),
    CHATS(
        route = WeFriendRoute.Chats,
        label = "Chats",
        selectedIcon = Icons.AutoMirrored.Filled.Send,
        unselectedIcon = Icons.AutoMirrored.Outlined.Send
    ),
    PLANS(
        route = WeFriendRoute.Plans,
        label = "Posts",
        selectedIcon = Icons.Filled.AddBox,
        unselectedIcon = Icons.Outlined.AddBox
    ),
    FAMILY(
        route = WeFriendRoute.Family,
        label = "Family",
        selectedIcon = Icons.Filled.Shield,
        unselectedIcon = Icons.Outlined.Shield
    ),
    COMPANION(
        route = WeFriendRoute.Companion,
        label = "Companion",
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder
    ),
    PROFILE(
        route = WeFriendRoute.Profile,
        label = "Profile",
        selectedIcon = Icons.Filled.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle
    ),
    PRIVACY(
        route = WeFriendRoute.Privacy,
        label = "Privacy",
        selectedIcon = Icons.Filled.Security,
        unselectedIcon = Icons.Outlined.Security
    )
}
