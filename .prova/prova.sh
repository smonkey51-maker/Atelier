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
sleep 20; premi "Più tardi"; scatta 01-home
premi Guardaroba; scatta 02-capi
premi "Vedi tutti"; scatta 03-vedi-tutti; indietro
premi Maglione; scatta 04-capo; giu; scatta 05-capo-giu; indietro
premi "Aggiungi un capo"; scatta 06-nuovo-capo; indietro
premi Look; scatta 07-look
premi "Nuovo look"; premi Camicia; premi Pantaloni; scatta 08-nuovo-look; indietro
premi Analisi; scatta 09-utilizzo
premi Colori; scatta 10-colori
premi Stagioni; scatta 11-stagioni
premi Numeri; scatta 12-insight
premi Calendario; scatta 13-calendario
premi "Indosso questo"; scatta 13b-dopo-indosso; sleep 6
premi Guardaroba; premi Capi; premi Maglione; premi "In lavatrice"; indietro; premi Lavatrice; scatta 13c-lavatrice; premi "Bucato fatto"; scatta 13d-bucato; premi Annulla; premi Lavatrice; scatta 13e-annullato; premi Calendario
adb shell wm size 1080x1920; adb shell wm density 480; adb shell settings put system font_scale 1.3; W=1080; H=1920; sleep 8
premi "Più tardi"; scatta 14-piccolo-calendario
premi Guardaroba; scatta 15-piccolo-analisi
premi Look; scatta 16-piccolo-look
premi Capi; scatta 17-piccolo-capi; premi "Vedi tutti"; scatta 18-piccolo-vetro
adb logcat -d -b crash > schermate/crash.txt
