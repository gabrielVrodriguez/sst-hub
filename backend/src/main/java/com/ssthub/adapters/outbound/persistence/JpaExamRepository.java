package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.ConcurrentModificationException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.exam.ExamRepository;
import com.ssthub.application.exam.ExamSearchCriteria;
import com.ssthub.application.exam.ExamSummary;
import com.ssthub.domain.exam.ExamResult;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamStatusChange;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.OccupationalExam;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.OptimisticLockException;
import javax.persistence.PersistenceContext;
import javax.persistence.PersistenceException;
import javax.persistence.TypedQuery;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** JPA implementation of the exam port: exam rows plus their append-only status history. */
@ApplicationScoped
public class JpaExamRepository implements ExamRepository {

    static final String STALE_MESSAGE = "O exame foi alterado por outra operação. Recarregue a página e tente novamente.";
    private static final List<ExamStatus> OPEN = Arrays.asList(ExamStatus.SCHEDULED, ExamStatus.RESULT_PENDING);

    @PersistenceContext(unitName = "sst-hub")
    private EntityManager entityManager;

    /** Used by CDI; the container injects the transaction-scoped entity manager. */
    public JpaExamRepository() {
    }

    JpaExamRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public OccupationalExam save(OccupationalExam exam) {
        try {
            ExamEntity entity = write(exam);
            Instant completedAt = null;
            for (ExamStatusChange change : exam.getPendingStatusChanges()) {
                entityManager.persist(new ExamStatusHistoryEntity(entity, change.getFrom(), change.getTo(),
                        change.getChangedAt(), change.getNote()));
                if (change.getTo() == ExamStatus.COMPLETED) {
                    completedAt = change.getChangedAt();
                }
            }
            ExamResult result = exam.getResult();
            if (result != null && completedAt != null) {
                entityManager.persist(new ExamResultEntity(entity.getId(), result.getExternalReference(), result.getConclusion(),
                        result.getResultAt(), result.getProfessionalId(), completedAt));
            }
            entityManager.flush();
            return toDomain(entity);
        } catch (OptimisticLockException e) {
            throw new ConcurrentModificationException(STALE_MESSAGE);
        } catch (PersistenceException e) {
            throw ConstraintViolations.translate(e);
        }
    }

    private ExamEntity write(OccupationalExam exam) {
        ExamEntity entity;
        if (exam.getId() == null) {
            entity = new ExamEntity();
            entity.setEmployee(entityManager.getReference(EmployeeEntity.class, exam.getEmployeeId()));
            entity.setExamType(exam.getType());
        } else {
            entity = entityManager.find(ExamEntity.class, exam.getId());
            if (entity == null) {
                throw new IllegalStateException("Exam " + exam.getId() + " no longer exists");
            }
            if (entity.getVersion() != exam.getVersion()) {
                throw new ConcurrentModificationException(STALE_MESSAGE);
            }
        }
        entity.setScheduledDate(exam.getScheduledDate());
        entity.setStatus(exam.getStatus());
        entity.setClinicReference(exam.getClinicReference());
        entity.setCancellationReason(exam.getCancellationReason());
        if (exam.getId() == null) {
            entityManager.persist(entity);
        }
        return entity;
    }

    @Override
    public Optional<OccupationalExam> findById(Long id) {
        return Optional.ofNullable(entityManager.find(ExamEntity.class, id)).map(this::toDomain);
    }

    @Override
    public Optional<Long> findAsoId(Long examId) {
        List<Long> ids = entityManager.createQuery("select a.id from AsoEntity a where a.examId = :examId", Long.class)
                .setParameter("examId", examId)
                .getResultList();
        return ids.isEmpty() ? Optional.empty() : Optional.of(ids.get(0));
    }

    @Override
    public boolean existsOpenExam(Long employeeId, ExamType type) {
        return entityManager.createQuery("select count(x) from ExamEntity x where x.employee.id = :employeeId"
                        + " and x.examType = :type and x.status in :open", Long.class)
                .setParameter("employeeId", employeeId)
                .setParameter("type", type)
                .setParameter("open", OPEN)
                .getSingleResult() > 0;
    }

    @Override
    public boolean existsClinicReference(String clinicReference, Long excludedExamId) {
        TypedQuery<Long> query = entityManager.createQuery("select count(x) from ExamEntity x where x.clinicReference = :reference"
                + (excludedExamId == null ? "" : " and x.id <> :excluded"), Long.class)
                .setParameter("reference", clinicReference);
        if (excludedExamId != null) {
            query.setParameter("excluded", excludedExamId);
        }
        return query.getSingleResult() > 0;
    }

    @Override
    public PageResult<ExamSummary> search(ExamSearchCriteria criteria, PageRequest pageRequest) {
        List<String> conditions = new ArrayList<>();
        Map<String, Object> parameters = new LinkedHashMap<>();
        if (criteria.getEmployeeId() != null) {
            conditions.add("e.id = :employeeId");
            parameters.put("employeeId", criteria.getEmployeeId());
        }
        if (criteria.getCompanyId() != null) {
            conditions.add("c.id = :companyId");
            parameters.put("companyId", criteria.getCompanyId());
        }
        if (criteria.getStatus() != null) {
            conditions.add("x.status = :status");
            parameters.put("status", criteria.getStatus());
        }
        if (criteria.getType() != null) {
            conditions.add("x.examType = :type");
            parameters.put("type", criteria.getType());
        }
        String from = " from ExamEntity x join x.employee e join e.company c"
                + (conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions));

        TypedQuery<Object[]> query = entityManager.createQuery("select x.id, e.id, e.fullName, c.id, c.legalName,"
                + " x.examType, x.scheduledDate, x.status, x.clinicReference" + from
                + " order by x.scheduledDate desc, x.id desc", Object[].class);
        TypedQuery<Long> count = entityManager.createQuery("select count(x)" + from, Long.class);
        for (Map.Entry<String, Object> parameter : parameters.entrySet()) {
            query.setParameter(parameter.getKey(), parameter.getValue());
            count.setParameter(parameter.getKey(), parameter.getValue());
        }

        List<Object[]> rows = query.setFirstResult(pageRequest.getOffset()).setMaxResults(pageRequest.getSize()).getResultList();
        List<ExamSummary> items = new ArrayList<>(rows.size());
        for (Object[] row : rows) {
            items.add(new ExamSummary((Long) row[0], (Long) row[1], (String) row[2], (Long) row[3], (String) row[4],
                    (ExamType) row[5], (LocalDate) row[6], (ExamStatus) row[7], (String) row[8]));
        }
        return new PageResult<>(items, pageRequest, count.getSingleResult());
    }

    @Override
    public List<ExamStatusChange> history(Long examId) {
        List<ExamStatusHistoryEntity> rows = entityManager.createQuery(
                        "select h from ExamStatusHistoryEntity h where h.exam.id = :examId order by h.id", ExamStatusHistoryEntity.class)
                .setParameter("examId", examId)
                .getResultList();
        List<ExamStatusChange> history = new ArrayList<>(rows.size());
        for (ExamStatusHistoryEntity row : rows) {
            history.add(new ExamStatusChange(row.getFromStatus(), row.getToStatus(), row.getChangedAt(), row.getNote()));
        }
        return history;
    }

    private OccupationalExam toDomain(ExamEntity entity) {
        ExamResult result = null;
        if (entity.getStatus() == ExamStatus.COMPLETED) {
            ExamResultEntity row = entityManager.find(ExamResultEntity.class, entity.getId());
            if (row != null) {
                result = new ExamResult(row.getExternalReference(), row.getConclusion(), row.getResultAt(), row.getProfessionalId());
            }
        }
        return OccupationalExam.restore(entity.getId(), entity.getEmployee().getId(), entity.getExamType(),
                entity.getScheduledDate(), entity.getStatus(), entity.getClinicReference(),
                entity.getCancellationReason(), entity.getVersion(), result);
    }
}
