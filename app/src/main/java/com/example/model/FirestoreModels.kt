package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val nickname: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val favoriteTeamAbbrev: String = "",
    val bio: String = "",
    val savedLeagueIds: List<String> = emptyList(),
    val activeLeagueId: String = "",
    val onboardingComplete: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class League(
    @DocumentId val id: String = "",
    val name: String = "",
    val season: String = "2026-27",
    val inviteCode: String = "",
    val commissionerUid: String = "",
    val commissionerName: String = "",
    val memberUids: List<String> = emptyList(),
    val teamsPerManager: Long = 3L,
    val draftLocked: Boolean = false,
    val managerCount: Long = 0L,
    val linkedSheetUrl: String = "",
    val linkedSheetId: String = "",
    val linkedSheetGid: String = "",
    val lastSheetSyncAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeagueInvite(
    @DocumentId val inviteCode: String = "",
    val leagueId: String = "",
    val leagueName: String = "",
    val season: String = "2026-27",
    val commissionerUid: String = "",
    val commissionerName: String = "",
    val managerCount: Long = 0L,
    val hasLinkedSheet: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ManagerSlot(
    val id: String = "",
    val displayName: String = "",
    val claimedByUid: String = "",
    val draftOrder: Int = 1,
    val teamAbbrevs: List<String> = emptyList(),
    val accentColorKey: String = "amber"
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "displayName" to displayName.take(50),
        "claimedByUid" to claimedByUid.take(128),
        "draftOrder" to draftOrder,
        "teamAbbrevs" to teamAbbrevs.map { NbaFranchises.normalizeAbbrev(it) }.distinct().take(15),
        "accentColorKey" to accentColorKey.ifBlank { "amber" }
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): ManagerSlot {
            val rawTeams = (map["teamAbbrevs"] as? List<*>)
                ?.mapNotNull { it as? String }
                ?.map { NbaFranchises.normalizeAbbrev(it) }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?: emptyList()
            return ManagerSlot(
                id = (map["id"] as? String).orEmpty(),
                displayName = (map["displayName"] as? String).orEmpty().ifBlank { "Manager" },
                claimedByUid = (map["claimedByUid"] as? String).orEmpty(),
                draftOrder = (map["draftOrder"] as? Number)?.toInt() ?: 1,
                teamAbbrevs = rawTeams,
                accentColorKey = (map["accentColorKey"] as? String).orEmpty().ifBlank { "amber" }
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RecapEntry(
    val id: String = "",
    val title: String = "",
    val mode: String = RecapMode.WEEKLY_RECAP.name,
    val body: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val createdAtMillis: Long = 0L
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title.take(120),
        "mode" to mode,
        "body" to body.take(6000),
        "authorUid" to authorUid,
        "authorName" to authorName.take(60),
        "createdAtMillis" to createdAtMillis
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): RecapEntry = RecapEntry(
            id = (map["id"] as? String).orEmpty(),
            title = (map["title"] as? String).orEmpty().ifBlank { "Weekly Broadcast Recap" },
            mode = (map["mode"] as? String).orEmpty().ifBlank { RecapMode.WEEKLY_RECAP.name },
            body = (map["body"] as? String).orEmpty(),
            authorUid = (map["authorUid"] as? String).orEmpty(),
            authorName = (map["authorName"] as? String).orEmpty().ifBlank { "League Desk" },
            createdAtMillis = (map["createdAtMillis"] as? Number)?.toLong() ?: 0L
        )
    }
}

data class RosterBoardState(
    val leagueId: String = "",
    val managers: List<ManagerSlot> = emptyList(),
    val updatedAt: Timestamp? = null
)

data class RecapsBoardState(
    val leagueId: String = "",
    val entries: List<RecapEntry> = emptyList(),
    val updatedAt: Timestamp? = null
)
