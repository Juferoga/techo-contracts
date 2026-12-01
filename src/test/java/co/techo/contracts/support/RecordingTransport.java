package co.techo.contracts.support;

import co.techo.commons.events.EventEnvelope;
import co.techo.commons.events.EventPublisher;
import co.techo.contracts.outbox.publisher.Transport;
import jakarta.annotation.Priority;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Singleton;
import java.util.ArrayList;
import java.util.List;

@Alternative
@Priority(1)
@Singleton
@Transport
public class RecordingTransport implements EventPublisher {

    private final List<EventEnvelope<?>> sent = new ArrayList<>();
    private int calls;
    private boolean failing;

    @Override
    public synchronized void publish(EventEnvelope<?> event) {
        calls++;
        if (failing) {
            throw new IllegalStateException("cola caida");
        }
        sent.add(event);
    }

    public synchronized void fail(boolean value) {
        failing = value;
    }

    public synchronized int calls() {
        return calls;
    }

    public synchronized List<EventEnvelope<?>> sent() {
        return List.copyOf(sent);
    }
}
