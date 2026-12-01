package co.techo.contracts.web;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@QuarkusTest
class AccessLogTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final List<String> lines = new CopyOnWriteArrayList<>();
    private final Logger logger = Logger.getLogger(AccessLog.CATEGORY);
    private final Handler capture = new Handler() {
        @Override
        public void publish(LogRecord logged) {
            lines.add(logged.getMessage());
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };

    @BeforeEach
    void listen() {
        logger.addHandler(capture);
    }

    @AfterEach
    void stopListening() {
        logger.removeHandler(capture);
    }

    @Test
    void writesOneJsonLinePerRequestWithTheRouteTemplateAndNothingPersonal() throws Exception {
        String leaseId = UUID.randomUUID().toString();
        String requestId = UUID.randomUUID().toString();

        given().header("X-Request-Id", requestId)
                .header("Remote-User", "persona.ficticia")
                .header("X-Client", "admin")
                .post("/leases/{id}/activation", leaseId)
                .then().statusCode(404);

        JsonNode line = lineOf(requestId);
        List<String> fields = new ArrayList<>();
        line.fieldNames().forEachRemaining(fields::add);
        assertEquals(List.of("requestId", "method", "route", "status", "durationMs"), fields);
        assertEquals("POST", line.get("method").asText());
        assertEquals("/leases/{id}/activation", line.get("route").asText());
        assertEquals(404, line.get("status").asInt());
        assertTrue(line.get("durationMs").isIntegralNumber());
        assertTrue(lines.stream().noneMatch(text -> text.contains(leaseId) || text.contains("persona.ficticia")));
        assertEquals(1, lines.stream().filter(text -> text.contains(requestId)).count());
    }

    @Test
    void joinsTheClassAndMethodTemplatesAndKeepsTheGeneratedRequestId() throws Exception {
        String requestId = given().delete("/units/{id}/photos/{photo}", UUID.randomUUID(), UUID.randomUUID())
                .then().statusCode(404)
                .extract().header("X-Request-Id");

        assertEquals("/units/{id}/photos/{photoId}", lineOf(requestId).get("route").asText());
    }

    @ParameterizedTest
    @CsvSource({"GET, /error", "POST, /error", "GET, /ruta-inexistente", "GET, /q/health", "GET, /metrics/extra"})
    void answersUnknownRoutesWithAProblemAndLogsThemWithoutTheirPath(Method method, String path) throws Exception {
        String requestId = UUID.randomUUID().toString();

        given().header("X-Request-Id", requestId).request(method, path).then()
                .statusCode(404)
                .contentType("application/problem+json")
                .header("X-Request-Id", requestId)
                .body("code", equalTo("NOT_FOUND"))
                .body("title", equalTo("No encontrado"))
                .body("requestId", equalTo(requestId));

        JsonNode line = lineOf(requestId);
        assertEquals("unmatched", line.get("route").asText());
        assertEquals(404, line.get("status").asInt());
    }

    @Test
    void doesNotLogHealthOrMetrics() throws Exception {
        Set<String> probes = Set.of(UUID.randomUUID().toString(), UUID.randomUUID().toString());
        var identifiers = probes.iterator();
        given().header("X-Request-Id", identifiers.next()).get("/health").then().statusCode(200);
        given().header("X-Request-Id", identifiers.next()).get("/metrics").then().statusCode(200);
        String marker = UUID.randomUUID().toString();
        given().header("X-Request-Id", marker).get("/ipc-rates").then().statusCode(200);

        lineOf(marker);

        assertTrue(lines.stream().noneMatch(text -> probes.stream().anyMatch(text::contains)));
        assertTrue(lines.stream().noneMatch(text -> text.contains("/health") || text.contains("/metrics\"")));
    }

    private JsonNode lineOf(String requestId) throws InterruptedException, JsonProcessingException {
        for (int attempt = 0; attempt < 200; attempt++) {
            for (String text : lines) {
                if (text.contains(requestId)) {
                    return mapper.readTree(text);
                }
            }
            Thread.sleep(10);
        }
        return fail("No se registró la petición " + requestId);
    }
}
