package com.ssthub.application.exam;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ClinicRequestRecorderTest {

    @Mock
    private ClinicRequestLog log;

    @Test
    @DisplayName("summaries are cut to the column size so logging never fails on a long message")
    void truncatesSummary() {
        String longSummary = new String(new char[400]).replace('\0', 'x');

        new ClinicRequestRecorder(log).record(5L, new ClinicRequestEntry(Instant.EPOCH, ClinicRequestOutcome.UNAVAILABLE, 10, longSummary));

        ArgumentCaptor<ClinicRequestEntry> entry = ArgumentCaptor.forClass(ClinicRequestEntry.class);
        verify(log).record(eq(5L), entry.capture());
        assertEquals(255, entry.getValue().getSummary().length());
    }
}
