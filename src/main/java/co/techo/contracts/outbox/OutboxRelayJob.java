package co.techo.contracts.outbox;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

@ApplicationScoped
public class OutboxRelayJob {

    private static final Logger LOG = Logger.getLogger(OutboxRelayJob.class);

    private final OutboxRelay relay;

    public OutboxRelayJob(OutboxRelay relay) {
        this.relay = relay;
    }

    @Scheduled(every = "{techo.outbox.interval}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void publishPending() {
        try {
            relay.publishPending();
        } catch (RuntimeException failure) {
            LOG.warnf("El relevo del outbox no pudo completar el ciclo: %s", failure.getMessage());
        }
    }
}
