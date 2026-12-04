package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.aso.AsoRepository;
import com.ssthub.application.aso.AsoSearchCriteria;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.domain.aso.Aso;
import com.ssthub.domain.aso.AttestedExam;
import com.ssthub.domain.aso.AttestedWorker;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.PersistenceException;
import javax.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** JPA implementation of the ASO port. */
@ApplicationScoped
public class JpaAsoRepository implements AsoRepository {

    @PersistenceContext(unitName = "sst-hub")
    private EntityManager entityManager;

    /** Used by CDI; the container injects the transaction-scoped entity manager. */
    public JpaAsoRepository() {
    }

    JpaAsoRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Aso save(Aso aso) {
        if (aso.getId() != null) {
            throw new IllegalArgumentException("An issued ASO cannot be changed");
        }
        AttestedExam exam = aso.getExam();
        AttestedWorker worker = aso.getWorker();
        AsoEntity entity = new AsoEntity(exam.getExamId(), worker.getEmployeeId(), worker.getCompanyId(), exam.getType(),
                exam.getDate(), exam.getConclusion(), exam.getResultAt(), exam.getProfessionalId(), exam.getClinicReference(),
                worker.getName(), worker.getJobTitle(), worker.getDepartment(), worker.getCompanyLegalName(),
                worker.getCompanyCnpj(), aso.getIssuedAt());
        try {
            entityManager.persist(entity);
            entityManager.flush();
        } catch (PersistenceException e) {
            throw ConstraintViolations.translate(e);
        }
        return toDomain(entity);
    }

    @Override
    public Optional<Aso> findById(Long id) {
        return Optional.ofNullable(entityManager.find(AsoEntity.class, id)).map(JpaAsoRepository::toDomain);
    }

    @Override
    public Optional<Long> findIdByExamId(Long examId) {
        List<Long> ids = entityManager.createQuery("select a.id from AsoEntity a where a.examId = :examId", Long.class)
                .setParameter("examId", examId)
                .getResultList();
        return ids.isEmpty() ? Optional.empty() : Optional.of(ids.get(0));
    }

    @Override
    public PageResult<Aso> search(AsoSearchCriteria criteria, PageRequest pageRequest) {
        List<String> conditions = new ArrayList<>();
        Map<String, Object> parameters = new LinkedHashMap<>();
        if (criteria.getCompanyId() != null) {
            conditions.add("a.companyId = :companyId");
            parameters.put("companyId", criteria.getCompanyId());
        }
        if (criteria.getEmployeeId() != null) {
            conditions.add("a.employeeId = :employeeId");
            parameters.put("employeeId", criteria.getEmployeeId());
        }
        if (criteria.getConclusion() != null) {
            conditions.add("a.conclusion = :conclusion");
            parameters.put("conclusion", criteria.getConclusion());
        }
        String from = " from AsoEntity a" + (conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions));

        TypedQuery<AsoEntity> query = entityManager.createQuery("select a" + from + " order by a.issuedAt desc, a.id desc",
                AsoEntity.class);
        TypedQuery<Long> count = entityManager.createQuery("select count(a)" + from, Long.class);
        for (Map.Entry<String, Object> parameter : parameters.entrySet()) {
            query.setParameter(parameter.getKey(), parameter.getValue());
            count.setParameter(parameter.getKey(), parameter.getValue());
        }
        List<AsoEntity> rows = query.setFirstResult(pageRequest.getOffset()).setMaxResults(pageRequest.getSize()).getResultList();
        List<Aso> items = new ArrayList<>(rows.size());
        for (AsoEntity row : rows) {
            items.add(toDomain(row));
        }
        return new PageResult<>(items, pageRequest, count.getSingleResult());
    }

    static Aso toDomain(AsoEntity entity) {
        return Aso.restore(entity.getId(),
                new AttestedExam(entity.getExamId(), entity.getExamType(), entity.getExamDate(), entity.getConclusion(),
                        entity.getResultAt(), entity.getProfessionalId(), entity.getClinicReference()),
                new AttestedWorker(entity.getEmployeeId(), entity.getEmployeeName(), entity.getJobTitle(), entity.getDepartment(),
                        entity.getCompanyId(), entity.getCompanyLegalName(), entity.getCompanyCnpj()),
                entity.getIssuedAt());
    }
}
