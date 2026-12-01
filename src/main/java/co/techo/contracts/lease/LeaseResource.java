package co.techo.contracts.lease;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.web.CurrentRequest;
import co.techo.contracts.web.RequestParameters;
import co.techo.contracts.web.validation.Fields;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;
import java.util.UUID;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/leases")
@Produces(MediaType.APPLICATION_JSON)
public class LeaseResource {

    private static final int MAX_REASON = 500;
    private static final int FIRST_YEAR = 1900;
    private static final int LAST_YEAR = 2099;

    private final LeaseService service;
    private final CurrentRequest currentRequest;

    public LeaseResource(LeaseService service, CurrentRequest currentRequest) {
        this.service = service;
        this.currentRequest = currentRequest;
    }

    @GET
    public Page<LeaseResponse> list(
            @QueryParam("tenantUserId") String tenantUserId,
            @QueryParam("ownerUserId") String ownerUserId,
            @QueryParam("unitId") String unitId,
            @QueryParam("status") String status,
            @QueryParam("page") String page,
            @QueryParam("size") String size) {
        Fields fields = new Fields();
        LeaseFilter filter = new LeaseFilter(
                RequestParameters.queryUserId(fields, "tenantUserId", tenantUserId),
                RequestParameters.queryUserId(fields, "ownerUserId", ownerUserId),
                RequestParameters.queryId(fields, "unitId", unitId),
                RequestParameters.queryChoice(fields, "status", status, LeaseStatus.class));
        fields.verify();
        return service.search(filter, PageRequest.parse(page, size)).map(LeaseResponse::from);
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @ResponseStatus(201)
    public LeaseDetailResponse create(CreateLeaseRequest request) {
        CreateLeaseRequest.Command command = Fields.requireBody(request).toCommand();
        return LeaseDetailResponse.from(service.create(command.terms(), command.guarantors()));
    }

    @GET
    @Path("/{id}")
    public LeaseDetailResponse get(@PathParam("id") String id) {
        return LeaseDetailResponse.from(service.get(leaseId(id)));
    }

    @POST
    @Path("/{id}/activation")
    public LeaseDetailResponse activate(@PathParam("id") String id) {
        return LeaseDetailResponse.from(service.activate(leaseId(id), currentRequest.context()));
    }

    @POST
    @Path("/{id}/termination")
    @Consumes(MediaType.APPLICATION_JSON)
    public LeaseDetailResponse terminate(@PathParam("id") String id, TerminationRequest request) {
        UUID leaseId = leaseId(id);
        Fields fields = new Fields();
        String reason = fields.paragraph("reason", Fields.requireBody(request).reason(), MAX_REASON);
        fields.verify();
        return LeaseDetailResponse.from(service.terminate(leaseId, reason));
    }

    @POST
    @Path("/{id}/rent-increases")
    @Consumes(MediaType.APPLICATION_JSON)
    @ResponseStatus(201)
    public RentChangeResponse increaseRent(@PathParam("id") String id, RentIncreaseRequest request) {
        UUID leaseId = leaseId(id);
        RentIncreaseRequest body = Fields.requireBody(request);
        Fields fields = new Fields();
        int ipcYear = fields.integer("ipcYear", body.ipcYear(), FIRST_YEAR, LAST_YEAR);
        LocalDate effectiveDate = fields.required("effectiveDate", body.effectiveDate());
        fields.verify();
        return RentChangeResponse.from(service.increaseRent(leaseId, ipcYear, effectiveDate));
    }

    private static UUID leaseId(String raw) {
        return RequestParameters.pathId(raw, LeaseReader.NOT_FOUND);
    }

    public record TerminationRequest(String reason) {
    }

    public record RentIncreaseRequest(Integer ipcYear, LocalDate effectiveDate) {
    }
}
