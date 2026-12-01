package co.techo.contracts.outbox.publisher;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

final class EventRoutes {

    private EventRoutes() {
    }

    static Map<String, List<String>> load(ObjectMapper mapper, Path file) {
        try {
            return mapper.readValue(Files.readString(file), new TypeReference<Map<String, List<String>>>() {
            });
        } catch (IOException failure) {
            throw new UncheckedIOException("No se pudo leer la tabla de rutas de eventos", failure);
        }
    }
}
