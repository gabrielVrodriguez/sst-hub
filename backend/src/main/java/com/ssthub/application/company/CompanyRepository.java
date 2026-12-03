package com.ssthub.application.company;

import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;

import java.util.Optional;

/** Outbound port for company persistence. */
public interface CompanyRepository {

    /**
     * Inserts or updates the company and returns it with its identifier.
     *
     * @throws com.ssthub.application.common.ConflictException if the CNPJ is already taken
     */
    Company save(Company company);

    Optional<Company> findById(Long id);

    boolean existsByCnpj(Cnpj cnpj);

    /**
     * Companies ordered by legal name. {@code term} (nullable) matches part of the legal or trade
     * name, case- and accent-insensitive, or the beginning of the normalized CNPJ.
     */
    PageResult<Company> search(String term, PageRequest pageRequest);
}
