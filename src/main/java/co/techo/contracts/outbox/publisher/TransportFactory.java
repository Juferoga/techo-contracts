package co.techo.contracts.outbox.publisher;

import co.techo.commons.events.EventPublisher;
import co.techo.contracts.platform.AwsClients;
import co.techo.contracts.platform.TechoConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.net.URI;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;

@ApplicationScoped
public class TransportFactory {

    static final String SQS_ROUTES = "sqs-routes";
    static final String SNS = "sns";
    private static final List<String> PRODUCED_EVENTS = List.of("lease.created");

    @Produces
    @Singleton
    @Startup
    @Transport
    EventPublisher transport(TechoConfig config, ObjectMapper mapper) {
        return create(config, mapper);
    }

    static EventPublisher create(TechoConfig config, ObjectMapper mapper) {
        String kind = required(config.events().publisher(), "EVENT_PUBLISHER");
        return switch (kind) {
            case SQS_ROUTES -> sqsRoutes(config, mapper);
            case SNS -> new SnsPublisher(
                    SnsClient.builder()
                            .region(Region.of(config.aws().region()))
                            .httpClientBuilder(AwsClients.httpClient())
                            .overrideConfiguration(AwsClients.singleAttempt())
                            .build(),
                    mapper,
                    required(config.events().snsTopicArn(), "SNS_TOPIC_ARN"));
            default -> throw new IllegalStateException(
                    "EVENT_PUBLISHER debe ser " + SQS_ROUTES + " o " + SNS);
        };
    }

    private static EventPublisher sqsRoutes(TechoConfig config, ObjectMapper mapper) {
        Map<String, List<String>> routes = EventRoutes.load(
                mapper, Path.of(required(config.events().routesFile(), "EVENT_ROUTES_FILE")));
        Map<String, String> queueUrls = new HashMap<>();
        config.queues().notifications().ifPresent(url -> queueUrls.put("techo-notification-events", url));
        config.queues().receiptRequests().ifPresent(url -> queueUrls.put("techo-receipt-requests", url));
        config.queues().receiptResults().ifPresent(url -> queueUrls.put("techo-receipt-results", url));
        requireDestinations(routes, queueUrls);
        SqsClientBuilder builder = SqsClient.builder()
                .region(Region.of(config.aws().region()))
                .httpClientBuilder(AwsClients.httpClient())
                .overrideConfiguration(AwsClients.singleAttempt());
        config.events().sqsEndpoint().map(URI::create).ifPresent(builder::endpointOverride);
        return new SqsRoutesPublisher(builder.build(), mapper, routes, queueUrls);
    }

    private static void requireDestinations(Map<String, List<String>> routes, Map<String, String> queueUrls) {
        for (String event : PRODUCED_EVENTS) {
            List<String> queues = routes.getOrDefault(event, List.of());
            if (queues.isEmpty() || !queueUrls.keySet().containsAll(queues)) {
                throw new IllegalStateException(
                        "Faltan la ruta o la dirección de la cola para el evento " + event);
            }
        }
    }

    private static String required(Optional<String> value, String variable) {
        return value.orElseThrow(() -> new IllegalStateException("Falta la variable " + variable));
    }
}
