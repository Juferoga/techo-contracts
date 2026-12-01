package co.techo.contracts.unit;

import co.techo.contracts.building.Campus;
import java.util.Optional;
import java.util.UUID;

public record UnitFilter(
        Optional<UUID> buildingId,
        Optional<String> ownerUserId,
        Optional<UnitStatus> status,
        Optional<UnitType> type,
        Optional<Campus> campus) {
}
