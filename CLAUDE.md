# AndroCuts — proje notları

Uygulamanın adı AndroCuts (Android + kestirmeler). Paket adı tarihsel olarak `com.batu.otomasyon` kalıyor; aşağıdaki kurala bakın.

- Her yeni özellik, adım türü, ekran, bileşen veya kullanıcı eylemi için aynı commit'te test yaz; hata düzeltmesinde hatayı yakalayan testi ekle. Testler `app/src/test/` altında, Robolectric ile (telefon gerekmez): adımlar `StepsTest`, veri işlemleri `StoreTest`, ekran eylemleri `UiTest`. Commit'ten önce `./gradlew testDebugUnitTest` geçmeli.
- Arayüzde görünen her metin (buton, başlık, ipucu, toast, bildirim, erişilebilirlik açıklaması) `res/values/strings.xml` (İngilizce) ve `res/values-tr/strings.xml` (Türkçe) içine eklenir; Java'ya sabit metin yazılmaz. `LocaleTest` bunu denetler.
- Her güncellemede README.md'yi kontrol et: özellik, adım türü, izin, kurulum, bilinen sınır veya dosya yapısı değiştiyse README'yi aynı commit'te güncelle.
- Bu depo kişisel GitHub hesabına (byazici61) gider. Remote `github-kisisel` SSH takma adını kullanır; global git ayarlarına ve iş hesaplarına dokunma.
- İlk kurulum / yeni izin eklenince: `./kur.sh`. Kod değişikliğini telefona yansıtmak için: `./guncelle.sh` (izinleri korur; `-w` ile kaydettikçe otomatik). Testler: `./gradlew testDebugUnitTest`.
- `targetSdk 28` bilerek düşük (Wi-Fi açma/kapama için); yükseltme.
- Paket adı `com.batu.otomasyon` değişmemeli (değişirse telefondaki veriler ve ADB izinleri kaybolur).
