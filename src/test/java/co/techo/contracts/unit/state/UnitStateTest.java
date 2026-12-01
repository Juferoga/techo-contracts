package co.techo.contracts.unit.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.techo.commons.error.ConflictException;
import co.techo.contracts.support.Scenario;
import co.techo.contracts.unit.RentalUnit;
import co.techo.contracts.unit.UnitStatus;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class UnitStateTest {

    private final Scenario scenario = new Scenario();
    private final OffsetDateTime now = OffsetDateTime.now(scenario.clock);

    @Test
    void movesBetweenAvailableAndRepairByHand() {
        RentalUnit unit = scenario.unit("101");

        unit.changeStatusByHand(UnitStatus.UNDER_REPAIR, now);
        assertEquals(UnitStatus.UNDER_REPAIR, unit.status());
        assertThrows(ConflictException.class, () -> unit.lease(now));

        unit.changeStatusByHand(UnitStatus.AVAILABLE, now);
        assertEquals(UnitStatus.AVAILABLE, unit.status());
    }

    @Test
    void onlyLeaseOperationsEnterAndLeaveTheLeasedState() {
        RentalUnit unit = scenario.unit("102");
        assertThrows(ConflictException.class, () -> unit.changeStatusByHand(UnitStatus.LEASED, now));
        assertThrows(ConflictException.class, () -> unit.changeStatusByHand(UnitStatus.AVAILABLE, now));
        assertThrows(ConflictException.class, () -> unit.release(now));

        unit.lease(now);

        assertThrows(ConflictException.class, () -> unit.lease(now));
        assertThrows(ConflictException.class, () -> unit.changeStatusByHand(UnitStatus.UNDER_REPAIR, now));
        assertThrows(ConflictException.class, () -> unit.changeStatusByHand(UnitStatus.AVAILABLE, now));
        unit.release(now);
        assertEquals(UnitStatus.AVAILABLE, unit.status());
    }
}
