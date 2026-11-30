package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.WeFriendPreferences
import com.example.data.WeFriendRepository
import com.example.data.formatDistanceLabel
import com.example.data.haversineDistanceKm
import com.example.data.unwrapFirestoreMessage
import com.example.model.ActiveCallState
import com.example.model.AppThemeMode
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.CompanionBooking
import com.example.model.CompanionListing
import com.example.model.DatePlan
import com.example.model.FamilyContactItem
import com.example.model.FriendContact
import com.example.model.FriendRequestItem
import com.example.model.FsCallSignaling
import com.example.model.FsCompanion
import com.example.model.FsCompanionBooking
import com.example.model.FsDiscoveryProfile
import com.example.model.FsFamilyContact
import com.example.model.FsFriendRequest
import com.example.model.FsPost
import com.example.model.FsPrivateChat
import com.example.model.FsSocialGroup
import com.example.model.FsStory
import com.example.model.FsUserProfile
import com.example.model.GeoCoordinates
import com.example.model.MapLayerMode
import com.example.model.NearbyPerson
import com.example.model.PrivateChat
import com.example.model.SocialGroup
import com.example.model.StoryItem
import com.example.model.UserProfile
import com.example.model.WeFriendUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WeFriendViewModel(
    private val repository: WeFriendRepository,
    private val preferences: WeFriendPreferences,
    private val currentUserId: String,
    private val initialDisplayName: String?,
    private val initialEmail: String?,
    private val encodeMedia: suspend (Uri) -> String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WeFriendUiState(
            currentUserId = currentUserId,
            authEmail = initialEmail.orEmpty(),
            isLoading = true
        )
    )
    val uiState: StateFlow<WeFriendUiState> = _uiState.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private var myUserDoc: FsUserProfile = FsUserProfile(
        userId = currentUserId,
        name = initialDisplayName?.trim()?.take(50).orEmpty().ifBlank { "WeFriend User" }
    )
    private var rawDiscoveryProfiles: List<FsDiscoveryProfile> = emptyList()
    private var rawFriendRequests: List<FsFriendRequest> = emptyList()
    private var rawPrivateChats: List<FsPrivateChat> = emptyList()
    private var rawGroups: List<FsSocialGroup> = emptyList()
    private var rawPosts: List<FsPost> = emptyList()
    private var rawStories: List<FsStory> = emptyList()
    private var rawCompanions: List<FsCompanion> = emptyList()
    private var rawBookings: List<FsCompanionBooking> = emptyList()
    private var rawFamilyContacts: List<FsFamilyContact> = emptyList()

    private var activePrivateChatId: String? = null
    private var privateMessagesJob: Job? = null
    private var activeGroupChatId: String? = null
    private var groupMessagesJob: Job? = null
    private var callTimerJob: Job? = null
    private var radiusSyncJob: Job? = null
    private var lastHandledCallStatus: String? = null

    private val timeFormatter = SimpleDateFormat("h:mm a", Locale.US)

    init {
        viewModelScope.launch {
            preferences.themeFlow.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }

        viewModelScope.launch {
            val initResult = repository.ensureUserInitialized(
                uid = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail
            )
            initResult.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorBanner = unwrapFirestoreMessage(err)
                    )
                }
            }
            startObservers()
        }
    }

    private fun startObservers() {
        viewModelScope.launch {
            repository.observeMyUser(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { fsUser ->
                    if (fsUser != null) {
                        myUserDoc = fsUser
                    }
                    recomputeCombinedState(markLoaded = true)
                }
        }

        viewModelScope.launch {
            repository.observeMyPrivateInfo(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { info ->
                    _uiState.update {
                        it.copy(
                            authEmail = info?.email ?: initialEmail.orEmpty(),
                            ownPhoneNumber = info?.phoneNumber.orEmpty()
                        )
                    }
                }
        }

        viewModelScope.launch {
            repository.observeFamilyContacts(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { contacts ->
                    rawFamilyContacts = contacts
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observeDiscoveryProfiles(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { profiles ->
                    rawDiscoveryProfiles = profiles
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observeFriendRequests(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { reqs ->
                    rawFriendRequests = reqs
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observePrivateChats(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { chats ->
                    rawPrivateChats = chats
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observeGroups(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { groups ->
                    rawGroups = groups
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observePosts(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { posts ->
                    rawPosts = posts
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observeStories(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { stories ->
                    rawStories = stories
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observeCompanions(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { listings ->
                    rawCompanions = listings
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observeCompanionBookings(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { bookings ->
                    rawBookings = bookings
                    recomputeCombinedState()
                }
        }

        viewModelScope.launch {
            repository.observeCalls(currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { calls ->
                    syncIncomingOrActiveCall(calls)
                }
        }
    }

    private fun handleStreamFailure(error: Throwable) {
        if (error is CancellationException) throw error
        _uiState.update {
            it.copy(
                isLoading = false,
                errorBanner = unwrapFirestoreMessage(error)
            )
        }
    }

    private fun isFamilyBlocked(otherSelfPhoneHash: String?, otherBlockedHashes: List<String>): Boolean {
        val myBlocked = myUserDoc.blockedPhoneHashes
        val mySelfHash = myUserDoc.selfPhoneHash
        val blockedByMe = !otherSelfPhoneHash.isNullOrBlank() && myBlocked.contains(otherSelfPhoneHash)
        val blockedByOther = !mySelfHash.isNullOrBlank() && otherBlockedHashes.contains(mySelfHash)
        return blockedByMe || blockedByOther
    }

    private fun recomputeCombinedState(markLoaded: Boolean = false) {
        val currentState = _uiState.value
        val radiusKm = myUserDoc.discoveryRadiusKm.toInt().coerceIn(1, 5)
        val myLat = currentState.currentGeo?.latitude ?: myUserDoc.approxLat
        val myLon = currentState.currentGeo?.longitude ?: myUserDoc.approxLon

        val discoveryMap = rawDiscoveryProfiles.associateBy { it.userId }

        val acceptedReqs = rawFriendRequests.filter { it.status == "accepted" }
        val acceptedFriends = acceptedReqs.mapNotNull { req ->
            val peerUid = if (req.fromUid == currentUserId) req.toUid else req.fromUid
            if (peerUid == currentUserId) return@mapNotNull null
            val peerName = if (req.fromUid == currentUserId) req.toName else req.fromName
            val peerEmoji = if (req.fromUid == currentUserId) req.toEmoji else req.fromEmoji
            FriendContact(
                uid = peerUid,
                name = peerName.ifBlank { "Friend" },
                emoji = peerEmoji.ifBlank { "💬" },
                requestId = req.docId
            )
        }.distinctBy { it.uid }

        val acceptedUidSet = acceptedFriends.map { it.uid }.toSet()

        val sentRequests = rawFriendRequests
            .filter { it.fromUid == currentUserId && it.status == "pending" }
            .map { req ->
                FriendRequestItem(
                    requestId = req.docId,
                    fromUid = req.fromUid,
                    toUid = req.toUid,
                    person = NearbyPerson(
                        uid = req.toUid,
                        name = req.toName.ifBlank { "Friend" },
                        age = 0,
                        dist = "Pending",
                        emoji = req.toEmoji.ifBlank { "💬" },
                        interest = ""
                    )
                )
            }

        val incomingRequests = rawFriendRequests
            .filter { it.toUid == currentUserId && it.status == "pending" }
            .map { req ->
                FriendRequestItem(
                    requestId = req.docId,
                    fromUid = req.fromUid,
                    toUid = req.toUid,
                    person = NearbyPerson(
                        uid = req.fromUid,
                        name = req.fromName.ifBlank { "Friend" },
                        age = req.fromAge.toInt(),
                        dist = "Wants to connect",
                        emoji = req.fromEmoji.ifBlank { "😊" },
                        interest = req.fromInterests,
                        note = req.fromNote
                    )
                )
            }

        val nearbyPeople = rawDiscoveryProfiles
            .asSequence()
            .filter { it.userId != currentUserId && it.discoverable }
            .filter { !isFamilyBlocked(it.selfPhoneHash, it.blockedPhoneHashes) }
            .mapNotNull { profile ->
                val distance = if (myLat != null && myLon != null && profile.approxLat != null && profile.approxLon != null) {
                    haversineDistanceKm(myLat, myLon, profile.approxLat, profile.approxLon)
                } else {
                    null
                }
                if (distance != null && distance > radiusKm + 0.6) {
                    return@mapNotNull null
                }
                NearbyPerson(
                    uid = profile.userId,
                    name = profile.name.ifBlank { "Member" },
                    age = profile.age.toInt(),
                    dist = distance?.let(::formatDistanceLabel) ?: "Nearby area",
                    emoji = profile.emoji.ifBlank { "😊" },
                    interest = profile.interests.ifBlank { "Friendly · Nearby" },
                    note = profile.note,
                    photoUri = profile.photoData.orEmpty(),
                    isOnline = profile.online,
                    distanceKm = distance
                )
            }
            .sortedWith(compareBy<NearbyPerson> { it.distanceKm ?: Double.MAX_VALUE }.thenBy { it.name })
            .toList()

        val privateChats = rawPrivateChats.map { chat ->
            val isUser1 = chat.user1Uid == currentUserId
            val peerUid = if (isUser1) chat.user2Uid else chat.user1Uid
            val peerName = (if (isUser1) chat.user2Name else chat.user1Name).ifBlank { "Friend" }
            val peerEmoji = (if (isUser1) chat.user2Emoji else chat.user1Emoji).ifBlank { "💬" }
            val peerOnline = discoveryMap[peerUid]?.online ?: true
            val cachedMsgs = currentState.activePrivateMessages[chat.docId].orEmpty()
            PrivateChat(
                chatId = chat.docId,
                peerUid = peerUid,
                name = peerName,
                emoji = peerEmoji,
                isOnline = peerOnline,
                activeStatus = if (peerOnline) "Active now" else "Offline",
                lastMessagePreview = chat.lastMessageText,
                messageCount = chat.messageCount.toInt(),
                updatedAtMillis = chat.updatedAt?.toDate()?.time ?: 0L,
                messages = cachedMsgs
            )
        }.sortedByDescending { it.messageCount }

        val groups = rawGroups.map { grp ->
            val cachedMsgs = currentState.activeGroupMessages[grp.docId].orEmpty()
            SocialGroup(
                docId = grp.docId,
                name = grp.name,
                desc = grp.desc,
                icon = grp.icon.ifBlank { "👥" },
                adminUid = grp.adminUid,
                memberUids = grp.memberUids,
                members = grp.memberCount.toInt(),
                joined = grp.memberUids.contains(currentUserId),
                admin = grp.adminUid == currentUserId,
                messages = cachedMsgs
            )
        }

        val posts = rawPosts.map { post ->
            DatePlan(
                docId = post.docId,
                authorUid = post.authorUid,
                title = post.title,
                date = post.date,
                time = post.time,
                place = post.place,
                note = post.note,
                radiusKm = post.radiusKm.toInt(),
                owner = post.authorName,
                recipients = post.recipientNames,
                photoUri = post.photoData.orEmpty(),
                likesCount = post.likesCount.toInt(),
                likedByMe = post.likedByUids.contains(currentUserId)
            )
        }

        val nowMillis = System.currentTimeMillis()
        val mappedStories = rawStories
            .filter { it.expiresAtMillis == 0L || it.expiresAtMillis > nowMillis }
            .map { story ->
                val createdMs = story.createdAt?.toDate()?.time ?: 0L
                StoryItem(
                    docId = story.docId,
                    authorUid = story.authorUid,
                    authorName = story.authorName.ifBlank { "Member" },
                    authorEmoji = story.authorEmoji.ifBlank { "✨" },
                    text = story.text,
                    photoUri = story.photoData.orEmpty(),
                    timeLabel = formatRelativeLabel(createdMs),
                    createdAtMillis = createdMs,
                    views = story.viewerNames,
                    isLiked = story.likedByUids.contains(currentUserId)
                )
            }

        val myStories = mappedStories.filter { it.authorUid == currentUserId }
        val friendStories = mappedStories.filter {
            it.authorUid != currentUserId && acceptedUidSet.contains(it.authorUid)
        }

        val companions = rawCompanions
            .filter { it.active && !isFamilyBlocked(it.selfPhoneHash, it.blockedPhoneHashes) }
            .map { comp ->
                CompanionListing(
                    uid = comp.userId,
                    name = comp.name,
                    age = comp.age.toInt(),
                    emoji = comp.emoji.ifBlank { "✨" },
                    interest = comp.interest,
                    pricePerDay = comp.pricePerDay.toInt(),
                    rating = comp.rating,
                    reviews = comp.reviews.toInt()
                )
            }
            .sortedByDescending { it.rating }

        val bookings = rawBookings.map { booking ->
            val displayName = if (booking.renterUid == currentUserId) {
                booking.companionName
            } else {
                "${booking.companionName} (for ${booking.renterName})"
            }
            CompanionBooking(
                docId = booking.docId,
                renterUid = booking.renterUid,
                companionUid = booking.companionUid,
                name = displayName,
                pricePerDay = booking.pricePerDay.toInt(),
                date = booking.date,
                startTime = booking.startTime,
                completed = booking.status == "completed",
                rated = booking.rated
            )
        }

        val familyContacts = rawFamilyContacts.map {
            FamilyContactItem(
                docId = it.docId,
                phoneNumber = it.phoneNumber,
                phoneHash = it.phoneHash
            )
        }

        val userProfile = UserProfile(
            name = myUserDoc.name,
            age = if (myUserDoc.age > 0L) myUserDoc.age.toString() else "",
            bio = myUserDoc.bio,
            interests = myUserDoc.interests,
            emoji = myUserDoc.emoji.ifBlank { "😊" },
            note = myUserDoc.note,
            photoUri = myUserDoc.photoData.orEmpty(),
            coverUri = myUserDoc.coverData.orEmpty()
        )

        _uiState.update { prev ->
            prev.copy(
                isLoading = if (markLoaded) false else prev.isLoading,
                profile = userProfile,
                locationOn = myUserDoc.locationVisible,
                invisibleMode = myUserDoc.invisibleMode,
                discoveryRadiusKm = radiusKm,
                stories = myStories,
                friendStories = friendStories,
                nearbyPeople = nearbyPeople,
                sentRequests = sentRequests,
                incomingRequests = incomingRequests,
                acceptedFriends = acceptedFriends,
                groups = groups,
                privateChats = privateChats,
                datePlans = posts,
                familyContacts = familyContacts,
                companions = companions,
                companionBookings = bookings
            )
        }
    }

    private fun syncIncomingOrActiveCall(calls: List<FsCallSignaling>) {
        val now = System.currentTimeMillis()
        val liveCall = calls.firstOrNull { call ->
            val ageOk = call.createdAt == null || (now - call.createdAt.toDate().time) < 15 * 60 * 1000L
            ageOk && (call.status == "ringing" || call.status == "connected")
        }

        if (liveCall == null) {
            val localActive = _uiState.value.activeCall
            if (localActive != null && localActive.callId.isNotBlank()) {
                val matchingEnded = calls.firstOrNull { it.docId == localActive.callId }
                if (matchingEnded != null && (matchingEnded.status == "ended" || matchingEnded.status == "declined")) {
                    callTimerJob?.cancel()
                    callTimerJob = null
                    lastHandledCallStatus = matchingEnded.status
                    _uiState.update { it.copy(activeCall = null) }
                    toast(if (matchingEnded.status == "declined") "Call declined" else "Call ended")
                }
            }
            return
        }

        val isIncoming = liveCall.callerUid != currentUserId
        val peerName = if (isIncoming) liveCall.callerName else liveCall.calleeName
        val peerEmoji = if (isIncoming) liveCall.callerEmoji else liveCall.calleeEmoji
        val callType = if (liveCall.callType == CallType.VIDEO.name) CallType.VIDEO else CallType.AUDIO
        val isConnected = liveCall.status == "connected"

        val currentActive = _uiState.value.activeCall
        if (currentActive == null || currentActive.callId == liveCall.docId || currentActive.callId.isBlank()) {
            _uiState.update {
                it.copy(
                    activeCall = ActiveCallState(
                        callId = liveCall.docId,
                        peerName = peerName,
                        peerEmoji = peerEmoji,
                        callType = callType,
                        chatId = liveCall.chatId.ifBlank { null },
                        groupId = liveCall.groupId.ifBlank { null },
                        isIncoming = isIncoming,
                        status = liveCall.status,
                        elapsedSeconds = currentActive?.takeIf { c -> c.callId == liveCall.docId }?.elapsedSeconds ?: 0,
                        isConnected = isConnected,
                        isMuted = currentActive?.isMuted ?: false,
                        isSpeakerOn = currentActive?.isSpeakerOn ?: (callType == CallType.VIDEO),
                        isVideoOn = currentActive?.isVideoOn ?: (callType == CallType.VIDEO),
                        isFrontCamera = currentActive?.isFrontCamera ?: true
                    )
                )
            }
            if (isConnected && lastHandledCallStatus != "${liveCall.docId}_connected") {
                lastHandledCallStatus = "${liveCall.docId}_connected"
                startLocalCallTimer()
            }
        }
    }

    private fun startLocalCallTimer() {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _uiState.update { state ->
                    state.activeCall?.let { call ->
                        if (call.isConnected) {
                            state.copy(activeCall = call.copy(elapsedSeconds = call.elapsedSeconds + 1))
                        } else {
                            state
                        }
                    } ?: state
                }
            }
        }
    }

    private fun toast(message: String) {
        _toastMessages.tryEmit(message)
    }

    fun dismissErrorBanner() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun showInfoToast(message: String) {
        toast(message)
    }

    private fun handleFailure(error: Throwable, fallbackMessage: String? = null) {
        if (error is CancellationException) throw error
        val message = fallbackMessage ?: unwrapFirestoreMessage(error)
        _uiState.update { it.copy(errorBanner = message) }
        toast(message)
    }

    // --- Theme ---
    fun setTheme(mode: AppThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
            _uiState.update { it.copy(themeMode = mode) }
            toast(
                if (mode == AppThemeMode.LIGHT) "Instagram Light theme enabled"
                else "Instagram Dark theme enabled"
            )
        }
    }

    // --- Discovery & Location ---
    fun setDiscoveryRadius(radiusKm: Int) {
        val clamped = radiusKm.coerceIn(1, 5)
        _uiState.update { it.copy(discoveryRadiusKm = clamped) }
        radiusSyncJob?.cancel()
        radiusSyncJob = viewModelScope.launch {
            delay(350L)
            val state = _uiState.value
            repository.updateDiscoverySettings(
                uid = currentUserId,
                locationVisible = state.locationOn,
                invisibleMode = state.invisibleMode,
                radiusKm = clamped
            ).onFailure { handleFailure(it) }
        }
    }

    fun toggleNearbyVisibility() {
        val next = !_uiState.value.locationOn
        viewModelScope.launch {
            repository.updateDiscoverySettings(
                uid = currentUserId,
                locationVisible = next,
                invisibleMode = _uiState.value.invisibleMode,
                radiusKm = _uiState.value.discoveryRadiusKm
            ).onSuccess {
                toast(if (next) "Nearby visibility enabled" else "Nearby visibility paused")
            }.onFailure { handleFailure(it) }
        }
    }

    fun toggleInvisibleMode() {
        val next = !_uiState.value.invisibleMode
        viewModelScope.launch {
            repository.updateDiscoverySettings(
                uid = currentUserId,
                locationVisible = _uiState.value.locationOn,
                invisibleMode = next,
                radiusKm = _uiState.value.discoveryRadiusKm
            ).onSuccess {
                toast(if (next) "Invisible mode enabled" else "Invisible mode off")
            }.onFailure { handleFailure(it) }
        }
    }

    fun setMapLayer(mode: MapLayerMode) {
        _uiState.update { it.copy(mapLayerMode = mode) }
    }

    fun onLocationUpdated(latitude: Double, longitude: Double) {
        _uiState.update {
            it.copy(
                currentGeo = GeoCoordinates(latitude, longitude),
                locationPermissionGranted = true,
                locationMessage = "Area updated. Only coarse area (~1 km) is stored for nearby range matching."
            )
        }
        viewModelScope.launch {
            repository.updateDiscoverySettings(
                uid = currentUserId,
                locationVisible = true,
                invisibleMode = _uiState.value.invisibleMode,
                radiusKm = _uiState.value.discoveryRadiusKm,
                approxLat = latitude,
                approxLon = longitude
            ).onSuccess {
                toast("Location updated for nearby discovery")
            }.onFailure { handleFailure(it) }
        }
    }

    fun onLocationError(reason: String) {
        _uiState.update {
            it.copy(
                locationPermissionGranted = false,
                locationMessage = reason
            )
        }
        toast(reason)
    }

    fun clearSessionLocation() {
        _uiState.update {
            it.copy(
                currentGeo = null,
                locationPermissionGranted = false,
                locationMessage = "Location cleared."
            )
        }
        viewModelScope.launch {
            repository.updateDiscoverySettings(
                uid = currentUserId,
                locationVisible = false,
                invisibleMode = _uiState.value.invisibleMode,
                radiusKm = _uiState.value.discoveryRadiusKm,
                clearCoords = true
            ).onSuccess {
                toast("Location cleared")
            }.onFailure { handleFailure(it) }
        }
    }

    // --- Friend Requests ---
    fun sendFriendRequest(person: NearbyPerson) {
        viewModelScope.launch {
            repository.sendFriendRequest(
                uid = currentUserId,
                myUser = myUserDoc,
                target = person
            ).onSuccess {
                toast("Friend request sent to ${person.name}")
            }.onFailure { handleFailure(it) }
        }
    }

    fun acceptFriendRequest(requestItem: FriendRequestItem) {
        val fsReq = rawFriendRequests.firstOrNull { it.docId == requestItem.requestId } ?: return
        viewModelScope.launch {
            repository.acceptFriendRequest(
                uid = currentUserId,
                req = fsReq,
                myUser = myUserDoc
            ).onSuccess {
                toast("Connection accepted")
            }.onFailure { handleFailure(it) }
        }
    }

    fun declineFriendRequest(requestItem: FriendRequestItem) {
        viewModelScope.launch {
            repository.declineFriendRequest(
                uid = currentUserId,
                requestId = requestItem.requestId
            ).onSuccess {
                toast("Request declined")
            }.onFailure { handleFailure(it) }
        }
    }

    // --- Scoped Chat & Group Message Streams ---
    fun openPrivateChat(chatId: String) {
        if (activePrivateChatId == chatId && privateMessagesJob?.isActive == true) return
        activePrivateChatId = chatId
        privateMessagesJob?.cancel()
        privateMessagesJob = viewModelScope.launch {
            repository.observeChatMessages(chatId, currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { msgs ->
                    val mapped = msgs.map { m ->
                        val createdMs = m.createdAt?.toDate()?.time ?: 0L
                        ChatMessage(
                            docId = m.docId,
                            senderUid = m.senderUid,
                            from = if (m.senderUid == currentUserId) "You" else m.senderName,
                            text = m.text,
                            mine = m.senderUid == currentUserId,
                            imageUri = m.imageData.orEmpty(),
                            reaction = m.reaction,
                            isCallLog = m.callLog,
                            timestampLabel = if (createdMs > 0L) timeFormatter.format(Date(createdMs)) else "Now",
                            createdAtMillis = createdMs
                        )
                    }
                    _uiState.update { state ->
                        val nextMap = state.activePrivateMessages + (chatId to mapped)
                        state.copy(
                            activePrivateMessages = nextMap,
                            privateChats = state.privateChats.map { c ->
                                if (c.chatId == chatId) c.copy(messages = mapped) else c
                            }
                        )
                    }
                }
        }
    }

    fun openGroupChat(groupId: String) {
        if (activeGroupChatId == groupId && groupMessagesJob?.isActive == true) return
        activeGroupChatId = groupId
        groupMessagesJob?.cancel()
        groupMessagesJob = viewModelScope.launch {
            repository.observeGroupMessages(groupId, currentUserId)
                .catch { handleStreamFailure(it) }
                .collect { msgs ->
                    val mapped = msgs.map { m ->
                        val createdMs = m.createdAt?.toDate()?.time ?: 0L
                        ChatMessage(
                            docId = m.docId,
                            senderUid = m.senderUid,
                            from = if (m.senderUid == currentUserId) "You" else m.senderName,
                            text = m.text,
                            mine = m.senderUid == currentUserId,
                            imageUri = m.imageData.orEmpty(),
                            reaction = m.reaction,
                            isCallLog = m.callLog,
                            timestampLabel = if (createdMs > 0L) timeFormatter.format(Date(createdMs)) else "Now",
                            createdAtMillis = createdMs
                        )
                    }
                    _uiState.update { state ->
                        val nextMap = state.activeGroupMessages + (groupId to mapped)
                        state.copy(
                            activeGroupMessages = nextMap,
                            groups = state.groups.map { g ->
                                if (g.docId == groupId) g.copy(messages = mapped) else g
                            }
                        )
                    }
                }
        }
    }

    // --- Real-Time Calls ---
    fun startCall(
        peerUid: String,
        peerName: String,
        peerEmoji: String,
        participantUids: List<String>,
        callType: CallType,
        chatId: String? = null,
        groupId: String? = null
    ) {
        callTimerJob?.cancel()
        _uiState.update {
            it.copy(
                activeCall = ActiveCallState(
                    callId = "",
                    peerName = peerName,
                    peerEmoji = peerEmoji,
                    callType = callType,
                    chatId = chatId,
                    groupId = groupId,
                    isIncoming = false,
                    status = "ringing",
                    elapsedSeconds = 0,
                    isConnected = false,
                    isMuted = false,
                    isSpeakerOn = callType == CallType.VIDEO,
                    isVideoOn = callType == CallType.VIDEO
                )
            )
        }
        viewModelScope.launch {
            repository.startCall(
                uid = currentUserId,
                callerName = myUserDoc.name,
                callerEmoji = myUserDoc.emoji,
                calleeUid = peerUid,
                calleeName = peerName,
                calleeEmoji = peerEmoji,
                participantUids = participantUids,
                callType = callType,
                chatId = chatId.orEmpty(),
                groupId = groupId.orEmpty()
            ).onSuccess { callId ->
                _uiState.update { state ->
                    state.activeCall?.let { c ->
                        state.copy(activeCall = c.copy(callId = callId))
                    } ?: state
                }
            }.onFailure { err ->
                _uiState.update { it.copy(activeCall = null) }
                handleFailure(err)
            }
        }
    }

    fun acceptCall() {
        val call = _uiState.value.activeCall ?: return
        if (call.callId.isBlank()) return
        viewModelScope.launch {
            repository.updateCallStatus(currentUserId, call.callId, "connected")
                .onSuccess {
                    _uiState.update { state ->
                        state.activeCall?.let { c ->
                            state.copy(activeCall = c.copy(status = "connected", isConnected = true))
                        } ?: state
                    }
                    startLocalCallTimer()
                }
                .onFailure { handleFailure(it) }
        }
    }

    fun declineCall() {
        callTimerJob?.cancel()
        callTimerJob = null
        val call = _uiState.value.activeCall ?: return
        _uiState.update { it.copy(activeCall = null) }
        if (call.callId.isBlank()) return
        val label = if (call.callType == CallType.VIDEO) "Video call" else "Audio call"
        viewModelScope.launch {
            repository.updateCallStatus(currentUserId, call.callId, "declined")
                .onFailure { handleFailure(it) }
            val privateChat = call.chatId?.let { id -> _uiState.value.privateChats.find { it.chatId == id } }
            val group = call.groupId?.let { id -> _uiState.value.groups.find { it.docId == id } }
            repository.writeCallLogMessage(
                uid = currentUserId,
                senderName = myUserDoc.name,
                call = call,
                logText = "$label · Declined",
                privateChat = privateChat,
                group = group
            )
            toast("Call declined")
        }
    }

    fun toggleCallMute() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isMuted = !call.isMuted))
            } ?: state
        }
    }

    fun toggleCallSpeaker() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isSpeakerOn = !call.isSpeakerOn))
            } ?: state
        }
    }

    fun toggleCallVideo() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isVideoOn = !call.isVideoOn))
            } ?: state
        }
    }

    fun flipCallCamera() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isFrontCamera = !call.isFrontCamera))
            } ?: state
        }
    }

    fun endCall() {
        callTimerJob?.cancel()
        callTimerJob = null
        val call = _uiState.value.activeCall ?: return
        _uiState.update { it.copy(activeCall = null) }

        val durationFormatted = String.format(
            Locale.US,
            "%d:%02d",
            call.elapsedSeconds / 60,
            call.elapsedSeconds % 60
        )
        val label = if (call.callType == CallType.VIDEO) "Video call" else "Audio call"
        val logText = if (call.isConnected) "$label · $durationFormatted" else "$label · Cancelled"

        viewModelScope.launch {
            if (call.callId.isNotBlank()) {
                repository.updateCallStatus(currentUserId, call.callId, "ended")
                    .onFailure { handleFailure(it) }
            }
            val privateChat = call.chatId?.let { id -> _uiState.value.privateChats.find { it.chatId == id } }
            val group = call.groupId?.let { id -> _uiState.value.groups.find { it.docId == id } }
            repository.writeCallLogMessage(
                uid = currentUserId,
                senderName = myUserDoc.name,
                call = call,
                logText = logText,
                privateChat = privateChat,
                group = group
            )
            toast("Call ended ($durationFormatted)")
        }
    }

    // --- Groups ---
    fun createGroup(name: String, desc: String, icon: String) {
        if (name.trim().isEmpty()) {
            toast("Enter a group name")
            return
        }
        viewModelScope.launch {
            repository.createGroup(
                uid = currentUserId,
                name = name,
                desc = desc,
                icon = icon,
                creatorName = myUserDoc.name
            ).onSuccess {
                toast("Group created")
            }.onFailure { handleFailure(it) }
        }
    }

    fun joinGroup(groupId: String) {
        val group = _uiState.value.groups.find { it.docId == groupId } ?: return
        viewModelScope.launch {
            repository.joinGroup(
                uid = currentUserId,
                group = group,
                memberName = myUserDoc.name
            ).onSuccess {
                toast("Joined ${group.name}")
            }.onFailure { handleFailure(it) }
        }
    }

    fun leaveGroup(groupId: String) {
        val group = _uiState.value.groups.find { it.docId == groupId } ?: return
        viewModelScope.launch {
            repository.leaveGroup(currentUserId, group)
                .onSuccess { toast("You left the group") }
                .onFailure { handleFailure(it) }
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            repository.deleteGroup(currentUserId, groupId)
                .onSuccess { toast("Group deleted") }
                .onFailure { handleFailure(it) }
        }
    }

    fun inviteToGroup(groupId: String, invitee: String) {
        viewModelScope.launch {
            repository.inviteToGroup(currentUserId, groupId, invitee)
                .onSuccess { toast("Invite sent to ${invitee.trim()}") }
                .onFailure { handleFailure(it) }
        }
    }

    fun sendGroupMessage(groupId: String, text: String) {
        val group = _uiState.value.groups.find { it.docId == groupId } ?: return
        if (text.trim().isEmpty()) return
        viewModelScope.launch {
            repository.sendGroupMessage(
                uid = currentUserId,
                group = group,
                senderName = myUserDoc.name,
                text = text
            ).onFailure { handleFailure(it) }
        }
    }

    fun sendGroupPhotoMessage(groupId: String, uri: Uri) {
        val group = _uiState.value.groups.find { it.docId == groupId } ?: return
        viewModelScope.launch {
            val encoded = encodeMedia(uri)
            if (encoded == null) {
                toast("Could not compress selected photo")
                return@launch
            }
            repository.sendGroupMessage(
                uid = currentUserId,
                group = group,
                senderName = myUserDoc.name,
                text = "Sent a photo",
                imageData = encoded
            ).onFailure { handleFailure(it) }
        }
    }

    // --- Private Chats & Friends ---
    fun sendPrivateMessage(chatId: String, text: String) {
        val chat = _uiState.value.privateChats.find { it.chatId == chatId } ?: return
        if (text.trim().isEmpty()) return
        viewModelScope.launch {
            repository.sendPrivateMessage(
                uid = currentUserId,
                chat = chat,
                senderName = myUserDoc.name,
                text = text
            ).onFailure { handleFailure(it) }
        }
    }

    fun sendPrivatePhotoMessage(chatId: String, uri: Uri) {
        val chat = _uiState.value.privateChats.find { it.chatId == chatId } ?: return
        viewModelScope.launch {
            val encoded = encodeMedia(uri)
            if (encoded == null) {
                toast("Could not compress selected photo")
                return@launch
            }
            repository.sendPrivateMessage(
                uid = currentUserId,
                chat = chat,
                senderName = myUserDoc.name,
                text = "Photo",
                imageData = encoded
            ).onFailure { handleFailure(it) }
        }
    }

    fun togglePrivateMessageReaction(chatId: String, messageId: String, emoji: String = "❤️") {
        val currentMsg = _uiState.value.activePrivateMessages[chatId]?.find { it.docId == messageId } ?: return
        viewModelScope.launch {
            repository.togglePrivateMessageReaction(
                uid = currentUserId,
                chatId = chatId,
                messageId = messageId,
                currentReaction = currentMsg.reaction,
                emoji = emoji
            ).onFailure { handleFailure(it) }
        }
    }

    fun deletePrivateMessage(chatId: String, messageId: String) {
        viewModelScope.launch {
            repository.deletePrivateMessage(currentUserId, chatId, messageId)
                .onSuccess { toast("Message unsent") }
                .onFailure { handleFailure(it) }
        }
    }

    fun deletePrivateChat(chatId: String) {
        viewModelScope.launch {
            repository.deletePrivateChat(currentUserId, chatId)
                .onSuccess { toast("Chat deleted") }
                .onFailure { handleFailure(it) }
        }
    }

    fun removeFriend(friend: FriendContact) {
        viewModelScope.launch {
            repository.removeFriend(currentUserId, friend.uid, friend.requestId)
                .onSuccess { toast("Friend removed") }
                .onFailure { handleFailure(it) }
        }
    }

    // --- Plans ("Send a post") ---
    fun sendDatePlan(
        title: String,
        date: String,
        time: String,
        place: String,
        note: String,
        recipients: List<FriendContact>,
        photoUri: Uri? = null
    ): Boolean {
        if (title.isBlank() || date.isBlank() || time.isBlank() || place.isBlank()) {
            toast("Fill post title, date, time and public place")
            return false
        }
        if (recipients.isEmpty()) {
            toast("Select at least one friend to send this post")
            return false
        }
        val radiusKm = _uiState.value.discoveryRadiusKm
        viewModelScope.launch {
            val encodedPhoto = if (photoUri != null) encodeMedia(photoUri) else null
            if (photoUri != null && encodedPhoto == null) {
                toast("Selected photo was too large; posting details without photo")
            }
            repository.createPost(
                uid = currentUserId,
                authorName = myUserDoc.name,
                title = title,
                date = date,
                time = time,
                place = place,
                note = note,
                radiusKm = radiusKm,
                recipientUids = recipients.map { it.uid },
                recipientNames = recipients.map { it.name },
                photoData = encodedPhoto
            ).onSuccess {
                toast("Post sent to selected friends")
            }.onFailure { handleFailure(it) }
        }
        return true
    }

    fun togglePlanLike(planId: String) {
        val post = _uiState.value.datePlans.find { it.docId == planId } ?: return
        viewModelScope.launch {
            repository.togglePostLike(currentUserId, post)
                .onFailure { handleFailure(it) }
        }
    }

    // --- Family Centre ---
    fun saveOwnPhoneNumber(rawPhone: String): Boolean {
        val cleaned = rawPhone.replace(Regex("[^0-9+]"), "")
        if (cleaned.length < 8) {
            toast("Please enter a valid phone number")
            return false
        }
        viewModelScope.launch {
            repository.saveOwnPhoneForFamily(currentUserId, cleaned)
                .onSuccess { toast("Your phone number saved privately for Family mutual hiding") }
                .onFailure { handleFailure(it) }
        }
        return true
    }

    fun addFamilyNumber(rawPhone: String): Boolean {
        val cleaned = rawPhone.replace(Regex("[^0-9+]"), "")
        if (cleaned.length < 8) {
            toast("Please enter a valid phone number")
            return false
        }
        viewModelScope.launch {
            repository.addFamilyContact(
                uid = currentUserId,
                rawPhone = cleaned,
                currentBlockedHashes = myUserDoc.blockedPhoneHashes
            ).onSuccess {
                toast("Family contact added & hidden from discovery")
            }.onFailure { handleFailure(it) }
        }
        return true
    }

    fun removeFamilyNumber(contact: FamilyContactItem) {
        viewModelScope.launch {
            repository.removeFamilyContact(
                uid = currentUserId,
                contactId = contact.docId,
                phoneHash = contact.phoneHash,
                currentBlockedHashes = myUserDoc.blockedPhoneHashes
            ).onSuccess {
                toast("Family contact removed")
            }.onFailure { handleFailure(it) }
        }
    }

    // --- Companion ---
    fun requestCompanionBooking(
        listing: CompanionListing,
        date: String,
        startTime: String
    ): Boolean {
        if (listing.uid == currentUserId) {
            toast("You cannot book your own listing")
            return false
        }
        val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        val parts = startTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()
        val minute = parts.getOrNull(1)?.toIntOrNull()
        val validTime = hour != null && minute != null &&
            hour in 10..18 && !(hour == 18 && minute > 0) && minute in 0..59
        if (!dateRegex.matches(date) || !validTime) {
            toast("Choose a valid date and time between 10:00 and 18:00")
            return false
        }
        viewModelScope.launch {
            repository.requestCompanionBooking(
                uid = currentUserId,
                renterName = myUserDoc.name,
                listing = listing,
                date = date,
                startTime = startTime
            ).onSuccess {
                toast("Day booking requested")
            }.onFailure { handleFailure(it) }
        }
        return true
    }

    fun completeBooking(bookingId: String) {
        viewModelScope.launch {
            repository.completeCompanionBooking(currentUserId, bookingId)
                .onSuccess { toast("Booking marked completed; rating unlocked") }
                .onFailure { handleFailure(it) }
        }
    }

    fun rateCompanionBooking(booking: CompanionBooking, rating: Int) {
        if (rating !in 1..5) {
            toast("Rating must be 1–5")
            return
        }
        viewModelScope.launch {
            repository.rateCompanionBooking(currentUserId, booking, rating)
                .onSuccess { toast("Rating saved · ranking updated") }
                .onFailure { handleFailure(it) }
        }
    }

    fun createCompanionListing(priceInput: String) {
        val price = priceInput.toIntOrNull()
        if (price == null || price < 100 || price > 50_000) {
            toast("Enter a valid day price (₹100–₹50,000)")
            return
        }
        viewModelScope.launch {
            repository.createOrUpdateCompanionListing(
                uid = currentUserId,
                myUser = myUserDoc,
                pricePerDay = price
            ).onSuccess {
                toast("Companion listing live at ₹$price/day")
            }.onFailure { handleFailure(it) }
        }
    }

    // --- Profile & Stories ---
    fun updateDirectNote(noteInput: String) {
        val clean = noteInput.trim().take(120)
        viewModelScope.launch {
            repository.saveProfile(
                uid = currentUserId,
                name = myUserDoc.name,
                age = myUserDoc.age,
                interests = myUserDoc.interests,
                bio = myUserDoc.bio,
                note = clean,
                emoji = myUserDoc.emoji
            ).onSuccess {
                toast("Direct note updated")
            }.onFailure { handleFailure(it) }
        }
    }

    fun saveProfile(name: String, age: String, interests: String, bio: String) {
        val ageNum = age.trim().toIntOrNull()
        if (age.isNotBlank() && (ageNum == null || ageNum < 18 || ageNum > 99)) {
            toast("Age must be 18 or older")
            return
        }
        viewModelScope.launch {
            repository.saveProfile(
                uid = currentUserId,
                name = name.trim().ifEmpty { myUserDoc.name },
                age = ageNum?.toLong() ?: 0L,
                interests = interests,
                bio = bio,
                note = myUserDoc.note,
                emoji = myUserDoc.emoji
            ).onSuccess {
                toast("Profile saved")
            }.onFailure { handleFailure(it) }
        }
    }

    fun updateProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            val encoded = encodeMedia(uri)
            if (encoded == null) {
                toast("Could not load selected image")
                return@launch
            }
            repository.saveProfile(
                uid = currentUserId,
                name = myUserDoc.name,
                age = myUserDoc.age,
                interests = myUserDoc.interests,
                bio = myUserDoc.bio,
                note = myUserDoc.note,
                emoji = myUserDoc.emoji,
                photoData = encoded
            ).onSuccess {
                toast("Profile photo updated")
            }.onFailure { handleFailure(it) }
        }
    }

    fun clearProfilePhoto() {
        viewModelScope.launch {
            repository.saveProfile(
                uid = currentUserId,
                name = myUserDoc.name,
                age = myUserDoc.age,
                interests = myUserDoc.interests,
                bio = myUserDoc.bio,
                note = myUserDoc.note,
                emoji = myUserDoc.emoji,
                clearPhoto = true
            ).onSuccess {
                toast("Profile photo removed")
            }.onFailure { handleFailure(it) }
        }
    }

    fun updateCoverPhoto(uri: Uri) {
        viewModelScope.launch {
            val encoded = encodeMedia(uri)
            if (encoded == null) {
                toast("Could not load selected cover image")
                return@launch
            }
            repository.saveProfile(
                uid = currentUserId,
                name = myUserDoc.name,
                age = myUserDoc.age,
                interests = myUserDoc.interests,
                bio = myUserDoc.bio,
                note = myUserDoc.note,
                emoji = myUserDoc.emoji,
                coverData = encoded
            ).onSuccess {
                toast("Cover photo updated")
            }.onFailure { handleFailure(it) }
        }
    }

    fun clearCoverPhoto() {
        viewModelScope.launch {
            repository.saveProfile(
                uid = currentUserId,
                name = myUserDoc.name,
                age = myUserDoc.age,
                interests = myUserDoc.interests,
                bio = myUserDoc.bio,
                note = myUserDoc.note,
                emoji = myUserDoc.emoji,
                clearCover = true
            ).onSuccess {
                toast("Cover removed")
            }.onFailure { handleFailure(it) }
        }
    }

    fun addTextStory(caption: String) {
        val text = caption.trim().ifEmpty { "New story" }.take(140)
        val friendUids = _uiState.value.acceptedFriends.map { it.uid }
        viewModelScope.launch {
            repository.createStory(
                uid = currentUserId,
                authorName = myUserDoc.name,
                authorEmoji = myUserDoc.emoji,
                text = text,
                photoData = null,
                friendUids = friendUids
            ).onSuccess {
                toast("Story posted")
            }.onFailure { handleFailure(it) }
        }
    }

    fun addPhotoStory(uri: Uri, caption: String) {
        val friendUids = _uiState.value.acceptedFriends.map { it.uid }
        viewModelScope.launch {
            val encoded = encodeMedia(uri)
            if (encoded == null) {
                toast("Could not load selected story image")
                return@launch
            }
            repository.createStory(
                uid = currentUserId,
                authorName = myUserDoc.name,
                authorEmoji = myUserDoc.emoji,
                text = caption.trim().ifEmpty { "Photo story" }.take(140),
                photoData = encoded,
                friendUids = friendUids
            ).onSuccess {
                toast("Photo story posted")
            }.onFailure { handleFailure(it) }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            repository.deleteStory(currentUserId, storyId)
                .onSuccess { toast("Story deleted") }
                .onFailure { handleFailure(it) }
        }
    }

    fun toggleStoryLike(story: StoryItem) {
        viewModelScope.launch {
            repository.toggleStoryLike(currentUserId, story)
                .onSuccess { toast(if (story.isLiked) "Like removed" else "Story liked") }
                .onFailure { handleFailure(it) }
        }
    }

    fun markStoryViewed(story: StoryItem) {
        if (story.authorUid == currentUserId) return
        viewModelScope.launch {
            repository.recordStoryView(currentUserId, story, myUserDoc.name)
        }
    }

    private fun formatRelativeLabel(createdMs: Long): String {
        if (createdMs <= 0L) return "Just now"
        val diffMin = ((System.currentTimeMillis() - createdMs) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1L -> "Just now"
            diffMin < 60L -> "${diffMin}m ago"
            else -> "${diffMin / 60L}h ago"
        }
    }

    companion object {
        fun factory(
            repository: WeFriendRepository,
            preferences: WeFriendPreferences,
            currentUserId: String,
            initialDisplayName: String?,
            initialEmail: String?,
            encodeMedia: suspend (Uri) -> String?
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return WeFriendViewModel(
                    repository = repository,
                    preferences = preferences,
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    initialEmail = initialEmail,
                    encodeMedia = encodeMedia
                ) as T
            }
        }
    }
}
