package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.employee.EmployeeRepository;
import com.ssthub.application.employee.EmployeeSearchCriteria;
import com.ssthub.application.employee.EmployeeSummary;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.PersistenceException;
import javax.persistence.TypedQuery;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** JPA implementation of the employee port; maps between {@link EmployeeEntity} and the domain. */
@ApplicationScoped
public class JpaEmployeeRepository implements EmployeeRepository {

    private static final Pattern DIGITS = Pattern.compile("[0-9]{3,11}");

    @PersistenceContext(unitName = "sst-hub")
    private EntityManager entityManager;

    /** Used by CDI; the container injects the transaction-scoped entity manager. */
    public JpaEmployeeRepository() {
    }

    JpaEmployeeRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Employee save(Employee employee) {
        try {
            EmployeeEntity entity = write(employee);
            entityManager.flush();
            return toDomain(entity, employee.getCompanyId());
        } catch (PersistenceException e) {
            throw ConstraintViolations.translate(e);
        }
    }

    private EmployeeEntity write(Employee employee) {
        if (employee.getId() == null) {
            EmployeeEntity entity = new EmployeeEntity();
            entity.setCompany(entityManager.getReference(CompanyEntity.class, employee.getCompanyId()));
            entity.setCpf(employee.getCpf().getValue());
            copy(employee, entity);
            entityManager.persist(entity);
            return entity;
        }
        EmployeeEntity entity = entityManager.find(EmployeeEntity.class, employee.getId());
        if (entity == null) {
            throw new IllegalStateException("Employee " + employee.getId() + " no longer exists");
        }
        copy(employee, entity);
        return entity;
    }

    @Override
    public Optional<Employee> findById(Long id) {
        List<Object[]> rows = entityManager.createQuery(
                        "select e, e.company.id from EmployeeEntity e where e.id = :id", Object[].class)
                .setParameter("id", id)
                .getResultList();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(toDomain((EmployeeEntity) rows.get(0)[0], (Long) rows.get(0)[1]));
    }

    @Override
    public boolean existsByCompanyAndCpf(Long companyId, Cpf cpf) {
        return entityManager.createQuery(
                        "select count(e) from EmployeeEntity e where e.company.id = :companyId and e.cpf = :cpf", Long.class)
                .setParameter("companyId", companyId)
                .setParameter("cpf", cpf.getValue())
                .getSingleResult() > 0;
    }

    @Override
    public boolean existsByCompanyAndRegistrationNumber(Long companyId, String registrationNumber, Long excludedEmployeeId) {
        String jpql = "select count(e) from EmployeeEntity e where e.company.id = :companyId"
                + " and e.registrationNumber = :number"
                + (excludedEmployeeId == null ? "" : " and e.id <> :excluded");
        TypedQuery<Long> query = entityManager.createQuery(jpql, Long.class)
                .setParameter("companyId", companyId)
                .setParameter("number", registrationNumber);
        if (excludedEmployeeId != null) {
            query.setParameter("excluded", excludedEmployeeId);
        }
        return query.getSingleResult() > 0;
    }

    @Override
    public PageResult<EmployeeSummary> search(EmployeeSearchCriteria criteria, PageRequest pageRequest) {
        List<String> conditions = new ArrayList<>();
        Map<String, Object> parameters = new LinkedHashMap<>();
        if (criteria.getCompanyId() != null) {
            conditions.add("c.id = :companyId");
            parameters.put("companyId", criteria.getCompanyId());
        }
        String term = criteria.getTerm();
        if (term != null) {
            StringBuilder match = new StringBuilder("(lower(e.fullName) like :name escape '!'"
                    + " or lower(e.registrationNumber) like :registration escape '!'");
            parameters.put("name", LikePatterns.contains(term));
            parameters.put("registration", LikePatterns.contains(term));
            String digits = Cpf.normalize(term);
            if (DIGITS.matcher(digits).matches()) {
                match.append(" or e.cpf like :cpf escape '!'");
                parameters.put("cpf", LikePatterns.startsWith(digits));
            }
            conditions.add(match.append(")").toString());
        }
        String where = conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions);

        TypedQuery<Object[]> query = entityManager.createQuery(
                "select e.id, e.fullName, e.cpf, c.id, c.legalName, e.jobTitle, e.department,"
                        + " e.registrationNumber, e.admissionDate"
                        + " from EmployeeEntity e join e.company c" + where + " order by e.fullName, e.id",
                Object[].class);
        TypedQuery<Long> count = entityManager.createQuery(
                "select count(e) from EmployeeEntity e join e.company c" + where, Long.class);
        for (Map.Entry<String, Object> parameter : parameters.entrySet()) {
            query.setParameter(parameter.getKey(), parameter.getValue());
            count.setParameter(parameter.getKey(), parameter.getValue());
        }

        List<Object[]> rows = query.setFirstResult(pageRequest.getOffset())
                .setMaxResults(pageRequest.getSize())
                .getResultList();
        List<EmployeeSummary> items = new ArrayList<>(rows.size());
        for (Object[] row : rows) {
            items.add(new EmployeeSummary((Long) row[0], (String) row[1], Cpf.parse((String) row[2]),
                    (Long) row[3], (String) row[4], (String) row[5], (String) row[6], (String) row[7],
                    (LocalDate) row[8]));
        }
        return new PageResult<>(items, pageRequest, count.getSingleResult());
    }

    private static void copy(Employee employee, EmployeeEntity entity) {
        entity.setFullName(employee.getFullName());
        entity.setBirthDate(employee.getBirthDate());
        entity.setAdmissionDate(employee.getAdmissionDate());
        entity.setJobTitle(employee.getJobTitle());
        entity.setDepartment(employee.getDepartment());
        entity.setRegistrationNumber(employee.getRegistrationNumber());
    }

    private static Employee toDomain(EmployeeEntity entity, Long companyId) {
        return Employee.restore(entity.getId(), companyId, Cpf.parse(entity.getCpf()),
                new EmployeeDetails(entity.getFullName(), entity.getBirthDate(), entity.getAdmissionDate(),
                        entity.getJobTitle(), entity.getDepartment(), entity.getRegistrationNumber()));
    }
}
