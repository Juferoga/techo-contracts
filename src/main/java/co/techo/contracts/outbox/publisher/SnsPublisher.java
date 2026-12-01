package co.techo.contracts.outbox.publisher;

import co.techo.commons.events.EventEnvelope;
import co.techo.commons.events.EventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.MessageAttributeValue;

public class SnsPublisher implements EventPublisher {

    private final SnsClient sns;
    private final ObjectMapper mapper;
    private final String topicArn;

    public SnsPublisher(SnsClient sns, ObjectMapper mapper, String topicArn) {
        this.sns = sns;
        this.mapper = mapper;
        this.topicArn = topicArn;
    }

    @Override
    public void publish(EventEnvelope<?> event) {
        MessageAttributeValue eventType = MessageAttributeValue.builder()
                .dataType(EnvelopeJson.STRING_ATTRIBUTE)
                .stringValue(event.eventType())
                .build();
        sns.publish(request -> request
                .topicArn(topicArn)
                .message(EnvelopeJson.write(mapper, event))
                .messageAttributes(Map.of(EnvelopeJson.EVENT_TYPE_ATTRIBUTE, eventType)));
    }
}
