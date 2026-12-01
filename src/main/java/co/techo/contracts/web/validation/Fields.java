package co.techo.contracts.web.validation;

import co.techo.commons.error.FieldError;
import co.techo.commons.error.ValidationException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class Fields {

    public static final long MAX_AMOUNT = 1_000_000_000L;

    private static final String REQUIRED = "Es obligatorio.";
    private static final Pattern USER_ID = Pattern.compile("[\\x21-\\x2b\\x2d-\\x7e]{1,128}");
    private static final Pattern UUID_TEXT = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final int DECIMALS = 2;

    private final List<FieldError> errors = new ArrayList<>();

    public static Optional<UUID> parseUuid(String raw) {
        return raw != null && UUID_TEXT.matcher(raw).matches() ? Optional.of(UUID.fromString(raw)) : Optional.empty();
    }

    public static <T> T requireBody(T body) {
        if (body == null) {
            throw new ValidationException("Falta el cuerpo de la solicitud.", List.of());
        }
        return body;
    }

    public void reject(String field, String message) {
        errors.add(new FieldError(field, message));
    }

    public <T> T required(String field, T value) {
        if (value == null) {
            reject(field, REQUIRED);
        }
        return value;
    }

    public String text(String field, String value, int maxLength) {
        if (value == null || value.isBlank()) {
            reject(field, REQUIRED);
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.length() > maxLength) {
            reject(field, "Admite máximo " + maxLength + " caracteres.");
        } else if (trimmed.chars().anyMatch(Character::isISOControl)) {
            reject(field, "No admite saltos de línea ni caracteres de control.");
        }
        return trimmed;
    }

    public String paragraph(String field, String value, int maxLength) {
        String flattened = value == null ? null : value.replaceAll("[\\r\\n\\t]", " ");
        return text(field, flattened, maxLength) == null ? null : value.strip();
    }

    public String userId(String field, String value) {
        if (value == null || !USER_ID.matcher(value).matches()) {
            reject(field, "Debe ser un identificador de usuario válido.");
        }
        return value;
    }

    public UUID uuid(String field, String value) {
        Optional<UUID> parsed = parseUuid(value);
        if (parsed.isEmpty()) {
            reject(field, "Debe ser un UUID.");
        }
        return parsed.orElse(null);
    }

    public <E extends Enum<E>> E choice(String field, String value, Class<E> type) {
        E[] options = type.getEnumConstants();
        Optional<E> match = Arrays.stream(options).filter(option -> option.name().equals(value)).findFirst();
        if (match.isEmpty()) {
            reject(field, "Debe ser uno de: "
                    + Arrays.stream(options).map(Enum::name).collect(Collectors.joining(", ")) + ".");
        }
        return match.orElse(null);
    }

    public int integer(String field, Integer value, int min, int max) {
        if (value == null || value < min || value > max) {
            reject(field, "Debe ser un número entero entre " + min + " y " + max + ".");
            return min;
        }
        return value;
    }

    public long amount(String field, Long value) {
        if (value == null || value <= 0 || value > MAX_AMOUNT) {
            reject(field, "Debe ser un valor en pesos enteros entre 1 y " + MAX_AMOUNT + ".");
            return 0;
        }
        return value;
    }

    public long version(String field, Long value) {
        if (value == null || value < 0) {
            reject(field, "Debe ser la versión que consultaste.");
            return 0;
        }
        return value;
    }

    public BigDecimal decimal(String field, BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value == null || value.compareTo(min) < 0 || value.compareTo(max) > 0
                || value.stripTrailingZeros().scale() > DECIMALS) {
            reject(field, "Debe ser un número entre " + min.toPlainString() + " y " + max.toPlainString()
                    + " con máximo " + DECIMALS + " decimales.");
            return null;
        }
        return value.setScale(DECIMALS);
    }

    public void verify() {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
