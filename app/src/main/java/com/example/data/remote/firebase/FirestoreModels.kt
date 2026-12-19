package com.example.data.remote.firebase

import androidx.annotation.Keep
import com.example.data.local.PlaybackSessionEntity
import com.example.data.local.SavedAnimeEntity
import com.example.data.local.WatchHistoryEntity
import com.example.domain.model.AppSettings
import com.example.domain.model.AudioTrackType
import com.example.domain.model.WatchStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest

private val VALID_FIRESTORE_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

fun sanitizeFirestoreDocId(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isNotEmpty() && trimmed.length <= 128 && VALID_FIRESTORE_ID_REGEX.matches(trimmed)) {
        return trimmed
    }
    val cleaned = trimmed
        .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        .trim('_')
        .ifEmpty { "doc" }
    val hash = sha256Hex(raw).take(10)
    val prefixMax = (128 - 1 - hash.length).coerceAtLeast(1)
    return "${cleaned.take(prefixMax)}_$hash"
}

private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val email: String? = null,
    val photoUrl: String? = null,
    val themePresetId: String = "glassmorphism:system",
    val preferredAudio: String = AudioTrackType.SUB.name,
    val preferredServer: String = "HLS",
    val seekSeconds: Int = 10,
    val autoPlayNext: Boolean = true,
    val compactGrid: Boolean = false,
    val dailyGoalMinutes: Int = 60,
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "displayName" to displayName?.take(80),
            "email" to email?.take(120),
            "photoUrl" to photoUrl?.take(500),
            "themePresetId" to themePresetId.ifBlank { "glassmorphism:system" }.take(40),
            "preferredAudio" to if (preferredAudio == AudioTrackType.DUB.name) AudioTrackType.DUB.name else AudioTrackType.SUB.name,
            "preferredServer" to preferredServer.ifBlank { "HLS" }.take(40),
            "seekSeconds" to seekSeconds.coerceIn(5, 60),
            "autoPlayNext" to autoPlayNext,
            "compactGrid" to compactGrid,
            "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(15, 360),
            "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "displayName" to displayName?.take(80),
            "email" to email?.take(120),
            "photoUrl" to photoUrl?.take(500),
            "themePresetId" to themePresetId.ifBlank { "glassmorphism:system" }.take(40),
            "preferredAudio" to if (preferredAudio == AudioTrackType.DUB.name) AudioTrackType.DUB.name else AudioTrackType.SUB.name,
            "preferredServer" to preferredServer.ifBlank { "HLS" }.take(40),
            "seekSeconds" to seekSeconds.coerceIn(5, 60),
            "autoPlayNext" to autoPlayNext,
            "compactGrid" to compactGrid,
            "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(15, 360),
            "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun applyToSettings(current: AppSettings): AppSettings {
        val safeAudio = AudioTrackType.entries.firstOrNull { it.name == preferredAudio } ?: current.preferredAudio
        val safeServer = preferredServer.takeUnless { it.isBlank() || it.equals("UPNShare", ignoreCase = true) }
            ?: current.preferredServer
        return current.copy(
            themePresetId = themePresetId.ifBlank { current.themePresetId },
            preferredAudio = safeAudio,
            preferredServer = safeServer,
            seekSeconds = seekSeconds.coerceIn(5, 60),
            autoPlayNext = autoPlayNext,
            compactGrid = compactGrid,
            dailyGoalMinutes = dailyGoalMinutes.coerceIn(15, 360),
        )
    }

    companion object {
        fun fromSettings(
            uid: String,
            displayName: String?,
            email: String?,
            photoUrl: String?,
            settings: AppSettings,
            updatedAtMs: Long,
        ): UserProfileDoc = UserProfileDoc(
            userId = uid,
            displayName = displayName?.takeIf { it.isNotBlank() }?.take(80),
            email = email?.takeIf { it.isNotBlank() }?.take(120),
            photoUrl = photoUrl?.takeIf { it.isNotBlank() }?.take(500),
            themePresetId = settings.themePresetId.ifBlank { "glassmorphism:system" }.take(40),
            preferredAudio = settings.preferredAudio.name,
            preferredServer = settings.preferredServer.ifBlank { "HLS" }.take(40),
            seekSeconds = settings.seekSeconds.coerceIn(5, 60),
            autoPlayNext = settings.autoPlayNext,
            compactGrid = settings.compactGrid,
            dailyGoalMinutes = settings.dailyGoalMinutes.coerceIn(15, 360),
            updatedAtMs = updatedAtMs.coerceAtLeast(0L),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SavedAnimeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slug: String = "",
    val animeId: String = "",
    val title: String = "",
    val synopsis: String = "",
    val categoryId: Long = 1L,
    val categoryName: String = "",
    val posterUrl: String = "",
    val score: Double? = null,
    val episodesCount: Long = 0L,
    val watchStatus: String = WatchStatus.WATCHING.name,
    val lastWatchedEpisode: Long = 0L,
    val addedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val safeScore = score?.takeIf { !it.isNaN() && it in 0.0..10.0 }
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "slug" to slug.ifBlank { "unknown" }.take(160),
            "animeId" to animeId.take(64),
            "title" to title.ifBlank { slug }.take(240),
            "synopsis" to synopsis.take(4000),
            "categoryId" to categoryId.coerceIn(0L, 20L),
            "categoryName" to categoryName.take(60),
            "posterUrl" to posterUrl.take(600),
            "score" to safeScore,
            "episodesCount" to episodesCount.coerceIn(0L, 10000L),
            "watchStatus" to WatchStatus.fromName(watchStatus).name,
            "lastWatchedEpisode" to lastWatchedEpisode.coerceIn(0L, 10000L),
            "addedAtMs" to addedAtMs.coerceAtLeast(0L),
            "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val safeScore = score?.takeIf { !it.isNaN() && it in 0.0..10.0 }
        val raw = mutableMapOf<String, Any?>(
            "animeId" to animeId.take(64),
            "title" to title.ifBlank { slug }.take(240),
            "synopsis" to synopsis.take(4000),
            "categoryId" to categoryId.coerceIn(0L, 20L),
            "categoryName" to categoryName.take(60),
            "posterUrl" to posterUrl.take(600),
            "score" to safeScore,
            "episodesCount" to episodesCount.coerceIn(0L, 10000L),
            "watchStatus" to WatchStatus.fromName(watchStatus).name,
            "lastWatchedEpisode" to lastWatchedEpisode.coerceIn(0L, 10000L),
            "updatedAtMs" to updatedAtMs.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toRoomEntity(): SavedAnimeEntity = SavedAnimeEntity(
        slug = slug,
        id = animeId,
        title = title,
        synopsis = synopsis,
        categoryId = categoryId.toInt(),
        categoryName = categoryName,
        posterUrl = posterUrl,
        score = score,
        episodesCount = episodesCount.toInt(),
        addedAt = addedAtMs,
        watchStatus = WatchStatus.fromName(watchStatus).name,
        lastWatchedEpisode = lastWatchedEpisode.toInt(),
        updatedAt = updatedAtMs,
    )

    companion object {
        fun fromRoomEntity(entity: SavedAnimeEntity, uid: String): SavedAnimeDoc = SavedAnimeDoc(
            userId = uid,
            slug = entity.slug,
            animeId = entity.id,
            title = entity.title,
            synopsis = entity.synopsis,
            categoryId = entity.categoryId.toLong(),
            categoryName = entity.categoryName,
            posterUrl = entity.posterUrl,
            score = entity.score,
            episodesCount = entity.episodesCount.toLong(),
            watchStatus = WatchStatus.fromName(entity.watchStatus).name,
            lastWatchedEpisode = entity.lastWatchedEpisode.toLong(),
            addedAtMs = entity.addedAt,
            updatedAtMs = entity.updatedAt,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class WatchHistoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryKey: String = "",
    val slug: String = "",
    val animeTitle: String = "",
    val posterUrl: String = "",
    val categoryId: Long = 1L,
    val episodeNumber: Long = 0L,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val watchedAtMs: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "entryKey" to entryKey.ifBlank { "${slug}_ep_$episodeNumber" }.take(180),
        "slug" to slug.ifBlank { "unknown" }.take(160),
        "animeTitle" to animeTitle.ifBlank { slug }.take(240),
        "posterUrl" to posterUrl.take(600),
        "categoryId" to categoryId.coerceIn(0L, 20L),
        "episodeNumber" to episodeNumber.coerceIn(0L, 10000L),
        "positionMs" to positionMs.coerceAtLeast(0L),
        "durationMs" to durationMs.coerceAtLeast(0L),
        "watchedAtMs" to watchedAtMs.coerceAtLeast(0L),
        "completed" to completed,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "animeTitle" to animeTitle.ifBlank { slug }.take(240),
        "posterUrl" to posterUrl.take(600),
        "categoryId" to categoryId.coerceIn(0L, 20L),
        "positionMs" to positionMs.coerceAtLeast(0L),
        "durationMs" to durationMs.coerceAtLeast(0L),
        "watchedAtMs" to watchedAtMs.coerceAtLeast(0L),
        "completed" to completed,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toRoomEntity(): WatchHistoryEntity = WatchHistoryEntity(
        key = entryKey.ifBlank { WatchHistoryEntity.keyFor(slug, episodeNumber.toInt()) },
        slug = slug,
        animeTitle = animeTitle,
        posterUrl = posterUrl,
        categoryId = categoryId.toInt(),
        episodeNumber = episodeNumber.toInt(),
        positionMs = positionMs,
        durationMs = durationMs,
        watchedAt = watchedAtMs,
        completed = completed,
    )

    companion object {
        fun fromRoomEntity(entity: WatchHistoryEntity, uid: String): WatchHistoryDoc = WatchHistoryDoc(
            userId = uid,
            entryKey = entity.key,
            slug = entity.slug,
            animeTitle = entity.animeTitle,
            posterUrl = entity.posterUrl,
            categoryId = entity.categoryId.toLong(),
            episodeNumber = entity.episodeNumber.toLong(),
            positionMs = entity.positionMs,
            durationMs = entity.durationMs,
            watchedAtMs = entity.watchedAt,
            completed = entity.completed,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class PlaybackSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionKey: String = "",
    val slug: String = "",
    val animeTitle: String = "",
    val posterUrl: String = "",
    val categoryId: Long = 1L,
    val episodeNumber: Long = 0L,
    val startedAtMs: Long = 0L,
    val endedAtMs: Long = 0L,
    val watchedDurationMs: Long = 0L,
    val playbackSpeed: Double = 1.0,
    val dayKey: Long = 20260101L,
    val hourOfDay: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val safeStarted = startedAtMs.coerceAtLeast(0L)
        val safeEnded = endedAtMs.coerceAtLeast(safeStarted)
        return mapOf(
            "userId" to ownerUid,
            "sessionKey" to sessionKey.ifBlank { deterministicSessionKey(slug, episodeNumber.toInt(), safeStarted) }.take(128),
            "slug" to slug.ifBlank { "unknown" }.take(160),
            "animeTitle" to animeTitle.ifBlank { slug }.take(240),
            "posterUrl" to posterUrl.take(600),
            "categoryId" to categoryId.coerceIn(0L, 20L),
            "episodeNumber" to episodeNumber.coerceIn(0L, 10000L),
            "startedAtMs" to safeStarted,
            "endedAtMs" to safeEnded,
            "watchedDurationMs" to watchedDurationMs.coerceIn(1L, 86_400_000L),
            "playbackSpeed" to playbackSpeed.coerceIn(0.25, 4.0),
            "dayKey" to dayKey.coerceIn(19700101L, 29991231L),
            "hourOfDay" to hourOfDay.coerceIn(0L, 23L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    fun toUpdateMap(): Map<String, Any> {
        val safeStarted = startedAtMs.coerceAtLeast(0L)
        val safeEnded = endedAtMs.coerceAtLeast(safeStarted)
        return mapOf(
            "animeTitle" to animeTitle.ifBlank { slug }.take(240),
            "posterUrl" to posterUrl.take(600),
            "categoryId" to categoryId.coerceIn(0L, 20L),
            "episodeNumber" to episodeNumber.coerceIn(0L, 10000L),
            "endedAtMs" to safeEnded,
            "watchedDurationMs" to watchedDurationMs.coerceIn(1L, 86_400_000L),
            "playbackSpeed" to playbackSpeed.coerceIn(0.25, 4.0),
            "dayKey" to dayKey.coerceIn(19700101L, 29991231L),
            "hourOfDay" to hourOfDay.coerceIn(0L, 23L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    fun toRoomEntity(): PlaybackSessionEntity = PlaybackSessionEntity(
        id = 0L,
        slug = slug,
        animeTitle = animeTitle,
        posterUrl = posterUrl,
        categoryId = categoryId.toInt(),
        episodeNumber = episodeNumber.toInt(),
        startedAtMs = startedAtMs,
        endedAtMs = endedAtMs,
        watchedDurationMs = watchedDurationMs,
        playbackSpeed = playbackSpeed.toFloat(),
        dayKey = dayKey.toInt(),
        hourOfDay = hourOfDay.toInt(),
    )

    companion object {
        fun deterministicSessionKey(slug: String, episodeNumber: Int, startedAtMs: Long): String =
            sanitizeFirestoreDocId("${startedAtMs}_${slug}_${episodeNumber}")

        fun fromRoomEntity(entity: PlaybackSessionEntity, uid: String): PlaybackSessionDoc = PlaybackSessionDoc(
            userId = uid,
            sessionKey = deterministicSessionKey(entity.slug, entity.episodeNumber, entity.startedAtMs),
            slug = entity.slug,
            animeTitle = entity.animeTitle,
            posterUrl = entity.posterUrl,
            categoryId = entity.categoryId.toLong(),
            episodeNumber = entity.episodeNumber.toLong(),
            startedAtMs = entity.startedAtMs,
            endedAtMs = entity.endedAtMs.coerceAtLeast(entity.startedAtMs),
            watchedDurationMs = entity.watchedDurationMs.coerceIn(1L, 86_400_000L),
            playbackSpeed = entity.playbackSpeed.toDouble().coerceIn(0.25, 4.0),
            dayKey = entity.dayKey.toLong(),
            hourOfDay = entity.hourOfDay.toLong(),
        )
    }
}
