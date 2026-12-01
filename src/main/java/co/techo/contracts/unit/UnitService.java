package co.techo.contracts.unit;

import co.techo.commons.error.ConflictException;
import co.techo.commons.error.NotFoundException;
import co.techo.commons.error.RuleViolationException;
import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.building.Building;
import co.techo.contracts.building.BuildingRepository;
import co.techo.contracts.building.BuildingService;
import co.techo.contracts.platform.UnitOfWork;
import co.techo.contracts.platform.Versions;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

@ApplicationScoped
public class UnitService {

    public static final String NOT_FOUND = "La unidad no existe.";
    public static final String CODE_TAKEN = "UNIT_CODE_TAKEN";

    private final UnitOfWork unitOfWork;
    private final UnitRepository units;
    private final BuildingRepository buildings;
    private final Clock clock;

    public UnitService(UnitOfWork unitOfWork, UnitRepository units, BuildingRepository buildings, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.units = units;
        this.buildings = buildings;
        this.clock = clock;
    }

    public Page<UnitListing> search(UnitFilter filter, PageRequest request) {
        return unitOfWork.execute(() -> units.search(filter, request));
    }

    public UnitListing get(UUID id) {
        return unitOfWork.execute(() -> listing(require(id)));
    }

    public UnitListing create(UUID buildingId, UnitData data) {
        return unitOfWork.execute(() -> {
            Building building = buildings.findById(buildingId)
                    .orElseThrow(() -> new RuleViolationException(BuildingService.NOT_FOUND));
            requireFreeCode(buildingId, data.code());
            RentalUnit unit = new RentalUnit(UUID.randomUUID(), buildingId, data, OffsetDateTime.now(clock));
            units.add(unit);
            return new UnitListing(unit, building);
        });
    }

    public UnitListing update(UUID id, UnitData data, long expectedVersion) {
        return unitOfWork.execute(() -> {
            RentalUnit unit = require(id);
            Versions.require(expectedVersion, unit.version());
            if (!unit.code().equals(data.code())) {
                requireFreeCode(unit.buildingId(), data.code());
            }
            unit.describe(data, OffsetDateTime.now(clock));
            return listing(unit);
        });
    }

    public UnitListing changeStatus(UUID id, UnitStatus target, long expectedVersion) {
        return unitOfWork.execute(() -> {
            RentalUnit unit = require(id);
            Versions.require(expectedVersion, unit.version());
            unit.changeStatusByHand(target, OffsetDateTime.now(clock));
            return listing(unit);
        });
    }

    private void requireFreeCode(UUID buildingId, String code) {
        if (units.existsByCode(buildingId, code)) {
            throw new ConflictException(CODE_TAKEN, "Ya hay una unidad con ese código en el edificio.");
        }
    }

    private RentalUnit require(UUID id) {
        return units.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private UnitListing listing(RentalUnit unit) {
        return new UnitListing(unit, buildings.findById(unit.buildingId()).orElseThrow());
    }
}
