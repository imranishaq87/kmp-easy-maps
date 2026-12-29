package io.github.imranishaq87.easymaps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MarkerAccessibilityTest {
    private val place = LatLng(31.5204, 74.3587)

    private fun label(title: String? = null, snippet: String? = null, description: String? = null) =
        EasyMarker("m", place, title, snippet, description).toSpec(hasClickListener = false).accessibilityLabel

    @Test
    fun titleAndSnippetAreReadByDefault() {
        assertEquals("Home", label(title = "Home"))
        assertEquals("Home, Lahore", label(title = "Home", snippet = "Lahore"))
    }

    @Test
    fun contentDescriptionReplacesTitleAndSnippet() =
        assertEquals("My home", label(title = "Home", snippet = "Lahore", description = "My home"))

    @Test
    fun snippetIsReadEvenWhereNoCalloutShowsIt() = assertEquals("Lahore", label(snippet = "Lahore"))

    @Test
    fun blankTextsCountAsMissing() {
        assertEquals("Home", label(title = "Home", snippet = " ", description = ""))
        assertNull(label(title = " "))
        assertNull(label())
    }

    @Test
    fun onlyMarkersThatReactAreButtons() {
        assertFalse(EasyMarker("m", place).toSpec(hasClickListener = false).isActionable)
        assertTrue(EasyMarker("m", place).toSpec(hasClickListener = true).isActionable)
        assertTrue(EasyMarker("m", place, title = "Home").toSpec(hasClickListener = false).isActionable)
    }

    @Test
    fun summaryNeedsADescription() {
        assertFailsWith<IllegalArgumentException> { MapAccessibility.Summary(" ") }
    }
}
