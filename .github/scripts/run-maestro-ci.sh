#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.splitledger"
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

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

# Collect all numbered Maestro takeScreenshot PNGs from cwd, debug output, and ~/.maestro/tests
find . "$HOME/.maestro" -type f -name "[0-9][0-9]_*.png" \
  -not -path "./maestro-artifacts/buttons/*" \
  -not -path "./app/*" \
  -exec cp {} maestro-artifacts/buttons/ \; || true
echo "Collected $(find maestro-artifacts/buttons -name '*.png' | wc -l) button screenshots."

# Seed populated Tokyo Sample Trip ledger cleanly before the 13-language screenshot sweep
if [ -f ".maestro/seed/04-prepare-populated-i18n-state.yaml" ]; then
  echo "Seeding populated sample ledger for 13-language sweep..."
  maestro test .maestro/seed/04-prepare-populated-i18n-state.yaml || true
fi

# 13-language real emulator screenshot sweep (per-app locale API 33)
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
echo "Running 13-language screenshot sweep for $APP_ID..."
for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  sleep 1

  # 1) Home / Ledger screen
  adb shell am start -W -n "$APP_ID/.MainActivity" >/dev/null
  sleep 2
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  # 2) Settings screen
  adb shell am force-stop "$APP_ID"
  sleep 1
  adb shell am start -W -n "$APP_ID/.MainActivity" --es extra_launch_mode settings >/dev/null
  sleep 2
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"

  # Assert zero fatal exceptions in logcat for this locale
  LOCALE_CRASHES=$(adb logcat -d | grep -A 5 -E "FATAL EXCEPTION|ANR in " | grep "$APP_ID" || true)
  if [ -n "$LOCALE_CRASHES" ]; then
    echo "::error::Crash detected during locale '$LOCALE'!"
    adb logcat -d | grep -A 25 -E "FATAL EXCEPTION|ANR in " | head -n 60
    exit 1
  fi
done

# Reset app locale back to system default
adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Ensure Pillow is installed before generating contact sheets
if ! python3 -c "import PIL" >/dev/null 2>&1; then
  python3 -m pip install --break-system-packages --quiet pillow || sudo apt-get update -qq && sudo apt-get install -y -qq python3-pil
fi

# Generate contact sheets using Pillow
python3 - <<'PY'
import glob
import math
import os
from PIL import Image, ImageDraw, ImageFont


def make_contact_sheet(pattern: str, out_path: str, cols: int = 4) -> None:
    files = sorted(glob.glob(pattern))
    if not files:
        print(f"No screenshots matched {pattern}, skipping {out_path}")
        return
    thumb_w, thumb_h = 360, 780
    label_h = 36
    pad = 16
    rows = math.ceil(len(files) / cols)
    sheet_w = cols * thumb_w + (cols + 1) * pad
    sheet_h = rows * (thumb_h + label_h) + (rows + 1) * pad
    sheet = Image.new("RGB", (sheet_w, sheet_h), (240, 240, 236))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()
    for idx, fpath in enumerate(files):
        r, c = divmod(idx, cols)
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        with Image.open(fpath) as im:
            im_rgb = im.convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet.paste(im_rgb, (x, y + label_h))
        draw.text((x + 6, y + 10), os.path.basename(fpath), fill=(18, 20, 23), font=font)
    sheet.save(out_path, optimize=True)
    print(f"Generated contact sheet: {out_path} ({len(files)} images)")


make_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=5)
make_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4)
PY

# Capture full logcat and assert zero fatal crashes or ANRs for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt || true)
if [ -n "$CRASH_HITS" ] && grep -q "$APP_ID" maestro-artifacts/logcat.txt; then
  if grep -A 5 -E "FATAL EXCEPTION|ANR in " maestro-artifacts/logcat.txt | grep -q "$APP_ID"; then
    echo "::error::Logcat 0-crash assertion FAILED for $APP_ID!"
    grep -A 25 -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt | head -n 80
    exit 1
  fi
fi
echo "PASS: Logcat 0-crash assertion verified for $APP_ID across button E2E flows and 13 locales."

exit "$MAESTRO_EXIT"
