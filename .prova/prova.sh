set -x
P=app.atelier.wardrobe
mkdir -p schermate
python3 -m pip install -q pillow --break-system-packages || pip install -q pillow
python3 .prova/dati.py
adb install app-android/app/build/outputs/apk/debug/app-debug.apk
adb shell run-as $P mkdir -p files/foto
metti(){ adb shell "run-as $P sh -c 'cat > $2'" < "$1"; }
metti .prova/out/guardaroba.json files/guardaroba.json
for f in .prova/out/c*.*; do metti $f files/foto/$(basename $f); done
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell settings put global hide_error_dialogs 1 </dev/null
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1
read W H <<< "$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr x ' ')"
scatta(){ sleep 4; adb exec-out screencap -p > schermate/$1.png; }
premi(){ python3 .prova/tocca.py "$1"; }
indietro(){ adb shell input keyevent 4; sleep 2; }
sleep 20; premi "Più tardi"; scatta 01-home
premi "Aggiungi la città"; premi "Città"; adb shell input text Padova; sleep 4; scatta 02-citta; premi Padova; premi Veneto; sleep 3; premi Lavoro; scatta 03-home-lavoro
premi "Mi piace"; adb shell input swipe $((W*8/10)) $((H/2)) $((W*2/10)) $((H/2)) 200; scatta 04-seconda
premi "Non mi piace"; scatta 05-scartata; premi "Indosso questo"; scatta 06-indossato
premi Guardaroba; scatta 07-capi
premi Maglione; scatta 08-scheda; premi Altro; scatta 09-menu; indietro; indietro
premi Look; scatta 10-look; premi Modifica; scatta 11-modifica; indietro
premi "Nuovo look"; scatta 12-studio-vuoto; premi Maglione; premi Pantaloni; premi Cintura; premi Scarpe; premi Stivaletti
adb shell input swipe $((W*3/10)) $((H*30/100)) $((W*6/10)) $((H*40/100)) 400; scatta 13-studio; indietro
premi Calendario; scatta 14-calendario
adb shell input tap $((W*4/10)) $((H*22/100)); scatta 15-altro-giorno
premi Profilo; premi "Aggiungi il widget"; scatta 16-widget-richiesta; premi "Add to home screen"; premi "Add automatically"; premi "Add"; adb shell input keyevent 3; sleep 15; scatta 17-widget
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1; sleep 60; premi Guardaroba; premi Capi; scatta 18-dopo-ritaglio
adb shell run-as $P ls -l files/foto > schermate/foto.txt; adb shell run-as $P cat files/guardaroba.json | head -c 1500 >> schermate/foto.txt
adb logcat -d | grep -iE "mlkit|moduleinstall|subject" | tail -40 > schermate/mlkit.txt
adb shell wm size 1080x1920; adb shell wm density 480; adb shell settings put system font_scale 1.3; W=1080; H=1920; sleep 8
premi "Più tardi"; premi Home; scatta 19-piccolo-home
premi Calendario; scatta 20-piccolo-calendario
premi Guardaroba; premi Look; scatta 21-piccolo-look; premi "Nuovo look"; premi Maglione; scatta 22-piccolo-studio
adb logcat -d -b crash > schermate/crash.txt
