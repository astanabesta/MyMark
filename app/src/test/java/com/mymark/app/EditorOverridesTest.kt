package com.mymark.app

import com.mymark.app.data.brand.PhotoMeta
import com.mymark.app.data.template.TemplateRegistry
import com.mymark.app.editor.EditorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EditorOverridesTest {

    @Test
    fun `device name override wins over EXIF, blank falls back`() {
        val meta = PhotoMeta(deviceName = "Canon EOS R5")
        assertEquals(
            "My Camera",
            EditorState(meta = meta, deviceNameText = "My Camera").effectiveMeta().deviceName
        )
        assertEquals(
            "Canon EOS R5",
            EditorState(meta = meta, deviceNameText = "").effectiveMeta().deviceName
        )
        assertEquals(
            "Canon EOS R5",
            EditorState(meta = meta).effectiveMeta().deviceName
        )
    }

    @Test
    fun `background override recolours canvas and adapts text`() {
        val base = EditorState()
        val template = TemplateRegistry.templates.first { it.panelRect != null }
        val state = base.copy(templateId = template.id)

        // No override: the template's own colours.
        assertEquals(template.bgArgb, state.template.bgArgb)
        assertEquals(template.fgArgb, state.template.fgArgb)

        // Dark background -> white text.
        val dark = state.copy(backgroundArgb = 0xFF000000)
        assertEquals(0xFF000000, dark.template.bgArgb)
        assertEquals(0xFFFFFFFF, dark.template.fgArgb)
        if (template.panelArgb != 0L) {
            assertEquals(0xFF000000, dark.template.panelArgb)
        }

        // Light background -> near-black text.
        val light = state.copy(backgroundArgb = 0xFFFFFFFF)
        assertEquals(0xFFFFFFFF, light.template.bgArgb)
        assertEquals(0xFF141414, light.template.fgArgb)
        assertNotEquals(dark.template.mutedArgb, light.template.mutedArgb)
    }
}
