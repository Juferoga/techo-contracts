package co.techo.contracts.outbox;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class JpaOutboxRepository implements OutboxRepository {

    private final EntityManager entityManager;

    public JpaOutboxRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void add(OutboxEvent event) {
        entityManager.persist(event);
    }

    @Override
    public Optional<OutboxEvent> findById(UUID eventId) {
        return Optional.ofNullable(entityManager.find(OutboxEvent.class, eventId));
    }

    @Override
    public List<OutboxEvent> findPending(int limit) {
        return entityManager
                .createQuery(
                        "select e from OutboxEvent e where e.publishedAt is null order by e.attempts, e.occurredAt",
                        OutboxEvent.class)
                .setMaxResults(limit)
                .getResultList();
    }
}
