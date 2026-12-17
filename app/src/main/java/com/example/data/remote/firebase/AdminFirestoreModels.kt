package com.example.data.remote.firebase

import androidx.annotation.Keep
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.GlobalEventAnnouncement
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
        updatedAtMs = updatedAtMs,
    )

    fun toCreateMap(targetUid: String, adminEmail: String): Map<String, Any> = mapOf(
        "userId" to targetUid,
        "username" to username.trim().take(40),
        "banned" to banned,
        "reason" to reason.trim().take(240),
        "bannedBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "updatedAtMs" to System.currentTimeMillis(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(adminEmail: String): Map<String, Any> = mapOf(
        "username" to username.trim().take(40),
        "banned" to banned,
        "reason" to reason.trim().take(240),
        "bannedBy" to adminEmail.take(128).ifBlank { AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL },
        "updatedAtMs" to System.currentTimeMillis(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
