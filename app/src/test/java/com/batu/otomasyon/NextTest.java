package com.batu.otomasyon;

import static org.junit.Assert.assertEquals;
import java.util.Calendar;
import org.junit.Test;

public class NextTest {
    static Calendar at(int y, int mo, int d, int h, int m) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, mo - 1, d, h, m);
        return c;
    }

    @Test public void weekdaysSkipWeekend() {
        // 2026-12-04 Cuma 18:30 → hafta içi 09:00 → Pazartesi 2026-12-07 09:00
        assertEquals(at(2026, 12, 7, 9, 0).getTimeInMillis(), Auto.next(at(2026, 12, 4, 18, 30), 9, 0, 0b0011111));
    }

    @Test public void laterToday() {
        assertEquals(at(2026, 12, 4, 18, 0).getTimeInMillis(), Auto.next(at(2026, 12, 4, 9, 0), 18, 0, 0b0011111));
    }

    @Test public void sameDayNextWeekAndNone() {
        // Sadece Cuma, şu an Cuma 09:00 geçmiş → gelecek Cuma
        assertEquals(at(2026, 12, 11, 9, 0).getTimeInMillis(), Auto.next(at(2026, 12, 4, 9, 0), 9, 0, 1 << 4));
        assertEquals(-1, Auto.next(at(2026, 12, 4, 9, 0), 9, 0, 0));
    }

    @Test public void daysLabel() {
        assertEquals("Hafta içi", Auto.days(0b0011111));
        assertEquals("Her gün", Auto.days(0b1111111));
        assertEquals("Pzt Paz", Auto.days(1 | 1 << 6));
        assertEquals("Gün seçilmedi (çalışmaz)", Auto.days(0));
    }
}
