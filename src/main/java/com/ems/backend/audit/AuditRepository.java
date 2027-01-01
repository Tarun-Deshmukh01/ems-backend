package com.ems.backend.audit;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AuditRepository {
    private final JdbcClient db;

    public AuditRepository(JdbcClient db) {
        this.db = db;
    }

    public void record(Long actor, String action, Long resource) {
        db.sql("insert into audit_logs(actor_user_id, action, resource_id) values (?, ?, ?)")
                .params(actor, action, resource).update();
    }

    public List<Entry> recent(int limit, int offset) {
        return db.sql("select * from audit_logs order by occurred_at desc, id desc limit ? offset ?")
                .params(limit, offset).query(Entry.class).list();
    }

    public record Entry(Long id, Long actorUserId, String action, Long resourceId, Instant occurredAt) {}
}
