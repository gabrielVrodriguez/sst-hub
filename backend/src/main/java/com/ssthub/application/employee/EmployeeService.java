package com.ssthub.application.employee;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.company.CompanyRepository;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Employee use cases. Each public method runs in a JTA transaction; any runtime exception rolls it back.
 * "Today" comes from the injected {@link Clock}, so date rules are deterministic in tests.
 */
@ApplicationScoped
@Transactional
public class EmployeeService {

    public static final String RESOURCE = "Funcionário";
    static final String COMPANY_FIELD = "companyId";
    static final String REGISTRATION_FIELD = "registrationNumber";

    private EmployeeRepository employees;
    private CompanyRepository companies;
    private Clock clock;

    /** Required by CDI to create the client proxy. */
    protected EmployeeService() {
    }

    @Inject
    public EmployeeService(EmployeeRepository employees, CompanyRepository companies, Clock clock) {
        this.employees = employees;
        this.companies = companies;
        this.clock = clock;
    }

    public EmployeeWithCompany register(EmployeeCommand command) {
        Company company = command.getCompanyId() == null ? null
                : companies.findById(command.getCompanyId())
                        .orElseThrow(() -> DomainValidationException.of(COMPANY_FIELD, "Empresa não encontrada."));
        Cpf cpf = Cpf.parse(command.getCpf());
        Employee employee = Employee.register(command.getCompanyId(), cpf, command.getDetails(), today());

        if (employees.existsByCompanyAndCpf(employee.getCompanyId(), cpf)) {
            throw new ConflictException(Cpf.FIELD, "Já existe um funcionário com este CPF nesta empresa.");
        }
        ensureRegistrationNumberAvailable(employee, null);
        return new EmployeeWithCompany(employees.save(employee), company);
    }

    public EmployeeWithCompany update(Long id, EmployeeCommand command) {
        Employee employee = find(id);
        if (command.getCompanyId() != null && !command.getCompanyId().equals(employee.getCompanyId())) {
            throw DomainValidationException.of(COMPANY_FIELD, "A empresa do funcionário não pode ser alterada.");
        }
        if (command.getCpf() != null && !Cpf.normalize(command.getCpf()).equals(employee.getCpf().getValue())) {
            throw DomainValidationException.of(Cpf.FIELD, "O CPF não pode ser alterado.");
        }
        employee.update(command.getDetails(), today());
        ensureRegistrationNumberAvailable(employee, employee.getId());
        return new EmployeeWithCompany(employees.save(employee), companyOf(employee));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public EmployeeWithCompany get(Long id) {
        Employee employee = find(id);
        return new EmployeeWithCompany(employee, companyOf(employee));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public PageResult<EmployeeSummary> search(EmployeeSearchCriteria criteria, PageRequest pageRequest) {
        return employees.search(criteria, pageRequest);
    }

    private void ensureRegistrationNumberAvailable(Employee employee, Long excludedId) {
        String number = employee.getRegistrationNumber();
        if (number != null
                && employees.existsByCompanyAndRegistrationNumber(employee.getCompanyId(), number, excludedId)) {
            throw new ConflictException(REGISTRATION_FIELD, "Já existe um funcionário com esta matrícula nesta empresa.");
        }
    }

    private Employee find(Long id) {
        return employees.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, "Funcionário não encontrado."));
    }

    private Company companyOf(Employee employee) {
        // The foreign key guarantees the company exists for a persisted employee.
        return companies.findById(employee.getCompanyId())
                .orElseThrow(() -> new IllegalStateException("Company missing for employee " + employee.getId()));
    }

    private LocalDate today() {
        return LocalDate.now(Objects.requireNonNull(clock, "clock"));
    }
}
