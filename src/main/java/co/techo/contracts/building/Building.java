package co.techo.contracts.building;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "buildings")
public class Building {

    @Id
    private UUID id;

    @Column(name = "owner_user_id", nullable = false)
    private String ownerUserId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Campus campus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Building() {
    }

    public Building(UUID id, BuildingData data, OffsetDateTime now) {
        this.id = id;
        this.createdAt = now;
        describe(data, now);
    }

    public final void describe(BuildingData data, OffsetDateTime now) {
        ownerUserId = data.ownerUserId();
        name = data.name();
        address = data.address();
        city = data.city();
        campus = data.campus();
        updatedAt = now;
    }

    public UUID id() {
        return id;
    }

    public String ownerUserId() {
        return ownerUserId;
    }

    public String name() {
        return name;
    }

    public String address() {
        return address;
    }

    public String city() {
        return city;
    }

    public Campus campus() {
        return campus;
    }
}
