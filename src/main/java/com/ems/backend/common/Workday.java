package com.ems.backend.common;

import java.time.*;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.exception.BusinessException;
import com.ems.backend.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
public class Workday {
    private final ZoneId zone;
    private final LocalTime boundary;

    public Workday(@Value("${APP_TIMEZONE:Asia/Kolkata}") String zone,
            @Value("${WORKDAY_START:00:00}") String start) {
        this.zone = ZoneId.of(zone);
        this.boundary = LocalTime.parse(start);
    }

    public LocalDate date(Instant instant) {
        var local = instant.atZone(zone);
        return local.toLocalTime().isBefore(boundary) ? local.toLocalDate().minusDays(1) : local.toLocalDate();
    }

    public static Long employee(AuthenticatedUser user) {
        if (user.employeeId() == null) throw new ResourceNotFoundException("No employee profile is linked to this account.");
        return user.employeeId();
    }

    public static PageRequest page(int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new BusinessException("Choose a valid page and a size between 1 and 100.");
        }
        return PageRequest.of(page, size);
    }
}
