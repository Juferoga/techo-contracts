package co.techo.contracts.resilience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.techo.commons.events.EventEnvelope;
import co.techo.commons.events.EventPublisher;
import co.techo.contracts.outbox.publisher.Transport;
import co.techo.contracts.storage.ObjectStorage;
import co.techo.contracts.support.FlakyS3Client;
import co.techo.contracts.support.RecordingTransport;
import co.techo.contracts.support.Scenario;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.faulttolerance.api.CircuitBreakerMaintenance;
import jakarta.inject.Inject;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.exceptions.CircuitBreakerOpenException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.model.S3Exception;

@QuarkusTest
class FaultToleranceTest {

    @Inject
    EventPublisher publisher;

    @Inject
    ObjectStorage storage;

    @Inject
    @Transport
    RecordingTransport transport;

    @Inject
    FlakyS3Client s3;

    @Inject
    CircuitBreakerMaintenance circuits;

    @AfterEach
    void closeTheCircuit() {
        transport.fail(false);
        circuits.resetAll();
    }

    @Test
    void thePublisherStopsCallingTheQueueOnceTheCircuitOpens() {
        EventEnvelope<Map<String, String>> event = EventEnvelope.create(
                "lease.created", "contracts", Map.of(), Scenario.CONTEXT, Clock.systemUTC());
        transport.fail(true);
        for (int attempt = 0; attempt < 4; attempt++) {
            assertThrows(IllegalStateException.class, () -> publisher.publish(event));
        }
        int callsWhenOpened = transport.calls();

        assertThrows(CircuitBreakerOpenException.class, () -> publisher.publish(event));

        assertEquals(callsWhenOpened, transport.calls());
    }

    @Test
    void deletingAnObjectIsRetriedUntilTheStorageAnswers() {
        String key = "units/" + UUID.randomUUID() + "/foto.png";
        s3.failNext(2, SdkClientException.create("almacenamiento caido"));

        storage.delete(key);

        assertEquals(3, s3.attemptsFor(key));
    }

    @Test
    void aRejectedDeletionIsNotRetried() {
        String key = "units/" + UUID.randomUUID() + "/foto.png";
        s3.failNext(1, (S3Exception) S3Exception.builder().statusCode(403).message("sin permiso").build());

        assertThrows(S3Exception.class, () -> storage.delete(key));

        assertEquals(1, s3.attemptsFor(key));
    }
}
