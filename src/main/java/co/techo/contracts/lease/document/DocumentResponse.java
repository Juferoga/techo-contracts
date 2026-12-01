package co.techo.contracts.lease.document;

import co.techo.contracts.platform.ClockProducer;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentResponse(UUID id, DocumentKind kind, String fileName, OffsetDateTime createdAt) {

    public static DocumentResponse from(LeaseDocument document) {
        return new DocumentResponse(
                document.id(),
                document.kind(),
                document.fileName(),
                document.createdAt().atZoneSameInstant(ClockProducer.ZONE).toOffsetDateTime());
    }
}
