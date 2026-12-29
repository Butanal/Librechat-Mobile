package com.garfiec.librechat.feature.chat.components

import com.garfiec.librechat.core.model.ContentType
import com.garfiec.librechat.core.model.Message
import com.garfiec.librechat.core.model.content.MessageContentPart
import com.garfiec.librechat.feature.chat.util.MessageNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThreadOutlineTest {

    private fun node(
        id: String,
        text: String,
        isUser: Boolean,
        error: Boolean = false,
        content: List<MessageContentPart>? = null,
    ): MessageNode = MessageNode(
        message = Message(
            messageId = id,
            conversationId = "c1",
            text = text,
            isCreatedByUser = isUser,
            error = error,
            content = content,
        ),
        children = emptyList(),
        siblingIndex = 0,
        siblingCount = 1,
    )

    @Test
    fun buildThreadOutlineCollectsTurnPreviewsAndAssistantBadges() {
        val messages = listOf(
            node("u1", "  First prompt\nSecond line", isUser = true),
            node("a1", "Here is code:\n```kotlin\nval x = 1\n```", isUser = false),
            node("u2", "Draw an SVG", isUser = true),
            node(
                "a2",
                ":::artifact{type=\"svg\"}\n<svg/>",
                isUser = false,
                content = listOf(MessageContentPart(type = ContentType.IMAGE_FILE)),
            ),
            node("u3", "Oops", isUser = true),
            node("a3", "boom", isUser = false, error = true),
        )

        val entries = buildThreadOutline(messages)

        assertEquals(3, entries.size)
        assertEquals(1, entries[0].turnNumber)
        assertEquals(0, entries[0].messageIndex)
        assertEquals("First prompt", entries[0].preview)
        assertTrue(entries[0].hasCode)
        assertFalse(entries[0].hasArtifact)
        assertFalse(entries[0].hasError)

        assertEquals(2, entries[1].turnNumber)
        assertEquals(2, entries[1].messageIndex)
        assertTrue(entries[1].hasArtifact)
        assertTrue(entries[1].hasImage)

        assertEquals(3, entries[2].turnNumber)
        assertEquals(4, entries[2].messageIndex)
        assertTrue(entries[2].hasError)
    }
}
