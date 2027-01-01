package com.ems.backend.notification;

import java.util.Objects;
import com.ems.backend.audit.AuditRepository;
import com.ems.backend.common.Workday;
import com.ems.backend.common.exception.ResourceNotFoundException;
import com.ems.backend.common.response.PageResponse;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationService {
    private final NotificationRepository notices;
    private final AuditRepository audit;

    NotificationService(NotificationRepository notices, AuditRepository audit) {
        this.notices = notices;
        this.audit = audit;
    }

    public void notifyEmployee(Long employee, String title, String message, String type) {
        notices.send(Objects.requireNonNull(employee), title, message, type);
    }

    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'PUBLISH_ANNOUNCEMENT')")
    public int announce(Long actor, String title, String message) {
        int count = notices.send(null, title, message, "ANNOUNCEMENT");
        audit.record(actor, "Announcement published", actor);
        return count;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationRepository.Notice> list(Long recipient, int page, int size) {
        var pageable = Workday.page(page, size);
        return PageResponse.from(new PageImpl<>(notices.list(recipient, size, pageable.getOffset()),
                pageable, notices.count(recipient, false)));
    }

    @Transactional(readOnly = true)
    public long unread(Long recipient) {
        return notices.count(recipient, true);
    }

    public void read(Long recipient, Long id) {
        if (notices.read(recipient, id) == 0 && id != null) {
            throw new ResourceNotFoundException("Notification could not be found.");
        }
    }
}
