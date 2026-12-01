package co.techo.contracts.support;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.unit.RentalUnit;
import co.techo.contracts.unit.UnitFilter;
import co.techo.contracts.unit.UnitListing;
import co.techo.contracts.unit.UnitRepository;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryUnitRepository implements UnitRepository {

    private final Map<UUID, RentalUnit> rows = new LinkedHashMap<>();
    private final InMemoryBuildingRepository buildings;

    public InMemoryUnitRepository(InMemoryBuildingRepository buildings) {
        this.buildings = buildings;
    }

    @Override
    public synchronized void add(RentalUnit unit) {
        rows.put(unit.id(), unit);
    }

    @Override
    public synchronized Optional<RentalUnit> findById(UUID id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public synchronized boolean existsByCode(UUID buildingId, String code) {
        return rows.values().stream()
                .anyMatch(unit -> unit.buildingId().equals(buildingId) && unit.code().equals(code));
    }

    @Override
    public synchronized Page<UnitListing> search(UnitFilter filter, PageRequest request) {
        return Pages.slice(rows.values().stream()
                .map(unit -> new UnitListing(unit, buildings.findById(unit.buildingId()).orElseThrow()))
                .filter(row -> Pages.matches(filter.buildingId(), row.unit().buildingId()))
                .filter(row -> Pages.matches(filter.ownerUserId(), row.building().ownerUserId()))
                .filter(row -> Pages.matches(filter.status(), row.unit().status()))
                .filter(row -> Pages.matches(filter.type(), row.unit().type()))
                .filter(row -> Pages.matches(filter.campus(), row.building().campus()))
                .toList(), request);
    }
}
