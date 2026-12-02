#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts

MAESTRO_BIN="${HOME}/.maestro/bin/maestro"
if [ ! -x "$MAESTRO_BIN" ]; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
fi
"$MAESTRO_BIN" --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

adb logcat -c || true
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 -name '*.yaml' -o -name '*.yml')" ]; then
  "$MAESTRO_BIN" test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p io.appfactory.axlelog -c android.intent.category.LAUNCHER 1
  sleep 4
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb logcat -d > maestro-artifacts/logcat.txt || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

if grep -E "FATAL EXCEPTION|AndroidRuntime.*io\.appfactory\.axlelog" maestro-artifacts/logcat.txt >/dev/null 2>&1; then
  echo "::error::Fatal runtime exception detected in logcat for io.appfactory.axlelog!"
  grep -A 15 -E "FATAL EXCEPTION|AndroidRuntime.*io\.appfactory\.axlelog" maestro-artifacts/logcat.txt | head -n 40
  exit 1
fi

exit $MAESTRO_EXIT
