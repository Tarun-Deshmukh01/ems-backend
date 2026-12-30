package com.ems.backend.dashboard;

import java.util.List;

public record DashboardResponse(
        List<Stat> stats,
        List<Activity> activities,
        Profile profile) {

    public record Stat(String title, String value, String detail) {
    }

    public record Activity(Long id, String name, String action, String time) {
    }

    public record Profile(String fullName, String email) {
    }
}
