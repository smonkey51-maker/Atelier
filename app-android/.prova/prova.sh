set -x
P=app.atelier.wardrobe
mkdir -p schermate
scatta(){ sleep 4; adb exec-out screencap -p > schermate/$1.png; }
tocca(){ adb shell input tap $1 $2; }
adb install app-android/app/build/outputs/apk/debug/app-debug.apk
adb push app-android/.prova/foto /data/local/tmp/foto
adb push app-android/.prova/guardaroba.json /data/local/tmp/guardaroba.json
adb shell run-as $P mkdir -p files/foto
adb shell "run-as $P cp /data/local/tmp/guardaroba.json files/"
for i in 0 1 2 3 4 5 6; do adb shell "run-as $P cp /data/local/tmp/foto/c$i.jpg files/foto/"; done
adb logcat -c
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1
sleep 20; scatta 1-oggi
read W H <<< "$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr x ' ')"
Y=$((H*91/100))
tocca $((W*37/100)) $Y; scatta 2-guardaroba
tocca $((W*63/100)) $Y; scatta 3-look
tocca $((W*84/100)) $Y; scatta 4-analisi
tocca $((W*37/100)) $Y; sleep 2; tocca $((W*18/100)) $((H*50/100)); scatta 5-scheda
# la versione ottimizzata si installa sopra e deve partire
adb install -r app-android/app/build/outputs/apk/release/app-release.apk
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1
sleep 15; scatta 6-release
adb logcat -d | grep -A30 "FATAL EXCEPTION" || true
adb shell pidof $P && ! adb logcat -d | grep -q "Process: $P"
