package co.techo.contracts.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import co.techo.commons.error.ConflictException;
import jakarta.persistence.OptimisticLockException;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;

class PersistenceFailuresTest {

    @Test
    void turnsConcurrentWritesAndDuplicatesIntoConflicts() {
        RuntimeException stale = new IllegalStateException(new OptimisticLockException("version"));
        RuntimeException duplicate = new IllegalStateException("commit");
        duplicate.addSuppressed(new RuntimeException(new SQLException("duplicate key", "23505")));

        assertEquals(
                "VERSION_CONFLICT",
                assertInstanceOf(ConflictException.class, PersistenceFailures.translate(stale)).code());
        assertEquals(
                "CONFLICT",
                assertInstanceOf(ConflictException.class, PersistenceFailures.translate(duplicate)).code());
    }

    @Test
    void reportsALostConnectionAsAnUnavailableDependencyAndKeepsTheRest() {
        RuntimeException down = new IllegalStateException(new SQLException("refused", "08001"));
        RuntimeException shutdown = new IllegalStateException(new SQLException("terminated", "57P01"));
        RuntimeException other = new IllegalArgumentException(new SQLException("syntax", "42601"));

        assertInstanceOf(DependencyUnavailableException.class, PersistenceFailures.translate(down));
        assertInstanceOf(DependencyUnavailableException.class, PersistenceFailures.translate(shutdown));
        assertSame(other, PersistenceFailures.translate(other));
    }
}
