package com.example.data.remote.firebase

import android.content.Context
import com.example.R
import com.example.data.local.SavedAnimeEntity
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.PublicLibraryItem
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.StoreWalletState
import com.example.domain.model.WatchStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

sealed interface CommunityLoadState<out T> {
    data object Loading : CommunityLoadState<Nothing>
    data class Success<T>(val data: T) : CommunityLoadState<T>
    data class Error(val message: String) : CommunityLoadState<Nothing>
}

class CommunityProfileRepository(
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
            ?: throw IllegalStateException("Inicia sesión con Google para sincronizar o publicar.")
    }

    private fun requireDeveloperAdminEmail(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Inicia sesión con la cuenta de administrador.")
        if (!AdminAccessPolicy.isDeveloperAdmin(user.email, user.isEmailVerified)) {
            throw SecurityException("Acceso restringido a la cuenta de administrador.")
        }
        return user.email ?: AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL
    }

    fun observePublicProfiles(limitCount: Long = 50L): Flow<CommunityLoadState<List<PublicUserProfile>>> = flow {
        val query = db.collection("public_profiles")
            .orderBy("updatedAtMs", Query.Direction.DESCENDING)
            .limit(limitCount)
        emitAll(
            query.snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, CommunityLoadState<List<PublicUserProfile>>> { snap ->
                    val profiles = snap.toObjects(
                        PublicUserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toDomain() }
                    CommunityLoadState.Success(profiles)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error, OperationType.LIST, "public_profiles")
                    emit(
                        CommunityLoadState.Error(
                            firestoreError.localizedMessage ?: "No se pudo cargar el directorio de usuarios.",
                        ),
                    )
                },
        )
    }

    fun observePublicProfile(userId: String): Flow<CommunityLoadState<PublicUserProfile?>> = flow {
        if (userId.isBlank()) {
            emit(CommunityLoadState.Success(null))
            return@flow
        }
        val docId = sanitizeFirestoreDocId(userId)
        val docRef = db.collection("public_profiles").document(docId)
        emitAll(
            docRef.snapshots()
                .map<DocumentSnapshot, CommunityLoadState<PublicUserProfile?>> { snap ->
                    val profile = if (snap.exists()) {
                        snap.toObject(
                            PublicUserProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )?.toDomain()
                    } else {
                        null
                    }
                    CommunityLoadState.Success(profile)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error, OperationType.GET, docRef.path)
                    emit(
                        CommunityLoadState.Error(
                            firestoreError.localizedMessage ?: "No se pudo cargar el perfil público.",
                        ),
                    )
                },
        )
    }

    fun observePublicLibrary(userId: String): Flow<CommunityLoadState<List<PublicLibraryItem>>> = flow {
        if (userId.isBlank()) {
            emit(CommunityLoadState.Success(emptyList()))
            return@flow
        }
        val docId = sanitizeFirestoreDocId(userId)
        val colRef = db.collection("public_profiles")
            .document(docId)
            .collection("public_library")
        val query = colRef.orderBy("updatedAtMs", Query.Direction.DESCENDING)
        emitAll(
            query.snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, CommunityLoadState<List<PublicLibraryItem>>> { snap ->
                    val items = snap.toObjects(
                        PublicLibraryItemDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toDomain() }
                    CommunityLoadState.Success(items)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error, OperationType.LIST, colRef.path)
                    emit(
                        CommunityLoadState.Error(
                            firestoreError.localizedMessage ?: "No se pudo cargar la biblioteca pública.",
                        ),
                    )
                },
        )
    }

    fun observeStoreCosmetics(limitCount: Long = 120L): Flow<CommunityLoadState<List<StoreCosmeticItem>>> = flow {
        val query = db.collection("store_cosmetics")
            .orderBy("updatedAtMs", Query.Direction.DESCENDING)
            .limit(limitCount)
        emitAll(
            query.snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, CommunityLoadState<List<StoreCosmeticItem>>> { snap ->
                    val items = snap.toObjects(
                        StoreCosmeticDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toDomain() }
                    CommunityLoadState.Success(items)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error, OperationType.LIST, "store_cosmetics")
                    emit(
                        CommunityLoadState.Error(
                            firestoreError.localizedMessage ?: "No se pudo cargar la tienda global.",
                        ),
                    )
                },
        )
    }

    fun observeStoreWallet(userId: String): Flow<CommunityLoadState<StoreWalletState?>> = flow {
        if (userId.isBlank() || userId == "guest") {
            emit(CommunityLoadState.Success(null))
            return@flow
        }
        val uid = sanitizeFirestoreDocId(userId)
        val docRef = db.collection("users")
            .document(uid)
            .collection("store_wallet")
            .document(WALLET_DOC_ID)
        emitAll(
            docRef.snapshots()
                .map<DocumentSnapshot, CommunityLoadState<StoreWalletState?>> { snap ->
                    val wallet = if (snap.exists()) {
                        snap.toObject(
                            StoreWalletDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )?.toDomain()
                    } else {
                        null
                    }
                    CommunityLoadState.Success(wallet)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error, OperationType.GET, docRef.path)
                    emit(
                        CommunityLoadState.Error(
                            firestoreError.localizedMessage ?: "No se pudo cargar tu inventario.",
                        ),
                    )
                },
        )
    }

    private fun unwrapFirestoreError(
        error: Throwable,
        op: OperationType,
        path: String,
    ): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val target = firestoreError ?: (error as? Exception) ?: error
        if (target is Exception) {
            handleFirestoreError(target, op, path)
        }
        return target
    }

    suspend fun upsertPublicProfile(profile: PublicUserProfile): Result<PublicUserProfile> {
        var path = "public_profiles"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("public_profiles").document(uid)
            path = docRef.path
            val doc = PublicUserProfileDoc.fromDomain(
                profile.copy(updatedAtMs = System.currentTimeMillis()),
                ownerUid = uid,
            )
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(doc.toUpdateMap()).await()
            } else {
                docRef.set(doc.toCreateMap(uid)).await()
            }
            Result.success(doc.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun getOwnPublicProfileOnce(): Result<PublicUserProfile?> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return Result.success(null)
        val docRef = db.collection("public_profiles").document(sanitizeFirestoreDocId(uid))
        return try {
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(
                    PublicUserProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )?.toDomain()
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveStoreWallet(wallet: StoreWalletState): Result<StoreWalletState> {
        var path = "users/store_wallet/$WALLET_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users")
                .document(uid)
                .collection("store_wallet")
                .document(WALLET_DOC_ID)
            path = docRef.path
            val doc = StoreWalletDoc(
                userId = uid,
                ownedItemIds = wallet.ownedItemIds.distinct().take(300),
                spentPoints = wallet.spentPoints.toLong().coerceAtLeast(0L),
                updatedAtMs = System.currentTimeMillis(),
            )
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(doc.toUpdateMap()).await()
            } else {
                docRef.set(doc.toCreateMap(uid)).await()
            }
            Result.success(doc.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAdminStoreCosmetic(item: StoreCosmeticItem): Result<StoreCosmeticItem> {
        val rawId = item.itemId.ifBlank {
            "store_${item.category.name.lowercase()}_${System.currentTimeMillis()}"
        }
        val docId = sanitizeFirestoreDocId(rawId)
        val path = "store_cosmetics/$docId"
        return try {
            val adminEmail = requireDeveloperAdminEmail()
            val cleanTitle = item.title.trim()
            require(cleanTitle.length >= 2) { "El título debe tener al menos 2 caracteres." }
            val docRef = db.collection("store_cosmetics").document(docId)
            val exists = docRef.get().await().exists()
            val doc = StoreCosmeticDoc.fromDomain(
                item = item.copy(itemId = docId, title = cleanTitle),
                creator = adminEmail,
            )
            if (exists) {
                docRef.update(doc.toUpdateMap()).await()
            } else {
                docRef.set(doc.toCreateMap(adminEmail)).await()
            }
            Result.success(doc.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminStoreCosmetic(itemId: String): Result<Unit> {
        val docId = sanitizeFirestoreDocId(itemId)
        val path = "store_cosmetics/$docId"
        return try {
            requireDeveloperAdminEmail()
            db.collection("store_cosmetics").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncFullPublicLibrary(
        savedAnime: List<SavedAnimeEntity>,
        showPublicLibrary: Boolean,
        visibleStatuses: List<WatchStatus>,
    ): Result<Unit> {
        var colPath = "public_profiles/public_library"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("public_profiles").document(uid).collection("public_library")
            colPath = colRef.path

            val existingDocs = colRef.get().await().documents
            val existingIds = existingDocs.map { it.id }.toSet()

            val targetItems = if (!showPublicLibrary) {
                emptyList()
            } else {
                val allowed = visibleStatuses.map { it.name }.toSet()
                savedAnime.filter { it.watchStatus in allowed }
            }
            val targetByDocId = targetItems.associateBy { sanitizeFirestoreDocId(it.slug) }

            val toDelete = existingIds - targetByDocId.keys
            toDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { docId -> batch.delete(colRef.document(docId)) }
                batch.commit().await()
            }

            targetByDocId.entries.forEach { (docId, entity) ->
                val docRef = colRef.document(docId)
                val model = PublicLibraryItemDoc.fromSavedEntity(entity, uid)
                if (docId in existingIds) {
                    docRef.update(model.toUpdateMap()).await()
                } else {
                    docRef.set(model.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun upsertPublicLibraryItemIfVisible(
        entity: SavedAnimeEntity,
        showPublicLibrary: Boolean,
        visibleStatuses: List<WatchStatus>,
    ): Result<Unit> {
        val docId = sanitizeFirestoreDocId(entity.slug)
        var path = "public_profiles/public_library/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("public_profiles")
                .document(uid)
                .collection("public_library")
                .document(docId)
            path = docRef.path

            val isVisible = showPublicLibrary && visibleStatuses.any { it.name == entity.watchStatus }
            val exists = docRef.get().await().exists()
            if (!isVisible) {
                if (exists) docRef.delete().await()
                return Result.success(Unit)
            }

            val model = PublicLibraryItemDoc.fromSavedEntity(entity, uid)
            if (exists) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePublicLibraryItem(slug: String): Result<Unit> {
        val docId = sanitizeFirestoreDocId(slug)
        var path = "public_profiles/public_library/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("public_profiles")
                .document(uid)
                .collection("public_library")
                .document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val WALLET_DOC_ID = "state"
    }
}
