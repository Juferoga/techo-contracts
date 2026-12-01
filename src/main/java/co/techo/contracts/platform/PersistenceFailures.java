package co.techo.contracts.platform;

import co.techo.commons.error.ConflictException;
import co.techo.commons.error.DomainException;
import jakarta.persistence.OptimisticLockException;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.Set;
import org.hibernate.StaleStateException;
import org.hibernate.exception.JDBCConnectionException;

public final class PersistenceFailures {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final String CONNECTION_CLASS = "08";
    private static final String SERVER_SHUTDOWN_CLASS = "57P";

    private PersistenceFailures() {
    }

    public static RuntimeException translate(RuntimeException failure) {
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Throwable> pending = new ArrayDeque<>();
        pending.add(failure);
        while (!pending.isEmpty()) {
            Throwable current = pending.poll();
            if (!seen.add(current)) {
                continue;
            }
            Optional<RuntimeException> known = classify(current);
            if (known.isPresent()) {
                return known.get();
            }
            if (current.getCause() != null) {
                pending.add(current.getCause());
            }
            Collections.addAll(pending, current.getSuppressed());
        }
        return failure;
    }

    private static DependencyUnavailableException unavailable(Throwable cause) {
        return new DependencyUnavailableException("La base de datos no responde.", cause);
    }

    private static Optional<RuntimeException> classify(Throwable failure) {
        if (failure instanceof DomainException domain) {
            return Optional.of(domain);
        }
        if (failure instanceof OptimisticLockException || failure instanceof StaleStateException) {
            return Optional.of(Versions.conflict());
        }
        if (failure instanceof JDBCConnectionException) {
            return Optional.of(unavailable(failure));
        }
        if (failure instanceof SQLException sql && sql.getSQLState() != null) {
            if (sql.getSQLState().equals(UNIQUE_VIOLATION)) {
                return Optional.of(new ConflictException("La operación choca con un registro que ya existe."));
            }
            if (sql.getSQLState().startsWith(CONNECTION_CLASS)
                    || sql.getSQLState().startsWith(SERVER_SHUTDOWN_CLASS)) {
                return Optional.of(unavailable(sql));
            }
        }
        return Optional.empty();
    }
}
