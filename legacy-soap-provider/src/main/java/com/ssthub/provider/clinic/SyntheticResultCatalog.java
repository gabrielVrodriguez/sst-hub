package com.ssthub.provider.clinic;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Synthetic results returned by the mock clinic. All values are fictitious.
 *
 * <p>Two sources:
 * <ul>
 *   <li>a fixed catalog ({@code CLN-1001} fit, {@code CLN-1002} unfit, {@code CLN-1003} pending);</li>
 *   <li>simulated references {@code SIM-<id>-<OUTCOME>}, answered deterministically so every
 *       integration outcome can be exercised on demand: {@code FIT}, {@code UNFIT}, {@code PENDING},
 *       {@code SLOW} (fit, answered after a delay) and {@code INVALID} (completed without conclusion).</li>
 * </ul>
 * Anything else is unknown (the endpoint answers with the reference-not-found fault).
 */
public class SyntheticResultCatalog {

    public static final String FIT_REFERENCE = "CLN-1001";
    public static final String UNFIT_REFERENCE = "CLN-1002";
    public static final String PENDING_REFERENCE = "CLN-1003";
    public static final Duration DEFAULT_SLOW_DELAY = Duration.ofSeconds(5);

    private static final Pattern SIMULATED = Pattern.compile("SIM-([A-Z0-9]{1,20})-(FIT|UNFIT|PENDING|SLOW|INVALID)");

    private final Map<String, SyntheticResult> results;
    private final Clock clock;
    private final Duration slowDelay;

    public SyntheticResultCatalog() {
        this(Clock.systemUTC(), DEFAULT_SLOW_DELAY);
    }

    SyntheticResultCatalog(Clock clock, Duration slowDelay) {
        this.clock = clock;
        this.slowDelay = slowDelay;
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
        String reference = clinicReference.trim().toUpperCase();
        SyntheticResult fixed = results.get(reference);
        if (fixed != null) {
            return Optional.of(fixed);
        }
        Matcher simulated = SIMULATED.matcher(reference);
        return simulated.matches() ? Optional.of(simulate(reference, simulated.group(1), simulated.group(2))) : Optional.empty();
    }

    private SyntheticResult simulate(String reference, String id, String outcome) {
        Instant resultAt = clock.instant().truncatedTo(ChronoUnit.MINUTES);
        String professional = "PRF-SIM-" + id;
        switch (outcome) {
            case "FIT":
                return SyntheticResult.completed(reference, SyntheticResult.Conclusion.FIT, resultAt, professional);
            case "UNFIT":
                return SyntheticResult.completed(reference, SyntheticResult.Conclusion.UNFIT, resultAt, professional);
            case "PENDING":
                return SyntheticResult.pending(reference);
            case "SLOW":
                return SyntheticResult.completed(reference, SyntheticResult.Conclusion.FIT, resultAt, professional).delayedBy(slowDelay);
            case "INVALID":
                return SyntheticResult.completedWithoutConclusion(reference, resultAt, professional);
            default:
                throw new IllegalStateException("Unhandled simulated outcome " + outcome);
        }
    }
}
