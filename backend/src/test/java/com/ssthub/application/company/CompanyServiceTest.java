package com.ssthub.application.company;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    private static final Cnpj CNPJ = Cnpj.parse("12.ABC.345/01DE-35");

    @Mock
    private CompanyRepository companies;

    private CompanyService service() {
        return new CompanyService(companies);
    }

    @Test
    @DisplayName("registers a company with a normalized CNPJ")
    void register() {
        when(companies.existsByCnpj(CNPJ)).thenReturn(false);
        when(companies.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service().register(new CompanyCommand("Metalúrgica Exemplo Ltda", null, "12.abc.345/01de-35"));

        ArgumentCaptor<Company> saved = ArgumentCaptor.forClass(Company.class);
        verify(companies).save(saved.capture());
        assertEquals("12ABC34501DE35", saved.getValue().getCnpj().getValue());
    }

    @Test
    @DisplayName("a CNPJ already in use is a conflict on the cnpj field and nothing is saved")
    void duplicateCnpj() {
        when(companies.existsByCnpj(CNPJ)).thenReturn(true);

        ConflictException conflict = assertThrows(ConflictException.class,
                () -> service().register(new CompanyCommand("Metalúrgica Exemplo Ltda", null, CNPJ.format())));

        assertEquals("cnpj", conflict.getField());
        verify(companies, never()).save(any());
    }

    @Test
    @DisplayName("an invalid CNPJ is rejected before touching the repository")
    void invalidCnpj() {
        assertThrows(DomainValidationException.class,
                () -> service().register(new CompanyCommand("Metalúrgica Exemplo Ltda", null, "11.222.333/0001-80")));

        verify(companies, never()).existsByCnpj(any());
    }

    @Test
    @DisplayName("update renames and accepts the same CNPJ in another format")
    void update() {
        Company stored = Company.restore(3L, CNPJ, "Antiga Ltda", null);
        when(companies.findById(3L)).thenReturn(Optional.of(stored));
        when(companies.save(stored)).thenReturn(stored);

        Company updated = service().update(3L, new CompanyCommand("Nova Ltda", "Nova", "12abc34501de35"));

        assertEquals("Nova Ltda", updated.getLegalName());
    }

    @Test
    @DisplayName("update with a different CNPJ is rejected on the cnpj field")
    void updateCannotChangeCnpj() {
        when(companies.findById(3L)).thenReturn(Optional.of(Company.restore(3L, CNPJ, "Antiga Ltda", null)));

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> service().update(3L, new CompanyCommand("Nova Ltda", null, "11.222.333/0001-81")));

        assertEquals("cnpj", error.getViolations().get(0).getField());
        verify(companies, never()).save(any());
    }

    @Test
    @DisplayName("an unknown id is not found")
    void notFound() {
        when(companies.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service().get(99L));
    }

    @Test
    @DisplayName("search passes a trimmed term and the page request, and treats blank as no filter")
    void search() {
        PageRequest page = new PageRequest(1, 10);
        when(companies.search(eq("metal"), eq(page))).thenReturn(new PageResult<>(Collections.<Company>emptyList(), page, 0));
        when(companies.search(eq((String) null), eq(page))).thenReturn(new PageResult<>(Collections.<Company>emptyList(), page, 0));

        service().search("  metal ", page);
        service().search("   ", page);

        verify(companies).search("metal", page);
        verify(companies).search(null, page);
    }
}
