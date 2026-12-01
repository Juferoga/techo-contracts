package co.techo.contracts.ipc;

import co.techo.commons.error.NotFoundException;
import co.techo.contracts.web.validation.Fields;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;

@Path("/ipc-rates")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class IpcRateResource {

    private static final Pattern YEAR = Pattern.compile("(19|20)[0-9]{2}");
    private static final BigDecimal MAX_PERCENTAGE = BigDecimal.valueOf(100);

    private final IpcRateService service;

    public IpcRateResource(IpcRateService service) {
        this.service = service;
    }

    @GET
    public List<IpcRateResponse> list() {
        return service.list().stream().map(IpcRateResponse::from).toList();
    }

    @PUT
    @Path("/{year}")
    public IpcRateResponse save(@PathParam("year") String year, IpcRateRequest request) {
        if (!YEAR.matcher(year).matches()) {
            throw new NotFoundException("El año no es válido.");
        }
        Fields fields = new Fields();
        BigDecimal percentage = fields.decimal(
                "percentage", Fields.requireBody(request).percentage(), BigDecimal.ZERO, MAX_PERCENTAGE);
        fields.verify();
        return IpcRateResponse.from(service.save(Integer.parseInt(year), percentage));
    }

    public record IpcRateRequest(BigDecimal percentage) {
    }

    public record IpcRateResponse(int year, BigDecimal percentage) {

        static IpcRateResponse from(IpcRate rate) {
            return new IpcRateResponse(rate.year(), rate.percentage());
        }
    }
}
