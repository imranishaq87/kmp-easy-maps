[← All guides](../README.md#documentation)

# Roadmap

What the library can do today is in the [README](../README.md#features) and the [API reference](api.md). This page is only about what is still missing.

## Before a first release

- [x] Run the iOS tests with the versions of the project: all 23 passed on an iPhone on 29 December 2026.
- [ ] Run the iOS unit tests with these versions, and try an iOS app with Kotlin 2.5. Both need a Mac with Apple silicon.
- [ ] Try TalkBack and VoiceOver by hand, see [the steps](accessibility.md#checks-by-hand).
- [ ] Find out why the markers once did not return after `Summary`, see [what is tested](accessibility.md#what-is-tested).
- [x] Choose a licence: Apache 2.0.
- [ ] Publish to Maven Central.

## Known gaps, not decided

None of these is promised or started. If you need one, say so in an [issue](https://github.com/imranishaq87/kmp-easy-maps/issues).

- Padding for content over the map, and switches for the buttons on it
- Rotation and tilt of the camera, and the visible area
- Taps on lines, areas and circles
- Access to the native map
- An option to turn off the zoom to the user's location
- Android: showing the location when the user answers the permission question later

## Not planned

- **Directions, place search and addresses.** They are separate web services and not part of the map. An app can fetch a route elsewhere and pass its points to `polylines`.
- **Telling the app that Google rejected the key.** No public way for the Android SDK to report it was found. It writes "Authorization failure" to the log only.
