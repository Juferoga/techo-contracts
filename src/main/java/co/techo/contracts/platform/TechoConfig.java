package co.techo.contracts.platform;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;
import java.util.Optional;

@ConfigMapping(prefix = "techo")
public interface TechoConfig {

    String appEnv();

    Aws aws();

    Events events();

    Queues queues();

    S3 s3();

    Outbox outbox();

    LeaseExpiration leaseExpiration();

    interface Aws {
        String region();
    }

    interface Events {
        Optional<String> publisher();

        Optional<String> routesFile();

        Optional<String> sqsEndpoint();

        Optional<String> snsTopicArn();
    }

    interface Queues {
        Optional<String> notifications();

        Optional<String> receiptRequests();

        Optional<String> receiptResults();
    }

    interface S3 {
        Optional<String> endpoint();

        Optional<String> publicEndpoint();

        String bucket();

        Optional<String> accessKey();

        Optional<String> secretKey();

        Duration uploadTtl();

        Duration downloadTtl();
    }

    interface Outbox {
        String interval();

        int batchSize();
    }

    interface LeaseExpiration {
        String interval();
    }
}
