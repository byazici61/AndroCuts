// LocaleTest.java — Dil testleri: her metin her dilde var mı, yer tutucular eşleşiyor mu, Java'da sabit
// arayüz metni var mı; Türkçe, İngilizce ve desteklenmeyen dilde arayüzün doğru dilde çıkması.
package com.batu.androcuts;

import static org.junit.Assert.*;

import android.app.Application;
import android.view.View;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.w3c.dom.*;

/** Arayüz cihaz diline göre: Türkçe cihazda Türkçe, diğer her dilde İngilizce. */
@RunWith(RobolectricTestRunner.class)
public class LocaleTest {
    static final File RES = new File("src/main/res"); // Gradle birim testleri app/ klasöründe çalışır

    /** values-* altındaki her strings.xml'de İngilizcedeki tüm anahtarlar ve aynı yer tutucular olmalı. */
    @Test public void everyStringExistsInEveryLanguage() throws Exception {
        Map<String, String> en = strings(new File(RES, "values/strings.xml"));
        for (File dir : Objects.requireNonNull(RES.listFiles((d, n) -> n.startsWith("values-")))) {
            File f = new File(dir, "strings.xml");
            if (!f.exists()) continue;
            Map<String, String> other = strings(f);
            assertEquals(dir.getName() + " anahtarları", en.keySet(), other.keySet());
            for (String k : en.keySet()) // %1$s gibi yer tutucular ve dizi uzunlukları da aynı olmalı
                assertEquals(dir.getName() + "/" + k, placeholders(en.get(k)), placeholders(other.get(k)));
        }
    }

    /** Java kodunda setText("...") gibi harf içeren sabit arayüz metni olmamalı. */
    @Test public void noHardcodedUiTextInCode() throws Exception {
        // setText("Merhaba") gibi harf içeren sabit metinler yasak; strings.xml kullanılmalı.
        Pattern p = Pattern.compile("(setText|setHint|setTitle|setMessage|setContentDescription|toast|text|button|label|Fab)\\((\\w+, )?\"[^\"]*\\p{L}");
        List<String> bad = new ArrayList<>();
        try (var files = Files.walk(new File("src/main/java").toPath())) {
            for (var f : (Iterable<java.nio.file.Path>) files.filter(x -> x.toString().endsWith(".java"))::iterator) {
                List<String> lines = Files.readAllLines(f);
                for (int i = 0; i < lines.size(); i++) if (p.matcher(lines.get(i)).find()) bad.add(f.getFileName() + ":" + (i + 1));
            }
        }
        assertEquals("Sabit arayüz metni", List.of(), bad);
    }

    /** Türkçe cihazda gün metinleri ve büyük harfli başlık (i → İ) doğru. */
    @Test @Config(qualifiers = "tr") public void turkish() {
        Application app = RuntimeEnvironment.getApplication();
        assertEquals("Hafta içi", Auto.days(app, 0b0011111));
        assertEquals("Her gün", Auto.days(app, 0b1111111));
        assertEquals("Hafta sonu", Auto.days(app, 0b1100000));
        assertEquals("Pzt Paz", Auto.days(app, 1 | 1 << 6));
        assertEquals("Gün seçilmedi (çalışmaz)", Auto.days(app, 0));
        assertEquals("İSİM", com.batu.androcuts.ui.Ui.label(app, app.getString(R.string.name)).getText().toString()); // i → İ
    }

    /** İngilizce cihazda gün ve adım metinleri, ana sayfa ve yeni kestirme formu İngilizce. */
    @Test @Config(qualifiers = "en") public void english() {
        Application app = RuntimeEnvironment.getApplication();
        assertEquals("Weekdays", Auto.days(app, 0b0011111));
        assertEquals("Mon Sun", Auto.days(app, 1 | 1 << 6));
        assertEquals("Turn Wi-Fi on → Wait 5 s → Open x.y", Steps.steps(app, new JSONArray().put("WIFI_ON").put("WAIT:5").put("OPEN:x.y")));
        assertEquals("Media volume 40%", Steps.label(app, "VOLUME:MEDIA:40"));
        assertEquals("Brightness 70%", Steps.label(app, "BRIGHTNESS:70"));
        assertEquals("Ringer: Silent", Steps.label(app, "RINGER:SILENT"));
        assertEquals("Turn Do Not Disturb on", Steps.label(app, "DND_ON"));
        assertEquals("NAME", com.batu.androcuts.ui.Ui.label(app, app.getString(R.string.name)).getText().toString());

        StoreTest.seed(app, "Work start", "Work end");
        MainActivity act = Robolectric.buildActivity(MainActivity.class).setup().get();
        View page = act.findViewById(android.R.id.content);
        assertNotNull(UiTest.byText(page, "AndroCuts"));
        assertNotNull(UiTest.byText(page, "Work start · Weekdays"));
        UiTest.click(UiTest.byDesc(page, "New shortcut"));
        page = act.findViewById(android.R.id.content);
        assertNotNull(UiTest.byText(page, "New shortcut"));
        assertNotNull(UiTest.byText(page, null, "Add step"));
        UiTest.click(UiTest.byText(page, "Save")); // isim ve adım yokken pasif: kaydetmez
        assertNull(Auto.find(act, 3));
        assertNotNull(UiTest.byText(act.findViewById(android.R.id.content), "New shortcut"));
    }

    /** Desteklenmeyen dilde (Almanca) arayüz İngilizceye düşer. */
    @Test @Config(qualifiers = "de") public void unsupportedLanguageFallsBackToEnglish() {
        Application app = RuntimeEnvironment.getApplication();
        assertEquals("AndroCuts", app.getString(R.string.app_name));
        assertEquals("Every day", Auto.days(app, 0b1111111));
    }

    /** strings.xml → ad → metin (diziler öğeleri | ile birleştirilmiş). */
    static Map<String, String> strings(File f) throws Exception {
        Document d = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f);
        Map<String, String> out = new TreeMap<>();
        NodeList all = d.getDocumentElement().getChildNodes();
        for (int i = 0; i < all.getLength(); i++) {
            if (!(all.item(i) instanceof Element)) continue;
            Element e = (Element) all.item(i);
            if (e.getTagName().equals("string-array")) {
                NodeList items = e.getElementsByTagName("item");
                StringJoiner j = new StringJoiner("|");
                for (int k = 0; k < items.getLength(); k++) j.add(items.item(k).getTextContent());
                out.put("array/" + e.getAttribute("name"), j.toString());
            } else out.put(e.getAttribute("name"), e.getTextContent());
        }
        return out;
    }

    /** Metindeki %1$s / %1$d yer tutucularını ve dizi ayırıcılarını sırasıyla birleştirir (karşılaştırma için). */
    static String placeholders(String s) {
        StringBuilder b = new StringBuilder();
        Matcher m = Pattern.compile("%\\d\\$[sd]|\\|").matcher(s);
        while (m.find()) b.append(m.group());
        return b.toString();
    }
}
