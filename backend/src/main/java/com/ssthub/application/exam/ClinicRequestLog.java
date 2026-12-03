package com.ssthub.application.exam;

import java.util.List;

/** Outbound port: persistent log of clinic requests per exam. Summaries never carry personal data. */
public interface ClinicRequestLog {

    void record(Long examId, ClinicRequestEntry entry);

    /** Most recent entries first. */
    List<ClinicRequestEntry> recent(Long examId, int limit);
}
