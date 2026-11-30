package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WeFriendPreferences
import com.example.model.ActiveCallState
import com.example.model.AppThemeMode
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.CompanionBooking
import com.example.model.DatePlan
import com.example.model.GeoCoordinates
import com.example.model.MapLayerMode
import com.example.model.PrivateChat
import com.example.model.SocialGroup
import com.example.model.StoryItem
import com.example.model.WeFriendUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

class WeFriendViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = WeFriendPreferences(application.applicationContext)

    private val _uiState = MutableStateFlow(WeFriendUiState())
    val uiState: StateFlow<WeFriendUiState> = _uiState.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private var callTimerJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.settingsFlow.collect { saved ->
                _uiState.update { current ->
                    current.copy(
                        isAuthenticated = saved.isAuthenticated,
                        authEmail = saved.authEmail,
                        themeMode = saved.themeMode,
                        profile = saved.profile
                    )
                }
            }
        }
    }

    private fun toast(message: String) {
        _toastMessages.tryEmit(message)
    }

    // --- Authentication (Demo / Stubbed Magic Link flow) ---
    fun sendMagicLink(emailInput: String) {
        val email = emailInput.trim()
        if (email.isEmpty()) {
            _uiState.update { it.copy(authStatusMessage = "Enter your email address.") }
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(authStatusMessage = "Please enter a valid email address.") }
            return
        }
        _uiState.update {
            it.copy(
                authEmail = email,
                linkSentPendingVerify = true,
                authStatusMessage = "Demo login link prepared for $email. Tap \"Verify & open WeFriend\" below to enter this prototype session."
            )
        }
    }

    fun completeDemoLogin(emailInput: String) {
        val email = emailInput.trim().ifEmpty { _uiState.value.authEmail.ifEmpty { "guest@wefriend.demo" } }
        viewModelScope.launch {
            preferences.setAuthSession(authenticated = true, email = email)
            _uiState.update {
                it.copy(
                    isAuthenticated = true,
                    authEmail = email,
                    authStatusMessage = "",
                    linkSentPendingVerify = false
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            preferences.setAuthSession(authenticated = false, email = _uiState.value.authEmail)
            _uiState.update {
                it.copy(
                    isAuthenticated = false,
                    linkSentPendingVerify = false,
                    authStatusMessage = ""
                )
            }
        }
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

    // --- Location & Explore ---
    fun setDiscoveryRadius(radiusKm: Int) {
        _uiState.update { it.copy(discoveryRadiusKm = radiusKm.coerceIn(1, 5)) }
    }

    fun toggleNearbyVisibility() {
        _uiState.update { it.copy(locationOn = !it.locationOn) }
    }

    fun toggleInvisibleMode() {
        _uiState.update { it.copy(invisibleMode = !it.invisibleMode) }
    }

    fun setMapLayer(mode: MapLayerMode) {
        _uiState.update { it.copy(mapLayerMode = mode) }
    }

    fun onLocationUpdated(latitude: Double, longitude: Double) {
        _uiState.update {
            it.copy(
                currentGeo = GeoCoordinates(latitude, longitude),
                locationPermissionGranted = true,
                locationOn = true,
                locationMessage = "Location enabled for this session. Exact coordinates are not displayed to other profiles."
            )
        }
        toast("Location enabled for this session")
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
                locationOn = false,
                locationPermissionGranted = false,
                locationMessage = "Location cleared for this session."
            )
        }
        toast("Location cleared for this session")
    }

    fun sendFriendRequest(name: String) {
        val currentSent = _uiState.value.sentRequests
        if (!currentSent.contains(name)) {
            _uiState.update { it.copy(sentRequests = currentSent + name) }
        }
        toast("Friend request sent")
    }

    fun acceptFriendRequest(name: String) {
        _uiState.update { state ->
            val personEmoji = state.incomingRequests.find { it.name == name }?.emoji ?: "💬"
            val updatedAccepted = if (state.acceptedFriends.contains(name)) {
                state.acceptedFriends
            } else {
                state.acceptedFriends + name
            }
            val updatedChats = if (state.privateChats.any { it.name == name }) {
                state.privateChats
            } else {
                listOf(
                    PrivateChat(
                        name = name,
                        emoji = personEmoji,
                        isOnline = true,
                        activeStatus = "Active now",
                        messages = listOf(
                            ChatMessage(
                                from = name,
                                text = "Friend connection accepted. Say hello!",
                                mine = false
                            )
                        )
                    )
                ) + state.privateChats
            }
            state.copy(
                acceptedFriends = updatedAccepted,
                privateChats = updatedChats,
                incomingRequests = state.incomingRequests.filterNot { it.name == name }
            )
        }
        toast("Connection accepted")
    }

    // --- Instagram-style Audio & Video Calls ---
    fun startCall(
        peerName: String,
        peerEmoji: String,
        callType: CallType,
        chatIndex: Int? = null,
        groupId: Long? = null
    ) {
        callTimerJob?.cancel()
        _uiState.update {
            it.copy(
                activeCall = ActiveCallState(
                    peerName = peerName,
                    peerEmoji = peerEmoji,
                    callType = callType,
                    chatIndex = chatIndex,
                    groupId = groupId,
                    elapsedSeconds = 0,
                    isConnected = false,
                    isMuted = false,
                    isSpeakerOn = callType == CallType.VIDEO,
                    isVideoOn = callType == CallType.VIDEO
                )
            )
        }
        callTimerJob = viewModelScope.launch {
            delay(1600L)
            if (!isActive) return@launch
            _uiState.update { state ->
                state.activeCall?.let { call ->
                    state.copy(activeCall = call.copy(isConnected = true))
                } ?: state
            }
            while (isActive) {
                delay(1000L)
                _uiState.update { state ->
                    state.activeCall?.let { call ->
                        state.copy(activeCall = call.copy(elapsedSeconds = call.elapsedSeconds + 1))
                    } ?: state
                }
            }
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
        val durationFormatted = String.format(
            Locale.US,
            "%d:%02d",
            call.elapsedSeconds / 60,
            call.elapsedSeconds % 60
        )
        val label = if (call.callType == CallType.VIDEO) "Video call" else "Audio call"
        val logText = if (call.isConnected) "$label · $durationFormatted" else "$label · Cancelled"

        _uiState.update { state ->
            val updatedPrivateChats = if (call.chatIndex != null && call.chatIndex in state.privateChats.indices) {
                state.privateChats.toMutableList().apply {
                    val target = this[call.chatIndex]
                    this[call.chatIndex] = target.copy(
                        messages = target.messages + ChatMessage(
                            from = "You",
                            text = logText,
                            mine = true,
                            isCallLog = true
                        )
                    )
                }
            } else {
                state.privateChats
            }

            val updatedGroups = if (call.groupId != null) {
                state.groups.map { g ->
                    if (g.id == call.groupId) {
                        g.copy(
                            messages = g.messages + ChatMessage(
                                from = "You",
                                text = logText,
                                mine = true,
                                isCallLog = true
                            )
                        )
                    } else g
                }
            } else {
                state.groups
            }

            state.copy(
                activeCall = null,
                privateChats = updatedPrivateChats,
                groups = updatedGroups
            )
        }
        toast("Call ended ($durationFormatted)")
    }

    // --- Groups ---
    fun createGroup(name: String, desc: String, icon: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val cleanDesc = desc.trim().ifEmpty { "A new community" }
        val cleanIcon = icon.trim().ifEmpty { "👥" }
        val newGroup = SocialGroup(
            id = System.currentTimeMillis(),
            name = cleanName,
            desc = cleanDesc,
            icon = cleanIcon,
            members = 1,
            joined = true,
            admin = true,
            messages = listOf(ChatMessage(from = "You", text = "Group created. Say hello!", mine = true))
        )
        _uiState.update { it.copy(groups = listOf(newGroup) + it.groups) }
        toast("Group created")
    }

    fun joinGroup(groupId: Long) {
        _uiState.update { state ->
            state.copy(
                groups = state.groups.map { g ->
                    if (g.id == groupId && !g.joined) {
                        g.copy(
                            joined = true,
                            members = g.members + 1,
                            messages = g.messages + ChatMessage(
                                from = "WeFriend",
                                text = "You joined this group!",
                                mine = false
                            )
                        )
                    } else g
                }
            )
        }
        toast("Joined group")
    }

    fun leaveGroup(groupId: Long) {
        _uiState.update { state ->
            state.copy(
                groups = state.groups.map { g ->
                    if (g.id == groupId && g.joined) {
                        g.copy(
                            joined = false,
                            admin = false,
                            members = (g.members - 1).coerceAtLeast(0)
                        )
                    } else g
                }
            )
        }
        toast("You left the group")
    }

    fun deleteGroup(groupId: Long) {
        _uiState.update { state ->
            state.copy(groups = state.groups.filterNot { it.id == groupId })
        }
        toast("Group deleted")
    }

    fun inviteToGroup(groupId: Long, invitee: String) {
        val clean = invitee.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                groups = state.groups.map { g ->
                    if (g.id == groupId && g.admin) g.copy(members = g.members + 1) else g
                }
            )
        }
        toast("Invite sent to $clean")
    }

    fun sendGroupMessage(groupId: Long, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                groups = state.groups.map { g ->
                    if (g.id == groupId) {
                        g.copy(messages = g.messages + ChatMessage(from = "You", text = clean, mine = true))
                    } else g
                }
            )
        }
    }

    fun sendGroupPhotoMessage(groupId: Long, uri: Uri) {
        viewModelScope.launch {
            val path = copyImageToLocalStorage(uri, "group_msg_${System.currentTimeMillis()}")
            if (path != null) {
                _uiState.update { state ->
                    state.copy(
                        groups = state.groups.map { g ->
                            if (g.id == groupId) {
                                g.copy(
                                    messages = g.messages + ChatMessage(
                                        from = "You",
                                        text = "Sent a photo",
                                        mine = true,
                                        imageUri = path
                                    )
                                )
                            } else g
                        }
                    )
                }
            }
        }
    }

    // --- Private Chats & Friends ---
    fun sendPrivateMessage(chatIndex: Int, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            if (chatIndex !in state.privateChats.indices) return@update state
            val updated = state.privateChats.toMutableList()
            val chat = updated[chatIndex]
            updated[chatIndex] = chat.copy(
                messages = chat.messages + ChatMessage(from = "You", text = clean, mine = true)
            )
            state.copy(privateChats = updated)
        }
    }

    fun sendPrivatePhotoMessage(chatIndex: Int, uri: Uri) {
        viewModelScope.launch {
            val path = copyImageToLocalStorage(uri, "dm_photo_${System.currentTimeMillis()}")
            if (path != null) {
                _uiState.update { state ->
                    if (chatIndex !in state.privateChats.indices) return@update state
                    val updated = state.privateChats.toMutableList()
                    val chat = updated[chatIndex]
                    updated[chatIndex] = chat.copy(
                        messages = chat.messages + ChatMessage(
                            from = "You",
                            text = "Photo",
                            mine = true,
                            imageUri = path
                        )
                    )
                    state.copy(privateChats = updated)
                }
            }
        }
    }

    fun togglePrivateMessageReaction(chatIndex: Int, messageId: Long, emoji: String = "❤️") {
        _uiState.update { state ->
            if (chatIndex !in state.privateChats.indices) return@update state
            val updated = state.privateChats.toMutableList()
            val chat = updated[chatIndex]
            updated[chatIndex] = chat.copy(
                messages = chat.messages.map { m ->
                    if (m.id == messageId) {
                        m.copy(reaction = if (m.reaction == emoji) "" else emoji)
                    } else m
                }
            )
            state.copy(privateChats = updated)
        }
    }

    fun deletePrivateMessage(chatIndex: Int, messageId: Long) {
        _uiState.update { state ->
            if (chatIndex !in state.privateChats.indices) return@update state
            val updated = state.privateChats.toMutableList()
            val chat = updated[chatIndex]
            updated[chatIndex] = chat.copy(messages = chat.messages.filterNot { it.id == messageId })
            state.copy(privateChats = updated)
        }
        toast("Message unsent")
    }

    fun deletePrivateChat(chatIndex: Int) {
        _uiState.update { state ->
            if (chatIndex !in state.privateChats.indices) return@update state
            val updated = state.privateChats.toMutableList()
            updated.removeAt(chatIndex)
            state.copy(privateChats = updated)
        }
        toast("Chat deleted from this demo")
    }

    fun removeFriend(name: String) {
        _uiState.update { state ->
            state.copy(
                acceptedFriends = state.acceptedFriends.filterNot { it == name },
                privateChats = state.privateChats.filterNot { it.name == name }
            )
        }
        toast("Friend removed")
    }

    // --- Plans ("Send a post") ---
    fun sendDatePlan(
        title: String,
        date: String,
        time: String,
        place: String,
        note: String,
        recipients: List<String>,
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
        val state = _uiState.value
        if (photoUri != null) {
            viewModelScope.launch {
                val savedPath = copyImageToLocalStorage(photoUri, "post_${System.currentTimeMillis()}") ?: ""
                val plan = DatePlan(
                    id = System.currentTimeMillis(),
                    title = title.trim(),
                    date = date.trim(),
                    time = time.trim(),
                    place = place.trim(),
                    note = note.trim(),
                    radiusKm = state.discoveryRadiusKm,
                    owner = state.profile.name,
                    recipients = recipients,
                    photoUri = savedPath
                )
                _uiState.update { it.copy(datePlans = listOf(plan) + it.datePlans) }
                toast("Post sent to selected friends")
            }
        } else {
            val plan = DatePlan(
                id = System.currentTimeMillis(),
                title = title.trim(),
                date = date.trim(),
                time = time.trim(),
                place = place.trim(),
                note = note.trim(),
                radiusKm = state.discoveryRadiusKm,
                owner = state.profile.name,
                recipients = recipients
            )
            _uiState.update { it.copy(datePlans = listOf(plan) + it.datePlans) }
            toast("Post sent to selected friends")
        }
        return true
    }

    fun togglePlanLike(planId: Long) {
        _uiState.update { state ->
            state.copy(
                datePlans = state.datePlans.map { p ->
                    if (p.id == planId) {
                        val nowLiked = !p.likedByMe
                        p.copy(
                            likedByMe = nowLiked,
                            likesCount = if (nowLiked) p.likesCount + 1 else (p.likesCount - 1).coerceAtLeast(0)
                        )
                    } else p
                }
            )
        }
    }

    // --- Family Centre ---
    fun addFamilyNumber(rawPhone: String): Boolean {
        val cleaned = rawPhone.replace(Regex("[^0-9+]"), "")
        if (cleaned.length < 8) {
            toast("Please enter a valid phone number")
            return false
        }
        _uiState.update { state ->
            if (state.familyNumbers.contains(cleaned)) {
                state
            } else {
                state.copy(familyNumbers = state.familyNumbers + cleaned)
            }
        }
        toast("Number added to demo Family Centre")
        return true
    }

    fun removeFamilyNumber(number: String) {
        _uiState.update { state ->
            state.copy(familyNumbers = state.familyNumbers.filterNot { it == number })
        }
        toast("Family contact removed")
    }

    // --- Companion ---
    fun requestCompanionBooking(name: String, price: Int, date: String, startTime: String): Boolean {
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
        val booking = CompanionBooking(
            name = name,
            pricePerDay = price,
            date = date,
            startTime = startTime
        )
        _uiState.update { it.copy(companionBookings = it.companionBookings + booking) }
        toast("Day booking request saved in demo")
        return true
    }

    fun completeDemoBooking(index: Int) {
        _uiState.update { state ->
            if (index !in state.companionBookings.indices) return@update state
            val updated = state.companionBookings.toMutableList()
            updated[index] = updated[index].copy(completed = true)
            state.copy(companionBookings = updated)
        }
        toast("Demo marked completed; renter rating unlocked")
    }

    fun rateCompanionBooking(bookingIndex: Int, rating: Int) {
        if (rating !in 1..5) {
            toast("Rating must be 1–5")
            return
        }
        _uiState.update { state ->
            if (bookingIndex !in state.companionBookings.indices) return@update state
            val booking = state.companionBookings[bookingIndex]
            if (!booking.completed || booking.rated) return@update state

            val updatedBookings = state.companionBookings.toMutableList()
            updatedBookings[bookingIndex] = booking.copy(rated = true)

            val updatedCompanions = state.companions.map { listing ->
                if (listing.name == booking.name) {
                    val newTotal = listing.reviews + 1
                    val rawAvg = (listing.rating * listing.reviews + rating) / newTotal
                    val roundedAvg = String.format(Locale.US, "%.2f", rawAvg).toDouble()
                    listing.copy(rating = roundedAvg, reviews = newTotal)
                } else listing
            }.sortedByDescending { it.rating }

            state.copy(
                companionBookings = updatedBookings,
                companions = updatedCompanions
            )
        }
        toast("Rating saved · ranking updated in demo")
    }

    fun createCompanionListing(priceInput: String) {
        val price = priceInput.toIntOrNull()
        if (price == null || price < 100) {
            toast("Enter a valid day price (₹100+)")
            return
        }
        val platformShare = (price * 0.2).roundToInt()
        toast("Demo listing saved at ₹$price/day · platform share ₹$platformShare (20%)")
    }

    // --- Profile & Stories ---
    fun saveProfile(name: String, age: String, interests: String, bio: String) {
        val ageNum = age.trim().toIntOrNull()
        if (age.isNotBlank() && (ageNum == null || ageNum < 18 || ageNum > 99)) {
            toast("Age must be 18 or older")
            return
        }
        val updated = _uiState.value.profile.copy(
            name = name.trim().ifEmpty { "Your name" },
            age = age.trim(),
            interests = interests.trim(),
            bio = bio.trim()
        )
        viewModelScope.launch {
            preferences.saveProfile(updated)
            _uiState.update { it.copy(profile = updated) }
            toast("Profile saved in this demo")
        }
    }

    fun updateProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = copyImageToLocalStorage(uri, "profile_photo")
            if (savedPath != null) {
                val updated = _uiState.value.profile.copy(photoUri = savedPath)
                preferences.saveProfile(updated)
                _uiState.update { it.copy(profile = updated) }
                toast("Photo preview updated")
            } else {
                toast("Could not load selected image")
            }
        }
    }

    fun clearProfilePhoto() {
        viewModelScope.launch {
            val updated = _uiState.value.profile.copy(photoUri = "")
            preferences.saveProfile(updated)
            _uiState.update { it.copy(profile = updated) }
            toast("Profile photo removed")
        }
    }

    fun updateCoverPhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = copyImageToLocalStorage(uri, "cover_photo")
            if (savedPath != null) {
                val updated = _uiState.value.profile.copy(coverUri = savedPath)
                preferences.saveProfile(updated)
                _uiState.update { it.copy(profile = updated) }
                toast("Cover preview updated")
            } else {
                toast("Could not load selected cover image")
            }
        }
    }

    fun clearCoverPhoto() {
        viewModelScope.launch {
            val updated = _uiState.value.profile.copy(coverUri = "")
            preferences.saveProfile(updated)
            _uiState.update { it.copy(profile = updated) }
            toast("Cover removed")
        }
    }

    fun addTextStory(caption: String) {
        val text = caption.trim().ifEmpty { "New story" }.take(120)
        val item = StoryItem(
            id = System.currentTimeMillis(),
            text = text
        )
        _uiState.update { it.copy(stories = listOf(item) + it.stories) }
        toast("Story added in demo")
    }

    fun addPhotoStory(uri: Uri, caption: String) {
        viewModelScope.launch {
            val savedPath = copyImageToLocalStorage(uri, "story_${System.currentTimeMillis()}")
            if (savedPath != null) {
                val item = StoryItem(
                    id = System.currentTimeMillis(),
                    text = caption.trim().ifEmpty { "Photo story" }.take(120),
                    photoUri = savedPath
                )
                _uiState.update { it.copy(stories = listOf(item) + it.stories) }
                toast("Photo story added in demo")
            } else {
                toast("Could not load selected story image")
            }
        }
    }

    fun deleteStory(index: Int) {
        _uiState.update { state ->
            if (index !in state.stories.indices) return@update state
            val updated = state.stories.toMutableList()
            updated.removeAt(index)
            state.copy(stories = updated)
        }
        toast("Story deleted")
    }

    fun toggleStoryLike(index: Int) {
        var nowLiked = false
        _uiState.update { state ->
            if (index !in state.stories.indices) return@update state
            val updated = state.stories.toMutableList()
            val target = updated[index]
            nowLiked = !target.isLiked
            updated[index] = target.copy(isLiked = nowLiked)
            state.copy(stories = updated)
        }
        toast(if (nowLiked) "Story liked" else "Like removed")
    }

    fun showInfoToast(message: String) {
        toast(message)
    }

    private suspend fun copyImageToLocalStorage(uri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = getApplication<Application>().contentResolver
                val dir = File(getApplication<Application>().filesDir, "media").apply { mkdirs() }
                val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
                resolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                dest.absolutePath
            }.getOrNull()
        }
}
