package com.example.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.concurrency.AppDispatchers
import com.example.data.remote.firebase.AdminControlRepository
import com.example.data.remote.firebase.CommunityLoadState
import com.example.data.remote.firebase.CommunityProfileRepository
import com.example.domain.model.AdminAccessState
import com.example.domain.model.AdminAuditLogEntry
import com.example.domain.model.AdminBatchCatalogFactory
import com.example.domain.model.AdminRoleRecord
import com.example.domain.model.BanDurationOption
import com.example.domain.model.EconomyConfig
import com.example.domain.model.GlobalEventAnnouncement
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StarterCosmeticsCatalog
import com.example.domain.model.StoreCatalogConfig
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.StoreItemRarity
import com.example.domain.model.UserAdminGrant
import com.example.domain.model.UserBanRecord
import com.example.ui.components.AppNotificationHub
import com.example.ui.components.NotificationSeverity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AdminConsoleViewModel(
    private val communityRepo: CommunityProfileRepository,
    private val adminRepo: AdminControlRepository,
    private val notificationHub: AppNotificationHub,
    private val currentUserId: String,
) : ViewModel() {

    val adminAccess: StateFlow<AdminAccessState> = adminRepo.observeOwnAdminAccessState(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminAccessState())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val catalogConfig: StateFlow<StoreCatalogConfig> = adminRepo.observeStoreCatalogConfig()
        .map { (it as? CommunityLoadState.Success)?.data ?: StoreCatalogConfig() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StoreCatalogConfig())

    val economyConfig: StateFlow<EconomyConfig> = adminRepo.observeEconomyConfig()
        .map { (it as? CommunityLoadState.Success)?.data ?: EconomyConfig() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EconomyConfig())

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

    val communityUsers: StateFlow<List<PublicUserProfile>> = communityRepo.observePublicProfiles(limitCount = 120L)
        .map { (it as? CommunityLoadState.Success)?.data.orEmpty() }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allGrants: StateFlow<Map<String, UserAdminGrant>> = adminAccess
        .flatMapLatest { access ->
            if (access.canGrantRewards) {
                adminRepo.observeAllAdminGrants(limitCount = 120L)
                    .map { state ->
                        (state as? CommunityLoadState.Success)?.data.orEmpty().associateBy { it.userId }
                    }
            } else {
                flowOf(emptyMap())
            }
        }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val allBans: StateFlow<Map<String, UserBanRecord>> = adminAccess
        .flatMapLatest { access ->
            if (access.canModerateUsers) {
                adminRepo.observeAllBanRecords(limitCount = 120L)
                    .map { state ->
                        (state as? CommunityLoadState.Success)?.data.orEmpty().associateBy { it.userId }
                    }
            } else {
                flowOf(emptyMap())
            }
        }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val allAdminRoles: StateFlow<List<AdminRoleRecord>> = adminAccess
        .flatMapLatest { access ->
            if (access.canManageRoles) {
                adminRepo.observeAllAdminRoles(limitCount = 100L)
                    .map { (it as? CommunityLoadState.Success)?.data.orEmpty() }
            } else {
                flowOf(emptyList())
            }
        }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val auditLogs: StateFlow<List<AdminAuditLogEntry>> = adminAccess
        .flatMapLatest { access ->
            if (access.hasAnyAccess) {
                adminRepo.observeAuditLogs(limitCount = 80L)
                    .map { (it as? CommunityLoadState.Success)?.data.orEmpty() }
            } else {
                flowOf(emptyList())
            }
        }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun postNotice(
        message: String,
        severity: NotificationSeverity = NotificationSeverity.INFO,
        dedupKey: String? = null,
    ) {
        viewModelScope.launch {
            notificationHub.post(
                message = message,
                severity = severity,
                dedupKey = dedupKey,
            )
        }
    }

    private fun requireCap(
        check: (AdminAccessState) -> Boolean,
        deniedMsg: String = "No tienes permiso para realizar esta acción.",
    ): Boolean {
        val allowed = check(adminAccess.value)
        if (!allowed) {
            postNotice(deniedMsg, NotificationSeverity.WARNING, "admin_denied")
        }
        return allowed
    }

    // --- Store Catalog CRUD + Batch Publishing + Starter Restoration ---

    fun saveStoreItem(item: StoreCosmeticItem, onSuccess: () -> Unit = {}) {
        if (!requireCap({ it.canManageCatalog }, "Sin permisos para editar el catálogo.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = communityRepo.upsertAdminStoreCosmetic(item)
            if (res.isSuccess) {
                postNotice(
                    message = "Artículo \"${item.title.trim()}\" guardado en Tienda Global.",
                    severity = NotificationSeverity.SUCCESS,
                    dedupKey = "admin_item_save",
                )
            } else {
                postNotice(
                    message = res.exceptionOrNull()?.localizedMessage ?: "Error al guardar artículo.",
                    severity = NotificationSeverity.ERROR,
                    dedupKey = "admin_item_err",
                )
            }
            _busy.value = false
            if (res.isSuccess) onSuccess()
        }
    }

    fun toggleItemActive(item: StoreCosmeticItem) {
        if (!requireCap({ it.canManageCatalog }, "Sin permisos para cambiar visibilidad.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = communityRepo.upsertAdminStoreCosmetic(item.copy(active = !item.active))
            if (res.isSuccess) {
                postNotice(
                    message = if (!item.active) "\"${item.title}\" activado." else "\"${item.title}\" ocultado.",
                    severity = NotificationSeverity.INFO,
                    dedupKey = "admin_item_toggle_${item.itemId}",
                )
            } else {
                postNotice(
                    message = res.exceptionOrNull()?.localizedMessage ?: "No se pudo cambiar visibilidad.",
                    severity = NotificationSeverity.ERROR,
                )
            }
            _busy.value = false
        }
    }

    fun deleteAnyStoreItem(item: StoreCosmeticItem) {
        if (!requireCap({ it.canManageCatalog }, "Sin permisos para eliminar artículos.")) return
        val isStarter = StarterCosmeticsCatalog.storeStarterItems.any { it.itemId == item.itemId }
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.deleteAnyStoreItem(itemId = item.itemId, isStarterItem = isStarter)
            if (res.isSuccess) {
                postNotice(
                    message = "Artículo \"${item.title}\" eliminado del catálogo.",
                    severity = NotificationSeverity.SUCCESS,
                    dedupKey = "admin_item_delete",
                )
            } else {
                postNotice(
                    message = res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar el artículo.",
                    severity = NotificationSeverity.ERROR,
                )
            }
            _busy.value = false
        }
    }

    fun restoreStarterItem(itemId: String) {
        if (!requireCap({ it.canManageCatalog })) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.restoreStarterItems(setOf(itemId))
            if (res.isSuccess) {
                postNotice("Artículo predeterminado restaurado en el catálogo.", NotificationSeverity.SUCCESS)
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "No se pudo restaurar.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    fun restoreAllStarters() {
        if (!requireCap({ it.canManageCatalog })) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.restoreStarterItems(null)
            if (res.isSuccess) {
                postNotice("Todos los artículos predeterminados restaurados.", NotificationSeverity.SUCCESS)
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "Error al restaurar predeterminados.", NotificationSeverity.ERROR)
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
        if (!requireCap({ it.canManageCatalog })) return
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
            if (res.isSuccess) {
                postNotice(
                    message = "${res.getOrDefault(batchItems.size)} artículos publicados en lote en la tienda.",
                    severity = NotificationSeverity.SUCCESS,
                    dedupKey = "admin_batch_drop",
                )
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "Error al publicar el lote.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    // --- Global Events & Announcements ---

    fun saveGlobalEvent(event: GlobalEventAnnouncement, onSuccess: () -> Unit = {}) {
        if (!requireCap({ it.canManageEvents }, "Sin permisos para gestionar eventos.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.upsertGlobalEvent(event)
            if (res.isSuccess) {
                postNotice("Evento \"${event.title.trim()}\" publicado globalmente.", NotificationSeverity.SUCCESS)
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "Error al publicar evento.", NotificationSeverity.ERROR)
            }
            _busy.value = false
            if (res.isSuccess) onSuccess()
        }
    }

    fun toggleEventActive(event: GlobalEventAnnouncement) {
        if (!requireCap({ it.canManageEvents })) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.upsertGlobalEvent(event.copy(active = !event.active))
            if (res.isSuccess) {
                postNotice(if (!event.active) "Evento activado." else "Evento pausado.", NotificationSeverity.INFO)
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar evento.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    fun toggleEventPinned(event: GlobalEventAnnouncement) {
        if (!requireCap({ it.canManageEvents })) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.upsertGlobalEvent(event.copy(pinned = !event.pinned))
            if (res.isSuccess) {
                postNotice(if (!event.pinned) "Evento fijado arriba." else "Evento desfijado.", NotificationSeverity.INFO)
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "Error al fijar evento.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    fun deleteGlobalEvent(eventId: String) {
        if (!requireCap({ it.canManageEvents })) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.deleteGlobalEvent(eventId)
            if (res.isSuccess) {
                postNotice("Evento eliminado.", NotificationSeverity.SUCCESS)
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar evento.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    fun publishEventCollection(customTitlePrefix: String = "") {
        if (!requireCap({ it.canManageEvents })) return
        val now = System.currentTimeMillis()
        val tagPrefix = customTitlePrefix.trim().take(20)
        val label = if (tagPrefix.isNotEmpty()) "$tagPrefix • " else ""
        val collection = listOf(
            GlobalEventAnnouncement(
                eventId = "evt_pack_${now}_1",
                title = "${label}Drop Especial de Tienda",
                message = "Nuevos marcos, banners y efectos disponibles ahora mismo en la pestaña Tienda.",
                badgeLabel = "Drop",
                accentColorHex = "#33C9FF",
                bonusPointsHint = 150,
                active = true,
                pinned = true,
            ),
            GlobalEventAnnouncement(
                eventId = "evt_pack_${now}_2",
                title = "${label}Semana de Puntos Extra",
                message = "Completa episodios y añade tus favoritos a tu vitrina pública para desbloquear cosméticos limitados.",
                badgeLabel = "Evento",
                accentColorHex = "#A77BFF",
                bonusPointsHint = 300,
                active = true,
                pinned = false,
            ),
            GlobalEventAnnouncement(
                eventId = "evt_pack_${now}_3",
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
            val res = adminRepo.publishBatchGlobalEvents(collection)
            if (res.isSuccess) {
                postNotice("${res.getOrDefault(collection.size)} eventos globales publicados.", NotificationSeverity.SUCCESS)
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "Error al publicar colección.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    // --- Economy Configuration ---

    fun saveEconomyConfig(config: EconomyConfig) {
        if (!requireCap({ it.canManageEconomy }, "Sin permisos para configurar la economía.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.saveEconomyConfig(config)
            if (res.isSuccess) {
                postNotice("Parámetros de economía actualizados.", NotificationSeverity.SUCCESS, "admin_economy")
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "Error al guardar economía.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    // --- Gifts: Coins (+/-) & Store Items ---

    fun giftUserCoinsAndItems(
        targetUserId: String,
        pointsDelta: Int,
        resetBonusPoints: Boolean = false,
        addItemIds: Set<String> = emptySet(),
        removeItemIds: Set<String> = emptySet(),
        note: String = "",
    ) {
        if (!requireCap({ it.canGrantRewards }, "Sin permisos para gestionar recompensas.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.grantUserCoinsAndItems(
                targetUserId = targetUserId,
                pointsDelta = pointsDelta,
                resetBonusPoints = resetBonusPoints,
                addItemIds = addItemIds,
                removeItemIds = removeItemIds,
                note = note,
            )
            if (res.isSuccess) {
                val g = res.getOrThrow()
                postNotice(
                    message = "Ajuste aplicado • Bonus actual: ${g.bonusPoints} pts • ${g.giftedItemIds.size} cosméticos.",
                    severity = NotificationSeverity.SUCCESS,
                    dedupKey = "admin_gift_user",
                )
            } else {
                postNotice(
                    message = res.exceptionOrNull()?.localizedMessage ?: "No se pudo aplicar el ajuste.",
                    severity = NotificationSeverity.ERROR,
                )
            }
            _busy.value = false
        }
    }

    fun giftAllCommunityUsers(
        pointsDelta: Int,
        addItemIds: Set<String>,
        note: String,
    ) {
        if (!requireCap({ it.canGrantRewards }, "Sin permisos para enviar recompensas masivas.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.grantAllCommunityUsersPaginated(
                pointsDelta = pointsDelta,
                addItemIds = addItemIds,
                note = note,
            )
            if (res.isSuccess) {
                postNotice(
                    message = "Recompensa entregada a ${res.getOrDefault(0)} cuentas de Comunidad.",
                    severity = NotificationSeverity.SUCCESS,
                    dedupKey = "admin_gift_all",
                )
            } else {
                postNotice(
                    message = res.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar recompensa global.",
                    severity = NotificationSeverity.ERROR,
                )
            }
            _busy.value = false
        }
    }

    // --- Account Moderation / Bans / Force Handle Rename ---

    fun setUserBanStatus(
        targetUserId: String,
        username: String,
        banned: Boolean,
        reason: String,
        duration: BanDurationOption = BanDurationOption.PERMANENT,
        purgePublicProfile: Boolean = true,
    ) {
        if (!requireCap({ it.canModerateUsers }, "Sin permisos para moderar cuentas.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.setUserBanStatus(
                targetUserId = targetUserId,
                username = username,
                banned = banned,
                reason = reason,
                duration = duration,
                purgePublicProfile = purgePublicProfile,
            )
            if (res.isSuccess) {
                val displayTarget = username.ifBlank { targetUserId.take(10) }
                postNotice(
                    message = if (banned) {
                        "Cuenta $displayTarget suspendida (${duration.label})."
                    } else {
                        "Suspensión levantada para $displayTarget."
                    },
                    severity = NotificationSeverity.SUCCESS,
                    dedupKey = "admin_ban_$targetUserId",
                )
            } else {
                postNotice(
                    message = res.exceptionOrNull()?.localizedMessage ?: "Error al actualizar estado de cuenta.",
                    severity = NotificationSeverity.ERROR,
                )
            }
            _busy.value = false
        }
    }

    fun forceRenameUserHandle(
        targetUserId: String,
        newRawHandle: String,
        reason: String,
        onSuccess: () -> Unit = {},
    ) {
        if (!requireCap({ it.canModerateUsers }, "Sin permisos para renombrar alias.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.forceRenameUserHandle(
                targetUserId = targetUserId,
                newRawHandle = newRawHandle,
                reason = reason,
            )
            if (res.isSuccess) {
                postNotice(
                    message = "Alias actualizado a @${res.getOrThrow()}.",
                    severity = NotificationSeverity.SUCCESS,
                    dedupKey = "admin_rename_$targetUserId",
                )
                onSuccess()
            } else {
                postNotice(
                    message = res.exceptionOrNull()?.localizedMessage ?: "No se pudo cambiar el @usuario.",
                    severity = NotificationSeverity.ERROR,
                )
            }
            _busy.value = false
        }
    }

    // --- Delegated Roles (Super Admin only) ---

    fun upsertAdminRole(role: AdminRoleRecord, onSuccess: () -> Unit = {}) {
        if (!requireCap({ it.canManageRoles }, "Solo el Super Admin puede gestionar roles.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.upsertAdminRole(role)
            if (res.isSuccess) {
                postNotice("Rol \"${res.getOrThrow().displayLabel}\" guardado.", NotificationSeverity.SUCCESS)
                onSuccess()
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "Error al guardar rol.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    fun revokeAdminRole(targetUserId: String) {
        if (!requireCap({ it.canManageRoles }, "Solo el Super Admin puede revocar roles.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.revokeAdminRole(targetUserId)
            if (res.isSuccess) {
                postNotice("Permisos delegados revocados.", NotificationSeverity.SUCCESS)
            } else {
                postNotice(res.exceptionOrNull()?.localizedMessage ?: "No se pudo revocar el rol.", NotificationSeverity.ERROR)
            }
            _busy.value = false
        }
    }

    // --- Admin Identity & Exclusive Customization ---

    fun saveAdminIdentityStyle(
        targetUserId: String,
        style: com.example.domain.model.AdminIdentityStyle,
        resetToGoldDefault: Boolean = false,
        onSaved: (com.example.domain.model.AdminIdentityStyle) -> Unit = {},
    ) {
        if (!requireCap({ it.canCustomizeIdentity }, "Sin permisos para personalizar identidad.")) return
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.updateAdminIdentityStyle(
                targetUserId = targetUserId,
                style = style,
                resetToGoldDefault = resetToGoldDefault,
            )
            if (res.isSuccess) {
                postNotice(
                    message = if (resetToGoldDefault) {
                        "Identidad restaurada al dorado predeterminado."
                    } else {
                        "Personalización exclusiva guardada."
                    },
                    severity = NotificationSeverity.SUCCESS,
                    dedupKey = "admin_identity_save",
                )
                onSaved(res.getOrThrow())
            } else {
                postNotice(
                    message = res.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar la personalización.",
                    severity = NotificationSeverity.ERROR,
                    dedupKey = "admin_identity_err",
                )
            }
            _busy.value = false
        }
    }

    companion object {
        fun factory(
            communityRepo: CommunityProfileRepository,
            adminRepo: AdminControlRepository,
            notificationHub: AppNotificationHub,
            currentUserId: String,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminConsoleViewModel(
                    communityRepo = communityRepo,
                    adminRepo = adminRepo,
                    notificationHub = notificationHub,
                    currentUserId = currentUserId,
                ) as T
            }
        }
    }
}
