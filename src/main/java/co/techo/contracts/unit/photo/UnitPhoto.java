package co.techo.contracts.unit.photo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "unit_photos")
public class UnitPhoto {

    @Id
    private UUID id;

    @Column(name = "unit_id", nullable = false, updatable = false)
    private UUID unitId;

    @Column(name = "object_key", nullable = false, updatable = false)
    private String objectKey;

    @Column(name = "content_type", nullable = false, updatable = false)
    private String contentType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected UnitPhoto() {
    }

    public UnitPhoto(UUID id, UUID unitId, String objectKey, String contentType, OffsetDateTime createdAt) {
        this.id = id;
        this.unitId = unitId;
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.createdAt = createdAt;
    }

    public UUID id() {
        return id;
    }

    public UUID unitId() {
        return unitId;
    }

    public String objectKey() {
        return objectKey;
    }

    public String contentType() {
        return contentType;
    }
}
