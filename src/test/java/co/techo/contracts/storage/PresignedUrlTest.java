package co.techo.contracts.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.techo.commons.error.RuleViolationException;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

class PresignedUrlTest {

    private final S3Settings settings = new S3Settings(
            "us-east-1",
            Optional.of(URI.create("http://internal.test.invalid:9000")),
            Optional.of(URI.create("https://files.test.invalid:8443")),
            "techo-files",
            Optional.of("test-access"),
            Optional.of("test-secret"),
            Duration.ofMinutes(10),
            Duration.ofMinutes(5));

    @Test
    void signsForTheBrowserAddressWithoutAPayloadChecksum() {
        try (S3Presigner presigner = S3Clients.buildPresigner(settings)) {
            ObjectStorage storage = new S3ObjectStorage(null, presigner, settings);

            URI upload = URI.create(storage.presignUpload("units/a/b.png", "image/png").uploadUrl());
            URI download = URI.create(storage.presignDownload("units/a/b.png").url());

            assertEquals("files.test.invalid:8443", upload.getAuthority());
            assertEquals("/techo-files/units/a/b.png", upload.getPath());
            assertTrue(upload.getQuery().contains("X-Amz-Expires=600"));
            assertTrue(upload.getQuery().contains("X-Amz-SignedHeaders=content-type;host"));
            assertFalse(upload.getQuery().toLowerCase().contains("checksum"));
            assertEquals("files.test.invalid:8443", download.getAuthority());
            assertTrue(download.getQuery().contains("X-Amz-Expires=300"));
        }
    }

    @Test
    void onlyAcceptsKeysIssuedForTheSameRecordAndType() {
        UUID leaseId = UUID.randomUUID();
        String key = ObjectKeys.leaseDocument(leaseId, FileType.PDF);

        ObjectKeys.requireLeaseDocument(key, leaseId, FileType.PDF);

        assertThrows(RuleViolationException.class,
                () -> ObjectKeys.requireLeaseDocument(key, UUID.randomUUID(), FileType.PDF));
        assertThrows(RuleViolationException.class,
                () -> ObjectKeys.requireUnitPhoto(key, leaseId, FileType.PDF));
        assertThrows(RuleViolationException.class, () -> ObjectKeys.requireLeaseDocument(
                "leases/" + leaseId + "/../otro.pdf", leaseId, FileType.PDF));
    }
}
