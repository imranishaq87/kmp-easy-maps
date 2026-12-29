[← All guides](../README.md#documentation)

# User location

`isMyLocationEnabled = true` shows the user as a blue dot, with a button that moves the map there:

```kotlin
EasyMap(state, isMyLocationEnabled = hasPermission)
```

When the dot first appears, the map moves there and zooms in, once each time you switch this on. This cannot be turned off yet.

**Your app has to ask for the permission.** The library does not, and without the permission the map shows no dot and no error.

## Android

Declare the permissions in `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```

Ask for them in your activity, and switch the location on **after** the user has answered. This is how the [sample](../sample/androidApp/src/main/kotlin/MainActivity.kt) does it:

```kotlin
class MainActivity : ComponentActivity() {
    private var onLocation: ((Boolean) -> Unit)? = null

    private val askForLocation = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onLocation?.invoke(it.values.any { isGiven -> isGiven })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            App(requestLocation = { onResult ->
                onLocation = onResult
                askForLocation.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                )
            })
        }
    }
}
```

> If you set `isMyLocationEnabled` before the answer, nothing appears until the map is composed again.

## iOS

Add the reason to `Info.plist`. Without it iOS never asks:

```xml
<key>NSLocationWhenInUseUsageDescription</key>
<string>To show where you are on the map.</string>
```

Ask in `iosMain`. Here you may switch the location on at once, because the map waits for the answer:

```kotlin
private val locationManager = CLLocationManager()

fun MainViewController() = ComposeUIViewController {
    App(requestLocation = { onResult ->
        locationManager.requestWhenInUseAuthorization()
        onResult(true)
    })
}
```

If the user says no, no dot appears.

## Shared code

`App` gets the platform's way to ask as a parameter:

```kotlin
@Composable
fun App(requestLocation: (onResult: (Boolean) -> Unit) -> Unit) {
    val state = rememberEasyMapState(EasyCamera(LatLng(31.5204, 74.3587)))
    var isShown by remember { mutableStateOf(false) }

    Column {
        BasicText("Show my location", Modifier.clickable { requestLocation { isShown = it } }.padding(16.dp))
        EasyMap(state, Modifier.weight(1f), isMyLocationEnabled = isShown)
    }
}
```

## Not possible

The library shows the location, but does not give it to your app. To calculate with it, read it with the platform's own location service.
