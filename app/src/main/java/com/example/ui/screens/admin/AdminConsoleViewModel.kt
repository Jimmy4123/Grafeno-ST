package com.example.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.concurrency.AppDispatchers
import com.example.data.remote.firebase.AdminControlRepository
import com.example.data.remote.firebase.CommunityLoadState
import com.example.data.remote.firebase.CommunityProfileRepository
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.AdminBatchCatalogFactory
import com.example.domain.model.GlobalEventAnnouncement
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StarterCosmeticsCatalog
import com.example.domain.model.StoreCatalogConfig
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.StoreItemRarity
import com.example.domain.model.UserAdminGrant
import com.example.domain.model.UserBanRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminConsoleViewModel(
    private val communityRepo: CommunityProfileRepository,
    private val adminRepo: AdminControlRepository,
) : ViewModel() {

    val isDeveloperAdmin: Boolean
        get() {
            val user = Firebase.auth.currentUser ?: return false
            return AdminAccessPolicy.isDeveloperAdmin(user.email, user.isEmailVerified)
        }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val catalogConfig: StateFlow<StoreCatalogConfig> = adminRepo.observeStoreCatalogConfig()
        .map { (it as? CommunityLoadState.Success)?.data ?: StoreCatalogConfig() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StoreCatalogConfig())

    val adminCatalogItems: StateFlow<List<StoreCosmeticItem>> = combine(
        communityRepo.observeStoreCosmetics(limitCount = 150L),
        catalogConfig,
    ) { remoteState, cfg ->
        val deletedIds = cfg.deletedItemIds
        val remoteItems = (remoteState as? CommunityLoadState.Success)?.data.orEmpty()
            .filterNot { it.itemId in deletedIds }
        val remoteIds = remoteItems.map { it.itemId }.toSet()
        val starters = StarterCosmeticsCatalog.storeStarterItems
            .filterNot { it.itemId in remoteIds || it.itemId in deletedIds }
        remoteItems + starters
    }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val deletedStarterItems: StateFlow<List<StoreCosmeticItem>> = catalogConfig
        .map { cfg ->
            StarterCosmeticsCatalog.storeStarterItems.filter { it.itemId in cfg.deletedItemIds }
        }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allEvents: StateFlow<List<GlobalEventAnnouncement>> = adminRepo.observeGlobalEvents(limitCount = 60L)
        .map { state ->
            (state as? CommunityLoadState.Success)?.data.orEmpty()
                .sortedWith(
                    compareByDescending<GlobalEventAnnouncement> { it.pinned }
                        .thenByDescending { it.active }
                        .thenByDescending { it.updatedAtMs },
                )
        }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val communityUsers: StateFlow<List<PublicUserProfile>> = communityRepo.observePublicProfiles(limitCount = 80L)
        .map { (it as? CommunityLoadState.Success)?.data.orEmpty() }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allGrants: StateFlow<Map<String, UserAdminGrant>> =
        if (isDeveloperAdmin) {
            adminRepo.observeAllAdminGrants(limitCount = 120L)
                .map { state ->
                    (state as? CommunityLoadState.Success)?.data.orEmpty().associateBy { it.userId }
                }
        } else {
            flowOf(emptyMap())
        }
            .flowOn(AppDispatchers.compute)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val allBans: StateFlow<Map<String, UserBanRecord>> =
        if (isDeveloperAdmin) {
            adminRepo.observeAllBanRecords(limitCount = 120L)
                .map { state ->
                    (state as? CommunityLoadState.Success)?.data.orEmpty().associateBy { it.userId }
                }
        } else {
            flowOf(emptyMap())
        }
            .flowOn(AppDispatchers.compute)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun dismissFeedback() {
        _feedbackMessage.value = null
    }

    // --- Store Catalog CRUD + Batch Spam + Starter Deletion ---

    fun saveStoreItem(item: StoreCosmeticItem, onSuccess: () -> Unit = {}) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = communityRepo.upsertAdminStoreCosmetic(item)
            _feedbackMessage.value = if (res.isSuccess) {
                "Artículo \"${item.title.trim()}\" guardado en Tienda Global."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al guardar artículo."
            }
            _busy.value = false
            if (res.isSuccess) onSuccess()
        }
    }

    fun toggleItemActive(item: StoreCosmeticItem) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = communityRepo.upsertAdminStoreCosmetic(item.copy(active = !item.active))
            _feedbackMessage.value = if (res.isSuccess) {
                if (!item.active) "\"${item.title}\" activado." else "\"${item.title}\" ocultado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo cambiar visibilidad."
            }
            _busy.value = false
        }
    }

    fun deleteAnyStoreItem(item: StoreCosmeticItem) {
        if (!isDeveloperAdmin) return
        val isStarter = StarterCosmeticsCatalog.storeStarterItems.any { it.itemId == item.itemId }
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.deleteAnyStoreItem(itemId = item.itemId, isStarterItem = isStarter)
            _feedbackMessage.value = if (res.isSuccess) {
                "Artículo \"${item.title}\" eliminado globalmente."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar el artículo."
            }
            _busy.value = false
        }
    }

    fun restoreStarterItem(itemId: String) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.restoreStarterItems(setOf(itemId))
            _feedbackMessage.value = if (res.isSuccess) {
                "Artículo predeterminado restaurado en el catálogo."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo restaurar."
            }
            _busy.value = false
        }
    }

    fun restoreAllStarters() {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.restoreStarterItems(null)
            _feedbackMessage.value = if (res.isSuccess) {
                "Todos los artículos predeterminados restaurados."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al restaurar predeterminados."
            }
            _busy.value = false
        }
    }

    fun publishBatchStoreDrop(
        category: StoreCategory,
        count: Int,
        prefix: String,
        priceOverride: Int?,
        rarityOverride: StoreItemRarity?,
    ) {
        if (!isDeveloperAdmin) return
        val batchItems = AdminBatchCatalogFactory.buildBatchItems(
            categoryFilter = category,
            count = count,
            prefix = prefix,
            priceOverride = priceOverride,
            rarityOverride = rarityOverride,
        )
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.publishBatchStoreCosmetics(batchItems)
            _feedbackMessage.value = if (res.isSuccess) {
                "${res.getOrDefault(batchItems.size)} artículos publicados en lote en la tienda."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al publicar el lote."
            }
            _busy.value = false
        }
    }

    // --- Global Events & Announcements ---

    fun saveGlobalEvent(event: GlobalEventAnnouncement, onSuccess: () -> Unit = {}) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.upsertGlobalEvent(event)
            _feedbackMessage.value = if (res.isSuccess) {
                "Evento \"${event.title.trim()}\" publicado globalmente."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al publicar evento."
            }
            _busy.value = false
            if (res.isSuccess) onSuccess()
        }
    }

    fun toggleEventActive(event: GlobalEventAnnouncement) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.upsertGlobalEvent(event.copy(active = !event.active))
            _feedbackMessage.value = if (res.isSuccess) {
                if (!event.active) "Evento activado." else "Evento pausado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar evento."
            }
            _busy.value = false
        }
    }

    fun toggleEventPinned(event: GlobalEventAnnouncement) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.upsertGlobalEvent(event.copy(pinned = !event.pinned))
            _feedbackMessage.value = if (res.isSuccess) {
                if (!event.pinned) "Evento fijado arriba." else "Evento desfijado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al fijar evento."
            }
            _busy.value = false
        }
    }

    fun deleteGlobalEvent(eventId: String) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.deleteGlobalEvent(eventId)
            _feedbackMessage.value = if (res.isSuccess) {
                "Evento eliminado."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar evento."
            }
            _busy.value = false
        }
    }

    fun publishSpamEventsBurst(customTitlePrefix: String = "") {
        if (!isDeveloperAdmin) return
        val now = System.currentTimeMillis()
        val tagPrefix = customTitlePrefix.trim().take(20)
        val label = if (tagPrefix.isNotEmpty()) "$tagPrefix • " else ""
        val burst = listOf(
            GlobalEventAnnouncement(
                eventId = "evt_burst_${now}_1",
                title = "${label}Drop Especial de Tienda",
                message = "Nuevos marcos, banners y efectos disponibles ahora mismo en la pestaña Tienda.",
                badgeLabel = "Drop",
                accentColorHex = "#33C9FF",
                bonusPointsHint = 150,
                active = true,
                pinned = true,
            ),
            GlobalEventAnnouncement(
                eventId = "evt_burst_${now}_2",
                title = "${label}Semana de Puntos Extra",
                message = "Completa episodios y añade tus favoritos a tu vitrina pública para desbloquear cosméticos limitados.",
                badgeLabel = "Evento",
                accentColorHex = "#A77BFF",
                bonusPointsHint = 300,
                active = true,
                pinned = false,
            ),
            GlobalEventAnnouncement(
                eventId = "evt_burst_${now}_3",
                title = "${label}Recompensas Activas",
                message = "Revisa tu perfil y personaliza tu identidad global con nuevos colores y efectos.",
                badgeLabel = "Aviso",
                accentColorHex = "#F59E0B",
                bonusPointsHint = 0,
                active = true,
                pinned = false,
            ),
        )
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.publishBatchGlobalEvents(burst)
            _feedbackMessage.value = if (res.isSuccess) {
                "${res.getOrDefault(burst.size)} eventos globales lanzados."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al lanzar eventos."
            }
            _busy.value = false
        }
    }

    // --- Gifts: Coins & Store Items ---

    fun giftUserCoinsAndItems(
        targetUserId: String,
        addPoints: Int,
        resetBonusPoints: Boolean = false,
        addItemIds: Set<String> = emptySet(),
        note: String = "",
    ) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.grantUserCoinsAndItems(
                targetUserId = targetUserId,
                addPoints = addPoints,
                resetBonusPoints = resetBonusPoints,
                addItemIds = addItemIds,
                note = note,
            )
            _feedbackMessage.value = if (res.isSuccess) {
                val g = res.getOrThrow()
                "Regalo aplicado a ${targetUserId.take(10)}… • Bonus total: ${g.bonusPoints} pts • ${g.giftedItemIds.size} cosméticos."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo entregar el regalo."
            }
            _busy.value = false
        }
    }

    fun giftAllCommunityUsers(
        addPoints: Int,
        addItemIds: Set<String>,
        note: String,
    ) {
        if (!isDeveloperAdmin) return
        val uids = communityUsers.value.map { it.userId }.filter { it.isNotBlank() && it != "guest" }
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.grantAllUsers(
                targetUserIds = uids,
                addPoints = addPoints,
                addItemIds = addItemIds,
                note = note,
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "Regalo entregado a ${res.getOrDefault(0)} cuentas de Comunidad."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar regalo masivo."
            }
            _busy.value = false
        }
    }

    // --- Account Moderation / Bans ---

    fun setUserBanStatus(
        targetUserId: String,
        username: String,
        banned: Boolean,
        reason: String,
        purgePublicProfile: Boolean = true,
    ) {
        if (!isDeveloperAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.setUserBanStatus(
                targetUserId = targetUserId,
                username = username,
                banned = banned,
                reason = reason,
                purgePublicProfile = purgePublicProfile,
            )
            _feedbackMessage.value = if (res.isSuccess) {
                if (banned) {
                    "Cuenta ${username.ifBlank { targetUserId.take(10) }} baneada."
                } else {
                    "Cuenta ${username.ifBlank { targetUserId.take(10) }} desbaneada."
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al actualizar estado de cuenta."
            }
            _busy.value = false
        }
    }

    companion object {
        fun factory(
            communityRepo: CommunityProfileRepository,
            adminRepo: AdminControlRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminConsoleViewModel(
                    communityRepo = communityRepo,
                    adminRepo = adminRepo,
                ) as T
            }
        }
    }
}
