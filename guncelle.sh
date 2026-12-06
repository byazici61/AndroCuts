#!/bin/sh
# Hızlı güncelleme: derle, telefona kur (izinler ve veriler korunur), uygulamayı aç.
#   ./guncelle.sh      bir kez
#   ./guncelle.sh -w   app/src/main altında dosya değiştikçe otomatik (Ctrl+C ile çık)
# İzinleri uygulama, adım eklenirken kendisi ister.
set -e
cd "$(dirname "$0")"
# Uygulamanın paket adı (adb komutlarında kullanılır)
P=com.batu.androcuts

# Güncellemeden sonra Android erişilebilirlik servisini birkaç saniye içinde yeniden bağlar;
# uygulama ondan önce açılırsa izin uyarısı yanlışlıkla görünür.
bekle_erisilebilirlik() {
  for _ in 1 2 3 4 5 6 7 8 9 10; do
    adb shell dumpsys accessibility | grep -qE "Bound services:\{.*($P/.ClickService|label=AndroCuts)" && return 0
    sleep 0.5
  done
  return 0 # servis hiç etkin değilse de uygulamayı aç
}

# Derler, bağlı cihaza verileri koruyarak (-r) kurar, erişilebilirliğin bağlanmasını bekler ve uygulamayı açar.
# Birden çok cihaz bağlıysa ANDROID_SERIAL ile hangisi olduğu seçilir.
guncelle() {
  ./gradlew -q assembleDebug &&
  adb install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null &&
  bekle_erisilebilirlik &&
  adb shell am start -n $P/.MainActivity >/dev/null && # -S kullanma: zorla durdurma erişilebilirliği kapatır
  echo "$(date +%T) telefona yüklendi"
}

guncelle
[ "$1" = "-w" ] || exit 0

echo "Değişiklikler izleniyor (Ctrl+C ile çık)..."
# İzleme modu: son kurulum zamanını tutan geçici dosya; bundan yeni dosya varsa yeniden kurulur
M=$(mktemp)
trap 'rm -f "$M"' EXIT
while sleep 1; do
  # shortcut: 1 sn'de bir dosya tarar; proje büyürse fswatch'a geç
  if [ -n "$(find app/src/main -newer "$M" -type f | head -1)" ]; then
    touch "$M"
    guncelle || echo "$(date +%T) derleme/kurulum hatası; düzeltip kaydedince tekrar denenecek"
  fi
done
