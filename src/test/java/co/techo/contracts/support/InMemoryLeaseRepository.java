package co.techo.contracts.support;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.building.Building;
import co.techo.contracts.lease.Guarantor;
import co.techo.contracts.lease.Lease;
import co.techo.contracts.lease.LeaseFilter;
import co.techo.contracts.lease.LeaseListing;
import co.techo.contracts.lease.LeaseRepository;
import co.techo.contracts.lease.RentChange;
import co.techo.contracts.unit.RentalUnit;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryLeaseRepository implements LeaseRepository {

    private final Map<UUID, Lease> rows = new LinkedHashMap<>();
    private final List<Guarantor> guarantors = new ArrayList<>();
    private final List<RentChange> changes = new ArrayList<>();
    private final InMemoryUnitRepository units;
    private final InMemoryBuildingRepository buildings;

    public InMemoryLeaseRepository(InMemoryUnitRepository units, InMemoryBuildingRepository buildings) {
        this.units = units;
        this.buildings = buildings;
    }

    @Override
    public synchronized void add(Lease lease) {
        rows.put(lease.id(), lease);
    }

    @Override
    public synchronized void addGuarantor(Guarantor guarantor) {
        guarantors.add(guarantor);
    }

    @Override
    public synchronized void addRentChange(RentChange change) {
        changes.add(change);
    }

    @Override
    public synchronized Optional<Lease> findById(UUID id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public synchronized Page<LeaseListing> search(LeaseFilter filter, PageRequest request) {
        return Pages.slice(rows.values().stream()
                .map(this::listing)
                .filter(row -> Pages.matches(filter.tenantUserId(), row.lease().tenantUserId()))
                .filter(row -> Pages.matches(filter.ownerUserId(), row.building().ownerUserId()))
                .filter(row -> Pages.matches(filter.unitId(), row.lease().unitId()))
                .filter(row -> Pages.matches(filter.status(), row.lease().status()))
                .toList(), request);
    }

    @Override
    public synchronized List<UUID> findDueToExpire(LocalDate today) {
        return rows.values().stream().filter(lease -> lease.isDueToExpire(today)).map(Lease::id).toList();
    }

    @Override
    public synchronized List<Guarantor> guarantorsOf(UUID leaseId) {
        return guarantors.stream().filter(guarantor -> guarantor.leaseId().equals(leaseId)).toList();
    }

    @Override
    public synchronized List<RentChange> rentChangesOf(UUID leaseId) {
        return changes.stream().filter(change -> change.leaseId().equals(leaseId)).toList();
    }

    private LeaseListing listing(Lease lease) {
        RentalUnit unit = units.findById(lease.unitId()).orElseThrow();
        Building building = buildings.findById(unit.buildingId()).orElseThrow();
        return new LeaseListing(lease, unit, building);
    }
}
