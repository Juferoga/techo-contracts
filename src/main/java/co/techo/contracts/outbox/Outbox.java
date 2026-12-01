package co.techo.contracts.outbox;

import co.techo.commons.events.EventEnvelope;
import co.techo.commons.trace.RequestContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Clock;

@ApplicationScoped
public class Outbox {

    public static final String SOURCE = "contracts";

    private final OutboxRepository events;
    private final ObjectMapper mapper;
    private final Clock clock;

    public Outbox(OutboxRepository events, ObjectMapper mapper, Clock clock) {
        this.events = events;
        this.mapper = mapper;
        this.clock = clock;
    }

    public void record(String eventType, Object data, RequestContext context) {
        EventEnvelope<Object> envelope = EventEnvelope.create(eventType, SOURCE, data, context, clock);
        events.add(new OutboxEvent(
                envelope.eventId(),
                envelope.eventType(),
                envelope.version(),
                envelope.occurredAt(),
                envelope.requestId(),
                envelope.traceparent(),
                json(envelope.data())));
    }

    private String json(Object data) {
        try {
            return mapper.writeValueAsString(data);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("No se pudieron escribir los datos del evento", failure);
        }
    }
}
