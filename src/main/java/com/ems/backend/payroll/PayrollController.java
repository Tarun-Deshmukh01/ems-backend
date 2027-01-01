package com.ems.backend.payroll;

import java.time.YearMonth;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.*;
import com.ems.backend.payroll.PayrollService.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payroll")
public class PayrollController {
    private final PayrollService service;

    PayrollController(PayrollService service) {
        this.service = service;
    }

    public record MonthRequest(@NotNull YearMonth month) {}

    @PostMapping("/periods")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Period> create(@Valid @RequestBody MonthRequest month, @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest req) {
        return ApiResponse.success("Payroll period created successfully.", service.create(month.month(), user.id()), req.getRequestURI());
    }

    @GetMapping("/periods")
    public ApiResponse<PageResponse<Period>> periods(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, HttpServletRequest req) {
        return ApiResponse.success("Payroll periods fetched successfully.", service.periods(page, size), req.getRequestURI());
    }

    @GetMapping("/periods/{id}")
    public ApiResponse<Period> period(@PathVariable Long id, HttpServletRequest req) {
        return ApiResponse.success("Payroll period fetched successfully.", service.period(id), req.getRequestURI());
    }

    @PostMapping("/periods/{id}/process")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Slip> process(@PathVariable Long id, @Valid @RequestBody Input input,
            @AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("Payroll processed successfully.", service.process(id, input, user.id()), req.getRequestURI());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Slip> createSlip(@RequestParam Long periodId, @Valid @RequestBody Input input,
            @AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return process(periodId, input, user, req);
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<Slip> approve(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest req) {
        return ApiResponse.success("Payroll approved successfully.", service.advance(id, false, user.id()), req.getRequestURI());
    }

    @PostMapping("/{id}/mark-paid")
    public ApiResponse<Slip> pay(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest req) {
        return ApiResponse.success("Payroll marked paid successfully.", service.advance(id, true, user.id()), req.getRequestURI());
    }

    @GetMapping({"", "/employee/{employeeId}"})
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_PAYROLL')")
    public ApiResponse<PageResponse<Slip>> list(@PathVariable(required = false) Long employeeId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal AuthenticatedUser user, HttpServletRequest req) {
        return ApiResponse.success("Payroll details fetched successfully.",
                service.list(user, false, employeeId, page, size), req.getRequestURI());
    }

    @GetMapping({"/me", "/me/history"})
    public ApiResponse<PageResponse<Slip>> mine(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest req) {
        return ApiResponse.success("Payroll details fetched successfully.",
                service.list(user, true, null, page, size), req.getRequestURI());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') and @roleAccess.allows(authentication, 'MANAGE_PAYROLL')")
    public ApiResponse<Slip> get(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest req) {
        return ApiResponse.success("Payroll details fetched successfully.", service.get(id, user, false), req.getRequestURI());
    }

    @GetMapping("/me/{id}")
    public ApiResponse<Slip> own(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest req) {
        return ApiResponse.success("Payroll details fetched successfully.", service.get(id, user, true), req.getRequestURI());
    }
}
