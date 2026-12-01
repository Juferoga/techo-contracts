package co.techo.contracts.lease;

import java.time.LocalDate;
import java.util.UUID;

public record LeaseResponse(
        UUID id,
        UUID unitId,
        String unitCode,
        String buildingName,
        String tenantUserId,
        String ownerUserId,
        long rentAmount,
        int paymentDay,
        LocalDate startDate,
        LocalDate endDate,
        LeaseStatus status,
        long version) {

    static LeaseResponse from(LeaseListing listing) {
        Lease lease = listing.lease();
        return new LeaseResponse(
                lease.id(),
                lease.unitId(),
                listing.unit().code(),
                listing.building().name(),
                lease.tenantUserId(),
                listing.building().ownerUserId(),
                lease.rentAmount(),
                lease.paymentDay(),
                lease.startDate(),
                lease.endDate(),
                lease.status(),
                lease.version());
    }
}
