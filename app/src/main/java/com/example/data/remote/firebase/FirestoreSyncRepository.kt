package com.example.data.remote.firebase

import android.content.Context
import com.example.R
import com.example.data.local.PlaybackSessionEntity
import com.example.data.local.SavedAnimeEntity
import com.example.data.local.WatchHistoryEntity
import com.example.domain.model.AppSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, docRef.path, userId)
                },
        )
    }

    fun observeSavedAnime(userId: String): Flow<List<SavedAnimeDoc>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val colRef = db.collection("users").document(userId).collection("saved_anime")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedAnimeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                },
        )
    }

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryDoc>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val colRef = db.collection("users").document(userId).collection("watch_history")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WatchHistoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                },
        )
    }

    fun observePlaybackSessions(userId: String): Flow<List<PlaybackSessionDoc>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val colRef = db.collection("users").document(userId).collection("playback_sessions")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PlaybackSessionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                },
        )
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw (firestoreError ?: error)
    }

    suspend fun getUserProfile(userId: String): Result<UserProfileDoc?> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
            val snap = db.collection("users").document(userId).get().await()
            val doc = if (snap.exists()) {
                snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(doc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun getSavedAnimeList(userId: String): Result<List<SavedAnimeDoc>> {
        val path = "users/$userId/saved_anime"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user list." }
            val snap = db.collection("users").document(userId).collection("saved_anime").get().await()
            val docs = snap.toObjects(SavedAnimeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(docs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun getWatchHistoryList(userId: String): Result<List<WatchHistoryDoc>> {
        val path = "users/$userId/watch_history"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user list." }
            val snap = db.collection("users").document(userId).collection("watch_history").get().await()
            val docs = snap.toObjects(WatchHistoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(docs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun getPlaybackSessionsList(userId: String): Result<List<PlaybackSessionDoc>> {
        val path = "users/$userId/playback_sessions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user list." }
            val snap = db.collection("users").document(userId).collection("playback_sessions").get().await()
            val docs = snap.toObjects(PlaybackSessionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(docs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(
        user: FirebaseUser,
        settings: AppSettings,
        updatedAtMs: Long,
    ): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid)
            val model = UserProfileDoc.fromSettings(
                uid = uid,
                displayName = user.displayName,
                email = user.email,
                photoUrl = user.photoUrl?.toString(),
                settings = settings,
                updatedAtMs = updatedAtMs,
            )
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertSavedAnime(entity: SavedAnimeEntity): Result<Unit> {
        val docId = sanitizeFirestoreDocId(entity.slug)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_anime/$docId"
        return try {
            val uid = requireUserId()
            require(entity.slug.isNotBlank()) { "Saved anime slug must not be blank" }
            val docRef = db.collection("users").document(uid).collection("saved_anime").document(docId)
            docPath = docRef.path
            val model = SavedAnimeDoc.fromRoomEntity(entity, uid)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedAnime(slug: String): Result<Unit> {
        val docId = sanitizeFirestoreDocId(slug)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_anime/$docId"
        return try {
            val uid = requireUserId()
            require(slug.isNotBlank()) { "Saved anime slug must not be blank" }
            val docRef = db.collection("users").document(uid).collection("saved_anime").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearSavedAnime(): Result<Unit> {
        var colPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_anime"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("saved_anime")
            colPath = colRef.path
            val docs = colRef.get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }

    suspend fun upsertWatchHistory(entity: WatchHistoryEntity): Result<Unit> {
        val docId = sanitizeFirestoreDocId(entity.key)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watch_history/$docId"
        return try {
            val uid = requireUserId()
            require(entity.key.isNotBlank()) { "Watch history key must not be blank" }
            val docRef = db.collection("users").document(uid).collection("watch_history").document(docId)
            docPath = docRef.path
            val model = WatchHistoryDoc.fromRoomEntity(entity, uid)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWatchHistory(entryKey: String): Result<Unit> {
        val docId = sanitizeFirestoreDocId(entryKey)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watch_history/$docId"
        return try {
            val uid = requireUserId()
            require(entryKey.isNotBlank()) { "Watch history key must not be blank" }
            val docRef = db.collection("users").document(uid).collection("watch_history").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearWatchHistoryAndSessions(): Result<Unit> {
        var colPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watch_history"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val historyDocs = userDoc.collection("watch_history").get().await().documents
            val sessionDocs = userDoc.collection("playback_sessions").get().await().documents
            (historyDocs + sessionDocs).chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }

    suspend fun upsertPlaybackSession(entity: PlaybackSessionEntity): Result<Unit> {
        if (entity.watchedDurationMs <= 0L) return Result.success(Unit)
        val sessionKey = PlaybackSessionDoc.deterministicSessionKey(
            slug = entity.slug,
            episodeNumber = entity.episodeNumber,
            startedAtMs = entity.startedAtMs,
        )
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playback_sessions/$sessionKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("playback_sessions").document(sessionKey)
            docPath = docRef.path
            val model = PlaybackSessionDoc.fromRoomEntity(entity, uid)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
