set -e
P=app.atelier.wardrobe
adb install -r app-android/app/build/outputs/apk/debug/app-debug.apk
python3 .prova/dati.py
pip install -q pillow
adb push .prova/guardaroba.json /data/local/tmp/guardaroba.json
adb shell run-as $P mkdir -p files/foto
adb shell run-as $P cp /data/local/tmp/guardaroba.json files/guardaroba.json
while read id nome; do
  python3 -c "from PIL import Image; Image.open('.prova/img/$nome.webp').convert('RGB').save('/tmp/$id.jpg')"
  adb push /tmp/$id.jpg /data/local/tmp/$id.jpg </dev/null
  adb shell run-as $P cp /data/local/tmp/$id.jpg files/foto/$id.jpg </dev/null
done < .prova/foto.txt
mkdir -p schermate
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell am start -W -n $P/.MainActivity
sleep 12
adb exec-out screencap -p > schermate/1-permesso.png
python3 .prova/tocca.py "Più tardi"
sleep 2
adb exec-out screencap -p > schermate/2-home.png
# registrazione dei passaggi tra le sezioni, per controllare le animazioni
adb shell screenrecord --bit-rate 8000000 /sdcard/moto.mp4 &
REG=$!
sleep 2
for v in Guardaroba Look Analisi Calendario Home; do python3 .prova/tocca.py $v; sleep 1; done
adb shell pkill -INT screenrecord; wait $REG || true; sleep 2
adb pull /sdcard/moto.mp4 schermate/moto.mp4
scatta(){ sleep 5; adb exec-out screencap -p > schermate/$1.png; }
python3 .prova/tocca.py Profilo; scatta 3-menu; adb shell input keyevent 4
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --es apri nuovo; scatta 4-scorciatoia
python3 .prova/tocca.py "Più tardi" || true
adb shell appops set $P REQUEST_INSTALL_PACKAGES allow
adb shell am force-stop $P
adb logcat -c
adb shell am start -W -n $P/.MainActivity; sleep 4; adb exec-out screencap -p > schermate/5-aggiorna.png
sleep 40; scatta 6-dopo
adb shell dumpsys package $P | grep versionCode > schermate/versione.txt
adb install -r -d app-android/app/build/outputs/apk/debug/app-debug.apk
sleep 5; adb shell cmd statusbar expand-notifications; scatta 7-notifica
adb logcat -d | grep -iE "PackageInstaller|atelier" | tail -40 > schermate/log.txt
