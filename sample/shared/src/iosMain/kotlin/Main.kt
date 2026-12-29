@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.memScoped
import platform.CoreLocation.CLLocationManager
import platform.Foundation.NSStringFromClass
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDelegateProtocol
import platform.UIKit.UIApplicationDelegateProtocolMeta
import platform.UIKit.UIApplicationMain
import platform.UIKit.UIResponder
import platform.UIKit.UIResponderMeta
import platform.UIKit.UIScene
import platform.UIKit.UISceneConfiguration
import platform.UIKit.UISceneConnectionOptions
import platform.UIKit.UISceneSession
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.UIWindowSceneDelegateProtocol
import platform.UIKit.UIWindowSceneDelegateProtocolMeta

private val locationManager = CLLocationManager()

// An app without an Xcode project, see run-ios.sh. The scene life cycle is needed with the iOS 27 SDK.
class AppDelegate @OverrideInit constructor() : UIResponder(), UIApplicationDelegateProtocol {
    companion object : UIResponderMeta(), UIApplicationDelegateProtocolMeta

    override fun application(
        application: UIApplication,
        configurationForConnectingSceneSession: UISceneSession,
        options: UISceneConnectionOptions,
    ) = UISceneConfiguration(name = null, sessionRole = configurationForConnectingSceneSession.role).apply {
        setDelegateClass(SceneDelegate)
    }
}

class SceneDelegate @OverrideInit constructor() : UIResponder(), UIWindowSceneDelegateProtocol {
    companion object : UIResponderMeta(), UIWindowSceneDelegateProtocolMeta

    private var _window: UIWindow? = null

    override fun window() = _window

    override fun setWindow(window: UIWindow?) {
        _window = window
    }

    override fun scene(scene: UIScene, willConnectToSession: UISceneSession, options: UISceneConnectionOptions) {
        _window = UIWindow(windowScene = scene as UIWindowScene).apply {
            rootViewController = ComposeUIViewController {
                App(requestLocation = { onResult ->
                    // The answer comes later. The map waits for it and then shows the dot.
                    locationManager.requestWhenInUseAuthorization()
                    onResult(true)
                })
            }
            makeKeyAndVisible()
        }
    }
}

fun main() {
    memScoped { autoreleasepool { UIApplicationMain(0, null, null, NSStringFromClass(AppDelegate)) } }
}
