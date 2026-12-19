package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.EventCtaType
import com.example.domain.model.GlobalEventAnnouncement
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

@Composable
fun GlobalEventsBannerStrip(
    events: List<GlobalEventAnnouncement>,
    modifier: Modifier = Modifier,
    maxItems: Int = 2,
    isSignedIn: Boolean = true,
    isNewUser: Boolean = false,
    ignoreScheduleFilter: Boolean = false,
    onEventCtaClick: ((GlobalEventAnnouncement) -> Unit)? = null,
) {
    val visibleEvents = remember(events, isSignedIn, isNewUser, ignoreScheduleFilter, maxItems) {
        val filtered = if (ignoreScheduleFilter) {
            events
        } else {
            events.filter { it.isVisibleToUser(isSignedIn = isSignedIn, isNewUser = isNewUser) }
        }
        filtered
            .sortedWith(
                compareByDescending<GlobalEventAnnouncement> { it.priority }
                    .thenByDescending { it.pinned }
                    .thenByDescending { it.updatedAtMs },
            )
            .take(maxItems)
    }
    if (visibleEvents.isEmpty()) return
    val presetTheme = LocalArcticTheme.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        visibleEvents.forEach { evt ->
            val accent = parseHexColorOrFallback(evt.accentColorHex, presetTheme.primaryAccent)
            val showCta = evt.ctaType != EventCtaType.NONE && onEventCtaClick != null
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_event_banner_${evt.eventId}"),
                shape = RoundedCornerShape(18.dp),
                containerColor = presetTheme.glassSurfaceElevated.copy(alpha = 0.92f),
                borderColor = accent.copy(alpha = 0.55f),
                contentPadding = PaddingValues(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    text = evt.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        if (evt.bonusPointsHint > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = KoriPalette.BadgeAmber.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stars,
                                        contentDescription = null,
                                        tint = KoriPalette.BadgeAmber,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "+${evt.bonusPointsHint} pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = KoriPalette.BadgeAmber,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = evt.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KoriPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = evt.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriPalette.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (showCta) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onEventCtaClick?.invoke(evt) }
                                    .testTag("global_event_cta_${evt.eventId}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = evt.ctaType.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = evt.ctaType.label,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
