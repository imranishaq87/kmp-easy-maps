#!/bin/bash
# Usage: ./run-ios.sh        build the sample and open it in the simulator
#        ./run-ios.sh test   the same, then run the accessibility tests (needs xcodegen)
# Needs Apple silicon, Xcode 26.4 or later and JDK 21. Uses the booted iPhone, or else the first one.
set -euo pipefail
cd "$(dirname "$0")"
ID=io.github.imranishaq87.easymaps.sample
APP="$PWD/build/EasyMaps.app"

../gradlew -p .. :kmp-easy-maps:publishAllPublicationsToLocalRepository
# The snapshot in build/repo has changed, so do not trust the cached one.
../gradlew -p . :shared:linkDebugExecutableIosSimulatorArm64 --refresh-dependencies

rm -rf "$APP"; mkdir -p "$APP"
cp shared/build/bin/iosSimulatorArm64/debugExecutable/*.kexe "$APP/EasyMaps"
plutil -create xml1 "$APP/Info.plist"
for kv in CFBundleIdentifier=$ID CFBundleExecutable=EasyMaps CFBundleName=EasyMaps CFBundlePackageType=APPL \
          CFBundleVersion=1 CFBundleShortVersionString=1.0 MinimumOSVersion=16.0; do
  plutil -insert "${kv%%=*}" -string "${kv#*=}" "$APP/Info.plist"
done
plutil -insert NSLocationWhenInUseUsageDescription -string "To show where you are on the map." "$APP/Info.plist"
plutil -insert UILaunchScreen -json '{}' "$APP/Info.plist"
plutil -insert UIApplicationSceneManifest -json '{"UIApplicationSupportsMultipleScenes":false}' "$APP/Info.plist"
plutil -insert CADisableMinimumFrameDurationOnPhone -bool true "$APP/Info.plist"
codesign --force --sign - "$APP"

devices=$(xcrun simctl list devices available | grep iPhone)
U=$({ echo "$devices" | grep Booted || true; echo "$devices"; } | grep -oE '[0-9A-F-]{36}' | sed -n 1p)
xcrun simctl bootstatus "$U" -b >/dev/null
xcrun simctl install "$U" "$APP"
if [ "${1:-}" != test ]; then
  open -a Simulator
  xcrun simctl launch "$U" "$ID"
  exit
fi

(cd iosUiTests && xcodegen generate --quiet)
rm -rf build/tests.xcresult
xcodebuild test -project iosUiTests/SampleUITests.xcodeproj -scheme SampleUITests \
  -destination "id=$U" -resultBundlePath build/tests.xcresult
