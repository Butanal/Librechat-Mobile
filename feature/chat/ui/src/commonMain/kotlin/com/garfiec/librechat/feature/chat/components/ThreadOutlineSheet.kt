package com.garfiec.librechat.feature.chat.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garfiec.librechat.core.model.ContentType
import com.garfiec.librechat.core.ui.components.AdaptiveDivider
import com.garfiec.librechat.core.ui.components.AdaptiveModalBottomSheet
import com.garfiec.librechat.core.ui.components.LowProfileDragHandle
import com.garfiec.librechat.feature.chat.util.MessageNode

/** Compact navigation entry for one user prompt and its following assistant reply. */
@Immutable
data class ThreadOutlineEntry(
    val turnNumber: Int,
    val messageIndex: Int,
    val messageId: String,
    val preview: String,
    val hasCode: Boolean = false,
    val hasArtifact: Boolean = false,
    val hasImage: Boolean = false,
    val hasError: Boolean = false,
)

/**
 * Extracts a scannable list of user turns from [displayMessages], attaching lightweight
 * badges summarizing what the assistant produced right after each prompt.
 */
fun buildThreadOutline(displayMessages: List<MessageNode>): List<ThreadOutlineEntry> {
    if (displayMessages.isEmpty()) return emptyList()
    val entries = mutableListOf<ThreadOutlineEntry>()
    var turn = 0
    for (index in displayMessages.indices) {
        val message = displayMessages[index].message
        if (!message.isCreatedByUser) continue
        turn += 1
        var hasCode = false
        var hasArtifact = false
        var hasImage = message.files.orEmpty().any { it.type?.startsWith("image/") == true }
        var hasError = message.error == true

        var next = index + 1
        while (next < displayMessages.size && !displayMessages[next].message.isCreatedByUser) {
            val reply = displayMessages[next].message
            val replyText = reply.text
            if (replyText.contains("```")) hasCode = true
            if (replyText.contains(":::artifact")) hasArtifact = true
            if (reply.error == true) hasError = true
            if (reply.files.orEmpty().any { it.type?.startsWith("image/") == true }) hasImage = true
            for (part in reply.content.orEmpty()) {
                val partText = part.text.orEmpty()
                if (partText.contains("```")) hasCode = true
                if (partText.contains(":::artifact")) hasArtifact = true
                if (part.type == ContentType.IMAGE_FILE || part.type == ContentType.IMAGE_URL) hasImage = true
                if (part.type == ContentType.ERROR) hasError = true
            }
            next += 1
        }

        val preview = message.text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.take(OUTLINE_PREVIEW_MAX_CHARS)
            .orEmpty()
            .ifEmpty { if (hasImage) "Image attachment" else "Message $turn" }

        entries += ThreadOutlineEntry(
            turnNumber = turn,
            messageIndex = index,
            messageId = message.messageId,
            preview = preview,
            hasCode = hasCode,
            hasArtifact = hasArtifact,
            hasImage = hasImage,
            hasError = hasError,
        )
    }
    return entries
}

/** Bottom sheet listing every turn in the active thread for one-tap jump navigation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadOutlineSheet(
    displayMessages: List<MessageNode>,
    onSelectTurn: (ThreadOutlineEntry) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = remember(displayMessages) { buildThreadOutline(displayMessages) }
    AdaptiveModalBottomSheet(
        onDismissRequest = onDismiss,
        dragHandle = { LowProfileDragHandle() },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Thread outline",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${entries.size} turns",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AdaptiveDivider()
            if (entries.isEmpty()) {
                Text(
                    text = "No prompts in this thread yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(entries, key = { it.messageId }) { entry ->
                        ThreadOutlineRow(
                            entry = entry,
                            onClick = {
                                onSelectTurn(entry)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadOutlineRow(
    entry: ThreadOutlineEntry,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = entry.turnNumber.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Text(
            text = entry.preview,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (entry.hasCode) {
            Icon(
                imageVector = Icons.Outlined.Code,
                contentDescription = "Contains code",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        if (entry.hasArtifact) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = "Contains artifact",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
        if (entry.hasImage) {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = "Contains image",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        if (entry.hasError) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = "Contains error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private const val OUTLINE_PREVIEW_MAX_CHARS = 120
