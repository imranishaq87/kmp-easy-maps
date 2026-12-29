#!/bin/bash
# Runs the accessibility tests on the connected device or emulator, and shows the logs when they fail.
cd "$(dirname "$0")/.."
adb logcat -c
.github/report.sh ./gradlew -p sample :androidApp:connectedDebugAndroidTest
code=$?
if [ $code != 0 ]; then
  # Everything the app logged, Google's SDK included, each message once.
  # Google's SDK writes a key that it rejects into the log, so keys are masked before anything is kept.
  adb logcat -d | sed -E 's/AIza[A-Za-z0-9_-]*/<masked>/g' > /tmp/log.txt
  for pid in $(grep -oE "Start proc [0-9]+:io.github.imranishaq87.easymaps.sample/" /tmp/log.txt | grep -oE "[0-9]+:" | tr -d :); do
    awk -v p="$pid" '$3 == p' /tmp/log.txt | grep -v EasyMapsTree | sort -u -k5 | sort -k2 | cut -c1-300 | head -150
  done
  grep EasyMapsTree /tmp/log.txt | tail -30
fi
exit $code
