package com.example.ui.screens.player.comments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

private data class EmojiCategory(
    val id: String,
    val label: String,
    val emojis: List<String>,
)

private val COMMENT_EMOJI_CATEGORIES = listOf(
    EmojiCategory(
        id = "reactions",
        label = "Reacciones",
        emojis = listOf(
            "🔥", "❤️", "😂", "👏", "😮", "😢", "😍", "🤯",
            "👍", "👎", "🙌", "😭", "💀", "✨", "⚡", "💯",
            "🤩", "😎", "🥺", "😤", "🤝", "🫶", "🫡", "🍿",
        ),
    ),
    EmojiCategory(
        id = "emotions",
        label = "Emociones",
        emojis = listOf(
            "😄", "😊", "😌", "🤔", "🤨", "😳", "😱", "😰",
            "😡", "🥲", "😅", "🤣", "🫠", "😬", "😴", "🤧",
            "😇", "😈", "🤡", "🥶", "🥵", "😵", "😶", "🤐",
        ),
    ),
    EmojiCategory(
        id = "anime",
        label = "Momentos",
        emojis = listOf(
            "⚔️", "🛡️", "🗡️", "🌀", "💥", "🌙", "⭐", "🌟",
            "🌸", "🍃", "❄️", "🩸", "👁️", "🎭", "👑", "🏆",
            "🎯", "🎬", "🎧", "🎵", "📚", "💬", "👀", "🚀",
        ),
    ),
)

@Composable
fun CommentEmojiPanel(
    onSelectEmoji: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    var selectedCategoryId by remember { mutableStateOf(COMMENT_EMOJI_CATEGORIES.first().id) }
    val activeCategory = remember(selectedCategoryId) {
        COMMENT_EMOJI_CATEGORIES.firstOrNull { it.id == selectedCategoryId }
            ?: COMMENT_EMOJI_CATEGORIES.first()
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = presetTheme.glassSurfaceElevated.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, presetTheme.glassBorder),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("comment_emoji_panel"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(end = 6.dp),
                ) {
                    items(COMMENT_EMOJI_CATEGORIES, key = { it.id }) { category ->
                        val isSelected = category.id == activeCategory.id
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) presetTheme.activePillBg else Color.Transparent,
                                )
                                .clickable { selectedCategoryId = category.id }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("comment_emoji_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar panel de emojis",
                        tint = KoriPalette.TextSecondary,
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 48.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                items(activeCategory.emojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectEmoji(emoji) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 22.sp,
                        )
                    }
                }
            }
        }
    }
}
