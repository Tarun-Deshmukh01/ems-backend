package com.ems.backend.audit;

import java.util.List;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.Workday;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditRepository repository;

    AuditService(AuditRepository repository) {
        this.repository = repository;
    }

    public void record(String action, Long id) {
        var actor = (AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        repository.record(actor.id(), action, id);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'READ_AUDIT')")
    public List<AuditRepository.Entry> list(int page, int size) {
        var bounds = Workday.page(page, size);
        return repository.recent(size, Math.toIntExact(bounds.getOffset()));
    }
}
