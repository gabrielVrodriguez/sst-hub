package com.ssthub.application.exam;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

/**
 * Writes clinic request log entries in their own transaction ({@code REQUIRES_NEW}), so an entry
 * survives when the surrounding work fails and rolls back: failed requests are the ones most worth
 * tracing. It is a separate bean because transaction interceptors only apply to calls that go
 * through the CDI proxy (self-invocation would silently ignore the annotation).
 */
@ApplicationScoped
@Transactional(Transactional.TxType.REQUIRES_NEW)
public class ClinicRequestRecorder {

    static final int SUMMARY_MAX = 255;

    private ClinicRequestLog log;

    /** Required by CDI to create the client proxy. */
    protected ClinicRequestRecorder() {
    }

    @Inject
    public ClinicRequestRecorder(ClinicRequestLog log) {
        this.log = log;
    }

    public void record(Long examId, ClinicRequestEntry entry) {
        String summary = entry.getSummary();
        if (summary != null && summary.length() > SUMMARY_MAX) {
            entry = new ClinicRequestEntry(entry.getRequestedAt(), entry.getOutcome(), entry.getDurationMillis(),
                    summary.substring(0, SUMMARY_MAX));
        }
        log.record(examId, entry);
    }
}
