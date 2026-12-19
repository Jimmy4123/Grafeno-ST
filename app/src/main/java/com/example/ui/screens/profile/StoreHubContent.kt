package com.example.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.media.ProfileMediaFormatUtils
import com.example.data.local.AnimatedMediaProcessor
import com.example.data.local.BannerVideoProcessor
import com.example.data.local.ProfileAudioProcessor
import com.example.data.local.ProfileImageKind
import com.example.data.local.ProfileImageProcessor
import com.example.domain.model.BannerAudioConfig
import com.example.domain.model.BannerGradientConfig
import com.example.domain.model.BannerGradientStyle
import com.example.domain.model.CosmeticPlacementBounds
import com.example.domain.model.CosmeticPlacementConfig
import com.example.domain.model.EconomyConfig
import com.example.domain.model.MediaSourceType
import com.example.domain.model.PointsEconomySummary
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StarterCosmeticsCatalog
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.StoreWalletState
import com.example.ui.components.GlobalCommentIdentityHeader
import com.example.ui.components.ImportedMediaDraft
import com.example.ui.components.MediaImportStudioDialog
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.components.ProfileBannerAudioPlayer
import com.example.ui.components.ProfileBannerBackdrop
import com.example.ui.components.ProfileBannerGradientOverlay
import com.example.ui.components.parseHexColorOrFallback
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class InventoryPreviewMode(val label: String) {
    PROFILE("Vista Perfil"),
    COMMENT("Vista Comentario"),
}

fun LazyListScope.storeCatalogHubItems(
    ownProfile: PublicUserProfile,
    catalog: List<StoreCosmeticItem>,
    economy: PointsEconomySummary,
    economyConfig: EconomyConfig = EconomyConfig(),
    selectedCategory: StoreCategory,
    onSelectCategory: (StoreCategory) -> Unit,
    isStoreBusy: Boolean,
    onPurchaseOrEquip: (StoreCosmeticItem) -> Unit,
    onUnequipCategory: (StoreCategory) -> Unit = {},
    isItemOwned: (StoreCosmeticItem) -> Boolean,
    isItemEquipped: (StoreCosmeticItem) -> Boolean,
) {
    // 1. Points Wallet Summary
    item(key = "store_wallet_banner") {
        StoreWalletHeaderCard(
            economy = economy,
            economyConfig = economyConfig,
            ownedCount = catalog.count { isItemOwned(it) },
            totalCount = catalog.size,
        )
    }

    item(key = "store_category_chips") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StoreCategory.entries.forEach { category ->
                val active = selectedCategory == category
                val presetTheme = LocalArcticTheme.current
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectCategory(category) }
                        .testTag("store_cat_${category.name.lowercase()}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) presetTheme.primaryAccent else presetTheme.glassSurface,
                    border = BorderStroke(1.dp, presetTheme.glassBorder),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
                        )
                    }
                }
            }
        }
    }

    val visibleItems = catalog
        .filter { it.active }
        .filter { selectedCategory == StoreCategory.ALL || it.category == selectedCategory }
        .sortedWith(
            compareByDescending<StoreCosmeticItem> { it.featured }
                .thenBy { it.pricePoints },
        )

    if (visibleItems.isEmpty()) {
        item(key = "store_empty") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(20.dp),
            ) {
                Text(
                    text = "No hay artículos activos en esta categoría todavía.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        }
    } else {
        val itemRows = visibleItems.chunked(2)
        items(
            items = itemRows,
            key = { pair -> "catalog_row_${pair.joinToString("_") { it.itemId }}" },
        ) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { item ->
                    val owned = isItemOwned(item)
                    val equipped = isItemEquipped(item)
                    StoreCatalogGridCard(
                        item = item,
                        ownProfile = ownProfile,
                        owned = owned,
                        equipped = equipped,
                        availablePoints = economy.availablePoints,
                        busy = isStoreBusy,
                        onAction = {
                            if (equipped && !item.isFreeStarter) {
                                onUnequipCategory(item.category)
                            } else {
                                onPurchaseOrEquip(item)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

fun LazyListScope.inventoryHubItems(
    ownProfile: PublicUserProfile,
    catalog: List<StoreCosmeticItem>,
    isStoreBusy: Boolean,
    onEquipOwned: (StoreCosmeticItem) -> Unit,
    onUnequipCategory: (StoreCategory) -> Unit = {},
    onImportAvatarMedia: (MediaSourceType, String, String, CosmeticPlacementConfig?) -> Unit = { _, _, _, _ -> },
    onImportBannerMedia: (MediaSourceType, String, String, CosmeticPlacementConfig?) -> Unit = { _, _, _, _ -> },
    onImportFrameMedia: (MediaSourceType, String, String, CosmeticPlacementConfig?) -> Unit = { _, _, _, _ -> },
    onUpdateBannerAudio: (BannerAudioConfig, String) -> Unit = { _, _ -> },
    onApplyAdjustments: (
        framePrimaryHex: String,
        frameSecondaryHex: String,
        effectAccentHex: String,
        effectIntensity: Float,
        effectSpeed: Float,
        bannerAlignX: Float,
        bannerAlignY: Float,
        frameScale: Float,
        bannerGradient: BannerGradientConfig,
        placementConfig: CosmeticPlacementConfig,
        bannerAudio: BannerAudioConfig,
    ) -> Unit,
    isItemOwned: (StoreCosmeticItem) -> Boolean,
    isItemEquipped: (StoreCosmeticItem) -> Boolean,
) {
    item(key = "store_inventory_customizer") {
        val ownedItems = catalog.filter { it.active && isItemOwned(it) }
        InventoryLiveCustomizerSection(
            ownProfile = ownProfile,
            ownedItems = ownedItems,
            isItemEquipped = isItemEquipped,
            busy = isStoreBusy,
            onEquipOwned = onEquipOwned,
            onUnequipCategory = onUnequipCategory,
            onImportAvatarMedia = onImportAvatarMedia,
            onImportBannerMedia = onImportBannerMedia,
            onImportFrameMedia = onImportFrameMedia,
            onUpdateBannerAudio = onUpdateBannerAudio,
            onApplyAdjustments = onApplyAdjustments,
        )
    }
}

@Composable
private fun StoreWalletHeaderCard(
    economy: PointsEconomySummary,
    economyConfig: EconomyConfig,
    ownedCount: Int,
    totalCount: Int,
) {
    val presetTheme = LocalArcticTheme.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("store_wallet_card"),
        shape = RoundedCornerShape(24.dp),
        borderColor = presetTheme.primaryAccent.copy(alpha = 0.35f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stars,
                            contentDescription = null,
                            tint = KoriPalette.BadgeAmber,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "${economy.availablePoints} pts",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KoriPalette.TextPrimary,
                        )
                    }
                    val perEp = if (economy.dailyEarnedCap > 0) {
                        (economy.dailyEarnedPoints.toFloat() / economy.dailyEarnedCap.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    Text(
                        text = if (economy.bonusPoints > 0) {
                            "Hoy: ${economy.dailyEarnedPoints}/${economy.dailyEarnedCap} pts • Bonus +${economy.bonusPoints} pts"
                        } else {
                            "Hoy: ${economy.dailyEarnedPoints}/${economy.dailyEarnedCap} pts • +${economyConfig.pointsPerEpisode}/ep • +${economyConfig.pointsPerCompletedTitle}/serie"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextSecondary,
                        modifier = Modifier.testTag("store_daily_cap_label"),
                    )
                    if (economy.dailyEarnedCap > 0) {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { perEp },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = if (perEp >= 1f) KoriPalette.BadgeAmber else presetTheme.primaryAccent,
                            trackColor = presetTheme.glassSurfaceElevated,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = presetTheme.activePillBg,
                    border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = "$ownedCount/$totalCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = presetTheme.primaryAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreCatalogGridCard(
    item: StoreCosmeticItem,
    ownProfile: PublicUserProfile,
    owned: Boolean,
    equipped: Boolean,
    availablePoints: Int,
    busy: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    val rarityColor = parseHexColorOrFallback(item.rarity.accentHex, presetTheme.primaryAccent)
    val canAfford = availablePoints >= item.pricePoints

    GlassCard(
        modifier = modifier.testTag("store_item_${item.itemId}"),
        shape = RoundedCornerShape(20.dp),
        borderColor = if (equipped) {
            presetTheme.primaryAccent.copy(alpha = 0.75f)
        } else {
            presetTheme.glassBorder
        },
        contentPadding = PaddingValues(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Top visual showcase box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, rarityColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val ownPlacement = ownProfile.effectiveProfilePlacement
                val itemPlacement = item.placementConfig.clamped()
                ProfileBannerBackdrop(
                    bannerType = if (item.category == StoreCategory.BANNER) item.mediaType else ownProfile.bannerType,
                    bannerValue = if (item.category == StoreCategory.BANNER) item.mediaValue else ownProfile.bannerValue,
                    effectConfig = if (item.category == StoreCategory.EFFECT) item.effectConfig else ownProfile.activeEffect,
                    bannerAlignX = if (item.category == StoreCategory.BANNER) itemPlacement.bannerAlignX else ownPlacement.bannerAlignX,
                    bannerAlignY = if (item.category == StoreCategory.BANNER) itemPlacement.bannerAlignY else ownPlacement.bannerAlignY,
                    bannerZoom = if (item.category == StoreCategory.BANNER) itemPlacement.bannerZoom else ownPlacement.bannerZoom,
                    animate = item.category == StoreCategory.FRAME || item.category == StoreCategory.EFFECT,
                    playVideo = false,
                    modifier = Modifier.fillMaxSize(),
                )
                if (item.category == StoreCategory.AVATAR || item.category == StoreCategory.FRAME) {
                    ModularFramedAvatar(
                        avatarType = if (item.category == StoreCategory.AVATAR) item.mediaType else ownProfile.avatarType,
                        avatarValue = if (item.category == StoreCategory.AVATAR) item.mediaValue else ownProfile.avatarValue,
                        username = ownProfile.username,
                        frameConfig = if (item.category == StoreCategory.FRAME) item.frameConfig else ownProfile.activeFrame,
                        size = 62.dp,
                        frameScale = if (item.category == StoreCategory.FRAME) itemPlacement.profileScale else ownPlacement.profileScale,
                        frameOffsetX = if (item.category == StoreCategory.FRAME) itemPlacement.profileOffsetX else ownPlacement.profileOffsetX,
                        frameOffsetY = if (item.category == StoreCategory.FRAME) itemPlacement.profileOffsetY else ownPlacement.profileOffsetY,
                        frameMediaType = if (item.category == StoreCategory.FRAME) item.mediaType else ownProfile.frameMediaType,
                        frameMediaValue = if (item.category == StoreCategory.FRAME) item.mediaValue else ownProfile.frameMediaValue,
                        animate = item.category == StoreCategory.FRAME,
                    )
                }

                // Rarity pill (top-start)
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = presetTheme.bgBottom.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = if (item.rarity.name == "LIMITED") "Limitado" else item.rarity.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = rarityColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                // Audio indicator pill for Banner items with sound (top-end)
                if (item.category == StoreCategory.BANNER && item.bannerAudio.hasAudio) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = presetTheme.bgBottom.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Incluye sonido en perfil",
                            tint = presetTheme.primaryAccent,
                            modifier = Modifier
                                .padding(horizontal = 5.dp, vertical = 3.dp)
                                .size(13.dp),
                        )
                    }
                }

                // Media format pill for animated images & WebM video banners (bottom-start)
                val storeFormatBadge = if (item.mediaType != MediaSourceType.PRESET) {
                    ProfileMediaFormatUtils.badgeLabelForMedia(item.mediaValue)
                } else {
                    null
                }
                if (storeFormatBadge != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = presetTheme.bgBottom.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = storeFormatBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = presetTheme.primaryAccent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Category chip (bottom-end)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = presetTheme.bgBottom.copy(alpha = 0.78f),
                ) {
                    Text(
                        text = item.category.singularLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextPrimary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            // Title & compact description
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KoriPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.description.ifBlank { item.category.singularLabel },
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriPalette.TextSecondary,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Price row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = presetTheme.glassSurfaceElevated,
                ) {
                    Text(
                        text = if (item.isFreeStarter) "Inicial" else "${item.pricePoints} pts",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (item.isFreeStarter) KoriPalette.BadgeEmerald else KoriPalette.BadgeAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (owned && !equipped) {
                    Text(
                        text = "En tu colección",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextMuted,
                        maxLines = 1,
                    )
                }
            }

            // Action CTA (48.dp touch target)
            when {
                equipped -> {
                    val canUnequip = !item.isFreeStarter
                    OutlinedButton(
                        onClick = onAction,
                        enabled = canUnequip && !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("unequip_store_item_${item.itemId}"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, KoriPalette.BadgeEmerald.copy(alpha = 0.7f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = KoriPalette.BadgeEmerald,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (canUnequip) "Equipado • Quitar" else "Equipado",
                            color = KoriPalette.BadgeEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                owned -> {
                    Button(
                        onClick = onAction,
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("equip_store_item_${item.itemId}"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = presetTheme.activePillBg,
                            contentColor = presetTheme.primaryAccent,
                        ),
                    ) {
                        Text("Equipar", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                canAfford -> {
                    Button(
                        onClick = onAction,
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("buy_store_item_${item.itemId}"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = presetTheme.primaryAccent,
                            contentColor = presetTheme.onPrimaryAccent,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Obtener", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                else -> {
                    OutlinedButton(
                        onClick = onAction,
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = KoriPalette.TextMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Faltan ${item.pricePoints - availablePoints}",
                            color = KoriPalette.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private enum class GradientColorSlot(val label: String) {
    TOP("Superior"),
    MID("Medio"),
    BOTTOM("Fondo"),
    ACCENT("Acento"),
}

@Composable
private fun InventoryLiveCustomizerSection(
    ownProfile: PublicUserProfile,
    ownedItems: List<StoreCosmeticItem>,
    isItemEquipped: (StoreCosmeticItem) -> Boolean,
    busy: Boolean,
    onEquipOwned: (StoreCosmeticItem) -> Unit,
    onUnequipCategory: (StoreCategory) -> Unit,
    onImportAvatarMedia: (MediaSourceType, String, String, CosmeticPlacementConfig?) -> Unit,
    onImportBannerMedia: (MediaSourceType, String, String, CosmeticPlacementConfig?) -> Unit,
    onImportFrameMedia: (MediaSourceType, String, String, CosmeticPlacementConfig?) -> Unit,
    onUpdateBannerAudio: (BannerAudioConfig, String) -> Unit,
    onApplyAdjustments: (
        framePrimaryHex: String,
        frameSecondaryHex: String,
        effectAccentHex: String,
        effectIntensity: Float,
        effectSpeed: Float,
        bannerAlignX: Float,
        bannerAlignY: Float,
        frameScale: Float,
        bannerGradient: BannerGradientConfig,
        placementConfig: CosmeticPlacementConfig,
        bannerAudio: BannerAudioConfig,
    ) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var previewMode by remember { mutableStateOf(InventoryPreviewMode.PROFILE) }
    var selectedInventoryCat by remember { mutableStateOf(StoreCategory.FRAME) }
    var isAudioPreviewPlaying by remember { mutableStateOf(false) }
    var isImportingMedia by remember { mutableStateOf(false) }
    var mediaImportError by remember { mutableStateOf<String?>(null) }
    var pendingImportDraft by remember { mutableStateOf<ImportedMediaDraft?>(null) }

    var framePrimaryHex by remember(ownProfile.activeFrame.primaryColorHex) {
        mutableStateOf(ownProfile.activeFrame.primaryColorHex)
    }
    var frameSecondaryHex by remember(ownProfile.activeFrame.secondaryColorHex) {
        mutableStateOf(ownProfile.activeFrame.secondaryColorHex)
    }
    var effectAccentHex by remember(ownProfile.activeEffect.accentColorHex) {
        mutableStateOf(ownProfile.activeEffect.accentColorHex)
    }
    var effectIntensity by remember(ownProfile.activeEffect.intensity) {
        mutableFloatStateOf(ownProfile.activeEffect.intensity)
    }
    var effectSpeed by remember(ownProfile.activeEffect.speedMultiplier) {
        mutableFloatStateOf(ownProfile.activeEffect.speedMultiplier)
    }
    var placementConfig by remember(
        ownProfile.placementConfig,
        ownProfile.frameScale,
        ownProfile.bannerAlignX,
        ownProfile.bannerAlignY,
    ) {
        mutableStateOf(ownProfile.effectiveProfilePlacement)
    }
    var bannerAudio by remember(ownProfile.bannerAudio) {
        mutableStateOf(ownProfile.bannerAudio.clamped())
    }
    var bannerGradient by remember(ownProfile.bannerGradient) {
        mutableStateOf(ownProfile.bannerGradient.clamped())
    }
    var activeGradientSlot by remember { mutableStateOf(GradientColorSlot.ACCENT) }

    fun importFileForKind(uri: android.net.Uri?, kind: ProfileImageKind) {
        if (uri == null || isImportingMedia) return
        scope.launch {
            isImportingMedia = true
            mediaImportError = null
            val mime = context.contentResolver.getType(uri)?.trim()?.lowercase().orEmpty()
            val handledAsSpecial = when {
                kind == ProfileImageKind.BANNER && ProfileMediaFormatUtils.isVideoMime(mime) -> {
                    BannerVideoProcessor.inspectVideo(context, uri).fold(
                        onSuccess = { videoMeta ->
                            pendingImportDraft = ImportedMediaDraft.VideoBannerDraft(
                                metadata = videoMeta,
                                initialPlacement = placementConfig.clamped(),
                            )
                        },
                        onFailure = { err ->
                            mediaImportError = err.localizedMessage ?: "No se pudo leer el video."
                        },
                    )
                    true
                }
                else -> {
                    val animResult = AnimatedMediaProcessor.inspectAnimatedOrVideo(context, uri)
                    if (animResult.isFailure) {
                        mediaImportError = animResult.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo procesar el archivo animado."
                        true
                    } else {
                        val animMeta = animResult.getOrNull()
                        if (animMeta != null) {
                            pendingImportDraft = ImportedMediaDraft.AnimatedImageDraft(
                                kind = kind,
                                metadata = animMeta,
                                initialPlacement = placementConfig.clamped(),
                            )
                            true
                        } else {
                            false
                        }
                    }
                }
            }
            if (!handledAsSpecial) {
                ProfileImageProcessor.loadPreviewBitmap(context, uri, kind).fold(
                    onSuccess = { previewBitmap ->
                        pendingImportDraft = ImportedMediaDraft.ImageDraft(
                            kind = kind,
                            sourceBitmap = previewBitmap,
                            initialPlacement = placementConfig.clamped(),
                        )
                    },
                    onFailure = { err ->
                        mediaImportError = err.localizedMessage ?: "No se pudo importar la imagen."
                    },
                )
            }
            isImportingMedia = false
        }
    }

    val avatarGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> importFileForKind(uri, ProfileImageKind.AVATAR) }

    val bannerGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> importFileForKind(uri, ProfileImageKind.BANNER) }

    val frameDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> importFileForKind(uri, ProfileImageKind.FRAME) }

    val audioDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null || isImportingMedia) return@rememberLauncherForActivityResult
        scope.launch {
            isImportingMedia = true
            mediaImportError = null
            ProfileAudioProcessor.encodePickerUriToBannerAudio(
                context = context,
                uri = uri,
                volume = bannerAudio.volume.takeIf { it > 0f } ?: 0.72f,
                loop = bannerAudio.loop,
            ).fold(
                onSuccess = { audioCfg ->
                    pendingImportDraft = ImportedMediaDraft.AudioDraft(audioConfig = audioCfg)
                },
                onFailure = { err ->
                    mediaImportError = err.localizedMessage ?: "No se pudo importar el audio."
                },
            )
            isImportingMedia = false
        }
    }

    // Audio solo suena en Vista Perfil (nunca en Vista Comentario)
    ProfileBannerAudioPlayer(
        audioConfig = bannerAudio,
        enabled = previewMode == InventoryPreviewMode.PROFILE && isAudioPreviewPlaying && !ownProfile.isVideoBanner,
        muted = false,
    )

    val liveDraftProfile = remember(
        ownProfile,
        framePrimaryHex,
        frameSecondaryHex,
        effectAccentHex,
        effectIntensity,
        effectSpeed,
        placementConfig,
        bannerAudio,
        bannerGradient,
    ) {
        val clampedPlacement = placementConfig.clamped()
        ownProfile.copy(
            bannerAlignX = clampedPlacement.bannerAlignX,
            bannerAlignY = clampedPlacement.bannerAlignY,
            frameScale = clampedPlacement.profileScale,
            placementConfig = clampedPlacement,
            bannerAudio = bannerAudio.clamped(),
            activeFrame = ownProfile.activeFrame.copy(
                primaryColorHex = framePrimaryHex,
                secondaryColorHex = frameSecondaryHex,
            ).clamped(),
            activeEffect = ownProfile.activeEffect.copy(
                accentColorHex = effectAccentHex,
                secondaryColorHex = frameSecondaryHex,
                intensity = effectIntensity,
                speedMultiplier = effectSpeed,
            ).clamped(),
            bannerGradient = bannerGradient.clamped(),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Live Dual Preview Card
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inventory_live_preview_card"),
            shape = RoundedCornerShape(24.dp),
            borderColor = presetTheme.primaryAccent.copy(alpha = 0.35f),
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Vista previa global en vivo",
                        style = MaterialTheme.typography.titleSmall,
                        color = KoriPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InventoryPreviewMode.entries.forEach { mode ->
                            val selected = previewMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { previewMode = mode },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                when (previewMode) {
                    InventoryPreviewMode.PROFILE -> {
                        val pPlacement = liveDraftProfile.effectiveProfilePlacement
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(212.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(presetTheme.bgBottom)
                                .border(1.dp, presetTheme.glassBorder, RoundedCornerShape(20.dp)),
                        ) {
                            ProfileBannerBackdrop(
                                bannerType = liveDraftProfile.bannerType,
                                bannerValue = liveDraftProfile.bannerValue,
                                effectConfig = liveDraftProfile.activeEffect,
                                bannerAlignX = pPlacement.bannerAlignX,
                                bannerAlignY = pPlacement.bannerAlignY,
                                bannerZoom = pPlacement.bannerZoom,
                                drawBottomScrim = false,
                                seamlessEdgeFade = true,
                                playVideo = previewMode == InventoryPreviewMode.PROFILE,
                                videoMuted = !isAudioPreviewPlaying || previewMode != InventoryPreviewMode.PROFILE,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(142.dp),
                            )
                            ProfileBannerGradientOverlay(
                                config = liveDraftProfile.bannerGradient,
                                transitionYFraction = 0.65f,
                                modifier = Modifier.matchParentSize(),
                            )
                            if (liveDraftProfile.hasBannerAudioOrVideo) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .clickable { isAudioPreviewPlaying = !isAudioPreviewPlaying },
                                    shape = CircleShape,
                                    color = presetTheme.glassSurfaceElevated.copy(alpha = 0.88f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAudioPreviewPlaying) presetTheme.primaryAccent else presetTheme.glassBorder,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isAudioPreviewPlaying) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                            contentDescription = if (isAudioPreviewPlaying) "Detener sonido" else "Probar sonido",
                                            tint = if (isAudioPreviewPlaying) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (isAudioPreviewPlaying) "Sonando" else "Probar audio",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isAudioPreviewPlaying) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ModularFramedAvatar(
                                        avatarType = liveDraftProfile.avatarType,
                                        avatarValue = liveDraftProfile.avatarValue,
                                        username = liveDraftProfile.username,
                                        frameConfig = liveDraftProfile.activeFrame,
                                        size = 74.dp,
                                        frameScale = pPlacement.profileScale,
                                        frameOffsetX = pPlacement.profileOffsetX,
                                        frameOffsetY = pPlacement.profileOffsetY,
                                        frameMediaType = liveDraftProfile.frameMediaType,
                                        frameMediaValue = liveDraftProfile.frameMediaValue,
                                    )
                                    Column {
                                        Text(
                                            text = liveDraftProfile.username,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = KoriPalette.TextPrimary,
                                        )
                                        if (liveDraftProfile.currentStatus.isNotBlank()) {
                                            Text(
                                                text = liveDraftProfile.currentStatus,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = presetTheme.primaryAccent,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = liveDraftProfile.bio.ifBlank {
                                        "Así se fusionará tu banner con el fondo y tu biografía."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KoriPalette.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    InventoryPreviewMode.COMMENT -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlobalCommentIdentityHeader(
                                profile = liveDraftProfile,
                                subtitle = "",
                                compactCommentMode = true,
                            )
                            Text(
                                text = "Así lucirán tu banner, marco, efecto e insignia en comentarios (sin audio).",
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriPalette.TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // 2. Unlocked Cosmetics Switcher
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tus cosméticos desbloqueados",
                    style = MaterialTheme.typography.titleSmall,
                    color = KoriPalette.TextPrimary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StoreCategory.purchasableCategories.forEach { cat ->
                        val active = selectedInventoryCat == cat
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedInventoryCat = cat },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (active) presetTheme.primaryAccent else presetTheme.glassBorder,
                            ),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                                )
                            }
                        }
                    }
                }

                val filteredOwned = ownedItems.filter { it.category == selectedInventoryCat }
                if (selectedInventoryCat == StoreCategory.FRAME) {
                    val hasFrame = ownProfile.hasVisibleFrame
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (!hasFrame) presetTheme.activePillBg else presetTheme.glassSurfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (!hasFrame) presetTheme.primaryAccent else presetTheme.glassBorder,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasFrame) "Marco activo" else "Sin marco",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasFrame) KoriPalette.TextPrimary else presetTheme.primaryAccent,
                                maxLines = 1,
                            )
                            Text(
                                text = when {
                                    !hasFrame -> "Tu avatar se muestra sin borde ni anillo."
                                    ownProfile.frameMediaType != MediaSourceType.PRESET -> "Marco personalizado importado."
                                    else -> "Marco geométrico equipado."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (hasFrame) {
                            OutlinedButton(
                                onClick = { onUnequipCategory(StoreCategory.FRAME) },
                                enabled = !busy && !isImportingMedia,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("inv_unequip_frame_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                border = BorderStroke(1.dp, KoriPalette.ErrorRed.copy(alpha = 0.5f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = KoriPalette.ErrorRed,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Quitar",
                                    color = KoriPalette.ErrorRed,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Sin marco activo",
                                tint = presetTheme.primaryAccent,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(20.dp),
                            )
                        }
                    }
                }
                if (filteredOwned.isEmpty()) {
                    Text(
                        text = "Desbloquea artículos en Catálogo para equiparlos aquí.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriPalette.TextSecondary,
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredOwned, key = { "inv_${it.itemId}" }) { item ->
                            val equipped = isItemEquipped(item)
                            val canUnequip = equipped && !item.isFreeStarter
                            val itemPlacement = item.placementConfig.clamped()
                            Surface(
                                modifier = Modifier
                                    .width(126.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !busy) {
                                        if (canUnequip) {
                                            onUnequipCategory(item.category)
                                        } else if (!equipped) {
                                            onEquipOwned(item)
                                        }
                                    }
                                    .testTag("inventory_equip_${item.itemId}"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (equipped) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                                border = BorderStroke(
                                    width = if (equipped) 1.5.dp else 1.dp,
                                    color = if (equipped) presetTheme.primaryAccent else presetTheme.glassBorder,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        ProfileBannerBackdrop(
                                            bannerType = if (item.category == StoreCategory.BANNER) item.mediaType else ownProfile.bannerType,
                                            bannerValue = if (item.category == StoreCategory.BANNER) item.mediaValue else ownProfile.bannerValue,
                                            effectConfig = if (item.category == StoreCategory.EFFECT) item.effectConfig else ownProfile.activeEffect,
                                            bannerAlignX = if (item.category == StoreCategory.BANNER) itemPlacement.bannerAlignX else 0f,
                                            bannerAlignY = if (item.category == StoreCategory.BANNER) itemPlacement.bannerAlignY else 0f,
                                            bannerZoom = if (item.category == StoreCategory.BANNER) itemPlacement.bannerZoom else 1f,
                                            animate = false,
                                            playVideo = false,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        if (item.category == StoreCategory.AVATAR || item.category == StoreCategory.FRAME) {
                                            ModularFramedAvatar(
                                                avatarType = if (item.category == StoreCategory.AVATAR) item.mediaType else ownProfile.avatarType,
                                                avatarValue = if (item.category == StoreCategory.AVATAR) item.mediaValue else ownProfile.avatarValue,
                                                username = ownProfile.username,
                                                frameConfig = if (item.category == StoreCategory.FRAME) item.frameConfig else ownProfile.activeFrame,
                                                size = 48.dp,
                                                frameScale = if (item.category == StoreCategory.FRAME) itemPlacement.profileScale else 1f,
                                                frameOffsetX = if (item.category == StoreCategory.FRAME) itemPlacement.profileOffsetX else 0f,
                                                frameOffsetY = if (item.category == StoreCategory.FRAME) itemPlacement.profileOffsetY else 0f,
                                                frameMediaType = if (item.category == StoreCategory.FRAME) item.mediaType else ownProfile.frameMediaType,
                                                frameMediaValue = if (item.category == StoreCategory.FRAME) item.mediaValue else ownProfile.frameMediaValue,
                                                animate = false,
                                            )
                                        }
                                        if (item.category == StoreCategory.BANNER && item.bannerAudio.hasAudio) {
                                            Icon(
                                                imageVector = Icons.Rounded.MusicNote,
                                                contentDescription = "Incluye sonido",
                                                tint = presetTheme.primaryAccent,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                                    .size(13.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KoriPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = when {
                                            canUnequip -> "Equipado • Quitar"
                                            equipped -> "Equipado"
                                            else -> "Equipar"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (equipped) KoriPalette.BadgeEmerald else presetTheme.primaryAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2b. Direct File Import (Avatar, Banner, Frame, Banner Audio)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inventory_direct_import_card"),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Importar desde tus archivos (Firebase en vivo)",
                    style = MaterialTheme.typography.titleSmall,
                    color = KoriPalette.TextPrimary,
                )
                Text(
                    text = "Sube directamente avatar, banner, marco PNG/WebP o audio ambiental para tu perfil.",
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextSecondary,
                )
                if (isImportingMedia) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = presetTheme.primaryAccent,
                        trackColor = presetTheme.glassSurfaceElevated,
                    )
                }
                mediaImportError?.let { err ->
                    Text(text = err, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            avatarGalleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                            )
                        },
                        enabled = !isImportingMedia && !busy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("inv_import_avatar_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.45f)),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp), tint = presetTheme.primaryAccent)
                        Spacer(Modifier.width(5.dp))
                        Text("Avatar / GIF", color = presetTheme.primaryAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            bannerGalleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                            )
                        },
                        enabled = !isImportingMedia && !busy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("inv_import_banner_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.45f)),
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(15.dp), tint = presetTheme.primaryAccent)
                        Spacer(Modifier.width(5.dp))
                        Text("Banner / Video", color = presetTheme.primaryAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { frameDocLauncher.launch(ProfileMediaFormatUtils.avatarAndFramePickerMimes) },
                        enabled = !isImportingMedia && !busy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("inv_import_frame_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp), tint = KoriPalette.TextPrimary)
                        Spacer(Modifier.width(5.dp))
                        Text("Marco", color = KoriPalette.TextPrimary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { audioDocLauncher.launch(arrayOf("audio/*")) },
                        enabled = !isImportingMedia && !busy && !ownProfile.isVideoBanner,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("inv_import_audio_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(15.dp), tint = if (ownProfile.isVideoBanner) KoriPalette.TextMuted else KoriPalette.TextPrimary)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (ownProfile.isVideoBanner) "Audio en video" else "Audio Banner",
                            color = if (ownProfile.isVideoBanner) KoriPalette.TextMuted else KoriPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (ownProfile.hasVisibleFrame) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(presetTheme.glassSurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (ownProfile.frameMediaType != MediaSourceType.PRESET) {
                                "Marco personalizado activo"
                            } else {
                                "Marco de perfil activo"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onUnequipCategory(StoreCategory.FRAME) },
                            enabled = !isImportingMedia && !busy,
                            modifier = Modifier.testTag("inv_import_remove_frame_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Quitar marco",
                                tint = KoriPalette.ErrorRed,
                            )
                        }
                    }
                }
                if (bannerAudio.hasAudio) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(presetTheme.glassSurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = presetTheme.primaryAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = bannerAudio.title.ifBlank { "Audio equipado" },
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                isAudioPreviewPlaying = false
                                bannerAudio = BannerAudioConfig()
                                onUpdateBannerAudio(BannerAudioConfig(), "Sonido del banner eliminado.")
                            },
                            enabled = !isImportingMedia && !busy,
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar audio", tint = KoriPalette.ErrorRed)
                        }
                    }
                }
            }
        }

        // 3. Banner Gradient & Seamless Transition Customizer
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inventory_banner_gradient_card"),
            shape = RoundedCornerShape(22.dp),
            borderColor = parseHexColorOrFallback(bannerGradient.accentColorHex, presetTheme.primaryAccent).copy(alpha = 0.35f),
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Degradado y fusión del banner",
                    style = MaterialTheme.typography.titleSmall,
                    color = KoriPalette.TextPrimary,
                )

                // Quick artistic presets
                Text(
                    text = "Estilos rápidos",
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StarterCosmeticsCatalog.bannerGradientPresets.forEach { preset ->
                        val active = bannerGradient.style == preset.config.style &&
                            bannerGradient.accentColorHex.equals(preset.config.accentColorHex, ignoreCase = true) &&
                            bannerGradient.midColorHex.equals(preset.config.midColorHex, ignoreCase = true)
                        val pAccent = parseHexColorOrFallback(preset.config.accentColorHex, presetTheme.primaryAccent)
                        val pBottom = parseHexColorOrFallback(preset.config.bottomColorHex, presetTheme.bgBottom)
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { bannerGradient = preset.config.clamped() }
                                .testTag("gradient_preset_${preset.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) pAccent else presetTheme.glassBorder,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Brush.verticalGradient(listOf(pAccent, pBottom)))
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                )
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) KoriPalette.TextPrimary else KoriPalette.TextSecondary,
                                )
                            }
                        }
                    }
                }

                // Pattern style selector
                Text(
                    text = "Forma de transición",
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BannerGradientStyle.entries.forEach { style ->
                        val active = bannerGradient.style == style
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { bannerGradient = bannerGradient.copy(style = style) }
                                .testTag("gradient_style_${style.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                            border = BorderStroke(1.dp, if (active) presetTheme.primaryAccent else presetTheme.glassBorder),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = KoriPalette.DividerSubtle)

                // Color layer selector + Swatches + Full HSV Custom Color Picker
                Text(
                    text = "Colores de cada capa (elige cualquier tono)",
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GradientColorSlot.entries.forEach { slot ->
                        val selected = activeGradientSlot == slot
                        val slotHex = when (slot) {
                            GradientColorSlot.TOP -> bannerGradient.topColorHex
                            GradientColorSlot.MID -> bannerGradient.midColorHex
                            GradientColorSlot.BOTTOM -> bannerGradient.bottomColorHex
                            GradientColorSlot.ACCENT -> bannerGradient.accentColorHex
                        }
                        val slotColor = parseHexColorOrFallback(slotHex, presetTheme.primaryAccent)
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeGradientSlot = slot }
                                .testTag("gradient_slot_${slot.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) presetTheme.primaryAccent else presetTheme.glassBorder,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(slotColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                )
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) KoriPalette.TextPrimary else KoriPalette.TextSecondary,
                                )
                            }
                        }
                    }
                }

                val currentSlotHex = when (activeGradientSlot) {
                    GradientColorSlot.TOP -> bannerGradient.topColorHex
                    GradientColorSlot.MID -> bannerGradient.midColorHex
                    GradientColorSlot.BOTTOM -> bannerGradient.bottomColorHex
                    GradientColorSlot.ACCENT -> bannerGradient.accentColorHex
                }
                val updateSlotHex: (String) -> Unit = { newHex ->
                    bannerGradient = when (activeGradientSlot) {
                        GradientColorSlot.TOP -> bannerGradient.copy(topColorHex = newHex)
                        GradientColorSlot.MID -> bannerGradient.copy(midColorHex = newHex)
                        GradientColorSlot.BOTTOM -> bannerGradient.copy(bottomColorHex = newHex)
                        GradientColorSlot.ACCENT -> bannerGradient.copy(accentColorHex = newHex)
                    }.clamped()
                }

                ColorSwatchPickerRow(
                    label = "Paleta rápida (${activeGradientSlot.label})",
                    selectedHex = currentSlotHex,
                    onSelectHex = updateSlotHex,
                )

                HsvColorPickerControls(
                    selectedHex = currentSlotHex,
                    onHexChanged = updateSlotHex,
                )

                HorizontalDivider(color = KoriPalette.DividerSubtle)

                LabeledSlider(
                    label = "Alcance del degradado",
                    valueText = "${(bannerGradient.coverage * 100).roundToInt()}%",
                    value = bannerGradient.coverage,
                    valueRange = 0.25f..1.0f,
                    onValueChange = { bannerGradient = bannerGradient.copy(coverage = it) },
                )
                LabeledSlider(
                    label = "Intensidad y opacidad",
                    valueText = "${(bannerGradient.intensity * 100).roundToInt()}%",
                    value = bannerGradient.intensity,
                    valueRange = 0.15f..1.0f,
                    onValueChange = { bannerGradient = bannerGradient.copy(intensity = it) },
                )
                LabeledSlider(
                    label = "Escala del patrón",
                    valueText = "${String.format("%.2f", bannerGradient.patternScale)}x",
                    value = bannerGradient.patternScale,
                    valueRange = 0.5f..2.0f,
                    onValueChange = { bannerGradient = bannerGradient.copy(patternScale = it) },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            bannerGradient = bannerGradient.copy(animated = !bannerGradient.animated)
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Animación del degradado",
                            style = MaterialTheme.typography.labelLarge,
                            color = KoriPalette.TextPrimary,
                        )
                        Text(
                            text = "Movimiento sutil en gotas, láser y ondas",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextSecondary,
                        )
                    }
                    Switch(
                        checked = bannerGradient.animated,
                        onCheckedChange = { bannerGradient = bannerGradient.copy(animated = it) },
                        modifier = Modifier.testTag("gradient_animated_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = presetTheme.onPrimaryAccent,
                            checkedTrackColor = presetTheme.primaryAccent,
                        ),
                    )
                }
            }
        }

        // 4. Live Visual Adjustment Controls (Colors, Independent Profile/Comment Positions, Effects, Audio)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inventory_adjustments_card"),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ajustes finos (${previewMode.label})",
                        style = MaterialTheme.typography.titleSmall,
                        color = KoriPalette.TextPrimary,
                    )
                    if (previewMode == InventoryPreviewMode.COMMENT) {
                        OutlinedButton(
                            onClick = {
                                placementConfig = placementConfig.copy(
                                    commentScale = placementConfig.profileScale,
                                    commentOffsetX = placementConfig.profileOffsetX,
                                    commentOffsetY = placementConfig.profileOffsetY,
                                    commentBannerAlignX = placementConfig.bannerAlignX,
                                    commentBannerAlignY = placementConfig.bannerAlignY,
                                    commentBannerZoom = placementConfig.bannerZoom,
                                ).clamped()
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, presetTheme.glassBorder),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = presetTheme.primaryAccent)
                            Spacer(Modifier.width(4.dp))
                            Text("Copiar de Perfil", style = MaterialTheme.typography.labelSmall, color = presetTheme.primaryAccent)
                        }
                    }
                }

                ColorSwatchPickerRow(
                    label = "Color principal del marco",
                    selectedHex = framePrimaryHex,
                    onSelectHex = { framePrimaryHex = it },
                )
                ColorSwatchPickerRow(
                    label = "Color secundario del marco",
                    selectedHex = frameSecondaryHex,
                    onSelectHex = { frameSecondaryHex = it },
                )
                ColorSwatchPickerRow(
                    label = "Acento del efecto",
                    selectedHex = effectAccentHex,
                    onSelectHex = { effectAccentHex = it },
                )

                HorizontalDivider(color = KoriPalette.DividerSubtle)

                if (previewMode == InventoryPreviewMode.PROFILE) {
                    LabeledSlider(
                        label = "Escala del marco (Perfil)",
                        valueText = "${(placementConfig.profileScale * 100).roundToInt()}%",
                        value = placementConfig.profileScale,
                        valueRange = CosmeticPlacementBounds.MIN_FRAME_SCALE..CosmeticPlacementBounds.MAX_FRAME_SCALE,
                        onValueChange = { placementConfig = placementConfig.copy(profileScale = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Posición marco X (Perfil)",
                        valueText = "${(placementConfig.profileOffsetX * 100).roundToInt()}%",
                        value = placementConfig.profileOffsetX,
                        valueRange = -CosmeticPlacementBounds.MAX_FRAME_OFFSET..CosmeticPlacementBounds.MAX_FRAME_OFFSET,
                        onValueChange = { placementConfig = placementConfig.copy(profileOffsetX = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Posición marco Y (Perfil)",
                        valueText = "${(placementConfig.profileOffsetY * 100).roundToInt()}%",
                        value = placementConfig.profileOffsetY,
                        valueRange = -CosmeticPlacementBounds.MAX_FRAME_OFFSET..CosmeticPlacementBounds.MAX_FRAME_OFFSET,
                        onValueChange = { placementConfig = placementConfig.copy(profileOffsetY = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Zoom del banner (Perfil)",
                        valueText = "${String.format("%.2f", placementConfig.bannerZoom)}x",
                        value = placementConfig.bannerZoom,
                        valueRange = CosmeticPlacementBounds.MIN_BANNER_ZOOM..CosmeticPlacementBounds.MAX_BANNER_ZOOM,
                        onValueChange = { placementConfig = placementConfig.copy(bannerZoom = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Encuadre horizontal banner",
                        valueText = "${(placementConfig.bannerAlignX * 100).roundToInt()}%",
                        value = placementConfig.bannerAlignX,
                        valueRange = -1f..1f,
                        onValueChange = { placementConfig = placementConfig.copy(bannerAlignX = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Encuadre vertical banner",
                        valueText = "${(placementConfig.bannerAlignY * 100).roundToInt()}%",
                        value = placementConfig.bannerAlignY,
                        valueRange = -1f..1f,
                        onValueChange = { placementConfig = placementConfig.copy(bannerAlignY = it).clamped() },
                    )
                } else {
                    LabeledSlider(
                        label = "Escala del marco (Comentarios)",
                        valueText = "${(placementConfig.commentScale * 100).roundToInt()}%",
                        value = placementConfig.commentScale,
                        valueRange = CosmeticPlacementBounds.MIN_FRAME_SCALE..CosmeticPlacementBounds.MAX_FRAME_SCALE,
                        onValueChange = { placementConfig = placementConfig.copy(commentScale = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Posición marco X (Comentarios)",
                        valueText = "${(placementConfig.commentOffsetX * 100).roundToInt()}%",
                        value = placementConfig.commentOffsetX,
                        valueRange = -CosmeticPlacementBounds.MAX_FRAME_OFFSET..CosmeticPlacementBounds.MAX_FRAME_OFFSET,
                        onValueChange = { placementConfig = placementConfig.copy(commentOffsetX = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Posición marco Y (Comentarios)",
                        valueText = "${(placementConfig.commentOffsetY * 100).roundToInt()}%",
                        value = placementConfig.commentOffsetY,
                        valueRange = -CosmeticPlacementBounds.MAX_FRAME_OFFSET..CosmeticPlacementBounds.MAX_FRAME_OFFSET,
                        onValueChange = { placementConfig = placementConfig.copy(commentOffsetY = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Zoom del banner (Comentarios)",
                        valueText = "${String.format("%.2f", placementConfig.commentBannerZoom)}x",
                        value = placementConfig.commentBannerZoom,
                        valueRange = CosmeticPlacementBounds.MIN_BANNER_ZOOM..CosmeticPlacementBounds.MAX_BANNER_ZOOM,
                        onValueChange = { placementConfig = placementConfig.copy(commentBannerZoom = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Encuadre banner X (Comentarios)",
                        valueText = "${(placementConfig.commentBannerAlignX * 100).roundToInt()}%",
                        value = placementConfig.commentBannerAlignX,
                        valueRange = -1f..1f,
                        onValueChange = { placementConfig = placementConfig.copy(commentBannerAlignX = it).clamped() },
                    )
                    LabeledSlider(
                        label = "Encuadre banner Y (Comentarios)",
                        valueText = "${(placementConfig.commentBannerAlignY * 100).roundToInt()}%",
                        value = placementConfig.commentBannerAlignY,
                        valueRange = -1f..1f,
                        onValueChange = { placementConfig = placementConfig.copy(commentBannerAlignY = it).clamped() },
                    )
                }

                LabeledSlider(
                    label = "Intensidad del efecto",
                    valueText = "${(effectIntensity * 100).roundToInt()}%",
                    value = effectIntensity,
                    valueRange = 0.1f..1.0f,
                    onValueChange = { effectIntensity = it },
                )
                LabeledSlider(
                    label = "Velocidad de animación",
                    valueText = "${String.format("%.2f", effectSpeed)}x",
                    value = effectSpeed,
                    valueRange = 0.35f..2.5f,
                    onValueChange = { effectSpeed = it },
                )

                if (bannerAudio.hasAudio) {
                    HorizontalDivider(color = KoriPalette.DividerSubtle)
                    LabeledSlider(
                        label = "Volumen del sonido de banner (Perfil)",
                        valueText = "${(bannerAudio.volume * 100).roundToInt()}%",
                        value = bannerAudio.volume,
                        valueRange = 0.05f..1.0f,
                        onValueChange = { bannerAudio = bannerAudio.copy(volume = it).clamped() },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { bannerAudio = bannerAudio.copy(loop = !bannerAudio.loop) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Reproducir en bucle (solo Perfil)",
                            style = MaterialTheme.typography.labelLarge,
                            color = KoriPalette.TextPrimary,
                        )
                        Switch(
                            checked = bannerAudio.loop,
                            onCheckedChange = { bannerAudio = bannerAudio.copy(loop = it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = presetTheme.onPrimaryAccent,
                                checkedTrackColor = presetTheme.primaryAccent,
                            ),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            placementConfig = CosmeticPlacementConfig()
                            effectIntensity = 0.7f
                            effectSpeed = 1.0f
                            bannerGradient = BannerGradientConfig()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Text("Centrar", color = KoriPalette.TextSecondary)
                    }
                    Button(
                        onClick = {
                            val clampedPlacement = placementConfig.clamped()
                            onApplyAdjustments(
                                framePrimaryHex,
                                frameSecondaryHex,
                                effectAccentHex,
                                effectIntensity,
                                effectSpeed,
                                clampedPlacement.bannerAlignX,
                                clampedPlacement.bannerAlignY,
                                clampedPlacement.profileScale,
                                bannerGradient.clamped(),
                                clampedPlacement,
                                bannerAudio.clamped(),
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("apply_inventory_adjustments_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = presetTheme.primaryAccent,
                            contentColor = presetTheme.onPrimaryAccent,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Aplicar ajustes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    pendingImportDraft?.let { activeDraft ->
        MediaImportStudioDialog(
            draft = activeDraft,
            profileContext = liveDraftProfile,
            onDismiss = { pendingImportDraft = null },
            onCommitImage = { kind, dataUri, updatedPlacement ->
                placementConfig = updatedPlacement.clamped()
                val isVideo = ProfileMediaFormatUtils.isVideoDataUri(dataUri)
                val isAnimated = ProfileMediaFormatUtils.isPotentiallyAnimatedImageValue(dataUri)
                when (kind) {
                    ProfileImageKind.AVATAR -> onImportAvatarMedia(
                        MediaSourceType.DATA_URI,
                        dataUri,
                        if (isAnimated) "Avatar animado importado" else "Avatar importado",
                        updatedPlacement.clamped(),
                    )
                    ProfileImageKind.BANNER -> {
                        if (isVideo) {
                            bannerAudio = BannerAudioConfig()
                        }
                        onImportBannerMedia(
                            MediaSourceType.DATA_URI,
                            dataUri,
                            when {
                                isVideo -> "Banner de video WebM importado"
                                isAnimated -> "Banner animado importado"
                                else -> "Banner importado"
                            },
                            updatedPlacement.clamped(),
                        )
                    }
                    ProfileImageKind.FRAME -> onImportFrameMedia(
                        MediaSourceType.DATA_URI,
                        dataUri,
                        if (isAnimated) "Marco animado importado" else "Marco PNG/WebP importado",
                        updatedPlacement.clamped(),
                    )
                }
                pendingImportDraft = null
            },
            onCommitAudio = { updatedAudio ->
                bannerAudio = updatedAudio.clamped()
                onUpdateBannerAudio(updatedAudio.clamped(), "Audio \"${updatedAudio.title}\" sincronizado.")
                pendingImportDraft = null
            },
        )
    }
}

@Composable
private fun HsvColorPickerControls(
    selectedHex: String,
    onHexChanged: (String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val resolvedColor = parseHexColorOrFallback(selectedHex, presetTheme.primaryAccent)
    val hsv = remember(selectedHex) {
        FloatArray(3).also { out ->
            android.graphics.Color.colorToHSV(resolvedColor.toArgb(), out)
        }
    }
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]

    fun emitHsv(h: Float, s: Float, v: Float) {
        val intColor = android.graphics.Color.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
        onHexChanged(String.format("#%06X", 0xFFFFFF and intColor))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(presetTheme.glassSurfaceElevated.copy(alpha = 0.65f))
            .border(1.dp, presetTheme.glassBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Selector cromático libre",
                style = MaterialTheme.typography.labelMedium,
                color = KoriPalette.TextPrimary,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(resolvedColor)
                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                )
                Text(
                    text = selectedHex.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = presetTheme.primaryAccent,
                )
            }
        }

        // Spectrum visual reference bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Red,
                            Color.Yellow,
                            Color.Green,
                            Color.Cyan,
                            Color.Blue,
                            Color.Magenta,
                            Color.Red,
                        ),
                    ),
                ),
        )

        LabeledSlider(
            label = "Tono",
            valueText = "${hue.roundToInt()}°",
            value = hue,
            valueRange = 0f..360f,
            onValueChange = { emitHsv(it, sat, value) },
        )
        LabeledSlider(
            label = "Saturación",
            valueText = "${(sat * 100).roundToInt()}%",
            value = sat,
            valueRange = 0f..1f,
            onValueChange = { emitHsv(hue, it, value) },
        )
        LabeledSlider(
            label = "Brillo",
            valueText = "${(value * 100).roundToInt()}%",
            value = value,
            valueRange = 0.03f..1f,
            onValueChange = { emitHsv(hue, sat, it) },
        )
    }
}

@Composable
fun ColorSwatchPickerRow(
    label: String,
    selectedHex: String,
    onSelectHex: (String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = KoriPalette.TextSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StarterCosmeticsCatalog.swatches.forEach { hex ->
                val color = parseHexColorOrFallback(hex, presetTheme.primaryAccent)
                val selected = selectedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectHex(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) KoriPalette.TextPrimary else presetTheme.glassBorder,
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = KoriPalette.TextSecondary,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = presetTheme.primaryAccent,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = presetTheme.primaryAccent,
                activeTrackColor = presetTheme.primaryAccent,
                inactiveTrackColor = presetTheme.glassSurfaceElevated,
            ),
        )
    }
}

@Composable
fun StorePurchaseConfirmationDialog(
    item: StoreCosmeticItem,
    availablePoints: Int,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val remaining = (availablePoints - item.pricePoints).coerceAtLeast(0)
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = presetTheme.glassSurfaceElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Confirmar desbloqueo",
                style = MaterialTheme.typography.titleLarge,
                color = KoriPalette.TextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.testTag("confirm_purchase_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${item.category.singularLabel}: ${item.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = presetTheme.primaryAccent,
                )
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriPalette.TextSecondary,
                    )
                }
                HorizontalDivider(color = KoriPalette.DividerSubtle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Costo", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextSecondary)
                    Text("${item.pricePoints} pts", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = KoriPalette.BadgeAmber)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Saldo actual", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextSecondary)
                    Text("$availablePoints pts", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Saldo restante", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextSecondary)
                    Text("$remaining pts", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = KoriPalette.BadgeEmerald)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !busy,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_purchase_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = presetTheme.primaryAccent,
                    contentColor = presetTheme.onPrimaryAccent,
                ),
            ) {
                Text("Desbloquear", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, presetTheme.glassBorder),
            ) {
                Text("Cancelar", color = KoriPalette.TextSecondary)
            }
        },
    )
}
