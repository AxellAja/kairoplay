#!/usr/bin/env bash
# Uji asap APK di emulator: pasang, buka, tunggu data tampil, ketuk tiap tab, lalu cek proses dan logcat.
# Screenshot dicetak ke log sebagai base64 (SHOT_BEGIN/SHOT_END) supaya bisa dilihat tanpa mengunduh artifact.
set -u
PKG=com.kairoplay.app
APK=${1:-KairoPlay.apk}
TAG=${2:-api}
fail=0

shot() {
  adb exec-out screencap -p > "/tmp/$1.png"
  python3 - "$1" "$TAG" <<'PY'
import sys, base64, io
from PIL import Image
n, tag = sys.argv[1], sys.argv[2]
im = Image.open(f"/tmp/{n}.png").convert("RGB")
w = 400
im = im.resize((w, int(im.height * w / im.width)))
b = io.BytesIO(); im.save(b, "JPEG", quality=55)
d = base64.b64encode(b.getvalue()).decode()
print(f"SHOT_BEGIN {tag}-{n}")
for i in range(0, len(d), 180):
    print(d[i:i + 180])
print(f"SHOT_END {tag}-{n}")
PY
}

dump_ui() {
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml > /dev/null 2>&1
}

summary() {
  dump_ui
  python3 - <<'PY'
import xml.etree.ElementTree as ET
try:
    t = ET.parse('/tmp/ui.xml')
except Exception as e:
    print("UI dump gagal:", e); raise SystemExit
seen = 0
for n in t.iter('node'):
    txt = n.get('text') or n.get('content-desc')
    if txt:
        print("  ", n.get('bounds'), "[C]" if n.get('clickable') == 'true' else "   ", txt[:70].replace("\n", " "))
        seen += 1
        if seen > 45: break
PY
}

tap_text() {
  dump_ui
  xy=$(python3 - "$1" <<'PY'
import sys, re
import xml.etree.ElementTree as ET
want = sys.argv[1].lower()
try:
    t = ET.parse('/tmp/ui.xml')
except Exception:
    raise SystemExit
for n in t.iter('node'):
    txt = (n.get('text') or '') + '|' + (n.get('content-desc') or '')
    if want in txt.lower():
        m = re.findall(r'\d+', n.get('bounds'))
        x1, y1, x2, y2 = map(int, m)
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
  if [ -n "$xy" ]; then
    echo "tap '$1' di $xy"
    adb shell input tap $xy
  else
    echo "TIDAK DITEMUKAN: $1"
    return 1
  fi
}

alive() { adb shell pidof $PKG > /dev/null 2>&1; }

echo "== pasang"
adb install -r "$APK" || { echo "INSTALL GAGAL"; exit 1; }
adb shell wm size 720x1560
adb shell wm density 280
adb logcat -c
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
sleep 30
alive || { echo "PROSES MATI SETELAH DIBUKA"; fail=1; }
echo "== beranda"; summary; shot home

for t in Jadwal History Subscribed Timeline Home; do
  tap_text "$t" || fail=1
  sleep 6
  alive || { echo "PROSES MATI SETELAH TAB $t"; fail=1; }
  echo "== tab $t"; summary; shot "tab-$t"
done

# Dompet: buka layar Dompet, ketuk kotak harian 5x untuk gacha, lihat hadiah.
if tap_text "Klaim Kotak Harian"; then
  sleep 4
  echo "== dompet"; summary; shot wallet
  for i in 1 2 3 4 5; do
    tap_text "Buka kotak harian" || break
    sleep 1
  done
  sleep 3
  echo "== hadiah gacha"; summary; shot reward
  tap_text "Mantap" || true
  sleep 1
  alive || { echo "PROSES MATI DI LAYAR DOMPET"; fail=1; }
  adb shell input keyevent KEYCODE_BACK
  sleep 3
else
  echo "tombol klaim tidak ditemukan"
fi

# Premium: buka dari strip di Beranda.
if tap_text "bebas iklan, bingkai"; then
  sleep 4
  alive || { echo "PROSES MATI DI LAYAR PREMIUM"; fail=1; }
  echo "== premium"; summary; shot premium
  adb shell input keyevent KEYCODE_BACK
  sleep 3
else
  echo "strip premium tidak ditemukan"
fi

# Buka Detail: ketuk poster/judul pertama yang bisa diklik di bawah area atas layar.
dump_ui
xy=$(python3 - <<'PY'
import re
import xml.etree.ElementTree as ET
try:
    t = ET.parse('/tmp/ui.xml')
except Exception:
    raise SystemExit
best = None
for n in t.iter('node'):
    if n.get('clickable') != 'true':
        continue
    m = re.findall(r'\d+', n.get('bounds'))
    x1, y1, x2, y2 = map(int, m)
    w, h = x2 - x1, y2 - y1
    if 150 < w < 450 and 250 < h < 800 and y1 > 300 and y2 < 1300:
        best = ((x1 + x2) // 2, (y1 + y2) // 2)
        break
if best:
    print(*best)
PY
)
if [ -n "$xy" ]; then
  echo "buka kartu anime di $xy"
  adb shell input tap $xy
  sleep 12
  alive || { echo "PROSES MATI SAAT BUKA DETAIL"; fail=1; }
  echo "== detail"; summary; shot detail
else
  echo "kartu anime tidak ditemukan untuk diketuk"
fi

echo "== logcat error"
# Hanya crash milik aplikasi ini (proses com.kairoplay.app); galat sistem/Google Play Services diabaikan.
adb logcat -d -t 3000 -s AndroidRuntime:E DEBUG:E | head -60
if adb logcat -d -s AndroidRuntime:E | grep -q "Process: $PKG"; then
  echo "TERDETEKSI CRASH APLIKASI"
  adb logcat -d -s AndroidRuntime:E | grep -A25 "Process: $PKG" | head -60
  fail=1
fi
if adb logcat -d | grep -E "$PKG|com\.kairoplay" | grep -E "ClassNotFoundException|NoSuchMethodException|SerializationException|MissingFieldException|NoSuchFieldException" | grep -q .; then
  echo "TERDETEKSI GALAT REFLEKSI DI KODE APLIKASI (cek aturan R8)"
  adb logcat -d | grep -E "$PKG|com\.kairoplay" | grep -E "ClassNotFoundException|NoSuchMethodException|SerializationException|MissingFieldException|NoSuchFieldException" | head -20
  fail=1
fi

exit $fail
