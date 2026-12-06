# AndroCuts

**Andro**id + short**Cuts**: telefonda belirlediğin saatlerde ve günlerde sırayla adımlar çalıştıran kişisel bir otomasyon uygulaması.
Mağazada yayınlanmıyor; USB ile bağlı telefona ADB üzerinden kuruluyor. İzinleri uygulama, ihtiyaç duyduğu anda kendisi istiyor.

Uygulama boş gelir; örnek kullanım: hafta içi 09:00'da Wi-Fi'yi aç → ekranı aç → Teams'i aç; 18:00'de Teams'i kapat → Wi-Fi'yi kapat → ekranı kapat.

## Özellikler

- Her kestirmenin bir adı, saati, çalışacağı günler ve sıralı adımları var.
- Adım türleri (seçicide konuya göre gruplu: önce Wi-Fi, Ekran, Ses… seçilir, sonra açmak mı kapatmak mı; açılan her pencerede ← bir öncekine döner):
  - Wi-Fi aç / kapat, Bluetooth aç / kapat
  - Ekranı aç / kapat, parlaklık (%), ekran zaman aşımı (sn)
  - Feneri aç / kapat
  - Zil modu (normal / titreşim / sessiz), ses seviyesi (medya / zil / alarm, %), Rahatsız Etmeyin aç / kapat
  - Medya kontrolü (çal/duraklat, sonraki, önceki): o an çalan uygulamaya gider
  - Herhangi bir uygulamayı aç / kapat (zorla durdur)
  - Tüm uygulamaları kapat: "Son uygulamalar"daki Tümünü kapat / Clear all butonuna basar; bulunamazsa arka plan işlemlerini öldürür
  - Bağlantı aç (ör. Teams toplantı linki; `https://` yazılmazsa eklenir)
  - Bildirim göster (hatırlatma), titret (sn)
  - N saniye bekle
- Formun altında sabit duran "Kestirme çalıştığında bildirim göster" seçiliyse kestirme bitince "Kestirme çalıştı" bildirimi gelir.
- Kaydet ve ▶, isim ve en az bir adım girilene kadar pasif. Düzenleme sayfasının başlığındaki ▶ ekrandaki adımları (kaydedilmemiş olsalar da) hemen çalıştırır; ana ekrandaki anahtarla kestirme açılıp kapatılır.
- Karta dokununca düzenleme sayfası açılır (isim, saat ve günler alttan açılan seçicilerle, numaralı adımlar; adımlar basılı tutup sürüklenerek sıralanır). Kart sola kaydırılınca çıkan çöp kutusuyla ya da uzun basınca açılan menüden, onaydan sonra silinir. Yeni kestirme sağ alttaki **+** butonuyla eklenir.
- Gün seçicideki "Belirli bir tarihte…" ile kestirme tekrarlamaz, yalnız seçilen gün çalışır; günler yeniden seçilince tarih kalkar.
- Karta uzun basınca menü: **Bir sonrakini atla** (bir kez atlanır, sonra normal devam eder; kartta "Bir sonraki çalışma atlanacak" yazar, aynı menüden geri alınır), **Ana ekrana ekle** (dokununca kestirmeyi uygulamayı açmadan çalıştıran kısayol; kestirme silinince kısayol devre dışı kalır), **Sil**.
- Hızlı ayarlar kutucuğu **Kestirme çalıştır**: bildirim panelindeki düzenleme ekranından eklenir; dokununca kestirme listesi açılır, seçilen hemen çalışır.
- Kartta son çalışma zamanı görünür; hata veren adım varsa satır kırmızı olur ve adımlar yazılır (yalnız kayıtlı kestirmenin alarm, kısayol ya da kutucukla çalışması kaydedilir; düzenleme sayfasındaki ▶ kaydetmez).
- Alarmlar Doze modunda da tam saatinde tetiklenir, telefon yeniden başlayınca kendiliğinden yeniden kurulur.
- Sağ üstteki ⚙ ile sağdan açılan ayarlar paneli:
  - **Dil:** Sistem (Türkçe cihazda Türkçe, diğer dillerde İngilizce), Türkçe, English
  - **Tema:** Otomatik (sistemle aynı), Açık, Koyu
  - **Yedek:** Dışa aktar, kestirmeleri seçilen JSON dosyasına yazar; İçe aktar, dosyadaki kestirmeleri mevcutların yanına ekler (hiçbiri silinmez, tekrar içe aktarmak kopya oluşturur). Dosyada bozuk bir kestirme varsa hiçbiri eklenmez.
  - **İzinler:** her iznin (erişilebilirlik dahil) verilip verilmediği ✓ / ✗ ile; panel her açılışta yeniden okur, eksik izne dokununca istenir. Görülmemiş eksik izin varsa ⚙ üzerinde kırmızı nokta çıkar; panel açılınca kalkar

## Kurulum

Gerekenler: Android SDK (`adb`), JDK 17, telefonda USB hata ayıklama açık.

```bash
./guncelle.sh
```

Uygulamayı derler, bağlı telefona kurar ve açar. İzinler betikle verilmez: bir adım eklenirken o adımın ihtiyaç duyduğu izin eksikse uygulama nedenini söyleyip ilgili sistem ayarını açar.

| İzin | Hangi adımlar isteyince |
|---|---|
| Cihaz yöneticisi | Ekranı kapat |
| Arka plandan uygulama açma (`SYSTEM_ALERT_WINDOW`) | Ekranı aç, uygulama aç, bağlantı aç |
| Pil optimizasyonu istisnası | İlk kestirme kaydedilince (alarmlar gecikmesin) |
| Erişilebilirlik servisi | Uygulama kapat, tüm uygulamaları kapat |
| Rahatsız Etmeyin erişimi | Zil modu, ses seviyesi, Rahatsız Etmeyin |
| `WRITE_SETTINGS` | Parlaklık, ekran zaman aşımı |
| Bildirimler | Bildirim göster |

İzinlerin durumu Ayarlar panelindeki İzinler bölümünde görünür; eksik olana dokununca istenir.

### Geliştirirken hızlı güncelleme

Kod değişikliklerini telefona yansıtmak için:

```bash
./guncelle.sh      # derle, kur (izinler ve veriler korunur), uygulamayı aç — birkaç saniye
./guncelle.sh -w   # dosya kaydettikçe otomatik yükle (Ctrl+C ile çık)
```

## Nasıl çalışıyor

- **Zamanlama:** `AlarmManager.setAlarmClock` her kestirmenin bir sonraki çalışma zamanına kurulur; tetiklenince `RunService` (ön plan servisi) adımları sırayla çalıştırır ve bir sonraki alarmı kurar.
- **Wi-Fi:** `WifiManager.setWifiEnabled`. Android 10+ hedefleyen uygulamalara bu kapalı olduğu için uygulama bilerek `targetSdk 28` ile derleniyor.
- **Ekranı açma:** Wake lock + `WakeActivity` (ekranı açar, kilit ekranını geçmeye çalışır).
- **Ekranı kapatma:** Cihaz yöneticisi ile `lockNow()`.
- **Bluetooth:** `BluetoothAdapter.enable/disable` (yine `targetSdk 28` sayesinde izinli).
- **Fener:** `CameraManager.setTorchMode`, flaşı olan ilk kamerada.
- **Ses / zil / Rahatsız Etmeyin:** `AudioManager` ve `NotificationManager.setInterruptionFilter` (Rahatsız Etmeyin "Öncelikli" moda alınır; istisnaların korunur).
- **Parlaklık / zaman aşımı:** `Settings.System`; parlaklık elle moda alınır.
- **Medya:** `AudioManager.dispatchMediaKeyEvent` ile medya tuşu basılır.
- **Uygulama kapatma:** `ClickService` (erişilebilirlik servisi) Ayarlar → Uygulama bilgisi ekranını açıp "Durmaya zorla" → "Tamam"a basar. Kapatma sırasında ekran birkaç saniye açılır.
- **Saklama:** Kestirmeler `SharedPreferences` içinde JSON olarak tutulur (`date` tek seferlik tarih, `skip` atlanacak çalışmanın zamanı, `lastRun` / `failed` son çalışma).
- **Kısayol ve kutucuk:** `ShortcutManager.requestPinShortcut` → görünmez `RunActivity`; `RunTile` (`TileService`) listeyi `showDialog` ile açar. İkisi de `RunService`'i kestirmenin id'siyle başlatır.

## Bilinen sınırlar

- Telefonda PIN/desen kilidi varsa ekran açılır ama uygulamalar kilidin arkasında kalır, uygulama kapatma da çalışmaz.
- Mobil veri root olmadan açılıp kapatılamıyor; bu yüzden adım olarak yok.
- Uygulama Ayarlar'dan zorla durdurulursa Android erişilebilirlik servisini de kapatır; Ayarlar → İzinler'den dokunup yeniden açılır.
- "Durmaya zorla" düğmesi metinle bulunuyor (Samsung Türkçe/İngilizce arayüze göre); farklı bir arayüzde metin değişirse `ClickService` güncellenmeli.

## Proje yapısı

```
app/src/main/java/com/batu/androcuts/
  MainActivity.java   Tek Activity: sayfa yığını (open / geri tuşu), dil/tema uygulanması, yedek dosyası okuma/yazma
  AppPrefs.java       Dil ve tema tercihleri; wrap() ile Activity/Service'e uygulanır
  Auto.java           Saklama (load/save/add/update), yedek (export/importJson), zamanlama (next, tarih, atlama), kısayol (pin), gün ve son çalışma metinleri
  Steps.java          Adım türleri: kodlar (STEP_CODES), çalıştırma (run/step), adım metinleri (label/steps)
  ui/
    Ui.java           Ortak görünüm yardımcıları (dp, vbox, shape, text, label, card, button, toast)
    Screen.java       Sayfa taban sınıfı: build(), onResume(), onBack(), onSave()/onRestore()
    screen/           Sayfalar — HomeScreen: kestirme listesi, EditScreen: ekleme/düzenleme formu
    component/        Tekrar kullanılan görünümler — ShortcutCard, Fab, SettingsDrawer, OptionGroup, SwipeToDelete
    dialog/           Pencereler — StepPicker (adım/uygulama seçimi), Sheet (alttan açılan panel tabanı), TimeSheet (çarklı saat seçici), DaySheet (onay kutulu gün seçici)
  Perms.java          Özel izinler: durum, hangi adımın hangi izni istediği, isteme
  RunService.java     Alarm tetiklenince adımları çalıştıran ön plan servisi; son çalışmayı kaydeder
  RunActivity.java    Ana ekran kısayolunun görünmez hedefi
  RunTile.java        Hızlı ayarlar kutucuğu
  ClickService.java   Erişilebilirlik servisi: uygulamayı zorla durdurma
  WakeActivity.java   Ekranı açıp kilit ekranını geçme
  BootReceiver.java   Açılışta alarmları yeniden kurma
  AdminReceiver.java  Cihaz yöneticisi (ekranı kapatma)
app/src/main/res/values/strings.xml      Arayüz metinleri (varsayılan: İngilizce)
app/src/main/res/values-tr/strings.xml   Türkçe karşılıkları
app/src/main/res/values/colors.xml       Açık tema renkleri (koyu: values-night/)
app/src/test/.../
  NextTest.java    Zamanlama, tek seferlik tarih, atlama
  StepsTest.java   Her adım türü (Wi-Fi, ekran, uygulama aç/kapat, bekle) ve adım metinleri
  StoreTest.java   Ekleme, düzenleme, açma/kapama, silme, alarm kurma, açılışta yeniden kurma, atlama, yedek, kısayol, son çalışma
  LocaleTest.java  Her metnin her dilde olması, Türkçe/İngilizce arayüz, koda sabit metin yazılmaması
  SettingsTest.java  Ayarlar paneli, dil/tema seçimi ve uygulanması, yedek dışa/içe aktarma
  UiTest.java      Ekrandaki tüm eylemler: çalıştır (düzenleme başlığı), anahtar, sil, ekle, düzenle, saat, günler, sıralama, gruplu adım seçici, geri, uzun basma menüsü, tarih seçimi
guncelle.sh                      Hızlı güncelleme; -w ile kaydettikçe otomatik
docs/dosya-agaci.md              Her dosyanın açıklaması (React Native karşılıklarıyla)
```

**Yeni sayfa:** `ui/screen/` altında `Screen`'den türet, `act.open(new XScreen(act))` ile aç; geri tuşu kapatır.
**Yeni bileşen:** `ui/component/` altında bir `View` alt sınıfı yaz, ortak stil için `Ui` yardımcılarını kullan.

Testler (Robolectric ile bilgisayarda çalışır, telefon gerekmez; her yeni özellik testiyle gelir):

```bash
./gradlew testDebugUnitTest
```
