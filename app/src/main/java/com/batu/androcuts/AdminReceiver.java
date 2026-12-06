// AdminReceiver.java — Cihaz yöneticisi alıcısı. Tek amacı "Ekranı kapat" adımının lockNow() çağırabilmesi
// için cihaz yöneticisi iznini almak; politikası res/xml/admin.xml'de (yalnız force-lock).
package com.batu.androcuts;
/** Boş alıcı: varsayılan davranış yeterli, sistem yalnız varlığını ister. */
public class AdminReceiver extends android.app.admin.DeviceAdminReceiver {}
