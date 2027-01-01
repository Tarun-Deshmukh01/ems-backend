package com.ems.backend.attendance;

import java.time.Instant;
import java.time.LocalDate;
import com.ems.backend.common.Workday;
import com.ems.backend.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AttendanceTests {
    @Test
    void midnightInIndiaStartsNextDay() {
        var calendar = new Workday("Asia/Kolkata", "00:00");
        var midnight = Instant.parse("2027-01-01T18:30:00Z");
        assertEquals(LocalDate.of(2027, 1, 1), calendar.date(midnight.minusSeconds(1)));
        assertEquals(LocalDate.of(2027, 1, 2), calendar.date(midnight));
    }

    @Test
    void durationRequiresStrictlyLaterCheckout() {
        var start = Instant.parse("2027-01-01T04:30:00Z");
        var record = new Attendance(1L, LocalDate.of(2027, 1, 1), start);
        assertThrows(BusinessException.class, () -> record.checkout(start));
        assertThrows(BusinessException.class, () -> record.checkout(start.minusSeconds(1)));
        record.checkout(start.plusSeconds(3601));
        assertEquals(60L, record.workDurationMinutes);
    }
}
