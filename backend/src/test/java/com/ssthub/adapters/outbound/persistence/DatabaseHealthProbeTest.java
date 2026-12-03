package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.health.DependencyHealth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseHealthProbeTest {

    @Mock
    private DataSource dataSource;

    @Mock
    private Connection connection;

    @Test
    @DisplayName("a valid connection reports UP and is closed afterwards")
    void validConnectionIsUp() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(DatabaseHealthProbe.VALIDATION_TIMEOUT_SECONDS)).thenReturn(true);

        DependencyHealth health = new DatabaseHealthProbe(dataSource).check();

        assertTrue(health.isUp());
        assertEquals("database", health.getName());
        verify(connection).close();
    }

    @Test
    @DisplayName("an invalid connection reports DOWN")
    void invalidConnectionIsDown() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(DatabaseHealthProbe.VALIDATION_TIMEOUT_SECONDS)).thenReturn(false);

        DependencyHealth health = new DatabaseHealthProbe(dataSource).check();

        assertFalse(health.isUp());
        assertEquals("Connection validation failed", health.getDetail());
    }

    @Test
    @DisplayName("a connection failure reports DOWN with the SQLState only")
    void connectionFailureIsDown() throws SQLException {
        when(dataSource.getConnection())
                .thenThrow(new SQLException("Access denied for user 'ssthub'@'10.0.0.5'", "08001"));

        DependencyHealth health = new DatabaseHealthProbe(dataSource).check();

        assertFalse(health.isUp());
        assertEquals("Database unavailable (SQLState 08001)", health.getDetail());
    }

    @Test
    @DisplayName("a pool failure without SQLState reports DOWN with a generic summary")
    void poolFailureWithoutSqlStateIsDown() throws SQLException {
        when(dataSource.getConnection()).thenThrow(new SQLException("IJ000453: Unable to get managed connection"));

        DependencyHealth health = new DatabaseHealthProbe(dataSource).check();

        assertFalse(health.isUp());
        assertEquals("Database unavailable", health.getDetail());
    }
}
