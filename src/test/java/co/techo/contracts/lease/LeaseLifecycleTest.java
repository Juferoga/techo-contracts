package co.techo.contracts.lease;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.techo.commons.error.ConflictException;
import co.techo.commons.error.RuleViolationException;
import co.techo.contracts.support.Scenario;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class LeaseLifecycleTest {

    private final Scenario scenario = new Scenario();
    private final OffsetDateTime now = OffsetDateTime.now(scenario.clock);

    @Test
    void followsOnlyTheAllowedTransitions() {
        Lease lease = lease();
        assertRejected(lease, candidate -> candidate.terminate("sin activar", now));
        assertRejected(lease, candidate -> candidate.expire(now));

        lease.activate(now);
        assertRejected(lease, candidate -> candidate.activate(now));
        assertThrows(RuleViolationException.class, () -> lease.expire(now));

        lease.terminate("Mudanza", now);
        assertEquals(LeaseStatus.TERMINATED, lease.status());
        assertEquals("Mudanza", lease.terminationReason());
        List<Consumer<Lease>> everything = List.of(
                candidate -> candidate.activate(now),
                candidate -> candidate.terminate("otra vez", now),
                candidate -> candidate.expire(now));
        everything.forEach(operation -> assertRejected(lease, operation));
    }

    @Test
    void expiresTheDayAfterTheEndDateAndStaysExpired() {
        Lease lease = lease();
        lease.activate(now);
        assertThrows(RuleViolationException.class, () -> lease.expire(now.plusDays(30)));

        lease.expire(now.plusDays(31));

        assertEquals(LeaseStatus.EXPIRED, lease.status());
        assertRejected(lease, candidate -> candidate.terminate("tarde", now));
    }

    @Test
    void cannotBeActivatedAfterItsEndDate() {
        Lease lease = lease();

        assertThrows(RuleViolationException.class, () -> lease.activate(now.plusDays(31)));

        assertEquals(LeaseStatus.DRAFT, lease.status());
    }

    private Lease lease() {
        return new Lease(
                UUID.randomUUID(),
                new LeaseTerms(
                        UUID.randomUUID(), "inquilino.demo", 900_000, 10,
                        Scenario.TODAY.minusMonths(11), Scenario.TODAY.plusDays(30)),
                now);
    }

    private static void assertRejected(Lease lease, Consumer<Lease> operation) {
        LeaseStatus before = lease.status();
        assertThrows(ConflictException.class, () -> operation.accept(lease));
        assertEquals(before, lease.status());
    }
}
