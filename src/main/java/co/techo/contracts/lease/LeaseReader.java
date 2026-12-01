package co.techo.contracts.lease;

import co.techo.commons.error.NotFoundException;
import co.techo.contracts.building.BuildingRepository;
import co.techo.contracts.lease.document.LeaseDocumentRepository;
import co.techo.contracts.unit.RentalUnit;
import co.techo.contracts.unit.UnitRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

@ApplicationScoped
public class LeaseReader {

    public static final String NOT_FOUND = "El contrato no existe.";

    private final LeaseRepository leases;
    private final LeaseDocumentRepository documents;
    private final UnitRepository units;
    private final BuildingRepository buildings;

    public LeaseReader(
            LeaseRepository leases,
            LeaseDocumentRepository documents,
            UnitRepository units,
            BuildingRepository buildings) {
        this.leases = leases;
        this.documents = documents;
        this.units = units;
        this.buildings = buildings;
    }

    public Lease require(UUID id) {
        return leases.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    public LeaseListing listing(Lease lease) {
        RentalUnit unit = units.findById(lease.unitId()).orElseThrow();
        return new LeaseListing(lease, unit, buildings.findById(unit.buildingId()).orElseThrow());
    }

    public LeaseDetail detail(LeaseListing listing) {
        UUID id = listing.lease().id();
        return new LeaseDetail(listing, leases.guarantorsOf(id), documents.findByLease(id), leases.rentChangesOf(id));
    }
}
