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
scatta(){ sleep 3; adb exec-out screencap -p > schermate/$1.png; }
premi(){ python3 .prova/tocca.py "$1"; }
premi Guardaroba; sleep 2; premi "Maglione lilla"; sleep 2; premi "Metti in lavatrice"; scatta 2-annulla
premi Annulla; scatta 3-annullato
