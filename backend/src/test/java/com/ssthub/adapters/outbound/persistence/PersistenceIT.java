package com.ssthub.adapters.outbound.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.containers.MySQLContainer;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.EntityTransaction;
import javax.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Base class for persistence integration tests against a real MySQL 8.4 (Testcontainers).
 *
 * <p>The container is started once per JVM, the production Flyway migrations are applied to it,
 * and Hibernate validates the entity mapping against that schema, exactly like the server does.
 */
abstract class PersistenceIT {

    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4").withDatabaseName("sst_hub");
    private static final EntityManagerFactory FACTORY;

    static {
        MYSQL.start();
        Flyway.configure()
                .dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();
        Map<String, String> properties = new HashMap<>();
        properties.put("javax.persistence.jdbc.url", MYSQL.getJdbcUrl());
        properties.put("javax.persistence.jdbc.user", MYSQL.getUsername());
        properties.put("javax.persistence.jdbc.password", MYSQL.getPassword());
        properties.put("javax.persistence.jdbc.driver", "com.mysql.cj.jdbc.Driver");
        FACTORY = Persistence.createEntityManagerFactory("sst-hub-it", properties);
    }

    @BeforeEach
    void cleanTables() {
        inTransaction(entityManager -> {
            entityManager.createNativeQuery("DELETE FROM s2220_receipt").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM outbox_event").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM aso").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM clinic_request_log").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM exam_result").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM exam_status_history").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM occupational_exam").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM employee").executeUpdate();
            entityManager.createNativeQuery("DELETE FROM company").executeUpdate();
            return null;
        });
    }

    /** A fresh entity manager for tests that need to interleave two transactions. */
    static EntityManager newEntityManager() {
        return FACTORY.createEntityManager();
    }

    /** Runs the work in its own transaction and entity manager, committing on success and rolling back on failure. */
    static <T> T inTransaction(Function<EntityManager, T> work) {
        EntityManager entityManager = FACTORY.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            T result = work.apply(entityManager);
            transaction.commit();
            return result;
        } catch (RuntimeException e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }
}
