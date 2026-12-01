package co.techo.contracts.lease.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "lease_documents")
public class LeaseDocument {

    @Id
    private UUID id;

    @Column(name = "lease_id", nullable = false, updatable = false)
    private UUID leaseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private DocumentKind kind;

    @Column(name = "object_key", nullable = false, updatable = false)
    private String objectKey;

    @Column(name = "file_name", nullable = false, updatable = false)
    private String fileName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected LeaseDocument() {
    }

    public LeaseDocument(
            UUID id, UUID leaseId, DocumentKind kind, String objectKey, String fileName, OffsetDateTime createdAt) {
        this.id = id;
        this.leaseId = leaseId;
        this.kind = kind;
        this.objectKey = objectKey;
        this.fileName = fileName;
        this.createdAt = createdAt;
    }

    public UUID id() {
        return id;
    }

    public UUID leaseId() {
        return leaseId;
    }

    public DocumentKind kind() {
        return kind;
    }

    public String objectKey() {
        return objectKey;
    }

    public String fileName() {
        return fileName;
    }

    public OffsetDateTime createdAt() {
        return createdAt;
    }
}
