# AndroCuts — Dosya ağacı (React Native bilene göre)

Bu belge projedeki her dosyanın ne işe yaradığını anlatır. Java ve native Android bilmeden, React Native bilgisiyle okunabilecek şekilde yazıldı.

## Önce birkaç kavram (RN karşılıklarıyla)

| Android / Java | React Native'deki karşılığı |
|---|---|
| **Activity** | Uygulamanın ekranda açılan penceresi. RN'de `AppRegistry` ile kaydedilen kök bileşeni taşıyan şey (RN'in kendisi de tek bir Activity içinde çalışır). |
| **Screen** (bu projeye özel) | React Navigation'daki bir ekran bileşeni. Biz navigasyon kütüphanesi kullanmıyoruz, kendi küçük yığınımızı yazdık. |
| **View, TextView, LinearLayout** | `<View>`, `<Text>`, `flexDirection` verilmiş `<View>`. Arayüzü JSX yerine Java koduyla `new TextView(...)` diyerek kuruyoruz. |
| **dp** | RN'deki sayısal ölçüler zaten dp'dir; Android'de pikseli elle `dp()` ile çeviriyoruz. |
| **res/values/strings.xml** | i18n JSON dosyaları (`en.json`, `tr.json`). Ekrandaki her metin buradan gelir. |
| **res/values/colors.xml, values-night/** | Tema renkleri; `values-night` klasörü `useColorScheme() === 'dark'` durumundaki renkler. |
| **SharedPreferences** | `AsyncStorage`. Kestirmeleri JSON metni olarak burada saklıyoruz. |
| **AndroidManifest.xml** | `app.json` / Expo config'in izinler ve native bileşenler kısmı. Sistem uygulamayı buradan tanır. |
| **Gradle (`build.gradle`)** | `package.json` + derleme ayarları. Bağımlılıklar ve SDK sürümleri burada. |
| **Service** | Ekran olmadan arka planda çalışan kod (RN'de Headless JS task). |
| **BroadcastReceiver** | Sistem olaylarını dinleyen dinleyici (ör. "telefon açıldı"). RN'de bir event listener gibi. |
| **Intent** | Bir şeyi başlatma isteği: sayfa açmak, servis başlatmak, başka uygulamayı açmak (`Linking.openURL` buna benzer). |
| **Robolectric testleri** | Jest testleri. Android'i bilgisayarda taklit eder, telefon gerekmez. |

## Uygulama nasıl çalışıyor? (kısa akış)

1. Kullanıcı **HomeScreen**'de kestirme ekler; **EditScreen** formu doldurulup kaydedilir.
2. **Auto** kestirmeyi `SharedPreferences`'a yazar ve Android'e "şu saatte beni uyandır" diye alarm kurar.
3. Saat gelince Android **RunService**'i başlatır; servis **Steps** ile adımları sırayla çalıştırır (Wi-Fi aç, uygulama aç…).
4. Telefon yeniden başlarsa **BootReceiver** alarmları tekrar kurar.

## Dosya ağacı

```
AndroCuts/
├── CLAUDE.md
├── README.md
├── docs/
│   └── dosya-agaci.md
├── guncelle.sh
├── build.gradle
├── settings.gradle
├── gradle.properties
├── .gitignore
├── gradlew, gradlew.bat, gradle/wrapper/
└── app/
    ├── build.gradle
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/batu/androcuts/
        │   │   ├── MainActivity.java
        │   │   ├── Auto.java
        │   │   ├── Steps.java
        │   │   ├── AppPrefs.java
        │   │   ├── Perms.java
        │   │   ├── RunService.java
        │   │   ├── RunActivity.java
        │   │   ├── RunTile.java
        │   │   ├── ClickService.java
        │   │   ├── WakeActivity.java
        │   │   ├── BootReceiver.java
        │   │   ├── AdminReceiver.java
        │   │   └── ui/
        │   │       ├── Ui.java
        │   │       ├── Screen.java
        │   │       ├── screen/     (HomeScreen, EditScreen)
        │   │       ├── component/  (ShortcutCard, SwipeToDelete, SettingsDrawer, OptionGroup, Fab)
        │   │       └── dialog/     (Sheet, TimeSheet, DaySheet, StepPicker)
        │   └── res/
        │       ├── values/        (strings, colors, styles, ids)
        │       ├── values-tr/     (strings)
        │       ├── values-night/  (colors, styles)
        │       ├── drawable/      (simgeler)
        │       ├── mipmap-anydpi-v26/ (uygulama ikonu)
        │       └── xml/           (access, admin)
        └── test/java/com/batu/androcuts/
            ├── StepsTest.java, StoreTest.java, UiTest.java
            ├── SettingsTest.java, NextTest.java, LocaleTest.java
```

## Kök klasör

| Dosya | Ne işe yarar |
|---|---|
| `CLAUDE.md` | Projede çalışan yapay zekâ asistanına verilen kurallar: test yazma, Türkçe yorum, metinlerin `strings.xml`'de olması, paket adının değişmemesi. |
| `README.md` | Uygulamanın özellikleri, kurulumu, izinleri ve bilinen sınırları. |
| `docs/dosya-agaci.md` | Bu belge. |
| `guncelle.sh` | Tek komutla derleyip USB ile bağlı telefona kurar ve uygulamayı açar (`npx react-native run-android` gibi). `-w` ile dosya kaydettikçe kendiliğinden yeniden kurar. |
| `build.gradle` | Kök derleme dosyası. Yalnız Android derleme eklentisinin sürümünü belirtir. |
| `settings.gradle` | Paketlerin hangi depolardan (Google, Maven) indirileceğini ve projede tek modül (`app`) olduğunu söyler. |
| `gradle.properties` | Gradle'ın genel ayarları; burada yalnız AndroidX açık. |
| `.gitignore` | Git'e girmeyecek dosyalar: derleme çıktıları, IDE dosyaları. |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/` | Gradle'ı bilgisayara kurmadan çalıştıran sarmalayıcı. `./gradlew` komutu bunu kullanır; elle düzenlenmez. |

## `app/` — uygulama modülü

| Dosya | Ne işe yarar |
|---|---|
| `app/build.gradle` | Uygulamanın `package.json`'ı gibi. Paket adı (`com.batu.androcuts`), desteklenen Android sürümleri ve test kütüphaneleri (JUnit, Robolectric) burada. |
| `app/src/main/AndroidManifest.xml` | Uygulamanın izinleri (Wi-Fi, Bluetooth, bildirim…) ve sisteme tanıtılan parçaları (sayfalar, servisler, dinleyiciler). Bir servis ya da sayfa burada yazılı değilse Android onu çalıştırmaz. |

## `app/src/main/java/com/batu/androcuts/` — ana kod

Klasör yolu paket adından gelir (`com.batu.androcuts`); Java'da her paket bir klasördür.

| Dosya | Ne işe yarar |
|---|---|
| `MainActivity.java` | Uygulamanın tek penceresi; RN'deki kök `App` bileşeni gibi. Sayfaları bir yığında tutar, geri tuşunu yönetir, sayfa geçiş animasyonunu yapar. |
| `Auto.java` | Verinin ve zamanlamanın beyni. Kestirmeleri saklar, ekler, düzenler, siler; bir sonraki çalışma saatini hesaplayıp alarm kurar. Yedekleme ve ana ekran kısayolu da burada. |
| `Steps.java` | Adım türleri (Wi-Fi aç, ekranı kapat, uygulama aç…). Her adımın telefonda gerçekten ne yaptığını ve ekranda hangi yazıyla görüneceğini tanımlar. |
| `AppPrefs.java` | Dil ve tema tercihlerini saklar ve uygular (RN'de bir `ThemeContext` + i18n ayarı gibi). |
| `Perms.java` | Özel izinlerin durumu: hangisi verilmiş, hangi adım hangi izni ister, eksikse ilgili ayar ekranını açar. |
| `RunService.java` | Kestirmenin adımlarını arka planda çalıştıran servis (Headless JS benzeri). Alarm, kısayol ya da ▶ butonu bunu başlatır; bitince son çalışmayı kaydeder. |
| `RunActivity.java` | Ana ekrana eklenen kısayolun açtığı görünmez sayfa. Kestirmeyi başlatıp hemen kapanır, kullanıcı uygulamayı görmez. |
| `RunTile.java` | Bildirim panelindeki hızlı ayarlar kutucuğu ("Kestirme çalıştır"). Dokununca kestirme listesini açar. |
| `ClickService.java` | Erişilebilirlik servisi. Ekrandaki düğmeleri metninden bulup basar; "uygulamayı kapat" adımı Ayarlar'daki "Durmaya zorla"ya böyle basar. |
| `WakeActivity.java` | "Ekranı aç" adımında bir an açılan görünmez sayfa. Ekranı yakar, şifre yoksa kilidi geçer, sonra kapanır. |
| `BootReceiver.java` | Telefon açılınca çalışan dinleyici. Telefon kapanınca alarmlar silindiği için açılışta hepsini yeniden kurar. |
| `AdminReceiver.java` | Boş bir sınıf; yalnız "cihaz yöneticisi" izni alabilmek için var. Bu izin "Ekranı kapat" adımında ekranı kilitlemeye yarar. |

## `ui/` — arayüz

Arayüz XML ya da JSX yerine tamamen Java koduyla kuruluyor. `Ui.java` RN'deki ortak stil dosyası gibi.

| Dosya | Ne işe yarar |
|---|---|
| `ui/Ui.java` | Ortak arayüz yardımcıları: `dp()` ölçü çevirici, `text()`, `card()`, `button()`, `icon()`. RN'de `<Card>`, `<Button>` gibi kendi bileşenlerini yazdığın `components/common` klasörü gibi. |
| `ui/Screen.java` | Her sayfanın taban sınıfı. `build()` RN'deki `render()` gibi görünümü kurar; `onResume()` ekran öne geldiğinde çalışır (`useFocusEffect` benzeri). |

### `ui/screen/` — sayfalar

| Dosya | Ne işe yarar |
|---|---|
| `HomeScreen.java` | Ana sayfa: başlık, ayarlar dişlisi, kestirme kartları, boşken ipucu ve "+" butonu. |
| `EditScreen.java` | Kestirme ekleme/düzenleme formu: isim, saat, günler ya da tarih, sürüklenerek sıralanan adımlar, Kaydet ve ▶ (hemen çalıştır). |

### `ui/component/` — tekrar kullanılan bileşenler

| Dosya | Ne işe yarar |
|---|---|
| `ShortcutCard.java` | Ana sayfadaki tek kestirme kartı: saat, ad, günler, adımlar, son çalışma ve aç/kapa anahtarı. Uzun basınca menü açar (atla, ana ekrana ekle, sil). |
| `SwipeToDelete.java` | Kartı sola kaydırınca arkasından çöp kutusu çıkaran sarmalayıcı (RN'deki `Swipeable` gibi). |
| `SettingsDrawer.java` | Dişliyle sağdan açılan ayarlar paneli: dil, tema, yedek ve izinlerin durumu. |
| `OptionGroup.java` | Yan yana seçenekli seçim kontrolü (segmented control); dil ve tema seçiminde kullanılır. |
| `Fab.java` | Sağ alttaki yuvarlak "+" butonu (Floating Action Button). |

### `ui/dialog/` — açılır pencereler

| Dosya | Ne işe yarar |
|---|---|
| `Sheet.java` | Alttan kayarak açılan panelin taban sınıfı (RN'deki bottom sheet). Başlık, içerik, Vazgeç/Tamam butonları. |
| `TimeSheet.java` | Saat seçici: saat ve dakika için iki kaydırmalı çark. |
| `DaySheet.java` | Gün seçici: her gün için onay kutusu ve "Belirli bir tarihte…" seçeneği. |
| `StepPicker.java` | "Adım ekle" ile açılan zincirleme pencereler: önce grup (Wi-Fi, Ekran…), sonra tür, gerekirse değer (uygulama, saniye, yüzde, metin). |

## `app/src/main/res/` — kaynaklar (metin, renk, simge)

Kodda `R.string.save`, `R.color.vurgu` gibi yazılan her şey buradan gelir. `R`, bu klasörden otomatik üretilen bir sınıftır.

| Dosya | Ne işe yarar |
|---|---|
| `values/strings.xml` | İngilizce metinler (varsayılan dil); `en.json` gibi. |
| `values-tr/strings.xml` | Türkçe metinler; telefon Türkçeyse Android bunları kendiliğinden seçer. |
| `values/colors.xml` | Açık tema renkleri: zemin, kart, yazı, vurgu, tehlike… |
| `values-night/colors.xml` | Koyu tema renkleri; adlar aynı, değerler koyu. |
| `values/styles.xml` | Açık tema: hangi rengin nerede kullanılacağı (durum çubuğu, pencereler). |
| `values-night/styles.xml` | Koyu temanın aynı ayarları. |
| `values/ids.xml` | Kodda kullanılan sabit kimlikler; erişilebilirlikteki "adımı yukarı/aşağı taşı" eylemleri için. |
| `xml/access.xml` | Erişilebilirlik servisinin ayarları: ekranı okuyabilsin ve pencere değişikliklerini görsün. |
| `xml/admin.xml` | Cihaz yöneticisinin hangi yetkiyi istediği: yalnız ekranı kilitlemek. |
| `mipmap-anydpi-v26/ic_launcher.xml` | Uygulama ikonu; telefonun ikon şekline (daire, yuvarlak kare) kendiliğinden uyar. |

### `res/drawable/` — simgeler

Hepsi vektör çizim (SVG benzeri XML). Çoğu Google'ın Material Icons setinden.

| Dosya | Nerede kullanılır |
|---|---|
| `ic_launcher_fg.xml` | Uygulama ikonunun ön yüzü: saat kadranı ve şimşek. |
| `ic_notify.xml` | Bildirim çubuğundaki küçük simge. |
| `ic_add.xml` | "+" butonu ve "Adım ekle". |
| `ic_arrow_back.xml` | Geri okları. |
| `ic_check.xml` | Ayarlarda verilmiş izin işareti (✓). |
| `ic_close.xml` | Kapat (X), adım silme ve verilmemiş izin işareti. |
| `ic_delete.xml` | Kart kaydırılınca çıkan çöp kutusu. |
| `ic_drag_handle.xml` | Adımları sürüklemek için tutamak. |
| `ic_play_arrow.xml` | ▶ hemen çalıştır butonu ve hızlı ayarlar kutucuğu. |
| `ic_schedule.xml` | Liste boşken ortadaki saat simgesi. |
| `ic_settings.xml` | Ayarlar dişlisi. |
| `ic_theme_auto.xml`, `ic_theme_light.xml`, `ic_theme_dark.xml` | Tema seçeneklerinin simgeleri. |

## `app/src/test/` — testler (Jest gibi)

`./gradlew testDebugUnitTest` ile bilgisayarda çalışır, telefon gerekmez.

| Dosya | Ne test eder |
|---|---|
| `StepsTest.java` | Her adım türünün telefonda doğru şeyi yapması (Wi-Fi açılıyor mu, bildirim çıkıyor mu…), adım metinleri ve servislerin adımları çalıştırması. |
| `StoreTest.java` | Veri işlemleri: ekleme, düzenleme, silme, alarm kurma, atlama, yedek, kısayol. |
| `UiTest.java` | Ekranda yapılabilen her eylem: dokunma, kaydırma, uzun basma, form doldurma, adım seçme, geri. Diğer testlerin kullandığı `click`, `byText` gibi yardımcılar da burada. |
| `SettingsTest.java` | Ayarlar paneli: açma/kapama, dil ve tema seçimi, izin listesi, yedek dışa/içe aktarma. |
| `NextTest.java` | Saat hesabı: bir sonraki çalışma ne zaman (hafta sonunu atlama, tek seferlik tarih, atlama). |
| `LocaleTest.java` | Her metnin hem İngilizce hem Türkçe dosyada olması ve Java koduna sabit metin yazılmaması. |
