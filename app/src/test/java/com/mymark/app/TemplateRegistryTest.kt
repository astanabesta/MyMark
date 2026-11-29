package com.mymark.app

import com.mymark.app.data.template.TemplateRegistry
import com.mymark.app.editor.EditorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateRegistryTest {

    @Test fun `template ids are unique and rects are sane`() {
        val ids = TemplateRegistry.templates.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        TemplateRegistry.templates.forEach { t ->
            assertTrue(t.photoRect.left >= 0f && t.photoRect.right <= 1f)
            assertTrue(t.photoRect.top >= 0f && t.photoRect.bottom <= 1f)
            assertTrue(t.photoRect.width > 0f && t.photoRect.height > 0f)
        }
    }

    @Test fun `date display conversion`() {
        assertEquals("28.11.2026", EditorState.dateDisplayFrom("2026.11.28 15:48"))
        assertEquals("", EditorState.dateDisplayFrom("nonsense"))
    }

    @Test fun `catalogue covers the inspo families`() {
        // 38 templates audited 1:1 from the MyMark inspo gallery
        assertEquals(38, TemplateRegistry.templates.size)
    }
}
