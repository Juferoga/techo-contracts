package co.techo.contracts.building;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.web.RequestParameters;
import co.techo.contracts.web.validation.Fields;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/buildings")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BuildingResource {

    private final BuildingService service;

    public BuildingResource(BuildingService service) {
        this.service = service;
    }

    @GET
    public Page<BuildingResponse> list(
            @QueryParam("ownerUserId") String ownerUserId,
            @QueryParam("campus") String campus,
            @QueryParam("page") String page,
            @QueryParam("size") String size) {
        Fields fields = new Fields();
        BuildingFilter filter = new BuildingFilter(
                RequestParameters.queryUserId(fields, "ownerUserId", ownerUserId),
                RequestParameters.queryChoice(fields, "campus", campus, Campus.class));
        fields.verify();
        return service.search(filter, PageRequest.parse(page, size)).map(BuildingResponse::from);
    }

    @POST
    @ResponseStatus(201)
    public BuildingResponse create(BuildingRequest request) {
        return BuildingResponse.from(service.create(Fields.requireBody(request).toData()));
    }

    @GET
    @Path("/{id}")
    public BuildingResponse get(@PathParam("id") String id) {
        return BuildingResponse.from(service.get(buildingId(id)));
    }

    @PUT
    @Path("/{id}")
    public BuildingResponse update(@PathParam("id") String id, BuildingRequest request) {
        UUID buildingId = buildingId(id);
        return BuildingResponse.from(service.update(buildingId, Fields.requireBody(request).toData()));
    }

    private static UUID buildingId(String raw) {
        return RequestParameters.pathId(raw, BuildingService.NOT_FOUND);
    }

    public record BuildingRequest(String ownerUserId, String name, String address, String city, String campus) {

        BuildingData toData() {
            Fields fields = new Fields();
            BuildingData data = new BuildingData(
                    fields.userId("ownerUserId", ownerUserId),
                    fields.text("name", name, 120),
                    fields.text("address", address, 200),
                    fields.text("city", city, 80),
                    fields.choice("campus", campus, Campus.class));
            fields.verify();
            return data;
        }
    }
}
