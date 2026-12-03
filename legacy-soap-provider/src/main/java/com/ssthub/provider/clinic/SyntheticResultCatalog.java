package com.ssthub.provider.clinic;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory catalog of synthetic exam results returned by the mock clinic.
 *
 * <p>All references, professional identifiers and timestamps are fictitious.
 */
public class SyntheticResultCatalog {

    public static final String FIT_REFERENCE = "CLN-1001";
    public static final String UNFIT_REFERENCE = "CLN-1002";
    public static final String PENDING_REFERENCE = "CLN-1003";

    private final Map<String, SyntheticResult> results;

    public SyntheticResultCatalog() {
        Map<String, SyntheticResult> entries = new LinkedHashMap<>();
        register(entries, SyntheticResult.completed(FIT_REFERENCE, SyntheticResult.Conclusion.FIT,
                Instant.parse("2026-11-20T09:15:00Z"), "PRF-SYN-0001"));
        register(entries, SyntheticResult.completed(UNFIT_REFERENCE, SyntheticResult.Conclusion.UNFIT,
                Instant.parse("2026-11-21T14:40:00Z"), "PRF-SYN-0002"));
        register(entries, SyntheticResult.pending(PENDING_REFERENCE));
        this.results = Collections.unmodifiableMap(entries);
    }

    private static void register(Map<String, SyntheticResult> entries, SyntheticResult result) {
        entries.put(result.getReference(), result);
    }

    /**
     * Finds the result for a clinic reference. Lookup ignores surrounding whitespace and case.
     */
    public Optional<SyntheticResult> findByReference(String clinicReference) {
        if (clinicReference == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(results.get(clinicReference.trim().toUpperCase()));
    }
}
