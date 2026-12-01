package co.techo.contracts.unit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "units")
public class RentalUnit {

    @Id
    private UUID id;

    @Column(name = "building_id", nullable = false, updatable = false)
    private UUID buildingId;

    @Column(nullable = false)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UnitType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UnitStatus status;

    @Column(name = "area_m2", nullable = false, precision = 6, scale = 2)
    private BigDecimal areaM2;

    @Column(nullable = false)
    private int bedrooms;

    @Column(name = "base_rent", nullable = false)
    private long baseRent;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected RentalUnit() {
    }

    public RentalUnit(UUID id, UUID buildingId, UnitData data, OffsetDateTime now) {
        this.id = id;
        this.buildingId = buildingId;
        this.status = UnitStatus.AVAILABLE;
        this.createdAt = now;
        describe(data, now);
    }

    public final void describe(UnitData data, OffsetDateTime now) {
        code = data.code();
        type = data.type();
        areaM2 = data.areaM2();
        bedrooms = data.bedrooms();
        baseRent = data.baseRent();
        updatedAt = now;
    }

    public void lease(OffsetDateTime now) {
        moveTo(status.state().lease(), now);
    }

    public void release(OffsetDateTime now) {
        moveTo(status.state().release(), now);
    }

    public void changeStatusByHand(UnitStatus target, OffsetDateTime now) {
        moveTo(switch (target) {
            case AVAILABLE -> status.state().returnToService();
            case UNDER_REPAIR -> status.state().sendToRepair();
            case LEASED -> status.state().markLeasedByHand();
        }, now);
    }

    private void moveTo(UnitStatus next, OffsetDateTime now) {
        status = next;
        updatedAt = now;
    }

    public UUID id() {
        return id;
    }

    public UUID buildingId() {
        return buildingId;
    }

    public String code() {
        return code;
    }

    public UnitType type() {
        return type;
    }

    public UnitStatus status() {
        return status;
    }

    public BigDecimal areaM2() {
        return areaM2;
    }

    public int bedrooms() {
        return bedrooms;
    }

    public long baseRent() {
        return baseRent;
    }

    public long version() {
        return version;
    }
}
