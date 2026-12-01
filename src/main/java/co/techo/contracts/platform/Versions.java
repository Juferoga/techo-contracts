package co.techo.contracts.platform;

import co.techo.commons.error.ConflictException;

public final class Versions {

    public static final String CONFLICT_CODE = "VERSION_CONFLICT";

    private Versions() {
    }

    public static void require(long expected, long current) {
        if (expected != current) {
            throw conflict();
        }
    }

    public static ConflictException conflict() {
        return new ConflictException(
                CONFLICT_CODE, "El registro cambió mientras lo editabas. Consúltalo de nuevo e intenta otra vez.");
    }
}
