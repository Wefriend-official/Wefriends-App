package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.MapLayerMode
import com.example.model.NearbyPerson
import com.example.model.StoryItem
import com.example.model.WeFriendUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.NearbyMapCard
import com.example.ui.components.PersonCard
import com.example.ui.components.StoryViewerDialog
import com.example.ui.components.WeFriendEmptyState
import com.example.ui.components.WeFriendGhostButton
import com.example.ui.components.WeFriendMediaImage
import com.example.ui.components.WeFriendPrimaryButton
import com.example.ui.components.WeFriendSecondaryButton
import com.example.ui.components.WeFriendSectionCard
import com.example.ui.theme.LocalWeFriendColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    state: WeFriendUiState,
    onRequestLocationSuccess: (Double, Double) -> Unit,
    onRequestLocationError: (String) -> Unit,
    onSetRadius: (Int) -> Unit,
    onToggleVisibility: () -> Unit,
    onToggleInvisible: () -> Unit,
    onSelectMapLayer: (MapLayerMode) -> Unit,
    onRecenterMap: () -> Unit,
    onSendFriendRequest: (NearbyPerson) -> Unit,
    onToggleStoryLike: (StoryItem) -> Unit,
    onStoryViewed: (StoryItem) -> Unit,
    onOpenRequests: () -> Unit,
    onOpenProfileStories: () -> Unit
) {
    val palette = LocalWeFriendColors.current
    val context = LocalContext.current
    var showLocationConsentDialog by remember { mutableStateOf(false) }
    var activeStoryList by remember { mutableStateOf<List<StoryItem>>(emptyList()) }
    var activeStoryIndex by remember { mutableStateOf<Int?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            fetchDeviceLocation(
                context = context,
                onSuccess = onRequestLocationSuccess,
                onError = onRequestLocationError
            )
        } else {
            onRequestLocationError("Permission denied. Allow location for WeFriend in Android app settings.")
        }
    }

    val sentUidSet = remember(state.sentRequests) { state.sentRequests.map { it.toUid }.toSet() }
    val acceptedUidSet = remember(state.acceptedFriends) { state.acceptedFriends.map { it.uid }.toSet() }
    val incomingUidSet = remember(state.incomingRequests) { state.incomingRequests.map { it.fromUid }.toSet() }

    val visiblePeople = remember(state.nearbyPeople, sentUidSet, acceptedUidSet, incomingUidSet) {
        state.nearbyPeople.filter { person ->
            !sentUidSet.contains(person.uid) &&
                !acceptedUidSet.contains(person.uid) &&
                !incomingUidSet.contains(person.uid)
        }
    }

    val friendStoryAuthors = remember(state.friendStories) {
        state.friendStories.groupBy { it.authorUid }.values.toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Instagram Home Stories Tray
        item {
            LazyRow(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable {
                                if (state.stories.isNotEmpty()) {
                                    activeStoryList = state.stories
                                    activeStoryIndex = 0
                                } else {
                                    onOpenProfileStories()
                                }
                            }
                            .testTag("explore_your_story")
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (state.stories.isNotEmpty()) {
                                            Brush.linearGradient(palette.igGradient)
                                        } else {
                                            Brush.linearGradient(listOf(palette.line, palette.line))
                                        }
                                    )
                                    .padding(2.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(palette.surface2)
                                        .border(2.dp, palette.background, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.profile.photoUri.isNotBlank()) {
                                        WeFriendMediaImage(
                                            source = state.profile.photoUri,
                                            contentDescription = "Your story",
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Text(text = state.profile.emoji.ifBlank { "👤" }, fontSize = 24.sp)
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(palette.mint)
                                    .border(2.dp, palette.background, CircleShape)
                                    .clickable { onOpenProfileStories() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add story",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your story",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            maxLines = 1
                        )
                    }
                }

                items(friendStoryAuthors, key = { "story_author_${it.first().authorUid}" }) { authorStories ->
                    val lead = authorStories.first()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable {
                                activeStoryList = authorStories
                                activeStoryIndex = 0
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(palette.igGradient))
                                .padding(2.5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(palette.surface2)
                                    .border(2.dp, palette.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = lead.authorEmoji.ifBlank { "✨" }, fontSize = 25.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = lead.authorName,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item {
            WeFriendSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Nearby discovery",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text
                        )
                        Text(
                            text = state.locationMessage.ifBlank {
                                if (state.locationOn) "Location permission enabled"
                                else "Choose whether to use your location"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                    WeFriendPrimaryButton(
                        text = if (state.locationPermissionGranted) "Refresh" else "Use location",
                        onClick = { showLocationConsentDialog = true },
                        small = true,
                        modifier = Modifier.testTag("use_location_button")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Discovery radius: ${state.discoveryRadiusKm} km",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.muted
                )
                Slider(
                    value = state.discoveryRadiusKm.toFloat(),
                    onValueChange = { onSetRadius(it.roundToInt()) },
                    valueRange = 1f..5f,
                    steps = 3,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.mint,
                        activeTrackColor = palette.mint,
                        inactiveTrackColor = palette.surface3
                    ),
                    modifier = Modifier.testTag("discovery_radius_slider")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeFriendSecondaryButton(
                        text = if (state.locationOn) "Pause nearby visibility" else "Turn on nearby visibility",
                        onClick = onToggleVisibility,
                        small = true,
                        modifier = Modifier.testTag("toggle_nearby_visibility_button")
                    )
                    WeFriendGhostButton(
                        text = if (state.invisibleMode) "Turn off invisible mode" else "Enable invisible mode",
                        onClick = onToggleInvisible,
                        small = true,
                        modifier = Modifier.testTag("toggle_invisible_button")
                    )
                }
            }
        }

        item {
            NearbyMapCard(
                currentGeo = state.currentGeo,
                mapLayerMode = state.mapLayerMode,
                onSelectLayer = onSelectMapLayer,
                onRecenter = onRecenterMap,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Discover people",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text
                    )
                    Text(
                        text = "Within ${state.discoveryRadiusKm} km · Live profiles",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }
                WeFriendSecondaryButton(
                    text = "Requests (${state.incomingRequests.size})",
                    onClick = onOpenRequests,
                    small = true,
                    modifier = Modifier.testTag("open_requests_button")
                )
            }
        }

        if (state.locationOn && !state.invisibleMode) {
            if (visiblePeople.isEmpty()) {
                item {
                    WeFriendEmptyState(
                        message = "No other visible users are in your discovery radius right now. Ask friends to sign in and enable nearby visibility.",
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            } else {
                items(visiblePeople, key = { it.uid }) { person ->
                    PersonCard(
                        person = person,
                        actionLabel = "Connect",
                        isPrimaryAction = true,
                        onActionClick = { onSendFriendRequest(person) },
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            }
        } else {
            item {
                WeFriendEmptyState(
                    message = if (state.invisibleMode) {
                        "Invisible mode is on. Turn it off to appear in nearby discovery."
                    } else {
                        "Turn on nearby visibility to discover people nearby."
                    },
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
        }

        item {
            Text(
                text = "Exact coordinates are never displayed to other users. Only your coarse area (~1 km) is stored when visibility is enabled, and Family Centre rules hide matching family contacts mutually.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .padding(bottom = 12.dp)
            )
        }
    }

    activeStoryIndex?.let { idx ->
        if (activeStoryList.isNotEmpty()) {
            val safeIdx = idx.coerceIn(0, activeStoryList.lastIndex)
            StoryViewerDialog(
                stories = activeStoryList,
                activeIndex = safeIdx,
                fallbackAuthorName = state.profile.name,
                onSelectIndex = { activeStoryIndex = it },
                onToggleLike = onToggleStoryLike,
                onStoryViewed = onStoryViewed,
                onDismiss = { activeStoryIndex = null }
            )
        }
    }

    if (showLocationConsentDialog) {
        ConfirmActionDialog(
            title = "Location permission",
            message = "Use device location to center the map and match within your selected radius? Only your coarse area (~1 km) is stored when visibility is turned on.",
            confirmText = "Allow",
            onConfirm = {
                showLocationConsentDialog = false
                val hasCoarse = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                val hasFine = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (hasCoarse || hasFine) {
                    fetchDeviceLocation(
                        context = context,
                        onSuccess = onRequestLocationSuccess,
                        onError = onRequestLocationError
                    )
                } else {
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                }
            },
            onDismiss = { showLocationConsentDialog = false }
        )
    }
}

@SuppressLint("MissingPermission")
private fun fetchDeviceLocation(
    context: Context,
    onSuccess: (Double, Double) -> Unit,
    onError: (String) -> Unit
) {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (manager == null) {
        onError("Location service is unavailable on this device.")
        return
    }
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    val lastKnown: Location? = providers.firstNotNullOfOrNull { provider ->
        runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
    }
    if (lastKnown != null) {
        onSuccess(lastKnown.latitude, lastKnown.longitude)
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val activeProvider = providers.firstOrNull {
            runCatching { manager.isProviderEnabled(it) }.getOrDefault(false)
        }
        if (activeProvider == null) {
            onError("GPS/location unavailable. Turn on Android Location and retry.")
            return
        }
        runCatching {
            manager.getCurrentLocation(
                activeProvider,
                null,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                if (location != null) {
                    onSuccess(location.latitude, location.longitude)
                } else {
                    onError("Location request timed out. Retry outdoors or check GPS.")
                }
            }
        }.onFailure {
            onError("GPS/location unavailable. Turn on Android Location and retry.")
        }
    } else {
        onError("GPS/location unavailable. Turn on Android Location and retry.")
    }
}
