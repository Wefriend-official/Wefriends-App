package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.WeFriendUiState
import com.example.ui.components.CallOverlayDialog
import com.example.ui.components.WeFriendTopHeader
import com.example.ui.navigation.BottomNavTab
import com.example.ui.navigation.WeFriendRoute
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.CompanionScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FamilyScreen
import com.example.ui.screens.GroupChatScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.PrivateChatScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RequestsScreen
import com.example.ui.theme.LocalWeFriendColors
import com.example.viewmodel.WeFriendViewModel
import kotlinx.coroutines.delay

@Composable
fun WeFriendRoot(
    viewModel: WeFriendViewModel,
    state: WeFriendUiState,
    onLogout: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    var activeToast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { msg ->
            activeToast = msg
        }
    }

    LaunchedEffect(activeToast) {
        if (activeToast != null) {
            delay(2100L)
            activeToast = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        WeFriendAppShell(
            viewModel = viewModel,
            state = state,
            onLogout = onLogout
        )

        // Active Real-Time Audio / Video Call Overlay
        state.activeCall?.let { call ->
            CallOverlayDialog(
                call = call,
                onAcceptCall = viewModel::acceptCall,
                onDeclineCall = viewModel::declineCall,
                onToggleMute = viewModel::toggleCallMute,
                onToggleSpeaker = viewModel::toggleCallSpeaker,
                onToggleVideo = viewModel::toggleCallVideo,
                onFlipCamera = viewModel::flipCallCamera,
                onEndCall = viewModel::endCall
            )
        }

        // Non-blocking Firestore/Auth error banner
        AnimatedVisibility(
            visible = state.errorBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface2,
                border = BorderStroke(1.dp, palette.igRed.copy(alpha = 0.65f)),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.errorBanner.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.text,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = viewModel::dismissErrorBanner) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss error",
                            tint = palette.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Top floating toast
        AnimatedVisibility(
            visible = activeToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface2,
                border = BorderStroke(1.dp, palette.mint.copy(alpha = 0.5f)),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = activeToast.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.text,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun WeFriendAppShell(
    viewModel: WeFriendViewModel,
    state: WeFriendUiState,
    onLogout: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val isInDetailChat = currentDest?.hasRoute<WeFriendRoute.PrivateChat>() == true ||
        currentDest?.hasRoute<WeFriendRoute.GroupChat>() == true

    val selectedTab = when {
        currentDest?.hasRoute<WeFriendRoute.Groups>() == true ||
            currentDest?.hasRoute<WeFriendRoute.GroupChat>() == true -> BottomNavTab.GROUPS
        currentDest?.hasRoute<WeFriendRoute.Chats>() == true ||
            currentDest?.hasRoute<WeFriendRoute.PrivateChat>() == true -> BottomNavTab.CHATS
        currentDest?.hasRoute<WeFriendRoute.Plans>() == true -> BottomNavTab.PLANS
        currentDest?.hasRoute<WeFriendRoute.Family>() == true -> BottomNavTab.FAMILY
        currentDest?.hasRoute<WeFriendRoute.Companion>() == true -> BottomNavTab.COMPANION
        currentDest?.hasRoute<WeFriendRoute.Profile>() == true -> BottomNavTab.PROFILE
        currentDest?.hasRoute<WeFriendRoute.Privacy>() == true -> BottomNavTab.PRIVACY
        else -> BottomNavTab.EXPLORE
    }

    val navigateToTab: (BottomNavTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = palette.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (!isInDetailChat) {
                    WeFriendTopHeader(
                        incomingRequestsCount = state.incomingRequests.size,
                        unreadChatsCount = state.privateChats.size,
                        onOpenRequests = { navController.navigate(WeFriendRoute.Requests) },
                        onOpenChats = { navigateToTab(BottomNavTab.CHATS) },
                        onLogout = onLogout,
                        modifier = Modifier.statusBarsPadding()
                    )
                } else {
                    Spacer(modifier = Modifier.statusBarsPadding())
                }
            },
            bottomBar = {
                if (!useNavigationRail && !isInDetailChat) {
                    WeFriendBottomBar(
                        selectedTab = selectedTab,
                        onSelectTab = navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    WeFriendNavigationRail(
                        selectedTab = selectedTab,
                        onSelectTab = navigateToTab
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = WeFriendRoute.Explore,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    composable<WeFriendRoute.Explore> {
                        ExploreScreen(
                            state = state,
                            onRequestLocationSuccess = viewModel::onLocationUpdated,
                            onRequestLocationError = viewModel::onLocationError,
                            onSetRadius = viewModel::setDiscoveryRadius,
                            onToggleVisibility = viewModel::toggleNearbyVisibility,
                            onToggleInvisible = viewModel::toggleInvisibleMode,
                            onSelectMapLayer = viewModel::setMapLayer,
                            onRecenterMap = {
                                if (state.currentGeo == null) {
                                    viewModel.showInfoToast("Enable location first to center the map")
                                } else {
                                    viewModel.showInfoToast("Map centered on your location")
                                }
                            },
                            onSendFriendRequest = viewModel::sendFriendRequest,
                            onToggleStoryLike = viewModel::toggleStoryLike,
                            onStoryViewed = viewModel::markStoryViewed,
                            onOpenRequests = { navController.navigate(WeFriendRoute.Requests) },
                            onOpenProfileStories = { navigateToTab(BottomNavTab.PROFILE) }
                        )
                    }

                    composable<WeFriendRoute.Requests> {
                        RequestsScreen(
                            state = state,
                            onAcceptRequest = viewModel::acceptFriendRequest,
                            onDeclineRequest = viewModel::declineFriendRequest,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<WeFriendRoute.Groups> {
                        GroupsScreen(
                            state = state,
                            onCreateGroup = viewModel::createGroup,
                            onJoinGroup = viewModel::joinGroup,
                            onOpenGroup = { groupId ->
                                navController.navigate(WeFriendRoute.GroupChat(groupId))
                            },
                            onLeaveGroup = viewModel::leaveGroup,
                            onDeleteGroup = viewModel::deleteGroup,
                            onInviteToGroup = viewModel::inviteToGroup,
                            onShowToast = viewModel::showInfoToast
                        )
                    }

                    composable<WeFriendRoute.GroupChat> { entry ->
                        val args = entry.toRoute<WeFriendRoute.GroupChat>()
                        LaunchedEffect(args.groupId) {
                            viewModel.openGroupChat(args.groupId)
                        }
                        val group = state.groups.find { it.docId == args.groupId }
                        GroupChatScreen(
                            group = group,
                            onSendMessage = viewModel::sendGroupMessage,
                            onSendPhoto = viewModel::sendGroupPhotoMessage,
                            onStartGroupCall = { g, callType ->
                                viewModel.startCall(
                                    peerUid = g.adminUid,
                                    peerName = g.name,
                                    peerEmoji = g.icon,
                                    participantUids = g.memberUids,
                                    callType = callType,
                                    groupId = g.docId
                                )
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<WeFriendRoute.Chats> {
                        ChatsScreen(
                            state = state,
                            onOpenPrivateChat = { chatId ->
                                navController.navigate(WeFriendRoute.PrivateChat(chatId))
                            },
                            onStartCall = { chat, callType ->
                                viewModel.startCall(
                                    peerUid = chat.peerUid,
                                    peerName = chat.name,
                                    peerEmoji = chat.emoji,
                                    participantUids = listOf(state.currentUserId, chat.peerUid),
                                    callType = callType,
                                    chatId = chat.chatId
                                )
                            },
                            onDeletePrivateChat = viewModel::deletePrivateChat,
                            onRemoveFriend = viewModel::removeFriend,
                            onUpdateDirectNote = viewModel::updateDirectNote,
                            onOpenRequests = { navController.navigate(WeFriendRoute.Requests) }
                        )
                    }

                    composable<WeFriendRoute.PrivateChat> { entry ->
                        val args = entry.toRoute<WeFriendRoute.PrivateChat>()
                        LaunchedEffect(args.chatId) {
                            viewModel.openPrivateChat(args.chatId)
                        }
                        val chat = state.privateChats.find { it.chatId == args.chatId }
                        PrivateChatScreen(
                            chat = chat,
                            onSendMessage = { text -> viewModel.sendPrivateMessage(args.chatId, text) },
                            onSendPhoto = { uri -> viewModel.sendPrivatePhotoMessage(args.chatId, uri) },
                            onToggleReaction = { msgId -> viewModel.togglePrivateMessageReaction(args.chatId, msgId) },
                            onDeleteMessage = { msgId -> viewModel.deletePrivateMessage(args.chatId, msgId) },
                            onStartCall = { callType ->
                                if (chat != null) {
                                    viewModel.startCall(
                                        peerUid = chat.peerUid,
                                        peerName = chat.name,
                                        peerEmoji = chat.emoji,
                                        participantUids = listOf(state.currentUserId, chat.peerUid),
                                        callType = callType,
                                        chatId = chat.chatId
                                    )
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<WeFriendRoute.Plans> {
                        PlansScreen(
                            state = state,
                            onSetRadius = viewModel::setDiscoveryRadius,
                            onSendPlan = viewModel::sendDatePlan,
                            onTogglePlanLike = viewModel::togglePlanLike,
                            onShowToast = viewModel::showInfoToast
                        )
                    }

                    composable<WeFriendRoute.Family> {
                        FamilyScreen(
                            state = state,
                            onSaveOwnPhone = viewModel::saveOwnPhoneNumber,
                            onAddFamilyNumber = viewModel::addFamilyNumber,
                            onRemoveFamilyNumber = viewModel::removeFamilyNumber
                        )
                    }

                    composable<WeFriendRoute.Companion> {
                        CompanionScreen(
                            state = state,
                            onRequestBooking = viewModel::requestCompanionBooking,
                            onCompleteBooking = viewModel::completeBooking,
                            onRateBooking = viewModel::rateCompanionBooking,
                            onCreateListing = viewModel::createCompanionListing
                        )
                    }

                    composable<WeFriendRoute.Profile> {
                        ProfileScreen(
                            state = state,
                            onSelectTheme = viewModel::setTheme,
                            onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                            onClearProfilePhoto = viewModel::clearProfilePhoto,
                            onUpdateCoverPhoto = viewModel::updateCoverPhoto,
                            onClearCoverPhoto = viewModel::clearCoverPhoto,
                            onSaveProfile = viewModel::saveProfile,
                            onAddTextStory = viewModel::addTextStory,
                            onAddPhotoStory = viewModel::addPhotoStory,
                            onDeleteStory = viewModel::deleteStory,
                            onToggleStoryLike = viewModel::toggleStoryLike,
                            onShowToast = viewModel::showInfoToast
                        )
                    }

                    composable<WeFriendRoute.Privacy> {
                        PrivacyScreen(
                            state = state,
                            onToggleVisibility = viewModel::toggleNearbyVisibility,
                            onToggleInvisible = viewModel::toggleInvisibleMode,
                            onClearSessionLocation = viewModel::clearSessionLocation,
                            onOpenFamilyCentre = { navigateToTab(BottomNavTab.FAMILY) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeFriendBottomBar(
    selectedTab: BottomNavTab,
    onSelectTab: (BottomNavTab) -> Unit
) {
    val palette = LocalWeFriendColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.navBg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = palette.line, thickness = 0.5.dp)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(BottomNavTab.entries) { tab ->
                val active = tab == selectedTab
                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 5.dp, horizontal = 4.dp)
                        .testTag("nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = if (active) palette.text else palette.navInactiveText,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            letterSpacing = 0.sp
                        ),
                        color = if (active) palette.text else palette.navInactiveText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun WeFriendNavigationRail(
    selectedTab: BottomNavTab,
    onSelectTab: (BottomNavTab) -> Unit
) {
    val palette = LocalWeFriendColors.current
    NavigationRail(
        containerColor = palette.navBg,
        modifier = Modifier
            .fillMaxHeight()
            .navigationBarsPadding()
            .border(0.5.dp, palette.line)
            .verticalScroll(rememberScrollState())
    ) {
        BottomNavTab.entries.forEach { tab ->
            val active = tab == selectedTab
            NavigationRailItem(
                selected = active,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = palette.text,
                    selectedTextColor = palette.text,
                    indicatorColor = palette.navActiveBg,
                    unselectedIconColor = palette.navInactiveText,
                    unselectedTextColor = palette.navInactiveText
                ),
                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
            )
        }
    }
}
