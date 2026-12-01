package co.techo.contracts.storage;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

public record S3Settings(
        String region,
        Optional<URI> endpoint,
        Optional<URI> publicEndpoint,
        String bucket,
        Optional<String> accessKey,
        Optional<String> secretKey,
        Duration uploadTtl,
        Duration downloadTtl) {
}
