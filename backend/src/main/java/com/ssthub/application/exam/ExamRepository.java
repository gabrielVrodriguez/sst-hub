package com.ssthub.application.exam;

import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.domain.exam.ExamStatusChange;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.OccupationalExam;

import java.util.List;
import java.util.Optional;

/** Outbound port for exam persistence. */
public interface ExamRepository {

    /**
     * Inserts or updates the exam together with its pending status changes and returns it with
     * its identifier and new version.
     *
     * @throws com.ssthub.application.common.ConflictException on a second open exam of the same type or a duplicate clinic reference
     * @throws com.ssthub.application.common.ConcurrentModificationException if another transaction changed the exam first
     */
    OccupationalExam save(OccupationalExam exam);

    Optional<OccupationalExam> findById(Long id);

    /** Whether the employee already has an open (SCHEDULED or RESULT_PENDING) exam of the type. */
    boolean existsOpenExam(Long employeeId, ExamType type);

    /** Whether another exam (other than {@code excludedExamId}, nullable) uses the clinic reference. */
    boolean existsClinicReference(String clinicReference, Long excludedExamId);

    /** Exams ordered by scheduled date, most recent first. */
    PageResult<ExamSummary> search(ExamSearchCriteria criteria, PageRequest pageRequest);

    /** Identifier of the exam's ASO, once issued (read model link). */
    Optional<Long> findAsoId(Long examId);

    /** Status history of the exam, oldest first. */
    List<ExamStatusChange> history(Long examId);
}
