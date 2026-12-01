package co.techo.contracts.lease;

import java.util.Optional;
import java.util.UUID;

public record LeaseFilter(
        Optional<String> tenantUserId,
        Optional<String> ownerUserId,
        Optional<UUID> unitId,
        Optional<LeaseStatus> status) {
}
