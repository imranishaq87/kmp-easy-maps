[← All guides](../README.md#documentation)

# Platform differences and limitations

The API is the same on both platforms. The maps are not: they are Google's and Apple's own.

## What differs

| | Android (Google Maps) | iOS (Apple Maps) |
|---|---|---|
| Key | Required | Not needed |
| Look of the map, places and names | Google's | Apple's |
| Marker | Google's pin | Apple's round marker, with the title below it |
| Tapped marker with a title | A bubble above it | The marker grows and shows the second line |
| Group of markers | Blue circle | Apple's marker with the number |
| Zoom level | As you pass it | Converted, so the visible area is about the same |
| + and − buttons | Google's | The library's, in the same corner |
| Location button | Google's, top right | Apple's, top right |
| Compass, on a turned map | Google's, top left | Apple's, top right, below the location button |
| Location switched on before the user has answered | Nothing appears until the map is composed again | Appears after the answer |
| Vertical drag on a map in a scrolling page | Moves the page | Moves the map |

What differs for screen readers is in [Accessibility](accessibility.md#platform-differences).

## Known limitations

**Not available in the API**

- Access to the native `GoogleMap` or `MKMapView`
- Rotation and tilt, limits for the zoom, and the visible area
- Padding for your own content over the map, such as a bottom sheet. Only the bars of the system are taken into account. The logo of the map has to stay visible, so place such content beside the map
- Hiding the zoom buttons
- Taps on lines, areas and circles, and holes in areas
- A composable as a marker, or your own look for a group
- Turning off the zoom to the user when the location appears

**Not part of the library**

- Directions, place search and addresses. These are separate web services. You can pass the points of a route to `polylines`
- Other maps, such as OpenStreetMap
- Desktop and web

**A map under the bars of the system**

A map may fill the whole screen. Its buttons and logo stay clear of the status bar, the navigation bar and the notch, and the middle of the camera is the middle of what is left. A map that ends before the bars is not changed. Your own bars and buttons over the map are not known to it.

**Things to watch**

- A bad image in a `PinImage` is shown as a normal pin, with only a line in the log
- A rejected Google key looks like a blank map with the status `Ready`
- Adding thousands of markers or hundreds of lines at once can make the app stutter
- On devices without Google Play services there is no map on Android

**How well it is tested**

On one Android phone and one iPhone. The details are in [What is tested](accessibility.md#what-is-tested).
