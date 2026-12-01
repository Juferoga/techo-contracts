package co.techo.contracts.lease;

import java.time.LocalDate;
import java.util.UUID;

public record LeaseTerms(
        UUID unitId, String tenantUserId, long rentAmount, int paymentDay, LocalDate startDate, LocalDate endDate) {
}
