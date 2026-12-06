#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

MAESTRO_BIN="${HOME}/.maestro/bin/maestro"
if [ ! -x "$MAESTRO_BIN" ]; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
fi
"$MAESTRO_BIN" --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "::error::No fossDebug APK found!"
  exit 1
fi

# Suppress system ANR/crash dialogs (e.g. Pixel Launcher cold-boot ANR on CI) and dismiss any already shown
adb shell settings put global hide_error_dialogs 1 || true
adb shell settings put secure anr_show_background 0 || true
python3 - << 'PYEOF'
import re, subprocess, time, xml.etree.ElementTree as ET

for attempt in range(3):
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui_boot_check.xml"], capture_output=True)
    res = subprocess.run(["adb", "shell", "cat", "/sdcard/ui_boot_check.xml"], capture_output=True, text=True)
    xml_text = res.stdout or ""
    if "isn't responding" not in xml_text and "keeps stopping" not in xml_text:
        break
    print(f"Dismissing system ANR/crash dialog (attempt {attempt + 1})...")
    tapped = False
    try:
        root = ET.fromstring(xml_text[xml_text.find("<"):])
        for label in ("Close app", "Wait", "OK"):
            for node in root.iter("node"):
                if node.attrib.get("text") == label and node.attrib.get("bounds"):
                    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib["bounds"])
                    if m:
                        x = (int(m.group(1)) + int(m.group(3))) // 2
                        y = (int(m.group(2)) + int(m.group(4))) // 2
                        subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)], check=False)
                        tapped = True
                        break
            if tapped:
                break
    except Exception as exc:
        print(f"Dialog XML parse warning: {exc}")
    if not tapped:
        subprocess.run(["adb", "shell", "input", "keyevent", "KEYCODE_BACK"], check=False)
    time.sleep(2)
subprocess.run(["adb", "shell", "rm", "-f", "/sdcard/ui_boot_check.xml"], check=False)
PYEOF

BUILD_TOOLS_DIR=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -n 1)
APP_ID=$("$BUILD_TOOLS_DIR/aapt2" dump packagename "$APK" 2>/dev/null || echo "io.appfactory.axlelog")
echo "Installing $APK (package: $APP_ID)..."
adb install -r "$APK"

adb logcat -c || true
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 -name '*.yaml' -o -name '*.yml')" ]; then
  "$MAESTRO_BIN" test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --test-output-dir maestro-artifacts/test-output \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

# Collect all numbered Maestro button/feature screenshots into maestro-artifacts/buttons/
find . maestro-artifacts "${HOME}/.maestro" -maxdepth 6 -type f -name "[0-9][0-9]_*.png" 2>/dev/null | while read -r img; do
  base=$(basename "$img")
  if [ "$img" != "maestro-artifacts/buttons/$base" ] && [ "$img" != "./maestro-artifacts/buttons/$base" ]; then
    cp -f "$img" "maestro-artifacts/buttons/$base"
  fi
done

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Check Maestro flows logcat before starting i18n sweep
adb logcat -d > maestro-artifacts/logcat.txt || true
if grep -E "FATAL EXCEPTION|AndroidRuntime.*${APP_ID}" maestro-artifacts/logcat.txt >/dev/null 2>&1; then
  echo "::error::Fatal runtime exception detected in logcat during Maestro flows for ${APP_ID}!"
  grep -A 15 -E "FATAL EXCEPTION|AndroidRuntime.*${APP_ID}" maestro-artifacts/logcat.txt | head -n 40
  exit 1
fi

# 13-Language Real Emulator Screenshot Sweep
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
echo "=== Starting 13-Language Visual Sweep on API 33 Emulator ==="
for LOCALE in "${LOCALES[@]}"; do
  echo "Testing locale: $LOCALE"
  adb logcat -c || true
  adb shell am force-stop "$APP_ID"
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 4
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png" || true

  # Open Warning Lights Field Guide in same locale via manifest shortcut intent
  adb shell am start -n "${APP_ID}/io.appfactory.axlelog.MainActivity" -a io.appfactory.axlelog.action.WARNING_LIGHTS >/dev/null 2>&1 || true
  sleep 2
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_guide_lights.png" || true

  adb logcat -d > "maestro-artifacts/i18n/${LOCALE}_logcat.txt" || true
  if grep -E "FATAL EXCEPTION|AndroidRuntime.*${APP_ID}" "maestro-artifacts/i18n/${LOCALE}_logcat.txt" >/dev/null 2>&1; then
    echo "::error::Fatal runtime exception detected for locale ${LOCALE}!"
    grep -A 15 -E "FATAL EXCEPTION|AndroidRuntime.*${APP_ID}" "maestro-artifacts/i18n/${LOCALE}_logcat.txt" | head -n 40
    exit 1
  fi
  rm -f "maestro-artifacts/i18n/${LOCALE}_logcat.txt"
done

# Reset app locale back to default
adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Generate Contact Sheets (buttons_contact_sheet.png + i18n_contact_sheet.png)
python3 -c "import PIL" 2>/dev/null || python3 -m pip install --quiet pillow
python3 - << 'PYEOF'
import glob, math, os
from PIL import Image, ImageDraw

def make_contact_sheet(pattern, out_path, cols=5, thumb_w=320):
    files = sorted(glob.glob(pattern))
    if not files:
        print(f"No files matched {pattern}")
        return
    sample = Image.open(files[0])
    aspect = sample.height / sample.width
    thumb_h = int(thumb_w * aspect)
    label_h = 28
    pad = 12
    rows = math.ceil(len(files) / cols)
    sheet_w = cols * thumb_w + (cols + 1) * pad
    sheet_h = rows * (thumb_h + label_h) + (rows + 1) * pad
    sheet = Image.new("RGB", (sheet_w, sheet_h), (24, 26, 32))
    draw = ImageDraw.Draw(sheet)
    for idx, fpath in enumerate(files):
        r, c = divmod(idx, cols)
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        im = Image.open(fpath).convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
        sheet.paste(im, (x, y))
        name = os.path.basename(fpath)
        draw.text((x + 4, y + thumb_h + 6), name[:38], fill=(235, 238, 242))
    sheet.save(out_path, optimize=True)
    print(f"Saved contact sheet: {out_path} ({len(files)} images)")

make_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=6, thumb_w=280)
make_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4, thumb_w=320)
PYEOF

exit $MAESTRO_EXIT
