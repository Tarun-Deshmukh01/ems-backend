package com.ems.backend.dashboard;

import java.util.List;

public record DashboardResponse(
        List<Stat> stats,
        List<Activity> activities,
        Profile profile,
        com.ems.backend.attendance.AttendanceView today,
        List<DepartmentCount> departments,
        List<Announcement> announcements) {

    public record DepartmentCount(String name, long employees) {}

    public record Announcement(String title, String message) {}

    public record Stat(String title, String value, String detail) {
    }

    public record Activity(Long id, String name, String action, String time) {
    }

    public record Profile(String fullName, String email) {
    }
}
