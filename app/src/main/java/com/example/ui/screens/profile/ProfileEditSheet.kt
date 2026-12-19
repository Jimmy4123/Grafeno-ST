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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.media.ProfileMediaFormatUtils
import com.example.core.network.UrlSecurity
import com.example.data.local.AnimatedMediaProcessor
import com.example.data.local.BannerVideoProcessor
import com.example.data.local.ProfileAudioProcessor
import com.example.data.local.ProfileImageKind
import com.example.data.local.ProfileImageProcessor
import com.example.data.local.SavedAnimeEntity
import com.example.domain.model.BannerAudioConfig
import com.example.domain.model.HandleValidator
import com.example.domain.model.MediaSourceType
import com.example.domain.model.PinnedFavoriteAnime
import com.example.domain.model.ProfileArtworkCatalog
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StarterCosmeticsCatalog
import com.example.domain.model.StoreCategory
import com.example.domain.model.WatchStatus
import com.example.ui.components.GlobalCommentIdentityHeader
import com.example.ui.components.ImportedMediaDraft
import com.example.ui.components.MediaImportStudioDialog
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.components.ProfileAvatarImage
import com.example.ui.components.ProfileBannerAudioPlayer
import com.example.ui.components.ProfileBannerBackdrop
import com.example.ui.components.ProfileBannerGradientOverlay
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import kotlinx.coroutines.launch

private enum class EditSheetPreviewTarget(val label: String) {
    PROFILE("Perfil"),
    COMMENTS("Comentarios"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileEditSheet(
    profile: PublicUserProfile,
    savedAnime: List<SavedAnimeEntity>,
    isSaving: Boolean,
    viewModel: ProfileViewModel,
    onDismiss: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val handleCheckState by viewModel.handleCheckState.collectAsStateWithLifecycle()
    val isStoreBusy by viewModel.isStoreBusy.collectAsStateWithLifecycle()

    var username by remember(profile.userId) { mutableStateOf(profile.username) }
    var handle by remember(profile.userId) {
        mutableStateOf(profile.handleLower.ifBlank { profile.handle })
    }
    var bio by remember(profile.userId) { mutableStateOf(profile.bio) }
    var currentStatus by remember(profile.userId) { mutableStateOf(profile.currentStatus) }
    var showPublicLibrary by remember(profile.userId) { mutableStateOf(profile.showPublicLibrary) }
    val selectedStatuses = remember(profile.userId) {
        mutableStateListOf<WatchStatus>().apply { addAll(profile.visibleStatuses) }
    }
    val selectedBadges = remember(profile.userId) {
        mutableStateListOf<String>().apply {
            addAll(profile.badges.filter { !it.equals("Otaku", ignoreCase = true) })
        }
    }
    val pinnedFavorites = remember(profile.userId) {
        mutableStateListOf<PinnedFavoriteAnime>().apply { addAll(profile.pinnedFavorites.take(5)) }
    }

    var previewTarget by remember { mutableStateOf(EditSheetPreviewTarget.PROFILE) }
    var isPreviewAudioPlaying by remember { mutableStateOf(false) }
    var isImportingMedia by remember { mutableStateOf(false) }
    var mediaImportFeedback by remember { mutableStateOf<String?>(null) }
    var pendingImportDraft by remember { mutableStateOf<ImportedMediaDraft?>(null) }

    fun importVisualMediaUri(uri: android.net.Uri?, kind: ProfileImageKind) {
        if (uri == null || isImportingMedia) return
        scope.launch {
            isImportingMedia = true
            mediaImportFeedback = null
            val mime = context.contentResolver.getType(uri)?.trim()?.lowercase().orEmpty()
            val handledAsSpecial = when {
                kind == ProfileImageKind.BANNER && ProfileMediaFormatUtils.isVideoMime(mime) -> {
                    BannerVideoProcessor.inspectVideo(context, uri).fold(
                        onSuccess = { videoMeta ->
                            pendingImportDraft = ImportedMediaDraft.VideoBannerDraft(
                                metadata = videoMeta,
                                initialPlacement = profile.effectiveProfilePlacement,
                            )
                        },
                        onFailure = { err ->
                            mediaImportFeedback = err.localizedMessage ?: "No se pudo leer el video."
                        },
                    )
                    true
                }
                else -> {
                    val animResult = AnimatedMediaProcessor.inspectAnimatedOrVideo(context, uri)
                    if (animResult.isFailure) {
                        mediaImportFeedback = animResult.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo procesar el archivo animado."
                        true
                    } else {
                        val animMeta = animResult.getOrNull()
                        if (animMeta != null) {
                            pendingImportDraft = ImportedMediaDraft.AnimatedImageDraft(
                                kind = kind,
                                metadata = animMeta,
                                initialPlacement = profile.effectiveProfilePlacement,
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
                            initialPlacement = profile.effectiveProfilePlacement,
                        )
                        mediaImportFeedback = null
                    },
                    onFailure = { err ->
                        mediaImportFeedback = err.localizedMessage ?: "No se pudo procesar el archivo."
                    },
                )
            }
            isImportingMedia = false
        }
    }

    val avatarGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> importVisualMediaUri(uri, ProfileImageKind.AVATAR) }

    val avatarFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> importVisualMediaUri(uri, ProfileImageKind.AVATAR) }

    val bannerGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> importVisualMediaUri(uri, ProfileImageKind.BANNER) }

    val bannerFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> importVisualMediaUri(uri, ProfileImageKind.BANNER) }

    val frameGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> importVisualMediaUri(uri, ProfileImageKind.FRAME) }

    val frameFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> importVisualMediaUri(uri, ProfileImageKind.FRAME) }

    val bannerAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null || isImportingMedia) return@rememberLauncherForActivityResult
        scope.launch {
            isImportingMedia = true
            mediaImportFeedback = null
            ProfileAudioProcessor.encodePickerUriToBannerAudio(
                context = context,
                uri = uri,
                volume = profile.bannerAudio.volume.takeIf { it > 0f } ?: 0.72f,
                loop = profile.bannerAudio.loop,
            ).fold(
                onSuccess = { audioCfg ->
                    pendingImportDraft = ImportedMediaDraft.AudioDraft(audioConfig = audioCfg)
                },
                onFailure = { err ->
                    mediaImportFeedback = err.localizedMessage ?: "No se pudo importar el audio."
                },
            )
            isImportingMedia = false
        }
    }

    // Sonido solo cuando el usuario está en la vista previa de Perfil y activa reproducción manual
    ProfileBannerAudioPlayer(
        audioConfig = profile.bannerAudio,
        enabled = previewTarget == EditSheetPreviewTarget.PROFILE && isPreviewAudioPlaying && !profile.isVideoBanner,
        muted = false,
    )

    DisposableEffect(Unit) {
        onDispose { viewModel.resetHandleCheckState() }
    }

    pendingImportDraft?.let { activeDraft ->
        MediaImportStudioDialog(
            draft = activeDraft,
            profileContext = profile,
            onDismiss = { pendingImportDraft = null },
            onCommitImage = { kind, dataUri, updatedPlacement ->
                val isVideo = ProfileMediaFormatUtils.isVideoDataUri(dataUri)
                val isAnimated = ProfileMediaFormatUtils.isPotentiallyAnimatedImageValue(dataUri)
                when (kind) {
                    ProfileImageKind.AVATAR -> viewModel.selectOrImportAvatar(
                        mediaType = MediaSourceType.DATA_URI,
                        mediaValue = dataUri,
                        feedbackLabel = if (isAnimated) "Avatar animado importado" else "Avatar importado",
                        placementConfig = updatedPlacement,
                    )
                    ProfileImageKind.BANNER -> viewModel.selectOrImportBanner(
                        mediaType = MediaSourceType.DATA_URI,
                        mediaValue = dataUri,
                        feedbackLabel = when {
                            isVideo -> "Banner de video WebM importado"
                            isAnimated -> "Banner animado importado"
                            else -> "Banner importado"
                        },
                        placementConfig = updatedPlacement,
                    )
                    ProfileImageKind.FRAME -> viewModel.importCustomFrameMedia(
                        mediaType = MediaSourceType.DATA_URI,
                        mediaValue = dataUri,
                        feedbackLabel = if (isAnimated) "Marco animado importado" else "Marco PNG/WebP importado",
                        placementConfig = updatedPlacement,
                    )
                }
                pendingImportDraft = null
            },
            onCommitAudio = { updatedAudio ->
                viewModel.updateBannerAudio(
                    updatedAudio,
                    "Sonido \"${updatedAudio.title}\" sincronizado con tu perfil.",
                )
                pendingImportDraft = null
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = presetTheme.glassSurfaceElevated,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_edit_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = KoriPalette.TextPrimary,
                    )
                    Text(
                        text = "Avatar, banner, marco, sonido y ficha pública",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextSecondary,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("edit_profile_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.common_close),
                        tint = KoriPalette.TextSecondary,
                    )
                }
            }

            // Live Compact Preview with Profile vs Comments toggle
            val placement = remember(profile.placementConfig, profile.frameScale, profile.bannerAlignX, profile.bannerAlignY) {
                profile.effectiveProfilePlacement
            }
            val previewProfile = remember(profile, username, handle, currentStatus, bio) {
                val normalized = HandleValidator.normalize(handle)
                profile.copy(
                    username = username.ifBlank { "Explorador" },
                    handle = normalized,
                    handleLower = normalized,
                    currentStatus = currentStatus,
                    bio = bio,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EditSheetPreviewTarget.entries.forEach { target ->
                            val selected = previewTarget == target
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { previewTarget = target },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurface,
                                border = BorderStroke(1.dp, if (selected) presetTheme.primaryAccent else presetTheme.glassBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (target == EditSheetPreviewTarget.PROFILE) Icons.Rounded.Person else Icons.AutoMirrored.Rounded.Chat,
                                        contentDescription = null,
                                        tint = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = target.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                    if (previewTarget == EditSheetPreviewTarget.PROFILE && profile.hasBannerAudioOrVideo) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isPreviewAudioPlaying = !isPreviewAudioPlaying },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPreviewAudioPlaying) presetTheme.activePillBg else presetTheme.glassSurface,
                            border = BorderStroke(1.dp, if (isPreviewAudioPlaying) presetTheme.primaryAccent else presetTheme.glassBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPreviewAudioPlaying) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = if (isPreviewAudioPlaying) "Detener sonido" else "Probar sonido",
                                    tint = if (isPreviewAudioPlaying) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isPreviewAudioPlaying) "Sonando" else "Probar audio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPreviewAudioPlaying) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                                )
                            }
                        }
                    }
                }

                when (previewTarget) {
                    EditSheetPreviewTarget.PROFILE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(138.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(presetTheme.bgBottom)
                                .border(1.dp, presetTheme.glassBorder, RoundedCornerShape(22.dp)),
                        ) {
                            ProfileBannerBackdrop(
                                bannerType = profile.bannerType,
                                bannerValue = profile.bannerValue,
                                effectConfig = profile.activeEffect,
                                bannerAlignX = placement.bannerAlignX,
                                bannerAlignY = placement.bannerAlignY,
                                bannerZoom = placement.bannerZoom,
                                drawBottomScrim = false,
                                seamlessEdgeFade = true,
                                playVideo = previewTarget == EditSheetPreviewTarget.PROFILE,
                                videoMuted = !isPreviewAudioPlaying || previewTarget != EditSheetPreviewTarget.PROFILE,
                                modifier = Modifier.fillMaxSize(),
                            )
                            ProfileBannerGradientOverlay(
                                config = profile.bannerGradient,
                                transitionYFraction = 0.62f,
                                modifier = Modifier.matchParentSize(),
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ModularFramedAvatar(
                                    avatarType = profile.avatarType,
                                    avatarValue = profile.avatarValue,
                                    username = username.ifBlank { "Explorador" },
                                    frameConfig = profile.activeFrame,
                                    size = 66.dp,
                                    frameScale = placement.profileScale,
                                    frameOffsetX = placement.profileOffsetX,
                                    frameOffsetY = placement.profileOffsetY,
                                    frameMediaType = profile.frameMediaType,
                                    frameMediaValue = profile.frameMediaValue,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = username.ifBlank { "Explorador" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KoriPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (previewProfile.formattedHandle.isNotBlank()) {
                                        Text(
                                            text = previewProfile.formattedHandle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = presetTheme.primaryAccent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (currentStatus.isNotBlank()) {
                                        Text(
                                            text = currentStatus,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = presetTheme.primaryAccent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (bio.isNotBlank()) {
                                        Text(
                                            text = bio,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KoriPalette.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    EditSheetPreviewTarget.COMMENTS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlobalCommentIdentityHeader(
                                profile = previewProfile,
                                subtitle = "",
                                compactCommentMode = true,
                            )
                            Text(
                                text = "En comentarios el sonido del banner nunca se reproduce.",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextMuted,
                            )
                        }
                    }
                }
            }

            // Direct Media Selection & File Import (Synced immediately to DB)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_media_card"),
                shape = RoundedCornerShape(20.dp),
                containerColor = presetTheme.glassSurface,
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Avatar, Banner, Marco y Sonido",
                            style = MaterialTheme.typography.titleSmall,
                            color = KoriPalette.TextPrimary,
                        )
                        Text(
                            text = "Al elegir o importar un archivo se guarda y sincroniza al instante con la base de datos.",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextSecondary,
                        )
                    }

                    if (isImportingMedia || isStoreBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = presetTheme.primaryAccent,
                            trackColor = presetTheme.glassSurfaceElevated,
                        )
                    }
                    mediaImportFeedback?.let { errText ->
                        Text(
                            text = errText,
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.ErrorRed,
                        )
                    }

                    // 1. Avatar picker + quick presets
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Avatar de perfil",
                                style = MaterialTheme.typography.labelLarge,
                                color = KoriPalette.TextPrimary,
                            )
                            Text(
                                text = "Admite foto o imagen en movimiento (GIF, WebP, HEIF, APNG o clip ≤5s).",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextMuted,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ProfileArtworkCatalog.avatarPresets.forEach { preset ->
                                val active = profile.avatarType == MediaSourceType.PRESET && profile.avatarValue == preset.id
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isImportingMedia && !isStoreBusy) {
                                            viewModel.selectOrImportAvatar(
                                                mediaType = MediaSourceType.PRESET,
                                                mediaValue = preset.id,
                                                feedbackLabel = "Avatar \"${preset.label}\"",
                                            )
                                        }
                                        .padding(4.dp)
                                        .testTag("edit_avatar_preset_${preset.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    ProfileAvatarImage(
                                        avatarType = MediaSourceType.PRESET,
                                        avatarValue = preset.id,
                                        username = preset.label,
                                        sizeHintDp = 48.dp,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (active) 2.5.dp else 1.dp,
                                                color = if (active) presetTheme.primaryAccent else presetTheme.glassBorder,
                                                shape = CircleShape,
                                            ),
                                    )
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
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
                                enabled = !isImportingMedia && !isStoreBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_avatar_gallery_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.5f)),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = presetTheme.primaryAccent)
                                Spacer(Modifier.width(6.dp))
                                Text("Galería", color = presetTheme.primaryAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { avatarFileLauncher.launch(ProfileMediaFormatUtils.avatarAndFramePickerMimes) },
                                enabled = !isImportingMedia && !isStoreBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_avatar_file_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, presetTheme.glassBorder),
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = KoriPalette.TextPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Archivo", color = KoriPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    HorizontalDivider(color = KoriPalette.DividerSubtle)

                    // 2. Banner picker + quick presets + audio
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Banner y sonido (sonido solo en Perfil)",
                                style = MaterialTheme.typography.labelLarge,
                                color = KoriPalette.TextPrimary,
                            )
                            Text(
                                text = "Imagen, GIF/WebP o video (máx. 5s, convertido y comprimido a WebM).",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextMuted,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ProfileArtworkCatalog.bannerPresets.forEach { preset ->
                                val active = profile.bannerType == MediaSourceType.PRESET && profile.bannerValue == preset.id
                                Box(
                                    modifier = Modifier
                                        .width(104.dp)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) presetTheme.primaryAccent else presetTheme.glassBorder,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable(enabled = !isImportingMedia && !isStoreBusy) {
                                            viewModel.selectOrImportBanner(
                                                mediaType = MediaSourceType.PRESET,
                                                mediaValue = preset.id,
                                                feedbackLabel = "Banner \"${preset.label}\"",
                                            )
                                        }
                                        .testTag("edit_banner_preset_${preset.id}"),
                                ) {
                                    ProfileBannerBackdrop(
                                        bannerType = MediaSourceType.PRESET,
                                        bannerValue = preset.id,
                                        effectConfig = profile.activeEffect,
                                        animate = false,
                                        playVideo = false,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KoriPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    bannerGalleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                    )
                                },
                                enabled = !isImportingMedia && !isStoreBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_banner_gallery_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.5f)),
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp), tint = presetTheme.primaryAccent)
                                Spacer(Modifier.width(6.dp))
                                Text("Imagen / Video", color = presetTheme.primaryAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { bannerFileLauncher.launch(ProfileMediaFormatUtils.bannerPickerMimes) },
                                enabled = !isImportingMedia && !isStoreBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_banner_file_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, presetTheme.glassBorder),
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = KoriPalette.TextPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Archivo", color = KoriPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        // Banner Audio row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(presetTheme.glassSurfaceElevated)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (profile.isVideoBanner) Icons.Rounded.Videocam else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (profile.hasBannerAudioOrVideo) presetTheme.primaryAccent else KoriPalette.TextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        profile.isVideoBanner -> "Audio integrado en video WebM"
                                        profile.bannerAudio.hasAudio -> profile.bannerAudio.title.ifBlank { "Audio equipado" }
                                        else -> "Sin sonido en banner"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KoriPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (profile.isVideoBanner) {
                                        "El audio del banner se gestiona dentro del video (máx. 5s)."
                                    } else {
                                        "Audio MP3/M4A/OGG (máx. 240 KB)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextMuted,
                                )
                            }
                            if (!profile.isVideoBanner) {
                                if (profile.bannerAudio.hasAudio) {
                                    IconButton(
                                        onClick = {
                                            isPreviewAudioPlaying = false
                                            viewModel.updateBannerAudio(BannerAudioConfig(), "Sonido de banner quitado.")
                                        },
                                        enabled = !isImportingMedia && !isStoreBusy,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Quitar audio del banner",
                                            tint = KoriPalette.ErrorRed,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { bannerAudioLauncher.launch(arrayOf("audio/*")) },
                                    enabled = !isImportingMedia && !isStoreBusy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("import_banner_audio_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.5f)),
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(15.dp), tint = presetTheme.primaryAccent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Audio", color = presetTheme.primaryAccent)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = KoriPalette.DividerSubtle)

                    // 3. Direct PNG/WebP/Animated Frame import
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Marco personalizado (estático o en movimiento)",
                                style = MaterialTheme.typography.labelLarge,
                                color = KoriPalette.TextPrimary,
                            )
                            Text(
                                text = "PNG/WebP transparente, GIF, WebP animado, HEIF, APNG o clip ≤5s.",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextMuted,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    frameGalleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                    )
                                },
                                enabled = !isImportingMedia && !isStoreBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_frame_gallery_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.5f)),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = presetTheme.primaryAccent)
                                Spacer(Modifier.width(6.dp))
                                Text("Galería", color = presetTheme.primaryAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { frameFileLauncher.launch(ProfileMediaFormatUtils.avatarAndFramePickerMimes) },
                                enabled = !isImportingMedia && !isStoreBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_frame_file_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, presetTheme.glassBorder),
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = KoriPalette.TextPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Archivo", color = KoriPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (profile.hasVisibleFrame) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.unequipStoreCategory(StoreCategory.FRAME)
                                    },
                                    enabled = !isImportingMedia && !isStoreBusy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("remove_frame_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, KoriPalette.ErrorRed.copy(alpha = 0.5f)),
                                ) {
                                    Text("Quitar marco", color = KoriPalette.ErrorRed, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        if (!profile.hasVisibleFrame) {
                            Text(
                                text = "Actualmente no tienes ningún marco equipado.",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextSecondary,
                            )
                        }
                    }
                }
            }

            // Identity & Unique @handle
            OutlinedTextField(
                value = username,
                onValueChange = { if (it.length <= 32) username = it },
                label = { Text(stringResource(R.string.profile_field_username)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_username_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = presetTheme.primaryAccent,
                    unfocusedBorderColor = presetTheme.glassBorder,
                    focusedTextColor = KoriPalette.TextPrimary,
                    unfocusedTextColor = KoriPalette.TextPrimary,
                ),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = handle,
                    onValueChange = { raw ->
                        val cleaned = raw.removePrefix("@").take(20)
                        handle = cleaned
                        viewModel.checkHandleAvailability(cleaned)
                    },
                    label = { Text(stringResource(R.string.profile_field_handle)) },
                    prefix = {
                        Text(
                            text = "@",
                            color = presetTheme.primaryAccent,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    placeholder = { Text("ej. akira_07") },
                    singleLine = true,
                    supportingText = {
                        when (val st = handleCheckState) {
                            HandleCheckState.Idle -> Text(
                                text = "Único para encontrarte en Comunidad (3-20 caracteres: a-z, 0-9, _).",
                                color = KoriPalette.TextMuted,
                            )
                            HandleCheckState.Checking -> Text(
                                text = "Comprobando disponibilidad…",
                                color = presetTheme.primaryAccent,
                            )
                            is HandleCheckState.Available -> Text(
                                text = "@${st.handle} está disponible.",
                                color = KoriPalette.BadgeEmerald,
                            )
                            is HandleCheckState.Taken -> Text(
                                text = "@${st.handle} ya está ocupado. Elige otro o usa una sugerencia.",
                                color = KoriPalette.ErrorRed,
                            )
                            is HandleCheckState.Invalid -> Text(
                                text = st.message,
                                color = KoriPalette.ErrorRed,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_handle_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = presetTheme.primaryAccent,
                        unfocusedBorderColor = presetTheme.glassBorder,
                        focusedTextColor = KoriPalette.TextPrimary,
                        unfocusedTextColor = KoriPalette.TextPrimary,
                    ),
                )

                val takenState = handleCheckState as? HandleCheckState.Taken
                if (takenState != null && takenState.suggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        takenState.suggestions.forEach { sug ->
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        handle = sug
                                        viewModel.checkHandleAvailability(sug)
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = presetTheme.activePillBg,
                                border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.5f)),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "@$sug",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = presetTheme.primaryAccent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 200) bio = it },
                label = { Text(stringResource(R.string.profile_field_bio)) },
                maxLines = 3,
                supportingText = { Text("${bio.length}/200", color = KoriPalette.TextMuted) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_bio_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = presetTheme.primaryAccent,
                    unfocusedBorderColor = presetTheme.glassBorder,
                    focusedTextColor = KoriPalette.TextPrimary,
                    unfocusedTextColor = KoriPalette.TextPrimary,
                ),
            )

            // Current status + quick suggestions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = currentStatus,
                    onValueChange = { if (it.length <= 100) currentStatus = it },
                    label = { Text(stringResource(R.string.profile_field_status)) },
                    placeholder = { Text("Ej. En maratón nocturno…") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_status_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = presetTheme.primaryAccent,
                        unfocusedBorderColor = presetTheme.glassBorder,
                        focusedTextColor = KoriPalette.TextPrimary,
                        unfocusedTextColor = KoriPalette.TextPrimary,
                    ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StarterCosmeticsCatalog.statusSuggestions.forEach { suggestion ->
                        val active = currentStatus == suggestion
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { currentStatus = if (active) "" else suggestion },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) presetTheme.activePillBg else presetTheme.glassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (active) presetTheme.primaryAccent else presetTheme.glassBorder,
                            ),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Vitrina Pública: Top 5 Favoritos
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                containerColor = presetTheme.glassSurface,
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = KoriPalette.BadgeAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Vitrina de Favoritos (${pinnedFavorites.size}/5)",
                                style = MaterialTheme.typography.titleSmall,
                                color = KoriPalette.TextPrimary,
                            )
                        }
                    }

                    if (pinnedFavorites.isEmpty()) {
                        Text(
                            text = "Selecciona hasta 5 series de tu lista para fijarlas en tu perfil público.",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextSecondary,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pinnedFavorites.forEachIndexed { idx, fav ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(presetTheme.glassSurfaceElevated)
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KoriPalette.BadgeAmber,
                                    )
                                    Text(
                                        text = fav.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (idx > 0) {
                                        IconButton(
                                            onClick = {
                                                val item = pinnedFavorites.removeAt(idx)
                                                pinnedFavorites.add(idx - 1, item)
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = "Subir puesto",
                                                tint = presetTheme.primaryAccent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { pinnedFavorites.removeAt(idx) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Quitar de vitrina",
                                            tint = KoriPalette.TextMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val availableToPin = remember(savedAnime, pinnedFavorites.size) {
                        val pinnedSlugs = pinnedFavorites.map { it.slug }.toSet()
                        savedAnime.filterNot { it.slug in pinnedSlugs }.take(14)
                    }
                    if (availableToPin.isNotEmpty() && pinnedFavorites.size < 5) {
                        Text(
                            text = "Agregar desde Mi Lista:",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextMuted,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            availableToPin.forEach { anime ->
                                CandidatePinChip(
                                    anime = anime,
                                    onClick = {
                                        if (pinnedFavorites.size < 5 && pinnedFavorites.none { it.slug == anime.slug }) {
                                            pinnedFavorites.add(
                                                PinnedFavoriteAnime(
                                                    slug = anime.slug,
                                                    title = anime.title,
                                                    posterUrl = anime.posterUrl,
                                                    categoryName = anime.categoryName,
                                                    score = anime.score,
                                                ),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Badges
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Insignias (máx. 4)",
                    style = MaterialTheme.typography.titleSmall,
                    color = KoriPalette.TextPrimary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StarterCosmeticsCatalog.badgeSuggestions.forEach { badge ->
                        val active = badge in selectedBadges
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) {
                                    selectedBadges.remove(badge)
                                } else if (selectedBadges.size < 4) {
                                    selectedBadges.add(badge)
                                }
                            },
                            label = { Text(badge) },
                            leadingIcon = if (active) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = presetTheme.activePillBg,
                                selectedLabelColor = presetTheme.primaryAccent,
                                labelColor = KoriPalette.TextSecondary,
                            ),
                        )
                    }
                }
            }

            HorizontalDivider(color = KoriPalette.DividerSubtle)

            // Public library privacy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = presetTheme.primaryAccent,
                    )
                    Column {
                        Text(
                            text = "Biblioteca pública visible",
                            style = MaterialTheme.typography.titleSmall,
                            color = KoriPalette.TextPrimary,
                        )
                        Text(
                            text = "Permite a la comunidad ver tus listas seleccionadas",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextSecondary,
                        )
                    }
                }
                Switch(
                    checked = showPublicLibrary,
                    onCheckedChange = { showPublicLibrary = it },
                    modifier = Modifier.testTag("toggle_public_library"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = presetTheme.onPrimaryAccent,
                        checkedTrackColor = presetTheme.primaryAccent,
                    ),
                )
            }

            if (showPublicLibrary) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WatchStatus.entries.forEach { st ->
                        val active = st in selectedStatuses
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active && selectedStatuses.size > 1) {
                                    selectedStatuses.remove(st)
                                } else if (!active) {
                                    selectedStatuses.add(st)
                                }
                            },
                            label = { Text(st.label) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = presetTheme.activePillBg,
                                selectedLabelColor = presetTheme.primaryAccent,
                                labelColor = KoriPalette.TextSecondary,
                            ),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.saveProfileEdit(
                        username = username,
                        handle = handle,
                        bio = bio,
                        currentStatus = currentStatus,
                        pinnedFavorites = pinnedFavorites.toList(),
                        showPublicLibrary = showPublicLibrary,
                        visibleStatuses = selectedStatuses.toList(),
                        badges = selectedBadges.toList(),
                        onSuccess = onDismiss,
                    )
                },
                enabled = !isSaving && handleCheckState !is HandleCheckState.Checking,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_profile_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = presetTheme.primaryAccent,
                    contentColor = presetTheme.onPrimaryAccent,
                ),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = presetTheme.onPrimaryAccent,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.profile_save_changes),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CandidatePinChip(
    anime: SavedAnimeEntity,
    onClick: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val safeUrl = remember(anime.posterUrl) { UrlSecurity.validatePublicHttpsUrl(anime.posterUrl) }

    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("candidate_pin_${anime.slug}"),
        shape = RoundedCornerShape(14.dp),
        color = presetTheme.glassSurfaceElevated,
        border = BorderStroke(1.dp, presetTheme.glassBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(presetTheme.glassSurface),
            ) {
                if (safeUrl != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(safeUrl).crossfade(true).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Text(
                text = anime.title,
                style = MaterialTheme.typography.labelMedium,
                color = KoriPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(116.dp),
            )
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Fijar ${anime.title}",
                tint = presetTheme.primaryAccent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
