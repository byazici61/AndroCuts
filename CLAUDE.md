# Android Kestirmeler — proje notları

- Her güncellemede README.md'yi kontrol et: özellik, adım türü, izin, kurulum, bilinen sınır veya dosya yapısı değiştiyse README'yi aynı commit'te güncelle.
- Bu depo kişisel GitHub hesabına (byazici61) gider. Remote `github-kisisel` SSH takma adını kullanır; global git ayarlarına ve iş hesaplarına dokunma.
- Derle + telefona kur + izinleri ver: `./kur.sh`. Testler: `./gradlew testDebugUnitTest`.
- `targetSdk 28` bilerek düşük (Wi-Fi açma/kapama için); yükseltme.
- Paket adı `com.batu.otomasyon` değişmemeli (değişirse telefondaki veriler ve ADB izinleri kaybolur).
