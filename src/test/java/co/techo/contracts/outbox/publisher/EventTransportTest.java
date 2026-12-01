package co.techo.contracts.outbox.publisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.techo.commons.events.EventEnvelope;
import co.techo.contracts.support.Scenario;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

class EventTransportTest {

    private static final String QUEUE = "techo-notification-events";
    private static final String QUEUE_URL = "http://queue.test.invalid/" + QUEUE;

    private final Scenario scenario = new Scenario();
    private final RecordingSqs sqs = new RecordingSqs();

    @Test
    void sqsRoutesSendsTheWholeEnvelopeToTheQueuesOfTheShippedRouteTable() throws Exception {
        Map<String, List<String>> routes = EventRoutes.load(scenario.mapper, Path.of("config/rutas.json"));
        EventEnvelope<Map<String, String>> event = event("lease.created");

        new SqsRoutesPublisher(sqs, scenario.mapper, routes, Map.of(QUEUE, QUEUE_URL)).publish(event);

        SendMessageRequest request = sqs.requests.getFirst();
        assertEquals(1, sqs.requests.size());
        assertEquals(QUEUE_URL, request.queueUrl());
        assertEquals("lease.created", request.messageAttributes().get("eventType").stringValue());
        JsonNode body = scenario.mapper.readTree(request.messageBody());
        List<String> members = new ArrayList<>();
        body.fieldNames().forEachRemaining(members::add);
        assertEquals(
                List.of("eventId", "eventType", "version", "occurredAt",
                        "requestId", "traceparent", "source", "data"),
                members);
        assertEquals("valor", body.get("data").get("clave").asText());
        assertTrue(body.get("occurredAt").asText().endsWith("-05:00"));
    }

    @Test
    void sqsRoutesRejectsEventsWithoutRouteOrQueueAddress() {
        SqsRoutesPublisher publisher = new SqsRoutesPublisher(
                sqs, scenario.mapper, Map.of("lease.created", List.of(QUEUE)), Map.of());

        assertThrows(UnroutableEventException.class, () -> publisher.publish(event("lease.created")));
        assertThrows(UnroutableEventException.class, () -> publisher.publish(event("lease.unknown")));
        assertTrue(sqs.requests.isEmpty());
    }

    @Test
    void snsPublishesToTheTopicWithTheEventTypeAttribute() throws Exception {
        List<PublishRequest> requests = new ArrayList<>();
        SnsClient sns = new SnsClient() {
            @Override
            public PublishResponse publish(PublishRequest request) {
                requests.add(request);
                return PublishResponse.builder().build();
            }

            @Override
            public String serviceName() {
                return SERVICE_NAME;
            }

            @Override
            public void close() {
                requests.clear();
            }
        };

        new SnsPublisher(sns, scenario.mapper, "arn:aws:sns:us-east-1:000000000000:techo-domain-events")
                .publish(event("lease.created"));

        PublishRequest request = requests.getFirst();
        assertTrue(request.topicArn().endsWith("techo-domain-events"));
        assertEquals(1, request.messageAttributes().size());
        assertEquals("lease.created", request.messageAttributes().get("eventType").stringValue());
        assertEquals("contracts", scenario.mapper.readTree(request.message()).get("source").asText());
    }

    private EventEnvelope<Map<String, String>> event(String type) {
        return EventEnvelope.create(type, "contracts", Map.of("clave", "valor"), Scenario.CONTEXT, scenario.clock);
    }

    private static final class RecordingSqs implements SqsClient {

        private final List<SendMessageRequest> requests = new ArrayList<>();

        @Override
        public SendMessageResponse sendMessage(SendMessageRequest request) {
            requests.add(request);
            return SendMessageResponse.builder().build();
        }

        @Override
        public String serviceName() {
            return SERVICE_NAME;
        }

        @Override
        public void close() {
            requests.clear();
        }
    }
}
