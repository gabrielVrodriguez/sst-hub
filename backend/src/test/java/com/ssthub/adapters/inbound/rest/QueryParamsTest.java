package com.ssthub.adapters.inbound.rest;

import com.ssthub.adapters.inbound.rest.error.RequestValidationException;
import com.ssthub.application.common.PageRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QueryParamsTest {

    @Test
    @DisplayName("defaults to page 0 and size 20")
    void defaults() {
        PageRequest page = QueryParams.page(null, "");

        assertEquals(0, page.getPage());
        assertEquals(20, page.getSize());
    }

    @Test
    @DisplayName("size above 100 is a validation error on size")
    void sizeAboveLimit() {
        RequestValidationException error = assertThrows(RequestValidationException.class, () -> QueryParams.page("0", "500"));

        assertEquals("size", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("non-numeric and negative values are validation errors, not 404")
    void invalidNumbers() {
        RequestValidationException error = assertThrows(RequestValidationException.class, () -> QueryParams.page("abc", "-1"));

        assertEquals(2, error.getViolations().size());
    }

    @Test
    @DisplayName("optional enums: blank is absent, codes are parsed, unknown codes are validation errors")
    void optionalEnums() {
        assertNull(QueryParams.optionalEnum("status", "", com.ssthub.domain.exam.ExamStatus.class));
        assertEquals(com.ssthub.domain.exam.ExamStatus.RESULT_PENDING,
                QueryParams.optionalEnum("status", "RESULT_PENDING", com.ssthub.domain.exam.ExamStatus.class));
        RequestValidationException error = assertThrows(RequestValidationException.class,
                () -> QueryParams.optionalEnum("status", "DONE", com.ssthub.domain.exam.ExamStatus.class));
        assertEquals("status", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("optional ids: blank is absent, invalid is a validation error")
    void optionalIds() {
        assertNull(QueryParams.optionalId("companyId", " "));
        assertEquals(7L, QueryParams.optionalId("companyId", "7"));
        assertThrows(RequestValidationException.class, () -> QueryParams.optionalId("companyId", "x"));
        assertThrows(RequestValidationException.class, () -> QueryParams.optionalId("companyId", "0"));
    }
}
