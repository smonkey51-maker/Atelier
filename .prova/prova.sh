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
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1
read W H <<< "$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr x ' ')"
scatta(){ sleep 4; adb exec-out screencap -p > schermate/$1.png; }
premi(){ python3 .prova/tocca.py "$1"; }
sleep 20; premi "Più tardi"; scatta 1-home
tocca(){ adb shell input tap $((W*$1/100)) $((H*93/100)); }
premi Guardaroba; scatta 2-capi
premi Look; scatta 3-look
premi Analisi; scatta 4-analisi
premi Calendario; scatta 5-calendario
adb logcat -d -b crash > schermate/crash.txt
