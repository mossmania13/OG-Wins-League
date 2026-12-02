package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.League
import com.example.model.LeagueInvite
import com.example.model.ManagerSlot
import com.example.model.RecapEntry
import com.example.model.RecapsBoardState
import com.example.model.RosterBoardState
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LeagueFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- 1. USER PROFILE & SAVED LEAGUES ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<UserProfile> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }

            val cleanName = displayName.trim().ifBlank { "NBA Manager" }.take(60)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "nickname" to "",
                "email" to email.trim().take(120),
                "photoUrl" to photoUrl?.take(500),
                "favoriteTeamAbbrev" to "",
                "bio" to "",
                "savedLeagueIds" to emptyList<String>(),
                "activeLeagueId" to "",
                "onboardingComplete" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            val created = docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                id = uid,
                userId = uid,
                displayName = cleanName,
                email = email.trim().take(120),
                photoUrl = photoUrl?.take(500)
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        nickname: String,
        favoriteTeamAbbrev: String,
        bio: String,
        onboardingComplete: Boolean = true
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotBlank()) { "Display name cannot be empty." }

            val updates = mapOf(
                "displayName" to cleanName,
                "nickname" to nickname.trim().take(30),
                "favoriteTeamAbbrev" to favoriteTeamAbbrev.trim().uppercase().take(10),
                "bio" to bio.trim().take(160),
                "onboardingComplete" to onboardingComplete,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setActiveLeagueId(leagueId: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "activeLeagueId" to leagueId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 2. SAVED LEAGUES STREAM & CREATION ---

    fun observeSavedLeagues(userId: String): Flow<List<League>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user league query." }
        val path = "leagues"
        emitAll(
            db.collection("leagues")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        League::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createLeagueAtomic(
        leagueName: String,
        commissionerName: String,
        teamsPerManager: Int,
        initialManagers: List<ManagerSlot>,
        linkedSheetUrl: String = "",
        linkedSheetId: String = "",
        linkedSheetGid: String = "",
        currentSavedLeagueIds: List<String> = emptyList()
    ): Result<League> {
        var path = "leagues"
        return try {
            val uid = requireUserId()
            val cleanName = leagueName.trim().take(60)
            require(cleanName.isNotBlank()) { "League name is required." }
            val cleanCommish = commissionerName.trim().ifBlank { "Commissioner" }.take(60)
            val safeTeamsPerMgr = teamsPerManager.coerceIn(1, 15)
            val inviteCode = generateInviteCode()
            val leagueRef = db.collection("leagues").document()
            val leagueId = leagueRef.id
            path = leagueRef.path

            val normalizedManagers = if (initialManagers.isEmpty()) {
                listOf(
                    ManagerSlot(
                        id = "mgr_${UUID.randomUUID().toString().take(8)}",
                        displayName = cleanCommish,
                        claimedByUid = uid,
                        draftOrder = 1,
                        teamAbbrevs = emptyList(),
                        accentColorKey = "amber"
                    )
                )
            } else {
                initialManagers.take(30).mapIndexed { index, slot ->
                    slot.copy(
                        id = slot.id.ifBlank { "mgr_${index + 1}_${UUID.randomUUID().toString().take(6)}" },
                        draftOrder = index + 1
                    )
                }
            }

            val hasSheet = linkedSheetId.isNotBlank()
            val leaguePayload = mutableMapOf<String, Any>(
                "name" to cleanName,
                "season" to "2026-27",
                "inviteCode" to inviteCode,
                "commissionerUid" to uid,
                "commissionerName" to cleanCommish,
                "memberUids" to listOf(uid),
                "teamsPerManager" to safeTeamsPerMgr,
                "draftLocked" to false,
                "managerCount" to normalizedManagers.size,
                "linkedSheetUrl" to linkedSheetUrl.trim().take(500),
                "linkedSheetId" to linkedSheetId.trim().take(128),
                "linkedSheetGid" to linkedSheetGid.trim().take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (hasSheet) {
                leaguePayload["lastSheetSyncAt"] = FieldValue.serverTimestamp()
            }

            val invitePayload = mapOf(
                "leagueId" to leagueId,
                "leagueName" to cleanName,
                "season" to "2026-27",
                "commissionerUid" to uid,
                "commissionerName" to cleanCommish,
                "managerCount" to normalizedManagers.size,
                "hasLinkedSheet" to hasSheet,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val rosterPayload = mapOf(
                "leagueId" to leagueId,
                "managers" to normalizedManagers.map { it.toFirestoreMap() },
                "updatedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val recapsPayload = mapOf(
                "leagueId" to leagueId,
                "entries" to emptyList<Map<String, Any>>(),
                "updatedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val updatedSavedIds = (currentSavedLeagueIds + leagueId).distinct().take(30)

            val batch = db.batch()
            batch.set(leagueRef, leaguePayload)
            batch.set(db.collection("leagueInvites").document(inviteCode), invitePayload)
            batch.set(leagueRef.collection("boards").document("roster"), rosterPayload)
            batch.set(leagueRef.collection("boards").document("recaps"), recapsPayload)
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "savedLeagueIds" to updatedSavedIds,
                    "activeLeagueId" to leagueId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                League(
                    id = leagueId,
                    name = cleanName,
                    season = "2026-27",
                    inviteCode = inviteCode,
                    commissionerUid = uid,
                    commissionerName = cleanCommish,
                    memberUids = listOf(uid),
                    teamsPerManager = safeTeamsPerMgr.toLong(),
                    draftLocked = false,
                    managerCount = normalizedManagers.size.toLong(),
                    linkedSheetUrl = linkedSheetUrl.trim().take(500),
                    linkedSheetId = linkedSheetId.trim().take(128),
                    linkedSheetGid = linkedSheetGid.trim().take(40)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- 3. INVITE LOOKUP, JOIN & LEAVE SAVED LEAGUES ---

    suspend fun lookupInvite(rawCode: String): Result<LeagueInvite> {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (code.length < 4 || code.length > 12) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character league invite code."))
        }
        val path = "leagueInvites/$code"
        return try {
            requireUserId()
            val snap = db.collection("leagueInvites").document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No league found for invite code '$code'."))
            }
            val invite = snap.toObject(
                LeagueInvite::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Could not read invite details."))
            Result.success(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun joinSharedLeague(
        invite: LeagueInvite,
        currentSavedLeagueIds: List<String>
    ): Result<String> {
        val path = "leagues/${invite.leagueId}"
        return try {
            val uid = requireUserId()
            val leagueRef = db.collection("leagues").document(invite.leagueId)

            // Self-append UID via FieldValue.arrayUnion (rules enforce +1 self-append if not already member)
            if (invite.leagueId !in currentSavedLeagueIds) {
                try {
                    leagueRef.update(
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (joinEx: Exception) {
                    // If user is already in memberUids, verify they can read the league before failing
                    val checkSnap = runCatching { leagueRef.get().await() }.getOrNull()
                    if (checkSnap == null || !checkSnap.exists()) {
                        throw joinEx
                    }
                }
            }

            val updatedSaved = (currentSavedLeagueIds + invite.leagueId).distinct().take(30)
            db.collection("users").document(uid).update(
                mapOf(
                    "savedLeagueIds" to updatedSaved,
                    "activeLeagueId" to invite.leagueId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(invite.leagueId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveSavedLeague(
        leagueId: String,
        currentSavedLeagueIds: List<String>,
        fallbackActiveId: String
    ): Result<Unit> {
        val path = "leagues/$leagueId"
        return try {
            val uid = requireUserId()
            db.collection("leagues").document(leagueId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updatedSaved = currentSavedLeagueIds.filter { it != leagueId }
            db.collection("users").document(uid).update(
                mapOf(
                    "savedLeagueIds" to updatedSaved,
                    "activeLeagueId" to fallbackActiveId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLeagueAsCommissioner(
        league: League,
        currentSavedLeagueIds: List<String>,
        fallbackActiveId: String
    ): Result<Unit> {
        val path = "leagues/${league.id}"
        return try {
            val uid = requireUserId()
            check(league.commissionerUid == uid) { "Only the commissioner can delete this league." }
            val leagueRef = db.collection("leagues").document(league.id)

            val batch = db.batch()
            batch.delete(leagueRef.collection("boards").document("roster"))
            batch.delete(leagueRef.collection("boards").document("recaps"))
            if (league.inviteCode.isNotBlank()) {
                batch.delete(db.collection("leagueInvites").document(league.inviteCode))
            }
            batch.delete(leagueRef)
            val updatedSaved = currentSavedLeagueIds.filter { it != league.id }
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "savedLeagueIds" to updatedSaved,
                    "activeLeagueId" to fallbackActiveId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 4. ROSTER & RECAP BOARDS ---

    fun observeRosterBoard(leagueId: String): Flow<RosterBoardState> = flow {
        val uid = requireUserId()
        val path = "leagues/$leagueId/boards/roster"
        emitAll(
            db.collection("leagues").document(leagueId)
                .collection("boards").document("roster")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        RosterBoardState(leagueId = leagueId, managers = emptyList())
                    } else {
                        val rawList = snapshot.get("managers") as? List<*> ?: emptyList<Any>()
                        val parsedManagers = rawList.mapNotNull { item ->
                            @Suppress("UNCHECKED_CAST")
                            (item as? Map<String, Any?>)?.let { ManagerSlot.fromMap(it) }
                        }.sortedBy { it.draftOrder }
                        RosterBoardState(
                            leagueId = leagueId,
                            managers = parsedManagers,
                            updatedAt = snapshot.getTimestamp(
                                "updatedAt",
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecapsBoard(leagueId: String): Flow<RecapsBoardState> = flow {
        val uid = requireUserId()
        val path = "leagues/$leagueId/boards/recaps"
        emitAll(
            db.collection("leagues").document(leagueId)
                .collection("boards").document("recaps")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        RecapsBoardState(leagueId = leagueId, entries = emptyList())
                    } else {
                        val rawList = snapshot.get("entries") as? List<*> ?: emptyList<Any>()
                        val entries = rawList.mapNotNull { item ->
                            @Suppress("UNCHECKED_CAST")
                            (item as? Map<String, Any?>)?.let { RecapEntry.fromMap(it) }
                        }.sortedByDescending { it.createdAtMillis }
                        RecapsBoardState(
                            leagueId = leagueId,
                            entries = entries,
                            updatedAt = snapshot.getTimestamp(
                                "updatedAt",
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveRosterBoard(
        league: League,
        managers: List<ManagerSlot>,
        linkedSheetUrl: String? = null,
        linkedSheetId: String? = null,
        linkedSheetGid: String? = null
    ): Result<Unit> {
        val path = "leagues/${league.id}/boards/roster"
        return try {
            val uid = requireUserId()
            val safeManagers = managers.take(30).mapIndexed { index, slot ->
                slot.copy(draftOrder = index + 1)
            }
            val leagueRef = db.collection("leagues").document(league.id)
            val rosterRef = leagueRef.collection("boards").document("roster")

            val batch = db.batch()
            batch.update(
                rosterRef,
                mapOf(
                    "managers" to safeManagers.map { it.toFirestoreMap() },
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (league.commissionerUid == uid) {
                val leagueUpdates = mutableMapOf<String, Any>(
                    "managerCount" to safeManagers.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (linkedSheetUrl != null && linkedSheetId != null) {
                    leagueUpdates["linkedSheetUrl"] = linkedSheetUrl.trim().take(500)
                    leagueUpdates["linkedSheetId"] = linkedSheetId.trim().take(128)
                    leagueUpdates["linkedSheetGid"] = linkedSheetGid.orEmpty().trim().take(40)
                    leagueUpdates["lastSheetSyncAt"] = FieldValue.serverTimestamp()
                }
                batch.update(leagueRef, leagueUpdates)

                if (league.inviteCode.isNotBlank()) {
                    val hasSheet = (linkedSheetId ?: league.linkedSheetId).isNotBlank()
                    batch.update(
                        db.collection("leagueInvites").document(league.inviteCode),
                        mapOf(
                            "managerCount" to safeManagers.size,
                            "hasLinkedSheet" to hasSheet,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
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

    suspend fun toggleDraftLocked(league: League, locked: Boolean): Result<Unit> {
        val path = "leagues/${league.id}"
        return try {
            val uid = requireUserId()
            check(league.commissionerUid == uid) { "Only the commissioner can lock or unlock the draft." }
            db.collection("leagues").document(league.id).update(
                mapOf(
                    "draftLocked" to locked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishRecap(
        leagueId: String,
        existingEntries: List<RecapEntry>,
        newEntry: RecapEntry
    ): Result<Unit> {
        val path = "leagues/$leagueId/boards/recaps"
        return try {
            val uid = requireUserId()
            val updatedEntries = (listOf(newEntry) + existingEntries).take(20)
            db.collection("leagues").document(leagueId)
                .collection("boards").document("recaps")
                .update(
                    mapOf(
                        "entries" to updatedEntries.map { it.toFirestoreMap() },
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }
}
