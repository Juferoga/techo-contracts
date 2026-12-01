package co.techo.contracts.lease;

import co.techo.commons.error.RuleViolationException;
import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.commons.trace.RequestContext;
import co.techo.contracts.ipc.IpcRate;
import co.techo.contracts.ipc.IpcRateRepository;
import co.techo.contracts.lease.increase.RentIncreaseStrategy;
import co.techo.contracts.outbox.Outbox;
import co.techo.contracts.platform.UnitOfWork;
import co.techo.contracts.unit.UnitRepository;
import co.techo.contracts.unit.UnitService;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class LeaseService {

    private final UnitOfWork unitOfWork;
    private final LeaseRepository leases;
    private final LeaseReader reader;
    private final UnitRepository units;
    private final IpcRateRepository ipcRates;
    private final RentIncreaseStrategy rentIncrease;
    private final Outbox outbox;
    private final Clock clock;

    public LeaseService(
            UnitOfWork unitOfWork,
            LeaseRepository leases,
            LeaseReader reader,
            UnitRepository units,
            IpcRateRepository ipcRates,
            RentIncreaseStrategy rentIncrease,
            Outbox outbox,
            Clock clock) {
        this.unitOfWork = unitOfWork;
        this.leases = leases;
        this.reader = reader;
        this.units = units;
        this.ipcRates = ipcRates;
        this.rentIncrease = rentIncrease;
        this.outbox = outbox;
        this.clock = clock;
    }

    public Page<LeaseListing> search(LeaseFilter filter, PageRequest request) {
        return unitOfWork.execute(() -> leases.search(filter, request));
    }

    public LeaseDetail get(UUID id) {
        return unitOfWork.execute(() -> reader.detail(reader.listing(reader.require(id))));
    }

    public LeaseDetail create(LeaseTerms terms, List<GuarantorData> guarantors) {
        return unitOfWork.execute(() -> {
            if (units.findById(terms.unitId()).isEmpty()) {
                throw new RuleViolationException(UnitService.NOT_FOUND);
            }
            Lease lease = new Lease(UUID.randomUUID(), terms, now());
            leases.add(lease);
            guarantors.forEach(guarantor ->
                    leases.addGuarantor(new Guarantor(UUID.randomUUID(), lease.id(), guarantor)));
            return reader.detail(reader.listing(lease));
        });
    }

    public LeaseDetail activate(UUID id, RequestContext context) {
        return unitOfWork.execute(() -> {
            Lease lease = reader.require(id);
            LeaseListing listing = reader.listing(lease);
            OffsetDateTime now = now();
            lease.activate(now);
            listing.unit().lease(now);
            outbox.record(LeaseCreated.EVENT_TYPE, LeaseCreated.from(listing), context);
            return reader.detail(listing);
        });
    }

    public LeaseDetail terminate(UUID id, String reason) {
        return unitOfWork.execute(() -> {
            Lease lease = reader.require(id);
            LeaseListing listing = reader.listing(lease);
            OffsetDateTime now = now();
            lease.terminate(reason, now);
            listing.unit().release(now);
            return reader.detail(listing);
        });
    }

    public RentChange increaseRent(UUID id, int ipcYear, LocalDate effectiveDate) {
        return unitOfWork.execute(() -> {
            Lease lease = reader.require(id);
            IpcRate rate = ipcRates.findByYear(ipcYear)
                    .orElseThrow(() -> new RuleViolationException(
                            "No hay un IPC registrado para el año " + ipcYear + "."));
            Optional<LocalDate> lastChange = leases.rentChangesOf(id).stream()
                    .map(RentChange::effectiveDate)
                    .max(LocalDate::compareTo);
            RentChange change = lease.increaseRent(rentIncrease, rate, effectiveDate, lastChange, now());
            leases.addRentChange(change);
            return change;
        });
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }
}
