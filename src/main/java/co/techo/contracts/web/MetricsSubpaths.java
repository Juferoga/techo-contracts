package co.techo.contracts.web;

import co.techo.commons.error.NotFoundException;
import co.techo.commons.error.ProblemDetails;
import co.techo.commons.http.HeaderNames;
import io.quarkus.vertx.http.runtime.filters.Filters;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

@ApplicationScoped
public class MetricsSubpaths {

    private static final String PREFIX = "/metrics/";

    void register(@Observes Filters filters) {
        filters.register(this::rejectUnknown, AccessLog.PRIORITY - 1);
    }

    private void rejectUnknown(RoutingContext context) {
        String path = context.normalizedPath();
        if (!path.startsWith(PREFIX) || path.equals(PREFIX)) {
            context.next();
            return;
        }
        String requestId = RequestIds.of(context);
        ProblemDetails problem = new NotFoundException(ProblemMappers.UNKNOWN_ROUTE).toProblemDetails(null, requestId);
        context.response()
                .setStatusCode(problem.status())
                .putHeader("Content-Type", ProblemDetails.MEDIA_TYPE)
                .putHeader(HeaderNames.REQUEST_ID, requestId)
                .end(new JsonObject(problem.toMap()).encode());
    }
}
