#!/bin/sh
# Installa l'APK appena costruito, lo apre e controlla che resti in piedi.
set -e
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
