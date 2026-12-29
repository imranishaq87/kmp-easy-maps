[← All guides](../README.md#documentation)

# Accessibility

A native map inside Compose Multiplatform is invisible to VoiceOver by default: Compose hides the native view unless told otherwise. This library exposes it, labels it, and lets you choose something else where that suits better.

## Choose how a map appears

| `accessibility =` | Assistive technology finds | Use it for |
|---|---|---|
| `MapAccessibility.Interactive(label)`, the default | The map, its markers and its controls | Maps that people use |
| `MapAccessibility.Summary(description)` | One image with your description | Small maps that only illustrate, such as the address of an order |
| `MapAccessibility.Hidden` | Nothing | Maps that repeat what is next to them |

It can change while the map is shown.

```kotlin
EasyMap(state, accessibility = MapAccessibility.Interactive(label = "Stores near you"))
EasyMap(state, accessibility = MapAccessibility.Summary("Map of our store at Main Street 5"))
EasyMap(state, accessibility = MapAccessibility.Hidden)
```

## Describe markers

A screen reader gets the title and the snippet, or `contentDescription` if you set it:

```kotlin
EasyMarker("home", position, title = "Home", snippet = "Lahore")         // "Home, Lahore"
EasyMarker("store", position, contentDescription = "Store, open")        // "Store, open", no callout
EasyMarker("store", position, title = "Store", contentDescription = "Store, open until 6 pm")
```

A marker without any of these is still a pin that nobody can identify. The library does not invent a text for it.

**Areas and circles** have no element of their own either: like lines, their `contentDescription` is added to the map's label, so this works only with `Interactive`.

**A group of markers** (`clustering`) is read as "2 places"; set `EasyClustering(label = ...)` to translate it. The members are found again after a tap on the group.

**An `icon` is not described** either: the title or `contentDescription` has to say what the image shows.

**A pin's `color` is not read out**, and not everyone can tell colours apart. If a colour means something, say it in the title or `contentDescription` too:

```kotlin
EasyMarker("store", position, contentDescription = "Store, closed", color = PinColor.Orange)
```

## Describe lines

Neither Google's nor Apple's map gives a drawn line an element for screen readers. So the `contentDescription` of each line is added to the label of the map, in the order of the list:

```kotlin
EasyPolyline("route", points, contentDescription = "Route to the store, 2 km")
// The map's label: "Places in Lahore. Route to the store, 2 km"
```

- It works only with `Interactive`. With `Summary`, say it in the description of the summary.
- A screen reader cannot focus the line or follow its course. If the course matters, give it as text outside the map.
- Without a label of your own, the descriptions of the lines are the whole label.
- **The colour and width of a line are not read out.** If they mean something, say it in the description.

## The user's location

`isMyLocationEnabled = true` shows a dot and a button that moves the camera to the user. The button is the platform's own: Google's is found as "My Location" (in the language of the device). Apple's is `MKUserTrackingButton`, found as "Tracking" on an iPhone set to English. When the dot first appears, the camera moves there and zooms in, once each time this is switched on; without the animation if the user has turned animations off. Screen readers are not told about that move. Whether a screen reader finds the dot itself was not checked on either platform.

## Recommendations

- **Offer the same places as a list.** Exploring a map by touch is slow, however good its labels are.
- `animateTo` and `fitTo` jump for users who have turned animations off (iOS: Reduce Motion, Android: Remove animations). There is nothing to do for it.
- The map has its own + and − buttons, as not everyone can pinch. `state.zoomIn()` and `state.zoomOut()` are for buttons of your own.
- Do not put an interactive map inside a clickable card. Put the click on the rest of the card, or use `Summary`.

## Platform differences

| | Android (Google Maps) | iOS (Apple Maps) |
|---|---|---|
| Label of the map | Content description of the map | Label of a group around the map's content |
| Marker | Element with your text, described through Google's SDK | Element with your text; a button when it has a callout or a click listener |
| Zoom buttons on the map | Google's, bottom right | The library's, bottom right, 44 points each. Apple translates their names |
| A line | Part of the map's label, no element | Part of the map's label, no element |
| Button to the user's location | Google's, top right | `MKUserTrackingButton`, top right |
| A pin's `color` | Google's pin in that hue | Apple's pin tinted with that hue at full saturation and brightness |
| Changing a marker's description | Creates the marker again, because the SDK reads it only once | Changes it in place |

## Known limitations

- **Android markers can be focused but not clicked by a screen reader's click action.** Google's SDK offers only focus on them. Android should then touch the middle of the marker instead, and such a touch works in our tests. Not tried with TalkBack itself.
- iOS: Apple's own places are exposed too, and the caption that MapKit draws under a pin is a separate element. A screen reader may therefore mention a marker twice.
- iOS: the map takes all touches. A drag that starts on it moves the map, not a list around it.
- iOS: a callout shows only title and snippet, which the marker's own label already contains. It has no elements of its own.
- Pins cannot be dragged with a screen reader, and a long press on the map is hard to aim. Offer another way to do the same, such as a button or a list.
- Labels are read as given. Translate them in your app.

## What is tested

Automated tests read the accessibility tree that screen readers use. **They are not a screen reader**: they do not show what is spoken, in which order, or how the gestures feel.

Results of 28 and 29 December 2026. Android with a real Google Maps key. Both with the versions of the project, Kotlin 2.4.21 and Compose 1.13.0, on 29 December; only the shared tests in the iOS simulator ran with the older Compose 1.10.3. On iOS, lines, areas, groups, the dark map and the hybrid map were looked at in screenshots:

| | iPhone, iOS 27.2 | Galaxy S10e, Android 12 |
|---|---|---|
| Shared tests: labels, marker updates, camera | Pass (in the simulator) | Pass (on the JVM) |
| Map found by its label | Pass | Pass |
| Markers found by title, snippet and description | Pass | Pass |
| Changed description is read | Pass | Pass |
| Areas and circles described (drawing checked on Android) | Pass | Pass |
| Close markers grouped, and opened by a tap | Pass | Pass, since the repair below |
| Long press, camera idle, dragging a pin | Pass | Pass, by touch |
| Dragging a pin with its own image | Pass, by touch | Pass, by touch |
| Button to the user's location after the permission, and the camera going there once | Pass | Pass |
| Dark and satellite map (looks at the screen) | Markers stay; the dark and hybrid maps were looked at by hand | Pass |
| Own pin image, also switched while shown, and clicked | Pass | Pass |
| A broken pin image is shown as a normal pin (looks at the screen) | Pass | Pass |
| Pin colours, also changed while shown (looks at the screen) | Pass | Pass |
| Lines: description in the map's label, also changed and removed | Pass | Pass |
| Lines drawn, changed, removed and added again (looks at the screen) | **Not checked** | Pass |
| Clicks on markers, also on a selected one | Pass, by touch | Pass, by touch; not tried on a selected one |
| `Summary` and `Hidden`, switched at run time | Pass | Pass, except once, see below |
| Compose button over the map | Pass | Pass |
| Clickable card keeps its title | Pass | Pass |
| Taps beside markers reach the latest handler | Pass | Pass |
| `zoomIn` | Pass | Pass |
| Buttons of a full-screen map clear of the system's bars | Pass | Pass |
| The zoom buttons on the map | Pass, by touch | Pass, pressed as TalkBack does |
| `animateTo` and `fitTo` | Pass | Pass; jumping when animations are off was not tried |

**Repaired on 28 December 2026:** when markers change while the camera moves, Google's SDK often leaves all of them out of the accessibility tree. A plain `MapView` without this library does it too. The library now makes the SDK look again half a second after the camera stops, so until then the markers can be missing. Before, about 65% of the attempts failed; after, 0 of 70 on a Galaxy S10e. TalkBack itself was not tried.

**Open:** perhaps the same fault: once, the markers did not return to the accessibility tree within 20 seconds after switching from `Summary` to `Interactive` on Android. It did not happen again in 90 further attempts, the last 32 of them with all of the features of 28 December in the sample, and the cause is not known.

### Android without a valid key

Checked on 28 December 2026 on a Galaxy S10e (Android 12), where 8 of the then 9 tests fail without a key, as they did on the emulator in CI. Google's SDK logs "Authorization failure", and the map stays blank: the pins are missing on the screen, not only in the accessibility tree.

A plain `MapView` in a plain activity, without Compose and without this library, behaves the same:

- its marker is neither drawn nor in the accessibility tree;
- `animateCamera` neither finishes nor is cancelled, which explains why Google's zoom button does nothing;
- `OnMapLoaded` and `OnCameraIdle` were not called.

So run the tests with a real key. A new key can take some minutes to work; until then Google answered `INVALID_ARGUMENT`. `moveCamera`, which `zoomIn` and `zoomOut` use, does work. `state.status` is `Ready` all the same, because it only detects a missing key, not a rejected one.

**Not done by anyone yet:** VoiceOver, TalkBack, Accessibility Inspector, and Xcode 27.

### Checks by hand

Open the sample with `sample/run-ios.sh`, or install `sample/androidApp`, and choose "Test screen" in its menu. Then:

1. Accessibility Inspector (in Xcode: Open Developer Tool): point it at the simulator, and step through the map. Expect "Places in Lahore", "Home, Lahore" and "Store, open".
2. VoiceOver or TalkBack on a device: swipe through each screen of the sample, and double-tap a marker. `last=` in the status line must change.
3. Press SUMMARY and HIDDEN, and swipe again. The markers must be gone.
4. OVERLAY: "OVER THE MAP" must be reachable. CARD: note what is spoken for the card.
