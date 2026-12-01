package co.techo.contracts.lease;

import co.techo.contracts.lease.document.DocumentResponse;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.util.List;

public record LeaseDetailResponse(
        @JsonUnwrapped LeaseResponse lease,
        List<GuarantorData> guarantors,
        List<DocumentResponse> documents,
        List<RentChangeResponse> rentChanges) {

    static LeaseDetailResponse from(LeaseDetail detail) {
        return new LeaseDetailResponse(
                LeaseResponse.from(detail.listing()),
                detail.guarantors().stream().map(Guarantor::data).toList(),
                detail.documents().stream().map(DocumentResponse::from).toList(),
                detail.rentChanges().stream().map(RentChangeResponse::from).toList());
    }
}
