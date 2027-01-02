#!/bin/sh
# Solo per guardare le schermate: mette qualche capo di prova nell'emulatore e fotografa ogni sezione.
P=app.atelier.wardrobe
CASA=/data/data/$P/files
mkdir -p foto
adb root && sleep 3 && adb wait-for-device
OGGI=$(date +%F)
cat > guardaroba.json <<J
{"capi":[
{"id":"a1","categoria":"Camicie e T-shirt","tipo":"Camicia Oxford bianca","colore":"Bianco","materiale":"Cotone","vestibilita":"Regolare","stagione":"Tutto l'anno","occasioni":"Lavoro, elegante","preferito":true,"indossato":["$OGGI","$OGGI"]},
{"id":"a2","categoria":"Camicie e T-shirt","tipo":"T-shirt girocollo","colore":"Blu navy","materiale":"Cotone","stagione":"Estate","occasioni":"Tempo libero","indossato":["$OGGI"]},
{"id":"a3","categoria":"Maglieria","tipo":"Maglione a collo alto lavorato a trecce","colore":"Panna","materiale":"Lana merino","stagione":"Inverno"},
{"id":"a4","categoria":"Pantaloni e jeans","tipo":"Jeans dritti","colore":"Blu","materiale":"Denim","stagione":"Tutto l'anno","indossato":["$OGGI"]},
{"id":"a5","categoria":"Pantaloni e jeans","tipo":"Chino","colore":"Beige","materiale":"Cotone","stagione":"Primavera"},
{"id":"a6","categoria":"Scarpe","tipo":"Sneaker","colore":"Bianco","materiale":"Pelle","stagione":"Tutto l'anno"},
{"id":"a7","categoria":"Scarpe","tipo":"Mocassini","colore":"Marrone","materiale":"Cuoio","stagione":"Primavera"},
{"id":"a8","categoria":"Giacche e capispalla","tipo":"Blazer","colore":"Grigio antracite","materiale":"Lana","stagione":"Autunno","stato":"lavatrice"}],
"look":[{"id":"l1","nome":"Ufficio del lunedì","capi":["a1","a5","a7"],"preferito":true}]}
J
adb shell am force-stop $P
adb push guardaroba.json $CASA/guardaroba.json
adb shell "chown \$(stat -c %u:%g $CASA) $CASA/guardaroba.json; restorecon $CASA/guardaroba.json"
adb shell am start -W -n $P/.MainActivity; sleep 6

tocca() {
  adb shell uiautomator dump /sdcard/v.xml >/dev/null
  adb pull /sdcard/v.xml v.xml >/dev/null
  xy=$(tr '>' '\n' < v.xml | grep -m1 -E "(text|content-desc)=\"$1\"" | sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}')
  [ -n "$xy" ] && adb shell input tap $xy || echo "non trovo $1"
  sleep 2
}
scatta() { adb exec-out screencap -p > "foto/$1.png"; }

scatta 1-copertina
adb shell input swipe 160 480 160 120 250; sleep 2; scatta 2-oggi
tocca Guardaroba; scatta 3-guardaroba
tocca "Camicia Oxford bianca"; scatta 4-capo; tocca Altro; tocca Modifica; scatta 4b-modifica; adb shell input swipe 160 440 160 120 250; sleep 1; scatta 4c-modifica-sotto; adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 1
tocca Look; scatta 5-look
tocca Analisi; scatta 6-analisi
tocca Colori; scatta 7-colori
tocca Numeri; scatta 8-numeri
tocca Calendario; scatta 9-calendario
adb logcat -d -b crash
