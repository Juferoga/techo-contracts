package co.techo.contracts.lease;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.techo.commons.error.ConflictException;
import co.techo.commons.error.RuleViolationException;
import co.techo.commons.trace.Traceparent;
import co.techo.contracts.outbox.OutboxEvent;
import co.techo.contracts.support.Scenario;
import co.techo.contracts.unit.RentalUnit;
import co.techo.contracts.unit.UnitStatus;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LeaseServiceTest {

    private static final LocalDate START = Scenario.TODAY.minusMonths(13);
    private static final LocalDate END = Scenario.TODAY.plusMonths(11);

    private final Scenario scenario = new Scenario();
    private final LeaseService service = scenario.leaseService();

    @Test
    void activationLeasesTheUnitAndStoresTheEventInTheSameUnitOfWork() throws Exception {
        RentalUnit unit = scenario.unit("201");
        UUID leaseId = scenario.draft(unit.id(), START, END).listing().lease().id();
        int committedBefore = scenario.unitOfWork.committed();

        service.activate(leaseId, Scenario.CONTEXT);

        assertEquals(committedBefore + 1, scenario.unitOfWork.committed());
        assertEquals(UnitStatus.LEASED, unit.status());
        assertEquals(1, scenario.events.all().size());
        OutboxEvent event = scenario.events.all().getFirst();
        assertEquals("lease.created", event.eventType());
        assertEquals(1, event.schemaVersion());
        assertEquals(Scenario.CONTEXT.requestId(), event.requestId());
        assertEquals(
                Scenario.CONTEXT.traceparent().traceId(),
                Traceparent.parse(event.traceparent()).orElseThrow().traceId());
        assertNotEquals(Scenario.CONTEXT.traceparent().value(), event.traceparent());
        JsonNode data = scenario.mapper.readTree(event.payload());
        assertEquals(leaseId.toString(), data.get("leaseId").asText());
        assertEquals(unit.id().toString(), data.get("unitId").asText());
        assertEquals("inquilino.demo", data.get("tenantUserId").asText());
        assertEquals("propietario.demo", data.get("ownerUserId").asText());
        assertEquals(1_000_000, data.get("rentAmount").asLong());
        assertEquals(START.toString(), data.get("startDate").asText());
        assertEquals(END.toString(), data.get("endDate").asText());
        assertEquals(7, data.size());
    }

    @Test
    void aSecondLeaseOverTheSameUnitCannotBeActivated() {
        RentalUnit unit = scenario.unit("202");
        UUID first = scenario.draft(unit.id(), START, END).listing().lease().id();
        UUID second = scenario.draft(unit.id(), START, END).listing().lease().id();
        service.activate(first, Scenario.CONTEXT);

        assertThrows(ConflictException.class, () -> service.activate(second, Scenario.CONTEXT));

        assertEquals(1, scenario.events.all().size());
    }

    @Test
    void terminationFreesTheUnitWithoutNewEvents() {
        RentalUnit unit = scenario.unit("203");
        UUID leaseId = scenario.draft(unit.id(), START, END).listing().lease().id();
        service.activate(leaseId, Scenario.CONTEXT);

        LeaseDetail terminated = service.terminate(leaseId, "Acuerdo entre las partes");

        assertEquals(LeaseStatus.TERMINATED, terminated.listing().lease().status());
        assertEquals(UnitStatus.AVAILABLE, unit.status());
        assertEquals(1, scenario.events.all().size());
    }

    @Test
    void rentIncreaseNeedsAnIpcRateAndKeepsTheHistory() {
        UUID leaseId = activeLease("204");
        LocalDate anniversary = START.plusYears(1);
        assertThrows(RuleViolationException.class, () -> service.increaseRent(leaseId, 2025, anniversary));

        scenario.ipcService.save(2025, new BigDecimal("5.10"));
        RentChange change = service.increaseRent(leaseId, 2025, anniversary);

        assertEquals(1_000_000, change.previousAmount());
        assertEquals(1_051_000, change.newAmount());
        assertEquals(1_051_000, service.get(leaseId).listing().lease().rentAmount());
        assertEquals(1, service.get(leaseId).rentChanges().size());
        assertThrows(RuleViolationException.class, () -> service.increaseRent(leaseId, 2025, anniversary));
    }

    @Test
    void rentIncreaseOnlyAcceptsDatesInsideTheLeaseThatAlreadyArrived() {
        UUID leaseId = activeLease("205");
        scenario.ipcService.save(2025, new BigDecimal("5.10"));

        for (LocalDate invalid : new LocalDate[] {START, Scenario.TODAY.plusDays(1), END.plusDays(1)}) {
            assertThrows(RuleViolationException.class, () -> service.increaseRent(leaseId, 2025, invalid));
        }

        assertTrue(service.get(leaseId).rentChanges().isEmpty());
    }

    @Test
    void theIncreaseRuleIsInterchangeableAndOnlyActiveLeasesUseIt() {
        LeaseService flat = scenario.leaseService((current, percentage) -> current + 1_000);
        scenario.ipcService.save(2025, new BigDecimal("5.10"));
        UUID active = activeLease("206");
        UUID draft = scenario.draft(scenario.unit("207").id(), START, END).listing().lease().id();

        assertEquals(1_001_000, flat.increaseRent(active, 2025, Scenario.TODAY).newAmount());
        assertThrows(ConflictException.class, () -> flat.increaseRent(draft, 2025, Scenario.TODAY));
    }

    @Test
    void aDraftNeedsAnExistingUnit() {
        assertThrows(RuleViolationException.class, () -> scenario.draft(UUID.randomUUID(), START, END));
    }

    private UUID activeLease(String code) {
        UUID leaseId = scenario.draft(scenario.unit(code).id(), START, END).listing().lease().id();
        service.activate(leaseId, Scenario.CONTEXT);
        return leaseId;
    }
}
