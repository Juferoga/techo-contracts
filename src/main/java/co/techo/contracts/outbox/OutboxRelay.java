package co.techo.contracts.outbox;

import co.techo.commons.events.EventEnvelope;
import co.techo.commons.events.EventPublisher;
import co.techo.contracts.platform.ClockProducer;
import co.techo.contracts.platform.TechoConfig;
import co.techo.contracts.platform.UnitOfWork;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.function.Consumer;
import org.eclipse.microprofile.faulttolerance.exceptions.CircuitBreakerOpenException;
import org.jboss.logging.Logger;

@Startup
@ApplicationScoped
public class OutboxRelay {

    private static final Logger LOG = Logger.getLogger(OutboxRelay.class);

    private final UnitOfWork unitOfWork;
    private final OutboxRepository events;
    private final EventPublisher publisher;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final int batchSize;
    private final Counter published;
    private final Counter failed;

    @Inject
    public OutboxRelay(
            UnitOfWork unitOfWork,
            OutboxRepository events,
            EventPublisher publisher,
            ObjectMapper mapper,
            Clock clock,
            TechoConfig config,
            MeterRegistry metrics) {
        this(unitOfWork, events, publisher, mapper, clock, config.outbox().batchSize(), metrics);
    }

    OutboxRelay(
            UnitOfWork unitOfWork,
            OutboxRepository events,
            EventPublisher publisher,
            ObjectMapper mapper,
            Clock clock,
            int batchSize,
            MeterRegistry metrics) {
        this.unitOfWork = unitOfWork;
        this.events = events;
        this.publisher = publisher;
        this.mapper = mapper;
        this.clock = clock;
        this.batchSize = batchSize;
        this.published = metrics.counter("outbox.published");
        this.failed = metrics.counter("outbox.failed");
    }

    public int publishPending() {
        List<OutboxEvent> pending = unitOfWork.execute(() -> events.findPending(batchSize));
        int sent = 0;
        for (OutboxEvent event : pending) {
            try {
                publisher.publish(envelope(event));
            } catch (CircuitBreakerOpenException open) {
                return sent;
            } catch (RuntimeException failure) {
                LOG.warnf("No se pudo publicar el evento %s: %s", event.eventId(), failure.getMessage());
                update(event, stored -> stored.markFailed(String.valueOf(failure.getMessage())));
                failed.increment();
                continue;
            }
            update(event, stored -> stored.markPublished(OffsetDateTime.now(clock)));
            published.increment();
            sent++;
        }
        return sent;
    }

    private void update(OutboxEvent event, Consumer<OutboxEvent> change) {
        unitOfWork.run(() -> events.findById(event.eventId()).ifPresent(change));
    }

    private EventEnvelope<JsonNode> envelope(OutboxEvent event) {
        try {
            return new EventEnvelope<>(
                    event.eventId(),
                    event.eventType(),
                    event.schemaVersion(),
                    event.occurredAt().atZoneSameInstant(ClockProducer.ZONE).toOffsetDateTime(),
                    event.requestId(),
                    event.traceparent(),
                    Outbox.SOURCE,
                    mapper.readTree(event.payload()));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Los datos guardados del evento no son JSON", failure);
        }
    }
}
