package co.techo.contracts.outbox.publisher;

import co.techo.commons.events.EventEnvelope;
import co.techo.commons.events.EventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;

public class SqsRoutesPublisher implements EventPublisher {

    private final SqsClient sqs;
    private final ObjectMapper mapper;
    private final Map<String, List<String>> routes;
    private final Map<String, String> queueUrls;

    public SqsRoutesPublisher(
            SqsClient sqs, ObjectMapper mapper, Map<String, List<String>> routes, Map<String, String> queueUrls) {
        this.sqs = sqs;
        this.mapper = mapper;
        this.routes = Map.copyOf(routes);
        this.queueUrls = Map.copyOf(queueUrls);
    }

    @Override
    public void publish(EventEnvelope<?> event) {
        List<String> destinations = routes.getOrDefault(event.eventType(), List.of()).stream()
                .map(this::urlOf)
                .toList();
        if (destinations.isEmpty()) {
            throw new UnroutableEventException("No hay una ruta para el evento " + event.eventType());
        }
        String body = EnvelopeJson.write(mapper, event);
        MessageAttributeValue eventType = MessageAttributeValue.builder()
                .dataType(EnvelopeJson.STRING_ATTRIBUTE)
                .stringValue(event.eventType())
                .build();
        destinations.forEach(url -> sqs.sendMessage(message -> message
                .queueUrl(url)
                .messageBody(body)
                .messageAttributes(Map.of(EnvelopeJson.EVENT_TYPE_ATTRIBUTE, eventType))));
    }

    private String urlOf(String queue) {
        String url = queueUrls.get(queue);
        if (url == null) {
            throw new UnroutableEventException("Falta la dirección de la cola " + queue);
        }
        return url;
    }
}
