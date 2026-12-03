package com.ssthub.provider.clinic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyntheticResultCatalogTest {

    private final SyntheticResultCatalog catalog = new SyntheticResultCatalog();

    @Test
    @DisplayName("lookup ignores surrounding whitespace and case")
    void lookupIsLenientOnFormatting() {
        Optional<SyntheticResult> result = catalog.findByReference("  cln-1001 ");

        assertTrue(result.isPresent());
        assertEquals(SyntheticResultCatalog.FIT_REFERENCE, result.get().getReference());
    }

    @Test
    @DisplayName("unknown and null references are not found")
    void unknownAndNullReferencesAreNotFound() {
        assertFalse(catalog.findByReference("CLN-0000").isPresent());
        assertFalse(catalog.findByReference(null).isPresent());
    }

    @Test
    @DisplayName("every completed result uses synthetic professional identifiers")
    void completedResultsUseSyntheticIdentifiers() {
        for (String reference : Arrays.asList(SyntheticResultCatalog.FIT_REFERENCE, SyntheticResultCatalog.UNFIT_REFERENCE)) {
            SyntheticResult result = catalog.findByReference(reference).orElseThrow(AssertionError::new);
            assertTrue(result.getProfessionalId().startsWith("PRF-SYN-"), reference);
        }
    }
}
