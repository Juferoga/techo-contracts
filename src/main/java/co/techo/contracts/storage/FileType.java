package co.techo.contracts.storage;

import co.techo.contracts.web.validation.Fields;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public enum FileType {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    PDF("application/pdf", "pdf");

    public static final Set<FileType> IMAGES = EnumSet.of(JPEG, PNG, WEBP);
    public static final Set<FileType> DOCUMENTS = EnumSet.of(PDF);

    private final String contentType;
    private final String extension;

    FileType(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public static FileType require(Fields fields, String field, String contentType, Set<FileType> allowed) {
        Optional<FileType> match = Arrays.stream(values())
                .filter(type -> allowed.contains(type) && type.contentType.equals(contentType))
                .findFirst();
        if (match.isEmpty()) {
            fields.reject(field, "Solo se admite: "
                    + allowed.stream().map(FileType::contentType).collect(Collectors.joining(", ")) + ".");
        }
        return match.orElse(null);
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }
}
