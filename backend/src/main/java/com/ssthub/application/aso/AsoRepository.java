package com.ssthub.application.aso;

import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.domain.aso.Aso;

import java.util.Optional;

/** Outbound port for ASO persistence. ASOs are insert-only. */
public interface AsoRepository {

    /**
     * Inserts the ASO and returns it with its identifier.
     *
     * @throws com.ssthub.application.common.ConflictException when the exam already has an ASO
     */
    Aso save(Aso aso);

    Optional<Aso> findById(Long id);

    Optional<Long> findIdByExamId(Long examId);

    /** ASOs, most recently issued first. */
    PageResult<Aso> search(AsoSearchCriteria criteria, PageRequest pageRequest);
}
