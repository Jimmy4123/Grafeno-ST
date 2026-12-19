package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.KoriPalette

private val AuthBgTop = Color(0xFF040A19)
private val AuthBgMid = Color(0xFF030712)
private val AuthBgBottom = Color(0xFF02040B)
private val AuthCyan = Color(0xFF1ED6FF)
private val AuthBlue = Color(0xFF3A7BFF)
private val AuthViolet = Color(0xFF7B4DFF)
private val AuthCardSurface = Color(0xDF0A1326)
private val AuthCardBorder = Color(0xFF1B2B4B)
private val AuthSubtleText = Color(0xFF8E9DBB)
private val AuthMutedText = Color(0xFF7C92B8)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onSkipAuth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var expandedCardIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(AuthBgTop, AuthBgMid, AuthBgBottom),
                    ),
                )
                // Upper curved indigo horizon glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF132D68).copy(alpha = 0.52f),
                            Color(0xFF09183B).copy(alpha = 0.28f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.42f, -size.height * 0.08f),
                        radius = size.maxDimension * 0.68f,
                    ),
                    center = Offset(size.width * 0.42f, -size.height * 0.08f),
                    radius = size.maxDimension * 0.68f,
                )
                // Crisp luminous cyan sweeping arc across upper-left
                val primaryArcRadius = size.width * 0.92f
                val primaryArcCenter = Offset(size.width * 0.12f, -size.height * 0.14f)
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.16f to AuthCyan.copy(alpha = 0.85f),
                        0.32f to AuthBlue.copy(alpha = 0.42f),
                        0.48f to Color.Transparent,
                        1.0f to Color.Transparent,
                        center = primaryArcCenter,
                    ),
                    radius = primaryArcRadius,
                    center = primaryArcCenter,
                    style = Stroke(width = 2.4.dp.toPx()),
                )
                // Soft outer bloom on the primary arc
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.16f to AuthCyan.copy(alpha = 0.22f),
                        0.34f to AuthViolet.copy(alpha = 0.12f),
                        0.50f to Color.Transparent,
                        1.0f to Color.Transparent,
                        center = primaryArcCenter,
                    ),
                    radius = primaryArcRadius,
                    center = primaryArcCenter,
                    style = Stroke(width = 16.dp.toPx()),
                )
                // Subtle diagonal ambient ribbon below header
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF173D7A).copy(alpha = 0.35f),
                            Color(0xFF142D5C).copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                        start = Offset(0f, size.height * 0.44f),
                        end = Offset(size.width, size.height * 0.17f),
                    ),
                    start = Offset(0f, size.height * 0.44f),
                    end = Offset(size.width, size.height * 0.17f),
                    strokeWidth = 1.6.dp.toPx(),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                GrafenoLogoMark(modifier = Modifier.size(86.dp))

                Spacer(modifier = Modifier.height(22.dp))

                val brandPrimary = stringResource(R.string.auth_brand_primary)
                val brandAccent = stringResource(R.string.auth_brand_accent)
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                        ) {
                            append(brandPrimary)
                            append(" ")
                        }
                        withStyle(
                            SpanStyle(
                                brush = Brush.linearGradient(
                                    colors = listOf(AuthCyan, AuthBlue, AuthViolet),
                                ),
                                fontWeight = FontWeight.ExtraBold,
                            ),
                        ) {
                            append(brandAccent)
                        }
                    },
                    style = TextStyle(
                        fontSize = 36.sp,
                        letterSpacing = (-0.6).sp,
                        textAlign = TextAlign.Center,
                    ),
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                val titlePrefix = stringResource(R.string.auth_title_prefix)
                val titleHighlight = stringResource(R.string.auth_title_highlight)
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFEBF2FF), fontWeight = FontWeight.SemiBold)) {
                            append(titlePrefix)
                        }
                        withStyle(SpanStyle(color = Color(0xFF38BDF8), fontWeight = FontWeight.SemiBold)) {
                            append(titleHighlight)
                        }
                    },
                    style = TextStyle(
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                    ),
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                    ),
                    color = AuthSubtleText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 336.dp),
                )

                Spacer(modifier = Modifier.height(26.dp))

                AuthFeatureGlassCard(
                    icon = Icons.Rounded.LiveTv,
                    badgeBackground = Color(0xFF0E2654),
                    badgeBorder = Color(0xFF285DB4),
                    iconTint = Color(0xFF5FB8FF),
                    title = stringResource(R.string.auth_card_streaming_title),
                    subtitle = stringResource(R.string.auth_card_streaming_subtitle),
                    expandedDetail = stringResource(R.string.auth_card_streaming_detail),
                    expanded = expandedCardIndex == 0,
                    onClick = {
                        expandedCardIndex = if (expandedCardIndex == 0) null else 0
                    },
                    testTag = "auth_feature_streaming_card",
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuthFeatureGlassCard(
                    icon = Icons.Rounded.VerifiedUser,
                    badgeBackground = Color(0xFF221447),
                    badgeBorder = Color(0xFF5C35BD),
                    iconTint = Color(0xFFB37BFF),
                    title = stringResource(R.string.auth_card_privacy_title),
                    subtitle = stringResource(R.string.auth_card_privacy_subtitle),
                    expandedDetail = stringResource(R.string.auth_card_privacy_detail),
                    expanded = expandedCardIndex == 1,
                    onClick = {
                        expandedCardIndex = if (expandedCardIndex == 1) null else 1
                    },
                    testTag = "auth_feature_privacy_card",
                )

                Spacer(modifier = Modifier.height(22.dp))

                AnimatedVisibility(visible = errorMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = KoriPalette.ErrorRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, KoriPalette.ErrorRed.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = KoriPalette.ErrorRed,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }

                val buttonBusy = isCheckingAutoSignIn || isSigningIn
                GoogleGradientContinueButton(
                    busy = buttonBusy,
                    label = when {
                        isCheckingAutoSignIn -> stringResource(R.string.auth_checking_session)
                        isSigningIn -> stringResource(R.string.auth_signing_in)
                        else -> stringResource(R.string.auth_sign_in_google)
                    },
                    onClick = {
                        if (buttonBusy) return@GoogleGradientContinueButton
                        errorMessage = null
                        isSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isSigningIn = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isSigningIn = false
                                errorMessage = context.getString(R.string.auth_error_cancelled)
                            },
                        )
                    },
                    modifier = Modifier.testTag("google_sign_in_button"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                SkipAuthRow(
                    enabled = !isSigningIn,
                    label = stringResource(R.string.auth_skip_for_now),
                    onClick = onSkipAuth,
                    modifier = Modifier.testTag("skip_auth_button"),
                )
            }
        }
    }
}

@Composable
private fun GrafenoLogoMark(modifier: Modifier = Modifier) {
    val squircleShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = 18.dp,
                shape = squircleShape,
                ambientColor = AuthCyan.copy(alpha = 0.45f),
                spotColor = AuthBlue.copy(alpha = 0.5f),
            )
            .clip(squircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E1D3F),
                        Color(0xFF081024),
                        Color(0xFF060B18),
                    ),
                ),
            )
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AuthCyan.copy(alpha = 0.85f),
                        AuthBlue.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.14f),
                    ),
                ),
                shape = squircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.56f)) {
            val w = size.width
            val h = size.height
            val strokeWidth = w * 0.23f
            val inset = strokeWidth * 0.52f
            val arcSize = Size(w - inset * 2f, h - inset * 2f)

            val brandGradient = Brush.linearGradient(
                colors = listOf(AuthCyan, AuthBlue, AuthViolet),
                start = Offset(0f, 0f),
                end = Offset(w, h),
            )

            drawArc(
                brush = brandGradient,
                startAngle = 32f,
                sweepAngle = 285f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                ),
            )

            // Play-inspired crossbar wedge on the right side of the G
            val wedgePath = Path().apply {
                moveTo(w * 0.48f, h * 0.48f)
                lineTo(w * 0.90f, h * 0.48f)
                lineTo(w * 0.90f, h * 0.69f)
                lineTo(w * 0.63f, h * 0.69f)
                close()
            }
            drawPath(
                path = wedgePath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF42A5F5), AuthViolet),
                    start = Offset(w * 0.48f, h * 0.48f),
                    end = Offset(w * 0.90f, h * 0.72f),
                ),
            )
        }
    }
}

@Composable
private fun AuthFeatureGlassCard(
    icon: ImageVector,
    badgeBackground: Color,
    badgeBorder: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    expandedDetail: String,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        label = "feature_card_chevron",
    )
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = AuthCardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) badgeBorder.copy(alpha = 0.75f) else AuthCardBorder,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = badgeBackground,
                    border = BorderStroke(1.dp, badgeBorder.copy(alpha = 0.8f)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFFF3F7FF),
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.5.sp,
                        ),
                        color = AuthSubtleText,
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFF4F6790),
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = AuthCardBorder.copy(alpha = 0.8f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = expandedDetail,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                        ),
                        color = Color(0xFFB8C7E3),
                    )
                }
            }
        }
    }
}

@Composable
internal fun GoogleGradientContinueButton(
    busy: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF1CB4FF),
            Color(0xFF396BFF),
            Color(0xFF6B4BFF),
        ),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .shadow(
                elevation = 18.dp,
                shape = CircleShape,
                ambientColor = AuthBlue.copy(alpha = 0.55f),
                spotColor = AuthCyan.copy(alpha = 0.5f),
            )
            .clip(CircleShape)
            .background(
                brush = pillBrush,
                alpha = if (busy) 0.72f else 1f,
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.35f),
                    ),
                ),
                shape = CircleShape,
            )
            .clickable(enabled = !busy, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.2.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                GoogleRingMark(modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(Color.White.copy(alpha = 0.35f)),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun GoogleRingMark(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
            val w = size.width
            val h = size.height
            val stroke = w * 0.24f
            val inset = stroke * 0.5f

            drawArc(
                color = Color.White,
                startAngle = 20f,
                sweepAngle = 295f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Butt, join = StrokeJoin.Round),
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.52f, h * 0.52f),
                end = Offset(w * 0.94f, h * 0.52f),
                strokeWidth = stroke,
                cap = StrokeCap.Butt,
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.85f, h * 0.50f),
                end = Offset(w * 0.85f, h * 0.72f),
                strokeWidth = stroke,
                cap = StrokeCap.Butt,
            )
        }
    }
}

@Composable
private fun SkipAuthRow(
    enabled: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(1.dp)
                .background(Color(0xFF27395C)),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = AuthMutedText,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(1.dp)
                .background(Color(0xFF27395C)),
        )
    }
}
