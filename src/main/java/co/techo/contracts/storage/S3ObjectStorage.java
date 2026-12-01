package co.techo.contracts.storage;

import co.techo.contracts.platform.ClockProducer;
import io.smallrye.faulttolerance.api.ExponentialBackoff;
import io.smallrye.faulttolerance.api.RetryWhen;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.time.OffsetDateTime;
import org.eclipse.microprofile.faulttolerance.Retry;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

@ApplicationScoped
public class S3ObjectStorage implements ObjectStorage {

    private final S3Client client;
    private final S3Presigner presigner;
    private final S3Settings settings;

    public S3ObjectStorage(S3Client client, S3Presigner presigner, S3Settings settings) {
        this.client = client;
        this.presigner = presigner;
        this.settings = settings;
    }

    @Override
    public Upload presignUpload(String objectKey, String contentType) {
        PresignedPutObjectRequest signed = presigner.presignPutObject(request -> request
                .signatureDuration(settings.uploadTtl())
                .putObjectRequest(put -> put.bucket(settings.bucket()).key(objectKey).contentType(contentType)));
        return new Upload(signed.url().toString(), objectKey, local(signed.expiration()));
    }

    @Override
    public PresignedUrl presignDownload(String objectKey) {
        PresignedGetObjectRequest signed = presigner.presignGetObject(request -> request
                .signatureDuration(settings.downloadTtl())
                .getObjectRequest(get -> get.bucket(settings.bucket()).key(objectKey)));
        return new PresignedUrl(signed.url().toString(), local(signed.expiration()));
    }

    @Override
    @Retry(maxRetries = 2, delay = 200, jitter = 100)
    @ExponentialBackoff
    @RetryWhen(exception = TransientStorageFailure.class)
    public void delete(String objectKey) {
        client.deleteObject(request -> request.bucket(settings.bucket()).key(objectKey));
    }

    private static OffsetDateTime local(Instant instant) {
        return instant.atZone(ClockProducer.ZONE).toOffsetDateTime();
    }
}
