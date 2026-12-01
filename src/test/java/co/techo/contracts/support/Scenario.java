package co.techo.contracts.support;

import co.techo.commons.trace.RequestContext;
import co.techo.contracts.building.Building;
import co.techo.contracts.building.BuildingData;
import co.techo.contracts.building.BuildingService;
import co.techo.contracts.building.Campus;
import co.techo.contracts.ipc.IpcRateService;
import co.techo.contracts.lease.GuarantorData;
import co.techo.contracts.lease.LeaseDetail;
import co.techo.contracts.lease.LeaseExpiration;
import co.techo.contracts.lease.LeaseReader;
import co.techo.contracts.lease.LeaseService;
import co.techo.contracts.lease.LeaseTerms;
import co.techo.contracts.lease.increase.IpcRentIncreaseStrategy;
import co.techo.contracts.lease.increase.RentIncreaseStrategy;
import co.techo.contracts.outbox.Outbox;
import co.techo.contracts.unit.RentalUnit;
import co.techo.contracts.unit.UnitData;
import co.techo.contracts.unit.UnitService;
import co.techo.contracts.unit.UnitType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class Scenario {

    public static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
    public static final RequestContext CONTEXT = RequestContext.from(header -> null);

    public final MutableClock clock = new MutableClock(TODAY);
    public final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    public final InMemoryUnitOfWork unitOfWork = new InMemoryUnitOfWork();
    public final InMemoryBuildingRepository buildings = new InMemoryBuildingRepository();
    public final InMemoryUnitRepository units = new InMemoryUnitRepository(buildings);
    public final InMemoryLeaseRepository leases = new InMemoryLeaseRepository(units, buildings);
    public final InMemoryLeaseDocumentRepository documents = new InMemoryLeaseDocumentRepository();
    public final InMemoryIpcRateRepository ipcRates = new InMemoryIpcRateRepository();
    public final InMemoryOutboxRepository events = new InMemoryOutboxRepository();
    public final LeaseReader reader = new LeaseReader(leases, documents, units, buildings);
    public final BuildingService buildingService = new BuildingService(unitOfWork, buildings, clock);
    public final UnitService unitService = new UnitService(unitOfWork, units, buildings, clock);
    public final IpcRateService ipcService = new IpcRateService(unitOfWork, ipcRates);
    public final LeaseExpiration expiration = new LeaseExpiration(unitOfWork, leases, reader, clock);

    public LeaseService leaseService() {
        return leaseService(new IpcRentIncreaseStrategy());
    }

    public LeaseService leaseService(RentIncreaseStrategy strategy) {
        return new LeaseService(
                unitOfWork, leases, reader, units, ipcRates, strategy,
                new Outbox(events, mapper, clock), clock);
    }

    public RentalUnit unit(String code) {
        Building building = buildingService.create(new BuildingData(
                "propietario.demo", "Casa de prueba " + code, "Calle Falsa 123", "Bogotá", Campus.MACARENA));
        return unitService.create(
                        building.id(),
                        new UnitData(code, UnitType.ROOM, new BigDecimal("12.50"), 1, 800_000))
                .unit();
    }

    public LeaseDetail draft(UUID unitId, LocalDate start, LocalDate end) {
        return leaseService().create(
                new LeaseTerms(unitId, "inquilino.demo", 1_000_000, 5, start, end),
                List.of(new GuarantorData("Codeudor Ficticio", "0000000001", "3000000000", "codeudor@techo.test")));
    }
}
