package io.github.imranishaq87.easymaps

import androidx.compose.runtime.Immutable

/** A place on Earth in degrees. */
@Immutable
public data class LatLng(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90, was $latitude" }
        require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180, was $longitude" }
    }
}
