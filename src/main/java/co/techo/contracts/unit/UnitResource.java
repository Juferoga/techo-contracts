package co.techo.contracts.unit;

import co.techo.commons.paging.Page;
import co.techo.commons.paging.PageRequest;
import co.techo.contracts.building.Campus;
import co.techo.contracts.unit.photo.PhotoView;
import co.techo.contracts.unit.photo.UnitPhotoService;
import co.techo.contracts.web.RequestParameters;
import co.techo.contracts.web.validation.Fields;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/units")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UnitResource {

    private static final BigDecimal MIN_AREA = new BigDecimal("0.01");
    private static final BigDecimal MAX_AREA = new BigDecimal("9999.99");
    private static final int MAX_BEDROOMS = 20;

    private final UnitService service;
    private final UnitPhotoService photos;

    public UnitResource(UnitService service, UnitPhotoService photos) {
        this.service = service;
        this.photos = photos;
    }

    @GET
    public Page<UnitResponse> list(
            @QueryParam("buildingId") String buildingId,
            @QueryParam("ownerUserId") String ownerUserId,
            @QueryParam("status") String status,
            @QueryParam("type") String type,
            @QueryParam("campus") String campus,
            @QueryParam("page") String page,
            @QueryParam("size") String size) {
        Fields fields = new Fields();
        UnitFilter filter = new UnitFilter(
                RequestParameters.queryId(fields, "buildingId", buildingId),
                RequestParameters.queryUserId(fields, "ownerUserId", ownerUserId),
                RequestParameters.queryChoice(fields, "status", status, UnitStatus.class),
                RequestParameters.queryChoice(fields, "type", type, UnitType.class),
                RequestParameters.queryChoice(fields, "campus", campus, Campus.class));
        fields.verify();
        return service.search(filter, PageRequest.parse(page, size)).map(UnitResponse::from);
    }

    @POST
    @ResponseStatus(201)
    public UnitResponse create(CreateUnitRequest request) {
        CreateUnitRequest body = Fields.requireBody(request);
        Fields fields = new Fields();
        UUID buildingId = fields.uuid("buildingId", body.buildingId());
        UnitData data = unitData(
                fields, body.code(), body.type(), body.areaM2(), body.bedrooms(), body.baseRent());
        fields.verify();
        return UnitResponse.from(service.create(buildingId, data));
    }

    @GET
    @Path("/{id}")
    public UnitDetailResponse get(@PathParam("id") String id) {
        UUID unitId = unitId(id);
        UnitResponse unit = UnitResponse.from(service.get(unitId));
        return new UnitDetailResponse(unit, photos.photosOf(unitId));
    }

    @PUT
    @Path("/{id}")
    public UnitResponse update(@PathParam("id") String id, UpdateUnitRequest request) {
        UUID unitId = unitId(id);
        UpdateUnitRequest body = Fields.requireBody(request);
        Fields fields = new Fields();
        UnitData data = unitData(
                fields, body.code(), body.type(), body.areaM2(), body.bedrooms(), body.baseRent());
        long version = fields.version("version", body.version());
        fields.verify();
        return UnitResponse.from(service.update(unitId, data, version));
    }

    @PUT
    @Path("/{id}/status")
    public UnitResponse changeStatus(@PathParam("id") String id, UnitStatusRequest request) {
        UUID unitId = unitId(id);
        UnitStatusRequest body = Fields.requireBody(request);
        Fields fields = new Fields();
        UnitStatus status = fields.choice("status", body.status(), UnitStatus.class);
        long version = fields.version("version", body.version());
        fields.verify();
        return UnitResponse.from(service.changeStatus(unitId, status, version));
    }

    private static UUID unitId(String raw) {
        return RequestParameters.pathId(raw, UnitService.NOT_FOUND);
    }

    private static UnitData unitData(
            Fields fields, String code, String type, BigDecimal areaM2, Integer bedrooms, Long baseRent) {
        return new UnitData(
                fields.text("code", code, 40),
                fields.choice("type", type, UnitType.class),
                fields.decimal("areaM2", areaM2, MIN_AREA, MAX_AREA),
                fields.integer("bedrooms", bedrooms, 0, MAX_BEDROOMS),
                fields.amount("baseRent", baseRent));
    }

    public record CreateUnitRequest(
            String buildingId, String code, String type, BigDecimal areaM2, Integer bedrooms, Long baseRent) {
    }

    public record UpdateUnitRequest(
            String code, String type, BigDecimal areaM2, Integer bedrooms, Long baseRent, Long version) {
    }

    public record UnitStatusRequest(String status, Long version) {
    }

    public record UnitDetailResponse(@JsonUnwrapped UnitResponse unit, List<PhotoView> photos) {
    }
}
