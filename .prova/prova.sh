#!/bin/bash
# Schermate della Home: copertina, poi i look di oggi. File temporaneo.
P=app.atelier.wardrobe
mkdir -p uscita
adb install -r app-android/app/build/outputs/apk/debug/app-debug.apk </dev/null
adb shell settings put global hide_error_dialogs 1 </dev/null
adb shell pm grant $P android.permission.POST_NOTIFICATIONS </dev/null
scatta(){ sleep 5; adb exec-out screencap -p > uscita/$1.png </dev/null; }
su_(){ adb shell input swipe 540 1700 540 500 250 </dev/null; }
apri(){ adb shell am force-stop $P </dev/null; adb shell am start -W -n $P/.MainActivity "$@" </dev/null; sleep 15; adb shell input tap 564 1410 </dev/null; sleep 3; }
apri; scatta 1-copertina-vuota; su_; scatta 2-importa
cat > g.json <<'J'
{"capi":[{"id":"a","categoria":"Camicie e T-shirt","tipo":"Camicia bianca"},{"id":"b","categoria":"Pantaloni e jeans","tipo":"Pantaloni neri"},{"id":"c","categoria":"Scarpe","tipo":"Mocassini neri"},{"id":"d","categoria":"Giacche e capispalla","tipo":"Bomber nero"},{"id":"e","categoria":"Maglieria","tipo":"Maglione bordeaux"}],"look":[]}
J
adb push g.json /data/local/tmp/ </dev/null
adb shell "run-as $P mkdir -p files; run-as $P cp /data/local/tmp/g.json files/guardaroba.json" </dev/null
apri; scatta 3-copertina-con-capi; su_; scatta 4-oggi; adb shell input keyevent 4 </dev/null; scatta 5-indietro
apri --es apri oggi; scatta 6-scorciatoia
adb logcat -d -b crash </dev/null > uscita/crash.txt
