package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.remote.firebase.CloudSyncState
import com.example.domain.model.AudioTrackType
import com.example.domain.model.UserAgentProfile
import com.example.ui.auth.GoogleGradientContinueButton
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutWithCleanup
import com.example.ui.screens.stats.StatPillCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.TintedIconBadge
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class SettingsSheetType {
    APPEARANCE,
    LAYOUT,
    SCRAPER,
    PLAYER,
    LIBRARY,
    CACHE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    contentBottomPadding: Dp,
    onBack: (() -> Unit)? = null,
    onOpenRedeemCode: (() -> Unit)? = null,
    onOpenSupportReport: (() -> Unit)? = null,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val serverHealth by viewModel.serverHealth.collectAsStateWithLifecycle()
    val cacheSizeMb by viewModel.cacheSizeMb.collectAsStateWithLifecycle()
    val runtimeMetrics by viewModel.runtimeMetrics.collectAsStateWithLifecycle()
    val diagnostic by viewModel.diagnostic.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val preset = LocalArcticTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isSigningOut by remember { mutableStateOf(false) }
    var isSigningInFromSettings by remember { mutableStateOf(false) }
    var settingsAuthError by remember { mutableStateOf<String?>(null) }

    var activeSheet by remember { mutableStateOf<SettingsSheetType?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshCacheSize()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = contentBottomPadding + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (onBack != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            tint = preset.primaryAccent,
                        )
                    }
                    Text(
                        text = stringResource(R.string.nav_settings),
                        style = MaterialTheme.typography.headlineSmall,
                        color = KoriPalette.TextPrimary,
                    )
                }
            }
        }

        // Top 3 Stat Pills (faithful to Screenshot 1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatPillCard(
                    label = "Estilo",
                    value = preset.displayName,
                    modifier = Modifier.weight(1f),
                )
                StatPillCard(
                    label = "Mi Lista",
                    value = "${stats.savedTitlesCount} títulos",
                    modifier = Modifier.weight(1f),
                )
                StatPillCard(
                    label = "Fuente",
                    value = "${settings.preferredServer} • ${settings.preferredAudio.name}",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Active Rules / Diagnostic Info Banner (faithful to Screenshot 1)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                containerColor = preset.infoBannerBg,
                borderColor = preset.primaryAccent.copy(alpha = 0.25f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = preset.primaryAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Scraper Nuxt SSR activo (${settings.baseUrl.removePrefix("https://")}) • ${settings.userAgentProfile.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = KoriPalette.TextPrimary,
                    )
                }
            }
        }

        // Google Account & Firestore Cloud Sync Card (or Guest Local Mode Card)
        item {
            val activeUser = currentUser
            if (activeUser == null) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_account_card"),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TintedIconBadge(
                                icon = Icons.Rounded.AccountCircle,
                                tint = preset.primaryAccent,
                                contentDescription = null,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_guest_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KoriPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.settings_guest_subtitle),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KoriPalette.TextSecondary,
                                )
                            }
                        }

                        settingsAuthError?.let { errMsg ->
                            Text(
                                text = errMsg,
                                style = MaterialTheme.typography.labelMedium,
                                color = KoriPalette.ErrorRed,
                            )
                        }

                        GoogleGradientContinueButton(
                            busy = isSigningInFromSettings,
                            label = if (isSigningInFromSettings) {
                                stringResource(R.string.auth_signing_in)
                            } else {
                                stringResource(R.string.auth_sign_in_google)
                            },
                            onClick = {
                                settingsAuthError = null
                                isSigningInFromSettings = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        scope.launch {
                                            viewModel.clearSkippedAuthOnSignIn()
                                            isSigningInFromSettings = false
                                        }
                                    },
                                    onAuthError = { msg ->
                                        isSigningInFromSettings = false
                                        settingsAuthError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isSigningInFromSettings = false
                                    },
                                )
                            },
                            modifier = Modifier.testTag("connect_google_button"),
                        )
                    }
                }
            } else {
                val syncLabel = when (val st = cloudSyncState) {
                    CloudSyncState.Idle -> "Conectado"
                    CloudSyncState.Syncing -> "Sincronizando con la nube…"
                    is CloudSyncState.Synced -> "Sincronizado • ${st.syncedItemsCount} en Mi Lista"
                    is CloudSyncState.Error -> st.message
                }
                val isSyncError = cloudSyncState is CloudSyncState.Error
                val isSyncing = cloudSyncState is CloudSyncState.Syncing

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_sync_card"),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TintedIconBadge(
                                icon = if (isSyncing) Icons.Rounded.CloudSync else Icons.Rounded.AccountCircle,
                                tint = if (isSyncError) KoriPalette.ErrorRed else preset.primaryAccent,
                                contentDescription = null,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = activeUser.displayName?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.settings_account_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KoriPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = activeUser.email ?: "Sesión de Google activa",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KoriPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = syncLabel,
                                tint = if (isSyncError) KoriPalette.ErrorRed else KoriPalette.BadgeEmerald,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Text(
                            text = syncLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSyncError) KoriPalette.ErrorRed else preset.primaryAccent,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.syncCloudNow() },
                                enabled = !isSyncing && !isSigningOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("sync_now_button"),
                                border = BorderStroke(1.dp, preset.glassBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = preset.primaryAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_sync_now),
                                    color = KoriPalette.TextPrimary,
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    isSigningOut = true
                                    signOutWithCleanup(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        beforeFirebaseSignOut = { viewModel.prepareForSignOut() },
                                        onSignOutComplete = { isSigningOut = false },
                                    )
                                },
                                enabled = !isSigningOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("sign_out_button"),
                                border = BorderStroke(1.dp, KoriPalette.ErrorRed.copy(alpha = 0.55f)),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = KoriPalette.ErrorRed,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_sign_out),
                                    color = KoriPalette.ErrorRed,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Grouped Settings Card (faithful to Screenshot 1)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsMenuRow(
                        icon = Icons.Rounded.Palette,
                        badgeTint = KoriPalette.BadgeCyan,
                        title = "Apariencia y estilos",
                        subtitle = "${preset.displayName} • Oscuro • ${if (settings.compactGrid) "Compacta" else "Equilibrada"}",
                        tag = "settings_appearance",
                        onClick = { activeSheet = SettingsSheetType.APPEARANCE },
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = Icons.Rounded.GridView,
                        badgeTint = KoriPalette.BadgePurple,
                        title = "Diseño y cuadrícula",
                        subtitle = "Inmersivo • ${if (settings.compactGrid) "3 columnas" else "2 columnas"} • Adaptativo",
                        tag = "settings_layout",
                        onClick = { activeSheet = SettingsSheetType.LAYOUT },
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = Icons.Rounded.Memory,
                        badgeTint = KoriPalette.BadgeAmber,
                        title = "Red y scraper animeav1",
                        subtitle = "${settings.userAgentProfile.label} • CookieJar • Reintentos",
                        tag = "settings_scraper",
                        onClick = { activeSheet = SettingsSheetType.SCRAPER },
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = Icons.Rounded.PlayCircleOutline,
                        badgeTint = KoriPalette.BadgeBlue,
                        title = "Reproductor y fuentes",
                        subtitle = "Salto ${settings.seekSeconds}s • ${settings.preferredAudio.name} • ${settings.preferredServer}",
                        tag = "settings_player",
                        onClick = { activeSheet = SettingsSheetType.PLAYER },
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = Icons.Rounded.AutoAwesome,
                        badgeTint = KoriPalette.BadgeEmerald,
                        title = "Mi Lista y datos",
                        subtitle = "${stats.watchingCount} viendo • ${stats.planToWatchCount} pendientes • ${stats.completedTitlesCount} completos",
                        tag = "settings_library",
                        onClick = { activeSheet = SettingsSheetType.LIBRARY },
                    )
                    SettingsRowDivider()
                    SettingsMenuRow(
                        icon = Icons.Rounded.Shield,
                        badgeTint = KoriPalette.BadgeTeal,
                        title = "Sistema, salud y caché",
                        subtitle = "CPU ${String.format("%.0f", runtimeMetrics.cpuUsagePercent)}% • RAM ${String.format("%.0f", runtimeMetrics.heapUsedMb)} MB • Caché ${String.format("%.1f", cacheSizeMb)} MB",
                        tag = "settings_cache",
                        onClick = { activeSheet = SettingsSheetType.CACHE },
                    )
                    if (onOpenRedeemCode != null) {
                        SettingsRowDivider()
                        SettingsMenuRow(
                            icon = Icons.Rounded.ConfirmationNumber,
                            badgeTint = KoriPalette.BadgeAmber,
                            title = "Canjear código",
                            subtitle = "Activa códigos promocionales de puntos o cosméticos",
                            tag = "settings_redeem_code",
                            onClick = onOpenRedeemCode,
                        )
                    }
                    if (onOpenSupportReport != null) {
                        SettingsRowDivider()
                        SettingsMenuRow(
                            icon = Icons.Rounded.Flag,
                            badgeTint = KoriPalette.ErrorRed,
                            title = "Soporte y reportes",
                            subtitle = "Informa fallos de la app o problemas de tu cuenta",
                            tag = "settings_support_report",
                            onClick = onOpenSupportReport,
                        )
                    }
                }
            }
        }
    }

    activeSheet?.let { sheetType ->
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = preset.glassSurfaceElevated,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (sheetType) {
                    SettingsSheetType.APPEARANCE -> {
                        Text(
                            text = "Apariencia y estilos",
                            style = MaterialTheme.typography.titleLarge,
                            color = KoriPalette.TextPrimary,
                        )
                        ThemePreset.entries.forEach { option ->
                            val selected = option.id == settings.themePresetId
                            SelectableSheetOption(
                                title = option.displayName,
                                subtitle = "Gradiente oscuro con acento cristalizado",
                                selected = selected,
                                onClick = { viewModel.setThemePreset(option.id) },
                            )
                        }
                    }

                    SettingsSheetType.LAYOUT -> {
                        Text(
                            text = "Diseño y cuadrícula",
                            style = MaterialTheme.typography.titleLarge,
                            color = KoriPalette.TextPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cuadrícula compacta",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KoriPalette.TextPrimary,
                                )
                                Text(
                                    text = "Muestra más pósteres por fila en Inicio",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KoriPalette.TextSecondary,
                                )
                            }
                            Switch(
                                checked = settings.compactGrid,
                                onCheckedChange = viewModel::setCompactGrid,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = preset.onPrimaryAccent,
                                    checkedTrackColor = preset.primaryAccent,
                                ),
                            )
                        }
                    }

                    SettingsSheetType.SCRAPER -> {
                        Text(
                            text = "Red y scraper animeav1",
                            style = MaterialTheme.typography.titleLarge,
                            color = KoriPalette.TextPrimary,
                        )
                        var urlDraft by remember(settings.baseUrl) { mutableStateOf(settings.baseUrl) }
                        OutlinedTextField(
                            value = urlDraft,
                            onValueChange = { urlDraft = it },
                            label = { Text("Dominio base") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = preset.primaryAccent,
                                unfocusedBorderColor = preset.glassBorder,
                                focusedTextColor = KoriPalette.TextPrimary,
                                unfocusedTextColor = KoriPalette.TextPrimary,
                            ),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { viewModel.setBaseUrl(urlDraft) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = preset.primaryAccent,
                                    contentColor = preset.onPrimaryAccent,
                                ),
                            ) {
                                Text("Guardar URL")
                            }
                            OutlinedButton(
                                onClick = viewModel::testScraperConnection,
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, preset.glassBorder),
                            ) {
                                if (diagnostic.isTesting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = preset.primaryAccent,
                                    )
                                } else {
                                    Text("Probar conexión", color = preset.primaryAccent)
                                }
                            }
                        }
                        diagnostic.message?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = preset.primaryAccent,
                            )
                        }
                        Text(
                            text = "Perfil User-Agent",
                            style = MaterialTheme.typography.titleSmall,
                            color = KoriPalette.TextPrimary,
                        )
                        UserAgentProfile.entries.forEach { profile ->
                            SelectableSheetOption(
                                title = profile.label,
                                subtitle = profile.userAgent,
                                selected = profile == settings.userAgentProfile,
                                onClick = { viewModel.setUserAgentProfile(profile) },
                            )
                        }
                    }

                    SettingsSheetType.PLAYER -> {
                        Text(
                            text = "Reproductor y fuentes",
                            style = MaterialTheme.typography.titleLarge,
                            color = KoriPalette.TextPrimary,
                        )
                        Text(
                            text = "Audio preferido",
                            style = MaterialTheme.typography.titleSmall,
                            color = KoriPalette.TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AudioTrackType.entries.forEach { audio ->
                                val active = settings.preferredAudio == audio
                                SelectableChip(
                                    label = audio.label,
                                    selected = active,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setPreferredAudio(audio) },
                                )
                            }
                        }
                        Text(
                            text = "Servidor prioritario",
                            style = MaterialTheme.typography.titleSmall,
                            color = KoriPalette.TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("HLS", "PDrain", "MP4Upload").forEach { srv ->
                                SelectableChip(
                                    label = srv,
                                    selected = settings.preferredServer == srv,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setPreferredServer(srv) },
                                )
                            }
                        }
                        Text(
                            text = "Salto rápido (adelantar/retroceder)",
                            style = MaterialTheme.typography.titleSmall,
                            color = KoriPalette.TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10, 15, 30).forEach { sec ->
                                SelectableChip(
                                    label = "${sec}s",
                                    selected = settings.seekSeconds == sec,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setSeekSeconds(sec) },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Reproducir siguiente episodio al terminar",
                                style = MaterialTheme.typography.bodyLarge,
                                color = KoriPalette.TextPrimary,
                            )
                            Switch(
                                checked = settings.autoPlayNext,
                                onCheckedChange = viewModel::setAutoPlayNext,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = preset.onPrimaryAccent,
                                    checkedTrackColor = preset.primaryAccent,
                                ),
                            )
                        }
                    }

                    SettingsSheetType.LIBRARY -> {
                        Text(
                            text = "Mi Lista y datos",
                            style = MaterialTheme.typography.titleLarge,
                            color = KoriPalette.TextPrimary,
                        )
                        OutlinedButton(
                            onClick = {
                                viewModel.clearHistory()
                                activeSheet = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, preset.glassBorder),
                        ) {
                            Text("Borrar historial de episodios", color = KoriPalette.TextPrimary)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.clearLibrary()
                                activeSheet = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, KoriPalette.ErrorRed.copy(alpha = 0.6f)),
                        ) {
                            Text("Vaciar Mi Lista guardada", color = KoriPalette.ErrorRed)
                        }
                    }

                    SettingsSheetType.CACHE -> {
                        Text(
                            text = "Sistema, salud y caché",
                            style = MaterialTheme.typography.titleLarge,
                            color = KoriPalette.TextPrimary,
                        )
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("runtime_metrics_card"),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Consumo en tiempo real",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = preset.primaryAccent,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "CPU del proceso",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KoriPalette.TextSecondary,
                                    )
                                    Text(
                                        text = "${String.format("%.1f", runtimeMetrics.cpuUsagePercent)}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KoriPalette.TextPrimary,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "RAM Heap JVM",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KoriPalette.TextSecondary,
                                    )
                                    Text(
                                        text = "${String.format("%.1f", runtimeMetrics.heapUsedMb)} / ${String.format("%.0f", runtimeMetrics.heapMaxMb)} MB",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KoriPalette.TextPrimary,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Heap Nativo • Hilos activos",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KoriPalette.TextSecondary,
                                    )
                                    Text(
                                        text = "${String.format("%.1f", runtimeMetrics.nativeHeapMb)} MB • ${runtimeMetrics.activeThreads} hilos",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = KoriPalette.TextPrimary,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Caché en disco: ${String.format("%.2f", cacheSizeMb)} MB entre respuestas HTML y pósteres.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KoriPalette.TextSecondary,
                        )
                        if (serverHealth.isNotEmpty()) {
                            Text(
                                text = "Salud de servidores monitorizados",
                                style = MaterialTheme.typography.titleSmall,
                                color = KoriPalette.TextPrimary,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val now = System.currentTimeMillis()
                                serverHealth.take(6).forEach { node ->
                                    val scorePct = (node.computeHealthScore(now) * 100).toInt()
                                    val inCooldown = node.cooldownUntil > now
                                    val statusLabel = when {
                                        inCooldown -> "En espera (${node.lastStatusCode})"
                                        node.avgLatencyMs > 0L -> "$scorePct% • ${node.avgLatencyMs}ms"
                                        else -> "$scorePct% • HTTP ${node.lastStatusCode}"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${node.serverName} (${node.host})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = KoriPalette.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (inCooldown) KoriPalette.ErrorRed else preset.primaryAccent,
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = viewModel::clearServerHealth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, preset.glassBorder),
                            ) {
                                Text("Reiniciar salud de servidores", color = KoriPalette.TextPrimary)
                            }
                        }
                        Button(
                            onClick = {
                                viewModel.clearCache()
                                activeSheet = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = preset.primaryAccent,
                                contentColor = preset.onPrimaryAccent,
                            ),
                        ) {
                            Text("Limpiar caché ahora", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    badgeTint: Color,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TintedIconBadge(
            icon = icon,
            tint = badgeTint,
            contentDescription = null,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = KoriPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = KoriPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = KoriPalette.TextMuted,
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 1.dp,
        color = KoriPalette.DividerSubtle,
    )
}

@Composable
private fun SelectableSheetOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val preset = LocalArcticTheme.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        containerColor = if (selected) preset.activePillBg else preset.glassSurface,
        borderColor = if (selected) preset.primaryAccent else preset.glassBorder,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = KoriPalette.TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Seleccionado",
                    tint = preset.primaryAccent,
                )
            }
        }
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val preset = LocalArcticTheme.current
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) preset.primaryAccent else preset.glassSurface,
        border = BorderStroke(1.dp, preset.glassBorder),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) preset.onPrimaryAccent else KoriPalette.TextPrimary,
                maxLines = 1,
            )
        }
    }
}
