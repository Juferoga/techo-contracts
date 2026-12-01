package co.techo.contracts.storage;

import java.time.OffsetDateTime;

public record Upload(String uploadUrl, String objectKey, OffsetDateTime expiresAt) {
}
