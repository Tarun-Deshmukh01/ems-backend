package com.ems.backend.notification;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class NotificationController {
    private final NotificationService service;

    NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/notifications")
    public ApiResponse<PageResponse<NotificationRepository.Notice>> list(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        return ApiResponse.success("Notifications fetched successfully.", service.list(user.id(), page, size), req.getRequestURI());
    }

    @GetMapping("/notifications/unread-count")
    public ApiResponse<Long> unread(@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("Unread count fetched successfully.", service.unread(user.id()), req.getRequestURI());
    }

    @PatchMapping({"/notifications/{id}/read", "/notifications/read-all"})
    public ApiResponse<Void> read(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable(required = false) Long id,
            HttpServletRequest req) {
        service.read(user.id(), id);
        return ApiResponse.success("Notifications marked as read.", null, req.getRequestURI());
    }

    public record Announcement(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 1000) String message) {}

    @PostMapping("/announcements")
    public ApiResponse<Integer> announce(@Valid @RequestBody Announcement body, @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest req) {
        return ApiResponse.success("Announcement published.", service.announce(user.id(), body.title(), body.message()),
                req.getRequestURI());
    }
}
