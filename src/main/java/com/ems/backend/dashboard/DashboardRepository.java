package com.ems.backend.dashboard;

import java.time.LocalDate;
import java.util.List;
import com.ems.backend.dashboard.DashboardResponse.Activity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class DashboardRepository {
    private final JdbcClient db;

    DashboardRepository(JdbcClient db) {
        this.db = db;
    }

    record Counts(long total, long active, long present, long absent, long onLeave) {}

    Counts workforce(LocalDate date, Long manager) {
        return db.sql("""
                select count(*) as total,
                       count(case when e.employment_status = 'ACTIVE' then 1 end) as active,
                       count(case when a.status = 'PRESENT' then 1 end) as present,
                       count(case when a.status = 'ABSENT' then 1 end) as absent,
                       count(case when e.employment_status = 'ON_LEAVE' or a.status = 'ON_LEAVE' then 1 end) as on_leave
                from employees e left join attendance a on a.employee_id = e.id and a.attendance_date = :day
                where (cast(:manager as bigint) is null or e.manager_id = :manager)
                """).param("day", date).param("manager", manager).query(Counts.class).single();
    }

    List<DashboardResponse.DepartmentCount> departmentSummary() {
        return db.sql("""
                select d.name, count(e.id) as employees from departments d
                left join employees e on e.department_id = d.id group by d.id, d.name
                order by count(e.id) desc, d.name limit 20
                """).query(DashboardResponse.DepartmentCount.class).list();
    }

    List<DashboardResponse.Announcement> announcements(Long user) {
        return db.sql("""
                select title, message from notifications where recipient_id = ? and notification_type = 'ANNOUNCEMENT'
                order by id desc limit 5
                """).param(user).query(DashboardResponse.Announcement.class).list();
    }

    long departments() {
        return db.sql("select count(*) from departments").query(Long.class).single();
    }

    long designations() {
        return db.sql("select count(*) from designations").query(Long.class).single();
    }

    long pendingLeave(Long manager) {
        return db.sql("""
                select count(*) from leave_requests l join employees e on e.id = l.employee_id
                where l.status = 'PENDING' and (cast(:manager as bigint) is null or e.manager_id = :manager)
                """).param("manager", manager).query(Long.class).single();
    }

    long pendingPayroll() {
        return db.sql("select count(*) from employee_payroll where status = 'PROCESSED'").query(Long.class).single();
    }

    record Personal(long present, long absent, long minutes) {}

    Personal monthly(Long employee, LocalDate today) {
        return db.sql("""
                select count(case when status = 'PRESENT' then 1 end) as present,
                       count(case when status = 'ABSENT' then 1 end) as absent,
                       coalesce(sum(work_duration_minutes), 0) as minutes
                from attendance where employee_id = ? and attendance_date between ? and ?
                """).params(employee, today.withDayOfMonth(1), today).query(Personal.class).single();
    }

    List<Activity> activities(Long employee, boolean manager) {
        return db.sql("""
                select a.id, e.first_name, e.last_name, a.check_in_at, a.check_out_at
                from attendance a join employees e on e.id = a.employee_id where
                """ + (manager ? " e.manager_id = ?" : " e.id = ?")
                + " order by a.updated_at desc, a.id desc limit 5")
                .param(employee).query((row, i) -> {
                    boolean out = row.getTimestamp(5) != null;
                    return new Activity(row.getLong(1), row.getString(2) + " " + row.getString(3),
                            out ? "Checked out" : "Checked in", row.getTimestamp(out ? 5 : 4).toInstant().toString());
                }).list();
    }
}
