package co.techo.contracts.web;

import co.techo.commons.http.HeaderNames;
import co.techo.commons.trace.RequestContext;
import io.quarkus.vertx.http.runtime.CurrentVertxRequest;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ResourceInfo;
import java.lang.reflect.AnnotatedElement;
import java.util.Optional;
import org.jboss.logging.MDC;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.jboss.resteasy.reactive.server.ServerResponseFilter;

public class RequestFilters {

    private static final String REQUEST_ID_KEY = "requestId";

    private final CurrentRequest currentRequest;
    private final CurrentVertxRequest vertxRequest;

    public RequestFilters(CurrentRequest currentRequest, CurrentVertxRequest vertxRequest) {
        this.currentRequest = currentRequest;
        this.vertxRequest = vertxRequest;
    }

    @ServerRequestFilter(preMatching = true)
    public void open(ContainerRequestContext request) {
        RequestContext context = RequestContext.from(request::getHeaderString);
        currentRequest.open(context);
        MDC.put(REQUEST_ID_KEY, context.requestId());
    }

    @ServerRequestFilter
    public void rememberRoute(ResourceInfo resource) {
        vertxRequest.getCurrent()
                .put(AccessLog.ROUTE_KEY, path(resource.getResourceClass()) + path(resource.getResourceMethod()));
    }

    @ServerResponseFilter
    public void close(ContainerResponseContext response) {
        response.getHeaders().putSingle(HeaderNames.REQUEST_ID, currentRequest.context().requestId());
        MDC.remove(REQUEST_ID_KEY);
    }

    private static String path(AnnotatedElement element) {
        return Optional.ofNullable(element.getAnnotation(Path.class)).map(Path::value).orElse("");
    }
}
