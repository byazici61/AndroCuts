#!/bin/sh
# Derler, USB'deki telefona kurar ve gereken tüm izinleri ADB ile verir.
set -e
cd "$(dirname "$0")"
P=com.batu.otomasyon
./gradlew -q assembleDebug
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb shell dpm set-active-admin --user 0 $P/.AdminReceiver || true   # ekranı kapatma
adb shell appops set $P SYSTEM_ALERT_WINDOW allow                  # arka plandan uygulama açma
adb shell appops set $P RUN_ANY_IN_BACKGROUND allow
adb shell dumpsys deviceidle whitelist +$P                         # pil kısıtlaması yok
adb shell cmd notification allow_dnd $P                          # zil modu, Rahatsız Etmeyin
adb shell appops set $P WRITE_SETTINGS allow                       # parlaklık, ekran zaman aşımı
CUR=$(adb shell settings get secure enabled_accessibility_services)
case "$CUR" in *$P*) ;; null|"") adb shell settings put secure enabled_accessibility_services $P/$P.ClickService ;;
  *) adb shell settings put secure enabled_accessibility_services "$CUR:$P/$P.ClickService" ;; esac
adb shell settings put secure accessibility_enabled 1
# servis bağlanmadan açılırsa uygulama yanlışlıkla "erişilebilirlik kapalı" uyarısı gösterir
for _ in 1 2 3 4 5 6 7 8 9 10; do
  adb shell dumpsys accessibility | grep -qE "Bound services:\{.*($P/.ClickService|label=AndroCuts)" && break
  sleep 0.5
done
adb shell am start -n $P/.MainActivity
