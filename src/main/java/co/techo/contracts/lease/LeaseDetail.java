package co.techo.contracts.lease;

import co.techo.contracts.lease.document.LeaseDocument;
import java.util.List;

public record LeaseDetail(
        LeaseListing listing, List<Guarantor> guarantors, List<LeaseDocument> documents, List<RentChange> rentChanges) {
}
