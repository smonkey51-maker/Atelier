#!/bin/sh
# Foto per la scheda del Play Store: app di prova con un guardaroba di esempio.
set -e
app=app.atelier.wardrobe
adb shell settings put global hide_error_dialogs 1
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant $app android.permission.POST_NOTIFICATIONS
adb shell dumpsys deviceidle whitelist +$app
adb push play-store/esempio /data/local/tmp/esempio
adb shell run-as $app mkdir -p files/foto
adb shell "run-as $app cp /data/local/tmp/esempio/guardaroba.json files/guardaroba.json"
adb shell "for f in /data/local/tmp/esempio/*.jpg; do run-as $app cp \$f files/foto/; done"
# Barra di stato pulita.
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0900
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
mkdir -p foto
scatta() { sleep 6; adb exec-out screencap -p > foto/$1.png; }
tocca() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null
  adb pull /sdcard/ui.xml ui.xml >/dev/null
  punto=$(python3 -c '
import re,sys,xml.etree.ElementTree as E
for n in E.parse("ui.xml").iter("node"):
    if sys.argv[1] in (n.get("text"), n.get("content-desc")):
        a,b,c,d=map(int,re.findall(r"\d+",n.get("bounds"))); print((a+c)//2,(b+d)//2); break
' "$1")
  if test -n "$punto"; then adb shell input tap $punto
  else echo "Non trovo: $1"; grep -oE '(text|content-desc)="[^"]+"' ui.xml || true; fi
}
adb shell am start -W -n $app/.MainActivity
sleep 20
scatta 1-home
tocca Guardaroba; scatta 2-guardaroba
tocca Look; scatta 3-look
tocca Calendario; scatta 4-calendario
