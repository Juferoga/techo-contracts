package co.techo.contracts.building;

import co.techo.commons.error.NotFoundException;
import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.platform.UnitOfWork;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

@ApplicationScoped
public class BuildingService {

    public static final String NOT_FOUND = "El edificio no existe.";

    private final UnitOfWork unitOfWork;
    private final BuildingRepository buildings;
    private final Clock clock;

    public BuildingService(UnitOfWork unitOfWork, BuildingRepository buildings, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.buildings = buildings;
        this.clock = clock;
    }

    public Page<Building> search(BuildingFilter filter, PageRequest request) {
        return unitOfWork.execute(() -> buildings.search(filter, request));
    }

    public Building get(UUID id) {
        return unitOfWork.execute(() -> require(id));
    }

    public Building create(BuildingData data) {
        return unitOfWork.execute(() -> {
            Building building = new Building(UUID.randomUUID(), data, OffsetDateTime.now(clock));
            buildings.add(building);
            return building;
        });
    }

    public Building update(UUID id, BuildingData data) {
        return unitOfWork.execute(() -> {
            Building building = require(id);
            building.describe(data, OffsetDateTime.now(clock));
            return building;
        });
    }

    private Building require(UUID id) {
        return buildings.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }
}
