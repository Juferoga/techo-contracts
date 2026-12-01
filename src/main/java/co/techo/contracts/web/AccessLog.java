package co.techo.contracts.web;

import co.techo.commons.http.HeaderNames;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.vertx.http.runtime.filters.Filters;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.jboss.logging.Logger;

@ApplicationScoped
public class AccessLog {

    static final String CATEGORY = "techo.access";
    static final String ROUTE_KEY = "techo.route";
    static final String UNMATCHED_ROUTE = "unmatched";
    static final int PRIORITY = 1_000;

    private static final Logger LOG = Logger.getLogger(CATEGORY);
    private static final Set<String> PROBES = Set.of("/health", "/health/", "/metrics", "/metrics/");

    private final ObjectMapper mapper;

    public AccessLog(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    void register(@Observes Filters filters) {
        filters.register(this::track, PRIORITY);
    }

    private void track(RoutingContext context) {
        if (!PROBES.contains(context.normalizedPath())) {
            long started = System.nanoTime();
            context.addEndHandler(ended -> write(context, started));
        }
        context.next();
    }

    private void write(RoutingContext context, long started) {
        String requestId = Optional.ofNullable(context.response().headers().get(HeaderNames.REQUEST_ID))
                .orElseGet(() -> RequestIds.of(context));
        Entry entry = new Entry(
                requestId,
                context.request().method().name(),
                Optional.<String>ofNullable(context.get(ROUTE_KEY)).orElse(UNMATCHED_ROUTE),
                context.response().getStatusCode(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        try {
            LOG.info(mapper.writeValueAsString(entry));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("No se pudo escribir el registro de la petición", failure);
        }
    }

    record Entry(String requestId, String method, String route, int status, long durationMs) {
    }
}
