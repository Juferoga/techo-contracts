package co.techo.contracts.building;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import java.util.Optional;
import java.util.UUID;

public interface BuildingRepository {

    void add(Building building);

    Optional<Building> findById(UUID id);

    Page<Building> search(BuildingFilter filter, PageRequest request);
}
