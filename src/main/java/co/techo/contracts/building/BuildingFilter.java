package co.techo.contracts.building;

import java.util.Optional;

public record BuildingFilter(Optional<String> ownerUserId, Optional<Campus> campus) {
}
