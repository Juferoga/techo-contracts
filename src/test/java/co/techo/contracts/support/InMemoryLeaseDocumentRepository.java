package co.techo.contracts.support;

import co.techo.contracts.lease.document.LeaseDocument;
import co.techo.contracts.lease.document.LeaseDocumentRepository;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryLeaseDocumentRepository implements LeaseDocumentRepository {

    private final Map<UUID, LeaseDocument> rows = new LinkedHashMap<>();

    @Override
    public synchronized void add(LeaseDocument document) {
        rows.put(document.id(), document);
    }

    @Override
    public synchronized Optional<LeaseDocument> findById(UUID id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public synchronized List<LeaseDocument> findByLease(UUID leaseId) {
        return rows.values().stream().filter(document -> document.leaseId().equals(leaseId)).toList();
    }

    @Override
    public synchronized boolean existsByObjectKey(String objectKey) {
        return rows.values().stream().anyMatch(document -> document.objectKey().equals(objectKey));
    }
}
