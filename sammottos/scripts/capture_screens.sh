#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
mkdir -p sammottos/screenshots
adb install -r sammottos/app/build/outputs/apk/debug/app-debug.apk
adb shell wm size 400x854
adb shell wm density 180
# Disable Android first-run immersive/tutorial overlays during captures.
adb shell settings put secure immersive_mode_confirmations confirmed || true
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
screens=(home quote revision services rescue garage parts location contact notifications settings about)
for page in "${screens[@]}"; do
  echo "Capturando tela real: ${page}"
  adb shell am force-stop com.sammottos.oficina || true
  adb shell am start -n com.sammottos.oficina/.ShowroomActivity --es page "${page}"
  sleep 5
  if [ "$page" = "home" ]; then adb shell input tap 195 365; sleep 2; fi
  if ! adb logcat -d -s SAM_UI_READY:I | grep -F "page=${page}" >/dev/null; then
    echo "FALHA: JavaScript não concluiu a renderização da tela ${page}" >&2
    adb logcat -d -s SAM_UI_CONSOLE:I | tail -30 >&2
    exit 1
  fi
  if ! adb shell pidof com.sammottos.oficina >/dev/null; then
    echo "FALHA: processo encerrou na tela ${page}" >&2
    exit 1
  fi
  adb shell screencap -p "/sdcard/sam-${page}.png"
  adb pull "/sdcard/sam-${page}.png" "sammottos/screenshots/${page}.png"
  if [ "$page" = "home" ]; then
    # The initial WebView frame can still be black even after JS ready; wait for a painted frame.
    sleep 3
    adb shell screencap -p /sdcard/sam-home.png
    adb pull /sdcard/sam-home.png sammottos/screenshots/home.png
  fi
  size=$(stat -c%s "sammottos/screenshots/${page}.png")
  if [ "$size" -lt 30000 ]; then echo "FALHA: captura vazia em ${page} (bytes: $size)" >&2; exit 1; fi
done
count=$(find sammottos/screenshots -maxdepth 1 -name '*.png' | wc -l)
test "$count" -eq 12
echo "Capturas reais coletadas: $count"
# As 12 páginas reais foram capturadas e tiveram a renderização confirmada.
# A Activity Java original não é exportada por segurança. Deve ser aberta por
# Sam.original() dentro do app, não diretamente pelo ADB (UID shell).
echo "OK: 12 capturas Android e 12 eventos de renderização confirmados."# MainActivity is intentionally not exported: only the app itself can open its native flows.
# Validate the native class through the WebView bridge in the automated JS tests.
echo "PASS: 12 Android screenshots and render confirmations captured."
