package com.ems.backend.leave;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/leaves")
public class LeaveController {
    private final LeaveService service;

    LeaveController(LeaveService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LeaveService.View> apply(@Valid @RequestBody LeaveService.Application body,
            @AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("Leave request submitted.", service.apply(user, body), req.getRequestURI());
    }

    @GetMapping("/me")
    public ApiResponse<PageResponse<LeaveService.View>> mine(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        return ApiResponse.success("Leave requests fetched.", service.list(user, true, page, size), req.getRequestURI());
    }

    @GetMapping({"", "/team"})
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<PageResponse<LeaveService.View>> list(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        return ApiResponse.success("Leave requests fetched.", service.list(user, false, page, size), req.getRequestURI());
    }

    @PutMapping("/{id}/review")
    public ApiResponse<LeaveService.View> review(@PathVariable Long id, @Valid @RequestBody LeaveService.Review body,
            @AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("Leave request reviewed.", service.review(id, body, user), req.getRequestURI());
    }
}
