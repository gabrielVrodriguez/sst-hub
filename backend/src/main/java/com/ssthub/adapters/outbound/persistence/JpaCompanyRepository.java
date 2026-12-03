package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.company.CompanyRepository;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.PersistenceException;
import javax.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** JPA implementation of the company port; maps between {@link CompanyEntity} and the domain. */
@ApplicationScoped
public class JpaCompanyRepository implements CompanyRepository {

    private static final Pattern CNPJ_PREFIX = Pattern.compile("[0-9A-Z]{2,14}");

    @PersistenceContext(unitName = "sst-hub")
    private EntityManager entityManager;

    /** Used by CDI; the container injects the transaction-scoped entity manager. */
    public JpaCompanyRepository() {
    }

    JpaCompanyRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Company save(Company company) {
        try {
            CompanyEntity entity = write(company);
            entityManager.flush();
            return toDomain(entity);
        } catch (PersistenceException e) {
            throw ConstraintViolations.translate(e);
        }
    }

    private CompanyEntity write(Company company) {
        if (company.getId() == null) {
            CompanyEntity entity = new CompanyEntity();
            entity.setCnpj(company.getCnpj().getValue());
            copy(company, entity);
            entityManager.persist(entity);
            return entity;
        }
        CompanyEntity entity = entityManager.find(CompanyEntity.class, company.getId());
        if (entity == null) {
            throw new IllegalStateException("Company " + company.getId() + " no longer exists");
        }
        copy(company, entity);
        return entity;
    }

    @Override
    public Optional<Company> findById(Long id) {
        return Optional.ofNullable(entityManager.find(CompanyEntity.class, id)).map(JpaCompanyRepository::toDomain);
    }

    @Override
    public boolean existsByCnpj(Cnpj cnpj) {
        return entityManager.createQuery("select count(c) from CompanyEntity c where c.cnpj = :cnpj", Long.class)
                .setParameter("cnpj", cnpj.getValue())
                .getSingleResult() > 0;
    }

    @Override
    public PageResult<Company> search(String term, PageRequest pageRequest) {
        StringBuilder where = new StringBuilder();
        String cnpjPrefix = term == null ? null : Cnpj.normalize(term);
        boolean matchCnpj = cnpjPrefix != null && CNPJ_PREFIX.matcher(cnpjPrefix).matches();
        if (term != null) {
            where.append(" where (lower(c.legalName) like :name escape '!' or lower(c.tradeName) like :name escape '!'");
            if (matchCnpj) {
                where.append(" or c.cnpj like :cnpj escape '!'");
            }
            where.append(")");
        }

        TypedQuery<CompanyEntity> query = entityManager.createQuery(
                "select c from CompanyEntity c" + where + " order by c.legalName, c.id", CompanyEntity.class);
        TypedQuery<Long> count = entityManager.createQuery(
                "select count(c) from CompanyEntity c" + where, Long.class);
        if (term != null) {
            bind(query, count, "name", LikePatterns.contains(term));
            if (matchCnpj) {
                bind(query, count, "cnpj", LikePatterns.startsWith(cnpjPrefix));
            }
        }

        List<CompanyEntity> rows = query.setFirstResult(pageRequest.getOffset())
                .setMaxResults(pageRequest.getSize())
                .getResultList();
        List<Company> items = new ArrayList<>(rows.size());
        for (CompanyEntity row : rows) {
            items.add(toDomain(row));
        }
        return new PageResult<>(items, pageRequest, count.getSingleResult());
    }

    private static void bind(TypedQuery<?> query, TypedQuery<Long> count, String name, String value) {
        query.setParameter(name, value);
        count.setParameter(name, value);
    }

    private static void copy(Company company, CompanyEntity entity) {
        entity.setLegalName(company.getLegalName());
        entity.setTradeName(company.getTradeName());
    }

    static Company toDomain(CompanyEntity entity) {
        return Company.restore(entity.getId(), Cnpj.parse(entity.getCnpj()), entity.getLegalName(), entity.getTradeName());
    }
}
