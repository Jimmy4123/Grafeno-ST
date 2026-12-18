package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.network.UrlSecurity
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.FrameOrnament
import com.example.domain.model.FrameShape
import com.example.domain.model.FrameStrokeStyle
import com.example.domain.model.MediaSourceType
import com.example.domain.model.ModularEffectConfig
import com.example.domain.model.ModularFrameConfig
import com.example.domain.model.ProfileArtworkCatalog
import com.example.domain.model.ProfileEffectType
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StarterCosmeticsCatalog
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.StoreItemRarity
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.components.ProfileBannerBackdrop
import com.example.ui.components.parseHexColorOrFallback
import com.example.ui.screens.profile.ColorSwatchPickerRow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

fun LazyListScope.adminCatalogTabItems(
    catalogItems: List<StoreCosmeticItem>,
    deletedStarters: List<StoreCosmeticItem>,
    ownProfile: PublicUserProfile,
    busy: Boolean,
    editingItem: StoreCosmeticItem?,
    showEditor: Boolean,
    onOpenCreate: () -> Unit,
    onEditItem: (StoreCosmeticItem) -> Unit,
    onCloseEditor: () -> Unit,
    onSaveItem: (StoreCosmeticItem) -> Unit,
    onToggleActive: (StoreCosmeticItem) -> Unit,
    onDeleteAnyItem: (StoreCosmeticItem) -> Unit,
    onRestoreStarter: (String) -> Unit,
    onRestoreAllStarters: () -> Unit,
    onPublishBatch: (StoreCategory, Int, String, Int?, StoreItemRarity?) -> Unit,
) {
    item(key = "admin_catalog_actions") {
        AdminCatalogActionsCard(
            busy = busy,
            totalItems = catalogItems.size,
            onOpenCreate = onOpenCreate,
            onPublishBatch = onPublishBatch,
        )
    }

    if (showEditor) {
        item(key = "admin_catalog_editor_${editingItem?.itemId ?: "new"}") {
            AdminCosmeticEditorCard(
                initialItem = editingItem,
                ownProfile = ownProfile,
                busy = busy,
                onSave = onSaveItem,
                onCancel = onCloseEditor,
            )
        }
    }

    item(key = "admin_catalog_list_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Artículos en tienda (${catalogItems.size})",
                style = MaterialTheme.typography.titleMedium,
                color = KoriPalette.TextPrimary,
            )
            Text(
                text = "Incluye predeterminados",
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextSecondary,
            )
        }
    }

    if (catalogItems.isEmpty()) {
        item(key = "admin_catalog_empty") {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "El catálogo está vacío. Crea un artículo o publica un lote arriba.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        }
    } else {
        items(catalogItems, key = { "admin_cat_${it.itemId}" }) { item ->
            val isStarter = StarterCosmeticsCatalog.storeStarterItems.any { it.itemId == item.itemId }
            var confirmDelete by remember(item.itemId) { mutableStateOf(false) }
            if (confirmDelete) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Eliminar artículo") },
                    text = {
                        Text("¿Seguro que deseas eliminar \"${item.title}\" del catálogo global?")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                confirmDelete = false
                                onDeleteAnyItem(item)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.ErrorRed),
                        ) {
                            Text("Eliminar", color = KoriPalette.TextPrimary)
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { confirmDelete = false }) {
                            Text("Cancelar")
                        }
                    },
                )
            }
            AdminStoreCatalogRow(
                item = item,
                isStarter = isStarter,
                busy = busy,
                onEdit = { onEditItem(item) },
                onToggleActive = { onToggleActive(item) },
                onDelete = { confirmDelete = true },
            )
        }
    }

    if (deletedStarters.isNotEmpty()) {
        item(key = "admin_deleted_starters") {
            AdminDeletedStartersCard(
                deletedStarters = deletedStarters,
                busy = busy,
                onRestoreOne = onRestoreStarter,
                onRestoreAll = onRestoreAllStarters,
            )
        }
    }
}

@Composable
private fun AdminCatalogActionsCard(
    busy: Boolean,
    totalItems: Int,
    onOpenCreate: () -> Unit,
    onPublishBatch: (StoreCategory, Int, String, Int?, StoreItemRarity?) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var batchCategory by remember { mutableStateOf(StoreCategory.ALL) }
    var batchCount by remember { mutableStateOf(5) }
    var batchPrefix by remember { mutableStateOf("") }
    var batchPriceText by remember { mutableStateOf("") }
    var showBatchPanel by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        borderColor = KoriPalette.BadgeAmber.copy(alpha = 0.4f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gestión de Tienda Global",
                        style = MaterialTheme.typography.titleMedium,
                        color = KoriPalette.TextPrimary,
                    )
                    Text(
                        text = "$totalItems artículos activos/ocultos • Edición y borrado total",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextSecondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenCreate,
                    enabled = !busy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_new_item_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = presetTheme.primaryAccent,
                        contentColor = presetTheme.onPrimaryAccent,
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo artículo", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { showBatchPanel = !showBatchPanel },
                    enabled = !busy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_toggle_batch_drop"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, KoriPalette.BadgeAmber.copy(alpha = 0.65f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = KoriPalette.BadgeAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Lote rápido", color = KoriPalette.BadgeAmber, fontWeight = FontWeight.Bold)
                }
            }

            if (showBatchPanel) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Publicar varios artículos en lote",
                        style = MaterialTheme.typography.labelLarge,
                        color = KoriPalette.BadgeAmber,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StoreCategory.entries.forEach { cat ->
                            val selected = batchCategory == cat
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { batchCategory = cat },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 8).forEach { qty ->
                            val selected = batchCount == qty
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { batchCount = qty },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) KoriPalette.BadgeAmber.copy(alpha = 0.22f) else presetTheme.glassSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) KoriPalette.BadgeAmber else presetTheme.glassBorder,
                                ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$qty artículos",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) KoriPalette.BadgeAmber else KoriPalette.TextSecondary,
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = batchPrefix,
                            onValueChange = { if (it.length <= 18) batchPrefix = it },
                            label = { Text("Prefijo opcional") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(14.dp),
                            colors = adminInputColors(),
                        )
                        OutlinedTextField(
                            value = batchPriceText,
                            onValueChange = { raw ->
                                if (raw.all { it.isDigit() } && raw.length <= 5) batchPriceText = raw
                            },
                            label = { Text("Precio (auto)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = adminInputColors(),
                        )
                    }

                    Button(
                        onClick = {
                            onPublishBatch(
                                batchCategory,
                                batchCount,
                                batchPrefix,
                                batchPriceText.toIntOrNull(),
                                null,
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_publish_batch_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KoriPalette.BadgeAmber,
                            contentColor = presetTheme.onPrimaryAccent,
                        ),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Publicar $batchCount en Tienda", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStoreCatalogRow(
    item: StoreCosmeticItem,
    isStarter: Boolean,
    busy: Boolean,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val rarityColor = parseHexColorOrFallback(item.rarity.accentHex, presetTheme.primaryAccent)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_catalog_row_${item.itemId}"),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.category.singularLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = presetTheme.primaryAccent,
                    )
                    Text(
                        text = "${item.pricePoints} pts",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.BadgeAmber,
                    )
                    Text(
                        text = item.rarity.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = rarityColor,
                    )
                    if (isStarter) {
                        Text(
                            text = "• Base",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextMuted,
                        )
                    }
                    if (!item.active) {
                        Text(
                            text = "• Oculto",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.ErrorRed,
                        )
                    }
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KoriPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onEdit,
                enabled = !busy,
                modifier = Modifier.testTag("admin_edit_${item.itemId}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Editar ${item.title}",
                    tint = presetTheme.primaryAccent,
                )
            }
            IconButton(
                onClick = onToggleActive,
                enabled = !busy,
                modifier = Modifier.testTag("admin_visibility_${item.itemId}"),
            ) {
                Icon(
                    imageVector = if (item.active) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = "Alternar visibilidad",
                    tint = if (item.active) KoriPalette.BadgeEmerald else KoriPalette.TextMuted,
                )
            }
            IconButton(
                onClick = onDelete,
                enabled = !busy,
                modifier = Modifier.testTag("admin_delete_${item.itemId}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar ${item.title}",
                    tint = KoriPalette.ErrorRed,
                )
            }
        }
    }
}

@Composable
private fun AdminDeletedStartersCard(
    deletedStarters: List<StoreCosmeticItem>,
    busy: Boolean,
    onRestoreOne: (String) -> Unit,
    onRestoreAll: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Predeterminados eliminados (${deletedStarters.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = KoriPalette.TextPrimary,
                )
                OutlinedButton(
                    onClick = onRestoreAll,
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restaurar todos")
                }
            }
            deletedStarters.forEach { starter ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${starter.category.singularLabel}: ${starter.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriPalette.TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { onRestoreOne(starter.itemId) },
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Text("Restaurar", color = presetTheme.primaryAccent)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCosmeticEditorCard(
    initialItem: StoreCosmeticItem?,
    ownProfile: PublicUserProfile,
    busy: Boolean,
    onSave: (StoreCosmeticItem) -> Unit,
    onCancel: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var category by remember(initialItem) {
        mutableStateOf(
            if (initialItem == null || initialItem.category == StoreCategory.ALL) StoreCategory.FRAME else initialItem.category,
        )
    }
    var title by remember(initialItem) { mutableStateOf(initialItem?.title ?: "") }
    var description by remember(initialItem) { mutableStateOf(initialItem?.description ?: "") }
    var priceText by remember(initialItem) { mutableStateOf((initialItem?.pricePoints ?: 180).toString()) }
    var rarity by remember(initialItem) { mutableStateOf(initialItem?.rarity ?: StoreItemRarity.FEATURED) }
    var activeFlag by remember(initialItem) { mutableStateOf(initialItem?.active ?: true) }
    var featuredFlag by remember(initialItem) { mutableStateOf(initialItem?.featured ?: true) }
    var mediaType by remember(initialItem) { mutableStateOf(initialItem?.mediaType ?: MediaSourceType.PRESET) }
    var mediaValue by remember(initialItem) {
        mutableStateOf(initialItem?.mediaValue ?: ProfileArtworkCatalog.DEFAULT_AVATAR_ID)
    }
    var httpsUrlInput by remember(initialItem) {
        mutableStateOf(if (initialItem?.mediaType == MediaSourceType.HTTPS_URL) initialItem.mediaValue else "")
    }
    var frameConfig by remember(initialItem) { mutableStateOf(initialItem?.frameConfig?.clamped() ?: ModularFrameConfig()) }
    var effectConfig by remember(initialItem) { mutableStateOf(initialItem?.effectConfig?.clamped() ?: ModularEffectConfig()) }
    var formError by remember(initialItem) { mutableStateOf<String?>(null) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_cosmetic_editor_card"),
        shape = RoundedCornerShape(22.dp),
        borderColor = presetTheme.primaryAccent.copy(alpha = 0.45f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (initialItem == null) "Nuevo artículo global" else "Editar: ${initialItem.title}",
                style = MaterialTheme.typography.titleMedium,
                color = KoriPalette.TextPrimary,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, presetTheme.glassBorder, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                ProfileBannerBackdrop(
                    bannerType = if (category == StoreCategory.BANNER) mediaType else ownProfile.bannerType,
                    bannerValue = if (category == StoreCategory.BANNER) mediaValue else ownProfile.bannerValue,
                    effectConfig = if (category == StoreCategory.EFFECT) effectConfig else ownProfile.activeEffect,
                    modifier = Modifier.fillMaxSize(),
                )
                if (category == StoreCategory.AVATAR || category == StoreCategory.FRAME) {
                    ModularFramedAvatar(
                        avatarType = if (category == StoreCategory.AVATAR) mediaType else ownProfile.avatarType,
                        avatarValue = if (category == StoreCategory.AVATAR) mediaValue else ownProfile.avatarValue,
                        username = ownProfile.username,
                        frameConfig = if (category == StoreCategory.FRAME) frameConfig else ownProfile.activeFrame,
                        size = 80.dp,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StoreCategory.purchasableCategories.forEach { cat ->
                    val selected = category == cat
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                category = cat
                                if (mediaType == MediaSourceType.PRESET) {
                                    mediaValue = when (cat) {
                                        StoreCategory.AVATAR -> ProfileArtworkCatalog.DEFAULT_AVATAR_ID
                                        StoreCategory.BANNER -> ProfileArtworkCatalog.DEFAULT_BANNER_ID
                                        else -> ""
                                    }
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cat.singularLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 50) title = it },
                label = { Text("Título del artículo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 180) description = it },
                label = { Text("Descripción") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            OutlinedTextField(
                value = priceText,
                onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 6) priceText = raw },
                label = { Text("Precio (pts)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StoreItemRarity.entries.forEach { r ->
                    val selected = rarity == r
                    val rc = parseHexColorOrFallback(r.accentHex, presetTheme.primaryAccent)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { rarity = r },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) rc.copy(alpha = 0.22f) else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) rc else presetTheme.glassBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = r.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) rc else KoriPalette.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            when (category) {
                StoreCategory.AVATAR, StoreCategory.BANNER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            MediaSourceType.PRESET to "Preset interno",
                            MediaSourceType.HTTPS_URL to "URL pública https://",
                        ).forEach { (type, label) ->
                            val selected = mediaType == type
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { mediaType = type },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) presetTheme.primaryAccent else presetTheme.glassBorder),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                                    )
                                }
                            }
                        }
                    }

                    if (mediaType == MediaSourceType.PRESET) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val presets = if (category == StoreCategory.AVATAR) {
                                ProfileArtworkCatalog.avatarPresets.map { it.id to it.label }
                            } else {
                                ProfileArtworkCatalog.bannerPresets.map { it.id to it.label }
                            }
                            presets.forEach { (id, label) ->
                                val selected = mediaValue == id
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { mediaValue = id },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = httpsUrlInput,
                            onValueChange = {
                                httpsUrlInput = it
                                mediaValue = it.trim()
                            },
                            label = { Text("URL pública https:// (PNG/JPG/WebP)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = adminInputColors(),
                        )
                    }
                }

                StoreCategory.FRAME -> {
                    AdminChoiceChipsRow(
                        label = "Geometría",
                        items = FrameShape.entries.map { it to it.label },
                        selected = frameConfig.shape,
                        onSelect = { frameConfig = frameConfig.copy(shape = it) },
                    )
                    AdminChoiceChipsRow(
                        label = "Trazo",
                        items = FrameStrokeStyle.entries.map { it to it.label },
                        selected = frameConfig.strokeStyle,
                        onSelect = { frameConfig = frameConfig.copy(strokeStyle = it) },
                    )
                    AdminChoiceChipsRow(
                        label = "Ornamento",
                        items = FrameOrnament.entries.map { it to it.label },
                        selected = frameConfig.ornament,
                        onSelect = { frameConfig = frameConfig.copy(ornament = it) },
                    )
                    ColorSwatchPickerRow(
                        label = "Color primario",
                        selectedHex = frameConfig.primaryColorHex,
                        onSelectHex = { frameConfig = frameConfig.copy(primaryColorHex = it) },
                    )
                    ColorSwatchPickerRow(
                        label = "Color secundario",
                        selectedHex = frameConfig.secondaryColorHex,
                        onSelectHex = { frameConfig = frameConfig.copy(secondaryColorHex = it) },
                    )
                    Text(
                        text = "Grosor: ${String.format("%.1f", frameConfig.strokeWidthDp)} dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextSecondary,
                    )
                    Slider(
                        value = frameConfig.strokeWidthDp,
                        onValueChange = { frameConfig = frameConfig.copy(strokeWidthDp = it) },
                        valueRange = 1.5f..8.0f,
                        colors = SliderDefaults.colors(thumbColor = presetTheme.primaryAccent, activeTrackColor = presetTheme.primaryAccent),
                    )
                }

                StoreCategory.EFFECT -> {
                    AdminChoiceChipsRow(
                        label = "Tipo de efecto",
                        items = ProfileEffectType.entries.map { it to it.label },
                        selected = effectConfig.effectType,
                        onSelect = { effectConfig = effectConfig.copy(effectType = it) },
                    )
                    ColorSwatchPickerRow(
                        label = "Color acento",
                        selectedHex = effectConfig.accentColorHex,
                        onSelectHex = { effectConfig = effectConfig.copy(accentColorHex = it) },
                    )
                    ColorSwatchPickerRow(
                        label = "Color secundario",
                        selectedHex = effectConfig.secondaryColorHex,
                        onSelectHex = { effectConfig = effectConfig.copy(secondaryColorHex = it) },
                    )
                    Text(
                        text = "Intensidad: ${(effectConfig.intensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextSecondary,
                    )
                    Slider(
                        value = effectConfig.intensity,
                        onValueChange = { effectConfig = effectConfig.copy(intensity = it) },
                        valueRange = 0.1f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = presetTheme.primaryAccent, activeTrackColor = presetTheme.primaryAccent),
                    )
                }

                StoreCategory.ALL -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Visible en catálogo", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextPrimary)
                Switch(
                    checked = activeFlag,
                    onCheckedChange = { activeFlag = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = presetTheme.onPrimaryAccent, checkedTrackColor = presetTheme.primaryAccent),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Destacado arriba", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextPrimary)
                Switch(
                    checked = featuredFlag,
                    onCheckedChange = { featuredFlag = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = presetTheme.onPrimaryAccent, checkedTrackColor = presetTheme.primaryAccent),
                )
            }

            formError?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Cancelar", color = KoriPalette.TextSecondary)
                }
                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        if (cleanTitle.length < 2) {
                            formError = "El título debe tener al menos 2 caracteres."
                            return@Button
                        }
                        if ((category == StoreCategory.AVATAR || category == StoreCategory.BANNER) && mediaType == MediaSourceType.HTTPS_URL) {
                            val validated = UrlSecurity.validatePublicHttpsUrl(httpsUrlInput)
                            if (validated == null) {
                                formError = "Ingresa una URL https:// válida y pública."
                                return@Button
                            }
                            mediaValue = validated
                        }
                        formError = null
                        onSave(
                            StoreCosmeticItem(
                                itemId = initialItem?.itemId.orEmpty(),
                                category = category,
                                title = cleanTitle,
                                description = description.trim(),
                                rarity = rarity,
                                pricePoints = priceText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0,
                                mediaType = mediaType,
                                mediaValue = mediaValue,
                                frameConfig = frameConfig.clamped(),
                                effectConfig = effectConfig.clamped(),
                                active = activeFlag,
                                featured = featuredFlag,
                                createdBy = AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL,
                            ),
                        )
                    },
                    enabled = !busy,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_save_item_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = presetTheme.primaryAccent,
                        contentColor = presetTheme.onPrimaryAccent,
                    ),
                ) {
                    Text("Guardar artículo", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun <T> AdminChoiceChipsRow(
    label: String,
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { (value, text) ->
                val active = value == selected
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(value) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                    border = BorderStroke(1.dp, if (active) presetTheme.primaryAccent else presetTheme.glassBorder),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun adminInputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalArcticTheme.current.primaryAccent,
    unfocusedBorderColor = LocalArcticTheme.current.glassBorder,
    focusedTextColor = KoriPalette.TextPrimary,
    unfocusedTextColor = KoriPalette.TextPrimary,
)
