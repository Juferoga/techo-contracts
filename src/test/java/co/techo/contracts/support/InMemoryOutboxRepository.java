package co.techo.contracts.support;

import co.techo.contracts.outbox.OutboxEvent;
import co.techo.contracts.outbox.OutboxRepository;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryOutboxRepository implements OutboxRepository {

    private final Map<UUID, OutboxEvent> rows = new LinkedHashMap<>();

    @Override
    public synchronized void add(OutboxEvent event) {
        rows.put(event.eventId(), event);
    }

    @Override
    public synchronized Optional<OutboxEvent> findById(UUID eventId) {
        return Optional.ofNullable(rows.get(eventId));
    }

    @Override
    public synchronized List<OutboxEvent> findPending(int limit) {
        return rows.values().stream()
                .filter(event -> event.publishedAt() == null)
                .sorted(Comparator.comparingInt(OutboxEvent::attempts).thenComparing(OutboxEvent::occurredAt))
                .limit(limit)
                .toList();
    }

    public synchronized List<OutboxEvent> all() {
        return List.copyOf(rows.values());
    }
}
