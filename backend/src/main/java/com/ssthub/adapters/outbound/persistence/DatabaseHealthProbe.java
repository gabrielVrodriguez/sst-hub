package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.health.DependencyHealth;
import com.ssthub.application.health.HealthProbe;

import javax.annotation.Resource;
import javax.enterprise.context.ApplicationScoped;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Checks that a connection can be obtained from the application datasource and is valid.
 */
@ApplicationScoped
public class DatabaseHealthProbe implements HealthProbe {

    static final String NAME = "database";
    static final int VALIDATION_TIMEOUT_SECONDS = 2;

    @Resource(lookup = "java:jboss/datasources/SstHubDS")
    private DataSource dataSource;

    /** Used by CDI, which injects the datasource into the field. */
    public DatabaseHealthProbe() {
    }

    DatabaseHealthProbe(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public DependencyHealth check() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(VALIDATION_TIMEOUT_SECONDS)
                    ? DependencyHealth.up(NAME)
                    : DependencyHealth.down(NAME, "Connection validation failed");
        } catch (SQLException e) {
            // SQLState identifies the failure class without exposing hosts or credentials.
            // Pool-level failures (e.g. no connection obtainable) carry no SQLState.
            String sqlState = e.getSQLState();
            return DependencyHealth.down(NAME, sqlState == null
                    ? "Database unavailable"
                    : "Database unavailable (SQLState " + sqlState + ")");
        }
    }
}
