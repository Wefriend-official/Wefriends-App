package com.example.model

import kotlinx.serialization.Serializable

enum class AppThemeMode {
    DARK,
    LIGHT
}

enum class MapLayerMode {
    SATELLITE,
    STREET
}

enum class CallType {
    AUDIO,
    VIDEO
}

@Serializable
data class UserProfile(
    val name: String = "Your name",
    val age: String = "",
    val bio: String = "Tell people a little about yourself…",
    val interests: String = "Music, Movies",
    val photoUri: String = "",
    val coverUri: String = ""
)

data class StoryItem(
    val id: Long,
    val text: String,
    val photoUri: String = "",
    val timeLabel: String = "Just now",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val views: List<String> = listOf("Mira (sample viewer)", "Rohan (sample viewer)"),
    val isLiked: Boolean = false
)

data class NearbyPerson(
    val name: String,
    val age: Int,
    val dist: String,
    val emoji: String,
    val interest: String,
    val note: String = "",
    val isOnline: Boolean = true
)

data class ChatMessage(
    val id: Long = System.nanoTime(),
    val from: String,
    val text: String,
    val mine: Boolean,
    val imageUri: String = "",
    val reaction: String = "",
    val isCallLog: Boolean = false,
    val timestampLabel: String = "Now"
)

data class SocialGroup(
    val id: Long,
    val name: String,
    val desc: String,
    val icon: String,
    val members: Int,
    val joined: Boolean,
    val admin: Boolean = false,
    val messages: List<ChatMessage>
)

data class PrivateChat(
    val name: String,
    val emoji: String = "💬",
    val isOnline: Boolean = true,
    val activeStatus: String = "Active now",
    val messages: List<ChatMessage>
)

data class DatePlan(
    val id: Long,
    val title: String,
    val date: String,
    val time: String,
    val place: String,
    val note: String,
    val radiusKm: Int,
    val owner: String,
    val recipients: List<String>,
    val photoUri: String = "",
    val likesCount: Int = 0,
    val likedByMe: Boolean = false
)

data class CompanionListing(
    val name: String,
    val age: Int,
    val emoji: String,
    val interest: String,
    val pricePerDay: Int,
    val rating: Double,
    val reviews: Int
)

data class CompanionBooking(
    val name: String,
    val pricePerDay: Int,
    val date: String,
    val startTime: String,
    val completed: Boolean = false,
    val rated: Boolean = false
)

data class GeoCoordinates(
    val latitude: Double,
    val longitude: Double
)

data class ActiveCallState(
    val peerName: String,
    val peerEmoji: String,
    val callType: CallType,
    val chatIndex: Int? = null,
    val groupId: Long? = null,
    val elapsedSeconds: Int = 0,
    val isConnected: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val isVideoOn: Boolean = false,
    val isFrontCamera: Boolean = true
)

data class WeFriendUiState(
    val isAuthenticated: Boolean = false,
    val authEmail: String = "",
    val authStatusMessage: String = "",
    val isSendingLink: Boolean = false,
    val linkSentPendingVerify: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val profile: UserProfile = UserProfile(),
    val stories: List<StoryItem> = emptyList(),
    val currentGeo: GeoCoordinates? = null,
    val locationPermissionGranted: Boolean = false,
    val locationMessage: String = "",
    val locationOn: Boolean = false,
    val invisibleMode: Boolean = false,
    val discoveryRadiusKm: Int = 3,
    val mapLayerMode: MapLayerMode = MapLayerMode.SATELLITE,
    val samplePeople: List<NearbyPerson> = defaultSamplePeople(),
    val sentRequests: List<String> = emptyList(),
    val acceptedFriends: List<String> = emptyList(),
    val incomingRequests: List<NearbyPerson> = defaultIncomingRequests(),
    val groups: List<SocialGroup> = defaultGroups(),
    val privateChats: List<PrivateChat> = defaultPrivateChats(),
    val datePlans: List<DatePlan> = emptyList(),
    val familyNumbers: List<String> = emptyList(),
    val companions: List<CompanionListing> = defaultCompanions(),
    val companionBookings: List<CompanionBooking> = emptyList(),
    val activeCall: ActiveCallState? = null
)

fun defaultSamplePeople(): List<NearbyPerson> = listOf(
    NearbyPerson("Aarav", 21, "~450 m away", "🧑🏻", "Music · Cricket · Movies", "Listening to indie 🎧"),
    NearbyPerson("Sana", 20, "~800 m away", "👩🏽", "Books · Art · Coffee", "Coffee walk? ☕"),
    NearbyPerson("Kabir", 22, "~1.2 km away", "🧑🏽\u200D🦱", "Gaming · Football · Travel", "Weekend turf?")
)

fun defaultIncomingRequests(): List<NearbyPerson> = listOf(
    NearbyPerson("Mira", 20, "Friend request", "👩🏻", "Photography · Music", "Hey! Let's connect")
)

fun defaultGroups(): List<SocialGroup> = listOf(
    SocialGroup(
        id = 1L,
        name = "Weekend Cricket",
        desc = "Casual matches & cricket talk",
        icon = "🏏",
        members = 12,
        joined = false,
        messages = listOf(ChatMessage(from = "Rohan", text = "Sunday match ka plan?", mine = false, timestampLabel = "10m"))
    ),
    SocialGroup(
        id = 2L,
        name = "Music Lounge",
        desc = "Songs, playlists and new artists",
        icon = "🎧",
        members = 28,
        joined = true,
        messages = listOf(ChatMessage(from = "Nisha", text = "Anyone listening to indie today?", mine = false, timestampLabel = "4m"))
    )
)

fun defaultPrivateChats(): List<PrivateChat> = listOf(
    PrivateChat(
        name = "Mira",
        emoji = "👩🏻",
        isOnline = true,
        activeStatus = "Active now",
        messages = listOf(ChatMessage(from = "Mira", text = "Hey! Nice to meet you.", mine = false, timestampLabel = "2m"))
    )
)

fun defaultCompanions(): List<CompanionListing> = listOf(
    CompanionListing("Aanya", 21, "👩🏼", "Food spots · City walks", 850, 4.9, 31),
    CompanionListing("Mira", 22, "👩🏻", "Coffee · Museums · Conversation", 900, 4.8, 26),
    CompanionListing("Sana", 23, "👩🏽", "Art walks · Bookstores", 700, 4.6, 18)
)
