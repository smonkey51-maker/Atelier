set -x
P=app.atelier.wardrobe
mkdir -p schermate
python3 -m pip install -q pillow --break-system-packages || pip install -q pillow
python3 .prova/dati.py
python3 - <<'PY'
from PIL import Image
R='app-android/app/src/main/res/drawable-nodpi/'
for i,n in ((2,'campagna'),(4,'cat_scarpe'),(5,'cat_giacche')): Image.open(R+n+'.webp').convert('RGB').save(f'.prova/out/c{i}.jpg')
PY
rm .prova/out/*.webp
A=app-android/app/build/outputs/apk
adb install $A/debug/app-debug.apk
adb shell run-as $P mkdir -p files/foto
metti(){ adb shell "run-as $P sh -c 'cat > $2'" < "$1"; }
metti .prova/out/guardaroba.json files/guardaroba.json
for f in .prova/out/c*.*; do metti $f files/foto/$(basename $f); done
adb install -r $A/release/app-release.apk
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell settings put global hide_error_dialogs 1 </dev/null
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1
premi(){ python3 .prova/tocca.py "$1"; }
scatta(){ sleep 3; adb exec-out screencap -p > schermate/$1.png; }
sleep 20; premi "Più tardi"; scatta r0; premi Guardaroba; premi Maglione; premi Altro; premi "Togli lo sfondo"; scatta r1
for k in 1 2 3; do sleep 50; adb logcat -d | grep -i "segmentation" | tail -1; adb shell am start -W -a android.settings.SETTINGS >/dev/null; adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1; done
sleep 30; premi "Più tardi"; premi Guardaroba; scatta r2; premi "Vedi tutti"; scatta r3
adb shell input keyevent 4; premi Profilo; premi "Aggiungi il widget"; sleep 3; premi "Add to home screen"; adb shell input keyevent 3; sleep 12; scatta r4
adb logcat -d | grep -iE "ZappDown|Mlkit|segmentation|ComponentDisc|atelier" | tail -60 > schermate/mlkit.txt
adb logcat -d -b crash > schermate/crash.txt
