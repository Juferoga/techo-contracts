package co.techo.contracts.storage;

import java.time.OffsetDateTime;

public record PresignedUrl(String url, OffsetDateTime expiresAt) {
}
