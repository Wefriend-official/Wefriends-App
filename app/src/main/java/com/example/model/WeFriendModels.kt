package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// --- Firestore DTO Models (Zero-Trust Parity, Default Values, @Keep, @DocumentId) ---

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val name: String = "WeFriend User",
    val age: Long = 0L,
    val bio: String = "",
    val interests: String = "Music, Coffee",
    val emoji: String = "😊",
    val note: String = "",
    val photoData: String? = null,
    val coverData: String? = null,
    val locationVisible: Boolean = false,
    val invisibleMode: Boolean = false,
    val discoveryRadiusKm: Long = 3L,
    val approxLat: Double? = null,
    val approxLon: Double? = null,
    val selfPhoneHash: String? = null,
    val blockedPhoneHashes: List<String> = emptyList(),
    val acceptedFriendUids: List<String> = emptyList(),
    val acceptedFriendNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsPrivateUserInfo(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val email: String? = null,
    val phoneNumber: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsFamilyContact(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val phoneNumber: String = "",
    val phoneHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsDiscoveryProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val name: String = "",
    val age: Long = 0L,
    val bio: String = "",
    val interests: String = "",
    val emoji: String = "😊",
    val note: String = "",
    val photoData: String? = null,
    val discoverable: Boolean = false,
    val online: Boolean = true,
    val approxLat: Double? = null,
    val approxLon: Double? = null,
    val selfPhoneHash: String? = null,
    val blockedPhoneHashes: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsFriendRequest(
    @DocumentId val docId: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromName: String = "",
    val fromAge: Long = 0L,
    val fromEmoji: String = "😊",
    val fromInterests: String = "",
    val fromNote: String = "",
    val toName: String = "",
    val toEmoji: String = "😊",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsPrivateChat(
    @DocumentId val docId: String = "",
    val participantUids: List<String> = emptyList(),
    val user1Uid: String = "",
    val user1Name: String = "",
    val user1Emoji: String = "💬",
    val user2Uid: String = "",
    val user2Name: String = "",
    val user2Emoji: String = "💬",
    val lastMessageText: String = "",
    val lastMessageSenderUid: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsChatMessage(
    @DocumentId val docId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val imageData: String? = null,
    val reaction: String = "",
    val callLog: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSocialGroup(
    @DocumentId val docId: String = "",
    val name: String = "",
    val desc: String = "",
    val icon: String = "👥",
    val adminUid: String = "",
    val memberUids: List<String> = emptyList(),
    val invitedHandles: List<String> = emptyList(),
    val memberCount: Long = 1L,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsPost(
    @DocumentId val docId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val title: String = "",
    val date: String = "",
    val time: String = "",
    val place: String = "",
    val note: String = "",
    val radiusKm: Long = 3L,
    val recipientUids: List<String> = emptyList(),
    val recipientNames: List<String> = emptyList(),
    val visibleToUids: List<String> = emptyList(),
    val likedByUids: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val photoData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStory(
    @DocumentId val docId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorEmoji: String = "✨",
    val text: String = "",
    val photoData: String? = null,
    val visibleToUids: List<String> = emptyList(),
    val likedByUids: List<String> = emptyList(),
    val viewerNames: List<String> = emptyList(),
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCompanion(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val name: String = "",
    val age: Long = 18L,
    val emoji: String = "✨",
    val interest: String = "",
    val pricePerDay: Long = 500L,
    val ratingSum: Long = 0L,
    val reviews: Long = 0L,
    val rating: Double = 0.0,
    val active: Boolean = true,
    val selfPhoneHash: String? = null,
    val blockedPhoneHashes: List<String> = emptyList(),
    val lastRatedBookingId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCompanionBooking(
    @DocumentId val docId: String = "",
    val renterUid: String = "",
    val renterName: String = "",
    val companionUid: String = "",
    val companionName: String = "",
    val participantUids: List<String> = emptyList(),
    val pricePerDay: Long = 500L,
    val date: String = "",
    val startTime: String = "",
    val status: String = "requested",
    val rated: Boolean = false,
    val ratingGiven: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCallSignaling(
    @DocumentId val docId: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val callerEmoji: String = "📞",
    val calleeUid: String = "",
    val calleeName: String = "",
    val calleeEmoji: String = "💬",
    val participantUids: List<String> = emptyList(),
    val callType: String = "AUDIO",
    val status: String = "ringing",
    val chatId: String = "",
    val groupId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- Domain & UI Models ---

data class UserProfile(
    val name: String = "",
    val age: String = "",
    val bio: String = "",
    val interests: String = "Music, Movies",
    val emoji: String = "😊",
    val note: String = "",
    val photoUri: String = "",
    val coverUri: String = ""
)

data class StoryItem(
    val docId: String,
    val authorUid: String,
    val authorName: String,
    val authorEmoji: String,
    val text: String,
    val photoUri: String = "",
    val timeLabel: String = "Just now",
    val createdAtMillis: Long = 0L,
    val views: List<String> = emptyList(),
    val isLiked: Boolean = false
)

data class NearbyPerson(
    val uid: String,
    val name: String,
    val age: Int,
    val dist: String,
    val emoji: String,
    val interest: String,
    val note: String = "",
    val photoUri: String = "",
    val isOnline: Boolean = true,
    val distanceKm: Double? = null
)

data class FriendRequestItem(
    val requestId: String,
    val fromUid: String,
    val toUid: String,
    val person: NearbyPerson
)

data class FriendContact(
    val uid: String,
    val name: String,
    val emoji: String,
    val requestId: String
)

data class ChatMessage(
    val docId: String,
    val senderUid: String,
    val from: String,
    val text: String,
    val mine: Boolean,
    val imageUri: String = "",
    val reaction: String = "",
    val isCallLog: Boolean = false,
    val timestampLabel: String = "Now",
    val createdAtMillis: Long = 0L
)

data class SocialGroup(
    val docId: String,
    val name: String,
    val desc: String,
    val icon: String,
    val adminUid: String,
    val memberUids: List<String>,
    val members: Int,
    val joined: Boolean,
    val admin: Boolean = false,
    val messages: List<ChatMessage> = emptyList()
)

data class PrivateChat(
    val chatId: String,
    val peerUid: String,
    val name: String,
    val emoji: String = "💬",
    val isOnline: Boolean = true,
    val activeStatus: String = "Active now",
    val lastMessagePreview: String = "",
    val messageCount: Int = 0,
    val updatedAtMillis: Long = 0L,
    val messages: List<ChatMessage> = emptyList()
)

data class DatePlan(
    val docId: String,
    val authorUid: String,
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
    val uid: String,
    val name: String,
    val age: Int,
    val emoji: String,
    val interest: String,
    val pricePerDay: Int,
    val rating: Double,
    val reviews: Int
)

data class CompanionBooking(
    val docId: String,
    val renterUid: String,
    val companionUid: String,
    val name: String,
    val pricePerDay: Int,
    val date: String,
    val startTime: String,
    val completed: Boolean = false,
    val rated: Boolean = false
)

data class FamilyContactItem(
    val docId: String,
    val phoneNumber: String,
    val phoneHash: String
)

data class GeoCoordinates(
    val latitude: Double,
    val longitude: Double
)

data class ActiveCallState(
    val callId: String = "",
    val peerName: String,
    val peerEmoji: String,
    val callType: CallType,
    val chatId: String? = null,
    val groupId: String? = null,
    val isIncoming: Boolean = false,
    val status: String = "ringing",
    val elapsedSeconds: Int = 0,
    val isConnected: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val isVideoOn: Boolean = false,
    val isFrontCamera: Boolean = true
)

data class WeFriendUiState(
    val currentUserId: String = "",
    val authEmail: String = "",
    val isLoading: Boolean = true,
    val errorBanner: String? = null,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val profile: UserProfile = UserProfile(),
    val ownPhoneNumber: String = "",
    val stories: List<StoryItem> = emptyList(),
    val friendStories: List<StoryItem> = emptyList(),
    val currentGeo: GeoCoordinates? = null,
    val locationPermissionGranted: Boolean = false,
    val locationMessage: String = "",
    val locationOn: Boolean = false,
    val invisibleMode: Boolean = false,
    val discoveryRadiusKm: Int = 3,
    val mapLayerMode: MapLayerMode = MapLayerMode.SATELLITE,
    val nearbyPeople: List<NearbyPerson> = emptyList(),
    val sentRequests: List<FriendRequestItem> = emptyList(),
    val incomingRequests: List<FriendRequestItem> = emptyList(),
    val acceptedFriends: List<FriendContact> = emptyList(),
    val groups: List<SocialGroup> = emptyList(),
    val activeGroupMessages: Map<String, List<ChatMessage>> = emptyMap(),
    val privateChats: List<PrivateChat> = emptyList(),
    val activePrivateMessages: Map<String, List<ChatMessage>> = emptyMap(),
    val datePlans: List<DatePlan> = emptyList(),
    val familyContacts: List<FamilyContactItem> = emptyList(),
    val companions: List<CompanionListing> = emptyList(),
    val companionBookings: List<CompanionBooking> = emptyList(),
    val activeCall: ActiveCallState? = null
)
