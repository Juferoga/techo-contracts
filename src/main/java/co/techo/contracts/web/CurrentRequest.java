package co.techo.contracts.web;

import co.techo.commons.trace.RequestContext;
import jakarta.enterprise.context.RequestScoped;

@RequestScoped
public class CurrentRequest {

    private RequestContext context;

    public RequestContext context() {
        if (context == null) {
            context = RequestContext.from(header -> null);
        }
        return context;
    }

    void open(RequestContext received) {
        context = received;
    }
}
