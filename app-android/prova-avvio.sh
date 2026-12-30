#!/bin/sh
# Installa l'APK appena costruito, lo apre e controlla che resti in piedi.
set -e
# Le statistiche d'uso di ML Kit devono restare spente.
if unzip -p dist/*.apk AndroidManifest.xml | tr -d '\000' | grep -aq TransportBackendDiscovery; then
  echo "ML Kit può di nuovo inviare statistiche"; exit 1
fi
adb shell settings put global hide_error_dialogs 1
adb install dist/*.apk
adb shell pm grant app.atelier.wardrobe android.permission.POST_NOTIFICATIONS
adb shell dumpsys deviceidle whitelist +app.atelier.wardrobe
adb logcat -c
adb shell am start -W -n app.atelier.wardrobe/.MainActivity
sleep 25
adb exec-out screencap -p > schermata.png
adb logcat -d -b crash
adb shell pidof app.atelier.wardrobe
