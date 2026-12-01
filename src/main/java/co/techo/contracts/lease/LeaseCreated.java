package co.techo.contracts.lease;

import java.time.LocalDate;
import java.util.UUID;

public record LeaseCreated(
        UUID leaseId,
        UUID unitId,
        String tenantUserId,
        String ownerUserId,
        long rentAmount,
        LocalDate startDate,
        LocalDate endDate) {

    public static final String EVENT_TYPE = "lease.created";

    static LeaseCreated from(LeaseListing listing) {
        Lease lease = listing.lease();
        return new LeaseCreated(
                lease.id(),
                lease.unitId(),
                lease.tenantUserId(),
                listing.building().ownerUserId(),
                lease.rentAmount(),
                lease.startDate(),
                lease.endDate());
    }
}
