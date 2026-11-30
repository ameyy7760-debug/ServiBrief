package com.servibrief;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class SchedulerLeaseService {
    private static final Logger log = LoggerFactory.getLogger(SchedulerLeaseService.class);
    private final JdbcTemplate jdbc;

    public SchedulerLeaseService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean executeIfAcquired(String lockName, Duration leaseDuration, Runnable work) {
        String ownerId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        int acquired = jdbc.update("""
                update scheduler_locks
                   set owner_id = ?, acquired_at = ?, expires_at = ?, last_started_at = ?
                 where lock_name = ?
                   and (owner_id is null or expires_at is null or expires_at < ?)
                """, ownerId, now, now.plus(leaseDuration), now, lockName, now);
        if (acquired != 1) {
            log.debug("Scheduler lock '{}' is held by another instance", lockName);
            return false;
        }

        String failure = null;
        try {
            work.run();
            jdbc.update("update scheduler_locks set last_completed_at = ?, last_error = null where lock_name = ? and owner_id = ?",
                    Instant.now(), lockName, ownerId);
            return true;
        } catch (RuntimeException ex) {
            failure = ex.getClass().getSimpleName() + ": " + ex.getMessage();
            throw ex;
        } finally {
            jdbc.update("""
                    update scheduler_locks
                       set owner_id = null, expires_at = null, last_error = ?
                     where lock_name = ? and owner_id = ?
                    """, failure == null ? null : abbreviate(failure), lockName, ownerId);
        }
    }

    private static String abbreviate(String value) {
        return value == null || value.length() <= 1000 ? value : value.substring(0, 1000);
    }
}
