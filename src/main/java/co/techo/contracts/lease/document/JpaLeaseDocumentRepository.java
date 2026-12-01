package co.techo.contracts.lease.document;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class JpaLeaseDocumentRepository implements LeaseDocumentRepository {

    private final EntityManager entityManager;

    public JpaLeaseDocumentRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void add(LeaseDocument document) {
        entityManager.persist(document);
    }

    @Override
    public Optional<LeaseDocument> findById(UUID id) {
        return Optional.ofNullable(entityManager.find(LeaseDocument.class, id));
    }

    @Override
    public List<LeaseDocument> findByLease(UUID leaseId) {
        return entityManager
                .createQuery(
                        "select d from LeaseDocument d where d.leaseId = :lease order by d.createdAt, d.id",
                        LeaseDocument.class)
                .setParameter("lease", leaseId)
                .getResultList();
    }

    @Override
    public boolean existsByObjectKey(String objectKey) {
        return entityManager
                .createQuery("select count(*) from LeaseDocument d where d.objectKey = :key", Long.class)
                .setParameter("key", objectKey)
                .getSingleResult() > 0;
    }
}
