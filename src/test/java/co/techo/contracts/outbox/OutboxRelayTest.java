package co.techo.contracts.outbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import co.techo.commons.events.EventEnvelope;
import co.techo.commons.events.EventPublisher;
import co.techo.contracts.support.Scenario;
import com.fasterxml.jackson.databind.JsonNode;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.eclipse.microprofile.faulttolerance.exceptions.CircuitBreakerOpenException;
import org.junit.jupiter.api.Test;

class OutboxRelayTest {

    private final Scenario scenario = new Scenario();
    private final Outbox outbox = new Outbox(scenario.events, scenario.mapper, scenario.clock);
    private final SimpleMeterRegistry metrics = new SimpleMeterRegistry();

    @Test
    void publishesEachPendingEventOnceWithTheStoredEnvelope() {
        record("primero");
        List<EventEnvelope<?>> sent = new ArrayList<>();
        OutboxRelay relay = relay(sent::add);

        assertEquals(1, relay.publishPending());
        assertEquals(0, relay.publishPending());

        OutboxEvent stored = scenario.events.all().getFirst();
        EventEnvelope<?> envelope = sent.getFirst();
        assertEquals(stored.eventId(), envelope.eventId());
        assertEquals("lease.created", envelope.eventType());
        assertEquals("contracts", envelope.source());
        assertEquals(stored.requestId(), envelope.requestId());
        assertEquals(stored.traceparent(), envelope.traceparent());
        assertEquals("-05:00", envelope.occurredAt().getOffset().toString());
        assertEquals("primero", ((JsonNode) envelope.data()).get("marca").asText());
        assertNotNull(stored.publishedAt());
        assertEquals(1, metrics.counter("outbox.published").count());
        assertEquals(0, metrics.counter("outbox.failed").count());
    }

    @Test
    void aFailedEventStaysPendingAndDoesNotBlockTheOthers() {
        record("roto");
        record("sano");
        OutboxRelay relay = relay(event -> {
            if (((JsonNode) event.data()).get("marca").asText().equals("roto")) {
                throw new IllegalStateException("x".repeat(800));
            }
        });

        assertEquals(1, relay.publishPending());

        OutboxEvent broken = scenario.events.all().getFirst();
        assertNull(broken.publishedAt());
        assertEquals(1, broken.attempts());
        assertEquals(500, broken.lastError().length());
        assertEquals(1, metrics.counter("outbox.failed").count());
        assertNotNull(scenario.events.all().getLast().publishedAt());
    }

    @Test
    void anOpenCircuitStopsTheCycleWithoutCountingAttempts() {
        record("uno");
        record("dos");
        List<EventEnvelope<?>> calls = new ArrayList<>();
        OutboxRelay relay = relay(event -> {
            calls.add(event);
            throw new CircuitBreakerOpenException("abierto");
        });

        assertEquals(0, relay.publishPending());

        assertEquals(1, calls.size());
        scenario.events.all().forEach(event -> assertEquals(0, event.attempts()));
    }

    private void record(String mark) {
        outbox.record("lease.created", Map.of("marca", mark), Scenario.CONTEXT);
    }

    private OutboxRelay relay(EventPublisher publisher) {
        return new OutboxRelay(
                scenario.unitOfWork, scenario.events, publisher, scenario.mapper, scenario.clock, 10, metrics);
    }
}
