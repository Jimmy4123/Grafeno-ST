package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.media.ProfileMediaFormatUtils
import com.example.core.network.UrlSecurity
import com.example.data.local.AnimatedMediaProcessor
import com.example.data.local.BannerVideoProcessor
import com.example.data.local.ProfileAudioProcessor
import com.example.data.local.ProfileImageKind
import com.example.data.local.ProfileImageProcessor
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.BannerAudioConfig
import com.example.domain.model.BannerAudioSourceType
import com.example.domain.model.CosmeticPlacementBounds
import com.example.domain.model.CosmeticPlacementConfig
import com.example.domain.model.FrameOrnament
import com.example.domain.model.FrameShape
import com.example.domain.model.FrameStrokeStyle
import com.example.domain.model.MediaSourceType
import com.example.domain.model.ModularEffectConfig
import com.example.domain.model.ModularFrameConfig
import com.example.domain.model.ProfileArtworkCatalog
import com.example.domain.model.ProfileEffectType
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.StoreItemRarity
import com.example.ui.components.GlobalCommentIdentityHeader
import com.example.ui.components.ImportedMediaDraft
import com.example.ui.components.MediaImportStudioDialog
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.components.ProfileBannerAudioPlayer
import com.example.ui.components.ProfileBannerBackdrop
import com.example.ui.components.ProfileBannerForegroundOverlay
import com.example.ui.components.ProfileBannerGradientOverlay
import com.example.ui.components.parseHexColorOrFallback
import com.example.ui.screens.profile.ColorSwatchPickerRow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import kotlinx.coroutines.launch

private enum class AdminCosmeticPreviewTarget(val label: String) {
    PROFILE("Perfil de usuario"),
    COMMENTS("Comentarios"),
}

@Composable
fun AdminCosmeticEditorScreen(
    initialItem: StoreCosmeticItem?,
    ownProfile: PublicUserProfile,
    busy: Boolean,
    onSave: (StoreCosmeticItem) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(enabled = true, onBack = onBack)

    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var category by remember(initialItem) {
        mutableStateOf(
            if (initialItem == null || initialItem.category == StoreCategory.ALL) StoreCategory.FRAME else initialItem.category,
        )
    }
    var title by remember(initialItem) { mutableStateOf(initialItem?.title.orEmpty()) }
    var description by remember(initialItem) { mutableStateOf(initialItem?.description.orEmpty()) }
    var priceText by remember(initialItem) { mutableStateOf((initialItem?.pricePoints ?: 180).toString()) }
    var rarity by remember(initialItem) { mutableStateOf(initialItem?.rarity ?: StoreItemRarity.FEATURED) }
    var activeFlag by remember(initialItem) { mutableStateOf(initialItem?.active ?: true) }
    var featuredFlag by remember(initialItem) { mutableStateOf(initialItem?.featured ?: true) }

    var mediaType by remember(initialItem) { mutableStateOf(initialItem?.mediaType ?: MediaSourceType.PRESET) }
    var mediaValue by remember(initialItem) {
        mutableStateOf(
            initialItem?.mediaValue ?: when (category) {
                StoreCategory.AVATAR -> ProfileArtworkCatalog.DEFAULT_AVATAR_ID
                StoreCategory.BANNER -> ProfileArtworkCatalog.DEFAULT_BANNER_ID
                else -> ""
            },
        )
    }
    var httpsUrlInput by remember(initialItem) {
        mutableStateOf(if (initialItem?.mediaType == MediaSourceType.HTTPS_URL) initialItem.mediaValue else "")
    }
    var frameConfig by remember(initialItem) { mutableStateOf(initialItem?.frameConfig?.clamped() ?: ModularFrameConfig()) }
    var effectConfig by remember(initialItem) { mutableStateOf(initialItem?.effectConfig?.clamped() ?: ModularEffectConfig()) }
    var placementConfig by remember(initialItem) {
        mutableStateOf(initialItem?.placementConfig?.clamped() ?: CosmeticPlacementConfig())
    }
    var bannerAudio by remember(initialItem) {
        mutableStateOf(initialItem?.bannerAudio?.clamped() ?: BannerAudioConfig())
    }
    var audioUrlInput by remember(initialItem) {
        mutableStateOf(
            if (initialItem?.bannerAudio?.sourceType == BannerAudioSourceType.HTTPS_URL) {
                initialItem.bannerAudio.audioValue
            } else {
                ""
            },
        )
    }

    var previewTarget by remember(initialItem) { mutableStateOf(AdminCosmeticPreviewTarget.PROFILE) }
    var isAudioPreviewPlaying by remember(initialItem) { mutableStateOf(false) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var formError by remember(initialItem) { mutableStateOf<String?>(null) }
    var pendingImportDraft by remember { mutableStateOf<ImportedMediaDraft?>(null) }

    val isVideoBannerSelected = category == StoreCategory.BANNER &&
        mediaType != MediaSourceType.PRESET &&
        ProfileMediaFormatUtils.isVideoMediaValue(mediaValue)

    LaunchedEffect(previewTarget, category, bannerAudio.hasAudio, isVideoBannerSelected) {
        val hasPlayableAudio = bannerAudio.hasAudio || isVideoBannerSelected
        if (previewTarget != AdminCosmeticPreviewTarget.PROFILE ||
            category != StoreCategory.BANNER ||
            !hasPlayableAudio
        ) {
            isAudioPreviewPlaying = false
        }
    }

    ProfileBannerAudioPlayer(
        audioConfig = bannerAudio,
        enabled = isAudioPreviewPlaying &&
            previewTarget == AdminCosmeticPreviewTarget.PROFILE &&
            category == StoreCategory.BANNER &&
            !isVideoBannerSelected,
        muted = false,
    )

    fun handlePickedMediaUri(uri: android.net.Uri?) {
        if (uri == null || isProcessingMedia) return
        val kind = when (category) {
            StoreCategory.BANNER -> ProfileImageKind.BANNER
            StoreCategory.FRAME -> ProfileImageKind.FRAME
            else -> ProfileImageKind.AVATAR
        }
        scope.launch {
            isProcessingMedia = true
            formError = null
            val mime = context.contentResolver.getType(uri)?.trim()?.lowercase().orEmpty()
            val handledAsSpecial = when {
                kind == ProfileImageKind.BANNER && ProfileMediaFormatUtils.isVideoMime(mime) -> {
                    BannerVideoProcessor.inspectVideo(context, uri)
                        .onSuccess { videoMeta ->
                            pendingImportDraft = ImportedMediaDraft.VideoBannerDraft(
                                metadata = videoMeta,
                                initialPlacement = placementConfig.clamped(),
                            )
                        }
                        .onFailure { err ->
                            formError = err.localizedMessage ?: "No se pudo leer el video seleccionado."
                        }
                    true
                }
                else -> {
                    val animResult = AnimatedMediaProcessor.inspectAnimatedOrVideo(context, uri)
                    if (animResult.isFailure) {
                        formError = animResult.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo procesar el archivo animado seleccionado."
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
                ProfileImageProcessor.loadPreviewBitmap(context, uri, kind)
                    .onSuccess { previewBitmap ->
                        pendingImportDraft = ImportedMediaDraft.ImageDraft(
                            kind = kind,
                            sourceBitmap = previewBitmap,
                            initialPlacement = placementConfig.clamped(),
                        )
                    }
                    .onFailure { err ->
                        formError = err.localizedMessage ?: "No se pudo procesar la imagen seleccionada."
                    }
            }
            isProcessingMedia = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> handlePickedMediaUri(uri) }

    val imageFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> handlePickedMediaUri(uri) }

    val audioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingMedia = true
            formError = null
            ProfileAudioProcessor.encodePickerUriToBannerAudio(
                context = context,
                uri = uri,
                volume = bannerAudio.volume,
                loop = bannerAudio.loop,
            ).onSuccess { encoded ->
                pendingImportDraft = ImportedMediaDraft.AudioDraft(audioConfig = encoded)
            }.onFailure { err ->
                formError = err.localizedMessage ?: "No se pudo importar el archivo de audio."
            }
            isProcessingMedia = false
        }
    }

    val safePlacement = remember(placementConfig) { placementConfig.clamped() }
    val previewProfile = remember(
        ownProfile,
        category,
        mediaType,
        mediaValue,
        frameConfig,
        effectConfig,
        safePlacement,
        bannerAudio,
    ) {
        ownProfile.copy(
            avatarType = if (category == StoreCategory.AVATAR) mediaType else ownProfile.avatarType,
            avatarValue = if (category == StoreCategory.AVATAR) mediaValue else ownProfile.avatarValue,
            bannerType = if (category == StoreCategory.BANNER) mediaType else ownProfile.bannerType,
            bannerValue = if (category == StoreCategory.BANNER) mediaValue else ownProfile.bannerValue,
            activeFrame = if (category == StoreCategory.FRAME && mediaType == MediaSourceType.PRESET) frameConfig.clamped() else ownProfile.activeFrame,
            frameMediaType = if (category == StoreCategory.FRAME) mediaType else ownProfile.frameMediaType,
            frameMediaValue = if (category == StoreCategory.FRAME) mediaValue else ownProfile.frameMediaValue,
            activeEffect = if (category == StoreCategory.EFFECT) effectConfig.clamped() else ownProfile.activeEffect,
            bannerAlignX = safePlacement.bannerAlignX,
            bannerAlignY = safePlacement.bannerAlignY,
            frameScale = safePlacement.profileScale,
            placementConfig = safePlacement,
            bannerAudio = if (category == StoreCategory.BANNER) bannerAudio.clamped() else BannerAudioConfig(),
        )
    }

    pendingImportDraft?.let { activeDraft ->
        MediaImportStudioDialog(
            draft = activeDraft,
            profileContext = previewProfile,
            onDismiss = { pendingImportDraft = null },
            onCommitImage = { committedKind, dataUri, updatedPlacement ->
                mediaType = MediaSourceType.DATA_URI
                mediaValue = dataUri
                if (committedKind == ProfileImageKind.BANNER && ProfileMediaFormatUtils.isVideoDataUri(dataUri)) {
                    bannerAudio = BannerAudioConfig()
                    audioUrlInput = ""
                }
                placementConfig = updatedPlacement.clamped()
                pendingImportDraft = null
            },
            onCommitAudio = { updatedAudio ->
                bannerAudio = updatedAudio.clamped()
                pendingImportDraft = null
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(presetTheme.bgBottom)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("admin_cosmetic_editor_screen"),
    ) {
        // Dedicated Focused Top Bar with Regresar button ONLY
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !busy, onClick = onBack)
                    .testTag("admin_editor_back_button"),
                shape = CircleShape,
                color = presetTheme.glassSurfaceElevated,
                border = BorderStroke(1.dp, presetTheme.glassBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Regresar",
                        tint = KoriPalette.TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Regresar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = KoriPalette.TextPrimary,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (initialItem == null) "Nuevo artículo" else "Editar artículo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KoriPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${category.singularLabel} • Calibración Perfil & Comentarios",
                    style = MaterialTheme.typography.labelSmall,
                    color = presetTheme.primaryAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (busy || isProcessingMedia) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = presetTheme.primaryAccent,
                trackColor = Color.Transparent,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Live Dual Context Preview Card (Profile vs Comments)
            item(key = "editor_live_preview") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    borderColor = presetTheme.primaryAccent.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AdminCosmeticPreviewTarget.entries.forEach { target ->
                                val selected = previewTarget == target
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { previewTarget = target }
                                        .testTag("admin_preview_target_${target.name.lowercase()}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) presetTheme.primaryAccent else presetTheme.glassBorder,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (target == AdminCosmeticPreviewTarget.PROFILE) {
                                                Icons.Rounded.Person
                                            } else {
                                                Icons.AutoMirrored.Rounded.Chat
                                            },
                                            contentDescription = null,
                                            tint = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = target.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        if (previewTarget == AdminCosmeticPreviewTarget.PROFILE) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(186.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(presetTheme.bgBottom)
                                    .border(1.dp, presetTheme.glassBorder, RoundedCornerShape(18.dp)),
                            ) {
                                ProfileBannerBackdrop(
                                    bannerType = previewProfile.bannerType,
                                    bannerValue = previewProfile.bannerValue,
                                    effectConfig = previewProfile.activeEffect,
                                    bannerAlignX = safePlacement.bannerAlignX,
                                    bannerAlignY = safePlacement.bannerAlignY,
                                    bannerZoom = safePlacement.bannerZoom,
                                    drawBottomScrim = false,
                                    seamlessEdgeFade = true,
                                    playVideo = previewTarget == AdminCosmeticPreviewTarget.PROFILE,
                                    videoMuted = !isAudioPreviewPlaying || previewTarget != AdminCosmeticPreviewTarget.PROFILE,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(130.dp),
                                )
                                ProfileBannerGradientOverlay(
                                    config = previewProfile.bannerGradient,
                                    transitionYFraction = 0.65f,
                                    modifier = Modifier.matchParentSize(),
                                )
                                if (category == StoreCategory.BANNER && previewProfile.hasBannerAudioOrVideo) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { isAudioPreviewPlaying = !isAudioPreviewPlaying }
                                            .testTag("admin_preview_audio_toggle"),
                                        shape = CircleShape,
                                        color = presetTheme.glassSurfaceElevated.copy(alpha = 0.9f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isAudioPreviewPlaying) presetTheme.primaryAccent else presetTheme.glassBorder,
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isAudioPreviewPlaying) {
                                                    Icons.AutoMirrored.Rounded.VolumeUp
                                                } else {
                                                    Icons.AutoMirrored.Rounded.VolumeOff
                                                },
                                                contentDescription = if (isAudioPreviewPlaying) "Detener audio" else "Probar audio",
                                                tint = if (isAudioPreviewPlaying) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (isAudioPreviewPlaying) "Sonando" else "Probar audio",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isAudioPreviewPlaying) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    ModularFramedAvatar(
                                        avatarType = previewProfile.avatarType,
                                        avatarValue = previewProfile.avatarValue,
                                        username = previewProfile.username,
                                        frameConfig = previewProfile.activeFrame,
                                        size = 78.dp,
                                        frameScale = safePlacement.profileScale,
                                        frameOffsetX = safePlacement.profileOffsetX,
                                        frameOffsetY = safePlacement.profileOffsetY,
                                        frameMediaType = previewProfile.frameMediaType,
                                        frameMediaValue = previewProfile.frameMediaValue,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = previewProfile.username,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = KoriPalette.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = title.ifBlank { "Vista previa en perfil" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = presetTheme.primaryAccent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                ProfileBannerForegroundOverlay(
                                    config = previewProfile.bannerGradient,
                                    transitionYFraction = 0.65f,
                                    modifier = Modifier.matchParentSize(),
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlobalCommentIdentityHeader(
                                    profile = previewProfile,
                                    subtitle = "",
                                    compactCommentMode = true,
                                )
                                if (category == StoreCategory.BANNER && previewProfile.hasBannerAudioOrVideo) {
                                    Text(
                                        text = "El audio del banner y video se silencia automáticamente en comentarios y solo suena en perfiles.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KoriPalette.BadgeAmber,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Category & General Info Card
            item(key = "editor_general_info") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Datos generales",
                            style = MaterialTheme.typography.titleMedium,
                            color = KoriPalette.TextPrimary,
                        )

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
                                            mediaType = MediaSourceType.PRESET
                                            httpsUrlInput = ""
                                            mediaValue = when (cat) {
                                                StoreCategory.AVATAR -> ProfileArtworkCatalog.DEFAULT_AVATAR_ID
                                                StoreCategory.BANNER -> ProfileArtworkCatalog.DEFAULT_BANNER_ID
                                                else -> ""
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
                            modifier = Modifier.fillMaxWidth().testTag("admin_editor_title_input"),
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
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Visual Asset & Direct File Import Card
            item(key = "editor_visual_source") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = when (category) {
                                StoreCategory.AVATAR -> "Imagen del Avatar"
                                StoreCategory.BANNER -> "Arte del Banner"
                                StoreCategory.FRAME -> "Diseño o Archivo del Marco"
                                else -> "Configuración del Efecto"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = KoriPalette.TextPrimary,
                        )

                        when (category) {
                            StoreCategory.AVATAR, StoreCategory.BANNER, StoreCategory.FRAME -> {
                                val sourceModes = listOf(
                                    MediaSourceType.PRESET to if (category == StoreCategory.FRAME) "Procedural" else "Preset",
                                    MediaSourceType.DATA_URI to "Importar archivo",
                                    MediaSourceType.HTTPS_URL to "URL https://",
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    sourceModes.forEach { (mode, label) ->
                                        val selected = mediaType == mode
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    mediaType = mode
                                                    if (mode == MediaSourceType.PRESET && mediaValue.startsWith("data:") || mode == MediaSourceType.PRESET && mediaValue.startsWith("http")) {
                                                        mediaValue = when (category) {
                                                            StoreCategory.AVATAR -> ProfileArtworkCatalog.DEFAULT_AVATAR_ID
                                                            StoreCategory.BANNER -> ProfileArtworkCatalog.DEFAULT_BANNER_ID
                                                            else -> ""
                                                        }
                                                    } else if (mode == MediaSourceType.HTTPS_URL) {
                                                        mediaValue = httpsUrlInput.trim()
                                                    } else if (mode == MediaSourceType.DATA_URI &&
                                                        !ProfileMediaFormatUtils.isValidVisualMediaDataUri(
                                                            mediaValue,
                                                            allowVideo = category == StoreCategory.BANNER,
                                                        )
                                                    ) {
                                                        mediaValue = ""
                                                    }
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                                            border = BorderStroke(1.dp, if (selected) presetTheme.primaryAccent else presetTheme.glassBorder),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (mediaType == MediaSourceType.PRESET) {
                                    if (category == StoreCategory.FRAME) {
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
                                    } else {
                                        val presets = if (category == StoreCategory.AVATAR) {
                                            ProfileArtworkCatalog.avatarPresets.map { it.id to it.label }
                                        } else {
                                            ProfileArtworkCatalog.bannerPresets.map { it.id to it.label }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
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
                                    }
                                } else if (mediaType == MediaSourceType.DATA_URI) {
                                    Text(
                                        text = when (category) {
                                            StoreCategory.FRAME ->
                                                "Sube PNG/WebP transparente o formato animado (GIF, WebP, HEIF, APNG o clip ≤5s). Se comprime para Firestore."
                                            StoreCategory.BANNER ->
                                                "Sube imagen, GIF/WebP o video (máx. 5s). El video se convierte y comprime a WebM con audio opcional."
                                            else ->
                                                "Sube foto o imagen en movimiento (GIF, WebP, HEIF, APNG o clip ≤5s). Se comprime para Firestore."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriPalette.TextSecondary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                                )
                                            },
                                            enabled = !isProcessingMedia && !busy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_import_gallery_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = presetTheme.primaryAccent,
                                                contentColor = presetTheme.onPrimaryAccent,
                                            ),
                                        ) {
                                            if (isProcessingMedia) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(
                                                    imageVector = if (category == StoreCategory.BANNER) Icons.Rounded.Videocam else Icons.Rounded.PhotoLibrary,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (category == StoreCategory.BANNER) "Imagen / Video" else "Galería",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val mimes = if (category == StoreCategory.BANNER) {
                                                    ProfileMediaFormatUtils.bannerPickerMimes
                                                } else {
                                                    ProfileMediaFormatUtils.avatarAndFramePickerMimes
                                                }
                                                imageFilePickerLauncher.launch(mimes)
                                            },
                                            enabled = !isProcessingMedia && !busy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_import_file_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, presetTheme.glassBorder),
                                        ) {
                                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = presetTheme.primaryAccent, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Archivos", color = KoriPalette.TextPrimary, maxLines = 1)
                                        }
                                    }
                                    if (ProfileMediaFormatUtils.isValidVisualMediaDataUri(
                                            mediaValue,
                                            allowVideo = category == StoreCategory.BANNER,
                                        )
                                    ) {
                                        val formatBadge = ProfileMediaFormatUtils.badgeLabelForMedia(mediaValue) ?: "IMG"
                                        val decodedKb = (ProfileMediaFormatUtils.estimateDataUriDecodedBytes(mediaValue) / 1024).coerceAtLeast(1)
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = KoriPalette.BadgeEmerald.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, KoriPalette.BadgeEmerald.copy(alpha = 0.4f)),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = KoriPalette.BadgeEmerald, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "Archivo listo • $formatBadge ($decodedKb KB reales, ${(mediaValue.length / 1024).coerceAtLeast(1)} KB doc)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = KoriPalette.BadgeEmerald,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = httpsUrlInput,
                                        onValueChange = {
                                            httpsUrlInput = it
                                            val trimmed = it.trim()
                                            mediaValue = trimmed
                                            if (category == StoreCategory.BANNER && ProfileMediaFormatUtils.isVideoUrl(trimmed)) {
                                                bannerAudio = BannerAudioConfig()
                                                audioUrlInput = ""
                                            }
                                        },
                                        label = {
                                            Text(
                                                when (category) {
                                                    StoreCategory.FRAME -> "URL https:// (PNG/WebP/GIF animado)"
                                                    StoreCategory.BANNER -> "URL https:// (Imagen, GIF/WebP o video .webm/.mp4)"
                                                    else -> "URL https:// (PNG/JPG/WebP/GIF)"
                                                },
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = adminInputColors(),
                                    )
                                }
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
                    }
                }
            }

            // 4. Banner Audio Section (Banner only, Profile-only playback)
            if (category == StoreCategory.BANNER) {
                item(key = "editor_banner_audio") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        borderColor = if (bannerAudio.hasAudio) presetTheme.primaryAccent.copy(alpha = 0.45f) else presetTheme.glassBorder,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = presetTheme.primaryAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Sonido del Banner (Solo en Perfil)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KoriPalette.TextPrimary,
                                    )
                                }
                            }
                            Text(
                                text = if (isVideoBannerSelected) {
                                    "Este banner usa video WebM con audio integrado. La pista separada se desactiva para no duplicar sonido ni exceder el límite de Firestore."
                                } else {
                                    "Los usuarios escucharán esta pista al visitar el perfil. Nunca suena en comentarios."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isVideoBannerSelected) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                            )

                            if (!isVideoBannerSelected) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BannerAudioSourceType.entries.forEach { mode ->
                                    val selected = bannerAudio.sourceType == mode
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                bannerAudio = when (mode) {
                                                    BannerAudioSourceType.NONE -> BannerAudioConfig()
                                                    BannerAudioSourceType.DATA_URI -> bannerAudio.copy(sourceType = BannerAudioSourceType.DATA_URI)
                                                    BannerAudioSourceType.HTTPS_URL -> bannerAudio.copy(
                                                        sourceType = BannerAudioSourceType.HTTPS_URL,
                                                        audioValue = audioUrlInput.trim(),
                                                    )
                                                }
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                                        border = BorderStroke(1.dp, if (selected) presetTheme.primaryAccent else presetTheme.glassBorder),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            when (bannerAudio.sourceType) {
                                BannerAudioSourceType.DATA_URI -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Button(
                                            onClick = { audioFilePickerLauncher.launch(arrayOf("audio/*")) },
                                            enabled = !isProcessingMedia && !busy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_import_audio_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = presetTheme.primaryAccent,
                                                contentColor = presetTheme.onPrimaryAccent,
                                            ),
                                        ) {
                                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Elegir audio (≤ 240 KB)")
                                        }
                                        if (bannerAudio.hasAudio) {
                                            OutlinedButton(
                                                onClick = { bannerAudio = BannerAudioConfig() },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                shape = RoundedCornerShape(14.dp),
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar audio", tint = KoriPalette.ErrorRed)
                                            }
                                        }
                                    }
                                    if (bannerAudio.hasAudio) {
                                        Text(
                                            text = "Pista lista: ${bannerAudio.title.ifBlank { "Audio importado" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KoriPalette.BadgeEmerald,
                                        )
                                    }
                                }

                                BannerAudioSourceType.HTTPS_URL -> {
                                    OutlinedTextField(
                                        value = audioUrlInput,
                                        onValueChange = {
                                            audioUrlInput = it
                                            bannerAudio = bannerAudio.copy(
                                                sourceType = BannerAudioSourceType.HTTPS_URL,
                                                audioValue = it.trim(),
                                                title = bannerAudio.title.ifBlank { "Audio externo" },
                                            )
                                        },
                                        label = { Text("URL pública https:// (MP3/OGG/M4A)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = adminInputColors(),
                                    )
                                }

                                BannerAudioSourceType.NONE -> Unit
                            }

                            if (bannerAudio.hasAudio) {
                                OutlinedTextField(
                                    value = bannerAudio.title,
                                    onValueChange = { if (it.length <= 60) bannerAudio = bannerAudio.copy(title = it) },
                                    label = { Text("Nombre de la pista") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = adminInputColors(),
                                )
                                Text(
                                    text = "Volumen predeterminado: ${(bannerAudio.volume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextSecondary,
                                )
                                Slider(
                                    value = bannerAudio.volume,
                                    onValueChange = { bannerAudio = bannerAudio.copy(volume = it) },
                                    valueRange = 0.05f..1.0f,
                                    colors = SliderDefaults.colors(thumbColor = presetTheme.primaryAccent, activeTrackColor = presetTheme.primaryAccent),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Repetir en bucle", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextPrimary)
                                    Switch(
                                        checked = bannerAudio.loop,
                                        onCheckedChange = { bannerAudio = bannerAudio.copy(loop = it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = presetTheme.onPrimaryAccent, checkedTrackColor = presetTheme.primaryAccent),
                                    )
                                }
                            }
                            }
                        }
                    }
                }
            }

            // 5. Dual Placement Calibration Card (Profile & Comments independently)
            if (category != StoreCategory.EFFECT) {
                item(key = "editor_placement_calibration") {
                    AdminPlacementCalibrationCard(
                        category = category,
                        previewTarget = previewTarget,
                        placementConfig = safePlacement,
                        onSelectPreviewTarget = { previewTarget = it },
                        onChange = { placementConfig = it.clamped() },
                    )
                }
            }

            // 6. Publish & Visibility Actions Card
            item(key = "editor_publish_actions") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                onClick = onBack,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Regresar", color = KoriPalette.TextSecondary)
                            }
                            Button(
                                onClick = {
                                    val cleanTitle = title.trim()
                                    if (cleanTitle.length < 2) {
                                        formError = "El título debe tener al menos 2 caracteres."
                                        return@Button
                                    }
                                    if (category in listOf(StoreCategory.AVATAR, StoreCategory.BANNER, StoreCategory.FRAME)) {
                                        when (mediaType) {
                                            MediaSourceType.DATA_URI -> {
                                                val allowVideo = category == StoreCategory.BANNER
                                                if (!ProfileMediaFormatUtils.isValidVisualMediaDataUri(mediaValue, allowVideo)) {
                                                    formError = if (allowVideo) {
                                                        "Importa una imagen, animación o video WebM antes de guardar."
                                                    } else {
                                                        "Importa un archivo de imagen o animación antes de guardar."
                                                    }
                                                    return@Button
                                                }
                                            }
                                            MediaSourceType.HTTPS_URL -> {
                                                val validated = UrlSecurity.validatePublicHttpsUrl(httpsUrlInput)
                                                if (validated == null) {
                                                    formError = "Ingresa una URL https:// válida y pública."
                                                    return@Button
                                                }
                                                mediaValue = validated
                                            }
                                            MediaSourceType.PRESET -> Unit
                                        }
                                    }

                                    val finalIsVideoBanner = category == StoreCategory.BANNER &&
                                        mediaType != MediaSourceType.PRESET &&
                                        ProfileMediaFormatUtils.isVideoMediaValue(mediaValue)
                                    val finalAudio = if (category == StoreCategory.BANNER && !finalIsVideoBanner) {
                                        when (bannerAudio.sourceType) {
                                            BannerAudioSourceType.NONE -> BannerAudioConfig()
                                            BannerAudioSourceType.DATA_URI -> {
                                                if (!bannerAudio.audioValue.startsWith("data:audio/")) {
                                                    formError = "Importa un archivo de audio válido o elige Sin sonido."
                                                    return@Button
                                                }
                                                bannerAudio.clamped()
                                            }
                                            BannerAudioSourceType.HTTPS_URL -> {
                                                val validAudioUrl = UrlSecurity.validatePublicHttpsUrl(audioUrlInput)
                                                if (validAudioUrl == null) {
                                                    formError = "Ingresa una URL https:// válida para el audio del banner."
                                                    return@Button
                                                }
                                                bannerAudio.copy(audioValue = validAudioUrl).clamped()
                                            }
                                        }
                                    } else {
                                        BannerAudioConfig()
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
                                            placementConfig = placementConfig.clamped(),
                                            bannerAudio = finalAudio,
                                            active = activeFlag,
                                            featured = featuredFlag,
                                            createdBy = AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL,
                                        ),
                                    )
                                },
                                enabled = !busy && !isProcessingMedia,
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
        }
    }
}

@Composable
private fun AdminPlacementCalibrationCard(
    category: StoreCategory,
    previewTarget: AdminCosmeticPreviewTarget,
    placementConfig: CosmeticPlacementConfig,
    onSelectPreviewTarget: (AdminCosmeticPreviewTarget) -> Unit,
    onChange: (CosmeticPlacementConfig) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val isProfileMode = previewTarget == AdminCosmeticPreviewTarget.PROFILE

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Calibrar Tamaño y Posición",
                        style = MaterialTheme.typography.titleMedium,
                        color = KoriPalette.TextPrimary,
                    )
                    Text(
                        text = if (isProfileMode) {
                            "Editando cómo se verá en Perfil de usuario"
                        } else {
                            "Editando cómo se verá en Comentarios"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = presetTheme.primaryAccent,
                    )
                }

                if (!isProfileMode) {
                    OutlinedButton(
                        onClick = {
                            onChange(
                                placementConfig.copy(
                                    commentScale = placementConfig.profileScale,
                                    commentOffsetX = placementConfig.profileOffsetX,
                                    commentOffsetY = placementConfig.profileOffsetY,
                                    commentBannerAlignX = placementConfig.bannerAlignX,
                                    commentBannerAlignY = placementConfig.bannerAlignY,
                                    commentBannerZoom = placementConfig.bannerZoom,
                                ),
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = presetTheme.primaryAccent)
                        Spacer(Modifier.width(4.dp))
                        Text("Copiar perfil", style = MaterialTheme.typography.labelSmall, color = KoriPalette.TextPrimary)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onChange(CosmeticPlacementConfig()) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp), tint = KoriPalette.TextSecondary)
                        Spacer(Modifier.width(4.dp))
                        Text("Restablecer", style = MaterialTheme.typography.labelSmall, color = KoriPalette.TextSecondary)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminCosmeticPreviewTarget.entries.forEach { target ->
                    val selected = previewTarget == target
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPreviewTarget(target) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) presetTheme.primaryAccent else presetTheme.glassBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = target.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                            )
                        }
                    }
                }
            }

            if (category == StoreCategory.FRAME || category == StoreCategory.AVATAR) {
                val scale = if (isProfileMode) placementConfig.profileScale else placementConfig.commentScale
                val offsetX = if (isProfileMode) placementConfig.profileOffsetX else placementConfig.commentOffsetX
                val offsetY = if (isProfileMode) placementConfig.profileOffsetY else placementConfig.commentOffsetY

                CalibrationSlider(
                    label = "Tamaño del marco (${(scale * 100).toInt()}%)",
                    value = scale,
                    valueRange = CosmeticPlacementBounds.MIN_FRAME_SCALE..CosmeticPlacementBounds.MAX_FRAME_SCALE,
                    onValueChange = { v ->
                        onChange(
                            if (isProfileMode) {
                                placementConfig.copy(profileScale = v)
                            } else {
                                placementConfig.copy(commentScale = v)
                            },
                        )
                    },
                )
                CalibrationSlider(
                    label = "Posición horizontal X (${(offsetX * 100).toInt()}%)",
                    value = offsetX,
                    valueRange = -CosmeticPlacementBounds.MAX_FRAME_OFFSET..CosmeticPlacementBounds.MAX_FRAME_OFFSET,
                    onValueChange = { v ->
                        onChange(
                            if (isProfileMode) {
                                placementConfig.copy(profileOffsetX = v)
                            } else {
                                placementConfig.copy(commentOffsetX = v)
                            },
                        )
                    },
                )
                CalibrationSlider(
                    label = "Posición vertical Y (${(offsetY * 100).toInt()}%)",
                    value = offsetY,
                    valueRange = -CosmeticPlacementBounds.MAX_FRAME_OFFSET..CosmeticPlacementBounds.MAX_FRAME_OFFSET,
                    onValueChange = { v ->
                        onChange(
                            if (isProfileMode) {
                                placementConfig.copy(profileOffsetY = v)
                            } else {
                                placementConfig.copy(commentOffsetY = v)
                            },
                        )
                    },
                )
            }

            if (category == StoreCategory.BANNER) {
                val zoom = if (isProfileMode) placementConfig.bannerZoom else placementConfig.commentBannerZoom
                val alignX = if (isProfileMode) placementConfig.bannerAlignX else placementConfig.commentBannerAlignX
                val alignY = if (isProfileMode) placementConfig.bannerAlignY else placementConfig.commentBannerAlignY

                CalibrationSlider(
                    label = "Zoom del banner (${String.format("%.2fx", zoom)})",
                    value = zoom,
                    valueRange = CosmeticPlacementBounds.MIN_BANNER_ZOOM..CosmeticPlacementBounds.MAX_BANNER_ZOOM,
                    onValueChange = { v ->
                        onChange(
                            if (isProfileMode) {
                                placementConfig.copy(bannerZoom = v)
                            } else {
                                placementConfig.copy(commentBannerZoom = v)
                            },
                        )
                    },
                )
                CalibrationSlider(
                    label = "Encuadre horizontal (${(alignX * 100).toInt()}%)",
                    value = alignX,
                    valueRange = -1.0f..1.0f,
                    onValueChange = { v ->
                        onChange(
                            if (isProfileMode) {
                                placementConfig.copy(bannerAlignX = v)
                            } else {
                                placementConfig.copy(commentBannerAlignX = v)
                            },
                        )
                    },
                )
                CalibrationSlider(
                    label = "Encuadre vertical (${(alignY * 100).toInt()}%)",
                    value = alignY,
                    valueRange = -1.0f..1.0f,
                    onValueChange = { v ->
                        onChange(
                            if (isProfileMode) {
                                placementConfig.copy(bannerAlignY = v)
                            } else {
                                placementConfig.copy(commentBannerAlignY = v)
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun CalibrationSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KoriPalette.TextSecondary,
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = presetTheme.primaryAccent,
                activeTrackColor = presetTheme.primaryAccent,
            ),
        )
    }
}
