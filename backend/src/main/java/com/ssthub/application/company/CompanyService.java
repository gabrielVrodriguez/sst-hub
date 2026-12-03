package com.ssthub.application.company;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

/**
 * Company use cases. Each public method runs in a JTA transaction; any runtime exception rolls it back.
 *
 * <p>CNPJ uniqueness is checked first for a precise message; the database unique constraint is
 * the real guarantee under concurrency and surfaces through the repository as the same conflict.
 */
@ApplicationScoped
@Transactional
public class CompanyService {

    public static final String RESOURCE = "Empresa";

    private CompanyRepository companies;

    /** Required by CDI to create the client proxy. */
    protected CompanyService() {
    }

    @Inject
    public CompanyService(CompanyRepository companies) {
        this.companies = companies;
    }

    public Company register(CompanyCommand command) {
        Cnpj cnpj = Cnpj.parse(command.getCnpj());
        Company company = Company.register(command.getLegalName(), command.getTradeName(), cnpj);
        if (companies.existsByCnpj(cnpj)) {
            throw new ConflictException(Cnpj.FIELD, "Já existe uma empresa com este CNPJ.");
        }
        return companies.save(company);
    }

    public Company update(Long id, CompanyCommand command) {
        Company company = get(id);
        if (command.getCnpj() != null && !Cnpj.normalize(command.getCnpj()).equals(company.getCnpj().getValue())) {
            throw DomainValidationException.of(Cnpj.FIELD, "O CNPJ não pode ser alterado.");
        }
        company.rename(command.getLegalName(), command.getTradeName());
        return companies.save(company);
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public Company get(Long id) {
        return companies.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, "Empresa não encontrada."));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public PageResult<Company> search(String term, PageRequest pageRequest) {
        return companies.search(blankToNull(term), pageRequest);
    }

    static String blankToNull(String term) {
        return term == null || term.trim().isEmpty() ? null : term.trim();
    }
}
