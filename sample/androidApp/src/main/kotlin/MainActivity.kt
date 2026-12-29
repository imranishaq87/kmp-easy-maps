package io.github.imranishaq87.easymaps.sample

import App
import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private var onLocation: ((Boolean) -> Unit)? = null

    private val askForLocation = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onLocation?.invoke(it.values.any { isGiven -> isGiven })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            App(
                requestLocation = { onResult ->
                    onLocation = onResult
                    askForLocation.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                    )
                },
                backHandler = { isEnabled, onBack -> BackHandler(isEnabled, onBack) },
            )
        }
    }
}
