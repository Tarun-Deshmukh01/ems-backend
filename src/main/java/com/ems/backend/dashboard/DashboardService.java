package com.ems.backend.dashboard;

import java.util.List;

import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.dashboard.DashboardResponse.Activity;
import com.ems.backend.dashboard.DashboardResponse.Profile;
import com.ems.backend.dashboard.DashboardResponse.Stat;

import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private static final List<Stat> SAMPLE_STATS = List.of(
            new Stat("Total employees", "1,284", "Sample workforce count"),
            new Stat("Present today", "1,096", "85.4% of sample team"),
            new Stat("On leave", "36", "Across 8 departments"),
            new Stat("Payroll overview", "$286K", "Current pay-period sample"));

    private static final List<Activity> SAMPLE_ACTIVITIES = List.of(
            new Activity(1L, "Aarav Mehta", "Joined the Product team", "10 min ago"),
            new Activity(2L, "Sara Khan", "Submitted a leave request", "42 min ago"),
            new Activity(3L, "Rohan Verma", "Completed onboarding", "2 hours ago"));

    public DashboardResponse getDashboard(AuthenticatedUser user) {
        return new DashboardResponse(
                SAMPLE_STATS,
                SAMPLE_ACTIVITIES,
                new Profile(user.fullName(), user.email()));
    }
}
