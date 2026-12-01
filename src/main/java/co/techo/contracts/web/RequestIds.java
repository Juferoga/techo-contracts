package co.techo.contracts.web;

import co.techo.commons.trace.RequestContext;
import io.vertx.ext.web.RoutingContext;

final class RequestIds {

    private RequestIds() {
    }

    static String of(RoutingContext context) {
        return RequestContext.from(context.request()::getHeader).requestId();
    }
}
