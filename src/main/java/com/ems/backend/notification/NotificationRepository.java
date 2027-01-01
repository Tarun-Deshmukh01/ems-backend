package com.ems.backend.notification;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class NotificationRepository {
    private final JdbcClient db;

    NotificationRepository(JdbcClient db) {
        this.db = db;
    }

    public record Notice(Long id, String title, String message, String notificationType, boolean isRead, Instant createdAt) {}

    List<Notice> list(Long recipient, int limit, long offset) {
        return db.sql("""
                select id, title, message, notification_type, is_read, created_at from notifications
                where recipient_id = ? order by id desc limit ? offset ?
                """).params(recipient, limit, offset).query(Notice.class).list();
    }

    long count(Long recipient, boolean unread) {
        return db.sql("select count(*) from notifications where recipient_id = ? and (? = false or is_read = false)")
                .params(recipient, unread).query(Long.class).single();
    }

    int read(Long recipient, Long id) {
        return db.sql("""
                update notifications set is_read = true where recipient_id = :recipient
                and (cast(:id as bigint) is null or id = :id)
                """).param("recipient", recipient).param("id", id).update();
    }

    int send(Long employee, String title, String message, String type) {
        return db.sql("""
                insert into notifications(recipient_id, title, message, notification_type)
                select id, :title, :message, :type from ems_users where status = 'ACTIVE'
                and (cast(:employee as bigint) is null or employee_id = :employee)
                """).param("employee", employee).param("title", title).param("message", message)
                .param("type", type).update();
    }
}
