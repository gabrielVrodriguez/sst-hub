package com.ssthub.application.exam;

import com.ssthub.application.common.ConcurrentModificationException;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.InvalidStateTransitionException;
import com.ssthub.domain.exam.OccupationalExam;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;
import java.time.Clock;
import java.time.Instant;

/**
 * Use case "request the exam result from the clinic".
 *
 * <p>Runs without a transaction ({@code NOT_SUPPORTED}) so no database transaction or pooled
 * connection is held while waiting for the external clinic. Steps:
 * <ol>
 *   <li>check preconditions (status, clinic reference, loaded version): invalid requests never reach the clinic;</li>
 *   <li>call the clinic through the {@link ClinicResultGateway} port;</li>
 *   <li>on a completed result, record it via {@link ExamService#recordResult} in its own transaction,
 *       which re-checks the version, so a change made during the call is never overwritten;</li>
 *   <li>always log the request via {@link ClinicRequestRecorder} ({@code REQUIRES_NEW}), also on failure.</li>
 * </ol>
 */
@ApplicationScoped
@Transactional(Transactional.TxType.NOT_SUPPORTED)
public class ExamResultService {

    private ExamService exams;
    private ClinicResultGateway clinic;
    private ClinicRequestRecorder recorder;
    private Clock clock;

    /** Required by CDI to create the client proxy. */
    protected ExamResultService() {
    }

    @Inject
    public ExamResultService(ExamService exams, ClinicResultGateway clinic, ClinicRequestRecorder recorder, Clock clock) {
        this.exams = exams;
        this.clinic = clinic;
        this.recorder = recorder;
        this.clock = clock;
    }

    public ResultRequestOutcome requestResult(Long examId, int expectedVersion) {
        OccupationalExam exam = exams.get(examId).getExam();
        checkPreconditions(exam, expectedVersion);

        Instant requestedAt = clock.instant();
        long start = System.nanoTime();
        ClinicResultLookup lookup;
        try {
            lookup = clinic.fetchResult(exam.getClinicReference());
        } catch (ClinicIntegrationException e) {
            log(examId, requestedAt, start, e.getOutcome(), summaryOf(e));
            throw e;
        } catch (RuntimeException e) {
            log(examId, requestedAt, start, ClinicRequestOutcome.UNAVAILABLE, "Erro inesperado na integração: " + e.getClass().getSimpleName());
            throw e;
        }

        if (!lookup.isCompleted()) {
            log(examId, requestedAt, start, ClinicRequestOutcome.PENDING, "Resultado ainda não liberado pela clínica.");
            return new ResultRequestOutcome(ClinicRequestOutcome.PENDING, exams.get(examId));
        }
        try {
            exams.recordResult(examId, expectedVersion, lookup.getResult());
        } catch (RuntimeException e) {
            log(examId, requestedAt, start, ClinicRequestOutcome.COMPLETED,
                    "Resultado recebido, mas não registrado: " + e.getClass().getSimpleName());
            throw e;
        }
        log(examId, requestedAt, start, ClinicRequestOutcome.COMPLETED,
                "Resultado recebido e registrado: " + lookup.getResult().getConclusion().getLabel() + ".");
        return new ResultRequestOutcome(ClinicRequestOutcome.COMPLETED, exams.get(examId));
    }

    private static void checkPreconditions(OccupationalExam exam, int expectedVersion) {
        if (exam.getVersion() != expectedVersion) {
            throw new ConcurrentModificationException(ExamService.STALE_MESSAGE);
        }
        if (exam.getStatus() != ExamStatus.RESULT_PENDING) {
            throw new InvalidStateTransitionException(exam.getStatus(), "buscar o resultado de um exame");
        }
        if (exam.getClinicReference() == null) {
            throw DomainValidationException.of("clinicReference", "Informe o protocolo da clínica antes de buscar o resultado.");
        }
    }

    private void log(Long examId, Instant requestedAt, long startNanos, ClinicRequestOutcome outcome, String summary) {
        long durationMillis = (System.nanoTime() - startNanos) / 1_000_000;
        recorder.record(examId, new ClinicRequestEntry(requestedAt, outcome, durationMillis, summary));
    }

    private static String summaryOf(ClinicIntegrationException e) {
        if (e instanceof ClinicUnavailableException) {
            return "Clínica indisponível (" + ((ClinicUnavailableException) e).getTechnicalSummary() + ").";
        }
        if (e instanceof ClinicInvalidResponseException) {
            return "Resposta inválida: " + ((ClinicInvalidResponseException) e).getTechnicalSummary() + ".";
        }
        return "Protocolo não encontrado na clínica.";
    }
}
