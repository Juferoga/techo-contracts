package co.techo.contracts.lease.document;

import co.techo.commons.error.ConflictException;
import co.techo.commons.error.NotFoundException;
import co.techo.contracts.lease.LeaseReader;
import co.techo.contracts.platform.UnitOfWork;
import co.techo.contracts.storage.FileType;
import co.techo.contracts.storage.ObjectKeys;
import co.techo.contracts.storage.ObjectStorage;
import co.techo.contracts.storage.PresignedUrl;
import co.techo.contracts.storage.Upload;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

@ApplicationScoped
public class LeaseDocumentService {

    public static final String NOT_FOUND = "El documento no existe.";

    private final UnitOfWork unitOfWork;
    private final LeaseReader leases;
    private final LeaseDocumentRepository documents;
    private final ObjectStorage storage;
    private final Clock clock;

    public LeaseDocumentService(
            UnitOfWork unitOfWork,
            LeaseReader leases,
            LeaseDocumentRepository documents,
            ObjectStorage storage,
            Clock clock) {
        this.unitOfWork = unitOfWork;
        this.leases = leases;
        this.documents = documents;
        this.storage = storage;
        this.clock = clock;
    }

    public Upload requestUpload(UUID leaseId, FileType type) {
        unitOfWork.run(() -> leases.require(leaseId));
        return storage.presignUpload(ObjectKeys.leaseDocument(leaseId, type), type.contentType());
    }

    public LeaseDocument register(UUID leaseId, DocumentKind kind, String objectKey, String fileName) {
        return unitOfWork.execute(() -> {
            leases.require(leaseId);
            ObjectKeys.requireLeaseDocument(objectKey, leaseId, FileType.PDF);
            if (documents.existsByObjectKey(objectKey)) {
                throw new ConflictException("Ese documento ya está registrado.");
            }
            LeaseDocument document = new LeaseDocument(
                    UUID.randomUUID(), leaseId, kind, objectKey, fileName, OffsetDateTime.now(clock));
            documents.add(document);
            return document;
        });
    }

    public PresignedUrl requestDownload(UUID leaseId, UUID documentId) {
        LeaseDocument document = unitOfWork.execute(() -> documents.findById(documentId)
                .filter(candidate -> candidate.leaseId().equals(leaseId))
                .orElseThrow(() -> new NotFoundException(NOT_FOUND)));
        return storage.presignDownload(document.objectKey());
    }
}
