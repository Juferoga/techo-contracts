package co.techo.contracts.lease;

import co.techo.contracts.platform.UnitOfWork;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.jboss.logging.Logger;

@ApplicationScoped
public class LeaseExpiration {

    private static final Logger LOG = Logger.getLogger(LeaseExpiration.class);

    private final UnitOfWork unitOfWork;
    private final LeaseRepository leases;
    private final LeaseReader reader;
    private final Clock clock;

    public LeaseExpiration(UnitOfWork unitOfWork, LeaseRepository leases, LeaseReader reader, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.leases = leases;
        this.reader = reader;
        this.clock = clock;
    }

    public int expireDueLeases() {
        List<UUID> due = unitOfWork.execute(() -> leases.findDueToExpire(LocalDate.now(clock)));
        int expired = 0;
        for (UUID id : due) {
            try {
                if (unitOfWork.execute(() -> expire(id))) {
                    expired++;
                }
            } catch (RuntimeException failure) {
                LOG.warnf("No se pudo vencer el contrato %s: %s", id, failure.getMessage());
            }
        }
        return expired;
    }

    private boolean expire(UUID id) {
        Lease lease = reader.require(id);
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (!lease.isDueToExpire(now.toLocalDate())) {
            return false;
        }
        LeaseListing listing = reader.listing(lease);
        lease.expire(now);
        listing.unit().release(now);
        return true;
    }
}
