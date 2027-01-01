package com.ems.backend.dashboard;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import com.ems.backend.audit.AuditRepository;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.Workday;
import com.ems.backend.dashboard.DashboardResponse.*;
import com.ems.backend.user.UserRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private final DashboardRepository dashboard;
    private final AuditRepository audit;
    private final Workday workday;

    private final com.ems.backend.attendance.AttendanceService attendance;
    private final com.ems.backend.security.RoleAccess grants;

    DashboardService(DashboardRepository dashboard, AuditRepository audit, Workday workday,
            com.ems.backend.attendance.AttendanceService attendance, com.ems.backend.security.RoleAccess grants) {
        this.attendance = attendance;
        this.grants = grants;
        this.dashboard = dashboard;
        this.audit = audit;
        this.workday = workday;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(AuthenticatedUser user) {
        var today = workday.date(Instant.now());
        boolean admin = user.role() == UserRole.ADMIN;
        boolean manager = user.role() == UserRole.MANAGER;
        List<Stat> stats = new ArrayList<>();
        List<Activity> activities = List.of();
        if (admin || manager) {
            var counts = dashboard.workforce(today, admin ? null : Workday.employee(user));
            stats.add(new Stat(admin ? "Total employees" : "Team members", Long.toString(counts.total()),
                    counts.active() + " active"));
            stats.add(new Stat("Present today", Long.toString(counts.present()), today.toString()));
            stats.add(new Stat("Absent today", Long.toString(counts.absent()), "Recorded absences"));
            stats.add(new Stat("On leave", Long.toString(counts.onLeave()), today.toString()));
            if (admin) {
                stats.add(new Stat("Departments", Long.toString(dashboard.departments()), "All departments"));
                stats.add(new Stat("Designations", Long.toString(dashboard.designations()), "All designations"));
                var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                if (grants.allows(auth, "MANAGE_PAYROLL")) {
                    stats.add(new Stat("Pending payroll approvals", Long.toString(dashboard.pendingPayroll()), "All periods"));
                }
                if (grants.allows(auth, "READ_AUDIT")) {
                    activities = audit.recent(5, 0).stream().map(e -> new Activity(e.id(), "User " + e.actorUserId(),
                        e.action(), e.occurredAt().toString())).toList();
                }
            } else {
                activities = dashboard.activities(user.employeeId(), true);
            }
            stats.add(new Stat("Pending leave requests",
                    Long.toString(dashboard.pendingLeave(admin ? null : user.employeeId())), "Awaiting review"));
        } else if (user.employeeId() != null) {
            var counts = dashboard.monthly(user.employeeId(), today);
            stats.add(new Stat("Present days", Long.toString(counts.present()), "This month"));
            stats.add(new Stat("Absent days", Long.toString(counts.absent()), "Recorded this month"));
            stats.add(new Stat("Minutes worked", Long.toString(counts.minutes()), "Completed workdays this month"));
            activities = dashboard.activities(user.employeeId(), false);
        }
        return new DashboardResponse(stats, activities, new Profile(user.fullName(), user.email()),
                user.employeeId() == null ? null : attendance.today(user),
                admin ? dashboard.departmentSummary() : List.of(), dashboard.announcements(user.id()));
    }
}
