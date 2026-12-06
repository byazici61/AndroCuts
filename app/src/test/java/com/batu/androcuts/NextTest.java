// NextTest.java — Zamanlama hesabı testleri: bir sonraki çalışma zamanı, tek seferlik tarih ve atlama.
package com.batu.androcuts;

import static org.junit.Assert.assertEquals;
import java.util.Calendar;
import org.junit.Test;

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner.class) // org.json için
/** Saat/gün hesaplarını sabit tarihlerle (Aralık 2026) dener. */
public class NextTest {
    /** Verilen yıl, ay (1-12), gün, saat, dakikada Calendar. */
    static Calendar at(int y, int mo, int d, int h, int m) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, mo - 1, d, h, m);
        return c;
    }

    /** Cuma akşamından sonra hafta içi kestirmesi Pazartesi'ye kurulur. */
    @Test public void weekdaysSkipWeekend() {
        // 2026-12-04 Cuma 18:30 → hafta içi 09:00 → Pazartesi 2026-12-07 09:00
        assertEquals(at(2026, 12, 7, 9, 0).getTimeInMillis(), Auto.next(at(2026, 12, 4, 18, 30), 9, 0, 0b0011111));
    }

    /** Saati bugün henüz geçmediyse bugüne kurulur. */
    @Test public void laterToday() {
        assertEquals(at(2026, 12, 4, 18, 0).getTimeInMillis(), Auto.next(at(2026, 12, 4, 9, 0), 18, 0, 0b0011111));
    }

    /** Tek seferlik tarih yalnız o gün çalışır; geçmiş ya da bozuk tarih hiç çalışmaz. */
    @Test public void oneOffDateRunsOnlyThatDay() throws Exception {
        org.json.JSONObject o = Auto.make(1, "x", 9, 0, 0b1111111).put("date", "2026-12-24");
        assertEquals(at(2026, 12, 24, 9, 0).getTimeInMillis(), Auto.nextRun(o, at(2026, 12, 4, 10, 0)));
        assertEquals("tarih geçti: bir daha çalışmaz", -1, Auto.nextRun(o, at(2026, 12, 24, 9, 1)));
        assertEquals("bozuk tarih çalışmaz", -1, Auto.nextRun(o.put("date", "bozuk"), at(2026, 12, 4, 10, 0)));
    }

    /** Atlanan çalışma yerine bir sonrakine kurulur; eski atlama kaydı etkisizdir. */
    @Test public void skipJumpsToTheRunAfter() throws Exception {
        org.json.JSONObject o = Auto.make(1, "x", 9, 0, 0b1111111);
        Calendar now = at(2026, 12, 4, 10, 0);
        o.put("skip", at(2026, 12, 5, 9, 0).getTimeInMillis());
        assertEquals(at(2026, 12, 6, 9, 0).getTimeInMillis(), Auto.scheduled(o, now));
        o.put("skip", at(2026, 12, 1, 9, 0).getTimeInMillis()); // eski atlama etkisiz
        assertEquals(at(2026, 12, 5, 9, 0).getTimeInMillis(), Auto.scheduled(o, now));
    }

    /** Bugünün saati geçtiyse gelecek haftaya; hiç gün seçilmediyse -1. */
    @Test public void sameDayNextWeekAndNone() {
        // Sadece Cuma, şu an Cuma 09:00 geçmiş → gelecek Cuma
        assertEquals(at(2026, 12, 11, 9, 0).getTimeInMillis(), Auto.next(at(2026, 12, 4, 9, 0), 9, 0, 1 << 4));
        assertEquals(-1, Auto.next(at(2026, 12, 4, 9, 0), 9, 0, 0));
    }
}
