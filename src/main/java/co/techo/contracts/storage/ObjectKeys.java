package co.techo.contracts.storage;

import co.techo.commons.error.RuleViolationException;
import java.util.UUID;
import java.util.regex.Pattern;

public final class ObjectKeys {

    private static final String UNITS = "units";
    private static final String LEASES = "leases";
    private static final String UUID_PATTERN = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}";

    private ObjectKeys() {
    }

    public static String unitPhoto(UUID unitId, FileType type) {
        return newKey(UNITS, unitId, type);
    }

    public static String leaseDocument(UUID leaseId, FileType type) {
        return newKey(LEASES, leaseId, type);
    }

    public static void requireUnitPhoto(String objectKey, UUID unitId, FileType type) {
        require(objectKey, UNITS, unitId, type);
    }

    public static void requireLeaseDocument(String objectKey, UUID leaseId, FileType type) {
        require(objectKey, LEASES, leaseId, type);
    }

    private static String newKey(String area, UUID ownerId, FileType type) {
        return area + "/" + ownerId + "/" + UUID.randomUUID() + "." + type.extension();
    }

    private static void require(String objectKey, String area, UUID ownerId, FileType type) {
        String expected = area + "/" + ownerId + "/" + UUID_PATTERN + "\\." + type.extension();
        if (!Pattern.matches(expected, objectKey)) {
            throw new RuleViolationException(
                    "La llave del archivo no corresponde a una carga pedida para este registro y tipo.");
        }
    }
}
