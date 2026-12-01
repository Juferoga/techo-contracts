package co.techo.contracts.lease;

import static org.junit.jupiter.api.Assertions.assertEquals;

import co.techo.contracts.support.Scenario;
import co.techo.contracts.unit.RentalUnit;
import co.techo.contracts.unit.UnitStatus;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LeaseExpirationTest {

    private final Scenario scenario = new Scenario();
    private final LeaseService service = scenario.leaseService();

    @Test
    void expiresOnlyActiveLeasesPastTheirEndDateAndFreesTheirUnits() {
        RentalUnit ending = scenario.unit("301");
        RentalUnit running = scenario.unit("302");
        UUID endsToday = activate(ending, Scenario.TODAY);
        UUID endsLater = activate(running, Scenario.TODAY.plusMonths(6));
        assertEquals(0, scenario.expiration.expireDueLeases());

        scenario.clock.moveTo(Scenario.TODAY.plusDays(1));

        assertEquals(1, scenario.expiration.expireDueLeases());
        assertEquals(LeaseStatus.EXPIRED, status(endsToday));
        assertEquals(UnitStatus.AVAILABLE, ending.status());
        assertEquals(LeaseStatus.ACTIVE, status(endsLater));
        assertEquals(UnitStatus.LEASED, running.status());
        assertEquals(0, scenario.expiration.expireDueLeases());
    }

    @Test
    void oneBrokenLeaseDoesNotStopTheRest() {
        RentalUnit broken = scenario.unit("303");
        RentalUnit healthy = scenario.unit("304");
        activate(broken, Scenario.TODAY);
        UUID second = activate(healthy, Scenario.TODAY);
        broken.release(java.time.OffsetDateTime.now(scenario.clock));
        scenario.clock.moveTo(Scenario.TODAY.plusDays(1));

        assertEquals(1, scenario.expiration.expireDueLeases());

        assertEquals(LeaseStatus.EXPIRED, status(second));
    }

    private UUID activate(RentalUnit unit, LocalDate end) {
        UUID leaseId = scenario.draft(unit.id(), Scenario.TODAY.minusMonths(6), end).listing().lease().id();
        service.activate(leaseId, Scenario.CONTEXT);
        return leaseId;
    }

    private LeaseStatus status(UUID leaseId) {
        return service.get(leaseId).listing().lease().status();
    }
}
