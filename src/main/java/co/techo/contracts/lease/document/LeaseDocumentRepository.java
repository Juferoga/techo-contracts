package co.techo.contracts.lease.document;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaseDocumentRepository {

    void add(LeaseDocument document);

    Optional<LeaseDocument> findById(UUID id);

    List<LeaseDocument> findByLease(UUID leaseId);

    boolean existsByObjectKey(String objectKey);
}
