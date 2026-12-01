package co.techo.contracts.unit;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import java.util.Optional;
import java.util.UUID;

public interface UnitRepository {

    void add(RentalUnit unit);

    Optional<RentalUnit> findById(UUID id);

    boolean existsByCode(UUID buildingId, String code);

    Page<UnitListing> search(UnitFilter filter, PageRequest request);
}
