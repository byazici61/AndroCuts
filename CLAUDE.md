# AndroCuts — proje notları

Uygulamanın adı AndroCuts (Android + kestirmeler); paket adı `com.batu.androcuts`.

- Her yeni özellik, adım türü, ekran, bileşen veya kullanıcı eylemi için aynı commit'te test yaz; hata düzeltmesinde hatayı yakalayan testi ekle. Testler `app/src/test/` altında, Robolectric ile (telefon gerekmez): adımlar `StepsTest`, veri işlemleri `StoreTest`, ekran eylemleri `UiTest`. Commit'ten önce `./gradlew testDebugUnitTest` geçmeli.
- Yorumlar Türkçe ve bol: her dosyanın başında amacını anlatan bir açıklama; her sınıf, alan/sabit ve fonksiyonun üstünde ne işe yaradığını (gerekirse parametre ve dönüş değerini) anlatan Türkçe yorum. XML, Gradle ve betik dosyaları da başta amaç yorumu taşır. Yeni kod eklenince ya da değişince yorumu aynı commit'te yazılır/güncellenir; yanlış kalmış yorum bırakılmaz.
- Arayüzde görünen her metin (buton, başlık, ipucu, toast, bildirim, erişilebilirlik açıklaması) `res/values/strings.xml` (İngilizce) ve `res/values-tr/strings.xml` (Türkçe) içine eklenir; Java'ya sabit metin yazılmaz. `LocaleTest` bunu denetler.
- Her güncellemede README.md'yi kontrol et: özellik, adım türü, izin, kurulum, bilinen sınır veya dosya yapısı değiştiyse README'yi aynı commit'te güncelle.
- Bu depo kişisel GitHub hesabına (byazici61) gider. Remote `github-kisisel` SSH takma adını kullanır; global git ayarlarına ve iş hesaplarına dokunma.
- Kurulum ve güncelleme: `./guncelle.sh` (veri ve izinleri korur; `-w` ile kaydettikçe otomatik). İzinleri uygulama, adım eklenirken kendisi ister. Testler: `./gradlew testDebugUnitTest`.
- `targetSdk 28` bilerek düşük (Wi-Fi açma/kapama için); yükseltme.
- Paket adı (`applicationId`) `com.batu.androcuts` değişmemeli: değişirse Android onu yeni uygulama sayar, telefondaki kestirmeler ve izinler kaybolur. (2026-12'de `com.batu.otomasyon`dan bilerek bir kez değiştirildi.)
