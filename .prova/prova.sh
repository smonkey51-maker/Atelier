set -x
P=app.atelier.wardrobe
mkdir -p schermate
python3 -I .prova/dati.py
adb install app-android/app/build/outputs/apk/debug/app-debug.apk
adb shell run-as $P mkdir -p files/foto
metti(){ adb shell "run-as $P sh -c 'cat > $2'" < "$1"; }
metti .prova/out/guardaroba.json files/guardaroba.json
for i in $(seq 1 12); do metti .prova/out/c$i.jpg files/foto/c$i.jpg; done
adb shell run-as $P ls -l files files/foto
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell settings put global hide_error_dialogs 1 </dev/null
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1
read W H <<< "$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr x ' ')"
scatta(){ sleep 4; adb exec-out screencap -p > schermate/$1.png; }
premi(){ python3 .prova/tocca.py "$1"; }
indietro(){ adb shell input keyevent 4; sleep 2; }
giu(){ adb shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*30/100)) 300; }
sleep 20; premi "Più tardi"
premi Guardaroba; premi Maglione; premi "In lavatrice"; indietro; premi Lavatrice; scatta u1-lavatrice
premi "Bucato fatto" | tee schermate/log.txt; premi Annulla | tee -a schermate/log.txt; scatta u2-annullato
premi "Bucato fatto" | tee -a schermate/log.txt; scatta u3-rifatto
adb logcat -d -b crash > schermate/crash.txt
