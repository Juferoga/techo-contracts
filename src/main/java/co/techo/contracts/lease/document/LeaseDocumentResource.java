package co.techo.contracts.lease.document;

import co.techo.contracts.lease.LeaseReader;
import co.techo.contracts.storage.FileType;
import co.techo.contracts.storage.PresignedUrl;
import co.techo.contracts.storage.Upload;
import co.techo.contracts.storage.UploadRequest;
import co.techo.contracts.web.RequestParameters;
import co.techo.contracts.web.validation.Fields;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;
import org.jboss.resteasy.reactive.ResponseStatus;

@Path("/leases/{id}/documents")
@Produces(MediaType.APPLICATION_JSON)
public class LeaseDocumentResource {

    private final LeaseDocumentService service;

    public LeaseDocumentResource(LeaseDocumentService service) {
        this.service = service;
    }

    @POST
    @Path("/upload-url")
    @Consumes(MediaType.APPLICATION_JSON)
    public Upload requestUpload(@PathParam("id") String id, UploadRequest request) {
        UUID leaseId = leaseId(id);
        return service.requestUpload(leaseId, Fields.requireBody(request).fileType(FileType.DOCUMENTS));
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @ResponseStatus(201)
    public DocumentResponse register(@PathParam("id") String id, DocumentRequest request) {
        UUID leaseId = leaseId(id);
        DocumentRequest body = Fields.requireBody(request);
        Fields fields = new Fields();
        DocumentKind kind = fields.choice("kind", body.kind(), DocumentKind.class);
        String objectKey = fields.text("objectKey", body.objectKey(), 300);
        String fileName = fields.text("fileName", body.fileName(), UploadRequest.MAX_FILE_NAME);
        fields.verify();
        return DocumentResponse.from(service.register(leaseId, kind, objectKey, fileName));
    }

    @GET
    @Path("/{documentId}/download-url")
    public PresignedUrl requestDownload(@PathParam("id") String id, @PathParam("documentId") String documentId) {
        return service.requestDownload(
                leaseId(id), RequestParameters.pathId(documentId, LeaseDocumentService.NOT_FOUND));
    }

    private static UUID leaseId(String raw) {
        return RequestParameters.pathId(raw, LeaseReader.NOT_FOUND);
    }

    public record DocumentRequest(String kind, String objectKey, String fileName) {
    }
}
