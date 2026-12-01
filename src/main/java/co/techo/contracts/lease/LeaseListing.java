package co.techo.contracts.lease;

import co.techo.contracts.building.Building;
import co.techo.contracts.unit.RentalUnit;

public record LeaseListing(Lease lease, RentalUnit unit, Building building) {
}
