package com.airesearch.service;

import com.airesearch.dto.AdminStats;
import com.airesearch.entity.AuditAction;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminStatsService {

    private final JdbcClient jdbc;
    private final AuditService audit;

    @Transactional
    public AdminStats collect(UUID adminId, int days) {
        Instant from = Instant.now().minus(days, ChronoUnit.DAYS);
        var stats = new AdminStats(
                from,
                users(from),
                countByStatus("SELECT status, count(*) AS total FROM document GROUP BY status", null),
                answers(from),
                countByStatus(
                        "SELECT status, count(*) AS total FROM agent_run WHERE created_at >= :from GROUP BY status",
                        from),
                usage(from),
                purchases(from),
                daily(from));

        audit.record(AuditAction.ADMIN_STATS_VIEWED, adminId);
        return stats;
    }

    private AdminStats.Users users(Instant from) {
        return query("""
                SELECT count(*) AS total,
                       count(*) FILTER (WHERE created_at >= :from) AS joined,
                       count(email_verified_at) AS verified,
                       count(*) FILTER (WHERE status = 'DISABLED') AS disabled,
                       (SELECT count(DISTINCT user_id) FROM ai_interaction WHERE created_at >= :from) AS asking
                FROM app_user
                """, from)
                .query(AdminStats.Users.class)
                .single();
    }

    private AdminStats.Answers answers(Instant from) {
        return query("""
                SELECT count(*) AS total,
                       count(*) FILTER (WHERE outcome = 'DELIVERED') AS delivered,
                       count(*) FILTER (WHERE outcome = 'WITHHELD') AS withheld,
                       count(*) FILTER (WHERE outcome = 'REFUSED') AS refused,
                       count(flagged_at) AS reported_wrong,
                       round(avg(confidence), 3) AS average_confidence,
                       COALESCE(round(avg(latency_millis)), 0) AS average_latency_millis
                FROM ai_interaction
                WHERE created_at >= :from
                """, from)
                .query(AdminStats.Answers.class)
                .single();
    }

    private AdminStats.Usage usage(Instant from) {
        return query("""
                SELECT COALESCE(sum(input_tokens), 0) AS input_tokens,
                       COALESCE(sum(output_tokens), 0) AS output_tokens,
                       COALESCE(sum(provider_cost_usd), 0) AS provider_cost_usd,
                       COALESCE(sum(provider_cost_usd) FILTER (WHERE key_source = 'PLATFORM'), 0)
                           AS platform_cost_usd,
                       COALESCE(sum(credits_charged), 0) AS credits_charged
                FROM provider_usage
                WHERE created_at >= :from
                """, from)
                .query(AdminStats.Usage.class)
                .single();
    }

    private AdminStats.Purchases purchases(Instant from) {
        return query("""
                SELECT count(*) AS paid,
                       COALESCE(sum(credits), 0) AS credits_sold,
                       COALESCE(sum(amount_minor), 0) AS amount_minor
                FROM credit_purchase
                WHERE status = 'PAID' AND completed_at >= :from
                """, from)
                .query(AdminStats.Purchases.class)
                .single();
    }

    private List<AdminStats.Day> daily(Instant from) {
        return query("""
                SELECT CAST(created_at AT TIME ZONE 'UTC' AS date) AS date,
                       count(*) AS answers,
                       count(*) FILTER (WHERE outcome = 'DELIVERED') AS delivered
                FROM ai_interaction
                WHERE created_at >= :from
                GROUP BY 1
                ORDER BY 1
                """, from)
                .query(AdminStats.Day.class)
                .list();
    }

    private Map<String, Long> countByStatus(String sql, Instant from) {
        var statement = from == null ? jdbc.sql(sql) : query(sql, from);
        Map<String, Long> counts = new LinkedHashMap<>();
        statement.query(row -> {
            counts.put(row.getString("status"), row.getLong("total"));
        });
        return counts;
    }

    private JdbcClient.StatementSpec query(String sql, Instant from) {
        return jdbc.sql(sql).param("from", Timestamp.from(from));
    }
}
