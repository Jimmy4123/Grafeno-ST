package com.example.data.remote.firebase

import androidx.annotation.Keep
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.AdminAuditLogEntry
import com.example.domain.model.AdminRoleRecord
import com.example.domain.model.EconomyConfig
import com.example.domain.model.GlobalEventAnnouncement
import com.example.domain.model.PointsEconomySummary
import com.example.domain.model.StoreCatalogConfig
import com.example.domain.model.UserAdminGrant
import com.example.domain.model.UserBanRecord
import com.example.domain.model.normalizeHexColor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StoreCatalogConfigDoc(
    val docId: String = StoreCatalogConfig.CONFIG_DOC_ID,
    val deletedItemIds: List<String> = emptyList(),
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): StoreCatalogConfig = StoreCatalogConfig(
        docId = docId.ifBlank { StoreCatalogConfig.CONFIG_DOC_ID },
        deletedItemIds = deletedItemIds.filter { it.isNotBlank() }.toSet(),
        updatedBy = updatedBy,
        updatedAtMs = updatedAtMs,
    )

    fun toCreateMap(adminEmail: String): Map<String, Any> = mapOf(
        "docId" to StoreCatalogConfig.CONFIG_DOC_ID,
        "deletedItemIds" to deletedItemIds.filter { it.isNotBlank() }.distinct().take(300),
        "updatedBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "updatedAtMs" to System.currentTimeMillis(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(adminEmail: String): Map<String, Any> = mapOf(
        "deletedItemIds" to deletedItemIds.filter { it.isNotBlank() }.distinct().take(300),
        "updatedBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "updatedAtMs" to System.currentTimeMillis(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class GlobalEventAnnouncementDoc(
    val eventId: String = "",
    val title: String = "",
    val message: String = "",
    val badgeLabel: String = "Evento",
    val accentColorHex: String = "#33C9FF",
    val bonusPointsHint: Long = 0L,
    val active: Boolean = true,
    val pinned: Boolean = false,
    val createdBy: String = AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL,
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): GlobalEventAnnouncement = GlobalEventAnnouncement(
        eventId = eventId,
        title = title.ifBlank { "Anuncio" },
        message = message,
        badgeLabel = badgeLabel.ifBlank { "Evento" },
        accentColorHex = normalizeHexColor(accentColorHex, "#33C9FF"),
        bonusPointsHint = bonusPointsHint.toInt().coerceIn(0, 100_000),
        active = active,
        pinned = pinned,
        createdBy = createdBy,
        updatedAtMs = updatedAtMs,
    )

    fun toCreateMap(adminEmail: String): Map<String, Any> {
        val cleanTitle = title.trim().ifBlank { "Evento Global" }.let {
            if (it.length < 2) it.padEnd(2, '_') else it.take(80)
        }
        val cleanMsg = message.trim().ifBlank { "Novedades disponibles en la plataforma." }.take(280)
        val cleanBadge = badgeLabel.trim().ifBlank { "Evento" }.take(24)
        return mapOf(
            "eventId" to sanitizeFirestoreDocId(eventId),
            "title" to cleanTitle,
            "message" to cleanMsg,
            "badgeLabel" to cleanBadge,
            "accentColorHex" to normalizeHexColor(accentColorHex, "#33C9FF"),
            "bonusPointsHint" to bonusPointsHint.coerceIn(0L, 100_000L),
            "active" to active,
            "pinned" to pinned,
            "createdBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
            "updatedAtMs" to updatedAtMs.coerceAtLeast(System.currentTimeMillis()),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    fun toUpdateMap(): Map<String, Any> {
        val cleanTitle = title.trim().ifBlank { "Evento Global" }.let {
            if (it.length < 2) it.padEnd(2, '_') else it.take(80)
        }
        val cleanMsg = message.trim().ifBlank { "Novedades disponibles en la plataforma." }.take(280)
        val cleanBadge = badgeLabel.trim().ifBlank { "Evento" }.take(24)
        return mapOf(
            "title" to cleanTitle,
            "message" to cleanMsg,
            "badgeLabel" to cleanBadge,
            "accentColorHex" to normalizeHexColor(accentColorHex, "#33C9FF"),
            "bonusPointsHint" to bonusPointsHint.coerceIn(0L, 100_000L),
            "active" to active,
            "pinned" to pinned,
            "updatedAtMs" to System.currentTimeMillis(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    companion object {
        fun fromDomain(event: GlobalEventAnnouncement, docId: String, creator: String): GlobalEventAnnouncementDoc =
            GlobalEventAnnouncementDoc(
                eventId = docId,
                title = event.title,
                message = event.message,
                badgeLabel = event.badgeLabel,
                accentColorHex = event.accentColorHex,
                bonusPointsHint = event.bonusPointsHint.toLong().coerceIn(0L, 100_000L),
                active = event.active,
                pinned = event.pinned,
                createdBy = creator.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
                updatedAtMs = System.currentTimeMillis(),
            )
    }
}

@Keep
@IgnoreExtraProperties
data class UserAdminGrantDoc(
    val userId: String = "",
    val bonusPoints: Long = 0L,
    val giftedItemIds: List<String> = emptyList(),
    val lastGiftNote: String = "",
    val updatedBy: String = AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL,
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): UserAdminGrant = UserAdminGrant(
        userId = userId,
        bonusPoints = bonusPoints.toInt().coerceIn(0, 10_000_000),
        giftedItemIds = giftedItemIds.filter { it.isNotBlank() }.toSet(),
        lastGiftNote = lastGiftNote,
        updatedBy = updatedBy,
        updatedAtMs = updatedAtMs,
    )

    fun toCreateMap(targetUid: String, adminEmail: String): Map<String, Any> = mapOf(
        "userId" to targetUid,
        "bonusPoints" to bonusPoints.coerceIn(0L, 10_000_000L),
        "giftedItemIds" to giftedItemIds.filter { it.isNotBlank() }.distinct().take(300),
        "lastGiftNote" to lastGiftNote.trim().take(160),
        "updatedBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "updatedAtMs" to System.currentTimeMillis(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(adminEmail: String): Map<String, Any> = mapOf(
        "bonusPoints" to bonusPoints.coerceIn(0L, 10_000_000L),
        "giftedItemIds" to giftedItemIds.filter { it.isNotBlank() }.distinct().take(300),
        "lastGiftNote" to lastGiftNote.trim().take(160),
        "updatedBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "updatedAtMs" to System.currentTimeMillis(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class UserBanRecordDoc(
    val userId: String = "",
    val username: String = "",
    val banned: Boolean = true,
    val reason: String = "",
    val bannedBy: String = AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL,
    val expiresAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): UserBanRecord = UserBanRecord(
        userId = userId,
        username = username,
        banned = banned,
        reason = reason,
        bannedBy = bannedBy,
        expiresAtMs = expiresAtMs,
        updatedAtMs = updatedAtMs,
    )

    fun toCreateMap(targetUid: String, adminEmail: String): Map<String, Any> = mapOf(
        "userId" to targetUid,
        "username" to username.trim().take(40),
        "banned" to banned,
        "reason" to reason.trim().take(240),
        "bannedBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "expiresAtMs" to expiresAtMs.coerceAtLeast(0L),
        "updatedAtMs" to System.currentTimeMillis(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(adminEmail: String): Map<String, Any> = mapOf(
        "username" to username.trim().take(40),
        "banned" to banned,
        "reason" to reason.trim().take(240),
        "bannedBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "expiresAtMs" to expiresAtMs.coerceAtLeast(0L),
        "updatedAtMs" to System.currentTimeMillis(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class EconomyConfigDoc(
    val docId: String = EconomyConfig.DOC_ID,
    val welcomeBonus: Long = PointsEconomySummary.WELCOME_BONUS.toLong(),
    val pointsPerEpisode: Long = PointsEconomySummary.POINTS_PER_EPISODE.toLong(),
    val pointsPerCompletedTitle: Long = PointsEconomySummary.POINTS_PER_COMPLETED_TITLE.toLong(),
    val pointsPerSavedTitle: Long = PointsEconomySummary.POINTS_PER_SAVED_TITLE.toLong(),
    val dailyEarnedCap: Long = EconomyConfig.DEFAULT_DAILY_CAP.toLong(),
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): EconomyConfig = EconomyConfig(
        docId = docId.ifBlank { EconomyConfig.DOC_ID },
        welcomeBonus = welcomeBonus.toInt().coerceIn(0, 5_000),
        pointsPerEpisode = pointsPerEpisode.toInt().coerceIn(0, 500),
        pointsPerCompletedTitle = pointsPerCompletedTitle.toInt().coerceIn(0, 1_000),
        pointsPerSavedTitle = pointsPerSavedTitle.toInt().coerceIn(0, 500),
        dailyEarnedCap = dailyEarnedCap.toInt().coerceIn(0, 10_000),
        updatedBy = updatedBy,
        updatedAtMs = updatedAtMs,
    )

    fun toCreateMap(adminEmail: String): Map<String, Any> = mapOf(
        "docId" to EconomyConfig.DOC_ID,
        "welcomeBonus" to welcomeBonus.coerceIn(0L, 5_000L),
        "pointsPerEpisode" to pointsPerEpisode.coerceIn(0L, 500L),
        "pointsPerCompletedTitle" to pointsPerCompletedTitle.coerceIn(0L, 1_000L),
        "pointsPerSavedTitle" to pointsPerSavedTitle.coerceIn(0L, 500L),
        "dailyEarnedCap" to dailyEarnedCap.coerceIn(0L, 10_000L),
        "updatedBy" to adminEmail.take(128).ifBlank { "admin" },
        "updatedAtMs" to System.currentTimeMillis(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(adminEmail: String): Map<String, Any> = mapOf(
        "welcomeBonus" to welcomeBonus.coerceIn(0L, 5_000L),
        "pointsPerEpisode" to pointsPerEpisode.coerceIn(0L, 500L),
        "pointsPerCompletedTitle" to pointsPerCompletedTitle.coerceIn(0L, 1_000L),
        "pointsPerSavedTitle" to pointsPerSavedTitle.coerceIn(0L, 500L),
        "dailyEarnedCap" to dailyEarnedCap.coerceIn(0L, 10_000L),
        "updatedBy" to adminEmail.take(128).ifBlank { "admin" },
        "updatedAtMs" to System.currentTimeMillis(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        fun fromDomain(cfg: EconomyConfig, adminEmail: String): EconomyConfigDoc = EconomyConfigDoc(
            docId = EconomyConfig.DOC_ID,
            welcomeBonus = cfg.welcomeBonus.toLong().coerceIn(0L, 5_000L),
            pointsPerEpisode = cfg.pointsPerEpisode.toLong().coerceIn(0L, 500L),
            pointsPerCompletedTitle = cfg.pointsPerCompletedTitle.toLong().coerceIn(0L, 1_000L),
            pointsPerSavedTitle = cfg.pointsPerSavedTitle.toLong().coerceIn(0L, 500L),
            dailyEarnedCap = cfg.dailyEarnedCap.toLong().coerceIn(0L, 10_000L),
            updatedBy = adminEmail.take(128),
            updatedAtMs = System.currentTimeMillis(),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AdminRoleDoc(
    val userId: String = "",
    val email: String = "",
    val displayLabel: String = "",
    val canManageCatalog: Boolean = false,
    val canManageEvents: Boolean = false,
    val canManageEconomy: Boolean = false,
    val canGrantRewards: Boolean = false,
    val canModerateUsers: Boolean = false,
    val canCustomizeIdentity: Boolean = false,
    val active: Boolean = true,
    val grantedBy: String = "",
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): AdminRoleRecord = AdminRoleRecord(
        userId = userId,
        email = email,
        displayLabel = displayLabel,
        canManageCatalog = canManageCatalog,
        canManageEvents = canManageEvents,
        canManageEconomy = canManageEconomy,
        canGrantRewards = canGrantRewards,
        canModerateUsers = canModerateUsers,
        canCustomizeIdentity = canCustomizeIdentity,
        active = active,
        grantedBy = grantedBy,
        updatedAtMs = updatedAtMs,
    )

    fun toCreateMap(targetUid: String, granterEmail: String): Map<String, Any> = mapOf(
        "userId" to targetUid,
        "email" to email.trim().take(128),
        "displayLabel" to displayLabel.trim().ifBlank { "Admin Delegado" }.take(40),
        "canManageCatalog" to canManageCatalog,
        "canManageEvents" to canManageEvents,
        "canManageEconomy" to canManageEconomy,
        "canGrantRewards" to canGrantRewards,
        "canModerateUsers" to canModerateUsers,
        "canCustomizeIdentity" to canCustomizeIdentity,
        "active" to active,
        "grantedBy" to granterEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "updatedAtMs" to System.currentTimeMillis(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(granterEmail: String): Map<String, Any> = mapOf(
        "email" to email.trim().take(128),
        "displayLabel" to displayLabel.trim().ifBlank { "Admin Delegado" }.take(40),
        "canManageCatalog" to canManageCatalog,
        "canManageEvents" to canManageEvents,
        "canManageEconomy" to canManageEconomy,
        "canGrantRewards" to canGrantRewards,
        "canModerateUsers" to canModerateUsers,
        "canCustomizeIdentity" to canCustomizeIdentity,
        "active" to active,
        "grantedBy" to granterEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "updatedAtMs" to System.currentTimeMillis(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        fun fromDomain(role: AdminRoleRecord, granterEmail: String): AdminRoleDoc = AdminRoleDoc(
            userId = sanitizeFirestoreDocId(role.userId),
            email = role.email.trim().take(128),
            displayLabel = role.displayLabel.trim().ifBlank { "Admin Delegado" }.take(40),
            canManageCatalog = role.canManageCatalog,
            canManageEvents = role.canManageEvents,
            canManageEconomy = role.canManageEconomy,
            canGrantRewards = role.canGrantRewards,
            canModerateUsers = role.canModerateUsers,
            canCustomizeIdentity = role.canCustomizeIdentity,
            active = role.active,
            grantedBy = granterEmail.take(128),
            updatedAtMs = System.currentTimeMillis(),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AdminAuditLogDoc(
    val logId: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val summary: String = "",
    val createdAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): AdminAuditLogEntry = AdminAuditLogEntry(
        logId = logId,
        actorUid = actorUid,
        actorEmail = actorEmail,
        action = action,
        targetId = targetId,
        summary = summary,
        createdAtMs = createdAtMs,
    )

    fun toCreateMap(docId: String): Map<String, Any> = mapOf(
        "logId" to docId,
        "actorUid" to actorUid.take(128),
        "actorEmail" to actorEmail.take(128),
        "action" to action.take(40),
        "targetId" to targetId.take(128),
        "summary" to summary.take(240),
        "createdAtMs" to createdAtMs.coerceAtLeast(System.currentTimeMillis()),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
