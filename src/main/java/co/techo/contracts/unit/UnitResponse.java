package co.techo.contracts.unit;

import co.techo.contracts.building.Campus;
import java.math.BigDecimal;
import java.util.UUID;

public record UnitResponse(
        UUID id,
        UUID buildingId,
        String buildingName,
        Campus campus,
        String ownerUserId,
        String code,
        UnitType type,
        UnitStatus status,
        BigDecimal areaM2,
        int bedrooms,
        long baseRent,
        long version) {

    static UnitResponse from(UnitListing listing) {
        RentalUnit unit = listing.unit();
        return new UnitResponse(
                unit.id(),
                unit.buildingId(),
                listing.building().name(),
                listing.building().campus(),
                listing.building().ownerUserId(),
                unit.code(),
                unit.type(),
                unit.status(),
                unit.areaM2(),
                unit.bedrooms(),
                unit.baseRent(),
                unit.version());
    }
}
