package io.github.imranishaq87.easymaps

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.android.gms.maps.MapView

@Composable
internal actual fun NativeMap(
    isAccessible: Boolean,
    listener: MapEngineListener,
    onStatus: (EasyMapStatus) -> Unit,
    onEngine: (MapEngine) -> Unit,
) {
    val context = LocalContext.current
    val problem = remember(context) { context.findProblem() }
    if (problem != null) {
        SideEffect { onStatus(problem) }
        return
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember(context) { MapView(context) }
    AndroidView(
        factory = { mapView },
        update = {
            it.importantForAccessibility = if (isAccessible) {
                View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            } else {
                View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
        },
    )
    DisposableEffect(lifecycle, mapView) {
        val driver = MapViewLifecycle(mapView)
        lifecycle.addObserver(driver)
        onDispose {
            lifecycle.removeObserver(driver)
            driver.destroy()
        }
    }
    DisposableEffect(mapView) {
        var isDisposed = false
        mapView.getMapAsync { map ->
            mapView.whenItHasASize {
                if (!isDisposed) {
                    onStatus(EasyMapStatus.Ready)
                    onEngine(GoogleMapEngine(map, mapView, listener))
                }
            }
        }
        onDispose { isDisposed = true }
    }
}

/** Fitting places needs the size. Usually it is known by the time the map is ready. */
private fun View.whenItHasASize(action: () -> Unit) {
    if (width > 0 && height > 0) return action()
    addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
        override fun onLayoutChange(
            view: View, left: Int, top: Int, right: Int, bottom: Int,
            oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int,
        ) {
            if (right <= left || bottom <= top) return
            removeOnLayoutChangeListener(this)
            // Not during the layout, because this changes the composition.
            post(action)
        }
    })
}

/** Without a key the SDK throws, and without Play services it never delivers a map. */
private fun Context.findProblem(): EasyMapStatus? {
    val metaData = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA).metaData
    val hasKey = API_KEY_NAMES.any { !metaData?.getString(it).isNullOrBlank() }
    if (!hasKey) return EasyMapStatus.MissingApiKey
    // Not for an outdated version: then the map itself offers the update.
    return when (GoogleApiAvailabilityLight.getInstance().isGooglePlayServicesAvailable(this)) {
        ConnectionResult.SERVICE_MISSING, ConnectionResult.SERVICE_DISABLED, ConnectionResult.SERVICE_INVALID ->
            EasyMapStatus.PlayServicesUnavailable

        else -> null
    }
}

private val API_KEY_NAMES = listOf("com.google.android.geo.API_KEY", "com.google.android.maps.v2.API_KEY")

/** Forwards the lifecycle, and winds the view down when it leaves the composition early. */
private class MapViewLifecycle(private val mapView: MapView) : LifecycleEventObserver {
    private var state = Lifecycle.State.INITIALIZED

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        send(event)
        state = event.targetState
    }

    fun destroy() {
        if (state == Lifecycle.State.RESUMED) send(Lifecycle.Event.ON_PAUSE)
        if (state >= Lifecycle.State.STARTED) send(Lifecycle.Event.ON_STOP)
        if (state >= Lifecycle.State.CREATED) send(Lifecycle.Event.ON_DESTROY)
        state = Lifecycle.State.DESTROYED
    }

    private fun send(event: Lifecycle.Event) = when (event) {
        // No saved state: EasyMapState keeps the camera.
        Lifecycle.Event.ON_CREATE -> mapView.onCreate(Bundle())
        Lifecycle.Event.ON_START -> mapView.onStart()
        Lifecycle.Event.ON_RESUME -> mapView.onResume()
        Lifecycle.Event.ON_PAUSE -> mapView.onPause()
        Lifecycle.Event.ON_STOP -> mapView.onStop()
        Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
        Lifecycle.Event.ON_ANY -> Unit
    }
}
