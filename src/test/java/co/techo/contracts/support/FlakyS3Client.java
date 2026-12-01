package co.techo.contracts.support;

import jakarta.annotation.Priority;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Singleton;
import java.util.ArrayList;
import java.util.List;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse;

@Alternative
@Priority(1)
@Singleton
public class FlakyS3Client implements S3Client {

    private final List<String> attempts = new ArrayList<>();
    private int pendingFailures;
    private RuntimeException failure;

    @Override
    public synchronized DeleteObjectResponse deleteObject(DeleteObjectRequest request) {
        attempts.add(request.key());
        if (pendingFailures > 0) {
            pendingFailures--;
            throw failure;
        }
        return DeleteObjectResponse.builder().build();
    }

    public synchronized void failNext(int times, RuntimeException cause) {
        failure = cause;
        pendingFailures = times;
    }

    public synchronized long attemptsFor(String key) {
        return attempts.stream().filter(key::equals).count();
    }

    @Override
    public String serviceName() {
        return SERVICE_NAME;
    }

    @Override
    public void close() {
        attempts.clear();
    }
}
