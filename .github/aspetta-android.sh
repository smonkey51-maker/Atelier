#!/bin/sh
# Prima delle prove aspetta che l'emulatore sia pronto davvero: appena acceso, Android a volte riavvia la barra in alto
# o lascia lo schermo nero, e i tocchi si perdono. Dopo 3 minuti si prova comunque: a decidere restano le prove.
# Un comando senza risposta non deve fermare tutto.
adb_() { timeout 20 adb "$@"; }
barra() {
  p=$(adb_ shell pidof com.android.systemui 2>/dev/null | tr -d '\r')
  if [ -n "$p" ] && adb_ shell dumpsys window windows 2>/dev/null | grep -q ' StatusBar}'; then echo "$p"; fi
}
# «System UI isn't responding» è Android che si è bloccato, non l'app: si tocca «Wait» e si ricomincia a contare.
avviso() {
  adb_ shell uiautomator dump /sdcard/avviso.xml >/dev/null 2>&1
  x=$(adb_ shell cat /sdcard/avviso.xml 2>/dev/null)
  echo "$x" | grep -q "System UI isn.*t responding" || return 1
  p=$(echo "$x" | grep -o 'text="Wait"[^>]*bounds="[^"]*"' | grep -o '\[[0-9]*,[0-9]*\]' | head -1 | tr -d '[]')
  [ -n "$p" ] && adb_ shell input tap $((${p%,*} + 10)) $((${p#*,} + 10))
}
schermo() { adb_ exec-out screencap -p 2>/dev/null | wc -c; }

adb_ shell settings put global hide_error_dialogs 1
inizio=$(date +%s); da=$inizio; prima=$(barra); riavvii=0
while :; do
  ora=$(date +%s)
  if [ $((ora - inizio)) -ge 180 ]; then echo "Android non si ferma da 3 minuti: si prova lo stesso"; break; fi
  if [ -n "$prima" ] && [ $((ora - da)) -ge 20 ]; then
    if avviso; then echo "Android era bloccato: aspetto che riparta"; da=$(date +%s); riavvii=$((riavvii + 1)); sleep 4; continue; fi
    # Una schermata tutta nera pesa meno di 20 KB: si spegne e riaccende lo schermo e si ricontrolla.
    if [ "$(schermo)" -ge 20000 ]; then echo "Android pronto dopo $((ora - inizio)) secondi, barra ripartita $riavvii volte"; break; fi
    echo "schermo nero: lo riaccendo"
    for t in KEYCODE_SLEEP KEYCODE_WAKEUP KEYCODE_MENU KEYCODE_HOME; do adb_ shell input keyevent $t; sleep 2; done
  fi
  sleep 4
  nuova=$(barra)
  if [ "$nuova" != "$prima" ]; then prima=$nuova; da=$(date +%s); riavvii=$((riavvii + 1)); fi
done
exit 0
