package co.techo.contracts.lease;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

@ApplicationScoped
public class LeaseExpirationJob {

    private static final Logger LOG = Logger.getLogger(LeaseExpirationJob.class);

    private final LeaseExpiration expiration;

    public LeaseExpirationJob(LeaseExpiration expiration) {
        this.expiration = expiration;
    }

    @Scheduled(every = "{techo.lease-expiration.interval}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void expireDueLeases() {
        try {
            int expired = expiration.expireDueLeases();
            if (expired > 0) {
                LOG.infof("Contratos vencidos en este ciclo: %d", expired);
            }
        } catch (RuntimeException failure) {
            LOG.warnf("No se pudo revisar el vencimiento de contratos: %s", failure.getMessage());
        }
    }
}
