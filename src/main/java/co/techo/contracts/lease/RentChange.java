package co.techo.contracts.lease;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "rent_changes")
public class RentChange {

    @Id
    private UUID id;

    @Column(name = "lease_id", nullable = false, updatable = false)
    private UUID leaseId;

    @Column(name = "ipc_year", nullable = false, updatable = false)
    private int ipcYear;

    @Column(name = "effective_date", nullable = false, updatable = false)
    private LocalDate effectiveDate;

    @Column(name = "previous_amount", nullable = false, updatable = false)
    private long previousAmount;

    @Column(name = "new_amount", nullable = false, updatable = false)
    private long newAmount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected RentChange() {
    }

    public RentChange(
            UUID id,
            UUID leaseId,
            int ipcYear,
            LocalDate effectiveDate,
            long previousAmount,
            long newAmount,
            OffsetDateTime createdAt) {
        this.id = id;
        this.leaseId = leaseId;
        this.ipcYear = ipcYear;
        this.effectiveDate = effectiveDate;
        this.previousAmount = previousAmount;
        this.newAmount = newAmount;
        this.createdAt = createdAt;
    }

    public UUID leaseId() {
        return leaseId;
    }

    public int ipcYear() {
        return ipcYear;
    }

    public LocalDate effectiveDate() {
        return effectiveDate;
    }

    public long previousAmount() {
        return previousAmount;
    }

    public long newAmount() {
        return newAmount;
    }
}
