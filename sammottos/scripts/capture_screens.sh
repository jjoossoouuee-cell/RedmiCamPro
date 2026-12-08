#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
mkdir -p sammottos/screenshots
adb install -r sammottos/app/build/outputs/apk/debug/app-debug.apk
adb shell wm size 400x854
adb shell wm density 400
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
screens=(home quote revision services rescue garage parts location contact notifications settings about)
for page in "${screens[@]}"; do
  echo "Capturando tela real: ${page}"
  adb shell am force-stop com.sammottos.oficina || true
  adb shell am start -n com.sammottos.oficina/.ShowroomActivity --es page "${page}"
  sleep 5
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
  size=$(stat -c%s "sammottos/screenshots/${page}.png")
  if [ "$size" -lt 6500 ]; then echo "FALHA: captura vazia em ${page} (bytes: $size)" >&2; exit 1; fi
done
count=$(find sammottos/screenshots -maxdepth 1 -name '*.png' | wc -l)
test "$count" -eq 12
echo "Capturas reais coletadas: $count"
# Testa também a tela original e a abertura do fluxo de orçamento Android.
adb shell am start -n com.sammottos.oficina/.MainActivity --es route quote
sleep 4
adb shell pidof com.sammottos.oficina >/dev/null
adb shell screencap -p /sdcard/sam-original-orcamento.png
adb pull /sdcard/sam-original-orcamento.png sammottos/screenshots/original-orcamento.png
