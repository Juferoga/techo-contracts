package co.techo.contracts.outbox.publisher;

import co.techo.commons.events.EventEnvelope;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

final class EnvelopeJson {

    static final String EVENT_TYPE_ATTRIBUTE = "eventType";
    static final String STRING_ATTRIBUTE = "String";

    private EnvelopeJson() {
    }

    static String write(ObjectMapper mapper, EventEnvelope<?> event) {
        try {
            return mapper.writeValueAsString(event);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("No se pudo escribir el sobre del evento", failure);
        }
    }
}
