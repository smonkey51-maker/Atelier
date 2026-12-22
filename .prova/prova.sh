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
adb shell am start -W -n $P/.MainActivity
sleep 12
adb exec-out screencap -p > schermate/1-home.png
for v in Guardaroba Look Analisi Calendario; do
  python3 .prova/tocca.py $v; sleep 2
  adb exec-out screencap -p > schermate/$v.png
done
python3 .prova/tocca.py Guardaroba; adb shell input swipe 500 1800 500 700 400; sleep 3
adb exec-out screencap -p > schermate/6-capi.png
