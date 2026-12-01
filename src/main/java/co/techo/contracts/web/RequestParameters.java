package co.techo.contracts.web;

import co.techo.commons.error.NotFoundException;
import co.techo.contracts.web.validation.Fields;
import java.util.Optional;
import java.util.UUID;

public final class RequestParameters {

    private RequestParameters() {
    }

    public static UUID pathId(String raw, String notFoundDetail) {
        return Fields.parseUuid(raw).orElseThrow(() -> new NotFoundException(notFoundDetail));
    }

    public static Optional<UUID> queryId(Fields fields, String name, String raw) {
        return Optional.ofNullable(raw).map(present -> fields.uuid(name, present));
    }

    public static <E extends Enum<E>> Optional<E> queryChoice(Fields fields, String name, String raw, Class<E> type) {
        return Optional.ofNullable(raw).map(present -> fields.choice(name, present, type));
    }

    public static Optional<String> queryUserId(Fields fields, String name, String raw) {
        return Optional.ofNullable(raw).map(present -> fields.userId(name, present));
    }
}
