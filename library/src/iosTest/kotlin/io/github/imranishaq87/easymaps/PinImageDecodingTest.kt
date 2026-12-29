package io.github.imranishaq87.easymaps

import androidx.compose.ui.unit.dp
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents

@OptIn(ExperimentalForeignApi::class)
class PinImageDecodingTest {
    /** A cyan square of 32 pixels. */
    private val png = Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAIAAAD8GO2jAAAAKElEQVR42u3NQQEAAAQEsKN/Z0rw2wqsMpNPnWcCgUAgEAgEAoHgygK0XAI+ncEECQAAAABJRU5ErkJggg==",
    )

    @Test
    fun bytesThatAreNoImageGiveNone() {
        assertNull(PinImage(brokenBytes).toUIImage())
        assertNull(PinImage(ByteArray(0)).toUIImage(), "no bytes at all")
        assertNull(PinImage(png.copyOf(8)).toUIImage(), "only the start of a PNG")
    }

    @Test
    fun anImageHasTheWidthAskedFor() {
        val image = assertNotNull(PinImage(png, width = 40.dp).toUIImage())
        assertEquals(40.0, image.size.useContents { width }, 0.01)
    }
}
