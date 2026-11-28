package com.mymark.app

import com.mymark.app.data.template.TemplateRegistry
import com.mymark.app.data.template.adaptiveGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveGeometryTest {

    /** Physical aspect (w/h) of a fraction rect on a canvas of [canvasAspect]. */
    private fun physicalAspect(
        rectW: Float, rectH: Float, canvasAspect: Float
    ): Float = rectW / rectH * canvasAspect

    @Test fun `photo area always takes the photo aspect - nothing is cropped`() {
        // Portrait, landscape and square photos across every template:
        // the solved photo area must have exactly the photo's aspect, so
        // drawing the photo into it with a centre-crop crops zero pixels.
        for (photoAspect in listOf(0.75f, 1.0f, 1.5f, 0.56f, 1.91f)) {
            for (t in TemplateRegistry.templates) {
                val g = t.adaptiveGeometry(photoAspect)
                val actual = physicalAspect(g.photoRect.width, g.photoRect.height, g.canvasAspect)
                assertEquals(
                    "${t.id} at photo aspect $photoAspect",
                    photoAspect, actual, 0.02f
                )
            }
        }
    }

    @Test fun `solved rects stay inside the canvas`() {
        for (t in TemplateRegistry.templates) {
            val g = t.adaptiveGeometry(0.75f)
            assertTrue(t.id, g.photoRect.left >= 0f && g.photoRect.right <= 1.001f)
            assertTrue(t.id, g.photoRect.top >= 0f && g.photoRect.bottom <= 1.001f)
            g.panelRect?.let { p ->
                assertTrue(t.id, p.left >= 0f && p.right <= 1.001f)
                assertTrue(t.id, p.top >= -0.001f && p.bottom <= 1.001f)
            }
            assertTrue(t.id, g.canvasAspect in 0.2f..4f)
        }
    }

    @Test fun `landscape photo makes a wider canvas than portrait photo`() {
        val classic = TemplateRegistry.byId("classic_script_editor")
        val portrait = classic.adaptiveGeometry(0.75f)
        val landscape = classic.adaptiveGeometry(1.5f)
        assertTrue(landscape.canvasAspect > portrait.canvasAspect)
    }
}
