package com.ems.backend.attendance;

import java.time.LocalDate;
import java.time.YearMonth;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {
    private final AttendanceService service;

    AttendanceController(AttendanceService service) {
        this.service = service;
    }

    @PostMapping("/check-in")
    public ApiResponse<AttendanceView> checkIn(@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("You have checked in successfully.", service.punch(user, true), req.getRequestURI());
    }

    @PostMapping("/check-out")
    public ApiResponse<AttendanceView> checkOut(@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("You have checked out successfully.", service.punch(user, false), req.getRequestURI());
    }

    @GetMapping("/me/today")
    public ApiResponse<AttendanceView> today(@AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("Today's attendance fetched successfully.", service.today(user), req.getRequestURI());
    }

    @GetMapping("/me")
    public ApiResponse<PageResponse<AttendanceView>> mine(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) LocalDate start, @RequestParam(required = false) LocalDate end,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        return ApiResponse.success("Attendance fetched successfully.",
                service.history(user, null, true, start, end, page, size), req.getRequestURI());
    }

    @GetMapping("/me/monthly")
    public ApiResponse<PageResponse<AttendanceView>> monthly(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam YearMonth month, HttpServletRequest req) {
        return mine(user, month.atDay(1), month.atEndOfMonth(), 0, 31, req);
    }

    @GetMapping({"", "/employee/{employeeId}", "/team", "/team/{employeeId}"})
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<PageResponse<AttendanceView>> history(@AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable(required = false) Long employeeId,
            @RequestParam(required = false) LocalDate start, @RequestParam(required = false) LocalDate end,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        return ApiResponse.success("Attendance fetched successfully.",
                service.history(user, employeeId, false, start, end, page, size), req.getRequestURI());
    }

    @GetMapping("/{id}")
    public ApiResponse<AttendanceView> get(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest req) {
        return ApiResponse.success("Attendance fetched successfully.", service.get(id, user), req.getRequestURI());
    }

    @PatchMapping("/{id}/correction")
    public ApiResponse<AttendanceView> correct(@PathVariable Long id, @Valid @RequestBody AttendanceService.Correction body,
            @AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("Attendance corrected successfully.", service.correct(id, body, user), req.getRequestURI());
    }

    @PutMapping("/{id}")
    public ApiResponse<AttendanceView> replace(@PathVariable Long id, @Valid @RequestBody AttendanceService.Correction body,
            @AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return correct(id, body, user, req);
    }
}
