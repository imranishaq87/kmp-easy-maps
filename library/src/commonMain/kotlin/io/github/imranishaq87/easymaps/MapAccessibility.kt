package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Immutable

/** How a map appears to screen readers and other assistive technology, such as VoiceOver and TalkBack. */
@Immutable
public sealed interface MapAccessibility {
    /**
     * The default: the map and its markers can be explored one by one, through the accessibility
     * support of the native map.
     *
     * @property label What the map shows, such as "Stores near you". By default the platform decides
     * what to say for the map.
     */
    public data class Interactive(val label: String? = null) : MapAccessibility

    /**
     * The map is read as one image with a [description], and its markers cannot be reached. For small
     * maps that only illustrate, such as an address in an order.
     */
    public data class Summary(val description: String) : MapAccessibility {
        init {
            require(description.isNotBlank()) { "A summary needs a description. Use Hidden to leave the map out" }
        }
    }

    /**
     * The map is left out. Only for maps that add nothing to the content around them, for example when
     * a list on the same screen offers the same places.
     */
    public data object Hidden : MapAccessibility
}
