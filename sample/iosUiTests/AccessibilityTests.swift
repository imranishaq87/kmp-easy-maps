import CoreLocation
import UIKit
import XCTest

/// Reads the accessibility tree of the sample. This is not VoiceOver itself, see docs/accessibility.md.
final class AccessibilityTests: XCTestCase {
    let app = XCUIApplication(bundleIdentifier: "io.github.imranishaq87.easymaps.sample")

    override func setUp() {
        continueAfterFailure = false
        app.launch()
        waitFor("Test screen", 60).tap() // in the menu of the demo
        waitFor("Ready screen=MAP", 60)
    }

    func element(_ text: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }

    /// The pin itself. MapKit also lists the title it draws below a pin, with a label of its own.
    func pin(_ label: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
    }

    @discardableResult
    func waitFor(_ text: String, _ seconds: TimeInterval = 20) -> XCUIElement {
        let found = element(text)
        if !found.waitForExistence(timeout: seconds) {
            print(app.debugDescription)
            XCTFail("Did not find \(text)")
        }
        return found
    }

    func waitUntilGone(_ text: String) {
        let gone = expectation(for: NSPredicate(format: "exists == false"), evaluatedWith: element(text))
        if XCTWaiter().wait(for: [gone], timeout: 10) != .completed {
            print(app.debugDescription)
            XCTFail("\(text) is still there")
        }
    }

    func testMapAndMarkersCanBeFound() {
        waitFor("Places in Lahore")
        waitFor("Home, Lahore")
        waitFor("Store, open")
        XCTAssertTrue(app.maps.firstMatch.exists)
        print(app.debugDescription)
    }

    func testTheRouteIsReadAsPartOfTheMapsLabel() {
        waitFor("Places in Lahore. Route to the store")
        element("[NEXT ROUTE]").tap()
        waitFor("Places in Lahore. New route to the store")
        element("[NEXT ROUTE]").tap()
        waitUntilGone("route to the store")
        waitFor("Places in Lahore")
    }

    func testMarkersAreButtons() {
        waitFor("Home, Lahore")
        XCTAssertTrue(app.buttons["Home, Lahore"].exists)
        XCTAssertTrue(app.buttons["Store, open"].exists)
    }

    /// The tree says nothing about colours, so this looks at the pins.
    func testMarkersHaveTheirColors() {
        waitForColor("Home, Lahore", hue: 0) // Apple's own pin
        waitForColor("Store, open", hue: 120)
        element("[RECOLOUR HOME]").tap() // changes the marker in place
        waitForColor("Home, Lahore", hue: 270)
        element("[RECOLOUR HOME]").tap()
        waitForColor("Home, Lahore", hue: 0)
        element("[TOGGLE STORE]").tap()
        waitForColor("Store, closed", hue: 30)
    }

    /// That the map stays usable. The look itself was not checked automatically on iOS.
    func testLongPressAndCameraIdle() {
        waitFor("idle=true")
        app.coordinate(withNormalizedOffset: .init(dx: 0.2, dy: 0.8)).press(forDuration: 1.2)
        waitFor("event=long press")
        XCTAssertTrue(element("taps=0").exists)
    }

    func testMarkerCanBeDragged() {
        waitFor("Home, Lahore")
        let start = pin("Home, Lahore").coordinate(withNormalizedOffset: .init(dx: 0.5, dy: 0.5))
        start.press(forDuration: 1.0, thenDragTo: start.withOffset(CGVector(dx: 80, dy: 50)))
        waitFor("event=dragged home")
        XCTAssertTrue(element("last=none").exists, "Dropping a marker counted as a click")
    }

    func testCloseMarkersAreGroupedAndOpenedByATap() {
        element("[CLUSTER]").tap()
        element("[ZOOM OUT]").tap()
        waitFor("zoom=13.0")
        element("[ZOOM OUT]").tap()
        waitFor("2 places")
        waitUntilGone("Home, Lahore")
        pin("2 places").tap()
        waitFor("Home, Lahore")
        waitFor("Store, open")
    }

    /// The drawing itself is not checked on iOS.
    func testAreasAndCirclesAreDescribed() {
        element("[SHAPES]").tap()
        waitFor("Delivery area. Delivery radius")
        element("[SHAPES]").tap()
        waitUntilGone("Delivery area")
    }

    func testDarkAndSatelliteKeepTheMarkers() {
        waitFor("Home, Lahore")
        element("[DARK]").tap()
        element("[SATELLITE]").tap()
        waitFor("Home, Lahore")
        let picture = XCTAttachment(screenshot: app.screenshot())
        picture.lifetime = .keepAlways
        add(picture)
    }

    func testMarkerCanHaveAnImage() {
        waitFor("Home, Lahore")
        element("[PIN IMAGE]").tap()
        waitForColor("Home, Lahore", hue: 180)
        pin("Home, Lahore").tap()
        waitFor("last=home ")
        element("[PIN IMAGE]").tap()
        waitForColor("Home, Lahore", hue: 0)
    }

    /// Waits until a part of the pin has this hue, given in degrees.
    func waitForColor(_ label: String, hue: CGFloat, file: StaticString = #filePath, line: UInt = #line) {
        waitFor(label)
        var share = 0.0
        for _ in 1...20 {
            share = shareOfHue(pin(label).screenshot().image, hue)
            if share > 0.15 { return }
            sleep(1)
        }
        XCTFail("\(label) does not have the hue \(hue), only \(Int(share * 100))% of it", file: file, line: line)
    }

    func shareOfHue(_ image: UIImage, _ hue: CGFloat) -> Double {
        guard let source = image.cgImage else { return 0 }
        let width = source.width, height = source.height
        var bytes = [UInt8](repeating: 0, count: width * height * 4)
        bytes.withUnsafeMutableBytes { buffer in
            let context = CGContext(
                data: buffer.baseAddress, width: width, height: height, bitsPerComponent: 8, bytesPerRow: width * 4,
                space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)
            context?.draw(source, in: CGRect(x: 0, y: 0, width: width, height: height))
        }
        var matches = 0
        for i in stride(from: 0, to: bytes.count, by: 4) {
            let color = UIColor(
                red: CGFloat(bytes[i]) / 255, green: CGFloat(bytes[i + 1]) / 255, blue: CGFloat(bytes[i + 2]) / 255, alpha: 1)
            var h: CGFloat = 0, s: CGFloat = 0, v: CGFloat = 0
            color.getHue(&h, saturation: &s, brightness: &v, alpha: nil)
            let distance = abs(h * 360 - hue)
            if min(distance, 360 - distance) < 14 && s > 0.5 && v > 0.4 { matches += 1 }
        }
        return Double(matches) / Double(width * height)
    }

    func testNewDescriptionIsRead() {
        waitFor("Store, open")
        element("[TOGGLE STORE]").tap()
        waitFor("Store, closed")
        waitUntilGone("Store, open")
    }

    func testMarkerClicks() {
        waitFor("Home, Lahore")
        pin("Store, open").tap()
        waitFor("last=store ")
        sleep(1)
        pin("Store, open").tap() // without a callout
        waitFor("last=store+")
        sleep(1)
        pin("Home, Lahore").tap()
        waitFor("last=home ")
        sleep(1)
        print(app.debugDescription) // with the callout
        pin("Home, Lahore").tap() // the callout is open
        waitFor("last=home+")
        XCTAssertTrue(element("taps=0").exists, "A tap on a marker counted as a tap on the map")
    }

    func testSummaryIsOneElement() {
        waitFor("Home, Lahore")
        element("[SUMMARY]").tap()
        waitFor("Map of our store in Lahore")
        waitUntilGone("Home, Lahore")
        XCTAssertFalse(app.maps.firstMatch.exists)
        element("[MAP]").tap()
        waitFor("Home, Lahore")
    }

    func testHiddenMapIsNotFound() {
        waitFor("Home, Lahore")
        element("[HIDDEN]").tap()
        waitFor("screen=HIDDEN")
        waitUntilGone("Home, Lahore")
        XCTAssertFalse(app.maps.firstMatch.exists)
        XCTAssertFalse(element("Places in Lahore").exists)
    }

    func testContentOverTheMapStaysReachable() {
        element("[OVERLAY]").tap()
        waitFor("Home, Lahore")
        element("[OVER THE MAP]").tap()
        waitFor("pressed=1")
    }

    func testClickableCardKeepsItsTitle() {
        element("[CARD]").tap()
        waitFor("Home, Lahore")
        XCTAssertTrue(app.buttons["Card title"].exists)
        app.staticTexts["Card title"].tap()
        waitFor("pressed=1")
        print(app.debugDescription)
    }

    func testTheCameraFliesAwayAndFitsTheMarkersAgain() {
        waitFor("Home, Lahore")
        element("[FLY]").tap()
        waitFor("zoom=10.0")
        waitUntilGone("Home, Lahore")
        element("[FIT]").tap()
        waitFor("Home, Lahore")
        waitFor("Store, open")
    }

    func testZoomAndMapTaps() {
        element("[ZOOM IN]").tap()
        waitFor("zoom=15.0")
        element("[ZOOM OUT]").tap()
        waitFor("zoom=14.0")
        for i in 1...3 {
            app.coordinate(withNormalizedOffset: .init(dx: 0.2, dy: 0.8)).tap()
            waitFor("taps=\(i) ")
            sleep(1) // apart, so that they are not double taps
        }
        XCTAssertTrue(element("last=none").exists)
    }

    /// The library's own buttons on the map. A press is no tap on the map.
    func testZoomButtonsOnTheMap() {
        waitFor("Home, Lahore")
        waitFor("zoom=14.0")
        // Apple translates the names, so this needs a device in English.
        let zoomIn = app.buttons.matching(NSPredicate(format: "label ==[c] 'zoom in'")).firstMatch
        let zoomOut = app.buttons.matching(NSPredicate(format: "label ==[c] 'zoom out'")).firstMatch
        zoomIn.tap()
        waitFor("zoom=15.0")
        zoomOut.tap()
        waitFor("zoom=14.0")
        sleep(1)
        XCTAssertTrue(element("taps=0").exists)
    }

    /// The app switches the location on before the user has answered.
    func testTheLocationButtonComesWithThePermission() {
        app.terminate()
        app.resetAuthorizationStatus(for: .location)
        app.launch()
        waitFor("My location", 60).tap()
        let choice = waitFor("Show my location")
        waitFor("Legal") // the map is there
        let before = app.buttons.count
        choice.tap()
        let allow = XCUIApplication(bundleIdentifier: "com.apple.springboard").buttons["Allow While Using App"]
        if allow.waitForExistence(timeout: 10) { allow.tap() }
        // Its label is Apple's own, in the language of the device.
        let shown = expectation(for: NSPredicate { _, _ in self.app.buttons.count == before + 1 }, evaluatedWith: nil)
        if XCTWaiter().wait(for: [shown], timeout: 20) != .completed {
            print(app.debugDescription)
            XCTFail("There is no location button")
        }

        // The camera goes to the user, once. The test screen shows its zoom, which starts at 14.
        #if targetEnvironment(simulator)
        XCUIDevice.shared.location = XCUILocation(location: CLLocation(latitude: 31.55, longitude: 74.35))
        #endif
        app.terminate()
        app.launch()
        waitFor("Test screen", 60).tap()
        waitFor("zoom=14.0", 60)
        element("[MY LOCATION]").tap()
        waitFor("zoom=15.0", 30)
        element("[ZOOM OUT]").tap()
        waitFor("zoom=14.0")
        sleep(3)
        XCTAssertTrue(element("zoom=14.0").exists, "The camera went back to the user")
    }
}
