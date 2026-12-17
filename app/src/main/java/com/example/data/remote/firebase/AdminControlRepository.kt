package com.example.data.remote.firebase

import android.content.Context
import com.example.R
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.GlobalEventAnnouncement
import com.example.domain.model.StoreCatalogConfig
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.UserAdminGrant
import com.example.domain.model.UserBanRecord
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

class AdminControlRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireDeveloperAdminEmail(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Inicia sesión con la cuenta de administrador.")
        if (!AdminAccessPolicy.isDeveloperAdmin(user.email, user.isEmailVerified)) {
            throw SecurityException("Acceso restringido a la cuenta de administrador.")
        }
        return user.email ?: AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL
    }

    fun observeStoreCatalogConfig(): Flow<CommunityLoadState<StoreCatalogConfig>> = flow {
        val docRef = db.collection("store_config").document(StoreCatalogConfig.CONFIG_DOC_ID)
        emitAll(
            docRef.snapshots()
                .map<DocumentSnapshot, CommunityLoadState<StoreCatalogConfig>> { snap ->
                    val cfg = if (snap.exists()) {
                        snap.toObject(
                            StoreCatalogConfigDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )?.toDomain() ?: StoreCatalogConfig()
                    } else {
                        StoreCatalogConfig()
                    }
                    CommunityLoadState.Success(cfg)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error, OperationType.GET, docRef.path)
                    emit(CommunityLoadState.Error(fe.localizedMessage ?: "Error al cargar configuración de tienda."))
                },
        )
    }

    fun observeGlobalEvents(limitCount: Long = 50L): Flow<CommunityLoadState<List<GlobalEventAnnouncement>>> = flow {
        val query = db.collection("global_events")
            .orderBy("updatedAtMs", Query.Direction.DESCENDING)
            .limit(limitCount)
        emitAll(
            query.snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, CommunityLoadState<List<GlobalEventAnnouncement>>> { snap ->
                    val items = snap.toObjects(
                        GlobalEventAnnouncementDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toDomain() }
                    CommunityLoadState.Success(items)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error, OperationType.LIST, "global_events")
                    emit(CommunityLoadState.Error(fe.localizedMessage ?: "No se pudieron cargar los eventos globales."))
                },
        )
    }

    fun observeOwnAdminGrant(userId: String): Flow<CommunityLoadState<UserAdminGrant?>> = flow {
        if (userId.isBlank() || userId == "guest") {
            emit(CommunityLoadState.Success(null))
            return@flow
        }
        val uid = sanitizeFirestoreDocId(userId)
        val docRef = db.collection("admin_grants").document(uid)
        emitAll(
            docRef.snapshots()
                .map<DocumentSnapshot, CommunityLoadState<UserAdminGrant?>> { snap ->
                    val grant = if (snap.exists()) {
                        snap.toObject(
                            UserAdminGrantDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )?.toDomain()
                    } else {
                        null
                    }
                    CommunityLoadState.Success(grant)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error, OperationType.GET, docRef.path)
                    emit(CommunityLoadState.Error(fe.localizedMessage ?: "No se pudieron leer las recompensas."))
                },
        )
    }

    fun observeAllAdminGrants(limitCount: Long = 100L): Flow<CommunityLoadState<List<UserAdminGrant>>> = flow {
        val query = db.collection("admin_grants")
            .orderBy("updatedAtMs", Query.Direction.DESCENDING)
            .limit(limitCount)
        emitAll(
            query.snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, CommunityLoadState<List<UserAdminGrant>>> { snap ->
                    val items = snap.toObjects(
                        UserAdminGrantDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toDomain() }
                    CommunityLoadState.Success(items)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error, OperationType.LIST, "admin_grants")
                    emit(CommunityLoadState.Error(fe.localizedMessage ?: "No se pudieron cargar los regalos."))
                },
        )
    }

    fun observeOwnBanRecord(userId: String): Flow<CommunityLoadState<UserBanRecord?>> = flow {
        if (userId.isBlank() || userId == "guest") {
            emit(CommunityLoadState.Success(null))
            return@flow
        }
        val uid = sanitizeFirestoreDocId(userId)
        val docRef = db.collection("user_bans").document(uid)
        emitAll(
            docRef.snapshots()
                .map<DocumentSnapshot, CommunityLoadState<UserBanRecord?>> { snap ->
                    val ban = if (snap.exists()) {
                        snap.toObject(
                            UserBanRecordDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )?.toDomain()
                    } else {
                        null
                    }
                    CommunityLoadState.Success(ban)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error, OperationType.GET, docRef.path)
                    emit(CommunityLoadState.Error(fe.localizedMessage ?: "No se pudo verificar estado de cuenta."))
                },
        )
    }

    fun observeAllBanRecords(limitCount: Long = 100L): Flow<CommunityLoadState<List<UserBanRecord>>> = flow {
        val query = db.collection("user_bans")
            .orderBy("updatedAtMs", Query.Direction.DESCENDING)
            .limit(limitCount)
        emitAll(
            query.snapshots()
                .map<com.google.firebase.firestore.QuerySnapshot, CommunityLoadState<List<UserBanRecord>>> { snap ->
                    val items = snap.toObjects(
                        UserBanRecordDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toDomain() }
                    CommunityLoadState.Success(items)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error, OperationType.LIST, "user_bans")
                    emit(CommunityLoadState.Error(fe.localizedMessage ?: "No se pudo cargar la lista de moderación."))
                },
        )
    }

    suspend fun deleteAnyStoreItem(itemId: String, isStarterItem: Boolean): Result<Unit> {
        val docId = sanitizeFirestoreDocId(itemId)
        var path = "store_cosmetics/$docId"
        return try {
            val adminEmail = requireDeveloperAdminEmail()
            val itemRef = db.collection("store_cosmetics").document(docId)
            if (itemRef.get().await().exists()) {
                itemRef.delete().await()
            }
            if (isStarterItem) {
                val cfgRef = db.collection("store_config").document(StoreCatalogConfig.CONFIG_DOC_ID)
                path = cfgRef.path
                val snap = cfgRef.get().await()
                val currentDeleted = if (snap.exists()) {
                    snap.toObject(StoreCatalogConfigDoc::class.java)?.deletedItemIds.orEmpty()
                } else {
                    emptyList()
                }
                val nextDeleted = (currentDeleted + docId).distinct().take(300)
                val cfgDoc = StoreCatalogConfigDoc(deletedItemIds = nextDeleted, updatedBy = adminEmail)
                if (snap.exists()) {
                    cfgRef.update(cfgDoc.toUpdateMap(adminEmail)).await()
                } else {
                    cfgRef.set(cfgDoc.toCreateMap(adminEmail)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreStarterItems(itemIdsToRestore: Set<String>? = null): Result<Unit> {
        val cfgRef = db.collection("store_config").document(StoreCatalogConfig.CONFIG_DOC_ID)
        return try {
            val adminEmail = requireDeveloperAdminEmail()
            val snap = cfgRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val currentDeleted = snap.toObject(StoreCatalogConfigDoc::class.java)?.deletedItemIds.orEmpty()
            val nextDeleted = if (itemIdsToRestore == null) {
                emptyList()
            } else {
                currentDeleted.filterNot { it in itemIdsToRestore }
            }
            val cfgDoc = StoreCatalogConfigDoc(deletedItemIds = nextDeleted, updatedBy = adminEmail)
            cfgRef.update(cfgDoc.toUpdateMap(adminEmail)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, cfgRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishBatchStoreCosmetics(items: List<StoreCosmeticItem>): Result<Int> {
        if (items.isEmpty()) return Result.success(0)
        return try {
            val adminEmail = requireDeveloperAdminEmail()
            val batch = db.batch()
            items.take(15).forEach { item ->
                val rawId = item.itemId.ifBlank {
                    "store_${item.category.name.lowercase()}_${System.currentTimeMillis()}"
                }
                val docId = sanitizeFirestoreDocId(rawId)
                val docRef = db.collection("store_cosmetics").document(docId)
                val doc = StoreCosmeticDoc.fromDomain(item.copy(itemId = docId), adminEmail)
                batch.set(docRef, doc.toCreateMap(adminEmail))
            }
            batch.commit().await()
            Result.success(items.take(15).size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "store_cosmetics")
            Result.failure(e)
        }
    }

    suspend fun upsertGlobalEvent(event: GlobalEventAnnouncement): Result<GlobalEventAnnouncement> {
        val rawId = event.eventId.ifBlank { "evt_${System.currentTimeMillis()}" }
        val docId = sanitizeFirestoreDocId(rawId)
        val path = "global_events/$docId"
        return try {
            val adminEmail = requireDeveloperAdminEmail()
            require(event.title.trim().length >= 2) { "El título del evento debe tener al menos 2 caracteres." }
            require(event.message.trim().isNotEmpty()) { "Escribe un mensaje para el evento." }
            val docRef = db.collection("global_events").document(docId)
            val exists = docRef.get().await().exists()
            val doc = GlobalEventAnnouncementDoc.fromDomain(event, docId, adminEmail)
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

    suspend fun publishBatchGlobalEvents(events: List<GlobalEventAnnouncement>): Result<Int> {
        if (events.isEmpty()) return Result.success(0)
        return try {
            val adminEmail = requireDeveloperAdminEmail()
            val batch = db.batch()
            events.take(10).forEachIndexed { idx, event ->
                val rawId = event.eventId.ifBlank { "evt_${System.currentTimeMillis()}_$idx" }
                val docId = sanitizeFirestoreDocId(rawId)
                val docRef = db.collection("global_events").document(docId)
                val doc = GlobalEventAnnouncementDoc.fromDomain(event, docId, adminEmail)
                batch.set(docRef, doc.toCreateMap(adminEmail))
            }
            batch.commit().await()
            Result.success(events.take(10).size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "global_events")
            Result.failure(e)
        }
    }

    suspend fun deleteGlobalEvent(eventId: String): Result<Unit> {
        val docId = sanitizeFirestoreDocId(eventId)
        val path = "global_events/$docId"
        return try {
            requireDeveloperAdminEmail()
            db.collection("global_events").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun grantUserCoinsAndItems(
        targetUserId: String,
        addPoints: Int,
        resetBonusPoints: Boolean = false,
        addItemIds: Set<String> = emptySet(),
        removeItemIds: Set<String> = emptySet(),
        note: String = "",
    ): Result<UserAdminGrant> {
        val uid = sanitizeFirestoreDocId(targetUserId.trim())
        if (targetUserId.isBlank() || targetUserId == "guest") {
            return Result.failure(IllegalArgumentException("Selecciona un usuario válido con cuenta sincronizada."))
        }
        val docRef = db.collection("admin_grants").document(uid)
        return try {
            val adminEmail = requireDeveloperAdminEmail()
            val snap = docRef.get().await()
            val current = if (snap.exists()) {
                snap.toObject(UserAdminGrantDoc::class.java)?.toDomain() ?: UserAdminGrant(userId = uid)
            } else {
                UserAdminGrant(userId = uid)
            }
            val nextPoints = if (resetBonusPoints) {
                addPoints.coerceIn(0, 10_000_000)
            } else {
                (current.bonusPoints + addPoints).coerceIn(0, 10_000_000)
            }
            val nextItems = ((current.giftedItemIds + addItemIds) - removeItemIds)
                .filter { it.isNotBlank() }
                .distinct()
                .take(300)
            val doc = UserAdminGrantDoc(
                userId = uid,
                bonusPoints = nextPoints.toLong(),
                giftedItemIds = nextItems,
                lastGiftNote = note.trim().take(160).ifBlank { current.lastGiftNote },
                updatedBy = adminEmail,
                updatedAtMs = System.currentTimeMillis(),
            )
            if (snap.exists()) {
                docRef.update(doc.toUpdateMap(adminEmail)).await()
            } else {
                docRef.set(doc.toCreateMap(uid, adminEmail)).await()
            }
            Result.success(doc.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun grantAllUsers(
        targetUserIds: List<String>,
        addPoints: Int,
        addItemIds: Set<String>,
        note: String,
    ): Result<Int> {
        val cleanIds = targetUserIds.map { it.trim() }.filter { it.isNotEmpty() && it != "guest" }.distinct()
        if (cleanIds.isEmpty()) return Result.failure(IllegalArgumentException("No hay usuarios disponibles para recibir el regalo."))
        return try {
            requireDeveloperAdminEmail()
            var succeeded = 0
            cleanIds.forEach { uid ->
                val res = grantUserCoinsAndItems(
                    targetUserId = uid,
                    addPoints = addPoints,
                    addItemIds = addItemIds,
                    note = note,
                )
                if (res.isSuccess) succeeded++
            }
            Result.success(succeeded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_grants")
            Result.failure(e)
        }
    }

    suspend fun setUserBanStatus(
        targetUserId: String,
        username: String,
        banned: Boolean,
        reason: String,
        purgePublicProfile: Boolean = true,
    ): Result<UserBanRecord> {
        val uid = sanitizeFirestoreDocId(targetUserId.trim())
        if (targetUserId.isBlank() || targetUserId == "guest") {
            return Result.failure(IllegalArgumentException("Ingresa un UID de usuario válido."))
        }
        val docRef = db.collection("user_bans").document(uid)
        return try {
            val adminEmail = requireDeveloperAdminEmail()
            val snap = docRef.get().await()
            val cleanReason = if (banned) {
                reason.trim().ifBlank { "Cuenta suspendida por administración." }.take(240)
            } else {
                reason.trim().take(240)
            }
            val doc = UserBanRecordDoc(
                userId = uid,
                username = username.trim().take(40),
                banned = banned,
                reason = cleanReason,
                bannedBy = adminEmail,
                updatedAtMs = System.currentTimeMillis(),
            )
            if (snap.exists()) {
                docRef.update(doc.toUpdateMap(adminEmail)).await()
            } else {
                docRef.set(doc.toCreateMap(uid, adminEmail)).await()
            }
            if (banned && purgePublicProfile) {
                val publicRef = db.collection("public_profiles").document(uid)
                if (publicRef.get().await().exists()) {
                    publicRef.delete().await()
                }
            }
            Result.success(doc.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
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
}
