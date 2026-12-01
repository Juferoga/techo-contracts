package co.techo.contracts.unit.photo;

import co.techo.contracts.storage.FileType;
import co.techo.contracts.storage.Upload;
import co.techo.contracts.storage.UploadRequest;
import co.techo.contracts.unit.UnitService;
import co.techo.contracts.web.RequestParameters;
import co.techo.contracts.web.validation.Fields;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/units/{id}/photos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UnitPhotoResource {

    private final UnitPhotoService service;

    public UnitPhotoResource(UnitPhotoService service) {
        this.service = service;
    }

    @POST
    @Path("/upload-url")
    public Upload requestUpload(@PathParam("id") String id, UploadRequest request) {
        UUID unitId = unitId(id);
        return service.requestUpload(unitId, Fields.requireBody(request).fileType(FileType.IMAGES));
    }

    @POST
    @ResponseStatus(201)
    public PhotoView register(@PathParam("id") String id, PhotoRequest request) {
        UUID unitId = unitId(id);
        PhotoRequest body = Fields.requireBody(request);
        Fields fields = new Fields();
        String objectKey = fields.text("objectKey", body.objectKey(), 300);
        FileType type = FileType.require(fields, "contentType", body.contentType(), FileType.IMAGES);
        fields.verify();
        return service.register(unitId, objectKey, type);
    }

    @DELETE
    @Path("/{photoId}")
    public void delete(@PathParam("id") String id, @PathParam("photoId") String photoId) {
        service.delete(unitId(id), RequestParameters.pathId(photoId, UnitPhotoService.NOT_FOUND));
    }

    private static UUID unitId(String raw) {
        return RequestParameters.pathId(raw, UnitService.NOT_FOUND);
    }

    public record PhotoRequest(String objectKey, String contentType) {
    }
}
