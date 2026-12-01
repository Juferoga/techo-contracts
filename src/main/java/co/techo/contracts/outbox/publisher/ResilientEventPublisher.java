package co.techo.contracts.outbox.publisher;

import co.techo.commons.events.EventEnvelope;
import co.techo.commons.events.EventPublisher;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.temporal.ChronoUnit;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;

@ApplicationScoped
public class ResilientEventPublisher implements EventPublisher {

    private final EventPublisher transport;

    public ResilientEventPublisher(@Transport EventPublisher transport) {
        this.transport = transport;
    }

    @Override
    @CircuitBreaker(
            requestVolumeThreshold = 4,
            failureRatio = 0.5,
            delay = 10,
            delayUnit = ChronoUnit.SECONDS,
            skipOn = UnroutableEventException.class)
    public void publish(EventEnvelope<?> event) {
        transport.publish(event);
    }
}
