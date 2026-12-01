package co.techo.contracts.outbox;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxRepository {

    void add(OutboxEvent event);

    Optional<OutboxEvent> findById(UUID eventId);

    List<OutboxEvent> findPending(int limit);
}
