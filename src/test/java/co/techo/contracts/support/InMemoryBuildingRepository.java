package co.techo.contracts.support;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.building.Building;
import co.techo.contracts.building.BuildingFilter;
import co.techo.contracts.building.BuildingRepository;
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
public class InMemoryBuildingRepository implements BuildingRepository {

    private final Map<UUID, Building> rows = new LinkedHashMap<>();

    @Override
    public synchronized void add(Building building) {
        rows.put(building.id(), building);
    }

    @Override
    public synchronized Optional<Building> findById(UUID id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public synchronized Page<Building> search(BuildingFilter filter, PageRequest request) {
        return Pages.slice(rows.values().stream()
                .filter(building -> Pages.matches(filter.ownerUserId(), building.ownerUserId()))
                .filter(building -> Pages.matches(filter.campus(), building.campus()))
                .toList(), request);
    }
}
