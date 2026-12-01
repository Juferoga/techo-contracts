package co.techo.contracts.lease;

import co.techo.commons.error.RuleViolationException;
import co.techo.contracts.ipc.IpcRate;
import co.techo.contracts.lease.increase.RentIncreaseStrategy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Entity
@Table(name = "leases")
public class Lease {

    @Id
    private UUID id;

    @Column(name = "unit_id", nullable = false, updatable = false)
    private UUID unitId;

    @Column(name = "tenant_user_id", nullable = false, updatable = false)
    private String tenantUserId;

    @Column(name = "rent_amount", nullable = false)
    private long rentAmount;

    @Column(name = "payment_day", nullable = false)
    private int paymentDay;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaseStatus status;

    @Column(name = "terminated_at")
    private OffsetDateTime terminatedAt;

    @Column(name = "termination_reason")
    private String terminationReason;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Lease() {
    }

    public Lease(UUID id, LeaseTerms terms, OffsetDateTime now) {
        this.id = id;
        this.unitId = terms.unitId();
        this.tenantUserId = terms.tenantUserId();
        this.rentAmount = terms.rentAmount();
        this.paymentDay = terms.paymentDay();
        this.startDate = terms.startDate();
        this.endDate = terms.endDate();
        this.status = LeaseStatus.DRAFT;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void activate(OffsetDateTime now) {
        LeaseStatus next = status.state().activate();
        if (isPastEnd(now.toLocalDate())) {
            throw new RuleViolationException("No puedes activar un contrato cuya fecha final ya pasó.");
        }
        moveTo(next, now);
    }

    public void terminate(String reason, OffsetDateTime now) {
        moveTo(status.state().terminate(), now);
        terminatedAt = now;
        terminationReason = reason;
    }

    public void expire(OffsetDateTime now) {
        LeaseStatus next = status.state().expire();
        if (!isPastEnd(now.toLocalDate())) {
            throw new RuleViolationException("El contrato todavía está vigente.");
        }
        moveTo(next, now);
    }

    public boolean isDueToExpire(LocalDate today) {
        return status == LeaseStatus.ACTIVE && isPastEnd(today);
    }

    public RentChange increaseRent(
            RentIncreaseStrategy strategy,
            IpcRate rate,
            LocalDate effectiveDate,
            Optional<LocalDate> lastChange,
            OffsetDateTime now) {
        status.state().requireRentAdjustable();
        requireValidEffectiveDate(effectiveDate, lastChange, now.toLocalDate());
        long previousAmount = rentAmount;
        rentAmount = strategy.increasedAmount(previousAmount, rate.percentage());
        updatedAt = now;
        return new RentChange(
                UUID.randomUUID(), id, rate.year(), effectiveDate, previousAmount, rentAmount, now);
    }

    private void requireValidEffectiveDate(LocalDate effectiveDate, Optional<LocalDate> lastChange, LocalDate today) {
        if (!effectiveDate.isAfter(startDate) || effectiveDate.isAfter(endDate)) {
            throw new RuleViolationException(
                    "La fecha del incremento debe ser posterior al inicio del contrato y no pasar de su final.");
        }
        if (effectiveDate.isAfter(today)) {
            throw new RuleViolationException("Solo puedes registrar un incremento cuya fecha ya llegó.");
        }
        if (lastChange.filter(previous -> !effectiveDate.isAfter(previous)).isPresent()) {
            throw new RuleViolationException("La fecha debe ser posterior a la del último incremento.");
        }
    }

    private boolean isPastEnd(LocalDate today) {
        return endDate.isBefore(today);
    }

    private void moveTo(LeaseStatus next, OffsetDateTime now) {
        status = next;
        updatedAt = now;
    }

    public UUID id() {
        return id;
    }

    public UUID unitId() {
        return unitId;
    }

    public String tenantUserId() {
        return tenantUserId;
    }

    public long rentAmount() {
        return rentAmount;
    }

    public int paymentDay() {
        return paymentDay;
    }

    public LocalDate startDate() {
        return startDate;
    }

    public LocalDate endDate() {
        return endDate;
    }

    public LeaseStatus status() {
        return status;
    }

    public String terminationReason() {
        return terminationReason;
    }

    public long version() {
        return version;
    }
}
