#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts

echo "Installing Maestro CLI..."
curl -fsSL "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

# Clear logcat buffer before E2E run for strict 0-crash assertion
adb logcat -c

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "::error::No .maestro/*.yaml flows found!"
  MAESTRO_EXIT=1
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Copy any Maestro takeScreenshot PNGs into maestro-artifacts/
find . -maxdepth 2 -name "*.png" -not -path "./maestro-artifacts/*" -exec cp {} maestro-artifacts/ \; || true

# Capture full logcat and assert zero fatal crashes or ANRs for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|ANR in io.appfactory.splitledger" maestro-artifacts/logcat.txt || true)
if [ -n "$CRASH_HITS" ] && grep -q "io.appfactory.splitledger" maestro-artifacts/logcat.txt; then
  # Confirm the fatal exception or ANR actually belonged to our package
  if grep -A 5 -E "FATAL EXCEPTION|ANR in " maestro-artifacts/logcat.txt | grep -q "io.appfactory.splitledger"; then
    echo "::error::Logcat 0-crash assertion FAILED for io.appfactory.splitledger!"
    grep -A 25 -E "FATAL EXCEPTION|ANR in io.appfactory.splitledger" maestro-artifacts/logcat.txt | head -n 80
    exit 1
  fi
fi
echo "PASS: Logcat 0-crash assertion verified for io.appfactory.splitledger."

exit "$MAESTRO_EXIT"
