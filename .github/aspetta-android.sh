#!/bin/sh
# Prima delle prove aspetta che l'emulatore sia pronto davvero: appena acceso, Android a volte riavvia la barra in alto
# o lascia lo schermo nero, e i tocchi si perdono. Dopo 3 minuti si prova comunque: a decidere restano le prove.
barra() {
  p=$(adb shell pidof com.android.systemui 2>/dev/null | tr -d '\r')
  if [ -n "$p" ] && adb shell dumpsys window windows 2>/dev/null | grep -q ' StatusBar}'; then echo "$p"; fi
}
schermo() { adb exec-out screencap -p 2>/dev/null | wc -c; }

inizio=$(date +%s); da=$inizio; prima=$(barra); riavvii=0
while :; do
  ora=$(date +%s)
  if [ $((ora - inizio)) -ge 180 ]; then echo "Android non si ferma da 3 minuti: si prova lo stesso"; break; fi
  if [ -n "$prima" ] && [ $((ora - da)) -ge 20 ]; then
    # Una schermata tutta nera pesa meno di 20 KB: si spegne e riaccende lo schermo e si ricontrolla.
    if [ "$(schermo)" -ge 20000 ]; then echo "Android pronto dopo $((ora - inizio)) secondi, barra ripartita $riavvii volte"; break; fi
    echo "schermo nero: lo riaccendo"
    for t in KEYCODE_SLEEP KEYCODE_WAKEUP KEYCODE_MENU KEYCODE_HOME; do adb shell input keyevent $t; sleep 2; done
  fi
  sleep 4
  nuova=$(barra)
  if [ "$nuova" != "$prima" ]; then prima=$nuova; da=$(date +%s); riavvii=$((riavvii + 1)); fi
done
exit 0
