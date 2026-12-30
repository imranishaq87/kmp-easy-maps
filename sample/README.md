# Sample app

One screen for each feature of the library, with the line of code that does it. [How to run it](../README.md#sample-app).

| File | Content |
|---|---|
| [`Demos.kt`](shared/src/commonMain/kotlin/Demos.kt) | **Start here:** all feature screens, in shared code |
| [`App.kt`](shared/src/commonMain/kotlin/App.kt) | The menu |
| [`MainActivity.kt`](androidApp/src/main/kotlin/MainActivity.kt) | Android: the start, and the location permission |
| [`Main.kt`](shared/src/iosMain/kotlin/Main.kt) | iOS: the start without an Xcode project, and the location permission |
| [`TestScreen.kt`](shared/src/commonMain/kotlin/TestScreen.kt) | Used by the device tests |

This is a separate Gradle build. It takes the library from `build/repo` and not from Maven Central, so that it always shows the code in this repository. Publish the library to that folder first, and again after every change.

## Map data

The example route and the outline of the golf course in [`Places.kt`](shared/src/commonMain/kotlin/Places.kt) are © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), under the [Open Database License](https://opendatacommons.org/licenses/odbl/1-0/) (ODbL). The Apache License of this project does not cover them. If you use this data in your own app, credit OpenStreetMap there too, as the sample does below its map.
