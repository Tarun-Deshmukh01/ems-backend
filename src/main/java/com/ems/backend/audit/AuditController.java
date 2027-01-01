package com.ems.backend.audit;

import java.util.List;
import com.ems.backend.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuditController {
    private final AuditService service;

    AuditController(AuditService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/audit-logs")
    public ApiResponse<List<AuditRepository.Entry>> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest request) {
        return ApiResponse.success("Audit history fetched.", service.list(page, size), request.getRequestURI());
    }
}
