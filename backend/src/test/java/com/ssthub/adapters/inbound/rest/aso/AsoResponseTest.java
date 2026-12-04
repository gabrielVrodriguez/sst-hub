package com.ssthub.adapters.inbound.rest.aso;

import com.ssthub.application.aso.AsoDetails;
import com.ssthub.application.outbox.OutboxEventStatus;
import com.ssthub.application.outbox.OutboxEventView;
import com.ssthub.domain.aso.Aso;
import com.ssthub.domain.aso.AttestedExam;
import com.ssthub.domain.aso.AttestedWorker;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.ProfessionalConclusion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AsoResponseTest {

    private static final Instant ISSUED = Instant.parse("2026-12-03T15:00:00Z");
    private static final Aso ASO = Aso.restore(7L,
            new AttestedExam(5L, ExamType.PERIODIC, LocalDate.of(2026, 12, 2), ProfessionalConclusion.FIT,
                    Instant.parse("2026-12-03T12:00:00Z"), "PRF-SIM-0001", "SIM-0001-FIT"),
            new AttestedWorker(10L, "Ana Souza", "Soldadora", "Produção", 1L, "Alfa Ltda", "SST00000000140"),
            ISSUED);

    @Test
    @DisplayName("the ASO response carries the snapshot, a formatted CNPJ and the event state")
    void mapsDetails() {
        AsoResponse response = AsoResponse.from(new AsoDetails(ASO,
                new OutboxEventView("e-1", "ASO_ISSUED", "ASO", 7L, OutboxEventStatus.PENDING, 0, null, ISSUED, ISSUED, null)));

        assertEquals(7L, response.getId());
        assertEquals(5L, response.getExamId());
        assertEquals("SS.T00.000/0001-40", response.getCompanyCnpj());
        assertEquals("PERIODIC", response.getExamType());
        assertEquals("FIT", response.getConclusion());
        assertEquals("Ana Souza", response.getEmployeeName());
        assertEquals("PENDING", response.getEvent().getStatus());
        assertEquals("ASO_ISSUED", response.getEvent().getEventType());
        assertEquals(0, response.getEvent().getAttempts());
    }

    @Test
    @DisplayName("an ASO without event (created outside issuance) has no event block")
    void withoutEvent() {
        assertNull(AsoResponse.from(new AsoDetails(ASO, null)).getEvent());
    }

    @Test
    @DisplayName("list items carry names, conclusion and issuance time")
    void listItem() {
        AsoListItem item = AsoListItem.from(ASO);

        assertEquals("Alfa Ltda", item.getCompanyLegalName());
        assertEquals("FIT", item.getConclusion());
        assertEquals(ISSUED, item.getIssuedAt());
    }
}
