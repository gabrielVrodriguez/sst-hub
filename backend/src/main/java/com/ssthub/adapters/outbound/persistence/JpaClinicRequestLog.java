package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.exam.ClinicRequestEntry;
import com.ssthub.application.exam.ClinicRequestLog;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA implementation of the clinic request log. It joins the caller's transaction; the application's
 * {@code ClinicRequestRecorder} opens a dedicated one ({@code REQUIRES_NEW}) so entries survive failures.
 */
@ApplicationScoped
public class JpaClinicRequestLog implements ClinicRequestLog {

    @PersistenceContext(unitName = "sst-hub")
    private EntityManager entityManager;

    /** Used by CDI; the container injects the transaction-scoped entity manager. */
    public JpaClinicRequestLog() {
    }

    JpaClinicRequestLog(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void record(Long examId, ClinicRequestEntry entry) {
        entityManager.persist(new ClinicRequestLogEntity(examId, entry.getRequestedAt(), entry.getOutcome(),
                (int) Math.min(Integer.MAX_VALUE, entry.getDurationMillis()), entry.getSummary()));
    }

    @Override
    public List<ClinicRequestEntry> recent(Long examId, int limit) {
        List<ClinicRequestLogEntity> rows = entityManager.createQuery(
                        "select l from ClinicRequestLogEntity l where l.examId = :examId order by l.id desc", ClinicRequestLogEntity.class)
                .setParameter("examId", examId)
                .setMaxResults(limit)
                .getResultList();
        List<ClinicRequestEntry> entries = new ArrayList<>(rows.size());
        for (ClinicRequestLogEntity row : rows) {
            entries.add(new ClinicRequestEntry(row.getRequestedAt(), row.getOutcome(), row.getDurationMs(), row.getSummary()));
        }
        return entries;
    }
}
