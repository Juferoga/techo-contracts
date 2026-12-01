package co.techo.contracts.web;

import co.techo.commons.error.DomainException;
import co.techo.commons.error.FieldError;
import co.techo.commons.error.ProblemDetails;
import co.techo.commons.error.ValidationException;
import co.techo.contracts.platform.DependencyUnavailableException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class ProblemMappers {

    private static final Logger LOG = Logger.getLogger(ProblemMappers.class);
    static final String UNKNOWN_ROUTE = "La ruta no existe.";

    private static final String UNREADABLE_BODY = "No se pudo leer el cuerpo de la solicitud.";
    private static final Map<Integer, Problem> HTTP_PROBLEMS = Map.of(
            400, new Problem("Solicitud incorrecta", "VALIDATION_ERROR", UNREADABLE_BODY),
            404, new Problem("No encontrado", "NOT_FOUND", UNKNOWN_ROUTE),
            405, new Problem("Método no permitido", "METHOD_NOT_ALLOWED", "La ruta no admite ese método."),
            406, new Problem("No aceptable", "NOT_ACCEPTABLE", "No se puede responder en el formato pedido."),
            415, new Problem("Tipo de contenido no soportado", "UNSUPPORTED_MEDIA_TYPE", "Envía el cuerpo en JSON."));
    private static final Problem INTERNAL =
            new Problem("Error interno del servidor", "INTERNAL_ERROR", "Ocurrió un error inesperado.");

    private final CurrentRequest currentRequest;

    public ProblemMappers(CurrentRequest currentRequest) {
        this.currentRequest = currentRequest;
    }

    @ServerExceptionMapper
    public RestResponse<Map<String, Object>> domain(DomainException failure, UriInfo uri) {
        return respond(failure.toProblemDetails(instance(uri), requestId()));
    }

    @ServerExceptionMapper
    public RestResponse<Map<String, Object>> mismatchedBody(MismatchedInputException failure, UriInfo uri) {
        return respond(unreadable(failure).toProblemDetails(instance(uri), requestId()));
    }

    @ServerExceptionMapper
    public RestResponse<Map<String, Object>> web(WebApplicationException failure, UriInfo uri) {
        if (failure.getCause() instanceof JsonMappingException mapping) {
            return respond(unreadable(mapping).toProblemDetails(instance(uri), requestId()));
        }
        Response response = failure.getResponse();
        Problem problem = HTTP_PROBLEMS.getOrDefault(response.getStatus(), INTERNAL);
        int status = problem == INTERNAL ? 500 : response.getStatus();
        return respond(problem, status, uri);
    }

    @ServerExceptionMapper
    public RestResponse<Map<String, Object>> unavailable(DependencyUnavailableException failure, UriInfo uri) {
        LOG.error("Una dependencia no responde", failure);
        return respond(new Problem("Servicio no disponible", "UPSTREAM_ERROR", failure.getMessage()), 503, uri);
    }

    @ServerExceptionMapper
    public RestResponse<Map<String, Object>> unexpected(Throwable failure, UriInfo uri) {
        LOG.error("Error inesperado", failure);
        return respond(INTERNAL, 500, uri);
    }

    private static ValidationException unreadable(JsonMappingException failure) {
        StringBuilder field = new StringBuilder();
        for (JsonMappingException.Reference reference : failure.getPath()) {
            if (reference.getFieldName() == null) {
                field.append('[').append(reference.getIndex()).append(']');
            } else {
                field.append(field.isEmpty() ? "" : ".").append(reference.getFieldName());
            }
        }
        List<FieldError> errors = field.isEmpty()
                ? List.of()
                : List.of(new FieldError(field.toString(), "El valor no tiene el formato esperado."));
        return new ValidationException(UNREADABLE_BODY, errors);
    }

    private RestResponse<Map<String, Object>> respond(Problem problem, int status, UriInfo uri) {
        return respond(new ProblemDetails(
                ProblemDetails.BLANK_TYPE,
                problem.title(),
                status,
                problem.detail(),
                instance(uri),
                problem.code(),
                requestId(),
                List.of()));
    }

    private static RestResponse<Map<String, Object>> respond(ProblemDetails problem) {
        return RestResponse.ResponseBuilder.<Map<String, Object>>create(problem.status())
                .entity(problem.toMap())
                .header("Content-Type", ProblemDetails.MEDIA_TYPE)
                .build();
    }

    private static URI instance(UriInfo uri) {
        return URI.create(uri.getRequestUri().getRawPath());
    }

    private String requestId() {
        return currentRequest.context().requestId();
    }

    private record Problem(String title, String code, String detail) {
    }
}
