package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ActiveCallState
import com.example.model.CallType
import com.example.model.CompanionBooking
import com.example.model.CompanionListing
import com.example.model.DatePlan
import com.example.model.FsCallSignaling
import com.example.model.FsChatMessage
import com.example.model.FsCompanion
import com.example.model.FsCompanionBooking
import com.example.model.FsDiscoveryProfile
import com.example.model.FsFamilyContact
import com.example.model.FsFriendRequest
import com.example.model.FsPost
import com.example.model.FsPrivateChat
import com.example.model.FsPrivateUserInfo
import com.example.model.FsSocialGroup
import com.example.model.FsStory
import com.example.model.FsUserProfile
import com.example.model.NearbyPerson
import com.example.model.PrivateChat
import com.example.model.SocialGroup
import com.example.model.StoryItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class WeFriendRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Real-time Streams ---

    fun observeMyUser(uid: String): Flow<FsUserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeMyPrivateInfo(uid: String): Flow<FsPrivateUserInfo?> = flow {
        val path = "users/$uid/private/info"
        emitAll(
            db.collection("users").document(uid).collection("private").document("info")
                .snapshots()
                .map { it.toObject(FsPrivateUserInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeFamilyContacts(uid: String): Flow<List<FsFamilyContact>> = flow {
        val path = "users/$uid/family_contacts"
        emitAll(
            db.collection("users").document(uid).collection("family_contacts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsFamilyContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeDiscoveryProfiles(uid: String): Flow<List<FsDiscoveryProfile>> = flow {
        val path = "discovery_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsDiscoveryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeFriendRequests(uid: String): Flow<List<FsFriendRequest>> = flow {
        val path = "friend_requests"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsFriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observePrivateChats(uid: String): Flow<List<FsPrivateChat>> = flow {
        val path = "chats"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsPrivateChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeChatMessages(chatId: String, uid: String): Flow<List<FsChatMessage>> = flow {
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeGroups(uid: String): Flow<List<FsSocialGroup>> = flow {
        val path = "groups"
        emitAll(
            db.collection(path)
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsSocialGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeGroupMessages(groupId: String, uid: String): Flow<List<FsChatMessage>> = flow {
        val path = "groups/$groupId/messages"
        emitAll(
            db.collection("groups").document(groupId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observePosts(uid: String): Flow<List<FsPost>> = flow {
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereArrayContains("visibleToUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeStories(uid: String): Flow<List<FsStory>> = flow {
        val path = "stories"
        emitAll(
            db.collection(path)
                .whereArrayContains("visibleToUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeCompanions(uid: String): Flow<List<FsCompanion>> = flow {
        val path = "companions"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCompanion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rating }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeCompanionBookings(uid: String): Flow<List<FsCompanionBooking>> = flow {
        val path = "companion_bookings"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCompanionBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeCalls(uid: String): Flow<List<FsCallSignaling>> = flow {
        val path = "calls"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCallSignaling::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    // --- Mutations (Fail-fast auth check, rules-aligned payloads, Result<T>) ---

    suspend fun ensureUserInitialized(
        uid: String,
        displayName: String?,
        email: String?
    ): Result<Unit> {
        val userPath = "users/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid) { "Auth UID mismatch" }

            val userRef = db.collection("users").document(uid)
            val privateRef = userRef.collection("private").document("info")
            val discoveryRef = db.collection("discovery_profiles").document(uid)

            val existingUser = userRef.get().await()
            val existingPrivate = privateRef.get().await()
            val existingDiscovery = discoveryRef.get().await()

            val safeName = displayName?.trim()?.take(50).orEmpty().ifBlank { "WeFriend User" }
            val batch = db.batch()
            var needsCommit = false

            if (!existingUser.exists()) {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "age" to 0L,
                        "bio" to "",
                        "interests" to "Music, Coffee",
                        "emoji" to "😊",
                        "note" to "",
                        "locationVisible" to false,
                        "invisibleMode" to false,
                        "discoveryRadiusKm" to 3L,
                        "blockedPhoneHashes" to emptyList<String>(),
                        "acceptedFriendUids" to emptyList<String>(),
                        "acceptedFriendNames" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                needsCommit = true
            }

            if (!existingPrivate.exists()) {
                val privateMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!email.isNullOrBlank()) {
                    privateMap["email"] = email.trim().take(120)
                }
                batch.set(privateRef, privateMap)
                needsCommit = true
            }

            if (!existingDiscovery.exists()) {
                batch.set(
                    discoveryRef,
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "age" to 0L,
                        "bio" to "",
                        "interests" to "Music, Coffee",
                        "emoji" to "😊",
                        "note" to "",
                        "discoverable" to false,
                        "online" to true,
                        "blockedPhoneHashes" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                needsCommit = true
            }

            if (needsCommit) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(
        uid: String,
        name: String,
        age: Long,
        interests: String,
        bio: String,
        note: String,
        emoji: String,
        photoData: String? = null,
        coverData: String? = null,
        clearPhoto: Boolean = false,
        clearCover: Boolean = false
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val safeName = name.trim().take(50).ifBlank { "WeFriend User" }
            val safeAge = if (age in 18L..99L) age else 0L
            val safeInterests = interests.trim().take(200)
            val safeBio = bio.trim().take(200)
            val safeNote = note.trim().take(120)
            val safeEmoji = emoji.trim().take(16).ifBlank { "😊" }

            val userUpdates = mutableMapOf<String, Any>(
                "name" to safeName,
                "age" to safeAge,
                "interests" to safeInterests,
                "bio" to safeBio,
                "note" to safeNote,
                "emoji" to safeEmoji,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val discoveryUpdates = mutableMapOf<String, Any>(
                "name" to safeName,
                "age" to safeAge,
                "interests" to safeInterests,
                "bio" to safeBio,
                "note" to safeNote,
                "emoji" to safeEmoji,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (clearPhoto) {
                userUpdates["photoData"] = FieldValue.delete()
                discoveryUpdates["photoData"] = FieldValue.delete()
            } else if (photoData != null && photoData.length <= 150_000) {
                userUpdates["photoData"] = photoData
                discoveryUpdates["photoData"] = photoData
            }

            if (clearCover) {
                userUpdates["coverData"] = FieldValue.delete()
            } else if (coverData != null && coverData.length <= 150_000) {
                userUpdates["coverData"] = coverData
            }

            val companionRef = db.collection("companions").document(uid)
            val hasCompanion = companionRef.get().await().exists()

            val batch = db.batch()
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.update(db.collection("discovery_profiles").document(uid), discoveryUpdates)
            if (hasCompanion) {
                batch.update(
                    companionRef,
                    mapOf(
                        "name" to safeName,
                        "age" to safeAge.coerceAtLeast(18L),
                        "emoji" to safeEmoji,
                        "interest" to safeInterests,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDiscoverySettings(
        uid: String,
        locationVisible: Boolean,
        invisibleMode: Boolean,
        radiusKm: Int,
        approxLat: Double? = null,
        approxLon: Double? = null,
        clearCoords: Boolean = false
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val clampedRadius = radiusKm.coerceIn(1, 5).toLong()
            val discoverable = locationVisible && !invisibleMode

            val userUpdates = mutableMapOf<String, Any>(
                "locationVisible" to locationVisible,
                "invisibleMode" to invisibleMode,
                "discoveryRadiusKm" to clampedRadius,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val discoveryUpdates = mutableMapOf<String, Any>(
                "discoverable" to discoverable,
                "online" to !invisibleMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (clearCoords) {
                userUpdates["approxLat"] = FieldValue.delete()
                userUpdates["approxLon"] = FieldValue.delete()
                discoveryUpdates["approxLat"] = FieldValue.delete()
                discoveryUpdates["approxLon"] = FieldValue.delete()
            } else if (approxLat != null && approxLon != null) {
                val lat = roundCoordinateCoarse(approxLat).coerceIn(-90.0, 90.0)
                val lon = roundCoordinateCoarse(approxLon).coerceIn(-180.0, 180.0)
                userUpdates["approxLat"] = lat
                userUpdates["approxLon"] = lon
                discoveryUpdates["approxLat"] = lat
                discoveryUpdates["approxLon"] = lon
            }

            val batch = db.batch()
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.update(db.collection("discovery_profiles").document(uid), discoveryUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOwnPhoneForFamily(uid: String, rawPhone: String): Result<Unit> {
        val path = "users/$uid/private/info"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val cleaned = normalizePhoneNumber(rawPhone)
            require(cleaned.length in 8..25) { "Please enter a valid phone number" }
            val hash = sha256Hex(cleaned)

            val companionRef = db.collection("companions").document(uid)
            val hasCompanion = companionRef.get().await().exists()

            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid).collection("private").document("info"),
                mapOf(
                    "phoneNumber" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "selfPhoneHash" to hash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("discovery_profiles").document(uid),
                mapOf(
                    "selfPhoneHash" to hash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (hasCompanion) {
                batch.update(
                    companionRef,
                    mapOf(
                        "selfPhoneHash" to hash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addFamilyContact(
        uid: String,
        rawPhone: String,
        currentBlockedHashes: List<String>
    ): Result<Unit> {
        val cleaned = normalizePhoneNumber(rawPhone)
        val path = "users/$uid/family_contacts"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(cleaned.length in 8..25) { "Please enter a valid phone number" }
            require(currentBlockedHashes.size < 20) { "Maximum 20 family contacts supported" }

            val hash = sha256Hex(cleaned)
            val contactId = "fc_${hash.take(24)}"
            val nextHashes = (currentBlockedHashes + hash).distinct().take(20)

            val companionRef = db.collection("companions").document(uid)
            val hasCompanion = companionRef.get().await().exists()

            val batch = db.batch()
            batch.set(
                db.collection("users").document(uid).collection("family_contacts").document(contactId),
                mapOf(
                    "userId" to uid,
                    "phoneNumber" to cleaned,
                    "phoneHash" to hash,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "blockedPhoneHashes" to nextHashes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("discovery_profiles").document(uid),
                mapOf(
                    "blockedPhoneHashes" to nextHashes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (hasCompanion) {
                batch.update(
                    companionRef,
                    mapOf(
                        "blockedPhoneHashes" to nextHashes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFamilyContact(
        uid: String,
        contactId: String,
        phoneHash: String,
        currentBlockedHashes: List<String>
    ): Result<Unit> {
        val path = "users/$uid/family_contacts/$contactId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(contactId.isNotBlank())
            val nextHashes = currentBlockedHashes.filterNot { it == phoneHash }

            val companionRef = db.collection("companions").document(uid)
            val hasCompanion = companionRef.get().await().exists()

            val batch = db.batch()
            batch.delete(db.collection("users").document(uid).collection("family_contacts").document(contactId))
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "blockedPhoneHashes" to nextHashes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("discovery_profiles").document(uid),
                mapOf(
                    "blockedPhoneHashes" to nextHashes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (hasCompanion) {
                batch.update(
                    companionRef,
                    mapOf(
                        "blockedPhoneHashes" to nextHashes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(
        uid: String,
        myUser: FsUserProfile,
        target: NearbyPerson
    ): Result<Unit> {
        val reqId = "${uid}_${target.uid}"
        val path = "friend_requests/$reqId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(target.uid.isNotBlank() && target.uid != uid)

            val payload = mapOf(
                "fromUid" to uid,
                "toUid" to target.uid,
                "fromName" to myUser.name.trim().take(50).ifBlank { "WeFriend User" },
                "fromAge" to myUser.age,
                "fromEmoji" to myUser.emoji.trim().take(16).ifBlank { "😊" },
                "fromInterests" to myUser.interests.trim().take(200),
                "fromNote" to myUser.note.trim().take(120),
                "toName" to target.name.trim().take(50).ifBlank { "Friend" },
                "toEmoji" to target.emoji.trim().take(16).ifBlank { "💬" },
                "participantUids" to listOf(uid, target.uid),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("friend_requests").document(reqId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(
        uid: String,
        req: FsFriendRequest,
        myUser: FsUserProfile
    ): Result<Unit> {
        val reqId = req.docId
        val path = "friend_requests/$reqId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(reqId.isNotBlank() && req.toUid == uid)

            val pair = listOf(req.fromUid, req.toUid).sorted()
            val chatId = "${pair[0]}_${pair[1]}"
            val chatRef = db.collection("chats").document(chatId)
            val chatExists = chatRef.get().await().exists()

            val myName = myUser.name.trim().take(50).ifBlank { "WeFriend User" }
            val myEmoji = myUser.emoji.trim().take(16).ifBlank { "😊" }

            val user1Name = if (pair[0] == req.fromUid) req.fromName.ifBlank { "Friend" } else myName
            val user1Emoji = if (pair[0] == req.fromUid) req.fromEmoji.ifBlank { "💬" } else myEmoji
            val user2Name = if (pair[1] == req.fromUid) req.fromName.ifBlank { "Friend" } else myName
            val user2Emoji = if (pair[1] == req.fromUid) req.fromEmoji.ifBlank { "💬" } else myEmoji

            val batch = db.batch()
            batch.update(
                db.collection("friend_requests").document(reqId),
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!chatExists) {
                batch.set(
                    chatRef,
                    mapOf(
                        "participantUids" to pair,
                        "user1Uid" to pair[0],
                        "user1Name" to user1Name.take(50),
                        "user1Emoji" to user1Emoji.take(16),
                        "user2Uid" to pair[1],
                        "user2Name" to user2Name.take(50),
                        "user2Emoji" to user2Emoji.take(16),
                        "lastMessageText" to "Friend connection accepted. Say hello!",
                        "lastMessageSenderUid" to uid,
                        "messageCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val msgRef = chatRef.collection("messages").document()
                batch.set(
                    msgRef,
                    mapOf(
                        "memberUids" to pair,
                        "senderUid" to uid,
                        "senderName" to myName,
                        "text" to "Friend connection accepted. Say hello!",
                        "reaction" to "",
                        "callLog" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun declineFriendRequest(uid: String, requestId: String): Result<Unit> {
        val path = "friend_requests/$requestId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(requestId.isNotBlank())
            db.collection("friend_requests").document(requestId)
                .update(
                    mapOf(
                        "status" to "declined",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(uid: String, friendUid: String, requestId: String): Result<Unit> {
        val path = "friend_requests/$requestId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val pair = listOf(uid, friendUid).sorted()
            val chatId = "${pair[0]}_${pair[1]}"
            val chatRef = db.collection("chats").document(chatId)
            val reqRef = db.collection("friend_requests").document(requestId)

            val batch = db.batch()
            if (requestId.isNotBlank() && reqRef.get().await().exists()) {
                batch.delete(reqRef)
            }
            if (chatRef.get().await().exists()) {
                batch.delete(chatRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendPrivateMessage(
        uid: String,
        chat: PrivateChat,
        senderName: String,
        text: String,
        imageData: String? = null,
        isCallLog: Boolean = false
    ): Result<Unit> {
        val path = "chats/${chat.chatId}/messages"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty() || imageData != null) { "Message cannot be empty" }

            val pair = listOf(uid, chat.peerUid).sorted()
            val chatRef = db.collection("chats").document(chat.chatId)
            val msgRef = chatRef.collection("messages").document()

            val msgPayload = mutableMapOf<String, Any>(
                "memberUids" to pair,
                "senderUid" to uid,
                "senderName" to senderName.trim().take(50).ifBlank { "WeFriend User" },
                "text" to cleanText.ifEmpty { "Photo" },
                "reaction" to "",
                "callLog" to isCallLog,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (imageData != null && imageData.length <= 150_000) {
                msgPayload["imageData"] = imageData
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessageText" to cleanText.ifEmpty { "Sent a photo" }.take(500),
                    "lastMessageSenderUid" to uid,
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePrivateMessageReaction(
        uid: String,
        chatId: String,
        messageId: String,
        currentReaction: String,
        emoji: String = "❤️"
    ): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val nextReaction = if (currentReaction == emoji) "" else emoji.take(16)
            db.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "reaction" to nextReaction,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePrivateMessage(uid: String, chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            db.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePrivateChat(uid: String, chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            db.collection("chats").document(chatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Groups ---

    suspend fun createGroup(
        uid: String,
        name: String,
        desc: String,
        icon: String,
        creatorName: String
    ): Result<Unit> {
        val path = "groups"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Group name is required" }
            val cleanDesc = desc.trim().take(200).ifEmpty { "A new community" }
            val cleanIcon = icon.trim().take(16).ifEmpty { "👥" }

            val groupRef = db.collection("groups").document()
            val msgRef = groupRef.collection("messages").document()
            val batch = db.batch()
            batch.set(
                groupRef,
                mapOf(
                    "name" to cleanName,
                    "desc" to cleanDesc,
                    "icon" to cleanIcon,
                    "adminUid" to uid,
                    "memberUids" to listOf(uid),
                    "invitedHandles" to emptyList<String>(),
                    "memberCount" to 1L,
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                msgRef,
                mapOf(
                    "memberUids" to listOf(uid),
                    "senderUid" to uid,
                    "senderName" to creatorName.trim().take(50).ifBlank { "WeFriend User" },
                    "text" to "Group created. Say hello!",
                    "reaction" to "",
                    "callLog" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGroup(uid: String, group: SocialGroup, memberName: String): Result<Unit> {
        val path = "groups/${group.docId}"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            if (group.memberUids.contains(uid)) return Result.success(Unit)

            val groupRef = db.collection("groups").document(group.docId)
            val updatedMembers = (group.memberUids + uid).distinct().take(100)
            val msgRef = groupRef.collection("messages").document()

            val batch = db.batch()
            batch.update(
                groupRef,
                mapOf(
                    "memberUids" to updatedMembers,
                    "memberCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                msgRef,
                mapOf(
                    "memberUids" to updatedMembers,
                    "senderUid" to uid,
                    "senderName" to memberName.trim().take(50).ifBlank { "Member" },
                    "text" to "${memberName.trim().ifBlank { "Someone" }} joined the group!",
                    "reaction" to "",
                    "callLog" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(uid: String, group: SocialGroup): Result<Unit> {
        val path = "groups/${group.docId}"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(group.adminUid != uid) { "Admins should delete or keep their group" }
            if (!group.memberUids.contains(uid)) return Result.success(Unit)

            val updatedMembers = group.memberUids.filterNot { it == uid }
            db.collection("groups").document(group.docId)
                .update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "memberCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(uid: String, groupId: String): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            db.collection("groups").document(groupId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun inviteToGroup(uid: String, groupId: String, inviteeHandle: String): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val clean = inviteeHandle.trim().take(50)
            require(clean.isNotEmpty())
            db.collection("groups").document(groupId)
                .update(
                    mapOf(
                        "invitedHandles" to FieldValue.arrayUnion(clean),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendGroupMessage(
        uid: String,
        group: SocialGroup,
        senderName: String,
        text: String,
        imageData: String? = null,
        isCallLog: Boolean = false
    ): Result<Unit> {
        val path = "groups/${group.docId}/messages"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty() || imageData != null)

            val payload = mutableMapOf<String, Any>(
                "memberUids" to group.memberUids,
                "senderUid" to uid,
                "senderName" to senderName.trim().take(50).ifBlank { "Member" },
                "text" to cleanText.ifEmpty { "Sent a photo" },
                "reaction" to "",
                "callLog" to isCallLog,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (imageData != null && imageData.length <= 150_000) {
                payload["imageData"] = imageData
            }
            db.collection("groups").document(group.docId)
                .collection("messages").document()
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Posts ("Send a post" in Plans) ---

    suspend fun createPost(
        uid: String,
        authorName: String,
        title: String,
        date: String,
        time: String,
        place: String,
        note: String,
        radiusKm: Int,
        recipientUids: List<String>,
        recipientNames: List<String>,
        photoData: String? = null
    ): Result<Unit> {
        val path = "posts"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val visible = (listOf(uid) + recipientUids).distinct().take(51)
            val payload = mutableMapOf<String, Any>(
                "authorUid" to uid,
                "authorName" to authorName.trim().take(50).ifBlank { "WeFriend User" },
                "title" to title.trim().take(100),
                "date" to date.trim().take(20),
                "time" to time.trim().take(20),
                "place" to place.trim().take(120),
                "note" to note.trim().take(400),
                "radiusKm" to radiusKm.coerceIn(1, 5).toLong(),
                "recipientUids" to recipientUids.take(50),
                "recipientNames" to recipientNames.take(50),
                "visibleToUids" to visible,
                "likedByUids" to emptyList<String>(),
                "likesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoData != null && photoData.length <= 150_000) {
                payload["photoData"] = photoData
            }
            db.collection("posts").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostLike(uid: String, post: DatePlan): Result<Unit> {
        val path = "posts/${post.docId}"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val docRef = db.collection("posts").document(post.docId)
            val updates = if (post.likedByMe) {
                mapOf(
                    "likedByUids" to FieldValue.arrayRemove(uid),
                    "likesCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "likedByUids" to FieldValue.arrayUnion(uid),
                    "likesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Stories ---

    suspend fun createStory(
        uid: String,
        authorName: String,
        authorEmoji: String,
        text: String,
        photoData: String?,
        friendUids: List<String>
    ): Result<Unit> {
        val path = "stories"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val visible = (listOf(uid) + friendUids).distinct().take(101)
            val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            val payload = mutableMapOf<String, Any>(
                "authorUid" to uid,
                "authorName" to authorName.trim().take(50).ifBlank { "WeFriend User" },
                "authorEmoji" to authorEmoji.trim().take(16).ifBlank { "✨" },
                "text" to text.trim().take(140).ifBlank { "New story" },
                "visibleToUids" to visible,
                "likedByUids" to emptyList<String>(),
                "viewerNames" to emptyList<String>(),
                "expiresAtMillis" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoData != null && photoData.length <= 150_000) {
                payload["photoData"] = photoData
            }
            db.collection("stories").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStoryLike(uid: String, story: StoryItem): Result<Unit> {
        val path = "stories/${story.docId}"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val updates = if (story.isLiked) {
                mapOf(
                    "likedByUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "likedByUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("stories").document(story.docId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordStoryView(uid: String, story: StoryItem, viewerName: String): Result<Unit> {
        val path = "stories/${story.docId}"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            if (story.authorUid == uid) return Result.success(Unit)
            val cleanName = viewerName.trim().take(40).ifBlank { "Friend" }
            if (story.views.contains(cleanName)) return Result.success(Unit)
            db.collection("stories").document(story.docId)
                .update(
                    mapOf(
                        "viewerNames" to FieldValue.arrayUnion(cleanName),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(uid: String, storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Companions & Verified Atomic Ratings ---

    suspend fun createOrUpdateCompanionListing(
        uid: String,
        myUser: FsUserProfile,
        pricePerDay: Int
    ): Result<Unit> {
        val path = "companions/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(pricePerDay in 100..50_000) { "Enter a valid day price (₹100–₹50,000)" }
            val safeAge = myUser.age.coerceIn(18L, 99L)
            val docRef = db.collection("companions").document(uid)
            val exists = docRef.get().await().exists()

            if (exists) {
                val updates = mutableMapOf<String, Any>(
                    "name" to myUser.name.trim().take(50).ifBlank { "Companion" },
                    "age" to safeAge,
                    "emoji" to myUser.emoji.trim().take(16).ifBlank { "✨" },
                    "interest" to myUser.interests.trim().take(200),
                    "pricePerDay" to pricePerDay.toLong(),
                    "active" to true,
                    "blockedPhoneHashes" to myUser.blockedPhoneHashes.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!myUser.selfPhoneHash.isNullOrBlank()) {
                    updates["selfPhoneHash"] = myUser.selfPhoneHash
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "name" to myUser.name.trim().take(50).ifBlank { "Companion" },
                    "age" to safeAge,
                    "emoji" to myUser.emoji.trim().take(16).ifBlank { "✨" },
                    "interest" to myUser.interests.trim().take(200),
                    "pricePerDay" to pricePerDay.toLong(),
                    "ratingSum" to 0L,
                    "reviews" to 0L,
                    "rating" to 0.0,
                    "active" to true,
                    "blockedPhoneHashes" to myUser.blockedPhoneHashes.take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!myUser.selfPhoneHash.isNullOrBlank()) {
                    payload["selfPhoneHash"] = myUser.selfPhoneHash
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun requestCompanionBooking(
        uid: String,
        renterName: String,
        listing: CompanionListing,
        date: String,
        startTime: String
    ): Result<Unit> {
        val path = "companion_bookings"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(listing.uid != uid) { "You cannot book your own companion listing" }
            db.collection(path).document().set(
                mapOf(
                    "renterUid" to uid,
                    "renterName" to renterName.trim().take(50).ifBlank { "Member" },
                    "companionUid" to listing.uid,
                    "companionName" to listing.name.trim().take(50).ifBlank { "Companion" },
                    "participantUids" to listOf(uid, listing.uid),
                    "pricePerDay" to listing.pricePerDay.toLong(),
                    "date" to date.trim().take(20),
                    "startTime" to startTime.trim().take(10),
                    "status" to "requested",
                    "rated" to false,
                    "ratingGiven" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeCompanionBooking(uid: String, bookingId: String): Result<Unit> {
        val path = "companion_bookings/$bookingId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            db.collection("companion_bookings").document(bookingId)
                .update(
                    mapOf(
                        "status" to "completed",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rateCompanionBooking(
        uid: String,
        booking: CompanionBooking,
        rating: Int
    ): Result<Unit> {
        val path = "companion_bookings/${booking.docId}"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            require(rating in 1..5) { "Rating must be 1–5" }
            require(booking.completed && !booking.rated)

            val compRef = db.collection("companions").document(booking.companionUid)
            val compSnap = compRef.get().await()
            val curSum = compSnap.getLong("ratingSum") ?: 0L
            val curReviews = compSnap.getLong("reviews") ?: 0L
            val newSum = curSum + rating.toLong()
            val newReviews = curReviews + 1L
            val rawAvg = newSum.toDouble() / newReviews.toDouble()
            val roundedAvg = String.format(Locale.US, "%.2f", rawAvg).toDouble()

            val batch = db.batch()
            batch.update(
                db.collection("companion_bookings").document(booking.docId),
                mapOf(
                    "rated" to true,
                    "ratingGiven" to rating.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                compRef,
                mapOf(
                    "ratingSum" to newSum,
                    "reviews" to newReviews,
                    "rating" to roundedAvg,
                    "lastRatedBookingId" to booking.docId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Real-Time Call Signaling ---

    suspend fun startCall(
        uid: String,
        callerName: String,
        callerEmoji: String,
        calleeUid: String,
        calleeName: String,
        calleeEmoji: String,
        participantUids: List<String>,
        callType: CallType,
        chatId: String = "",
        groupId: String = ""
    ): Result<String> {
        val path = "calls"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val docRef = db.collection("calls").document()
            val participants = (listOf(uid) + participantUids).distinct().take(100)
            docRef.set(
                mapOf(
                    "callerUid" to uid,
                    "callerName" to callerName.trim().take(50).ifBlank { "WeFriend User" },
                    "callerEmoji" to callerEmoji.trim().take(16).ifBlank { "😊" },
                    "calleeUid" to calleeUid.trim().take(128),
                    "calleeName" to calleeName.trim().take(50).ifBlank { "Friend" },
                    "calleeEmoji" to calleeEmoji.trim().take(16).ifBlank { "💬" },
                    "participantUids" to participants,
                    "callType" to callType.name,
                    "status" to "ringing",
                    "chatId" to chatId.trim().take(128),
                    "groupId" to groupId.trim().take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(uid: String, callId: String, newStatus: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            if (callId.isBlank()) return Result.success(Unit)
            db.collection("calls").document(callId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun writeCallLogMessage(
        uid: String,
        senderName: String,
        call: ActiveCallState,
        logText: String,
        privateChat: PrivateChat?,
        group: SocialGroup?
    ): Result<Unit> {
        if (privateChat != null) {
            return sendPrivateMessage(
                uid = uid,
                chat = privateChat,
                senderName = senderName,
                text = logText,
                isCallLog = true
            )
        }
        if (group != null) {
            return sendGroupMessage(
                uid = uid,
                group = group,
                senderName = senderName,
                text = logText,
                isCallLog = true
            )
        }
        return Result.success(Unit)
    }
}
